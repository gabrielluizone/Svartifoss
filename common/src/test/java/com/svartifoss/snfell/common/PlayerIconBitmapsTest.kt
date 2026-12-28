package com.svartifoss.snfell.common

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.abs

class PlayerIconBitmapsTest {
    @Test
    fun playTriangleMovesRightInProportionToItsSize() {
        // A 24 by 32 triangle in a 40 px button, then the same drawing at twice the density.
        for (scale in 1..2) {
            val side = 40 * scale
            val pixels = IntArray(side * side) { i ->
                val x = i % side + 0.5 - 8 * scale
                val y = i / side + 0.5 - side / 2
                if (x >= 0 && x + 1.5 * abs(y) <= 24 * scale) -1 else 0
            }
            val shift = PlayerIconBitmaps.playShiftPx(pixels, side)
            assertEquals(4 * scale, shift)
            val centered = IntArray(pixels.size) { i -> if (i % side < shift) 0 else pixels[i - shift] }
            assertEquals(0, PlayerIconBitmaps.playShiftPx(centered, side))
        }
    }

    @Test
    fun translucentEdgesCountInProportionToTheirOpacity() {
        // Same bounds, less ink on the right. Transparent RGB cannot move the mark.
        val pixels = intArrayOf(0x00ffffff, -1, -1, 0x10000000, 0)
        assertEquals(0, PlayerIconBitmaps.playShiftPx(pixels, 5))
        pixels[2] = 0x10000000
        assertEquals(1, PlayerIconBitmaps.playShiftPx(pixels, 5))
    }

    @Test
    fun emptyAndSymmetricMarksStayPut() {
        assertEquals(0, PlayerIconBitmaps.playShiftPx(IntArray(64), 8))
        assertEquals(0, PlayerIconBitmaps.playShiftPx(intArrayOf(0, -1, 0, 0, -1, 0), 6))
    }

    @Test
    fun evenAFaintTipIsNeverClipped() {
        val pixels = intArrayOf(-1, -1, 0, 0, 0, 0, 0x01000000, 0)
        assertEquals(1, PlayerIconBitmaps.playShiftPx(pixels, 8))
        pixels[7] = 0x01000000
        assertEquals(0, PlayerIconBitmaps.playShiftPx(pixels, 8))
    }
}
