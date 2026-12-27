package com.svartifoss.snfell.common

/** How round a mini button is, for every value of `screen_buttons_shape`. The watch and the phone's
 *  picture of it both ask here, and so does the glass, which has to know its own outline. */
object MiniButtonCorners {

    /** More than half of any button: the ends of a pill are half circles, whatever it measures. */
    const val PILL = 999f

    /** The radii in dp of a button [height] dp high, clockwise from the top left. */
    fun of(shape: String?, height: Float): List<Float> {
        val half = height / 2f
        return when (shape) {
            "square" -> all(0f)
            "rounded_square_soft", "rounded_rect_small" -> all(8f)
            "rounded_square_medium", "rounded_rect_medium", "rounded_rect_large" -> all(12f)
            "squircle" -> all(15f)
            "leaf" -> listOf(16f, 4f, 16f, 4f)
            "leaf_reverse" -> listOf(4f, 16f, 4f, 16f)
            "drop" -> listOf(0f, 0f, 18f, 18f)
            "drop_reverse" -> listOf(18f, 18f, 0f, 0f)
            "pebble" -> listOf(18f, 10f, 14f, 6f)
            "arch" -> listOf(half, half, 4f, 4f)
            "arch_reverse" -> listOf(4f, 4f, half, half)
            "shield" -> listOf(4f, 4f, 18f, 18f)
            "shield_reverse" -> listOf(18f, 18f, 4f, 4f)
            "circle" -> all(half)
            else -> all(PILL)
        }
    }

    private fun all(radius: Float) = List(4) { radius }
}
