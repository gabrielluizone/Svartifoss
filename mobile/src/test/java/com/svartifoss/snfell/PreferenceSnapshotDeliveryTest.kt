package com.svartifoss.snfell

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PreferenceSnapshotDeliveryTest {
    @Test
    fun `concurrent transports share one watch lookup and retry checks again`() = runTest {
        val ready = CompletableDeferred<Unit>()
        var queries = 0
        var supported = false
        val publication = WatchPreferenceSyncCoordinator.Publication(1L, emptyMap()) {
            queries++
            ready.await()
            supported
        }
        val message = async { publication.useCompact() }
        val data = async { publication.useCompact() }
        runCurrent()
        assertEquals(1, queries)
        ready.complete(Unit)
        assertEquals(false, message.await())
        assertEquals(false, data.await())
        assertEquals(1, queries)

        supported = true
        publication.resetFormatForRetry()
        assertEquals(true, publication.useCompact())
        assertEquals(2, queries)
    }

    @Test
    fun `a slow watch lookup does not block the next publication`() = runTest {
        val first = CompletableDeferred<Boolean>()
        val old = WatchPreferenceSyncCoordinator.Publication(1L, emptyMap()) { first.await() }
        val latest = WatchPreferenceSyncCoordinator.Publication(2L, emptyMap()) { true }
        val pending = async { old.useCompact() }
        runCurrent()
        assertEquals(true, latest.useCompact())
        first.complete(false)
        assertEquals(false, pending.await())
    }

    @Test
    fun `a retry does not wait for a lookup that is still running`() = runTest {
        val answer = CompletableDeferred<Boolean>()
        val publication = WatchPreferenceSyncCoordinator.Publication(1L, emptyMap()) { answer.await() }
        val lookup = async { publication.useCompact() }
        runCurrent()

        var handedOver = false
        val retry = launch(start = CoroutineStart.UNDISPATCHED) {
            publication.resetFormatForRetry()
            handedOver = true
        }
        assertEquals("a newer publication could slip in here", true, handedOver)

        answer.complete(true)
        assertEquals(true, lookup.await())
        retry.join()
    }

    @Test
    fun `slow durable write keeps only final theme while messages continue`() = runTest {
        val firstPut = CompletableDeferred<Unit>()
        val messages = mutableListOf<Int>()
        val puts = mutableListOf<Int>()
        val delivery = PreferenceSnapshotDelivery<Int>(backgroundScope,
                sendMessage = { messages += it },
                putData = {
                    puts += it
                    if (it == 1) firstPut.await()
                })

        delivery.offer(1)
        runCurrent()
        for (theme in 2..5) {
            delivery.offer(theme)
            runCurrent()
        }
        assertEquals((1..5).toList(), messages)
        assertEquals(listOf(1), puts)

        firstPut.complete(Unit)
        runCurrent()
        assertEquals(listOf(1, 5), puts)
    }

    @Test
    fun `slow message keeps only final theme without delaying durability`() = runTest {
        val firstMessage = CompletableDeferred<Unit>()
        val messages = mutableListOf<Int>()
        val puts = mutableListOf<Int>()
        val delivery = PreferenceSnapshotDelivery<Int>(backgroundScope,
                sendMessage = {
                    messages += it
                    if (it == 1) firstMessage.await()
                },
                putData = { puts += it })

        delivery.offer(1)
        runCurrent()
        for (theme in 2..5) {
            delivery.offer(theme)
            runCurrent()
        }
        assertEquals(listOf(1), messages)
        assertEquals((1..5).toList(), puts)

        firstMessage.complete(Unit)
        runCurrent()
        assertEquals(listOf(1, 5), messages)
    }

    @Test
    fun `retrying durability does not resend immediate message`() = runTest {
        val messages = mutableListOf<Int>()
        val puts = mutableListOf<Int>()
        val delivery = PreferenceSnapshotDelivery<Int>(backgroundScope,
                sendMessage = { messages += it }, putData = { puts += it })
        delivery.offer(5)
        runCurrent()
        delivery.retryData(5)
        runCurrent()

        assertEquals(listOf(5), messages)
        assertEquals(listOf(5, 5), puts)
    }

    @Test
    fun `stopping drops pending snapshots but lets started put finish`() = runTest {
        val firstPut = CompletableDeferred<Unit>()
        val finished = mutableListOf<Int>()
        val delivery = PreferenceSnapshotDelivery<Int>(backgroundScope,
                sendMessage = {}, putData = {
                    firstPut.await()
                    finished += it
                })
        delivery.offer(1)
        runCurrent()
        delivery.offer(2)
        delivery.stop()
        firstPut.complete(Unit)
        runCurrent()
        assertEquals(listOf(1), finished)
    }
}
