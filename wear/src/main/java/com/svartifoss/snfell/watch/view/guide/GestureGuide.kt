package com.svartifoss.snfell.watch.view.guide

import androidx.annotation.StringRes
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.ArmGesture
import com.svartifoss.snfell.common.CenterButton
import com.svartifoss.snfell.common.CenterLongPressAction
import com.svartifoss.snfell.common.DoublePinchGesture
import com.svartifoss.snfell.common.GesturePlace
import com.svartifoss.snfell.common.RotaryAction
import com.svartifoss.snfell.common.ScreenButtons
import com.svartifoss.snfell.common.ScreenQuadrant
import com.svartifoss.snfell.common.SwipeGesture
import com.svartifoss.snfell.common.actions.StandardActions
import com.svartifoss.snfell.common.buttonconfig.ButtonInfo
import com.svartifoss.snfell.common.buttonconfig.GESTURE_DOUBLE_TAP
import com.svartifoss.snfell.common.buttonconfig.GESTURE_LONG_TAP
import com.svartifoss.snfell.common.buttonconfig.GESTURE_SINGLE_TAP
import java.io.Serializable

/** One gesture and what it does on this watch: drawn, named and, for a screen reader, said. */
internal data class GuideLine(
        val place: GesturePlace,
        val press: Int,
        /** What it runs: "Previous track". */
        val action: String,
        /** How it is made: "Left edge · Double tap". */
        val gesture: String
) : Serializable

/** A page of the lesson, or a section of the help screen. */
internal data class GuidePage(
        val title: String,
        val lines: List<GuideLine> = emptyList(),
        /** A sentence instead of gestures, or after them. */
        val note: String? = null
) : Serializable

/**
 * What the lesson and the help screen say, read from the controls this watch really has.
 *
 * The pages used to be fixed sentences about the factory mapping. The mapping moved on and they did
 * not: they said swiping up opened the actions menu while it opened the progress screen. A fixed
 * sentence is also wrong for anybody who reinstalls the watch app with a mapping of their own. So
 * every line names what its control runs today, and a control that runs nothing is left out.
 */
