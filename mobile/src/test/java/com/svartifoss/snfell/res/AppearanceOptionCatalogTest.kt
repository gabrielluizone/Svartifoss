package com.svartifoss.snfell.res

import com.svartifoss.snfell.common.CoverShape
import com.svartifoss.snfell.common.MiniButtonForms
import com.svartifoss.snfell.common.glass.GlassLook
import com.svartifoss.snfell.common.glass.GlassTone
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.json.JSONObject

class AppearanceOptionCatalogTest {
    private data class Catalog(
            val key: String,
            val entries: String,
            val values: String,
            val valueSet: String,
            val expectedValues: List<String>)

    private val catalogs = listOf(
            Catalog("album_art_style", "album_art_style_extra_entries", "album_art_style_extra_values", "albumArtStyle",
                    listOf("ocean", "sunset", "spotlight", "glass_veil", "velvet", "noir", "ice", "rose",
                            "prismatic", "crescent", "tidal", "paper", "lantern", "mirage", "grid",
                            "nocturne", "cloud", "liquid", "monolith", "split_tone",
                    "gradient", "duotone", "bands", "vignette", "graphite", "cinema",
                            "acrylic", "mesh", "nebula", "bioluminescence",
                            "iridescent", "orbit", "ink_wash", "blossom", "fjord",
                            "dot_matrix", "scanlines", "radar", "contour", "faceted",
                            "album", "secondary", "tertiary", "glass",
                            "midnight", "smoke", "tideline")),
            Catalog("album_art_filter", "album_art_filter_extra_entries", "album_art_filter_extra_values", "albumArtFilter",
                    listOf("moss", "lavender", "cherry", "deep_sea", "dust", "bleach", "moonlight",
                            "dream", "infrared", "forest", "silver", "candy", "pixel",
                            "noir", "selenium", "instant", "slide_film", "retro_color", "cocoa",
                            "toy_camera", "negative", "peach", "mint", "glacier", "neon", "autumn",
                            "blossom", "lagoon", "desert", "emerald", "ruby", "gilded", "amber",
                            "terminal", "haze", "midnight", "velvet", "hue_swap", "chrome",
                            "indigo", "pop_duotone")),
            Catalog("wear_player_shading_style", "player_shading_style_extra_entries",
                    "player_shading_style_extra_values", "playerShadingStyle",
                    listOf("top_fade", "center_spotlight", "diagonal", "left_curtain", "right_curtain", "center_band", "crossfade",
                            "top_left_corner", "top_right_corner", "bottom_left_corner", "soft_vignette",
                            "deep_floor", "low_horizon", "letterbox", "pillarbox", "top_spotlight",
                            "bottom_spotlight", "diagonal_band", "ring", "light_filter", "heavy_filter")),
            Catalog("screen_buttons_shape", "screen_buttons_shape_extra_entries",
                    "screen_buttons_shape_extra_values", "buttonShape",
                    listOf("leaf_reverse", "drop_reverse", "pebble", "arch", "shield", "arch_reverse", "shield_reverse",
                            "cushion", "pebble_reverse", "bullet", "bullet_right", "tab", "banner", "teardrop")),
            Catalog("wear_accent_floor", "wear_accent_floor_extra_entries",
                    "wear_accent_floor_extra_values", "accentFloor",
                    listOf("whisper", "radiant", "flood", "glimmer", "deep",
                            "hint", "gentle", "rich", "blaze", "horizon", "tide", "ember")),
            Catalog("wear_up_next_pill_style", "wear_up_next_pill_extra_entries",
                    "wear_up_next_pill_extra_values", "upNextPillStyle",
                    listOf("outline_album", "gradient_album", "secondary", "glass_album", "tertiary", "neon_outline"))) +
            listOf("wear_carousel_card_shape", "wear_note_cover_shape", "wear_chat_cover_shape",
                    "wear_metadata_cover_shape", "wear_queue_cover_shape").map { key ->
                Catalog(key, "wear_cover_shape_extra_entries", "wear_cover_shape_extra_values",
                        "coverShape", listOf("leaf", "drop", "arch", "pebble", "shield", "cookie", "moon",
                                "soft", "rounder", "cushion", "leaf_mirrored", "drop_top_right",
                                "drop_bottom_right", "drop_bottom_left", "bullet", "bullet_right",
                                "tab", "banner", "pebble_mirrored"))
            }

