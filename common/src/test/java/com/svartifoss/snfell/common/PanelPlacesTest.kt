package com.svartifoss.snfell.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/**
 * Pins the volume and seek panels' places: the overlay's own, and the progress screen's controls,
 * which have to stay on the round glass and off the meter, the time and each other in every layout.
 */
class PanelPlacesTest {

    private companion object {
        val WATCHES = listOf(192f, 205f, 225f, 240f)

        val SEEK_LAYOUTS = listOf(
                "edge", "edge_thin", "edge_thick", "edge_wave", "timeline", "timeline_top",
                "timeline_bottom", "segments", "segments_top", "segments_bottom", "center_stack",
                "vertical_left", "vertical_right", "dial", "twin", "wave_timeline")

        val VOLUME_LAYOUTS = listOf(
                "edge", "edge_tall", "edge_right", "edge_top", "edge_bottom", "ring", "halo", "meter",
                "double_edge", "vertical_left", "vertical_right", "meter_top", "meter_bottom", "dial",
                "halo_top", "halo_bottom", "pillar", "basalt")

        /** Half the room of "12:34" at the panel's size. */
        const val TIME_HALF_WIDTH = 37f
        const val TIME_HALF_HEIGHT = 11f

        /** Discs may touch by a hair where a corner of the time meets a round button. */
        const val TOUCH = 1.5f
    }

    private class Box(val left: Float, val top: Float, val right: Float, val bottom: Float)

    private fun box(place: PanelPlace, halfWidth: Float, halfHeight: Float) = Box(
            place.x - halfWidth, place.y - halfHeight, place.x + halfWidth, place.y + halfHeight)

    /** How far [disc]'s edge is from [box]: below zero where they overlap. */
    private fun gap(disc: PanelPlace, radius: Float, box: Box): Float {
        val dx = maxOf(box.left - disc.x, 0f, disc.x - box.right)
        val dy = maxOf(box.top - disc.y, 0f, disc.y - box.bottom)
        return hypot(dx, dy) - radius
    }

    private fun overlap(a: Box, b: Box) =
            a.left < b.right && b.left < a.right && a.top < b.bottom && b.top < a.bottom

    /** The bars of a seek layout as `OverlayProgressMeter` draws them, thumb included. */
    private fun bars(layout: String, d: Float): List<Box> {
        val long = min(d * .68f, 132f) / 2f
        fun line(y: Float, half: Float, thick: Float) = Box(-half, y - thick, half, y + thick)
        return when (layout) {
            "timeline", "segments", "wave_timeline" -> listOf(line(25f, long, 6.5f))
            "timeline_top", "segments_top" -> listOf(line(d * -.23f, long, 6.5f))
            "timeline_bottom", "segments_bottom" -> listOf(line(d * .23f, long, 6.5f))
            "twin" -> listOf(line(d * -.18f, long, 4f), line(d * .18f, long, 4f))
            "center_stack" -> min(d * .52f, 104f).div(2f).let {
                listOf(line(-15f, it, 3f), line(15f, it, 3f))
            }
            "vertical_left", "vertical_right" -> {
                val x = d * if (layout == "vertical_left") -.28f else .28f
                val tall = min(d * .55f, 118f) / 2f
                listOf(Box(x - 4.5f, -tall, x + 4.5f, tall))
            }
            else -> emptyList()
        }
    }

    private fun steps(controls: SeekPanelPlaces.Controls): List<Pair<PanelPlace, Float>> =
            listOf(controls.back, controls.forward).flatMap {
                listOf(it.five to SeekPanelPlaces.STEP_DP / 2f,
                        it.ten to SeekPanelPlaces.MAIN_STEP_DP / 2f,
                        it.thirty to SeekPanelPlaces.STEP_DP / 2f)
            }

    private fun everySeekPanel(check: (name: String, layout: String, d: Float,
            controls: SeekPanelPlaces.Controls) -> Unit) {
        WATCHES.forEach { d ->
            SEEK_LAYOUTS.forEach { layout ->
                check("$layout at $d", layout, d, SeekPanelPlaces.controls(layout, d))
            }
        }
    }

    @Test
    fun `every skip stays on the round glass`() = everySeekPanel { name, _, d, controls ->
        steps(controls).forEach { (place, radius) ->
            assertTrue("$name: $place", hypot(place.x, place.y) + radius <= d / 2f - 3f)
        }
        val speed = controls.speed
        assertTrue("$name: speed", hypot(SeekPanelPlaces.SPEED_WIDTH_DP / 2f,
                kotlin.math.abs(speed.y) + SeekPanelPlaces.SPEED_HEIGHT_DP / 2f) <= d / 2f)
    }

