package com.svartifoss.snfell.common.glass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

class GlassShapeTest {
    private val shape = GlassShape(10f, 20f, 70f, 60f, 20f, 0f, 8f, 4f)

    @Test
    fun distanceIsMeasuredFromTheEdgeAndIsNegativeInside() {
        assertEquals(-20f, shape.distance(40f, 40f), .001f)
        assertEquals(0f, shape.distance(10f, 45f), .001f)
        assertEquals(5f, shape.distance(75f, 40f), .001f)
        assertEquals(-3f, shape.distance(40f, 57f), .001f)
    }

    @Test
    fun everyCornerHasItsOwnRadius() {
        // The corner of the box itself lies outside by the diagonal less the radius.
        fun outside(radius: Float) = radius * (sqrt(2f) - 1f)
        assertEquals(outside(20f), shape.distance(10f, 20f), .001f)
        assertEquals(0f, shape.distance(70f, 20f), .001f)
        assertEquals(outside(8f), shape.distance(70f, 60f), .001f)
        assertEquals(outside(4f), shape.distance(10f, 60f), .001f)
    }

    @Test
    fun aCornerIsNeverRounderThanTheShapeIsHigh() {
        val pill = GlassShape(0f, 0f, 100f, 20f, 90f)
        assertEquals(10f, pill.half, 0f)
        assertEquals(0f, pill.distance(0f, 10f), .001f)
        assertEquals(10f * (sqrt(2f) - 1f), pill.distance(0f, 0f), .001f)
    }

    @Test
    fun theSlopePointsStraightOut() {
        val out = FloatArray(2)
        fun slope(x: Float, y: Float) = shape.slope(x, y, out).let { out[0] to out[1] }
        assertEquals(-1f to 0f, slope(11f, 45f))
        assertEquals(1f to 0f, slope(69f, 40f))
        assertEquals(0f to -1f, slope(45f, 21f))
        assertEquals(0f to 1f, slope(45f, 59f))
        val (x, y) = slope(14f, 24f)
        assertTrue(x < 0f && y < 0f)
        assertEquals(1f, sqrt(x * x + y * y), .001f)
    }

    @Test
    fun aCutIsMadeOfItsPiecesOnlyOnceTheyHaveParted() {
        val whole = GlassShape(0f, 0f, 60f, 20f, 10f)
        val pieces = listOf(GlassShape(0f, 0f, 25f, 20f, 10f), GlassShape(35f, 0f, 60f, 20f, 10f))
        assertEquals(listOf(whole), GlassCut(pieces, whole, 0f).shapes)
        assertNull(GlassCut(pieces, whole, .5f).shapes)
        assertEquals(pieces, GlassCut(pieces, whole, 1f).shapes)
        assertNotNull(GlassCut(pieces).shapes)
        assertEquals(30f, GlassCut(pieces).border(0), 0f)
    }
}
