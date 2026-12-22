package com.svartifoss.snfell.setup

import com.svartifoss.snfell.setup.SetupCheck.Status
import com.svartifoss.snfell.setup.SetupCheck.Step
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SetupCheckTest {
    private val finished = SetupCheck.Input(
            accessGranted = true, accessTried = true, mayBeRestricted = true,
            watch = WatchLink.READY, notificationsAllowed = true,
            playing = true, watchScreenOpen = true)

    private fun SetupCheck.Input.status(step: Step): Status? =
            SetupCheck.steps(this).toMap()[step]

    @Test
    fun `it is complete once the song is on the watch, with notifications or without`() {
        assertTrue(SetupCheck.complete(SetupCheck.steps(finished)))
        assertTrue(SetupCheck.complete(SetupCheck.steps(finished.copy(notificationsAllowed = false))))
        assertFalse(SetupCheck.complete(SetupCheck.steps(finished.copy(watchScreenOpen = false))))
        assertFalse(SetupCheck.complete(SetupCheck.steps(finished.copy(accessGranted = false))))
    }

    /** The restriction is explained to who ran into it, not to everybody who opens the screen. */
    @Test
    fun `the restricted setting is mentioned only after a failed try in a build it applies to`() {
        val off = finished.copy(accessGranted = false, accessTried = false)
        assertEquals(Status.ACCESS_MISSING, off.status(Step.ACCESS))
        assertEquals(Status.ACCESS_RESTRICTED, off.copy(accessTried = true).status(Step.ACCESS))
        assertEquals(Status.ACCESS_MISSING,
                off.copy(accessTried = true, mayBeRestricted = false).status(Step.ACCESS))
    }

    @Test
    fun `music is not asked for while an earlier step is missing`() {
        assertEquals(Status.MUSIC_NOT_YET, finished.copy(accessGranted = false).status(Step.MUSIC))
        assertEquals(Status.MUSIC_NOT_YET, finished.copy(watch = WatchLink.AWAY).status(Step.MUSIC))
        assertEquals(Status.MUSIC_NOTHING_PLAYING, finished.copy(playing = false).status(Step.MUSIC))
        assertEquals(Status.MUSIC_PLAYING, finished.copy(watchScreenOpen = false).status(Step.MUSIC))
    }

    @Test
    fun `an Android that never asks about notifications has no step for them`() {
        assertEquals(null, finished.copy(notificationsAllowed = null).status(Step.NOTIFICATIONS))
    }

    @Test
    fun `the connected watch decides, not one left in a drawer`() {
        assertEquals(WatchLink.READY, WatchLink.of(1, 1, 1))
        assertEquals(WatchLink.NO_APP, WatchLink.of(1, 0, 0))
        assertEquals(WatchLink.NO_APP, WatchLink.of(1, 1, 0))
        assertEquals(WatchLink.AWAY, WatchLink.of(0, 1, 0))
        assertEquals(WatchLink.NO_WATCH, WatchLink.of(0, 0, 0))
    }
}
