package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.glass.GlassLobes
import com.svartifoss.snfell.common.glass.GlassShape

/** What a mini button is cut to where four round corners cannot say it: [shape], in dp from the corner
 *  of the button, turned by [degrees] around the middle of it. */
data class MiniButtonForm(val shape: GlassShape, val degrees: Float = 0f)

/**
 * The values of `screen_buttons_shape` that are no rectangle. A button in one of them is as wide as it
 * is high. The watch and the phone's picture of it both draw what [of] says, painted or in glass.
 */
object MiniButtonForms {
    /** Every button of the row in a form of its own. */
    const val MIXED = "mixed_shapes"
    const val COOKIE = "cookie"
    const val CLOVER = "clover"
    const val TILTED_PILL = "tilted_pill"

    /** The forms that [MIXED] goes through, from the first button of the row on. */
    val row = listOf(COOKIE, CLOVER, TILTED_PILL)
    val values = listOf(MIXED) + row

    private val cookie = GlassLobes(count = 8, depth = .1f, turn = .2f)
    private val clover = GlassLobes(count = 4, depth = .2f, turn = (Math.PI / 4).toFloat())

    // Each reaches a little past the button, so that all look as large as a circle of its size.
    private const val COOKIE_REACH = .53f
    private const val CLOVER_REACH = .56f
    private const val PILL_LENGTH = 1.12f
    private const val PILL_WIDTH = .8f
    private const val PILL_TILT = -40f

    /** The form of the button at [index] of its row, [size] dp large, or null for a rectangle. */
    fun of(shape: String?, index: Int, size: Float): MiniButtonForm? {
        val middle = size / 2f
        return when (if (shape == MIXED) row[index.mod(row.size)] else shape) {
            COOKIE -> MiniButtonForm(GlassShape.lobed(middle, middle, size * COOKIE_REACH, cookie))
            CLOVER -> MiniButtonForm(GlassShape.lobed(middle, middle, size * CLOVER_REACH, clover))
            TILTED_PILL -> {
                val long = size * PILL_LENGTH / 2f
                val short = size * PILL_WIDTH / 2f
                MiniButtonForm(GlassShape(middle - long, middle - short, middle + long, middle + short,
                        short), PILL_TILT)
            }
            else -> null
        }
    }
}
