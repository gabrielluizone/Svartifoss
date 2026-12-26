package com.svartifoss.snfell.common.scene

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TextFitTest {
    /** Every letter is half as wide as the text is large, and a Japanese one as wide. */
    private fun width(text: String, size: Float) =
            text.sumOf { if (it.code > 0x2E80) 1.0 else .5 }.toFloat() * size

    private fun fit(text: String, largest: Float, smallest: Float, most: Int, room: Float, height: Float = 1000f) =
            TextFit.fit(text, largest, smallest, most, height, leading = 1f, width = ::width) { _, _ -> room }

    @Test
    fun `a short title stays on one line at the size it was given`() {
        val fitted = fit("Harbour", 20f, 12f, 2, room = 100f)
        assertEquals(20f, fitted.size, 0f)
        assertEquals(listOf("Harbour"), fitted.lines)
    }

    @Test
    fun `a title breaks before it shrinks`() {
        val fitted = fit("Harbour Lights", 20f, 12f, 2, room = 100f)
        assertEquals(20f, fitted.size, 0f)
        assertEquals(listOf("Harbour", "Lights"), fitted.lines)
    }

    @Test
    fun `a long word makes the text smaller and is never broken`() {
        val fitted = fit("Extraordinarily", 20f, 10f, 2, room = 100f)
        assertEquals(13f, fitted.size, 0f)
        assertEquals(listOf("Extraordinarily"), fitted.lines)
        assertNull(TextFit.wrap("Extraordinarily", 5, { 50f }) { width(it, 20f) })
    }

    @Test
    fun `no word is left alone on the last line`() {
        assertEquals(listOf("Somewhere", "Only We Know"),
                TextFit.wrap("Somewhere Only We Know", 2, { 95f }) { width(it, 10f) })
    }

    @Test
    fun `all lines together stay within the height`() {
        // Two lines of twenty need forty.
        val fitted = fit("Harbour Lights", 20f, 8f, 2, room = 100f, height = 30f)
        assertEquals(15f, fitted.size, 0f)
        assertEquals(2, fitted.lines.size)
        assertEquals(1, fit("Harbour Lights", 20f, 8f, 2, room = 100f, height = 15f).lines.size)
    }

    @Test
    fun `what is too long ends in an ellipsis inside its room`() {
        val title = "The Day We Drove to the End of the Coast and Back Again"
        val fitted = fit(title, 20f, 14f, 2, room = 100f)
        assertEquals(14f, fitted.size, 0f)
        assertEquals(2, fitted.lines.size)
        assertTrue(fitted.lines.last().endsWith("…"))
        assertTrue(fitted.lines.all { width(it, 14f) <= 100f })
        assertTrue("${fitted.lines}", title.startsWith(fitted.lines.joinToString(" ").dropLast(1)))
    }

    @Test
    fun `a word that never fits is cut`() {
        val fitted = fit("Donaudampfschifffahrtsgesellschaft", 20f, 14f, 2, room = 70f)
        assertEquals(listOf("Donaudamp…"), fitted.lines)
    }

    /** These have no spaces, and may break between any two letters. */
    @Test
    fun `Japanese breaks between its letters`() {
        val fitted = fit("夜の音楽と雨の降る街", 20f, 12f, 2, room = 100f)
        assertEquals(20f, fitted.size, 0f)
        assertEquals(2, fitted.lines.size)
        assertEquals("夜の音楽と雨の降る街", fitted.lines.joinToString(""))
    }

    /** The glass gives each line another width. */
    @Test
    fun `each line has a room of its own`() {
        val fitted = TextFit.fit("one two three four", 10f, 10f, 3, width = ::width) { line, _ ->
            if (line == 1) 60f else 22f
        }
        assertEquals(listOf("one", "two three", "four"), fitted.lines)
    }

    @Test
    fun `a letter made of two characters is never cut in half`() {
        val cut = TextFit.cut("🎵🎵🎵🎵🎵🎵", 1, { 30f }) { width(it, 10f) }
        assertTrue("$cut", cut.single().dropLast(1).length % 2 == 0)
    }
}
