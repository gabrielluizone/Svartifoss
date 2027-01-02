package com.svartifoss.snfell.common

import org.junit.Assert.assertEquals
import org.junit.Test

class KeptLookMigrationTest {

    private val progress = MiscPreferences.WEAR_INTERNAL_PROGRESS_VISIBLE.key
    private val none = emptyMap<String, Any>()

    @Test
    fun `a switch left over from another layout does not take the ring away`() {
        assertEquals(
                mapOf("$progress@expressive" to true),
                KeptLookMigration.rewrites(mapOf("$progress@expressive" to false, "$progress@poster" to false), null))
        // The one that all layouts shared.
        assertEquals(
                mapOf("$progress@expressive" to true, "$progress@chat" to true),
                KeptLookMigration.rewrites(mapOf(progress to false, "$progress@material" to true), "poster"))
        assertEquals(
                mapOf("$progress@custom_active" to true),
                KeptLookMigration.rewrites(mapOf("$progress@custom_active" to false), "material"))
        assertEquals(mapOf(progress to true),
                KeptLookMigration.rewritesOfTheme(mapOf(progress to false), "chat"))
    }

    @Test
    fun `nothing is written where the progress is on, or on a layout that always obeyed`() {
        assertEquals(none, KeptLookMigration.rewrites(none, "chat"))
        assertEquals(none, KeptLookMigration.rewrites(
                mapOf("$progress@custom_active" to false, "$progress@studio" to false), "studio"))
        assertEquals(none, KeptLookMigration.rewritesOfTheme(mapOf(progress to false), "studio"))
    }

    @Test
    fun `a dark colour that was shown lighter is stored as it was shown`() {
        val seen = "#9E9E9E"
        assertEquals(
                mapOf("wear_title_custom_color@poster" to seen),
                KeptLookMigration.rewrites(mapOf(
                        "wear_title_color_mode@poster" to "custom",
                        "wear_title_custom_color@poster" to "#101010",
                        "wear_title_adaptive_contrast@poster" to false), null))
        // One of the three from what all the layouts share.
        assertEquals(
                mapOf("wear_artist_custom_color@bento" to seen),
                KeptLookMigration.rewrites(mapOf(
                        "wear_artist_color_mode@bento" to "custom",
                        "wear_artist_custom_color" to "#101010",
                        "wear_artist_adaptive_contrast@bento" to false), null))
        assertEquals(mapOf("wear_artist_custom_color" to seen), KeptLookMigration.rewritesOfTheme(mapOf(
                "wear_artist_color_mode" to "custom", "wear_artist_custom_color" to "#101010",
                "wear_artist_adaptive_contrast" to false), "bento"))
    }

    @Test
    fun `a colour that was shown as it is stays, and so does one that is adapted`() {
        val picked = mapOf("wear_title_color_mode" to "custom", "wear_title_adaptive_contrast" to false)
        assertEquals(none, KeptLookMigration.rewrites(picked + ("wear_title_custom_color" to "#FFE9A8"), null))
        assertEquals(none, KeptLookMigration.rewrites(mapOf(
                "wear_title_color_mode" to "custom", "wear_title_custom_color" to "#101010"), null))
        assertEquals(none, KeptLookMigration.rewrites(mapOf(
                "wear_title_color_mode" to "expressive", "wear_title_custom_color" to "#101010",
                "wear_title_adaptive_contrast" to false), null))
    }
}
