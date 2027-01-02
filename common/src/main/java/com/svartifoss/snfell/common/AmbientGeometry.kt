package com.svartifoss.snfell.common

import kotlin.math.asin
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Where the always-on screen keeps the two pieces that share the lower half of the glass: the
 * Up Next pill and the progress ring of the curated layouts.
 *
 * The watch draws them in Compose and the phone's miniature on a Canvas, so the numbers live here.
 * They had already drifted: the watch raised the pill and narrowed it to the round glass, and the
 * miniature went on drawing it lower and wider. Sizes are in dp and a screen is its diameter.
 */
object AmbientGeometry {

    /**
     * Dark glass kept around whatever is lit. Wear OS asks always-on screens to keep 10 pixels
     * clear, 5dp on the watches it ships on, because the panel is moved a little now and then to
     * spare it, by the system and by us.
     */
    const val EDGE_MARGIN_DP = 6f

    /** How far the pill's lower edge rests above the bottom of the screen. */
    const val PILL_BOTTOM_FRACTION = .13f

    /** The pill's width where the glass does not decide it. */
    private const val PILL_WIDTH_FRACTION = .88f

    /**
     * Lower than the awake pill, which has to be tall enough for a finger. Where a tap counts here,
     * it has the room a finger needs around it, and the height given up is what lets the whole
     * outline sit on a round screen without its top edge moving up into the transport row.
     */
    private const val PILL_HEIGHT_FRACTION = .21f
    private const val PILL_MIN_HEIGHT_DP = 40f
    private const val PILL_MAX_HEIGHT_DP = 46f

    /** The ring's distance from the edge, as a fraction of the screen. */
    const val RING_INSET_FRACTION = .16f

    /** Half of the opening the ring has at the bottom when nothing is there, in degrees. */
    private const val RING_OPENING_DEGREES = 40f

    /** Clear space between the ends of the ring and the upper edge of what is below it. */
    private const val RING_TO_PILL_GAP_DP = 5f

    /** Clear space on each side between a line of text and the ring around it. */
    private const val RING_TO_TEXT_GAP_FRACTION = .03f

    /** Where the two lines of the layouts that have them above the middle begin. */
    private const val TOP_TEXT_FRACTION = .20f

    /** Material's ring around play. */
    const val MATERIAL_RING_FRACTION = .30f

    /** The height of those two lines, and of the small clock above them. */
    private const val TOP_TEXT_DP = 37f
    private const val CLOCK_END_DP = 23f
    private const val TEXT_TO_RING_GAP_DP = 3f

    /**
     * Where the title begins, in dp from the top. Material's lines end above its ring: placed by a
     * part of the screen alone, the artist ran through the ring on a small watch.
     *
     * @param aboveRing whether that ring is there.
     */
    fun topTextDp(screenDp: Float, aboveRing: Boolean): Float {
        val designed = screenDp * TOP_TEXT_FRACTION
        if (!aboveRing) return designed
        val ring = screenDp * (1f - MATERIAL_RING_FRACTION) / 2f
        return min(designed, ring - TEXT_TO_RING_GAP_DP - TOP_TEXT_DP).coerceAtLeast(CLOCK_END_DP)
    }

    /**
     * How far a block [heightDp] tall goes up from the middle of the screen to end above the pill or
     * the mini buttons, in dp. Two lines of title are enough to reach them on a small watch.
     */
    fun centredLiftDp(screenDp: Float, heightDp: Float, pillShown: Boolean, rowTop: Float = 1f): Float {
        val limit = screenDp * lowerChromeTop(screenDp, pillShown, rowTop) - RING_TO_PILL_GAP_DP
        return max(0f, (screenDp + heightDp) / 2f - limit)
    }

    /** Where the pill or the mini buttons begin, as a part of the height, or 1 without any. */
    private fun lowerChromeTop(screenDp: Float, pillShown: Boolean, rowTop: Float): Float {
        val pillTop = if (pillShown) 1f - PILL_BOTTOM_FRACTION - pillHeightDp(screenDp) / screenDp else 1f
        return min(pillTop, rowTop)
    }

    fun pillHeightDp(screenDp: Float): Float =
            (screenDp * PILL_HEIGHT_FRACTION).coerceIn(PILL_MIN_HEIGHT_DP, PILL_MAX_HEIGHT_DP)

    /** The widest pill whose outline stays [EDGE_MARGIN_DP] inside a [round] screen. */
    fun pillWidthDp(screenDp: Float, round: Boolean = true): Float {
        val designed = screenDp * PILL_WIDTH_FRACTION
        if (!round) return designed
        val corner = pillHeightDp(screenDp) / 2f
        // The corner is a half circle, so it is inside the glass exactly while its centre is within
        // this distance of the middle of the screen.
        val reach = screenDp / 2f - EDGE_MARGIN_DP - corner
        val below = screenDp * (.5f - PILL_BOTTOM_FRACTION) - corner
        return min(designed, 2f * (sqrt(max(0f, reach * reach - below * below)) + corner))
    }

    /**
     * Where the ring starts, clockwise from three o'clock. It is symmetric about the bottom.
     *
     * @param rowTop where a row of mini buttons begins, as a part of the height, or 1 without one.
     */
    fun ringStartDegrees(screenDp: Float, pillShown: Boolean, rowTop: Float = 1f): Float =
            90f + ringOpening(screenDp, pillShown, rowTop)

    fun ringSweepDegrees(screenDp: Float, pillShown: Boolean, rowTop: Float = 1f): Float =
            360f - 2f * ringOpening(screenDp, pillShown, rowTop)

    /** With something below it the ring stops above that. It used to run on behind the pill. */
    private fun ringOpening(screenDp: Float, pillShown: Boolean, rowTop: Float): Float {
        if (!pillShown && rowTop >= 1f) return RING_OPENING_DEGREES
        val radius = screenDp * (.5f - RING_INSET_FRACTION)
        val lowest = screenDp * (lowerChromeTop(screenDp, pillShown, rowTop) - .5f) - RING_TO_PILL_GAP_DP
        val below = Math.toDegrees(asin((lowest / radius).coerceIn(0f, 1f)).toDouble()).toFloat()
        return max(RING_OPENING_DEGREES, 90f - below)
    }

    /**
     * The middle of a row of [count] circles, [diameterDp] large and [gapDp] apart, that a layout
     * draws [designedDp] from the top. On a [round] screen it is raised until the outer ones keep
     * [EDGE_MARGIN_DP] of dark glass.
     */
    fun circleRowCentreDp(
            screenDp: Float, diameterDp: Float, gapDp: Float, count: Int, designedDp: Float,
            round: Boolean = true
    ): Float {
        if (!round) return designedDp
        val reach = screenDp / 2f - EDGE_MARGIN_DP - diameterDp / 2f
        val outermost = (count - 1) / 2f * (diameterDp + gapDp)
        return min(designedDp, screenDp / 2f + sqrt(max(0f, reach * reach - outermost * outermost)))
    }

    /**
     * How wide text spanning [top]..[bottom] may be inside the ring, as a fraction of the screen.
     * Depths are fractions of the screen from its top.
     */
    fun widthInsideRing(top: Float, bottom: Float): Float {
        val radius = .5f - RING_INSET_FRACTION
        val furthest = max(kotlin.math.abs(top - .5f), kotlin.math.abs(bottom - .5f))
        val half = sqrt(max(0f, radius * radius - furthest * furthest))
        return max(0f, 2f * (half - RING_TO_TEXT_GAP_FRACTION))
    }
}
