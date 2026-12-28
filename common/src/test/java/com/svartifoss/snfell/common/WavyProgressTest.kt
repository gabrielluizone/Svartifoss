package com.svartifoss.snfell.common

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WavyProgressTest {

    private val line = MeterTrack.Line(0f, 0f, 400f, 0f)
    private val ring = MeterTrack.Arc(0f, 0f, 93f, -90f, 360f)

    private fun curve(
            track: MeterTrack, played: Float, amplitude: Float = 3f, wavelength: Float = 40f, phase: Float = 0f
    ) = WavyCurve().apply { build(track, played, amplitude, wavelength, phase) }

    /** Points along the drawn line, from its start to its end. */
    private fun WavyCurve.samples(perPiece: Int = 20): List<Pair<Float, Float>> =
            (0 until pieces).flatMap { piece ->
                val start = piece * 4
                fun at(t: Float, axis: Int): Float {
                    val a = points[start + axis]
                    val b = points[start + 2 + axis]
                    val c = points[start + 4 + axis]
                    return (1f - t) * (1f - t) * a + 2f * (1f - t) * t * b + t * t * c
                }
                (0..perPiece).map { at(it / perPiece.toFloat(), 0) to at(it / perPiece.toFloat(), 1) }
            }

    @Test
    fun `the measures are the ones of Android's own indicator`() {
        // LinearProgressIndicatorTokens: 4 dp thick, 3 dp to each side, 40 dp long, 4 dp apart.
        assertEquals(3f, WavyProgress.amplitude(4f, 1f), 0f)
        assertEquals(10f, WavyProgress.waves(line, 4f, 1f), 1e-4f)
        assertEquals(4f, WavyProgress.gap(4f, 1f), 0f)
        assertEquals(1800L, WavyProgress.PERIOD_MS)
        // Its thick version keeps all of them.
        assertEquals(3f, WavyProgress.amplitude(8f, 1f), 0f)
        assertEquals(10f, WavyProgress.waves(line, 8f, 1f), 1e-4f)
        assertEquals(4f, WavyProgress.gap(8f, 1f), 0f)
        // A thinner line is the same drawing, smaller.
        assertEquals(1.5f, WavyProgress.amplitude(2f, 1f), 0f)
        assertEquals(20f, WavyProgress.waves(line, 2f, 1f), 1e-4f)
        // And all of it grows with the screen's density.
        assertEquals(6f, WavyProgress.amplitude(8f, 2f), 0f)
    }

    @Test
    fun `both ends meet the track at every phase including a short and reversed arc`() {
        for (track in listOf(line, ring, MeterTrack.Arc(20f, 30f, 80f, 270f, -125f))) {
            for (phase in listOf(0f, .13f, .25f, .72f, .99f)) {
                for (played in listOf(.3f, 9f, 37f, track.length)) {
                    val drawn = curve(track, played, phase = phase)
                    for (end in 0..1) {
                        val expected = FloatArray(2)
                        track.pointAt(end * played / track.length, expected)
                        val at = end * drawn.pieces * 4
                        assertEquals(expected[0], drawn.points[at], .001f)
                        assertEquals(expected[1], drawn.points[at + 1], .001f)
                    }
                }
            }
        }
    }

    @Test
    fun `the wave travels towards its start without moving either tip`() {
        val samples = curve(line, 400f, phase = .25f).samples()
        assertEquals(3f, samples.minByOrNull { abs(it.first - 40f) }!!.second, .1f)
        assertEquals(0f, samples.first().second, 0f)
        assertEquals(0f, samples.last().second, 0f)
        assertEquals(.5f, WavyProgress.envelope(10f, 100f, 20f), .001f)
        assertEquals(.5f, WavyProgress.envelope(90f, 100f, 20f), .001f)
    }

    @Test
    fun `the line covers what was played at every phase`() {
        listOf(0f, .13f, .5f, .77f, .99f).forEach { phase ->
            listOf(.5f, 7f, 20f, 133f, 400f).forEach { played ->
                val points = curve(line, played, phase = phase).samples()
                assertEquals("$played at $phase", 0f, points.first().first, .01f)
                assertEquals("$played at $phase", played, points.last().first, .01f)
                assertTrue(points.all { abs(it.second) <= 3.001f })
            }
        }
    }

    @Test
    fun `a ring is made of whole waves`() {
        val waves = WavyProgress.waves(ring, 4f, 1f)
        assertEquals(15f, waves, 0f)
        assertEquals(5f, WavyProgress.waves(MeterTrack.Arc(0f, 0f, 10f, 0f, 360f), 4f, 1f), 0f)
        // So the end of the last one is the start of the first.
        val points = curve(ring, ring.length, wavelength = ring.length / waves, phase = .3f).samples()
        assertEquals(points.first().first, points.last().first, .02f)
        assertEquals(points.first().second, points.last().second, .02f)
    }

    /** The ring lies against the edge of the screen, so nothing of the wave may leave it outwards. */
    @Test
    fun `on a ring the crests touch the track and the rest is inside`() {
        val radii = curve(ring, ring.length, wavelength = ring.length / 15f).samples()
                .map { hypot(it.first, it.second) }
        assertEquals(93f, radii.maxOrNull()!!, .3f)
        assertEquals(87f, radii.minOrNull()!!, .3f)
    }

    @Test
    fun `the wave of a ring keeps to the outer edge of its other styles`() {
        // A ring of 6 dp around 93 reaches from 90 to 96, which is the edge of a 192 dp screen.
        val track = WavyProgress.ringTrack(96f, 96f, 93f, 6f, -90f, 360f)
        val stroke = 6f * WavyProgress.RING_SHARE
        assertEquals(96f, track.radius + stroke / 2f, 1e-3f)
        // Its troughs end about where the thickest style would, clear of the buttons at the bottom.
        val inner = track.radius - 2f * WavyProgress.amplitude(stroke, 1f) - stroke / 2f
        assertEquals(9f, 96f - inner, .1f)
    }

    @Test
    fun `the wave has no corners`() {
        listOf(line to 40f, ring to ring.length / 15f).forEach { (track, wavelength) ->
            val drawn = curve(track, track.length, wavelength = wavelength, phase = .4f)
            for (joint in 1 until drawn.pieces) {
                val at = joint * 4
                fun direction(from: Int, to: Int) = atan2(
                        drawn.points[to + 1] - drawn.points[from + 1], drawn.points[to] - drawn.points[from])
                var turn = abs(direction(at - 2, at) - direction(at, at + 2))
                if (turn > PI) turn = (2 * PI - turn).toFloat()
                assertEquals("joint $joint", 0f, turn, .002f)
            }
        }
    }

    @Test
    fun `a flat wave is the track itself`() {
        curve(ring, 300f, amplitude = 0f).samples().forEach {
            assertEquals(93f, hypot(it.first, it.second), .01f)
        }
        curve(line, 300f, amplitude = 0f).samples().forEach { assertEquals(0f, it.second, 1e-5f) }
    }

    @Test
    fun `the room between the lines opens with the first pixels played`() {
        assertEquals(0f, WavyProgress.spacing(0f, 4f, 4f), 0f)
        // Two round ends of 2 and the empty 4 between them.
        assertEquals(8f, WavyProgress.spacing(50f, 4f, 4f), 0f)
        var last = 0f
        for (played in 1..10) {
            val spacing = WavyProgress.spacing(played.toFloat(), 4f, 4f)
            assertTrue(spacing >= last)
            last = spacing
        }
    }

    @Test
    fun `the dot at the end goes as the line reaches it`() {
        assertEquals(4f, WavyProgress.endDot(0f, 400f, 4f, 4f), 0f)
        assertEquals(4f, WavyProgress.endDot(396f, 400f, 4f, 4f), 0f)
        assertEquals(2f, WavyProgress.endDot(398f, 400f, 4f, 4f), 0f)
        assertEquals(0f, WavyProgress.endDot(400f, 400f, 4f, 4f), 0f)
    }

    @Test
    fun `the first frame draws the wave as it is`() {
        val playing = WaveClock()
        assertTrue(playing.advance(playing = true, animate = true, nowMs = 1_000L))
        assertEquals(1f, playing.height, 0f)
        val paused = WaveClock()
        assertFalse(paused.advance(playing = false, animate = true, nowMs = 1_000L))
        assertEquals(0f, paused.height, 0f)
    }

    @Test
    fun `a pause lets the wave down while it goes on travelling, and then asks for nothing`() {
        val clock = WaveClock()
        clock.advance(playing = true, animate = true, nowMs = 1_000L)
        clock.advance(playing = false, animate = true, nowMs = 1_016L)
        val before = clock.phase
        assertTrue(clock.advance(playing = false, animate = true, nowMs = 1_100L))
        assertTrue(clock.height in .01f..1f && clock.phase > before)
        assertFalse(clock.advance(playing = false, animate = true, nowMs = 1_016L + WavyProgress.CHANGE_MS))
        assertEquals(0f, clock.height, 0f)
    }

    @Test
    fun `a change in the middle of another starts from where the wave is`() {
        val clock = WaveClock()
        clock.advance(playing = false, animate = true, nowMs = 1_000L)
        clock.advance(playing = true, animate = true, nowMs = 2_000L)
        clock.advance(playing = true, animate = true, nowMs = 2_050L)
        val risen = clock.height
        assertTrue(risen in .01f..(.99f))
        clock.advance(playing = false, animate = true, nowMs = 2_060L)
        assertTrue(clock.height in risen..1f)
        clock.advance(playing = false, animate = true, nowMs = 2_061L)
        assertEquals(risen, clock.height, .2f)
    }

    @Test
    fun `one wave every 1800 milliseconds, and no jump after a time off the screen`() {
        val clock = WaveClock()
        clock.advance(playing = true, animate = true, nowMs = 1_000L)
        clock.advance(playing = true, animate = true, nowMs = 1_050L)
        assertEquals(50f / 1800f, clock.phase, 1e-5f)
        clock.advance(playing = true, animate = true, nowMs = 90_000L)
        assertEquals((50f + WaveClock.MAX_STEP_MS) / 1800f, clock.phase, 1e-5f)
    }

    @Test
    fun `without motion the wave stands or lies still`() {
        val clock = WaveClock()
        assertFalse(clock.advance(playing = true, animate = false, nowMs = 1_000L))
        assertEquals(1f, clock.height, 0f)
        assertFalse(clock.advance(playing = false, animate = false, nowMs = 1_010L))
        assertEquals(0f, clock.height, 0f)
        assertEquals(0f, clock.phase, 0f)
    }

    @Test
    fun `the easing is the usual cubic curve`() {
        // A straight one, and CSS's "ease" at its middle.
        assertEquals(.3f, cubicEase(.25f, .25f, .75f, .75f, .3f), 1e-3f)
        assertEquals(.8024f, cubicEase(.25f, .1f, .25f, 1f, .5f), 1e-3f)
        assertEquals(0f, cubicEase(.2f, 0f, 0f, 1f, 0f), 0f)
        assertEquals(1f, cubicEase(.2f, 0f, 0f, 1f, 1f), 0f)
    }
}
