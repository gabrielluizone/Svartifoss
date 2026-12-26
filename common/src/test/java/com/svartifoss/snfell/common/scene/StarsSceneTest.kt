package com.svartifoss.snfell.common.scene

import kotlin.math.hypot
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StarsSceneTest {
    private val songs = listOf("Harbour Lights" to "The Long Weekend", "" to "", "A" to "B", "1999" to "Prince") +
            (0 until 300).map { "Song $it" to "Artist ${it * 7 % 31}" }

    private fun places(title: String, artist: String) =
            StarsScene.skyOf(title, artist).stars.flatMap { listOf(it.x, it.y) }.toFloatArray()

    /** The stars of the approved drawing, `tools/new-layouts/layouts/16-stars.js`. */
    @Test
    fun `a song has the constellation it was approved with`() {
        assertArrayEquals(floatArrayOf(110.89f, 125.19f, 72.89f, 134.04f, 37.49f, 91.98f, 65.20f, 77.98f, 100.51f,
                41.74f, 134.81f, 48.01f, 133.82f, 87.59f, 167.13f, 76.58f, 164.99f, 112.23f),
                places("Harbour Lights", "The Long Weekend"), .01f)
        assertArrayEquals(floatArrayOf(80.55f, 133.56f, 145.07f, 126.47f, 124.75f, 88.36f, 92.45f, 93.91f, 60.36f,
                79.72f, 90.17f, 53.03f, 132.01f, 42.84f, 173.36f, 51.90f, 159.47f, 85.70f, 192.74f, 98.23f),
                places("夜の音楽", "Привет 🎵"), .01f)
        assertEquals(320.9f, StarsScene.skyOf("Harbour Lights", "The Long Weekend").length, .1f)
    }

    @Test
    fun `each song has one of its own`() {
        assertEquals(songs.size, songs.map { places(it.first, it.second).toList() }.toSet().size)
        assertNotEquals(places("Name", "One").toList(), places("Name", "Two").toList())
    }

    @Test
    fun `the stars are on the glass, apart from each other and off the text`() {
        songs.forEach { (title, artist) ->
            val stars = StarsScene.skyOf(title, artist).stars
            assertTrue("$title has ${stars.size}", stars.size in 8..10)
            stars.forEachIndexed { index, star ->
                assertTrue(hypot(star.x - SceneMath.CENTER, star.y - SceneMath.CENTER) <= 92f)
                // Between the clock and the title.
                assertTrue("$title: ${star.y}", star.y in 38f..146f)
                stars.drop(index + 1).forEach { assertTrue(star.to(it) > 31f) }
            }
        }
    }

    @Test
    fun `the line goes from left to right and does not cross itself`() {
        songs.forEach { (title, artist) ->
            val stars = StarsScene.skyOf(title, artist).stars
            assertTrue(stars.first().x <= stars.last().x)
            for (one in 0 until stars.size - 1) for (other in one + 2 until stars.size - 1) {
                assertTrue("$title: $one and $other",
                        !cross(stars[one], stars[one + 1], stars[other], stars[other + 1]))
            }
        }
    }

    private fun cross(a: StarsScene.Star, b: StarsScene.Star, c: StarsScene.Star, d: StarsScene.Star): Boolean {
        fun side(p: StarsScene.Star, q: StarsScene.Star, r: StarsScene.Star) =
                (q.x - p.x) * (r.y - p.y) - (q.y - p.y) * (r.x - p.x)
        return side(a, b, c) * side(a, b, d) < 0f && side(c, d, a) * side(c, d, b) < 0f
    }
}
