package com.svartifoss.snfell.watch.view

import com.svartifoss.snfell.common.actions.StandardActions

/** Moving through the track by holding a button that goes back or ahead. */
object HoldSeek {
    /** How often the position on screen moves while the button is held. */
    const val TICK_MS = 150L

    /** From this length on there is a third speed. A song would be over before it helped. */
    const val LONG_TRACK_MS = 10 * 60_000L

    private const val SLOW_FOR_MS = 1_500L
    private const val FAST_FOR_MS = 3_000L

    /**
     * Which way holding a button moves: -1 back, 1 ahead, and 0 when a press on it has nothing to
     * do with the position. [offsetMs] is what the press itself moves by, if it does.
     */
    fun direction(actionKey: String?, offsetMs: Long?): Int = when {
        offsetMs != null && offsetMs != 0L -> if (offsetMs > 0L) 1 else -1
        actionKey == StandardActions.ACTION_SKIP_TO_PREV -> -1
        actionKey == StandardActions.ACTION_SKIP_TO_NEXT -> 1
        else -> 0
    }

    /**
     * How much of the track has gone by after holding for [heldMs]: eight times the speed of the
     * music at first, so a short hold lands on a line, then twenty, then sixty in a long track.
     */
    fun travelledMs(heldMs: Long, durationMs: Long): Long {
        val slow = minOf(heldMs, SLOW_FOR_MS)
        val rest = heldMs - slow
        val fast = if (durationMs >= LONG_TRACK_MS) minOf(rest, FAST_FOR_MS) else rest
        return slow * 8 + fast * 20 + (rest - fast) * 60
    }
}
