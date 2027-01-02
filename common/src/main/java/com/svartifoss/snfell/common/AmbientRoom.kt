package com.svartifoss.snfell.common

/**
 * Room for the buttons at the bottom of an always-on screen that was drawn to fill it: the mini buttons,
 * or those of [AodTransportRow].
 *
 * Most of these screens have their text in the lower half, which is where the buttons go, and nothing
 * of a layout is seen inside a button: it took the title away. What is drawn moves up as far as it can and
 * gets smaller only when that is not enough, because text on a dim screen cannot spare much.
 *
 * All of it in parts of the height, for the watch and the phone's miniature alike.
 */
object AmbientRoom {

    /**
     * What becomes of the drawing: [scale] about the middle of its upper edge, and then [shift] down,
     * which is negative for up.
     */
    data class Place(val scale: Float, val shift: Float)

    val WHOLE = Place(1f, 0f)

    /** The upper and the lower end of what each style draws on a 192 dp screen, the smallest there
     *  is. A larger one has the same text on more glass. The styles that are not here make room for
     *  the buttons themselves, or end above any row of them. */
    private val EXTENT = mapOf(
            "chrono" to (.28f to .77f),
            "minute_ring" to (.30f to .74f),
            "hex_frame" to (.30f to .74f),
            "carousel" to (.17f to .85f),
            "split" to (.65f to .89f),
            "artist" to (.58f to .88f),
            "ribbon" to (.19f to .87f),
            "frame" to (.19f to .80f))

    /** The styles whose outline follows the glass and stays. Only what they write makes room. */
    private val OUTLINE_STAYS = setOf("minute_ring", "hex_frame")

    /** Whether [text], the place the theme gives the text of [style], is another one than the numbers
     *  above have. There the block keeps clear of the buttons by itself. */
    private fun isElsewhere(style: String, text: TextBlockPosition): Boolean = when (style) {
        "chrono", "minute_ring", "hex_frame" ->
            text == TextBlockPosition.TOP || text == TextBlockPosition.BOTTOM
        "artist" -> text != TextBlockPosition.FOLLOW
        else -> false
    }

    /** The end of the small clock, which is above these screens and does not move. */
    private const val CLOCK_END = .13f

    /** The same with the date and the battery at its sides, which come down with the glass. */
    private const val NOTES_END = .16f

    /** The line of the date and the battery over a large clock, see [AodClockNotes]. */
    private const val NOTES = .07f

    /** Dark glass between the last line and the buttons. */
    private const val GAP = .019f

    /** The same under a drawn layout, whose last line is often that of the progress. */
    private const val SCENE_GAP = .028f

    fun outlineStays(style: String): Boolean = style in OUTLINE_STAYS

    /**
     * Where [style] goes when the buttons begin at [rowTop], which is 1 without any at the bottom,
     * and the theme puts its text at [text].
     */
    fun of(
            style: String, rowTop: Float, text: TextBlockPosition = TextBlockPosition.FOLLOW,
            notes: Boolean = false
    ): Place {
        if (isElsewhere(style, text)) return WHOLE
        val (top, end) = EXTENT[style] ?: return WHOLE
        if (!notes) return fit(top, end, CLOCK_END, rowTop)
        if (!AodStandaloneStyles.isStandalone(style)) return fit(top, end, NOTES_END, rowTop)
        // The line over a large clock makes a block in the middle longer at both its ends.
        return fit(top - NOTES / 2f, end + NOTES / 2f, CLOCK_END, rowTop)
    }

    /** The same for a screen that is drawn from [top] to [end], parts of the height, below the small clock. */
    fun fit(top: Float, end: Float, rowTop: Float): Place = fit(top, end, CLOCK_END, rowTop)

    /**
     * How large a drawn layout is when the buttons begin at [rowTop] and its last line of text ends at
     * [textEnd]. Many of them have a ring along the glass, which would leave it if the drawing moved,
     * so they stay at the top of the screen and get smaller. The buttons cover the lines behind them.
     */
    fun sceneScale(textEnd: Float, rowTop: Float): Float {
        if (rowTop >= 1f || textEnd <= 0f) return 1f
        return ((rowTop - SCENE_GAP) / textEnd).coerceIn(LEAST_SCALE, 1f)
    }

    private fun fit(top: Float, end: Float, from: Float, rowTop: Float): Place {
        val limit = rowTop - GAP
        if (rowTop >= 1f || end <= limit) return WHOLE
        if (end - top <= limit - from) return Place(1f, limit - end)
        val scale = ((limit - from) / (end - top)).coerceAtLeast(LEAST_SCALE)
        return Place(scale, from - top * scale)
    }

    private const val LEAST_SCALE = .6f
}
