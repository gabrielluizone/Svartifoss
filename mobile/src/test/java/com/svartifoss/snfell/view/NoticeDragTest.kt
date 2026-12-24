package com.svartifoss.snfell.view

import org.junit.Assert.assertEquals
import org.junit.Test

class NoticeDragTest {
    private fun leaves(distance: Float, velocity: Float = 0f) = NoticeDrag.leaves(distance, velocity, 2f)

    @Test
    fun aShortPullGoesBack() {
        assertEquals(0, leaves(0f))
        assertEquals(0, leaves(60f))
        assertEquals(0, leaves(-60f, 300f))
    }

    @Test
    fun aLongPullLeavesTheWayItWasPulled() {
        assertEquals(1, leaves(120f))
        assertEquals(-1, leaves(-120f))
    }

    @Test
    fun aThrowLeavesFromAnywhereAndAThrowBackStays() {
        assertEquals(1, leaves(30f, 1_500f))
        assertEquals(-1, leaves(-30f, -1_500f))
        assertEquals(0, leaves(200f, -1_500f))
    }

    @Test
    fun itFadesWithTheDistance() {
        assertEquals(1f, NoticeDrag.alpha(0f, 100f), 0f)
        assertEquals(.5f, NoticeDrag.alpha(-50f, 100f), 0f)
        assertEquals(0f, NoticeDrag.alpha(300f, 100f), 0f)
    }
}
