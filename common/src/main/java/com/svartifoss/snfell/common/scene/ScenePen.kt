package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.svartifoss.snfell.common.AmbientGeometry
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import kotlin.math.ceil

/** The letters of a line: the family, the size in dp and the space added between them, in dp too. */
class Lettering(val font: SceneFont, val size: Float, val tracking: Float = 0f) {
    fun sized(size: Float) = Lettering(font, size, tracking)
}

/**
 * What a scene draws with, in dp of the approved drawings. The same code draws on the watch's
 * hardware canvas and on the bitmaps of the phone's pictures.
 *
 * Its paints are used again for every shape, so a frame makes no garbage. Take one with [fill],
 * [stroke] or [shade] right where it is used and do not keep it.
 */
class ScenePen(val fonts: SceneFonts) {
    lateinit var canvas: Canvas
        private set

    /** How many pixels one dp of the drawing is. */
    var scale = 1f
        private set

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)

    // Laid out at the size it is drawn at. Without these two flags the letters are placed on whole
    // pixels of the small size and stand apart unevenly once the canvas enlarges them.
    private val letters = Paint(
            Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG)
    private val shape = Path()
    private val box = RectF()
    private val glows = object : LinkedHashMap<Int, Shader>(8, .75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, Shader>?) = size > 8
    }

    /** Draws on [canvas], whose screen is [width] pixels wide and starts at its corner. */
    inline fun on(canvas: Canvas, width: Float, draw: () -> Unit) {
        start(canvas, width / SceneMath.SIZE)
        try {
            draw()
        } finally {
            end()
        }
    }

    @PublishedApi
    internal fun start(canvas: Canvas, scale: Float) {
        this.canvas = canvas
        this.scale = scale
        canvas.save()
        canvas.scale(scale, scale)
    }

    @PublishedApi
    internal fun end() = canvas.restore()

    fun fill(color: Int): Paint = paint.apply {
        shader = null
        style = Paint.Style.FILL
        this.color = color
    }

    fun stroke(color: Int, width: Float, round: Boolean = false): Paint = paint.apply {
        shader = null
        style = Paint.Style.STROKE
        strokeWidth = width
        strokeCap = if (round) Paint.Cap.ROUND else Paint.Cap.BUTT
        strokeJoin = if (round) Paint.Join.ROUND else Paint.Join.MITER
        this.color = color
    }

    fun shade(shader: Shader, alpha: Float = 1f): Paint = paint.apply {
        style = Paint.Style.FILL
        color = faded(BLACK, alpha)
        this.shader = shader
    }

    fun picture(bitmap: Bitmap, x: Float, y: Float, width: Float, height: Float, alpha: Float = 1f) {
        box.set(x, y, x + width, y + height)
        canvas.drawBitmap(bitmap, null, box, shadeless(alpha))
    }

    /** A picture the size of the screen. */
    fun picture(bitmap: Bitmap, alpha: Float = 1f) =
            picture(bitmap, 0f, 0f, SceneMath.SIZE, SceneMath.SIZE, alpha)

    private fun shadeless(alpha: Float): Paint = fill(faded(BLACK, alpha))

    /** Keeps what is drawn next as far from the edge as the always-on screens have to stay. */
    fun clipToGlass(margin: Float = AmbientGeometry.EDGE_MARGIN_DP) {
        shape.rewind()
        shape.addCircle(SceneMath.CENTER, SceneMath.CENTER, SceneMath.RADIUS - margin, Path.Direction.CW)
        canvas.clipPath(shape)
    }

    /** A closed shape through [points], given as x and y in turn. */
    fun polygon(vararg points: Float): Path = shape.apply {
        rewind()
        moveTo(points[0], points[1])
        for (index in 2 until points.size step 2) lineTo(points[index], points[index + 1])
        close()
    }

    /** Light around a point, which fades to nothing at [radius]. */
    fun glow(x: Float, y: Float, radius: Float, color: Int, alpha: Float) {
        val light = glows.getOrPut(color or BLACK) {
            RadialGradient(0f, 0f, 1f,
                    intArrayOf(faded(color, 1f), faded(color, .38f), faded(color, 0f)),
                    floatArrayOf(0f, .45f, 1f), Shader.TileMode.CLAMP)
        }
        canvas.save()
        canvas.translate(x, y)
        canvas.scale(radius, radius)
        canvas.drawCircle(0f, 0f, 1f, shade(light, alpha))
        canvas.restore()
    }

    /** The width of [text] in dp. */
    fun widthOf(text: String, lettering: Lettering): Float {
        prepare(text, lettering)
        return letters.measureText(text) - lettering.tracking
    }

    /** [text] with its baseline at [y], centred on [x] unless [align] says otherwise. */
    fun text(
            text: String, x: Float, y: Float, lettering: Lettering, color: Int,
            align: Paint.Align = Paint.Align.CENTER
    ) {
        prepare(text, lettering)
        letters.color = color
        letters.textAlign = align
        // The added space sits on both sides of a letter, so a line set from its edge starts late.
        val edge = lettering.tracking / 2f
        canvas.drawText(text, when (align) {
            Paint.Align.LEFT -> x - edge
            Paint.Align.RIGHT -> x + edge
            else -> x
        }, y, letters)
    }

    /**
     * One line that has to fit: smaller down to [min], then cut with an ellipsis. Returns the size
     * it was drawn at.
     */
    fun line(
            text: String, x: Float, y: Float, lettering: Lettering, color: Int, room: Float,
            min: Float = 10f
    ): Float {
        var fitting = lettering
        while (fitting.size > min && widthOf(text, fitting) > room) {
            fitting = fitting.sized(fitting.size - .5f)
        }
        text(cut(text, fitting, room), x, y, fitting, color)
        return fitting.size
    }

    /** [text], shortened until it has [room]. */
    fun cut(text: String, lettering: Lettering, room: Float): String {
        if (widthOf(text, lettering) <= room) return text
        var end = text.length
        while (end > 1) {
            end = text.offsetByCodePoints(end, -1)
            val shorter = text.substring(0, end).trimEnd() + "…"
            if (widthOf(shorter, lettering) <= room) return shorter
        }
        return "…"
    }

    private fun prepare(text: String, lettering: Lettering) {
        letters.typeface = fonts.typefaceFor(lettering.font, text)
        letters.textSize = lettering.size
        letters.letterSpacing = lettering.tracking / lettering.size
    }

    /** The triangle or the bars, [size] being half as tall as the mark is. */
    fun playMark(x: Float, y: Float, size: Float, playing: Boolean, color: Int) {
        if (!playing) {
            canvas.drawPath(polygon(x - size * .5f, y - size * .82f, x + size * .86f, y,
                    x - size * .5f, y + size * .82f), fill(color))
            return
        }
        for (left in PAUSE_BARS) {
            box.set(x + size * left, y - size * .8f, x + size * (left + .44f), y + size * .8f)
            canvas.drawRoundRect(box, size * .12f, size * .12f, fill(color))
        }
    }

    /** How a paused song shows on a cover: a dark disc with the triangle on it. */
    fun pausedMark(x: Float, y: Float, radius: Float, mark: Float = 1f) {
        canvas.drawCircle(x, y, radius, fill(faded(BLACK, .5f)))
        playMark(x + radius * .02f, y, radius * .56f * mark, playing = false, color = WHITE)
    }

    /**
     * A picture made once and kept, [width] by [height] dp, at the sharpness of a screen with
     * [scale] pixels per dp.
     */
    fun paint(
            scale: Float, width: Float = SceneMath.SIZE, height: Float = SceneMath.SIZE,
            draw: ScenePen.() -> Unit
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(ceil(width * scale).toInt().coerceAtLeast(1),
                ceil(height * scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        ScenePen(fonts).apply {
            start(Canvas(bitmap), scale)
            draw()
            end()
        }
        return bitmap
    }

    /**
     * The same, where [color] says what every point of the picture is. For small pictures: it is
     * asked once for each pixel.
     */
    inline fun dots(scale: Float, width: Float, height: Float, color: (x: Float, y: Float) -> Int): Bitmap {
        val across = ceil(width * scale).toInt().coerceAtLeast(1)
        val down = ceil(height * scale).toInt().coerceAtLeast(1)
        val pixels = IntArray(across * down)
        for (row in 0 until down) {
            for (column in 0 until across) {
                pixels[row * across + column] = color((column + .5f) / scale, (row + .5f) / scale)
            }
        }
        return Bitmap.createBitmap(pixels, across, down, Bitmap.Config.ARGB_8888)
    }

    companion object {
        const val WHITE = -1
        const val BLACK = 0xFF shl 24
        private val PAUSE_BARS = floatArrayOf(-.62f, .18f)
    }
}