    @Test
    fun `additive appearance catalogs are aligned translated and wired`() {
        val base = resource("values/appearance_options.xml")
        val ptBr = resource("values-pt-rBR/appearance_options.xml")
        val source = repoFile(
                "mobile/src/main/java/com/svartifoss/snfell/view/watchface/AppearanceOptionCatalog.kt")
                .readText()
        val constraints = JSONObject(repoFile(
                "common/src/main/assets/community-theme-constraints.json").readText())
                .getJSONObject("valueSets")

        catalogs.forEach { catalog ->
            val entries = arrayItems(base, catalog.entries)
            val values = arrayItems(base, catalog.values)
            assertEquals(catalog.entries, values.size, entries.size)
            assertEquals(catalog.values, catalog.expectedValues, values)
            val accepted = constraints.getJSONArray(catalog.valueSet)
            val acceptedValues = (0 until accepted.length()).map(accepted::getString)
            assertTrue("${catalog.key} additions must be valid in Community themes",
                    acceptedValues.containsAll(values))
            assertEquals("pt-BR ${catalog.entries}", entries.size,
                    arrayItems(ptBr, catalog.entries).size)
            assertTrue(source.contains("\"${catalog.key}\""))
            assertTrue(source.contains("R.array.${catalog.entries}"))
            assertTrue(source.contains("R.array.${catalog.values}"))
        }
    }

    /**
     * The cover pickers offer the whole [CoverShape] vocabulary and nothing else: the base array
     * plus the additive one. A shape added to the enum without a picker entry is unreachable, and
     * one added to a picker without the enum resolves to the face's default on the watch.
     */
    @Test
    fun `cover pickers offer exactly the shared shape vocabulary`() {
        val base = resource("values/arrays.xml")
        val extra = resource("values/appearance_options.xml")
        val offered = arrayItems(base, "wear_cover_shape_values") +
                arrayItems(extra, "wear_cover_shape_extra_values")
        assertEquals(CoverShape.entries.map { it.preferenceValue }.sorted(), offered.sorted())
        assertEquals("a shape is offered twice", offered.size, offered.toSet().size)
    }

    /**
     * The playback buttons offer every glass there is. A mini button is one piece, so it has to be
     * light or dark, and the picker leaves out the looks that are both and those that are one sheet
     * for three buttons.
     */
    @Test
    fun `both pickers of a glass offer the looks they can draw`() {
        val glass = GlassLook.entries.map { it.value }
        val controls = resource("values/player_controls.xml")
        val playback = arrayItems(controls, "wear_transport_style_values")
        assertEquals(glass, playback.filter { it in glass })
        assertEquals(playback.size, arrayItems(controls, "wear_transport_style_entries").size)

        val mini = arrayItems(controls, "screen_buttons_bg_glass_values")
        assertEquals(GlassLook.entries.filter { it.tone != GlassTone.BOTH && !it.sheet }.map { it.value }, mini)
        assertEquals(mini.size, arrayItems(controls, "screen_buttons_bg_glass_entries").size)
        // The same word for the same glass in both.
        fun names(array: String, values: List<String>) = values.zip(arrayItems(controls, array)).toMap()
        val named = names("wear_transport_style_entries", playback)
        names("screen_buttons_bg_glass_entries", mini).forEach { (value, name) ->
            assertEquals(value, named[value], name)
        }
        assertTrue(repoFile("mobile/src/main/java/com/svartifoss/snfell/view/watchface/AppearanceOptionCatalog.kt")
                .readText().contains("R.array.screen_buttons_bg_glass_values"))
        val accepted = JSONObject(repoFile("common/src/main/assets/community-theme-constraints.json").readText())
                .getJSONObject("valueSets").getJSONArray("buttonBackground")
        assertTrue((0 until accepted.length()).map(accepted::getString).containsAll(mini))
    }

    /** Every form the watch can draw has a name in the list, and the public themes know it. */
    @Test
    fun `mini button forms are offered and may be published`() {
        val controls = resource("values/player_controls.xml")
        val values = arrayItems(controls, "screen_buttons_form_values")
        assertEquals(MiniButtonForms.values, values)
        assertEquals(values.size, arrayItems(controls, "screen_buttons_form_entries").size)
        assertTrue(repoFile("mobile/src/main/java/com/svartifoss/snfell/view/watchface/AppearanceOptionCatalog.kt")
                .readText().contains("R.array.screen_buttons_form_values"))
        val accepted = JSONObject(repoFile("common/src/main/assets/community-theme-constraints.json").readText())
                .getJSONObject("valueSets").getJSONArray("buttonShape")
        assertTrue((0 until accepted.length()).map(accepted::getString).containsAll(values))
    }

    private fun resource(relative: String): File =
            File("src/main/res/$relative").takeIf(File::exists)
                    ?: File("mobile/src/main/res/$relative")

    private fun repoFile(relative: String): File =
            File("../$relative").takeIf(File::exists) ?: File(relative)

    private fun arrayItems(file: File, name: String): List<String> {
        val body = Regex(
                """<string-array[^>]*name="${Regex.escape(name)}"[^>]*>(.*?)</string-array>""",
                RegexOption.DOT_MATCHES_ALL)
                .find(file.readText())?.groupValues?.get(1)
                ?: error("$name missing from ${file.path}")
        return Regex("<item>(.*?)</item>", RegexOption.DOT_MATCHES_ALL)
                .findAll(body).map { it.groupValues[1].trim() }.toList()
    }
}
