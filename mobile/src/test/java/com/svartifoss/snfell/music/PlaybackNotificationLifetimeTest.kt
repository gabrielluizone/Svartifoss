package com.svartifoss.snfell.music

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlaybackNotificationLifetimeTest {
    @Test
    fun idleStartupAnswersEveryStartButOnlyHidesOnce() = runTest {
        val events = mutableListOf<String>()
        val lifetime = PlaybackNotificationLifetime(this, { events.add("show") }, { events.add("hide") })
        lifetime.start(playing = false)
        advanceTimeBy(2_000)
        lifetime.start(playing = false)
        lifetime.playbackChanged(false)
        advanceTimeBy(1_000)
        runCurrent()
        assertFalse(lifetime.visible)
        lifetime.playbackChanged(false)
        advanceTimeBy(10_000)
        assertEquals(listOf("show", "show", "hide"), events)
    }

    @Test
    fun pauseHidesEvenWithTheWatchConnectedAndResumeRestoresOnce() = runTest {
        val events = mutableListOf<String>()
        val lifetime = PlaybackNotificationLifetime(this, { events.add("show") }, { events.add("hide") })
        lifetime.start(playing = true)
        advanceTimeBy(60_000)
        lifetime.playbackChanged(false)
        advanceTimeBy(2_999)
        assertTrue(lifetime.visible)
        lifetime.playbackChanged(false)
        advanceTimeBy(1)
        runCurrent()
        assertFalse(lifetime.visible)
        lifetime.playbackChanged(true)
        lifetime.playbackChanged(true)
        assertTrue(lifetime.visible)
        assertEquals(listOf("show", "hide", "show"), events)
    }

    @Test
    fun trackTransitionDoesNotFlashOrLeaveAnOldTimeout() = runTest {
        val events = mutableListOf<String>()
        val lifetime = PlaybackNotificationLifetime(this, { events.add("show") }, { events.add("hide") })
        lifetime.start(playing = false)
        advanceTimeBy(600)
        lifetime.playbackChanged(true)
        lifetime.playbackChanged(false)
        advanceTimeBy(2_000)
        lifetime.playbackChanged(true)
        advanceTimeBy(10_000)
        assertEquals(listOf("show"), events)
    }

    @Test
    fun stopIgnoresLateCallbacksAndCancelsThePendingHide() = runTest {
        val events = mutableListOf<String>()
        val lifetime = PlaybackNotificationLifetime(this, { events.add("show") }, { events.add("hide") })
        lifetime.start(playing = false)
        lifetime.stop()
        advanceTimeBy(4_000)
        lifetime.playbackChanged(true)
        assertFalse(lifetime.visible)
        assertEquals(listOf("show", "hide"), events)
    }

    @Test
    fun refusedBackgroundResumeRetriesOnlyOnANewPlaybackStart() = runTest {
        var attempts = 0
        val lifetime = PlaybackNotificationLifetime(this, { ++attempts != 2 }, {})
        lifetime.start(playing = false)
        advanceTimeBy(4_000)
        repeat(10) { lifetime.playbackChanged(true) }
        assertEquals(2, attempts)
        assertFalse(lifetime.visible)
        lifetime.playbackChanged(false)
        lifetime.playbackChanged(true)
        assertTrue(lifetime.visible)
        assertEquals(3, attempts)
    }
}
