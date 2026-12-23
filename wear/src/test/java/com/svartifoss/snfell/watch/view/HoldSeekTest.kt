package com.svartifoss.snfell.watch.view

import com.svartifoss.snfell.common.actions.StandardActions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HoldSeekTest {
    private val song = 4 * 60_000L
    private val podcast = 90 * 60_000L

    @Test
    fun `holding goes the way a press goes`() {
        assertEquals(-1, HoldSeek.direction(StandardActions.ACTION_SKIP_TO_PREV, null))
        assertEquals(1, HoldSeek.direction(StandardActions.ACTION_SKIP_TO_NEXT, null))
        assertEquals(-1, HoldSeek.direction("anything", -10_000L))
        assertEquals(1, HoldSeek.direction("anything", 30_000L))
    }

    @Test
    fun `other buttons are not held for this`() {
        assertEquals(0, HoldSeek.direction(StandardActions.ACTION_VOLUME_UP, null))
        assertEquals(0, HoldSeek.direction(StandardActions.ACTION_VOLUME_UP, 0L))
        assertEquals(0, HoldSeek.direction(null, null))
    }

    @Test
    fun `a short hold stays near and a long one crosses the track`() {
        assertEquals(8_000L, HoldSeek.travelledMs(1_000L, song))
        assertEquals(12_000L + 70_000L, HoldSeek.travelledMs(5_000L, song))
        assertTrue(HoldSeek.travelledMs(15_000L, song) >= song)
    }

    @Test
    fun `only long tracks reach the third speed`() {
        assertEquals(HoldSeek.travelledMs(4_500L, song), HoldSeek.travelledMs(4_500L, podcast))
        assertEquals(60_000L, HoldSeek.travelledMs(5_500L, podcast) - HoldSeek.travelledMs(4_500L, podcast))
        assertEquals(20_000L, HoldSeek.travelledMs(5_500L, song) - HoldSeek.travelledMs(4_500L, song))
    }

    @Test
    fun `it never goes backwards while held`() {
        var before = 0L
        for (held in 0L..12_000L step HoldSeek.TICK_MS) {
            val now = HoldSeek.travelledMs(held, podcast)
            assertTrue(now >= before)
            before = now
        }
    }
}
