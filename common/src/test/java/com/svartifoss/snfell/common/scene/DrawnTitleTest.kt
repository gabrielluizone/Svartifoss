package com.svartifoss.snfell.common.scene

import kotlin.math.abs
import com.svartifoss.snfell.common.CoverPixels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The titles that are broken, cut or stretched to be a drawing: Cutout, Departures and 8-bit. */
class DrawnTitleTest {

    // ------------------------------------------------------------------ Cutout

    /** About what the widest and the narrowest letters of Google Sans Flex take. */
    private fun ink(text: String, width: Int): Ink {
        val percent = floatArrayOf(25f, 32f, 40f, 50f, 62f, 75f, 88f, 100f, 113f, 126f, 151f)[width]
        return Ink(.05f, text.length * (.14f + .0052f * percent), .71f, .01f)
    }

    private fun arranged(title: String) = CutoutScene.arrange(title.uppercase(), ink = ::ink)

    private val titles = listOf("7", "Halo", "Golden Hour Motel", "Harbour Lights", "Supercalifragilisticexpialidocious",
            "The Day We Drove to the End of the Coast and Back Again", "夜の音楽と雨の降る街",
            "A B C D E F G H I J K L M N O P", "Symphony No. 9 in D minor, Op. 125 \"Choral\": IV. Presto – Allegro assai")

    @Test
    fun `all of the title is there and in order`() {
        titles.filter { it.length <= 60 }.forEach { title ->
            val lines = arranged(title).joinToString("") { it.text }.replace(" ", "")
            assertEquals(title.uppercase().replace(" ", ""), lines)
        }
    }

    @Test
    fun `every line stays inside the glass and off the next one`() {
        titles.forEach { title ->
            val rows = arranged(title)
            assertTrue(title, rows.size in 1..5)
            rows.forEach { row ->
                val half = row.ink.width * row.size * row.stretch / 2f
                for (y in listOf(row.top, row.bottom)) {
                    assertTrue("$title: ${row.text} at $y", half <= SceneMath.halfWidth(y, margin = 7.9f))
                }
                assertTrue("$title: ${row.text} is ${row.size}", row.size >= SceneMath.LEAST_TITLE)
            }
            rows.zipWithNext().forEach { (above, below) -> assertTrue(title, below.top > above.bottom) }
        }
    }

    @Test
    fun `the letters are hardly pulled out of shape`() {
        titles.filter { it.length <= 60 }.forEach { title ->
            arranged(title).forEach { assertTrue("$title: ${it.text} by ${it.stretch}", it.stretch in .8f..1.22f) }
        }
    }

    @Test
    fun `a title of several words fills the glass`() {
        val rows = arranged("Golden Hour Motel")
        assertEquals(listOf("GOLDEN", "HOUR", "MOTEL"), rows.map { it.text })
        assertTrue(rows.last().bottom - rows.first().top > 130f)
    }

    @Test
    fun `there are never more ways to break a title than can be tried`() {
        titles.forEach { assertTrue(it, CutoutScene.piecesOf(it).size in 1..10) }
        assertEquals("a long word is broken too", 4, CutoutScene.piecesOf("Supercalifragilisticexpialidocious").size)
        assertEquals("but not one whose letters hang together", 1,
                CutoutScene.piecesOf("ا".repeat(30)).size)
    }

    @Test
    fun `the artist follows a short title and never leaves the glass`() {
        val now = SceneMoment().apply { colors = SceneColors(0xC2185B, 0x2C4FD6, 0xE0A030) }
        for (bottom in 120..193) {
            val line = CutoutScene.linesUnder(now, bottom.toFloat()).single { it.part == SceneLine.Part.ARTIST }
            assertTrue(line.y <= 209f && line.top >= bottom)
            for (y in listOf(line.y, line.y - line.size * .7f)) {
                assertTrue("$bottom", line.width / 2f <= SceneMath.halfWidth(y, margin = 3f))
            }
        }
    }

    // -------------------------------------------------------------- Departures

    @Test
    fun `a title stands on two rows with the last word on the second`() {
        val title = DeparturesScene.titleOf("CITRUS STATIC")
        assertEquals("CITRUS" to "STATIC", title.upper to title.lower)
        assertEquals("the usual flaps", 15.6f, title.cell, 0f)
        DeparturesScene.titleOf("GO ON").let { assertEquals("GO" to "ON", it.upper to it.lower) }
        DeparturesScene.titleOf("HALO").let { assertEquals("HALO" to "", it.upper to it.lower) }
        DeparturesScene.titleOf("夜空").let { assertEquals("夜空" to "", it.upper to it.lower) }
        DeparturesScene.titleOf("").let { assertEquals("" to "", it.upper to it.lower) }
    }

