package com.svartifoss.snfell.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AodTapTest {

    /** Wear OS 5 hands the app the tap that wakes the screen, and somebody who only wants to see the
     *  time must not pause the music with it. */
    @Test
    fun `left alone the buttons work from Wear OS 6`() {
        assertEquals(AodTap.WAKE, AodTap.AUTOMATIC.on(33))
        assertEquals(AodTap.WAKE, AodTap.AUTOMATIC.on(34))
        assertEquals(AodTap.WAKE, AodTap.AUTOMATIC.on(35))
        assertEquals(AodTap.BUTTONS, AodTap.AUTOMATIC.on(36))
        assertEquals(AodTap.BUTTONS, AodTap.AUTOMATIC.on(40))
    }

    @Test
    fun `a choice holds on every watch`() {
        (AodTap.entries - AodTap.AUTOMATIC).forEach { choice ->
            (30..40).forEach { api -> assertEquals(choice, choice.on(api)) }
        }
    }

    @Test
    fun `an unknown value is the automatic one`() {
        AodTap.entries.forEach { assertEquals(it, AodTap.fromPref(it.token)) }
        listOf(null, "", "true").forEach { assertEquals(AodTap.AUTOMATIC, AodTap.fromPref(it)) }
        assertEquals(AodTap.AUTOMATIC.token, MiscPreferences.WEAR_AOD_TAP.defaultValue)
    }

    @Test
    fun `a watch that works while it is dimmed gives the app the tap`() {
        (26..40).filter(WearPlatform::worksWhileDimmed).forEach {
            assertTrue("$it", WearPlatform.deliversWakingTouch(it))
        }
        assertFalse(WearPlatform.worksWhileDimmed(35))
    }
}
