package com.svartifoss.snfell.common.color

import com.svartifoss.snfell.common.ColorModifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.max

/**
 * Android's media-controls scheme (Material's Content scheme in a dark theme), as the Material You
 * treatment builds it from a seed.
 */
class AlbumColorSchemeTest {

    private fun hct(color: Int) = Hct.fromInt(color)

    private fun hueDistance(a: Double, b: Double): Double = ColorMath.differenceDegrees(a, b)

    @Test
    fun aGreySeedProducesAGreyScheme() {
        val scheme = AlbumColorScheme.forSeed(0xFF7F7F7F.toInt())
        listOf(scheme.primary, scheme.secondary, scheme.tertiary, scheme.accentPrimary,
                scheme.backgroundEnd).forEach {
            assertTrue("chroma ${hct(it).chroma} of ${Integer.toHexString(it)}", hct(it).chroma < 3.0)
        }
        // The neutral variant always carries Material's +4 chroma - a barely cool grey, as on the
        // phone - and still reads as grey: below the chroma ColorScheme treats as "no hue".
        assertTrue(hct(scheme.textSecondary).chroma < AlbumColorScheme.NEUTRAL_CHROMA)
    }

    @Test
    fun everyRoleSitsAtItsTone() {
        for (seed in listOf(0xFFB3261E, 0xFF1E6BB3, 0xFFE8D9C4, 0xFF2E7D32, 0xFFFFEB3B)) {
            val scheme = AlbumColorScheme.forSeed(seed.toInt())
            assertEquals(80.0, hct(scheme.primary).tone, 0.6)
            assertEquals(80.0, hct(scheme.secondary).tone, 0.6)
            assertEquals(80.0, hct(scheme.tertiary).tone, 0.6)
            assertEquals(90.0, hct(scheme.accentPrimary).tone, 0.6)
            assertEquals(95.0, hct(scheme.textPrimary).tone, 0.6)
            assertEquals(10.0, hct(scheme.textPrimaryInverse).tone, 0.6)
            assertEquals(80.0, hct(scheme.textSecondary).tone, 0.6)
            assertEquals(60.0, hct(scheme.textTertiary).tone, 0.6)
            assertEquals(30.0, hct(scheme.backgroundStart).tone, 0.6)
            assertEquals(30.0, hct(scheme.backgroundEnd).tone, 0.6)
            assertEquals(20.0, hct(scheme.surface).tone, 0.6)
        }
    }

    @Test
    fun thePalettesFollowTheContentScheme() {
        val seed = hct(0xFFB3261E.toInt())
        val scheme = AlbumColorScheme.forSeed(seed.toInt())
        assertEquals(seed.hue, scheme.primaryPalette.hue, 1e-9)
        assertEquals(seed.chroma, scheme.primaryPalette.chroma, 1e-9)
        assertEquals(seed.hue, scheme.secondaryPalette.hue, 1e-9)
        assertEquals(max(seed.chroma - 32.0, seed.chroma * 0.5), scheme.secondaryPalette.chroma, 1e-9)
        assertEquals(seed.chroma / 8.0, scheme.neutralPalette.chroma, 1e-9)
        assertEquals(seed.chroma / 8.0 + 4.0, scheme.neutralVariantPalette.chroma, 1e-9)
        // Tertiary is an analogous colour: related, but not the seed's own hue.
        val tertiaryHue = scheme.tertiaryPalette.hue
        assertTrue("tertiary hue $tertiaryHue", hueDistance(tertiaryHue, seed.hue) in 10.0..120.0)
    }

    @Test
    fun theAccentKeepsTheSeedsHue() {
        for (seed in listOf(0xFFB3261E, 0xFF1E6BB3, 0xFF8E24AA, 0xFF00897B)) {
            val source = hct(seed.toInt())
            val primary = hct(AlbumColorScheme.forSeed(seed.toInt()).primary)
            assertTrue("seed ${java.lang.Long.toHexString(seed)}: ${primary.hue} vs ${source.hue}",
                    hueDistance(primary.hue, source.hue) < 4.0)
        }
    }

    @Test
    fun hueShiftAndModifiersMoveAChromaticSeedOnly() {
        val red = 0xFFB3261E.toInt()
        val grey = 0xFF808080.toInt()
        val shifted = AlbumColorScheme.forSeed(red, 120f, ColorModifier.NONE)
        assertEquals(ColorMath.sanitizeDegreesDouble(hct(red).hue + 120), shifted.sourceHue, 1e-6)
        assertSame(AlbumColorScheme.forSeed(grey), AlbumColorScheme.forSeed(grey, 120f, ColorModifier.WARM))

        val vivid = AlbumColorScheme.forSeed(red, 0f, ColorModifier.VIBRANT)
        assertEquals(hct(red).chroma * AlbumColorScheme.VIBRANT_CHROMA_SCALE, vivid.sourceChroma, 1e-6)
        val pastel = AlbumColorScheme.forSeed(red, 0f, ColorModifier.PASTEL)
        assertEquals(hct(red).chroma * AlbumColorScheme.PASTEL_CHROMA_SCALE, pastel.sourceChroma, 1e-6)

        // Warm pulls a blue towards amber, cool pulls a red towards azure - in CAM16 hue.
        val blue = 0xFF1E6BB3.toInt()
        val warmed = AlbumColorScheme.forSeed(blue, 0f, ColorModifier.WARM).sourceHue
        assertTrue(warmed != hct(blue).hue)
        val cooled = AlbumColorScheme.forSeed(red, 0f, ColorModifier.COOL).sourceHue
        assertTrue(abs(cooled - hct(red).hue) > 1.0)
    }

    @Test
    fun schemesAreShared() {
        val seed = 0xFF1E6BB3.toInt()
        assertSame(AlbumColorScheme.forSeed(seed), AlbumColorScheme.forSeed(seed))
    }

    @Test
    fun hslLightnessMapsToTheToneOfAGrey() {
        assertEquals(0.0, AlbumColorScheme.toneForHslLightness(0f), 1e-6)
        assertEquals(100.0, AlbumColorScheme.toneForHslLightness(1f), 1e-6)
        // sRGB 50% grey is L* 53.4.
        assertEquals(53.39, AlbumColorScheme.toneForHslLightness(0.5f), 0.05)
        assertEquals(65.2, AlbumColorScheme.toneForHslLightness(0.62f), 0.2)
    }
}
