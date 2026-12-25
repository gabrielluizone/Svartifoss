package com.svartifoss.snfell.watch.view

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * How much a list row is shrunk and faded so that it stays whole on a round screen.
 *
 * @property pivotY which height of the row stays put while it shrinks, as a fraction of the row: the
 *   edge nearest the middle of the screen (0 for the top, 1 for the bottom), or the middle line of
 *   the screen for a row that crosses it.
 */
data class RowFit(val scale: Float, val alpha: Float, val pivotY: Float) {
    companion object {
        val NONE = RowFit(1f, 1f, .5f)
    }
}

/**
 * The geometry that keeps a full-width list row inside a round screen (Wear OS quality guideline
 * WO-V16, "text or controls cut off by the screen edges").
 *
 * A list's own scaling sizes each row by how far it is from the edge of the *viewport*, which is
 * not where the glass is: a row resting near the top kept most of its size while the circle had
 * already narrowed past its icon. This asks the circle instead. Rows are centred horizontally and
 * shaped as rounded rectangles, and every length is in one unit, whatever that is.
 */
object RoundListFit {

    /**
     * How far in from a row's outline its content sits. The outline itself may run off the glass by
     * this much; an icon or a line of text never does.
     */
    const val CONTENT_INSET_DP = 4f

    /** The size at which a row starts to fade. It goes on shrinking: a row that stopped at one size
     *  would slide on at it, and the list would no longer look curved. */
    private const val FADE_FROM_SCALE = .65f

    /** As small and as faint as a row gets, a few dp from the edge of the glass, where nothing of it
     *  can be read. Not fully transparent, because a screen reader skips what is. */
    const val MIN_SCALE = .1f
    const val MIN_ALPHA = .05f

    private const val SEARCH_STEPS = 24

    /**
     * The fit of a row [height] tall and [width] wide whose top edge is [top] below the top of a
     * round screen [diameter] across, with corners of [cornerRadius] and content [inset] from them.
     */
    fun of(
            top: Float,
            height: Float,
            width: Float,
            cornerRadius: Float,
            diameter: Float,
            inset: Float
    ): RowFit {
        if (height <= 0f || width <= 0f || diameter <= 0f) return RowFit.NONE
        val radius = diameter / 2f
        val corner = cornerRadius.coerceIn(0f, min(width, height) / 2f)
        // Measured from the middle of the screen: how far the row's two edges are below it.
        val upper = top - radius
        val lower = upper + height
        val straddles = upper < 0f && lower > 0f
        // For a row on one side of the middle: the distance of its nearer and farther edges from
        // that line. A row crossing the line is held at the line and judged by its farther edge.
        val near: Float
        val far: Float
        val pivotY: Float
        when {
            straddles -> {
                near = 0f
                far = max(-upper, lower)
                pivotY = -upper / height
            }
            upper >= 0f -> {
                near = upper
                far = lower
                pivotY = 0f
            }
            else -> {
                near = -lower
                far = -upper
                pivotY = 1f
            }
        }
        val fit = largestScale(near, far - near, width, corner, radius, inset)
        val scale = fit.coerceIn(MIN_SCALE, 1f)
        val visible = ((scale - MIN_SCALE) / (FADE_FROM_SCALE - MIN_SCALE)).coerceAtMost(1f)
        return RowFit(scale, MIN_ALPHA + (1f - MIN_ALPHA) * visible, pivotY)
    }

    /**
     * The largest scale, up to 1, at which the corner of the far edge stays on the glass. [near] is
     * where the row starts from the middle line and [extent] how far it reaches beyond that, both at
     * full size; a row scales about [near].
     */
    private fun largestScale(
            near: Float,
            extent: Float,
            width: Float,
            corner: Float,
            radius: Float,
            inset: Float
    ): Float {
        // Content [inset] inside a rounded corner lies within a smaller arc about the same centre;
        // inside a corner sharper than the inset, within a square corner that far in.
        val centre = max(corner, inset)
        val arc = max(0f, corner - inset)
        fun fits(scale: Float): Boolean {
            val x = scale * (width / 2f - centre)
            val y = near + scale * (extent - centre)
            return hypot(x, max(0f, y)) + scale * arc <= radius
        }
        if (fits(1f)) return 1f
        var low = 0f
        var high = 1f
        repeat(SEARCH_STEPS) {
            val middle = (low + high) / 2f
            if (fits(middle)) low = middle else high = middle
        }
        return low
    }
}
