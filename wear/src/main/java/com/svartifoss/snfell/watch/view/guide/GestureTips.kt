package com.svartifoss.snfell.watch.view.guide

import android.content.SharedPreferences
import androidx.core.content.edit

/** A short sentence over the player about a gesture nothing on the screen shows. */
internal enum class GestureTip(val key: String) {
    /** The centre has a second press, and most of the app is behind it. */
    QUICK_ACTIONS("quick_actions"),

    /** An edge that changes track moves through the song while it is held. */
    HOLD_AN_EDGE("hold_an_edge"),

    /** The whole list is in the menu, for whoever skipped the lesson. */
    HELP("help")
}

/**
 * Which tip the player shows when it is opened, if any.
 *
 * A tip that keeps coming back is worse than none. The first openings have none, because the lesson
 * was just there. After that there is at most one for each opening, each of them is shown twice in
 * all, and one about something the person already does is never shown.
 */
internal data class GestureTips(
        val openings: Int = 0,
        val shown: Map<GestureTip, Int> = emptyMap(),
        val used: Set<GestureTip> = emptySet()
) {
    /** The tip for this opening, among those that are true on this watch now. */
    fun pick(possible: Set<GestureTip>): GestureTip? {
        if (openings < FIRST_OPENING) return null
        return GestureTip.entries
                .filter { it in possible && it !in used && times(it) < TIMES }
                // The one seen least, so the second of them does not wait for the first to finish.
                .minByOrNull(::times)
    }

    private fun times(tip: GestureTip): Int = shown[tip] ?: 0

    companion object {
        const val FIRST_OPENING = 3
        const val TIMES = 2

        private const val OPENINGS = "gesture_tips_openings"
        private const val SHOWN = "gesture_tip_shown_"
        private const val USED = "gesture_tip_used_"

        fun read(prefs: SharedPreferences) = GestureTips(
                openings = prefs.getInt(OPENINGS, 0),
                shown = GestureTip.entries.associateWith { prefs.getInt(SHOWN + it.key, 0) },
                used = GestureTip.entries.filter { prefs.getBoolean(USED + it.key, false) }.toSet())

        fun countOpening(prefs: SharedPreferences) {
            val openings = prefs.getInt(OPENINGS, 0)
            if (openings < FIRST_OPENING) prefs.edit { putInt(OPENINGS, openings + 1) }
        }

        fun noteShown(prefs: SharedPreferences, tip: GestureTip) =
                prefs.edit { putInt(SHOWN + tip.key, prefs.getInt(SHOWN + tip.key, 0) + 1) }

        fun noteUsed(prefs: SharedPreferences, tip: GestureTip) {
            if (!prefs.getBoolean(USED + tip.key, false)) {
                prefs.edit { putBoolean(USED + tip.key, true) }
            }
        }
    }
}
