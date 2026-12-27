package com.svartifoss.snfell.music

import com.svartifoss.snfell.common.LyricsLookupKey
import com.svartifoss.snfell.common.LyricsStatus
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsCacheTest {
    private val cache = LyricsCache(capacity = 2)
    private val key = LyricsLookupKey.fromMillis("a|b", "c", 1000)
    private val other = LyricsLookupKey.fromMillis("a", "b|c", 1000)
    private val answer = LyricsAnswer(LyricsStatus.NONE)

    @Test
    fun simultaneousRequestsShareOneLookupAndLeaveOtherTracksFree() = runTest {
        val result = CompletableDeferred<LyricsAnswer>()
        val first = async(start = CoroutineStart.UNDISPATCHED) {
            cache.getOrLoad(key) { result.await() }
        }
        val retry = async(start = CoroutineStart.UNDISPATCHED) {
            val same = LyricsLookupKey.fromMillis("a|b", "c", 1999)
            cache.getOrLoad(same) { error("duplicate lookup") }
        }
        val independent = LyricsAnswer(LyricsStatus.PLAIN, plain = "x")
        assertSame(independent, cache.getOrLoad(other) { independent })
        result.complete(answer)
        assertSame(answer, first.await())
        assertSame(answer, retry.await())
        assertSame(answer, cache.getOrLoad(key) { error("not cached") })
    }

    @Test
    fun aCancelledWaiterDoesNotCancelTheFirstLookup() = runTest {
        val result = CompletableDeferred<LyricsAnswer>()
        val first = async(start = CoroutineStart.UNDISPATCHED) { cache.getOrLoad(key) { result.await() } }
        val waiter = launch(start = CoroutineStart.UNDISPATCHED) {
            cache.getOrLoad(key) { error("unexpected retry") }
        }
        waiter.cancelAndJoin()
        result.complete(answer)
        assertSame(answer, first.await())
    }

    @Test
    fun aLiveWaiterTakesOverIfTheFirstCallerLeaves() = runTest {
        val first = launch(start = CoroutineStart.UNDISPATCHED) {
            cache.getOrLoad(key) { awaitCancellation() }
        }
        val waiter = async(start = CoroutineStart.UNDISPATCHED) {
            cache.getOrLoad(key) { answer }
        }
        first.cancelAndJoin()
        assertSame(answer, waiter.await())
    }

    @Test
    fun failuresAreSharedWithCurrentWaitersOnly() = runTest {
        val result = CompletableDeferred<LyricsAnswer>()
        val first = async(start = CoroutineStart.UNDISPATCHED) { cache.getOrLoad(key) { result.await() } }
        val waiter = async(start = CoroutineStart.UNDISPATCHED) {
            cache.getOrLoad(key) { error("unexpected retry") }
        }
        result.complete(LyricsAnswer(LyricsStatus.FAILED))
        assertEquals(LyricsStatus.FAILED, first.await().status)
        assertSame(first.await(), waiter.await())
        val error = runCatching { cache.getOrLoad(key) { error("offline") } }.exceptionOrNull()
        assertTrue(error is IllegalStateException)
        assertSame(answer, cache.getOrLoad(key) { answer })
    }

    @Test
    fun completedAnswersAreEvictedInOrderOfLastUse() = runTest {
        cache.getOrLoad(key) { answer }
        cache.getOrLoad(other) { answer }
        cache.getOrLoad(key) { error("should be held") }
        cache.getOrLoad(key.copy(durationSec = 2)) { answer }
        assertSame(answer, cache.getOrLoad(key) { error("evicted the most recent entry") })
        val newAnswer = LyricsAnswer(LyricsStatus.NONE)
        assertSame(newAnswer, cache.getOrLoad(other) { newAnswer })
    }
}
