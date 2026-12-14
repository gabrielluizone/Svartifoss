package com.svartifoss.snfell.music

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Owns the phone's foreground state independently of the watch's paused-track shortcut.
 * Called on the main thread. A short gap between tracks should leave the notification in
 * place, but repeated idle updates (volume, metadata, watch sync) must never extend the gap.
 */
internal class PlaybackNotificationLifetime(
        private val scope: CoroutineScope,
        private val show: () -> Boolean,
        private val hide: () -> Unit
) {
    private var pendingHide: Job? = null
    private var started = false
    private var wasPlaying = false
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

    fun playbackChanged(playing: Boolean) {
        if (!started) return
        if (playing) {
            pendingHide?.cancel()
            pendingHide = null
            // A background promotion can be refused. Keep handling commands and retry on the
            // next playback start, without asking Android again on every position update.
            if (!visible && !wasPlaying) visible = show()
        } else if (visible && pendingHide == null) {
            pendingHide = scope.launch {
                delay(3_000L)
                pendingHide = null
                visible = false
                hide()
            }
        }
        wasPlaying = playing
    }

    fun stop() {
        started = false
        pendingHide?.cancel()
        pendingHide = null
        visible = false
        hide()
    }
}
