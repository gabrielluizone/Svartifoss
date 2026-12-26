package com.svartifoss.snfell.common

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The wavy progress of Material 3 Expressive, on any [MeterTrack]: the progress ring, the seek
 * panel's bar and the volume meter all draw this one, and so does the phone's miniature of them.
 *
 * The measures are those of Android's own `LinearWavyProgressIndicator`. What was played is a line
 * that swings and travels towards its start, what is left is a straight one as thick as it, some
 * room stays empty between the two, and a dot marks the end. While the music is paused the played
 * line is straight as well.
 */
object WavyProgress {

    /** How long a crest takes to reach the place of the one before it. */
    const val PERIOD_MS = 1000L

    /** How long the wave takes to rise when the music starts, and to lie flat when it pauses. */
    const val CHANGE_MS = 500L

    /** How thick the line is on a free-standing bar. */
    const val BAR_DP = 4f

    /** A ring always has this many waves, however small it is. */
    private const val LEAST_WAVES = 5

    /**
     * How thick the line is on the progress ring, as a share of the ring's own weight. The waves
     * then reach as far into the screen as the ring leaves free. At the full weight they ran into
     * the buttons at the bottom.
     */
    const val RING_SHARE = .6f

    /**
     * How far the line swings to each side. Android's is 4 dp thick and swings 3. A thinner line
     * keeps that proportion, and a thicker one keeps the 3 dp, as Android's thick version does.
     */
    fun amplitude(strokePx: Float, density: Float): Float = min(strokePx * .75f, 3f * density)

    /** The room between the two lines, and the size of the dot at the end. */
    fun gap(strokePx: Float, density: Float): Float = min(strokePx, 4f * density)

    /**
     * How many waves fit on [track], one every 40 dp for a line of 4. A ring gets a whole number of
     * them, so that the last one runs into the first.
     */
    fun waves(track: MeterTrack, strokePx: Float, density: Float): Float {
        val waves = track.length / max(1f, min(strokePx * 10f, 40f * density))
        return if (isRing(track)) max(LEAST_WAVES, waves.roundToInt()).toFloat() else waves
    }

    fun isRing(track: MeterTrack): Boolean =
            track is MeterTrack.Arc && ProgressShape.isClosed(track.sweepDeg)

    /**
     * The track of a wave on a ring whose other styles draw a line of [ringPx] around [radius]. The
     * wave's line is thinner and keeps to the outer edge of theirs, which is the edge of the screen.
     */
    fun ringTrack(
            cx: Float, cy: Float, radius: Float, ringPx: Float, startDeg: Float, sweepDeg: Float
    ): MeterTrack.Arc =
            MeterTrack.Arc(cx, cy, radius + ringPx * (1f - RING_SHARE) / 2f, startDeg, sweepDeg)

    /**
     * How far the line that is left to play stays from the end of the played one, measured between
     * the middles of their round ends. It opens as the played line grows out of the start.
     */
    fun spacing(played: Float, strokePx: Float, gapPx: Float): Float =
            2f * min(played, strokePx / 2f) + min(played, gapPx)

    /**
     * How large the dot at the end still is when the played line is [played] long. The line pushes
     * it out over the last few pixels.
     */
    fun endDot(played: Float, length: Float, strokePx: Float, dotPx: Float): Float =
            (dotPx - max(0f, played + strokePx / 2f - (length - dotPx / 2f))).coerceAtLeast(0f)

    // Reused between frames, as a moving wave is drawn on every one. All callers draw on their UI
    // thread.
    private val curve = WavyCurve()
    private val point = FloatArray(2)