    @Test
    fun `what the flaps say has room on them`() {
        titles.forEach { text ->
            val title = DeparturesScene.titleOf(text.uppercase())
            assertTrue(text, title.cell in 11.5f..15.6f)
            assertTrue(text, TextFit.lettersOf(title.upper).size <= DeparturesScene.UPPER.flaps(title.cell))
            assertTrue(text, TextFit.lettersOf(title.lower).size <= DeparturesScene.LOWER.flaps(title.cell))
            assertTrue(text, text.uppercase().startsWith(title.upper))
        }
    }

    @Test
    fun `a long title ends with a whole word where it can`() {
        assertEquals("THE DAY WE", DeparturesScene.cut("THE DAY WE DROVE", 13))
        assertEquals("a word this long is cut", "A SUPERCALI", DeparturesScene.cut("A SUPERCALIFRAGILISTIC", 11))
        assertEquals("THE DAY", DeparturesScene.cut("THE DAY", 7))
    }

    @Test
    fun `every flap is on the glass`() {
        for (place in listOf(DeparturesScene.UPPER, DeparturesScene.LOWER)) {
            var cell = 11.5f
            while (cell <= 15.6f) {
                val half = (place.flaps(cell) * (cell + 1.5f) - 1.5f) / 2f
                for (y in listOf(place.y, place.y + place.height)) {
                    assertTrue(half <= SceneMath.halfWidth(y, margin = 5.9f))
                }
                cell += .1f
            }
        }
    }

    // ------------------------------------------------------------------- 8-bit

    @Test
    fun `the cover only has the shades of an old screen`() {
        val shades = setOf(0, 51, 102, 153, 204, 255)
        for (color in listOf(0x000000, 0xFFFFFF, 0x7F8081, 0x123456, 0xFEDCBA)) {
            for (point in 0 until 16) {
                val shown = CoverPixels.dithered(color, point % 4, point / 4)
                assertTrue(listOf(16, 8, 0).all { shown shr it and 0xFF in shades })
            }
        }
        // Over a small square they come out as the colour that was asked for.
        val mean = (0 until 16).map { CoverPixels.dithered(0x808080, it % 4, it / 4) and 0xFF }.average()
        assertTrue("$mean", abs(mean - 128) < 10)
    }

    @Test
    fun `life goes with the song`() {
        val now = SceneMoment().apply { progress = 0f }
        assertEquals(1f, EightBitScene.lifeOf(now), 0f)
        now.progress = .75f
        assertEquals(.25f, EightBitScene.lifeOf(now), 0f)
        now.progress = null
        assertEquals("a stream has no end", 1f, EightBitScene.lifeOf(now), 0f)
        now.isMessage = true
        assertEquals(0f, EightBitScene.lifeOf(now), 0f)

        assertEquals(14, EightBitScene.livesOf(1f))
        assertEquals(7, EightBitScene.livesOf(.5f))
        assertEquals("the last piece stays to the end", 1, EightBitScene.livesOf(.01f))
        assertEquals(0, EightBitScene.livesOf(0f))
    }

    @Test
    fun `a message has two lines in the box and its reason below them`() {
        val now = SceneMoment().apply { isMessage = true }
        for (screen in listOf(192f, 225f, 240f)) {
            // Every letter of this font is as wide as it is high. Its capitals stand one of their
            // eight points above the baseline.
            val written = EightBitScene.block(now).write("NO PHONE CONNECTED", true, "smart", screen / SceneMath.SIZE,
                    titleSetting = 1f, artistSetting = 1f) { text, size -> text.length * size }
            assertEquals("$screen", listOf("NO PHONE", "CONNECTED"), written.lines)
            val top = written.titleY - written.title * (1.2f + 1f)
            val bottom = written.artistY - written.artist / 8f
            assertTrue("$screen: from $top", top > 121f + 2.1f + 1.5f)
            assertTrue("$screen: to $bottom", bottom < 175f - 2.1f - 1.5f)
        }
    }

    @Test
    fun `lines set further apart stay in the middle of their room`() {
        fun written(leading: Float) = SceneBlock(top = 100f, bottom = 160f, width = 150f, title = 12f, titleColor = 0,
                smallest = 12f, lines = 2, artist = 10f, artistColor = 0, leading = leading)
                .write("one two", hasArtist = false, mode = "smart", scale = 1f, titleSetting = 1f, artistSetting = 1f) { text, size ->
                    text.length * size * 3f
                }
        val close = written(1.07f)
        val apart = written(1.5f)
        assertEquals(2, close.lines.size)
        assertEquals(2, apart.lines.size)
        fun middle(block: SceneBlock.Written, leading: Float) = block.titleY - block.title * leading / 2f
        assertEquals(middle(close, 1.07f), middle(apart, 1.5f), .01f)
        assertFalse(close.titleY == apart.titleY)
    }
}
