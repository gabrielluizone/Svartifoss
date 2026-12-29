package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.color.AlbumColorScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The tones are data now, read by both palettes ([ColorModifier.apply] in HSL and
 * `AlbumColorScheme` in HCT). These pin that the first five kept the numbers they always had, so
 * every saved theme that uses them looks as it did, and that a new tone is a complete entry.
 */
class ColorModifierCatalogTest {

    @Test
    fun `the original tones keep their numbers`() {
        assertEquals(AlbumColorScheme.VIBRANT_CHROMA_SCALE.toFloat(), ColorModifier.VIBRANT.chromaScale)
        assertEquals(.95f, ColorModifier.VIBRANT.saturationCap)
        assertEquals(.38f, ColorModifier.VIBRANT.lightnessMin)
        assertEquals(.62f, ColorModifier.VIBRANT.lightnessMax)
        assertEquals(AlbumColorScheme.PASTEL_CHROMA_SCALE.toFloat(), ColorModifier.PASTEL.chromaScale)
        assertEquals(.42f, ColorModifier.PASTEL.saturationCap)
        assertEquals(.72f, ColorModifier.PASTEL.lightnessMin)
        assertEquals(ColorModifier.WARM_ANCHOR, ColorModifier.WARM.hueAnchor)
        assertEquals(ColorModifier.COOL_ANCHOR, ColorModifier.COOL.hueAnchor)
        listOf(ColorModifier.WARM, ColorModifier.COOL).forEach {
            assertEquals(1f, it.chromaScale)
            assertEquals(ColorModifier.BIAS_STRENGTH, it.hueStrength)
        }
        assertEquals(1f, ColorModifier.NONE.chromaScale)
        assertNull(ColorModifier.NONE.hueAnchor)
        listOf(ColorModifier.NONE, ColorModifier.VIBRANT, ColorModifier.PASTEL,
                ColorModifier.WARM, ColorModifier.COOL).forEach {
            assertTrue("${it.name} never moved a scheme's tone", !it.movesSchemeTone)
        }
    }

    @Test
    fun `every tone is a complete entry with its own stored value`() {
        val values = ColorModifier.entries.map { it.preferenceValue }
        assertEquals(values.size, values.toSet().size)
        assertTrue(ColorModifier.FOLLOW !in values)
        ColorModifier.entries.forEach { tone ->
            assertEquals(tone, ColorModifier.fromPreference(tone.preferenceValue))
            assertTrue(tone.name, tone.lightnessMin <= tone.lightnessMax)
            assertTrue(tone.name, tone.hueStrength in 0f..1f)
            // A hue pull needs both of its halves, or one palette would pull and the other not.
            assertEquals(tone.name, tone.hueAnchor == null, tone.hctAnchorColor == null)
        }
        assertEquals(18, ColorModifier.entries.size)
    }

    @Test
    fun `a stronger pull travels further toward the anchor`() {
        val gentle = ColorModifier.biasHue(200f, 12f, .2f)
        val strong = ColorModifier.biasHue(200f, 12f, .5f)
        // 200 to 12 is shorter forward through 360, so both move up and wrap.
        assertEquals(234.4f, gentle, .01f)
        assertEquals(286f, strong, .01f)
        assertEquals(ColorModifier.biasHue(100f, 35f), ColorModifier.biasHue(100f, 35f,
                ColorModifier.BIAS_STRENGTH))
    }

    @Test
    fun `an element follows the watch tone until it picks a new one`() {
        assertEquals(ColorModifier.NEON, ColorModifier.resolveElement("follow", ColorModifier.NEON))
        assertEquals(ColorModifier.OCEANIC, ColorModifier.resolveElement("oceanic", ColorModifier.NONE))
        assertEquals(ColorModifier.DEEP, ColorModifier.resolveElement("from_a_newer_build", ColorModifier.DEEP))
    }
}
