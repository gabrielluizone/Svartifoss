package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.color.AlbumColorScheme
import com.svartifoss.snfell.common.color.Hct
import com.svartifoss.snfell.common.color.SchemeVariant
import com.svartifoss.snfell.common.color.TemperatureCache
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * The five colour harmonies as the Material engine draws them, through the same entry point the
 * watch and the phone preview call ([SurfacePaletteResolver.derive]).
 *
 * They used to rotate the accent in HSL and set each slot to an HSL lightness, which is not how
 * light a colour looks - so a triad off a yellow cover was three pale colours and off a navy one
 * three murky ones, and a grey cover was harmonised as if it were red. What is pinned here is the
 * opposite: every slot at the tone its role has whatever the cover, the hues each harmony is named
 * for, and no colour a colourless cover does not have.
 */
class MaterialHarmonyTreatmentTest {

    private val red = 0xFFB3261E.toInt()
    private val navy = 0xFF1A2A5C.toInt()
    private val yellow = 0xFFF2D94C.toInt()
    private val pastelPink = 0xFFF4C7D6.toInt()
    private val grey = 0xFF8B8B8B.toInt()
    private val teal = 0xFF2A8C82.toInt()

    private val harmonies = listOf(
            SurfaceColorTreatment.COMPLEMENTARY,
            SurfaceColorTreatment.TRIADIC,
            SurfaceColorTreatment.ANALOGOUS,
            SurfaceColorTreatment.MONOCHROME,
            SurfaceColorTreatment.DUOTONE)

    private fun derive(
            treatment: SurfaceColorTreatment,
            seed: Int,
            secondary: Int = seed,
            tertiary: Int = seed,
            hueShift: Float = 0f,
            modifier: ColorModifier = ColorModifier.NONE
    ) = SurfacePaletteResolver.derive(
            treatment, modifier, seed, secondary, tertiary, fixedColor = 0xFF000000.toInt(),
            hueShiftDegrees = hueShift, materialSeed = seed)

    private fun hct(color: Int) = Hct.fromInt(color)

    private fun hueGap(a: Double, b: Double): Double {
        val d = abs(a - b) % 360.0
        return if (d > 180.0) 360.0 - d else d
    }

    @Test
    fun everyHarmonyPutsItsMainColourAtTheSameToneOnEveryCover() {
        // The report this answers: one cover's accent too strong, the next too dark. The main
        // colour is tone 80 - Material's dark-theme primary - on a navy, a yellow and a pastel alike.
        for (treatment in harmonies) {
            for (seed in listOf(red, navy, yellow, pastelPink, teal)) {
                val primary = derive(treatment, seed, secondary = teal, tertiary = yellow).primary
                assertEquals("$treatment on ${Integer.toHexString(seed)}",
                        AlbumColorScheme.ACCENT_TONE, hct(primary).tone, 0.6)
            }
        }
    }

    @Test
    fun triadicSpacesItsHuesAThirdOfTheWheelApart() {
        val seedHue = hct(red).hue
        val triad = derive(SurfaceColorTreatment.TRIADIC, red)
        assertEquals(120.0, hueGap(hct(triad.primary).hue, seedHue), 3.0)
        assertEquals(120.0, hueGap(hct(triad.secondary).hue, seedHue), 3.0)
        assertEquals(0.0, hueGap(hct(triad.tertiary).hue, seedHue), 3.0)
        // And the two turned hues are on opposite sides of the seed, not the same one twice.
        assertEquals(120.0, hueGap(hct(triad.primary).hue, hct(triad.secondary).hue), 4.0)
    }

    @Test
    fun complementaryLeadsWithMaterialsComplementAndKeepsTheCoverBehindIt() {
        val seed = hct(red)
        val triad = derive(SurfaceColorTreatment.COMPLEMENTARY, red)
        val complement = TemperatureCache(seed).complement
        assertEquals(complement.hue, hct(triad.primary).hue, 3.0)
        // The opposite colour, not a neighbour: far round the wheel from the seed.
        assertTrue(hueGap(hct(triad.primary).hue, seed.hue) > 90.0)
        // The cover's own hue in the companion slots.
        assertEquals(0.0, hueGap(hct(triad.tertiary).hue, seed.hue), 3.0)
        assertEquals(0.0, hueGap(hct(triad.secondary).hue, seed.hue), 3.0)
    }

