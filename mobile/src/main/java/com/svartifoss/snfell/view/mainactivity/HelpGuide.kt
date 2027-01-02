package com.svartifoss.snfell.view.mainactivity

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.R as commonR

/** The two pages of the help screen, in the order of its tabs. */
enum class HelpPage {
    /** Everything the phone app does: the Watch tab, Controls, Actions and Settings. */
    PHONE,

    /** Everything the watch does with the factory controls, and the places outside the app. */
    WATCH
}

/**
 * Where a card's subject lives in the app, as the names of the steps to reach it. A step with more
 * than one name lists them together ("Music playing / No playback").
 */
typealias HelpPath = List<List<Int>>

/** One card of the help screen: an icon, a title, a few sentences and where to find it. */
data class HelpCard(
        @DrawableRes val icon: Int,
        @StringRes val title: Int,
        @StringRes val description: Int,
        val path: HelpPath = emptyList()
)

/** A heading of the help screen and the cards under it. */
data class HelpSection(@StringRes val title: Int, val cards: List<HelpCard>)

/**
 * What the help screen says, page by page. [TutorialFragment] only draws it.
 *
 * The phone page follows the app's own order (first steps, then the four tabs); the watch page
 * follows the watch's (the player, its buttons, its other screens, then the places outside the
 * app). Each card belongs to one page: a subject set up on the phone, such as a shortcut, is
 * explained where it is set up.
 */
object HelpGuide {

    private val CONTROLS = listOf(R.string.controls_header)
    private val BOTH_STATES = listOf(R.string.controls_state_playing, R.string.controls_state_stopped)
    private val ACTIONS = listOf(R.string.nav_actions)
    private val WATCH_TAB = listOf(R.string.nav_watch_face)
    private val SETTINGS = listOf(R.string.action_settings)

    private val controlsPath: HelpPath = listOf(CONTROLS, BOTH_STATES)
    private val behaviorPath: HelpPath = listOf(SETTINGS, listOf(R.string.settings_section_watch))
    private val appsPath: HelpPath = listOf(SETTINGS, listOf(R.string.settings_section_apps))
    private val dataPath: HelpPath = listOf(SETTINGS, listOf(R.string.settings_section_data))

    fun sections(page: HelpPage): List<HelpSection> = when (page) {
        HelpPage.PHONE -> phone
        HelpPage.WATCH -> watch
    }

    private val phone = listOf(
            HelpSection(R.string.tutorial_section_start, listOf(
                    HelpCard(R.drawable.ic_devices_wearables, R.string.tutorial_setup_title,
                            R.string.tutorial_setup_desc, dataPath),
                    HelpCard(R.drawable.ic_apps, R.string.tutorial_music_apps_title,
                            R.string.tutorial_music_apps_desc, appsPath),
                    HelpCard(R.drawable.ic_player_theme, R.string.tutorial_mini_player_title,
                            R.string.tutorial_mini_player_desc))),
            HelpSection(R.string.tutorial_section_look, listOf(
                    HelpCard(R.drawable.ic_palette, R.string.tutorial_themes_title,
                            R.string.tutorial_themes_desc, listOf(WATCH_TAB)),
                    HelpCard(R.drawable.ic_dashboard_customize, R.string.tutorial_customize_title,
                            R.string.tutorial_customize_desc,
                            listOf(WATCH_TAB, listOf(R.string.watch_theme_customize))),
                    HelpCard(R.drawable.ic_switches, R.string.tutorial_quick_adjust_title,
                            R.string.tutorial_quick_adjust_desc,
                            listOf(WATCH_TAB, listOf(R.string.watch_home_quick_title))),
                    HelpCard(R.drawable.ic_shopping_bag, R.string.tutorial_community_title,
                            R.string.tutorial_community_desc,
                            listOf(WATCH_TAB, listOf(R.string.online_themes_title))),
                    HelpCard(R.drawable.ic_upload, R.string.tutorial_share_theme_title,
                            R.string.tutorial_share_theme_desc,
                            listOf(WATCH_TAB, listOf(R.string.watch_theme_manage))))),
            HelpSection(R.string.tutorial_section_touch, listOf(
                    HelpCard(R.drawable.ic_nav_actions, R.string.tutorial_controls_title,
                            R.string.tutorial_controls_desc, controlsPath))),
            HelpSection(R.string.tutorial_section_menu, listOf(
                    HelpCard(R.drawable.ic_actions_menu, R.string.tutorial_menu_title,
                            R.string.tutorial_menu_desc,
                            listOf(ACTIONS, listOf(R.string.actions_watch_menu_section))),
                    HelpCard(R.drawable.ic_playlist_add, R.string.tutorial_shortcuts_title,
                            R.string.tutorial_shortcuts_desc,
                            listOf(ACTIONS, listOf(R.string.add_menu_saved_title))),
                    HelpCard(commonR.drawable.action_liked_songs, R.string.tutorial_yt_music_title,
                            R.string.tutorial_yt_music_desc, controlsPath))),
            HelpSection(R.string.tutorial_section_settings, listOf(
                    HelpCard(R.drawable.ic_settings, R.string.tutorial_settings_title,
                            R.string.tutorial_settings_desc, listOf(SETTINGS)),
                    HelpCard(R.drawable.ic_search, R.string.tutorial_search_title,
                            R.string.tutorial_search_desc),
                    HelpCard(R.drawable.ic_backup, R.string.tutorial_backup_title,
                            R.string.tutorial_backup_desc, dataPath))))

