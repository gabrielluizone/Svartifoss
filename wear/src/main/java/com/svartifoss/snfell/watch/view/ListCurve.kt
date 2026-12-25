package com.svartifoss.snfell.watch.view

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import kotlin.math.max
import kotlin.math.min

/** Where a list row is drawn: its [top] on the screen, its size and how bright it is. */
data class CurvedRow(val top: Float, val scale: Float, val alpha: Float)

/**
 * How the rows of a list shrink and dim towards the top and the bottom of the watch.
 *
 * This is the curve of Google's own lists. It was measured on the queue of the watch's media
 * controls, in a recording of a slow scroll (TicWatch Pro 5, 2026-12-25): over 323 rows the formula
 * misses their scale by .002 on average. A row keeps its size until its nearer edge is about two
 * fifths of the screen from the end, and at the very edge it is 30 percent smaller and half as
 * bright. The gap between two rows never changes, because each row moves in by what the ones before
 * it lost.
 *
 * It replaced a fit of our own that shrank every row until it was whole on the round glass. That
 * kept more of a row in view and looked wrong in motion.
 */
object ListCurve {
    const val EDGE_SCALE = .7f
    const val EDGE_ALPHA = .5f

    // The height of a short and of a tall row, as fractions of the screen, and how far from the end
    // each of them starts to change. Rows in between start in between.
    const val SHORT_ROW = .15f
    const val TALL_ROW = .45f
    const val SHORT_ROW_START = .35f
    const val TALL_ROW_START = .55f

    val EASING: Easing = CubicBezierEasing(.3f, 0f, .7f, 1f)

    /**
     * How far into the curve a row [height] tall is, from 0 to 1. [distance] goes from its edge
     * nearest the middle of the screen to the end of the screen on that side.
     */
    fun progress(distance: Float, height: Float, viewport: Float): Float {
        val tall = ((height / viewport - SHORT_ROW) / (TALL_ROW - SHORT_ROW)).coerceIn(0f, 1f)
        val start = viewport * (SHORT_ROW_START + (TALL_ROW_START - SHORT_ROW_START) * tall)
        return EASING.transform((1f - distance / start).coerceIn(0f, 1f))
    }

    fun scaleAt(progress: Float): Float = 1f - (1f - EDGE_SCALE) * progress

    fun alphaAt(progress: Float): Float = 1f - (1f - EDGE_ALPHA) * progress

    /**
     * Places the rows of a plain scrolling list, from the first to the last. [tops] is where each
     * one would be on a screen [viewport] tall without the curve. The row on the middle line stays
     * where it is, and the others close in on it.
     */
    fun layOut(tops: FloatArray, heights: FloatArray, viewport: Float): List<CurvedRow> {
        if (tops.isEmpty()) return emptyList()
        if (viewport <= 0f) return tops.map { CurvedRow(it, 1f, 1f) }
        val middle = viewport / 2f
        fun bottom(row: Int) = tops[row] + heights[row]
        val rows = arrayOfNulls<CurvedRow>(tops.size)

        val centre = tops.indices.minByOrNull { max(tops[it] - middle, middle - bottom(it)) } ?: 0
        val held = progress(
                min(viewport - tops[centre], bottom(centre)), heights[centre], viewport)
        val heldHeight = heights[centre] * scaleAt(held)
        // A row past the middle line is held by the edge nearest to it.
        val heldTop = if (bottom(centre) <= middle) bottom(centre) - heldHeight else tops[centre]
        rows[centre] = CurvedRow(heldTop, scaleAt(held), alphaAt(held))

        var edge = heldTop + heldHeight
        for (row in centre + 1 until tops.size) {
            val top = edge + tops[row] - bottom(row - 1)
            val progress = progress(viewport - top, heights[row], viewport)
            rows[row] = CurvedRow(top, scaleAt(progress), alphaAt(progress))
            edge = top + heights[row] * scaleAt(progress)
        }
        edge = heldTop
        for (row in centre - 1 downTo 0) {
            val nearer = edge - (tops[row + 1] - bottom(row))
            val progress = progress(nearer, heights[row], viewport)
            edge = nearer - heights[row] * scaleAt(progress)
            rows[row] = CurvedRow(edge, scaleAt(progress), alphaAt(progress))
        }
        return rows.filterNotNull()
    }
}
