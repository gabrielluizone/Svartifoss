package com.svartifoss.snfell.common.panel

import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import com.svartifoss.snfell.common.WavyProgress
import com.svartifoss.snfell.common.MeterTrack
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin

/**
 * The paint, path and scratch space a panel skin draws with. One belongs to each surface, and it
 * only draws on the UI thread.
 */
class SkinPen(val density: Float) {
    lateinit var canvas: Canvas
        private set

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val path = Path()
    private val trackPath = Path()
    private val box = RectF()
    private val point = FloatArray(2)
    private val normal = FloatArray(2)
    private val matrix = Matrix()
    private val insetPath = Path()
    private var dimmedBy = 0f
    private var dimFilter: PorterDuffColorFilter? = null

    fun on(target: Canvas) = apply { canvas = target }

    fun dp(value: Float) = value * density

    /** Darkens everything drawn from here on by [amount], 0 to 1, until it is called with 0. */
    fun dim(amount: Float) {
        if (amount > 0f && amount != dimmedBy) {
            dimmedBy = amount
            dimFilter = PorterDuffColorFilter(black(amount), PorterDuff.Mode.SRC_ATOP)
        }
        paint.colorFilter = if (amount > 0f) dimFilter else null
    }

    /** [outline] of a cover filling [box], moved [by] pixels towards its middle. */
    fun inset(outline: Path, box: RectF, by: Float): Path {
        matrix.reset()
        matrix.setScale((box.width() - by * 2f) / box.width(), (box.height() - by * 2f) / box.height(),
                box.centerX(), box.centerY())
        outline.transform(matrix, insetPath)
        return insetPath
    }

    private val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val dashEffects = HashMap<Long, DashPathEffect>()

    /**
     * A dashed stroke along [shape], for outlines that are sewn, drafted or traced. Takes the
     * pen's dimming like everything else it draws: the skins used to build their own paint for
     * this, so a dimmed queue row kept its seam at full brightness, and each call allocated.
     */
    fun dashed(color: Int, width: Float, on: Float, off: Float, shape: Path) {
        val key = (on.toRawBits().toLong() shl 32) or (off.toRawBits().toLong() and 0xFFFFFFFFL)
        dashPaint.color = color
        dashPaint.strokeWidth = width
        dashPaint.pathEffect = dashEffects.getOrPut(key) { DashPathEffect(floatArrayOf(on, off), 0f) }
        dashPaint.colorFilter = paint.colorFilter
        canvas.drawPath(shape, dashPaint)
    }

    private fun filled(color: Int): Paint = paint.apply {
        style = Paint.Style.FILL
        shader = null
        this.color = color
    }

    private fun stroked(color: Int, width: Float, cap: Paint.Cap = Paint.Cap.ROUND): Paint =
            paint.apply {
                style = Paint.Style.STROKE
                shader = null
                this.color = color
                strokeWidth = width
                strokeCap = cap
                strokeJoin = Paint.Join.ROUND
            }

    fun rect(l: Float, t: Float, r: Float, b: Float, color: Int, radius: Float = 0f) {
        box.set(l, t, r, b)
        canvas.drawRoundRect(box, radius, radius, filled(color))
    }

    fun rect(r: RectF, color: Int, radius: Float = 0f) = canvas.drawRoundRect(r, radius, radius, filled(color))

    /** An outline drawn wholly inside [r]. */
    fun frame(r: RectF, color: Int, width: Float, radius: Float) {
        box.set(r)
        box.inset(width / 2f, width / 2f)
        val corner = (radius - width / 2f).coerceAtLeast(0f)
        canvas.drawRoundRect(box, corner, corner, stroked(color, width))
    }

    fun disc(cx: Float, cy: Float, radius: Float, color: Int) =
            canvas.drawCircle(cx, cy, radius, filled(color))

    fun ring(cx: Float, cy: Float, radius: Float, color: Int, width: Float) =
            canvas.drawCircle(cx, cy, radius, stroked(color, width))

    fun line(x0: Float, y0: Float, x1: Float, y1: Float, color: Int, width: Float,
             cap: Paint.Cap = Paint.Cap.ROUND) =
            canvas.drawLine(x0, y0, x1, y1, stroked(color, width, cap))

    fun arc(cx: Float, cy: Float, rx: Float, ry: Float, start: Float, sweep: Float,
            color: Int, width: Float) {
        box.set(cx - rx, cy - ry, cx + rx, cy + ry)
        canvas.drawArc(box, start, sweep, false, stroked(color, width))
    }

    fun oval(cx: Float, cy: Float, rx: Float, ry: Float, color: Int, width: Float) =
            arc(cx, cy, rx, ry, 0f, 360f, color, width)

    fun fillPath(color: Int, shape: Path = path) = canvas.drawPath(shape, filled(color))

    fun strokePath(color: Int, width: Float, shape: Path = path) =
            canvas.drawPath(shape, stroked(color, width))

    fun strokePathButt(color: Int, width: Float, shape: Path = path) =
            canvas.drawPath(shape, stroked(color, width, Paint.Cap.BUTT))

