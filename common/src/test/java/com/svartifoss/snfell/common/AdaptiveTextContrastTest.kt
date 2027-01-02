package com.svartifoss.snfell.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.svartifoss.snfell.common.color.BackdropBand
import com.svartifoss.snfell.common.color.Legibility

/**
 * Pins [AdaptiveTextContrast], which is now pure end to end: the tone correction is
 * [Legibility]'s, so `adapt` itself is tested rather than only the decision behind it.
 */
class AdaptiveTextContrastTest {

    /** The case the feature exists for: a dark accent on a dark cover was unreadable. */
    @Test
    fun aDarkColourOnADarkBackgroundIsLifted() {
        val navy = 0xFF14213D.toInt()
        val adapted = AdaptiveTextContrast.adapt(navy, 0.06f)
        assertTrue(AdaptiveTextContrast.relativeLuminance(adapted) > 0.06f)
        assertTrue(Legibility.ratioToLuminance(adapted, 0.06) >= AdaptiveTextContrast.TEXT_RATIO - 0.01)
    }

    /** The mirror case, which a fixed lightness floor could never handle. */
    @Test
    fun aPaleColourOnAPaleBackgroundIsDarkened() {
        val pale = 0xFFE8E4C9.toInt()
        val adapted = AdaptiveTextContrast.adapt(pale, 0.92f)
        assertTrue(AdaptiveTextContrast.relativeLuminance(adapted) < 0.92f)
        assertTrue(Legibility.ratioToLuminance(adapted, 0.92) >= AdaptiveTextContrast.TEXT_RATIO - 0.01)
    }

    /**
     * The most important guarantee: a colour that already reads is returned untouched, so having
     * this on does not flatten every well-chosen accent into the same two tones.
     */
    @Test
    fun anAlreadyLegibleColourIsLeftAlone() {
        val lightAccent = 0xFFD0BCFF.toInt()
        val darkAccent = 0xFF21005D.toInt()
        assertEquals(lightAccent, AdaptiveTextContrast.adapt(lightAccent, 0.05f))
        assertEquals(darkAccent, AdaptiveTextContrast.adapt(darkAccent, 0.95f))
        assertTrue(AdaptiveTextContrast.isLegibleOver(lightAccent, BackdropBand.uniform(0.05f)))
        assertTrue(AdaptiveTextContrast.isLegibleOver(darkAccent, BackdropBand.uniform(0.95f)))
    }

    @Test
    fun anIllegibleColourIsReportedAsSuch() {
        assertFalse(AdaptiveTextContrast.isLegibleOver(0xFF14213D.toInt(), BackdropBand.uniform(0.06f)))
        assertFalse(AdaptiveTextContrast.isLegibleOver(0xFFE8E4C9.toInt(), BackdropBand.uniform(0.92f)))
    }

    /**
     * The regression this rewrite is for. The old rule moved HSL lightness 0.42 away from the
     * measured luminance, and for a yellow over a pale band that "cleared" it while reading 1.6:1.
     */
    @Test
    fun aYellowOverAPaleBandIsReallyDarkened() {
        val yellow = 0xFFC2C200.toInt()
        val adapted = AdaptiveTextContrast.adapt(yellow, 0.80f)
        assertTrue(Legibility.ratioToLuminance(adapted, 0.80) >= AdaptiveTextContrast.TEXT_RATIO - 0.01)
    }

    /** A background luminance from a corrupt/foreign source must not escape the colour range. */
    @Test
    fun outOfRangeInputsClampInsteadOfEscaping() {
        val low = AdaptiveTextContrast.adapt(0xFF336699.toInt(), -3f)
        val high = AdaptiveTextContrast.adapt(0xFF336699.toInt(), 7f)
        assertTrue(Legibility.ratioToLuminance(low, 0.0) >= AdaptiveTextContrast.TEXT_RATIO - 0.01)
        assertTrue(Legibility.ratioToLuminance(high, 1.0) >= AdaptiveTextContrast.TEXT_RATIO - 0.01)
    }

    /** Monotonic: a darker background never asks for darker light text. */
    @Test
    fun aDarkerBackgroundNeverAsksForDarkerText() {
        val accent = 0xFF5A6B7C.toInt()
        var previous = AdaptiveTextContrast.relativeLuminance(AdaptiveTextContrast.adapt(accent, 0f))
        var background = 0.01f
        while (background < 0.15f) {
            val current = AdaptiveTextContrast.relativeLuminance(AdaptiveTextContrast.adapt(accent, background))
            assertTrue("regressed at background=$background", current >= previous - 1e-6f)
            previous = current
            background += 0.01f
        }
    }

