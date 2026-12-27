package com.svartifoss.snfell.common.glass

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Cuts the glass out while it parts, when no rectangle describes its edge. The baker's pictures are
 * too coarse for that, so what lies near the edge is worked out again with two pixels for each dp,
 * from the distances the baker has left behind. Further in the baker's own picture will do.
 *
 * A path that follows the edge looked the same but cost a watch more than the glass itself: first
 * to find the line, and then on the graphics chip, which is slow with a path of many points.
 */
internal class GlassCutter {
    /** The glass without its edge, as large as the baker's picture and clear where the edge belongs. */
    var inner = IntArray(0)
        private set

    /** The edge and the line of light on it, twice as wide and as high, and clear everywhere else. */
    var edge = IntArray(0)
        private set

    /** Takes what [baker] has made of a cut that is parting. */
    fun cut(baker: GlassBaker) {
        val width = baker.width
        val height = baker.height
        val size = width * height
        if (inner.size < size) {
            inner = IntArray(size)
            edge = IntArray(4 * size)
        }
        val field = baker.field
        val body = baker.body
        val inner = inner
        for (at in 0 until size) inner[at] = if (field[at] <= -CLEAR) body[at] else 0
        edge.fill(0, 0, 4 * size)
        for (row in 0 until height - 1) {
            // Every pixel of the edge lies between the middles of four pixels of the baker.
            val above = (2 * row + 1) * 2 * width + 1
            for (column in 0 until width - 1) {
                val at = row * width + column
                val distance = field[at]
                if (distance > OUTSIDE + APART || distance < -BAND - APART) continue
                val below = at + width
                val to = above + 2 * column
                point(baker, at, at + 1, below, below + 1, to)
                point(baker, at + 1, at, below + 1, below, to + 1)
                point(baker, below, below + 1, at, at + 1, to + 2 * width)
                point(baker, below + 1, below, at + 1, at, to + 2 * width + 1)
            }
        }
    }

    /** One pixel of the edge, from the pixel of the baker it lies nearest to, two beside it and the last. */
    private fun point(baker: GlassBaker, one: Int, two: Int, three: Int, four: Int, to: Int) {
        val field = baker.field
        val distance = (9f * field[one] + 3f * (field[two] + field[three]) + field[four]) / 16f
        if (distance >= OUTSIDE || distance <= -BAND) return
        val body = baker.body
        val a = body[one]
        val b = body[two]
        val c = body[three]
        val d = body[four]
        val redBlue = 9 * (a and RED_BLUE) + 3 * ((b and RED_BLUE) + (c and RED_BLUE)) +
                (d and RED_BLUE) + 0x80008 ushr 4 and RED_BLUE
        val green = 9 * (a and GREEN) + 3 * ((b and GREEN) + (c and GREEN)) +
                (d and GREEN) + 0x800 ushr 4 and GREEN
        edge[to] = if (distance <= -LIT) OPAQUE or redBlue or green else {
            val light = baker.light
            val strength = (9 * (light[one] ushr 24) + 3 * ((light[two] ushr 24) + (light[three] ushr 24)) +
                    (light[four] ushr 24)) / (16f * 255f)
            val line = strength * covered(abs(distance + HALF_LINE) - HALF_LINE)
            val glass = covered(distance) * (1f - line)
            lit(redBlue or green, line, glass)
        }
    }

    /** White over the glass, as a colour with the transparency that both have together. */
    private fun lit(color: Int, line: Float, glass: Float): Int {
        val alpha = line + glass
        if (alpha <= 0f) return 0
        val part = glass / alpha
        val white = 255f * line / alpha + .5f
        val red = ((color shr 16 and 0xFF) * part + white).toInt()
        val green = ((color shr 8 and 0xFF) * part + white).toInt()
        val blue = ((color and 0xFF) * part + white).toInt()
        return ((alpha * 255f + .5f).toInt() shl 24) or (red shl 16) or (green shl 8) or blue
    }

    /** How much of a pixel half a dp wide lies within a shape whose edge is [distance] away. */
    private fun covered(distance: Float): Float = max(0f, min(1f, .5f - 2f * distance))

    private companion object {
        const val OPAQUE = 0xFF shl 24
        const val RED_BLUE = 0xFF00FF
        const val GREEN = 0x00FF00

        /** How far past the edge a pixel can still be touched by the glass. */
        const val OUTSIDE = .25f

        /** How far in from the edge the baker's own picture begins. Stretched to the size of the
         *  screen it fades out over the pixel before, which has to lie under the finished edge. */
        const val CLEAR = 1.75f

        /** How far in the finished edge reaches: to where nothing of that fading is left. */
        const val BAND = 3.25f

        /** The furthest that a pixel of the edge is from the first of the four it lies between. */
        const val APART = 1.1f

        const val HALF_LINE = GlassRecipe.RIM_WIDTH / 2f

        /** How far in the line of light touches a pixel. */
        const val LIT = GlassRecipe.RIM_WIDTH + OUTSIDE
    }
}
