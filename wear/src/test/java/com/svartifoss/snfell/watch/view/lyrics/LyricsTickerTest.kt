package com.svartifoss.snfell.watch.view.lyrics

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LyricsTickerTest {
    @Test
    fun anotherPlayingSampleRefreshesNowWithoutPostponingTheNextTick() = runTest {
        val ticks = mutableListOf<Long>()
        val ticker = LyricsTicker(backgroundScope) { ticks += currentTime }
        ticker.update(visible = true, synced = true, playing = true, ambient = false)
        advanceTimeBy(200)
        ticker.update(visible = true, synced = true, playing = true, ambient = false)
        advanceTimeBy(100)
        assertEquals(listOf(0L, 200L, 250L), ticks)
    }

    @Test
    fun wakingUpImmediatelyRestoresTheFastCadenceAndHidingStopsIt() = runTest {
        val ticks = mutableListOf<Long>()
        val ticker = LyricsTicker(backgroundScope) { ticks += currentTime }
        ticker.update(visible = true, synced = true, playing = true, ambient = true)
        advanceTimeBy(31_000)
        ticker.update(visible = true, synced = true, playing = true, ambient = false)
        advanceTimeBy(300)
        ticker.update(visible = false, synced = true, playing = true, ambient = false)
        advanceTimeBy(60_000)
        assertEquals(listOf(0L, 30_000L, 31_000L, 31_250L), ticks)
    }

    @Test
    fun pausedAndUntimedScreensOnlyRefreshOnDemand() = runTest {
        val ticks = mutableListOf<Long>()
        val ticker = LyricsTicker(backgroundScope) { ticks += currentTime }
        ticker.update(visible = true, synced = true, playing = false, ambient = false)
        advanceTimeBy(5_000)
        ticker.update(visible = true, synced = false, playing = true, ambient = false)
        advanceTimeBy(5_000)
        assertEquals(listOf(0L, 5_000L), ticks)
    }
}
