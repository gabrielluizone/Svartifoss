package com.svartifoss.snfell.watch.input

/**
 * Decodes the proprietary `mobvoi_pinch` format observed on the TicWatch Pro 5.
 *
 * A value of 2 already represents a completed double pinch; it must not be paired with another
 * event. Keep this filter across listener registrations: this on-change sensor can replay its
 * last value each time it is switched on. Sensor timestamps identify events without a debounce
 * that would discard another real gesture.
 */
internal class MobvoiPinchEventFilter {
    private var lastAcceptedTimestampNanos = 0L

    fun accept(timestampNanos: Long, values: FloatArray): Boolean {
        if (values.firstOrNull() != DOUBLE_PINCH_VALUE) return false
        if (timestampNanos <= lastAcceptedTimestampNanos) return false
        lastAcceptedTimestampNanos = timestampNanos
        return true
    }

    /**
     * [accept], for an event that has just arrived. All times are on the clock of
     * `SystemClock.elapsedRealtimeNanos`; the sensor should use it, and the TicWatch runs 14.5 s ahead.
     *
     * An on-change sensor reports its current value when it is switched on, as Android requires,
     * so the first event of a subscription may be the last pinch once more. The watermark above
     * only knows it within one process and with its original time. The sensor is switched on at
     * every glance at the watch, so a replay let through would run the action at each of them.
     * It is therefore judged by when the pinch happened: nobody finishes one within moments of
     * the screen turning on, and one older than the subscription is not new, however late it
     * comes. A refused event still raises the watermark.
     */
    fun acceptLive(timestampNanos: Long, values: FloatArray, registeredNanos: Long, nowNanos: Long): Boolean {
        if (!accept(timestampNanos, values)) return false
        // A time from the future means that this sensor counts on a clock of its own, and only
        // the arrival can be judged. With one that runs behind, only the first moments are lost.
        val happenedNanos = minOf(timestampNanos, nowNanos)
        return happenedNanos - registeredNanos >= REPLAY_WINDOW_NANOS ||
                nowNanos - registeredNanos >= REPLAY_LIMIT_NANOS
    }

    companion object {
        private const val DOUBLE_PINCH_VALUE = 2f

        /** A pinch from before this moment of a subscription is taken for the replay. */
        const val REPLAY_WINDOW_NANOS = 300_000_000L

        /** Long after the sensor was switched on there is nothing left to replay. */
        const val REPLAY_LIMIT_NANOS = 2_000_000_000L
    }
}
