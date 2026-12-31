package com.svartifoss.snfell.common

/** How round a mini button is, for every value of `screen_buttons_shape`. The watch and the phone's
 *  picture of it both ask here, and so does the glass, which has to know its own outline. A button that
 *  is no rectangle is in [MiniButtonForms]. */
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
            "cushion" -> all(18f)
            "pebble_reverse" -> listOf(10f, 18f, 6f, 14f)
            "bullet" -> listOf(half, 6f, 6f, half)
            "bullet_right" -> listOf(6f, half, half, 6f)
            "tab" -> listOf(14f, 14f, 2f, 2f)
            "banner" -> listOf(2f, 2f, 14f, 14f)
            "teardrop" -> listOf(3f, half, half, half)
            else -> all(PILL)
        }
    }

    /**
     * Shapes drawn as wide as they are tall. The watch and the preview both size the row from
     * this one set, so a new shape cannot be square on one and a pill on the other.
     */
    val EQUAL_ASPECT: Set<String> = setOf(
            "circle", "square", "rounded_square_soft", "rounded_square_medium", "drop", "squircle",
            "leaf", "leaf_reverse", "drop_reverse", "pebble", "arch", "shield", "arch_reverse",
            "shield_reverse", "cushion", "pebble_reverse", "bullet", "bullet_right", "tab", "banner",
            "teardrop") + MiniButtonForms.values

    private fun all(radius: Float) = List(4) { radius }
}
