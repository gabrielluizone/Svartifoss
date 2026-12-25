package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.actions.StandardActions
import com.svartifoss.snfell.common.actions.StandardIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A seek chip is a picture of "N seconds back/forward", so the failure to pin is the quiet one: a
 * jump the panel offers that has no picture, or a picture that says a different number.
 */
class SeekGlyphsTest {

    @Test
    fun `every jump the seek block may offer has an arrow in both directions`() {
        (QuickPanelStack.SEEK_STEP_VOCABULARY + SeekGlyphs.SECONDS).forEach { seconds ->
            assertNotNull("no back arrow for $seconds s", SeekGlyphs.back(seconds))
            assertNotNull("no forward arrow for $seconds s", SeekGlyphs.forward(seconds))
        }
    }

    @Test
    fun `the arrows of different jumps are different pictures`() {
        val steps = SeekGlyphs.SECONDS
        assertEquals(steps.size, steps.map { SeekGlyphs.back(it) }.toSet().size)
        assertEquals(steps.size, steps.map { SeekGlyphs.forward(it) }.toSet().size)
        // And going back is not going forward.
        steps.forEach { assertTrue(SeekGlyphs.back(it) != SeekGlyphs.forward(it)) }
    }

    @Test
    fun `an amount without an arrow gets none rather than a near miss`() {
        assertNull(SeekGlyphs.back(20))
        assertNull(SeekGlyphs.forward(60))
        assertNull(SeekGlyphs.forOffset(0))
    }

    /** For a button that follows a player: it draws the amount it found here and moves by it. */
    @Test
    fun `an amount without an arrow has a neighbour with one`() {
        SeekGlyphs.SECONDS.forEach { assertEquals(it, SeekGlyphs.nearest(it)) }
        assertEquals(5, SeekGlyphs.nearest(7))
        assertEquals(15, SeekGlyphs.nearest(20))
        assertEquals(30, SeekGlyphs.nearest(45))
        assertEquals(30, SeekGlyphs.nearest(90))
    }

    /** The watch keeps one icon per action, the 30, and is sent every other one. */
    @Test
    fun `an action that jumps never shows another amount`() {
        assertTrue(StandardIcons.canUseLocalIcon(
                StandardActions.ACTION_SKIP_30_SECONDS, SeekGlyphs.forAction(30)))
        assertTrue(StandardIcons.canUseLocalIcon(
                StandardActions.ACTION_REVERSE_30_SECONDS, SeekGlyphs.forAction(-30)))
        listOf(5, 10, 15, 20, 45, 60).forEach { seconds ->
            assertFalse("$seconds", StandardIcons.canUseLocalIcon(
                    StandardActions.ACTION_SKIP_30_SECONDS, SeekGlyphs.forAction(seconds)))
            assertFalse("-$seconds", StandardIcons.canUseLocalIcon(
                    StandardActions.ACTION_REVERSE_30_SECONDS, SeekGlyphs.forAction(-seconds)))
        }
        assertEquals(R.drawable.action_fast_forward, SeekGlyphs.forAction(20))
        assertEquals(R.drawable.action_rewind, SeekGlyphs.forAction(-20))
    }

    @Test
    fun `a signed offset picks its direction from the sign`() {
        assertEquals(SeekGlyphs.back(10), SeekGlyphs.forOffset(-10))
        assertEquals(SeekGlyphs.forward(30), SeekGlyphs.forOffset(30))
    }
}
