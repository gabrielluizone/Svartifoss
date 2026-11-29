package com.svartifoss.snfell.common.color

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The HCT engine is a port, so it is pinned against the reference library's own test vectors
 * (material-color-utilities, typescript/hct, palettes and temperature tests). A port that is off
 * by a constant does not fail loudly - it produces plausible colours that are not the ones
 * Android's media controls produce, which is the whole point of the Material You treatment.
 */
class HctPortTest {

    private fun hex(color: Int) = String.format("#%08X", color)

    private fun assertColor(expected: Long, actual: Int) =
            assertEquals(hex(expected.toInt()), hex(actual))

    @Test
    fun cam16MatchesTheReferenceForPrimariesAndWhite() {
        val red = Hct.fromInt(0xFFFF0000.toInt())
        assertEquals(27.408, red.hue, 0.001)
        assertEquals(113.358, red.chroma, 0.001)

        val green = Hct.fromInt(0xFF00FF00.toInt())
        assertEquals(142.140, green.hue, 0.001)
        assertEquals(108.410, green.chroma, 0.001)

        val blue = Hct.fromInt(0xFF0000FF.toInt())
        assertEquals(282.788, blue.hue, 0.001)
        assertEquals(87.231, blue.chroma, 0.001)

        val white = Hct.fromInt(0xFFFFFFFF.toInt())
        assertEquals(209.492, white.hue, 0.001)
        assertEquals(2.869, white.chroma, 0.001)
        assertEquals(100.0, white.tone, 0.001)
    }

    @Test
    fun aTonalPaletteOfBlueMatchesTheReference() {
        val blue = TonalPalette.fromHct(Hct.fromInt(0xFF0000FF.toInt()))
        assertColor(0xffffffff, blue.tone(100))
        assertColor(0xfff1efff, blue.tone(95))
        assertColor(0xffe0e0ff, blue.tone(90))
        assertColor(0xffbec2ff, blue.tone(80))
        assertColor(0xff9da3ff, blue.tone(70))
        assertColor(0xff7c84ff, blue.tone(60))
        assertColor(0xff5a64ff, blue.tone(50))
        assertColor(0xff343dff, blue.tone(40))
        assertColor(0xff0000ef, blue.tone(30))
        assertColor(0xff0001ac, blue.tone(20))
        assertColor(0xff00006e, blue.tone(10))
        assertColor(0xff000000, blue.tone(0))
    }

    @Test
    fun aLowerChromaPaletteMatchesTheReference() {
        // CorePalette.contentOf(blue).a2 is blue's hue at a third of its chroma.
        val blue = Hct.fromInt(0xFF0000FF.toInt())
        val palette = TonalPalette.fromHueAndChroma(blue.hue, blue.chroma / 3.0)
        assertColor(0xffe0e0ff, palette.tone(90))
        assertColor(0xffc1c3f4, palette.tone(80))
        assertColor(0xffa5a7d7, palette.tone(70))
        assertColor(0xff7173a0, palette.tone(50))
        assertColor(0xff40436d, palette.tone(30))
        assertColor(0xff2a2d55, palette.tone(20))
    }

    @Test
    fun rawTemperatureMatchesTheReference() {
        assertEquals(-1.393, TemperatureCache.rawTemperature(Hct.fromInt(0xFF0000FF.toInt())), 0.001)
        assertEquals(2.351, TemperatureCache.rawTemperature(Hct.fromInt(0xFFFF0000.toInt())), 0.001)
        assertEquals(-0.267, TemperatureCache.rawTemperature(Hct.fromInt(0xFF00FF00.toInt())), 0.001)
        assertEquals(-0.5, TemperatureCache.rawTemperature(Hct.fromInt(0xFFFFFFFF.toInt())), 0.001)
        assertEquals(-0.5, TemperatureCache.rawTemperature(Hct.fromInt(0xFF000000.toInt())), 0.001)
    }

    @Test
    fun analogousColorsMatchTheReference() {
        fun analogous(argb: Long) =
                TemperatureCache(Hct.fromInt(argb.toInt())).getAnalogousColors(5, 12).map { it.toInt() }

        val blue = analogous(0xff0000ff)
        assertColor(0xff00590c, blue[0])
        assertColor(0xff00564e, blue[1])
        assertColor(0xff0000ff, blue[2])
        assertColor(0xff6700cc, blue[3])
        assertColor(0xff81009f, blue[4])

        val red = analogous(0xffff0000)
        assertColor(0xfff60082, red[0])
        assertColor(0xfffc004c, red[1])
        assertColor(0xffff0000, red[2])
        assertColor(0xffd95500, red[3])
        assertColor(0xffaf7200, red[4])

        val green = analogous(0xff00ff00)
        assertColor(0xffcee900, green[0])
        assertColor(0xff92f500, green[1])
        assertColor(0xff00ff00, green[2])
        assertColor(0xff00fd6f, green[3])
        assertColor(0xff00fab3, green[4])

        analogous(0xff000000).forEach { assertColor(0xff000000, it) }
        analogous(0xffffffff).forEach { assertColor(0xffffffff, it) }
    }

    @Test
    fun complementsMatchTheReference() {
        // typescript/temperature/temperature_cache_test.ts, 'complement'.
        fun complement(argb: Long) = TemperatureCache(Hct.fromInt(argb.toInt())).complement.toInt()

        assertColor(0xff9d0002, complement(0xff0000ff))
        assertColor(0xff007bfc, complement(0xffff0000))
        assertColor(0xffffd2c9, complement(0xff00ff00))
        assertColor(0xffffffff, complement(0xffffffff))
        assertColor(0xff000000, complement(0xff000000))
    }

    @Test
    fun theSolverReturnsTheRequestedTone() {
        // Whatever chroma survives, tone is what a palette promises: equal lightness on every hue.
        for (hue in 0 until 360 step 15) {
            for (tone in listOf(10, 30, 50, 80, 90)) {
                val hct = Hct.fromInt(Hct.from(hue.toDouble(), 60.0, tone.toDouble()).toInt())
                assertEquals("hue $hue tone $tone", tone.toDouble(), hct.tone, 0.6)
            }
        }
    }

    @Test
    fun dislikedYellowGreensAreLifted() {
        val dark = Hct.from(100.0, 50.0, 40.0)
        assertTrue(DislikeAnalyzer.isDisliked(dark))
        assertEquals(70.0, DislikeAnalyzer.fixIfDisliked(dark).tone, 1.0)
        assertFalse(DislikeAnalyzer.isDisliked(Hct.from(100.0, 50.0, 70.0)))
        assertFalse(DislikeAnalyzer.isDisliked(Hct.from(200.0, 50.0, 40.0)))
    }
}
