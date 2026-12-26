package com.svartifoss.snfell.common.scene

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneBlockTest {
    private val block = SceneBlock(top = 77f, bottom = 149f, width = 110f, title = 23f, titleColor = 0,
            smallest = 14f, lines = 3, artist = 13f, artistColor = 0)

    /** Every letter is a little more than half as wide as the text is large. */
    private fun write(
            title: String?, artist: Boolean = true, mode: String = "smart", scale: Float = 1f,
            titleSetting: Float = 1f, artistSetting: Float = 1f
    ) = block.write(title, artist, mode, scale, titleSetting, artistSetting) { text, size -> text.length * .55f * size }

    private val long = "Everything We Left on the Other Side of the Harbour at Midnight"

    @Test
    fun `both together are in the middle of their room`() {
        listOf("Nine", "Harbour Lights").forEach { title ->
            val written = write(title)
            val top = written.titleY - (written.lines.size - 1) * written.title * SceneBlock.LEADING - written.title * .8f
            val bottom = written.artistY + written.artist * .32f
            assertEquals(title, 113f, (top + bottom) / 2f, .5f)
        }
    }

    @Test
    fun `a title of two words is large and on two lines`() {
        val written = write("Harbour Lights")
        assertEquals(listOf("Harbour", "Lights"), written.lines)
        assertEquals(23f, written.title, 0f)
        assertTrue(written.artistY > written.titleY + written.artist * .7f)
    }

    @Test
    fun `a long title takes three lines and then an ellipsis`() {
        val written = write(long)
        assertEquals(14f, written.title, .5f)
        assertEquals(3, written.lines.size)
        assertTrue(written.lines.last().endsWith("…"))
    }

    @Test
    fun `the user's way of fitting a title is kept`() {
        assertEquals(listOf(long), write(long, mode = "marquee").lines)
        assertEquals(23f, write(long, mode = "marquee").title, 0f)
        write("Harbour Lights", mode = "static").let {
            assertEquals(1, it.lines.size)
            assertEquals(23f, it.title, 0f)
            assertTrue(it.lines.single().endsWith("…"))
        }
        write("Harbour Lights", mode = "shrink").let {
            assertEquals(listOf("Harbour Lights"), it.lines)
            assertTrue(it.title < 23f)
        }
        write("The Harbour at Midnight", mode = "wrap").let {
            assertEquals(2, it.lines.size)
            assertEquals(23f, it.title, 0f)
        }
        // Only as small as its longest word needs.
        assertEquals(20f, write(long, mode = "wrap").title, 0f)
        // Three lines of the size it was given do not fit, and three were chosen.
        assertEquals(3, write(long, mode = "wrap3").lines.size)
    }

    /** Whatever the settings are, and on every watch. */
    @Test
    fun `nothing leaves its room or gets too small to read`() {
        for (screen in listOf(192f, 213f, 225f, 240f)) for (mode in listOf("smart", "marquee", "static", "shrink", "wrap", "wrap5")) {
            for (title in listOf(null, "O", "Harbour Lights", long, "Donaudampfschifffahrtsgesellschaft")) {
                for (artist in listOf(true, false)) for (size in listOf(1f, 1.24f, 3f)) for (other in listOf(1f, 1.24f, 3f)) {
                    if (title == null && !artist) continue
                    val scale = screen / SceneMath.SIZE
                    val written = write(title, artist, mode, scale, size, other)
                    val where = "$title in $mode on $screen dp at $size and $other"
                    if (title != null) {
                        val top = written.titleY - (written.lines.size - 1) * written.title * SceneBlock.LEADING - written.title * .8f
                        assertTrue("$where starts at $top", top >= block.top - .01f)
                        assertTrue("$where is ${written.title * scale} dp", written.title * scale >= 11.99f)
                        assertTrue(where, written.lines.isNotEmpty() && written.lines.none { it.isBlank() })
                    }
                    if (artist) {
                        assertTrue("$where ends at ${written.artistY}", written.artistY + written.artist * .3f <= block.bottom + .01f)
                        assertTrue("$where: the artist is ${written.artist * scale} dp", written.artist * scale >= 9.99f)
                    }
                }
            }
        }
    }

    @Test
    fun `one that is off leaves its room to the other`() {
        assertEquals(0f, write("Nine", artist = false).artist, 0f)
        write(null).let {
            assertEquals(0f, it.title, 0f)
            assertTrue(it.lines.isEmpty())
            assertEquals(113f, it.artistY - it.artist * .35f, 1.5f)
        }
    }
}
