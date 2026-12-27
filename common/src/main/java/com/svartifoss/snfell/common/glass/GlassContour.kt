package com.svartifoss.snfell.common.glass

/**
 * Finds the edge of the glass while it parts, when no rectangle describes it: the line where the
 * distance is [the level asked for][trace], followed from pixel to pixel. The distance runs so
 * smoothly from one pixel to the next that points one dp apart give a line without corners.
 */
internal class GlassContour {
    /** The points of all loops, as x and y in turn. */
    var points = FloatArray(512)
        private set

    /** How many numbers of [points] belong to each loop. */
    val loops = ArrayList<Int>()

    private var used = 0
    private var next = IntArray(0)

    /** Follows the line of [level] in [field], whose first pixel has its middle at half a dp from [left] and [top]. */
    fun trace(field: FloatArray, width: Int, height: Int, level: Float, left: Int, top: Int) {
        used = 0
        loops.clear()
        // Every pixel owns the side towards the next one to its right and the one below.
        val sides = 2 * width * height
        if (next.size < sides) next = IntArray(sides)
        next.fill(-1, 0, sides)
        for (row in 0 until height - 1) for (column in 0 until width - 1) {
            val at = row * width + column
            var inside = 0
            if (field[at] < level) inside = inside or 1
            if (field[at + 1] < level) inside = inside or 2
            if (field[at + width + 1] < level) inside = inside or 4
            if (field[at + width] < level) inside = inside or 8
            if (inside == 0 || inside == 15) continue
            val above = 2 * at
            val before = 2 * at + 1
            val after = 2 * (at + 1) + 1
            val below = 2 * (at + width)
            // The glass is always on the right of the line.
            when (inside) {
                1 -> next[above] = before
                2 -> next[after] = above
                3 -> next[after] = before
                4 -> next[below] = after
                6 -> next[below] = above
                7 -> next[below] = before
                8 -> next[before] = below
                9 -> next[above] = below
                11 -> next[after] = below
                12 -> next[before] = after
                13 -> next[above] = after
                14 -> next[before] = above
                // Two corners across from each other. They are joined if the middle is inside too.
                5 -> if (middle(field, at, width) < level) {
                    next[above] = after
                    next[below] = before
                } else {
                    next[above] = before
                    next[below] = after
                }
                10 -> if (middle(field, at, width) < level) {
                    next[before] = above
                    next[after] = below
                } else {
                    next[after] = above
                    next[before] = below
                }
            }
        }
        for (start in 0 until sides) {
            if (next[start] < 0) continue
            val from = used
            var side = start
            while (next[side] >= 0) {
                add(field, width, side, level, left, top)
                val following = next[side]
                next[side] = -1
                side = following
            }
            loops.add(used - from)
        }
    }

    private fun middle(field: FloatArray, at: Int, width: Int): Float =
            (field[at] + field[at + 1] + field[at + width] + field[at + width + 1]) / 4f

    private fun add(field: FloatArray, width: Int, side: Int, level: Float, left: Int, top: Int) {
        if (used + 2 > points.size) points = points.copyOf(points.size * 2)
        val at = side / 2
        val down = side % 2 == 1
        val one = field[at]
        val two = field[if (down) at + width else at + 1]
        val along = if (two == one) .5f else ((level - one) / (two - one)).coerceIn(0f, 1f)
        points[used++] = left + at % width + .5f + if (down) 0f else along
        points[used++] = top + at / width + .5f + if (down) along else 0f
    }
}
