package com.svartifoss.snfell.common

import kotlin.math.PI
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LobesTest {
    @Test
    fun `the edge reaches its radius at each point and dips between two`() {
        assertEquals(1f, Lobes.reach(0f), 1e-6f)
        val between = (PI / Lobes.POINTS).toFloat()
        assertEquals(1f - Lobes.DEPTH, Lobes.reach(between), 1e-6f)
        assertEquals(1f, Lobes.reach(2f * between), 1e-4f)
    }

    @Test
    fun `the outline stays in its box and touches the sides`() {
        val points = Lobes.outline(10f, 20f, 110f, 120f)
        var top = Float.MAX_VALUE
        var right = -Float.MAX_VALUE
        for (index in 0 until Lobes.STEPS) {
            val x = points[index * 2]
            val y = points[index * 2 + 1]
            assertTrue(hypot(x - 60f, y - 70f) <= 50f + 1e-3f)
            top = minOf(top, y)
            right = maxOf(right, x)
        }
        assertEquals(20f, top, 1e-3f)
        assertEquals(110f, right, 1e-3f)
    }
}
