package com.svartifoss.snfell.common

import org.junit.Assert.assertEquals
import org.junit.Test

class VerseGeometryTest {

    @Test
    fun `awake Verse content is anchored at the centre of the display`() {
        // VerseFace and WatchPreviewView share this anchor. Keeping it at 50% prevents the
        // title-card fallback and the synced lyric reel from drifting below the centre together.
        assertEquals(.5f, FaceGeometry.Verse.BAND_CENTER, 0f)
    }

    @Test
    fun `a long line on a small watch leaves the one before it out of the title`() {
        assertEquals(true, drawsLineBefore(screen = 192f, rows = 1))
        // The letters of the two would be a dp apart with two rows, and on each other with three.
        assertEquals(false, drawsLineBefore(screen = 192f, rows = 2))
        assertEquals(false, drawsLineBefore(screen = 192f, rows = 3))
        assertEquals(false, drawsLineBefore(screen = 207f, rows = 3))
    }

    @Test
    fun `a large watch has room for it over any line`() {
        for (rows in 1..FaceGeometry.Verse.CURRENT_MAX_LINES) {
            assertEquals("$rows rows", true, drawsLineBefore(screen = 233f, rows = rows))
        }
    }

    /** The face's two blocks at their designed sizes, in Google Sans. */
    private fun drawsLineBefore(screen: Float, rows: Int): Boolean {
        val verse = FaceGeometry.Verse
        val headEnd = screen * verse.HEADER_TOP +
                (verse.HEADER_ARTIST_SP + verse.HEADER_TITLE_SP) * GOOGLE_SANS_LINE
        val reel = 2 * (verse.NEIGHBOUR_LINE_HEIGHT_SP + screen * verse.REEL_GAP_FRACTION) +
                verse.CURRENT_LINE_HEIGHT_SP * rows + screen * verse.HAIRLINE_GAP_FRACTION + 1f
        return verse.showsLineBefore(headEnd, screen * verse.BAND_CENTER - reel / 2f)
    }

    private companion object {
        /** Ascent plus descent, in ems. */
        const val GOOGLE_SANS_LINE = 1.252f
    }
}
