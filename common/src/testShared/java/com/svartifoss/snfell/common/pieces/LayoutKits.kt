package com.svartifoss.snfell.common.pieces

/** What a few people with strong opinions would do to any layout. */
object LayoutKits {
    private fun line(name: String, font: String, color: String?, vararg more: Pair<String, Any>): Map<String, Any> =
            mapOf<String, Any>("wear_${name}_font" to font) +
                    (if (color == null) emptyMap() else mapOf(
                            "wear_${name}_color_mode" to "custom", "wear_${name}_custom_color" to color,
                            // As the app does when a colour is picked.
                            "wear_${name}_color_modifier" to "none")) +
                    more.associate { (key, value) -> "wear_${name}_$key" to value }

    val ALL: List<Pair<String, Map<String, Any>>> = listOf(
            "default" to emptyMap(),
            // A page of cream paper, in an old serif and two inks.
            "paper" to mapOf<String, Any>("wear_scene_ground" to false, "album_art_style" to "hidden",
                    "wear_background_layers" to "1|s.full_filter.150.custom.#F4E8D0|s.full_filter.150.custom.#F4E8D0",
                    "dim_album_art" to false, "album_art_filter" to "sepia",
                    "wear_edge_progress_visible" to false, "wear_internal_progress_visible" to true,
                    "wear_progress_color_mode" to "custom", "wear_progress_custom_color" to "#B3261E") +
                    line("title", "playfair", "#2A1B12", "font_italic" to true, "font_weight" to 900, "adaptive_contrast" to false) +
                    line("artist", "playfair", "#B3261E", "text_case" to "uppercase", "font_tracking" to 8, "adaptive_contrast" to false) +
                    line("clock", "playfair", "#2A1B12") + line("track_time", "playfair", null),
            // Nothing but a pale background: the words have to see to themselves.
            "page" to mapOf<String, Any>("wear_scene_ground" to false, "album_art_style" to "hidden",
                    "wear_background_layers" to "1|s.full_filter.150.custom.#F4E8D0|s.full_filter.150.custom.#F4E8D0",
                    "dim_album_art" to false, "always_show_time" to true, "wear_track_time_mode" to "always"),
            // The cover in blue ink behind it, and a wide heavy title that glows.
            "neon" to mapOf<String, Any>("wear_scene_ground" to false, "album_art_style" to "blur",
                    "wear_background_layers" to "1|s.full_filter.120.custom.#0A0A3C",
                    "album_art_filter" to "cyanotype",
                    "wear_edge_progress_visible" to true, "wear_progress_style" to "dots",
                    "wear_progress_color_mode" to "custom", "wear_progress_custom_color" to "#39FFB6") +
                    line("title", "google_sans_flex", "#FFFFFF", "font_weight" to 900, "font_flex_width" to 140,
                            "shadow_style" to "neon", "shadow_color_mode" to "custom", "shadow_custom_color" to "#FF2BD6") +
                    line("artist", "space_mono", "#39FFB6", "text_case" to "lowercase") +
                    line("clock", "orbitron", "#FF2BD6") + line("track_time", "space_mono", null),
            // The cover as it is, in big squares, and letters in boxes.
            "poster" to mapOf<String, Any>("wear_scene_ground" to false, "album_art_style" to "cover",
                    "wear_background_layers" to "1", "dim_album_art" to false, "album_art_filter" to "pixel",
                    "wear_edge_progress_visible" to true, "wear_progress_style" to "dashed",
                    "wear_progress_color_mode" to "custom", "wear_progress_custom_color" to "#FFE600") +
                    line("title", "archivo_black", "#FFE600", "text_bg_style" to "block",
                            "text_bg_color_mode" to "custom", "text_bg_custom_color" to "#101010") +
                    line("artist", "archivo_black", "#101010", "text_bg_style" to "block",
                            "text_bg_color_mode" to "custom", "text_bg_custom_color" to "#FFE600", "adaptive_contrast" to false) +
                    line("clock", "archivo_black", "#FFFFFF") + line("track_time", "archivo_black", null),
            // As large, heavy and spaced as the settings go, which must still stay on the screen.
            "largest" to mapOf<String, Any>("always_show_time" to true, "wear_track_time_mode" to "always",
                    "wear_mini_buttons_mode" to "always", "wear_edge_progress_visible" to true) +
                    line("title", "google_sans_flex", null, "font_weight" to 900, "font_flex_width" to 150,
                            "font_scale" to 160, "font_tracking" to 14, "text_mode" to "wrap5", "outline_style" to "bold") +
                    line("artist", "google_sans_flex", null, "font_weight" to 900, "font_flex_width" to 150,
                            "font_scale" to 160, "font_tracking" to 14, "text_mode" to "shrink") +
                    line("clock", "google_sans_flex", null, "font_weight" to 900, "font_flex_width" to 150,
                            "font_scale" to 160) +
                    line("track_time", "google_sans_flex", null, "font_weight" to 900, "font_flex_width" to 150,
                            "font_scale" to 160))
}
