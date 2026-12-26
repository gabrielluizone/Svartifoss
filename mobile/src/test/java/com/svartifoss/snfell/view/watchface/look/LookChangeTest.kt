package com.svartifoss.snfell.view.watchface.look

import com.svartifoss.snfell.common.FaceScopedPreferences
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.common.scene.SceneFaces
import com.svartifoss.snfell.config.MemoryPreferences
import com.svartifoss.snfell.view.watchface.theme.WatchThemeProfile
import com.svartifoss.snfell.view.watchface.theme.WatchThemeValue
import java.io.File
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** What an edit is shown to change, before it is made. */
class LookChangeTest {

    private fun look(vararg settings: Pair<String, String>) = WatchThemeProfile(
            id = "", name = "", baseFace = "poster", createdAt = 0, updatedAt = 0, revision = 0,
            settings = settings.associate { (key, value) -> key to WatchThemeValue.Text(value) })

    @Test
    fun `only what differs is listed`() {
        assertEquals(setOf("wear_font"), LookChange.visible(
                look("wear_font" to "poppins", "wear_queue_style" to "tonal"),
                look("wear_font" to "roboto", "wear_queue_style" to "tonal"),
                constraints = null))
    }

    @Test
    fun `a long list keeps its first names and says how many follow`() {
        assertEquals("A · B", LookChange.shortList(listOf("A", "B")))
        // "+1" would take the place of the one name it stands for.
        assertEquals("A · B · C", LookChange.shortList(listOf("A", "B", "C"), most = 2))
        assertEquals("A · B · +2", LookChange.shortList(listOf("A", "B", "C", "D"), most = 2))
    }

    @Test
    fun `an edit tried in memory leaves its source alone`() {
        val stored = mapOf("kept" to "a", "removed" to true, "changed" to 1)
        val tried = MemoryPreferences(stored)
        val editor = tried.edit().putInt("changed", 2).remove("removed").putString("added", "b")
        assertEquals("nothing is written before the edit ends", stored, tried.all)
        editor.apply()
        assertEquals(mapOf("kept" to "a", "changed" to 2, "added" to "b"), tried.all)
        assertEquals(1, stored["changed"])
        assertFalse(tried.contains("removed"))
        assertEquals("", tried.getString("missing", ""))
    }

    /**
     * A new install must not be told that it wears an old look. The few shared values it starts with
     * are its own; the prompt looks for others.
     */
    @Test
    fun `a new install has no old values`() {
        val file = File("src/main/res/raw/default_config.json")
        val json = JSONObject(file.readText()).getJSONObject("preferences")
        val shared = json.keys().asSequence().filter { it in FaceScopedPreferences.SCOPED_KEYS }.toSet()
        assertEquals("a shared value that a new layout would fall back on",
                setOf(MiscPreferences.WEAR_FONT_ALL_SCREENS.key), shared)
        // The shared layouts have their own answer for every setting, in `SceneFaces`.
        assertTrue((ThemeAppearance.ALLOWED_BASE_FACES - SceneFaces.KEYS).all { face ->
            json.keys().asSequence().any { it.endsWith("@$face") }
        })
    }
}
