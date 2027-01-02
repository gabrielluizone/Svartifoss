package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Shader
import com.svartifoss.snfell.common.CoverShape
import com.svartifoss.snfell.common.MoonPhase
import com.svartifoss.snfell.common.color.Legibility
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Where a stretch of [shown] pixels starts on a cover of [side] so that [middle] is in its middle
 * and no part of it is past the edge.
 *
 * A cover shown whole comes out of the division a hair wider than itself at some sizes (72
 * dp on a 384 or 432 pixel watch), and a range that ends before zero throws. On the thread that draws, that
 * closed the app; on the one that makes the pictures, the layout stayed empty.
 */
internal fun startOnCover(middle: Float, shown: Float, side: Int): Float =
        (middle - shown / 2f).coerceIn(0f, max(0f, side - shown))

/** A cover as the scenes cut it: always from the square in its middle. */
class SceneCover(val bitmap: Bitmap) {
    private val side = min(bitmap.width, bitmap.height)
    private val left = (bitmap.width - side) / 2f
    private val top = (bitmap.height - side) / 2f

    /**
     * Fills whatever is drawn with the cover, as if it lay on the rectangle at [x], [y] and covered
     * all of it. [zoom] enlarges it further. [focusX] and [focusY] say which part of the cover is
     * in the middle.
     */
    fun shader(
            x: Float, y: Float, width: Float, height: Float,
            zoom: Float = 1f, focusX: Float = .5f, focusY: Float = .5f
    ): Shader = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
        val scale = max(width, height) / side * zoom
        val shownWidth = width / scale
        val shownHeight = height / scale
        val fromLeft = startOnCover(side * focusX, shownWidth, side)
        val fromTop = startOnCover(side * focusY, shownHeight, side)
        setLocalMatrix(Matrix().apply {
            setTranslate(-left - fromLeft, -top - fromTop)
            postScale(scale, scale)
            postTranslate(x, y)
        })
    }

    /**
     * The same cover [width] pixels wide. A picture drawn at a fraction of its size leaves most of
     * its points out, so it is halved until it is nearly small enough.
     */
    fun small(width: Int): SceneCover {
        var picture = if (bitmap.width == side && bitmap.height == side) bitmap
                else Bitmap.createBitmap(bitmap, left.toInt(), top.toInt(), side, side)
        while (picture.width >= width * 2) {
            picture = Bitmap.createScaledBitmap(picture, picture.width / 2, picture.width / 2, true)
        }
        return SceneCover(if (picture.width <= width) picture
                else Bitmap.createScaledBitmap(picture, width, width, true))
    }

    /**
     * The cover out of focus, for what is only lit by it. [spread] is how far its colours run into
     * each other, as a part of its width.
     */
    fun soft(spread: Float): SceneCover {
        val pixels = colors(SOFT)
        // Three plain averages after one another are as smooth as a real blur.
        val reach = ((sqrt(4f * spread * SOFT * spread * SOFT + 1f) - 1f) / 2f).roundToInt().coerceAtLeast(1)
        repeat(3) {
            average(pixels, reach, step = 1, nextLine = SOFT)
            average(pixels, reach, step = SOFT, nextLine = 1)
        }
        return SceneCover(Bitmap.createBitmap(pixels, SOFT, SOFT, Bitmap.Config.ARGB_8888))
    }

    private fun average(pixels: IntArray, reach: Int, step: Int, nextLine: Int) {
        val line = IntArray(SOFT)
        for (start in 0 until SOFT) {
            for (index in 0 until SOFT) line[index] = pixels[start * nextLine + index * step]
            for (index in 0 until SOFT) {
                var red = 0
                var green = 0
                var blue = 0
                for (near in index - reach..index + reach) {
                    val color = line[near.coerceIn(0, SOFT - 1)]
                    red += color shr 16 and 0xFF
                    green += color shr 8 and 0xFF
                    blue += color and 0xFF
                }
                val count = reach * 2 + 1
                pixels[start * nextLine + index * step] =
                        0xFF shl 24 or (red / count shl 16) or (green / count shl 8) or blue / count
            }
        }
    }

    private companion object {
        /** How many points wide a cover out of focus is. */
        const val SOFT = 64

        /** How many points wide it is where only its lightness counts. */
        const val COARSE = 16
    }

    /** The cover as [across] by [across] colours, row by row. */
    fun colors(across: Int): IntArray {
        val picture = small(across).bitmap
        val exact = if (picture.width == across) picture
                else Bitmap.createScaledBitmap(picture, across, across, true)
        return IntArray(across * across).also { exact.getPixels(it, 0, across, 0, 0, across, across) }
    }

    /** The lightest colour in a piece of the cover, whose sides are given from 0 to 1. */
    fun lightest(left: Float, top: Float, right: Float, bottom: Float): Int {
        val points = colors(COARSE)
        fun at(part: Float) = (part * COARSE).toInt().coerceIn(0, COARSE - 1)
        return (at(top)..at(bottom)).flatMap { row -> (at(left)..at(right)).map { points[row * COARSE + it] } }
                .maxBy(Legibility::luminance)
    }

    override fun equals(other: Any?): Boolean = other is SceneCover && other.bitmap === bitmap
    override fun hashCode(): Int = System.identityHashCode(bitmap)
}

/**
 * A cover cut to a disc with this [radius], or to another [shape] inside it, which another cover
 * may take the place of at any time. Only then is it made small again.
 */
class CoverDisc(private val radius: Float, shape: CoverShape? = null) {
    private val window = shape?.let { CoverWindow(it, 0f, 0f, radius) }
    private val outline = window?.path()
    private var cover: SceneCover? = null
    private var shader: Shader? = null

    /** [heard] is for a cover cut as a moon. */
    fun draw(
            pen: ScenePen, cover: SceneCover, x: Float, y: Float, alpha: Float = 1f,
            heard: Float = MoonPhase.RESTING
    ) {
        val drawn = shader?.takeIf { cover == this.cover }
                ?: cover.small(ceil(2f * radius * pen.scale).toInt())
                        .let {
                            val box = window?.box
                            if (box == null) it.shader(-radius, -radius, 2f * radius, 2f * radius)
                            else it.shader(box.left, box.top, box.width(), box.height())
                        }
                        .also { shader = it; this.cover = cover }
        val canvas = pen.canvas
        canvas.save()
        canvas.translate(x, y)
        if (outline == null) {
            canvas.drawCircle(0f, 0f, radius, pen.shade(drawn, alpha))
        } else {
            canvas.drawPath(outline, pen.shade(drawn, alpha))
            window?.night(canvas, heard)
        }
        canvas.restore()
    }
}
