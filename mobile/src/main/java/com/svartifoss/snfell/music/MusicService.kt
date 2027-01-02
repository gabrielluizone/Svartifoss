package com.svartifoss.snfell.music

import android.annotation.SuppressLint
import android.annotation.TargetApi
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.media.AudioManager
import android.content.pm.ServiceInfo
import android.database.ContentObserver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.support.v4.media.session.MediaControllerCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.app.SearchManager
import android.content.ActivityNotFoundException
import android.preference.PreferenceManager
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.Observer
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.withStarted
import com.google.android.gms.wearable.Asset
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.MessageClient
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import com.svartifoss.snfell.NotificationService
import com.svartifoss.snfell.R
import com.svartifoss.snfell.view.SvtfsAccent
import com.svartifoss.snfell.actions.ActionHandler
import com.svartifoss.snfell.actions.DEFAULT_QUEUE_PAGE_SIZE
import com.svartifoss.snfell.actions.OpenPlaylistAction
import com.svartifoss.snfell.actions.PhoneAction
import com.svartifoss.snfell.actions.playback.LikeAction
import com.svartifoss.snfell.actions.playback.likeStateOf
import com.svartifoss.snfell.actions.playback.likedByWording
import com.svartifoss.snfell.proto.LikeState
import com.svartifoss.snfell.actions.playback.RepeatAction
import com.svartifoss.snfell.actions.playback.ShuffleAction
import com.svartifoss.snfell.actions.playback.isShuffleOn
import com.svartifoss.snfell.actions.playback.repeatModeCode
import com.svartifoss.snfell.common.AlbumArtSource
import com.svartifoss.snfell.common.CommPaths
import com.svartifoss.snfell.common.SleepTimerPolicy
import com.svartifoss.snfell.common.PhoneAudioBlock
import com.svartifoss.snfell.common.TransportRefusal
import com.svartifoss.snfell.common.CustomLists
import com.svartifoss.snfell.common.WatchVisibility
import com.svartifoss.snfell.common.QueueEntry
import com.svartifoss.snfell.common.LibraryEntry
import com.svartifoss.snfell.common.FaceScopedPreferences
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.LyricsStatus
import com.svartifoss.snfell.common.LiveStreamTracker
import com.svartifoss.snfell.common.MediaActionIcons
import com.svartifoss.snfell.common.PlaybackPositionEstimate
import com.svartifoss.snfell.common.PlayerBackgroundStyle
import com.svartifoss.snfell.common.AppearanceContext
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.common.TrackMetadataFields
import com.svartifoss.snfell.common.UnfinishedEntry
import com.svartifoss.snfell.common.logging.logSummary
import com.svartifoss.snfell.common.actions.StandardActions
import com.svartifoss.snfell.common.buttonconfig.ButtonInfo
import com.svartifoss.snfell.common.util.FloatPacker
import com.svartifoss.snfell.config.ActionConfig
import com.svartifoss.snfell.config.actionKeyOf
import com.svartifoss.snfell.config.buttons.GlobalButtonConfig
import com.svartifoss.snfell.notifications.PlayerNotificationButton
import com.svartifoss.snfell.config.WatchInfoProvider
import com.svartifoss.snfell.config.WatchInfoWithIcons
import com.svartifoss.snfell.view.mainactivity.MainActivity
import com.svartifoss.snfell.view.queue.PlaybackQueueActivity
import com.svartifoss.snfell.view.watchface.theme.WatchThemeRepository
import com.svartifoss.snfell.di.GlobalConfig
import com.svartifoss.snfell.di.MusicServiceSubComponent
import com.svartifoss.snfell.notifications.AppGlyphStore
import com.svartifoss.snfell.notifications.MediaActionSemantics
import com.svartifoss.snfell.notifications.MediaNotificationActions
import com.svartifoss.snfell.notifications.NotificationArtwork
import com.svartifoss.snfell.notifications.NotificationProvider
import com.svartifoss.snfell.notifications.QuickActionSource
import com.svartifoss.snfell.notifications.chooseQuickActionSource
import com.svartifoss.snfell.notifications.customActionSnapshotId
import com.svartifoss.snfell.notifications.inferMediaActionSemantic
import com.svartifoss.snfell.notifications.isCustomActionSnapshotId
import com.svartifoss.snfell.notifications.rankQuickActions
import com.svartifoss.snfell.proto.LyricsRequest
import com.svartifoss.snfell.proto.PrefetchedArtwork
import com.svartifoss.snfell.proto.PrefetchedTrack
import com.svartifoss.snfell.proto.LyricsResponse
import com.svartifoss.snfell.proto.CustomList
import com.svartifoss.snfell.proto.CustomListItemAction
import com.svartifoss.snfell.proto.MediaAction
import com.svartifoss.snfell.proto.MusicState
import com.svartifoss.snfell.proto.PlaybackSync
import com.svartifoss.snfell.proto.ShortcutPlayMode
import com.svartifoss.snfell.proto.TrackMetadata
import com.svartifoss.snfell.proto.WatchActions
import androidx.core.content.ContextCompat
import com.google.protobuf.ByteString
import com.svartifoss.snfell.update.UpdateGateway
import com.svartifoss.snfell.util.launchWithPlayServicesErrorHandling
import com.matejdro.wearutils.messages.sendMessageToNearestClient
import com.matejdro.wearutils.lifecycle.EmptyObserver
import com.matejdro.wearutils.lifecycle.Resource
import com.matejdro.wearutils.preferences.definition.Preferences
import com.matejdro.wearvibrationcenter.notificationprovider.ReceivedNotification
import dagger.android.AndroidInjection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber
import java.io.ByteArrayOutputStream
import java.lang.ref.WeakReference
import java.nio.ByteBuffer
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import kotlin.math.max
import com.svartifoss.snfell.common.R as commonR

data class TrackHistoryEntry(val artist: String, val title: String)

class MusicService : LifecycleService(), MessageClient.OnMessageReceivedListener {
    companion object {
        /** Packages whose like button was seen reading differently for a liked track. */
        private const val LIKE_WORDING_PREFS = "like_wording"

        const val ACTION_START_FROM_WATCH = "START_FROM_WATCH"

        /** A watch said that one of the app's screens is open on it. Unlike [WatchScreens.visible],
         *  false when nobody said anything: the setup check shows it as proof. */
        @Volatile
        var watchScreenOpen = false
            private set

        /** How long after a volume command the phone is read back - see checkVolumeLanded. Long
         *  enough for the audio service to have applied (or held) it. */
        private const val VOLUME_LANDED_CHECK_MS = 500L
        private const val QUEUE_REFRESH_DEBOUNCE_MS = 600L

        /** The app icons of the open players: drawn at 30dp, so this is ample on any watch, and
         *  they all travel in one message. */
        private const val PLAYER_ICON_PX = 96
        /** From an item starting to play until its position is believed. */
        private const val UNFINISHED_SETTLE_MS = 1_000L

        /** How long a player picked on the watch has to start before it is asked another way. */
        private const val PICKED_PLAYER_ANSWER_MS = 1_500L

        /** Cap on resolving one neighbouring cover. Shorter than the queue's own, because this
         *  one is speculative: art that needs ten seconds of network is not going to beat the
         *  press it is for. */
        private const val ADJACENT_ARTWORK_RESOLVE_TIMEOUT_MS = 6_000L

        /**
         * How many tracks each way [publishAdjacentTrackArtwork] sends covers for.
         *
         * Two rather than one because pressing skip twice before the first has settled is ordinary
         * behaviour, and the second press would otherwise drop back to the queue thumbnail. Not
         * more than two because every entry is a decoded full-screen bitmap held in the watch's
         * memory, and the returns fall off fast: past the second press nobody is looking at the
         * cover, they are looking for a track.
         */
        private const val ADJACENT_ARTWORK_RADIUS = 2

        /**
         * Grace between cancelling the notification and killing the process on "Force stop".
         *
         * The cancel itself is a synchronous call into the system's notification service, so it has
         * already landed by the time this starts - the delay is for the *user*: it lets the shade
         * finish animating the entry away before the process disappears underneath it, which is the
         * difference between "I tapped it and it closed" and "something vanished".
         */
        private const val FORCE_STOP_KILL_DELAY_MS = 500L

        /**
         * Hard ceiling on how long "Force stop" waits for the watch to be told before killing this
         * process anyway.
         *
         * The send is best-effort by nature - there may be no watch paired, or it may be out of
         * range - and a Force stop that visibly does nothing because Bluetooth hung is a worse
         * failure than a watch that stays up until it next syncs.
         */
        private const val FORCE_STOP_KILL_MAX_DELAY_MS = 2_000L

        /**
         * Outlives the service, on purpose - see [notifyWatchOfShutdown].
         *
         * Never cancelled and never meant to be: the only work it carries is the last message this
         * process sends before it stops or dies, so there is nothing left for a cancellation to
         * protect.
         */
        private val SHUTDOWN_SCOPE = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        /** MessageClient rejects payloads over 100 KB; stay well under it. */
        private const val MUSIC_STATE_MESSAGE_MAX_BYTES = 60 * 1024

        /** At most one over-budget warning a minute: a storm is one finding, not a line per state. */
        private const val PACING_WARNING_INTERVAL_MS = 60_000L

        /** How many recent transmissions the over-budget warning names the causes of. */
        private const val RECENT_TRIGGERS_KEPT = 30

        /** Smallest side a cover read from a content URI is decoded at - see [loadBitmapFromUri]. */
        private const val URI_ART_MIN_DECODE_PX = 512

        /** The pauses between two tries for the larger copy of a playing cover, see [RetryPause]. */
        private const val REMOTE_ART_FIRST_RETRY_MS = 1_000L
        private const val REMOTE_ART_LONGEST_RETRY_MS = 60_000L

        private const val MAX_TRACK_HISTORY_SIZE = 20

        /** How many tracks the Recently played Tile is given, and how long after a track change. */
        private const val RECENT_TRACKS_PUBLISHED = 5
        private const val RECENT_TRACKS_DEBOUNCE_MS = 1_500L

        /** See [scheduleTrackHistorySave]. */
        private val TRACK_HISTORY_SAVE_INTERVAL_MS = TimeUnit.MINUTES.toMillis(20)

        /** Past the end of [LiveStreamTracker.CONFIRM_MS], so the recheck lands after it. */
        private const val LIVE_RECHECK_SLACK_MS = 50L

        /** How long a direct `playFromUri` gets to actually start playing before the deep link
         *  falls through to the browser/visible routes. Long enough for a streaming app to buffer,
         *  short enough that a dead command doesn't strand the request - the same trade, and the
         *  same reasoning, as [QueueJump.VERIFY_MS]. */
        private const val DEEP_LINK_VERIFY_MS = 1800L

        /**
         * After a hand-off launch (see [playThroughHandoff]): how long the app gets to start
         * playing. Long, because this is a cold start of a streaming app that the user is usually
         * unlocking the phone for at that very moment. What is done meanwhile is
         * [VisibleOpenFollowUp]'s, the same as after a plain open.
         */
        private const val HANDOFF_VERIFY_MS = 12_000L

        /** Waiting for the watch to open the hand-off: its autoplay window plus delivery time. */
        private const val HANDOFF_GRACE_MS = 5_000L

        /**
         * How long a shuffle choice made on the watch waits for its app to start playing - see
         * [requestShortcutShuffle]. Covers the whole playback ladder (verification, the browser
         * route and the visible open with its retries, about sixteen seconds at worst) with room
         * for a cold streaming app to buffer, and no more: a choice still pending after that
         * belongs to a start that failed, and must not land on whatever the user plays next.
         */
        private const val SHORTCUT_SHUFFLE_WINDOW_MS = 30_000L

        /**
         * Rows sent per library page. A browse node can legitimately hold thousands of items
         * (an "All songs" folder), and the whole list travels as one DataItem - the same size
         * pressure the queue transmission caps at 20. Deeper levels are how the user narrows down,
         * so a generous-but-bounded page beats paginating a watch menu.
         */
        private const val LIBRARY_PAGE_LIMIT = 50
        private const val SESSION_ACTION_PREFIX = "session:"
        private const val MAX_SESSION_QUICK_ACTIONS = 3

        private const val STOP_SELF_PENDING_INTENT_REQUEST_CODE = 333
        private const val FORCE_STOP_PENDING_INTENT_REQUEST_CODE = 334
        private const val OPEN_APP_PENDING_INTENT_REQUEST_CODE = 335
        private const val QUEUE_PENDING_INTENT_REQUEST_CODE = 337
        private const val ACTION_STOP_SELF = "STOP_SELF"
        private const val ACTION_FORCE_STOP = "FORCE_STOP"
        // Not private: MiscSettingsFragment links out to this channel's system settings page.
        const val KEY_NOTIFICATION_CHANNEL = "Service_Channel"
        private const val KEY_NOTIFICATION_CHANNEL_ERRORS = "Error notifications"

        private const val NOTIFICATION_ID_PERSISTENT = 1
        private const val NOTIFICATION_ID_SERVICE_ERROR = 2

        private var runningService: WeakReference<MusicService>? = null
        val active: Boolean get() = runningService?.get() != null

        /** The notification listener connects in this process, even when no watch needs us. */
        internal fun onNotificationAccessGranted(context: Context) {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID_SERVICE_ERROR)
            Handler(Looper.getMainLooper()).post {
                runningService?.get()?.mediaSessionProvider?.activate()
            }
        }

