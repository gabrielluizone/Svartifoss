package com.svartifoss.snfell.watch.view.queue

import com.svartifoss.snfell.common.QueuePaging
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QueuePageRequestTest {
    @Test
    fun anArtworkRefreshAndRepeatedTapsDoNotTriggerAnExtraPage() = runTest {
        val loading = mutableListOf<Boolean>()
        val requests = mutableListOf<Int>()
        val page = QueuePageRequest(this, loading::add)
        page.start(26) { requests.add(it) }
        runCurrent()
        page.onList(26, hasMore = true)
        page.start(26) { requests.add(it) }
        runCurrent()
        assertEquals(listOf(46), requests)
        assertEquals(listOf(true), loading)
        page.onList(46, hasMore = true)
        assertEquals(listOf(true, false), loading)
    }

    @Test
    fun aPreviousTimeoutCannotReleaseTheNextRequest() = runTest {
        val events = mutableListOf<Pair<Long, Boolean>>()
        val page = QueuePageRequest(this) { events += currentTime to it }
        page.start(20) { true }
        advanceTimeBy(5_000)
        page.onList(40, hasMore = true)
        page.start(40) { awaitCancellation() }
        advanceUntilIdle()
        assertEquals(listOf(0L to true, 5_000L to false, 5_000L to true, 17_000L to false), events)
    }

    @Test
    fun aLateFailedSendCannotEndTheNextRequest() = runTest {
        val finish = CompletableDeferred<Boolean>()
        val loading = mutableListOf<Boolean>()
        val page = QueuePageRequest(this, loading::add)
        page.start(20) { withContext(NonCancellable) { finish.await() } }
        runCurrent()
        page.onList(40, hasMore = true)
        page.start(40) { true }
        finish.complete(false)
        runCurrent()
        assertEquals(listOf(true, false, true), loading)
        page.onList(43, hasMore = false)
        assertEquals(listOf(true, false, true, false), loading)
    }

    @Test
    fun failedRequestsAllowImmediateRetryAndTheMaximumIsRespected() = runTest {
        val requests = mutableListOf<Int>()
        val page = QueuePageRequest(this) {}
        repeat(2) {
            page.start(190) { limit ->
                requests += limit
                false
            }
            runCurrent()
        }
        page.start(QueuePaging.MAX_ENTRIES) { error("already full") }
        assertEquals(listOf(200, 200), requests)
        assertEquals(0L, currentTime)
    }
}
