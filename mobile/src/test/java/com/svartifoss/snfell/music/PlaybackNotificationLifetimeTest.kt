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

    @Test
    fun defaultAndInvalidDurationsKeepTheThreeSecondGracePeriod() {
        for (value in listOf(null, "", "invalid", "0", "-1", "3")) {
            assertEquals(PlaybackNotificationPolicy(3_000L, false),
                    PlaybackNotificationPolicy.fromPreferences(value, false))
        }
        assertEquals(PlaybackNotificationPolicy(3_600_000L, true),
                PlaybackNotificationPolicy.fromPreferences("3600", true))
    }

    @Test
    fun alwaysSurvivesWatchDisconnectAndIgnoresACheckedCloseSwitch() = runTest {
        val events = mutableListOf<String>()
        val lifetime = PlaybackNotificationLifetime(this, { events.add("show") }, { events.add("hide") },
                { events.add("stop") }, PlaybackNotificationPolicy.fromPreferences("always", true))
        lifetime.start(playing = true)
        lifetime.watchConnectionChanged(closed = true)
        lifetime.playbackChanged(false)
        advanceTimeBy(86_400_000L)
        assertTrue(lifetime.visible)
        lifetime.stop()
        assertEquals(listOf("show", "hide"), events)
    }

    @Test
    fun explicitEditsCanBringTheNotificationBackAndCancelAnEarlierDeadline() = runTest {
        val events = mutableListOf<String>()
        val lifetime = PlaybackNotificationLifetime(this, { events.add("show") }, { events.add("hide") })
        lifetime.start(false)
        advanceTimeBy(4_000)
        lifetime.configure(PlaybackNotificationPolicy(10_000))
        assertTrue(lifetime.visible)
        advanceTimeBy(5_000)
        lifetime.configure(PlaybackNotificationPolicy(null))
        advanceTimeBy(30_000)
        lifetime.configure(PlaybackNotificationPolicy(30_000))
        advanceTimeBy(29_999)
        assertTrue(lifetime.visible)
        advanceTimeBy(1)
        runCurrent()
        assertEquals(listOf("show", "hide", "show", "hide"), events)
    }

    @Test
    fun autoCloseHonoursResumeAndCannotBePostponedByIdleUpdates() = runTest {
        val stops = mutableListOf<Boolean>()
        val lifetime = PlaybackNotificationLifetime(this, { true }, {}, { stops.add(it) },
                PlaybackNotificationPolicy(10_000, closeControls = true))
        lifetime.start(false)
        advanceTimeBy(9_999)
        lifetime.playbackChanged(true)
        advanceTimeBy(30_000)
        assertTrue(stops.isEmpty())
        lifetime.playbackChanged(false)
        advanceTimeBy(9_999)
        lifetime.playbackChanged(false)
        lifetime.configure(PlaybackNotificationPolicy(10_000, closeControls = true))
        advanceTimeBy(1)
        runCurrent()
        lifetime.playbackChanged(true)
        assertFalse(lifetime.visible)
        assertEquals(listOf(true), stops)
    }

    @Test
    fun aClosedWatchOnlyReleasesTheServiceOnceTheSelectedTimeoutHasPassed() = runTest {
        val stops = mutableListOf<Boolean>()
        val lifetime = PlaybackNotificationLifetime(this, { true }, {}, { stops.add(it) },
                PlaybackNotificationPolicy(60_000))
        lifetime.start(true)
        lifetime.watchConnectionChanged(closed = true)
        advanceTimeBy(100_000)
        lifetime.playbackChanged(false)
        advanceTimeBy(59_999)
        assertTrue(stops.isEmpty())
        assertTrue(lifetime.visible)
        advanceTimeBy(1)
        runCurrent()
        assertEquals(listOf(false), stops)
    }

    @Test
    fun reconnectBeforeTimeoutKeepsTheServiceAvailableAfterHiding() = runTest {
        val stops = mutableListOf<Boolean>()
        val lifetime = PlaybackNotificationLifetime(this, { true }, {}, { stops.add(it) })
        lifetime.start(false)
        lifetime.watchConnectionChanged(closed = true)
        lifetime.watchConnectionChanged(closed = false)
        advanceTimeBy(4_000)
        assertFalse(lifetime.visible)
        assertTrue(stops.isEmpty())
        lifetime.watchConnectionChanged(closed = true)
        assertEquals(listOf(false), stops)
    }
}
