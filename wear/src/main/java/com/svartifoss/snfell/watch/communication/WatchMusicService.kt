package com.svartifoss.snfell.watch.communication

import android.annotation.TargetApi
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.asFlow
import androidx.lifecycle.lifecycleScope
import androidx.wear.ongoing.OngoingActivity
import androidx.wear.ongoing.Status
import com.matejdro.wearutils.preferences.definition.Preferences
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.displayArtist
import com.svartifoss.snfell.common.PausedHoldPolicy
import com.svartifoss.snfell.watch.config.PreferencesBus
import com.svartifoss.snfell.watch.input.FallingAsleep
import com.svartifoss.snfell.watch.input.PinchGestures
import com.svartifoss.snfell.watch.input.StillArm
import com.svartifoss.snfell.watch.input.Wrist
import com.svartifoss.snfell.watch.view.MainActivity
import com.svartifoss.snfell.watch.util.WatchLanguage
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject
import com.svartifoss.snfell.common.R as commonR

/** Why [WatchMusicService] is currently staying alive - see [resolveServiceHold]. */
internal enum class ServiceHold {
    /** Something needs the connection right now: a screen is open, or music is playing. */
    ACTIVE,

    /** Nothing needs it this instant, but there is a real paused track to come back to. */
    PAUSED_TRACK,

    /** No track at all. */
    IDLE
}

/**
 * Decides how long the service may live for. Splitting "paused with a track" out of plain idle is
 * what keeps an ordinary pause from evicting the app: with the screen off the UI unbinds
 * ([UiOpenServiceConnection] only collects while STARTED) and `playing` is false, so the old
 * `uiOpen || musicPlaying` test dropped straight to idle and killed the foreground notification -
 * taking the watch-face OngoingActivity chip and the proxy [WatchMediaSession] with it - 30
 * seconds after the user pressed pause.
 */
internal fun resolveServiceHold(
        uiOpen: Boolean,
        musicPlaying: Boolean,
        hasTrack: Boolean
): ServiceHold = when {
    uiOpen || musicPlaying -> ServiceHold.ACTIVE
    hasTrack -> ServiceHold.PAUSED_TRACK
    else -> ServiceHold.IDLE
}

/** Recalculate an edited hold from the original pause, even when changing from "always". */
internal class PausedTrackTimeout {
    private var pausedSince: Long? = null

    fun remainingMs(hold: ServiceHold, durationMs: Long, nowMs: Long): Long? {
        if (hold != ServiceHold.PAUSED_TRACK) {
            pausedSince = null
            return if (hold == ServiceHold.IDLE) SERVICE_TIMEOUT else null
        }

        val start = pausedSince ?: nowMs.also { pausedSince = it }
        return when (durationMs) {
            PausedHoldPolicy.FOREVER -> null
            PausedHoldPolicy.NO_HOLD -> SERVICE_TIMEOUT
            else -> (durationMs - (nowMs - start)).coerceAtLeast(0L)
        }
    }
}

@AndroidEntryPoint
class WatchMusicService : LifecycleService() {
    @Inject
    internal lateinit var phoneConnection: PhoneConnection

    private val uiFlow = MutableSharedFlow<Unit>()

    private var serviceTimeoutJob: Job? = null

    private lateinit var mediaSession: WatchMediaSession

    private var lastGlanceableFingerprint: String? = null

    private var foregroundActive = false
    private var hideWhileIdle = false
    private var lastOngoingTrackText: String? = null
    private var lastOngoingIconMoves = false

    /**
     * Whether the shortcut's equalizer bars move, on the watch face and in the recents list. They
     * move while the music plays and stand still in a pause, which can last for hours with the
     * watch face in view. A pause counts only after [PAUSED_ICON_DELAY_MS]: many players pause for
     * a moment at every track change, and each change of icon posts the notification again.
     */
    private var ongoingIconMoves = false
    private var pausedIconJob: Job? = null

    private val fallingAsleep by lazy { FallingAsleep(this, ::reportAsleep) }
    private var asleepJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        active = true

