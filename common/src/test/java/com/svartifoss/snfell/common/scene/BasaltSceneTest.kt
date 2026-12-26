package com.svartifoss.snfell.common.scene

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BasaltSceneTest {
    private val songs = listOf("Harbour Lights" to "The Long Weekend", "Saudade Elétrica" to "Zé Mar",
            "夜の音楽" to "Привет 🎵", "" to "", "A" to "B", "1999" to "Prince") +
            (0 until 200).map { "Song $it" to "Artist ${it * 7 % 31}" }

    @Test
    fun `each song has a wall of its own`() {
        fun wall(song: Pair<String, String>) =
                BasaltScene.columnsOf(song.first, song.second).map { it.bottom }
        assertEquals(wall(songs[0]), wall(songs[0]))
        assertEquals("two songs share a wall", songs.size, songs.map(::wall).toSet().size)
        assertNotEquals(wall("Name" to "One"), wall("Name" to "Two"))
    }

    @Test
    fun `the wall has no gaps and stays in its band`() {
        songs.forEach { (title, artist) ->
            val columns = BasaltScene.columnsOf(title, artist)
            assertTrue(columns.first().x <= 0f)
            assertTrue(columns.last().end >= SceneMath.SIZE)
            columns.zipWithNext().forEach { (one, next) -> assertEquals(one.end, next.x, .001f) }
            columns.forEach {
                // Above it is the clock and below it the pool.
                assertTrue("$title starts at ${it.top}", it.top in 31.5f..40f)
                assertTrue("$title ends at ${it.bottom}", it.bottom in 104f..143f)
            }
        }
    }

    @Test
    fun `the water can be seen from the first second to the last`() {
        listOf(0f, .5f, 1f).forEach { heard ->
            val x = BasaltScene.fallAt(heard)
            // Where it lands, a little above the middle of the lower half.
            val half = SceneMath.halfWidth(90f, margin = 3f)
            assertTrue("$x", x in SceneMath.CENTER - half..SceneMath.CENTER + half)
        }
        assertTrue(BasaltScene.fallAt(0f) < BasaltScene.fallAt(.5f))
    }
}
