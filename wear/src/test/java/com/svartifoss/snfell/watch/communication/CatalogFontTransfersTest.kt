package com.svartifoss.snfell.watch.communication

import com.svartifoss.snfell.common.CatalogFontContract
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class CatalogFontTransfersTest {
    @Test
    fun liveAndStoredCopiesOpenOneAssetForTheSameFamily() = runTest {
        val held = mutableSetOf<String>()
        val transfers = CatalogFontTransfers(held::contains)
        val finish = CompletableDeferred<Unit>()
        val live = launch(start = CoroutineStart.UNDISPATCHED) {
            transfers.receive("a") {
                finish.await()
                held += "a"
            }
        }
        val stored = launch(start = CoroutineStart.UNDISPATCHED) {
            transfers.receive("a") { error("opened the same font twice") }
        }
        finish.complete(Unit)
        live.join()
        stored.join()
        transfers.receive("b") { held += "b" }
        assertEquals(setOf("a", "b"), held)
    }

    @Test
    fun aMissingFileCanBeReadAgainAfterAnUnsuccessfulDownload() = runTest {
        val transfers = CatalogFontTransfers { false }
        var reads = 0
        repeat(2) { transfers.receive("a") { reads++ } }
        assertEquals(2, reads)
    }

    @Test
    fun aRequestThatNeverLeftTheWatchCanBeMadeAgainAtOnce() = runTest {
        val asks = CatalogFontAsks(pauseMs = 60_000L)
        val sent = mutableListOf<List<String>>()
        assertEquals(emptyList<String>(), asks.ask(listOf("a", "b"), now = 1_000L) { false })
        assertEquals(listOf("a", "b"), asks.ask(listOf("a", "b"), now = 1_100L) { sent.add(it) })
        // On its way now, so only a family that was not asked for yet goes out.
        assertEquals(listOf("c"), asks.ask(listOf("a", "c"), now = 2_000L) { sent.add(it) })
        assertEquals(emptyList<String>(), asks.ask(listOf("a"), now = 61_100L) { sent.add(it) })
        assertEquals(listOf("a"), asks.ask(listOf("a"), now = 61_101L) { sent.add(it) })
        assertEquals(listOf(listOf("a", "b"), listOf("c"), listOf("a")), sent)
    }

    @Test
    fun oneRequestNamesNoMoreFamiliesThanThePhoneReads() = runTest {
        val missing = List(CatalogFontContract.MAX_PER_REQUEST + 2) { "font$it" }
        val asks = CatalogFontAsks(pauseMs = 60_000L)
        assertEquals(missing.take(CatalogFontContract.MAX_PER_REQUEST), asks.ask(missing, 0L) { true })
        assertEquals(missing.drop(CatalogFontContract.MAX_PER_REQUEST), asks.ask(missing, 1L) { true })
    }
}
