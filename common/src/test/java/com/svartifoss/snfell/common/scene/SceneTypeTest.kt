package com.svartifoss.snfell.common.scene

import com.svartifoss.snfell.common.TrackTimeFormat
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

        now.timeCount = TrackTimeFormat.Count.REMAINING
        assertEquals("−2:22", now.time(drawnUp = true))
        now.timeCount = TrackTimeFormat.Count.ELAPSED
        assertEquals("1:34", now.time(drawnUp = false))
        assertEquals(134, CountdownScene.numberOf(now))
    }

    @Test
    fun `the two further choices reach every drawing`() {
        val now = SceneMoment().apply {
            progress = .4f
            positionMs = 94_000L
            durationMs = 236_000L
        }
        now.timeCount = TrackTimeFormat.Count.ELAPSED_WITH_LENGTH
        assertEquals("1:34 / 3:56", now.time(drawnUp = false))
        assertEquals("A drawing with room for one number counts up", "1:34",
                now.time(drawnUp = false, withLength = false))
        assertEquals(134, CountdownScene.numberOf(now))

        now.timeCount = TrackTimeFormat.Count.REMAINING_UNSIGNED
        assertEquals("2:22", now.time(drawnUp = true))
        assertEquals(222, CountdownScene.numberOf(now))

        // A stream has a position only, whatever was chosen.
        now.progress = null
        assertEquals("1:34", now.time(drawnUp = true))
        now.timeCount = TrackTimeFormat.Count.ELAPSED_WITH_LENGTH
        assertEquals("1:34", now.time(drawnUp = true))
    }
}
