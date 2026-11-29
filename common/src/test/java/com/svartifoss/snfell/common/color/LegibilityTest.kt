package com.svartifoss.snfell.common.color

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

/**
 * Pins [Legibility] and [BackdropBand]: the WCAG decisions every surface's ink now goes through.
 *
 * Several cases are the colours the previous rules got wrong, named for what a user saw, so a
 * future simplification that brings one of those rules back fails here rather than on a cover.
 */
class LegibilityTest {

    // --- Black or white ----------------------------------------------------------------------

    @Test
    fun `the ink pivot is where black and white contrast are equal`() {
        val pivot = Legibility.INK_PIVOT_LUMINANCE
        assertEquals(sqrt(0.0525) - 0.05, pivot, 1e-12)
        assertEquals(1.05 / (pivot + 0.05), (pivot + 0.05) / 0.05, 1e-9)
    }

    @Test
    fun `black ink on light grounds and white ink on dark ones`() {
        assertEquals(Legibility.BLACK, Legibility.ink(0xFFFFFFFF.toInt()))
        assertEquals(Legibility.BLACK, Legibility.ink(0xFFECECEC.toInt()))
        assertEquals(Legibility.WHITE, Legibility.ink(0xFF000000.toInt()))
        assertEquals(Legibility.WHITE, Legibility.ink(0xFF202124.toInt()))
    }

    /**
     * The band every higher threshold got wrong: grounds that measure between the true crossover
     * (0.179) and the 0.35-0.6 thresholds the Tiles, the phone's button and the calibration screen
     * used. All of them read as light, and all of them were given white ink.
     */
    @Test
    fun `a light ground under the old thresholds takes dark ink`() {
        listOf(
                0xFF7A7ADB.toInt(), // periwinkle pill, ~0.22
                0xFFCF6F8F.toInt(), // dusty rose, ~0.27
                0xFFE0A030.toInt(), // amber button, ~0.43
                0xFF6FB6A9.toInt() // sage, ~0.40
        ).forEach { ground ->
            val luminance = Legibility.luminance(ground)
            assertTrue("fixture ${Integer.toHexString(ground)} = $luminance", luminance in 0.18..0.6)
            assertEquals(Integer.toHexString(ground), Legibility.BLACK, Legibility.ink(ground))
            assertTrue(Legibility.ratio(Legibility.BLACK, ground) > Legibility.ratio(Legibility.WHITE, ground))
        }
    }

    /** Green is far brighter than blue at the same 8-bit value; an average would call them equal. */
    @Test
    fun `luminance is weighted per channel`() {
        assertEquals(Legibility.BLACK, Legibility.ink(0xFF00FF00.toInt()))
        assertEquals(Legibility.WHITE, Legibility.ink(0xFF0000FF.toInt()))
    }

    @Test
    fun `a style's own inks are compared as they are`() {
        val nearBlack = 0xFF111111.toInt()
        assertEquals(nearBlack, Legibility.bestOf(0xFFECECEC.toInt(), Legibility.WHITE, nearBlack))
        assertEquals(Legibility.WHITE, Legibility.bestOf(0xFF1E1E20.toInt(), Legibility.WHITE, nearBlack))
    }

    @Test
    fun `the WCAG ratio spans one to twenty-one`() {
        assertEquals(21.0, Legibility.ratio(Legibility.BLACK, Legibility.WHITE), 1e-3)
        assertEquals(1.0, Legibility.ratio(0xFF4A90E2.toInt(), 0xFF4A90E2.toInt()), 1e-9)
    }

    @Test
    fun `a translucent fill is composited over what is under it`() {
        val halfWhite = Legibility.composite(0x80FFFFFF.toInt(), Legibility.BLACK)
        assertEquals(0xFF808080.toInt(), halfWhite)
        assertEquals(0xFF123456.toInt(), Legibility.composite(0xFF123456.toInt(), Legibility.WHITE))
        assertEquals(Legibility.BLACK, Legibility.composite(0x00FFFFFF, Legibility.BLACK))
    }

    // --- Moving a colour's tone --------------------------------------------------------------

