package com.svartifoss.snfell.common

/**
 * What a tap on the always-on screen does.
 *
 * Wear OS 6 keeps the app on the glass while the watch is dimmed, and its own media controls answer
 * to the first tap there. Wear OS 5 also hands the app the tap that wakes the screen, but there it is
 * most often made to see the time, and the play button is where that finger lands. Before that the
 * system keeps the tap for itself, whatever is chosen here. See [WearPlatform].
 */
enum class AodTap(val token: String) {
    /** The buttons work where Wear OS itself works that way. Elsewhere the tap only wakes the watch. */
    AUTOMATIC("auto"),

    /** It only wakes the watch. */
    WAKE("wake"),

    /** A button that is drawn there does what it does on the player. Beside them the tap only wakes. */
    BUTTONS("buttons"),

    /** As [BUTTONS], and the rest of the screen does what that place does on the player. */
    PLAYER("player");

    /** What it comes to on a watch of [apiLevel], which is never [AUTOMATIC]. */
    fun on(apiLevel: Int): AodTap = when {
        this != AUTOMATIC -> this
        WearPlatform.worksWhileDimmed(apiLevel) -> BUTTONS
        else -> WAKE
    }

    companion object {
        fun fromPref(value: String?): AodTap = entries.firstOrNull { it.token == value } ?: AUTOMATIC
    }
}
