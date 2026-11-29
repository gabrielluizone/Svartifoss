package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.color.AlbumColorScheme
import com.svartifoss.snfell.common.color.Hct
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.common.color.SchemeVariant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * Android's other Material styles - Vivid (Vibrant), True color (Fidelity) and Subtle (Neutral) -
 * through the entry point the watch and the phone preview call.
 *
 * Each is pinned on what it is for, on looking different from Material You on the covers where a
 * naive port would not (the picker previews every option, and an option that draws the same
 * picture reads as one that does nothing), and on the rule every Material treatment keeps: a grey
 * cover stays grey.
 */
class MaterialStylesTreatmentTest {

    private val red = 0xFFB3261E.toInt()
    private val deepRed = 0xFF5C0A0A.toInt()
    private val mutedBrown = 0xFF7D6B5E.toInt()
    private val vividBlue = 0xFF1565FF.toInt()
    private val grey = 0xFF8B8B8B.toInt()
    private val paleSky = 0xFFBFD9F2.toInt()

    private val styles = listOf(
            SurfaceColorTreatment.VIVID,
            SurfaceColorTreatment.TRUE_COLOR,
            SurfaceColorTreatment.SUBTLE)

    private fun derive(
            treatment: SurfaceColorTreatment,
            seed: Int,
            modifier: ColorModifier = ColorModifier.NONE
    ) = SurfacePaletteResolver.derive(
            treatment, modifier, seed, seed, seed, fixedColor = 0xFF000000.toInt(),
            materialSeed = seed)

    private fun hct(color: Int) = Hct.fromInt(color)

    private fun hueGap(a: Double, b: Double): Double {
        val d = abs(a - b) % 360.0
        return if (d > 180.0) 360.0 - d else d
    }

    @Test
    fun theStoredValuesParseAndPickTheirSchemes() {
        assertEquals(SurfaceColorTreatment.VIVID, SurfaceColorTreatment.fromPreference("vivid"))
        assertEquals(SurfaceColorTreatment.TRUE_COLOR, SurfaceColorTreatment.fromPreference("true_color"))
        assertEquals(SurfaceColorTreatment.SUBTLE, SurfaceColorTreatment.fromPreference("subtle"))
        assertEquals(SchemeVariant.VIBRANT, SurfaceColorTreatment.VIVID.materialVariant)
        assertEquals(SchemeVariant.FIDELITY, SurfaceColorTreatment.TRUE_COLOR.materialVariant)
        assertEquals(SchemeVariant.NEUTRAL, SurfaceColorTreatment.SUBTLE.materialVariant)
        styles.forEach { assertTrue(it.isAlbumDerived) }
        assertTrue(SurfaceColorTreatment.needsMaterialSeed(listOf("vivid")))
    }

    /** `neutral` was an old spelling of Normal and still means it - which is why Subtle is `subtle`. */
    @Test
    fun theLegacyNeutralAliasStillMeansNormal() {
        assertEquals(SurfaceColorTreatment.NORMAL, SurfaceColorTreatment.fromPreference("neutral"))
    }

    @Test
    fun aGreyCoverStaysGreyInEveryStyle() {
        for (treatment in styles) {
            val triad = derive(treatment, grey)
            listOf(triad.primary, triad.secondary, triad.tertiary).forEach { slot ->
                assertTrue("$treatment gave chroma ${hct(slot).chroma}", hct(slot).chroma < 4.0)
            }
        }
    }

    /**
     * The trap Vivid is built around: at tone 80 a vivid cover's Material You accent is already at
     * the most chroma sRGB holds, so Vibrant read there drew the very same colour. Read deeper, it
     * is more colourful on every cover - dull or vivid - and still keeps the cover's hue.
     */
    @Test
    fun vividIsMoreColourfulThanMaterialYouOnEveryCover() {
        for (seed in listOf(mutedBrown, red, vividBlue)) {
            val vivid = hct(derive(SurfaceColorTreatment.VIVID, seed).primary)
            val materialYou = hct(derive(SurfaceColorTreatment.MATERIAL_YOU, seed).primary)
            assertTrue(
                    "${Integer.toHexString(seed)}: ${vivid.chroma} vs ${materialYou.chroma}",
                    vivid.chroma > materialYou.chroma * 1.25)
            assertEquals(AlbumColorScheme.VIVID_TONE, vivid.tone, 0.6)
            assertTrue(hueGap(vivid.hue, hct(seed).hue) < 8.0)
        }
    }

