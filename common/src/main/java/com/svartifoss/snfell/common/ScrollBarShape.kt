package com.svartifoss.snfell.common

import kotlin.math.asin

/**
 * The scroll bar of Material 3 Expressive on a round screen: a thumb between two pieces of track,
 * with a gap on either side of it.
 *
 * The numbers are those of the bar in `androidx.wear.compose:compose-material3` 1.6. Pure, so a
 * test holds the pieces to the glass. [WindowFx.scrollBar] draws them.
 *
 * One of these is kept and laid out again for every frame, so that drawing allocates nothing.
 */
class ScrollBarShape {

    /** Where each piece starts, in degrees clockwise from three o'clock, and how far it goes. */
    val start = FloatArray(PIECES)
    val sweep = FloatArray(PIECES)

    /** What is left of a piece shorter than its own round ends: it is a dot by then, and shrinks. */
    val share = FloatArray(PIECES)

    /** The middle of the line, from the centre of the screen, and its weight, in dp. */
    var radius = 0f
        private set
    var weight = 0f
        private set

    /** [position] is how far along the list is and [size] how much of it the screen shows. */
    fun lay(position: Float, size: Float, screenDp: Float) {
        weight = if (screenDp >= LARGE_SCREEN_DP) 6f else 5f
        val reach = screenDp / 2f - EDGE_DP
        radius = reach - weight / 2f
        val gap = degrees(weight + GAP_DP, reach)
        val whole = degrees(HEIGHT_DP, reach) + gap
        val thumb = size.coerceIn(0f, 1f)
        val above = position.coerceIn(0f, 1f) * (1f - thumb)
        val top = -whole / 2f
        piece(0, top, whole * above, gap)
        piece(THUMB, top + whole * above, whole * thumb, gap)
        piece(2, top + whole * (above + thumb), whole * (1f - above - thumb), gap)
    }

    private fun piece(index: Int, from: Float, length: Float, gap: Float) {
        if (length <= gap) {
            // The dot shrinks against the thumb, so the gap between the two stays as it is.
            val whole = Math.toDegrees((weight / radius).toDouble()).toFloat()
            share[index] = (length / gap).coerceIn(0f, 1f)
            val fromThumb = (gap - whole) / 2f + share[index] * whole / 2f
            start[index] = if (index < THUMB) from + length - fromThumb else from + fromThumb
            sweep[index] = 0f
        } else {
            start[index] = from + gap / 2f
            sweep[index] = length - gap
            share[index] = 1f
        }
    }

    companion object {
        const val PIECES = 3

        /** The piece in the middle. */
        const val THUMB = 1

        const val HEIGHT_DP = 50f
        const val GAP_DP = 3f
        const val EDGE_DP = 2f
        private const val LARGE_SCREEN_DP = 225f

        /** A short list still has a track, and a long one a thumb that can be seen. */
        const val MIN_SIZE = .3f
        const val MAX_SIZE = .7f

        const val TRACK_ALPHA = .2f
        const val THUMB_ALPHA = .78f

        /** How long after the last movement the bar goes and the clock comes back. */
        const val IDLE_MS = 2_000L

        /** How the thumb follows a list that moves in steps, as the crown moves it. */
        const val FOLLOW_MS = 500

        /**
         * How far along a list of [total] rows is, when the screen shows it from row [first] to row
         * [last]. Both carry a fraction: 2.5 is the middle of the third row.
         */
        fun position(first: Float, last: Float, total: Int): Float {
            val hidden = first + (total - last)
            return if (hidden <= 0f) 0f else (first / hidden).coerceIn(0f, 1f)
        }

        /** The thumb's share of the bar for [visible] of [total], in rows or in pixels. */
        fun size(visible: Float, total: Float): Float =
                if (total <= 0f) MAX_SIZE else (visible / total).coerceIn(MIN_SIZE, MAX_SIZE)

        /** The angle under a straight [height] that stands at [radius] from the centre. */
        private fun degrees(height: Float, radius: Float): Float =
                2f * Math.toDegrees(asin((height / 2f / radius).coerceIn(0f, 1f)).toDouble()).toFloat()
    }
}
