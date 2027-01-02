package com.svartifoss.snfell.watch.view.face

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** A tap on the always-on screen does what the button it was aimed at says, or nothing. */
class AmbientControlsTest {
    private val controls = AmbientControls().apply {
        put(AmbientControl.Previous, Rect(30f, 185f, 90f, 245f))
        put(AmbientControl.PlayPause, Rect(150f, 150f, 290f, 290f))
        put(AmbientControl.Next, Rect(350f, 185f, 410f, 245f))
    }

    private fun at(x: Float, y: Float, movedX: Float = 0f, movedY: Float = 0f) =
            AmbientControls.at(controls.places(movedX, movedY), x, y, finger = 96f)

    @Test
    fun `the button under the finger has the tap`() {
        assertEquals(AmbientControl.Previous, at(60f, 215f))
        assertEquals(AmbientControl.PlayPause, at(220f, 220f))
        assertEquals(AmbientControl.Next, at(380f, 200f))
    }

    @Test
    fun `a small button answers to a whole finger and a large one to itself`() {
        assertEquals(AmbientControl.Previous, at(20f, 172f))
        assertNull(at(60f, 120f))
        assertNull(at(220f, 300f))
        assertNull("the corner of the screen", at(10f, 10f))
    }

    /** The screen moves a little while it is dimmed, to spare the panel, and its buttons with it. */
    @Test
    fun `the buttons are where the screen was moved to`() {
        assertNull(at(112f, 215f))
        assertEquals(AmbientControl.Previous, at(112f, 215f, movedX = 10f))
    }

    @Test
    fun `between two the nearer one has it`() {
        controls.put(AmbientControl.Mini(1), Rect(160f, 360f, 210f, 410f))
        controls.put(AmbientControl.Mini(2), Rect(220f, 360f, 270f, 410f))
        assertEquals(AmbientControl.Mini(1), at(213f, 380f))
        assertEquals(AmbientControl.Mini(2), at(217f, 380f))
    }

    @Test
    fun `a button that is gone takes no taps`() {
        controls.remove(AmbientControl.Next)
        assertNull(at(380f, 215f))
    }
}
