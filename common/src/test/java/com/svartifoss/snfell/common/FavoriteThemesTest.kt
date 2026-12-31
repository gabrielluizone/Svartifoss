package com.svartifoss.snfell.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FavoriteThemesTest {

    private val keys = listOf("poster", "custom:a", "verse")

    // ---- the stored list ------------------------------------------------------------------------

    @Test
    fun `what is stored reads back in the same order`() {
        assertEquals(keys, FavoriteThemes.parse(FavoriteThemes.encode(keys)))
    }

    /** A phone too old to have favorites sends nothing, and that is an empty list, not a crash. */
    @Test
    fun `nothing stored is no favorites`() {
        assertEquals(emptyList<String>(), FavoriteThemes.parse(null))
        assertEquals(emptyList<String>(), FavoriteThemes.parse(""))
        assertEquals("", FavoriteThemes.encode(emptyList()))
    }

    @Test
    fun `blanks and repeats in a stored list are dropped`() {
        assertEquals(listOf("poster", "verse"), FavoriteThemes.parse("poster,, verse ,poster,"))
    }

    // ---- changing it ----------------------------------------------------------------------------

    @Test
    fun `a new favorite goes to the end and an old one keeps its place`() {
        assertEquals(keys + "note", FavoriteThemes.with(keys, "note", favorite = true))
        assertEquals(keys, FavoriteThemes.with(keys, "poster", favorite = true))
    }

    @Test
    fun `taking a favorite out leaves the others in order`() {
        assertEquals(listOf("poster", "verse"), FavoriteThemes.with(keys, "custom:a", favorite = false))
        assertEquals(keys, FavoriteThemes.with(keys, "note", favorite = false))
    }

    @Test
    fun `a move stops at either end`() {
        assertEquals(listOf("custom:a", "poster", "verse"), FavoriteThemes.moved(keys, "custom:a", -1))
        assertEquals(listOf("poster", "verse", "custom:a"), FavoriteThemes.moved(keys, "custom:a", 1))
        assertEquals(keys, FavoriteThemes.moved(keys, "poster", -1))
        assertEquals(keys, FavoriteThemes.moved(keys, "verse", 5))
        assertEquals(keys, FavoriteThemes.moved(keys, "gone", 1))
    }

    /** A list on screen cannot show a favorite it has no name for, and a drag must not lose it. */
    @Test
    fun `reordering what is on screen keeps the favorites that are not`() {
        assertEquals(
                listOf("verse", "poster", "custom:a"),
                FavoriteThemes.reordered(keys, listOf("verse", "poster")))
        assertEquals(keys, FavoriteThemes.reordered(keys, keys + "never a favorite"))
    }

    // ---- showing it -----------------------------------------------------------------------------

    @Test
    fun `the user's order ignores when a theme was worn`() {
        assertEquals(keys, FavoriteThemes.ordered(
                keys, FavoriteThemesOrder.MANUAL, mapOf("verse" to 9L)))
    }

    @Test
    fun `last used leads and the never worn keep the user's order behind it`() {
        assertEquals(
                listOf("verse", "custom:a", "poster"),
                FavoriteThemes.ordered(keys, FavoriteThemesOrder.LAST_USED,
                        mapOf("custom:a" to 100L, "verse" to 200L)))
        assertEquals(
                listOf("verse", "poster", "custom:a"),
                FavoriteThemes.ordered(keys, FavoriteThemesOrder.LAST_USED, mapOf("verse" to 1L)))
    }

    @Test
    fun `an order this build does not know is the user's own`() {
        assertEquals(FavoriteThemesOrder.MANUAL, FavoriteThemesOrder.fromPreference(null))
        assertEquals(FavoriteThemesOrder.MANUAL, FavoriteThemesOrder.fromPreference("by color"))
        FavoriteThemesOrder.values().forEach {
            assertEquals(it, FavoriteThemesOrder.fromPreference(it.preferenceValue))
        }
    }

    // ---- the parts of a list --------------------------------------------------------------------

    private fun sections(favorites: List<String>) = ThemeSections.of(
            favorites = favorites,
            custom = listOf("custom:a", "custom:b"),
            builtIn = listOf("classic", "poster", "verse"),
            keyOf = { it })

    @Test
    fun `a favorite appears once, among the favorites`() {
        val sections = sections(listOf("verse", "custom:b"))
        assertEquals(listOf("verse", "custom:b"), sections.favorites)
        assertEquals(listOf("custom:a"), sections.custom)
        assertEquals(listOf("classic", "poster"), sections.builtIn)
    }

    @Test
    fun `without favorites the other parts are whole`() {
        val sections = sections(emptyList())
        assertTrue(sections.favorites.isEmpty())
        assertEquals(listOf("custom:a", "custom:b"), sections.custom)
        assertEquals(listOf("classic", "poster", "verse"), sections.builtIn)
    }

    /** The list of themes and the favorites travel together but may be read between two syncs. */
    @Test
    fun `a favorite that is not in the library leaves no empty row`() {
        assertEquals(listOf("poster"), sections(listOf("custom:gone", "poster")).favorites)
    }

    // ---- the message from the watch ---------------------------------------------------------------

    @Test
    fun `a change made on the watch reads back on the phone`() {
        assertEquals("custom:a" to true,
                FavoriteThemes.decodeChange(FavoriteThemes.encodeChange("custom:a", favorite = true)))
        assertEquals("poster" to false,
                FavoriteThemes.decodeChange(FavoriteThemes.encodeChange("poster", favorite = false)))
    }

    @Test
    fun `a payload that names no theme changes nothing`() {
        assertNull(FavoriteThemes.decodeChange(null))
        assertNull(FavoriteThemes.decodeChange(ByteArray(0)))
        assertNull(FavoriteThemes.decodeChange(byteArrayOf(1)))
        assertNull(FavoriteThemes.decodeChange(FavoriteThemes.encodeChange("poster,verse", true)))
    }

    // ---- names ------------------------------------------------------------------------------------

    @Test
    fun `a saved theme and a layout never share a name`() {
        assertEquals("poster", ThemeKey.of(AppearanceContext.BuiltIn("poster")))
        assertEquals("custom:poster", ThemeKey.of(
                AppearanceContext.Custom("poster", "classic", schema = 1, revision = 1)))
        assertTrue(ThemeKey.isCustom("custom:poster") && !ThemeKey.isCustom("poster"))
    }

    /** Both must reach the watch, which orders its own list from them. */
    @Test
    fun `the favorites and their order are sent to the watch`() {
        val synced = MiscPreferences.EXPORTABLE.map { it.key }
        assertTrue(MiscPreferences.WEAR_FAVORITE_THEMES.key in synced)
        assertTrue(MiscPreferences.WEAR_FAVORITE_THEMES_ORDER.key in synced)
    }
}
