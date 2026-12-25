package com.svartifoss.snfell.watch.view

import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoundListFitTest {

    // The smallest round watch: 192dp across. The menu's rows are 172dp wide, 26dp corners.
    private val diameter = 192f
    private val inset = RoundListFit.CONTENT_INSET_DP

    private fun fit(top: Float, height: Float = 54f, width: Float = 172f, corner: Float = 26f) =
            RoundListFit.of(top, height, width, corner, diameter, inset)

    @Test
    fun aRowInTheMiddleKeepsItsSize() {
        val row = fit(top = 96f - 27f)
        assertEquals(1f, row.scale, 0f)
        assertEquals(1f, row.alpha, 0f)
        assertEquals(.5f, row.pivotY, 1e-4f)
    }

    @Test
    fun aRowNearTheEdgeShrinks() {
        val row = fit(top = 96f + 60f - 27f)
        assertEquals(.86f, row.scale, .01f)
        assertEquals("held by its edge nearest the middle", 0f, row.pivotY, 0f)
    }

    @Test
    fun aRowAboveTheMiddleIsTheMirrorOfOneBelow() {
        for (offset in listOf(30f, 45f, 60f, 75f)) {
            val below = fit(top = 96f + offset - 27f)
            val above = fit(top = 96f - offset - 27f)
            assertEquals(below.scale, above.scale, 1e-3f)
            assertEquals(below.alpha, above.alpha, 1e-3f)
            assertEquals(1f - below.pivotY, above.pivotY, 1e-4f)
        }
    }

    @Test
    fun movingAwayNeverGrowsARow() {
        var previous = 1f
        var previousAlpha = 1f
        var top = 96f - 27f
        while (top < diameter) {
            val row = fit(top)
            assertTrue("at $top", row.scale <= previous + 1e-4f)
            assertTrue("at $top", row.alpha <= previousAlpha + 1e-4f)
            previous = row.scale
            previousAlpha = row.alpha
            top += 1f
        }
    }

    /** The point of the fit: whatever is inset from a fitted row's outline is on the glass. */
    @Test
    fun aFittedRowsContentStaysInsideTheCircle() {
        for (height in listOf(46f, 54f, 66f, 76f, 92f)) {
            for (corner in listOf(0f, 8f, 20f, 26f, 1000f)) {
                var top = -height + 1f
                while (top < diameter - 1f) {
                    val row = fit(top, height = height, corner = corner)
                    // In the last few dp a row is all but invisible, and no longer fitted.
                    if (row.scale > RoundListFit.MIN_SCALE) {
                        assertContentOnGlass(top, height, 172f, corner, row)
                    }
                    top += 3f
                }
            }
        }
    }

    /** Rows used to stop at 65 percent and slide on at that size, which broke the curve. */
    @Test
    fun aRowKeepsShrinkingUntilItLeavesTheGlass() {
        var previous = fit(top = 96f + 40f)
        assertTrue(previous.scale < 1f)
        for (near in 41..88) {
            val row = fit(top = 96f + near)
            assertTrue("$near from the middle", row.scale < previous.scale)
            assertTrue("$near from the middle", row.alpha <= previous.alpha)
            previous = row
        }
        assertTrue("small and faint at the edge", previous.scale < .2f && previous.alpha < .25f)
    }

    @Test
    fun aRowOffTheScreenIsAsFadedAsItGets() {
        val row = fit(top = diameter + 40f)
        assertEquals(RoundListFit.MIN_SCALE, row.scale, 0f)
        assertEquals(RoundListFit.MIN_ALPHA, row.alpha, 1e-4f)
    }

    @Test
    fun aRowWithNoSizeIsLeftAlone() {
        assertEquals(RowFit.NONE, fit(top = 0f, height = 0f))
        assertEquals(RowFit.NONE, fit(top = 0f, width = 0f))
    }

    /** Samples the inset outline of the scaled row against the screen's circle. */
    private fun assertContentOnGlass(
            top: Float,
            height: Float,
            width: Float,
            corner: Float,
            row: RowFit
    ) {
        val pivot = top + height * row.pivotY
        val scaledTop = pivot - (pivot - top) * row.scale
        val scaledHeight = height * row.scale
        val scaledWidth = width * row.scale
        val scaledCorner = corner.coerceAtMost(minOf(width, height) / 2f) * row.scale
        val scaledInset = inset * row.scale
        val left = (diameter - scaledWidth) / 2f
        val contentCorner = maxOf(0f, scaledCorner - scaledInset)
        // The four corners of the inset outline, as the outermost point of each corner arc.
        val arcX = maxOf(scaledCorner, scaledInset)
        val centres = listOf(
                left + arcX to scaledTop + arcX,
                left + scaledWidth - arcX to scaledTop + arcX,
                left + arcX to scaledTop + scaledHeight - arcX,
                left + scaledWidth - arcX to scaledTop + scaledHeight - arcX)
        for ((x, y) in centres) {
            val distance = hypot(x - diameter / 2f, y - diameter / 2f) + contentCorner
            assertTrue(
                    "row at $top, $height tall, corner $corner: $distance past the glass",
                    distance <= diameter / 2f + .05f)
        }
    }
}
