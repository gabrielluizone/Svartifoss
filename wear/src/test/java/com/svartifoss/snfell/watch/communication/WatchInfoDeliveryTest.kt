package com.svartifoss.snfell.watch.communication

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchInfoDeliveryTest {
    @Test
    fun aGestureChangeWaitsForThePlayerReportEvenIfThePlayerClosesDuringItsPut() = runTest {
        val delivery = WatchInfoDelivery()
        val sent = mutableListOf<String>()
        val finish = CompletableDeferred<Unit>()
        val player = launch(start = CoroutineStart.UNDISPATCHED) {
            delivery.send({ "player" }) {
                finish.await()
                sent += it
            }
        }
        player.cancel()
        val gesture = launch(start = CoroutineStart.UNDISPATCHED) {
            delivery.send({ "gesture" }) { sent += it }
        }
        assertTrue(sent.isEmpty())
        finish.complete(Unit)
        player.join()
        gesture.join()
        assertEquals(listOf("player", "gesture"), sent)
    }

    @Test
    fun cancellationWhileRenderingAnIconSkipsTheObsoleteReport() = runTest {
        val delivery = WatchInfoDelivery()
        val sent = mutableListOf<String>()
        val rendered = CompletableDeferred<String>()
        val player = launch(start = CoroutineStart.UNDISPATCHED) {
            delivery.send({ withContext(NonCancellable) { rendered.await() } }) { sent += it }
        }
        player.cancel()
        rendered.complete("cancelled")
        player.join()
        delivery.send({ "current" }) { sent += it }
        assertEquals(listOf("current"), sent)
    }

    @Test
    fun aFailedPutDoesNotBlockTheNextReport() = runTest {
        val delivery = WatchInfoDelivery()
        val sent = mutableListOf<String>()
        val failed = runCatching { delivery.send({ "old" }) { error("put failed") } }
        assertTrue(failed.isFailure)
        delivery.send({ "retry" }) { sent += it }
        assertEquals(listOf("retry"), sent)
    }
}
