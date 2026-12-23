package com.svartifoss.snfell.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomListsTest {
    /**
     * The menu shows every list but these two. One that slips out of the group replaces what the
     * menu is showing at the next track change; one that slips in never opens the menu at all.
     */
    @Test
    fun `only the queue and what stands in for it are the playback queue`() {
        assertTrue(CustomLists.isPlaybackQueue(CustomLists.PLAYLIST))
        assertTrue(CustomLists.isPlaybackQueue(CustomLists.HISTORY))
        listOf(CustomLists.SEARCH_RESULTS, CustomLists.SEARCH_HISTORY, CustomLists.LIBRARY,
                CustomLists.PLAYLIST_SHORTCUTS, CustomLists.OPEN_PLAYERS).forEach {
            assertFalse(it, CustomLists.isPlaybackQueue(it))
        }
    }

    @Test
    fun `an unfinished item is told from an open player, whatever its title holds`() {
        val id = "org.videolan.vlc|A talk | part 2"
        assertEquals(id, UnfinishedEntry.id(UnfinishedEntry.encode(id)))
        assertNull(UnfinishedEntry.id("org.videolan.vlc|0"))
        assertNull(UnfinishedEntry.id(CustomLists.SPECIAL_ITEM_ERROR))
    }
}
