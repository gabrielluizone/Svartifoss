package com.svartifoss.snfell.view.settings.dev

import com.svartifoss.snfell.music.PlaylistShortcut
import com.svartifoss.snfell.view.settings.SettingsCatalog
import org.junit.Assert.*
import org.junit.Test

class DeveloperToolsTest {
    @Test fun searchOnlyIncludesDeveloperOptionsWhenUnlocked() {
        fun section(enabled: Boolean) = SettingsCatalog.sectionForCategory(
                SettingsCatalog.searchSections(enabled), "cat_developer")
        assertNull(section(false))
        assertEquals("data", section(true))
        assertNull(section(false))
    }

    @Test fun diagnosticsIdentifyDuplicatesWithoutExposingNamesOrLinks() {
        val item = PlaylistShortcut("Private name", "https://open.spotify.com/playlist/privateId")
        val rows = shortcutDiagnostics(listOf(item, item, item.copy(link = "file:///privateId"),
                item.copy(link = "https://open.spotify.com/track/privateId")))
        assertTrue(rows.first().shuffle)
        assertTrue(rows.first().supported)
        assertNull(rows.first().duplicateOf)
        assertEquals(1, rows[1].duplicateOf)
        assertFalse(rows[2].supported)
        assertFalse(rows[3].shuffle)
        assertFalse(rows.toString().contains("private", ignoreCase = true))
    }
}
