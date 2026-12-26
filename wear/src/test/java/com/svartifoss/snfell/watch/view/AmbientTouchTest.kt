package com.svartifoss.snfell.watch.view

import android.view.MotionEvent
import com.svartifoss.snfell.watch.view.AmbientTouch.Verdict
import org.junit.Assert.assertEquals
import org.junit.Test

class AmbientTouchTest {

    private val touch = AmbientTouch(slopPx = 16f, tapMs = 500)

    private fun send(
            action: Int,
            time: Long,
            x: Float = 100f,
            y: Float = 100f,
            downTime: Long = 1_000,
            ambient: Boolean = true,
            leftAmbientAt: Long = 0
    ) = touch.onEvent(action, x, y, downTime, time, ambient, leftAmbientAt)

    @Test
    fun `an ordinary touch is none of its business`() {
        assertEquals(Verdict.PASS, send(MotionEvent.ACTION_DOWN, 1_000, ambient = false))
        assertEquals(Verdict.PASS, send(MotionEvent.ACTION_MOVE, 1_020, ambient = false))
        assertEquals(Verdict.PASS, send(MotionEvent.ACTION_UP, 1_050, ambient = false))
    }

    @Test
    fun `a tap on the always-on screen is kept back and reported once`() {
        assertEquals(Verdict.SWALLOW, send(MotionEvent.ACTION_DOWN, 1_000))
        assertEquals(Verdict.TAP, send(MotionEvent.ACTION_UP, 1_080))
        // The next one is judged on its own.
        assertEquals(Verdict.PASS,
                send(MotionEvent.ACTION_DOWN, 2_000, downTime = 2_000, ambient = false,
                        leftAmbientAt = 1_060))
    }

    /** The screen comes back while the finger is still down, so the flag changes on the way. */
    @Test
    fun `the end of the touch stays with it after the screen has come back`() {
        assertEquals(Verdict.SWALLOW, send(MotionEvent.ACTION_DOWN, 1_000))
        assertEquals(Verdict.SWALLOW,
                send(MotionEvent.ACTION_MOVE, 1_030, x = 104f, ambient = false, leftAmbientAt = 1_025))
        assertEquals(Verdict.TAP,
                send(MotionEvent.ACTION_UP, 1_090, ambient = false, leftAmbientAt = 1_025))
    }

    /** The app can hear that the screen is back before it is given the touch that did it. */
    @Test
    fun `a finger that was down before the screen came back is the one that woke it`() {
        assertEquals(Verdict.SWALLOW,
                send(MotionEvent.ACTION_DOWN, 1_000, ambient = false, leftAmbientAt = 1_040))
        assertEquals(Verdict.PASS,
                send(MotionEvent.ACTION_DOWN, 1_200, downTime = 1_200, ambient = false,
                        leftAmbientAt = 1_040))
    }

    @Test
    fun `a swipe, a press and a second finger only wake the watch`() {
        send(MotionEvent.ACTION_DOWN, 1_000)
        send(MotionEvent.ACTION_MOVE, 1_040, x = 140f)
        // Coming back to where it started does not turn it into a tap again.
        send(MotionEvent.ACTION_MOVE, 1_060, x = 100f)
        assertEquals("swipe", Verdict.SWALLOW, send(MotionEvent.ACTION_UP, 1_080))

        send(MotionEvent.ACTION_DOWN, 1_000)
        assertEquals("press", Verdict.SWALLOW, send(MotionEvent.ACTION_UP, 1_700))

        send(MotionEvent.ACTION_DOWN, 1_000)
        send(MotionEvent.ACTION_POINTER_DOWN, 1_020)
        assertEquals("two fingers", Verdict.SWALLOW, send(MotionEvent.ACTION_UP, 1_080))
    }

    @Test
    fun `a cancelled touch leaves nothing behind`() {
        send(MotionEvent.ACTION_DOWN, 1_000)
        assertEquals(Verdict.SWALLOW, send(MotionEvent.ACTION_CANCEL, 1_050))
        assertEquals(Verdict.PASS,
                send(MotionEvent.ACTION_DOWN, 3_000, downTime = 3_000, ambient = false))
    }
}
