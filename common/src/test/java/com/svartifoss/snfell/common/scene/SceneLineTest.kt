package com.svartifoss.snfell.common.scene

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneLineTest {
    private fun line(part: SceneLine.Part, y: Float, size: Float, top: Float, lines: Int = 1) =
            SceneLine(part, y = y, size = size, color = -1, width = 100f, top = top, lines = lines)

    @Test
    fun `a line grows and shrinks with the screen`() {
        val title = line(SceneLine.Part.TITLE, y = 180f, size = 19f, top = 150f)
        assertEquals(19f, title.sizeAt(1f, setting = 1f), .001f)
        assertEquals(19f * 240f / 225f, title.sizeAt(240f / 225f, setting = 1f), .001f)
        assertEquals(19f * 192f / 225f, title.sizeAt(192f / 225f, setting = 1f), .001f)
    }

    @Test
    fun `a small screen stops at the smallest size that can be read`() {
        val artist = line(SceneLine.Part.ARTIST, y = 200f, size = 11f, top = 184f)
        assertEquals(10f, artist.sizeAt(192f / 225f, setting = 1f), .001f)
    }

    @Test
    fun `the user's size stops where the line would leave its place`() {
        val title = line(SceneLine.Part.TITLE, y = 180f, size = 19f, top = 156f)
        // What comes out is multiplied by the setting afterwards.
        val drawn = title.sizeAt(1f, setting = 3f) * 3f
        assertEquals((180f - 156f) / .8f, drawn, .001f)
        assertEquals(19f * 1.2f, title.sizeAt(1f, setting = 1.2f) * 1.2f, .001f)
    }

    @Test
    fun `only the time takes a hyphen, and only in a family without a minus sign`() {
        val time = line(SceneLine.Part.TIME, y = 160f, size = 12f, top = 150f).copy(text = "−1:23")
        assertEquals("-1:23", time.timedIn("press_start_2p").text)
        for (family in listOf("inter", "google_sans", null)) assertSame(time, time.timedIn(family))
        val title = time.copy(part = SceneLine.Part.TITLE)
        assertSame(title, title.timedIn("press_start_2p"))
    }

    @Test
    fun `two lines share the room`() {
        val one = line(SceneLine.Part.TITLE, y = 130f, size = 30f, top = 90f)
        val two = line(SceneLine.Part.TITLE, y = 130f, size = 30f, top = 90f, lines = 2)
        assertTrue(two.sizeAt(1f, setting = 1f) < one.sizeAt(1f, setting = 1f))
    }

    @Test
    fun `the clock is written in the scene's ink on light paper, unless a colour was chosen for it`() {
        val white = 0xB3FFFFFF.toInt()
        val onPaper = line(SceneLine.Part.CLOCK, y = 20f, size = 12f, top = 9f).copy(color = 0x802A2016.toInt())
        val onBlack = onPaper.copy(color = 0xB3FFF0DC.toInt())
        assertEquals("as clear as the setting has it", 0xB32A2016.toInt(), onPaper.clockIn(white))
        assertEquals(white, onBlack.clockIn(white))
        val chosen = 0xFFE2504A.toInt()
        assertEquals(chosen, onPaper.clockIn(chosen))
    }
}
