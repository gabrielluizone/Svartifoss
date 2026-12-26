package com.svartifoss.snfell.config.buttons

import com.svartifoss.snfell.common.CenterButton
import com.svartifoss.snfell.common.ScreenQuadrant
import com.svartifoss.snfell.common.SwipeGesture
import com.svartifoss.snfell.common.actions.StandardActions.ACTION_PAUSE
import com.svartifoss.snfell.common.actions.StandardActions.ACTION_PLAY_PAUSE
import com.svartifoss.snfell.common.actions.StandardActions.ACTION_SKIP_TO_NEXT
import com.svartifoss.snfell.common.actions.StandardActions.ACTION_SKIP_TO_PREV
import com.svartifoss.snfell.common.actions.StandardActions.ACTION_VOLUME_UP
import com.svartifoss.snfell.common.buttonconfig.ButtonInfo
import com.svartifoss.snfell.common.buttonconfig.GESTURE_SINGLE_TAP
import com.svartifoss.snfell.config.DefaultAction
import com.svartifoss.snfell.config.DefaultControls
import com.svartifoss.snfell.config.buttons.PlayerControls.Press
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerControlsTest {
    private val left = own(ScreenQuadrant.LEFT)
    private val right = own(ScreenQuadrant.RIGHT)
    private val centre = own(CenterButton.TAP)

    private fun own(code: Int, physical: Boolean = false) =
            PlayerControls.ownAction(ButtonInfo(physical, code, GESTURE_SINGLE_TAP))

    /** The tap, the double tap and the long tap. */
    private fun presses(tap: String?, double: String? = null, long: String? = null) =
            listOf(Press(tap), Press(double), Press(long))

    @Test
    fun `player icons are opt in and only affect presses left to the app`() {
        val before = presses(ACTION_SKIP_TO_PREV, ACTION_VOLUME_UP, ACTION_SKIP_TO_NEXT)
        assertFalse(PlayerControls.usesPlayerIcons(left, before))
        val checked = PlayerControls.withPlayerIcons(left, before, checked = true)
        assertEquals(listOf(Press(ACTION_SKIP_TO_PREV, usePlayerIcon = true),
                Press(ACTION_VOLUME_UP), Press(ACTION_SKIP_TO_NEXT, usePlayerIcon = true)), checked)
        assertTrue(PlayerControls.usesPlayerIcons(left, checked))
        assertEquals(before, PlayerControls.withPlayerIcons(left, checked, checked = false))
        val off = PlayerControls.turned(left, checked, on = false)
        assertTrue(PlayerControls.usesPlayerIcons(left, off))
        assertEquals(off, PlayerControls.withPlayerIcons(left, off, checked = true))
        assertFalse(PlayerControls.isOn(left, PlayerControls.withPlayerIcons(left, off, checked = false)))
        assertEquals(checked, PlayerControls.turned(left, off, on = true))
    }

    @Test
    fun `the fallback center tap can keep an icon choice without touching quick actions`() {
        val quick = "quick"
        val checked = PlayerControls.withPlayerIcons(centre, presses(null, quick), checked = true)
        assertEquals(Press(ACTION_PLAY_PAUSE, usePlayerIcon = true), checked.first())
        assertEquals(Press(quick), checked[1])
        assertEquals(Press(null), checked[2])
    }

    @Test
    fun `the sides and the centre have a place in every music app`() {
        assertEquals(ACTION_SKIP_TO_PREV, left)
        assertEquals(ACTION_SKIP_TO_NEXT, right)
        assertEquals(ACTION_PLAY_PAUSE, centre)
        assertNull(own(ScreenQuadrant.TOP))
        assertNull(own(SwipeGesture.UP))
        // The same number as the left side, on a button of the watch.
        assertNull(own(ScreenQuadrant.LEFT, physical = true))
    }

    @Test
    fun `it is on for the controls of a new install`() {
        val keys = mapOf(DefaultAction.PREVIOUS_TRACK to ACTION_SKIP_TO_PREV,
                DefaultAction.NEXT_TRACK to ACTION_SKIP_TO_NEXT,
                DefaultAction.PLAY to "com.svartifoss.snfell.actions.playback.PlayAction",
                DefaultAction.PAUSE to ACTION_PAUSE)
        for (playing in listOf(true, false)) {
            val controls = DefaultControls.screen(playing)
            for (code in listOf(ScreenQuadrant.LEFT, ScreenQuadrant.RIGHT, CenterButton.TAP)) {
                val tap = controls.getValue(ButtonInfo(false, code, GESTURE_SINGLE_TAP))
                assertTrue("$tap", PlayerControls.isOn(own(code), presses(keys.getValue(tap))))
            }
        }
    }

    @Test
    fun `it is on where nobody assigned anything, and off for anything else`() {
        for (own in listOf(left, right, centre)) {
            assertTrue(PlayerControls.isOn(own, presses(null)))
            for (key in listOf(ACTION_VOLUME_UP, "com.svartifoss.snfell.actions.NullAction")) {
                assertTrue(PlayerControls.isOffered(own, presses(key)))
                assertFalse(PlayerControls.isOn(own, presses(key)))
            }
        }
        for (own in listOf(centre, left, right, null)) {
            assertTrue(PlayerControls.isOn(own, presses(ACTION_PAUSE)))
            assertTrue(PlayerControls.isOn(own, presses(ACTION_PLAY_PAUSE)))
        }
    }

    @Test
    fun `any other button has it while one of its presses changes track`() {
        assertFalse(PlayerControls.isOffered(null, presses(ACTION_VOLUME_UP)))
        assertFalse(PlayerControls.isOffered(null, presses(null)))
        assertTrue(PlayerControls.isOn(null, presses(ACTION_PLAY_PAUSE, ACTION_SKIP_TO_NEXT)))
    }

    @Test
    fun `turning it off keeps the actions and holds them to their name`() {
        val before = presses(ACTION_SKIP_TO_NEXT, ACTION_SKIP_TO_PREV, ACTION_VOLUME_UP)
        val after = PlayerControls.turned(null, before, on = false)
        assertEquals(listOf(Press(ACTION_SKIP_TO_NEXT, false), Press(ACTION_SKIP_TO_PREV, false),
                Press(ACTION_VOLUME_UP)), after)
        assertFalse(PlayerControls.isOn(null, after))
        assertEquals(before, PlayerControls.turned(null, after, on = true))
    }

    @Test
    fun `turning it off where nothing was assigned leaves the same button`() {
        val after = PlayerControls.turned(centre, presses(null), on = false)
        assertEquals(Press(ACTION_PLAY_PAUSE, false), after.first())
        assertFalse(PlayerControls.isOn(centre, after))
    }

    @Test
    fun `turning it on gives the tap back to the music app`() {
        val after = PlayerControls.turned(right, presses(ACTION_VOLUME_UP, ACTION_VOLUME_UP), on = true)
        assertEquals(presses(ACTION_SKIP_TO_NEXT, ACTION_VOLUME_UP), after)
        assertTrue(PlayerControls.isOn(right, after))
        // Somebody who put next on the left keeps it there.
        val reversed = listOf(Press(ACTION_SKIP_TO_NEXT, false), Press(null), Press(null))
        assertEquals(presses(ACTION_SKIP_TO_NEXT), PlayerControls.turned(left, reversed, on = true))
    }

    @Test
    fun `it says what it is about`() {
        assertEquals(setOf(ACTION_SKIP_TO_PREV), PlayerControls.actionsOf(left, presses(ACTION_VOLUME_UP)))
        assertEquals(setOf(ACTION_SKIP_TO_NEXT), PlayerControls.actionsOf(left, presses(ACTION_SKIP_TO_NEXT)))
        assertEquals(setOf(ACTION_PLAY_PAUSE), PlayerControls.actionsOf(centre, presses(null)))
        assertEquals(setOf(ACTION_SKIP_TO_NEXT, ACTION_SKIP_TO_PREV),
                PlayerControls.actionsOf(null, presses(ACTION_SKIP_TO_NEXT, ACTION_SKIP_TO_PREV)))
    }
}
