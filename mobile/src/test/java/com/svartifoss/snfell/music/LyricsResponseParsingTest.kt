package com.svartifoss.snfell.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsResponseParsingTest {
    @Test
    fun invalidTimingCannotOutrankAValidSearchResult() {
        val results = LyricsFetcher.parseArray("""[
            {"duration":100,"plainLyrics":"x","syncedLyrics":"x [00:01]"},
            {"duration":102,"syncedLyrics":"[00:01]y"}
        ]""")
        assertNull(results.first().synced)
        assertEquals("x", results.first().plain)
        assertEquals(102L, LyricsFetcher.pickBest(results, 100)?.durationSec)
    }

    @Test
    fun nullAndNonTextFieldsAreNotDisplayedAsLyrics() {
        val response = LyricsFetcher.parseExact("""{"plainLyrics":null,"syncedLyrics":null}""")
        assertNull(response.plain)
        assertNull(response.synced)
        assertNull(LyricsFetcher.parseExact("""{"plainLyrics":false}""").plain)
    }

    @Test
    fun onlyASuccessfulEmptySearchMeansNoMatches() {
        assertTrue(LyricsFetcher.parseArray("[]").isEmpty())
        for (bad in listOf("[", "[null]", "bad response")) {
            val failure = runCatching { LyricsFetcher.parseArray(bad) }.exceptionOrNull()
            assertTrue(failure is LyricsFetcher.LookupFailed)
        }
        val failure = runCatching { LyricsFetcher.parseExact("{") }.exceptionOrNull()
        assertTrue(failure is LyricsFetcher.LookupFailed)
    }
}
