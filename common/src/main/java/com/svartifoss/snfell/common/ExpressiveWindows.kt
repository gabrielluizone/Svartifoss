package com.svartifoss.snfell.common

import com.matejdro.wearutils.preferences.definition.PreferenceDefinition

/**
 * Which parts of Material 3 Expressive the watch's windows wear: the queue, the menu and its lists,
 * the themes, a shortcut's page and the lyrics.
 *
 * It is a look beside the app's own, off until somebody turns it on. Each part can be left out of
 * it, so the arrow back to the top can be had without the rest. All of this says how every window
 * behaves and not what a theme looks like, which is why the settings are global and no theme
 * carries them.
 */
data class ExpressiveWindows(
        /** The scroll bar in three pieces - see [ScrollBarShape]. */
        val scrollBar: Boolean,
        /** The clock on a pill of its own, which leaves with the scroll and comes back. */
        val clock: Boolean,
        /** What goes on a list past its end as a button that grows from the foot of the screen. */
        val edgeButton: Boolean,
        /** An arrow back to the top at the end of a long list. */
        val backToTop: Boolean
) {
    /** Whether a list of [rows] is long enough for the arrow to save anything. */
    fun offersBackToTop(rows: Int): Boolean = backToTop && rows >= BACK_TO_TOP_ROWS

    companion object {
        /** The app's own look. */
        val OFF = ExpressiveWindows(
                scrollBar = false,
                clock = false,
                edgeButton = false,
                backToTop = false)

        /** The settings of the parts, in the order the phone lists them. */
        val PARTS: List<PreferenceDefinition<Boolean>> = listOf(
                MiscPreferences.WEAR_WINDOWS_SCROLL_BAR,
                MiscPreferences.WEAR_WINDOWS_CLOCK,
                MiscPreferences.WEAR_WINDOWS_EDGE_BUTTON,
                MiscPreferences.WEAR_WINDOWS_BACK_TO_TOP)

        fun read(isOn: (PreferenceDefinition<Boolean>) -> Boolean): ExpressiveWindows {
            if (!isOn(MiscPreferences.WEAR_WINDOWS_EXPRESSIVE)) return OFF
            return ExpressiveWindows(
                    scrollBar = isOn(MiscPreferences.WEAR_WINDOWS_SCROLL_BAR),
                    clock = isOn(MiscPreferences.WEAR_WINDOWS_CLOCK),
                    edgeButton = isOn(MiscPreferences.WEAR_WINDOWS_EDGE_BUTTON),
                    backToTop = isOn(MiscPreferences.WEAR_WINDOWS_BACK_TO_TOP))
        }

        /** About two screens of rows: below that the top is one flick away. */
        const val BACK_TO_TOP_ROWS = 8

        // The arrow, drawn and as the finger finds it.
        const val BACK_TO_TOP_WIDTH_DP = 52f
        const val BACK_TO_TOP_HEIGHT_DP = 32f
        const val BACK_TO_TOP_ICON_DP = 22f
        const val BACK_TO_TOP_TARGET_DP = 48f
        const val BACK_TO_TOP_LINE_DP = 1f
        const val BACK_TO_TOP_LINE_ALPHA = .32f

        /** The foot of a list with nothing after it: the last row clears the curve of the glass. */
        const val LIST_FOOT_DP = 30f

        /** The plate under the clock, in black or white, whichever its ink is not. */
        const val CLOCK_PLATE_ALPHA = .85f

        /** Between the plate and the rim of the glass. */
        const val CLOCK_MARGIN_DP = 2f
    }
}
