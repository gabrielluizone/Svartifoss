package com.svartifoss.snfell.common

/** A quantized artwork colour and how many pixels of the cover it covers. */
data class SwatchInfo(
        val rgb: Int,
        val population: Int
)

/**
 * Which album swatch becomes the accent.
 *
 * The two answers are both defensible and neither is right for every cover, which is why this is a
 * user choice rather than a constant. Palette's *vibrant* swatch is the most colourful thing in the
 * artwork; its *dominant* swatch is the colour that covers the most pixels. On a cover whose colour
 * lives in a small area - a beige jacket against a grey studio wall - those two disagree completely.
 *
 * The watch has always used [BALANCED] and the phone's preview has always used [VIBRANT], each with
 * the comment claiming it matched the other. That is the divergence this enum turns into a setting:
 * both sides now resolve through [selectPrimaryAccent] with the user's choice, so the miniature and
 * the wrist finally agree, whichever answer is picked.
 */
enum class AlbumAccentSource {
    /**
     * Vibrant, but only when it covers a meaningful share of the cover; the dominant colour
     * otherwise. Keeps a tiny bright detail - a logo, a reflection, a lens flare - from turning a
     * mostly-blue cover's UI red while the blurred background behind it stays blue.
     */
    BALANCED,

    /**
     * The vibrant swatch, whatever its size. Picks up the colour a person would name when asked
     * what colour a cover is, at the cost of occasionally latching onto a small bright detail -
     * which is exactly the trade [BALANCED] refuses to make.
     */
    VIBRANT,

    /**
     * The colour that covers the most of the cover, even a grey or a near-black: the accent is
     * whatever the picture mostly is.
     */
    DOMINANT,

    /**
     * The most colourful area of the cover, weighed by how much of it there is and how strong its
     * colour is, however small its share. Falls back to the dominant colour on a cover with no
     * colour at all.
     */
    COLORFUL;

    companion object {
        const val BALANCED_VALUE = "balanced"
        const val VIBRANT_VALUE = "vibrant"
        const val DOMINANT_VALUE = "dominant"
        const val COLORFUL_VALUE = "colorful"

        /** Unknown values resolve to [BALANCED]: it is the behaviour every existing install already
         *  renders, so a value from a newer phone, or a corrupted one, cannot silently repaint a
         *  watch that never opted into anything. */
        fun fromPreference(value: String?): AlbumAccentSource =
                when (value?.trim()?.lowercase()) {
                    VIBRANT_VALUE -> VIBRANT
                    DOMINANT_VALUE -> DOMINANT
                    COLORFUL_VALUE -> COLORFUL
                    else -> BALANCED
                }
    }
}

/**
 * Below this distance between its strongest and its weakest channel, a colour is black, white or
 * grey to whoever looks at it, whatever hue the numbers still have. Palette rounds every channel to
 * a multiple of 8, so this is two steps.
 */
private const val VISIBLE_COLOUR_SPREAD = 16

/** How much of a cover needs a visible colour before its black, white or grey gives way to it. */
private const val COLOURED_SHARE = 0.10f

private fun colourSpread(rgb: Int): Int {
    val red = rgb shr 16 and 0xFF
    val green = rgb shr 8 and 0xFF
    val blue = rgb and 0xFF
    return maxOf(red, green, blue) - minOf(red, green, blue)
}

/** Whether [rgb] is a colour to the eye, and not a black, a white or a grey with a trace of one. */
fun hasVisibleColour(rgb: Int): Boolean = colourSpread(rgb) >= VISIBLE_COLOUR_SPREAD

/** The colour that counts most on the cover, by area and strength, or null when it has next to none. */
private fun strongestColour(swatches: List<SwatchInfo>): SwatchInfo? {
    val coloured = swatches.filter { hasVisibleColour(it.rgb) }
    val area = coloured.sumOf { it.population.toLong() }
    if (area < swatches.sumOf { it.population.toLong() } * COLOURED_SHARE) return null
    return coloured.maxByOrNull { it.population.toLong() * colourSpread(it.rgb) }
}