    // --- prefersDarkText: the solid-panel decision, see relativeLuminance ---

    @Test
    fun `dark text is chosen on light fills and light text on dark ones`() {
        assertTrue(AdaptiveTextContrast.prefersDarkText(0xFFFFFFFF.toInt()))
        assertTrue(AdaptiveTextContrast.prefersDarkText(0xFFEDEDED.toInt()))
        assertFalse(AdaptiveTextContrast.prefersDarkText(0xFF000000.toInt()))
        assertFalse(AdaptiveTextContrast.prefersDarkText(0xFF202020.toInt()))
    }

    /**
     * Green is far brighter than blue at the same 8-bit value. A naive average would call these two
     * the same and put dark text on the blue one, where it is unreadable.
     */
    @Test
    fun `luminance is weighted per channel, not averaged`() {
        assertTrue(AdaptiveTextContrast.prefersDarkText(0xFF00FF00.toInt()))
        assertFalse(AdaptiveTextContrast.prefersDarkText(0xFF0000FF.toInt()))
    }

    /**
     * The regression the pivot was moved for: `WatchTheme.accentForSurface` produces filled pills
     * in an HSL lightness band, and a saturated blue or purple lands there *looking* light while
     * measuring well under the old 0.34. Those are the fills Frame's artist chip is made of.
     */
    @Test
    fun `a light but low-luminance fill takes dark text`() {
        assertTrue(AdaptiveTextContrast.prefersDarkText(0xFF7A7ADB.toInt()))
        assertTrue(AdaptiveTextContrast.prefersDarkText(0xFFCF6F8F.toInt()))
    }

    /** Solved, not tuned: black and white contrast are equal here, so the constant is checkable. */
    @Test
    fun `the pivot is the luminance where black and white contrast are equal`() {
        val pivot = AdaptiveTextContrast.DARK_TEXT_LUMINANCE_PIVOT
        val againstWhite = 1.05f / (pivot + 0.05f)
        val againstBlack = (pivot + 0.05f) / 0.05f
        assertEquals(againstWhite, againstBlack, 1e-3f)
    }

    @Test
    fun `luminance stays within range for the extremes`() {
        assertEquals(0f, AdaptiveTextContrast.relativeLuminance(0xFF000000.toInt()), 1e-4f)
        assertEquals(1f, AdaptiveTextContrast.relativeLuminance(0xFFFFFFFF.toInt()), 1e-4f)
    }

    /**
     * The bug: Frame defaults to the `HIDDEN` backdrop, so the clock sits on black - and the
     * correction measured the *cover* instead, decided a bright album meant "darken the text", and
     * produced a near-black clock on a black screen. Both artwork-hiding styles must answer for
     * the field they actually paint.
     */
    @Test
    fun `a backdrop that hides the artwork is measured as black, not as the cover`() {
        listOf(PlayerBackgroundStyle.HIDDEN, PlayerBackgroundStyle.ECLIPSE).forEach { style ->
            assertEquals(
                    style.name,
                    AdaptiveTextContrast.HIDDEN_BACKDROP_LUMINANCE,
                    AdaptiveTextContrast.backdropLuminance(style) { 0.82f }!!,
                    1e-6f)
        }
    }

    /** Nothing to sample there, so the pixel reads must not happen at all. */
    @Test
    fun `a hidden backdrop never samples the artwork`() {
        var sampled = false
        AdaptiveTextContrast.backdropLuminance(PlayerBackgroundStyle.HIDDEN) {
            sampled = true
            0.82f
        }
        assertFalse(sampled)
    }

    /** Every treatment that puts artwork on screen still answers from the artwork. */
    @Test
    fun `an artwork treatment reports the measured band`() {
        listOf(
                PlayerBackgroundStyle.COVER,
                PlayerBackgroundStyle.BLUR,
                PlayerBackgroundStyle.SQUARE_SHARP,
                PlayerBackgroundStyle.EXPRESSIVE,
                PlayerBackgroundStyle.POSTER
        ).forEach { style ->
            assertEquals(
                    style.name,
                    0.82f,
                    AdaptiveTextContrast.backdropLuminance(style) { 0.82f }!!,
                    1e-6f)
        }
        assertNull(AdaptiveTextContrast.backdropLuminance(PlayerBackgroundStyle.COVER) { null })
    }

