package com.svartifoss.snfell.common.meter

import com.svartifoss.snfell.common.MeterTrack
import com.svartifoss.snfell.common.SeekPanelPlaces
import com.svartifoss.snfell.common.panel.SeekSkinMeter
import com.svartifoss.snfell.common.scene.TicketScene
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class SongSeekMeterTest {
    @Test
    fun rosetteLightsOneDiamondThenBothTrianglesAtEachSeam() {
        assertEquals(0, Rosette.stepsAt(null))
        assertEquals(0, Rosette.stepsAt(-1f))
        assertEquals(180, Rosette.stepsAt(2f))
        for (step in 0..180) {
            assertEquals(step, Rosette.stepsAt(step / 180f))
        }
    }

    @Test
    fun theNewMetersLeaveExistingSeekStylesAlone() {
        assertTrue(SeekSkinMeter.drawsRing("edge"))
        for (layout in listOf("edge", "timeline", "wave_timeline")) {
            assertNull(SongSeekMeter.track(layout, 96f, 96f, 192f, 1f))
        }
    }

    @Test
    fun theRingFitsBetweenTheStepsAndTheBezel() {
        for (d in listOf(192f, 205f, 225f, 240f)) {
            val key = SongSeekMeter.ROSETTE
            val ring = SongSeekMeter.track(key, d / 2f, d / 2f, d, 1f) as MeterTrack.Arc
            val scale = ring.radius / Rosette.MIDDLE
            assertTrue(Rosette.OUTSIDE * scale < d / 2f)
            val steps = SeekPanelPlaces.controls(key, d).forward
            steps.all.forEach { place ->
                val size = if (place == steps.ten) SeekPanelPlaces.MAIN_STEP_DP else SeekPanelPlaces.STEP_DP
                assertTrue("Step at $place on $d", hypot(place.x, place.y) + size / 2f <= Rosette.INSIDE * scale)
            }
        }
    }

    @Test
    fun ticketBarsStayInTheirPrintAreaAndThePanelScalesThemWithDensity() {
        val bars = Barcode.bars("Track", "Artist", TicketScene.PRINT, TicketScene.ROOM)
        assertEquals(TicketScene.PRINT, bars.first(), .001f)
        assertTrue(bars[bars.size - 2] + bars.last() <= TicketScene.PRINT + TicketScene.ROOM + .001f)
        val line = SongSeekMeter.track(SongSeekMeter.BARCODE, 200f, 200f, 400f, 2f) as MeterTrack.Line
        assertEquals(250f, line.y0, 0f)
        assertEquals(264f, line.length, .001f)
        assertEquals(400f, line.x0 + line.x1, .001f)
    }
}