    @Test
    fun analogousTakesTheCoversNeighbours() {
        // A fixed CAM16 turn, the same size on every hue: Material's temperature steps measured 17
        // degrees on a green and 77 on a cyan, which is not what "neighbouring" promises.
        for (seed in listOf(teal, red, navy, yellow)) {
            val seedHue = hct(seed).hue
            val triad = derive(SurfaceColorTreatment.ANALOGOUS, seed)
            assertEquals(AlbumColorScheme.ANALOGOUS_STEP,
                    hueGap(hct(triad.primary).hue, seedHue), 3.0)
            assertEquals(0.0, hueGap(hct(triad.secondary).hue, seedHue), 3.0)
            assertEquals(2 * AlbumColorScheme.ANALOGOUS_STEP,
                    hueGap(hct(triad.tertiary).hue, seedHue), 3.0)
        }
    }

    @Test
    fun monochromeIsOneHueAtThreeTones() {
        val triad = derive(SurfaceColorTreatment.MONOCHROME, red)
        val seedHue = hct(red).hue
        listOf(triad.primary, triad.secondary, triad.tertiary).forEach {
            assertEquals(0.0, hueGap(hct(it).hue, seedHue), 3.0)
        }
        assertEquals(AlbumColorScheme.ACCENT_TONE, hct(triad.primary).tone, 0.6)
        assertEquals(AlbumColorScheme.LADDER_DEEP_TONE, hct(triad.secondary).tone, 0.6)
        assertEquals(AlbumColorScheme.LADDER_LIGHT_TONE, hct(triad.tertiary).tone, 0.6)
    }

    @Test
    fun duotonePairsTheSeedWithTheCoversMostDifferentColour() {
        // Red seed; the companions are a near-red and a teal: the teal is the second colour.
        val nearRed = 0xFFC0392B.toInt()
        val triad = derive(SurfaceColorTreatment.DUOTONE, red, secondary = nearRed, tertiary = teal)
        assertEquals(0.0, hueGap(hct(triad.primary).hue, hct(red).hue), 3.0)
        assertEquals(0.0, hueGap(hct(triad.secondary).hue, hct(teal).hue), 3.0)
        assertEquals(0.0, hueGap(hct(triad.tertiary).hue, hct(teal).hue), 3.0)
        assertEquals(AlbumColorScheme.ACCENT_TONE, hct(triad.secondary).tone, 0.6)
        assertEquals(AlbumColorScheme.LADDER_LIGHT_TONE, hct(triad.tertiary).tone, 0.6)
    }

    @Test
    fun aDuotoneWithNoSecondColourIsTheLadderNotAFakePair() {
        // Only greys and a colour too close to the seed: no pair, so no invented second hue.
        val nearRed = 0xFFC0392B.toInt()
        assertNull(AlbumColorScheme.duotonePair(hct(red), intArrayOf(grey, nearRed, red)))
        val triad = derive(SurfaceColorTreatment.DUOTONE, red, secondary = grey, tertiary = nearRed)
        assertEquals(triad, derive(SurfaceColorTreatment.MONOCHROME, red))
        // A colourful candidate far enough away is taken.
        assertNotNull(AlbumColorScheme.duotonePair(hct(red), intArrayOf(grey, teal)))
    }

    @Test
    fun aGreyCoverIsAGreyLadderUnderEveryHarmony() {
        // Rotating, mirroring or pairing a grey turns nothing; the HSL harmonies gave it red.
        for (treatment in harmonies) {
            val triad = derive(treatment, grey, secondary = teal, tertiary = yellow)
            listOf(triad.primary, triad.secondary, triad.tertiary).forEach {
                assertTrue("$treatment -> ${Integer.toHexString(it)} chroma ${hct(it).chroma}",
                        hct(it).chroma < AlbumColorScheme.NEUTRAL_CHROMA)
            }
            assertEquals("$treatment", AlbumColorScheme.LADDER_DEEP_TONE,
                    hct(triad.secondary).tone, 0.6)
        }
    }

