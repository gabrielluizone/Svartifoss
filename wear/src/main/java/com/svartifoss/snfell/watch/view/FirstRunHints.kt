package com.svartifoss.snfell.watch.view

import androidx.annotation.StringRes
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.CenterButton
import com.svartifoss.snfell.common.CenterLongPressAction
import com.svartifoss.snfell.common.ScreenQuadrant
import com.svartifoss.snfell.common.SwipeGesture
import com.svartifoss.snfell.common.actions.StandardActions
import com.svartifoss.snfell.common.buttonconfig.ButtonInfo
import com.svartifoss.snfell.common.buttonconfig.GESTURE_SINGLE_TAP

/**
 * The first-run lesson, read from the controls this watch really has.
 *
 * The pages used to be fixed sentences about the factory mapping. The mapping moved on and they did
 * not: they said swiping up opened the actions menu while it opened the progress screen. A fixed
 * sentence is also wrong for anybody who reinstalls the watch app with a mapping of their own. So
 * every line names what its control runs today, and a control that runs nothing is left out.
 */
internal class FirstRunHints(
        /** A string resource, with a name for its slot when it has one. */
        private val text: (id: Int, name: String?) -> String,
        private val assignment: (ButtonInfo) -> Assignment?
) {
    /** What a control runs: the action's key and the name to show when the watch has none. */
    data class Assignment(val key: String, val title: String?)

    fun center(longPress: CenterLongPressAction): String = page(
            R.string.hint_line_center to nameOf(CenterButton.TAP),
            // Not configurable, unlike the other two.
            R.string.hint_line_double_tap to text(R.string.hint_quick_actions, null),
            R.string.hint_line_hold to when (longPress) {
                CenterLongPressAction.FACES -> text(R.string.quick_tool_faces, null)
                CenterLongPressAction.QUEUE -> text(R.string.quick_tool_queue, null)
                CenterLongPressAction.NONE -> null
            })

    /** The four edges. The sentence stands in while the phone has not sent the controls yet. */
    fun edges(): String = page(
            R.string.hint_line_left to nameOf(ScreenQuadrant.LEFT),
            R.string.hint_line_right to nameOf(ScreenQuadrant.RIGHT),
            R.string.hint_line_top to nameOf(ScreenQuadrant.TOP),
            R.string.hint_line_bottom to nameOf(ScreenQuadrant.BOTTOM)
    ).ifEmpty { text(R.string.hint_edges_unassigned, null) }

    /** The three swipes the player takes, and the one it leaves to the system. */
    fun swipes(): String = page(
            R.string.hint_line_swipe_up to nameOf(SwipeGesture.UP),
            R.string.hint_line_swipe_down to nameOf(SwipeGesture.DOWN),
            R.string.hint_line_swipe_left to nameOf(SwipeGesture.LEFT),
            R.string.hint_line_swipe_right to text(R.string.hint_exit, null))

    private fun page(vararg lines: Pair<Int, String?>): String =
            lines.mapNotNull { (label, name) -> name?.let { text(label, it) } }.joinToString("\n")

    private fun nameOf(code: Int): String? {
        val assigned = assignment(ButtonInfo(false, code, GESTURE_SINGLE_TAP)) ?: return null
        if (assigned.key.endsWith(NOTHING)) return null
        return shortName(assigned.key)?.let { text(it, null) } ?: assigned.title
    }

    /**
     * The names that fit beside a label on a 192dp screen. The titles the phone sends are written
     * for its own lists ("Open quick actions panel"), so they are the fallback.
     */
    @StringRes
    private fun shortName(key: String): Int? = when (key) {
        StandardActions.ACTION_PLAY,
        StandardActions.ACTION_PAUSE,
        StandardActions.ACTION_PLAY_PAUSE -> R.string.action_name_play_pause
        StandardActions.ACTION_SKIP_TO_PREV -> R.string.action_name_skip_prev
        StandardActions.ACTION_SKIP_TO_NEXT -> R.string.action_name_skip_next
        StandardActions.ACTION_OPEN_PLAYLIST_MENU -> R.string.quick_tool_queue
        StandardActions.ACTION_OPEN_LYRICS -> R.string.quick_tool_lyrics
        StandardActions.ACTION_OPEN_MENU -> R.string.quick_tool_menu
        StandardActions.ACTION_OPEN_VOLUME_SCREEN -> R.string.quick_tool_volume
        StandardActions.ACTION_OPEN_PROGRESS_SCREEN -> R.string.quick_tool_progress
        StandardActions.ACTION_OPEN_QUICK_ACTIONS_PANEL -> R.string.hint_quick_actions
        StandardActions.ACTION_OPEN_FACE_PICKER -> R.string.quick_tool_faces
        StandardActions.ACTION_SEARCH -> R.string.quick_tool_search
        else -> null
    }

    private companion object {
        /** "None", picked on the phone to leave a control silent. */
        const val NOTHING = ".NullAction"
    }
}