        // Proxy MediaSession so the phone's playback shows up in the system Media Controls app and
        // the Wear OS media surfaces. State is pushed from PhoneConnection; controls forward back.
        // Its token is deliberately not attached to the notification - see createWearNotification().
        mediaSession = WatchMediaSession(this, phoneConnection, lifecycleScope)
        phoneConnection.musicState.observe(this) { resource ->
            val state = resource?.data
            mediaSession.update(state, phoneConnection.albumArt.value)

            // Recents/launcher shows the OngoingActivity *status text* under the app name - not
            // the media session metadata - so it must be re-posted whenever the track changes.
            refreshOngoingStatus()

            // Keep the glanceable surfaces (Tile, album-art complication) in sync - but only when
            // a field they actually render changed. The phone transmits state on every volume
            // step and seek too; update requests are rate-limited by the system, so spamming one
            // per state change could get the request that carries a new track/cover dropped.
            val fingerprint =
                    "${state?.title}|${state?.displayArtist()}|${state?.playing}|" +
                            "${state?.albumArtPending}|${resource?.status}"
            if (fingerprint != lastGlanceableFingerprint) {
                lastGlanceableFingerprint = fingerprint
                GlanceableSurfaces.requestUpdate(this)
            }
            GlanceableSurfaces.onMusicState(this, state)
        }
        phoneConnection.albumArt.observe(this) { albumArt ->
            mediaSession.update(phoneConnection.musicState.value?.data, albumArt)
            GlanceableSurfaces.requestComplicationUpdate(this)
        }

        createWearNotification()
        PinchGestures.start(this, phoneConnection)
        Wrist.start(this) { worn ->
            PinchGestures.refresh()
            if (!worn) pauseOffWrist()
            watchForSleep()
        }
        lifecycleScope.launch {
            PreferencesBus.asFlow().collect { watchForSleep() }
        }

