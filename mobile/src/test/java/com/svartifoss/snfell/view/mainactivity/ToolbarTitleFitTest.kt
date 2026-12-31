package com.svartifoss.snfell.view.mainactivity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolbarTitleFitTest {
    private val full = 54f

    @Test
    fun `a title with room keeps its size`() {
        assertEquals(full, ToolbarTitleFit.size(textWidth = 200f, room = 336f, fullSize = full))
        assertEquals(full, ToolbarTitleFit.size(textWidth = 336f, room = 336f, fullSize = full))
    }

    /** "Configurações" beside four actions on a phone 360dp wide, at three pixels to the dp. */
    @Test
    fun `a title too long is made to fit`() {
        val size = ToolbarTitleFit.size(textWidth = 381f, room = 336f, fullSize = full)
        assertTrue("$size", size < full && 381f * size / full <= 336f)
        assertTrue("$size is smaller than it has to be", size > full * 0.8f)
    }

    @Test
    fun `it stops shrinking while it still reads as a title`() {
        val size = ToolbarTitleFit.size(textWidth = 2_000f, room = 336f, fullSize = full)
        assertTrue("$size", size >= full * 0.65f)
    }

    /** Before the first layout, and a title still to be set. */
    @Test
    fun `without a measure it leaves the size alone`() {
        assertEquals(full, ToolbarTitleFit.size(textWidth = 200f, room = 0f, fullSize = full))
        assertEquals(full, ToolbarTitleFit.size(textWidth = 200f, room = -8f, fullSize = full))
        assertEquals(full, ToolbarTitleFit.size(textWidth = 0f, room = 336f, fullSize = full))
    }
}
