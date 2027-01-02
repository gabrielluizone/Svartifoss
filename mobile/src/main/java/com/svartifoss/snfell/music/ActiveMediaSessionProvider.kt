package com.svartifoss.snfell.music

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.svartifoss.snfell.NotificationService
import com.svartifoss.snfell.R
import com.svartifoss.snfell.notifications.NotificationArtwork
import com.matejdro.wearutils.lifecycle.Resource
import timber.log.Timber
import java.lang.ref.WeakReference
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

class ActiveMediaSessionProvider @Inject constructor(private val context: Context) :
        androidx.lifecycle.LiveData<Resource<MediaController>>(),
        MediaSessionManager.OnActiveSessionsChangedListener {

    private val notificationListenerComponent: ComponentName =
            ComponentName(context, NotificationService::class.java)

    private val mediaSessionManager: MediaSessionManager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
    /** The session that is actually *playing*, or null when nothing is. */
    var currentController : MediaController? = null

    /** The session last published to observers, which unlike [currentController] survives a pause
     *  so the watch keeps showing the paused track - see [findPlayingMediaController]. */
    private var lastReportedController: MediaController? = null

    private val idlePlayers: ArrayList<OwnedPlaybackCallback>

    /** What the playing session last published about its playback - see [PlaybackReportPolicy]. */
    private var lastPlayback: PlaybackReportPolicy.Snapshot? = null

    /**
     * The last playback state each session *published*, exactly as its callback delivered it.
     *
     * Not the same thing as `controller.playbackState`, which the session service rewrites on the
     * way out: a moving state comes back extrapolated to the moment of the call, stamped with that
     * moment, and capped at the metadata's duration - which a live stream publishes as 0, so every
     * reading of one is position 0. The callback gets the player's own state, with the position and
     * time it actually published. See [com.svartifoss.snfell.common.PlaybackPositionEstimate.positionSourceFor].
     */
    private val publishedStates = ConcurrentHashMap<MediaSession.Token, PlaybackState>()

    /** What [controller]'s player last published, or null when no callback has delivered one since
     *  this provider started watching it. */
    fun publishedPlaybackState(controller: MediaController): PlaybackState? =
            publishedStates[controller.sessionToken]

    /**
     * What made this provider last publish, for the phone's transmission log.
     *
     * Every publication makes MusicService rebuild the whole state and, unless it says nothing
     * new, send it to the watch, so when transmissions come in a burst, which callback keeps
     * publishing is the first thing the log has to answer. Read by the observer while that
     * publication is being delivered: everything here runs on the main thread, where setting
     * [value] delivers before it returns.
     */
    var lastReportReason: String = "nothing yet"
        private set

    private fun rememberPublished(controller: MediaController?, state: PlaybackState?) {
        if (controller != null && state != null) {
            publishedStates[controller.sessionToken] = state
        }
    }

    /**
     * How many sessions each package has right now, as of the last time the list was read.
     *
     * Kept rather than asked for: [getActiveSessions] is a binder call, and the answer is wanted on
     * every state build. It is refreshed wherever this provider reads the list and wherever the
     * system reports that it changed, so it is never older than the controller being built from it.
     */
    @Volatile
    private var sessionsPerPackage: Map<String, Int> = emptyMap()

    /**
     * The sessions, in order, as this provider last saw the list - what a reported list is compared
     * with before anything is done about it ([SessionListChange]). Null while not listening, so the
     * first report after (re)activation is always handled.
     */
    private var lastSessionTokens: List<MediaSession.Token>? = null

    /**
     * Whether [packageName] has exactly one live session. When it does, a media notification of that
     * package can only belong to that session, whatever its token compares as - see
     * [notificationMayBelongToSession][com.svartifoss.snfell.notifications.notificationMayBelongToSession].
     * False when the count is unknown, which keeps the strict token rule.
     */
    fun isOnlySessionOfPackage(packageName: String): Boolean = sessionsPerPackage[packageName] == 1

    private fun rememberSessionCounts(controllers: List<MediaController>?) {
        sessionsPerPackage = controllers.orEmpty().groupingBy { it.packageName }.eachCount()
    }

    private fun findPlayingMediaController(reason: String) {
        val activeSessions = getActiveSessions()
        lastSessionTokens = activeSessions.map { it.sessionToken }
        rememberSessionCounts(activeSessions)
        publishedStates.keys.retainAll(activeSessions.mapTo(HashSet()) { it.sessionToken })
        // Package and token only. Each session's playback state and info are a binder call apiece,
        // and the log line used to make two per session just to be formatted - before the logger
        // had even decided whether to keep it. The token costs none and tells two sessions of one
        // app apart.
        Timber.d("Active Sessions %s", activeSessions.map { it.logLabel() })

        val chosenController = resolveChoice(activeSessions)
        val newController = if (chosenController != null) {
            chosenController.takeIf { it.sessionToken in playingAtLastLook }
        } else {
            activeSessions.firstOrNull { it.isPlaying() }
        }

        // A *paused* player must keep being reported - the watch distinguishes "paused track"
        // (title + "Playback Stopped") from "nothing playing at all" (the idle screen) purely by
        // whether a controller with a title arrives.
        //
        // This deliberately falls back to [lastReportedController] rather than [currentController]:
        // the latter is set to null a few lines below whenever nothing is playing, so on the
        // *second* pass after a pause (any onAudioInfoChanged from an idle player, a session-list
        // change, or a re-activate) there was nothing left to fall back to and the watch dropped to
        // the idle screen mid-pause. Retained only while that session is still live, so a player
        // that actually goes away still ends at null and the idle screen is correct.
        val reportedController = chosenController ?: resolveReportedSession(
                playing = newController,
                lastReported = lastReportedController,
                stillActive = { previous ->
                    activeSessions.any { it.sessionToken == previous.sessionToken }
                })

        removeCurrentController()
        currentController = newController
        lastReportedController = reportedController
        // Seeded here because reporting the resolved session below is what publishes this state;
        // the playing session's own callback then compares each update against it.
        lastPlayback = newController?.playbackState?.let(::snapshotOf)

        idlePlayers.forEach(OwnedPlaybackCallback::unregister)
        idlePlayers.clear()

        if (currentController == null) {
            activeSessions.forEach {
                idlePlayers.add(OwnedPlaybackCallback((it)))
            }
        } else {
            currentController?.registerCallback(mediaCallback)
        }

        Timber.d("Reported session %s", reportedController.logLabel())
        setReportedController(reportedController, "resolved after $reason")
    }

    /** What the user picked on the watch - see [PlayerChoice]. Null follows whatever plays. */
    private var choice: PlayerChoice<MediaSession.Token>? = null

    /** The sessions playing when the list was last read with a [choice] in force. */
    private var playingAtLastLook: Set<MediaSession.Token> = emptySet()

    private val choiceHandler = Handler(Looper.getMainLooper())

    /** The picked session among [sessions], after checking that the pick still holds. Asks every
     *  session for its state only while there is a pick, since each answer is a binder call. */
    private fun resolveChoice(sessions: List<MediaController>): MediaController? {
        val current = choice ?: return null
        playingAtLastLook = sessions.filter { it.isPlaying() }.mapTo(HashSet()) { it.sessionToken }
        choice = current.next(
                alive = sessions.mapTo(HashSet()) { it.sessionToken },
                playing = playingAtLastLook,
                nowMs = SystemClock.elapsedRealtime())
        if (choice == null) {
            Timber.d("The player picked on the watch no longer holds")
            forgetChoice()
            return null
        }
        return sessions.first { it.sessionToken == current.session }
    }

    /** The active sessions, for the watch's list of open players. */
    fun openSessions(): List<MediaController> = getActiveSessions()

    /** Makes [token]'s session the one reported, playing or not. False when it is gone. */
    fun choose(token: MediaSession.Token): Boolean {
        val sessions = getActiveSessions()
        if (sessions.none { it.sessionToken == token }) return false
        forgetChoice()
        choice = PlayerChoice(
                session = token,
                madeAtMs = SystemClock.elapsedRealtime(),
                tolerated = sessions.filter { it.isPlaying() }.mapTo(HashSet()) { it.sessionToken })
        // An unused pick lapses with time, and time alone calls nothing back.
        choiceHandler.postDelayed({
            if (choice != null) updateControllerIfNeeded("picked player check")
        }, PlayerChoice.UNUSED_AFTER_MS)
        findPlayingMediaController("picked on the watch")
        return true
    }

    /** Whether music goes on in another player while the picked one, which is what gets reported,
     *  is paused. */
    val playsBehindChoice: Boolean
        get() = choice != null && playingAtLastLook.isNotEmpty()

    /** Drops the pick without reporting anything: the caller is about to start other music. */
    fun forgetChoice() {
        choice = null
        playingAtLastLook = emptySet()
        choiceHandler.removeCallbacksAndMessages(null)
    }

    /**
     * The session a screen should show when this provider reports none: the playing one, else the
     * one the system last had active ([DirectTransportTarget.pick]). This provider reports a paused
     * session only if it saw it playing first, so a screen opened while the music is paused would
     * otherwise show nothing.
     */
    fun mostRecentSession(): MediaController? =
            DirectTransportTarget.pick(getActiveSessions()) {
                it.playbackState?.state == PlaybackState.STATE_PLAYING
            }

    private fun getActiveSessions(): List<MediaController> {
        return try {
            mediaSessionManager.getActiveSessions(notificationListenerComponent)
        } catch (e: SecurityException) {
            reportMissingAccess()
            emptyList()
        }
    }

    /**
     * Any currently-active MediaController for [packageName], even when it is not the tracked
     * "current" session. Lets a streaming shortcut reach an app (e.g. Spotify) that has a live
     * session while a different app is the foreground one, instead of only ever driving
     * [currentController].
     */
    fun controllerForPackage(packageName: String): MediaController? =
            getActiveSessions().firstOrNull { it.packageName == packageName }

    /**
     * The first non-empty queue published by any *other* live session belonging to [packageName].
     *
     * Several players run more than one `MediaSession` in the same process - Retro Music, for
     * instance, ships a separate `WearBrowserService` session alongside its playback one - and
     * only one of them carries the queue. The tracked controller is chosen by which session is
     * actually playing, which is the right rule for transport control but can land on the sibling
     * that has no queue at all, leaving the watch to fall back to play history as though the app
     * exposed nothing. Returns null when no sibling has one, which is the honest common case.
     *
     * The controller that published the queue comes with it. Acting on a queue entry needs it
     * rather than the bare list: `queueId`s index the publishing session's own queue, so a `skipToQueueItem` aimed at the tracked (playing) session while the
     * entries came from a sibling addresses a queue that session has never heard of. It is accepted
     * and silently does nothing, which reads as "tapping the queue is broken".
     */
    fun siblingQueueSourceForPackage(
            packageName: String,
            excluding: MediaController?
    ): MusicService.QueueSource? =
            getActiveSessions()
                    .asSequence()
                    .filter { it.packageName == packageName }
                    .filter { it.sessionToken != excluding?.sessionToken }
                    .mapNotNull { controller ->
                        controller.queue
                                ?.takeIf { queue -> queue.isNotEmpty() }
                                ?.let { queue -> MusicService.QueueSource(controller, queue) }
                    }
                    .firstOrNull()

    fun activate() {
        try {
            mediaSessionManager.addOnActiveSessionsChangedListener(this, notificationListenerComponent)
        } catch (e: SecurityException) {
            reportMissingAccess()
        }

        updateControllerIfNeeded("activated")
    }

    private fun reportMissingAccess() {
        lastReportReason = "no notification access"
        value = Resource.error(context.getString(R.string.error_notification_access), null)
    }

    override fun onActiveSessionsChanged(controllers: MutableList<MediaController>?) {
        // Most of these name the very sessions already known: the system sends one whenever any app
        // creates or drops a session, inactive ones included. Those say nothing about what plays,
        // so they cost nothing more than this comparison - see SessionListChange.
        val tokens = controllers.orEmpty().map { it.sessionToken }
        if (!SessionListChange.isNew(lastSessionTokens, tokens)) return
        lastSessionTokens = tokens
        Timber.d("ActiveSessions changed %s", controllers?.map { it.logLabel() })
        // Before the check below, which returns without reading the list when the playing session
        // is still the one playing: a session that appeared or went away still changes the count.
        rememberSessionCounts(controllers)
        updateControllerIfNeeded("session list changed")
    }

    private fun embeddedArt(metadata: MediaMetadata?): Bitmap? =
            metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                    ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                    ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

    // One provider feeds the mini player, its sheet and the watch preview. Binder returns a
    // separate bitmap on every metadata read. Share it only as long as a screen still holds it.
    private var lastUiCover = WeakReference<Bitmap>(null)

    fun artworkFor(controller: MediaController?, metadata: MediaMetadata?): Bitmap? {
        val art = embeddedArt(metadata) ?: if (controller != null && metadata != null) {
            NotificationArtwork.coverFor(controller, metadata, isOnlySessionOfPackage(controller.packageName))
        } else null
        val video = VideoThumbnail.isVideo(controller?.packageName, metadata?.getLong(ContentKind.TYPE_KEY) ?: 0L)
        val cover = art?.let { VideoThumbnail.unbox(it, video) } ?: return null
        val previous = lastUiCover.get()
        if (previous != null && !previous.isRecycled && previous.width == cover.width &&
                previous.height == cover.height && (previous === cover ||
                        runCatching { previous.sameAs(cover) }.getOrDefault(false))) return previous
        lastUiCover = WeakReference(cover)
        return cover
    }

    private val artworkChanged: (String?) -> Unit = { pkg ->
        val controller = value?.data
        if (controller != null && (pkg == null || pkg == controller.packageName) &&
                embeddedArt(controller.metadata) == null) {
            setReportedController(controller, "notification artwork changed")
        }
    }

    override fun onActive() {
        // Auto-start itself must never keep the notification listener bound for artwork.
        if (context !is NotificationService) NotificationArtwork.subscribe(context, artworkChanged)
        activate()
    }

    override fun onInactive() {
        NotificationArtwork.unsubscribe(context, artworkChanged)
        mediaSessionManager.removeOnActiveSessionsChangedListener(this)
        lastSessionTokens = null

        // Dropped with the rest of the state: a controller retained across a pause must not
        // outlive the observer that would have shown it.
        lastReportedController = null
        forgetChoice()
        removeCurrentController()
        idlePlayers.forEach(OwnedPlaybackCallback::unregister)
        idlePlayers.clear()
        publishedStates.clear()
        sessionsPerPackage = emptyMap()
    }

    /** Re-resolves the reported session when the playing one is gone or has stopped playing.
     *  Returns whether it did, in which case the new resolution has already been reported.
     *  [reason] says what prompted the check, for [lastReportReason]. */
    fun updateControllerIfNeeded(reason: String): Boolean {
        if (!isCurrentControllerActive() || currentController?.isPlaying() != true) {
            findPlayingMediaController(reason)
            return true
        }
        return false
    }

    private fun isCurrentControllerActive(): Boolean {
        val currentController = currentController ?: return false

        // A sibling session (for example a media browser) can outlive the playback session.
        // Keeping the dead controller here would also keep its last "playing" notification.
        return getActiveSessions().any { it.sessionToken == currentController.sessionToken }
    }

    private fun removeCurrentController() {
        currentController?.unregisterCallback(mediaCallback)
        currentController = null
        lastPlayback = null
    }

    private fun snapshotOf(state: PlaybackState) = PlaybackReportPolicy.Snapshot(
            playing = state.isPlaying(),
            positionMs = state.position,
            positionUpdateTimeMs = state.lastPositionUpdateTime,
            speed = state.playbackSpeed,
            actions = state.actions,
            activeQueueItemId = state.activeQueueItemId,
            customActions = state.customActions?.takeIf { it.isNotEmpty() }
                    ?.map { "${it.action}|${it.name}|${it.icon}" }.orEmpty())

    private val mediaCallback: MediaController.Callback

    inner class OwnedPlaybackCallback(private val controller: MediaController) : MediaController.Callback() {
        init {
            controller.registerCallback(this)
        }

        fun unregister() {
            controller.unregisterCallback(this)
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            // Before re-resolving, which swaps this callback for the playing one: the state that
            // starts playback is the first the new callback would otherwise never see.
            rememberPublished(controller, state)
            val playing = state?.isPlaying() == true
            // Playing on beside a picked, paused player: known, and every position it publishes
            // would otherwise have all sessions read again. That it stopped is news.
            val playedBehindChoice = choice != null && controller.sessionToken in playingAtLastLook
            if (playing && !playedBehindChoice) {
                updateControllerIfNeeded("${controller.logLabel()} started playing")
            } else if (!playing && playedBehindChoice) {
                updateControllerIfNeeded("${controller.logLabel()} stopped behind the picked player")
            }
        }

        override fun onAudioInfoChanged(info: MediaController.PlaybackInfo) {
            updateControllerIfNeeded("audio info of idle ${controller.logLabel()}")
        }

        /**
         * The blind spot this closes: [mediaCallback] is the only callback that observed metadata,
         * and it is registered solely while a session is *playing*. Plenty of players drop out of
         * the playing state for a moment at a track boundary, which unregisters it - so the new
         * track's metadata was published into nothing, and the phone learned about it only when
         * playback resumed and re-registered the callback. Any unrelated `onPlaybackStateChanged`
         * would also let it catch up, which is precisely why *pausing* appeared to fix a watch
         * still showing the previous track.
         *
         * Re-reports rather than re-resolving: [findPlayingMediaController] unregisters and
         * rebuilds this very callback list, and doing that from inside one of its own callbacks is
         * not worth the re-entrancy. Nothing is playing here by construction, so the resolved
         * session cannot have changed - only its metadata has.
         */
        override fun onMetadataChanged(metadata: android.media.MediaMetadata?) {
            reportResolvedSession("metadata of idle ${controller.logLabel()}")
        }
    }

    /**
     * Re-publishes whichever session is currently the reported one, so observers re-read it.
     *
     * Deliberately not `currentController`: that field is null whenever nothing is playing, so a
     * metadata change on a *paused* track published null and dropped the watch to its idle screen
     * instead of showing the track that had just been loaded. [lastReportedController] is the
     * session the watch is actually being shown, which is what a metadata change is about.
     */
    private fun reportResolvedSession(reason: String) {
        setReportedController(currentController ?: lastReportedController, reason)
    }

    private fun setReportedController(mediaController: MediaController?, reason: String) {
        lastReportReason = reason
        value = if (mediaController == null) {
            null
        } else {
            Resource.success(mediaController)
        }
    }

    init {
        this.idlePlayers = ArrayList()
        this.mediaCallback = object : MediaController.Callback() {
            override fun onAudioInfoChanged(info: MediaController.PlaybackInfo) {
                // Cast volume is owned by the remote session. It need not change any local
                // stream setting, so the phone's volume ContentObserver may never see it.
                if (info.playbackType == MediaController.PlaybackInfo.PLAYBACK_TYPE_REMOTE) {
                    reportResolvedSession("remote volume changed")
                }
            }

            override fun onPlaybackStateChanged(state: PlaybackState?) {
                val controller = currentController
                rememberPublished(controller, state)
                val snapshot = state?.let(::snapshotOf)
                val change = snapshot?.let { PlaybackReportPolicy.changeWorthReporting(lastPlayback, it) }

                // The session-list listener already tracks removals. A routine position sample
                // from a known playing session needs neither getActiveSessions() nor a second
                // playbackState IPC. Keep the player's actual sample for live streams and seeks.
                if (controller != null && lastPlayback?.playing == true && snapshot?.playing == true &&
                        change == null && lastSessionTokens?.contains(controller.sessionToken) == true) {
                    lastPlayback = snapshot
                    return
                }
                if (updateControllerIfNeeded("state of playing ${controller.logLabel()}")) return
                if (snapshot == null) return
                lastPlayback = snapshot
                if (change != null) {
                    reportResolvedSession("playback state of ${currentController.logLabel()}: $change")
                }
            }

            override fun onMetadataChanged(metadata: android.media.MediaMetadata?) {
                reportResolvedSession("metadata of playing ${currentController.logLabel()}")
            }
        }
    }
}

