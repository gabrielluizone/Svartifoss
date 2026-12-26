package com.svartifoss.snfell.common.scene

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneMathTest {

    /** Written down from `tools/new-layouts/base.js`, so that a song looks as it did there. */
    @Test
    fun `the random numbers of a song are those of the approved drawings`() {
        val songs = listOf(
                Triple("Harbour Lights" to "The Long Weekend", 1440141391,
                        listOf(.40881972503848374, .25457967235706747, .4621927363332361)),
                Triple("Saudade Elétrica" to "Zé Mar", 635026812,
                        listOf(.8796294443309307, .15115225804038346, .13696550810709596)),
                Triple("夜の音楽" to "Привет 🎵", -1302720914,
                        listOf(.6787302282173187, .6859407669398934, .4824594440869987)),
                Triple("" to "", -2128831035,
                        listOf(.6112444521859288, .4935242917854339, .7740248835179955)))

        songs.forEach { (song, seed, expected) ->
            assertEquals("$song", seed, SongRandom.seedOf(song.first, song.second))
            val random = SongRandom.of(song.first, song.second)
            expected.forEach { assertEquals("$song", it, random.nextDouble(), 0.0) }
        }
    }

    @Test
    fun `a seed can also be a plain number`() {
        val random = SongRandom(77)
        listOf(.4256013557314873, .0422197578009218, .6960067297331989, .48589822952635586)
                .forEach { assertEquals(it, random.nextDouble(), 0.0) }
    }

    @Test
    fun `the glass is as wide as the screen only in its middle`() {
        assertEquals(SceneMath.RADIUS, SceneMath.halfWidth(SceneMath.CENTER), .001f)
        assertEquals(0f, SceneMath.halfWidth(0f), .001f)
        assertEquals("nothing is left above the glass", 0f, SceneMath.halfWidth(-20f), 0f)
        assertEquals(SceneMath.RADIUS - 10f, SceneMath.halfWidth(SceneMath.CENTER, margin = 10f), .001f)
        // The same distance above and below the middle leaves the same room.
        assertEquals(SceneMath.halfWidth(30f), SceneMath.halfWidth(SceneMath.SIZE - 30f), .001f)
    }

    @Test
    fun `a line has the room of its narrower end`() {
        // Above the middle that is the top of its letters, below it is the baseline.
        assertEquals(2f * SceneMath.halfWidth(40f - 15f, 6f), SceneMath.lineWidth(40f, 20f, 6f), .001f)
        assertEquals(2f * SceneMath.halfWidth(200f, 6f), SceneMath.lineWidth(200f, 20f, 6f), .001f)
    }

    @Test
    fun `an eased step starts and ends flat`() {
        assertEquals(0f, SceneMath.smooth(2f, 4f, 1f), 0f)
        assertEquals(.5f, SceneMath.smooth(2f, 4f, 3f), .0001f)
        assertEquals(1f, SceneMath.smooth(2f, 4f, 9f), 0f)
        assertTrue(SceneMath.smooth(0f, 1f, .1f) < .1f)
        assertTrue(SceneMath.smooth(0f, 1f, .9f) > .9f)
    }

    @Test
    fun `noise stays between 0 and 1 and comes round again without a seam`() {
        val noise = SceneNoise(9, across = 7, down = 5)
        for (step in 0..140) {
            val x = step * .37f - 9f
            val y = step * .23f - 6f
            val here = noise.at(x, y)
            assertTrue("$here at $x, $y", here in 0f..1f)
            assertEquals(here, noise.at(x + 7f, y), .0005f)
            assertEquals(here, noise.at(x, y + 5f), .0005f)
        }
    }
}