    /**
     * The case the HSL rule could not see: a saturated blue at HSL lightness 0.62 "cleared" a dark
     * band by 0.42 of lightness while measuring 1.1:1 against it.
     */
    @Test
    fun `a blue that looked light enough in HSL is lifted to a real ratio`() {
        val blue = 0xFF3D3DFF.toInt()
        val ground = 0.10
        assertTrue(Legibility.ratioToLuminance(blue, ground) < 1.5)
        val fixed = Legibility.onLuminance(blue, ground, Legibility.TEXT)
        assertTrue(Legibility.ratioToLuminance(fixed, ground) >= Legibility.TEXT - 0.01)
        assertTrue(Legibility.luminance(fixed) > ground)
        assertSameHue(blue, fixed)
    }

    /** Its mirror: a yellow the HSL rule darkened to lightness 0.38 still read 1.6:1 on a pale band. */
    @Test
    fun `a yellow that looked dark enough in HSL is darkened to a real ratio`() {
        val yellow = 0xFFC2C200.toInt()
        val ground = 0.80
        assertTrue(Legibility.ratioToLuminance(yellow, ground) < 1.7)
        val fixed = Legibility.onLuminance(yellow, ground, Legibility.TEXT)
        assertTrue(Legibility.ratioToLuminance(fixed, ground) >= Legibility.TEXT - 0.01)
        assertTrue(Legibility.luminance(fixed) < ground)
        assertSameHue(yellow, fixed)
    }

    @Test
    fun `a colour that already reads is returned exactly`() {
        val lightAccent = 0xFFB8C8FF.toInt()
        assertEquals(lightAccent, Legibility.onLuminance(lightAccent, 0.0, Legibility.TEXT))
        assertEquals(Legibility.WHITE, Legibility.on(Legibility.WHITE, Legibility.BLACK))
        assertEquals(Legibility.BLACK, Legibility.on(Legibility.BLACK, Legibility.WHITE))
        val deepRed = 0xFF8B0000.toInt()
        assertEquals(deepRed, Legibility.on(deepRed, 0xFFF6F6F6.toInt()))
    }

    @Test
    fun `alpha survives the correction`() {
        val translucentNavy = 0x99101A60.toInt()
        val fixed = Legibility.on(translucentNavy, Legibility.BLACK)
        assertEquals(0x99, fixed ushr 24)
        assertNotEquals(translucentNavy, fixed)
    }

    /** A light colour stays light when a light tone can do it, rather than flipping to dark. */
    @Test
    fun `the smaller change wins`() {
        val paleAccent = 0xFF8FA8C0.toInt()
        val darkGround = 0.12
        val fixed = Legibility.onLuminance(paleAccent, darkGround, Legibility.TEXT)
        assertTrue(Legibility.luminance(fixed) > darkGround)
    }

    /** As the ground lightens, a lifted colour is lifted at least as far - never darker. */
    @Test
    fun `a lighter ground never asks for darker light ink`() {
        val navy = 0xFF1A2A6C.toInt()
        var previous = -1.0
        var ground = 0.0
        while (ground <= 0.15) {
            val fixed = Legibility.onLuminance(navy, ground, Legibility.TEXT)
            val luminance = Legibility.luminance(fixed)
            assertTrue("regressed at ground $ground", luminance >= previous - 1e-9)
            previous = luminance
            ground += 0.01
        }
    }

    /** Across the whole range, the corrected colour reaches the ratio on its ground. */
    @Test
    fun `every ground gets a legible answer`() {
        val inputs = listOf(
                0xFF3D3DFF.toInt(), 0xFFC2C200.toInt(), 0xFF808080.toInt(),
                0xFFE91E63.toInt(), 0xFF00BFA5.toInt(), Legibility.WHITE, Legibility.BLACK)
        for (input in inputs) {
            var ground = 0.0
            while (ground <= 1.0) {
                val fixed = Legibility.onLuminance(input, ground, Legibility.TEXT)
                assertTrue(
                        "${Integer.toHexString(input)} on $ground -> ${Integer.toHexString(fixed)}",
                        Legibility.ratioToLuminance(fixed, ground) >= Legibility.TEXT - 0.02)
                ground += 0.025
            }
        }
    }

    // --- Bands -------------------------------------------------------------------------------

    /**
     * The averaging bug: light ink over a band that is mostly dark with a pale stretch cleared the
     * mean and vanished over the pale part. It has to clear the band's lightest part.
     */
    @Test
    fun `light ink has to clear the lightest part of a band`() {
        val accent = 0xFFCFD8FF.toInt()
        val band = BackdropBand(mean = 0.30f, darkest = 0.20f, lightest = 0.62f)
        assertTrue(Legibility.ratioToLuminance(accent, band.mean.toDouble()) > 2.0)
        val fixed = Legibility.over(accent, band, Legibility.TEXT)
        assertTrue(Legibility.isLegibleOver(fixed, band, Legibility.TEXT))
        assertTrue(
                "no light tone clears 0.62 at 4.5, so the ink turns dark",
                Legibility.luminance(fixed) < band.darkest)
    }