/**
 * Chooses the accent colour from a cover's quantized swatches.
 *
 * A black, white or grey main colour gives way to the strongest colour on the cover, when a tenth
 * of what Palette counted has one (it leaves pure black and pure white out of its swatches). The
 * accent is raised to the lightness of a button at its own hue, and the hue of an almost-black is
 * a rounding error: Sia's *1000 Forms of Fear*, a blond wig on black, turned the player lilac.
 *
 * Returns null only when there is no colour information at all, which the caller reports as "keep
 * whatever accent is already showing" rather than as a colour.
 *
 * @param minShare the fraction of the dominant swatch's pixel count that the vibrant swatch must
 *   reach for [AlbumAccentSource.BALANCED] to trust it. Ignored entirely by
 *   [AlbumAccentSource.VIBRANT], which is the point of that option.
 */
fun selectPrimaryAccent(
        vibrant: SwatchInfo?,
        swatches: List<SwatchInfo>,
        source: AlbumAccentSource = AlbumAccentSource.BALANCED,
        minShare: Float = 0.10f
): Int? {
    if (vibrant != null && source == AlbumAccentSource.VIBRANT) return vibrant.rgb
    val dominant = swatches.maxByOrNull { it.population } ?: return vibrant?.rgb
    if (source == AlbumAccentSource.DOMINANT) return dominant.rgb
    if (source == AlbumAccentSource.COLORFUL) {
        return swatches.filter { hasVisibleColour(it.rgb) }
                .maxByOrNull { it.population.toLong() * colourSpread(it.rgb) }?.rgb
                ?: vibrant?.rgb?.takeIf(::hasVisibleColour)
                ?: dominant.rgb
    }
    if (vibrant != null && vibrant.population >= dominant.population * minShare) return vibrant.rgb
    if (hasVisibleColour(dominant.rgb)) return dominant.rgb
    return (strongestColour(swatches) ?: dominant).rgb
}

/**
 * The colours the accent's companions are chosen from, in the order of [ranked].
 *
 * When the cover is mostly black, white or grey and [primary] is a colour, those stay out: as the
 * second or third colour they would be drawn with the same invented hue.
 */
fun companionCandidates(primary: Int, ranked: List<Int>, swatches: List<SwatchInfo>): List<Int> {
    val dominant = swatches.maxByOrNull { it.population }?.rgb ?: return ranked
    if (hasVisibleColour(dominant) || !hasVisibleColour(primary)) return ranked
    return ranked.filter(::hasVisibleColour)
}

/**
 * The colour of the cover's background, for [SurfaceColorTreatment.BACKDROP]: of the swatches with
 * a visible colour, the one that covers the most of the cover, however faint that colour is. Null
 * when no swatch has a visible colour, in which case the treatment leads with the usual accent.
 *
 * Deliberately by area alone. [selectPrimaryAccent] weighs area against strength, which on a cover
 * whose colours are all faint - a grey-green room behind pale olive figures - is a near tie that a
 * few pixels decide; area alone names the background there, every time.
 */
fun selectBackdropColour(swatches: List<SwatchInfo>): Int? =
        swatches.filter { hasVisibleColour(it.rgb) }.maxByOrNull { it.population }?.rgb

/** A highlight must cover at least this share of what Palette counted, so a speck cannot lead. */
private const val HIGHLIGHT_MIN_SHARE = 0.005f

/**
 * The most colourful part of the cover, for [SurfaceColorTreatment.HIGHLIGHT]: of the swatches with
 * a visible colour that are more than a speck, the one whose channels are furthest apart, the
 * larger one on a tie. Null when no swatch has a visible colour, in which case the treatment leads
 * with the usual accent.
 *
 * The counterpart of [selectBackdropColour]: strength alone, where that one is area alone, so on a
 * cover of faint colours the two name its two sides - the pale olive figures of Sukkubys' *Promise*
 * here, the grey-green room behind them there - instead of the near tie [selectPrimaryAccent] has
 * to settle between them.
 */
fun selectHighlightColour(swatches: List<SwatchInfo>): Int? {
    val coloured = swatches.filter { hasVisibleColour(it.rgb) }
    val total = swatches.sumOf { it.population.toLong() }
    val sizeable = coloured.filter { it.population >= total * HIGHLIGHT_MIN_SHARE }.ifEmpty { coloured }
    return sizeable.maxWithOrNull(compareBy<SwatchInfo>({ colourSpread(it.rgb) }, { it.population }))?.rgb
}
