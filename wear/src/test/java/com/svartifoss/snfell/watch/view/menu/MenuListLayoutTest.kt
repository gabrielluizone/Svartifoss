package com.svartifoss.snfell.watch.view.menu

import com.svartifoss.snfell.common.CustomLists
import com.svartifoss.snfell.common.LibraryEntry
import com.svartifoss.snfell.proto.CustomList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MenuListLayoutTest {

    @Test
    fun `the centred row maps to the entry below the heading`() {
        // A stem press confirms the centred entry; reading the list position as an entry index
        // would confirm the one below it.
        assertNull(MenuListLayout.entryIndexAt(0))
        assertEquals(0, MenuListLayout.entryIndexAt(1))
        assertEquals(4, MenuListLayout.entryIndexAt(5))
    }

    @Test
    fun `a list holding only its explanation is a message, not rows`() {
        assertTrue(MenuListLayout.isOnlyMessage(listOf(CustomLists.SPECIAL_ITEM_ERROR)))
        assertFalse(MenuListLayout.isOnlyMessage(emptyList()))
        // An empty library folder still has its way back up, so it stays a list.
        assertFalse(MenuListLayout.isOnlyMessage(
                listOf(LibraryEntry.UP, CustomLists.SPECIAL_ITEM_ERROR)))
        assertFalse(MenuListLayout.isOnlyMessage(listOf("spotify:playlist:abc")))
    }

    @Test
    fun `the button of the watch reaches the row under the outputs`() {
        val outputs = 3
        assertEquals(outputs, MenuListLayout.pairIndex(outputs))
        assertEquals(MenuListLayout.pairIndex(outputs),
                MenuListLayout.entryIndexAt(MenuListLayout.LEADING_ROWS + outputs))
    }

    @Test
    fun `the output in use is the one the phone names, or the one it describes`() {
        val phone = CustomList.ListEntry.newBuilder().setEntryId("phone").setEntryTitle("Phone").build()
        val buds = CustomList.ListEntry.newBuilder().setEntryId("buds").setEntryTitle("Buds").build()
        val described = buds.toBuilder().setEntrySubtitle("Playing here").build()

        assertEquals("phone", MenuListLayout.outputInUse("phone", listOf(phone, described)))
        assertEquals("buds", MenuListLayout.outputInUse(null, listOf(phone, described)))
        assertNull("a phone that sends its music somewhere by itself",
                MenuListLayout.outputInUse(null, listOf(phone, buds)))
    }

    @Test
    fun `every list the phone sends has a heading, and an unknown one has none`() {
        assertEquals(MenuHeader.SHORTCUTS, MenuHeader.forList(CustomLists.PLAYLIST_SHORTCUTS))
        assertEquals(MenuHeader.SEARCH_RESULTS, MenuHeader.forList(CustomLists.SEARCH_RESULTS))
        assertEquals(MenuHeader.SEARCH_HISTORY, MenuHeader.forList(CustomLists.SEARCH_HISTORY))
        assertEquals(MenuHeader.LIBRARY, MenuHeader.forList(CustomLists.LIBRARY))
        assertEquals(MenuHeader.OPEN_PLAYERS, MenuHeader.forList(CustomLists.OPEN_PLAYERS))
        assertEquals(MenuHeader.AUDIO_OUTPUTS, MenuHeader.forList(CustomLists.AUDIO_OUTPUTS))
        assertEquals(MenuHeader.UP_NEXT, MenuHeader.forList(CustomLists.PLAYLIST))
        assertEquals(MenuHeader.RECENTLY_PLAYED, MenuHeader.forList(CustomLists.HISTORY))
        assertNull(MenuHeader.forList("SomethingANewerPhoneSends"))
    }
}
