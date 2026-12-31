package com.svartifoss.snfell.quickstart

/**
 * The frosted glass of the welcome screen's buttons, as a blur done by hand, because the platform's
 * blur (RenderEffect) only exists from Android 12 and the screen has to look the same on Android 10.
 *
 * The photo is first reduced to [WIDTH] pixels across, which does most of the softening for free,
 * and then blurred here with a few box passes, which together come close to a Gaussian. Pure, so a
 * JVM test pins it.
 */
internal object GlassBlur {

    /** How wide the reduced photo is. Drawn back over a phone-wide screen, one of its pixels
     *  covers about seven of the screen's, so the blur is wide without a large radius. */
    const val WIDTH = 160

    /** Box radius, in pixels of the reduced photo. */
    const val RADIUS = 4

    /** Three box passes make a curve close to a Gaussian, without a box's hard edges. */
    const val PASSES = 3

    /**
     * Blurs [pixels], an ARGB image [width] pixels wide and [height] high, in place. Each pass runs
     * along the rows and then down the columns; past an edge the edge pixel is repeated, so the
     * borders keep their colour instead of fading to black.
     */
    fun blur(pixels: IntArray, width: Int, height: Int, radius: Int = RADIUS, passes: Int = PASSES) {
        if (width <= 0 || height <= 0 || radius <= 0 || passes <= 0) return
        require(pixels.size >= width * height) { "pixels holds fewer than width × height" }
        val temp = IntArray(width * height)
        repeat(passes) {
            boxPass(pixels, temp, width, height, radius, horizontal = true)
            boxPass(temp, pixels, width, height, radius, horizontal = false)
        }
    }

    private fun boxPass(src: IntArray, dst: IntArray, width: Int, height: Int, radius: Int, horizontal: Boolean) {
        val lines = if (horizontal) height else width
        val length = if (horizontal) width else height
        val window = 2 * radius + 1
        val half = window / 2
        for (line in 0 until lines) {
            fun at(i: Int): Int {
                val c = i.coerceIn(0, length - 1)
                return if (horizontal) src[line * width + c] else src[c * width + line]
            }
            var a = 0
            var r = 0
            var g = 0
            var b = 0
            for (i in -radius..radius) {
                val p = at(i)
                a += p ushr 24
                r += (p shr 16) and 0xFF
                g += (p shr 8) and 0xFF
                b += p and 0xFF
            }
            for (i in 0 until length) {
                val index = if (horizontal) line * width + i else i * width + line
                dst[index] = (((a + half) / window) shl 24) or (((r + half) / window) shl 16) or
                        (((g + half) / window) shl 8) or ((b + half) / window)
                val leaving = at(i - radius)
                val entering = at(i + radius + 1)
                a += (entering ushr 24) - (leaving ushr 24)
                r += ((entering shr 16) and 0xFF) - ((leaving shr 16) and 0xFF)
                g += ((entering shr 8) and 0xFF) - ((leaving shr 8) and 0xFF)
                b += (entering and 0xFF) - (leaving and 0xFF)
            }
        }
    }
}
