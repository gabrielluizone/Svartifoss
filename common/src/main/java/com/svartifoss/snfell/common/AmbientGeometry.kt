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

    /**
     * From this size on a round watch is a large one, by Google's own breakpoint. The pill is made for
     * each of the two.
     *
     * On a large one it is as wide and as low as it always was, and the round glass cuts its lower
     * corners. Snafell wants it so: the small lozenge that stood there for a while was worse. On a
     * small one it is whole. Google turned the watch app down once for what a small round watch cut
     * off, and that is the watch they look at.
     */
    const val LARGE_ROUND_DP = 225f

    private const val PILL_WIDTH_FRACTION = .88f
    private const val PILL_BOTTOM_FRACTION = .06f
    private const val PILL_HEIGHT_FRACTION = .25f
    private const val PILL_MIN_HEIGHT_DP = 44f
    private const val PILL_MAX_HEIGHT_DP = 52f

    private const val WHOLE_PILL_BOTTOM_FRACTION = .10f
    private const val WHOLE_PILL_ALONE_BOTTOM_FRACTION = .13f
    private const val WHOLE_PILL_HEIGHT_FRACTION = .2f

    /** The space beside its words, and how far under its middle the second line and the icon end. */
    private const val PILL_PADDING_DP = 12f
    private const val PILL_WORDS_END_DP = 13f
    private const val PILL_ICON_END_DP = 5f

    /** What the queue icon leaves empty at its left, as a part of its size. */
    private const val PILL_ICON_INSET = .125f

    /** The least there is between play and the pill. */
    private const val PLAY_TO_PILL_GAP_DP = 8f

    /** What plays and pauses over the pill, or nothing. */
    enum class Play { NONE, COOKIE, RING, CIRCLE }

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

    /** The circle around the play mark of the other layouts that have one, from its middle. */
    const val CENTRE_RADIUS_FRACTION = .12f

    /** How far from that middle the ones before and after it are, and how large. */
    const val CENTRE_SIDE_FRACTION = .225f
    const val CENTRE_SIDE_ICON_FRACTION = .125f

    /** What the line around Expressive's cookie stays inside its box. */
    private const val COOKIE_RING_INSET_DP = 3f

    /** From the top of the title to the foot of the artist's letters. */
    private const val WRITTEN_DP = 33.5f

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
    fun centredLiftDp(screenDp: Float, heightDp: Float, pillTopDp: Float?, rowTop: Float = 1f): Float {
        val limit = lowerChromeTopDp(screenDp, pillTopDp, rowTop) - RING_TO_PILL_GAP_DP
        return max(0f, (screenDp + heightDp) / 2f - limit)
    }

    /** Where the pill or the mini buttons begin, in dp from the top, or the bottom without any. */
    private fun lowerChromeTopDp(screenDp: Float, pillTopDp: Float?, rowTop: Float): Float =
            min(pillTopDp ?: screenDp, screenDp * rowTop)

    /**
     * Up Next on one screen, in dp. [iconStart] and [wordsEnd] are from its own ends, and its words
     * begin [gap] after an icon [icon] large.
     */
    data class Pill(
            val top: Float, val width: Float, val height: Float,
            val iconStart: Float, val icon: Float, val gap: Float, val wordsEnd: Float)

    /**
     * Play has the artist as far above it as the pill below, and where that line nearly touches it, on
     * a small watch, the pill still keeps its distance. Without [play] it is as low as it goes.
     */
    fun pill(screenDp: Float, play: Play, round: Boolean = true): Pill {
        val whole = round && screenDp < LARGE_ROUND_DP
        val height = if (whole) screenDp * WHOLE_PILL_HEIGHT_FRACTION
                else (screenDp * PILL_HEIGHT_FRACTION).coerceIn(PILL_MIN_HEIGHT_DP, PILL_MAX_HEIGHT_DP)
        val bottom = when {
            !whole -> PILL_BOTTOM_FRACTION
            play == Play.NONE -> WHOLE_PILL_ALONE_BOTTOM_FRACTION
            else -> WHOLE_PILL_BOTTOM_FRACTION
        }
        val top = min(screenDp * (1f - bottom) - height, underPlayDp(screenDp, play))
        if (!round) return Pill(top, screenDp * PILL_WIDTH_FRACTION, height,
                PILL_PADDING_DP, 24f, 10f, PILL_PADDING_DP)

        val middle = top + height / 2f - screenDp / 2f
        if (whole) {
            // Its corner is a half circle, so it is on the glass exactly while the centre of that is
            // within this distance of the middle of the screen.
            val corner = height / 2f
            val reach = screenDp / 2f - EDGE_MARGIN_DP - corner
            val width = min(screenDp * PILL_WIDTH_FRACTION, 2f * (chord(reach, middle) + corner))
            return Pill(top, width, height, 11f, 19f, 7f, PILL_PADDING_DP)
        }
        // The glass cuts the outline here, and neither the icon nor a word.
        val width = screenDp * PILL_WIDTH_FRACTION
        val glass = screenDp / 2f - EDGE_MARGIN_DP
        val icon = 24f
        return Pill(top, width, height,
                max(PILL_PADDING_DP, width / 2f - chord(glass, middle + PILL_ICON_END_DP) - icon * PILL_ICON_INSET),
                icon, 10f,
                max(PILL_PADDING_DP, width / 2f - chord(glass, middle + PILL_WORDS_END_DP)))
    }

    /** As far below play as the artist is above it, or nowhere without it. */
    private fun underPlayDp(screenDp: Float, play: Play): Float {
        val radius = when (play) {
            Play.NONE -> return Float.MAX_VALUE
            Play.COOKIE -> FaceGeometry.Expressive.ringBoxDp(screenDp) / 2f - COOKIE_RING_INSET_DP
            Play.RING -> screenDp * MATERIAL_RING_FRACTION / 2f
            Play.CIRCLE -> screenDp * CENTRE_RADIUS_FRACTION
        }
        val artistEnd = WRITTEN_DP + if (play == Play.COOKIE) screenDp * FaceGeometry.Expressive.TEXT_TOP_FRACTION
                else topTextDp(screenDp, aboveRing = play == Play.RING)
        val gap = max(PLAY_TO_PILL_GAP_DP, screenDp / 2f - radius - artistEnd)
        return screenDp / 2f + radius + gap
    }

    /** Half of what a circle of [radius] has across, [below] its middle. */
    private fun chord(radius: Float, below: Float): Float = sqrt(max(0f, radius * radius - below * below))

    /**
     * Where the ring starts, clockwise from three o'clock. It is symmetric about the bottom.
     *
     * @param rowTop where a row of mini buttons begins, as a part of the height, or 1 without one.
     */
    fun ringStartDegrees(screenDp: Float, pillTopDp: Float?, rowTop: Float = 1f): Float =
            90f + ringOpening(screenDp, pillTopDp, rowTop)

    fun ringSweepDegrees(screenDp: Float, pillTopDp: Float?, rowTop: Float = 1f): Float =
            360f - 2f * ringOpening(screenDp, pillTopDp, rowTop)

    /** With something below it the ring stops above that. It used to run on behind the pill. */
    private fun ringOpening(screenDp: Float, pillTopDp: Float?, rowTop: Float): Float {
        if (pillTopDp == null && rowTop >= 1f) return RING_OPENING_DEGREES
        val radius = screenDp * (.5f - RING_INSET_FRACTION)
        val lowest = lowerChromeTopDp(screenDp, pillTopDp, rowTop) - screenDp / 2f - RING_TO_PILL_GAP_DP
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
