package com.svartifoss.snfell.common.scene

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneCoverTest {

    /** The division of `SceneCover.shader`, for every cover size a phone sends. */
    @Test
    fun `a cover shown whole starts at its edge at every size`() {
        var wider = 0
        for (side in 64..800) for (drawn in 24..224 step 4) {
            val shown = drawn.toFloat() / (drawn.toFloat() / side)
            if (shown > side) wider++
            val start = startOnCover(side * .5f, shown, side)
            assertTrue("$drawn dp of $side px starts at $start", start in 0f..0.01f)
        }
        // Without the rounding this test would pass whatever the function did.
        assertTrue(wider > 0)
    }

    @Test
    fun `a part of a cover stays on it`() {
        assertEquals(100f, startOnCover(150f, 100f, 300), 0f)
        assertEquals(0f, startOnCover(20f, 100f, 300), 0f)
        assertEquals(200f, startOnCover(290f, 100f, 300), 0f)
    }
}
