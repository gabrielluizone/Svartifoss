package com.svartifoss.snfell.common.scene

import kotlin.math.floor

/**
 * Soft, irregular values from 0 to 1, for what no line can draw: water, mist, wood and paper. They
 * come round again after [across] and [down] steps, so a picture made of them can repeat without a
 * seam.
 */
class SceneNoise(seed: Int, private val across: Int, private val down: Int) {
    private val values: FloatArray

    init {
        val random = SongRandom(seed)
        values = FloatArray(across * down) { random.next() }
    }

    fun at(x: Float, y: Float): Float {
        val left = floor(x)
        val top = floor(y)
        val alongX = eased(x - left)
        val alongY = eased(y - top)
        val column = left.toInt()
        val row = top.toInt()
        return SceneMath.lerp(
                SceneMath.lerp(value(column, row), value(column + 1, row), alongX),
                SceneMath.lerp(value(column, row + 1), value(column + 1, row + 1), alongX), alongY)
    }

    private fun value(column: Int, row: Int) =
            values[Math.floorMod(row, down) * across + Math.floorMod(column, across)]

    private fun eased(t: Float) = t * t * (3f - 2f * t)
}
