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

    /** The real ones need Android's colours: nothing under a middle grey, and a dark brown. */
    private val seen = KeptLookMigration.Seen(
            words = { color -> if (color and 0xFF < 0x9E) 0xFF9E9E9E.toInt() else color },
            shade = { 0xFF33260F.toInt() })

    private fun rewrites(vararg settings: Pair<String, Any>) = KeptLookMigration.rewrites(settings.toMap(), null, seen)

    private fun ofTheme(vararg settings: Pair<String, Any>) =
            KeptLookMigration.rewritesOfTheme(settings.toMap(), "bento", seen)

    @Test
    fun `a dark colour that was shown lighter is stored as it was shown`() {
        val shown = "#9E9E9E"
        assertEquals(mapOf("wear_title_custom_color@poster" to shown), rewrites(
                "wear_title_color_mode@poster" to "custom",
                "wear_title_custom_color@poster" to "#101010",
                "wear_title_adaptive_contrast@poster" to false))
        // One of the three from what all the layouts share.
        assertEquals(mapOf("wear_artist_custom_color@bento" to shown), rewrites(
                "wear_artist_color_mode@bento" to "custom",
                "wear_artist_custom_color" to "#101010",
                "wear_artist_adaptive_contrast@bento" to false))
        assertEquals(mapOf("wear_artist_custom_color" to shown), ofTheme(
                "wear_artist_color_mode" to "custom", "wear_artist_custom_color" to "#101010",
                "wear_artist_adaptive_contrast" to false))
    }

    @Test
    fun `a colour that was shown as it is stays, and so does one that is adapted`() {
        assertEquals(none, rewrites("wear_title_color_mode" to "custom", "wear_title_adaptive_contrast" to false,
                "wear_title_custom_color" to "#FFE9A8"))
        assertEquals(none, rewrites("wear_title_color_mode" to "custom", "wear_title_custom_color" to "#101010"))
        assertEquals(none, rewrites("wear_title_color_mode" to "expressive", "wear_title_custom_color" to "#101010",
                "wear_title_adaptive_contrast" to false))
    }

    @Test
    fun `a pale shading that was drawn dark is stored as the dark one`() {
        val pale = "1|w.sunset|s.full_filter.120.custom.#F4E8D0|f.flood.100.custom.#F4E8D0"
        val dark = "1|w.sunset|s.full_filter.120.custom.#33260F|f.flood.100.custom.#F4E8D0"
        assertEquals(mapOf("wear_shading_custom_color@poster" to "#33260F", "wear_background_layers@poster" to dark),
                rewrites("wear_shading_color_mode@poster" to "custom",
                        "wear_shading_custom_color@poster" to "#F4E8D0",
                        "wear_shading_custom_color@bento" to "#F4E8D0",
                        "wear_background_layers@poster" to pale, "wear_background_layers@bento" to ""))
        assertEquals(mapOf("wear_background_layers" to dark), ofTheme("wear_background_layers" to pale))
        // And once it is, there is nothing more to do.
        assertEquals(none, ofTheme("wear_background_layers" to dark))
    }
}