    /**
     * @param level how much was played, 0 to 1
     * @param height how high the wave stands, from a straight line (0) to all of [amplitude] (1)
     * @param phase how far it has travelled, in waves - see [WaveClock]
     * @param waves how many of them the whole track has. A ring inside another one takes the number
     *   and the [amplitude] of the outer one, or the two would run into each other.
     */
    fun draw(
            canvas: Canvas,
            track: MeterTrack,
            level: Float,
            strokePx: Float,
            density: Float,
            trackColor: Int,
            fillColor: Int,
            paint: Paint,
            path: Path,
            height: Float,
            phase: Float,
            waves: Float = waves(track, strokePx, density),
            amplitude: Float = amplitude(strokePx, density)
    ) {
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
        paint.strokeWidth = strokePx
        paint.pathEffect = null
        paint.shader = null

        val length = track.length
        if (length <= 0f) return
        val ring = isRing(track)
        val played = level.coerceIn(0f, 1f) * length
        val gap = gap(strokePx, density)
        val spacing = spacing(played, strokePx, gap)

        paint.color = trackColor
        val rest = played + spacing
        val end = if (ring) length - spacing else length
        if (rest < end) drawStraight(canvas, track, rest / length, end / length, paint)

        paint.color = fillColor
        if (played > 0f) {
            val wavelength = length / waves
            // There is nothing to swing until half a wave fits.
            val swing = amplitude * height * min(1f, played / (wavelength / 2f))
            curve.build(track, played, swing, wavelength, phase)
            path.reset()
            path.moveTo(curve.points[0], curve.points[1])
            for (piece in 0 until curve.pieces) {
                val at = 2 + piece * 4
                path.quadTo(curve.points[at], curve.points[at + 1],
                        curve.points[at + 2], curve.points[at + 3])
            }
            canvas.drawPath(path, paint)
        }

        if (!ring) {
            val dot = endDot(played, length, strokePx, gap)
            if (dot > 0f) {
                // What is left of it stays against the end of the track.
                track.pointAt(1f + (gap - dot) / 2f / length, point)
                paint.style = Paint.Style.FILL
                canvas.drawCircle(point[0], point[1], dot / 2f, paint)
                paint.style = Paint.Style.STROKE
            }
        }
    }

    private fun drawStraight(canvas: Canvas, track: MeterTrack, from: Float, to: Float, paint: Paint) {
        when (track) {
            is MeterTrack.Arc -> canvas.drawArc(
                    track.cx - track.radius, track.cy - track.radius,
                    track.cx + track.radius, track.cy + track.radius,
                    track.startDeg + track.sweepDeg * from, track.sweepDeg * (to - from),
                    false, paint)
            is MeterTrack.Line -> {
                track.pointAt(from, point)
                val x = point[0]
                val y = point[1]
                track.pointAt(to, point)
                canvas.drawLine(x, y, point[0], point[1], paint)
            }
        }
    }
}

/**
 * The played part of a wave as the curves Android draws it with, one quadratic curve for each half
 * wave. On a line it swings to both sides of the track. On an arc its crests touch the track and the
 * rest is inside, because a ring on the edge of the screen has no room outside it.
 *
 * Numbers only, so the shape is tested without a canvas.
 */
class WavyCurve {

    /** Where the line starts, then a control point and an end for each of the [pieces]. */
    var points = FloatArray(0)
        private set
    var pieces = 0
        private set

    private val spot = FloatArray(2)
    private val normal = FloatArray(2)

    /**
     * @param played how much of [track] the line covers, in its own unit, as are the other lengths
     * @param phase how far the wave has travelled towards the start, in waves
     */
    fun build(track: MeterTrack, played: Float, amplitude: Float, wavelength: Float, phase: Float) {
        val half = wavelength / 2f
        val travelled = phase * wavelength
        val first = floor(travelled / half).toInt()
        val last = max(first + 1, ceil((played + travelled) / half).toInt())
        pieces = last - first
        if (points.size < 2 + pieces * 4) points = FloatArray(2 + pieces * 4)

        val middle = if (track is MeterTrack.Arc) -amplitude else 0f
        for (index in 0 until pieces) {
            val number = first + index
            val from = number * half - travelled
            place(track, from, middle)
            val ax = spot[0]
            val ay = spot[1]
            // The first half wave goes below a line and inside a ring, and then they alternate.
            place(track, from + half / 2f,
                    control(track, amplitude * if (number % 2 == 0) -1f else 1f, half))
            val bx = spot[0]
            val by = spot[1]
            place(track, from + half, middle)
            val cx = spot[0]
            val cy = spot[1]

            // The first and the last one are cut where the line starts and ends.
            val t0 = (-from / half).coerceIn(0f, 1f)
            val t1 = ((played - from) / half).coerceIn(t0, 1f)
            if (index == 0) {
                points[0] = between(ax, bx, cx, t0, t0)
                points[1] = between(ay, by, cy, t0, t0)
            }
            val at = 2 + index * 4
            points[at] = between(ax, bx, cx, t0, t1)
            points[at + 1] = between(ay, by, cy, t0, t1)
            points[at + 2] = between(ax, bx, cx, t1, t1)
            points[at + 3] = between(ay, by, cy, t1, t1)
        }
    }

