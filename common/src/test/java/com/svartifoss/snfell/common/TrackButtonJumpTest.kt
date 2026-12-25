package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.actions.StandardActions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TrackButtonJumpTest {
    @Test
    fun `only previous and next become jumps, each in its own direction`() {
        val jump = TrackButtonJump.of(backSeconds = 10, forwardSeconds = 30)!!
        assertEquals(-10, jump.secondsFor(StandardActions.ACTION_SKIP_TO_PREV))
        assertEquals(30, jump.secondsFor(StandardActions.ACTION_SKIP_TO_NEXT))
        assertNull(jump.secondsFor(StandardActions.ACTION_PLAY_PAUSE))
        assertNull(jump.secondsFor(StandardActions.ACTION_SKIP_30_SECONDS))
        assertNull(jump.secondsFor(null))
    }

    @Test
    fun `a state that says nothing leaves the buttons changing tracks`() {
        assertNull(TrackButtonJump.of(0, 0))
    }

    /** A newer phone may send an amount this watch has no symbol for. */
    @Test
    fun `an amount without a symbol is not a jump`() {
        assertNull(TrackButtonJump.of(10, 45))
        assertNull(TrackButtonJump.of(20, 30))
        assertNull(TrackButtonJump.of(-10, 30))
    }
}
