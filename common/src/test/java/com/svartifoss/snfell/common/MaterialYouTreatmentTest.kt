package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.color.AlbumColorScheme
import com.svartifoss.snfell.common.color.Hct
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.common.color.SchemeProvenance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The Material You colour treatment end to end, through the same entry points the watch and the
 * phone preview call: [SurfacePaletteResolver.derive] and the shared [PaletteTransforms].
 *
 * Unlike the HSL treatments, this whole path is pure, so the colours themselves are pinned here -
 * in particular that a grey cover stays grey through every transform the faces apply (the HSL
 * path turns it red or blue) and that a pastel is not turned into a loud surface.
 */
class MaterialYouTreatmentTest {

    private val grey = 0xFF8B8B8B.toInt()
    private val coolGrey = 0xFFB4BAC2.toInt()
    private val red = 0xFFB3261E.toInt()
    private val cream = 0xFFE8D9C4.toInt()

    private fun derive(
            seed: Int,
            modifier: ColorModifier = ColorModifier.NONE,
            hueShift: Float = 0f,
            multiColor: Boolean = true,
            rawPrimary: Int = 0xFF336699.toInt()
    ) = SurfacePaletteResolver.derive(
            SurfaceColorTreatment.MATERIAL_YOU, modifier,
            rawPrimary, rawPrimary, rawPrimary, fixedColor = 0xFF000000.toInt(),
            hueShiftDegrees = hueShift, multiColor = multiColor, materialSeed = seed)

    private fun chroma(color: Int) = Hct.fromInt(color).chroma

    private fun tone(color: Int) = Hct.fromInt(color).tone

    @Test
    fun theTreatmentParsesAndCountsAsAlbumDerived() {
        assertEquals(SurfaceColorTreatment.MATERIAL_YOU,
                SurfaceColorTreatment.fromPreference("material_you"))
        assertTrue(SurfaceColorTreatment.MATERIAL_YOU.isAlbumDerived)
        assertTrue(SurfaceColorTreatment.needsMaterialSeed(listOf("follow", "material_you")))
        assertFalse(SurfaceColorTreatment.needsMaterialSeed(listOf("follow", "expressive", null)))
    }

    @Test
    fun theTriadIsMaterialsDarkPrimarySecondaryAndTertiary() {
        val triad = derive(red)
        val scheme = AlbumColorScheme.forSeed(red)
        assertEquals(scheme.primary, triad.primary)
        assertEquals(scheme.secondary, triad.secondary)
        assertEquals(scheme.tertiary, triad.tertiary)
        assertEquals(80.0, tone(triad.primary), 0.6)
    }

    @Test
    fun withoutASeedThePaletteAccentStandsIn() {
        val raw = 0xFF2E7D32.toInt()
        val triad = SurfacePaletteResolver.derive(
                SurfaceColorTreatment.MATERIAL_YOU, ColorModifier.NONE, raw, raw, raw, 0)
        assertEquals(AlbumColorScheme.forSeed(raw).primary, triad.primary)
    }

    @Test
    fun aGreyCoverStaysGreyThroughEveryTransform() {
        // A true grey and a faintly cool one. Neither may come out more colourful than the cover
        // is: the HSL path promoted both to saturation 0.45 (red for the grey, periwinkle for the
        // cool grey). Material keeps the cover's own chroma; its neutral variant adds 4, which is
        // the most any of these may gain.
        for (seed in listOf(grey, coolGrey)) {
            val ceiling = maxOf(chroma(seed), chroma(seed) / 8.0 + 4.0) + 0.75
            val accent = derive(seed).primary
            val painted = listOf(
                    accent,
                    PaletteTransforms.textAccent(accent),
                    PaletteTransforms.surfaceAccent(accent),
                    PaletteTransforms.tonalSurface(accent, 0.74f, 0.40f, 0.92f),
                    PaletteTransforms.tonalSurface(accent, 0.22f, 0.30f, 0.90f),
                    PaletteTransforms.sameHueTone(accent, .42f),
                    PaletteTransforms.shadingTone(accent),
                    PaletteTransforms.tunedFaceColor(accent, .62f, .74f),
                    PaletteTransforms.softenedAlbumAccent(accent))
            painted.forEach {
                assertTrue("${Integer.toHexString(seed)} (chroma ${chroma(seed)}) -> " +
                        "${Integer.toHexString(it)} chroma ${chroma(it)}", chroma(it) <= ceiling)
            }
        }
        // And the true grey stays below the chroma Android itself treats as "no hue".
        assertTrue(chroma(derive(grey).primary) < AlbumColorScheme.NEUTRAL_CHROMA)
    }

