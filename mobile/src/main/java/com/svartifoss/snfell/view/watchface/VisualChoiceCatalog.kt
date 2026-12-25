package com.svartifoss.snfell.view.watchface

/**
 * The style pickers that open as pictures instead of a list of names.
 *
 * Each of these chooses how something looks - a layout, a background, an always-on screen, a panel
 * - from up to seventy entries whose names (Velvet, Fjord, Ink wash) say nothing about the result,
 * so a list could only be judged by picking, closing and opening it again. The picker shows the
 * user's own watch large, with the highlighted value, above a grid of every value: each cell draws
 * only the [element] being chosen, at a size where it can be read.
 *
 * Only plain `ListPreference` rows belong here, pinned by `VisualChoiceCatalogTest`. Pickers that
 * already show what they offer keep their own dialogs: `DescribedListPreference` (a sentence per
 * entry), `ColorTreatmentPreference` (swatches), `TransportGlyphPreference` (the glyphs),
 * `AppIconStylePreference` (the icons), and the cover-shape pickers, whose dialog starts with
 * "Hidden".
 */
internal object VisualChoiceCatalog {

    val KEYS: Set<String> = linkedSetOf(
            "wear_screen_face",
            "wear_transport_style",
            "album_art_style",
            "album_art_filter",
            "wear_aod_style",
            "wear_progress_style",
            "wear_progress_layout",
            "wear_volume_style",
            "wear_volume_layout",
            "wear_seek_style",
            "wear_seek_layout",
            "wear_quick_panel_style",
            "wear_quick_panel_layout",
            "wear_up_next_pill_style",
            "wear_queue_style",
            "wear_queue_row_shape",
            // Each panel's background, and the one they share: sixty-five names apiece.
            "wear_overlay_backdrop_style",
            "wear_volume_backdrop_style",
            "wear_progress_backdrop_style",
            "wear_quick_panel_backdrop_style",
            "wear_queue_backdrop_style",
            "wear_lyrics_backdrop_style",
            "screen_buttons_curve_style",
            "screen_buttons_shape",
            "screen_buttons_bg_style")

    fun isVisual(key: String?): Boolean = key != null && key in KEYS

    /** The keys whose cells draw something smaller than the watch. The rest change all of it. */
    internal val ELEMENTS: Map<String, PreviewElement> = mapOf(
            "screen_buttons_shape" to PreviewElement.BUTTON,
            "screen_buttons_bg_style" to PreviewElement.BUTTON,
            "screen_buttons_curve_style" to PreviewElement.BUTTON_ARRANGEMENT,
            "wear_transport_style" to PreviewElement.TRANSPORT_ROW,
            "wear_progress_style" to PreviewElement.RING,
            "wear_progress_layout" to PreviewElement.RING,
            "wear_queue_style" to PreviewElement.QUEUE_ROW,
            "wear_queue_row_shape" to PreviewElement.QUEUE_ROW,
            "wear_up_next_pill_style" to PreviewElement.UP_NEXT_ROW,
            "wear_overlay_backdrop_style" to PreviewElement.BACKDROP,
            "wear_volume_backdrop_style" to PreviewElement.BACKDROP,
            "wear_progress_backdrop_style" to PreviewElement.BACKDROP,
            "wear_quick_panel_backdrop_style" to PreviewElement.BACKDROP,
            "wear_queue_backdrop_style" to PreviewElement.BACKDROP,
            "wear_lyrics_backdrop_style" to PreviewElement.BACKDROP,
            "album_art_style" to PreviewElement.ARTWORK,
            "album_art_filter" to PreviewElement.ARTWORK,
            // The Background page's layer styles, which are not preferences of their own.
            "wear_background_layers" to PreviewElement.ARTWORK)

    fun element(key: String): PreviewElement = ELEMENTS[key] ?: PreviewElement.WATCH
}

/**
 * What one cell of a style picker draws: only the thing being chosen, so a mini-button shape is one
 * button at a readable size instead of a whole watch with three tiny ones.
 */
internal enum class PreviewElement(
        /** The narrowest cell, in dp, that still reads; the grid fits as many as it can. */
        val minCellDp: Int,
        /** Cut to a round of the watch's own shape rather than to a rectangle. */
        val isDisc: Boolean
) {
    /** The whole screen, for choices that change all of it. */
    WATCH(104, true),
    BUTTON(84, false),
    /** The mini buttons where they would sit, on an otherwise empty screen. */
    BUTTON_ARRANGEMENT(84, true),
    TRANSPORT_ROW(160, false),
    RING(104, true),
    QUEUE_ROW(164, false),
    UP_NEXT_ROW(164, false),
    BACKDROP(84, true),
    ARTWORK(84, true)
}
