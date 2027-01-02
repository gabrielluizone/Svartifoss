package com.svartifoss.snfell.watch.communication

import kotlin.math.abs

/**
 * Keeps the volume the watch has just set on its screen while the phone catches up.
 *
 * A change is drawn the moment it is made. The phone's reports leave it at most about once a
 * second, so while a control turns they name levels it has already left, and taking each at its
 * word pulled the bar back and forth under the finger. A report that disagrees therefore waits
 * until the control has rested for [HOLD_MS], and only the last one counts: by then it is where
 * the phone stayed, for instance because it would not go any louder.
 *
 * Times are this watch's own clock.
 */
internal class VolumeHold {
    private var asked = 0f
    private var until = Long.MIN_VALUE
    private var waiting: Float? = null

    /** A control of the watch has set [volume]. */
    fun asked(volume: Float, nowMs: Long) {
        asked = volume
        until = nowMs + HOLD_MS
        waiting = null
    }

    /** What to show now that the phone reports [volume], or null to leave what is shown. */
    fun reported(volume: Float, nowMs: Long): Float? {
        if (nowMs >= until) return volume
        // Less than any output's level, and more than the rounding of a fraction.
        waiting = volume.takeIf { abs(it - asked) > SAME }
        return null
    }

    /** What to show once the control has rested, or null when the phone agreed or said nothing. */
    fun rested(nowMs: Long): Float? {
        if (nowMs < until) return null
        return waiting.also { waiting = null }
    }

    companion object {
        /** Past the phone's pause between two reports, with room for both trips over Bluetooth. */
        const val HOLD_MS = 1_500L
        private const val SAME = 0.002f
    }
}