    private val watch = listOf(
            HelpSection(R.string.tutorial_section_player, listOf(
                    HelpCard(R.drawable.ic_nav_actions, R.string.tutorial_taps_title,
                            R.string.tutorial_taps_desc, controlsPath),
                    HelpCard(R.drawable.ic_nav_tutorial, R.string.tutorial_gestures_title,
                            R.string.tutorial_gestures_desc, controlsPath),
                    HelpCard(R.drawable.ic_quick_actions, R.string.tutorial_quick_panel_title,
                            R.string.tutorial_quick_panel_desc,
                            listOf(WATCH_TAB, listOf(R.string.watch_section_panels))),
                    HelpCard(R.drawable.ic_mini_buttons, R.string.tutorial_mini_buttons_title,
                            R.string.tutorial_mini_buttons_desc, controlsPath),
                    HelpCard(R.drawable.ic_swipe_directions, R.string.tutorial_swipe_up_title,
                            R.string.tutorial_swipe_up_desc, controlsPath))),
            HelpSection(R.string.tutorial_section_hardware, listOf(
                    HelpCard(R.drawable.ic_settings, R.string.tutorial_buttons_title,
                            R.string.tutorial_buttons_desc, controlsPath),
                    HelpCard(commonR.drawable.button_turn_cw, R.string.tutorial_rotary_title,
                            R.string.tutorial_rotary_desc, behaviorPath))),
            HelpSection(R.string.tutorial_section_screens, listOf(
                    HelpCard(R.drawable.ic_queue_music, R.string.tutorial_screens_title,
                            R.string.tutorial_screens_desc, controlsPath),
                    HelpCard(R.drawable.ic_moon_stars, R.string.category_wear_aod,
                            R.string.tutorial_always_on_desc,
                            listOf(WATCH_TAB, listOf(R.string.watch_section_aod))),
                    HelpCard(R.drawable.ic_help, R.string.tutorial_lesson_title,
                            R.string.tutorial_lesson_desc))),
            HelpSection(R.string.category_watch_navigation, listOf(
                    HelpCard(commonR.drawable.button_back, R.string.tutorial_exit_title,
                            R.string.tutorial_exit_desc, behaviorPath),
                    HelpCard(R.drawable.ic_tile_medium, R.string.tutorial_tiles_title,
                            R.string.tutorial_tiles_desc),
                    HelpCard(R.drawable.ic_watch_player, R.string.tutorial_complications_title,
                            R.string.tutorial_complications_desc),
                    HelpCard(R.drawable.ic_nav_playing, R.string.tutorial_system_title,
                            R.string.tutorial_system_desc))))
}
