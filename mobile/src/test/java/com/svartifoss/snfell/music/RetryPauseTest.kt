package com.svartifoss.snfell.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RetryPauseTest {
    private val pause = RetryPause(firstMs = 1_000L, longestMs = 60_000L)

    /** When a player that reports every second gets a try, over [seconds] of the same track. */
    private fun tries(seconds: Int, address: String = "cover"): List<Int> =
            (0 until seconds).filter { pause.mayTry(address, 5_000L + it * 1_000L) }

    @Test
    fun aCoverThatNeverArrivesIsAskedForLessAndLessOften() {
        assertEquals(listOf(0, 1, 3, 7, 15, 31, 63, 123, 183), tries(seconds = 240))
    }

    /** The second report of a track comes about a second after the first, and may be the last. */
    @Test
    fun aConnectionThatWasGoneForAMomentIsTriedAgainOnTheNextReport() {
        assertTrue(pause.mayTry("cover", 0L))
        assertFalse(pause.mayTry("cover", 400L))
        assertTrue(pause.mayTry("cover", 1_000L))
    }

    @Test
    fun theNextTrackDoesNotWaitForThePreviousOne() {
        tries(seconds = 60, address = "first")
        assertEquals(listOf(0, 1, 3, 7), tries(seconds = 10, address = "second"))
    }
}