        internal fun ensurePlaybackChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                        NotificationChannel(KEY_NOTIFICATION_CHANNEL,
                                context.getString(commonR.string.music_control),
                                NotificationManager.IMPORTANCE_MIN))
            }
        }

        // Monotonic sequence stamped on every DATA_MUSIC_STATE put (MusicState.seq). Wall-clock
        // seeded and process-lifetime so it keeps increasing across MusicService re-creation and
        // even a phone process restart - the watch persists the last seq it applied only in
        // memory, but a restarted phone must still out-number whatever old revision is sitting in
        // the Data Layer store, or the watch would gate the fresh state away as "stale". The watch
        // uses it to drop the older buffered revisions Play Services replays on reconnect.
        private val musicStateSequence = AtomicLong(System.currentTimeMillis())
        // Outlives a service instance whose submitted put is still finishing during teardown.
        private val musicDataPutMutex = Mutex()

        private fun nextMusicSeq(): Long =
                musicStateSequence.updateAndGet { max(it + 1L, System.currentTimeMillis()) }
    }

    private lateinit var messageClient: MessageClient
    private lateinit var dataClient: DataClient

    private lateinit var preferences: SharedPreferences

    private val watchCommandReceiver: (WatchCommand) -> Unit = ::executeWatchCommand

    /** Identity of the track last read from metadata, the session it came from, and when it was
     *  first seen on this device's monotonic clock. Together they let a stale position sample be
     *  spotted - see [PlaybackPositionEstimate.sampleBelongsToTrack] and the block that sets them
     *  in [buildMusicStateAndTransmit]. */
    private var lastSeenTrackKey: String? = null
    private var lastSeenTrackSession: MediaSession.Token? = null
    private var trackFirstSeenRealtimeMs: Long = 0L

    /**
     * The last seek this service issued, until the player answers it - see [issueSeek] and
     * [PlaybackPositionEstimate.reportableSample]. Tied to the session and the track it was made
     * on, so it can never stand in for a position in anything else.
     */
    private var pendingSeek: PlaybackPositionEstimate.PendingSeek? = null
    private var pendingSeekSession: MediaSession.Token? = null
    private var pendingSeekTrackKey: String? = null

    @Inject
    lateinit var mediaSessionProvider: ActiveMediaSessionProvider

    @Inject
    @GlobalConfig
    lateinit var config: ActionConfig

    @Inject
    lateinit var watchInfoProvider: WatchInfoProvider

    @Inject
    lateinit var notificationProvider: NotificationProvider

    @Inject
    lateinit var musicServiceComponentFactory: MusicServiceSubComponent.Factory

    private lateinit var actionHandlers: Map<Class<*>, ActionHandler<*>>

    /**
     * The sleep timer set from the watch's quick panel. Held here rather than on the watch because
     * this is the device that pauses the music, and the one that is certain to be running when
     * someone is asleep. Its state travels back as a remaining duration, never a deadline.
     */
    private val sleepTimer = SleepTimer(
            onEnded = { pausePlayback("The sleep timer ended") },
            onChanged = ::sendSleepTimerState,
            fade = SleepFade(
                    volume = { phoneAudio.getStreamVolume(AudioManager.STREAM_MUSIC) },
                    setVolume = { phoneAudio.setStreamVolume(AudioManager.STREAM_MUSIC, it, 0) }),
            canFade = ::soundIsOnThisPhone)

    private val asleepFade = SleepFade(
            volume = { phoneAudio.getStreamVolume(AudioManager.STREAM_MUSIC) },
            setVolume = { phoneAudio.setStreamVolume(AudioManager.STREAM_MUSIC, it, 0) })

    /** The last minute of music for somebody who seems to have fallen asleep. It is a timer of its
     *  own, so that this guess never replaces the one the user has set. */
    private val asleepTimer = SleepTimer(
            onEnded = {
                if (asleepFade.takenOver || phoneIsInUse()) {
                    Timber.i("Not pausing: somebody is awake")
                } else {
                    pausePlayback("The wearer seems asleep")
                }
            },
            onChanged = {},
            fade = asleepFade,
            canFade = ::soundIsOnThisPhone)
    private val queueRefreshHandler = Handler(Looper.getMainLooper())
    private var playerIconActions = emptySet<String>()

    private fun refreshPlayerIconActions() {
        val wanted = buildSet {
            for (buttons in listOf(config.getPlayingConfig(), config.getStoppedConfig())) {
                for ((_, action) in buttons.getAllActions()) {
                    if (!action.usePlayerIcon) continue
                    add(actionKeyOf(action))
                }
            }
        }
        if (wanted == playerIconActions) return
        playerIconActions = wanted
        NotificationService.setPlayerIconsNeeded(this, wanted.isNotEmpty())
        currentMediaController?.let { buildMusicStateAndTransmit(it, "player icon setting") }
    }

    private val notificationActionsChanged: () -> Unit = {
        queueRefreshHandler.post {
            // The source icon is taken from the notification too, so a notification update has to
            // re-transmit even when the quick panel is not bound to notification actions -
            // otherwise the icon that arrives just after a track change never reaches the watch.
            if (usesSessionQuickActions() || showSourceIconEnabled() || playerIconActions.isNotEmpty()) {
                currentMediaController?.let { buildMusicStateAndTransmit(it, "notification actions changed") }
            }
        }
    }
    /**
     * A music app's notification glyph was learned for the first time - see [AppGlyphStore].
     *
     * Action icons are rasterized at *transmit* time, so an assignment made before this phone had
     * ever seen that app's notification carries its launcher icon on the watch and keeps carrying
     * it: nothing else would resend the config, which is why the only way to pick up the new glyph
     * used to be re-picking the action by hand. Re-transmit rather than commit - nothing about the
     * configuration changed, only how it draws.
     *
     * Fired at most once per package per process (the store enforces that), so this is a handful of
     * pushes over the life of an install rather than anything periodic.
     */
    private val appGlyphLearned: (String) -> Unit = {
        queueRefreshHandler.post { retransmitConfigsForGlyphs() }
    }

    /**
     * Re-send the action list and both button configs so their icons are rasterized again.
     *
     * Called both when a glyph is learned live and once at startup when [AppGlyphStore] reports
     * that something was learned while this service was not running - which is the ordinary case,
     * since a service that is stopped is exactly when the user is most likely to have a music app
     * post its first notification.
     */
    private fun retransmitConfigsForGlyphs() {
        try {
            config.getActionList().retransmit()
            config.getPlayingConfig().retransmit()
            config.getStoppedConfig().retransmit()
            // A shortcut without a fetched cover is drawn with its player's mark (ShortcutCovers),
            // so the shortcut list's pictures change with the glyph too.
            PlaylistShortcutStorage.syncToWatch(this)
            AppGlyphStore.markRetransmitted(this)
        } catch (e: Exception) {
            Timber.w(e, "Could not re-transmit configs after learning an app glyph")
        }
    }

    /**
     * Fetches the official artwork (opt-in) of the liked-songs collections the actions menu or the
     * saved shortcuts point at, then re-sends both lists with it. The transmitter asks the same on
     * every push; this covers the switch having been turned on while nothing was being pushed.
     */
    private fun fetchMissingCollectionArtwork() {
        val inMenu = config.getActionList().actions
                .filter { it.customIconUri == null }
                .mapNotNull { it.streamingCollection }
        val saved = PlaylistShortcutStorage.load(this)
                .mapNotNull { StreamingCollection.forLink(it.link) }
        ShortcutArtworkFetcher.fetchMissingCollections(this, (inMenu + saved).toSet()) {
            config.getActionList().retransmit()
            PlaylistShortcutStorage.syncToWatch(this)
        }
    }

    /**
     * Re-sends the action list once after a cover that ships inside the app changed - see
     * [ShortcutCovers.bundledCoversNeedRepublish]. The shortcut list needs no such nudge: it is
     * rebuilt and put on every service start (above), and its content-addressed assets follow the
     * bytes. The action list is the one that would otherwise keep the old picture on the watch.
     */
    private fun republishBundledCovers() {
        if (!ShortcutCovers.bundledCoversNeedRepublish(this)) return
        queueRefreshHandler.post {
            try {
                config.getActionList().retransmit()
                ShortcutCovers.markBundledCoversRepublished(this)
            } catch (e: Exception) {
                Timber.w(e, "Could not re-send the action list after a bundled cover changed")
            }
        }
    }

    private val quickActionsPreferenceChanged =
            SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == PlaybackNotificationPolicy.DURATION_KEY || key == PlaybackNotificationPolicy.CLOSE_KEY ||
                key == null) {
            notificationLifetime.configure(notificationPolicy())
        } else if (key == MiscPreferences.WEAR_QUICK_PANEL_SOURCE.key) {
            queueRefreshHandler.post {
                // The notification listener is also used by auto-start, so this central helper
                // decides whether changing either consumer should bind or unbind it.
                NotificationService.updateQuickActionsBinding(this)
                buildMusicStateAndTransmit(currentMediaController, "quick panel source setting")
            }
        } else if (key == TrackButtonChoices.PREFERENCE_KEY) {
            queueRefreshHandler.post {
                buildMusicStateAndTransmit(currentMediaController, "previous and next setting")
            }
        } else if (key == MiscPreferences.ENABLE_NOTIFICATION_POPUP.key) {
            // Apply the toggle live instead of only on the next service start. observe/
            // removeObserver must run on the main thread, and queueRefreshHandler is main-looper.
            queueRefreshHandler.post { applyNotificationPopupObserver() }
        } else if (key == MiscPreferences.CUSTOM_ALBUM_ART_IMAGE.key ||
                key == MiscPreferences.CUSTOM_ALBUM_ART_FOLDER.key) {
            // Picking a different picture or folder has to reach the wrist now rather than at the
            // next track change: choosing a background and watching nothing happen is
            // indistinguishable from the control not working. Both memos are cleared - the shared
            // one in CustomArtworkSource, keyed by URI, and this service's own backdrop key, which
            // would otherwise report the previous picture as already current.
            queueRefreshHandler.post {
                CustomArtworkSource.invalidate()
                backdropArtKey = ""
                backdropArtBytes = null
                backdropArtPending = false
                buildMusicStateAndTransmit(currentMediaController, "custom artwork setting")
            }
        } else if (key == MiscPreferences.ONLINE_ARTWORK_ENABLED.key ||
                key == MiscPreferences.YOUTUBE_DATA_API_KEY.key) {
            // The current track may have been cached as a miss before the user enabled online
            // artwork or entered a YouTube key. Clear the in-memory fallback so the next state
            // build can try the new configuration immediately.
            queueRefreshHandler.post {
                coverFallback.invalidate()
                buildMusicStateAndTransmit(currentMediaController, "online artwork setting")
            }
        } else if (key == MiscPreferences.METADATA_LOOKUP_ENABLED.key) {
            // The watch asks once per track, so without this the rows a person has just switched on
            // would only arrive with the next song.
            queueRefreshHandler.post { answerLastMetadataRequestAgain() }
        }
    }

    /** Binds or unbinds the notification popup source to match the current preference. */
    private fun applyNotificationPopupObserver() {
        notificationProvider.removeObserver(notificationCallback)
        if (Preferences.getBoolean(preferences, MiscPreferences.ENABLE_NOTIFICATION_POPUP)) {
            notificationProvider.observe(this, notificationCallback)
        }
    }

    /** Whether anybody can see what the watch would draw - see [WatchScreens]. */
    private val watchScreens = WatchScreens()

    /** The track changed while no watch screen was open, so the watch holds an older queue. */
    private var queueRefreshOwed = false

    /**
     * Registered apart from this service's other messages because its path is outside `/Messages`:
     * that prefix has a manifest listener, and a report about a screen is no reason to start the
     * process of a phone that is playing nothing.
     */
    private val watchVisibilityListener = MessageClient.OnMessageReceivedListener { event ->
        val open = WatchVisibility.decode(event.data)
        val node = event.sourceNodeId
        queueRefreshHandler.post { onWatchVisibility(node, open) }
    }

    private var previousMusicState: MusicState? = null
    private var previousAlbumArt: Bitmap? = null

    /**
     * The latest state built, whether or not it was transmitted. The persistent notification follows
     * this rather than [previousMusicState]: a state can be deduped or paced, and the shade must not
     * wait for the watch to be told.
     */
    private var notificationState: MusicState? = null

    /** The queue's next track, read behind the queue refresh's debounce - see [refreshUpNextForNotification]. */
    private var upNextReading: UpNextReading? = null

    /** Where the playing track is in the queue, read with [upNextReading]. */
    private var queuePlace: QueuePlace? = null

    /** What the persistent notification shows now, so an unchanged one is not posted again. */
    private var shownNotificationContent: PersistentNotificationContent? = null

    /**
     * The next track's cover, round, for the notification's large icon - see [refreshUpNextCover].
     * Keyed by the track it belongs to, so a cover still loading for the previous "up next" is never
     * shown beside a newer one. A null bitmap is an answer (no cover found), not a pending one.
     */
    private var upNextCover: Pair<NotificationTrack, Bitmap?>? = null
    private var upNextCoverJob: Job? = null

    /** The large icon last posted, compared alongside [shownNotificationContent]. */
    private var shownNotificationCover: Bitmap? = null

    private fun notificationPolicy() = PlaybackNotificationPolicy.fromPreferences(
            preferences.getString(PlaybackNotificationPolicy.DURATION_KEY, null),
            preferences.getBoolean(PlaybackNotificationPolicy.CLOSE_KEY, false))

    private val notificationLifetime by lazy {
        PlaybackNotificationLifetime(lifecycleScope, ::postForegroundNotification, ::removeServiceNotifications,
                stopService = { closeWatch ->
                    if (closeWatch) notifyWatchOfShutdown(force = false)
                    stopSelf()
                },
                policy = notificationPolicy())
    }

    /**
     * The cover currently shown on the watch's now-playing screen, or null when there is none.
     *
     * Exposed so the queue can reuse it for the entry that is actually playing. Media3-based
     * streaming clients (Echo Music and other YouTube Music front-ends) publish queue covers only
     * as remote URLs - `MediaSessionLegacyStub` attaches a bitmap to a queue item solely when the
     * app embedded raw `artworkData`, while the *current track's* metadata goes through
     * `loadBitmapFromMetadata`, which downloads it. That asymmetry is why such players show art on
     * the player but a queue of blank thumbnails. Handing this already-decoded bitmap to the queue
     * costs no network call and no permission, so the playing row is never blank.
     */
    val currentAlbumArt: Bitmap?
        get() = previousAlbumArt

    var currentMediaController: MediaController? = null
        set(value) {
            field = value
            // Eagerly, so the compat handshake below has the whole life of the session to finish
            // rather than the few microseconds between a button press and its first read.
            compatControllerFor(value)
        }

    private var compatControllerToken: MediaSession.Token? = null
    private var compatController: MediaControllerCompat? = null

    /**
     * A [MediaControllerCompat] for the current session, built once per session and kept.
     *
     * Shuffle and repeat do not exist on the framework `MediaController` at all. They live only on
     * the AndroidX compat layer, which reads them through an "extra binder" that
     * `MediaControllerCompat`'s constructor *asks* the session for and receives on a later loop
     * turn. Until it arrives, `getRepeatMode()` and `getShuffleMode()` both answer -1.
     *
     * Building a controller inside a button handler and reading it in the next statement therefore
     * never got an answer - the request had not even left. That was the whole of "the repeat button
     * doesn't work": the cycle read -1, fell to its last branch and set repeat *off* on every
     * press, while the two presets that name their target mode outright kept working and made the
     * fault look like it belonged to the cycle's icon. Shuffle had it too, silently: it read -1 as
     * "not NONE", concluded shuffle was on and switched it off every time. And the state sent to
     * the watch was built from a third throwaway controller, so both readouts were permanently off.
     *
     * One controller per session fixes all three, because by the time anyone presses anything the
     * binder has long since arrived. A session never built on `MediaSessionCompat` still answers
     * -1 forever, and `setRepeatMode`/`setShuffleMode` are still swallowed there as unrecognised
     * custom actions - nothing available here can change that, so see [nextRepeatMode] for what a
     * press does when the mode cannot be known.
     */
    val currentCompatController: MediaControllerCompat?
        get() = compatControllerFor(currentMediaController)

    /** [currentCompatController] for a specific controller, rebuilt only when the session changed. */
    private fun compatControllerFor(controller: MediaController?): MediaControllerCompat? {
        val token = controller?.sessionToken
        if (token != compatControllerToken || (token != null && compatController == null)) {
            compatController?.unregisterCallback(compatModeCallback)
            compatControllerToken = token
            compatController = token?.let {
                try {
                    MediaControllerCompat(this, MediaSessionCompat.Token.fromToken(it))
                } catch (e: RuntimeException) {
                    // A session that died between being handed over and being wrapped. Reported
                    // as "no compat controller", which every caller already handles.
                    Timber.w(e, "Could not wrap the current session for shuffle/repeat")
                    null
                }
            }?.also { it.registerCallback(compatModeCallback) }
        }
        return compatController
    }

    /**
     * Rebuilds the state when the player changes its shuffle or repeat mode.
     *
     * Those modes exist only on the compat layer, so a change to one arrives through nothing the
     * framework session reports - no playback-state or metadata callback fires for it. Toggled in
     * the player's own UI, it used to reach the watch only with the next track: the quick panel's
     * rings showed the old mode, and a watch still believing shuffle was off went on predicting
     * the next track from a queue order the player had already abandoned.
     *
     * Shuffle also rewrites the order of the queue itself in most players, so it republishes the
     * queue as well.
     */
    private val compatModeCallback = object : MediaControllerCompat.Callback() {
        override fun onShuffleModeChanged(shuffleMode: Int) {
            buildMusicStateAndTransmit(currentMediaController, "shuffle mode changed")
            scheduleQueueRefresh()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            buildMusicStateAndTransmit(currentMediaController, "repeat mode changed")
        }
    }

    private var startedFromWatch = false

    // Reference-keyed cache of the last art serialized for the watch. State-only changes
    // (volume, seek, play/pause) reuse the bytes instead of re-encoding the same cover on
    // every transmit.
    private var lastSerializedArtSource: Bitmap? = null
    private var lastSerializedArt: ByteArray? = null

    /** The covers recently encoded for the watch, so the copy sent ahead for a track and the copy
     *  sent when it starts playing are one set of bytes - see [WatchCoverLedger]. */
    private val watchCovers = WatchCoverLedger()
    private var lastSourceIconPackage: String? = null
    private var lastSourceIconBytes: ByteArray? = null
    /** Whether [lastSourceIconBytes] came from the notification (tintable template) or the
     *  launcher (full-colour artwork). Mirrored to the watch as MusicState.sourceIconTemplate. */
    private var lastSourceIconIsTemplate = false
    /** Last icon actually transmitted, so a late-arriving notification glyph defeats the
     *  state dedupe the way changed album art does. */
    private var previousSourceIconBytes: ByteArray? = null
    /** Whether the current package has already had one state update pass without its media
     *  notification. Gates the launcher fallback so it never flashes ahead of the real glyph. */
    private var sourceIconAwaitedOnce = false

    /**
     * The looked-up picture currently on the wrist, and the lookup it belongs to.
     *
     * Held here rather than resolved inside [transmitToWear] because the lookup is a *network*
     * round trip on this device (see [OnlineArtworkFetcher]) and a transmit must never wait on
     * one - the state carrying the new track's title would arrive behind it. The key is kept
     * alongside so a stale picture can be recognised as belonging to the previous track: a
     * transmit that fired while the fetch was still out would otherwise attach the last record's
     * artwork to this one, which is the failure mode worse than showing none.
     */
    private var backdropArtBytes: ByteArray? = null
    private var backdropArtKey: String = ""

    /** Set while a lookup for [backdropArtKey] is outstanding, mirrored to the watch as
     *  MusicState.backdropArtPending so the face holds what it has instead of blanking. */
    private var backdropArtPending = false

    /** Last backdrop picture actually transmitted, so one that arrives late defeats the state
     *  dedupe the way a late notification glyph does. */
    private var previousBackdropArtBytes: ByteArray? = null

    // One logical revision belongs to the snapshot, across both transports and both art phases.
    // Cancelling preparation cannot retract a submitted Play Services Task, so puts also share
    // a lock that stays held until that Task actually completes.
    private var transmitSequence = 0L
    private var musicTransmitJob: Job? = null
    private var musicMessageJob: Job? = null

    /** How often the state may go out - see [MusicTransmitPacer]. */
    private val transmitPacer = MusicTransmitPacer()

    /**
     * The re-read a paced state is waiting for. One at a time: it reads the session afresh, so a
     * later state that also had to wait is covered by it. [pacedTransmitAtMs] is 0 when none is
     * scheduled, and is on the elapsedRealtime clock.
     */
    private val pacedTransmitHandler = Handler(Looper.getMainLooper())
    private var pacedTransmitAtMs = 0L
    private var pacedTransmitTrigger = ""
    private val pacedTransmit = Runnable {
        pacedTransmitAtMs = 0L
        buildMusicStateAndTransmit(currentMediaController, "paced (last: $pacedTransmitTrigger)")
    }

    /** What asked for each recent transmission, oldest first, for the over-budget warning. */
    private val recentTransmitTriggers = ArrayDeque<String>()
    private var lastPacingWarningMs = 0L

    // Cache of the last album art decoded from a content URI, keyed by the URI string. Apps
    // that publish art as a URI would otherwise get a fresh Bitmap object on every state
    // callback, defeating the reference-identity "did the art change" check below.
    private var lastArtUriString: String? = null
    private var lastArtUriBitmap: Bitmap? = null

    private var lastTrackArtist = ""
    private var lastTrackTitle = ""

    /** Most recently played tracks, newest first. Used as a fallback when [MediaController.getQueue] is unavailable.
     *  Persisted via [TrackHistoryStorage] so it survives this service being torn down and recreated. */
    val recentTrackHistory = ArrayDeque<TrackHistoryEntry>()

    /**
     * A queue together with the session that published it.
     *
     * The pairing is the point: a `queueId` is an index into one specific session's queue and means
     * nothing to any other session, so whoever acts on a queue entry has to send the command back
     * to the same controller the entry came from.
     */
    data class QueueSource(
            val controller: MediaController,
            val items: List<android.media.session.MediaSession.QueueItem>
    )

    /**
     * The playing app's queue and its owning session, or null when the app genuinely publishes none
     * (the caller then falls back to [recentTrackHistory]).
     *
     * Prefers the tracked controller's own queue and only then looks at the app's other live
     * sessions - see [ActiveMediaSessionProvider.siblingQueueSourceForPackage] for why an app can
     * have a queue on a session that is not the one playing.
     */
    fun resolveQueueSource(): QueueSource? {
        val controller = currentMediaController ?: return null
        controller.queue?.takeIf { it.isNotEmpty() }?.let { return QueueSource(controller, it) }
        return mediaSessionProvider.siblingQueueSourceForPackage(controller.packageName, controller)
    }

    /** [resolveQueueSource] for callers that only render the entries. */
    fun resolvePlaybackQueue(): List<android.media.session.MediaSession.QueueItem>? =
            resolveQueueSource()?.items

    private var currentVolume = 0

    /** Resolving and sending the neighbouring covers - see [publishAdjacentTrackArtwork].
     *  Cancelled on each track change so a burst of skips cannot leave several of them racing. */
    private var adjacentArtworkJob: Job? = null

    /** The pair [publishAdjacentTrackArtwork] last sent covers for, so an unrelated state change
     *  does not re-send the same bytes. */
    private var lastPublishedAdjacentKey: String? = null

    @SuppressLint("LaunchActivityFromNotification")
    override fun onCreate() {
        super.onCreate()
        // The system ends the app when a started service takes some seconds to show this. What
        // follows reads files and asks other processes, which a cold phone can take long over.
        postForegroundNotification()
        WatchCommandDelivery.beginStartup(watchCommandReceiver)

        AndroidInjection.inject(this)
        actionHandlers = musicServiceComponentFactory.build(this).getActionHandlers()

        recentTrackHistory.addAll(TrackHistoryStorage.load(this))
        scheduleRecentTracksPublication()

        // This service starts whenever media plays, making it the app's most reliable
        // background heartbeat for the sideload update check (throttled to once a day inside).
        lifecycleScope.launch {
            UpdateGateway.maybeCheckInBackground(this@MusicService)
        }

        messageClient = Wearable.getMessageClient(applicationContext)
        dataClient = Wearable.getDataClient(applicationContext)
        PlaylistShortcutStorage.syncToWatch(this)

        preferences = PreferenceManager.getDefaultSharedPreferences(this)
        preferences.registerOnSharedPreferenceChangeListener(quickActionsPreferenceChanged)

        MediaNotificationActions.addListener(notificationActionsChanged)
        AppGlyphStore.addListener(appGlyphLearned)
        // Catches up on glyphs learned while this service was down - see needsRetransmit.
        if (AppGlyphStore.needsRetransmit(this)) {
            queueRefreshHandler.post { retransmitConfigsForGlyphs() }
        }
        fetchMissingCollectionArtwork()
        republishBundledCovers()
        refreshPlayerIconActions()
        GlobalButtonConfig.playingConfigSaved.observe(this) { refreshPlayerIconActions() }
        GlobalButtonConfig.stoppedConfigSaved.observe(this) { refreshPlayerIconActions() }
        NotificationService.updateQuickActionsBinding(this)

        try {
            messageClient.addListener(this, Uri.parse(CommPaths.MESSAGES_PREFIX), MessageClient.FILTER_PREFIX)
            messageClient.addListener(watchVisibilityListener,
                    Uri.parse("wear://*${CommPaths.MESSAGE_WATCH_VISIBILITY}"),
                    MessageClient.FILTER_LITERAL)
        } catch (e: Exception) {
            Timber.w(e, "Failed to register Wearable message client listener")
        }

        mediaSessionProvider = ActiveMediaSessionProvider(this)
        mediaSessionProvider.observe(this, mediaCallback)

        watchInfoProvider.observe(this, EmptyObserver<WatchInfoWithIcons>())

        applyNotificationPopupObserver()

        // Once per service, here, and deliberately not inside promoteToForeground(): that runs on
        // every onStartCommand too, and the content service neither deduplicates a registration
        // nor removes more than one per unregister. Registered there, each start added another
        // entry that onDestroy's single unregister left behind - so every system-setting change
        // fired this N times while the service lived, and afterwards kept calling into the
        // process through the dead entries for as long as it survived.
        contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, volumeContentObserver)
        // Beside it and for the same reason - once per service.
        androidx.core.content.ContextCompat.registerReceiver(this, interruptionFilterReceiver,
                android.content.IntentFilter(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED),
                androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED)

        if (!promoteToForeground()) {
            return
        }

        runningService = WeakReference(this)
        lifecycleScope.launch {
            // The media-session LiveData activates at STARTED. Draining during onCreate would
            // consume a cold-start transport command while currentMediaController is still null.
            lifecycle.withStarted { WatchCommandDelivery.attach(watchCommandReceiver) }
        }
        Timber.d("Service started")
    }


    /** Each startForegroundService call needs an answer, even if playback has not started yet. */
    private fun promoteToForeground(): Boolean {
        if (notificationLifetime.start(notificationState?.playing == true)) return true
        stopSelf()
        return false
    }

    /** A refused *resume* has no start deadline. The existing watch connection can still work. */
    private fun postForegroundNotification(): Boolean {
        val content = currentNotificationContent()
        try {
            ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID_PERSISTENT,
                    buildPersistentNotification(content),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } catch (e: IllegalStateException) {
            Timber.w(e, "Could not promote MusicService to foreground")
            return false
        }
        shownNotificationContent = content
        shownNotificationCover = coverFor(content)
        return true
    }

    /**
     * The persistent notification for [content]. Its pending intents are the same on every build
     * (FLAG_UPDATE_CURRENT), so building it again changes only what it says.
     */
    private fun buildPersistentNotification(content: PersistentNotificationContent): Notification {
        val stopSelfIntent = Intent(this, MusicService::class.java)
        stopSelfIntent.action = ACTION_STOP_SELF

        val stopSelfPendingIntent = PendingIntent.getService(this,
                STOP_SELF_PENDING_INTENT_REQUEST_CODE,
                stopSelfIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val forceStopIntent = Intent(this, MusicService::class.java)
        forceStopIntent.action = ACTION_FORCE_STOP
        val forceStopPendingIntent = PendingIntent.getService(this,
                FORCE_STOP_PENDING_INTENT_REQUEST_CODE,
                forceStopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        // Tapping the notification opens the app, as a notification does everywhere else. It used
        // to stop the service - one accidental tap on the body ended the controls - and the "Stop"
        // button below already says that explicitly. Android shows at most three action buttons,
        // so the body is "Open", which is what leaves room for the queue button beside Stop and
        // Force stop. (The third slot held a theme window in 4.4; it gave way to the queue, and
        // themes are on the Watch tab's Home.)
        val openAppPendingIntent = PendingIntent.getActivity(this,
                OPEN_APP_PENDING_INTENT_REQUEST_CODE,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        // A window of its own over whatever is on screen, not the app: the point of the button is
        // to see what is coming without leaving what is in front. A task of its own and a fresh
        // instance every time, so a stale window never comes back.
        val queuePendingIntent = PendingIntent.getActivity(this,
                QUEUE_PENDING_INTENT_REQUEST_CODE,
                Intent(this, PlaybackQueueActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        ensurePlaybackChannel(this)

        // What the shade says: the track playing on the title line, and the track after it on the
        // line beneath (or the artist, when there is no next track). Expanded, the artist and the
        // next track with its artist, so nothing is lost to the one collapsed line.
        val playing = content.playing
        val upNext = content.upNext
        val upNextLine = upNext?.let { getString(R.string.notification_up_next, it.title) }
        val upNextWithArtist = upNext?.let { track ->
            val line = getString(R.string.notification_up_next, track.title)
            track.artist?.let { "$line · $it" } ?: line
        }
        val expandedText = listOfNotNull(playing?.artist, upNextWithArtist).joinToString("\n")

        val notificationBuilder = NotificationCompat.Builder(this, KEY_NOTIFICATION_CHANNEL)
                .setContentTitle(playing?.title ?: getString(commonR.string.music_control_active))
                .setContentText(upNextLine ?: playing?.artist)
                // "Track 15 of 25" beside the app name on the top line.
                .setSubText(content.spot?.let {
                    getString(R.string.notification_queue_position, it.number, it.total)
                })
                .setContentIntent(openAppPendingIntent)
                .addAction(R.drawable.ic_queue_music,
                        getString(R.string.quick_tool_queue), queuePendingIntent)
                // "Stop" ends the service; "force stop" additionally unbinds the notification
                // listener and kills the process outright.
                .addAction(R.drawable.ic_nav_stopped,
                        getString(R.string.notification_action_stop), stopSelfPendingIntent)
                .addAction(R.drawable.ic_music_off,
                        getString(R.string.notification_action_force_stop), forceStopPendingIntent)
                // ic_notification_brand, not ic_app_brand: same logo, but re-padded to the
                // standard notification-glyph fill - the raw brand asset has so much built-in
                // padding it rendered visibly smaller than other apps' status icons.
                .setSmallIcon(R.drawable.ic_notification_brand)
                // Brand accent instead of the system default grey - matches the color used
                // everywhere else outside MainActivity (SvtfsAccent is the single source of truth
                // there too), rather than mixing in a separate hardcoded value here.
                .setColor(SvtfsAccent.resolve(this))
                // The time it was posted says nothing about a line that is rewritten on each track.
                .setShowWhen(false)
                // Every track change updates this notification, and an update must never sound.
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setLocalOnly(true)
                // The lock screen gets the generic line, as a notification's private content does.
                .setPublicVersion(NotificationCompat.Builder(this, KEY_NOTIFICATION_CHANNEL)
                        .setContentTitle(getString(commonR.string.music_control_active))
                        .setSmallIcon(R.drawable.ic_notification_brand)
                        .setColor(SvtfsAccent.resolve(this))
                        .build())

        if (expandedText.isNotEmpty()) {
            notificationBuilder.setStyle(NotificationCompat.BigTextStyle().bigText(expandedText))
        }

        // The cover of the track that comes next, as a plain disc beside the text - only while the
        // "up next" line is shown, so it always pictures the track that line names. The lock
        // screen's public version above carries none of it.
        coverFor(content)?.let { notificationBuilder.setLargeIcon(it) }

        // This is still needed for Pre-O versions, so it must be used, even if it is deprecated.
        @Suppress("DEPRECATION")
        notificationBuilder.priority = Notification.PRIORITY_MIN

        return notificationBuilder.build()
    }

    /**
     * What the persistent notification should say now: the playing track, and the next one from the
     * queue when that can be relied on. The rules are in [PersistentNotificationContent.compose].
     */
    private fun currentNotificationContent(): PersistentNotificationContent {
        val state = notificationState
        return PersistentNotificationContent.compose(
                playingTitle = state?.title,
                playingArtist = state?.artist,
                reading = upNextReading,
                shuffleOn = state?.shuffleEnabled == true,
                repeatsOneTrack = state?.repeatMode == repeatModeCode(PlaybackStateCompat.REPEAT_MODE_ONE),
                place = queuePlace)
    }

    /**
     * Posts the notification again when what it says has changed. Does nothing before the service has
     * been promoted or after the notification has been taken down, so a state that lands during Stop
     * cannot bring the notification back for a service that is going away.
     */
    private fun refreshPersistentNotification() {
        if (!notificationLifetime.visible) return
        val content = currentNotificationContent()
        if (content == shownNotificationContent && coverFor(content) === shownNotificationCover) return
        postForegroundNotification()
    }

    /**
     * Reads the queue's next track for the persistent notification. It runs behind the queue refresh's
     * debounce, for the reason that refresh documents: it has to see the position the player has
     * settled on.
     *
     * It is read whatever the shuffle or repeat state, and [PersistentNotificationContent.compose]
     * decides whether to show it, so turning shuffle off reveals the next track at once instead of
     * waiting for the following track change.
     */
    private fun refreshUpNextForNotification(
            queue: List<android.media.session.MediaSession.QueueItem>?,
            active: Int,
            playingTitle: String?
    ) {
        upNextReading = null
        queuePlace = null
        var nextDescription: android.media.MediaDescription? = null
        if (queue != null) {
            queuePlace = QueuePlace.of(
                    playingTitle = playingTitle,
                    index = active,
                    size = queue.size)
            val next = if (active >= 0) queue.getOrNull(active + 1)?.description else null
            if (next != null) {
                upNextReading = UpNextReading.of(
                        playingTitle = playingTitle,
                        nextTitle = next.title?.toString(),
                        nextArtist = next.subtitle?.toString())
                nextDescription = next
            }
        }
        refreshPersistentNotification()
        refreshUpNextCover(upNextReading?.next, nextDescription)
    }

    /** The round cover for [content]'s "up next" track, when one has been resolved for it. */
    private fun coverFor(content: PersistentNotificationContent): Bitmap? {
        val next = content.upNext ?: return null
        return upNextCover?.takeIf { it.first == next }?.second
    }

    /**
     * Resolves the cover of [track] (the queue's next entry, [description]) for the notification's
     * large icon, then posts the notification again.
     *
     * It is resolved at the size the neighbouring covers are resolved at for the watch
     * ([encodeAdjacentCover]), on purpose: a streaming app's cover is an address whose size is
     * written into it before it is fetched, so the same size finds the copy already downloaded for
     * the watch instead of fetching a second one. Only then is it cut down to the icon.
     */
    private fun refreshUpNextCover(track: NotificationTrack?, description: android.media.MediaDescription?) {
        if (track == null || description == null) {
            upNextCoverJob?.cancel()
            return
        }
        if (upNextCover?.first == track) return
        upNextCoverJob?.cancel()
        upNextCoverJob = lifecycleScope.launch {
            try {
                val targetPx = watchInfoProvider.value?.watchInfo?.displayWidth
                        ?.takeIf { it > 0 }
                        ?: QueueArtworkResolver.DEFAULT_TARGET_PX
                val cover = withTimeoutOrNull(ADJACENT_ARTWORK_RESOLVE_TIMEOUT_MS) {
                    QueueArtworkResolver.resolve(
                            this@MusicService,
                            description,
                            QueueArtworkResolver.remoteArtworkEnabled(this@MusicService),
                            targetPx = targetPx)
                }
                // The platform scales a large icon down to its own size when the notification is
                // posted (97px on a Pixel 3, Android 10), so anything bigger is wasted.
                val iconPx = resources.getDimensionPixelSize(android.R.dimen.notification_large_icon_width)
                val round = cover?.let {
                    withContext(Dispatchers.Default) { NotificationCover.circular(it, iconPx) }
                }
                upNextCover = track to round
                refreshPersistentNotification()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Decoration: a cover that cannot be had must never take the notification down.
                Timber.w(e, "Could not resolve the next track's cover for the notification")
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action

        // The two stop actions are handled before promoteToForeground(), and that order is the
        // point: promoting re-posts the very notification the user just tapped Stop on, so the
        // entry visibly blinks back into the shade and only leaves once the service finishes
        // tearing down (or, for Force stop, once the process dies). Taking it down first makes the
        // tap read the way it should - the notification goes, then the app does.
        //
        // Skipping the promotion is safe for exactly these two and nothing else: they arrive only
        // from this notification's own PendingIntents, which are plain startService calls and only
        // reachable while the notification - and therefore the foreground service - already exists.
        // There is no outstanding startForegroundService() contract for them to answer, and
        // stopSelf() below satisfies the start-timeout contract anyway.
        if (action == ACTION_STOP_SELF || action == ACTION_FORCE_STOP) {
            // The watch is a separate app on a separate device and nothing else would ever tell it.
            // Both taps mean "stop the app", and until now they stopped only the phone half, which
            // left the watch holding an ongoing-activity chip and a proxy media session pointing at
            // a service that no longer existed. Sent before the teardown below because Force stop
            // kills this process outright.
            val watchNotified = notifyWatchOfShutdown(force = action == ACTION_FORCE_STOP)
            notificationLifetime.stop()
            if (action == ACTION_FORCE_STOP) {
                // "Force stop" ends the whole app, not just this service. Unbind the notification
                // listener first so the system doesn't restart the process for it right away
                // (it stays unbound until reboot or a listener-access toggle).
                try {
                    NotificationService.requestUnbindNow()
                } catch (e: RuntimeException) {
                    Timber.w(e, "Listener unbind failed")
                }
                stopSelf()
                // Kill once the watch has actually been told, rather than on a fixed delay: a
                // Bluetooth hand-off regularly takes longer than the 500 ms that used to be
                // allowed, and this process dying is what cancels the send. The unconditional
                // backstop is what keeps that from turning into "Force stop sometimes doesn't
                // stop" when the watch is unreachable and the send never completes at all.
                val kill = Runnable {
                    android.os.Process.killProcess(android.os.Process.myPid())
                }
                val handler = Handler(Looper.getMainLooper())
                SHUTDOWN_SCOPE.launch {
                    watchNotified.join()
                    handler.removeCallbacks(kill)
                    handler.postDelayed(kill, FORCE_STOP_KILL_DELAY_MS)
                }
                handler.postDelayed(kill, FORCE_STOP_KILL_MAX_DELAY_MS)
            } else {
                // Ordinary "Stop". onDestroy would clear the notification too, but only whenever
                // teardown actually runs; doing it here means the shade is clear on the tap.
                stopSelf()
            }
            return Service.START_NOT_STICKY
        }

        // Before any branch below, because several of them call stopSelf(). A start delivered by
        // startForegroundService() must be answered with startForeground() even when the answer is
        // "and now stop" - otherwise the process is killed for missing the deadline, which is
        // exactly the crash this guards. onCreate only covers the run that created the service.
        if (!promoteToForeground()) return Service.START_NOT_STICKY

        if (action == ACTION_START_FROM_WATCH) {
            startedFromWatch = true
        } else if (!startedFromWatch) {
            // A stale start or sticky restart cannot take down a newer watch start.
            stopSelf(startId)
            return Service.START_NOT_STICKY
        }

        super.onStartCommand(intent, flags, startId)
        // Not sticky: a sticky restart arrives with a null intent and stops itself just above,
        // so all it ever did was restart the process and flash the notification.
        return Service.START_NOT_STICKY
    }

    /**
     * Tells the watch to shut down too, returning the job so "Force stop" can wait for it.
     *
     * Deliberately **not** on [lifecycleScope]. Both callers call `stopSelf()` immediately after,
     * and that scope is cancelled at `onDestroy` - which lands within milliseconds and would
     * routinely cancel the very send this exists to make. [SHUTDOWN_SCOPE] is process-scoped, so
     * the only thing that can cut it short is the process itself going away, which for Force stop
     * is precisely the event being waited on.
     */
    private fun notifyWatchOfShutdown(force: Boolean): Job {
        val path = if (force) {
            CommPaths.MESSAGE_FORCE_STOP_WATCH_APP
        } else {
            CommPaths.MESSAGE_STOP_WATCH_APP
        }
        return SHUTDOWN_SCOPE.launch {
            try {
                Wearable.getMessageClient(applicationContext).sendMessageToNearestClient(
                        Wearable.getNodeClient(applicationContext), path)
            } catch (e: Exception) {
                // No watch paired, out of range, or Play Services unavailable. Nothing to recover:
                // the phone half stops regardless, which is what the user actually tapped.
                Timber.w(e, "Could not tell the watch to stop")
            }
        }
    }

    /** Keep the separate notification-access prompt until access is actually granted. */
    private fun removeServiceNotifications() {
        shownNotificationContent = null
        shownNotificationCover = null
        try {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            NotificationManagerCompat.from(this).cancel(NOTIFICATION_ID_PERSISTENT)
        } catch (e: Exception) {
            Timber.w(e, "Failed to remove service notifications")
        }
    }

    override fun onDestroy() {
        WatchCommandDelivery.detach(watchCommandReceiver)
        Timber.d("Service stopped")

        // The ordinary stop path ("Stop", an idle timeout, the system reclaiming us) goes through
        // here rather than through the force-stop branch, and gets the same guarantee: nothing this
        // service posted is left in the shade once it is gone.
        notificationLifetime.stop()
        audioOutputs.close()

        try {
            messageClient.removeListener(this)
            messageClient.removeListener(watchVisibilityListener)
            watchScreenOpen = false
        } catch (e: Exception) {
            Timber.w(e, "Failed to remove Wearable message client listener")
        }

        queueRefreshHandler.removeCallbacksAndMessages(null)
        // A timer with no service to act on it would fire into nothing.
        sleepTimer.release()
        asleepTimer.release()
        longContent.stopFollowing()
        trackHistorySaveHandler.removeCallbacks(saveTrackHistory)
        liveRecheckHandler.removeCallbacks(liveRecheck)
        liveRecheckHandler.removeCallbacks(playerIconRecheck)
        persistTrackHistory()
        MediaNotificationActions.removeListener(notificationActionsChanged)
        NotificationService.setPlayerIconsNeeded(this, false)
        AppGlyphStore.removeListener(appGlyphLearned)
        compatController?.unregisterCallback(compatModeCallback)
        preferences.unregisterOnSharedPreferenceChangeListener(quickActionsPreferenceChanged)
        contentResolver.unregisterContentObserver(volumeContentObserver)
        try {
            unregisterReceiver(interruptionFilterReceiver)
        } catch (e: IllegalArgumentException) {
            // onCreate returned before registering it.
        }
        volumeCheckHandler.removeCallbacksAndMessages(null)
        transportCheckHandler.removeCallbacksAndMessages(null)
        stateRefreshHandler.removeCallbacksAndMessages(null)
        likeCheckHandler.removeCallbacksAndMessages(null)
        recentTracksHandler.removeCallbacks(publishRecentTracks)
        cancelPacedTransmit()

        if (runningService?.get() === this) runningService = null

        super.onDestroy()
    }

    private val mediaCallback = Observer<Resource<MediaController>?> {
        val trigger = "session provider: ${mediaSessionProvider.lastReportReason}"
        when {
            it == null -> {
                currentMediaController = null
                buildMusicStateAndTransmit(null, trigger)
            }
            it.status == Resource.Status.ERROR -> {
                currentMediaController = null
                notificationState = null
                notificationLifetime.playbackChanged(false)
                longContent.stopFollowing()
                refreshPersistentNotification()
                transmitError(it.message ?: "")

                if (it.message == getString(R.string.error_notification_access)) {
                    showNotificationServiceErrorNotification()
                }
            }
            else -> {
                currentMediaController = it.data
                buildMusicStateAndTransmit(currentMediaController, trigger)
            }
        }
    }

    private val notificationCallback = Observer<ReceivedNotification?> {
        if (it == null) {
            return@Observer
        }

        val putDataRequest = PutDataRequest.create(CommPaths.DATA_NOTIFICATION)

        val protoNotification = com.svartifoss.snfell.proto.Notification.newBuilder()
                .setTitle(it.title.trim())
                .setDescription(it.description.trim())
                .setTime(System.currentTimeMillis().toInt())
                .build()

        it.imageDataPng?.let { imageData ->
            val albumArtAsset = Asset.createFromBytes(imageData)
            putDataRequest.putAsset(CommPaths.ASSET_NOTIFICATION_BACKGROUND, albumArtAsset)
        }

        putDataRequest.data = protoNotification.toByteArray()
        putDataRequest.setUrgent()

        lifecycleScope.launchWithPlayServicesErrorHandling(this) {
            dataClient.putDataItem(putDataRequest).await()
        }
    }

    private fun updateVolume(newVolume: Float) {
        val previousMediaController = currentMediaController ?: return

        val newAbsoluteVolume = TransportCommands.absoluteVolume(previousMediaController, newVolume)
        currentVolume = newAbsoluteVolume
        previousMediaController.setVolumeTo(newAbsoluteVolume, 0)
        checkVolumeLanded(previousMediaController, newAbsoluteVolume)
    }

    /** Applies one native session step so commands from stale, repeatable surfaces stay additive. */
    private fun adjustVolume(direction: Int) {
        if (direction != AudioManager.ADJUST_LOWER && direction != AudioManager.ADJUST_RAISE) return
        val controller = currentMediaController ?: return
        val before = controller.playbackInfo?.currentVolume
        controller.adjustVolume(direction, 0)
        if (direction == AudioManager.ADJUST_RAISE && before != null) {
            checkVolumeLanded(controller, before + 1)
        } else {
            safeVolumeHeldAt = null
        }
    }

    /**
     * The volume a command asked for and the phone held back at the hearing-safety limit, or null.
     *
     * Android caps media volume through headphones until the person confirms a louder level *on
     * the phone*, and a command sent with no UI flag - every one this app sends - is held there in
     * silence: no dialog, nothing on the watch, a volume control that simply stops rising. There is
     * no API that reports the limit, so it is inferred from its effect - see [checkVolumeLanded].
     */
    private var safeVolumeHeldAt: Int? = null
    private val volumeCheckHandler = Handler(Looper.getMainLooper())

    /**
     * Reads back, a moment after a volume command, whether it landed - and if more was asked for
     * than applied with headphones as the output, records the hold so the watch can say why the
     * volume will go no higher. A later command that lands, or one asking for less, clears it.
     *
     * Whatever kept it from landing, the watch has drawn the level it asked for by then. Nothing
     * has changed here since the last state, so only forgetting that one sends the correction.
     */
    private fun checkVolumeLanded(controller: MediaController, requested: Int) {
        volumeCheckHandler.removeCallbacksAndMessages(null)
        volumeCheckHandler.postDelayed({
            if (controller != currentMediaController) return@postDelayed
            val info = controller.playbackInfo ?: return@postDelayed
            val asked = requested.coerceAtMost(info.maxVolume)
            val applied = info.currentVolume
            val held = info.playbackType == MediaController.PlaybackInfo.PLAYBACK_TYPE_LOCAL &&
                    PhoneAudioBlock.heldBySafetyLimit(
                            requested = asked,
                            applied = applied,
                            headphonesOutput = headphonesAreOutput())
            val wasHeld = safeVolumeHeldAt != null
            safeVolumeHeldAt = if (held) requested else null
            if (held != wasHeld || applied != asked) {
                Timber.i("Volume %d of %d asked for, %d applied: %s", requested, info.maxVolume, applied,
                        if (held) "held by the hearing-safety limit"
                        else if (applied != asked) "not taken" else "landed")
                if (applied != asked) previousMusicState = null
                buildMusicStateAndTransmit(currentMediaController, "volume check")
            }
        }, VOLUME_LANDED_CHECK_MS)
    }

    /** Whether the phone's audio goes to headphones - the only output the safety limit covers. */
    private fun headphonesAreOutput(): Boolean {
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        val headphoneTypes = buildSet {
            add(android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET)
            add(android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES)
            add(android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                add(android.media.AudioDeviceInfo.TYPE_USB_HEADSET)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(android.media.AudioDeviceInfo.TYPE_BLE_HEADSET)
            }
        }
        return try {
            audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { it.type in headphoneTypes }
        } catch (e: RuntimeException) {
            false
        }
    }

    /**
     * Whether Do Not Disturb is silencing media right now.
     *
     * Total silence always does. Priority mode does when its policy leaves media out, which the
     * policy can only say from Android 9 - before that, priority mode let media through. "Alarms
     * only" lets media through on every version this app runs on. The policy read is guarded: it
     * needs no permission on the versions tested, but a refusal must not take the state down with
     * it, and an unreadable policy is reported as not silencing - a wrong warning is worse than
     * none.
     */
    private fun dndSilencesMedia(): Boolean {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return false
        return when (notificationManager.currentInterruptionFilter) {
            NotificationManager.INTERRUPTION_FILTER_NONE -> true
            NotificationManager.INTERRUPTION_FILTER_PRIORITY ->
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && try {
                    (notificationManager.notificationPolicy.priorityCategories and
                            NotificationManager.Policy.PRIORITY_CATEGORY_MEDIA) == 0
                } catch (e: RuntimeException) {
                    false
                }
            else -> false
        }
    }

    /** What may be keeping [controller]'s playback from being heard - see [PhoneAudioBlock]. */
    private fun phoneAudioBlock(info: MediaController.PlaybackInfo?): PhoneAudioBlock {
        val local = info == null || info.playbackType == MediaController.PlaybackInfo.PLAYBACK_TYPE_LOCAL
        if (!local) return PhoneAudioBlock.NONE
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                ?: return PhoneAudioBlock.NONE
        val held = safeVolumeHeldAt?.let { requested ->
            headphonesAreOutput() && (info?.currentVolume ?: 0) < requested
        } == true
        return PhoneAudioBlock.resolve(
                localPlayback = true,
                dndSilencesMedia = dndSilencesMedia(),
                streamMuted = audioManager.isStreamMute(AudioManager.STREAM_MUSIC),
                streamVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC),
                safeVolumeHeld = held)
    }

    /** Do Not Disturb has no other way to reach the watch: nothing about playback changes with it. */
    private val interruptionFilterReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val controller = currentMediaController ?: return
            if (phoneAudioBlock(controller.playbackInfo).code != previousMusicState?.audioBlock) {
                buildMusicStateAndTransmit(controller, "Do Not Disturb changed")
            }
        }
    }

    private fun seekTo(positionMs: Long) {
        val controller = currentMediaController ?: return
        issueSeek(controller, positionMs)
    }

    /**
     * Seeks [controller] to [targetMs] - every seek this service makes goes through here.
     *
     * Two things happen beside the command itself, and both are about the moment between the
     * command and the player's answer. Players answer a seek by publishing a new state, and not all
     * of them do it at once: some publish on a cadence of their own, seconds apart. Until then the
     * player's last sample still describes the position *before* the seek, so anything reported in
     * between - a playback-sync reply, a state rebuilt for some unrelated reason - would put the
     * watch back on the old position, after it had already drawn the new one on the press. Hence
     * [pendingSeek], which [PlaybackPositionEstimate.reportableSample] reports instead until the
     * player says anything newer.
     *
     * And the watch is told now rather than when the player gets round to it. A current watch has
     * already drawn the seek it asked for and receives this as a confirmation; everything else that
     * seeks - the Tile, the watch's system media controls, an older watch - had no other way to see
     * the new position before the player's answer.
     *
     * The time is taken *before* the command goes out, so that any sample the player publishes in
     * answer is at or after it.
     *
     * Both apply only to a session that advertises seeking. The command itself is sent regardless
     * - the bit is routinely missing from sessions that seek perfectly well, and an ignored seek is
     * a harmless no-op - but standing in for the player's answer is a bet that the seek will take,
     * and a session that does not claim to seek is the one most likely to ignore it, leaving the
     * watch on a position the player never moved to until the stand-in expired. The watch withholds
     * its own drawing of the press for the same sessions (`MusicViewModel.applyOptimisticSeek`), so
     * the two agree.
     */
    fun issueSeek(controller: MediaController, targetMs: Long) {
        val target = targetMs.coerceAtLeast(0L)
        val advertisesSeek =
                ((controller.playbackState?.actions ?: 0L) and PlaybackState.ACTION_SEEK_TO) != 0L
        if (!advertisesSeek) {
            pendingSeek = null
            val issuedAt = android.os.SystemClock.elapsedRealtime()
            val positionBefore = livePositionMs(controller)
            controller.transportControls.seekTo(target)
            // Sent regardless (see above); checked afterwards, because a session that does not
            // claim seeking is the likeliest to ignore it, and the watch draws nothing for it.
            transportCheckHandler.removeCallbacksAndMessages(null)
            transportCheckHandler.postDelayed({
                if (controller != currentMediaController) return@postDelayed
                val elapsed = android.os.SystemClock.elapsedRealtime() - issuedAt
                val playing = controller.isPlaying()
                val speed = controller.playbackState?.playbackSpeed?.takeIf { it > 0f } ?: 1f
                val expected = positionBefore?.let {
                    if (playing) it + (elapsed * speed).toLong() else it
                }
                if (TransportRefusal.seekRefused(false, target, expected, livePositionMs(controller))) {
                    reportRefused(TransportRefusal.SEEK, controller)
                }
            }, TransportRefusal.VERIFY_MS)
            return
        }

        pendingSeek = PlaybackPositionEstimate.PendingSeek(
                targetMs = target, issuedAtRealtimeMs = android.os.SystemClock.elapsedRealtime())
        pendingSeekSession = controller.sessionToken
        pendingSeekTrackKey = trackKeyOf(controller.metadata)
        controller.transportControls.seekTo(target)

        if (controller.sessionToken == currentMediaController?.sessionToken) {
            buildMusicStateAndTransmit(currentMediaController, "seek issued")
        }
    }

    /**
     * Where playback is *now*, by this device's clock.
     *
     * Measured from the state [positionStateOf] picks and extrapolated from its timestamp exactly
     * as the watch extrapolates the position it draws, so a relative seek lands relative to what
     * the wrist shows. Players publish on events, not continuously, so the raw sample can be
     * minutes old; for most sessions the reading is already brought up to date by the session
     * service and this adds nothing.
     *
     * Null when the position cannot be known (see [positionStateOf]), which is not zero. A live
     * stream's reading comes back as 0, and a seek measured from it went to the start of the
     * stream - "back 10 seconds" restarted it and "forward 10 seconds" landed at 0:10. An earlier
     * fix blamed a stale sample and extrapolated the reading, which changed nothing because the
     * reading was capped, not stale.
     */
    private fun livePositionMs(controller: MediaController): Long? {
        val playbackState = controller.playbackState ?: return null
        val now = android.os.SystemClock.elapsedRealtime()
        val meta = controller.metadata
        val sample = positionSampleFor(controller, playbackState, meta, now) ?: return null
        return PlaybackPositionEstimate.positionAtMs(
                positionMs = sample.positionMs,
                durationMs = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L,
                playing = playbackState.isPlaying(),
                playbackSpeed = playbackState.playbackSpeed,
                elapsedSinceSampleMs = now - sample.sampledAtRealtimeMs)
    }

    /**
     * The position sample to report or extrapolate from - see
     * [PlaybackPositionEstimate.reportableSample] for the two corrections it applies - or null
     * when this session's position cannot be known right now (see [positionStateOf]).
     */
    private fun positionSampleFor(
            controller: MediaController,
            playbackState: PlaybackState,
            meta: MediaMetadata?,
            nowRealtimeMs: Long
    ): PlaybackPositionEstimate.PositionSample? {
        val measured = positionStateOf(controller, playbackState, meta) ?: return null
        return PlaybackPositionEstimate.reportableSample(
                positionMs = measured.position,
                sampleRealtimeMs = measured.lastPositionUpdateTime,
                trackFirstSeenRealtimeMs = trackFirstSeenRealtimeMs,
                pendingSeek = pendingSeekFor(controller, meta),
                nowRealtimeMs = nowRealtimeMs)
    }

    /**
     * The playback state to measure [controller]'s position from, or null when it has none.
     *
     * [reported] is `controller.playbackState`, and that is not what the player published: the
     * session service extrapolates a moving state to the moment of the call and caps it at the
     * metadata's duration, which a live stream publishes as 0 - so for one the position reads 0,
     * stamped now, however far into the stream the listener is. Such a session is measured from the
     * state its player last published (see [ActiveMediaSessionProvider.publishedPlaybackState]),
     * which has the real position and the time it was real; the rest of the decision is
     * [PlaybackPositionEstimate.positionSourceFor], which is where the reasoning lives.
     */
    private fun positionStateOf(
            controller: MediaController,
            reported: PlaybackState,
            meta: MediaMetadata?
    ): PlaybackState? {
        val published = mediaSessionProvider.publishedPlaybackState(controller)
        return when (PlaybackPositionEstimate.positionSourceFor(
                frameworkExtrapolates = reported.state == PlaybackState.STATE_PLAYING ||
                        reported.state == PlaybackState.STATE_FAST_FORWARDING ||
                        reported.state == PlaybackState.STATE_REWINDING,
                durationPublished = meta?.containsKey(MediaMetadata.METADATA_KEY_DURATION) == true,
                publishedDurationMs = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L,
                publishedStateUsable = published != null &&
                        published.state == reported.state &&
                        published.playbackSpeed == reported.playbackSpeed)) {
            PlaybackPositionEstimate.PositionSource.FRAMEWORK -> reported
            PlaybackPositionEstimate.PositionSource.PUBLISHED -> published
            PlaybackPositionEstimate.PositionSource.UNKNOWN -> null
        }
    }

    /** [pendingSeek], only while [controller] is still the session and on the track it was made on. */
    private fun pendingSeekFor(controller: MediaController, meta: MediaMetadata?): PlaybackPositionEstimate.PendingSeek? {
        val seek = pendingSeek ?: return null
        if (pendingSeekSession != controller.sessionToken ||
                pendingSeekTrackKey != trackKeyOf(meta)) {
            return null
        }
        return seek
    }

    /** Artist and title only, the identity [lastSeenTrackKey] uses - see the note there on why the
     *  duration is left out. */
    private fun trackKeyOf(meta: MediaMetadata?): String =
            "${meta?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty()}|" +
                    meta?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()

    private fun durationOf(controller: MediaController): Long =
            controller.metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.takeIf { it > 0L } ?: 0L

    /**
     * What [state] says about the track, for the sleep timer and [longContent], or null when no
     * track is readable. The position is dated back by the state's own age, so the reading is
     * true at the moment it names - see [PlaybackReading.positionAt].
     */
    private fun playbackReadingOf(meta: MediaMetadata?, state: MusicState): PlaybackReading? {
        if (meta == null) return null
        val now = android.os.SystemClock.elapsedRealtime()
        return PlaybackReading(
                trackKey = trackKeyOf(meta),
                positionMs = state.positionMs,
                durationMs = state.durationMs,
                playing = state.playing,
                speed = state.playbackSpeed,
                atRealtimeMs = now - state.positionAgeMs.coerceAtLeast(0L),
                live = state.live)
    }

    /** What is being heard: the watch can control a paused player while another one plays. */
    private fun playingController(): MediaController? =
            currentMediaController?.takeIf { it.isPlaying() }
                    ?: mediaSessionProvider.takeIf { it.playsBehindChoice }
                            ?.openSessions()?.firstOrNull { it.isPlaying() }

    /** Pauses what is being heard. A session that is already paused is left alone. */
    private fun pausePlayback(why: String) {
        val controller = playingController()
        Timber.i("%s: %s", why, if (controller == null) "nothing is playing" else "pausing")
        controller?.transportControls?.pause()
    }

    private fun phoneIsInUse(): Boolean = getSystemService(PowerManager::class.java)?.isInteractive == true

    private fun onWearerAsleep(asleep: Boolean) {
        if (!asleep) {
            if (asleepTimer.isRunning) asleepTimer.set(0)
            return
        }
        val timerIsFading = sleepTimer.isRunning && sleepTimer.remainingMs() in 1..SleepFade.LENGTH_MS
        if (timerIsFading || phoneIsInUse() || playingController() == null) {
            Timber.i("The wearer seems asleep, but the music is left alone")
            return
        }
        asleepTimer.set(1)
    }

    private val phoneAudio by lazy { getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    /** Whether something plays through the phone's own volume. A speaker it casts to answers late,
     *  which the sleep timer would take for somebody turning the volume. */
    private fun soundIsOnThisPhone(): Boolean = playingController()?.playbackInfo?.playbackType ==
            MediaController.PlaybackInfo.PLAYBACK_TYPE_LOCAL

    /**
     * Tells the watch how long the sleep timer has left, as a duration: it counts down on its own
     * clock from here, so this goes out when the timer changes or is asked about and not every
     * minute. 0 means none is running - which is also what ending sends.
     */
    private fun sendSleepTimerState() {
        val payload = SleepTimerPolicy.encodeState(sleepTimer.remainingMs(), sleepTimer.atTrackEnd)
        lifecycleScope.launch {
            try {
                Wearable.getMessageClient(applicationContext).sendMessageToNearestClient(
                        Wearable.getNodeClient(applicationContext),
                        CommPaths.MESSAGE_SLEEP_TIMER_STATE,
                        payload)
            } catch (e: Exception) {
                // Out of range. The watch asks again when its panel next opens.
                Timber.w(e, "Could not send the sleep timer state")
            }
        }
    }

    /** The speed somebody chose on the watch, for what it controls. */
    fun setPlaybackSpeed(speed: Float) {
        val controller = currentMediaController ?: return
        longContent.speedChosen(controller.packageName, speed)
        applyPlaybackSpeed(controller, speed)
    }

    /**
     * Issued unconditionally, like every transport command here - a session that does not implement
     * ACTION_SET_PLAYBACK_SPEED reports the same speed back on its next state, which is a harmless
     * no-op rather than a reason to withhold the command.
     */
    private fun applyPlaybackSpeed(controller: MediaController, speed: Float) {
        try {
            // The framework method exists only from API 29 while this app supports API 23.
            // MediaControllerCompat carries the same command through its support protocol on older
            // phones, and sending needs no handshake (see applySessionShuffle).
            MediaControllerCompat(this, MediaSessionCompat.Token.fromToken(controller.sessionToken))
                    .transportControls.setPlaybackSpeed(speed)
        } catch (e: RuntimeException) {
            Timber.w(e, "Could not set the speed of %s", controller.packageName)
        }
    }

    /**
     * Seeks by [deltaMs] relative to the session's live position - see [livePositionMs].
     *
     * Every relative seek resolves here: the skip/reverse-by-seconds actions, the watch's progress
     * screen and the Tile. Senders like the Tile only hold a snapshot that may be many seconds
     * stale (30s refresh), so the phone - not the sender - resolves the actual target position.
     */
    fun seekRelative(deltaMs: Long) {
        val controller = currentMediaController ?: return
        val position = livePositionMs(controller)
        if (position == null) {
            // A seek measured from a position this device does not have is a seek to wherever the
            // arithmetic lands, and on a live stream that is the start of it - see positionStateOf.
            // Nothing happening is the better answer, and the watch's check after the press
            // corrects whatever it drew.
            Timber.w("Not seeking %d ms in %s: its position is not known yet",
                    deltaMs, controller.packageName)
            return
        }
        val target = PlaybackPositionEstimate.relativeSeekTargetMs(
                position, deltaMs, durationOf(controller))
        Timber.d("Seeking %s by %d ms, from %d to %d", controller.packageName, deltaMs, position, target)
        issueSeek(controller, target)
    }

    private var preMuteVolume = 0

    /** Toggles mute on the active media session, restoring the previous level when unmuting. */
    fun toggleMute() {
        val mediaController = currentMediaController ?: return
        val playbackInfo = mediaController.playbackInfo ?: return
        val maxVolume = playbackInfo.maxVolume

        if (playbackInfo.currentVolume > 0) {
            preMuteVolume = playbackInfo.currentVolume
            mediaController.setVolumeTo(0, 0)
        } else {
            val restored = if (preMuteVolume > 0) preMuteVolume else maxVolume / 2
            mediaController.setVolumeTo(restored, 0)
        }
    }

    private fun togglePlayPause() {
        val controller = currentMediaController
        if (controller != null) {
            // Shared with DirectTransportControl so a press does the same whichever carries it.
            TransportCommands.togglePlayPause(controller)
        } else {
            // Nothing is playing (the watch's "Nothing playing" screen): route a PLAY key through
            // the audio framework so the most recent media app resumes - the same thing the
            // phone's own play button or a Bluetooth remote does.
            resumeLastMediaSession()
        }
    }

    /** Resumes the last-active media session when there is no current one, by dispatching a media
     *  PLAY key through [AudioManager] (framework-routed to the most recent media app). */
    private fun resumeLastMediaSession() {
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY))
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY))
    }

    private fun usesSessionQuickActions(): Boolean =
            Preferences.getString(preferences, MiscPreferences.WEAR_QUICK_PANEL_SOURCE) == "session"

    /** Whether this controller's app has no other live session, which lets its media notification
     *  be taken for this session even when the two tokens do not compare equal - see
     *  [notificationMayBelongToSession][com.svartifoss.snfell.notifications.notificationMayBelongToSession]. */
    private fun MediaController.isOnlySessionOfItsPackage(): Boolean =
            mediaSessionProvider.isOnlySessionOfPackage(packageName)

    private fun customActionSemantic(action: PlaybackState.CustomAction): String =
            inferMediaActionSemantic(action.action, action.name?.toString())

    private fun customActionCommandId(action: PlaybackState.CustomAction): String =
            customActionSnapshotId(
                    sourceId = action.action,
                    label = action.name?.toString().orEmpty(),
                    semantic = customActionSemantic(action),
                    iconResourceId = action.icon
            )

    /** Drives the watch's quick-actions panel. Notification actions resolve to the original
     * phone-side PendingIntent; MediaSession custom actions are looked up again because a player
     * can replace them between the watch receiving the panel and the user tapping it. */
    private fun executeQuickAction(name: String) {
        if (name.startsWith(SESSION_ACTION_PREFIX)) {
            if (!usesSessionQuickActions()) return
            val id = name.removePrefix(SESSION_ACTION_PREFIX)
            if (MediaNotificationActions.isNotificationAction(id)) {
                val controller = currentMediaController ?: return
                if (MediaNotificationActions.execute(
                                actionId = id,
                                packageName = controller.packageName,
                                sessionToken = controller.sessionToken,
                                onlySessionOfPackage = controller.isOnlySessionOfItsPackage()
                        )) {
                    scheduleStateRefresh()
                }
                return
            }
            val customActions = currentMediaController?.playbackState?.customActions.orEmpty()
            val action = if (isCustomActionSnapshotId(id)) {
                // Snapshot ids include the source id, label, semantic meaning and icon resource.
                // If an app repurposes an id before this tap arrives, it deliberately will not
                // match and no unrelated function is executed under the old icon.
                customActions.firstOrNull { customActionCommandId(it) == id }
            } else {
                // Compatibility with a watch that cached a state from an older phone build.
                customActions.firstOrNull { it.action == id }
            }
                    ?: return
            currentMediaController?.transportControls?.sendCustomAction(action.action, action.extras)
            scheduleStateRefresh()
            return
        }

        // The dedicated Like button: try the MediaSession custom action, then the app's like/save
        // notification action (Spotify exposes "like" only there, in its expanded actions).
        if (name == "like") {
            executeLikeCommand()
            return
        }

        val action: PhoneAction = when (name) {
            "shuffle" -> ShuffleAction(this)
            "repeat" -> RepeatAction(this)
            else -> return
        }

        executeAction(action)
    }

    fun executeLikeCommand(): Boolean {
        val controller = currentMediaController ?: return false
        val before = likeStateFor(controller)
        val track = playbackIdentity(controller)
        if (!sendLike(controller)) {
            reportRefused(TransportRefusal.LIKE, controller)
            return false
        }
        scheduleStateRefresh()
        // Only a player that says whether the track is liked can be caught not doing it.
        if (before != LikeState.LIKED && before != LikeState.NOT_LIKED) return true
        likeCheckHandler.removeCallbacksAndMessages(null)
        likeCheckHandler.postDelayed({
            if (controller == currentMediaController && playbackIdentity(controller) == track &&
                    likeStateFor(controller) == before) {
                reportRefused(TransportRefusal.LIKE, controller)
            }
        }, TransportRefusal.VERIFY_MS)
        return true
    }

    private val likeCheckHandler = Handler(Looper.getMainLooper())

    private fun sendLike(controller: MediaController): Boolean {
        controller.playbackState?.let { state ->
            LikeAction.findLikeCustomAction(state)?.let { custom ->
                controller.transportControls.sendCustomAction(custom.action, custom.extras)
                return true
            }
        }
        return MediaNotificationActions.executeLike(
                controller.packageName, controller.sessionToken, controller.isOnlySessionOfItsPackage()) ||
                toggleUserRating(controller)
    }

    /**
     * Whether the player offers a like and what it says about this track, from the labels of its
     * notification and of its session (see [likedByWording]).
     */
    private fun likeStateFor(controller: MediaController): LikeState {
        val state = controller.playbackState
        val onSession = state?.let(LikeAction::findLikeCustomAction) != null
        val inNotification = MediaNotificationActions.likedStateForSession(
                controller.packageName, controller.sessionToken, controller.isOnlySessionOfItsPackage())
        val worded = likedByWording(inNotification, state?.let(LikeAction::isCurrentlyLiked))
        if (onSession || inNotification != null) {
            val apps = getSharedPreferences(LIKE_WORDING_PREFS, MODE_PRIVATE)
            var changesWording = apps.getBoolean(controller.packageName, false)
            if (worded == true && !changesWording) {
                changesWording = true
                apps.edit().putBoolean(controller.packageName, true).apply()
            }
            return likeStateOf(true, worded, changesWording)
        }
        val rating = controller.metadata?.getRating(MediaMetadata.METADATA_KEY_USER_RATING)
        val rated = LikeAction.ratingLikedState(controller.ratingType, rating)
        // Many sessions declare a rating style and never use it.
        val offered = rated != null && (rating != null ||
                ((state?.actions ?: 0L) and PlaybackState.ACTION_SET_RATING) != 0L)
        return likeStateOf(offered, rated, changesWording = rating != null)
    }

    /** The player's own picture of its like: of the button a press here reaches, or of the one in
     *  its notification where the first cannot be drawn outside the app. */
    private fun likeIconOf(controller: MediaController): ByteArray? =
            controller.playbackState?.let(LikeAction::findLikeCustomAction)?.let {
                MediaNotificationActions.loadRemoteActionIcon(
                        this, controller.packageName, it.icon, MediaActionSemantics.LIKE)
            } ?: MediaNotificationActions.likeIconForSession(
                    controller.packageName, controller.sessionToken, controller.isOnlySessionOfItsPackage())

    /**
     * The last rung of the like ladder: the session's own user rating.
     *
     * The two rungs above match an app-defined button by what its id and label look like, so they
     * reach the players whose wording is recognised and nobody else - which is what "the like
     * button doesn't work outside the apps you made it work for" describes. `setRating` is the one
     * like the framework standardises, so this is the rung that does not depend on recognising
     * anybody's wording.
     *
     * Issued only when the session's rating style can carry a like at all, and the rating sent is
     * the opposite of the one it is publishing - the button is a toggle on every other rung, and a
     * heart that can only ever be set would leave no way to take it back. A session that declares a
     * style and ignores the command is the ordinary unsupported-transport-command no-op; false is
     * reported only when there was nothing to send, so the caller can still say nothing happened.
     */
    private fun toggleUserRating(controller: MediaController): Boolean {
        val ratingType = controller.ratingType
        val liked = LikeAction.ratingLikedState(
                ratingType,
                controller.metadata?.getRating(MediaMetadata.METADATA_KEY_USER_RATING))
                ?: return false
        val next = LikeAction.likeRating(ratingType, !liked) ?: return false
        controller.transportControls.setRating(next)
        return true
    }

    private fun executeAction(buttonInfo: ButtonInfo) {
        val playing = currentMediaController?.isPlaying() == true

        val config = if (playing)
            config.getPlayingConfig()
        else
            config.getStoppedConfig()

        val buttonAction = config.getScreenAction(buttonInfo) ?: return
        executeAction(buttonAction)
    }

    private fun executeMenuAction(index: Int) {
        val config = config.getActionList()
        val list = config.actions

        if (index < 0 || index >= list.size) {
            Timber.e("Action out of bounds: %d", index)
            return
        }

        executeAction(list[index])
    }

    private fun executeAction(action: PhoneAction) {
        lifecycleScope.launchWithPlayServicesErrorHandling(this) {
            @Suppress("UNCHECKED_CAST")
            val handler = actionHandlers[action.javaClass] as ActionHandler<PhoneAction>?

            if (handler == null) {
                // A watch-local action arriving here is an older watch build talking to a newer
                // phone: the interception that keeps these on the wrist is younger than the config
                // this phone pushed to it. There is nothing to execute - the effect is a screen on
                // the other device - so dropping it leaves that watch exactly as it already is,
                // where throwing reported a crash on every press of a button it cannot honour.
                check(action.javaClass.name in StandardActions.WATCH_LOCAL) {
                    "Action handler for $action missing"
                }

                Timber.d("Dropped %s: the watch runs it locally", action.javaClass.simpleName)
                return@launchWithPlayServicesErrorHandling
            }

            handler.handleAction(action)
        }
    }

    /**
     * Reads [mediaController] into a [MusicState] and transmits it, unless it says nothing new.
     *
     * [trigger] names what asked for the build, for the `TransmittingToWear` log line only. This
     * runs from a couple of dozen places, and when the dedupe stops holding, which of them keeps
     * calling is the first thing the log has to answer.
     */
    private fun buildMusicStateAndTransmit(mediaController: MediaController?, trigger: String) {
        applyPendingShortcutShuffle(mediaController)
        val musicStateBuilder = MusicState.newBuilder()
        var albumArt: Bitmap? = null
        // The media-action icons that travel as assets rather than inline - see attachActionIcon.
        val actionIcons = LinkedHashMap<String, ByteArray>()
        val actionIconsByKey = watchInfoProvider.value?.watchInfo?.actionIconsByKey == true

        musicStateBuilder.time = System.currentTimeMillis().toInt()
        musicStateBuilder.audioOutputList = true

        // Each binder read of metadata can unparcel a new cover. Share this reading across
        // the position estimate, pending seek, sleep timer and artwork for this state only.
        val meta = mediaController?.metadata
        var contentKind = ContentKind.MUSIC
        if (mediaController == null) {
            musicStateBuilder.playing = false
        } else {
            val playbackState = mediaController.playbackState

            musicStateBuilder.playing = playbackState?.isPlaying() == true

            applicationLabel(mediaController.packageName).takeIf { it.isNotBlank() }?.let {
                musicStateBuilder.sourceAppName = it
            }
            if (meta != null) {
                val newArtist = meta.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: ""
                val newTitle = meta.getString(MediaMetadata.METADATA_KEY_TITLE) ?: ""

                if (newArtist.isNotEmpty()) {
                    musicStateBuilder.artist = newArtist
                }
                if (newTitle.isNotEmpty()) {
                    musicStateBuilder.title = newTitle
                }

                recordTrackHistoryIfChanged(newArtist, newTitle)

                // When this track was first read, so a position sample that predates it can be
                // recognised as belonging to the previous one - see the playback-state block
                // below and PlaybackPositionEstimate.sampleBelongsToTrack.
                // Artist and title only, deliberately not the duration: streaming players
                // routinely publish metadata with a duration of 0 and fill it in a moment later,
                // which would read as a second track change and reset the marker below a second
                // time - rejecting a position sample that was perfectly valid.
                //
                // Only a change this service *watched* - one track to the next within the same
                // session - can leave a sample from the previous track behind. The first track it
                // ever reads (it has just started, usually because the watch app was opened
                // mid-song) and the first track of another session (the user switched apps) have no
                // previous track there to leak from, while the player's last sample is routinely
                // older than the moment it was first read, since players publish on events. Treating
                // those as a change reported a song minutes in as starting at zero, and went on
                // doing so until the player next published. Zero turns the check off.
                val trackKey = trackKeyOf(meta)
                val session = mediaController.sessionToken
                if (trackKey != lastSeenTrackKey || session != lastSeenTrackSession) {
                    val watchedTheChange =
                            lastSeenTrackKey != null && session == lastSeenTrackSession
                    lastSeenTrackKey = trackKey
                    lastSeenTrackSession = session
                    trackFirstSeenRealtimeMs = if (watchedTheChange) {
                        android.os.SystemClock.elapsedRealtime()
                    } else {
                        0L
                    }
                }

                val artUriString = meta.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
                    ?: meta.getString(MediaMetadata.METADATA_KEY_ART_URI)
                    ?: meta.getString(MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI)

                albumArt = meta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                    ?: meta.getBitmap(MediaMetadata.METADATA_KEY_ART)
                    ?: meta.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
                    // Many apps on Android 10+ provide art as a content:// URI instead of a raw
                    // Bitmap to reduce memory pressure. The system notification resolver handles
                    // these automatically; we need an explicit fallback to match.
                    ?: loadBitmapFromUriCached(artUriString)
                    ?: NotificationArtwork.coverFor(mediaController, meta, mediaController.isOnlySessionOfItsPackage())

                // A streaming client's bitmap is often a thumbnail sized for its own notification -
                // SoundCloud's is 100px square - while transmitToWear scales whatever it gets up to
                // the watch's display. Prefer a larger copy fetched from the address the metadata
                // also carries, when the app published one and the user allows remote covers.
                albumArt = higherResolutionArtOrSame(albumArt, artUriString)

                // No bitmap and no address to fetch one from. Either the player has no cover at
                // all, so look for the album behind it (YouTube is the case that exists - see
                // CoverFallback; it often finds nothing, and then the watch shows nothing, as it
                // did), or it published the track a moment before its cover, as YouTube Music
                // does - which is why CoverFallback waits before deciding, and is told when the
                // player's own cover turns up. Not when an address is present: that cover is on
                // its way.
                if (albumArt == null && artUriString == null) {
                    albumArt = coverFallback.coverFor(newArtist, newTitle,
                            android.os.SystemClock.elapsedRealtime())
                } else {
                    coverFallback.playerHasCover()
                }

                val duration = meta.getLong(MediaMetadata.METADATA_KEY_DURATION)
                if (duration > 0) {
                    musicStateBuilder.durationMs = duration
                }

                val verdict = liveStreamTracker.observe(
                        identity = Pair(session, trackKey),
                        durationPublishedAsZero =
                                meta.containsKey(MediaMetadata.METADATA_KEY_DURATION) && duration == 0L,
                        nowMs = android.os.SystemClock.elapsedRealtime())
                musicStateBuilder.live = verdict.live
                liveRecheckHandler.removeCallbacks(liveRecheck)
                verdict.recheckAfterMs?.let {
                    liveRecheckHandler.postDelayed(liveRecheck, it + LIVE_RECHECK_SLACK_MS)
                }
            }
            if (!musicStateBuilder.hasTitle()) {
                queuedTrackOf(mediaController)?.let { track ->
                    track.title?.toString()?.let { musicStateBuilder.title = it }
                    track.subtitle?.toString()?.let { musicStateBuilder.artist = it }
                }
            }

            if (playbackState != null) {
                val elapsedRealtimeNow = android.os.SystemClock.elapsedRealtime()

                // Metadata and playback state arrive through separate MediaSession callbacks with
                // no guaranteed order, so right after a track change the new track's title and
                // duration are readable while the position still describes the one that just
                // ended. Attaching them to each other is what made a 2:30 track ending into a 4:00
                // one leave the watch counting 2:31 upwards to 4:00. Right after a seek this
                // service issued, the sample can likewise still describe where playback was before
                // it. positionSampleFor answers both - see PlaybackPositionEstimate.reportableSample.
                val sample = positionSampleFor(mediaController, playbackState, meta, elapsedRealtimeNow)
                        ?: PlaybackPositionEstimate.PositionSample(0L, elapsedRealtimeNow)
                val sampleAgeMs = (elapsedRealtimeNow - sample.sampledAtRealtimeMs).coerceAtLeast(0L)

                musicStateBuilder.positionMs = sample.positionMs

                // PlaybackState.lastPositionUpdateTime is in SystemClock.elapsedRealtime() time,
                // not wall-clock time, and the watch has no way to relate its own elapsedRealtime
                // (different device, different boot time) to ours.
                //
                // positionUpdateTime converts it to an epoch timestamp, which only pre-3.2 watch
                // builds still read: having the watch subtract that from its own wall clock is the
                // skew bug positionAgeMs exists to end (see music.proto and
                // PlaybackPositionEstimate). It is still sent so an older watch keeps behaving as
                // it always has rather than losing its progress display entirely.
                musicStateBuilder.positionUpdateTime = System.currentTimeMillis() - sampleAgeMs

                // The same figure as a plain duration, which is what a current watch uses. Both
                // ends of the subtraction come from this device's monotonic clock, so no foreign
                // clock enters the calculation at any point.
                //
                // A session that has never published a position update time reports 0, which would
                // otherwise be read as "sampled at boot" and hand the watch an age of hours - the
                // sample is rejected instead, and a rejected sample is reported as position zero
                // when the track was first seen (or now, without one) rather than as a very old
                // zero, which the watch would otherwise extrapolate forward again.
                musicStateBuilder.positionAgeMs = sampleAgeMs

                musicStateBuilder.playbackSpeed = playbackState.playbackSpeed
                musicStateBuilder.seekable = (playbackState.actions and PlaybackState.ACTION_SEEK_TO) != 0L
                val like = likeStateFor(mediaController)
                musicStateBuilder.likeState = like
                musicStateBuilder.liked = like == LikeState.LIKED
                // A watch that cannot take its picture apart from the state does not read it at all.
                if (like == LikeState.LIKE_UNKNOWN && actionIconsByKey) {
                    likeIconOf(mediaController)?.let { icon ->
                        val builder = MediaAction.newBuilder()
                                .setId(MediaActionSemantics.LIKE)
                                .setSemantic(MediaActionSemantics.LIKE)
                        attachActionIcon(builder, icon, byKey = true, actionIcons)
                        musicStateBuilder.likeButton = builder.build()
                    }
                }
                if (usesSessionQuickActions()) {
                    val notificationActions = MediaNotificationActions.actionsForSession(
                            packageName = mediaController.packageName,
                            sessionToken = mediaController.sessionToken,
                            onlySessionOfPackage = mediaController.isOnlySessionOfItsPackage()
                    )
                    val customActions = playbackState.customActions.orEmpty()
                            .filter { it.action.isNotBlank() }
                            .filter { customActionSemantic(it) != "dislike" }
                            .distinctBy { it.action }
                    // The notification wins only while it offers something besides transport:
                    // YouTube Music's compact notification is Previous/Play/Next, and its like,
                    // shuffle and repeat are custom actions (see chooseQuickActionSource).
                    val quickActionSource = chooseQuickActionSource(
                            notificationSemantics = notificationActions.map { it.semantic },
                            customSemantics = customActions.map { customActionSemantic(it) })
                    if (quickActionSource == QuickActionSource.NOTIFICATION) {
                        reportQuickActionSource("notification", notificationActions.size,
                                notificationActions.count { it.iconPng != null }, null)
                        rankQuickActions(notificationActions, MAX_SESSION_QUICK_ACTIONS) {
                            it.semantic
                        }.forEach { action ->
                            val builder = MediaAction.newBuilder()
                                    .setId(action.id)
                                    .setLabel(action.label)
                                    .setSemantic(action.semantic)
                            attachActionIcon(builder, action.iconPng, actionIconsByKey, actionIcons)
                            musicStateBuilder.addMediaActions(builder.build())
                        }
                    } else {
                        // MediaSession custom actions: for apps whose media notification exposes
                        // no buttons (or while listener access reconnects), and for those whose
                        // notification holds only transport. If neither source supplies anything,
                        // the watch presents an explicit unavailable state instead of silently
                        // using manual slots.
                        val actionsBefore = musicStateBuilder.mediaActionsCount
                        rankQuickActions(customActions, MAX_SESSION_QUICK_ACTIONS) {
                            customActionSemantic(it)
                        }.forEach { customAction ->
                            val label = customAction.name?.toString().orEmpty()
                            val semantic = customActionSemantic(customAction)
                            val iconPng = MediaNotificationActions.loadRemoteActionIcon(
                                    context = this,
                                    packageName = mediaController.packageName,
                                    resourceId = customAction.icon,
                                    semantic = semantic
                            )
                            val builder = MediaAction.newBuilder()
                                    .setId(customActionCommandId(customAction))
                                    .setLabel(label)
                                    .setSemantic(semantic)
                            attachActionIcon(builder, iconPng, actionIconsByKey, actionIcons)
                            musicStateBuilder.addMediaActions(builder.build())
                        }
                        val added = musicStateBuilder.mediaActionsList.drop(actionsBefore)
                        reportQuickActionSource("session custom actions", added.size,
                                added.count { it.hasIconPng() || it.iconKey.isNotEmpty() },
                                MediaNotificationActions.describeForLog(
                                        mediaController.packageName, mediaController.sessionToken))
                    }
                }
            }

            // Shuffle/repeat only exist on the AndroidX media-compat layer, not the framework
            // MediaController API - see currentCompatController for why this one is cached rather
            // than built here, and why building it here reported both as permanently off.
            val compatController = compatControllerFor(mediaController)
            musicStateBuilder.shuffleEnabled = isShuffleOn(
                    compatController?.shuffleMode ?: PlaybackStateCompat.SHUFFLE_MODE_INVALID)
            musicStateBuilder.repeatMode = repeatModeCode(
                    compatController?.repeatMode ?: PlaybackStateCompat.REPEAT_MODE_INVALID)

            val info = mediaController.playbackInfo
            currentVolume = info?.currentVolume ?: 0

            // Guard the divide-by-zero: a null playbackInfo (or a session reporting maxVolume 0)
            // otherwise made this NaN, which propagated to the watch's volume bar.
            val maxVolume = info?.maxVolume ?: 0
            musicStateBuilder.volume =
                    if (maxVolume > 0) currentVolume.toFloat() / maxVolume else 0f
            musicStateBuilder.volumeLevels = maxVolume.coerceAtLeast(0)

            musicStateBuilder.audioBlock = phoneAudioBlock(info).code
            musicStateBuilder.audioOutputs = PhoneAudioOutputs.allowed(this)

            val choice = TrackButtonChoices.read(preferences.getStringSet(
                    TrackButtonChoices.PREFERENCE_KEY, null).orEmpty())[mediaController.packageName]
            val notificationButtons = MediaNotificationActions.playerButtonsForSession(
                    mediaController.packageName, mediaController.sessionToken,
                    mediaController.isOnlySessionOfItsPackage())
            val signs = sessionContent.signsOf(
                    mediaController.packageName, meta, playbackState, info, musicStateBuilder.live,
                    notificationButtons.map { it.label })
            contentKind = choice?.kind ?: ContentKind.of(signs)
            val jump = TrackButtonChoices.resolve(
                    choice, musicStateBuilder.seekable, contentKind, signs.jumpButtons)
            if (jump != null) {
                musicStateBuilder.trackBackSeconds = jump.backSeconds
                musicStateBuilder.trackForwardSeconds = jump.forwardSeconds
            }
            if (playerIconActions.isNotEmpty()) {
                attachPlayerIcons(musicStateBuilder, actionIcons, jump, notificationButtons,
                        mediaController.packageName, playbackState)
            }
        }


        // Resolved before the state is built: the state carries whether this icon is a tintable
        // notification template, and a late-arriving icon has to defeat the dedupe below.
        val sourceIconBytes = resolveSourceIconBytes(mediaController)
        musicStateBuilder.sourceIconTemplate = lastSourceIconIsTemplate
        val sourceIconChanged = !sourceIconBytes.contentEqualsNullable(previousSourceIconBytes)

        // Resolved before the state is built, for the same reason the source icon is: the two
        // flags below ride on this very state, and a picture that landed since the last transmit
        // has to be able to defeat the dedupe.
        val backdropArt = resolveBackdropArtwork(musicStateBuilder.artist, musicStateBuilder.title)
        musicStateBuilder.hasBackdropArt = backdropArt != null
        musicStateBuilder.backdropArtPending = backdropArtPending
        val backdropArtChanged = !backdropArt.contentEqualsNullable(previousBackdropArtBytes)

        val musicState = musicStateBuilder.build()

        // The shade follows the player as it is now, not as it was last transmitted: the dedupe and
        // pacing below can hold a state back, and the notification must not wait for the watch.
        notificationState = musicState
        // Music that goes on behind a player picked on the watch is still playback: this service
        // has to be there when it is picked again.
        notificationLifetime.playbackChanged(
                musicState.playing || mediaSessionProvider.playsBehindChoice)
        refreshPersistentNotification()

        // Before the dedupe below, deliberately: a timer waiting for the end of the track and the
        // memory of long things need every reading, including the position-only ones that are not
        // worth a transmission.
        val reading = playbackReadingOf(meta, musicState)
        if (sleepTimer.atTrackEnd) {
            sleepTimer.observe(reading)
        }
        longContent.observe(mediaController, meta, contentKind, reading)?.let { speed ->
            if (mediaController != null) {
                Timber.d("Back to %s x in %s", speed, mediaController.packageName)
                applyPlaybackSpeed(mediaController, speed)
            }
        }

        // Compared by its pixels, never by reference. MediaController.getMetadata() is a binder
        // call that hands back a freshly unparcelled MediaMetadata - Bitmap included - on every
        // read, so the reference changed on every build and this check alone sent the whole state
        // again for any callback at all: in one evening of YouTube Music, 72 of 184 transmissions
        // carried nothing else (docs/watch-sync-battery-investigation.md). Bitmap.sameAs compares
        // size, config and pixel bytes - a memcmp, well under a millisecond for a cover.
        // It must still be checked in addition to MusicStateDedupe: some apps publish metadata
        // in two steps (text fields, then artwork moments later); without this, the artwork-only
        // update would look "equal" on every field that comparison checks and get silently
        // dropped, leaving the watch stuck on stale (or missing) album art until some other
        // unrelated change (e.g. pause) forced a retransmit. Artwork that arrives later differs
        // in its pixels as well, so comparing them keeps that case.
        val albumArtChanged = !albumArt.sameCoverAs(previousAlbumArt)
        val stateDifference = MusicStateDedupe.firstDifference(
                previousMusicState, musicState, screenVisible = watchScreens.visible)

        // Do not waste BT bandwitch and re-transmit equal music state
        if (!albumArtChanged && !sourceIconChanged && !backdropArtChanged && stateDifference == null) {
            return
        }

        // Paced: see MusicTransmitPacer. A state that has to wait is not kept - the session is
        // read again when the wait is over, and what goes out then is whatever it says by then.
        val nowRealtimeMs = android.os.SystemClock.elapsedRealtime()
        when (val decision = transmitPacer.decide(nowRealtimeMs)) {
            is MusicTransmitPacer.Decision.Wait -> {
                schedulePacedTransmit(decision, trigger, nowRealtimeMs)
                return
            }
            MusicTransmitPacer.Decision.Send -> {
                transmitPacer.sent(nowRealtimeMs)
                cancelPacedTransmit()
                rememberTransmitTrigger(trigger)
            }
        }

        // Every condition that let this one through, not only the first: a cover that changed by
        // its pixels alone and a cover that came with a new title are different findings.
        val why = listOfNotNull(
                if (albumArtChanged) {
                    "cover ${bitmapLogLabel(previousAlbumArt)} -> ${bitmapLogLabel(albumArt)}"
                } else null,
                if (sourceIconChanged) {
                    "source icon ${bytesLogLabel(previousSourceIconBytes)} -> ${bytesLogLabel(sourceIconBytes)}"
                } else null,
                if (backdropArtChanged) {
                    "backdrop image ${bytesLogLabel(previousBackdropArtBytes)} -> ${bytesLogLabel(backdropArt)}"
                } else null,
                stateDifference
        ).joinToString("; ")
        val trackChanged = previousMusicState?.title != musicState.title ||
                previousMusicState?.artist != musicState.artist
        previousMusicState = musicState
        // Keep the same object for equal pixels. The encoder can skip a second comparison,
        // and a seek or volume step never replaces the retained cover with a new allocation.
        if (albumArtChanged) previousAlbumArt = albumArt
        previousSourceIconBytes = sourceIconBytes
        previousBackdropArtBytes = backdropArt
        transmitToWear(musicState, previousAlbumArt, sourceIconBytes, backdropArt, actionIcons,
                VideoThumbnail.isVideo(mediaController?.packageName, meta?.getLong(ContentKind.TYPE_KEY) ?: 0L),
                "why: $why | via: $trigger | session: ${mediaController.logLabel()}")

        // Keep the watch's queue data (QueueActivity + the quick panel's "Up Next" preview)
        // in step with playback. It used to be pushed only when explicitly requested, so the
        // preview kept showing "next" relative to whatever old snapshot it had - often the
        // previous or even the current track.
        if (trackChanged) {
            scheduleQueueRefresh()
        }
    }

    private val sessionContent = SessionContent(this)

    /** Where long things were left and the speed they are heard at. */
    private val longContent by lazy { LongContentMemory(this) }

    /**
     * Debounced re-push of the playback queue custom list. The delay lets the player app settle
     * activeQueueItemId after a track change (many update metadata first, queue position a
     * moment later), and collapses rapid skip-skip-skip into one transmission.
     */
    private fun scheduleQueueRefresh() {
        queueRefreshHandler.removeCallbacks(refreshQueue)
        queueRefreshHandler.postDelayed(refreshQueue, QUEUE_REFRESH_DEBOUNCE_MS)
    }

    private val refreshQueue = Runnable {
        // Keep the last requested page size. The action reads the settled queue once, then
        // shares that snapshot with the notification and neighbouring cover prefetch.
        if (watchScreens.visible) {
            openPlaybackQueueOnWatch(lastRequestedQueueLimit, refreshPreviews = true)
        } else {
            // Nothing on the watch draws the queue now, and it is the largest thing a track change
            // sends. The covers either side still go: one of them is the next track's own cover,
            // which would only travel later, and they are what a side button skips to.
            queueRefreshOwed = true
            executeAction(OpenPlaylistAction(this).apply {
                refreshPreviews = true
                publish = false
            })
        }
    }

    /**
     * What a watch says about its own screens. When somebody starts looking, everything held back
     * is sent at once: the queue, if a track changed meanwhile, and any state only a screen draws.
     */
    private fun onWatchVisibility(node: String, open: Boolean) {
        val startedLooking = watchScreens.report(node, open)
        watchScreenOpen = watchScreens.visible
        Timber.d("Watch screen %s", if (open) "open" else "closed")
        // Asked apart from the change above: a watch that closed and came back is not a change
        // (nothing was known about it in between), and it still holds the older queue.
        if (watchScreens.visible && queueRefreshOwed) {
            openPlaybackQueueOnWatch(lastRequestedQueueLimit)
        }
        if (startedLooking) {
            buildMusicStateAndTransmit(currentMediaController, "watch screen opened")
        }
    }

    internal fun refreshQueuePreviews(
            queue: List<android.media.session.MediaSession.QueueItem>?,
            active: Int,
            playingTitle: String?
    ) {
        publishAdjacentTrackArtwork(queue, active)
        refreshUpNextForNotification(queue, active, playingTitle)
    }

    /**
     * Sends the covers of the tracks around the playing one to the watch, ahead of the presses
     * that would ask for them.
     *
     * The watch can name the track a skip will land on the instant it is pressed - it holds the
     * queue - but the only picture it held for that track was the queue's own thumbnail, 96px
     * because a queue carries twenty of them. Full-screen that is visibly soft, so a skip drew a
     * pixelated cover and then snapped to a sharp one when the phone's asset arrived several
     * hundred milliseconds later. This removes both halves of that: the sharp cover is already on
     * the wrist when the press happens.
     *
     * [ADJACENT_ARTWORK_RADIUS] tracks each way, not one, because a second press while the first
     * is still settling is an ordinary thing to do and would otherwise drop straight back to the
     * thumbnail - which reads as the feature working only sometimes. Backwards as well as
     * forwards for the same reason.
     *
     * It costs one item per track change, resolved and sent during steady playback where the link
     * is otherwise idle - as opposed to during the skip, which is the one moment it is not. Four
     * things keep that cost honest. The Data Layer addresses assets by content hash, so stepping
     * one track along re-sends only the one cover that entered the window; everything else is
     * bytes the watch already holds. Covers are resolved concurrently, since each can be a network
     * fetch and doing four in turn would spend seconds of wall clock for no reason. It rides the
     * queue refresh's debounce, so a burst of skips resolves once and against a settled
     * `activeQueueItemId`. And it is skipped under **shuffle**, because the watch refuses to
     * predict then (`PredictedTrackAdvance`) and the bytes would be sent for a press that can
     * never use them.
     */
    private fun publishAdjacentTrackArtwork(
            queue: List<android.media.session.MediaSession.QueueItem>?,
            active: Int
    ) {
        adjacentArtworkJob?.cancel()
        if (queue == null || active < 0) return
        adjacentArtworkJob = lifecycleScope.launch {
            try {
                val controller = currentMediaController ?: return@launch
                if (isShuffleOn(compatControllerFor(controller)?.shuffleMode
                                ?: PlaybackStateCompat.SHUFFLE_MODE_INVALID)) {
                    return@launch
                }

                val neighbours = (-ADJACENT_ARTWORK_RADIUS..ADJACENT_ARTWORK_RADIUS)
                        .filter { it != 0 }
                        .mapNotNull { offset ->
                            val description = queue.getOrNull(active + offset)?.description
                                    ?: return@mapNotNull null
                            val title = description.title?.toString().orEmpty()
                            if (title.isBlank()) null else Triple(offset, title, description)
                        }
                if (neighbours.isEmpty()) {
                    return@launch
                }

                val key = neighbours.joinToString("|") { (offset, title, _) -> "$offset:$title" }
                if (key == lastPublishedAdjacentKey) {
                    return@launch
                }

                val encoded = coroutineScope {
                    neighbours.map { (_, _, description) ->
                        async {
                            val video = VideoThumbnail.isVideo(controller.packageName,
                                    description.extras?.getLong(ContentKind.TYPE_KEY) ?: 0L)
                            encodeAdjacentCover(description, video)
                        }
                    }.map { it.await() }
                }
                val covers = encoded.map { it?.bytes }

                val request = PutDataRequest.create(CommPaths.DATA_ADJACENT_ALBUM_ART)
                val payload = PrefetchedArtwork.newBuilder()
                neighbours.forEachIndexed { index, (offset, title, description) ->
                    val entry = PrefetchedTrack.newBuilder()
                            .setTitle(title)
                            .setArtist(description.subtitle?.toString().orEmpty())
                            .setOffset(offset)
                    // A named track with no asset is a real answer - "there is no cover I could
                    // find" - and the watch reads it as one, falling back to the queue thumbnail
                    // rather than waiting for bytes that are not coming.
                    covers[index]?.let { bytes ->
                        val assetKey = "${CommPaths.ASSET_ADJACENT_ART_PREFIX}$offset"
                        entry.assetKey = assetKey
                        request.putAsset(assetKey, Asset.createFromBytes(bytes))
                    }
                    payload.addTracks(entry)
                }
                request.data = payload.build().toByteArray()

                // Deliberately *not* urgent, unlike every other put here: this is for a press that
                // has not happened yet, and the same link is carrying the playing track's own state
                // and cover, which are for one that has.
                //
                // NonCancellable for the reason the config queue documents: cancelling an await
                // does not retract a Task the Data Layer has already accepted, so a cancel landing
                // here would leave a put in flight with its replacement starting beside it. A
                // burst of skips can still land two of these out of order, which is harmless
                // rather than merely unlikely - the watch matches the announced titles against the
                // track it is predicting and ignores anything else.
                withContext(NonCancellable) { dataClient.putDataItem(request).await() }
                lastPublishedAdjacentKey = key
                // "already on the watch" counts the covers recognised as a picture it was sent
                // before - the track that just played, as a rule - which then cost no transfer.
                Timber.d("Sent %d neighbouring cover(s) ahead of time, %d already on the watch: %s",
                        covers.count { it != null },
                        encoded.count { it?.alreadyHeld != null },
                        neighbours.joinToString { (offset, title, _) -> "$offset:$title" })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Decoration for a press that may never come: it must never take playback,
                // the queue or the state transmission down with it.
                Timber.w(e, "Could not publish the neighbouring covers")
            }
        }
    }

    /** One neighbour's cover, resolved and encoded exactly as the playing track's is, or null when
     *  nothing could be resolved for it in time. */
    private suspend fun encodeAdjacentCover(
            description: android.media.MediaDescription, video: Boolean
    ): WatchCover? {
        val targetPx = watchInfoProvider.value?.watchInfo?.displayWidth
                ?.takeIf { it > 0 }
                ?: QueueArtworkResolver.DEFAULT_TARGET_PX
        val cover = withTimeoutOrNull(ADJACENT_ARTWORK_RESOLVE_TIMEOUT_MS) {
            QueueArtworkResolver.resolve(
                    this@MusicService,
                    description,
                    QueueArtworkResolver.remoteArtworkEnabled(this@MusicService),
                    targetPx = targetPx)
        } ?: return null
        return withContext(Dispatchers.Default) {
            encodeArtworkForWatch(cover, description.title?.toString(), video)
        }
    }

    /** PNG bytes of the source-icon face element. Prefers the *media notification's* small icon -
     *  the branded glyph the status bar shows, which is what the element is meant to echo - and
     *  falls back to the launcher icon only when no notification can ever arrive. Skipped
     *  entirely when the user turned the element off, so its bytes never cross Bluetooth then.
     *
     *  The listener stores a new notification slightly *after* the media session publishes the
     *  state change, so on a track or app switch there is a window where this app has no stored
     *  notification yet. Falling back to the launcher icon during that window is what made the
     *  original icon flash before the real one replaced it. With notification access granted the
     *  fallback is therefore suppressed: the last known glyph for the *same* package is held
     *  (silent refresh), and a genuinely new package simply shows no icon for that brief moment
     *  rather than the wrong one. Only without notification access - where the small icon will
     *  never come - is the launcher icon used, and then it is cached per package. */
    /** The element is scoped per now-playing face ([FaceScopedPreferences.SCOPED_KEYS]), so
     *  whether its bytes are worth sending depends on whichever face is actually active - not a
     *  single global on/off. */
    private fun showSourceIconEnabled(): Boolean = FaceScopedPreferences.getBoolean(
            preferences,
            MiscPreferences.WEAR_SHOW_SOURCE_ICON,
            ThemeAppearance.resolve(preferences)
    )

    /** Whether the active face's album art style is one of the Square variants - scoped per face
     *  the same way [showSourceIconEnabled] is, since the style can differ from one face to the
     *  next. Square's entire point is showing the cover uncropped (see [PlayerBackgroundStyle]),
     *  so the pre-transmit resize below must not center-crop it like every other style does. */
    private fun isSquareAlbumArtStyle(): Boolean = PlayerBackgroundStyle.fromPreference(
            FaceScopedPreferences.getString(
                    preferences,
                    MiscPreferences.ALBUM_ART_STYLE,
                    ThemeAppearance.resolve(preferences)
            )
    ).squareCornerRadiusFraction != null

    /**
     * The picture source the face on the wrist has asked for.
     *
     * Read through the resolved appearance context rather than the raw key so an active custom
     * theme counts too, and face-scoped like the style it pairs with - so one face can wear the
     * performer's photograph while another keeps the sleeve.
     */
    private fun selectedArtSource(): AlbumArtSource = AlbumArtSource.fromPref(
            FaceScopedPreferences.getString(
                    preferences,
                    MiscPreferences.WEAR_ALBUM_ART_SOURCE,
                    ThemeAppearance.resolve(preferences)))

    /**
     * The looked-up picture for the current track, from memory or from disk, starting a lookup when
     * neither has one.
     *
     * Never blocks on the network. A cache miss returns null *and* sets [backdropArtPending], which
     * travels with the state so the face keeps whatever it is showing rather than blanking; the
     * lookup re-enters [buildMusicStateAndTransmit] when it lands. A resolved absence is remembered
     * as [backdropArtKey] with null bytes and is therefore not retried for the same lookup - it is
     * cached on disk too, but this saves even the file check for the common case of an album
     * playing through under the artist source.
     */
    private fun resolveBackdropArtwork(artist: String, title: String): ByteArray? {
        val source = selectedArtSource()
        // The device-local sources come first and are deliberately outside
        // OnlineArtworkFetcher.isEnabled: that switch governs leaving the phone, and a picture the
        // user picked out of their own gallery never does. Gating it there would have a network
        // preference silently refuse a file already on disk.
        if (source.isDeviceLocal) return resolveCustomBackdropArtwork(source, artist, title)

        val key = OnlineArtworkFetcher.cacheKeyFor(source, artist, title)
        if (key == null || !OnlineArtworkFetcher.isEnabled(this)) {
            backdropArtKey = ""
            backdropArtBytes = null
            backdropArtPending = false
            return null
        }
        if (key == backdropArtKey) return backdropArtBytes

        backdropArtKey = key
        backdropArtBytes = OnlineArtworkFetcher.cached(this, source, artist, title)
        if (backdropArtBytes != null) {
            backdropArtPending = false
            return backdropArtBytes
        }

        backdropArtPending = true
        lifecycleScope.launch {
            val fetched = withContext(Dispatchers.IO) {
                OnlineArtworkFetcher.artworkFor(this@MusicService, source, artist, title)
            }
            // The track can move on while a lookup is out. Applying the answer then would attach
            // one record's artwork to another's, so a late answer for something nobody is listening
            // to any more is dropped rather than shown.
            if (key != backdropArtKey) return@launch
            backdropArtBytes = fetched
            backdropArtPending = false
            Timber.d("Backdrop artwork %s for %s",
                    if (fetched == null) "unavailable" else "ready", key)
            buildMusicStateAndTransmit(currentMediaController, "backdrop lookup finished")
        }
        return null
    }

    /**
     * The picture for a source the user picked out of their own storage - one image, or one drawn
     * from a chosen folder per track.
     *
     * Shares [backdropArtKey] and [backdropArtPending] with the online path rather than adding a
     * second memo, so switching a face between an online and a local source invalidates cleanly:
     * the key names the source, so the two can never be confused for one another's answer.
     *
     * Resolved off the main thread for the same reason the lookup is. It reads no network, but it
     * queries a `ContentProvider` and decodes a photograph, and this runs inside the state build
     * that happens on every pause, seek and volume step.
     */
    private fun resolveCustomBackdropArtwork(
            source: AlbumArtSource,
            artist: String,
            title: String
    ): ByteArray? {
        if (!CustomArtworkSource.isConfigured(this, source)) {
            backdropArtKey = ""
            backdropArtBytes = null
            backdropArtPending = false
            return null
        }
        // The folder source re-rolls per track, so the track belongs in its key; the single-image
        // source does not, and including it would re-resolve one unchanging picture on every track.
        val trackKey = "${artist.trim()}|${title.trim()}"
        val key = when (source) {
            AlbumArtSource.CUSTOM_FOLDER -> "folder|$trackKey"
            else -> "image"
        }
        if (key == backdropArtKey) return backdropArtBytes

        backdropArtKey = key
        backdropArtPending = true
        backdropArtBytes = null
        lifecycleScope.launch {
            val resolved = withContext(Dispatchers.IO) {
                CustomArtworkSource.artworkFor(this@MusicService, source, trackKey)
            }
            if (key != backdropArtKey) return@launch
            backdropArtBytes = resolved
            backdropArtPending = false
            Timber.d("Custom backdrop %s for %s",
                    if (resolved == null) "unavailable" else "ready", key)
            buildMusicStateAndTransmit(currentMediaController, "custom backdrop resolved")
        }
        return null
    }

    private fun resolveSourceIconBytes(controller: MediaController?): ByteArray? {
        if (!showSourceIconEnabled()) {
            lastSourceIconPackage = null
            lastSourceIconBytes = null
            lastSourceIconIsTemplate = false
            sourceIconAwaitedOnce = false
            return null
        }
        val packageName = controller?.packageName ?: return null
        if (packageName != lastSourceIconPackage) {
            lastSourceIconPackage = packageName
            lastSourceIconBytes = null
            lastSourceIconIsTemplate = false
            sourceIconAwaitedOnce = false
        }

        MediaNotificationActions.smallIconForSession(packageName, controller.sessionToken)
                ?.let { notificationIcon ->
                    lastSourceIconBytes = notificationIcon
                    lastSourceIconIsTemplate = true
                    return notificationIcon
                }

        // Access granted and this is the *first* state for the app: its notification is almost
        // certainly a beat behind the session. Show nothing for that beat rather than the launcher
        // icon, which is what produced the visible flash. From the next update on, a still-missing
        // notification means this player simply does not post a readable one, so the launcher
        // fallback below applies and those apps keep an icon.
        if (NotificationService.isEnabled(this) && !sourceIconAwaitedOnce) {
            sourceIconAwaitedOnce = true
            return lastSourceIconBytes
        }

        // The glyph this app posted the last time it played, before giving up and using its
        // launcher icon. A player that is running but whose notification this process has not seen
        // yet - a cold start, a listener rebind - would otherwise show a full-colour launcher icon
        // on the seam for the first track and the monochrome glyph from the second on, which reads
        // as the face changing its mind. See AppGlyphStore.
        if (lastSourceIconBytes == null) {
            AppGlyphStore.glyph(this, packageName)?.let { remembered ->
                lastSourceIconBytes = remembered
                lastSourceIconIsTemplate = true
                return remembered
            }
        }

        if (lastSourceIconBytes == null) {
            lastSourceIconBytes = try {
                rasterizeSourceIcon(packageManager.getApplicationIcon(packageName))
            } catch (_: Exception) {
                null
            }
            lastSourceIconIsTemplate = false
        }
        return lastSourceIconBytes
    }

    private var labelPackage: String? = null
    private var labelLocale: java.util.Locale? = null
    private var playerLabel = ""

    /** Avoid a PackageManager round trip per callback. Never cache a failed lookup. */
    private fun applicationLabel(packageName: String): String {
        val locale = java.util.Locale.getDefault()
        if (labelPackage == packageName && labelLocale == locale) return playerLabel
        return try {
            playerLabel = packageManager.getApplicationLabel(packageManager.getApplicationInfo(packageName, 0))
                    .toString().trim()
            labelPackage = packageName
            labelLocale = locale
            playerLabel
        } catch (_: Exception) {
            ""
        }
    }

    private fun rasterizeSourceIcon(
            drawable: android.graphics.drawable.Drawable,
            // Matches MediaNotificationActions.SOURCE_ICON_SIZE_PX: the Split face draws this as its
            // seam mark at up to 52dp, so a 48px source came out visibly pixelated on a high-density
            // round watch. This is one icon per playing app, not per state, so the extra bytes are
            // paid about as rarely as an icon can be.
            size: Int = 144
    ): ByteArray? {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(android.graphics.Canvas(bitmap))
        return ByteArrayOutputStream().use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            stream.toByteArray()
        }
    }

    /** One cover as the watch receives it. [alreadyHeld] is set when the bytes are an encoding
     *  sent before for the same picture - how close the two pictures are - and null when the cover
     *  was encoded just now. */
    private class WatchCover(val bytes: ByteArray, val alreadyHeld: CoverSignature.Distance?)

    /**
     * One album cover, sized and encoded exactly as the watch expects to receive it.
     *
     * Off the main thread (this used to PNG-encode on main for every transmit) and lossy: album
     * art has no alpha, and a lossless encoding of a photograph is several times the size for
     * nothing the eye can find - see [WatchImageCodec] for the format and the measurement behind it.
     *
     * Shared with [publishAdjacentTrackArtwork], and it has to be: that one sends the neighbouring
     * tracks' covers ahead of time so a skip can draw one instantly, and a cover framed even slightly
     * differently from the one that follows it would make the picture jump the moment the real
     * state landed - which is the artefact the prefetch exists to remove, reintroduced one frame
     * later.
     *
     * Sharing the function was never enough to make the two copies of one cover *the same bytes*,
     * though: the copy sent ahead is resolved from the queue row and the playing copy from the
     * player's own bitmap, two scalings of one picture. So each cover crossed Bluetooth twice, and
     * the watch's check for "this is the cover I am already showing" never matched. [title] is what
     * lets [watchCovers] recognise the second copy and hand back the first one's bytes instead -
     * no encode here, no transfer, and on the watch the very bitmap already on screen. Null (or
     * blank) for a picture that belongs to no track, which is then always encoded.
     */
    private fun encodeArtworkForWatch(source: Bitmap, title: String?, video: Boolean): WatchCover? = try {
        var albumArt = VideoThumbnail.unbox(source, video)
        val watchInfo = watchInfoProvider.value?.watchInfo
        if (watchInfo != null) {
            // Square styles show the cover uncropped, letterboxed inside a square inset - the
            // watch already renders that correctly, but only if the bitmap it receives still has
            // its original aspect ratio. Center-cropping it to the watch's (square) display here,
            // like every other style wants, would destroy exactly what Square is supposed to
            // preserve before the watch ever sees it - shrinkPreservingRatio keeps the whole image
            // instead, just scaled down for the transfer.
            //
            // WatchCoverPicture holds the sizing so the Watch tab's preview reads its colours from
            // the same pixels the watch does.
            albumArt = WatchCoverPicture.sized(albumArt,
                    watchInfo.displayWidth,
                    watchInfo.displayHeight,
                    isSquareAlbumArtStyle())
        }

        // Fingerprinted after sizing, so what is compared is the picture the watch would get.
        val signature = title?.takeIf { it.isNotBlank() }?.let { coverSignatureOf(albumArt) }
        val held = if (title != null && signature != null) watchCovers.find(title, signature) else null
        if (held != null) {
            WatchCover(held.bytes, held.distance)
        } else {
            WatchImageCodec.encode(albumArt)?.let { bytes ->
                if (title != null && signature != null) watchCovers.remember(title, signature, bytes)
                WatchCover(bytes, null)
            }
        }
    } catch (e: RuntimeException) {
        Timber.w(e, "Could not encode album art for the watch")
        null
    }

    /**
     * [bitmap]'s fingerprint, or null when its pixels cannot be read - in which case the cover is
     * simply encoded as it always was.
     *
     * Read a row at a time - see [CoverSignature.of]. A hardware bitmap refuses `getPixels`, so
     * one is copied to a software bitmap first; that copy lives only for the length of this call.
     */
    private fun coverSignatureOf(bitmap: Bitmap): CoverSignature? = try {
        val readable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                bitmap.config == Bitmap.Config.HARDWARE) {
            bitmap.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            bitmap
        }
        readable?.let {
            CoverSignature.of(it.width, it.height) { y, row ->
                it.getPixels(row, 0, it.width, 0, y, it.width, 1)
            }
        }
    } catch (e: RuntimeException) {
        Timber.d(e, "Could not fingerprint a cover; it is encoded without the ledger")
        null
    }

    /** [reason] says why this state was sent - see [buildMusicStateAndTransmit]. It is logged here
     *  rather than there so the line carries the revision the watch will see. [actionIcons] are
     *  the icons [musicState] names by key only, attached to the final put - see attachActionIcon. */
    private fun transmitToWear(
            musicState: MusicState,
            originalAlbumArt: Bitmap?,
            sourceIconBytes: ByteArray?,
            backdropArtBytes: ByteArray?,
            actionIcons: Map<String, ByteArray>,
            video: Boolean,
            reason: String
    ) {
        val mySequence = ++transmitSequence
        val versionedState = musicState.toBuilder().setSeq(nextMusicSeq()).build()
        Timber.d("TransmittingToWear %s | %s", versionedState.logSummary(), reason)
        musicTransmitJob?.cancel()

        musicTransmitJob = lifecycleScope.launchWithPlayServicesErrorHandling(this) {
            // Before any art work: this is the copy that decides how quickly a track change shows
            // up on the wrist, and everything below it can suspend for hundreds of milliseconds
            // encoding a cover.
            // Delivery over either transport can stall independently. The durable state must
            // never wait for a node lookup or a MessageClient acknowledgement.
            sendMusicStateMessageAsync(versionedState)

            val previousArtSource = lastSerializedArtSource
            val artChanged = when {
                originalAlbumArt === previousArtSource -> false
                originalAlbumArt == null || previousArtSource == null -> true
                // Same pixels behind a new object: players often republish MediaMetadata on
                // play/pause, handing us a fresh Bitmap for unchanged art. Treating that as
                // "new art" shipped a state-only put first, which blanked the cover on the
                // watch for a moment on every pause. Pixel-compare and keep the cached bytes.
                originalAlbumArt.sameAs(previousArtSource) -> {
                    lastSerializedArtSource = originalAlbumArt
                    false
                }
                else -> true
            }

            // The Data Layer only delivers a DataItem to the watch after all attached assets
            // finished crossing Bluetooth - bundling new art with the state made the new track's
            // title/artist wait for the cover transfer. When art has to travel, ship the state
            // alone first (delivered near-instantly) and attach the cover in a second put.
            //
            // Only while a screen is open to show it. Otherwise the message above has already told
            // the connection, and the one complete put wakes the watch once instead of twice.
            if (originalAlbumArt != null && artChanged && watchScreens.visible) {
                val stateOnlyRequest = PutDataRequest.create(CommPaths.DATA_MUSIC_STATE)
                // albumArtPending tells the watch "the cover for this state is in transit" so it
                // keeps the previous cover up (smooth crossfade once the new one lands) instead
                // of blanking - as opposed to a final state that genuinely has no art.
                stateOnlyRequest.data = versionedState.toBuilder()
                        .setAlbumArtPending(true)
                        .build().toByteArray()
                stateOnlyRequest.setUrgent()
                putCurrentMusicState(stateOnlyRequest, mySequence)
            }

            // Set only when the cover went through the encoder's entry point this time - see
            // WatchCover for what it says about whether anything was actually encoded.
            var encodedNow: WatchCover? = null
            val artBytes = when {
                originalAlbumArt == null -> null
                !artChanged -> lastSerializedArt
                else -> withContext(Dispatchers.Default) {
                    encodeArtworkForWatch(originalAlbumArt, versionedState.title, video)
                }.also { encodedNow = it }?.bytes
            }

            // While this coroutine was suspended encoding art, a newer state may already have
            // been transmitted - putting ours now would overwrite fresh state with stale.
            if (transmitSequence != mySequence) {
                Timber.d("TransmittingToWear seq=%d superseded before its final put", versionedState.seq)
                return@launchWithPlayServicesErrorHandling
            }
            // What the cover cost this time. "reused" covers both the same Bitmap and a new one
            // with the same pixels; "already on the watch" is the copy sent ahead for this track
            // (or left from when it last played), recognised as the same picture, so nothing was
            // encoded and nothing travels. The digest shows whether an encode produced bytes
            // already sent.
            val alreadyHeld = encodedNow?.alreadyHeld
            Timber.d("TransmittingToWear seq=%d cover %s, %d action icon(s) by key", versionedState.seq, when {
                artBytes == null -> "none"
                alreadyHeld != null ->
                    "already on the watch ${bytesLogLabel(artBytes)} ($alreadyHeld from ${bitmapLogLabel(originalAlbumArt)})"
                artChanged -> "encoded ${bytesLogLabel(artBytes)} from ${bitmapLogLabel(originalAlbumArt)}"
                else -> "reused ${bytesLogLabel(artBytes)}"
            }, actionIcons.size)
            lastSerializedArtSource = originalAlbumArt
            lastSerializedArt = artBytes

            val putDataRequest = PutDataRequest.create(CommPaths.DATA_MUSIC_STATE)
            if (artBytes != null) {
                putDataRequest.putAsset(CommPaths.ASSET_ALBUM_ART, Asset.createFromBytes(artBytes))
            }
            if (sourceIconBytes != null) {
                putDataRequest.putAsset(
                        CommPaths.ASSET_SOURCE_ICON, Asset.createFromBytes(sourceIconBytes))
            }
            if (backdropArtBytes != null) {
                // Already encoded and size-bounded by OnlineArtworkFetcher, so unlike the album
                // cover there is nothing to do here: the phone re-encodes that one per transmit
                // because it arrives as a live Bitmap from another app, while this one was
                // prepared once when it was downloaded and never changes again.
                putDataRequest.putAsset(
                        CommPaths.ASSET_BACKDROP_ART, Asset.createFromBytes(backdropArtBytes))
            }
            // Only on this put, not the interim one above: that put carries no assets at all by
            // design (the watch reads its absence of a source icon as "still coming"), and the
            // message has already told the watch which icons to draw - from those it holds, or
            // from its own glyph for the moment until these land.
            actionIcons.forEach { (key, png) ->
                putDataRequest.putAsset(MediaActionIcons.assetName(key), Asset.createFromBytes(png))
            }
            // Reuse the snapshot's revision. Giving an old snapshot a fresh revision after an
            // await made it appear newer than the state that superseded it.
            putDataRequest.data = versionedState.toByteArray()
            putDataRequest.setUrgent()

            putCurrentMusicState(putDataRequest, mySequence)
        }
    }

    private fun transmitError(error: String): Job {
        // Invalidate any in-flight transmitToWear still encoding art, so it can't finish after
        // this and overwrite the error with stale "playing" state. A paced re-read scheduled
        // before the error would do the same from the other end, so it goes as well.
        val mySequence = ++transmitSequence
        musicTransmitJob?.cancel()
        cancelPacedTransmit()

        val musicStateBuilder = MusicState.newBuilder()

        // Add time to the first message to make sure it gets transmitted even if it is
        // identical to the previous one
        musicStateBuilder.time = System.currentTimeMillis().toInt()

        musicStateBuilder.error = true
        musicStateBuilder.title = error
        musicStateBuilder.playing = false

        val musicState = musicStateBuilder.setSeq(nextMusicSeq()).build()
        // Counted with the rest: this sends a message and a put like any other transmission.
        Timber.d("TransmittingToWear %s | why: error", musicState.logSummary())

        // Record the error as the last-transmitted state (buildMusicStateAndTransmit bypasses this
        // path entirely, so it wouldn't otherwise know an error went out). Without this, if
        // playback recovers to exactly the pre-error state, that recovered state compares equal to
        // the stale previousMusicState and gets deduped away - leaving the watch stuck on the error
        // screen. The error field differs, so comparing against the error state forces a re-send.
        previousMusicState = musicState
        previousAlbumArt = null

        return lifecycleScope.launchWithPlayServicesErrorHandling(this) {
            sendMusicStateMessageAsync(musicState)

            val putDataRequest = PutDataRequest.create(CommPaths.DATA_MUSIC_STATE)

            putDataRequest.data = musicState.toByteArray()
            putDataRequest.setUrgent()

            putCurrentMusicState(putDataRequest, mySequence)
        }.also { musicTransmitJob = it }
    }

    private suspend fun putCurrentMusicState(request: PutDataRequest, generation: Long) {
        musicDataPutMutex.withLock {
            if (transmitSequence != generation) return
            // await() cancellation does not cancel putDataItem. Finish that local-store write
            // before releasing the lock so a replacement cannot be overtaken by an old Task.
            withContext(NonCancellable) { dataClient.putDataItem(request).await() }
        }
    }

    private fun sendMusicStateMessageAsync(state: MusicState) {
        // Replace a suspended lookup/send without holding the durable writer behind it. A Task
        // already handed to Play Services can still deliver; its original revision stays stale.
        musicMessageJob?.cancel()
        musicMessageJob = lifecycleScope.launch(start = CoroutineStart.UNDISPATCHED) {
            sendMusicStateMessage(state)
        }
    }

    /**
     * Sends [musicState] to the watch over MessageClient, alongside the DataItem put that follows.
     *
     * See [CommPaths.MESSAGE_MUSIC_STATE]. All copies carry the snapshot's original seq; the watch
     * keeps whichever arrives first and drops the rest by content, so the
     * duplicate costs one comparison rather than a second pass over every observer.
     *
     * Skipped when the payload is too large. A MusicState is normally a few hundred bytes, but it
     * carries the media notification's rasterized action icons inline, and a player with many
     * actions could in principle push it past what a message may hold. Falling back to the DataItem
     * alone is exactly the behaviour that shipped before this existed, so the failure mode is
     * "as slow as it used to be" rather than "no state at all".
     */
    private suspend fun sendMusicStateMessage(musicState: MusicState) {
        val bytes = musicState.toByteArray()
        if (bytes.size > MUSIC_STATE_MESSAGE_MAX_BYTES) {
            Timber.d("Music state too large for a message (%d bytes) - DataItem only", bytes.size)
            return
        }
        try {
            Wearable.getMessageClient(applicationContext).sendMessageToNearestClient(
                    Wearable.getNodeClient(applicationContext),
                    CommPaths.MESSAGE_MUSIC_STATE,
                    bytes)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // No watch in range, or Play Services unavailable. The DataItem below is the durable
            // path and still carries this state whenever the watch comes back.
            Timber.d(e, "Could not send the music state as a message")
        }
    }

    private fun showNotificationServiceErrorNotification() {
        val notificationManagerIntent = Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")

        val notificationManagerPendingIntent = PendingIntent.getActivity(this,
                STOP_SELF_PENDING_INTENT_REQUEST_CODE,
                notificationManagerIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        createErrorChannel()
        val notificationBuilder = NotificationCompat.Builder(this, KEY_NOTIFICATION_CHANNEL_ERRORS)
                .setContentTitle(getString(R.string.notification_access_notification_title))
                .setContentText(getString(R.string.notification_access_notification_title_description))
                .setContentIntent(notificationManagerPendingIntent)
                // ic_notification_brand, not ic_app_brand: same logo, but re-padded to the
                // standard notification-glyph fill - the raw brand asset has so much built-in
                // padding it rendered visibly smaller than other apps' status icons.
                .setSmallIcon(R.drawable.ic_notification_brand)


        // targetSdk 33+ (Android 13) gates notifications behind POST_NOTIFICATIONS. If the user
        // denied it (see MainActivity.maybeRequestNotificationPermission), this notification is
        // simply skipped - the notification-access error is still logged/handled elsewhere, only
        // this visible nudge is suppressed, same as any other manually-denied notification.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            NotificationManagerCompat.from(this).notify(NOTIFICATION_ID_SERVICE_ERROR,
                    notificationBuilder.build())
        }
    }

    private fun onWatchSwipeExited() {
        if (!Preferences.getBoolean(preferences, MiscPreferences.PAUSE_ON_SWIPE_EXIT)) {
            return
        }

        pausePlayback("The watch app was closed")
    }

    /** Remote player covers already downloaded this process, keyed by the metadata address. Small
     *  because it only ever holds the current track's cover and the one before it. */
    private val remotePlayerArt = object : LinkedHashMap<String, Bitmap>(4, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Bitmap>?): Boolean =
                size > 2
    }
    private var remotePlayerArtInFlight: String? = null
    private val remotePlayerArtRetry =
            RetryPause(REMOTE_ART_FIRST_RETRY_MS, REMOTE_ART_LONGEST_RETRY_MS)

    /** Last line [reportQuickActionSource] emitted. */
    private var lastQuickActionSourceReport: String? = null

    /**
     * Where the quick panel's actions came from and how many have an icon, once per change. The
     * watch draws its own glyph for an action without one, so "the panel shows generic icons" has
     * two silent causes - the notification did not match the session, or the session's custom
     * action icons could not be drawn here - and this is what tells them apart.
     */
    private fun reportQuickActionSource(source: String, count: Int, withIcon: Int, registry: String?) {
        val report = "$count from $source, $withIcon with an icon" +
                (registry?.let { "; notifications: $it" } ?: "")
        if (report == lastQuickActionSourceReport) return
        lastQuickActionSourceReport = report
        Timber.d("Quick panel actions: %s", report)
    }

    /** Last line [reportArtUpgrade] emitted, so a decision that repeats every state tick is
     *  reported once instead of once per second. */
    private var lastArtUpgradeReport: String? = null

    /**
     * Traces why the now-playing cover was or was not upgraded - see [higherResolutionArtOrSame].
     *
     * Every branch of that function is a silent `return current`, and which one fires decides
     * whether a player's soft cover is fixable at all. Deduplicated by message so the ~1/s state
     * tick reports a steady situation once; a changed situation logs again immediately.
     */
    private fun reportArtUpgrade(reason: String) {
        if (reason == lastArtUpgradeReport) return
        lastArtUpgradeReport = reason
        Timber.i("Player cover: %s", reason)
    }

    /**
     * [current], or a larger copy of the same cover downloaded from [artUriString].
     *
     * Why this exists: `transmitToWear` scales the cover it is given up to the watch's display
     * (~450px square), so a source smaller than that is *stretched* and lands visibly soft. Several
     * streaming clients publish a bitmap sized for their own phone notification - SoundCloud's is
     * 100px - while the same metadata carries an address the full-size cover can be fetched from.
     * `loadBitmapFromUri` deliberately refuses http(s), so that address was previously unreachable
     * and the small bitmap was all the watch ever saw.
     *
     * Never blocks the state build: a miss returns what we already have and downloads in the
     * background, then [scheduleStateRefresh] rebuilds the state so the next pass finds the cache
     * warm. That matters because this runs on every state tick, roughly once a second while a track
     * plays. `remotePlayerArtInFlight` keeps those ticks from starting the same download repeatedly,
     * and [remotePlayerArtRetry] spaces out the tries for one that keeps failing.
     *
     * **This is a network path**, gated on the same `queue_remote_artwork` preference (and disk
     * cache) as the queue's covers - keep `docs/privacy-policy.md` and the Data Safety draft in step
     * with it, as that one already is.
     */
    private fun higherResolutionArtOrSame(current: Bitmap?, artUriString: String?): Bitmap? {
        val have = current?.let { "${it.width}x${it.height}" } ?: "no bitmap"
        val wanted = watchInfoProvider.value?.watchInfo?.displayWidth
        if (wanted == null || wanted <= 0) {
            reportArtUpgrade("no watch display width reported yet (have $have)")
            return current
        }
        // Nothing to gain once the source already covers the watch.
        if (current != null && current.width >= wanted && current.height >= wanted) {
            reportArtUpgrade("have $have, watch wants ${wanted}px - already big enough")
            return current
        }

        val uriString = artUriString?.takeIf { it.isNotEmpty() }
        if (uriString == null) {
            reportArtUpgrade(
                    "have $have and the metadata carries NO artwork address - cannot upgrade")
            return current
        }
        val uri = try {
            Uri.parse(uriString)
        } catch (_: RuntimeException) {
            reportArtUpgrade("unparseable artwork address: $uriString")
            return current
        }
        if (uri.scheme != "http" && uri.scheme != "https") {
            reportArtUpgrade("artwork address is not http(s), so unreachable: $uriString")
            return current
        }
        if (!QueueArtworkResolver.remoteArtworkEnabled(this)) {
            reportArtUpgrade("remote covers are switched off (queue_remote_artwork)")
            return current
        }

        remotePlayerArt[uriString]?.let { cached ->
            // Only an improvement counts; a host that ignored the size request must not push the
            // app into replacing a better bitmap with a worse one on every track.
            return if (current == null || cached.width > current.width) {
                reportArtUpgrade("serving the cached ${cached.width}px cover (had $have)")
                cached
            } else {
                reportArtUpgrade(
                        "cached cover is ${cached.width}px, no better than $have - keeping ours")
                current
            }
        }

        if (remotePlayerArtInFlight != uriString &&
                remotePlayerArtRetry.mayTry(uriString, android.os.SystemClock.elapsedRealtime())) {
            remotePlayerArtInFlight = uriString
            reportArtUpgrade("have $have, watch wants ${wanted}px - fetching $uriString")
            lifecycleScope.launch {
                // Logged separately from the address above: when the two differ, the size-rewrite
                // rules fired; when they are identical, they did not recognise this host.
                val requested = QueueArtworkResolver.sizedArtworkUrl(uriString, wanted)
                Timber.i("Player cover: requesting %s", requested)
                val fetched = try {
                    QueueArtworkResolver.remoteArtworkForUri(this@MusicService, uri, wanted)
                } catch (e: Exception) {
                    Timber.w(e, "Player cover: fetch threw for %s", requested)
                    null
                }
                if (fetched == null) {
                    Timber.w("Player cover: download produced nothing for %s", requested)
                } else {
                    remotePlayerArt[uriString] = fetched
                    Timber.i("Player cover: got %dpx from %s", fetched.width, requested)
                    // Only worth a rebuild if it actually beats what we sent.
                    if (fetched.width > (current?.width ?: 0)) {
                        scheduleStateRefresh(0L, "larger cover downloaded")
                    } else {
                        Timber.w(
                                "Player cover: %dpx is no better than %s - not retransmitting",
                                fetched.width, have)
                    }
                }
                if (remotePlayerArtInFlight == uriString) remotePlayerArtInFlight = null
            }
        }
        return current
    }

    /**
     * [loadBitmapFromUri] with a one-entry cache keyed by the URI string. Besides skipping a
     * redundant decode on every state callback, this keeps the returned Bitmap
     * *reference-stable* while the URI doesn't change - which is what the identity-based
     * "did the art change" checks in [buildMusicStateAndTransmit]/[transmitToWear] need.
     * A fresh decode per call made every state change look like it carried new art.
     */
    private fun loadBitmapFromUriCached(uriString: String?): Bitmap? {
        if (uriString.isNullOrEmpty()) return null
        if (uriString == lastArtUriString) return lastArtUriBitmap

        val bitmap = loadBitmapFromUri(uriString)
        // Negative results are cached too - retrying a broken URI on every callback would
        // just repeat the failed content-resolver round trip.
        lastArtUriString = uriString
        lastArtUriBitmap = bitmap
        return bitmap
    }

    /**
     * Loads a [Bitmap] from a local content:// URI. Skips http/https URIs to avoid blocking the
     * main thread on network I/O. Returns null on any error.
     */
    private fun loadBitmapFromUri(uriString: String?): Bitmap? {
        if (uriString.isNullOrEmpty()) return null
        val uri = Uri.parse(uriString)
        if (uri.scheme == "http" || uri.scheme == "https") return null
        // Decoded near the size it is sent to the watch at, rather than at whatever the provider
        // stores - art embedded in a local file is routinely several megapixels, and this runs on
        // the main thread inside the state build. Never below the watch's own width, so the cover
        // that goes out is as sharp as it was.
        val targetPx = maxOf(
                watchInfoProvider.value?.watchInfo?.displayWidth ?: 0, URI_ART_MIN_DECODE_PX)
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val options = BitmapFactory.Options().apply {
                inSampleSize = QueueArtworkResolver.sampleSizeFor(
                        bounds.outWidth, bounds.outHeight, targetPx)
            }
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        } catch (e: Exception) {
            Timber.w(e, "Could not load album art from URI: %s", uriString)
            null
        }
    }

    /**
     * Schedules a forced re-read and retransmit of the current music state after [delayMs].
     *
     * Some apps (e.g. those that toggle a "like" favorite) don't immediately call
     * [android.media.session.MediaSession.setPlaybackState] after updating their internal state,
     * so [onPlaybackStateChanged] never fires. Calling this after executing such an action ensures
     * the watch button reflects the new state within half a second.
     *
     * [trigger] is logged with the transmission, as for [buildMusicStateAndTransmit].
     */
    /** One handler, so onDestroy can drop a refresh still waiting instead of running it on a
     *  destroyed service. */
    private val stateRefreshHandler = Handler(Looper.getMainLooper())

    fun scheduleStateRefresh(delayMs: Long = 500L, trigger: String = "refresh after an action") {
        stateRefreshHandler.postDelayed({
            buildMusicStateAndTransmit(currentMediaController, trigger)
        }, delayMs)
    }

    private fun onCustomMenuItemPresed(customListItemAction: CustomListItemAction,
                                      sourceNode: String? = null, openOnly: Boolean = false) {
        if (customListItemAction.entryId == CustomLists.SPECIAL_ITEM_ERROR) {
            return
        }

        if (customListItemAction.hasQueuePosition()) {
            enqueueSearchResult(customListItemAction)
            return
        }

        when (customListItemAction.listId) {
            CustomLists.PLAYLIST -> onQueueEntrySelected(customListItemAction.entryId)
            CustomLists.SEARCH_RESULTS -> {
                // Shares the library's selection path: browsable rows walk in, playable rows go
                // through MediaBrowserPlayback. The old code issued playFromMediaId on the tracked
                // controller, which does nothing at all when no session is live yet - the usual
                // state when a search is started from the wrist - and is ignored by several apps
                // even when one is.
                lifecycleScope.launchWithPlayServicesErrorHandling(this) {
                    onLibraryEntrySelected(customListItemAction.entryId, startNewWalk = true)
                }
            }
            CustomLists.PLAYLIST_SHORTCUTS -> {
                // The cached watch row carries either the link itself or the
                // `targetPackage|link` launch envelope needed by RemoteActivityHelper. Strip only
                // a syntactically valid envelope before feeding the URI to the playback ladder.
                //
                // The saved name has to travel with it: playDeepLink can only play an *artist* by
                // issuing playFromSearch for that name, because an artist URI merely navigates.
                // Without it (as was the case here) picking an artist shortcut from the watch menu
                // just opened the artist page and never started playback, while the very same
                // shortcut assigned to a button worked - that path passes the name.
                val link = StreamingShortcutLinks.unwrapRemoteTarget(
                        customListItemAction.entryId)
                val savedName = PlaylistShortcutStorage.load(this)
                        .firstOrNull { shortcut ->
                            shortcut.link == link ||
                                    StreamingShortcutLinks.forInstalledApp(shortcut.link) == link ||
                                    StreamingShortcutLinks.forBrowser(shortcut.link) == link
                        }
                        ?.name
                // Play or Shuffle from the watch's shortcut screen; AS_SAVED from an older watch,
                // which never sets the field and so keeps exactly the behaviour it had.
                val artistName = customListItemAction.searchQuery.takeIf {
                    it.isNotBlank() && StreamingShortcutLinks.detectContentType(link) == StreamingContentType.ARTIST
                }
                playDeepLink(link, savedName ?: artistName,
                        customListItemAction.playMode,
                        customListItemAction.requestId.takeIf { it.isNotBlank() }, sourceNode, openOnly)
            }
            CustomLists.HISTORY -> {
                // Past-played entries have no mediaId to resume from - they're just remembered
                // artist/title text (see recordTrackHistoryIfChanged) - so "replay" means
                // searching for that exact track again, same as manually typing it in.
                val entry = recentTrackHistory.getOrNull(customListItemAction.entryId.toIntOrNull() ?: -1)
                        ?: return
                playFromSearch("${entry.artist} ${entry.title}".trim())
            }
            CustomLists.SEARCH_HISTORY -> {
                // The entry id IS the original query text - see OpenSearchHistoryAction.
                playFromSearch(customListItemAction.entryId)
            }
            CustomLists.OPEN_PLAYERS -> onOpenPlayerSelected(customListItemAction.entryId)
            CustomLists.AUDIO_OUTPUTS -> onAudioOutputSelected(customListItemAction.entryId, sourceNode)
            CustomLists.LIBRARY -> {
                lifecycleScope.launchWithPlayServicesErrorHandling(this) {
                    onLibraryEntrySelected(customListItemAction.entryId)
                }
            }
        }
    }

    /**
     * Adds a playable search result to Symfonium's queue. Symfonium exposes a public queue API,
     * while the browser media id remains an opaque value that cannot be handed to a generic file
     * or playlist command. The normal tap still follows the selection branch above and starts the
     * track immediately.
     */
    private fun enqueueSearchResult(action: CustomListItemAction) {
        if (action.listId != CustomLists.SEARCH_RESULTS ||
                action.queuePosition != CustomLists.QUEUE_AT_END ||
                action.entryTitle.isBlank()) {
            Timber.w("Ignoring malformed queue request for custom list %s", action.listId)
            return
        }

        val controller = currentMediaController
        if (controller?.packageName != SymfoniumPlayback.PACKAGE_NAME) {
            Timber.i("Cannot queue search result: current player is %s", controller?.packageName)
            return
        }

        val queued = SymfoniumPlayback.appendToQueue(
                this,
                action.entryTitle,
                action.entrySubtitle.takeIf { it.isNotBlank() },
                resolveSearchResultFilePath(action.entryMediaUri))
        Timber.i("Symfonium queue request for '%s': %s", action.entryTitle, queued)
    }

    /** Resolves a browser result's content URI to the filesystem path Symfonium's API accepts. */
    private fun resolveSearchResultFilePath(mediaUri: String): String? {
        if (mediaUri.isBlank()) return null

        val uri = Uri.parse(mediaUri)
        if (uri.scheme == "file") return uri.path
        if (uri.scheme != "content") return mediaUri.takeIf { it.startsWith('/') }

        return try {
            contentResolver.query(
                    uri,
                    arrayOf(MediaStore.Audio.Media.DATA),
                    null,
                    null,
                    null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0).takeIf { it.isNotBlank() } else null
            }
        } catch (e: Exception) {
            Timber.w(e, "Could not resolve search result media URI %s", mediaUri)
            null
        }
    }

    /**
     * Plays the queue row the user tapped on the watch.
     *
     * `skipToQueueItem` is issued **unconditionally**, which is deliberate and hard-won: gating it
     * on `ACTION_SKIP_TO_QUEUE_ITEM` broke players that implement the command without advertising
     * it, which is common - the advertised bitmask is a hint, not a contract, and taking it as one
     * diverted a working call into a fallback that then did nothing. An unsupported transport
     * command is a harmless no-op, so the cost of always trying is nothing and the cost of guessing
     * wrong is a dead queue.
     *
     * It goes to the playing session *and*, when the entries came from a different one, to the
     * session that published them (see [resolveQueueSource] - a `queueId` indexes the queue of
     * whoever published it). Sending to both cannot land on the wrong track: the sibling is only
     * consulted when the playing session has no queue at all, where the command is a no-op.
     *
     * Only once that demonstrably changed nothing does the media-id route run, which is the Retro
     * Music case (neither of its sessions implements the command). Verified rather than predicted,
     * for the same reason the gate had to go.
     */
    private fun onQueueEntrySelected(entryId: String) {
        // The rules (both sessions, always issue, verify then fall back) live in QueueJump, shared
        // with the phone's queue window so the two cannot drift.
        val pending = QueueJump.issue(
                queueId = QueueEntry.queueId(entryId),
                mediaId = QueueEntry.mediaId(entryId),
                playing = currentMediaController,
                owner = resolveQueueSource()?.controller) ?: return
        lifecycleScope.launchWithPlayServicesErrorHandling(this) {
            delay(QueueJump.VERIFY_MS)
            QueueJump.settle(this@MusicService, pending, currentMediaController)
        }
    }

    /**
     * What is playing right now, reduced to the fields that must change if a queue jump worked.
     *
     * Title is in there because plenty of sessions never maintain `activeQueueItemId` at all, and a
     * media id because plenty of others publish no title in metadata. Two adjacent queue rows with
     * an identical identity are indistinguishable here - the fallback then replays the track the
     * user asked for, which is the right track either way.
     */
    private fun playbackIdentity(controller: MediaController?): Triple<Long?, String?, String?> =
            QueueJump.identity(controller)

    /**
     * Skips, then checks the player answered - and tells the watch when it did not and does not
     * claim it could (see [TransportRefusal]). The skip is always sent: a session's advertised
     * actions are often wrong, and only the outcome is evidence.
     *
     * Every skip that reaches this service comes through here - the watch's buttons and gestures,
     * the Tile, the watch's media session - so the answer does not depend on which was pressed.
     */
    fun skipVerified(next: Boolean) {
        val controller = currentMediaController ?: return
        val advertised = ((controller.playbackState?.actions ?: 0L) and
                (if (next) PlaybackState.ACTION_SKIP_TO_NEXT else PlaybackState.ACTION_SKIP_TO_PREVIOUS)) != 0L
        val before = playbackIdentity(controller)
        val positionBefore = livePositionMs(controller)
        if (next) controller.transportControls.skipToNext() else controller.transportControls.skipToPrevious()
        if (advertised) return
        transportCheckHandler.removeCallbacksAndMessages(null)
        transportCheckHandler.postDelayed({
            if (controller != currentMediaController) return@postDelayed
            val refused = TransportRefusal.skipRefused(
                    advertised = false,
                    trackChanged = playbackIdentity(controller) != before,
                    restartedTrack = !next &&
                            TransportRefusal.restartedTrack(positionBefore, livePositionMs(controller)))
            if (refused) {
                reportRefused(if (next) TransportRefusal.SKIP_NEXT else TransportRefusal.SKIP_PREVIOUS,
                        controller)
            }
        }, TransportRefusal.VERIFY_MS)
    }

    /** One check at a time: a newer press supersedes what the last one was waiting to find out. */
    private val transportCheckHandler = Handler(Looper.getMainLooper())

    private fun reportRefused(refusal: TransportRefusal, controller: MediaController) {
        Timber.i("%s did not carry out %s and does not claim to", controller.packageName, refusal)
        // The watch drew the skip (or the seek) the moment it was pressed, and nothing has changed
        // since, so this service's dedupe would never send the state that corrects it. Forgetting
        // the last one makes the next build go out whole.
        previousMusicState = null
        buildMusicStateAndTransmit(controller, "$refusal refused")
        lifecycleScope.launch {
            try {
                Wearable.getMessageClient(applicationContext).sendMessageToNearestClient(
                        Wearable.getNodeClient(applicationContext),
                        CommPaths.MESSAGE_ACTION_REFUSED,
                        byteArrayOf(refusal.code.toByte()))
            } catch (e: Exception) {
                Timber.w(e, "Could not tell the watch about a refused %s", refusal)
            }
        }
    }

    /** Removes one entry the watch may delete - a past search, something left unfinished - and
     *  sends the list again so the menu open on the watch updates at once. */
    private fun onCustomMenuItemDeleted(customListItemAction: CustomListItemAction, node: String) {
        when (customListItemAction.listId) {
            CustomLists.SEARCH_HISTORY -> {
                SearchHistoryStorage.remove(this, customListItemAction.entryId)
                lifecycleScope.launchWithPlayServicesErrorHandling(this) {
                    sendSearchHistoryToWatch()
                }
            }
            CustomLists.OPEN_PLAYERS -> {
                longContent.remove(UnfinishedEntry.id(customListItemAction.entryId) ?: return)
                lifecycleScope.launchWithPlayServicesErrorHandling(this) {
                    answerOpenPlayers(node)
                }
            }
        }
    }

    /** Pushes the current search-history list (see [SearchHistoryStorage]) to the watch, e.g.
     *  after a new search is recorded or an entry is deleted from the watch's menu. */
    suspend fun sendSearchHistoryToWatch() {
        val queries = SearchHistoryStorage.load(this)

        val entries = if (queries.isEmpty()) {
            listOf(
                    CustomList.ListEntry.newBuilder()
                            .setEntryId(CustomLists.SPECIAL_ITEM_ERROR)
                            .setEntryTitle(getString(R.string.search_history_empty))
                            .build()
            )
        } else {
            queries.map { query ->
                CustomList.ListEntry.newBuilder()
                        .setEntryId(query)
                        .setEntryTitle(query)
                        .build()
            }
        }

        transmitCustomList(CustomLists.SEARCH_HISTORY, entries)
    }

    private fun recordTrackHistoryIfChanged(newArtist: String, newTitle: String) {
        if (newTitle.isEmpty() || (newArtist == lastTrackArtist && newTitle == lastTrackTitle)) {
            return
        }

        if (lastTrackTitle.isNotEmpty()) {
            recentTrackHistory.addFirst(TrackHistoryEntry(lastTrackArtist, lastTrackTitle))
            while (recentTrackHistory.size > MAX_TRACK_HISTORY_SIZE) {
                recentTrackHistory.removeLast()
            }
            scheduleTrackHistorySave()
            scheduleRecentTracksPublication()
        }

        lastTrackArtist = newArtist
        lastTrackTitle = newTitle
    }

    private val recentTracksHandler = Handler(Looper.getMainLooper())
    private val publishRecentTracks = Runnable { publishRecentTracksNow() }

    /** Collapses a run of skips into one publication - see [CommPaths.DATA_RECENT_TRACKS]. */
    private fun scheduleRecentTracksPublication() {
        recentTracksHandler.removeCallbacks(publishRecentTracks)
        recentTracksHandler.postDelayed(publishRecentTracks, RECENT_TRACKS_DEBOUNCE_MS)
    }

    /**
     * Publishes the newest few tracks for the watch's "Recently played" Tile. Entry ids are plain
     * indices, but the Tile never sends one back: it plays a row by searching for its own artist
     * and title, so a history that moved on between this put and a tap cannot make it play the
     * wrong row.
     */
    private fun publishRecentTracksNow() {
        val entries = recentTrackHistory.take(RECENT_TRACKS_PUBLISHED).mapIndexed { index, entry ->
            CustomList.ListEntry.newBuilder()
                    .setEntryId(index.toString())
                    .setEntryTitle(entry.title)
                    .setEntrySubtitle(entry.artist)
                    .build()
        }
        val request = PutDataRequest.create(CommPaths.DATA_RECENT_TRACKS)
        request.data = CustomList.newBuilder()
                .setListId(CustomLists.HISTORY)
                // Fixed rather than the time: unchanged history then makes byte-identical bytes,
                // which the Data Layer does not deliver again - a service restart costs nothing.
                .setListTimestamp(0L)
                .addAllActions(entries)
                .build()
                .toByteArray()
        lifecycleScope.launchWithPlayServicesErrorHandling(this) {
            Wearable.getDataClient(this@MusicService).putDataItem(request).await()
        }
    }

    /**
     * Persists [recentTrackHistory] at most once per [TRACK_HISTORY_SAVE_INTERVAL_MS], and in
     * [onDestroy].
     *
     * The history is stored in the default preference file, and SharedPreferences rewrites the whole
     * file on every change - some three and a half thousand entries (every setting scoped to every
     * watch face), a quarter of a megabyte of XML serialised and written out on every single track
     * change. What is lost by waiting is at most the last few tracks of a twenty-entry fallback
     * list, and only when the process is killed outright: an ordinary stop saves on the way out.
     * Kept in that file rather than moved out of it because backups carry it from there.
     */
    private fun scheduleTrackHistorySave() {
        trackHistoryDirty = true
        trackHistorySaveHandler.removeCallbacks(saveTrackHistory)
        val sinceLastSave = android.os.SystemClock.elapsedRealtime() - trackHistorySavedAtMs
        trackHistorySaveHandler.postDelayed(saveTrackHistory,
                (TRACK_HISTORY_SAVE_INTERVAL_MS - sinceLastSave).coerceAtLeast(0L))
    }

    private fun persistTrackHistory() {
        if (!trackHistoryDirty) return
        trackHistoryDirty = false
        trackHistorySavedAtMs = android.os.SystemClock.elapsedRealtime()
        TrackHistoryStorage.save(this, recentTrackHistory)
    }

    private var trackHistoryDirty = false

    /** When the history was last written - far in the past to begin with, so the first change of
     *  a run is saved at once. */
    private var trackHistorySavedAtMs = Long.MIN_VALUE / 2

    /** Independent of the queue debounce. */
    private val trackHistorySaveHandler = Handler(Looper.getMainLooper())
    private val saveTrackHistory = Runnable { persistTrackHistory() }

    /**
     * Whether the playing session is a live stream - see [LiveStreamTracker]. Needs a moment of
     * stillness before it says yes, and a state is rebuilt only when something happens, so the
     * moment is also scheduled: a live stream that republishes nothing new would otherwise never
     * get its label. Its own handler for the reason [trackHistorySaveHandler] has one.
     */
    /**
     * The cover for a track whose player published none - see [CoverFallback]. Lazy because it
     * needs [lifecycleScope], which does not exist yet while this service is being constructed.
     */
    private val coverFallback by lazy {
        CoverFallback(this, lifecycleScope) { trigger ->
            buildMusicStateAndTransmit(currentMediaController, trigger)
        }
    }

    private val liveStreamTracker = LiveStreamTracker()
    private val liveRecheckHandler = Handler(Looper.getMainLooper())
    private val liveRecheck = Runnable {
        buildMusicStateAndTransmit(currentMediaController, "live stream recheck")
    }

    /** A play button with one label for both states tells which of them it draws a moment later. */
    private val playerIconRecheck = Runnable {
        buildMusicStateAndTransmit(currentMediaController, "player icon recheck")
    }

    /**
     * How many queue entries the watch last asked for.
     *
     * Held here because the phone also pushes the queue on its own (see [scheduleQueueRefresh]) and
     * those pushes have no request to take a size from - without remembering it, every track change
     * would reset a paged-through queue to the first page. Reset to the default whenever the watch
     * opens the queue afresh, which it does by asking for exactly one page.
     */
    private var lastRequestedQueueLimit = DEFAULT_QUEUE_PAGE_SIZE

    /**
     * Numbers each queue publication as it starts, so one that is overtaken while it resolves its
     * covers can tell - see [OpenPlaylistAction]. Only the most recently started publication is
     * sent; an older one finishing afterwards would put a stale queue back on the watch.
     */
    private val queuePublication = AtomicLong()

    fun beginQueuePublication(): Long = queuePublication.incrementAndGet()

    fun isLatestQueuePublication(publication: Long): Boolean = queuePublication.get() == publication

    private fun openPlaybackQueueOnWatch(entryLimit: Int = DEFAULT_QUEUE_PAGE_SIZE, refreshPreviews: Boolean = false) {
        lastRequestedQueueLimit = entryLimit
        queueRefreshOwed = false
        executeAction(OpenPlaylistAction(this).apply {
            this.entryLimit = entryLimit
            this.refreshPreviews = refreshPreviews
        })
    }

    /**
     * Persists a face the user picked from the on-watch picker.
     *
     * The phone is the owner of every synced preference, so this write - not the watch's own - is
     * what makes the choice stick: `WatchPreferenceSyncCoordinator` sees the change and pushes it
     * back, which also updates the phone's picker and live preview with no extra plumbing.
     *
     * Picking a built-in face additionally **deactivates any active custom theme**, for exactly the
     * reason `ConfigBackup.import` does the same: a custom theme owns its own base layout, so
     * letting a bare `wear_screen_face` write land underneath one would silently rewrite a saved
     * profile rather than switch away from it (see ThemeAppearance.resolve). Switching faces is an
     * unambiguous "show me this instead", so leaving the theme active is never the intent.
     */
    private fun applyScreenFaceFromWatch(rawFace: String) {
        val face = rawFace.trim()
        if (face.isEmpty()) return

        // Every custom theme shares the one `custom_active` scope, so an edit made in the Watch
        // editor lives *only* there until something writes it back into the profile it belongs to.
        // Both branches below overwrite or invalidate that scope, and this was the one route to
        // either that never captured first - the phone's own paths all do (WatchFaceFragment.onStop
        // and the themes screen's onCreate/onResume). Switching from the wrist therefore discarded
        // whatever the user had just changed, silently and unrecoverably: the values were gone
        // before any screen that could have saved them was next opened.
        val repository = WatchThemeRepository(this)
        repository.captureActive(preferences)

        if (face.startsWith("custom:")) {
            val themeId = face.removePrefix("custom:")
            val profile = repository.profiles.find { it.id == themeId }
            if (profile != null) {
                repository.applyProfile(preferences, profile)
                Timber.i("Face set to custom theme '%s' from the watch", profile.name)
            } else {
                Timber.w("Watch asked for unknown custom theme ID '%s'; ignoring", themeId)
            }
            return
        }

        if (face !in ThemeAppearance.ALLOWED_BASE_FACES) {
            Timber.w("Watch asked for unknown face '%s'; ignoring", rawFace)
            return
        }
        val hadCustomTheme = ThemeAppearance.resolve(preferences) is AppearanceContext.Custom
        preferences.edit().apply {
            putString(MiscPreferences.WEAR_SCREEN_FACE.key, face)
            if (hadCustomTheme) {
                remove(MiscPreferences.WEAR_ACTIVE_CUSTOM_THEME_ID.key)
                putBoolean(MiscPreferences.WEAR_CUSTOM_THEME_COMPLETE.key, false)
            }
        }.apply()
        Timber.i("Face set to '%s' from the watch (custom theme cleared: %b)", face, hadCustomTheme)
    }

    private fun playFromSearch(query: String) {
        if (query.isBlank()) {
            return
        }

        SearchHistoryStorage.record(this, query)

        val controller = currentMediaController
        if (controller == null) {
            // No known music app to target a library search at. Fall back to the generic
            // "play from search" intent, which the user's default music app handles. Best-effort:
            // background activity start restrictions (Android 10+) may swallow this unless the
            // app is exempted (e.g. battery optimization off / companion app).
            launchPlayFromSearchIntent(query)
            return
        }

        lifecycleScope.launchWithPlayServicesErrorHandling(this) {
            // Library search (MediaBrowserService) gives a pickable result list, but several big
            // apps allowlist who may connect - YouTube Music both rejects unlisted callers
            // outright (search() returns null) AND, for some accounts/queries, connects fine but
            // answers with zero results (search() returns an empty, non-null list) - either way
            // there's nothing useful to show the user, so both cases fall through the same way.
            val results = MediaBrowserSearch.search(this@MusicService, controller.packageName, query)

            if (results.isNullOrEmpty()) {
                // Those same apps DO handle the Assistant's voice-search activity intent, which
                // plays the best match directly. Session-level playFromSearch stays as the very
                // last resort - many apps (YouTube Music included) silently ignore it.
                //
                // But only while one of this app's screens is showing. From the background Android
                // 10+ drops an activity start without a word, so the intent "succeeded", the two
                // silent routes below never ran, and a search from the wrist with the phone in a
                // pocket played nothing in an app (Spotify) that honours the session's own command.
                if (!appIsVisible() || !launchPlayFromSearchIntent(query, controller.packageName)) {
                    // Routed through the browser connection rather than fired at the tracked
                    // controller. Retro Music is the case that forced this: its play capabilities
                    // live on the browser service's session, so the old call went to a session that
                    // never implemented the command. MediaBrowserPlayback also checks whether the
                    // action is advertised at all before spending the connection on it.
                    if (!MediaBrowserPlayback.playSearch(
                                    this@MusicService, controller.packageName, query)) {
                        // Last resort, unchanged: some apps honour this on the playing session even
                        // though they expose no browser service to route it through.
                        controller.transportControls.playFromSearch(query, null)
                    }
                }
                return@launchWithPlayServicesErrorHandling
            }

            sendSearchResultsToWatch(results)
        }
    }

    /**
     * Whether one of this app's own screens is showing - the state in which this service may start
     * another app's activity. From the background, Android 10+ drops such a start without an error,
     * so a launch made then looks as if it worked and nothing happens.
     */
    private fun appIsVisible(): Boolean {
        val info = android.app.ActivityManager.RunningAppProcessInfo()
        android.app.ActivityManager.getMyMemoryState(info)
        return info.importance == android.app.ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND ||
                info.importance == android.app.ActivityManager.RunningAppProcessInfo.IMPORTANCE_VISIBLE
    }

    /**
     * Fires the same voice-search activity intent Google Assistant uses to start playback.
     * [packageName] targets a specific player; null lets the user's default music app take it.
     * Returns false when no matching activity exists (e.g. the app has no voice-search entry).
     */
    private fun launchPlayFromSearchIntent(query: String, packageName: String? = null): Boolean {
        val searchIntent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
            putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
            putExtra(SearchManager.QUERY, query)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            setPackage(packageName)
        }

        return try {
            startActivity(searchIntent)
            true
        } catch (e: ActivityNotFoundException) {
            Timber.e("No app handles play-from-search (package=%s)", packageName)
            false
        }
    }

    /**
     * A shuffle mode the watch asked a shortcut to start with, waiting to be applied once more
     * when that app's player is actually playing - see [requestShortcutShuffle].
     */
    private class PendingShortcutShuffle(
            val packageName: String,
            val shuffle: Boolean,
            val deadlineRealtime: Long
    )

    private var pendingShortcutShuffle: PendingShortcutShuffle? = null

    /**
     * Asks [packageName]'s player to start the shortcut shuffled ([shuffle] true) or in order
     * (false); null asks nothing and clears any earlier request.
     *
     * Sent twice on purpose. Once now, to a session the app already has, because a player that
     * builds its new queue in shuffle order then starts on a random track instead of on the first
     * one with the rest scrambled behind it. And once again when that app is seen playing, because
     * the app may have had no session to ask yet (a cold start through the browser route), and
     * because some players reset the mode when a new queue replaces the old one. Setting a mode a
     * player already has is a no-op, so the repeat costs nothing where the first one landed.
     *
     * Through [MediaControllerCompat] because shuffle does not exist on the framework controller;
     * the request travels as the compat layer's custom action and needs none of the extra-binder
     * handshake that *reading* the mode does (see [currentCompatController]), so a controller
     * built for this one call is enough.
     */
    private fun requestShortcutShuffle(packageName: String?, shuffle: Boolean?) {
        pendingShortcutShuffle = null
        if (packageName == null || shuffle == null) return
        mediaSessionProvider.controllerForPackage(packageName)?.let { applySessionShuffle(it, shuffle) }
        pendingShortcutShuffle = PendingShortcutShuffle(
                packageName,
                shuffle,
                android.os.SystemClock.elapsedRealtime() + SHORTCUT_SHUFFLE_WINDOW_MS)
    }

    /** The second half of [requestShortcutShuffle], run on every state the service builds. */
    private fun applyPendingShortcutShuffle(controller: MediaController?) {
        val pending = pendingShortcutShuffle ?: return
        if (android.os.SystemClock.elapsedRealtime() > pending.deadlineRealtime) {
            pendingShortcutShuffle = null
            return
        }
        if (controller == null || controller.packageName != pending.packageName ||
                !controller.isPlaying()) {
            return
        }
        pendingShortcutShuffle = null
        applySessionShuffle(controller, pending.shuffle)
    }

    private fun applySessionShuffle(controller: MediaController, shuffle: Boolean) {
        try {
            MediaControllerCompat(this, MediaSessionCompat.Token.fromToken(controller.sessionToken))
                    .transportControls
                    .setShuffleMode(
                            if (shuffle) PlaybackStateCompat.SHUFFLE_MODE_ALL
                            else PlaybackStateCompat.SHUFFLE_MODE_NONE)
            Timber.d("Asked %s for shuffle=%s", controller.packageName, shuffle)
        } catch (e: RuntimeException) {
            // A session that died in between. Playback itself is unaffected; only the order is.
            Timber.w(e, "Could not set the shuffle mode on %s", controller.packageName)
        }
    }

    /** Opens a user-configured streaming link on the phone. This intentionally remains a link
     * hand-off rather than pretending to be an account/API integration. When requested, a known
    * installed streaming app is targeted; every targeted launch has an ACTION_VIEW fallback. */
    /**
     * @param searchQuery the shortcut's name, used as a `playFromSearch` fallback. It is the only
     *   command that reliably plays an *artist* (whose page URL only navigates) and that Spotify
     *   honors from an external controller, so it materially improves both cases.
     */
    /**
     * Tells the watch how a streaming shortcut ended: null means playback started and nothing
     * should be opened, otherwise [openUri] is what the watch should open on this phone.
     *
     * The watch cannot open it up front - see [CommPaths.MESSAGE_DEEP_LINK_VERDICT]. It used to,
     * which brought the target app to the foreground while the silent routes below were still
     * being tried, so a locked phone lit up and switched apps even when the MediaBrowser route
     * went on to work. Sending a verdict on *every* terminal path, success included, is what lets
     * the watch stop waiting instead of falling back on its timeout.
     *
     * Harmless when the shortcut was started from the phone's own UI: a watch with nothing
     * outstanding ignores the verdict.
     */
    private suspend fun sendDeepLinkVerdict(openUri: String?, requestId: String?, sourceNode: String?) {
        // What the watch is told, in the one place every route ends. Debug level, so it reaches
        // logcat only in a debug build - the hand-off link carries a single-use token.
        Timber.d("Shortcut verdict for request %s: %s", requestId, openUri ?: "handled, nothing to open")
        val path = if (requestId == null) CommPaths.MESSAGE_DEEP_LINK_VERDICT
            else CommPaths.MESSAGE_STREAMING_SHORTCUT_VERDICT
        val payload = if (requestId == null) (openUri ?: "").toByteArray(Charsets.UTF_8)
            else com.svartifoss.snfell.proto.StreamingShortcutVerdict.newBuilder()
                    .setRequestId(requestId).apply { openUri?.let { setOpenUri(it) } }.build().toByteArray()
        try {
            if (sourceNode != null) {
                Wearable.getMessageClient(applicationContext).sendMessage(sourceNode, path, payload).await()
            } else {
                Wearable.getMessageClient(applicationContext).sendMessageToNearestClient(
                        Wearable.getNodeClient(applicationContext),
                        path,
                        payload)
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            // No watch paired, out of range, or Play Services down. The watch's own backstop
            // covers the case where it was waiting for this.
            Timber.w(e, "Could not send the deep-link verdict to the watch")
        }
    }

    /**
     * Answers the watch's lyrics request for the track it names.
     *
     * The request carries the track rather than the phone reading its own session, because the two
     * sides drift by a track whenever a skip is in flight and lyrics for the wrong song are worse
     * than none - see [CommPaths.MESSAGE_REQUEST_LYRICS]. The request's fields are echoed back so
     * the watch can drop an answer it has already moved past.
     *
     * A reply is sent on **every** path, including the disabled and failed ones. The watch shows a
     * spinner until it hears something, so a silently dropped lookup is a screen that spins
     * forever - the same reason [sendDeepLinkVerdict] answers at every terminal point.
     */
    private fun sendLyricsToWatch(request: LyricsRequest) {
        lifecycleScope.launch {
            val answer = if (!Preferences.getBoolean(preferences, MiscPreferences.LYRICS_ENABLED)) {
                LyricsAnswer(LyricsStatus.DISABLED)
            } else {
                try {
                    LyricsRepository.lyricsFor(
                            request.title, request.artist, request.durationMs)
                } catch (e: Exception) {
                    // The repository already maps the lookup failures it knows about; this catches
                    // whatever it did not, so the watch is never left waiting on a crashed
                    // coroutine.
                    Timber.w(e, "Lyrics lookup failed unexpectedly")
                    LyricsAnswer(LyricsStatus.FAILED)
                }
            }

            val response = LyricsResponse.newBuilder()
                    .setTitle(request.title.orEmpty())
                    .setArtist(request.artist.orEmpty())
                    .setDurationMs(request.durationMs)
                    .setStatus(answer.status)
                    .apply {
                        answer.lrc?.let { setLrc(it) }
                        answer.plain?.let { setPlain(it) }
                    }
                    .build()

            try {
                Wearable.getMessageClient(applicationContext).sendMessageToNearestClient(
                        Wearable.getNodeClient(applicationContext),
                        CommPaths.MESSAGE_LYRICS_RESULT,
                        response.toByteArray())
            } catch (e: Exception) {
                // Watch went out of range while we were fetching. Its own screen times out.
                Timber.w(e, "Could not send lyrics to the watch")
            }
        }
    }

    /**
     * Answers the watch's "where is playback actually at?" with a live reading.
     *
     * Read from the session here and now, deliberately not from [previousMusicState]: that is the
     * last state *transmitted*, and the whole reason this path exists is that the phone suppresses
     * position-only retransmissions, so it can be a whole track old. Reusing it would answer the
     * question with the very number the watch is already extrapolating from.
     *
     * [token] is the watch's own monotonic clock reading, echoed back untouched. It is opaque here
     * and must stay that way - it is what lets the watch measure the round trip without either side
     * reading the other's clock, the same rule [PlaybackPositionEstimate] enforces for the sample
     * itself.
     *
     * An answer goes out on every path, including "nothing is playing", for the reason
     * [sendLyricsToWatch] and [sendDeepLinkVerdict] both document: the requester is waiting, and a
     * silently dropped reply is indistinguishable from a lost one.
     */
    private fun sendPlaybackSyncToWatch(token: Long) {
        val builder = PlaybackSync.newBuilder().setToken(token)

        val controller = currentMediaController
        val playbackState = controller?.playbackState
        if (controller != null && playbackState != null) {
            val elapsedRealtimeNow = android.os.SystemClock.elapsedRealtime()
            // The same sample buildMusicStateAndTransmit reports. Metadata and playback state
            // arrive through separate callbacks, so right after a track change the position can
            // still describe the track that just ended, and reporting it would have the watch
            // correct itself to the previous song. Right after a seek the player has not answered
            // yet, it still describes where playback was before it - and this reply is exactly
            // what the watch asks for a moment after every seek it makes, so reporting it would
            // undo the seek it had just drawn.
            val meta = controller.metadata
            val sample = positionSampleFor(controller, playbackState, meta, elapsedRealtimeNow)
                    ?: PlaybackPositionEstimate.PositionSample(0L, elapsedRealtimeNow)

            builder.hasSession = true
            builder.positionMs = sample.positionMs
            builder.positionAgeMs = (elapsedRealtimeNow - sample.sampledAtRealtimeMs).coerceAtLeast(0L)
            builder.playing = playbackState.isPlaying()
            builder.playbackSpeed = playbackState.playbackSpeed
            meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)
                    ?.takeIf { it > 0 }
                    ?.let { builder.durationMs = it }
            builder.title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
            builder.artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty()
        } else {
            builder.hasSession = false
        }

        val reply = builder.build()
        lifecycleScope.launch {
            try {
                Wearable.getMessageClient(applicationContext).sendMessageToNearestClient(
                        Wearable.getNodeClient(applicationContext),
                        CommPaths.MESSAGE_PLAYBACK_SYNC,
                        reply.toByteArray())
            } catch (e: Exception) {
                // Watch went out of range. Its own request simply goes unanswered, which its next
                // check retries - nothing here needs to recover.
                Timber.v(e, "Could not send the playback sync reply")
            }
        }
    }

    /**
     * Answers the watch's request for everything known about the playing track.
     *
     * Answers **twice** when the optional online lookup is switched on, and the order is the whole
     * design: the local reply goes out first with everything the phone already had, and the
     * enriched one follows if and when MusicBrainz returns. The watch therefore draws its table
     * from the player's own tags immediately and never waits on a network call - the rule this
     * screen was specified around.
     *
     * The request carries the track it is for and the reply echoes it back, for the reason
     * [sendLyricsToWatch] documents: the two sides are a track apart whenever a skip is in flight,
     * and a confident table describing the previous song is worse than none.
     */
    private fun sendTrackMetadataToWatch(request: TrackMetadata) {
        lastMetadataRequest = request
        lifecycleScope.launch {
            val probeFile = QueueArtworkResolver.hasMediaPermission(this@MusicService)
            // On IO: probing the file opens it with a metadata retriever and an extractor, which
            // is disk work that used to run on the main thread, shared with the app's UI.
            val local = withContext(Dispatchers.IO) {
                TrackMetadataReader.read(this@MusicService, currentMediaController, probeFile)
            }

            // Only answer for the track that was asked about. Reading the session directly means
            // this can already have moved on, and the watch would have no way to tell.
            if (!local.describesSameTrackAs(request)) {
                Timber.v("Ignoring a metadata request for a track that is no longer playing")
                return@launch
            }
            sendTrackMetadata(local)

            if (!Preferences.getBoolean(preferences, MiscPreferences.METADATA_LOOKUP_ENABLED)) {
                return@launch
            }
            val facts = MusicBrainzMetadata.lookup(local.title, local.artist) ?: return@launch
            // The track can have changed while the lookup was out - the same discard the first
            // reply makes, applied again at the point the second one would be sent.
            val stillCurrent = withContext(Dispatchers.IO) {
                TrackMetadataReader.read(this@MusicService, currentMediaController, probeFile = false)
            }.describesSameTrackAs(request)
            if (!stillCurrent) {
                return@launch
            }
            sendTrackMetadata(local.toBuilder()
                    .apply {
                        enriched = true
                        // Catalogue facts no player publishes: always taken.
                        facts.isrc?.let { isrc = it }
                        facts.label?.let { label = it }
                        facts.releaseDate?.let { releaseDate = it }
                        facts.releaseCountry?.let { releaseCountry = it }
                        facts.recordingMbid?.let { recordingMbid = it }
                        facts.releaseMbid?.let { releaseMbid = it }

                        // The rest fill a *gap* and never overwrite. What the playing app published
                        // describes the thing actually coming out of the speaker; MusicBrainz
                        // describes a recording it matched by name, and on a disagreement the
                        // player is right by definition - it is the one playing the file. This is
                        // also what makes the enrichment worth having for a service like SoundCloud
                        // that publishes almost no tags: every row it adds is a row that was blank.
                        if (!hasAlbum()) facts.album?.let { album = it }
                        if (!hasGenre()) facts.genre?.let { genre = it }
                        if (!hasTrackCount()) facts.trackCount?.let { trackCount = it }
                        if (!hasDurationMs()) facts.durationMs?.let { durationMs = it }
                    }
                    .build())
        }
    }

    /** What the watch last asked for, for [answerLastMetadataRequestAgain]. */
    private var lastMetadataRequest: TrackMetadata? = null

    /**
     * Repeats the last answer once the online lookup is switched on, so the table already on the
     * watch gains its missing rows. Only while the Metadata face is the one in use: the watch asked
     * from it, but may have moved on since, and no other face is worth a request.
     */
    private fun answerLastMetadataRequestAgain() {
        val request = lastMetadataRequest ?: return
        if (!Preferences.getBoolean(preferences, MiscPreferences.METADATA_LOOKUP_ENABLED) ||
                ThemeAppearance.resolve(preferences).baseFace != TrackMetadataFields.FACE) return
        sendTrackMetadataToWatch(request)
    }

    /** Title and artist only, trimmed and case-insensitive: the two fields both sides are certain
     *  to express the same way, and the same key `LyricsFeed` matches its answers on. */
    private fun TrackMetadata.describesSameTrackAs(other: TrackMetadata): Boolean =
            title.orEmpty().trim().equals(other.title.orEmpty().trim(), ignoreCase = true) &&
                    artist.orEmpty().trim().equals(other.artist.orEmpty().trim(), ignoreCase = true)

    private suspend fun sendTrackMetadata(metadata: TrackMetadata) {
        try {
            Wearable.getMessageClient(applicationContext).sendMessageToNearestClient(
                    Wearable.getNodeClient(applicationContext),
                    CommPaths.MESSAGE_TRACK_METADATA,
                    metadata.toByteArray())
        } catch (e: Exception) {
            // Watch out of range. Its own screen keeps whatever it already had.
            Timber.v(e, "Could not send track metadata to the watch")
        }
    }

    private var shortcutPlaybackJob: kotlinx.coroutines.Job? = null

    /** Which hand-off technique has started what on this phone - see [VisiblePlaybackMemory]. */
    private val visiblePlaybackMemory by lazy { VisiblePlaybackMemory.Store(this) }

    fun playDeepLink(
            savedLink: String,
            searchQuery: String? = null,
            playMode: ShortcutPlayMode = ShortcutPlayMode.AS_SAVED,
            requestId: String? = null,
            sourceNode: String? = null,
            openOnly: Boolean = false
    ) {
        // A newer pick replaces the entire ladder, including browser bindings and playback nudges.
        shortcutPlaybackJob?.cancel()
        pendingShortcutShuffle = null
        if (!openOnly) mediaSessionProvider.forgetChoice()
        Timber.d("Streaming shortcut request %s openOnly=%s", requestId, openOnly)
        shortcutPlaybackJob = lifecycleScope.launch {
            var answered = false
            val reply: suspend (String?) -> Unit = { uri ->
                if (!answered) {
                    answered = true
                    sendDeepLinkVerdict(uri, requestId, sourceNode)
                }
            }
            try {
                playDeepLinkNow(savedLink, searchQuery, playMode, openOnly, reply)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: RuntimeException) {
                Timber.w(e, "Could not play streaming shortcut")
                reply(null)
            }
        }
    }

    private suspend fun playDeepLinkNow(
            savedLink: String,
            searchQuery: String?,
            playMode: ShortcutPlayMode,
            openOnly: Boolean,
            reply: suspend (String?) -> Unit
    ) {
        // Planned before anything else so the whole ladder - every route and the verdict - works
        // from the link that will actually be played: a YouTube Music playlist asked to shuffle
        // carries the flag in the link, one asked to play in order has a saved flag taken out.
        val plan = StreamingShortcutLinks.planFor(savedLink, playMode)
        val link = plan.link
        // Whatever the previous start asked of its player is void now, including when this one is
        // refused below: a shuffle choice left pending would land on the next thing that app plays.
        pendingShortcutShuffle = null
        if (!StreamingShortcutLinks.isSafeLink(link)) {
            Timber.e("Refusing unsafe or invalid streaming link")
            // Refusing is still a terminal outcome, so it owes the watch a verdict like every
            // other one. Without it the watch sat on the request until its 30s backstop expired
            // and then fell back to opening the link itself - which its own scheme check refuses
            // in turn, so the whole half-minute produced nothing. "Do not open" is the honest
            // answer here: this phone declined the link, so there is nothing for the watch to
            // salvage by opening it.
            reply(null)
            return
        }
        val service = StreamingShortcutLinks.detect(link)
        val contentType = StreamingShortcutLinks.inspect(link).contentType
        val linkSearchQuery = StreamingShortcutLinks.youtubeMusicSearchQuery(link)
        val query = searchQuery?.let { StreamingShortcutLinks.searchableName(it) } ?: linkSearchQuery
        // An artist URI is not honored by playFromUri; its named search is what actually plays.
        // The queue fallback uses the same route for YouTube Music sessions that publish no
        // media URI: title + artist is more useful than opening a search page and waiting for a
        // second manual tap. A SoundCloud short link (on.soundcloud.com, what its share sheet
        // hands out) names nothing until it is opened, and SoundCloud ignores a collection URI
        // anyway, so its saved name is what can play it.
        val preferSearch = (contentType == StreamingContentType.ARTIST && query != null) ||
                linkSearchQuery != null ||
                (service == StreamingService.SOUNDCLOUD &&
                        contentType == StreamingContentType.UNKNOWN && query != null)
        val openMode = preferences.getString(StreamingShortcutLinks.OPEN_MODE_KEY, null)
                ?: if (preferences.getBoolean(
                                StreamingShortcutLinks.PREFER_INSTALLED_APP_KEY,
                                true)) {
                    StreamingShortcutLinks.OPEN_MODE_APP
                } else {
                    StreamingShortcutLinks.OPEN_MODE_DEFAULT
                }
        val targetPackage = StreamingShortcutRoutes.targetPackage(
                this, preferences, service, openMode, link)
        // The app that is asked to play. Nearly always the one the link opens in; a YouTube link
        // to a video or playlist is the exception, played by YouTube Music under its own address
        // while the link itself opens in the YouTube app - see playbackPackage. The visible open
        // below keeps using [targetPackage], so what reaches the screen is what it always was.
        val playbackPackage = targetPackage ?: StreamingShortcutRoutes.playbackPackage(
                this, preferences, service, openMode, link)
        val browserLink = StreamingShortcutLinks.forBrowser(link)
        if (openOnly) {
            val primaryLink = StreamingShortcutRoutes.linkForTarget(link, service, targetPackage)
            reply(if (targetPackage != null) "$targetPackage|$primaryLink" else primaryLink)
            return
        }
        Timber.d("playDeepLink: service=%s contentType=%s openMode=%s targetPackage=%s " +
                "playbackPackage=%s preferSearch=%s playMode=%s", service.name, contentType,
                openMode, targetPackage, playbackPackage, preferSearch, playMode)
        // The app that will end up playing it: the targeted one, or - when the link is handed to
        // the default handler or a chooser - the service's own app, which is where it lands for
        // anyone who has it installed. A generic link names no app, so it gets no session request.
        requestShortcutShuffle(targetPackage ?: service.packageName, plan.sessionShuffle)
        if (openMode == StreamingShortcutLinks.OPEN_MODE_CHOOSER &&
                startStreamingLinkChooser(browserLink)) {
            // The chooser is already on screen; the watch must not open the link a second time.
            Timber.d("playDeepLink: showed the app chooser instead of playing directly")
            reply(null)
            return
        }

        // Everything after the direct command, factored out so the verification below can fall
        // through to it instead of duplicating it.
        val continueWithBrowserThenVisibleOpen: suspend () -> Unit = {
            if (playbackPackage != null && (contentType.isPlayable || preferSearch)) {
                startBrowserThenVisibleOpen(link, service, playbackPackage, targetPackage,
                        browserLink, query, preferSearch, plan.sessionShuffle, reply)
            } else {
                startStreamingLinkWithPlaybackNudge(link, service, targetPackage, browserLink,
                        query, preferSearch, plan.sessionShuffle, reply)
            }
        }

        // ACTION_VIEW only navigates to Spotify content; it does not promise playback. If that
        // app already has a MediaSession, use the Android media contract first (playFromUri, or
        // playFromSearch for artists) so tracks, albums, playlists and artists actually start.
        val controllerBefore = playbackPackage?.let { mediaSessionProvider.controllerForPackage(it) }
        val before = playbackIdentity(controllerBefore)
        val wasPlayingBefore = controllerBefore?.isPlaying() == true
        if (playbackPackage != null &&
                requestStreamingPlayback(link, service, playbackPackage, query, preferSearch)) {
            // "Accepted" is not "playing". That return value comes from the advertised
            // ACTION_PLAY_FROM_URI bit, and an app can advertise the command, accept the call and
            // do nothing with it - SoundCloud takes a track URI happily and silently ignores a
            // collection one, which is why a saved playlist and the Likes button both looked dead:
            // this branch reported success, so neither the browser route nor the visible open ever
            // ran. Verify the same way a queue tap does rather than trusting the bitmask.
            delay(DEEP_LINK_VERIFY_MS)
            val after = mediaSessionProvider.controllerForPackage(playbackPackage)
            // Playing a *different* item, or playing at all where nothing was: either way the
            // command landed. The one case that means it was swallowed is the app carrying on
            // with exactly what it was already playing - which is what a collection URI does to
            // SoundCloud. Note "same item but now playing" counts as success: a link pointing
            // at the paused track is legitimately satisfied by resuming it.
            val movedOn = playbackIdentity(after) != before
            if (after?.isPlaying() == true && (movedOn || !wasPlayingBefore)) {
                Timber.d("playDeepLink: %s started playing via playFromUri (step 1, verified)",
                        playbackPackage)
                reply(null)
                return
            }
            Timber.d("%s accepted the URI but did not start playing; continuing", playbackPackage)
            continueWithBrowserThenVisibleOpen()
            return
        }

        Timber.d("playDeepLink: step 1 (playFromUri) not attempted, moving to step 2")
        continueWithBrowserThenVisibleOpen()
    }

    /**
     * The browser route, falling back to the visible deep-link open - see [playDeepLink].
     *
     * [playbackPackage] is asked to play; [visiblePackage] is where the link is opened when that
     * did not work. They are one app except for a YouTube link that YouTube Music plays and the
     * YouTube app opens, where [visiblePackage] is null and the link goes to whatever handles it.
     */
    private suspend fun startBrowserThenVisibleOpen(
            link: String,
            service: StreamingService,
            playbackPackage: String,
            visiblePackage: String?,
            browserLink: String,
            query: String?,
            preferSearch: Boolean,
            sessionShuffle: Boolean?,
            reply: suspend (String?) -> Unit
    ) {
        // Ask the app's MediaBrowserService to play (the Android Auto/Assistant path). This
        // wakes the app in the background with no Activity launch, so it works with the
        // screen off/locked - where an ACTION_VIEW deep link merely queues navigation that
        // e.g. YouTube Music only acts on once its UI reaches the foreground. Falls back to
        // the visible deep-link flow when the app has no browser service, rejects the
        // connection, or never starts playing.
        // Read before the bind, which can start the app: with no session now, step 1 had nothing
        // to ask, and any session that shows up after a refused bind was woken by it.
        val wasCold = mediaSessionProvider.controllerForPackage(playbackPackage) == null
        val outcome = MediaBrowserPlayback.play(
                this@MusicService,
                playbackPackage,
                StreamingShortcutLinks.forPlayback(
                        link, officialAppTarget = playbackPackage == service.packageName),
                query,
                preferSearch)
        if (outcome == MediaBrowserPlayback.Outcome.PLAYED) {
            Timber.d("playDeepLink: %s played via MediaBrowserService (step 2)", playbackPackage)
            reply(null)
            scheduleStateRefresh()
        } else {
            Timber.d("playDeepLink: step 2 (MediaBrowserService) did not play %s (%s), moving to step 3",
                    playbackPackage, outcome)
            startStreamingLinkWithPlaybackNudge(link, service, visiblePackage, browserLink, query,
                    preferSearch, sessionShuffle, reply,
                    wokenByBrowser = VisibleOpenFollowUp.triesWokenSession(
                            browserRefused = outcome == MediaBrowserPlayback.Outcome.REFUSED,
                            appWasCold = wasCold,
                            opensInTheSameApp = visiblePackage == playbackPackage))
        }
    }

    /** The visible fallback: resolve the deep link into the target app (or a browser), then keep
     *  nudging its media session for a few seconds because opening content does not start it. */
    private suspend fun startStreamingLinkWithPlaybackNudge(
            link: String,
            service: StreamingService,
            targetPackage: String?,
            browserLink: String,
            searchQuery: String? = null,
            preferSearch: Boolean = false,
            sessionShuffle: Boolean? = null,
            reply: suspend (String?) -> Unit,
            /** The app was cold and refused the browser, whose bind started it anyway. */
            wokenByBrowser: Boolean = false
    ) {
        val primaryLink = StreamingShortcutRoutes.linkForTarget(link, service, targetPackage)

        // Sampled before anything opens, so the follow-up can tell "the app loaded the thing we
        // asked for" apart from "the app is sitting on whatever it had before".
        val controllerBeforeOpen = targetPackage?.let { mediaSessionProvider.controllerForPackage(it) }
        val identityBeforeOpen = controllerBeforeOpen.toPlaybackIdentity()
        val wasPlayingBeforeOpen = controllerBeforeOpen?.isPlaying() == true
        // The precise request the follow-up may send once the app is up: the link, or the saved
        // name for a search. Null when the link names nothing a session could be asked to play.
        val request: (() -> Unit)? = targetPackage
                ?.takeIf { canRequestStreamingPlayback(link, service, searchQuery, preferSearch) }
                ?.let { target ->
                    { requestStreamingPlayback(link, service, target, searchQuery, preferSearch) }
                }

        // Where the app declares a public way to be asked to *play* (Spotify, SoundCloud's Likes,
        // an artist by name), the visible open goes through the hand-off activity, which can start
        // that launch from the foreground - the plain open below only ever shows the content.
        if (targetPackage != null) {
            val handoff = prepareVisiblePlayback(link, targetPackage, searchQuery, primaryLink)
            if (handoff != null) {
                playThroughHandoff(handoff, targetPackage, wasPlayingBeforeOpen,
                        identityBeforeOpen, sessionShuffle, request, reply)
                return
            }
        }

        // A cold app that turned the browser away is usually running a moment later anyway,
        // because the bind started its process, and its fresh session takes the request the
        // browser was refused. Asked here first, so the watch is told to open the phone only if
        // that did not play: answering with the link at once had a real watch show "Continue on
        // your phone" and open the app on the phone's screen while the music had already started
        // silently (YouTube Music 8.30.54, docs/streaming-app-interop.md section 5.9).
        if (wokenByBrowser && targetPackage != null && request != null &&
                playThroughWokenSession(targetPackage, request)) {
            Timber.d("playDeepLink: %s played through the session its refused bind woke; " +
                    "nothing to open", targetPackage)
            reply(null)
            scheduleStateRefresh()
            return
        }

        Timber.d("playDeepLink: step 3 (visible open) opening %s", primaryLink)

        // Every silent route is spent, so the link has to be opened visibly - and only the watch
        // can do that reliably, since startStreamingLink below is subject to the background
        // activity-start rules this whole ladder exists to work around. Same `targetPackage|uri`
        // form PlayPlaylistShortcutAction.remoteUri produces.
        reply(
                if (targetPackage != null) "$targetPackage|$primaryLink" else primaryLink)

        if (!startStreamingLink(primaryLink, targetPackage)) {
            if (targetPackage == null || !startStreamingLink(browserLink, null)) {
                Timber.e("No app handles %s streaming link", service.name)
            }
            return
        }
        if (targetPackage == null) return

        // Opening content does not start it, so the app is followed while it comes up: asked for
        // the content once its session has settled, and pressed play only on content it loaded
        // after the open - see VisibleOpenFollowUp for why not on the track it came up holding.
        val played = followVisibleOpen(targetPackage, wasPlayingBeforeOpen, identityBeforeOpen,
                request, VisibleOpenFollowUp.FOLLOW_MS)
        Timber.d("playDeepLink: visible open of %s -> played=%s", targetPackage, played)
        scheduleStateRefresh()
    }

    /**
     * Gives the session a refused browser bind woke ([VisibleOpenFollowUp.triesWokenSession]) a
     * few seconds to play what was asked, through the same follow-up a visible open gets. True
     * only when it started *something other than* the track it came up holding: a cold app
     * restores its last track, and that one playing is not the request having worked.
     */
    private suspend fun playThroughWokenSession(targetPackage: String, request: () -> Unit): Boolean {
        val start = android.os.SystemClock.elapsedRealtime()
        var woken = mediaSessionProvider.controllerForPackage(targetPackage)
        while (woken == null) {
            if (android.os.SystemClock.elapsedRealtime() - start >=
                    VisibleOpenFollowUp.WOKEN_SESSION_APPEAR_MS) {
                Timber.d("playDeepLink: no session of %s appeared after the refused bind", targetPackage)
                return false
            }
            delay(VisibleOpenFollowUp.POLL_MS)
            woken = mediaSessionProvider.controllerForPackage(targetPackage)
        }
        val holding = woken.toPlaybackIdentity()
        return followVisibleOpen(targetPackage, wasPlayingBefore = holding.hasTrack,
                identityBefore = holding, request = request,
                followMs = VisibleOpenFollowUp.WOKEN_SESSION_FOLLOW_MS) == true
    }

    /**
     * Follows [targetPackage] after a visible open until it plays what was asked for or [followMs]
     * runs out, doing what [VisibleOpenFollowUp] says at each reading of its session.
     *
     * @return true when it started playing, false when it did not, and null when that cannot be
     *   told - it was already playing something and still plays the same thing, which is also what
     *   a request for that very item looks like.
     */
    private suspend fun followVisibleOpen(
            targetPackage: String,
            wasPlayingBefore: Boolean,
            identityBefore: PlaybackIdentity,
            request: (() -> Unit)?,
            followMs: Long
    ): Boolean? {
        val followUp = VisibleOpenFollowUp(wasPlayingBefore, identityBefore, canRequest = request != null)
        val start = android.os.SystemClock.elapsedRealtime()
        while (android.os.SystemClock.elapsedRealtime() - start < followMs) {
            delay(VisibleOpenFollowUp.POLL_MS)
            val controller = mediaSessionProvider.controllerForPackage(targetPackage)
            // A session that has published no state yet has not declined anything (the rule
            // MediaSessionCapabilities records), so it reads as idle rather than as absent.
            val state = controller?.let { it.playbackState?.state ?: PlaybackState.STATE_NONE }
            val elapsed = android.os.SystemClock.elapsedRealtime() - start
            when (followUp.next(state, controller.toPlaybackIdentity(), elapsed)) {
                VisibleOpenFollowUp.Step.PLAYED -> return true
                VisibleOpenFollowUp.Step.REQUEST -> {
                    Timber.d("Visible open: asking %s for the content (request %d, %d ms in)",
                            targetPackage, followUp.requests, elapsed)
                    request?.invoke()
                }
                VisibleOpenFollowUp.Step.PRESS_PLAY -> {
                    Timber.d("Visible open: %s loaded new content without playing; pressing play",
                            targetPackage)
                    try {
                        controller?.transportControls?.play()
                    } catch (e: RuntimeException) {
                        Timber.w(e, "Play command rejected by %s", targetPackage)
                    }
                    scheduleStateRefresh()
                }
                VisibleOpenFollowUp.Step.WAIT -> Unit
            }
        }
        val after = mediaSessionProvider.controllerForPackage(targetPackage).toPlaybackIdentity()
        return if (wasPlayingBefore && after.isSameTrackAs(identityBefore)) null else false
    }

    /** [playbackIdentity] as the follow-up reads it: blank strings are no information. */
    private fun MediaController?.toPlaybackIdentity(): PlaybackIdentity {
        if (this == null) return PlaybackIdentity.NONE
        val metadata = metadata
        return PlaybackIdentity(
                queueItemId = playbackState?.activeQueueItemId
                        ?.takeIf { it != MediaSession.QueueItem.UNKNOWN_ID.toLong() },
                mediaId = metadata?.getString(MediaMetadata.METADATA_KEY_MEDIA_ID)
                        ?.takeIf { it.isNotBlank() },
                title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
                        ?.takeIf { it.isNotBlank() })
    }

    /** A planned hand-off: what the watch opens, and what to learn from once it has. */
    private class VisibleHandoff(
            val handle: VisiblePlaybackRegistry.Handle,
            val memoryKey: String,
            val technique: VisiblePlayTechnique
    )

    /**
     * Plans the launch that makes [targetPackage] play [link], or null when this rung has nothing
     * better than the plain open: the app declares none of [VisiblePlaybackPlan]'s techniques, or
     * every one it declares has been seen not to start anything here lately.
     */
    private fun prepareVisiblePlayback(
            link: String,
            targetPackage: String,
            name: String?,
            primaryLink: String
    ): VisibleHandoff? {
        val contentType = StreamingShortcutLinks.inspect(link).contentType
        val declared = VisiblePlaybackPlan.candidates(link, targetPackage, contentType, name)
                .filter { VisibleLaunchIntents.isDeclared(this, it) }
        if (declared.isEmpty()) return null
        val key = VisiblePlaybackPlan.memoryKey(targetPackage, link, contentType)
        val technique = visiblePlaybackMemory.choose(
                key, declared.mapNotNull { it.technique }, System.currentTimeMillis())
        if (technique == null) {
            Timber.d("playDeepLink: every play technique failed lately for %s; plain open", key)
            return null
        }
        val play = declared.first { it.technique == technique }
        val handle = VisiblePlaybackRegistry.register(play,
                VisibleLaunch.navigation(primaryLink, targetPackage),
                android.os.SystemClock.elapsedRealtime())
        return VisibleHandoff(handle, key, technique)
    }

    /**
     * The visible open, made by [com.svartifoss.snfell.view.handoff.StreamingPlaybackActivity] so
     * that it can *play*: the watch opens the hand-off link (the only launch it can make on a phone
     * in the background), the activity starts the planned technique from the foreground, and this
     * then checks whether music actually began and remembers the answer for next time.
     */
    private suspend fun playThroughHandoff(
            handoff: VisibleHandoff,
            targetPackage: String,
            wasPlayingBefore: Boolean,
            identityBeforeOpen: PlaybackIdentity,
            sessionShuffle: Boolean?,
            request: (() -> Unit)?,
            reply: suspend (String?) -> Unit
    ) {
        Timber.d("playDeepLink: step 3 (visible) through the hand-off with %s for %s",
                handoff.technique, handoff.memoryKey)
        reply("$packageName|${handoff.handle.uri}")
        // Started here too, for when this app is on screen: a shortcut started from its own UI has
        // no watch to open anything. In the background Android refuses this without a word, and
        // the watch's open is the one that lands; the token works once, so the second to arrive
        // finds nothing to do.
        startStreamingLink(handoff.handle.uri, packageName)

        val outcome = try {
            withTimeoutOrNull(VisiblePlaybackRegistry.AUTOPLAY_WINDOW_MS + HANDOFF_GRACE_MS) {
                VisiblePlaybackRegistry.awaitOutcome(handoff.handle)
            }
        } catch (e: CancellationException) {
            // A newer pick replaced this one, and its link must no longer start anything.
            VisiblePlaybackRegistry.cancel(handoff.handle)
            throw e
        }
        if (outcome != null && outcome.fresh && !outcome.autoplay) {
            // In time, but the technique could not even be started - the app changed since it was
            // planned, or refused the launch - so the activity fell back to the plain open. That
            // is a failure of the technique like any other.
            Timber.d("playDeepLink: %s could not be started for %s", handoff.technique, handoff.memoryKey)
            visiblePlaybackMemory.record(
                    handoff.memoryKey, handoff.technique, played = false, nowMs = System.currentTimeMillis())
            return
        }
        if (outcome == null || !outcome.autoplay) {
            // Not opened in time (a phone locked in a pocket), superseded, or opened too late to
            // play: nothing was asked to play, so there is nothing to learn.
            Timber.d("playDeepLink: hand-off for %s ended without a play launch (%s)",
                    handoff.memoryKey, outcome)
            return
        }

        // The player may only be coming up now, so the watch's shuffle choice is asked again from
        // here rather than left to a window that opened when the request did.
        if (sessionShuffle != null) requestShortcutShuffle(targetPackage, sessionShuffle)
        // The launch has been made; from here the app is followed exactly as after a plain open.
        // That includes asking its session for the content once it has settled: an app can ignore
        // the launch and still honour the same request made of its session, and the two ask for
        // the same thing, so whichever lands, what plays is what was picked.
        val played = followVisibleOpen(targetPackage, wasPlayingBefore, identityBeforeOpen,
                request, HANDOFF_VERIFY_MS)
        Timber.d("playDeepLink: %s for %s -> played=%s", handoff.technique, handoff.memoryKey, played)
        if (played != null) {
            visiblePlaybackMemory.record(
                    handoff.memoryKey, handoff.technique, played, System.currentTimeMillis())
        }
        scheduleStateRefresh()
    }

    /**
     * Whether a session of [service]'s app could be asked for [link] at all - the precondition of
     * [requestStreamingPlayback], which sends nothing for a link that names nothing playable
     * unless its saved name is the plan.
     */
    private fun canRequestStreamingPlayback(
            link: String,
            service: StreamingService,
            searchQuery: String?,
            preferSearch: Boolean
    ): Boolean {
        val info = StreamingShortcutLinks.inspect(link)
        val playableByName = preferSearch && searchQuery != null
        return info.service == service && (info.contentType.isPlayable || playableByName)
    }

    private fun requestStreamingPlayback(
            link: String,
            service: StreamingService,
            targetPackage: String,
            searchQuery: String? = null,
            preferSearch: Boolean = false
    ): Boolean {
        // A link that names nothing playable can still be played by its saved name when that is
        // the plan (a SoundCloud short link): the search below is all that is ever sent then.
        if (!canRequestStreamingPlayback(link, service, searchQuery, preferSearch)) return false
        // Prefer the tracked session when it is already the target app, but fall back to any live
        // session that app has - it may be playing/paused without being the foreground one we
        // mirror, and we can still hand it a command (this is what lets Spotify respond while it
        // is running even though another app owns the current session).
        val controller = currentMediaController?.takeIf { it.packageName == targetPackage }
                ?: mediaSessionProvider.controllerForPackage(targetPackage)
                ?: return false
        val actions = controller.playbackState?.actions ?: 0L
        val advertisesPlayFromUri = actions and PlaybackState.ACTION_PLAY_FROM_URI != 0L
        val advertisesPlayFromMediaId =
                actions and PlaybackState.ACTION_PLAY_FROM_MEDIA_ID != 0L
        val playbackLink = StreamingShortcutLinks.forPlayback(
                link, officialAppTarget = targetPackage == service.packageName)

        return try {
            // Artists (and anything else where URI playback is not honored) play via a named
            // search - the one command Spotify and YouTube Music both accept from outside.
            if (preferSearch && searchQuery != null) {
                controller.transportControls.playFromSearch(searchQuery, Bundle.EMPTY)
                scheduleStateRefresh()
                return true
            }
            // For a precise entity (track/album/playlist) the URI is authoritative; a named search
            // could match a different item, so it is NOT used as a substitute here - only artists
            // (preferSearch, handled above) or the visible deep-link open below cover the rest.
            when {
                advertisesPlayFromUri -> controller.transportControls.playFromUri(
                        Uri.parse(playbackLink),
                        Bundle.EMPTY
                )
                advertisesPlayFromMediaId -> controller.transportControls.playFromMediaId(
                        playbackLink,
                        Bundle.EMPTY
                )
                // Some player sessions accept URI playback but fail to publish the capability.
                // Try it, then still execute the visible deep-link fallback below.
                else -> controller.transportControls.playFromUri(
                        Uri.parse(playbackLink),
                        Bundle.EMPTY
                )
            }
            scheduleStateRefresh()
            // Only playFromUri has an unambiguous contract for this input. Media-id and
            // unadvertised fallbacks are best effort, so still foreground the same deep link:
            // there is no acknowledgement channel and app-defined media ids may use another form.
            advertisesPlayFromUri
        } catch (error: RuntimeException) {
            Timber.w(error, "Player rejected %s playback command", service.name)
            false
        }
    }

    private fun startStreamingLinkChooser(link: String): Boolean {
        if (link.isBlank()) return false
        val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(link))
        val chooser = Intent.createChooser(
                viewIntent,
                getString(R.string.streaming_shortcut_choose_app)
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            startActivity(chooser)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    private fun startStreamingLink(link: String, targetPackage: String?): Boolean {
        if (link.isBlank()) return false
        val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(link)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            setPackage(targetPackage)
        }
        return try {
            startActivity(viewIntent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    /**
     * Where the watch currently is in the browsable library, innermost last. Empty means the root.
     *
     * Process-local and deliberately not persisted: it is navigation state for a menu that is open
     * right now, in the same spirit as [MediaNotificationActions]' registry. If this service is
     * restarted mid-browse the watch simply reopens at the root, which is a far better failure than
     * restoring a path into a library that may have changed underneath it.
     */
    private val libraryPath = mutableListOf<String>()

    /**
     * Loads one library page and pushes it to the watch as a [CustomLists.LIBRARY] custom list.
     *
     * [parentId] null browses the root. The watch decides per row whether selecting it navigates or
     * plays, which is why every entry id goes through [LibraryEntry].
     */
    private suspend fun sendLibraryPageToWatch(parentId: String?) {
        // currentMediaController is already the *reported* session (resolveReportedSession keeps
        // the last live one across a pause), so there is no separate fallback to consult here.
        val packageName = currentMediaController?.packageName
        if (packageName == null) {
            sendLibraryErrorToWatch(getString(R.string.error_library_no_player))
            return
        }

        val page = MediaBrowserLibrary.browse(this, packageName, parentId)
        if (page == null) {
            // No MediaBrowserService, or it never answered. Both mean this app cannot be browsed,
            // which is a real and common case (several popular players expose no library at all).
            sendLibraryErrorToWatch(getString(R.string.error_library_unavailable))
            return
        }

        val entries = mutableListOf<CustomList.ListEntry>()
        if (libraryPath.isNotEmpty()) {
            entries += CustomList.ListEntry.newBuilder()
                    .setEntryId(LibraryEntry.UP)
                    .setEntryTitle(getString(R.string.library_up))
                    .build()
        }
        entries += page.children.take(LIBRARY_PAGE_LIMIT)
                .filter { it.mediaId != null }
                .map { item ->
                    CustomList.ListEntry.newBuilder()
                            .setEntryId(
                                    if (item.isBrowsable) LibraryEntry.browsable(item.mediaId!!)
                                    else LibraryEntry.playable(item.mediaId!!))
                            .setEntryTitle(item.description.title?.toString() ?: "")
                            .setEntrySubtitle(item.description.subtitle?.toString() ?: "")
                            .apply {
                                item.description.mediaUri?.toString()?.let(::setEntryMediaUri)
                            }
                            .build()
                }

        if (entries.none { it.entryId != LibraryEntry.UP }) {
            entries += CustomList.ListEntry.newBuilder()
                    .setEntryId(CustomLists.SPECIAL_ITEM_ERROR)
                    .setEntryTitle(getString(R.string.error_library_empty))
                    .build()
        }

        transmitCustomList(CustomLists.LIBRARY, entries)
    }

    private suspend fun sendLibraryErrorToWatch(message: String) {
        transmitCustomList(CustomLists.LIBRARY, listOf(
                CustomList.ListEntry.newBuilder()
                        .setEntryId(CustomLists.SPECIAL_ITEM_ERROR)
                        .setEntryTitle(message)
                        .build()))
    }

    /** The sessions behind the ids of the last list of open players sent. A session's token cannot
     *  cross to the watch, so the id only names it here. */
    private var offeredPlayers: Map<String, android.media.session.MediaSession.Token> = emptyMap()

    /** Answers the menu of the watch at [node], which asked for the players open on the phone. */
    private suspend fun answerOpenPlayers(node: String) {
        val entries = openPlayerEntries()
        val list = openPlayerList(entries)
        // Icons are what can outgrow a message; the names alone still answer the question.
        val answer = if (list.serializedSize <= ShortcutTracksResponder.MAX_MESSAGE_BYTES) list
        else openPlayerList(entries.map { it.toBuilder().clearEntryIconPng().build() })
        Wearable.getMessageClient(applicationContext)
                .sendMessage(node, CommPaths.MESSAGE_OPEN_PLAYERS_LIST, answer.toByteArray())
                .await()
    }

    private val audioOutputs by lazy { PhoneAudioOutputs(this, lifecycleScope) }

    /** The app whose sound would move: the one the watch controls, playing or not. */
    private fun audioOutputApp(): String? =
            (currentMediaController ?: mediaSessionProvider.openSessions().firstOrNull())?.packageName

    /** Answers the menu of the watch at [node], which asked where the phone's sound can go. */
    private suspend fun answerAudioOutputs(node: String) {
        val found = audioOutputApp()?.takeIf { PhoneAudioOutputs.allowed(this) }
                ?.let { audioOutputs.of(it) }
                // The sound cannot be moved from here, but where it is can still be told.
                ?: connectedAudioOutputs()
        Timber.d("Audio outputs: %s", found)
        val entries = audioOutputEntries(found)
                .ifEmpty { listOf(messageEntry(getString(R.string.error_no_audio_outputs))) }
        val list = listMessage(CustomLists.AUDIO_OUTPUTS, entries).toBuilder()
        found.firstOrNull { it.selected }?.let { list.activeEntryId = it.id }
        Wearable.getMessageClient(applicationContext)
                .sendMessage(node, CommPaths.MESSAGE_OPEN_PLAYERS_LIST, list.build().toByteArray())
                .await()
    }

    /** Names the output in use for the quick panel of the watch at [node]. */
    private suspend fun answerAudioOutputInUse(node: String) {
        val inUse = connectedAudioOutputs().filter { it.selected }.take(1)
        Wearable.getMessageClient(applicationContext)
                .sendMessage(node, CommPaths.MESSAGE_AUDIO_OUTPUT_IN_USE,
                        listMessage(CustomLists.AUDIO_OUTPUTS, audioOutputEntries(inUse)).toByteArray())
                .await()
    }

    private fun connectedAudioOutputs(): List<AudioOutput> =
            ConnectedAudioOutputs(this).read(playsElsewhere = currentMediaController
                    ?.playbackInfo?.playbackType == MediaController.PlaybackInfo.PLAYBACK_TYPE_REMOTE)

    private fun audioOutputEntries(outputs: List<AudioOutput>): List<CustomList.ListEntry> =
        outputs.map { output ->
            val icon = ContextCompat.getDrawable(this, when (output.kind) {
                AudioOutput.Kind.PHONE -> R.drawable.ic_phone
                AudioOutput.Kind.HEADPHONES -> R.drawable.ic_headphones
                AudioOutput.Kind.EARBUDS -> R.drawable.ic_earbuds
                AudioOutput.Kind.SPEAKER -> R.drawable.ic_speaker
                AudioOutput.Kind.TV -> R.drawable.ic_tv
                AudioOutput.Kind.CAR -> R.drawable.ic_directions_car
                AudioOutput.Kind.WATCH -> R.drawable.ic_watch
            })?.mutate()?.apply { setTint(Color.WHITE) }
            CustomList.ListEntry.newBuilder()
                    .setEntryId(output.id)
                    .setEntryTitle(output.name)
                    .apply {
                        if (output.selected) entrySubtitle = getString(R.string.audio_output_in_use)
                        icon?.let { rasterizeSourceIcon(it, PLAYER_ICON_PX) }?.let {
                            entryIconPng = ByteString.copyFrom(it)
                            entryIconTintable = true
                        }
                    }
                    .build()
        }

    private fun onAudioOutputSelected(id: String, node: String?) {
        val app = audioOutputApp() ?: return
        lifecycleScope.launchWithPlayServicesErrorHandling(this) {
            val moved = audioOutputs.moveTo(app, id)
            Timber.d("Moving the sound of %s: %s", app, moved)
            // Said on the watch, whose menu closed with the pick and has nothing else to show it.
            if (!moved) node?.let {
                Wearable.getMessageClient(applicationContext)
                        .sendMessage(it, CommPaths.MESSAGE_ACTION_REFUSED,
                                byteArrayOf(TransportRefusal.AUDIO_OUTPUT.code.toByte()))
                        .await()
            }
        }
    }

    private fun openPlayerList(entries: List<CustomList.ListEntry>) =
            listMessage(CustomLists.OPEN_PLAYERS, entries)

    private fun listMessage(listId: String, entries: List<CustomList.ListEntry>): CustomList =
            CustomList.newBuilder()
                    .addAllActions(entries)
                    .setListId(listId)
                    .setListTimestamp(System.currentTimeMillis())
                    .build()

    /**
     * Opens the list of open players on the watch without having been asked by its menu: for a watch
     * app that runs the action on the phone, and to show what is left after a pick that came too
     * late. Those lists open the menu by arriving, so this one goes the way they do.
     */
    suspend fun sendOpenPlayersToWatch() {
        val entries = openPlayerEntries()
        transmitCustomList(
                CustomLists.OPEN_PLAYERS,
                entries.map { it.toBuilder().clearEntryIconPng().build() },
                entries.map { entry ->
                    entry.entryIconPng.takeIf { entry.hasEntryIconPng() }?.toByteArray()
                })
    }

    /**
     * The players open on the phone as rows for the watch, the one it controls first, and under
     * them the long things that were left before their end. One row saying that there is no player
     * when there is neither.
     *
     * The song leads and the app is its mark, as in the menu's other rows: the notification glyph
     * this phone has learned for the app, or its launcher icon before there is one.
     */
    private suspend fun openPlayerEntries(): List<CustomList.ListEntry> {
        val controlled = currentMediaController?.sessionToken
        val open = mediaSessionProvider.openSessions().map { controller ->
            OpenPlayer(
                    session = controller.sessionToken,
                    packageName = controller.packageName,
                    title = UnfinishedPlayback.titleOf(controller).orEmpty(),
                    playing = controller.isPlaying(),
                    controlled = controller.sessionToken == controlled)
        }
        val players = OpenPlayers.offer(open)
        val unfinished = UnfinishedItems.offered(
                longContent.items,
                nowMs = System.currentTimeMillis(),
                isOpen = { item ->
                    open.any { it.packageName == item.packageName &&
                            UnfinishedItems.isTitleOf(item, it.title) }
                },
                canBeAsked = { UnfinishedPlayback.canAsk(this, it) })
        if (players.isEmpty() && unfinished.isEmpty()) {
            return listOf(messageEntry(getString(R.string.error_no_open_players)))
        }

        val ids = players.mapIndexed { index, player -> "${player.packageName}|$index" }
        offeredPlayers = ids.zip(players.map { it.session }).toMap()
        val apps = (players.map { it.packageName } + unfinished.map { it.packageName }).distinct()
        val marks = withContext(Dispatchers.Default) {
            apps.associateWith { packageName ->
                try {
                    ShortcutAppMark.forPackage(this@MusicService, packageName)?.let { mark ->
                        rasterizeSourceIcon(mark.drawable, PLAYER_ICON_PX)?.let { it to mark.tintable }
                    }
                } catch (_: RuntimeException) {
                    null
                }
            }
        }

        // What can be cut from the end of the line on a small watch is the app, which the mark
        // beside it already names.
        fun entry(id: String, packageName: String, title: String, about: String?): CustomList.ListEntry {
            val app = applicationLabel(packageName).ifBlank { packageName }
            return CustomList.ListEntry.newBuilder()
                    .setEntryId(id)
                    .setEntryTitle(title.ifBlank { app })
                    .setEntrySubtitle(listOfNotNull(about, app.takeIf { title.isNotBlank() })
                            .joinToString(" \u2022 "))
                    .apply {
                        marks[packageName]?.let { (png, tintable) ->
                            entryIconPng = ByteString.copyFrom(png)
                            entryIconTintable = tintable
                        }
                    }
                    .build()
        }

        val entries = players.mapIndexedTo(mutableListOf()) { index, player ->
            entry(ids[index], player.packageName, player.title, getString(
                    if (player.playing) R.string.open_player_playing else R.string.open_player_paused))
        }
        if (unfinished.isNotEmpty()) {
            entries += messageEntry(getString(R.string.unfinished_heading))
            unfinished.mapTo(entries) {
                entry(UnfinishedEntry.encode(it.id), it.packageName, it.title, timeLeftIn(it))
            }
        }
        return entries
    }

    /** A line of text among the rows of a list, or all there is to say instead of them. */
    private fun messageEntry(message: String): CustomList.ListEntry = CustomList.ListEntry.newBuilder()
            .setEntryId(CustomLists.SPECIAL_ITEM_ERROR)
            .setEntryTitle(message)
            .build()

    private fun timeLeftIn(item: UnfinishedItem): String? {
        val minutes = UnfinishedItems.minutesLeft(item) ?: return null
        return if (minutes < 60) getString(R.string.unfinished_minutes_left, minutes)
        else getString(R.string.unfinished_hours_left, minutes / 60, minutes % 60)
    }

    /**
     * Goes on with something long that was left: its app is asked for it with nothing opening on
     * the phone, and the place is ours only when the app did not find one of its own.
     */
    private fun continueUnfinished(item: UnfinishedItem) {
        // The same slot as a shortcut: whichever was picked last is the one that is wanted.
        shortcutPlaybackJob?.cancel()
        pendingShortcutShuffle = null
        mediaSessionProvider.forgetChoice()
        shortcutPlaybackJob = lifecycleScope.launchWithPlayServicesErrorHandling(this) {
            val sessions = {
                mediaSessionProvider.openSessions().filter { it.packageName == item.packageName }
            }
            val played = UnfinishedPlayback.start(this@MusicService, item, sessions)
            Timber.d("Going on with something of %s: %s", item.packageName, played)
            if (!played) {
                longContent.failed(item.id)
                transmitCustomList(CustomLists.OPEN_PLAYERS, listOf(messageEntry(getString(
                        R.string.unfinished_not_played,
                        applicationLabel(item.packageName).ifBlank { item.packageName }))))
                return@launchWithPlayServicesErrorHandling
            }

            // A player that does know the place says so within the first moments.
            delay(UNFINISHED_SETTLE_MS)
            val controller = sessions().firstOrNull { it.isPlaying() }
                    ?: return@launchWithPlayServicesErrorHandling
            if (!ContentKind.isSpeechApp(item.packageName) &&
                    item.speed != controller.playbackState?.playbackSpeed) {
                applyPlaybackSpeed(controller, item.speed)
            }
            val startedAt = livePositionMs(controller) ?: return@launchWithPlayServicesErrorHandling
            UnfinishedItems.placeToGoTo(item, startedAt, durationOf(controller))?.let {
                Timber.d("It started at %d, going to %d", startedAt, it)
                issueSeek(controller, it)
            }
        }
    }

    /**
     * Makes the picked player the one the watch controls, and starts it when it is paused. The
     * player that was playing pauses by itself when it loses the phone's audio, as it does when
     * play is pressed in the other app.
     */
    private fun onOpenPlayerSelected(entryId: String) {
        UnfinishedEntry.id(entryId)?.let { id ->
            val item = longContent.items.firstOrNull { it.id == id }
            if (item != null) {
                continueUnfinished(item)
            } else {
                lifecycleScope.launchWithPlayServicesErrorHandling(this) { sendOpenPlayersToWatch() }
            }
            return
        }
        // A list sent before this service was recreated names sessions it no longer knows; the
        // app it belonged to is the closest thing to what was picked.
        val token = offeredPlayers[entryId]
                ?: mediaSessionProvider.controllerForPackage(entryId.substringBefore('|'))?.sessionToken
        if (token == null || !mediaSessionProvider.choose(token)) {
            // Closed since the list was sent: show what is open now.
            lifecycleScope.launchWithPlayServicesErrorHandling(this) { sendOpenPlayersToWatch() }
            return
        }
        startPickedPlayer(token)
    }

    private fun startPickedPlayer(token: MediaSession.Token) {
        val picked = { mediaSessionProvider.openSessions().firstOrNull { it.sessionToken == token } }
        val controller = picked()?.takeUnless { it.isPlaying() } ?: return
        // A shortcut still on its way would start its own music over this.
        shortcutPlaybackJob?.cancel()
        pendingShortcutShuffle = null
        shortcutPlaybackJob = lifecycleScope.launch {
            controller.transportControls.play()
            delay(PICKED_PLAYER_ANSWER_MS)
            // Some players answer only the button of a headset.
            picked()?.takeUnless { it.isPlaying() }?.let {
                it.dispatchMediaButtonEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY))
                it.dispatchMediaButtonEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY))
            }
        }
    }

    /** Opens the playing app's library at the root, resetting any previous walk. */
    suspend fun openLibraryOnWatch() {
        libraryPath.clear()
        sendLibraryPageToWatch(null)
    }

    /**
     * Handles a row picked from a library page: folders walk deeper (or back up), tracks play.
     *
     * Playback goes through [MediaBrowserPlayback] rather than `playFromMediaId` on the tracked
     * controller, for the reason that class documents - it is the only route that works when the
     * player has no live session yet, which is exactly the state a user browsing from the wrist is
     * often in.
     */
    private suspend fun onLibraryEntrySelected(entryId: String, startNewWalk: Boolean = false) {
        // A row picked out of search results starts its own walk: the previous path (if any) leads
        // somewhere unrelated, so "Back" from an artist reached by searching should return to the
        // library root, never to whatever folder was last browsed.
        if (startNewWalk) {
            libraryPath.clear()
        }
        if (!LibraryEntry.isBrowsable(entryId)) {
            val mediaId = LibraryEntry.mediaId(entryId) ?: return
            val packageName = currentMediaController?.packageName ?: return
            MediaBrowserPlayback.playMediaId(this, packageName, mediaId)
            return
        }

        if (entryId == LibraryEntry.UP) {
            libraryPath.removeLastOrNull()
        } else {
            LibraryEntry.mediaId(entryId)?.let { libraryPath += it }
        }
        sendLibraryPageToWatch(libraryPath.lastOrNull())
    }

    private suspend fun sendSearchResultsToWatch(results: List<android.support.v4.media.MediaBrowserCompat.MediaItem>) {
        // Encoded exactly like a library page, and handled by the same selection path. A search
        // result is frequently *browsable* rather than playable - an artist or an album row - and
        // sending those as playable was why picking an artist from a watch search did nothing:
        // playFromMediaId on a folder node has nothing to play. Marked browsable, the same row now
        // walks into that artist's albums instead.
        val entries = results.take(20)
                .filter { it.mediaId != null }
                .map { item ->
                    CustomList.ListEntry.newBuilder()
                            .setEntryId(
                                    if (item.isBrowsable) LibraryEntry.browsable(item.mediaId!!)
                                    else LibraryEntry.playable(item.mediaId!!))
                            .setEntryTitle(item.description.title?.toString() ?: "")
                            .setEntrySubtitle(item.description.subtitle?.toString() ?: "")
                            .build()
                }

        val listEntries = entries.ifEmpty {
            listOf(
                    CustomList.ListEntry.newBuilder()
                            .setEntryId(CustomLists.SPECIAL_ITEM_ERROR)
                            .setEntryTitle(getString(R.string.error_search_no_results))
                            .build()
            )
        }

        transmitCustomList(CustomLists.SEARCH_RESULTS, listEntries)
    }

    /**
     * Publishes one custom list to the watch.
     *
     * The timestamp is what makes the watch treat this as a *new* list worth opening the menu for
     * (see MainActivity.customListListener), so every page of a browse walk gets its own - an
     * unchanged timestamp would leave an open menu showing the previous level.
     */
    private suspend fun transmitCustomList(
            listId: String,
            entries: List<CustomList.ListEntry>,
            /** The picture of each entry, by position. */
            icons: List<ByteArray?> = emptyList()
    ) {
        val protoData = CustomList.newBuilder()
                .addAllActions(entries)
                .setListId(listId)
                .setListTimestamp(System.currentTimeMillis())
                .build()

        val putDataRequest = PutDataRequest.create(CommPaths.DATA_CUSTOM_LIST)
        putDataRequest.data = protoData.toByteArray()
        icons.forEachIndexed { index, png ->
            png?.let { putDataRequest.putAsset(index.toString(), Asset.createFromBytes(it)) }
        }
        // Somebody is looking at the watch waiting for this. Without the mark Android sends it
        // when it suits the radio: on a real watch, after three seconds or after more than fourteen.
        putDataRequest.setUrgent()

        Wearable.getDataClient(this).putDataItem(putDataRequest).await()
    }

    override fun onMessageReceived(event: MessageEvent) {
        WatchCommandDelivery.receive(this, event)
    }

    private fun executeWatchCommand(event: WatchCommand) {
        Timber.d("Message %s", event.path)

        if (event.path == CommPaths.MESSAGE_ACK) return
        // Stay reachable on a locked phone throughout playback and the selected pause interval.
        val closed = event.path == CommPaths.MESSAGE_WATCH_CLOSED
        notificationLifetime.watchConnectionChanged(closed)
        if (closed) {
            watchScreens.forget(event.sourceNodeId)
            watchScreenOpen = false
            return
        }

        when (event.path) {
            CommPaths.MESSAGE_CHANGE_VOLUME -> {
                updateVolume(FloatPacker.unpackFloat(event.data))
            }
            CommPaths.MESSAGE_ADJUST_VOLUME -> {
                adjustVolume(ByteBuffer.wrap(event.data).int)
            }
            CommPaths.MESSAGE_SEEK_TO -> {
                seekTo(ByteBuffer.wrap(event.data).long)
            }
            CommPaths.MESSAGE_SEEK_RELATIVE -> {
                seekRelative(ByteBuffer.wrap(event.data).long)
            }
            CommPaths.MESSAGE_SET_PLAYBACK_SPEED -> {
                setPlaybackSpeed(FloatPacker.unpackFloat(event.data))
            }
            CommPaths.MESSAGE_SET_SLEEP_TIMER -> {
                onWearerAsleep(false)
                sleepTimer.set(ByteBuffer.wrap(event.data).long.toInt())
                // Waiting for the end of the track needs a first reading of it now, not at the
                // player's next state - which, for one that publishes only on events, may not come
                // before the track is over.
                if (sleepTimer.atTrackEnd) {
                    currentMediaController?.let { buildMusicStateAndTransmit(it, "sleep timer set") }
                }
            }
            CommPaths.MESSAGE_REQUEST_SLEEP_TIMER -> {
                sendSleepTimerState()
            }
            CommPaths.MESSAGE_TOGGLE_PLAY_PAUSE -> {
                togglePlayPause()
            }
            CommPaths.MESSAGE_PAUSE -> {
                pausePlayback("The watch was taken off")
            }
            CommPaths.MESSAGE_ASLEEP -> {
                onWearerAsleep(event.data.firstOrNull() == 1.toByte())
            }
            CommPaths.MESSAGE_SKIP_NEXT -> {
                skipVerified(next = true)
            }
            CommPaths.MESSAGE_SKIP_PREVIOUS -> {
                skipVerified(next = false)
            }
            CommPaths.MESSAGE_QUICK_ACTION -> {
                executeQuickAction(String(event.data, Charsets.UTF_8))
            }
            CommPaths.MESSAGE_EXECUTE_ACTION -> {
                executeAction(ButtonInfo(WatchActions.ProtoButtonInfo.parseFrom(event.data)))
            }
            CommPaths.MESSAGE_EXECUTE_MENU_ACTION -> {
                executeMenuAction(ByteBuffer.wrap(event.data).int)
            }
            CommPaths.MESSAGE_WATCH_OPENED -> {
                onWatchVisibility(event.sourceNodeId, WatchVisibility.decode(event.data))
                buildMusicStateAndTransmit(currentMediaController, "watch app opened")
            }
            CommPaths.MESSAGE_WATCH_CLOSED_MANUALLY -> {
                onWatchSwipeExited()
            }
            CommPaths.MESSAGE_CUSTOM_LIST_ITEM_SELECTED -> {
                onCustomMenuItemPresed(CustomListItemAction.parseFrom(event.data), event.sourceNodeId)
            }
            CommPaths.MESSAGE_RESOLVE_STREAMING_SHORTCUT -> {
                val request = CustomListItemAction.parseFrom(event.data)
                if (request.listId == CustomLists.PLAYLIST_SHORTCUTS) {
                    onCustomMenuItemPresed(request, event.sourceNodeId, openOnly = true)
                }
            }
            CommPaths.MESSAGE_OPEN_PLAYBACK_QUEUE -> {
                // Payload is the number of entries the watch wants, added for "load more". Older
                // watch builds send none at all, which reads back as the default first page.
                val requested = event.data
                        ?.takeIf { it.size >= 4 }
                        ?.let { ByteBuffer.wrap(it).int }
                        ?: DEFAULT_QUEUE_PAGE_SIZE
                openPlaybackQueueOnWatch(requested)
            }
            CommPaths.MESSAGE_OPEN_PLAYERS -> {
                lifecycleScope.launchWithPlayServicesErrorHandling(this) {
                    answerOpenPlayers(event.sourceNodeId)
                }
            }
            CommPaths.MESSAGE_AUDIO_OUTPUTS -> {
                lifecycleScope.launchWithPlayServicesErrorHandling(this) {
                    answerAudioOutputs(event.sourceNodeId)
                }
            }
            CommPaths.MESSAGE_REQUEST_AUDIO_OUTPUT -> {
                lifecycleScope.launchWithPlayServicesErrorHandling(this) {
                    answerAudioOutputInUse(event.sourceNodeId)
                }
            }
            CommPaths.MESSAGE_PLAY_FROM_SEARCH -> {
                playFromSearch(String(event.data, Charsets.UTF_8))
            }
            CommPaths.MESSAGE_SET_SCREEN_FACE -> {
                applyScreenFaceFromWatch(String(event.data, Charsets.UTF_8))
            }
            CommPaths.MESSAGE_DELETE_CUSTOM_LIST_ITEM -> {
                onCustomMenuItemDeleted(
                        CustomListItemAction.parseFrom(event.data), event.sourceNodeId)
            }
            CommPaths.MESSAGE_REQUEST_LYRICS -> {
                sendLyricsToWatch(LyricsRequest.parseFrom(event.data))
            }
            CommPaths.MESSAGE_REQUEST_PLAYBACK_SYNC -> {
                sendPlaybackSyncToWatch(ByteBuffer.wrap(event.data).long)
            }
            CommPaths.MESSAGE_REQUEST_TRACK_METADATA -> {
                sendTrackMetadataToWatch(TrackMetadata.parseFrom(event.data))
            }
        }
    }

    @TargetApi(Build.VERSION_CODES.O)
    private fun createErrorChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return
        }

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val errorChannel = NotificationChannel(KEY_NOTIFICATION_CHANNEL_ERRORS,
                getString(R.string.error_notifications),
                NotificationManager.IMPORTANCE_DEFAULT)
        notificationManager.createNotificationChannel(errorChannel)
    }

    /**
     * Has the session read again when [decision]'s wait is over, unless an earlier re-read is
     * already due. Logs, at most once a minute, when the budget rather than the spacing holds a
     * state back: nothing ordinary gets there, so whatever does is the thing to look at, and the
     * warning names what asked for the transmissions that spent it.
     */
    private fun schedulePacedTransmit(
            decision: MusicTransmitPacer.Decision.Wait,
            trigger: String,
            nowMs: Long
    ) {
        pacedTransmitTrigger = trigger
        if (decision.overBudget &&
                (lastPacingWarningMs == 0L || nowMs - lastPacingWarningMs >= PACING_WARNING_INTERVAL_MS)) {
            lastPacingWarningMs = nowMs
            Timber.w("Music state transmissions over budget: holding the next for %d ms (asked by %s). " +
                    "Causes of the last %d: %s", decision.atMs - nowMs, trigger,
                    recentTransmitTriggers.size, summarizeTriggers(recentTransmitTriggers))
        }
        if (pacedTransmitAtMs != 0L && pacedTransmitAtMs <= decision.atMs) return
        pacedTransmitHandler.removeCallbacks(pacedTransmit)
        pacedTransmitAtMs = decision.atMs
        pacedTransmitHandler.postDelayed(pacedTransmit, (decision.atMs - nowMs).coerceAtLeast(0L))
    }

    private fun cancelPacedTransmit() {
        if (pacedTransmitAtMs == 0L) return
        pacedTransmitAtMs = 0L
        pacedTransmitHandler.removeCallbacks(pacedTransmit)
    }

    private fun rememberTransmitTrigger(trigger: String) {
        recentTransmitTriggers.addLast(trigger)
        while (recentTransmitTriggers.size > RECENT_TRIGGERS_KEPT) recentTransmitTriggers.removeFirst()
    }

    /** "metadata of playing app#token x12, ..." - numbers blanked so positions do not split a cause. */
    private fun summarizeTriggers(triggers: Collection<String>): String =
            triggers.groupingBy { it.replace(Regex("\\b\\d+\\b"), "#") }
                    .eachCount()
                    .entries
                    .sortedByDescending { it.value }
                    .joinToString { "${it.key} x${it.value}" }

    /**
     * Names the player's own drawings in [state] and hands their bytes to [assets]. They come from
     * what is remembered of the player, so play and pause are both there whatever the music does,
     * and an icon the watch already holds is never waited for. The full notification row is read
     * even when Quick actions shows a different set of commands.
     */
    private fun attachPlayerIcons(
            state: MusicState.Builder,
            assets: MutableMap<String, ByteArray>,
            jump: com.svartifoss.snfell.common.TrackButtonJump?,
            notification: List<PlayerNotificationButton>,
            packageName: String,
            playback: PlaybackState?
    ) {
        val icons = PlayerIconStore.of(this, packageName)
        val now = android.os.SystemClock.elapsedRealtime()
        val playing = playback.playingOrPaused()
        var learned = icons.learn(notification.map { PlayerButtons.read(it.label) }, playing, now) {
            notification[it].iconPng
        }
        if (!icons.isComplete(playerIconActions, jump)) {
            val custom = playback?.customActions.orEmpty()
            if (icons.learn(custom.map(sessionContent::buttonOf), playing, now, fromSession = true) {
                        MediaNotificationActions.loadRemoteActionIcon(
                                this, packageName, custom[it].icon, customActionSemantic(custom[it]))
                    }) learned = true
        }
        if (learned) PlayerIconStore.save(this, packageName)
        for ((action, icon) in icons.forActions(playerIconActions, jump)) {
            assets[icon.key] = icon.png
            state.putPlayerIconKeys(action, icon.key)
        }
        liveRecheckHandler.removeCallbacks(playerIconRecheck)
        icons.settlesInMs(now)?.let { liveRecheckHandler.postDelayed(playerIconRecheck, it) }
    }

    /**
     * Puts [png] on [action]: always its key, and the bytes inline only for a watch that cannot
     * resolve the key - everything before the build that sets `WatchInfo.actionIconsByKey`, and any
     * watch whose info has not arrived yet. For one that can, the bytes go into [assets], which
     * transmitToWear attaches to the DataItem. See `MediaAction.iconKey` in music.proto.
     */
    private fun attachActionIcon(
            action: MediaAction.Builder,
            png: ByteArray?,
            byKey: Boolean,
            assets: MutableMap<String, ByteArray>
    ) {
        if (png == null || png.isEmpty()) return
        val key = MediaActionIcons.keyFor(png)
        action.iconKey = key
        if (byKey) {
            assets[key] = png
        } else {
            action.iconPng = ByteString.copyFrom(png)
        }
    }

    /** Whether two covers are the same picture: the same object, or the same size and pixels. A
     *  cover that cannot be compared (recycled under us) counts as changed, which only costs one
     *  transmission. */
    private fun Bitmap?.sameCoverAs(other: Bitmap?): Boolean = when {
        this === other -> true
        this == null || other == null -> false
        else -> try {
            sameAs(other)
        } catch (e: IllegalStateException) {
            false
        }
    }

    /** ByteArray equality by content - the source-icon PNGs are fresh arrays each rasterization. */
    private fun ByteArray?.contentEqualsNullable(other: ByteArray?): Boolean = when {
        this === other -> true
        this == null || other == null -> false
        else -> contentEquals(other)
    }

    /** A Bitmap's identity and size for the transmission log: the dedupe compares covers by
     *  reference, so the same pixels in a new object and a different cover read the same there. */
    private fun bitmapLogLabel(bitmap: Bitmap?): String =
            if (bitmap == null) "none"
            else "${Integer.toHexString(System.identityHashCode(bitmap))} ${bitmap.width}x${bitmap.height}"

    /** Size and content digest of bytes about to travel, for the transmission log. */
    private fun bytesLogLabel(bytes: ByteArray?): String =
            if (bytes == null) "none" else "${bytes.size} B ${Integer.toHexString(bytes.contentHashCode())}"

    private val volumeContentObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean, uri: Uri?) {
            // content://settings/system/<key>; a change of the whole table names no key.
            if (!VolumeSettings.concerns(uri?.pathSegments?.getOrNull(1))) return
            val controller = currentMediaController
            val info = controller?.playbackInfo
            val newVolume = info?.currentVolume
            // A mute, or a volume the safety limit stopped holding, can change what the watch is
            // told without the session's own volume moving.
            if (newVolume != currentVolume || (controller != null &&
                            phoneAudioBlock(info).code != previousMusicState?.audioBlock)) {
                buildMusicStateAndTransmit(controller, "volume changed")
            }
        }
    }
}
