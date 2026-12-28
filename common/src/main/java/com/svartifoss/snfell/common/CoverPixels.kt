package com.svartifoss.snfell.common

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import kotlin.math.roundToInt

/**
 * A cover as an old console would show it: few points, few shades, dithered. The 8-bit layout draws
 * its level with these points, and the "8-bit" artwork filter gives them to every other layout.
 */
object CoverPixels {
    /** How many points wide and high the picture is. */
    const val DOTS = 54

    /** How far apart the shades of a colour are. */
    private const val SHADE = 51

    /** The order in which the points of a small square take the next shade. */
    private val PATTERN = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)

    /** The largest side of the picture [compose] gives back: no watch screen is wider. */
    private const val LARGEST = 540

    fun dithered(color: Int, x: Int, y: Int): Int {
        val lift = (PATTERN[(y and 3) * 4 + (x and 3)] / 16f - .47f) * 46f
        fun shade(shift: Int): Int =
                (((color shr shift and 0xFF) + lift) / SHADE).roundToInt().coerceIn(0, 255 / SHADE) * SHADE shl shift
        return 0xFF shl 24 or shade(16) or shade(8) or shade(0)
    }

    /** The middle square of [source] in points, at the size of the source. */
    fun compose(source: Bitmap): Bitmap {
        val side = minOf(source.width, source.height)
        var picture = if (source.width == side && source.height == side) source
                else Bitmap.createBitmap(source, (source.width - side) / 2, (source.height - side) / 2, side, side)
        // Halved until it is nearly small enough, or most of its points would be left out.
        while (picture.width >= DOTS * 2) {
            picture = Bitmap.createScaledBitmap(picture, picture.width / 2, picture.width / 2, true)
        }
        val small = Bitmap.createScaledBitmap(picture, DOTS, DOTS, true)
        val points = IntArray(DOTS * DOTS)
        small.getPixels(points, 0, DOTS, 0, 0, DOTS, DOTS)
        for (index in points.indices) points[index] = dithered(points[index], index % DOTS, index / DOTS)
        val out = minOf(side, LARGEST).coerceAtLeast(DOTS)
        val result = Bitmap.createBitmap(out, out, Bitmap.Config.ARGB_8888)
        // Without a filter, so that every point stays a square.
        Canvas(result).drawBitmap(Bitmap.createBitmap(points, DOTS, DOTS, Bitmap.Config.ARGB_8888),
                null, Rect(0, 0, out, out), Paint())
        return result
    }
}
