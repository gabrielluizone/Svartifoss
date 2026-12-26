package com.svartifoss.snfell.config

import android.view.KeyEvent
import com.svartifoss.snfell.common.CenterButton
import com.svartifoss.snfell.common.ScreenButtons
import com.svartifoss.snfell.common.ScreenQuadrant
import com.svartifoss.snfell.common.SwipeGesture
import com.svartifoss.snfell.common.buttonconfig.ButtonInfo
import com.svartifoss.snfell.common.buttonconfig.GESTURE_DOUBLE_TAP
import com.svartifoss.snfell.common.buttonconfig.GESTURE_LONG_TAP
import com.svartifoss.snfell.common.buttonconfig.GESTURE_SINGLE_TAP

/** What a factory assignment does. [DefaultConfigGenerator] turns each into the action that runs. */
enum class DefaultAction {
    PREVIOUS_TRACK,
    NEXT_TRACK,
    BACK_10_SECONDS,
    FORWARD_10_SECONDS,
    PLAY,
    PAUSE,
    QUEUE,
    LYRICS,
    QUICK_PANEL,
    ACTIONS_MENU,
    VOLUME_SCREEN,
    PROGRESS_SCREEN,
    RESTART_TRACK
}

/**
 * What every control of the watch does on a new install.
 *
 * Nothing here is personal and nothing depends on the phone: the music apps that fill the row while
 * nothing plays come from [DefaultPlayers], and the physical buttons from what the watch reports.
 *
 * The screen does the same thing whether music plays or not, except for the two controls that name
 * a playback state. Someone who has just learned that the left edge goes back should not find it
 * doing something else because they paused.
 *
 * The phone's guide (`tutorial_*`) and the watch's first-run hints (`hint_*`) describe this mapping,
 * so a change here is a change there. `DefaultControlsTest` pins what they say.
 */
object DefaultControls {

    /**
     * The controls every watch has: the four edges, the three swipes, the centre.
     *
     * The double pinch is left to the user. It can run by accident, and the watch only listens for
     * it, which costs battery, once it has an action.
     */
    fun screen(playing: Boolean): Map<ButtonInfo, DefaultAction> = linkedMapOf(
            tap(ScreenQuadrant.LEFT) to DefaultAction.PREVIOUS_TRACK,
            doubleTap(ScreenQuadrant.LEFT) to DefaultAction.BACK_10_SECONDS,
            tap(ScreenQuadrant.RIGHT) to DefaultAction.NEXT_TRACK,
            doubleTap(ScreenQuadrant.RIGHT) to DefaultAction.FORWARD_10_SECONDS,
            tap(ScreenQuadrant.TOP) to DefaultAction.QUEUE,
            hold(ScreenQuadrant.TOP) to DefaultAction.RESTART_TRACK,
            tap(ScreenQuadrant.BOTTOM) to DefaultAction.LYRICS,
            tap(SwipeGesture.UP) to DefaultAction.ACTIONS_MENU,
            tap(SwipeGesture.DOWN) to DefaultAction.VOLUME_SCREEN,
            tap(SwipeGesture.LEFT) to DefaultAction.PROGRESS_SCREEN,
            tap(CenterButton.TAP) to playPause(playing))

    /**
     * The three visible mini buttons.
     *
     * While music plays they open what the edges open, because a visible button is how somebody
     * finds out the queue and the lyrics exist at all. With nothing playing the row holds the
     * phone's music apps instead ([DefaultConfigGenerator]), and falls back to this one on a phone
     * with none, so the row never disappears when the music stops.
     */
    fun miniButtons(): Map<ButtonInfo, DefaultAction> = linkedMapOf(
            tap(ScreenButtons.SLOT_1) to DefaultAction.QUEUE,
            tap(ScreenButtons.SLOT_2) to DefaultAction.LYRICS,
            tap(ScreenButtons.SLOT_3) to DefaultAction.QUICK_PANEL)

    /**
     * The physical buttons among [buttonCodes], the key codes the watch says it has.
     *
     * One spare button plays and pauses. With two or three, the first skips and the last - usually
     * the lower one - plays and pauses. Only a single press is used: a double press would make
     * every single one wait to find out whether a second is coming.
     *
     * Two things a watch can report are left alone. Samsung's Back key is how you leave the player.
     * A bezel that turns in steps comes as a pair of buttons, and unassigned it follows the
     * "Rotary crown / bezel" setting like every other crown, which an assignment here would
     * silently overrule.
     */
    fun hardware(playing: Boolean, buttonCodes: Collection<Int>): Map<ButtonInfo, DefaultAction> {
        val spareButtons = buttonCodes
                .filter { it in KeyEvent.KEYCODE_STEM_1..KeyEvent.KEYCODE_STEM_3 }
                .distinct()
                .sorted()
        val controls = LinkedHashMap<ButtonInfo, DefaultAction>()
        if (spareButtons.size > 1) {
            controls[press(spareButtons.first())] = DefaultAction.NEXT_TRACK
        }
        spareButtons.lastOrNull()?.let { controls[press(it)] = playPause(playing) }
        return controls
    }

    private fun playPause(playing: Boolean) =
            if (playing) DefaultAction.PAUSE else DefaultAction.PLAY

    private fun tap(code: Int) = ButtonInfo(false, code, GESTURE_SINGLE_TAP)
    private fun hold(code: Int) = ButtonInfo(false, code, GESTURE_LONG_TAP)
    private fun doubleTap(code: Int) = ButtonInfo(false, code, GESTURE_DOUBLE_TAP)
    private fun press(code: Int) = ButtonInfo(true, code, GESTURE_SINGLE_TAP)
}
