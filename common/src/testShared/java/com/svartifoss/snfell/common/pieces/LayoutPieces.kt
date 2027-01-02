package com.svartifoss.snfell.common.pieces

import com.svartifoss.snfell.common.scene.SceneFaces

/**
 * One thing a person can change about a layout, and how to see whether it does anything there: the
 * layout is drawn with [given] and each of [values] in turn, and the pictures have to differ.
 *
 * Every layout is asked every one of these, on the watch and in the phone's preview. That is what
 * keeps a layout an assembly of pieces: one that answers to less says so, with a reason, where the
 * tests read it.
 */
class LayoutPiece(
        val id: String,
        /** The setting for a layout. A few have one of their own for the same thing. */
        val key: (face: String) -> String,
        val values: List<Any>,
        /** What has to be so for it to have something to act on. */
        val given: Map<String, Any> = emptyMap(),
        /** Whether it needs a title and an artist that do not fit on one line. */
        val long: Boolean = false,
        /** Whether it is about the always-on screen. */
        val dimmed: Boolean = false
) {
    override fun toString() = id
}

object LayoutPieces {
    const val LONG_TITLE = "The Day We Drove to the End of the Coast and Back Again"
    const val LONG_ARTIST = "Somebody Else and the Long Weekend Orchestra of the Northern Coast"

    private const val FLEX = "google_sans_flex"
    private const val RED = "#FF2020"
    private const val GREEN = "#20FF40"
    private const val WHITE = "#FFFFFF"

    /** Nothing of the layout's own behind it, and nothing over the chosen background. */
    private val BARE: Map<String, Any> = mapOf(
            "wear_scene_ground" to false, "album_art_style" to "cover", "wear_background_layers" to "1",
            "dim_album_art" to false)

    private fun piece(
            id: String, key: String, vararg values: Any, given: Map<String, Any> = emptyMap(),
            long: Boolean = false, dimmed: Boolean = false
    ) = LayoutPiece(id, { key }, values.toList(), given, long, dimmed)

    /** What a line of text can have: [name] is the part of its settings' names. */
    private fun text(name: String, shown: Map<String, Any>, font: String): List<LayoutPiece> {
        val own = "wear_${name}_font"
        val flex = shown + (own to FLEX)
        return listOf(
                piece("$name.font", own, "bebas_neue", "playfair", given = shown),
                piece("$name.weight", "${own}_weight", 200, 900, given = flex),
                piece("$name.weight.$font", "${own}_weight", 300, 900, given = shown + (own to font)),
                piece("$name.italic", "${own}_italic", false, true, given = shown),
                piece("$name.size", "${own}_scale", 60, 140, given = shown),
                piece("$name.tracking", "${own}_tracking", 0, 14, given = shown),
                piece("$name.width", "${own}_flex_width", 50, 150, given = flex),
                piece("$name.roundness", "${own}_flex_roundness", 0, 100, given = flex + ("${own}_weight" to 900)))
    }