    /**
     * End to end, on the reported case: a pale cover behind an artwork-hiding backdrop must lift
     * the text, where measuring the cover would have darkened it into the black field.
     */
    @Test
    fun `a pale cover behind a hidden backdrop lifts rather than darkens`() {
        val accent = 0xFF7A6A55.toInt()
        val onArtwork = AdaptiveTextContrast.adapt(accent, AdaptiveTextContrast.backdropBand(
                PlayerBackgroundStyle.COVER) { BackdropBand.uniform(0.82f) }!!)
        val onBlack = AdaptiveTextContrast.adapt(accent, AdaptiveTextContrast.backdropBand(
                PlayerBackgroundStyle.HIDDEN) { BackdropBand.uniform(0.82f) }!!)
        assertTrue(
                "expected a darkening over pale artwork",
                AdaptiveTextContrast.relativeLuminance(onArtwork) <
                        AdaptiveTextContrast.relativeLuminance(accent))
        assertTrue(
                "expected no darkening on black",
                AdaptiveTextContrast.relativeLuminance(onBlack) >=
                        AdaptiveTextContrast.relativeLuminance(accent))
        assertTrue(Legibility.ratioToLuminance(onBlack, 0.0) >= AdaptiveTextContrast.TEXT_RATIO - 0.01)
    }

    @Test
    fun `a hidden backdrop is a uniform band of its painted field`() {
        var sampled = false
        val band = AdaptiveTextContrast.backdropBand(PlayerBackgroundStyle.HIDDEN) {
            sampled = true
            BackdropBand.uniform(0.82f)
        }!!
        assertFalse(sampled)
        assertTrue(band.isUniform)
        assertEquals(AdaptiveTextContrast.HIDDEN_BACKDROP_LUMINANCE, band.mean, 1e-6f)
    }

    @Test
    fun `an icon goes by most of what is behind it`() {
        // Black dots on yellow: a line of text keeps its white there, and an icon between them does not.
        val dots = BackdropBand(.6f, .01f, .8f)
        assertEquals(Legibility.WHITE, AdaptiveTextContrast.designedWhite(dots))
        assertEquals(Legibility.BLACK, AdaptiveTextContrast.designedIcon(dots))
        assertEquals(Legibility.WHITE, AdaptiveTextContrast.designedIcon(BackdropBand(.1f, .01f, .8f)))
        assertEquals(Legibility.WHITE, AdaptiveTextContrast.designedIcon(null))
    }

    @Test
    fun `the artist of Classic stays light as long as white reads there`() {
        val lilac = 0xFFD9CCFF.toInt()
        for (mean in listOf(.02f, .1f, .2f, .28f)) {
            val ink = AdaptiveTextContrast.overCover(lilac, BackdropBand(mean, mean / 2f, mean * 1.5f))
            assertTrue("$mean", Legibility.luminance(ink) > mean)
            assertTrue("$mean", Legibility.ratioToLuminance(ink, mean.toDouble()) >= Legibility.GLYPH)
        }
        val pale = BackdropBand(.8f, .7f, .9f)
        val ink = AdaptiveTextContrast.overCover(lilac, pale)
        assertTrue(Legibility.isLegibleOver(ink, pale, Legibility.TEXT))
    }

    @Test
    fun `a face's white turns black where most of the band is pale and black reads on all of it`() {
        assertEquals(Legibility.BLACK,
                AdaptiveTextContrast.designedWhite(BackdropBand(.85f, .7f, .95f)))
        // The fade a new install starts with, over the lower half of a pale cover.
        assertEquals(Legibility.BLACK,
                AdaptiveTextContrast.designedWhite(BackdropBand(.55f, .16f, .93f)))
        assertEquals("a bright corner", Legibility.WHITE,
                AdaptiveTextContrast.designedWhite(BackdropBand(.2f, .12f, .93f)))
        // A bright sky over a dark hill keeps the white, and so does a mid-tone cover.
        assertEquals(Legibility.WHITE,
                AdaptiveTextContrast.designedWhite(BackdropBand(.5f, .05f, .95f)))
        assertEquals(Legibility.WHITE, AdaptiveTextContrast.designedWhite(BackdropBand.uniform(.25f)))
        assertEquals(Legibility.WHITE, AdaptiveTextContrast.designedWhite(null))
    }
}
