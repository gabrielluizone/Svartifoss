package com.svartifoss.snfell.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpressiveRingTest {
    private data class Arc(val from: Float, val to: Float, val played: Boolean)

    private fun arcs(progress: Float) = buildList {
        FaceGeometry.Expressive.ringArcs(progress) { start, end, played ->
            add(Arc(start, end, played))
        }
    }

    @Test fun bothJoinsLeaveRoomForRoundedCaps() {
        for (progress in listOf(.1f, .25f, .5f, .8f, .95f)) {
            val (track, played) = arcs(progress)
            val noonGap = 360f - track.to + played.from
            val positionGap = track.from - played.to
            assertTrue(noonGap > 7f)
            assertEquals(noonGap, positionGap, .001f)
            assertEquals(progress * 360f, (track.from + played.to) / 2f, .001f)
        }
    }

    @Test fun overlappingGapsNeverReverseAnArcOrCloseTheRing() {
        for (step in -1..101) {
            val parts = arcs(step / 100f)
            assertTrue(parts.isNotEmpty())
            assertTrue(parts.all { it.from > 0f && it.from < it.to && it.to < 360f })
        }
        val gap = FaceGeometry.Expressive.RING_GAP_DEGREES / 2f
        assertEquals(Arc(gap, 360f - gap, false), arcs(0f).single())
        assertEquals(Arc(gap, 360f - gap, true), arcs(1f).single())
    }
}