    @Test
    fun eachHarmonyLooksDifferentOnTheMainColour() {
        // On a face that paints only the primary, a harmony identical to Material You would be a
        // name with nothing behind it. The ones that choose a new main hue must show it there.
        val materialYou = derive(SurfaceColorTreatment.MATERIAL_YOU, teal).primary
        for (treatment in listOf(SurfaceColorTreatment.COMPLEMENTARY,
                SurfaceColorTreatment.TRIADIC, SurfaceColorTreatment.ANALOGOUS)) {
            assertNotEquals("$treatment", materialYou, derive(treatment, teal).primary)
        }
    }

    @Test
    fun theSurfacesReadAHarmonyByTone() {
        // The shared transforms recognise a harmony's colours as their scheme's, so a dark panel
        // off a triad is as dark on every cover and keeps its hue, with no chroma added.
        for (seed in listOf(red, yellow, navy)) {
            val accent = derive(SurfaceColorTreatment.TRIADIC, seed).primary
            val panel = PaletteTransforms.tonalSurface(accent, 0.22f, 0.30f, 0.90f)
            assertEquals(AlbumColorScheme.toneForHslLightness(0.22f), hct(panel).tone, 0.6)
            assertEquals(0.0, hueGap(hct(panel).hue, hct(accent).hue), 6.0)
            assertTrue(hct(panel).chroma <= hct(seed).chroma + 1.0)
        }
    }

    @Test
    fun theHueShiftTurnsTheWholeHarmony() {
        val plain = derive(SurfaceColorTreatment.TRIADIC, red)
        val turned = derive(SurfaceColorTreatment.TRIADIC, red, hueShift = 60f)
        assertEquals(60.0, hueGap(hct(plain.primary).hue, hct(turned.primary).hue), 4.0)
        assertEquals(60.0, hueGap(hct(plain.tertiary).hue, hct(turned.tertiary).hue), 4.0)
    }

    @Test
    fun theVibrantToneRaisesChromaWithoutMovingTheTone() {
        // A muted cover, so the raised chroma exists at every tone and the comparison is fair.
        val mutedTeal = 0xFF5E7A78.toInt()
        val plain = derive(SurfaceColorTreatment.ANALOGOUS, mutedTeal).primary
        val vibrant = derive(SurfaceColorTreatment.ANALOGOUS, mutedTeal,
                modifier = ColorModifier.VIBRANT).primary
        assertTrue(hct(vibrant).chroma > hct(plain).chroma)
        assertEquals(hct(plain).tone, hct(vibrant).tone, 0.6)
    }

    @Test
    fun theSchemesAreShared() {
        assertSame(
                AlbumColorScheme.forVariant(SchemeVariant.TRIADIC, red),
                AlbumColorScheme.forVariant(SchemeVariant.TRIADIC, red))
        assertNotEquals(
                AlbumColorScheme.forVariant(SchemeVariant.TRIADIC, red).primary,
                AlbumColorScheme.forVariant(SchemeVariant.CONTENT, red).primary)
    }

    @Test
    fun theCoverColourIsTheSeedNotTheAccent() {
        // Note reads its title's ink from how light the cover is. A Material accent is tone 80 on a
        // dark cover too, so the face asks for the colour the scheme was built from instead.
        val accent = derive(SurfaceColorTreatment.MATERIAL_YOU, navy).primary
        val cover = com.svartifoss.snfell.common.color.SchemeProvenance.coverColorOf(accent)
        assertEquals(hct(navy).tone, hct(cover).tone, 1.0)
        assertTrue(hct(cover).tone < 40.0)
        // A colour no scheme produced stands for itself.
        assertEquals(0xFF123456.toInt(),
                com.svartifoss.snfell.common.color.SchemeProvenance.coverColorOf(0xFF123456.toInt()))
    }
}
