package com.svartifoss.snfell.common.scene

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LunarSceneTest {
    private fun moment(heard: Float?, message: Boolean = false) = SceneMoment().apply {
        progress = heard
        isMessage = message
    }

    @Test
    fun `it is new at the start of a song and full at its end`() {
        assertEquals(1f, LunarScene.shadowAt(moment(0f)), 0f)
        assertTrue(LunarScene.shadowAt(moment(.5f)) in -.1f..1e-3f)
        // Past the edge, or a soft shadow would stay on it.
        assertTrue(LunarScene.shadowAt(moment(1f)) < -1.05f)
    }

    @Test
    fun `a stream has a full moon and a message a dark one`() {
        assertTrue(LunarScene.shadowAt(moment(null)) < -1.05f)
        assertTrue(LunarScene.shadowAt(moment(.7f, message = true)) > 1f)
    }

    /** The light comes from the upper left, and the ball gets darker towards its edge. */
    @Test
    fun `the moon is round`() {
        assertEquals(0f, LunarScene.roundness(-.35f, -.35f), .01f)
        for (step in 0 until 16) {
            val angle = step * 2f * Math.PI / 16f
            val x = Math.cos(angle).toFloat()
            val y = Math.sin(angle).toFloat()
            assertEquals("at $angle", 1f, LunarScene.roundness(x, y), .01f)
            val way = (0..10).map { LunarScene.roundness(-.35f + (x + .35f) * it / 10f, -.35f + (y + .35f) * it / 10f) }
            assertEquals(way.sorted(), way)
        }
    }
}
