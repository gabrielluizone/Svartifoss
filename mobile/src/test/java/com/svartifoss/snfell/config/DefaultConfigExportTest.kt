package com.svartifoss.snfell.config

import com.svartifoss.snfell.common.MatejdroArtistAutosizeMigration
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.OwnProgressMigration
import com.svartifoss.snfell.common.RemadeFacesMigration
import com.svartifoss.snfell.music.ShortcutArtworkFetcher
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins what may and may not be compiled into the APK as somebody else's starting point.
 *
 * Every rule here fails silently in the same direction if it breaks: the export still succeeds,
 * the file still imports, and the leak or the broken first run only shows up on a stranger's phone
 * after a release. The section split is [ConfigBackup]'s, so these assert the *policy over* it
 * rather than re-listing keys - a preference added to one of the excluded sections is then covered
 * automatically, which is the whole reason the exporter is written that way.
 */
class DefaultConfigExportTest {

    /**
     * Settings and looks, and nothing that belongs to a person or to one phone.
     *
     * The controls, the menu, the shortcuts and their icons shipped until 4.4.4, which gave every
     * customer buttons for players they did not have. They are generated on each phone now.
     */
    @Test
    fun `only settings and layouts become defaults`() {
        assertEquals(
                setOf(ConfigBackupSection.APP_SETTINGS, ConfigBackupSection.WATCH_APPEARANCE),
                DefaultConfigExport.INCLUDED_SECTIONS)
        assertEquals(
                ConfigBackupSection.ALL,
                DefaultConfigExport.INCLUDED_SECTIONS + DefaultConfigExport.EXCLUDED_SECTIONS)

        // Stated through the section mapping rather than by naming keys, because that mapping is
        // what the exporter actually consults - listing the keys again would let the two drift.
        listOf("search_history", "track_history", "playlist_shortcuts",
                MiscPreferences.CRASH_REPORTING_ENABLED.key,
                MiscPreferences.ANNOUNCEMENTS_ENABLED.key,
                "notification_access_prompted", "face_reset_prompt_handled",
                "center_long_press_repaired", "update_last_check_ms",
                GlobalActionConfig.hardwarePendingKey(playing = true),
                GlobalActionConfig.hardwarePendingKey(playing = false),
                MatejdroArtistAutosizeMigration.MARKER_KEY,
                RemadeFacesMigration.MARKER_KEY,
                OwnProgressMigration.MARKER_KEY).forEach { key ->
            assertFalse(
                    "$key must not ship as a default",
                    ConfigBackup.sectionForPreference(key) in DefaultConfigExport.INCLUDED_SECTIONS)
        }
    }

    /**
     * The language picker overrides the device locale, so a shipped value opens the app in the
     * author's language on everyone's phone. It is the one excluded key that would be a visible
     * fault rather than a leak.
     */
    @Test
    fun `the app language is never pinned for a new install`() {
        assertFalse(DefaultConfigExport.shipsPreference(MiscPreferences.APP_LANGUAGE.key))
        assertTrue(DefaultConfigExport.shipsPreference(MiscPreferences.WEAR_SCREEN_FACE.key))
    }

    /**
     * The privacy policy and the store's Data safety form both say these two are off until the
     * person turns them on. They shipped switched on for five releases, from this file alone.
     */
    @Test
    fun `online lookups are never switched on for a new install`() {
        assertFalse(DefaultConfigExport.shipsPreference(MiscPreferences.METADATA_LOOKUP_ENABLED.key))
        assertFalse(DefaultConfigExport.shipsPreference(ShortcutArtworkFetcher.ENABLED_KEY))
        assertFalse("the code default they fall back to",
                MiscPreferences.METADATA_LOOKUP_ENABLED.defaultValue)
    }

    /** The export row itself is behind the developer switch, so it is always on at export time. */
    @Test
    fun `developer switches never ship`() {
        listOf("developer_mode_enabled", "dev_show_archived",
                MiscPreferences.WEAR_DEV_SHOW_LAYOUT_BOUNDS.key,
                MiscPreferences.WEAR_DEV_SHOW_PLAYER_INFO.key).forEach {
            assertFalse("$it must not ship as a default", DefaultConfigExport.shipsPreference(it))
        }
    }

    /** Face-scoped entries are judged by the setting they hold, not by their decorated name. */
    @Test
    fun `a scoped key is judged by its base setting`() {
        assertFalse(DefaultConfigExport.shipsPreference(
                "${MiscPreferences.APP_LANGUAGE.key}@classic"))
        assertTrue(DefaultConfigExport.shipsPreference("wear_font@poster"))
    }

    /** A theme somebody has applied lives in a scope of its own, and names nothing a new install has. */
    @Test
    fun `an applied theme never ships`() {
        assertFalse(DefaultConfigExport.shipsPreference("wear_font@custom_active"))
        listOf(MiscPreferences.WEAR_ACTIVE_CUSTOM_THEME_ID,
                MiscPreferences.WEAR_AVAILABLE_CUSTOM_THEMES,
                MiscPreferences.WEAR_FAVORITE_THEMES,
                MiscPreferences.WEAR_FAVORITE_THEMES_ORDER,
                MiscPreferences.WEAR_CUSTOM_THEME_SCHEMA,
                MiscPreferences.WEAR_CUSTOM_THEME_COMPLETE,
                MiscPreferences.WEAR_CUSTOM_THEME_REVISION).forEach {
            assertFalse(it.key, DefaultConfigExport.shipsPreference(it.key))
        }
    }

    /** Which app opens a service's links is a choice among the apps on one phone. */
    @Test
    fun `the author's own app routes never ship`() {
        assertFalse(DefaultConfigExport.shipsPreference("streaming_target_package_spotify"))
        assertTrue(DefaultConfigExport.shipsPreference("streaming_open_mode"))
    }

    @Test
    fun `redaction removes exactly the excluded entries and reports them`() {
        val json = JSONObject()
                .put("preferences", JSONObject()
                        .put(MiscPreferences.APP_LANGUAGE.key, "pt-BR")
                        .put("wear_font", "roboto")
                        .put("wear_font@poster", "serif")
                        .put("wear_font@custom_active", "serif"))
                .put("watchThemes", JSONObject()
                        .put("schemaVersion", 1)
                        .put("activeProfileId", "a-theme")
                        .put("profiles", JSONArray().put(JSONObject().put("id", "a-theme"))))

        val removed = DefaultConfigExport.redact(json)

        val prefs = json.getJSONObject("preferences")
        assertEquals(setOf("wear_font", "wear_font@poster"), prefs.keys().asSequence().toSet())

        // Emptied rather than removed: the importer requires a library beside the appearance.
        val library = json.getJSONObject("watchThemes")
        assertEquals(1, library.getInt("schemaVersion"))
        assertTrue(library.isNull("activeProfileId"))
        assertEquals(0, library.getJSONArray("profiles").length())

        assertEquals(
                setOf(MiscPreferences.APP_LANGUAGE.key, "wear_font@custom_active", "watchThemes/profiles"),
                removed.toSet())
    }

    /** A document with neither block is not an error, and redaction must not invent them. */
    @Test
    fun `redaction tolerates a document missing those blocks`() {
        val json = JSONObject().put("schemaVersion", 7)
        assertTrue(DefaultConfigExport.redact(json).isEmpty())
        assertFalse(json.has("preferences"))
        assertFalse(json.has("watchThemes"))
    }
}
