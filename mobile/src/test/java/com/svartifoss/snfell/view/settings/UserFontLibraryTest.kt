package com.svartifoss.snfell.view.settings

import com.svartifoss.snfell.common.CatalogFontContract
import com.svartifoss.snfell.common.DeviceLocalAppearance
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class UserFontLibraryTest {
    @get:Rule val folder = TemporaryFolder()

    private fun staged(text: String) = File(folder.root, "font.importing").apply { writeText(text) }

    @Test fun sameNamesCanCoexistAndReimportingDoesNotDuplicateTheFile() {
        val library = UserFontLibrary(folder.root)
        val first = library.add(staged("first"), "Regular.ttf", null)
        val second = library.add(staged("second"), "Regular.ttf", null)
        assertNotEquals(first.name, second.name)
        assertEquals(first, library.add(staged("first"), "New name.ttf", null))
        assertEquals(2, UserFontLibrary(folder.root).entries(null).size)
        assertTrue(library.remove(first.key))
        assertEquals(listOf(second), library.entries(null))
        assertEquals("second", library.file(second.key).readText())
    }

    @Test fun existingSingleFontRemainsAvailableAlongsideNewImports() {
        val library = UserFontLibrary(folder.root)
        val legacy = DeviceLocalAppearance.USER_FONT_KEY
        library.file(legacy).writeText("original")
        val existing = library.add(staged("original"), "Other.ttf", "Original.ttf")
        assertEquals(legacy, existing.key)
        val added = library.add(staged("another"), "Other.ttf", "Original.ttf")
        assertEquals(setOf(existing, added), library.entries("Original.ttf").toSet())
        assertTrue(library.remove(existing.key))
        assertEquals(listOf(added), library.entries(null))
    }

    @Test fun onlyFontSettingsUsingTheDeletedFamilyAreAffected() {
        val key = UserFontLibrary(folder.root).add(staged("abc"), "../file.ttf", null).key
        assertTrue(DeviceLocalAppearance.isLibraryFont(key))
        assertFalse(DeviceLocalAppearance.isLibraryFont("user_font_../../file"))
        assertEquals(key, CatalogFontContract.keyFrom(CatalogFontContract.pathFor(key)))
        assertEquals(listOf(key), CatalogFontContract.wanted(mapOf("wear_font@classic" to key), "classic"))
        DeviceLocalAppearance.FONT_KEYS.forEach { assertTrue(DeviceLocalAppearance.isDeviceLocal(it, key)) }
        val settings = mapOf("app_font" to key, "wear_font" to key, "wear_artist_font@classic" to key,
                "wear_title_font@custom_active" to key, "wear_title_font@classic" to "follow",
                "wear_lyrics_font" to "user_font", "unrelated" to key)
        assertEquals(setOf("app_font", "wear_font", "wear_artist_font@classic", "wear_title_font@custom_active"),
                fontSelectionsUsing(settings, key))
    }
}
