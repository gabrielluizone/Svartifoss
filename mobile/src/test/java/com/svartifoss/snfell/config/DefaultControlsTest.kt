package com.svartifoss.snfell.config

import android.view.KeyEvent
import com.svartifoss.snfell.common.CenterButton
import com.svartifoss.snfell.common.DoublePinchGesture
import com.svartifoss.snfell.common.QuickPanelButtons
import com.svartifoss.snfell.common.ScreenButtons
import com.svartifoss.snfell.common.ScreenQuadrant
import com.svartifoss.snfell.common.SwipeGesture
import com.svartifoss.snfell.common.buttonconfig.ButtonInfo
import com.svartifoss.snfell.common.buttonconfig.GESTURE_DOUBLE_TAP
import com.svartifoss.snfell.common.buttonconfig.GESTURE_LONG_TAP
import com.svartifoss.snfell.common.buttonconfig.GESTURE_SINGLE_TAP
import com.svartifoss.snfell.common.buttonconfig.SpecialButtonCodes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the watch does out of the box, which the phone's guide and the watch's hints describe. */
class DefaultControlsTest {

    private fun tap(code: Int) = ButtonInfo(false, code, GESTURE_SINGLE_TAP)
    private fun doubleTap(code: Int) = ButtonInfo(false, code, GESTURE_DOUBLE_TAP)
    private fun press(code: Int) = ButtonInfo(true, code, GESTURE_SINGLE_TAP)

    @Test
    fun `the edges and the swipes do the same whether music plays or not`() {
        val expected = mapOf(
                tap(ScreenQuadrant.LEFT) to DefaultAction.PREVIOUS_TRACK,
                doubleTap(ScreenQuadrant.LEFT) to DefaultAction.BACK_10_SECONDS,
                tap(ScreenQuadrant.RIGHT) to DefaultAction.NEXT_TRACK,
                doubleTap(ScreenQuadrant.RIGHT) to DefaultAction.FORWARD_10_SECONDS,
                tap(ScreenQuadrant.TOP) to DefaultAction.QUEUE,
                ButtonInfo(false, ScreenQuadrant.TOP,
                        com.svartifoss.snfell.common.buttonconfig.GESTURE_LONG_TAP) to DefaultAction.RESTART_TRACK,
                tap(ScreenQuadrant.BOTTOM) to DefaultAction.LYRICS,
                tap(SwipeGesture.UP) to DefaultAction.ACTIONS_MENU,
                tap(SwipeGesture.DOWN) to DefaultAction.VOLUME_SCREEN,
                tap(SwipeGesture.LEFT) to DefaultAction.PROGRESS_SCREEN)
        val stateful = setOf(tap(CenterButton.TAP))

        listOf(true, false).forEach { playing ->
            assertEquals(expected, DefaultControls.screen(playing) - stateful)
        }
    }

    @Test
    fun `the centre follows what is playing`() {
        val playing = DefaultControls.screen(playing = true)
        val stopped = DefaultControls.screen(playing = false)
        assertEquals(DefaultAction.PAUSE, playing[tap(CenterButton.TAP)])
        assertEquals(DefaultAction.PLAY, stopped[tap(CenterButton.TAP)])
    }

    /** With an action, the watch listens for it all day, and it can run by accident. */
    @Test
    fun `the double pinch is left for the user to assign`() {
        listOf(true, false).forEach { playing ->
            assertFalse(DoublePinchGesture.buttonInfo() in DefaultControls.screen(playing))
        }
    }

    /** Slots are filled from the first, which is what keeps a shorter row centred. */
    @Test
    fun `the visible row opens the queue, the lyrics and the quick panel`() {
        assertEquals(
                listOf(
                        tap(ScreenButtons.SLOT_1) to DefaultAction.QUEUE,
                        tap(ScreenButtons.SLOT_2) to DefaultAction.LYRICS,
                        tap(ScreenButtons.SLOT_3) to DefaultAction.QUICK_PANEL),
                DefaultControls.miniButtons().toList())
    }

    /** Left alone, the panel mirrors the playing app's own buttons, which no fixed set can match. */
    @Test
    fun `the quick panel keeps following the playing app`() {
        val assigned = DefaultControls.screen(true).keys + DefaultControls.screen(false).keys +
                DefaultControls.miniButtons().keys
        assertTrue(assigned.none { it.buttonCode in QuickPanelButtons.ALL_SLOTS })
    }

    @Test
    fun `one spare button plays and pauses`() {
        val codes = listOf(KeyEvent.KEYCODE_STEM_1)
        assertEquals(mapOf(press(KeyEvent.KEYCODE_STEM_1) to DefaultAction.PAUSE),
                DefaultControls.hardware(playing = true, codes))
        assertEquals(mapOf(press(KeyEvent.KEYCODE_STEM_1) to DefaultAction.PLAY),
                DefaultControls.hardware(playing = false, codes))
    }

    @Test
    fun `with more than one, the first skips and the last plays and pauses`() {
        val codes = listOf(KeyEvent.KEYCODE_STEM_3, KeyEvent.KEYCODE_STEM_1, KeyEvent.KEYCODE_STEM_2)
        assertEquals(
                mapOf(
                        press(KeyEvent.KEYCODE_STEM_1) to DefaultAction.NEXT_TRACK,
                        press(KeyEvent.KEYCODE_STEM_3) to DefaultAction.PAUSE),
                DefaultControls.hardware(playing = true, codes))
    }

    /** It is the way out of the player on those watches. */
    @Test
    fun `Samsung's Back key is never taken`() {
        val controls = DefaultControls.hardware(playing = true, listOf(KeyEvent.KEYCODE_BACK))
        assertEquals(emptyMap<ButtonInfo, DefaultAction>(), controls)
    }

    /** Assigning it would overrule the setting that says what turning the crown or bezel does. */
    @Test
    fun `a bezel that turns in steps is left to the rotary setting`() {
        val codes = listOf(KeyEvent.KEYCODE_BACK,
                SpecialButtonCodes.TURN_ROTARY_CW, SpecialButtonCodes.TURN_ROTARY_CCW)
        listOf(true, false).forEach { playing ->
            assertTrue(DefaultControls.hardware(playing, codes).isEmpty())
        }
    }

    @Test
    fun `a watch with no button to spare gets none`() {
        assertTrue(DefaultControls.hardware(playing = true, emptyList()).isEmpty())
    }

    /** A long press on a button belongs to the system on most watches. On the glass only one is
     *  given, and the help screen lists it. */
    @Test
    fun `the only long press given is restart on the top edge`() {
        val all = listOf(true, false).flatMap {
            DefaultControls.screen(it).keys +
                    DefaultControls.hardware(it, listOf(KeyEvent.KEYCODE_STEM_1, KeyEvent.KEYCODE_STEM_2)).keys
        } + DefaultControls.miniButtons().keys
        assertEquals(setOf(ButtonInfo(false, ScreenQuadrant.TOP, GESTURE_LONG_TAP)),
                all.filter { it.gesture == GESTURE_LONG_TAP }.toSet())
    }
}
