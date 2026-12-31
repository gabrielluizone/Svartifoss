package com.svartifoss.snfell.config

import android.content.Context
import android.content.SharedPreferences
import com.svartifoss.snfell.common.FaceScopedPreferences
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.music.ShortcutArtworkFetcher
import com.svartifoss.snfell.music.StreamingService
import com.svartifoss.snfell.music.StreamingShortcutRoutes
import com.svartifoss.snfell.music.TrackButtonChoices
import com.svartifoss.snfell.view.settings.ColorHistory
import com.svartifoss.snfell.view.watchface.theme.QuickThemeSwitch
import org.json.JSONArray
import org.json.JSONObject

/**
 * Builds the snapshot that ships as `mobile/src/main/res/raw/default_config.json` - the settings and
 * the look of every layout a new install starts from, and what "Reset this layout" returns to.
 *
 * Tuning about 160 values for each of 24 layouts is done on a phone, not in an editor, so this
 * writes the result out of a running install, behind the developer switch: export, hand the file
 * over, drop it into `res/raw`.
 *
 * It is deliberately **not** the document the Settings backup writes, although the format is the
 * same. A backup goes back to the person who made it and carries everything. This one is compiled
 * into the app and applied to strangers, so it carries settings only: no controls, menu, shortcuts,
 * icons, themes or history. The controls and the menu are generated on each phone instead
 * ([DefaultConfigGenerator]). Up to 4.4.4 the file held the author's own, and a customer's first
 * menu listed players they did not have.
 */
object DefaultConfigExport {

    /** The name the shipped resource has, offered as the save-dialog filename so the file arrives
     *  ready to drop into `res/raw` without being renamed. */
    const val FILE_NAME = "default_config.json"

    /** Marker recording that this document came from here and not from the Settings backup. The
     *  two are the same format and the difference between them is invisible by eye, while getting
     *  it wrong ships somebody's listening history inside the APK. */
    const val MARKER_KEY = "defaultConfigExport"

    private const val MARKER_VERSION = 2

    /**
     * What ships. A list of what may go in rather than of what may not, so a section added to the
     * backup later stays out until somebody decides it belongs in every new install.
     */
    val INCLUDED_SECTIONS: Set<ConfigBackupSection> = setOf(
            ConfigBackupSection.APP_SETTINGS,
            ConfigBackupSection.WATCH_APPEARANCE)

    /** Everything else, listed in the document so a reader can see what was left out. */
    val EXCLUDED_SECTIONS: Set<ConfigBackupSection> = ConfigBackupSection.ALL - INCLUDED_SECTIONS

