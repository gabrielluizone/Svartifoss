package com.svartifoss.snfell.view.watchface.home

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.FaceElements
import com.svartifoss.snfell.view.watchface.PlayerEditorModel
import com.svartifoss.snfell.view.watchface.WatchFacePrefsFragment

/**
 * One element of the player that Quick adjustments shows or hides, in the order they are offered.
 * The label is short, and the full preference title goes to accessibility.
 *
 * An element kept by a "when" picker ([hiddenValue], [shownValue]) is a switch over its two ends.
 */
internal enum class HomeSwitch(
        val key: String,
        @StringRes val labelRes: Int,
        @DrawableRes val iconRes: Int? = null,
        val hiddenValue: String? = null,
        val shownValue: String? = null
) {
    TITLE("wear_show_track_title", R.string.category_wf_typography_title),
    ARTIST("wear_show_track_artist", R.string.category_wf_typography_artist),
    APP_ICON("wear_show_source_icon", R.string.category_wf_typography_icon),
    COVER_NOTE("wear_note_show_cover", R.string.home_element_cover),
    COVER_CHAT("wear_chat_show_cover", R.string.home_element_cover),
    COVER_METADATA("wear_metadata_show_cover", R.string.home_element_cover),
    CLOCK("always_show_time", R.string.category_wf_clock, R.drawable.ic_clock),
    TRACK_TIME("wear_track_time_mode", R.string.category_wf_typography_track_time,
            R.drawable.ic_timelapse, hiddenValue = "never", shownValue = "always"),
    PROGRESS("wear_edge_progress_visible", R.string.watch_element_progress),
    CONTROLS("wear_classic_icons_visible", R.string.controls_header),
    MINI_BUTTONS("wear_mini_buttons_mode", R.string.watch_section_mini_buttons,
            hiddenValue = "never", shownValue = "always"),
    UP_NEXT("wear_show_up_next_pill", R.string.quick_block_upnext),
    SCREEN_ON("wear_keep_screen_on", R.string.home_element_screen_on),
    EDGE_SEEK("wear_edge_seek_enabled", R.string.home_element_edge_seek),
    TAP_ICONS("wear_quadrant_tap_flash", R.string.home_element_tap_icons),
    COVER_FADE("wear_album_art_fade", R.string.home_element_cover_fade)
}

/**
 * Home's quick adjustments: the handful of settings most people change, one level above the pages
 * that hold them.
 *
 * Every control here is a view over a Preference that lives on one of the seven pages and keeps
 * its place there - nothing moves in storage or in search. The rows open that preference's own
 * picker (the grids of pictures for the styles), and the switches flip that preference.
 *
 * Pure, so which keys appear and on which layouts is pinned by a JVM test, and the per-layout rule
 * is the owning page's, never a second copy of a face list.
 */
internal object WatchHomeModel {

    /** The pickers, in the order they are listed. */
    val ROWS: List<String> = listOf(
            "wear_color_treatment",
            "wear_font",
            "album_art_style",
            "wear_aod_style")

    /** The colour a Normal treatment uses, offered right under the treatment as the Colors page does. */
    const val NORMAL_COLOR_KEY = "wear_normal_color"

    /** The treatment value that reveals [NORMAL_COLOR_KEY]. */
    private const val NORMAL_TREATMENT = "normal"

    val SWITCHES: List<HomeSwitch> = HomeSwitch.entries

    /** The elements are a square of pills, three by three on every layout. */
    const val ELEMENT_COLUMNS = 3
    const val ELEMENTS = 9

    /** What [face] offers: the first nine elements it draws. */
    fun switchesFor(face: String): List<HomeSwitch> =
            SWITCHES.filter { appliesToFace(it, face) }.take(ELEMENTS)

    /** One representative picker per area. Its entry is already localized by the editor. */
    val areaPickers = mapOf(
            WatchFacePrefsFragment.SECTION_STYLE to "wear_screen_face",
            WatchFacePrefsFragment.SECTION_BACKGROUND to "album_art_style",
            WatchFacePrefsFragment.SECTION_COLORS to "wear_color_treatment",
            WatchFacePrefsFragment.SECTION_TYPOGRAPHY to "wear_font",
            WatchFacePrefsFragment.SECTION_AOD to "wear_aod_style",
            WatchFacePrefsFragment.SECTION_PANELS to "wear_overlay_backdrop_style",
            WatchFacePrefsFragment.SECTION_MINI_BUTTONS to "wear_mini_buttons_mode")

    /** These also affect the palette disc next to the treatment. */
    val areaKeys = areaPickers.values.toSet() + setOf(
            NORMAL_COLOR_KEY, "wear_normal_color_multi", "wear_color_modifier",
            "wear_color_hue_shift", "wear_album_accent_source")

    /** A change to any of these keys redraws the quick list. */
    val keys: Set<String> = buildSet {
        addAll(ROWS)
        add(NORMAL_COLOR_KEY)
        SWITCHES.forEach { add(it.key) }
    }

    fun showsNormalColor(treatment: String?): Boolean = treatment == NORMAL_TREATMENT

    /**
     * Whether [face] draws the element controlled by [control]. Asked of the page that owns the key: the Player
     * page's rule where it has one, and otherwise every face - the title and the artist line,
     * which the Text page owns, are drawn by all of them.
     */
    fun appliesToFace(control: HomeSwitch, face: String): Boolean {
        if (control == HomeSwitch.UP_NEXT) return FaceElements.drawsUpNextPill(face)
        val spec = PlayerEditorModel.specFor(control.key) ?: return true
        return PlayerEditorModel.appliesToFace(spec.control, face)
    }
}