    @Test
    fun transformsKeepTheirLightnessButMeasureItAsTone() {
        val accent = derive(red).primary
        // A dark panel is as light as a grey of the same HSL lightness, on every hue.
        assertEquals(AlbumColorScheme.toneForHslLightness(0.22f),
                tone(PaletteTransforms.tonalSurface(accent, 0.22f)), 0.6)
        assertEquals(AlbumColorScheme.toneForHslLightness(0.13f),
                tone(PaletteTransforms.shadingTone(accent)), 0.6)
        // The accent is already above the text floor and inside the filled-surface band.
        assertEquals(80.0, tone(PaletteTransforms.textAccent(accent)), 0.6)
        assertEquals(80.0, tone(PaletteTransforms.surfaceAccent(accent)), 0.6)
        // Its hue survives the trip: the panel is the album's red, darker - not a new colour.
        val panelHue = Hct.fromInt(PaletteTransforms.tonalSurface(accent, 0.22f)).hue
        assertTrue(com.svartifoss.snfell.common.color.Hct.fromInt(red).hue.let {
            val d = Math.abs(panelHue - it)
            minOf(d, 360 - d) < 6.0
        })
    }

    @Test
    fun aPastelIsNotTurnedIntoALoudSurface() {
        // The cream cover's dark surface keeps the cream's low chroma; HSL saturation, which reads
        // close to 1.0 on a light cream, would have made it a strong brown.
        val accent = derive(cream).primary
        val surface = PaletteTransforms.tonalSurface(accent, 0.22f, 0.30f, 0.90f)
        assertTrue("surface chroma ${chroma(surface)}", chroma(surface) <= Hct.fromInt(cream).chroma + 1.0)
    }

    @Test
    fun theSoftenedAccentIsTheNeutralVariant() {
        val accent = derive(red).primary
        val softened = PaletteTransforms.softenedAlbumAccent(accent)
        val scheme = AlbumColorScheme.forSeed(red)
        assertEquals(scheme.neutralVariantPalette.tone(80), softened)
    }

    @Test
    fun turningThePaletteOffLeavesThePrimary() {
        val triad = derive(red, multiColor = false)
        assertEquals(triad.primary, triad.secondary)
        assertEquals(triad.primary, triad.tertiary)
    }

    @Test
    fun aHueShiftTurnsAChromaticCoverButNotAGreyOne() {
        assertTrue(derive(red, hueShift = 120f).primary != derive(red).primary)
        assertEquals(derive(grey).primary, derive(grey, hueShift = 120f).primary)
    }

    @Test
    fun colourTheSchemeDidNotProduceTakesTheOldPath() {
        assertNull(SchemeProvenance.sourceOf(0xFF123456.toInt()))
        assertNotNull(SchemeProvenance.sourceOf(derive(red).primary))
    }

    @Test
    fun whiteAndBlackBelongToNoCover() {
        val source = SchemeProvenance.sourceOf(derive(red).primary)!!
        assertEquals(0xFFFFFFFF.toInt(), source.atTone(100.0))
        assertEquals(0xFF000000.toInt(), source.atTone(0.0))
        assertNull(SchemeProvenance.sourceOf(0xFFFFFFFF.toInt()))
        assertNull(SchemeProvenance.sourceOf(0xFF000000.toInt()))
        // So a white line that is darkened for a pale cover is a grey.
        val grey = Legibility.withTone(0xFFFFFFFF.toInt(), 45.0)
        val channels = listOf(grey shr 16 and 0xFF, grey shr 8 and 0xFF, grey and 0xFF)
        assertTrue("$channels", channels.max() - channels.min() <= 6)
    }
}