    @Test
    fun `no two skips share a place`() = everySeekPanel { name, _, _, controls ->
        val all = steps(controls)
        all.forEachIndexed { index, (a, radiusA) ->
            all.drop(index + 1).forEach { (b, radiusB) ->
                assertTrue("$name: $a and $b",
                        hypot(a.x - b.x, a.y - b.y) >= radiusA + radiusB - TOUCH)
            }
        }
    }

    @Test
    fun `the meter runs clear of the skips, the speed and the time`() =
            everySeekPanel { name, layout, d, controls ->
        val time = box(PanelPlace(0f, SeekPanelPlaces.readoutY(layout)), TIME_HALF_WIDTH, TIME_HALF_HEIGHT)
        val speed = box(controls.speed, SeekPanelPlaces.SPEED_WIDTH_DP / 2f,
                SeekPanelPlaces.SPEED_HEIGHT_DP / 2f)
        bars(layout, d).forEach { bar ->
            steps(controls).forEach { (place, radius) ->
                assertTrue("$name: $place is on the meter", gap(place, radius, bar) >= -TOUCH)
            }
            assertTrue("$name: the time is on the meter", !overlap(time, bar))
            assertTrue("$name: the speed is on the meter", !overlap(speed, bar))
        }
        steps(controls).forEach { (place, radius) ->
            assertTrue("$name: $place is on the time", gap(place, radius, time) >= -TOUCH)
            assertTrue("$name: $place is on the speed", gap(place, radius, speed) >= -TOUCH)
        }
        assertTrue("$name: the speed is on the time", !overlap(speed, time))
    }

    @Test
    fun `the dial is left alone`() = WATCHES.forEach { d ->
        val controls = SeekPanelPlaces.controls("dial", d)
        // Its arc and thumb, all the way round but for the gap at the bottom.
        val arc = (135..405 step 5).map { Math.toRadians(it.toDouble()) }.map {
            PanelPlace(cos(it).toFloat() * d * .2f, 22f + sin(it).toFloat() * d * .2f)
        }
        steps(controls).forEach { (place, radius) ->
            arc.forEach { point ->
                assertTrue("$place at $d", hypot(place.x - point.x, place.y - point.y) >= radius + 4.5f - TOUCH)
            }
        }
        // The speed is inside it.
        assertTrue(hypot(SeekPanelPlaces.SPEED_WIDTH_DP / 2f, SeekPanelPlaces.SPEED_HEIGHT_DP / 2f) <
                d * .2f - 4.5f)
        assertEquals(22f, controls.speed.y, 0f)
    }

    @Test
    fun `back is on the left and forward on the right, or down and up beside an upright meter`() =
            everySeekPanel { name, layout, _, controls ->
        controls.back.all.zip(controls.forward.all).forEach { (back, forward) ->
            if (layout.startsWith("vertical") && back.x == forward.x) {
                assertTrue(name, forward.y < back.y)
            } else {
                assertTrue(name, back.x < 0f && forward.x > 0f)
                assertEquals(name, back.y, forward.y, 0f)
            }
        }
    }

    @Test
    fun `louder is up or right, quieter across from it, both on the glass`() {
        WATCHES.forEach { d ->
            VOLUME_LAYOUTS.forEach { layout ->
                listOf(false, true).forEach { centered ->
                    val name = "$layout at $d, centered $centered"
                    val louder = VolumePanelPlaces.louder(layout, centered, d, d)
                    val quieter = VolumePanelPlaces.quieter(layout, centered, d, d)
                    if (VolumePanelPlaces.sideways(layout)) {
                        assertTrue(name, louder.x > 0f && quieter.x == -louder.x && quieter.y == louder.y)
                    } else {
                        assertTrue(name, louder.y < 0f && quieter.y == -louder.y && quieter.x == louder.x)
                    }
                    // A glyph keeps inside its box, so its middle and a little round it have to fit.
                    assertTrue(name, hypot(louder.x, louder.y) + 8f <= d / 2f)
                }
            }
        }
    }

    @Test
    fun `the percentage leaves the flat meters room`() {
        WATCHES.forEach { d ->
            mapOf("meter" to 29f, "meter_top" to -45f, "meter_bottom" to 45f).forEach { (layout, bar) ->
                val readout = VolumePanelPlaces.readout(layout, false, d, d)
                assertTrue(layout, kotlin.math.abs(bar - readout.y) > TIME_HALF_HEIGHT + 10f)
            }
        }
        assertEquals(PanelPlace.MIDDLE, VolumePanelPlaces.readout("edge", false, 192f, 192f))
        assertEquals(MeterShape.PILLAR_READOUT_SHIFT_X_DP,
                VolumePanelPlaces.readout("pillar", false, 192f, 192f).x, 0f)
    }
}
