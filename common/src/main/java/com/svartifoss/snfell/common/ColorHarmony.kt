package com.svartifoss.snfell.common

import androidx.core.graphics.ColorUtils

/**
 * The HSL helpers the classic colour engine and a few surfaces share: the three-colour [Triad],
 * hue turns and hue distances, and the promotion that gives a colourless album accent a colour.
 *
 * Until the colour harmonies moved to the Material engine
 * ([com.svartifoss.snfell.common.color.AlbumColorScheme], see [SurfaceColorTreatment]) this object
 * also built them, by rotating the accent in HSL and setting each slot to a fixed HSL lightness.
 * HSL lightness is not how light a colour looks - a yellow and a blue at the same value are a pale
 * colour and a dark one - so the same harmony came out loud on one cover and murky on the next.
 * What is left here are the pieces that are still right in HSL: the classic treatments' own
 * colours, which are the cover's swatches as found, and the comparisons the surfaces make between
 * two colours.
 *
 * The hue/saturation decisions are split out as pure functions over HSL components ([rotateHue],
 * [shortestHueDistance], [degradesToTonal], [promotedNeutralSaturation]) with the colour-int entry
 * points as thin wrappers. Only the wrappers touch [ColorUtils], which needs the Android runtime -
 * so the rules stay covered by `common`'s JVM tests instead of being verifiable only on a device,
 * the same limitation [PaletteTransformsTest] records.
 */
object ColorHarmony {

    /**
     * Below this HSL saturation an album accent carries no usable hue: turning it is a no-op, and
     * two such colours have no hue distance between them however far apart their numbers are.
     * Matches the band [PaletteTransforms.softenedAlbumAccent] treats as "near-neutral artwork".
     */
    const val CHROMATIC_SATURATION_FLOOR: Float = 0.10f

    /**
     * The saturation a colourless album accent is *promoted* to before the classic engine touches
     * it.
     *
     * Chosen as `WatchTheme.accentForSurface`'s own floor, which is the middle of the band the
     * filled surfaces were already clamping to - so promotion leaves the pills and buttons looking
     * essentially as they did, and changes the elements that were being left out.
     */
    const val NEUTRAL_ACCENT_SATURATION: Float = 0.45f

    /**
     * Minimum hue separation (degrees) for two colours to read as two colours rather than shades of
     * one: the progress ring blends its palette only past it, and the Note face shows its second
     * colour only past it.
     */
    const val MIN_DUOTONE_HUE_GAP: Float = 18f

    data class Triad(val primary: Int, val secondary: Int, val tertiary: Int)

    // ---------------------------------------------------------------------------------------
    // Pure math. No Android dependency, so `common`'s JVM tests cover the actual rules.
    // ---------------------------------------------------------------------------------------

    /** [hue] moved [degrees] around the wheel, normalised to 0..360. */
    fun rotateHue(hue: Float, degrees: Float): Float = ((hue + degrees) % 360f + 360f) % 360f

    /** Shortest angular distance between two hues, in degrees (0..180). */
    fun shortestHueDistance(hueA: Float, hueB: Float): Float {
        val raw = Math.abs(rotateHue(hueA, 0f) - rotateHue(hueB, 0f))
        return if (raw > 180f) 360f - raw else raw
    }

    /** True when a source at this saturation cannot carry a visible hue. */
    fun degradesToTonal(saturation: Float): Boolean = saturation < CHROMATIC_SATURATION_FLOOR

    /**
     * The saturation a source at [saturation] carries once a colourless accent has been promoted.
     *
     * **This is where the classic engine gives a grey cover a colour, on purpose.** A
     * black-and-white cover has no hue; HSL still has to return one and returns the undefined 0°,
     * which is red. Ninety-seven call sites across the two apps clamped that accent up to one of
     * thirteen different saturation floors before painting it, so on a monochrome cover every
     * album-derived surface drew the same undefined number at a different strength. Measured on one
     * screen: the artist line at saturation 0.00, the quick panel at 0.33, the transport buttons at
     * 0.38, the phone's palette dots at 0.45. Promoting once, at the source, makes them agree.
     *
     * The Material engine never reaches this: its treatments keep a grey cover grey, which is the
     * correct answer. The classic one keeps the promotion because it is that look - a grey cover in
     * the album's palette treatment is a soft red, and has been since the treatment existed.
     */
    fun promotedNeutralSaturation(saturation: Float): Float =
            if (degradesToTonal(saturation)) NEUTRAL_ACCENT_SATURATION else saturation

    // ---------------------------------------------------------------------------------------
    // Colour-int entry points. Thin ColorUtils wrappers over the rules above.
    // ---------------------------------------------------------------------------------------

    /**
     * [color] with a colourless accent promoted to a real one - see [promotedNeutralSaturation].
     *
     * A no-op for every album that has colour in it, which is the common case and the reason this
     * can sit at the top of the classic pipeline without restating anything.
     *
     * Saturation only: the source keeps its own hue (whatever HSL reported for it, which *is* the
     * colour the surfaces were already inventing) and its own lightness.
     */
    fun promoteNeutralAccent(color: Int): Int {
        val hsl = hslOf(color)
        val saturation = promotedNeutralSaturation(hsl[1])
        if (saturation == hsl[1]) return color
        hsl[1] = saturation
        return ColorUtils.HSLToColor(hsl)
    }

    /** Shortest angular distance between two colours' hues, in degrees (0..180); 0 when either
     *  side is a near-grey, whose numeric hue carries no perceivable colour. */
    fun hueDistance(a: Int, b: Int): Float {
        val hslA = hslOf(a)
        val hslB = hslOf(b)
        if (degradesToTonal(hslA[1]) || degradesToTonal(hslB[1])) return 0f
        return shortestHueDistance(hslA[0], hslB[0])
    }

    /**
     * [color] with its hue turned [degrees] around the wheel, keeping saturation and lightness.
     *
     * A plain hue turn with no re-clamping: it runs after a treatment has already placed every slot
     * where it belongs. A near-neutral colour is returned untouched - rotating a grey produces the
     * same grey, and forcing saturation into it would invent a tint the cover never had.
     */
    fun hueShifted(color: Int, degrees: Float): Int {
        if (degrees == 0f) return color
        val hsl = hslOf(color)
        if (degradesToTonal(hsl[1])) return color
        hsl[0] = rotateHue(hsl[0], degrees)
        return ColorUtils.HSLToColor(hsl)
    }

    private fun hslOf(color: Int): FloatArray {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(color, hsl)
        return hsl
    }
}
