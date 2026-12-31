package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.color.SchemeVariant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SurfaceColorTreatmentTest {
    @Test
    fun componentCanFollowEachGlobalTreatment() {
        assertEquals(
                SurfaceColorTreatment.NORMAL,
                SurfaceColorTreatment.FOLLOW.resolveAgainst(SurfaceColorTreatment.NORMAL))
        assertEquals(
                SurfaceColorTreatment.DESATURATED,
                SurfaceColorTreatment.FOLLOW.resolveAgainst(SurfaceColorTreatment.DESATURATED))
        assertEquals(
                SurfaceColorTreatment.EXPRESSIVE,
                SurfaceColorTreatment.FOLLOW.resolveAgainst(SurfaceColorTreatment.EXPRESSIVE))
    }

    @Test
    fun explicitComponentTreatmentWinsOverGlobal() {
        assertEquals(
                SurfaceColorTreatment.EXPRESSIVE,
                SurfaceColorTreatment.EXPRESSIVE.resolveAgainst(SurfaceColorTreatment.NORMAL))
    }

    @Test
    fun legacyColorModesRemainReadable() {
        assertEquals(
                SurfaceColorTreatment.NORMAL,
                SurfaceColorTreatment.fromPreference("custom"))
        assertEquals(
                SurfaceColorTreatment.NORMAL,
                SurfaceColorTreatment.fromPreference("neutral"))
        assertEquals(
                SurfaceColorTreatment.EXPRESSIVE,
                SurfaceColorTreatment.fromPreference("album"))
        assertEquals(
                SurfaceColorTreatment.DESATURATED,
                SurfaceColorTreatment.fromPreference("album", legacyDesaturated = true))
    }

    @Test
    fun harmonyTreatmentsParseFromTheirPreferenceValues() {
        // These strings are also in the phone's wear_color_treatment_values array; a mismatch
        // would silently render the fallback instead of the treatment the user picked.
        assertEquals(SurfaceColorTreatment.COMPLEMENTARY,
                SurfaceColorTreatment.fromPreference("complementary"))
        assertEquals(SurfaceColorTreatment.TRIADIC,
                SurfaceColorTreatment.fromPreference("triadic"))
        assertEquals(SurfaceColorTreatment.ANALOGOUS,
                SurfaceColorTreatment.fromPreference("analogous"))
        assertEquals(SurfaceColorTreatment.MONOCHROME,
                SurfaceColorTreatment.fromPreference("monochrome"))
        assertEquals(SurfaceColorTreatment.DUOTONE,
                SurfaceColorTreatment.fromPreference("duotone"))
    }

    @Test
    fun anOlderWatchDegradesAnUnknownTreatmentToItsDefault() {
        // A 3.0 watch paired to a 3.1 phone receives e.g. "triadic" and must land on the closest
        // album-derived look rather than dropping to the fixed Normal colour.
        assertEquals(
                SurfaceColorTreatment.EXPRESSIVE,
                SurfaceColorTreatment.fromPreference(
                        "some_future_treatment", default = SurfaceColorTreatment.EXPRESSIVE))
        assertEquals(
                SurfaceColorTreatment.FOLLOW,
                SurfaceColorTreatment.fromPreference("some_future_treatment"))
    }

    @Test
    fun harmonyTreatmentsAreAlbumDerived() {
        // isAlbumDerived gates palette extraction on the watch: a harmony marked otherwise would
        // leave the renderer with no album swatches to build the harmony from.
        for (treatment in listOf(
                SurfaceColorTreatment.EXPRESSIVE, SurfaceColorTreatment.DESATURATED,
                SurfaceColorTreatment.COMPLEMENTARY, SurfaceColorTreatment.TRIADIC,
                SurfaceColorTreatment.ANALOGOUS, SurfaceColorTreatment.MONOCHROME,
                SurfaceColorTreatment.DUOTONE)) {
            assertTrue("$treatment must be album-derived", treatment.isAlbumDerived)
        }
        assertFalse(SurfaceColorTreatment.NORMAL.isAlbumDerived)
        assertFalse(SurfaceColorTreatment.FOLLOW.isAlbumDerived)
    }

    @Test
    fun materialYouAndTheHarmoniesAreDrawnByTheMaterialEngine() {
        // Each of these must reach AlbumColorScheme with its own variant: one that fell back to the
        // classic engine would paint the HSL colours again, loud on one cover and dark on the next.
        val expected = mapOf(
                SurfaceColorTreatment.MATERIAL_YOU to SchemeVariant.CONTENT,
                SurfaceColorTreatment.COMPLEMENTARY to SchemeVariant.COMPLEMENTARY,
                SurfaceColorTreatment.TRIADIC to SchemeVariant.TRIADIC,
                SurfaceColorTreatment.ANALOGOUS to SchemeVariant.ANALOGOUS,
                SurfaceColorTreatment.MONOCHROME to SchemeVariant.MONOCHROME,
                SurfaceColorTreatment.DUOTONE to SchemeVariant.DUOTONE)
        expected.forEach { (treatment, variant) ->
            assertEquals("$treatment", variant, treatment.materialVariant)
        }
    }

    @Test
    fun theClassicTreatmentsKeepTheClassicEngine() {
        // Album palette (expressive, the default) and Soft album color (desaturated) are the app's
        // original look and must render exactly as they always did; Normal and Follow are not
        // album-derived at all.
        for (treatment in listOf(
                SurfaceColorTreatment.EXPRESSIVE, SurfaceColorTreatment.DESATURATED,
                SurfaceColorTreatment.NORMAL, SurfaceColorTreatment.FOLLOW)) {
            assertNull("$treatment", treatment.materialVariant)
        }
    }

    @Test
    fun onlyTheMaterialEngineAsksForTheCoversSeed() {
        // The seed is a quantization pass of its own; asking for it on the classic engine would
        // spend it on every cover for nothing, and not asking for it on a harmony would build the
        // harmony from Palette's swatch instead of Android's choice.
        for (value in listOf("material_you", "complementary", "triadic", "analogous",
                "monochrome", "duotone")) {
            assertTrue(value, SurfaceColorTreatment.needsMaterialSeed(listOf("follow", value)))
        }
        assertTrue(SurfaceColorTreatment.needsMaterialSeed(listOf(" triadic ")))
        assertFalse(SurfaceColorTreatment.needsMaterialSeed(
                listOf("expressive", "desaturated", "normal", "follow", "face", null, "")))
    }

    @Test
    fun componentCanFollowAHarmonyGlobal() {
        assertEquals(
                SurfaceColorTreatment.TRIADIC,
                SurfaceColorTreatment.FOLLOW.resolveAgainst(SurfaceColorTreatment.TRIADIC))
    }

    @Test
    fun colorModifiersParseFromTheirPreferenceValues() {
        assertEquals(ColorModifier.NONE, ColorModifier.fromPreference("none"))
        assertEquals(ColorModifier.VIBRANT, ColorModifier.fromPreference("vibrant"))
        assertEquals(ColorModifier.PASTEL, ColorModifier.fromPreference("pastel"))
        assertEquals(ColorModifier.WARM, ColorModifier.fromPreference("warm"))
        assertEquals(ColorModifier.COOL, ColorModifier.fromPreference("cool"))
        // An unset or unknown value must be the identity, never a surprise recolour.
        assertEquals(ColorModifier.NONE, ColorModifier.fromPreference(null))
        assertEquals(ColorModifier.NONE, ColorModifier.fromPreference("future_modifier"))
    }

    @Test
    fun warmAndCoolBiasHueInOppositeDirections() {
        // A green source (120°) sits between the two anchors, so the bias direction is unambiguous.
        val source = 120f
        val warm = ColorModifier.biasHue(source, ColorModifier.WARM_ANCHOR)
        val cool = ColorModifier.biasHue(source, ColorModifier.COOL_ANCHOR)
        assertTrue("warm should pull toward amber", warm < source)
        assertTrue("cool should pull toward azure", cool > source)
        // A bias, not a recolour: the album's own hue still dominates.
        assertTrue(kotlin.math.abs(warm - source) < kotlin.math.abs(source - ColorModifier.WARM_ANCHOR))
    }

    @Test
    fun hueShiftIsExportableAndFaceScoped() {
        // Missing from either registry and the control silently never reaches the watch.
        assertTrue(MiscPreferences.EXPORTABLE.contains(MiscPreferences.WEAR_COLOR_HUE_SHIFT))
        assertTrue(FaceScopedPreferences.SCOPED_KEYS
                .contains(MiscPreferences.WEAR_COLOR_HUE_SHIFT.key))
        // Default must be the exact identity so existing installs render unchanged.
        assertEquals(0, MiscPreferences.WEAR_COLOR_HUE_SHIFT.defaultValue)
    }

    @Test
    fun biasHueTakesTheShortWayAroundTheWheel() {
        // 350° biased toward amber (35°) must cross 0°, not travel backwards through 180°.
        val biased = ColorModifier.biasHue(350f, ColorModifier.WARM_ANCHOR)
        assertTrue("expected to move forward past 0, was $biased", biased >= 350f || biased < 35f)
    }




    @Test
    fun turningThePaletteOffKeepsThePrimaryAndDropsTheCompanions() {
        val triad = ColorHarmony.Triad(0x112233, 0x445566, 0x778899)
        val single = SurfacePaletteResolver.flatten(triad, multiColor = false)
        // The primary is the colour the treatment arrived at; collapsing must not substitute a
        // companion, which would look like the theme changing rather than simplifying.
        assertEquals(triad.primary, single.primary)
        assertEquals(triad.primary, single.secondary)
        assertEquals(triad.primary, single.tertiary)
    }

    @Test
    fun aPaletteIsLeftExactlyAsDerived() {
        val triad = ColorHarmony.Triad(0x112233, 0x445566, 0x778899)
        assertEquals(triad, SurfacePaletteResolver.flatten(triad, multiColor = true))
    }

    @Test
    fun colourPaletteSwitchIsExportableAndFaceScoped() {
        // Missing from either registry and the control silently never reaches the watch, or
        // changes every face at once.
        assertTrue(MiscPreferences.EXPORTABLE.contains(MiscPreferences.WEAR_NORMAL_COLOR_MULTI))
        assertTrue(FaceScopedPreferences.SCOPED_KEYS
                .contains(MiscPreferences.WEAR_NORMAL_COLOR_MULTI.key))
        // A palette is what every existing install already renders.
        assertEquals(true, MiscPreferences.WEAR_NORMAL_COLOR_MULTI.defaultValue)
    }

    @Test
    fun backdropColorIsAClassicAlbumTreatment() {
        // Stored as "backdrop" in the phone's arrays, saved faces and published themes.
        assertEquals(SurfaceColorTreatment.BACKDROP, SurfaceColorTreatment.fromPreference("backdrop"))
        assertEquals("backdrop", SurfaceColorTreatment.BACKDROP_VALUE)
        // Drawn from the Palette swatches like Album palette, so it needs the extraction but not
        // the Material seed.
        assertNull(SurfaceColorTreatment.BACKDROP.materialVariant)
        assertTrue(SurfaceColorTreatment.BACKDROP.isAlbumDerived)
        assertFalse(SurfaceColorTreatment.needsMaterialSeed(listOf("backdrop")))
        assertEquals(SurfaceColorTreatment.HIGHLIGHT, SurfaceColorTreatment.fromPreference("highlight"))
        assertNull(SurfaceColorTreatment.HIGHLIGHT.materialVariant)
        assertTrue(SurfaceColorTreatment.HIGHLIGHT.isAlbumDerived)
    }

    @Test
    fun theBackdropLeadsAndTheCoversOwnColoursFollowWithoutRepeatingIt() {
        val room = 0x506058
        val olive = 0xB0B080
        val pale = 0xC8D0B0
        // The usual accent is the olive: it follows the room, then the next colour.
        assertEquals(listOf(olive, pale),
                SurfacePaletteResolver.companionsAfter(room, olive, pale, room))
        // When the background already is the accent, nothing is listed twice.
        assertEquals(listOf(pale),
                SurfacePaletteResolver.companionsAfter(room, room, pale, pale))
    }
}
