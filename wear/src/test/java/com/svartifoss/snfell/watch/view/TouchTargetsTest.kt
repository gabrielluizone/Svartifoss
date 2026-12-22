package com.svartifoss.snfell.watch.view

import com.svartifoss.snfell.watch.view.TouchTargets.Spot
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TouchTargetsTest {
    private val minimum = TouchTargets.MIN_DP

    /** The standard pill, touched [dx] and [dy] from its middle. */
    private fun pill(dx: Float, dy: Float) = Spot(dx, dy, width = 46f, height = 38f)

    @Test
    fun aTouchJustOutsideAPillIsStillThePills() {
        assertTrue(TouchTargets.contains(pill(0f, -23f), minimum))
        assertTrue(TouchTargets.contains(pill(23.5f, 0f), minimum))
        assertFalse(TouchTargets.contains(pill(0f, -25f), minimum))
        assertFalse(TouchTargets.contains(pill(25f, 0f), minimum))
    }

    @Test
    fun aButtonThatIsLargeEnoughDoesNotGrow() {
        val wide = Spot(dx = 42f, dy = 0f, width = 86f, height = 50f)
        assertTrue(TouchTargets.contains(wide, minimum))
        assertFalse(TouchTargets.contains(wide.copy(dx = 44f), minimum))
        assertFalse(TouchTargets.contains(wide.copy(dx = 0f, dy = 26f), minimum))
    }

    @Test
    fun aTouchBetweenTwoPillsGoesToTheCloserOne() {
        // Two 36dp buttons with 10dp between them, whose grown targets overlap by 2dp.
        fun between(fromLeft: Float) = listOf(
                Spot(18f + fromLeft, 0f, 36f, 30f), Spot(fromLeft - 28f, 0f, 36f, 30f))
        assertEquals(0, TouchTargets.nearest(between(4.5f), minimum))
        assertEquals(1, TouchTargets.nearest(between(5.5f), minimum))
    }

    @Test
    fun nothingNearbyAndButtonsThatCannotBeMeasuredAreNoTarget() {
        assertNull(TouchTargets.nearest(emptyList(), minimum))
        assertNull(TouchTargets.nearest(listOf(null, pill(0f, -40f)), minimum))
        assertEquals(1, TouchTargets.nearest(listOf(null, pill(0f, -20f)), minimum))
    }

    /**
     * Above the quadrants, or a near miss would still run theirs. Below the centre zone and the
     * face, or the extra room would come out of the face's own previous, play and next.
     */
    @Test
    fun theTouchAreaSitsBetweenTheQuadrantsAndEveryOtherControl() {
        val layout = listOf(File("src/main/res/layout/activity_main.xml"),
                File("wear/src/main/res/layout/activity_main.xml")).first(File::isFile).readText()
        fun position(id: String) = layout.indexOf("android:id=\"@+id/$id\"").also {
            assertTrue("activity_main.xml no longer declares $id", it >= 0)
        }
        val area = position("mini_button_touch_area")
        assertTrue(position("four_way_touch") < area)
        for (above in listOf("center_tap_zone", "expressive_face_gesture_host", "screen_buttons_gesture_host")) {
            assertTrue("$above has to be above the touch area", area < position(above))
        }
    }
}
