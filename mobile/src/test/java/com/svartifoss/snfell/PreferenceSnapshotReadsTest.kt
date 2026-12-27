package com.svartifoss.snfell

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PreferenceSnapshotReadsTest {
    private var settings = 0
    private var reads = 0
    private val published = mutableListOf<Int>()

    /** Set to hold back the next read after it has seen the settings, until it is completed. */
    private var held: CompletableDeferred<Unit>? = null

    /** The app's scope runs a coroutine in place until it first suspends, like Main.immediate. */
    private fun TestScope.snapshots() = PreferenceSnapshotReads(
            CoroutineScope(backgroundScope.coroutineContext + Job() + UnconfinedTestDispatcher(testScheduler))) {
        reads++
        val seen = settings
        held?.also { held = null }?.await()
        seen
    }

    private fun PreferenceSnapshotReads<Int>.edit(value: Int) {
        settings = value
        request(DEBOUNCE_MS) { published += it }
    }

    @Test
    fun `edits made close together are read once`() = runTest {
        val snapshots = snapshots()
        for (value in 1..10) {
            snapshots.edit(value)
            advanceTimeBy(10L)
        }
        advanceTimeBy(DEBOUNCE_MS)
        assertEquals(1, reads)
        assertEquals(listOf(10), published)
    }

    /** The read at the start of the app does not wait, so it is under way when request returns. */
    @Test
    fun `an edit made while the settings are being read gets a read of its own`() = runTest {
        val snapshots = snapshots()
        val slow = CompletableDeferred<Unit>().also { held = it }
        settings = 1
        snapshots.request(0L) { published += it }
        assertEquals(1, reads)

        snapshots.edit(2)
        advanceTimeBy(10 * DEBOUNCE_MS)
        assertEquals("the later read must not overtake the first", emptyList<Int>(), published)

        slow.complete(Unit)
        runCurrent()
        assertEquals(listOf(1, 2), published)
    }

    @Test
    fun `a read that waits its turn answers every edit made until it begins`() = runTest {
        val snapshots = snapshots()
        val slow = CompletableDeferred<Unit>().also { held = it }
        settings = 1
        snapshots.request(0L) { published += it }
        for (value in 2..6) {
            snapshots.edit(value)
            advanceTimeBy(2 * DEBOUNCE_MS)
        }
        slow.complete(Unit)
        advanceTimeBy(2 * DEBOUNCE_MS)
        assertEquals(2, reads)
        assertEquals(listOf(1, 6), published)
    }

    @Test
    fun `closing the screen that asked for a refresh does not take an edit with it`() = runTest {
        val snapshots = snapshots()
        snapshots.edit(1)
        held = CompletableDeferred()
        val refresh = launch { snapshots.readNow { published += it } }
        runCurrent()
        refresh.cancel()
        assertEquals(emptyList<Int>(), published)

        advanceTimeBy(2 * DEBOUNCE_MS)
        assertEquals(listOf(1), published)
    }

    @Test
    fun `one snapshot is handed over before the next one is read`() = runTest {
        val log = mutableListOf<String>()
        val snapshots = PreferenceSnapshotReads(backgroundScope) {
            log += "read $settings"
            settings++
        }
        repeat(3) { launch { snapshots.readNow { log += "publish $it" } } }
        runCurrent()
        assertEquals(listOf("read 0", "publish 0", "read 1", "publish 1", "read 2", "publish 2"), log)
    }

    private companion object {
        const val DEBOUNCE_MS = 120L
    }
}
