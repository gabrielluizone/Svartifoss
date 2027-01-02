package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.scene.SceneFaces
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Previous, play and next at the bottom of the always-on screens that have none of their own, as
 * outlines in the one colour everything has there.
 *
 * One thing at a time is down there: the mini buttons where the theme wants them, else Up Next on the
 * layouts that have it, else these. What a layout draws makes room for them as it does for the mini
 * buttons, see [AmbientRoom].
 */
object AodTransportRow {
    const val COUNT = 3

    /** Which one it is, from the left. */
    const val PREVIOUS = 0
    const val PLAY = 1
    const val NEXT = 2

    private const val DIAMETER_FRACTION = .156f
    private const val GAP_FRACTION = .052f

    /** How much lower the middle one is, on a round screen. */
    private const val SAG_FRACTION = .03f

    /** The size of a picture, as a part of its button. */
    const val GLYPH_FRACTION = .5f

    /** The always-on screens with playback buttons where their player has them. */
    val HAVE_THEIR_OWN: Set<String> = setOf("expressive", "material") + TransportRow.faces

    /** The ones that show Up Next, and progress as a ring that goes with the switch of the buttons. */
    val HAVE_UP_NEXT: Set<String> = HAVE_THEIR_OWN + setOf("poster", "studio", "immersive")

    /** The drawn layouts that have them in the drawing, see `Scene.alwaysOnButtons`. */
    val IN_THE_DRAWING: Set<String> by lazy(LazyThreadSafetyMode.NONE) {
        SceneFaces.ALL.filter { it.scene.alwaysOnButtons.isNotEmpty() }.map { it.key }.toSet()
    }

    /** Whether the switch of the buttons changes something on [style] while mini buttons are there. */
    fun countsWithMiniButtons(style: String): Boolean = style in HAVE_UP_NEXT || style in IN_THE_DRAWING

    /**
     * Whether [style] has them.
     *
     * @param chosen the switch of the theme.
     * @param upNext the switch of Up Next, which some styles have nothing for.
     * @param miniButtons whether those are anywhere on that screen.
     */
    fun isShown(style: String, chosen: Boolean, upNext: Boolean, miniButtons: Boolean): Boolean =
            chosen && !miniButtons && style !in HAVE_THEIR_OWN && style !in IN_THE_DRAWING &&
                    !(upNext && style in HAVE_UP_NEXT)

    fun diameterDp(screenDp: Float): Float = screenDp * DIAMETER_FRACTION

    /** The middle of the button at [index], in dp from the left. */
    fun centreXDp(screenDp: Float, index: Int): Float =
            screenDp / 2f + (index - PLAY) * (DIAMETER_FRACTION + GAP_FRACTION) * screenDp

    /** The same from the top. On a round screen the outer two keep [AmbientGeometry.EDGE_MARGIN_DP]
     *  of dark glass, and play is a little lower. */
    fun centreYDp(screenDp: Float, index: Int, round: Boolean): Float {
        val reach = screenDp / 2f - AmbientGeometry.EDGE_MARGIN_DP - diameterDp(screenDp) / 2f
        if (!round) return screenDp / 2f + reach
        val across = (DIAMETER_FRACTION + GAP_FRACTION) * screenDp
        val outer = screenDp / 2f + sqrt(max(0f, reach * reach - across * across))
        return if (index == PLAY) min(outer + screenDp * SAG_FRACTION, screenDp / 2f + reach) else outer
    }

    /** Where they begin, as a part of the height. */
    fun topFraction(screenDp: Float, round: Boolean): Float =
            (centreYDp(screenDp, PREVIOUS, round) - diameterDp(screenDp) / 2f) / screenDp
}
