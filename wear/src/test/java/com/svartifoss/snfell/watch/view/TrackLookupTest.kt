package com.svartifoss.snfell.watch.view

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackLookupTest {

    private val lookup = TrackLookup<String>().apply { onVisit() }

    @Test
    fun aLateFailureCannotReplaceAnAnswerOrTriggerAnotherLookup() {
        lookup.shouldAsk("a")
        assertTrue(lookup.accept("a"))
        assertFalse(lookup.accept("a", usable = false))
        lookup.onVisit()
        assertFalse(lookup.shouldAsk("a"))
        assertTrue("an enrichment is still welcome", lookup.accept("a"))
    }

    @Test
    fun aSeparatorInATitleCannotMatchOneInAnArtist() {
        val metadata = TrackLookup<Pair<String, String>>()
        assertTrue(metadata.shouldAsk("a|b" to "c"))
        assertTrue(metadata.shouldAsk("a" to "b|c"))
        assertFalse(metadata.accept("a|b" to "c"))
    }

    @Test
    fun aTrackIsAskedForOncePerVisit() {
        assertTrue(lookup.shouldAsk("a"))
        assertFalse("a pause or a volume step of the same track", lookup.shouldAsk("a"))
        assertTrue(lookup.shouldAsk("b"))
        assertEquals("b", lookup.key)
    }

    @Test
    fun aScreenThatComesBackKeepsItsAnswer() {
        lookup.shouldAsk("a")
        assertTrue(lookup.accept("a"))
        lookup.onVisit()
        assertFalse(lookup.shouldAsk("a"))
        assertTrue("another song played meanwhile", lookup.shouldAsk("b"))
    }

    @Test
    fun aScreenThatLeftBeforeTheAnswerAsksAgain() {
        lookup.shouldAsk("a")
        lookup.onVisit()
        assertTrue(lookup.shouldAsk("a"))
        assertFalse(lookup.shouldAsk("a"))
    }

    @Test
    fun anAnswerThatCameWithTheScreenOffIsNotAskedForAgain() {
        lookup.shouldAsk("a")
        lookup.onVisit()
        assertTrue(lookup.accept("a"))
        assertFalse(lookup.shouldAsk("a"))
    }

    @Test
    fun aFailureIsAskedForAgainOnTheNextVisitOnly() {
        lookup.shouldAsk("a")
        assertTrue(lookup.accept("a", usable = false))
        assertFalse(lookup.shouldAsk("a"))
        lookup.onVisit()
        assertTrue(lookup.shouldAsk("a"))
    }

    @Test
    fun anAnswerForAnotherTrackIsRefused() {
        assertFalse(lookup.accept("a"))
        lookup.shouldAsk("b")
        assertFalse(lookup.accept("a"))
        lookup.forget()
        assertNull(lookup.key)
        assertTrue(lookup.shouldAsk("b"))
    }

    /** Forgetting one of these compiles and runs, and only costs battery. */
    @Test
    fun theScreensTellTheirLookupsWhenTheyGoOff() {
        val player = body("MusicViewModel.kt")
        assertTrue(player.contains("lyricsFeed.setVisible(showing)"))
        assertTrue(player.contains("metadataFeed.setVisible(showing)"))
        assertTrue(body("lyrics/LyricsViewModel.kt").contains("follow(showing)"))
    }

    private fun body(path: String): String {
        val relative = "src/main/java/com/svartifoss/snfell/watch/view/$path"
        return listOf(File(relative), File("wear/$relative")).first { it.isFile }.readText()
                .substringAfter("fun setShowingPosition(").substringBefore("\n    }")
    }
}
