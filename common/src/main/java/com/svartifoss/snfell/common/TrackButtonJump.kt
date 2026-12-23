package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.actions.StandardActions

/**
 * What the previous and next buttons do while something long plays: they move inside it instead of
 * leaving it.
 *
 * The phone decides, since only the phone can see what is playing and in which app (`ContentKind`
 * there), and sends the two amounts with the music state. The watch applies them, because it draws
 * the result of a press before the phone has answered it.
 */
data class TrackButtonJump(val backSeconds: Int, val forwardSeconds: Int) {

    /** The jump a button with this action makes, negative for back, or null when the action is not
     *  a change of track. */
    fun secondsFor(actionKey: String?): Int? = when (actionKey) {
        StandardActions.ACTION_SKIP_TO_PREV -> -backSeconds
        StandardActions.ACTION_SKIP_TO_NEXT -> forwardSeconds
        else -> null
    }

    companion object {
        /**
         * Null, which leaves the buttons changing tracks, for the zeros of a state that says
         * nothing and for an amount [SeekGlyphs] cannot draw: the button has to show what it does.
         */
        fun of(backSeconds: Int, forwardSeconds: Int): TrackButtonJump? =
                if (SeekGlyphs.back(backSeconds) != null &&
                        SeekGlyphs.forward(forwardSeconds) != null) {
                    TrackButtonJump(backSeconds, forwardSeconds)
                } else {
                    null
                }
    }
}
