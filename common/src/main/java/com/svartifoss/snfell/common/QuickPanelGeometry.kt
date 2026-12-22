package com.svartifoss.snfell.common

import kotlin.math.ceil
import kotlin.math.sqrt

/**
 * The sizes the watch's quick panel lays its composed blocks out with, in dp.
 *
 * Three things have to agree about how big a block is: the watch (which builds real Views), the
 * phone's miniature of it (which draws the same panel on a Canvas) and the editor's fold marker
 * (which says where the first screen ends). The watch's views wrap their content, so none of these
 * heights is ever stated on the wrist - they are the sum of the parts below, and the parts are what
 * the three sides share. Written once here for the reason `FaceGeometry` is: a miniature whose
 * chips are two dp narrower than the real ones is invisible in review and obvious on the wrist.
 *
 * ## One pill per block
 *
 * Every block that is made of several controls (volume, skip and position, tools, the favourites
 * grid) sits on **one** tonal surface - the same row surface the Up Next pill and the actions rows
 * use - and draws its glyphs and text in the colour that surface was chosen for. They used to be
 * bare controls on the backdrop, with the text in the panel's tint, and the tint is picked to read
 * on a pill: a dark ink on a light tonal surface, which on a dark album backdrop is dark text on a
 * dark ground. The block's surface is what makes its legibility a property of the panel's style
 * instead of a property of whichever song is playing.
 */
object QuickPanelGeometry {

    /** Space above every block. */
    const val GAP_DP = 6f

    /** Side padding inside a pill that holds a row of chips, so the first chip's press highlight
     *  does not touch the pill's rounded edge. */
    const val PILL_PADDING_H_DP = 6f

    const val STACK_TITLE_DP = 21f
    const val STACK_ARTIST_DP = 16f
    const val STACK_TITLE_GAP_DP = 3f
    const val STACK_ARTIST_GAP_DP = 5f
    const val STACK_BUTTON_DP = 48f
    const val STACK_NEXT_GAP_DP = 8f
    const val STACK_NEXT_SIDE_DP = 12f
    const val STACK_NEXT_VERTICAL_DP = 6f

    data class TransportStack(
            val top: Float,
            val buttonsTop: Float,
            val buttonWidth: Float,
            val buttonGap: Float,
            val nextTop: Float,
            val nextWidth: Float,
            val nextHeight: Float
    )

    /** One straight action row above an Up Next card sized to the round display at its depth. */
    fun transportStack(
            diameter: Float, count: Int, title: Boolean, artist: Boolean,
            nextHeight: Float, nextCorner: Float, round: Boolean
    ): TransportStack {
        val metadata = (if (title) STACK_TITLE_DP + STACK_TITLE_GAP_DP else 0f) +
                (if (artist) STACK_ARTIST_DP + STACK_ARTIST_GAP_DP else 0f)
        val buttons = if (count > 0) STACK_BUTTON_DP else 0f
        val next = maxOf(STACK_BUTTON_DP, nextHeight)
        val total = metadata + buttons + STACK_NEXT_GAP_DP + next
        val top = (diameter * .87f - total).coerceIn(diameter * .08f, diameter * .15f)
        val nextTop = top + metadata + buttons + STACK_NEXT_GAP_DP

        val gap = if (diameter >= 184f) 8f else 4f
        val buttonWidth = minOf(52f, (diameter - 8f - gap * (count - 1)) / count.coerceAtLeast(1))
        val desiredWidth = diameter * .72f
        val width = if (round) {
            val radius = diameter / 2f
            val corner = nextCorner.coerceIn(0f, next / 2f)
            val safeRadius = radius - corner - 4f
            val outerY = maxOf(nextTop + next - radius - corner, 0f)
            val chord = 2f * (corner + sqrt((safeRadius * safeRadius - outerY * outerY).coerceAtLeast(0f)))
            minOf(desiredWidth, maxOf(diameter * .54f, chord))
        } else desiredWidth
        return TransportStack(top, top + metadata, buttonWidth, gap, nextTop, width, next)
    }

    // --- Volume ---

    const val VOLUME_HEIGHT_DP = 56f

    /** The touch target of the lower/raise buttons: 48dp, the least a finger can be asked to hit. */
    const val STEPPER_DP = 48f
    const val STEPPER_GLYPH_DP = 22f
    const val VOLUME_PADDING_H_DP = 4f

