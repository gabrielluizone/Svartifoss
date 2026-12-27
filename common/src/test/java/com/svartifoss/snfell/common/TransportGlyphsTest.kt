package com.svartifoss.snfell.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class TransportGlyphsTest {

    @Test
    fun `the picker offers the face's own first and then each style in order`() {
        assertEquals(listOf("follow", "a", "b", "c", "d", "e"), TransportGlyphs.CHOICES)
        assertEquals("follow", MiscPreferences.WEAR_PLAY_ICON.defaultValue)
        assertEquals("follow", MiscPreferences.WEAR_PAUSE_ICON.defaultValue)
    }

    @Test
    fun `every style resolves to itself for both marks`() {
        TransportGlyph.entries.forEach { glyph ->
            TransportMark.entries.forEach { mark ->
                assertEquals(glyph, TransportGlyphs.resolve(mark, glyph.preferenceValue, "material"))
            }
        }
    }

    /** Always one style for both marks, since each of them turns into the other. */
    @Test
    fun `follow is an outlined pair but on the layouts designed with a filled one`() {
        ThemeAppearance.ALLOWED_BASE_FACES.forEach { face ->
            val expected = when (face) {
                "now_playing" -> TransportGlyph.A
                "kitkat", "bento" -> TransportGlyph.D
                else -> TransportGlyph.C
            }
            TransportMark.entries.forEach { mark ->
                assertEquals("$mark on $face", expected, TransportGlyphs.resolve(mark, "follow", face))
            }
        }
    }

    /** Those two also name their pair in the settings, and "follow" has to be the same one. */
    @Test
    fun `follow agrees with the pair a layout ships with`() {
        ThemeAppearance.ALLOWED_BASE_FACES.forEach { face ->
            mapOf(
                    TransportMark.PLAY to MiscPreferences.WEAR_PLAY_ICON,
                    TransportMark.PAUSE to MiscPreferences.WEAR_PAUSE_ICON).forEach { (mark, icon) ->
                val shipped = FaceScopedPreferences.perFaceDefault(face, icon.key) ?: return@forEach
                assertEquals("${icon.key} on $face", TransportGlyphs.designed(face),
                        TransportGlyphs.resolve(mark, shipped, face))
            }
        }
    }

    @Test
    fun `missing and unknown values are follow, never a glyph nobody chose`() {
        listOf(null, "", "follow", "neon", "A", "f").forEach { value ->
            TransportMark.entries.forEach { mark ->
                assertEquals(
                        "$value on $mark",
                        TransportGlyphs.designed("expressive"),
                        TransportGlyphs.resolve(mark, value, "expressive"))
            }
        }
    }

    @Test
    fun `each style has its own drawing for each mark`() {
        TransportMark.entries.forEach { mark ->
            val ids = TransportGlyph.entries.map { TransportGlyphs.drawable(mark, it) }
            assertEquals("two styles share a drawable for $mark", ids.size, ids.toSet().size)
        }
        assertNotEquals(
                TransportGlyphs.drawable(TransportMark.PLAY, TransportGlyph.A),
                TransportGlyphs.drawable(TransportMark.PAUSE, TransportGlyph.A))
    }
}
