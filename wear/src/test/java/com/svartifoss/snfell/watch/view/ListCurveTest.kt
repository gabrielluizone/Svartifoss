package com.svartifoss.snfell.watch.view

import com.svartifoss.snfell.watch.view.compose.CurvedListScaling
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ListCurveTest {

    // Google's queue on the TicWatch Pro 5: 466px across, rows of 104px with 8px between them.
    private val viewport = 466f
    private val row = 104f

    /** Medians of the recording: distance from the end as a fraction of the screen, scale, brightness. */
    @Test
    fun theCurveIsTheOneOfGooglesQueue() {
        val measured = listOf(
                Triple(.225f, .88f, .81f),
                Triple(.25f, .905f, .84f),
                Triple(.275f, .93f, .90f),
                Triple(.3f, .95f, .94f),
                Triple(.325f, .975f, .96f),
                Triple(.35f, .99f, .98f),
                Triple(.4f, 1f, 1f))
        for ((distance, scale, alpha) in measured) {
            val progress = ListCurve.progress(distance * viewport, row, viewport)
            assertEquals("scale at $distance", scale, ListCurve.scaleAt(progress), .012f)
            assertEquals("brightness at $distance", alpha, ListCurve.alphaAt(progress), .025f)
        }
    }

    /** The Compose lists get the same curve through the column's own parameters. */
    @Test
    fun theScalingLazyColumnFollowsTheSameCurve() {
        val margin = viewport / 20f
        val whole = viewport + 2f * margin
        for (height in listOf(60f, 84f, 104f, 130f, 160f, 200f)) {
            var distance = 0f
            while (distance <= viewport / 2f) {
                val size = ((height / whole - CurvedListScaling.minElementHeight) /
                        (CurvedListScaling.maxElementHeight - CurvedListScaling.minElementHeight))
                        .coerceIn(0f, 1f)
                val area = CurvedListScaling.minTransitionArea +
                        (CurvedListScaling.maxTransitionArea - CurvedListScaling.minTransitionArea) * size
                val raw = 1f - (distance + margin) / whole / area
                val eased = if (raw <= 0f) 0f else CurvedListScaling.scaleInterpolator.transform(raw)
                val column = 1f - (1f - CurvedListScaling.edgeScale) * eased
                val curve = ListCurve.scaleAt(ListCurve.progress(distance, height, viewport))
                assertEquals("$height tall, $distance from the end", curve, column, .008f)
                distance += 5f
            }
        }
    }

    private fun list(scroll: Float, count: Int = 9): List<CurvedRow> = ListCurve.layOut(
            FloatArray(count) { it * (row + GAP) - scroll }, FloatArray(count) { row }, viewport)

    @Test
    fun theGapBetweenRowsNeverChanges() {
        var scroll = -150f
        while (scroll < 700f) {
            list(scroll).zipWithNext { upper, lower ->
                assertEquals("scrolled $scroll", GAP, lower.top - (upper.top + row * upper.scale), .01f)
            }
            scroll += 7f
        }
    }

    @Test
    fun rowsShrinkAndDimAwayFromTheMiddle() {
        val rows = list(scroll = 4f * (row + GAP) - (viewport - row) / 2f)
        assertEquals("the row in the middle", CurvedRow((viewport - row) / 2f, 1f, 1f), rows[4])
        for (index in 0 until 4) {
            assertTrue(rows[index].scale <= rows[index + 1].scale)
            assertTrue(rows[index].alpha <= rows[index + 1].alpha)
        }
        // The rows below mirror the ones above.
        for (step in 1..4) assertEquals(rows[4 - step].scale, rows[4 + step].scale, .001f)
    }

    /** A jump here would show as a row twitching while the finger moves slowly. */
    @Test
    fun aSlowScrollMovesEveryRowSmoothly() {
        var before = list(-150f)
        var scroll = -149f
        while (scroll < 700f) {
            val now = list(scroll)
            now.forEachIndexed { index, place ->
                assertTrue("row $index at $scroll", kotlin.math.abs(place.top - before[index].top) < 3f)
                assertTrue("row $index at $scroll", kotlin.math.abs(place.scale - before[index].scale) < .01f)
            }
            before = now
            scroll += 1f
        }
    }

    @Test
    fun anEmptyOrUnmeasuredListIsLeftAlone() {
        assertTrue(ListCurve.layOut(FloatArray(0), FloatArray(0), viewport).isEmpty())
        assertEquals(listOf(CurvedRow(5f, 1f, 1f)),
                ListCurve.layOut(floatArrayOf(5f), floatArrayOf(row), 0f))
    }

    private companion object {
        const val GAP = 8f
    }
}
