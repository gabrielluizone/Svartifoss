package com.svartifoss.snfell.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MetadataColumnTest {
    private val geo = FaceGeometry.Metadata
    private val row = geo.VALUE_SP * geo.VALUE_LINE_HEIGHT + 2f * geo.ROW_PADDING_DP

    /** The cover, a title of [titleLines] and the artist, in dp of a watch [screen] dp wide. */
    private fun header(screen: Float, titleLines: Int = 1) =
            screen * (geo.COVER_FRACTION + geo.COVER_GAP_FRACTION + geo.TABLE_GAP_FRACTION) +
                    geo.TITLE_LINE_HEIGHT_SP * titleLines + geo.ARTIST_SP * 1.2f

    private fun fit(screen: Float, header: Float, rows: List<Float>, clock: Float? = null) =
            MetadataColumn.fit(screen, 1f, header, rows, clock)

    @Test
    fun `the last row ends where the glass still holds its width`() {
        val column = 1f - 2f * RoundScreenText.sideInsetFor(geo.TABLE_TOP, geo.TABLE_BOTTOM)
        for (screen in listOf(180f, 192f, 210f, 227f, 240f)) for (lines in 1..2) for (clock in listOf(null, 1f)) {
            val header = header(screen, lines)
            val fit = fit(screen, header, List(20) { row }, clock)
            // The writing stands about a fifth of a line above the end of its row.
            val inkEnds = (fit.top + header + row * (fit.rows.size - .2f)) / screen
            assertTrue("$screen dp, $lines, $clock: $inkEnds",
                    2f * RoundScreenText.halfChordAt(inkEnds) >= column)
            // With the clock on, a title of two lines leaves the smallest watch a table of two rows.
            val expected = if (clock == null && lines == 1) 4 else 2
            assertTrue("$screen dp, $lines, $clock shows ${fit.rows.size}", fit.rows.size >= expected)
        }
    }

    @Test
    fun `a short table stays in the middle of the screen`() {
        val header = header(192f)
        val fit = fit(192f, header, listOf(row, row))
        assertEquals((192f - header - 2f * row) / 2f, fit.top, .01f)
        assertEquals(listOf(0, 1), fit.rows)
    }

    @Test
    fun `a tall row gives its place to the shorter ones after it`() {
        val fit = fit(192f, header(192f), listOf(row, 100f, row, row))
        assertEquals(listOf(0, 2, 3), fit.rows)
    }

    @Test
    fun `the column stays below the clock`() {
        val many = List(20) { row }
        val hidden = fit(192f, header(192f), many)
        val shown = fit(192f, header(192f), many, clock = 1f)
        assertTrue(shown.top >= 23f)
        assertTrue(shown.rows.size <= hidden.rows.size)
        assertTrue(fit(192f, header(192f), many, clock = 1.5f).top > shown.top)
    }
}
