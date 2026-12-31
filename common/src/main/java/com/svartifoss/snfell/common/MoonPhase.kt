package com.svartifoss.snfell.common

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import com.svartifoss.snfell.common.scene.SceneColors
import com.svartifoss.snfell.common.scene.SceneMath
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * The Lunar layout's shadow: a disc that is dark when the song starts and fully lit when it ends.
 * The end of the shadow is half an ellipse with a soft edge.
 *
 * The layout draws its moon with it, and so does any cover cut as [CoverShape.MOON].
 */
object MoonPhase {
    /** What is left of the light on the dark side. */
    const val NIGHT = .16f

    /** The phase of a cover whose song has no position to follow: a little more than half lit. */
    const val RESTING = .66f

    /** The radius and the soft edge the shadow was drawn with. Only their ratio shows. */
    private const val RADIUS = 62f
    private const val SOFT = 4.9f

    /**
     * Where the shadow ends on the equator, in parts of the radius from the middle: at 1 all of the
     * disc is dark. It goes past the other side, so that none of its soft edge is left on a full one.
     */
    fun shadowAt(heard: Float): Float = SceneMath.lerp(1f, -1.08f, heard)

    /**
     * Writes the shadow that ends at [edge] as [across] by [across] points of black, as dark at each
     * point as [depth] says.
     */
    fun shadow(edge: Float, across: Int, depth: FloatArray, pixels: IntArray) {
        for (row in 0 until across) {
            val y = (row + .5f) / across * 2f - 1f
            val half = sqrt(1f - y * y)
            // The end of the shadow is half an ellipse. Its soft edge is as wide everywhere, so
            // the distance to it is not simply the one to the side.
            val slope = edge * y / half
            val aside = RADIUS / sqrt(1f + slope * slope)
            for (column in 0 until across) {
                val x = (column + .5f) / across * 2f - 1f
                val lit = SceneMath.smooth(-SOFT, SOFT, (-edge * half - x) * aside)
                val index = row * across + column
                pixels[index] = SceneColors.faded(BLACK, (1f - lit) * depth[index])
            }
        }
    }

    private const val BLACK = 0xFF000000.toInt()
}

/** The shadow of [MoonPhase] over a picture that is cut round. */
class MoonShadow {
    private val pixels = IntArray(ACROSS * ACROSS)
    private val depth = FloatArray(ACROSS * ACROSS) { 1f - MoonPhase.NIGHT }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val matrix = Matrix()
    // One picture, rewritten in place when the edge moves. A new bitmap and shader each time made
    // a few hundred 60 KB pictures of garbage over one song, on the thread that draws.
    // Made on the first draw, since many owners hold one for a cover shape that may never be moon.
    private val picture by lazy { Bitmap.createBitmap(ACROSS, ACROSS, Bitmap.Config.ARGB_8888) }
    private val shader by lazy { BitmapShader(picture, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) }
    private var made = false
    private var madeAt = 0f

    /** Draws it on the disc that fills [box], where [heard] is how far the song is, from 0 to 1. */
    fun draw(canvas: Canvas, box: RectF, heard: Float) {
        val edge = MoonPhase.shadowAt(heard.coerceIn(0f, 1f))
        // Made again only when it has moved by a pixel.
        if (!made || abs(edge - madeAt) * box.width() / 2f >= 1f) {
            MoonPhase.shadow(edge, ACROSS, depth, pixels)
            picture.setPixels(pixels, 0, ACROSS, 0, 0, ACROSS, ACROSS)
            made = true
            madeAt = edge
        }
        matrix.setScale(box.width() / ACROSS, box.height() / ACROSS)
        matrix.postTranslate(box.left, box.top)
        shader.setLocalMatrix(matrix)
        paint.shader = shader
        canvas.drawOval(box, paint)
    }

    private companion object {
        const val ACROSS = 124
    }
}
