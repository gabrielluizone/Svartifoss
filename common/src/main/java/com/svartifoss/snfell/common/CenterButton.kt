package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.buttonconfig.ButtonInfo
import com.svartifoss.snfell.common.buttonconfig.GESTURE_LONG_TAP

/**
 * Pseudo screen-button for the always-present center-tap zone of the watch's now-playing
 * screen. Same ButtonInfo/PhoneAction pipeline as [ScreenQuadrant] (0..3), [SwipeGesture] (4..6),
 * [ScreenButtons] (7..9) and [QuickPanelButtons] (10..13) - this code continues that range.
 *
 * None of its presses is ever without an action. Unassigned, a tap plays and pauses, a double tap
 * opens Quick actions and a long press does what [MiscPreferences.WEAR_CENTER_LONG_PRESS] says.
 */
object CenterButton {
    const val TAP = 14

    /** Holding the centre, which takes any action, as the other presses do. */
    fun hold() = ButtonInfo(false, TAP, GESTURE_LONG_TAP)
}
