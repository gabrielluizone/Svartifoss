package com.svartifoss.snfell.watch.communication

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VisibleArtworkTest {
    @Test
    fun noReadsOffScreenAndOnlyTheLatestListIsLoadedOnReturn() = runTest {
        val reads = mutableListOf<Int>()
        val artwork = VisibleArtwork<Int>({ this }, 15_000, { reads.add(it) }, {})
        repeat(100) { artwork.submit(it) }
        runCurrent()
        assertTrue(reads.isEmpty())
        artwork.setVisible(true)
        artwork.setVisible(true)
        runCurrent()
        assertEquals(listOf(99), reads)
    }

    @Test
    fun shortSwitchReusesPicturesButLongAbsenceReleasesAndReloads() = runTest {
        val events = mutableListOf<String>()
        val artwork = VisibleArtwork<String>({ this }, 15_000, { events.add(it) }, { events.add("release") })
        artwork.setVisible(true)
        artwork.submit("list")
        runCurrent()
        artwork.setVisible(false)
        advanceTimeBy(14_999)
        artwork.setVisible(true)
        advanceTimeBy(30_000)
        assertEquals(listOf("list"), events)
        artwork.setVisible(false)
        advanceTimeBy(15_000)
        runCurrent()
        assertEquals(listOf("list", "release"), events)
        artwork.setVisible(true)
        runCurrent()
        assertEquals(listOf("list", "release", "list"), events)
    }

    @Test
    fun lateLoadsCannotRestoreObsoletePictures() = runTest {
        val results = mutableListOf<Int>()
        val artwork = VisibleArtwork<Int>({ this }, 15_000, {
            delay(2_000)
            results.add(it)
        }, {})
        artwork.setVisible(true)
        artwork.submit(1)
        advanceTimeBy(1_000)
        artwork.submit(2)
        advanceTimeBy(3_000)
        artwork.submit(3)
        advanceTimeBy(1_000)
        artwork.setVisible(false)
        advanceTimeBy(30_000)
        artwork.reset()
        artwork.setVisible(true)
        advanceTimeBy(3_000)
        assertEquals(listOf(2), results)
    }
}
