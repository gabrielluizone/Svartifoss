package com.svartifoss.snfell.common.glass

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * What lies behind the glass: the player's background as the screen shows it, with about one pixel
 * for each dp, which is all a softened and tinted picture can show.
 */
class GlassBehind(val pixels: IntArray, val width: Int, val height: Int, val pixelsPerDp: Float) {

    init {
        require(width > 1 && height > 1 && pixels.size >= width * height)
    }

    /** This picture as [style] shows it. Made once for a cover, away from the main thread. */
    fun softenedFor(style: GlassStyle): GlassBehind = softened(style.recipe.soften)

    /** This picture blurred by [reach] dp, which is what a blur calls its sigma. */
    fun softened(reach: Float): GlassBehind {
        val spread = reach * pixelsPerDp
        val soft = pixels.copyOf(width * height)
        val line = IntArray(max(width, height))
        if (spread < 1.4f) {
            // Twice a quarter, a half and a quarter, which spreads a point by one pixel.
            repeat(2) {
                for (y in 0 until height) near(soft, line, y * width, 1, width)
                for (x in 0 until width) near(soft, line, x, width, height)
            }
        } else {
            // Three plain means after one another are as smooth as a real blur.
            val each = ((sqrt(4f * spread * spread + 1f) - 1f) / 2f).roundToInt()
            repeat(3) {
                for (y in 0 until height) mean(soft, line, y * width, 1, width, each)
                for (x in 0 until width) mean(soft, line, x, width, height, each)
            }
        }
        return GlassBehind(soft, width, height, pixelsPerDp)
    }

    private fun near(into: IntArray, line: IntArray, start: Int, step: Int, count: Int) {
        for (i in 0 until count) line[i] = into[start + i * step]
        for (i in 0 until count) {
            val a = line[max(0, i - 1)]
            val b = line[i]
            val c = line[if (i + 1 < count) i + 1 else i]
            // Red and blue together, with room between them for what the sum carries over.
            val redBlue = (a and RED_BLUE) + 2 * (b and RED_BLUE) + (c and RED_BLUE) + 0x20002
            val green = (a and GREEN) + 2 * (b and GREEN) + (c and GREEN) + 0x200
            into[start + i * step] = OPAQUE or (redBlue ushr 2 and RED_BLUE) or (green ushr 2 and GREEN)
        }
    }

    private fun mean(into: IntArray, line: IntArray, start: Int, step: Int, count: Int, reach: Int) {
        for (i in 0 until count) line[i] = into[start + i * step]
        val last = count - 1
        var red = 0
        var green = 0
        var blue = 0
        for (i in -reach..reach) {
            val color = line[i.coerceIn(0, last)]
            red += color shr 16 and 0xFF
            green += color shr 8 and 0xFF
            blue += color and 0xFF
        }
        val size = 2 * reach + 1
        val round = size / 2
        for (i in 0 until count) {
            into[start + i * step] = OPAQUE or ((red + round) / size shl 16) or
                    ((green + round) / size shl 8) or (blue + round) / size
            val gone = line[max(0, i - reach)]
            val come = line[if (i + reach + 1 > last) last else i + reach + 1]
            red += (come shr 16 and 0xFF) - (gone shr 16 and 0xFF)
            green += (come shr 8 and 0xFF) - (gone shr 8 and 0xFF)
            blue += (come and 0xFF) - (gone and 0xFF)
        }
    }

    companion object {
        private const val OPAQUE = 0xFF shl 24
        private const val RED_BLUE = 0xFF00FF
        private const val GREEN = 0x00FF00

        /** One colour everywhere, for a screen whose picture is not there yet. */
        fun plain(color: Int) = GlassBehind(IntArray(4) { color or OPAQUE }, 2, 2, 1f)

        /** How wide a picture of a screen [screenDp] wide has to be. */
        fun widthFor(screenDp: Float): Int = ceil(screenDp).toInt().coerceIn(120, 300)
    }
}
