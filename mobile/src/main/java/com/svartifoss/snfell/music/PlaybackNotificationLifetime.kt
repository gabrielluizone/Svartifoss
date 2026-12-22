package com.svartifoss.snfell.music

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Phone-only. The watch face shortcut and the watch UI have independent timeouts. */
internal data class PlaybackNotificationPolicy(
        val delayMs: Long? = 3_000L,
        val closeControls: Boolean = false
) {
    companion object {
        const val DURATION_KEY = "playback_notification_duration"
        const val CLOSE_KEY = "close_controls_after_pause"
        const val ALWAYS = "always"
        const val DEFAULT = "3"

        fun fromPreferences(duration: String?, close: Boolean): PlaybackNotificationPolicy {
            if (duration == ALWAYS) return PlaybackNotificationPolicy(delayMs = null)
            val seconds = duration?.toIntOrNull()?.takeIf { it > 0 } ?: DEFAULT.toInt()
            return PlaybackNotificationPolicy(seconds * 1_000L, close)
        }
    }
}

/**
 * Main thread only. Only playback or an explicit settings change can reset the idle timer.
 * A watch closing automatically must not cut short the phone's chosen foreground lifetime.
 */
internal class PlaybackNotificationLifetime(
        private val scope: CoroutineScope,
        private val show: () -> Boolean,
        private val hide: () -> Unit,
        private val stopService: (closeWatch: Boolean) -> Unit = {},
        private var policy: PlaybackNotificationPolicy = PlaybackNotificationPolicy()
) {
    private var pendingHide: Job? = null
    private var started = false
    private var wasPlaying = false
    private var watchClosed = false
    var visible = false
        private set

    /** Every foreground-service start needs its own promotion, including a start during a pause. */
    fun start(playing: Boolean): Boolean {
        if (!show()) return false
        started = true
        visible = true
        playbackChanged(playing)
        return true
    }

    fun configure(newPolicy: PlaybackNotificationPolicy) {
        if (newPolicy == policy) return
        policy = newPolicy
        if (!started || wasPlaying) return
        cancelTimeout()
        // If already hidden, honour an edit made from Settings immediately.
        if (!visible) visible = show()
        scheduleTimeout()
    }

    fun playbackChanged(playing: Boolean) {
        if (!started) return
        if (playing) {
            cancelTimeout()
            // Android can refuse a promotion. Retry on the next playback start only.
            if (!visible && !wasPlaying) visible = show()
        } else if (visible || wasPlaying) {
            scheduleTimeout()
        }
        wasPlaying = playing
    }

    fun watchConnectionChanged(closed: Boolean) {
        watchClosed = closed
        if (closed && started && !wasPlaying && !visible && pendingHide == null) {
            started = false
            stopService(false)
        }
    }

    private fun scheduleTimeout() {
        val timeout = policy.delayMs ?: return
        if (pendingHide != null) return
        pendingHide = scope.launch {
            delay(timeout)
            pendingHide = null
            if (visible) hide()
            visible = false
            if (policy.closeControls || watchClosed) {
                started = false
                stopService(policy.closeControls && !watchClosed)
            }
        }
    }

    private fun cancelTimeout() {
        pendingHide?.cancel()
        pendingHide = null
    }

    fun stop() {
        started = false
        cancelTimeout()
        if (visible) hide()
        visible = false
    }
}
