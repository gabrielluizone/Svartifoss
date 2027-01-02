package com.svartifoss.snfell.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AmbientRoomTest {

    /** The line over its digits makes the block of a large clock longer at both its ends. */
    @Test
    fun `a large clock with the date over it makes room for both`() {
        for (style in AodStandaloneStyles.ALL) {
            val bare = AmbientRoom.of(style, .752f)
            val dated = AmbientRoom.of(style, .752f, notes = true)
            assertTrue(style, dated.scale <= bare.scale)
        }
        // The small clock has them at its sides, and they end a little lower than it does.
        for (style in listOf("carousel", "ribbon", "frame")) {
            val place = AmbientRoom.of(style, .752f, notes = true)
            val top = if (style == "carousel") .17f else .19f
            assertTrue(style, place.shift + top * place.scale >= .159f)
        }
        assertEquals(AmbientRoom.of("verse", .752f), AmbientRoom.of("verse", .752f, notes = true))
    }

    private val styles = listOf(
            "chrono", "minute_ring", "hex_frame", "carousel", "split", "artist", "ribbon", "frame")

    /** The row of three on a 192 dp watch, along the bezel and straight. */
    private val rows = listOf(.64f, .72f)

    private fun endsAt(place: AmbientRoom.Place, depth: Float) = place.shift + depth * place.scale

    @Test
    fun nothingMovesWithoutARowAtTheBottom() {
        styles.forEach { assertEquals(it, AmbientRoom.WHOLE, AmbientRoom.of(it, 1f)) }
        assertEquals(1f, AmbientRoom.sceneScale(.9f, 1f), 0f)
    }

    @Test
    fun aStyleThatMakesRoomItselfIsLeftAlone() {
        listOf("expressive", "material", "poster", "chat", "classic", "verse").forEach {
            assertEquals(it, AmbientRoom.WHOLE, AmbientRoom.of(it, .64f))
        }
    }

    @Test
    fun whatIsWrittenEndsAboveTheButtonsAndBelowTheClock() {
        val lowest = mapOf("chrono" to .77f, "minute_ring" to .74f, "hex_frame" to .74f,
                "carousel" to .85f, "split" to .89f, "artist" to .88f, "ribbon" to .87f, "frame" to .80f)
        val highest = mapOf("chrono" to .28f, "minute_ring" to .30f, "hex_frame" to .30f,
                "carousel" to .17f, "split" to .65f, "artist" to .58f, "ribbon" to .19f, "frame" to .19f)
        for (row in rows) for (style in styles) {
            val place = AmbientRoom.of(style, row)
            assertTrue("$style at $row", endsAt(place, lowest.getValue(style)) <= row)
            assertTrue("$style at $row", endsAt(place, highest.getValue(style)) >= .129f)
        }
    }

    /** Smaller letters are the last resort. */
    @Test
    fun textOnlyGetsSmallerWhereMovingIsNotEnough() {
        for (style in listOf("chrono", "minute_ring", "hex_frame", "split", "artist")) {
            assertEquals(style, 1f, AmbientRoom.of(style, .64f).scale, 0f)
        }
        for (style in listOf("carousel", "ribbon", "frame")) {
            assertTrue(style, AmbientRoom.of(style, .64f).scale in .7f.rangeTo(.99f))
        }
    }

    @Test
    fun aDrawnLayoutEndsItsTextAboveTheButtons() {
        for (end in listOf(.70f, .80f, .90f)) {
            val scale = AmbientRoom.sceneScale(end, .64f)
            assertTrue("$end", end * scale <= .64f)
            assertTrue("$end", scale > .6f)
        }
        assertEquals("nothing is written", 1f, AmbientRoom.sceneScale(0f, .64f), 0f)
        assertEquals("it ends higher", 1f, AmbientRoom.sceneScale(.5f, .64f), 0f)
    }
}
