package com.svartifoss.snfell.config.buttons

import com.svartifoss.snfell.common.CenterButton
import com.svartifoss.snfell.common.ScreenQuadrant
import com.svartifoss.snfell.common.actions.StandardActions
import com.svartifoss.snfell.common.buttonconfig.ButtonInfo
import com.svartifoss.snfell.common.buttonconfig.GESTURE_SINGLE_TAP

/**
 * The switch that leaves a button to the music app, in the window where the button gets its actions.
 *
 * A side of the screen then does what the app has there, previous and next or a jump of some
 * seconds (`PlayerButtons`), and the centre plays and pauses. It is on until somebody turns it off,
 * and off for a button that was given something else to do.
 */
object PlayerControls {

    /** What one way of pressing the button does. [actionKey] is null where nothing was assigned. */
    data class Press(
            val actionKey: String?,
            val followsPlayer: Boolean = true,
            val usePlayerIcon: Boolean = false
    )

    /** What a music app has in the place of [button]. Null where it has nothing. */
    fun ownAction(button: ButtonInfo): String? = when {
        button.physicalButton -> null
        button.buttonCode == ScreenQuadrant.LEFT -> StandardActions.ACTION_SKIP_TO_PREV
        button.buttonCode == ScreenQuadrant.RIGHT -> StandardActions.ACTION_SKIP_TO_NEXT
        button.buttonCode == CenterButton.TAP -> StandardActions.ACTION_PLAY_PAUSE
        else -> null
    }

    /** Any button can hold previous and next, so the switch is not only for those that have an
     *  [own] action. [presses] are in the order of the gestures, here and below. */
    fun isOffered(own: String?, presses: List<Press>): Boolean =
            own != null || leftToApp(own, presses).isNotEmpty()

    fun isOn(own: String?, presses: List<Press>): Boolean =
            leftToApp(own, presses).let { it.isNotEmpty() && it.all(Press::followsPlayer) }

    fun usesPlayerIcons(own: String?, presses: List<Press>): Boolean =
            isOn(own, presses) && leftToApp(own, presses).all(Press::usePlayerIcon)

    fun withPlayerIcons(own: String?, presses: List<Press>, checked: Boolean): List<Press> {
        if (!isOn(own, presses)) return presses
        return presses.mapIndexed { gesture, press ->
            if (isLeftToApp(own, gesture, press)) {
                press.copy(actionKey = press.actionKey ?: own, usePlayerIcon = checked)
            } else press
        }
    }

    /** What the button does after the switch was turned [on] or off. */
    fun turned(own: String?, presses: List<Press>, on: Boolean): List<Press> {
        val nothingToFollow = leftToApp(own, presses).isEmpty()
        return presses.mapIndexed { gesture, press ->
            when {
                isLeftToApp(own, gesture, press) -> press.copy(actionKey = press.actionKey ?: own, followsPlayer = on)
                on && nothingToFollow && own != null && gesture == GESTURE_SINGLE_TAP -> Press(own)
                else -> press
            }
        }
    }

    /** The actions the switch is about: those it governs now, or the one it would bring. */
    fun actionsOf(own: String?, presses: List<Press>): Set<String> =
            leftToApp(own, presses).mapNotNull { it.actionKey ?: own }
                    .ifEmpty { listOfNotNull(own) }.toSet()

    private fun leftToApp(own: String?, presses: List<Press>): List<Press> =
            presses.filterIndexed { gesture, press -> isLeftToApp(own, gesture, press) }

    private fun isLeftToApp(own: String?, gesture: Int, press: Press): Boolean =
            press.actionKey in TRACK_ACTIONS || own != null && gesture == GESTURE_SINGLE_TAP &&
                    (press.actionKey == null ||
                            own == StandardActions.ACTION_PLAY_PAUSE && press.actionKey in PLAY_ACTIONS)

    private val TRACK_ACTIONS =
            setOf(StandardActions.ACTION_SKIP_TO_PREV, StandardActions.ACTION_SKIP_TO_NEXT)

    /** The centre comes with a pause while music plays and a play while it does not. */
    private val PLAY_ACTIONS = setOf(StandardActions.ACTION_PLAY_PAUSE, StandardActions.ACTION_PLAY,
            StandardActions.ACTION_PAUSE)
}
