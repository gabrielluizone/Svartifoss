package com.svartifoss.snfell.watch.view.lyrics

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LyricsRequestTest {
    @Test
    fun anAnswerDuringTheRetryDoesNotTurnCancellationIntoAnError() = runTest {
        var failures = 0
        var sends = 0
        val request = LyricsRequest(this) { failures++ }
        request.start {
            if (++sends == 2) awaitCancellation()
        }
        advanceTimeBy(7_000)
        runCurrent()
        assertEquals(2, sends)
        request.cancel()
        advanceUntilIdle()
        assertEquals(0, failures)
    }

    @Test
    fun theDeadlineAlsoCoversSuspendedSends() = runTest {
        val sent = mutableListOf<Long>()
        val failed = mutableListOf<Long>()
        LyricsRequest(this) { failed += currentTime }.start {
            sent += currentTime
            awaitCancellation()
        }
        advanceUntilIdle()
        assertEquals(listOf(0L, 7_000L), sent)
        assertEquals(listOf(25_000L), failed)
    }

    @Test
    fun skippingAndHidingCancelTheOriginalSendAndItsRetry() = runTest {
        var failures = 0
        val sent = mutableListOf<String>()
        val request = LyricsRequest(this) { failures++ }
        request.start {
            sent += "first"
            awaitCancellation()
        }
        runCurrent()
        request.start { sent += "second" }
        runCurrent()
        request.cancel()
        advanceUntilIdle()
        assertEquals(listOf("first", "second"), sent)
        assertEquals(0, failures)
    }

    @Test
    fun aRealSendErrorFailsImmediatelyAndOnlyOnce() = runTest {
        val failures = mutableListOf<Long>()
        LyricsRequest(this) { failures += currentTime }.start { error("offline") }
        advanceUntilIdle()
        assertEquals(listOf(0L), failures)
    }
}
