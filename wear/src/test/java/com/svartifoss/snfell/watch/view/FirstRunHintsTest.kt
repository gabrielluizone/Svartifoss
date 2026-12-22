package com.svartifoss.snfell.watch.view

import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.CenterButton
import com.svartifoss.snfell.common.CenterLongPressAction
import com.svartifoss.snfell.common.ScreenQuadrant
import com.svartifoss.snfell.common.SwipeGesture
import com.svartifoss.snfell.common.actions.StandardActions
import com.svartifoss.snfell.common.buttonconfig.ButtonInfo
import org.junit.Assert.assertEquals
import org.junit.Test

class FirstRunHintsTest {

    /** The base strings of the lines this lesson can draw, so the pages read as they will. */
    private val strings = mapOf(
            R.string.hint_line_center to "Center: %s",
            R.string.hint_line_double_tap to "Double tap: %s",
            R.string.hint_line_hold to "Hold: %s",
            R.string.hint_line_left to "Left: %s",
            R.string.hint_line_right to "Right: %s",
            R.string.hint_line_top to "Top: %s",
            R.string.hint_line_bottom to "Bottom: %s",
            R.string.hint_line_swipe_up to "Swipe up: %s",
            R.string.hint_line_swipe_down to "Swipe down: %s",
            R.string.hint_line_swipe_left to "Swipe left: %s",
            R.string.hint_line_swipe_right to "Swipe right: %s",
            R.string.hint_exit to "exit",
            R.string.hint_quick_actions to "quick actions",
            R.string.hint_edges_unassigned to "edges",
            R.string.action_name_play_pause to "play or pause",
            R.string.action_name_skip_prev to "previous",
            R.string.action_name_skip_next to "next",
            R.string.quick_tool_queue to "queue",
            R.string.quick_tool_lyrics to "lyrics",
            R.string.quick_tool_menu to "menu",
            R.string.quick_tool_volume to "volume",
            R.string.quick_tool_progress to "progress",
            R.string.quick_tool_faces to "faces")

    private fun hints(vararg assigned: Pair<Int, FirstRunHints.Assignment>): FirstRunHints {
        val byCode = assigned.toMap()
        return FirstRunHints(
                text = { id, name ->
                    strings.getValue(id).let { if (name == null) it else it.replace("%s", name) }
                },
                assignment = { control: ButtonInfo ->
                    byCode[control.buttonCode].takeUnless { control.physicalButton }
                })
    }

    private fun action(key: String, title: String? = null) = FirstRunHints.Assignment(key, title)

    /** What DefaultControls gives a new install, as the watch reads it back. */
    private val factory = arrayOf(
            ScreenQuadrant.LEFT to action(StandardActions.ACTION_SKIP_TO_PREV),
            ScreenQuadrant.RIGHT to action(StandardActions.ACTION_SKIP_TO_NEXT),
            ScreenQuadrant.TOP to action(StandardActions.ACTION_OPEN_PLAYLIST_MENU),
            ScreenQuadrant.BOTTOM to action(StandardActions.ACTION_OPEN_LYRICS),
            SwipeGesture.UP to action(StandardActions.ACTION_OPEN_MENU),
            SwipeGesture.DOWN to action(StandardActions.ACTION_OPEN_VOLUME_SCREEN),
            SwipeGesture.LEFT to action(StandardActions.ACTION_OPEN_PROGRESS_SCREEN),
            CenterButton.TAP to action(StandardActions.ACTION_PAUSE))

    @Test
    fun `a new install reads its own controls`() {
        val hints = hints(*factory)
        assertEquals("Center: play or pause\nDouble tap: quick actions\nHold: faces",
                hints.center(CenterLongPressAction.FACES))
        assertEquals("Left: previous\nRight: next\nTop: queue\nBottom: lyrics", hints.edges())
        assertEquals(
                "Swipe up: menu\nSwipe down: volume\nSwipe left: progress\nSwipe right: exit",
                hints.swipes())
    }

    @Test
    fun `a control of the person's own is named by its action`() {
        val hints = hints(
                ScreenQuadrant.LEFT to action("com.example.PlayRadioAction", "Play the radio"),
                ScreenQuadrant.RIGHT to action(StandardActions.ACTION_SKIP_TO_NEXT, "Skip next"))
        assertEquals("Left: Play the radio\nRight: next", hints.edges())
    }

    @Test
    fun `a control with nothing to run is left out`() {
        val hints = hints(
                ScreenQuadrant.TOP to action("com.svartifoss.snfell.actions.NullAction", "None"),
                ScreenQuadrant.BOTTOM to action(StandardActions.ACTION_OPEN_LYRICS))
        assertEquals("Bottom: lyrics", hints.edges())
        assertEquals("Double tap: quick actions", hints.center(CenterLongPressAction.NONE))
    }

    /** The lesson can be on screen before the phone has answered. */
    @Test
    fun `without the controls it says only what is always true`() {
        val hints = hints()
        assertEquals("edges", hints.edges())
        assertEquals("Swipe right: exit", hints.swipes())
        assertEquals("Double tap: quick actions\nHold: queue",
                hints.center(CenterLongPressAction.QUEUE))
    }
}
