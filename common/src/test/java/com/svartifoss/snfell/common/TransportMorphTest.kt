package com.svartifoss.snfell.common

import java.io.File
import kotlin.math.abs
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TransportMorphTest {

    private val pairs = TransportGlyph.entries.flatMap { play ->
        TransportGlyph.entries.map { pause -> play to pause }
    }

    /** What an even-odd fill of these outlines covers: the solid ones, less the holes in them. */
    private fun filled(outlines: List<FloatArray>): Float {
        val solid = outlines.filter { outline -> outlines.none { it !== outline && inside(it, outline) } }
        return outlines.sumOf { outline ->
            abs(TransportMorph.area(outline)).toDouble() * if (solid.any { it === outline }) 1 else -1
        }.toFloat()
    }

    /** Whether every point of [inner] is in or on [outer]. */
    private fun inside(outer: FloatArray, inner: FloatArray): Boolean =
            (inner.indices step 2).all { contains(outer, inner[it], inner[it + 1]) }

    private fun contains(outline: FloatArray, x: Float, y: Float): Boolean {
        var odd = false
        for (i in outline.indices step 2) {
            val j = (i + 2) % outline.size
            val ax = outline[i]
            val ay = outline[i + 1]
            val bx = outline[j]
            val by = outline[j + 1]
            val length = hypot(bx - ax, by - ay)
            if (length > 1e-6f) {
                val along = ((x - ax) * (bx - ax) + (y - ay) * (by - ay)) / (length * length)
                if (along in -1e-3f..1.001f &&
                        abs((bx - ax) * (y - ay) - (by - ay) * (x - ax)) / length < 1e-4f) return true
            }
            if ((ay > y) != (by > y) && x < ax + (bx - ax) * (y - ay) / (by - ay)) odd = !odd
        }
        return odd
    }

    private fun xs(outline: FloatArray) = (outline.indices step 2).map { outline[it] }

    @Test
    fun `the outlines come from the drawables' own paths`() {
        TransportMark.entries.forEach { mark ->
            TransportGlyph.entries.forEach { glyph ->
                val name = "glyph_${mark.name.lowercase()}_${glyph.preferenceValue}"
                val xml = File("src/main/res/drawable/$name.xml").readText()
                fun attribute(attribute: String) =
                        Regex("""android:$attribute="([^"]+)"""").find(xml)?.groupValues?.get(1)

                val source = MarkOutline.source(mark, glyph)
                assertEquals(name, attribute("pathData"), source.path)
                assertEquals(name, attribute("viewportWidth")?.toFloat(), source.size)
                assertEquals(name, attribute("translateY")?.toFloat() ?: 0f, source.top)
            }
        }
    }

    @Test
    fun `an outlined mark has its holes and a filled one has none`() {
        val outlined = setOf(TransportGlyph.B, TransportGlyph.C, TransportGlyph.E)
        TransportGlyph.entries.forEach { glyph ->
            assertEquals(if (glyph in outlined) 2 else 1, MarkOutline.of(TransportMark.PLAY, glyph).size)
            assertEquals(if (glyph in outlined) 4 else 2, MarkOutline.of(TransportMark.PAUSE, glyph).size)
        }
        // Measured on the drawings: the sharp outline is 80 of 960 thick all the way round.
        assertEquals(.1031f, filled(MarkOutline.of(TransportMark.PLAY, TransportGlyph.C)), .0005f)
        assertEquals(.2222f, filled(MarkOutline.of(TransportMark.PAUSE, TransportGlyph.C)), .0005f)
    }

    @Test
    fun `the change starts on one mark and ends on the other`() {
        pairs.forEach { (play, pause) ->
            val morph = TransportMorph(play, pause)
            assertEquals("$play to $pause, start",
                    filled(morph.outlinesAt(0f)), filled(morph.outlinesAt(.0005f)), .002f)
            assertEquals("$play to $pause, end",
                    filled(morph.outlinesAt(1f)), filled(morph.outlinesAt(.9995f)), .002f)
        }
    }

    @Test
    fun `the halves part and the gap only grows`() {
        pairs.forEach { (play, pause) ->
            val morph = TransportMorph(play, pause)
            var last = 0f
            for (step in 1..19) {
                val outlines = morph.outlinesAt(step / 20f)
                val halves = outlines.sortedByDescending { abs(TransportMorph.area(it)) }.take(2)
                        .sortedBy { xs(it).min() }
                val gap = xs(halves[1]).min() - xs(halves[0]).max()
                assertTrue("$play to $pause at $step: $gap after $last", gap > last)
                last = gap
            }
        }
    }

    @Test
    fun `a hole stays inside its half`() {
        pairs.forEach { (play, pause) ->
            val morph = TransportMorph(play, pause)
            for (step in 1..19) {
                val outlines = morph.outlinesAt(step / 20f)
                val halves = outlines.sortedByDescending { abs(TransportMorph.area(it)) }.take(2)
                (outlines - halves.toSet()).forEach { hole ->
                    assertTrue("$play to $pause at $step", halves.any { inside(it, hole) })
                }
            }
        }
    }
}
