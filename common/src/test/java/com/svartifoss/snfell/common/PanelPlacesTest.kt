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
                "vertical_left", "vertical_right", "dial", "twin", "wave_timeline", "acoustic_rosette", "ticket_barcode")

        val VOLUME_LAYOUTS = listOf(
                "edge", "edge_tall", "edge_right", "edge_top", "edge_bottom", "ring", "halo", "meter",
                "double_edge", "vertical_left", "vertical_right", "meter_top", "meter_bottom", "dial",
                "halo_top", "halo_bottom", "pillar", "basalt")

        /** Half the room of "12:34" at the panel's size. */
        const val TIME_HALF_WIDTH = 37f
        const val TIME_HALF_HEIGHT = 11f

        /** Half the room of "65%", the usual percentage. */
        const val PERCENT_HALF_WIDTH = 31f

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
            "timeline", "segments", "wave_timeline", "ticket_barcode" -> listOf(line(25f, long, 6.5f))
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
    fun `no two skips share a place`() = everySeekPanel { name, layout, d, controls ->
        // What a finger hits, which reaches past what is drawn.
        val all = steps(controls).map { (place, radius) ->
            place to maxOf(radius, SeekPanelPlaces.stepTarget(layout, d) / 2f)
        }
        all.forEachIndexed { index, (a, radiusA) ->
            all.drop(index + 1).forEach { (b, radiusB) ->
                assertTrue("$name: $a and $b",
                        hypot(a.x - b.x, a.y - b.y) >= radiusA + radiusB - TOUCH)
            }
        }
    }

    @Test
    fun `every skip is a whole target where the watch has room for it`() {
        everySeekPanel { name, layout, d, _ ->
            listOf(false, true).forEach { plated ->
                val target = SeekPanelPlaces.stepTarget(layout, d, plated)
                assertTrue("$name: $target", target in SeekPanelPlaces.STEP_TARGET_DP..TOUCH_TARGET_DP)
                if (d >= 225f && !plated) assertEquals(name, TOUCH_TARGET_DP, target, 0f)
            }
        }
        assertEquals(TOUCH_TARGET_DP, SeekPanelPlaces.stepTarget("edge", 205f), 0f)
    }

    @Test
    fun `the speed answers round its pill, and to nothing else's touch`() =
            everySeekPanel { name, layout, d, _ ->
        listOf(false, true).forEach { plated ->
            val controls = SeekPanelPlaces.controls(layout, d, plated)
            val target = SeekPanelPlaces.speedTarget(layout, d, plated)
            val room = box(target.middle, target.width / 2f, target.height / 2f)
            val pill = box(controls.speed, SeekPanelPlaces.SPEED_WIDTH_DP / 2f,
                    SeekPanelPlaces.SPEED_HEIGHT_DP / 2f)
            assertTrue("$name: the pill is outside", pill.left >= room.left - .01f &&
                    pill.right <= room.right + .01f && pill.top >= room.top - .01f &&
                    pill.bottom <= room.bottom + .01f)
            val time = box(PanelPlace(0f, SeekPanelPlaces.readoutY(layout)), TIME_HALF_WIDTH, TIME_HALF_HEIGHT)
            assertTrue("$name: over the time", !overlap(room, time))
            val step = SeekPanelPlaces.stepTarget(layout, d, plated) / 2f
            listOf(controls.back, controls.forward).forEach { steps ->
                steps.all.forEach { place ->
                    val half = if (place == steps.ten) SeekPanelPlaces.MAIN_STEP_DP / 2f else step
                    // Except where the pill itself is drawn so close to a skip.
                    assertTrue("$name: over $place", !overlap(room, box(place, half, half)) ||
                            overlap(pill, box(place, half, half)))
                }
            }
            // The ring under it is still dragged from the top.
            assertTrue("$name: over the ring", hypot(maxOf(-room.left, room.right),
                    maxOf(-room.top, room.bottom)) <= d / 2f - 15.9f)
            // A skip or a bar stands right over the pill in these three.
            val close = layout == "center_stack" || layout.startsWith("vertical")
            if (!close && !plated) {
                assertTrue("$name: $target", target.width >= 40f && target.height >= 38f)
                if (d >= 225f) assertTrue("$name: $target",
                        target.width >= TOUCH_TARGET_DP && target.height >= TOUCH_TARGET_DP - .01f)
            }
            assertTrue("$name: $target", target.width * target.height >
                    1.4f * SeekPanelPlaces.SPEED_WIDTH_DP * SeekPanelPlaces.SPEED_HEIGHT_DP)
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
    fun `the plain time has its full size between the skips`() = WATCHES.forEach { d ->
        SEEK_LAYOUTS.forEach { layout ->
            val room = SeekPanelPlaces.readoutRoom(layout, d)
            assertTrue("$layout on $d has only $room", room >= 2f * TIME_HALF_WIDTH)
            assertTrue("$layout on $d is wider than the glass", room <= d)
        }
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

    private fun everyVolumePanel(check: (name: String, layout: String, d: Float, centered: Boolean) -> Unit) {
        WATCHES.forEach { d ->
            VOLUME_LAYOUTS.forEach { layout ->
                listOf(false, true).forEach { check("$layout at $d, centered $it", layout, d, it) }
            }
        }
    }

    /** The straight meters as `CircularVolumeBar` lays them out. */
    private fun volumeBar(layout: String, d: Float, centered: Boolean): Box? {
        val long = min(d * .68f, 132f) / 2f
        val short = min(d * .58f, 116f) / 2f
        return when (layout) {
            "meter" -> (if (centered) d * MeterShape.METER_TRACK_Y else 29f).let {
                Box(-long, it - 5.5f, long, it + 5.5f)
            }
            "meter_top" -> Box(-short, -50.5f, short, -39.5f)
            "meter_bottom" -> Box(-short, 39.5f, short, 50.5f)
            "vertical_left", "vertical_right" -> {
                val x = (d / 2f - 22f) * if (layout == "vertical_left") -1f else 1f
                val tall = min(d * .54f, 112f) / 2f
                Box(x - 5.5f, -tall, x + 5.5f, tall)
            }
            "pillar" -> min(d * MeterShape.PILLAR_HEIGHT_FRACTION, MeterShape.PILLAR_HEIGHT_DP).div(2f).let {
                Box(MeterShape.PILLAR_OFFSET_X_DP - 9f, -it, MeterShape.PILLAR_OFFSET_X_DP + 9f, it)
            }
            "basalt" -> min(d * MeterShape.BASALT_WIDTH_FRACTION, MeterShape.BASALT_WIDTH_DP).div(2f).let {
                Box(-it, MeterShape.BASALT_BOTTOM_OFFSET_DP - MeterShape.BASALT_HEIGHT_DP,
                        it, MeterShape.BASALT_BOTTOM_OFFSET_DP)
            }
            else -> null
        }
    }

    @Test
    fun `louder is up or right, quieter across from it, both on the glass`() =
            everyVolumePanel { name, layout, d, centered ->
        listOf(
                VolumePanelPlaces.louder(layout, centered, d, d) to
                        VolumePanelPlaces.quieter(layout, centered, d, d),
                VolumePanelPlaces.louderButton(layout, centered, d, d) to
                        VolumePanelPlaces.quieterButton(layout, centered, d, d)
        ).forEach { (louder, quieter) ->
            if (VolumePanelPlaces.sideways(layout)) {
                assertTrue(name, louder.x > 0f && quieter.x == -louder.x && quieter.y == louder.y)
            } else {
                assertTrue(name, louder.y < 0f && quieter.y == -louder.y && quieter.x == louder.x)
            }
        }
        // A glyph keeps inside its box, so its middle and a little round it have to fit.
        VolumePanelPlaces.louder(layout, centered, d, d).let {
            assertTrue(name, hypot(it.x, it.y) + 8f <= d / 2f)
        }
        VolumePanelPlaces.louderButton(layout, centered, d, d).let {
            assertTrue(name, hypot(it.x, it.y) + MeterShape.VOLUME_STEP_DP / 2f <= d / 2f - 2.9f)
        }
    }

    @Test
    fun `the volume meters run clear of the glyphs, the buttons and the percentage`() =
            everyVolumePanel { name, layout, d, centered ->
        val bar = volumeBar(layout, d, centered) ?: return@everyVolumePanel
        val glyph = VolumePanelPlaces.louder(layout, centered, d, d)
        assertTrue("$name: the glyph", gap(glyph, 8f, bar) >= -TOUCH)
        val button = VolumePanelPlaces.louderButton(layout, centered, d, d)
        assertTrue("$name: the button", gap(button, MeterShape.VOLUME_STEP_DP / 2f, bar) >= -TOUCH)
        val readout = VolumePanelPlaces.readout(layout, centered, d, d)
        assertTrue("$name: the percentage",
                !overlap(box(readout, PERCENT_HALF_WIDTH, TIME_HALF_HEIGHT), bar))
    }

    @Test
    fun `beside an upright meter a whole target covers no more of the bar than its glyph`() =
            everyVolumePanel { name, layout, d, centered ->
        val louder = VolumePanelPlaces.louder(layout, centered, d, d)
        val quieter = VolumePanelPlaces.quieter(layout, centered, d, d)
        listOf(louder, quieter).forEach { glyph ->
            val lean = VolumePanelPlaces.lean(layout, glyph)
            if (!layout.startsWith("vertical")) {
                assertEquals(name, PanelPlace.MIDDLE, lean)
                return@forEach
            }
            // The edges towards the bar: below and outside louder, above and outside quieter.
            val half = TOUCH_TARGET_DP / 2f
            assertEquals(name, 20f, half - kotlin.math.abs(lean.y), 0f)
            assertEquals(name, 20f, half - kotlin.math.abs(lean.x), 0f)
            val reach = PanelPlace(glyph.x + lean.x, glyph.y + lean.y)
            assertTrue(name, kotlin.math.abs(reach.y) > kotlin.math.abs(glyph.y))
            assertTrue(name, kotlin.math.abs(reach.x) < kotlin.math.abs(glyph.x))
            // And the percentage's own tap keeps its circle.
            assertTrue(name, hypot(kotlin.math.abs(reach.x) - half, kotlin.math.abs(reach.y) - half) >= 32f)
        }
    }

    @Test
    fun `the halo is whole, with its glyphs off the line`() = WATCHES.forEach { d ->
        val radius = VolumePanelPlaces.haloRadius(d)
        val shift = VolumePanelPlaces.haloShift(d)
        assertTrue("$d", shift in 10f..34f && radius + shift + 5f <= d / 2f)
        mapOf("halo" to 0f, "halo_top" to -shift, "halo_bottom" to shift).forEach { (layout, middle) ->
            val louder = VolumePanelPlaces.louder(layout, false, d, d)
            val onLine = kotlin.math.abs(kotlin.math.abs(louder.y - middle) - radius)
            assertTrue("$layout at $d", onLine >= 12f + 3f)
        }
    }

    @Test
    fun `a panel with nothing in its middle keeps the percentage there`() {
        listOf("edge", "ring", "halo", "dial", "double_edge", "edge_top").forEach {
            assertEquals(it, PanelPlace.MIDDLE, VolumePanelPlaces.readout(it, false, 192f, 192f))
        }
        assertEquals(MeterShape.PILLAR_READOUT_SHIFT_X_DP,
                VolumePanelPlaces.readout("pillar", false, 192f, 192f).x, 0f)
    }
}
