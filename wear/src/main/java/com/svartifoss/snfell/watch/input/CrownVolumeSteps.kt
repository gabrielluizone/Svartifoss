package com.svartifoss.snfell.watch.input

/**
 * A stepped bezel reports detents. A smooth crown can emit several samples per detent. Let
 * sensitivity control the repeat speed on those crowns, without queuing a burst after release.
 */
internal class CrownVolumeSteps {
    private var lastRequestMs = 0L
    private var lastDirection = 0
    private var pendingFrom: Float? = null

    fun accept(delta: Float, sensitivity: Float, timeMs: Long, discrete: Boolean): Boolean {
        if (!delta.isFinite() || delta == 0f || sensitivity <= 0f) return false
        val direction = if (delta > 0f) 1 else -1
        // The default sensitivity (0.4) gives an 80 ms interval. Reversals are immediate.
        val interval = (32f / sensitivity).toLong().coerceIn(40L, 240L)
        if (!discrete && direction == lastDirection && timeMs - lastRequestMs < interval) return false
        lastDirection = direction
        lastRequestMs = timeMs
        return true
    }

    fun awaitConfirmation(before: Float) {
        pendingFrom = before
    }

    /** Only a timely change in the requested direction can give the turn haptic feedback. */
    fun confirm(volume: Float, timeMs: Long): Float? {
        val before = pendingFrom ?: return null
        if ((volume - before) * lastDirection <= 0f) return null
        pendingFrom = null
        return before.takeIf { timeMs - lastRequestMs in 0L..1000L }
    }
}
