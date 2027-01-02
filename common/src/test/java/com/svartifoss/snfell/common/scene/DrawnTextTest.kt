package com.svartifoss.snfell.common.scene

import com.svartifoss.snfell.common.FaceElements
import com.svartifoss.snfell.common.meter.Barcode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The scenes that draw the title and the artist by themselves. */
class DrawnTextTest {

    private val colors = SceneColors(0xC2185B, 0x2C4FD6, 0xE0A030)

    private fun moment(message: Boolean) = SceneMoment().apply {
        title = if (message) "Nothing playing" else "Harbour Lights"
        isMessage = message
        progress = .4f
        durationMs = 236_000L
        positionMs = 94_000L
        playing = !message
        clock = "10:09"
        colors = this@DrawnTextTest.colors
    }

    @Test
    fun `what a scene draws by itself is not written over it as well`() {
        SceneFaces.ALL.forEach { face ->
            val now = moment(message = false)
            val written = face.scene.lines(now).map { it.part }.toSet() +
                    if (face.scene.block(now) == null) emptySet() else setOf(SceneLine.Part.TITLE)
            assertEquals("${face.key} writes and draws the same text", emptySet<SceneLine.Part>(),
                    written intersect face.pictured)
        }
    }

    /** "Nothing playing" is not a title, and still has to be read somewhere. */
    @Test
    fun `a message is written on every layout`() {
        SceneFaces.ALL.forEach { face ->
            val now = moment(message = true)
            assertTrue(face.key, face.scene.block(now) != null ||
                    face.scene.lines(now).any { it.part == SceneLine.Part.TITLE })
        }
    }

    @Test
    fun `only a scene that draws the text makes its pictures again for its colour`() {
        SceneFaces.ALL.forEach { face ->
            fun song(ink: Int?, shown: Boolean) =
                    face.song("Title", "Artist", null, colors, 2f, ink, ink, shown, shown)
            val draws = SceneLine.Part.TITLE in face.pictured || SceneLine.Part.ARTIST in face.pictured
            assertEquals(face.key, !draws, song(null, true) == song(0xFFFFFF, true))
            // And for its switch: nothing a layout draws is there to stay.
            assertEquals(face.key, !draws, song(null, true) == song(null, false))
        }
    }

    @Test
    fun `the registry knows them`() {
        assertTrue(FaceElements.isPictured("side_a", SceneLine.Part.TITLE))
        assertFalse(FaceElements.isPictured("side_a", SceneLine.Part.CLOCK))
        assertFalse(FaceElements.isPictured("classic", SceneLine.Part.TITLE))
        assertFalse(FaceElements.isPictured(null, SceneLine.Part.TITLE))
        SceneFaces.ALL.forEach { assertTrue(it.key, it.pictured.containsAll(it.placed + it.lined)) }
        assertFalse("a board has a flap for each letter", FaceElements.lettersMove("departures", SceneLine.Part.TITLE))
        assertTrue(FaceElements.lettersMove("cutout", SceneLine.Part.TITLE))
        assertTrue(FaceElements.lettersMove("classic", SceneLine.Part.TITLE))
        assertTrue(FaceElements.linesCanBeChosen("cutout", SceneLine.Part.TITLE))
        assertFalse("an arc has one line", FaceElements.linesCanBeChosen("side_a", SceneLine.Part.TITLE))
        assertTrue(FaceElements.linesCanBeChosen("transit", SceneLine.Part.TITLE))
    }

    // ------------------------------------------------------------------ Side A

    @Test
    fun `the letters of Side A light up one text after the other`() {
        // Ten letters, then five.
        assertEquals(0f, SideAScene.shareOf(0f, 15, 0, 10), 0f)
        assertEquals(.5f, SideAScene.shareOf(1f / 3f, 15, 0, 10), .001f)
        assertEquals("the second waits for the first", 0f, SideAScene.shareOf(1f / 3f, 15, 10, 5), 0f)
        assertEquals(1f, SideAScene.shareOf(.7f, 15, 0, 10), 0f)
        assertEquals(1f, SideAScene.shareOf(1f, 15, 10, 5), 0f)
    }

    /** The edge of the light has to start before the first letter and end after the last one. */
    @Test
    fun `none of an arc is lit at the start and all of it at the end`() {
        for (middle in listOf(-90f, 90f)) {
            val first = middle - 60f
            val last = middle + 60f
            assertEquals(first, ArcText.edgeOf(middle, 120f, 0f, forward = true), .001f)
            assertEquals(last + ArcText.SOFT, ArcText.edgeOf(middle, 120f, 1f, forward = true), .001f)
            assertEquals(last, ArcText.edgeOf(middle, 120f, 0f, forward = false), .001f)
            assertEquals(first - ArcText.SOFT, ArcText.edgeOf(middle, 120f, 1f, forward = false), .001f)
        }
    }

    @Test
    fun `the side a text is read from is the one of its first letter`() {
        assertFalse(readsFromRight("Harbour Lights"))
        assertFalse(readsFromRight("夜の音楽"))
        assertFalse(readsFromRight("1999"))
        assertTrue(readsFromRight("أغنية المطر"))
        assertTrue(readsFromRight("שיר"))
        assertFalse(readsFromRight(""))
    }

    // --------------------------------------------------------------- Countdown

    private fun left(ms: Long, length: Long = 3 * 3_600_000L) = CountdownScene.numberOf(SceneMoment().apply {
        durationMs = length
        positionMs = length - ms
        progress = positionMs.toFloat() / length
        clock = "10:09"
    })

    @Test
    fun `the digits are the minutes and seconds that are left`() {
        assertEquals(3_46, left(226_000L))
        assertEquals("the last second is still one", 1, left(400L))
        assertEquals(0, left(0L))
        assertEquals(0, left(-900L))
        assertEquals(99_59, left(5_999_000L))
    }

    @Test
    fun `from a hundred minutes on they are hours and minutes`() {
        assertEquals(1_40, left(6_000_000L))
        assertEquals(2_05, left(7_530_000L))
    }

    @Test
    fun `what has no end shows the time of day, which is then said once`() {
        val now = moment(message = false).apply { progress = null; durationMs = 0L; positionMs = 3_725_000L }
        assertEquals(10_09, CountdownScene.numberOf(now))
        assertTrue(CountdownScene.lines(now).isEmpty())
        now.clock = null
        assertEquals("without a clock it counts what has been heard", 62_05, CountdownScene.numberOf(now))
    }

    // ------------------------------------------------------------------ Ticket

    @Test
    fun `the bar code fills its room and is the same one every time`() {
        val bars = Barcode.bars("Harbour Lights", "The Long Weekend", 0f, 120f)
        assertTrue(bars.contentEquals(Barcode.bars("Harbour Lights", "The Long Weekend", 0f, 120f)))
        assertFalse(bars.contentEquals(Barcode.bars("Harbour Lights", "Somebody Else", 0f, 120f)))
        assertTrue("${bars.size / 2} bars", bars.size / 2 in 25..70)
        for (bar in 2 until bars.size step 2) {
            assertTrue("two bars touch", bars[bar] > bars[bar - 2] + bars[bar - 1])
        }
    }

    @Test
    fun `all of them have a drawing`() {
        listOf("swell", "side_a", "countdown", "ticket").forEach { assertNotNull(it, SceneFaces.of(it)?.scene) }
    }
}
