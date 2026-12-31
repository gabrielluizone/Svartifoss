package com.svartifoss.snfell.common

/**
 * Which of the readout styles, for the volume and the time in the middle of their windows, leave
 * the ground to be seen.
 *
 * Those write in white or in the cover's colour straight on it, or on a clear plate, so on a light
 * ground their whole drawing is turned over with [MeterInk.MIRROR]. One with a plate of its own
 * colour answers for its text itself and is left as it was designed.
 */
object ReadoutPlates {

    private val OWN = setOf(
            "solid_theme", "solid_album", "expressive", "material", "white", "mono", "tonal_dark",
            "terminal", "compact_pill", "square_album", "stacked_pill", "badge", "lcd", "ribbon",
            "bubble_time", "split_tone")

    fun showsGround(style: String): Boolean = style !in OWN
}