    /**
     * Individual keys dropped from an otherwise included section.
     *
     * - [MiscPreferences.APP_LANGUAGE] overrides the device locale, so shipping the author's value
     *   would open the app in one language on everyone's phone. Left unset,
     *   [com.svartifoss.snfell.common.AppLocales] resolves to the system language.
     * - The two online lookups are off until the person turns them on, and the privacy policy says
     *   so. They reached every new install switched on from 4.0 to 4.4.4 because this file carried
     *   the author's own choice; asking is the app's job, see the message where each would help.
     * - The developer switches. This export sits behind them, so without the exclusion every
     *   document it wrote would have turned them on for everyone.
     * - What names something only the author's phone has: picked pictures, the imported font, the
     *   apps they block from starting the watch app, the app they open each service's links in,
     *   what previous and next do in each app, the colours they reached for recently, their
     *   favorite themes and the theme they have applied. The theme library itself is emptied by
     *   [redact].
     * - [MiscPreferences.WEAR_CENTER_LONG_PRESS_QUEUE] is retired; nothing reads it.
     */
    val EXCLUDED_PREFERENCE_KEYS: Set<String> = setOf(
            MiscPreferences.APP_LANGUAGE.key,
            MiscPreferences.METADATA_LOOKUP_ENABLED.key,
            ShortcutArtworkFetcher.ENABLED_KEY,
            "developer_mode_enabled",
            QuickThemeSwitch.SHOW_ARCHIVED_PREF,
            MiscPreferences.WEAR_DEV_SHOW_LAYOUT_BOUNDS.key,
            MiscPreferences.WEAR_DEV_SHOW_PLAYER_INFO.key,
            MiscPreferences.CUSTOM_ALBUM_ART_IMAGE.key,
            MiscPreferences.CUSTOM_ALBUM_ART_FOLDER.key,
            MiscPreferences.USER_FONT_NAME.key,
            MiscPreferences.AUTO_START_APP_BLACKLIST.key,
            TrackButtonChoices.PREFERENCE_KEY,
            ColorHistory.PREFERENCE_KEY,
            MiscPreferences.WEAR_ACTIVE_CUSTOM_THEME_ID.key,
            MiscPreferences.WEAR_AVAILABLE_CUSTOM_THEMES.key,
            MiscPreferences.WEAR_FAVORITE_THEMES.key,
            MiscPreferences.WEAR_FAVORITE_THEMES_ORDER.key,
            MiscPreferences.WEAR_CUSTOM_THEME_SCHEMA.key,
            MiscPreferences.WEAR_CUSTOM_THEME_COMPLETE.key,
            MiscPreferences.WEAR_CUSTOM_THEME_REVISION.key,
            MiscPreferences.WEAR_CENTER_LONG_PRESS_QUEUE.key) +
            StreamingService.entries.map(StreamingShortcutRoutes::preferenceKey)

    /**
     * Whether a preference belongs in a defaults snapshot.
     *
     * Judged by the *base* key, so a face-scoped `key@face` entry follows the setting it holds and
     * an excluded one cannot slip through under two dozen different names. The scope of an applied
     * theme never ships either: it is a copy of one person's theme, and no new install reads it.
     */
    fun shipsPreference(key: String): Boolean {
        val separator = key.indexOf(FaceScopedPreferences.SCOPE_SEPARATOR)
        if (separator < 0) return key !in EXCLUDED_PREFERENCE_KEYS
        return key.substring(0, separator) !in EXCLUDED_PREFERENCE_KEYS &&
                key.substring(separator + 1) != ThemeAppearance.CUSTOM_SCOPE
    }

    /** The document to hand over, ready to be committed as `res/raw/default_config.json`. */
    fun build(context: Context, preferences: SharedPreferences): JSONObject {
        val json = ConfigBackup.export(context, preferences, INCLUDED_SECTIONS)
        val omitted = redact(json)
        json.put(MARKER_KEY, JSONObject().apply {
            put("version", MARKER_VERSION)
            put("omittedSections", JSONArray().apply {
                ConfigBackupSection.values()
                        .filter { it in EXCLUDED_SECTIONS }
                        .forEach { put(it.id) }
            })
            put("omitted", JSONArray().apply { omitted.forEach(::put) })
        })
        return json
    }

    /**
     * Strips the individually excluded entries and empties the theme library, returning what it
     * removed.
     *
     * The library stays in the document because [ConfigBackup.import] requires one beside the watch
     * appearance. Separate from [build] so the removal is testable against a real document rather
     * than only through a running phone. The importer reads by key and ignores anything it does not
     * know, so [MARKER_KEY] is inert on the way back in.
     */
    internal fun redact(json: JSONObject): List<String> {
        val removed = mutableListOf<String>()
        json.optJSONObject("preferences")?.let { prefs ->
            prefs.keys().asSequence().toList()
                    .filterNot(::shipsPreference)
                    .forEach { key ->
                        prefs.remove(key)
                        removed += key
                    }
        }
        json.optJSONObject("watchThemes")?.let { library ->
            val themes = library.optJSONArray("profiles")?.length() ?: 0
            library.put("activeProfileId", JSONObject.NULL)
            library.put("profiles", JSONArray())
            if (themes > 0) removed += "watchThemes/profiles"
        }
        return removed
    }
}
