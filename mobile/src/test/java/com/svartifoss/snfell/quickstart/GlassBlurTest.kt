package com.svartifoss.snfell.quickstart

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassBlurTest {

    @Test
    fun `a plain colour stays the same colour`() {
        val colour = 0xFF203040.toInt()
        val pixels = IntArray(12 * 9) { colour }
        GlassBlur.blur(pixels, 12, 9)
        assertArrayEquals(IntArray(12 * 9) { colour }, pixels)
    }

    @Test
    fun `a bright point spreads evenly around itself`() {
        val size = 21
        val pixels = IntArray(size * size) { 0xFF000000.toInt() }
        pixels[10 * size + 10] = 0xFFFFFFFF.toInt()
        GlassBlur.blur(pixels, size, size, radius = 2, passes = 2)
        fun red(x: Int, y: Int) = (pixels[y * size + x] shr 16) and 0xFF
        assertTrue("the point itself is softened", red(10, 10) < 255)
        assertTrue("its light reaches the pixels around it", red(12, 10) > 0)
        assertEquals(red(8, 10), red(12, 10))
        assertEquals(red(10, 8), red(10, 12))
        assertEquals(red(8, 8), red(12, 12))
        assertEquals("nothing reaches past the passes' reach", 0, red(0, 0))
    }

    @Test
    fun `the edges keep their colour instead of fading`() {
        // Three passes of radius 4 reach 12 pixels, so each half is wider than that.
        val width = 30
        val pixels = IntArray(width * 4) { i -> if (i % width < 15) 0xFFFF0000.toInt() else 0xFF0000FF.toInt() }
        GlassBlur.blur(pixels, width, 4)
        assertEquals(0xFFFF0000.toInt(), pixels[0])
        assertEquals(0xFF0000FF.toInt(), pixels[width - 1])
    }

    @Test
    fun `nothing happens to an empty picture or with no radius`() {
        val pixels = intArrayOf(0xFF102030.toInt(), 0xFF405060.toInt())
        GlassBlur.blur(pixels, 2, 1, radius = 0)
        assertArrayEquals(intArrayOf(0xFF102030.toInt(), 0xFF405060.toInt()), pixels)
        GlassBlur.blur(IntArray(0), 0, 0)
    }
}
