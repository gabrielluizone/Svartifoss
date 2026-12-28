package com.svartifoss.snfell.common

import android.graphics.Bitmap
import android.graphics.Canvas
import com.svartifoss.snfell.common.actions.StandardActions
import kotlin.math.roundToInt

/** The watch and the Controls preview use the same notification icons, including cached PNGs. */
object PlayerIconBitmaps {
    fun decode(action: String, png: ByteArray, targetPx: Int): Bitmap? {
        val icon = SampledBitmaps.decode(png, targetPx) ?: return null
        if (action != StandardActions.ACTION_PLAY || !icon.hasAlpha()) return icon

        val pixels = IntArray(icon.width * icon.height)
        icon.getPixels(pixels, 0, icon.width, 0, 0, icon.width, icon.height)
        val shift = playShiftPx(pixels, icon.width)
        if (shift == 0) return icon

        return Bitmap.createBitmap(icon.width, icon.height, Bitmap.Config.ARGB_8888).apply {
            density = icon.density
            Canvas(this).drawBitmap(icon, shift.toFloat(), 0f, null)
        }
    }

    /**
     * The phone centres the visible bounds. A play triangle carries more ink on the left, so
     * centre its alpha-weighted area horizontally, up to the transparent space beyond the tip.
     * Moving by whole source pixels keeps the original edges sharp at every button size.
     */
    internal fun playShiftPx(pixels: IntArray, width: Int): Int {
        var weight = 0L
        var moment = 0L
        var right = 0
        for (i in pixels.indices) {
            val alpha = pixels[i] ushr 24
            if (alpha == 0) continue
            val x = i % width
            weight += alpha
            moment += x.toLong() * alpha
            right = maxOf(right, x)
        }
        if (weight == 0L) return 0
        val offset = (width - 1) / 2.0 - moment.toDouble() / weight
        return offset.roundToInt().coerceIn(0, width - 1 - right)
    }
}
