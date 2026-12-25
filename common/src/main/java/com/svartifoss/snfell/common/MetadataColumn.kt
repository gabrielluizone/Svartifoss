package com.svartifoss.snfell.common

/**
 * What the Metadata layout has room for: its cover, title and artist, and as many rows as end where
 * the round glass is still wide enough for them. The watch and the miniature measure their own text
 * and both ask here, since a row counted a little too short is one the edge of the screen cuts.
 */
object MetadataColumn {
    private const val TOP = .06f
    private const val BOTTOM = .86f
    private const val CLOCK_LEADING = 1.2f

    /** Where the column starts, and which rows it has, by their place in the list. */
    data class Fit(val top: Float, val rows: List<Int>)

    /**
     * Everything is in pixels of a [screen] whose dp is [density] pixels. [clockScale] is the size
     * the user gave the clock at the top, or null when it is hidden.
     *
     * The column is centred, and a long one moves up before it loses a row. One that does not fit
     * leaves its room to a shorter one further down.
     */
    fun fit(screen: Float, density: Float, header: Float, rows: List<Float>, clockScale: Float?): Fit {
        val clock = if (clockScale == null) 0f else density *
                (FaceGeometry.Classic.CLOCK_TOP_PADDING_DP +
                        FaceGeometry.Classic.CLOCK_SP * CLOCK_LEADING * clockScale)
        val top = maxOf(screen * TOP, clock)
        val bottom = screen * BOTTOM
        var height = header
        val shown = rows.indices.filter { index ->
            (top + height + rows[index] <= bottom).also { fits -> if (fits) height += rows[index] }
        }
        return Fit(((screen - height) / 2f).coerceAtMost(bottom - height).coerceAtLeast(top), shown)
    }
}