    /** The point [along] the track and [offset] outside it, or above it if it is a line. */
    private fun place(track: MeterTrack, along: Float, offset: Float) {
        val fraction = along / track.length
        track.pointAt(fraction, spot)
        track.normalAt(fraction, normal)
        spot[0] += normal[0] * offset
        spot[1] += normal[1] * offset
    }

    /**
     * How far from the track the control point of a half wave is that swings by [swing]. A curve
     * comes halfway to its control point, so on a line that is twice as far. On an arc it is where
     * the lines leaving both ends meet, which keeps the wave smooth from one curve to the next.
     */
    private fun control(track: MeterTrack, swing: Float, half: Float): Float {
        if (track !is MeterTrack.Arc) return 2f * swing
        val radius = track.radius - abs(swing)
        return radius / (cos(half / 2f / track.radius) - 2f * swing / radius) - track.radius
    }

    /** One coordinate of the part of a quadratic curve between [t0] and [t1]: its two ends when they
     *  are equal, and its control point when they are not. */
    private fun between(a: Float, b: Float, c: Float, t0: Float, t1: Float): Float =
            (1f - t0) * (1f - t1) * a + ((1f - t0) * t1 + t0 * (1f - t1)) * b + t0 * t1 * c
}

/**
 * Where a wave is and how high it stands, one drawn frame at a time. It rises when the music starts,
 * travels while it plays, and lies flat when it pauses.
 *
 * The phase adds up from frame to frame instead of being read off the clock, so a wave that stopped
 * goes on from where it was, and one that was off the screen for a while does not jump. The caller
 * passes the time, which makes the rules testable.
 */
class WaveClock {

    /** How far the wave has travelled, in waves, from 0 up to 1. */
    var phase = 0f
        private set

    /** From a straight line (0) to the whole wave (1). */
    var height = 0f
        private set

    private var rising: Boolean? = null
    private var heightBefore = 0f
    private var changedAt = 0L
    private var lastFrameAt = 0L

    /**
     * Moves on to the frame drawn at [nowMs], and says whether another one has to follow it.
     *
     * @param animate false where motion is unwanted: the wave then stands still, or is flat at once
     */
    fun advance(playing: Boolean, animate: Boolean, nowMs: Long): Boolean {
        val full = if (playing) 1f else 0f
        if (rising != playing) {
            // The first frame of all has nothing to change from.
            heightBefore = if (rising == null) full else height
            changedAt = nowMs
            rising = playing
        }
        val elapsed = if (animate) (nowMs - changedAt) / WavyProgress.CHANGE_MS.toFloat() else 1f
        height = heightBefore + (full - heightBefore) * if (playing) rise(elapsed) else fall(elapsed)

        val moves = animate && (playing || height > 0f)
        if (moves && lastFrameAt != 0L) {
            val step = (nowMs - lastFrameAt).coerceIn(0L, MAX_STEP_MS)
            phase = (phase + step / WavyProgress.PERIOD_MS.toFloat()) % 1f
        }
        lastFrameAt = if (moves) nowMs else 0L
        return moves
    }

    companion object {
        /** The most that one frame may move the wave on. */
        const val MAX_STEP_MS = 100L

        // Material's curves for something that arrives and for something that leaves.
        private fun rise(t: Float) = cubicEase(.2f, 0f, 0f, 1f, t)
        private fun fall(t: Float) = cubicEase(.3f, 0f, .8f, .15f, t)
    }
}

/** The easing curve through these two control points at [x], as CSS and Android define it. */
internal fun cubicEase(x1: Float, y1: Float, x2: Float, y2: Float, x: Float): Float {
    if (x <= 0f) return 0f
    if (x >= 1f) return 1f
    fun bezier(first: Float, second: Float, t: Float): Float {
        val u = 1f - t
        return 3f * u * u * t * first + 3f * u * t * t * second + t * t * t
    }
    var low = 0f
    var high = 1f
    repeat(16) {
        val middle = (low + high) / 2f
        if (bezier(x1, x2, middle) < x) low = middle else high = middle
    }
    return bezier(y1, y2, (low + high) / 2f)
}
