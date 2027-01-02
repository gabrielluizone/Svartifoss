package com.svartifoss.snfell.watch.communication

import com.svartifoss.snfell.watch.communication.VolumeHold.Companion.HOLD_MS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VolumeHoldTest {
    private val hold = VolumeHold()

    @Test
    fun aReportIsShownWhenNothingWasTouched() {
        assertEquals(0.4f, hold.reported(0.4f, 10)!!, 0f)
        assertNull(hold.rested(20))
    }

    /** The crown goes from 0.40 to 0.52 while the phone still tells how it got there. */
    @Test
    fun theBarDoesNotGoBackWhileTheCrownTurns() {
        hold.asked(0.44f, 0)
        hold.asked(0.48f, 100)
        assertNull(hold.reported(0.44f, 150))
        hold.asked(0.52f, 200)
        assertNull(hold.reported(0.44f, 260))
        assertNull(hold.reported(0.52f, 1_200))
        assertNull(hold.rested(200 + HOLD_MS))
    }

    /** The hearing-safety limit, or a speaker whose volume is fixed. */
    @Test
    fun theLevelThePhoneStayedAtIsShownInTheEnd() {
        hold.asked(0.6f, 0)
        assertNull(hold.reported(0.56f, 600))
        assertNull(hold.rested(HOLD_MS - 1))
        assertEquals(0.56f, hold.rested(HOLD_MS)!!, 0f)
        assertNull(hold.rested(HOLD_MS + 1))
        assertEquals(0.64f, hold.reported(0.64f, HOLD_MS + 2)!!, 0f)
    }

    /** What was waiting answered an earlier turn. */
    @Test
    fun aNewTurnForgetsWhatWasWaiting() {
        hold.asked(0.6f, 0)
        hold.reported(0.56f, 600)
        hold.asked(0.64f, 700)
        assertNull(hold.rested(HOLD_MS))
        assertNull(hold.rested(700 + HOLD_MS))
    }

    /** A level sent as a fraction and read back from the phone's own division. */
    @Test
    fun theSameLevelIsRecognisedThroughItsRounding() {
        hold.asked(7 / 15f, 0)
        hold.reported((7 / 15.0).toFloat() + 0.0001f, 400)
        assertNull(hold.rested(HOLD_MS))
    }
}
