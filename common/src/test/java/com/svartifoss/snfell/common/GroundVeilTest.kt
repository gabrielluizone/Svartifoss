package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.color.BackdropBand
import com.svartifoss.snfell.common.color.Legibility
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins that a window's text can be read all over its ground, and that a ground which already allows
 * that is left as the theme painted it.
 */
class GroundVeilTest {

    private fun ground(darkest: Int, lightest: Int): BackdropBand {
        val low = Legibility.luminance(darkest).toFloat()
        val high = Legibility.luminance(lightest).toFloat()
        return BackdropBand((low + high) / 2f, low, high)
    }

    @Test
    fun `a ground one ink can be read on keeps its look`() {
        listOf(
                ground(BLACK, BLACK), ground(WHITE, WHITE),
                ground(0xFF101014.toInt(), 0xFF5A3420.toInt()),
                ground(0xFFDCE7EE.toInt(), 0xFFF6F1E7.toInt())).forEach {
            assertEquals("$it", 0, GroundVeil.of(it))
        }
    }

    @Test
    fun `under its veil every ground can be read from end to end`() {
        val greys = (0..255 step 15).map { 0xFF000000.toInt() or (it * 0x010101) }
        greys.forEach { dark ->
            greys.filter { it >= dark || dark == it }.forEach { light ->
                val bare = ground(dark, light)
                val seen = GroundVeil.under(GroundVeil.of(bare), bare)
                val best = maxOf(
                        GroundVeil.worstRatio(BLACK, seen), GroundVeil.worstRatio(WHITE, seen))
                assertTrue("%08x to %08x reaches %.2f".format(dark, light, best),
                        best >= GroundVeil.INK_RATIO - .15)
            }
        }
    }

    @Test
    fun `a middling grey takes a thin veil and not a black field`() {
        val veil = GroundVeil.of(ground(0xFF707070.toInt(), 0xFF707070.toInt()))
        assertTrue("alpha ${veil ushr 24}", (veil ushr 24) in 1..110)
    }

    @Test
    fun `a picture is asked for the part that something lies on`() {
        // Light in the middle, black at the rim, as a vignette over a pale cover.
        val side = 40
        val picture = GroundPicture(side, side, IntArray(side * side) {
            val x = it % side
            val y = it / side
            if (x in 5 until side - 5 && y in 5 until side - 5) WHITE else BLACK
        })
        assertTrue(picture.reading.darkest > .9f)
        val rim = listOf(MeterTrack.Line(4f, 10f, 4f, 390f))
        assertTrue(picture.along(rim, 400f, 400f).lightest < .1f)
        // The same screen drawn somewhere else.
        val moved = listOf(MeterTrack.Line(104f, 60f, 104f, 440f))
        assertEquals(picture.along(rim, 400f, 400f),
                picture.along(moved, 400f, 400f, left = 100f, top = 50f))
        assertEquals(picture.reading, picture.along(emptyList(), 400f, 400f))
        assertSame(picture, picture.under(0))
        assertEquals(BLACK, picture.under(BLACK).centre)
    }

    private companion object {
        const val BLACK = Legibility.BLACK
        const val WHITE = Legibility.WHITE
    }
}
