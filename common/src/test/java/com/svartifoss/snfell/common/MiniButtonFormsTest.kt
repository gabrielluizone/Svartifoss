package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.glass.GlassShape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

class MiniButtonFormsTest {

    @Test
    fun theStoredValuesNeverChange() {
        assertEquals(listOf("mixed_shapes", "cookie", "clover", "tilted_pill"), MiniButtonForms.values)
    }

    @Test
    fun mixedGivesEveryButtonOfTheRowAnotherForm() {
        val forms = (0..2).map { MiniButtonForms.of(MiniButtonForms.MIXED, it, 40f) }
        assertEquals(3, forms.distinct().size)
        MiniButtonForms.row.forEachIndexed { i, name ->
            assertEquals(forms[i], MiniButtonForms.of(name, 0, 40f))
            // Alone, a form is the same wherever the button is.
            assertEquals(MiniButtonForms.of(name, 0, 40f), MiniButtonForms.of(name, 2, 40f))
        }
    }

    @Test
    fun everyOtherShapeIsARectangle() {
        for (shape in listOf("circle", "pill", "pill_wide_large", "leaf", "square", "later", "", null)) {
            assertNull(shape, MiniButtonForms.of(shape, 0, 40f))
        }
        for (form in MiniButtonForms.values) {
            assertNotNull(MiniButtonForms.of(form, 0, 40f))
            assertTrue(form in MiniButtonCorners.EQUAL_ASPECT)
            // Whoever only knows corners draws a circle.
            assertEquals(List(4) { MiniButtonCorners.PILL }, MiniButtonCorners.of(form, 40f))
        }
    }

    /** They have to look as large as a circle and must not run into the button beside them. */
    @Test
    fun aFormFillsItsButtonAndHardlyLeavesIt() {
        for (size in listOf(30f, 38f, 42f)) for (name in MiniButtonForms.row) {
            val form = MiniButtonForms.of(name, 0, size)!!
            assertEquals(size / 2f, form.shape.centerX, .001f)
            assertEquals(size / 2f, form.shape.centerY, .001f)
            val points = edgeOf(form)
            val wide = points.maxOf { it.first } - points.minOf { it.first }
            val high = points.maxOf { it.second } - points.minOf { it.second }
            assertTrue("$name $size: $wide x $high", max(wide, high) <= size * 1.08f)
            assertTrue("$name $size: $wide x $high", wide >= size * .9f && high >= size * .9f)
            // An icon of half the button's size lies on it whole.
            val room = size * .27f
            for (x in listOf(-room, room)) for (y in listOf(-room, room)) {
                val angle = Math.toRadians(-form.degrees.toDouble())
                val atX = size / 2f + (cos(angle) * x - sin(angle) * y).toFloat()
                val atY = size / 2f + (sin(angle) * x + cos(angle) * y).toFloat()
                assertTrue("$name $size", form.shape.distance(atX, atY) < 0f)
            }
        }
    }

    /** Glance fits a row by its corners, and all of these are round. */
    @Test
    fun theRowOfGlanceTreatsThemAsRound() {
        for (screen in listOf(192f, 225f)) for (count in 1..3) for (form in MiniButtonForms.values) {
            fun row(shape: String) = TransportRow.glanceMiniRow(screen, count, 38f, 38f, shape,
                    MiniButtonPlacement.fromPreference("curved"), round = true)
            assertEquals(row("circle"), row(form))
        }
    }

    /** The edge of a form on its button, turned as it is drawn. */
    private fun edgeOf(form: MiniButtonForm): List<Pair<Float, Float>> {
        val shape = form.shape
        val angle = Math.toRadians(form.degrees.toDouble())
        return (0 until 360).map { degrees ->
            val out = Math.toRadians(degrees.toDouble()).toFloat()
            val reach = reach(shape, out)
            val x = reach * sin(out)
            val y = -reach * cos(out)
            shape.centerX + (cos(angle) * x - sin(angle) * y).toFloat() to
                    shape.centerY + (sin(angle) * x + cos(angle) * y).toFloat()
        }
    }

    private fun reach(shape: GlassShape, angle: Float): Float {
        var low = 0f
        var high = shape.width
        repeat(20) {
            val at = (low + high) / 2f
            if (shape.distance(shape.centerX + at * sin(angle), shape.centerY - at * cos(angle)) < 0f) low = at
            else high = at
        }
        return low
    }
}