    /**
     * The level bar. It used to share the middle with the percentage, over it; with the number gone
     * the bar has the whole stretch between the two buttons to itself and can be a little thicker.
     */
    const val VOLUME_BAR_DP = 10f

    // --- Skip and position ---

    /** Above the readout row, inside the pill. */
    const val SEEK_READOUT_TOP_DP = 10f

    /** The readout row: the time played, the bar, and the track's length, side by side. */
    const val SEEK_READOUT_ROW_DP = 16f

    /** Between the readout row and the chips. */
    const val SEEK_READOUT_GAP_DP = 4f

    /** The readout and the space around it, above the chips. */
    const val SEEK_READOUT_DP = SEEK_READOUT_TOP_DP + SEEK_READOUT_ROW_DP + SEEK_READOUT_GAP_DP

    /** The bar's thickness, and the space between it and each of the two times. */
    const val SEEK_BAR_DP = 6f
    const val SEEK_BAR_MARGIN_DP = 8f

    /** How far the readout row sits in from the pill's own padding, so the times clear its corners. */
    const val SEEK_READOUT_INSET_DP = 12f

    /** Above the chips when there is no readout. */
    const val SEEK_PADDING_TOP_DP = 4f
    const val SEEK_CHIP_DP = 48f
    const val SEEK_GLYPH_DP = 28f
    const val SEEK_PADDING_BOTTOM_DP = 4f

    /** Four chips is the most a round screen holds at a finger-sized width. */
    const val SEEK_CHIPS_ACROSS = 4

    // --- Tools ---

    const val TOOLS_PER_ROW = 4
    const val TOOLS_MIN_COLUMNS = 3
    const val TOOLS_PADDING_V_DP = 6f
    const val TOOL_CHIP_DP = 56f
    const val TOOL_GLYPH_DP = 20f

    // --- Favourites grid ---

    const val FAVORITES_COLUMNS = 3
    const val FAVORITES_PADDING_V_DP = 8f
    const val FAVORITES_ART_DP = 54f
    const val FAVORITES_LABEL_GAP_DP = 3f
    const val FAVORITES_LABEL_DP = 12f
    const val FAVORITES_ROW_GAP_DP = 6f

    // --- Lyric ---

    /** The line being sung over the next one, inside one pill. */
    const val LYRIC_HEIGHT_DP = 66f
    const val LYRIC_PADDING_H_DP = 14f
    const val LYRIC_PADDING_V_DP = 8f

    /** Height of the lyric block, gap included. */
    fun lyricBlockDp(): Float = GAP_DP + LYRIC_HEIGHT_DP

    /** Height of the volume block, gap included. */
    fun volumeBlockDp(): Float = GAP_DP + VOLUME_HEIGHT_DP

    /** Height of the skip-and-position block, gap included. */
    fun seekBlockDp(showsReadout: Boolean): Float =
            GAP_DP + (if (showsReadout) SEEK_READOUT_DP else SEEK_PADDING_TOP_DP) +
                    SEEK_CHIP_DP + SEEK_PADDING_BOTTOM_DP

    /** How many tool chips share a line: as many as there are, but never fewer than the minimum
     *  width a chip is sized for, so two tools are not blown up to half the screen each. */
    fun toolColumns(tools: Int): Int =
            tools.coerceAtMost(TOOLS_PER_ROW).coerceAtLeast(TOOLS_MIN_COLUMNS)

    fun toolRows(tools: Int): Int = ceil(tools / TOOLS_PER_ROW.toFloat()).toInt()

    /** Height of the tools block, gap included. */
    fun toolsBlockDp(tools: Int): Float =
            GAP_DP + TOOLS_PADDING_V_DP * 2 + toolRows(tools) * TOOL_CHIP_DP

    fun favoriteRows(entries: Int): Int = ceil(entries / FAVORITES_COLUMNS.toFloat()).toInt()

    /** One line of the favourites grid: the cover and the name beneath it. */
    const val FAVORITES_LINE_DP = FAVORITES_ART_DP + FAVORITES_LABEL_GAP_DP + FAVORITES_LABEL_DP

    /** Height of the favourites grid, gap included; nothing starred takes no room at all. */
    fun favoritesGridBlockDp(entries: Int): Float {
        if (entries <= 0) return 0f
        val rows = favoriteRows(entries)
        return GAP_DP + FAVORITES_PADDING_V_DP * 2 + rows * FAVORITES_LINE_DP +
                (rows - 1) * FAVORITES_ROW_GAP_DP
    }
}
