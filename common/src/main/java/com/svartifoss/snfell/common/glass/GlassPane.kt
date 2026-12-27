package com.svartifoss.snfell.common.glass

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.roundToInt

/**
 * A sheet of glass on a canvas, for the watch and for the phone's picture of it alike. It works its
 * pictures out again only when the order or the picture behind it is another one, so drawing it a
 * second time costs a few small shapes.
 *
 * As long as nobody knows what lies behind it, the glass is one plain colour.
 *
 * The canvas is given in dp of the watch: scale it before calling [draw].
 */
class GlassPane {
    private val baker = GlassBaker()
    private val cutter = GlassCutter()
    private var order: GlassOrder? = null
    private var behind: GlassBehind? = null

    private val edges = Paths()
    private val lines = Paths()
    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = GlassRecipe.RIM_WIDTH
    }
    private val picturePaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val plainPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val piecePath = Path()
    private val matrix = Matrix()
    private val from = Rect()
    private val to = RectF()

    // The chip may still be reading the pictures of the last frame while the next one is made.
    private val sheets = Array(3) { Sheet() }
    private var current = 0

    private class Sheet {
        val body = Picture()

        /** The light along the edge or, while the glass parts, all of its edge. */
        val rim = Picture()
        val shadow = Picture()
    }

    private class Picture {
        var bitmap: Bitmap? = null

        fun fill(pixels: IntArray, width: Int, height: Int): Bitmap {
            // A little larger than it has to be, since a press changes its size at every frame.
            val fits = bitmap?.takeIf { it.width >= width && it.height >= height }
                    ?: Bitmap.createBitmap(width + ROOM, height + ROOM, Bitmap.Config.ARGB_8888)
                            .also { bitmap = it }
            fits.setPixels(pixels, 0, width, 0, 0, width, height)
            return fits
        }
    }

    /** A path for each piece. A graphics chip draws a rounded rectangle fast and with a smooth edge,
     *  and some of them draw several in one path with a rough one. */
    private class Paths {
        private val all = ArrayList<Path>()
        private var used = 0

        fun clear() {
            used = 0
        }

        fun next(): Path {
            if (used == all.size) all += Path()
            return all[used++].apply { rewind() }
        }

        fun draw(canvas: Canvas, paint: Paint) {
            for (i in 0 until used) canvas.drawPath(all[i], paint)
        }
    }

    fun prepare(order: GlassOrder, behind: GlassBehind?) {
        if (order == this.order && behind === this.behind) return
        this.order = order
        this.behind = behind
        if (behind == null) return
        baker.bake(order, behind)
        current = (current + 1) % sheets.size
        val sheet = sheets[current]
        sheet.shadow.fill(baker.shadow, baker.shadowWidth, baker.shadowHeight)
        val shapes = order.cut.shapes
        if (shapes == null) {
            cutter.cut(baker)
            sheet.body.fill(cutter.inner, baker.width, baker.height)
            sheet.rim.fill(cutter.edge, 2 * baker.width, 2 * baker.height)
            return
        }
        matrix.setTranslate(baker.left.toFloat(), baker.top.toFloat())
        bodyPaint.shader = shaderOf(sheet.body.fill(baker.body, baker.width, baker.height))
        rimPaint.shader = shaderOf(sheet.rim.fill(baker.light, baker.width, baker.height))
        edges.clear()
        lines.clear()
        shapes.forEach {
            add(edges.next(), it, 0f)
            add(lines.next(), it, GlassRecipe.RIM_WIDTH / 2f)
        }
    }

    /**
     * Draws what [prepare] made. A caller whose glass has another outline than its cut, as a cookie
     * that turns has, gives both paths itself: the edge, and the line of light just inside it.
     */
    fun draw(canvas: Canvas, alpha: Float = 1f, edge: Path? = null, line: Path? = null) {
        val order = order ?: return
        val strength = (alpha * 255f).roundToInt().coerceIn(0, 255)
        if (strength == 0) return
        if (behind == null) {
            drawPlain(canvas, order, strength, edge)
            return
        }
        val sheet = sheets[current]
        picturePaint.alpha = strength
        lay(canvas, sheet.shadow, baker.shadowLeft, baker.shadowTop, baker.shadowWidth, baker.shadowHeight, 2f)
        if (order.cut.shapes == null && edge == null) {
            lay(canvas, sheet.body, baker.left, baker.top, baker.width, baker.height, 1f)
            lay(canvas, sheet.rim, baker.left, baker.top, 2 * baker.width, 2 * baker.height, .5f)
            return
        }
        bodyPaint.alpha = strength
        rimPaint.alpha = strength
        if (edge == null) edges.draw(canvas, bodyPaint) else canvas.drawPath(edge, bodyPaint)
        if (line == null) lines.draw(canvas, rimPaint) else canvas.drawPath(line, rimPaint)
    }

    /** Draws a picture with [dp] for each of its pixels. Its outermost ones have nothing to show, and
     *  are left out because the bitmap may still hold something older just past them. */
    private fun lay(canvas: Canvas, picture: Picture, left: Int, top: Int, width: Int, height: Int, dp: Float) {
        from.set(1, 1, width - 1, height - 1)
        to.set(left + dp, top + dp, left + (width - 1) * dp, top + (height - 1) * dp)
        canvas.drawBitmap(picture.bitmap ?: return, from, to, picturePaint)
    }

    private fun drawPlain(canvas: Canvas, order: GlassOrder, strength: Int, edge: Path?) {
        order.cut.pieces.forEachIndexed { i, piece ->
            plainPaint.color = order.tints[i].shownColor
            plainPaint.alpha = (strength * PLAIN).roundToInt()
            if (edge == null) {
                piecePath.rewind()
                add(piecePath, piece, 0f)
            }
            canvas.drawPath(edge ?: piecePath, plainPaint)
        }
    }

    private fun shaderOf(bitmap: Bitmap): Shader =
            BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                setLocalMatrix(matrix)
            }

    private fun add(path: Path, shape: GlassShape, inset: Float) {
        to.set(shape.left + inset, shape.top + inset, shape.right - inset, shape.bottom - inset)
        val most = shape.half
        fun corner(radius: Float) = (minOf(radius, most) - inset).coerceAtLeast(0f)
        val corners = floatArrayOf(shape.topLeft, shape.topRight, shape.bottomRight, shape.bottomLeft)
        path.addRoundRect(to, FloatArray(8) { corner(corners[it / 2]) }, Path.Direction.CW)
    }

    companion object {
        /** How wide the line of light is, for a caller that gives [draw] a path of its own. */
        const val LINE_WIDTH = GlassRecipe.RIM_WIDTH

        private const val ROOM = 8
        private const val PLAIN = .86f
    }
}
