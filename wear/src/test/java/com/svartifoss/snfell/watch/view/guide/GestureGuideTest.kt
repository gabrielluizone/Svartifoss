package com.svartifoss.snfell.watch.view.guide

import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.CenterButton
import com.svartifoss.snfell.common.CenterLongPressAction
import com.svartifoss.snfell.common.buttonconfig.GESTURE_DOUBLE_TAP
import com.svartifoss.snfell.common.ScreenQuadrant
import com.svartifoss.snfell.common.actions.StandardActions
import com.svartifoss.snfell.common.buttonconfig.ButtonInfo
import com.svartifoss.snfell.common.buttonconfig.GESTURE_LONG_TAP
import com.svartifoss.snfell.common.buttonconfig.GESTURE_SINGLE_TAP
import com.svartifoss.snfell.watch.view.RestartGuard
import com.svartifoss.snfell.watch.view.SecondPress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GestureGuideTest {

    private fun edge(code: Int) = ButtonInfo(false, code, GESTURE_SINGLE_TAP)

    private fun guide(vararg assigned: Pair<ButtonInfo, GestureGuide.Assignment>): GestureGuide {
        val controls = assigned.toMap()
        return GestureGuide(text = { "$it" }, assignment = { controls[it] })
    }

    private fun GestureGuide.edges() =
            help(CenterLongPressAction.NONE, GestureGuide.Hardware())
                    .single { it.title == "${R.string.guide_edges}" }

    @Test
    fun `center double press defaults to quick actions and never replaces the chosen hold`() {
        val double = ButtonInfo(false, CenterButton.TAP, GESTURE_DOUBLE_TAP)
        fun GestureGuide.center(hold: CenterLongPressAction) =
                help(hold, GestureGuide.Hardware()).single { it.title == "${R.string.guide_center}" }
                        .lines.map { it.action }
        assertEquals(listOf("${R.string.hint_quick_actions}", "${R.string.quick_tool_faces}"),
                guide().center(CenterLongPressAction.FACES))
        assertEquals(listOf("Radio", "${R.string.quick_action_like}"),
                guide(double to GestureGuide.Assignment("open", "Radio")).center(CenterLongPressAction.LIKE))
        assertEquals(listOf("${R.string.action_name_restart}"),
                guide(double to GestureGuide.Assignment("app.NullAction", null))
                        .center(CenterLongPressAction.RESTART))
    }

    @Test
    fun `holding the center is named by its own action, and by the setting only without one`() {
        fun GestureGuide.holds(unassigned: CenterLongPressAction) =
                help(unassigned, GestureGuide.Hardware()).single { it.title == "${R.string.guide_center}" }
                        .lines.filter { it.press == GESTURE_LONG_TAP }.map { it.action }
        val hold = CenterButton.hold()
        assertEquals(listOf("${R.string.quick_tool_queue}"), guide().holds(CenterLongPressAction.QUEUE))
        assertEquals(listOf("${R.string.quick_tool_lyrics}"),
                guide(hold to GestureGuide.Assignment(StandardActions.ACTION_OPEN_LYRICS, null))
                        .holds(CenterLongPressAction.QUEUE))
        assertEquals(listOf("Radio"), guide(hold to GestureGuide.Assignment("com.example.Radio", "Radio"))
                .holds(CenterLongPressAction.NONE))
        assertEquals(emptyList<String>(), guide(hold to GestureGuide.Assignment("app.NullAction", "None"))
                .holds(CenterLongPressAction.FACES))
    }

    @Test
    fun `a control is named by what it runs`() {
        val page = guide(
                edge(ScreenQuadrant.LEFT) to GestureGuide.Assignment("com.example.Radio", "Radio"),
                edge(ScreenQuadrant.RIGHT) to
                        GestureGuide.Assignment(StandardActions.ACTION_SKIP_TO_NEXT, "x")).edges()
        assertEquals(listOf("Radio", "${R.string.action_name_skip_next}"), page.lines.map { it.action })
    }

    @Test
    fun `a control with nothing to run is left out and a sentence stands in`() {
        val page = guide(edge(ScreenQuadrant.TOP) to
                GestureGuide.Assignment("com.svartifoss.snfell.actions.NullAction", "None")).edges()
        assertTrue(page.lines.isEmpty())
        assertEquals("${R.string.hint_edges_unassigned}", page.note)
    }

    @Test
    fun `holding a button that changes track is listed as moving through it`() {
        val page = guide(edge(ScreenQuadrant.RIGHT) to GestureGuide.Assignment(
                StandardActions.ACTION_SKIP_TO_NEXT, null, movesTrack = true)).edges()
        assertEquals("${R.string.guide_move_through}",
                page.lines.single { it.press == GESTURE_LONG_TAP }.action)
    }

    @Test
    fun `the lesson ends by saying where to find it again, before the notification question`() {
        val titles = guide().lesson(CenterLongPressAction.NONE, asksForNotifications = true).map { it.title }
        assertEquals(listOf("${R.string.guide_any_time}", "${R.string.guide_notifications}"), titles.takeLast(2))
        assertEquals("${R.string.guide_any_time}",
                guide().lesson(CenterLongPressAction.NONE, asksForNotifications = false).last().title)
    }

    @Test
    fun `the help screen ends with the tiles and the watch face`() {
        val last = guide().help(CenterLongPressAction.NONE, GestureGuide.Hardware()).last()
        assertEquals("${R.string.guide_outside}", last.title)
        assertEquals("${R.string.guide_outside_note}", last.note)
    }

    @Test
    fun `tips wait, take turns and stop`() {
        val all = GestureTip.entries.toSet()
        assertNull(GestureTips(openings = 2).pick(all))
        assertEquals(GestureTip.HOLD_AN_EDGE,
                GestureTips(3, mapOf(GestureTip.QUICK_ACTIONS to 1)).pick(all))
        assertNull(GestureTips(3, all.associateWith { GestureTips.TIMES }).pick(all))
        assertNull(GestureTips(3, used = all).pick(all))
    }

    @Test
    fun `an episode asks before starting over and a song does not`() {
        val guard = RestartGuard()
        assertTrue(guard.allows(false, 90_000, "Song", 0))
        assertFalse(guard.allows(true, 90_000, "Episode", 0))
        assertTrue(guard.allows(true, 90_000, "Episode", SecondPress.WINDOW_MS))
        assertFalse(guard.allows(true, 90_000, "Episode", SecondPress.WINDOW_MS + 1))
        assertFalse(guard.allows(true, 90_000, "Another", SecondPress.WINDOW_MS + 2))
    }
}