    /** What only the title and the artist have. */
    private fun words(name: String): List<LayoutPiece> {
        val shown = mapOf<String, Any>("wear_show_track_$name" to true)
        return listOf(
                piece("$name.show", "wear_show_track_$name", true, false),
                piece("$name.opacity", "wear_${name}_font_opacity", 100, 40, given = shown),
                // In a family that has small letters: four of the families a layout comes in have none.
                piece("$name.case", "wear_${name}_text_case", "uppercase", "lowercase",
                        given = shown + ("wear_${name}_font" to "playfair")),
                piece("$name.lines", "wear_${name}_text_mode", "marquee", if (name == "title") "wrap3" else "shrink",
                        given = shown, long = true),
                piece("$name.color", "wear_${name}_custom_color", RED, GREEN,
                        given = shown + ("wear_${name}_color_mode" to "custom")),
                // As dark as it was picked, where it is not adapted to what is behind it.
                piece("$name.dark", "wear_${name}_custom_color", "#000000", "#707070",
                        given = shown + mapOf("wear_${name}_color_mode" to "custom",
                                "wear_${name}_adaptive_contrast" to false)),
                piece("$name.tone", "wear_${name}_color_modifier", "none", "greyscale",
                        given = shown + ("wear_${name}_color_mode" to "expressive")),
                piece("$name.shadow", "wear_${name}_shadow_style", "none", "neon",
                        given = shown + mapOf("wear_${name}_shadow_color_mode" to "custom",
                                "wear_${name}_shadow_custom_color" to RED)),
                piece("$name.outline", "wear_${name}_outline_style", "none", "bold",
                        given = shown + mapOf("wear_${name}_outline_color_mode" to "custom",
                                "wear_${name}_outline_custom_color" to RED)),
                piece("$name.backdrop", "wear_${name}_text_bg_style", "none", "block",
                        given = shown + mapOf("wear_${name}_text_bg_color_mode" to "custom",
                                "wear_${name}_text_bg_custom_color" to RED)))
    }

    private val CLOCK = mapOf<String, Any>("always_show_time" to true)
    private val TIME = mapOf<String, Any>("wear_track_time_mode" to "always")
    private val RING = mapOf<String, Any>("wear_edge_progress_visible" to true)
    private val NO_RING = mapOf<String, Any>("wear_edge_progress_visible" to false)
    private val ROW = mapOf<String, Any>("wear_mini_buttons_mode" to "always")

    private val coverShape: (String) -> String = { face ->
        when (face) {
            "carousel" -> "wear_carousel_card_shape"
            "note", "chat", "metadata" -> "wear_${face}_cover_shape"
            else -> "wear_cover_shape"
        }
    }

    /** The ones to ask about when only a few matter, as the beginnings of their names. */
    private val ONLY: List<String> = listOf()

    val ASKED: List<LayoutPiece> by lazy {
        ALL.filter { piece -> ONLY.isEmpty() || ONLY.any { piece.id.startsWith(it) } }
    }