    /** Runs [draw] clipped to [shape], for textures that stay inside their surface. */
    inline fun clipped(shape: Path, draw: () -> Unit) {
        canvas.save()
        canvas.clipPath(shape)
        draw()
        canvas.restore()
    }

    fun roundPath(r: RectF, radius: Float, out: Path = path): Path = out.apply {
        reset()
        addRoundRect(r, radius, radius, Path.Direction.CW)
    }

    fun circlePath(cx: Float, cy: Float, radius: Float): Path = path.apply {
        reset()
        addCircle(cx, cy, radius, Path.Direction.CW)
    }

    /** A regular polygon; [turn] in degrees, 0 putting a corner to the right. */
    fun polygon(cx: Float, cy: Float, radius: Float, sides: Int, turn: Float): Path = path.apply {
        reset()
        for (i in 0 until sides) {
            val a = Math.toRadians((turn + 360f * i / sides).toDouble())
            val x = cx + radius * cos(a).toFloat()
            val y = cy + radius * sin(a).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    /** A circle whose edge waves in and out [waves] times, by [depth] of the radius. */
    fun scallop(cx: Float, cy: Float, radius: Float, waves: Int, depth: Float): Path = path.apply {
        reset()
        val steps = waves * 10
        for (i in 0 until steps) {
            val a = 2.0 * PI * i / steps
            val r = radius * (1f - depth * (1f - cos(a * waves).toFloat()) / 2f)
            val x = cx + r * cos(a).toFloat()
            val y = cy + r * sin(a).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    fun linear(x0: Float, y0: Float, x1: Float, y1: Float, colors: IntArray): Shader =
            LinearGradient(x0, y0, x1, y1, colors, null, Shader.TileMode.CLAMP)

    fun radial(cx: Float, cy: Float, radius: Float, inner: Int, outer: Int): Shader =
            RadialGradient(cx, cy, radius.coerceAtLeast(1f), inner, outer, Shader.TileMode.CLAMP)

    fun sweep(cx: Float, cy: Float, colors: IntArray): Shader = SweepGradient(cx, cy, colors, null)

    fun fillShader(shader: Shader, shape: Path = path) {
        val p = filled(-1)
        p.shader = shader
        canvas.drawPath(shape, p)
        p.shader = null
    }

    fun strokeShader(shader: Shader, width: Float, shape: Path = path) {
        val p = stroked(-1, width)
        p.shader = shader
        canvas.drawPath(shape, p)
        p.shader = null
    }

    /**
     * Draws in the frame of the point [t] of the way along [track]: x runs along the track and
     * y points into the screen. Local (0, 0) is the point itself.
     */
    inline fun at(track: MeterTrack, t: Float, towardX: Float, towardY: Float, draw: () -> Unit) {
        canvas.save()
        place(track, t, towardX, towardY)
        draw()
        canvas.restore()
    }

    fun place(track: MeterTrack, t: Float, towardX: Float, towardY: Float) {
        val side = side(track, towardX, towardY)
        track.pointAt(t, point)
        track.normalAt(t, normal)
        canvas.translate(point[0], point[1])
        canvas.rotate(Math.toDegrees(
                atan2((normal[1] * side).toDouble(), (normal[0] * side).toDouble())).toFloat() - 90f)
    }

    private fun side(track: MeterTrack, towardX: Float, towardY: Float): Float {
        track.pointAt(0.5f, point)
        track.normalAt(0.5f, normal)
        return if ((towardX - point[0]) * normal[0] + (towardY - point[1]) * normal[1] >= 0f) 1f else -1f
    }

    /**
     * The track from [from] to [to], moved [inward] pixels into the screen, with an optional wave
     * of [amplitude] every [wavelength] pixels.
     */
    fun trackLine(track: MeterTrack, from: Float, to: Float, towardX: Float, towardY: Float,
                  inward: Float = 0f, amplitude: Float = 0f, wavelength: Float = 1f): Path {
        val side = side(track, towardX, towardY)
        val span = (to - from).coerceAtLeast(0f)
        val steps = ceil(track.length * span / (2f * density)).toInt().coerceIn(2, 360)
        trackPath.reset()
        for (step in 0..steps) {
            val t = from + span * step / steps
            track.pointAt(t, point)
            track.normalAt(t, normal)
            var shift = inward
            if (amplitude != 0f) {
                val length = span * track.length
                val taper = WavyProgress.envelope(length * step / steps, length, wavelength / 2f)
                shift = (inward + amplitude * sin(2.0 * PI * t * track.length / wavelength).toFloat()) * taper
            }
            val x = point[0] + normal[0] * side * shift
            val y = point[1] + normal[1] * side * shift
            if (step == 0) trackPath.moveTo(x, y) else trackPath.lineTo(x, y)
        }
        return trackPath
    }

    /** How long a piece of the track is when it is cut into [pieces]. */
    fun piece(track: MeterTrack, pieces: Int) = track.length / pieces

    /** The same scatter for the same [seed] on every device, from 0 to 1. */
    fun noise(seed: Int): Float {
        val v = sin(seed * 12.9898 + 4.1414) * 43758.5453
        return (v - floor(v)).toFloat()
    }

    fun radius(r: RectF) = min(r.width(), r.height()) / 2f
}
