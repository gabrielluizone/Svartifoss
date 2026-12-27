package com.svartifoss.snfell.common.glass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** The edge of glass that parts, compared with the distances it is made from. */
class GlassCutterTest {
    private val baker = GlassBaker()
    private val cutter = GlassCutter()

    private fun cut(open: Float) = GlassRow.cut(100f, 90f, 176f, 60f, open)

    private fun bake(cut: GlassCut, color: Int = 0xFF4466AA.toInt()) {
        val tints = GlassRowTints(GlassTone.LIGHT, 0xFFCC8855.toInt()).at(cut.parted)
        baker.bake(GlassOrder(GlassStyle.CLEAR, cut, tints), GlassBehind.plain(color))
        cutter.cut(baker)
    }

    private fun distance(cut: GlassCut, x: Float, y: Float): Float {
        val piece = cut.pieces[cut.pieces.indices.first { it == cut.pieces.lastIndex || x < cut.border(it) }]
        val ofWhole = cut.whole!!.distance(x, y)
        return ofWhole + (piece.distance(x, y) - ofWhole) * cut.parted
    }

    /** Calls [check] for every pixel of the edge with how far its middle is from the edge. */
    private fun forEachPixel(cut: GlassCut, check: (at: Int, row: Int, column: Int, distance: Float) -> Unit) {
        val width = 2 * baker.width
        for (row in 1 until 2 * baker.height - 1) for (column in 1 until width - 1) {
            val x = baker.left + (column + .5f) / 2f
            val y = baker.top + (row + .5f) / 2f
            // Two pieces have different corners, so the distance jumps a little where one ends.
            if ((0 until cut.pieces.lastIndex).any { abs(cut.border(it) - x) < 1.5f }) continue
            check(row * width + column, row, column, distance(cut, x, y))
        }
    }

    @Test
    fun theGlassEndsWhereTheDistanceSaysAndItsEdgeIsSmooth() {
        for (open in listOf(.05f, .4f, .8f, .99f)) {
            val cut = cut(open)
            bake(cut)
            var half = 0
            forEachPixel(cut) { at, _, _, distance ->
                val alpha = (cutter.edge[at] ushr 24) / 255f
                if (distance > .3f) assertEquals("$open $distance", 0f, alpha, 0f)
                if (distance in -3f..-.3f) assertEquals("$open $distance", 1f, alpha, 0f)
                // The line of light lies on the glass, so a pixel at the edge can only be denser than the glass.
                if (abs(distance) < .2f) {
                    assertTrue("$open $distance $alpha", alpha > .4f - 2f * distance && alpha < 1f)
                    half++
                }
            }
            assertTrue(half > 200)
        }
    }

    /** The baker's picture fades out over the pixel next to it when it is stretched to the screen. */
    @Test
    fun nothingShowsThroughBetweenTheEdgeAndTheRestOfTheGlass() {
        for (open in listOf(.05f, .4f, .8f, .99f)) {
            val cut = cut(open)
            bake(cut)
            forEachPixel(cut) { at, row, column, distance ->
                if (distance > -.3f || cutter.edge[at] ushr 24 == 255) return@forEachPixel
                val fromRow = (row - 1) / 2
                val fromColumn = (column - 1) / 2
                for (y in fromRow..fromRow + 1) for (x in fromColumn..fromColumn + 1) {
                    assertEquals("$open $distance", 255, cutter.inner[y * baker.width + x] ushr 24)
                }
            }
        }
    }

    @Test
    fun theEdgeHasTheColourOfTheGlassAndTheLightOnIt() {
        val cut = cut(.5f)
        bake(cut)
        var lit = 0
        forEachPixel(cut) { at, row, column, distance ->
            val color = cutter.edge[at]
            if (distance in -3f..-1.5f) {
                val own = baker.body[row / 2 * baker.width + column / 2]
                for (shift in listOf(0, 8, 16)) {
                    assertEquals((own shr shift and 0xFF).toFloat(), (color shr shift and 0xFF).toFloat(), 14f)
                }
            }
            if (distance in -.7f..-.4f && column < 60 && row < 40) {
                assertTrue(color and 0xFF > (baker.body[row / 2 * baker.width + column / 2] and 0xFF))
                lit++
            }
        }
        assertTrue(lit > 10)
    }

    @Test
    fun aLargerCutAfterASmallerOneLeavesNothingBehind() {
        bake(cut(.9f))
        bake(GlassRow.cut(60f, 40f, 90f, 40f, .5f))
        val small = 4 * baker.width * baker.height
        val first = cutter.edge.copyOf(small)
        val fresh = GlassCutter().apply { cut(baker) }
        assertTrue(first.contentEquals(fresh.edge.copyOf(small)))
    }
}
