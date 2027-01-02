package com.svartifoss.snfell.config.buttons

import com.svartifoss.snfell.common.IconInk
import com.svartifoss.snfell.common.actions.StandardActions
import com.svartifoss.snfell.common.buttonconfig.GESTURE_SINGLE_TAP

/** Draft for one position. The player's icon can cover a custom image without destroying it. */
internal data class PlaybackIconChoice(
        val own: String?,
        val presses: List<PlayerControls.Press>,
        val customUri: String?,
        /** The colour of the icon, whichever one that is. */
        val ink: IconInk? = null
) {
    /** A zone's icon describes its single press. Track gestures on a double tap or hold
     *  do not turn an unrelated single press into a playback button. */
    private val tap get() = presses[GESTURE_SINGLE_TAP]
    val visible: Boolean get() = when (tap.actionKey) {
        null -> own == StandardActions.ACTION_PLAY_PAUSE
        StandardActions.ACTION_SKIP_TO_PREV, StandardActions.ACTION_SKIP_TO_NEXT -> true
        else -> PlayerControls.isPlayAction(tap.actionKey)
    }

    val android get() = visible && tap.usePlayerIcon

    /** The icon source cannot change the command or lock the single press. */
    fun useAndroid(enabled: Boolean): PlaybackIconChoice {
        if (!visible || enabled == android) return this
        return copy(presses = PlayerControls.withPlayerIcons(own, presses, enabled))
    }

    /** Picking the theme again clears this position's image. An empty position needs its
     *  implicit default made explicit only when there is an icon to store on the action. */
    fun manual(uri: String?): PlaybackIconChoice {
        val manual = useAndroid(false).copy(customUri = uri)
        return if (uri == null) manual else manual.explicit()
    }

    /** The colour belongs to the button and not to one of its icons, so it stays with every source. */
    fun withInk(ink: IconInk?): PlaybackIconChoice =
            copy(ink = ink).let { if (ink == null) it else it.explicit() }

    private fun explicit(): PlaybackIconChoice =
            if (tap.actionKey != null || own == null) this
            else copy(presses = presses.mapIndexed { index, press ->
                if (index == GESTURE_SINGLE_TAP) press.copy(actionKey = own) else press
            })

    enum class Selection { UNAVAILABLE, NONE, SOME, ALL }

    companion object {
        fun selection(choices: Collection<PlaybackIconChoice>): Selection {
            val buttons = choices.filter { it.visible }
            return when {
                buttons.isEmpty() -> Selection.UNAVAILABLE
                buttons.all { it.android } -> Selection.ALL
                buttons.any { it.android } -> Selection.SOME
                else -> Selection.NONE
            }
        }
    }
}