    val ALL: List<LayoutPiece> = listOf(
            // The background, without the ground a layout may have of its own.
            piece("ground.own", "wear_scene_ground", true, false, given = BARE - "wear_scene_ground"),
            piece("ground.details", "wear_scene_details", true, false),
            piece("ground.fill", "album_art_style", "hidden", "album", given = BARE + ("wear_background_layers" to "")),
            piece("ground.cover", "album_art_style", "hidden", "cover", given = BARE),
            piece("ground.blur", "album_art_style", "cover", "blur", given = BARE),
            piece("ground.radius", "album_art_blur_radius", 8, 110, given = BARE + ("album_art_style" to "blur")),
            piece("ground.wash", "wear_background_layers", "1", "1|w.sunset.150", given = BARE),
            piece("ground.shade", "wear_background_layers", "1", "1|s.full_filter.150.custom.$RED", given = BARE),
            piece("ground.floor", "wear_background_layers", "1", "1|f.flood.150.custom.$GREEN", given = BARE),
            // The same with the layout as it comes, whose own ground may cover it.
            piece("ground.over", "wear_background_layers", "1", "1|s.full_filter.150.custom.$RED"),
            // The cover.
            piece("cover.filter", "album_art_filter", "none", "cyanotype"),
            piece("cover.filter.bare", "album_art_filter", "none", "pixel", given = BARE),
            LayoutPiece("cover.shape", coverShape, listOf("square", "cookie"))) +
            words("title") + text("title", mapOf("wear_show_track_title" to true), "playfair") +
            words("artist") + text("artist", mapOf("wear_show_track_artist" to true), "playfair") +
            listOf(
                    piece("clock.show", "always_show_time", true, false),
                    piece("clock.color", "wear_clock_custom_color", RED, GREEN,
                            given = CLOCK + ("wear_clock_color_mode" to "custom")),
                    piece("clock.opacity", "wear_clock_opacity", 100, 20, given = CLOCK)) +
            text("clock", CLOCK, "playfair") +
            listOf(
                    piece("track_time.show", "wear_track_time_mode", "always", "never"),
                    piece("track_time.count", "wear_track_time_count", "elapsed", "remaining",
                            given = TIME + ("wear_mini_buttons_mode" to "never")),
                    piece("track_time.opacity", "wear_track_time_font_opacity", 100, 40, given = TIME)) +
            text("track_time", TIME, "playfair") +
            listOf(
                    piece("mark.show", "wear_show_source_icon", true, false),
                    piece("mark.size", "wear_source_icon_scale", 60, 160, given = mapOf("wear_show_source_icon" to true)),
                    piece("mark.opacity", "wear_source_icon_opacity", 100, 30, given = mapOf("wear_show_source_icon" to true)),
                    // Where the text is.
                    piece("place.align", "wear_text_block_align", "start", "end"),
                    piece("place.height", "wear_text_block_position", "top", "bottom"),
                    // How far the song is.
                    piece("progress.ring", "wear_edge_progress_visible", true, false),
                    piece("progress.ring.style", "wear_progress_style", "solid", "dots", given = RING),
                    piece("progress.ring.color", "wear_progress_custom_color", RED, GREEN,
                            given = RING + ("wear_progress_color_mode" to "custom")),
                    piece("progress.own", "wear_internal_progress_visible", true, false, given = NO_RING),
                    piece("progress.own.color", "wear_progress_custom_color", RED, GREEN,
                            given = NO_RING + mapOf("wear_progress_color_mode" to "custom",
                                    "wear_internal_progress_visible" to true)),
                    // The controls.
                    piece("controls.show", "wear_classic_icons_visible", true, false),
                    piece("controls.style", "wear_transport_style", "light", "outline"),
                    piece("controls.look", "wear_screen_theme", "default", "amoled"),
                    piece("controls.icons", "wear_pause_icon", "a", "d"),
                    piece("buttons.show", "wear_mini_buttons_mode", "always", "never"),
                    piece("buttons.surface", "screen_buttons_bg_style", "transparent", "solid_album", given = ROW),
                    piece("buttons.place", "screen_buttons_curve_style", "arc", "side_right", given = ROW),
                    piece("buttons.opacity", "screen_buttons_opacity", 100, 30, given = ROW),
                    piece("next.show", "wear_show_up_next_pill", false, true, given = mapOf("wear_mini_buttons_mode" to "never")),
                    // The colours of all of it.
                    piece("palette.treatment", "wear_color_treatment", "expressive", "monochrome"),
                    piece("palette.tone", "wear_color_modifier", "none", "greyscale"),
                    piece("palette.hue", "wear_color_hue_shift", 0, 160),
                    piece("palette.fixed", "wear_normal_color", RED, GREEN, given = mapOf("wear_color_treatment" to "normal")),
                    // The always-on screen.
                    piece("dim.clock", "wear_aod_show_clock", true, false, dimmed = true),
                    piece("dim.words", "wear_aod_show_track_info", true, false, dimmed = true),
                    piece("dim.progress", "wear_aod_show_progress", true, false, dimmed = true),
                    piece("dim.color", "wear_aod_custom_color", RED, GREEN,
                            given = mapOf("wear_aod_color_mode" to "custom"), dimmed = true),
                    piece("dim.strength", "wear_aod_intensity", 100, 40, dimmed = true),
                    piece("dim.cover", "wear_aod_show_art", true, false, dimmed = true),
                    piece("dim.title.font", "wear_title_font", "bebas_neue", "playfair", dimmed = true),
                    piece("dim.clock.font", "wear_clock_font", "bebas_neue", "playfair", dimmed = true))

    /** All the layouts there are, the drawn ones after the others. */
    fun facesOf(all: Set<String>): List<String> =
            all.filterNot { it in SceneFaces.KEYS } + SceneFaces.KEYS.filter { it in all }
}
