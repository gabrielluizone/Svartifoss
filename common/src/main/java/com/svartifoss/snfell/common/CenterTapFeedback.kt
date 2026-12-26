package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.actions.StandardActions

/**
 * What a tap in the middle of the screen answers with. One rule for every layout, drawn by the host
 * above whatever the layout painted, as the answer to a tap on the four sides already is: a ring
 * when the finger lands and, with *Flash icon on tap* on, the icon of what the tap did.
 *
 * Each layout used to draw its own. Some flashed play or pause, some only a ring and Carousel
 * nothing, and in one layout a tap a little off the centre was answered differently from one on it,
 * because the host takes the part of the circle that the layout's own button does not.
 */
object CenterTapFeedback {

    /**
     * The layouts that keep their play and pause mark in the middle. It changes under the finger,
     * and a second one over it would only hide the change.
     */
    private val MARK_IN_THE_MIDDLE =
            setOf("expressive", "material", "vinyl", "halo", "eclipse") + TransportRow.faces

    /** The layouts whose button in the middle moves when it is pressed, so a ring adds nothing. */
    private val BUTTON_MOVES = setOf("expressive") + TransportRow.faces

    fun drawsRing(face: String): Boolean = face !in BUTTON_MOVES

    /**
     * Whether the icon has anything to say that the layout does not already show.
     *
     * @param actionKey the action assigned to a tap in the middle, null for play or pause
     * @param markShown whether the layout is drawing its own mark at all
     * @param textShown whether it is drawing a title or an artist: without either, Aurora's button
     *   moves to the middle
     */
    fun showsIcon(face: String, actionKey: String?, markShown: Boolean, textShown: Boolean): Boolean {
        val markInTheMiddle = face in MARK_IN_THE_MIDDLE || face == "aurora" && !textShown
        return !(markShown && markInTheMiddle && mark(actionKey, playing = false) != null)
    }

    /**
     * The mark for what a tap with this action does, or null when the action has an icon of its
     * own. Read it before the tap is carried out: while music plays the tap pauses it, so the mark
     * is pause.
     */
    fun mark(actionKey: String?, playing: Boolean): TransportMark? = when (actionKey) {
        null, StandardActions.ACTION_PLAY_PAUSE ->
            if (playing) TransportMark.PAUSE else TransportMark.PLAY
        StandardActions.ACTION_PLAY -> TransportMark.PLAY
        StandardActions.ACTION_PAUSE -> TransportMark.PAUSE
        else -> null
    }
}
