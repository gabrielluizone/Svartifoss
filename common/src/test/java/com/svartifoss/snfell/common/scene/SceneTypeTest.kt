package com.svartifoss.snfell.common.scene

import org.junit.Assert.assertEquals
import org.junit.Test

class SceneTypeTest {
    @Test
    fun `untouched settings keep the lettering of the drawing`() {
        val designed = Lettering(SceneFont("jost", 600), 21f, 3.2f)
        val kept = SceneType().lettering(designed)

        assertEquals(designed.font, kept.font)
        assertEquals(designed.size, kept.size, 0f)
        assertEquals(designed.tracking, kept.tracking, .001f)
    }

    @Test
    fun `the time counts the way it was drawn until somebody chooses`() {
        val now = SceneMoment().apply {
            progress = .4f
            positionMs = 94_000L
            durationMs = 236_000L
        }
        assertEquals("1:34", now.time(drawnUp = true))
        assertEquals("−2:22", now.time(drawnUp = false))
        assertEquals("Countdown is drawn counting down", 222, CountdownScene.numberOf(now))

        now.countsUp = false
        assertEquals("−2:22", now.time(drawnUp = true))
        now.countsUp = true
        assertEquals("1:34", now.time(drawnUp = false))
        assertEquals(134, CountdownScene.numberOf(now))
    }
}
