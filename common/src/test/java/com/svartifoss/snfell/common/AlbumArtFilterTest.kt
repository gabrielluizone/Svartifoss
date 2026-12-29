package com.svartifoss.snfell.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AlbumArtFilterTest {

    @Test
    fun `every photo filter supplies a finite Android color matrix`() {
        AlbumArtFilter.entries.filterNot { it == AlbumArtFilter.NONE || it == AlbumArtFilter.PIXEL }.forEach { filter ->
            val values = requireNotNull(filter.matrixValues)
            assertEquals(filter.name, 20, values.size)
            assertTrue(filter.name, values.all(Float::isFinite))
        }
    }

    @Test
    fun `legacy filter aliases remain plain while the new filter vocabulary is independent`() {
        val styles = PlayerBackgroundStyle.entries.filter {
            it.preferenceValue.startsWith("filter_")
        }
        assertEquals(16, styles.size)
        assertTrue(styles.all(PlayerBackgroundStyle::isPlainArtworkTreatment))
        assertEquals(styles.size, styles.map { it.artworkFilter.matrixValues?.contentHashCode() }.toSet().size)
        assertNotEquals(AlbumArtFilter.NONE, PlayerBackgroundStyle.FILTER_WARM.artworkFilter)
        assertEquals(AlbumArtFilter.MOSS, AlbumArtFilter.fromPreference("moss"))
        assertEquals(AlbumArtFilter.CANDY, AlbumArtFilter.fromPreference("candy"))
        assertEquals(AlbumArtFilter.WARM,
                resolveAlbumArtFilter("warm", PlayerBackgroundStyle.BLACK_AND_WHITE))
        assertEquals(AlbumArtFilter.MONOCHROME,
                resolveAlbumArtFilter("none", PlayerBackgroundStyle.BLACK_AND_WHITE))
    }

    @Test
    fun `a duotone filter maps black and white onto its two inks`() {
        val values = requireNotNull(AlbumArtFilter.GILDED.matrixValues)
        // Black lands on the shadow ink: each row's constant is that channel of 0x2B1A05.
        assertEquals(0x2B.toFloat(), values[4], 0.001f)
        assertEquals(0x1A.toFloat(), values[9], 0.001f)
        assertEquals(0x05.toFloat(), values[14], 0.001f)
        // White lands on the highlight ink 0xFFDB80: the luminance weights sum to one.
        fun white(row: Int) = (0 until 3).sumOf { values[row * 5 + it].toDouble() } * 255 + values[row * 5 + 4]
        assertEquals(0xFF.toDouble(), white(0), 0.5)
        assertEquals(0xDB.toDouble(), white(1), 0.5)
        assertEquals(0x80.toDouble(), white(2), 0.5)
    }

    @Test
    fun `every filter has its own stored value and its own look`() {
        assertEquals(AlbumArtFilter.entries.size,
                AlbumArtFilter.entries.map { it.preferenceValue }.toSet().size)
        val matrices = AlbumArtFilter.entries.mapNotNull { it.matrixValues?.toList() }
        assertEquals(matrices.size, matrices.toSet().size)
        assertEquals(AlbumArtFilter.POP_DUOTONE, AlbumArtFilter.fromPreference("pop_duotone"))
        assertEquals(AlbumArtFilter.NONE, AlbumArtFilter.fromPreference("from_a_newer_build"))
    }
}
