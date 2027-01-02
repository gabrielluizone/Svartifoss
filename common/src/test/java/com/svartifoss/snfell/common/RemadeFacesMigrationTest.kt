package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.scene.SceneFaces
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemadeFacesMigrationTest {

    @Test
    fun `it is about layouts that are drawn in one place now`() {
        assertEquals(emptySet<String>(), RemadeFacesMigration.KEYS - SceneFaces.KEYS)
    }

    /** What every phone with an older app has stored, and nobody chose. */
    @Test
    fun `the seeded look goes`() {
        val seeded = mapOf<String, Any>(
                "wear_font@vinyl" to "google_sans",
                "wear_title_font_weight@vinyl" to "400",
                "wear_mini_buttons_mode@vinyl" to "always",
                "screen_buttons_bg_style@vinyl" to "outline",
                "wear_edge_progress_visible@vinyl" to true,
                "wear_clock_opacity@aurora" to "60",
                "wear_mini_buttons_mode@aurora" to "never",
                "screen_buttons_curve_style@spectrum" to "flat",
                "wear_edge_progress_visible@eclipse" to false,
                "wear_aod_show_art@halo" to false,
                "wear_volume_style@depth" to "glass")
        assertEquals(seeded.keys, RemadeFacesMigration.oldKeys(seeded).toSet())
    }

    @Test
    fun `what somebody chose stays`() {
        val chosen = mapOf<String, Any>(
                "wear_font@vinyl" to "jost",
                "wear_title_font_scale@halo" to "120",
                "wear_mini_buttons_mode@vinyl" to "never",
                "wear_show_track_artist@depth" to false,
                "album_art_style@aurora" to "blur",
                "wear_volume_style@vinyl" to "glass",
                // Another layout, a saved theme, a value for all of them, and what is no setting of a layout.
                "wear_font@classic" to "google_sans",
                "wear_font@custom_active" to "google_sans",
                "wear_font" to "google_sans",
                "something@vinyl" to "always")
        assertEquals(emptyList<String>(), RemadeFacesMigration.oldKeys(chosen))
    }

    @Test
    fun `a value is compared as it was stored`() {
        assertTrue(RemadeFacesMigration.isOldLook("vinyl", "wear_clock_opacity", 60))
        assertFalse(RemadeFacesMigration.isOldLook("vinyl", "wear_clock_opacity", 61))
        assertFalse(RemadeFacesMigration.isOldLook("vinyl", "wear_font", null))
    }
}
