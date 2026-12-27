package com.svartifoss.snfell.watch.view

import com.svartifoss.snfell.common.FaceGeometry
import com.svartifoss.snfell.common.RoundScreenText
import com.svartifoss.snfell.watch.view.lyrics.LINE_PROGRESS_WIDTH
import com.svartifoss.snfell.watch.view.lyrics.SIDE_PADDING_DP
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DrawnProgressTest {

    @Test
    fun `the ends of the track are drawn exactly`() {
        assertEquals(0f, DrawnProgress.quantize(0f), 0f)
        assertEquals(1f, DrawnProgress.quantize(1f), 0f)
    }

    @Test
    fun `out of range progress is clamped`() {
        assertEquals(0f, DrawnProgress.quantize(-0.2f), 0f)
        assertEquals(1f, DrawnProgress.quantize(1.4f), 0f)
    }

    /** One animation frame of a three-minute track moves the ring by far less than a step. */
    @Test
    fun `a single frame of ordinary playback is not a visible move`() {
        val oneFrame = 1f / (180f * 60f)
        val start = 0.5f

        assertFalse(DrawnProgress.visiblyMoved(start, start + oneFrame))
    }

    @Test
    fun `the drawn value does keep up with playback`() {
        val oneSecond = 1f / 180f
        val start = 0.25f

        assertTrue(DrawnProgress.visiblyMoved(start, start + oneSecond))
    }

    @Test
    fun `a step is about half a pixel of ring on a large round watch`() {
        val circumferencePx = Math.PI * 480

        assertTrue(circumferencePx / DrawnProgress.STEPS < 0.51)
    }

    @Test
    fun `the bar under a line reaches both of its ends`() {
        assertEquals(0f, DrawnProgress.quantize(0f, DrawnProgress.LINE_STEPS), 0f)
        assertEquals(1f, DrawnProgress.quantize(1f, DrawnProgress.LINE_STEPS), 0f)
    }

    /** On the lyrics screen and on Verse, at 480px: the largest round watch. */
    @Test
    fun `a step of the bar under a line is less than a pixel of it`() {
        val screenDp = 240f
        val verseInset = RoundScreenText.sideInsetFor(
                FaceGeometry.Verse.BAND_TOP, FaceGeometry.Verse.BAND_BOTTOM)
        val bars = mapOf(
                "lyrics" to (screenDp - 2 * SIDE_PADDING_DP) * LINE_PROGRESS_WIDTH,
                "verse" to screenDp * (1f - 2f * verseInset) *
                        FaceGeometry.Verse.HAIRLINE_WIDTH_FRACTION)

        bars.forEach { (screen, widthDp) ->
            val stepPx = widthDp * 2f / DrawnProgress.LINE_STEPS
            assertTrue("$screen: $stepPx px a step", stepPx < 1f)
        }
    }

    /** What its own steps are for: a line lasts seconds, and those of a ring would be crossed on
     *  every one of the sixty frames. */
    @Test
    fun `a line of ordinary length is not redrawn on every frame`() {
        val seconds = 4

        assertTrue(DrawnProgress.LINE_STEPS / seconds < 60)
        assertTrue(DrawnProgress.STEPS / seconds > 60)
    }
}