    /** Material's own table, including its rule that a hue exactly on a boundary is not turned. */
    @Test
    fun vibrantTurnsItsCompanionsByMaterialsTable() {
        val hues = doubleArrayOf(0.0, 41.0, 61.0, 101.0, 131.0, 181.0, 251.0, 301.0, 360.0)
        val secondary = doubleArrayOf(18.0, 15.0, 10.0, 12.0, 15.0, 18.0, 15.0, 12.0, 12.0)
        assertEquals(65.0, AlbumColorScheme.rotatedHue(50.0, hues, secondary), 1e-9)
        assertEquals(28.0, AlbumColorScheme.rotatedHue(10.0, hues, secondary), 1e-9)
        assertEquals(2.0, AlbumColorScheme.rotatedHue(350.0, hues, secondary), 1e-9)
        assertEquals(41.0, AlbumColorScheme.rotatedHue(41.0, hues, secondary), 1e-9)
    }

    /** True color keeps the cover's own depth - a deep red stays a red, not Material You's pink. */
    @Test
    fun trueColorKeepsTheCoversOwnTone() {
        val deep = hct(derive(SurfaceColorTreatment.TRUE_COLOR, deepRed).primary)
        assertEquals("a cover too dark to read is lifted only to the floor",
                AlbumColorScheme.TRUE_COLOR_MIN_TONE, deep.tone, 1.0)
        val materialYou = hct(derive(SurfaceColorTreatment.MATERIAL_YOU, deepRed).primary)
        assertTrue(deep.tone < materialYou.tone - 20.0)
        val red = hct(derive(SurfaceColorTreatment.TRUE_COLOR, red).primary)
        assertEquals(hct(this.red).tone.coerceAtLeast(AlbumColorScheme.TRUE_COLOR_MIN_TONE), red.tone, 1.0)
        val pale = hct(derive(SurfaceColorTreatment.TRUE_COLOR, paleSky).primary)
        assertEquals(hct(paleSky).tone, pale.tone, 1.0)
    }

    @Test
    fun subtleIsAlmostGrey() {
        val triad = derive(SurfaceColorTreatment.SUBTLE, vividBlue)
        listOf(triad.primary, triad.secondary, triad.tertiary).forEach { slot ->
            assertTrue("chroma ${hct(slot).chroma}", hct(slot).chroma in 4.0..18.0)
        }
        assertTrue(hueGap(hct(triad.primary).hue, hct(vividBlue).hue) < 10.0)
    }

    /** These are accent colours on a black watch face: every slot reads there as text. */
    @Test
    fun everySlotReadsOnTheBlackFace() {
        for (treatment in styles) {
            for (seed in listOf(red, deepRed, mutedBrown, vividBlue, paleSky)) {
                val triad = derive(treatment, seed)
                listOf(triad.primary, triad.secondary, triad.tertiary).forEach { slot ->
                    assertTrue(
                            "$treatment on ${Integer.toHexString(seed)}",
                            Legibility.ratio(slot, Legibility.BLACK) >= Legibility.TEXT - 0.05)
                }
            }
        }
    }

    /** The tone modifier still means something for the styles whose chroma is fixed. */
    @Test
    fun theToneModifierScalesAFixedChroma() {
        val plain = hct(derive(SurfaceColorTreatment.SUBTLE, red).primary).chroma
        val pastel = hct(derive(SurfaceColorTreatment.SUBTLE, red, ColorModifier.PASTEL).primary).chroma
        val vibrant = hct(derive(SurfaceColorTreatment.SUBTLE, red, ColorModifier.VIBRANT).primary).chroma
        assertTrue("$pastel vs $plain", pastel < plain - 3.0)
        assertTrue("$vibrant vs $plain", vibrant > plain + 3.0)
        assertNotEquals(
                derive(SurfaceColorTreatment.VIVID, red).secondary,
                derive(SurfaceColorTreatment.VIVID, red, ColorModifier.PASTEL).secondary)
    }
}
