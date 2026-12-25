package com.svartifoss.snfell.view.watchface.look

import android.content.Context
import android.content.SharedPreferences
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.config.MemoryPreferences
import com.svartifoss.snfell.view.settings.SectionNavigationItem
import com.svartifoss.snfell.view.settings.SettingsSearchDestination
import com.svartifoss.snfell.view.settings.SettingsSearchIndex
import com.svartifoss.snfell.view.watchface.WatchFaceFragment
import com.svartifoss.snfell.view.watchface.WatchFacePrefsFragment
import com.svartifoss.snfell.view.watchface.theme.CommunityThemeConstraints
import com.svartifoss.snfell.view.watchface.theme.WatchThemeProfile
import com.svartifoss.snfell.view.watchface.theme.WatchThemeRepository

/**
 * The layout on the watch as it is and as an edit would leave it, worked out before anything is
 * written. [keys] are the settings that differ and that this layout draws.
 */
internal class LookChange private constructor(
        val now: WatchThemeProfile,
        val after: WatchThemeProfile,
        val keys: Set<String>
) {
    /** One area of the Watch tab, and the settings that change in it by the names they have there. */
    class Area(val item: SectionNavigationItem, val names: List<String>)

    fun areas(context: Context): List<Area> {
        val rows = SettingsSearchIndex.build(context)
                .filter { it.destination is SettingsSearchDestination.WatchFace && it.key in keys }
                .groupBy({ it.destination.section }, { it.title })
        return WatchFaceFragment.SECTIONS.mapNotNull { item ->
            // The two settings with no row of their own, by the name of the editor they are in.
            val more = when {
                item.key == WatchFacePrefsFragment.SECTION_BACKGROUND &&
                        MiscPreferences.WEAR_BACKGROUND_LAYERS.key in keys -> R.string.background_editor_layers
                item.key == WatchFacePrefsFragment.SECTION_STYLE &&
                        MiscPreferences.WEAR_SKIP_ICON.key in keys -> R.string.setting_playback_icons
                else -> null
            }
            val names = rows[item.key].orEmpty() + listOfNotNull(more?.let(context::getString))
            names.distinct().takeIf { it.isNotEmpty() }?.let { Area(item, it) }
        }
    }

    companion object {
        /** Tries [edit] on a copy of [prefs]. Too slow for the main thread. */
        fun of(
                context: Context,
                prefs: SharedPreferences,
                edit: (SharedPreferences.Editor) -> Unit
        ): LookChange {
            val tried = MemoryPreferences(prefs.all)
            tried.edit().also(edit).apply()
            val repository = WatchThemeRepository(context)
            val now = repository.previewProfile(prefs, ThemeAppearance.resolve(prefs))
            val after = repository.previewProfile(tried, ThemeAppearance.resolve(tried))
            return LookChange(now, after, visible(now, after, CommunityThemeConstraints.load(context)))
        }

        /** What differs, leaving out what the layout does not draw, such as the card of another one. */
        fun visible(
                now: WatchThemeProfile,
                after: WatchThemeProfile,
                constraints: CommunityThemeConstraints?
        ): Set<String> = now.settings.keys.filterTo(LinkedHashSet()) { key ->
            now.settings[key] != after.settings[key] && (constraints == null ||
                    constraints.isOriginalityApplicable(key, now.settings, now.baseFace) ||
                    constraints.isOriginalityApplicable(key, after.settings, after.baseFace))
        }

        /** The first names of a long list, and how many more there are. */
        fun shortList(names: List<String>, most: Int = 5): String =
                if (names.size <= most + 1) names.joinToString(" · ")
                else names.take(most).joinToString(" · ") + " · +${names.size - most}"
    }
}
