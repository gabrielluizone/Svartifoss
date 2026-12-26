package com.svartifoss.snfell.res

import com.svartifoss.snfell.common.ActivityVisibility
import com.svartifoss.snfell.common.DeviceLocalAppearance
import com.svartifoss.snfell.common.FaceScopedPreferences
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.config.DefaultConfigExport
import com.svartifoss.snfell.music.ShortcutArtworkFetcher
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.File

/**
 * What `res/raw/default_config.json` may say to somebody who has just installed the app.
 *
 * [DefaultConfigExportTest][com.svartifoss.snfell.config.DefaultConfigExportTest] pins the policy
 * of the exporter; this reads the file that actually ships, which is also edited by hand. Between
 * 4.0 and 4.4.4 the two disagreed with the privacy policy and nothing noticed: the file switched
 * two online lookups on, on every new install, while the policy, the store form and the code's own
 * defaults all said off.
 */
class ShippedDefaultsTest {

    private val document: JSONObject by lazy {
        val file = listOf(
                File("src/main/res/raw/default_config.json"),
                File("mobile/src/main/res/raw/default_config.json")
        ).first { it.exists() }
        JSONObject(file.readText())
    }

    private val preferences: JSONObject by lazy { document.getJSONObject("preferences") }

    private fun keys(): List<String> = preferences.keys().asSequence().toList()

    private fun value(key: String): Any = preferences.getJSONObject(key).get("value")

    private fun baseKey(key: String): String =
            key.substringBefore(FaceScopedPreferences.SCOPE_SEPARATOR)

    @Test
    fun `no online lookup is switched on for a new install`() {
        listOf(MiscPreferences.METADATA_LOOKUP_ENABLED.key, ShortcutArtworkFetcher.ENABLED_KEY).forEach {
            assertFalse(
                    "$it is in default_config.json. It is off until the person turns it on, and " +
                            "docs/privacy-policy.md says so.",
                    preferences.has(it))
        }
    }

    /**
     * The first thing somebody sees on the watch has to show them what to press. Up to 4.4.4 it was
     * a layout with every control hidden, so a new customer met a cover, two lines of text and a
     * clock, and no sign that any of it could be touched.
     */
    @Test
    fun `the first layout shows its buttons, its progress and what is playing`() {
        val face = value(MiscPreferences.WEAR_SCREEN_FACE.key)
        assertEquals("expressive", face)
        listOf(
                MiscPreferences.WEAR_PLAYER_CONTROLS_VISIBLE,
                MiscPreferences.WEAR_INTERNAL_PROGRESS_VISIBLE,
                MiscPreferences.WEAR_SHOW_TRACK_TITLE,
                MiscPreferences.WEAR_SHOW_TRACK_ARTIST
        ).forEach { assertEquals(it.key, true, value("${it.key}@$face")) }
        assertEquals(ActivityVisibility.ALWAYS,
                value("${MiscPreferences.WEAR_MINI_BUTTONS_MODE.key}@$face"))
    }

    /** Without it a tap on the watch gives no sign of having landed until the music reacts. */
    @Test
    fun `a new install answers a tap with a vibration`() {
        assertEquals(true, value(MiscPreferences.HAPTIC_FEEDBACK.key))
    }

    /**
     * The file is the same on every phone, so it cannot know which players are installed or which
     * buttons a watch has. The controls and the menu are generated instead, and an entry here would
     * win over them, since the importer writes the files the generator only fills when missing.
     */
    @Test
    fun `the file carries settings and layouts, never controls, shortcuts or icons`() {
        val sections = document.getJSONArray("includedSections")
        assertEquals(
                DefaultConfigExport.INCLUDED_SECTIONS.map { it.id }.toSet(),
                (0 until sections.length()).map { sections.getString(it) }.toSet())
        listOf("buttonConfigPlaying", "buttonConfigStopped", "actionList", "userData", "assets",
                "namedPreferences", "internalFiles").forEach {
            assertFalse("default_config.json must not carry $it", document.has(it))
        }
        assertEquals(0, document.getJSONObject("watchThemes").getJSONArray("profiles").length())
    }

    @Test
    fun `everything in the file is something the exporter would write`() {
        assertEquals(
                "Keys in default_config.json that DefaultConfigExport leaves out",
                emptyList<String>(),
                keys().filterNot(DefaultConfigExport::shipsPreference))
    }

    /**
     * 4.4.2 turned the three on by default because a colour that already reads is left alone. The
     * file kept switching them off on most layouts, so only installs that were updated got them -
     * and "Reset this layout", which restores from here, took them away again.
     */
    @Test
    fun `every layout starts with the text adapting to what is behind it`() {
        val contrastKeys = listOf(
                MiscPreferences.WEAR_TITLE_ADAPTIVE_CONTRAST,
                MiscPreferences.WEAR_ARTIST_ADAPTIVE_CONTRAST,
                MiscPreferences.WEAR_CLOCK_ADAPTIVE_CONTRAST)
        contrastKeys.forEach { assertEquals(it.key, true, it.defaultValue) }
        assertEquals(
                emptyList<String>(),
                keys().filter { key -> contrastKeys.any { it.key == baseKey(key) } }
                        .filterNot { preferences.getJSONObject(it).getBoolean("value") })
    }

    /**
     * Google asks for at least 85% of the always-on screen to stay black. Every style of ours is
     * under 15% lit without the cover; with it, a bright sleeve lights the whole glass. The queue
     * pill goes with it: nothing on this screen can be pressed, and the player shows no such pill.
     */
    @Test
    fun `the always-on screen starts black, with the clock on it`() {
        fun on(key: String) = keys().filter { baseKey(it) == key }
                .filter { preferences.getJSONObject(it).getBoolean("value") }
        assertEquals(emptyList<String>(), on(MiscPreferences.WEAR_AOD_SHOW_ART.key))
        assertEquals(emptyList<String>(), on(MiscPreferences.WEAR_AOD_SHOW_PILLS.key))
        assertEquals(
                "Layouts whose always-on screen hides the time",
                emptyList<String>(),
                keys().filter { baseKey(it) == MiscPreferences.WEAR_AOD_SHOW_CLOCK.key }
                        .filterNot { preferences.getJSONObject(it).getBoolean("value") })
    }

    @Test
    fun `nothing in the file names a picture or a font only one phone has`() {
        assertEquals(
                emptyList<String>(),
                keys().filter { key ->
                    DeviceLocalAppearance.isDeviceLocal(
                            baseKey(key), preferences.getJSONObject(key).get("value").toString())
                })
    }
}