    /** Busy enough that no ink clears both ends: the band's mean answers instead. */
    @Test
    fun `a band too varied for any ink falls back to its mean`() {
        val band = BackdropBand(mean = 0.04f, darkest = 0.0f, lightest = 0.7f)
        assertEquals(Legibility.WHITE, Legibility.over(Legibility.WHITE, band, Legibility.TEXT))
    }

    @Test
    fun `black or white over a band answers for its worst part`() {
        assertEquals(Legibility.WHITE, Legibility.inkOver(BackdropBand.uniform(0.05f)))
        assertEquals(Legibility.BLACK, Legibility.inkOver(BackdropBand.uniform(0.6f)))
        // Mostly mid-dark with a pale stretch: white would vanish over the pale part.
        assertEquals(Legibility.BLACK, Legibility.inkOver(BackdropBand(0.16f, 0.12f, 0.55f)))
        // The same mean with a deep shadow instead: black would vanish there.
        assertEquals(Legibility.WHITE, Legibility.inkOver(BackdropBand(0.16f, 0.01f, 0.2f)))
        // Flat, it is the plain crossover.
        assertEquals(
                Legibility.inkForLuminance(0.17),
                Legibility.inkOver(BackdropBand.uniform(0.17f)))
    }

    @Test
    fun `a translucent capsule is judged over what shows through it`() {
        val brightBand = BackdropBand(mean = 0.7f, darkest = 0.6f, lightest = 0.8f)
        // Nearly clear: white on a pale cover has to turn dark.
        val clear = Legibility.overFill(Legibility.WHITE, 0x14FFFFFF, brightBand, Legibility.GLYPH)
        assertTrue(Legibility.luminance(clear) < 0.2)
        // Nearly opaque black: the band no longer matters and white stays.
        assertEquals(
                Legibility.WHITE,
                Legibility.overFill(Legibility.WHITE, 0xF0000000.toInt(), brightBand, Legibility.GLYPH))
    }

    @Test
    fun `a gradient fill is cleared end to end`() {
        val stops = listOf(0xFF6E87F2.toInt(), 0xFF101C4A.toInt())
        val fixed = Legibility.onGradient(Legibility.WHITE, stops, Legibility.GLYPH)
        stops.forEach { stop ->
            assertTrue(Legibility.ratio(fixed, stop) >= Legibility.GLYPH - 0.02)
        }
    }

    @Test
    fun `the band's ends are trimmed percentiles`() {
        val samples = FloatArray(BackdropBand.COLUMNS * BackdropBand.ROWS) { 0.1f }
        samples[5] = 1.0f
        val band = BackdropBand.of(samples)!!
        assertEquals("one highlight does not decide the ink", 0.1f, band.lightest, 1e-6f)
        assertTrue(band.mean > 0.1f)
        assertNull(BackdropBand.of(FloatArray(0)))
        assertTrue(BackdropBand.uniform(0.4f).isUniform)
    }

    @Test
    fun `out of range samples are clamped`() {
        val band = BackdropBand.of(floatArrayOf(-1f, 2f, 0.5f))!!
        assertTrue(band.darkest >= 0f && band.lightest <= 1f)
    }

    @Test
    fun `the sample grid spans the band corner to corner`() {
        val points = mutableListOf<Pair<Float, Float>>()
        BackdropBand.forEachSamplePoint(0.1f, 0.9f, 0.5f, 0.7f) { x, y -> points += x to y }
        assertEquals(BackdropBand.COLUMNS * BackdropBand.ROWS, points.size)
        assertEquals(0.1f, points.minOf { it.first }, 1e-6f)
        assertEquals(0.9f, points.maxOf { it.first }, 1e-6f)
        assertEquals(0.5f, points.minOf { it.second }, 1e-6f)
        assertEquals(0.7f, points.maxOf { it.second }, 1e-6f)
    }

    private fun assertSameHue(before: Int, after: Int) {
        val a = Hct.fromInt(before)
        val b = Hct.fromInt(after)
        if (b.chroma < 8.0) return
        assertTrue(
                "hue moved from ${a.hue} to ${b.hue}",
                ColorMath.differenceDegrees(a.hue, b.hue) < 6.0)
    }
}