fun PlaybackState.isPlaying() : Boolean {
    val state = this.state
    return state != PlaybackState.STATE_NONE &&
            state != PlaybackState.STATE_PAUSED &&
            state != PlaybackState.STATE_STOPPED &&
            state != PlaybackState.STATE_ERROR
}

/** Whether the music plays, or null while it does neither: loading, connecting, skipping, failing. */
fun PlaybackState?.playingOrPaused(): Boolean? = when (this?.state) {
    PlaybackState.STATE_PLAYING -> true
    PlaybackState.STATE_PAUSED, PlaybackState.STATE_STOPPED, PlaybackState.STATE_NONE -> false
    else -> null
}

fun MediaController.isPlaying() : Boolean {
    return this.playbackState?.isPlaying() == true
}

/**
 * The package and the session, for logs. Two sessions of one app are told apart by the token, which
 * compares by the session's binder - the same identity the rest of this file uses - so the hex
 * digest stays the same for as long as the session lives.
 */
fun MediaController?.logLabel(): String =
        if (this == null) "none" else "$packageName#${Integer.toHexString(sessionToken.hashCode())}"

/**
 * Which media session should be published to observers.
 *
 * [playing] is whichever session is actually playing, or null when none is. [lastReported] is the
 * one published previously, and [stillActive] answers whether that session still exists.
 *
 * The rule is "the playing one, else keep showing the last one we had, as long as it is still
 * alive". Pausing must *not* clear what the watch shows - it distinguishes a paused track (title
 * plus "Playback Stopped") from nothing playing at all (the idle screen) purely by whether a
 * session arrives - while a player that genuinely goes away must resolve to null so the idle
 * screen is still reachable.
 *
 * Extracted as a pure function because the bug it fixes is invisible in the happy path: the first
 * pass after a pause looked correct, and only a *second* pass (an audio-info change from an idle
 * player, a session-list change, a re-activate) dropped to the idle screen, because the fallback
 * used to read a field that had already been nulled.
 */
internal fun <T : Any> resolveReportedSession(
        playing: T?,
        lastReported: T?,
        stillActive: (T) -> Boolean
): T? = playing ?: lastReported?.takeIf(stillActive)
