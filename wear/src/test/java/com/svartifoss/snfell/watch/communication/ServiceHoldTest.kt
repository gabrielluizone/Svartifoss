package com.svartifoss.snfell.watch.communication

import com.svartifoss.snfell.common.PausedHoldPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ServiceHoldTest {
    @Test
    fun `open ui keeps the service fully active`() {
        assertEquals(ServiceHold.ACTIVE, resolveServiceHold(
                uiOpen = true, musicPlaying = false, hasTrack = false))
    }

    @Test
    fun `playing music keeps the service fully active with the ui closed`() {
        assertEquals(ServiceHold.ACTIVE, resolveServiceHold(
                uiOpen = false, musicPlaying = true, hasTrack = true))
    }

    /**
     * The regression this whole split exists for: screen off (so the UI has unbound) on a paused
     * track used to resolve to plain idle, which tore down the foreground notification - and with
     * it the watch-face chip and the proxy MediaSession - 30 seconds after the pause.
     */
    @Test
    fun `paused track with the ui closed holds the service instead of going idle`() {
        assertEquals(ServiceHold.PAUSED_TRACK, resolveServiceHold(
                uiOpen = false, musicPlaying = false, hasTrack = true))
    }

    @Test
    fun `no track at all is idle`() {
        assertEquals(ServiceHold.IDLE, resolveServiceHold(
                uiOpen = false, musicPlaying = false, hasTrack = false))
    }

    /** An open screen outranks idle: the user is looking at it. */
    @Test
    fun `open ui on the idle screen still counts as active`() {
        assertEquals(ServiceHold.ACTIVE, resolveServiceHold(
                uiOpen = true, musicPlaying = false, hasTrack = false))
    }

    @Test
    fun changingTheHoldWhilePausedCountsTimeAlreadySpentPaused() {
        val timer = PausedTrackTimeout()
        val paused = ServiceHold.PAUSED_TRACK
        assertNull(timer.remainingMs(paused, PausedHoldPolicy.FOREVER, 1_000))
        assertEquals(240_000L, timer.remainingMs(paused, 300_000, 61_000))
        assertEquals(0L, timer.remainingMs(paused, 300_000, 401_000))
    }

    @Test
    fun resumingResetsThePauseClockAndNoHoldUsesTheIdleTimeout() {
        val timer = PausedTrackTimeout()
        val paused = ServiceHold.PAUSED_TRACK
        assertEquals(300_000L, timer.remainingMs(paused, 300_000, 0))
        assertNull(timer.remainingMs(ServiceHold.ACTIVE, 0, 30_000))
        assertEquals(300_000L, timer.remainingMs(paused, 300_000, 31_000))
        assertEquals(timer.remainingMs(ServiceHold.IDLE, 0, 40_000),
                timer.remainingMs(paused, PausedHoldPolicy.NO_HOLD, 40_000))
    }
}
