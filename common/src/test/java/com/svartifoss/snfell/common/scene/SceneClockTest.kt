package com.svartifoss.snfell.common.scene

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneClockTest {
    private val clock = SceneClock()

    private fun run(from: Long, to: Long, playing: Boolean, animated: Boolean = true) {
        for (now in from..to step 50) clock.advance(now, playing, animated)
    }

    @Test
    fun `a song that is playing when the screen opens moves at full speed at once`() {
        run(10_000, 12_000, playing = true)
        assertEquals(1f, clock.flow, 0f)
        assertEquals(2f, clock.seconds, .001f)
    }

    @Test
    fun `a paused one stands still`() {
        run(0, 2_000, playing = false)
        assertEquals(0f, clock.flow, 0f)
        assertEquals(0f, clock.seconds, 0f)
        assertFalse(clock.isEasing(playing = false))
    }

    @Test
    fun `pausing brings it to rest instead of stopping it`() {
        run(0, 1_000, playing = true)
        clock.advance(1_050, playing = false, animated = true)
        assertTrue("${clock.flow}", clock.flow > .9f && clock.flow < 1f)
        assertTrue(clock.isEasing(playing = false))
        run(1_100, 2_000, playing = false)
        assertEquals(0f, clock.flow, 0f)
        assertFalse(clock.isEasing(playing = false))
        val stopped = clock.seconds
        run(2_050, 5_000, playing = false)
        assertEquals("time goes on while paused", stopped, clock.seconds, 0f)
    }

    @Test
    fun `nothing jumps after the screen was away`() {
        run(0, 1_000, playing = true)
        clock.advance(3_600_000, playing = true, animated = true)
        assertTrue("${clock.seconds}", clock.seconds <= 2.01f)
    }

    @Test
    fun `without animations it changes at once and never moves`() {
        run(0, 1_000, playing = true, animated = false)
        assertEquals(1f, clock.flow, 0f)
        clock.advance(1_050, playing = false, animated = false)
        assertEquals(0f, clock.flow, 0f)
        assertEquals(0f, clock.seconds, 0f)
        assertFalse(clock.isEasing(playing = false))
    }
}
