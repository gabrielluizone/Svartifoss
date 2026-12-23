package com.svartifoss.snfell.actions

import com.svartifoss.snfell.music.PlaylistShortcut
import com.svartifoss.snfell.music.PublicLinkMetadata
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortcutMenuPlannerTest {
    private val spotify = PlaylistShortcut("Happy Hits", "https://open.spotify.com/playlist/abc")
    private val ytm = PlaylistShortcut("Mix", "https://music.youtube.com/playlist?list=PL1")

    @Test
    fun aNewLinkGoesIntoBothTheLibraryAndTheMenu() {
        val plan = ShortcutMenuPlanner.plan(
                library = listOf(spotify),
                menuLinks = emptyList(),
                name = "  Mix  ",
                link = ytm.link)

        assertTrue(plan.addedToLibrary)
        assertTrue(plan.addedToMenu)
        // Appended, and the name is trimmed the way the editor trims it.
        assertEquals(listOf(spotify, ytm), plan.library)
        assertEquals(ytm, plan.shortcut)
    }

    @Test
    fun aLinkAlreadySavedIsNotSavedAgainAndKeepsItsSavedName() {
        val plan = ShortcutMenuPlanner.plan(
                library = listOf(spotify),
                menuLinks = emptyList(),
                name = "Something typed later",
                link = spotify.link)

        assertFalse(plan.addedToLibrary)
        assertTrue(plan.addedToMenu)
        assertEquals(listOf(spotify), plan.library)
        // The library entry is the one its assigned copies are kept in step with.
        assertEquals("Happy Hits", plan.shortcut.name)
    }

    @Test
    fun aLinkAlreadyOnTheMenuIsNotAddedTwice() {
        val plan = ShortcutMenuPlanner.plan(
                library = listOf(spotify),
                menuLinks = listOf(spotify.link),
                name = "Happy Hits",
                link = spotify.link)

        assertFalse(plan.addedToLibrary)
        assertFalse(plan.addedToMenu)
    }

    @Test
    fun aLinkOnTheMenuButNotInTheLibraryIsStillSavedButNotDuplicatedOnTheMenu() {
        // A shortcut deleted from the library keeps its assigned copies working, so the menu can
        // hold a link the library has forgotten. Re-adding it restores the library entry only.
        val plan = ShortcutMenuPlanner.plan(
                library = emptyList(),
                menuLinks = listOf(ytm.link),
                name = "Mix",
                link = ytm.link)

        assertTrue(plan.addedToLibrary)
        assertFalse(plan.addedToMenu)
    }

    @Test
    fun linksAreComparedWithoutRegardToTheScheme() {
        val bare = "open.spotify.com/playlist/abc"

        assertTrue(ShortcutMenuPlanner.isInMenu(listOf(spotify.link), bare))
        assertFalse(ShortcutMenuPlanner.plan(listOf(spotify), listOf(spotify.link), "x", bare).addedToLibrary)
    }

    @Test
    fun aShuffledPlaylistIsAnotherDestinationFromThePlainOne() {
        val shuffled = ytm.link + "&shuffle=true"

        assertFalse(ShortcutMenuPlanner.isInMenu(listOf(ytm.link), shuffled))
        val plan = ShortcutMenuPlanner.plan(listOf(ytm), listOf(ytm.link), "Mix (shuffled)", shuffled)

        assertTrue(plan.addedToLibrary)
        assertTrue(plan.addedToMenu)
    }

    @Test
    fun isInMenuIsFalseForAnEmptyMenu() {
        assertFalse(ShortcutMenuPlanner.isInMenu(emptyList(), spotify.link))
    }

    @Test
    fun selectionAddsEachDestinationOnceInLibraryOrder() {
        val copy = spotify.copy(name = "Copy", link = "open.spotify.com/playlist/abc")
        val shuffled = ytm.copy(link = ytm.link + "&shuffle=true")
        val selected = linkedSetOf(shuffled.link, ytm.link, copy.link, "https://removed.com")
        assertEquals(listOf(spotify, shuffled), ShortcutMenuPlanner.additions(
                listOf(spotify, ytm, copy, shuffled), listOf(ytm.link), selected))
        assertEquals(listOf(ytm), ShortcutMenuPlanner.additions(
                listOf(spotify, ytm, copy, shuffled), listOf(copy.link), setOf(ytm.link, spotify.link)))
    }

    @Test
    fun renamingKeepsTheOriginalShuffleChoiceAndMetadata() {
        val previous = ytm.copy(link = ytm.link + "&shuffle=true",
                publicMetadata = PublicLinkMetadata(creator = "DJ"), metadataChecked = true)
        assertEquals(previous.copy(name = "Morning"),
                ShortcutMenuPlanner.edited(previous, "  Morning  ", ytm.link))
    }

    @Test
    fun changingTheDestinationResetsMetadataAndLeavesShuffleToTheWatch() {
        val previous = spotify.copy(publicMetadata = PublicLinkMetadata(creator = "DJ"),
                metadataChecked = true)
        assertEquals(ytm, ShortcutMenuPlanner.edited(previous, "Mix", ytm.link + "&shuffle=true"))
    }

    @Test
    fun lateLookupKeepsRecentAdditionsAndRenamesAndDoesNotRestoreDeletedLinks() {
        val added = PlaylistShortcut("New", "https://example.org/new")
        val renamed = spotify.copy(name = "Evening")
        val details = PublicLinkMetadata(creator = "DJ")
        val updated = ShortcutMenuPlanner.withMetadata(listOf(added, renamed),
                mapOf(spotify.link to details, ytm.link to null))
        assertEquals(listOf(added, renamed.copy(publicMetadata = details, metadataChecked = true)), updated)
    }

    @Test
    fun missingMetadataIsCachedOnlyForLinksThatWereChecked() {
        val updated = ShortcutMenuPlanner.withMetadata(listOf(spotify, ytm), mapOf(ytm.link to null))
        assertEquals(listOf(spotify, ytm.copy(metadataChecked = true)), updated)
    }
}
