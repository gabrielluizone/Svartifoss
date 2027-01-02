package com.svartifoss.snfell.watch.view

import com.svartifoss.snfell.common.TOUCH_TARGET_DP
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Which of several small buttons a touch beside them was meant for. The Android-free half of
 * [MiniButtonTouchArea].
 *
 * Every length is in pixels on the screen, along the button's own axes, so a tilted or shrunken
 * button is measured the way it is drawn.
 */
object TouchTargets {
    /** See [TOUCH_TARGET_DP]. */
    const val MIN_DP = TOUCH_TARGET_DP

    /** Where a touch is from the middle of a button, and how large that button is drawn. */
    data class Spot(val dx: Float, val dy: Float, val width: Float, val height: Float)

    /** Whether the touch is on the button once it is grown to [minimum], give or take [slop]. */
    fun contains(spot: Spot, minimum: Float, slop: Float = 0f): Boolean =
            abs(spot.dx) <= maxOf(spot.width, minimum) / 2f + slop &&
                    abs(spot.dy) <= maxOf(spot.height, minimum) / 2f + slop

    /**
     * The index of the button the touch belongs to, or null. Neighbours' grown targets overlap, so
     * a touch between two of them goes to the one whose drawn edge is closer.
     */
    fun nearest(spots: List<Spot?>, minimum: Float): Int? = spots.indices
            .filter { index -> spots[index]?.let { contains(it, minimum) } == true }
            .minByOrNull { index -> distance(spots[index]!!) }

    private fun distance(spot: Spot): Float = hypot(
            (abs(spot.dx) - spot.width / 2f).coerceAtLeast(0f),
            (abs(spot.dy) - spot.height / 2f).coerceAtLeast(0f))
}