        lifecycleScope.launch {
            val uiOpenFlow = uiFlow.subscriptionCount
                    .map { it > 0 }

            val pausedHold = PreferencesBus.asFlow().map { prefs ->
                PausedHoldPolicy.holdMillis(Preferences.getString(prefs, MiscPreferences.WEAR_PAUSED_HOLD))
            }.distinctUntilChanged()

            val timeout = PausedTrackTimeout()
            combine(uiOpenFlow, phoneConnection.musicState.asFlow(), pausedHold) { uiOpen, resource, duration ->
                // Read playing and title from one snapshot. An error message is not a track.
                val state = resource.data?.takeUnless { it.error }
                val hold = resolveServiceHold(uiOpen, state?.playing == true, !state?.title.isNullOrBlank())
                hold to if (hold == ServiceHold.PAUSED_TRACK) duration else PausedHoldPolicy.NO_HOLD
            }.distinctUntilChanged().collect { (hold, duration) ->
                serviceTimeoutJob?.cancel()
                val remaining = timeout.remainingMs(hold, duration, SystemClock.elapsedRealtime())
                hideWhileIdle = hold == ServiceHold.IDLE ||
                        (hold == ServiceHold.PAUSED_TRACK && duration == PausedHoldPolicy.NO_HOLD)
                if (hideWhileIdle) removeWearNotification() else createWearNotification()
                if (remaining != null) startTimeout(remaining)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val result = super.onStartCommand(intent, flags, startId)

        // Every ContextCompat.startForegroundService() aimed at this service (IdleMessageListener,
        // MusicStateListenerService) must be answered with a startForeground() call - even when
        // the service was already running, and especially when it was running *demoted* (after
        // removeWearNotification()). Missing it crashes with
        // "Context.startForegroundService() did not then call Service.startForeground()".
        // A duplicate start while idle must not bring back a dismissed chip.
        createWearNotification()
        if (hideWhileIdle) removeWearNotification()

        // The phone asks for this start when its own service begins playing, usually with this
        // watch's screen off, and that service has not heard so yet.
        phoneConnection.repeatClosedScreens()

        return result
    }

    override fun onDestroy() {
        active = false
        fallingAsleep.stop()
        Wrist.stop()
        PinchGestures.stop()
        if (::mediaSession.isInitialized) {
            mediaSession.release()
        }
        super.onDestroy()
    }

    /**
     * The "Title • Artist" line shown in the notification and as the OngoingActivity status
     * (which is what recents/the launcher render under the app name), or null when there is
     * no valid track to show.
     */
    private fun currentTrackText(): String? {
        val state = phoneConnection.musicState.value?.data ?: return null
        if (state.error || state.title.isBlank()) {
            return null
        }
        val artist = state.displayArtist()
        return if (artist.isNotBlank()) {
            "${state.title} • $artist"
        } else {
            state.title
        }
    }

    /** Follows the music with the shortcut's text and icon - see [ongoingIconMoves]. */
    private fun refreshOngoingStatus() {
        if (isMusicPlaying()) {
            pausedIconJob?.cancel()
            pausedIconJob = null
            ongoingIconMoves = true
        } else if (ongoingIconMoves && pausedIconJob == null) {
            pausedIconJob = lifecycleScope.launch {
                delay(PAUSED_ICON_DELAY_MS)
                pausedIconJob = null
                ongoingIconMoves = false
                repostOngoingIfChanged()
                watchForSleep()
            }
        }
        repostOngoingIfChanged()
        watchForSleep()
    }

    /** Listens for a wearer who falls asleep while it is wanted, music plays and the sensor feels
     *  the wrist: a watch on a table lies still too. The short pause some players make between two
     *  songs must not start the wait again, so this follows [ongoingIconMoves]. */
    private fun watchForSleep() {
        val minutes = PreferencesBus.value
                ?.let { StillArm.minutesFrom(Preferences.getString(it, MiscPreferences.WEAR_PAUSE_ASLEEP)) } ?: 0
        fallingAsleep.watchFor(if (ongoingIconMoves && Wrist.surelyWorn) minutes else 0)
    }

    private fun reportAsleep(asleep: Boolean) {
        Timber.i(if (asleep) "The wearer seems asleep" else "The wearer moved again")
        val before = asleepJob
        asleepJob = lifecycleScope.launch {
            // In order, or the music would fade although the wearer moved.
            before?.join()
            try {
                phoneConnection.sendAsleep(asleep)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.w(e, "Could not tell the phone about the wearer's sleep")
            }
        }
    }

    /** Putting the watch back on does not start the music again: that may be the next morning. */
    private fun pauseOffWrist() {
        val preferences = PreferencesBus.value ?: return
        if (!Preferences.getBoolean(preferences, MiscPreferences.WEAR_PAUSE_OFF_WRIST)) return
        if (!isMusicPlaying()) return
        lifecycleScope.launch {
            try {
                phoneConnection.sendPause()
                Timber.i("Paused because the watch was taken off")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.w(e, "Could not pause after the watch was taken off")
            }
        }
    }

    private fun isMusicPlaying(): Boolean =
            phoneConnection.musicState.value?.data?.let { it.playing && !it.error } == true

    /**
     * Re-posts the foreground notification when what it shows changed. The OngoingActivity status
     * and icon are baked into the posted notification, so a change requires a re-post; skipping
     * the rest keeps volume/seek state updates from churning the notification.
     */
    private fun repostOngoingIfChanged() {
        if (!foregroundActive) return
        if (currentTrackText() == lastOngoingTrackText && ongoingIconMoves == lastOngoingIconMoves) {
            return
        }
        createWearNotification()
    }

    private fun createWearNotification() {
        val openAppIntent = Intent(this, MainActivity::class.java)

        val openAppPendingIntent = PendingIntent.getActivity(this,
                1,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val trackText = currentTrackText()

        createNotificationChannel()
        val notificationBuilder = NotificationCompat.Builder(this, KEY_NOTIFICATION_CHANNEL)
                .setContentTitle(WatchLanguage.localized(this)
                        .getString(commonR.string.music_control_active))
                .setContentIntent(openAppPendingIntent)
                .setSmallIcon(R.drawable.ic_notification_bars)
                .setOngoing(true)
                // Deliberately not a MediaStyle notification. Wear OS turns any media notification
                // into an ongoing activity of its own ("Wear creates Ongoing Activities
                // automatically for media apps"), so binding this one to the proxy session's token
                // put a second entry beside the OngoingActivity below: two Svartifoss items in
                // Samsung's Now Bar and a chooser on every tap. Google's rule for exactly this case
                // is that a watch must not post a media notification while the media plays on the
                // phone. The session stays active without it - only the style was the trigger.
                // WatchServiceNotificationContractTest pins both halves.

        if (trackText != null) {
            notificationBuilder.setContentText(trackText)
        }

        val iconMoves = ongoingIconMoves
        val ongoingActivityBuilder = OngoingActivity.Builder(this, NOTIFICATION_ID_PERSISTENT, notificationBuilder)
                .setStaticIcon(R.drawable.ic_notification_bars)
                .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
                .setTouchIntent(openAppPendingIntent)

        // The animated icon is what the interactive watch face's ongoing-activity indicator
        // shows (faces that don't animate fall back to the static one, as does ambient) - the
        // same 3-bar equalizer the in-app Up Next button plays. Only while the music plays: the
        // watch face draws it for as long as it is on screen, and bars that move beside paused
        // music also say the wrong thing.
        if (iconMoves) {
            ongoingActivityBuilder.setAnimatedIcon(commonR.drawable.ic_equalizer_bars_animated)
        }

        // Without an explicit Status the launcher falls back to the notification content text,
        // which historically was empty here - that's why recents showed no track name. Set the
        // track as the status so recents always has it (and stays in sync via
        // refreshOngoingStatus()).
        if (trackText != null) {
            ongoingActivityBuilder.setStatus(
                    Status.Builder()
                            .addPart("track", Status.TextPart(trackText))
                            .build()
            )
        }

        ongoingActivityBuilder.build().apply(this)

        // ServiceCompat passes the FGS type on API 29+ (required on API 34+) and is a no-op
        // arg on older versions, so this stays correct across the minSdk 25..34 range.
        //
        // This can run while the app is fully backgrounded (e.g. the combine flow flips to active
        // because the phone resumed playback while the UI is closed). On API 31+ starting a
        // foreground service from the background can be refused with
        // ForegroundServiceStartNotAllowedException (an IllegalStateException) - catch it so a
        // refusal doesn't crash the service. It stays a plain bound/started service; the
        // manifest-registered MusicStateListenerService still keeps the Tile/complication fresh.
        try {
            ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID_PERSISTENT,
                    notificationBuilder.build(),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
            foregroundActive = true
            lastOngoingTrackText = trackText
            lastOngoingIconMoves = iconMoves
        } catch (e: IllegalStateException) {
            Timber.w(e, "Could not promote WatchMusicService to foreground from background")
        }
    }

    private fun removeWearNotification() {
        foregroundActive = false
        lastOngoingTrackText = null
        stopForeground(true)
    }

    private fun startTimeout(delayMs: Long) {
        serviceTimeoutJob = lifecycleScope.launch {
            delay(delayMs)

            stopSelf()
        }
    }

    override fun onBind(intent: Intent): IBinder {
        super.onBind(intent)

        // Promotes the bind into a *started* service, so it outlives the screen that bound it
        // rather than dying with the last unbind. That start is refused with
        // BackgroundServiceStartNotAllowedException when the process is already background-idle
        // (Android 12+), and a throw from onBind takes the whole process down - the system
        // reports it as "Unable to bind to service ... with Intent". Nothing here is worth a
        // crash: refused only means this instance lives exactly as long as its binding, which
        // is the correct lifetime for the screen that asked for it.
        try {
            startService(Intent(this, WatchMusicService::class.java))
        } catch (e: IllegalStateException) {
            Timber.w(e, "Could not keep the service started past its binding")
        }

        return Binder(this)
    }

    @TargetApi(Build.VERSION_CODES.O)
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return
        }

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager


        val persistentChannel = NotificationChannel(KEY_NOTIFICATION_CHANNEL,
                WatchLanguage.localized(this).getString(commonR.string.music_control),
                NotificationManager.IMPORTANCE_MIN)
        notificationManager.createNotificationChannel(persistentChannel)
    }

    class Binder(private val service: WatchMusicService) : android.os.Binder() {
        val uiOpenFlow: Flow<Unit>
            get() = service.uiFlow
    }

    companion object {
        /**
         * Whether an instance is currently running (same-process flag, mirroring the phone-side
         * MusicService.active) - lets MusicStateListenerService skip redundant foreground starts.
         */
        @Volatile
        var active = false
            private set
    }
}


private const val NOTIFICATION_ID_PERSISTENT = 1
private const val KEY_NOTIFICATION_CHANNEL = "Service_Channel"

private const val SERVICE_TIMEOUT = 30_000L

/** How long a pause lasts before the shortcut's bars stop moving. */
private const val PAUSED_ICON_DELAY_MS = 3_000L