internal class GestureGuide(
        private val text: (id: Int) -> String,
        private val assignment: (ButtonInfo) -> Assignment?
) {
    /**
     * What a control runs: the action's key and the name to show when the watch has none.
     * [movesTrack] says that holding the control moves through the track while nothing is assigned
     * to the hold itself.
     */
    data class Assignment(val key: String, val title: String?, val movesTrack: Boolean = false)

    /** The controls that are not on the glass, which only the watch can name. */
    data class Hardware(
            val crown: RotaryAction? = null,
            /** Key code and name of every button on the case. */
            val buttons: List<Pair<Int, String>> = emptyList(),
            /** The name of the arm movement chosen on the phone. */
            val armGesture: String? = null
    )

    /**
     * The first-run lesson: the player's own gestures, one group per page, then where to find them
     * all again.
     */
    fun lesson(centerHold: CenterLongPressAction, asksForNotifications: Boolean): List<GuidePage> =
            buildList {
                add(center(centerHold))
                add(edges(everyPress = false))
                add(swipes())
                add(alwaysOn())
                add(GuidePage(text(R.string.guide_any_time), note = text(R.string.guide_any_time_note)))
                if (asksForNotifications) {
                    add(GuidePage(text(R.string.guide_notifications),
                            note = text(R.string.hint_notifications)))
                }
            }

    /** Everything there is, for the screen that stays in the actions menu. */
    fun help(centerHold: CenterLongPressAction, hardware: Hardware): List<GuidePage> =
            listOf(center(centerHold), edges(everyPress = true), swipes(), miniButtons(),
                    hardware(hardware), hands(hardware), alwaysOn(), outsideTheApp())
                    .filter { it.lines.isNotEmpty() || it.note != null }

    private fun center(hold: CenterLongPressAction) = GuidePage(
            text(R.string.guide_center),
            listOfNotNull(
                    nameOf(ButtonInfo(false, CenterButton.TAP, GESTURE_SINGLE_TAP))
                            ?.let { centerLine(GESTURE_SINGLE_TAP, it) },
                    centerDoubleTap(),
                    centerHold(hold)))

    private fun centerDoubleTap(): GuideLine? {
        val control = ButtonInfo(false, CenterButton.TAP, GESTURE_DOUBLE_TAP)
        val name = if (assignment(control) == null) text(R.string.hint_quick_actions)
                else nameOf(control) ?: return null
        return centerLine(GESTURE_DOUBLE_TAP, name)
    }

    /** [unassigned] is what the hold does while it has no action of its own. */
    private fun centerHold(unassigned: CenterLongPressAction): GuideLine? {
        val control = CenterButton.hold()
        val name = if (assignment(control) != null) nameOf(control) else when (unassigned) {
            CenterLongPressAction.FACES -> text(R.string.quick_tool_faces)
            CenterLongPressAction.QUEUE -> text(R.string.quick_tool_queue)
            CenterLongPressAction.RESTART -> text(R.string.action_name_restart)
            CenterLongPressAction.LIKE -> text(R.string.quick_action_like)
            CenterLongPressAction.NONE -> null
        }
        return name?.let { centerLine(GESTURE_LONG_TAP, it) }
    }

    /** The four edges. The sentence stands in while the phone has not sent the controls yet. */
    private fun edges(everyPress: Boolean): GuidePage {
        val presses = if (everyPress) PRESSES else listOf(GESTURE_SINGLE_TAP)
        val lines = EDGES.flatMap { (code, place) -> presses.mapNotNull { controlLine(code, place, it) } }
        return GuidePage(text(R.string.guide_edges), lines,
                text(R.string.hint_edges_unassigned).takeIf { lines.isEmpty() })
    }

    /** The three swipes the player takes, and the one it leaves to the system. */
    private fun swipes() = GuidePage(
            text(R.string.guide_swipes),
            SWIPES.mapNotNull { (code, place) -> controlLine(code, place, GESTURE_SINGLE_TAP) } +
                    line(GesturePlace.SWIPE_RIGHT, GESTURE_SINGLE_TAP, text(R.string.hint_exit)))

    private fun miniButtons() = GuidePage(
            text(R.string.guide_mini_buttons),
            MINI_BUTTONS.flatMap { (code, place) ->
                listOf(GESTURE_SINGLE_TAP, GESTURE_LONG_TAP).mapNotNull { controlLine(code, place, it) }
            })

    private fun hardware(hardware: Hardware): GuidePage {
        val crown = when (hardware.crown) {
            RotaryAction.VOLUME -> R.string.quick_tool_volume
            RotaryAction.SEEK -> R.string.guide_move_through
            else -> null
        }?.let { line(GesturePlace.CROWN, GESTURE_SINGLE_TAP, text(it)) }
        val buttons = hardware.buttons.flatMap { (code, name) ->
            PRESSES.mapNotNull { press ->
                val control = ButtonInfo(true, code, press)
                // A notched bezel counts as two buttons, one for each way it turns.
                val place = GesturePlace.of(control) ?: GesturePlace.SIDE_BUTTON
                nameOrMove(control)?.let { GuideLine(place, press, it, withPress(name, press)) }
            }
        }
        return GuidePage(text(R.string.guide_hardware), listOfNotNull(crown) + buttons)
    }

    private fun hands(hardware: Hardware) = GuidePage(
            text(R.string.guide_hands),
            listOfNotNull(
                    nameOf(ButtonInfo(false, DoublePinchGesture.DOUBLE_PINCH, GESTURE_SINGLE_TAP))?.let {
                        GuideLine(GesturePlace.HAND, GESTURE_SINGLE_TAP, it, text(R.string.guide_pinch))
                    },
                    hardware.armGesture?.let { name ->
                        nameOf(ArmGesture.buttonInfo())?.let {
                            GuideLine(GesturePlace.HAND, GESTURE_SINGLE_TAP, it, name)
                        }
                    }))

    private fun alwaysOn() =
            GuidePage(text(R.string.guide_always_on), note = text(R.string.guide_always_on_note))

    /** The tiles and the complications, which the player itself never shows. */
    private fun outsideTheApp() =
            GuidePage(text(R.string.guide_outside), note = text(R.string.guide_outside_note))

    private fun controlLine(code: Int, place: GesturePlace, press: Int): GuideLine? =
            nameOrMove(ButtonInfo(false, code, press))?.let { line(place, press, it) }

    /** The page is already called after its place, so these lines name only the way of pressing. */
    private fun centerLine(press: Int, action: String) = GuideLine(
            GesturePlace.CENTER, press, action, text(pressName(press) ?: R.string.guide_tap))

    private fun line(place: GesturePlace, press: Int, action: String) =
            GuideLine(place, press, action, withPress(text(place.nameRes), press))

    private fun withPress(place: String, press: Int): String =
            pressName(press)?.let { "$place · ${text(it)}" } ?: place

    /** A single tap is what anybody does with a place, so only the other two are named. */
    @StringRes
    private fun pressName(press: Int): Int? = when (press) {
        GESTURE_DOUBLE_TAP -> R.string.guide_double_tap
        GESTURE_LONG_TAP -> R.string.guide_hold
        else -> null
    }

    /** What [control] runs. A hold with nothing of its own moves through the track on a control
     *  that goes back or ahead, which nobody would find by looking at the settings. */
    private fun nameOrMove(control: ButtonInfo): String? {
        val own = assignment(control)
        if (own != null || control.gesture != GESTURE_LONG_TAP) return nameOf(control)
        val press = assignment(control.copy(gesture = GESTURE_SINGLE_TAP)) ?: return null
        return text(R.string.guide_move_through).takeIf { press.movesTrack }
    }

    private fun nameOf(control: ButtonInfo): String? {
        val assigned = assignment(control) ?: return null
        if (assigned.key.endsWith(NOTHING)) return null
        return shortName(assigned.key)?.let(text) ?: assigned.title
    }

    /**
     * The names that fit beside a drawing on a 192dp screen. The titles the phone sends are written
     * for its own lists ("Open quick actions panel"), so they are the fallback.
     */
    @StringRes
    private fun shortName(key: String): Int? = when (key) {
        StandardActions.ACTION_PLAY,
        StandardActions.ACTION_PAUSE,
        StandardActions.ACTION_PLAY_PAUSE -> R.string.action_name_play_pause
        StandardActions.ACTION_SKIP_TO_PREV -> R.string.action_name_skip_prev
        StandardActions.ACTION_SKIP_TO_NEXT -> R.string.action_name_skip_next
        StandardActions.ACTION_RESTART -> R.string.action_name_restart
        StandardActions.ACTION_LIKE -> R.string.quick_action_like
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

        val PRESSES = listOf(GESTURE_SINGLE_TAP, GESTURE_DOUBLE_TAP, GESTURE_LONG_TAP)

        val EDGES = listOf(
                ScreenQuadrant.LEFT to GesturePlace.LEFT,
                ScreenQuadrant.RIGHT to GesturePlace.RIGHT,
                ScreenQuadrant.TOP to GesturePlace.TOP,
                ScreenQuadrant.BOTTOM to GesturePlace.BOTTOM)

        val SWIPES = listOf(
                SwipeGesture.UP to GesturePlace.SWIPE_UP,
                SwipeGesture.DOWN to GesturePlace.SWIPE_DOWN,
                SwipeGesture.LEFT to GesturePlace.SWIPE_LEFT)

        val MINI_BUTTONS = listOf(
                ScreenButtons.SLOT_1 to GesturePlace.MINI_BUTTON_1,
                ScreenButtons.SLOT_2 to GesturePlace.MINI_BUTTON_2,
                ScreenButtons.SLOT_3 to GesturePlace.MINI_BUTTON_3)

        val GesturePlace.nameRes: Int
            @StringRes get() = when (this) {
                GesturePlace.CENTER -> R.string.guide_center
                GesturePlace.LEFT -> R.string.guide_left
                GesturePlace.TOP -> R.string.guide_top
                GesturePlace.RIGHT -> R.string.guide_right
                GesturePlace.BOTTOM -> R.string.guide_bottom
                GesturePlace.SWIPE_UP -> R.string.guide_swipe_up
                GesturePlace.SWIPE_DOWN -> R.string.guide_swipe_down
                GesturePlace.SWIPE_LEFT -> R.string.guide_swipe_left
                GesturePlace.SWIPE_RIGHT -> R.string.guide_swipe_right
                GesturePlace.MINI_BUTTON_1 -> R.string.guide_mini_left
                GesturePlace.MINI_BUTTON_2 -> R.string.guide_mini_middle
                GesturePlace.MINI_BUTTON_3 -> R.string.guide_mini_right
                GesturePlace.CROWN,
                GesturePlace.CROWN_CLOCKWISE,
                GesturePlace.CROWN_COUNTERCLOCKWISE -> R.string.guide_crown
                GesturePlace.SIDE_BUTTON -> R.string.button
                GesturePlace.HAND -> R.string.guide_hands
            }
    }
}
