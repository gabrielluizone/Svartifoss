package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.scene.SceneFaces
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoverCutTest {

    @Test
    fun `a shape reaches as far as its sharpest corner`() {
        assertEquals(.5f, CoverCut.reach(CoverShape.CIRCLE), .001f)
        assertEquals(.707f, CoverCut.reach(CoverShape.SQUARE), .001f)
        assertEquals(.682f, CoverCut.reach(CoverShape.LEAF), .001f)
        assertEquals(.5f, CoverCut.reach(CoverShape.COOKIE), .001f)
    }

    @Test
    fun `no point of an outline lies farther out than its reach`() {
        val outlines = mapOf(
                CoverShape.SUPERELLIPSE to Superellipse.outline(-50f, -50f, 50f, 50f),
                CoverShape.COOKIE to Lobes.outline(-50f, -50f, 50f, 50f))
        outlines.forEach { (shape, points) ->
            val farthest = (0 until points.size / 2).maxOf { hypot(points[it * 2], points[it * 2 + 1]) }
            assertTrue("$shape reaches $farthest", farthest <= CoverCut.reach(shape) * 100f + .05f)
        }
    }

    @Test
    fun `a layout with a shape of its own takes none, and the others cut a window or the picture`() {
        listOf("carousel", "note", "chat", "metadata").forEach {
            assertFalse(it, CoverCut.isOffered(it))
            assertNull(it, CoverCut.shapeOf(it, "circle"))
        }
        assertTrue(CoverCut.hasWindow("frame"))
        assertTrue(CoverCut.hasWindow("bento"))
        assertFalse(CoverCut.hasWindow("classic"))
        assertFalse(CoverCut.hasWindow("cassette"))
        assertEquals(CoverShape.MOON, CoverCut.shapeOf("classic", "moon"))
        assertNull(CoverCut.shapeOf("classic", CoverCut.AS_DESIGNED))
        assertEquals(setOf("satellite", "movement", "acoustic", "lunar", "ticket", "transit",
                "side_a", "wheel", "bento", "cookie", "sonar", "rose_window",
                // The twenty of 2026-12-31 all take the chosen shape.
                "herbarium", "saddle", "stack", "zine", "choir", "lumen", "datamosh", "cypher", "eight_oh_eight",
                "overture", "keys", "hoarfrost", "penzance", "anvil", "porteira", "paredao", "calcadao", "laser",
                "photocard", "lamplight",
                // Of the six that came back from the archive, those that show the cover in a window.
                "vinyl", "halo", "depth"),
                SceneFaces.ALL.filter { it.hasCoverWindow }.map { it.key }.toSet())
    }
}
