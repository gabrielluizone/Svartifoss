package com.svartifoss.snfell.common

/**
 * Named colours the clock and the always-on screen can be painted in, besides the modes they
 * already had (white, the album colour, a custom colour and, for the clock, dynamic).
 *
 * One table, read by the watch, the preview and the colour editor's swatch, so a name always means
 * the same colour in all three. The always-on screen offers every one but [BLACK], which would be
 * invisible on its black background; [forAmbient] answers null for it so a stored value from a
 * backup can never paint an invisible clock.
 */
object FixedInk {
    const val BLACK = "black"

    private val COLORS: Map<String, Int> = linkedMapOf(
            BLACK to 0xFF000000.toInt(),
            "grey" to 0xFF9E9E9E.toInt(),
            "warm_white" to 0xFFFFF1DC.toInt(),
            "cool_white" to 0xFFE3EEFF.toInt(),
            "gold" to 0xFFFFCF66.toInt(),
            "amber" to 0xFFFFB347.toInt(),
            "rose" to 0xFFFF9EB5.toInt(),
            "mint" to 0xFF9EF0CC.toInt(),
            "sky" to 0xFF8CCBFF.toInt(),
            "lavender" to 0xFFC7B3FF.toInt())

    /** Every named ink, in the order the pickers list them. */
    val NAMES: List<String> = COLORS.keys.toList()

    /** The opaque colour [mode] names, or null when it names none of these. */
    fun of(mode: String?): Int? = COLORS[mode]

    /** [of], except for black, which the always-on screen cannot show. */
    fun forAmbient(mode: String?): Int? = if (mode == BLACK) null else of(mode)
}
