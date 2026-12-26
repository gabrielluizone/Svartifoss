package com.svartifoss.snfell.common

/**
 * Pseudo screen-button for the always-present center-tap zone of the watch's now-playing
 * screen. Same ButtonInfo/PhoneAction pipeline as [ScreenQuadrant] (0..3), [SwipeGesture] (4..6),
 * [ScreenButtons] (7..9) and [QuickPanelButtons] (10..13) - this code continues that range.
 *
 * A double tap defaults to Quick actions when unassigned. The long press uses the global
 * [MiscPreferences.WEAR_CENTER_LONG_PRESS] setting in both playback states.
 */
object CenterButton {
    const val TAP = 14
}
