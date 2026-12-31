package com.svartifoss.snfell.view

import com.svartifoss.snfell.common.color.Hct
import com.svartifoss.snfell.common.color.Legibility

/** The app's accent, made from the colour of the cover that is playing. */
internal object CoverAccent {
    /** As colourful as Android's own calm palettes get. */
    private const val CALM_CHROMA = 36.0
    private const val CALM_SHARE = 0.65
    private val TONES_ON_DARK = 70.0..86.0
    private val TONES_ON_LIGHT = 0.0..46.0

    /**
     * [desaturated] gives a calmer version of the [cover]'s colour, in a tone that reads on
     * [background]. Otherwise it is the cover's own colour, moved only as far as a mark needs to be
     * seen there.
     *
     * Chroma and not HSL saturation, because the same HSL saturation on a darker colour is a
     * stronger one: a pale cover used to give the light theme a more vivid accent than its own.
     */
    fun of(cover: Int, desaturated: Boolean, background: Int): Int {
        if (!desaturated) return SvtfsContrast.contrastSafe(cover, background, 3.0)
        val color = Hct.fromInt(cover)
        val tones = if (Legibility.prefersDarkInk(background)) TONES_ON_LIGHT else TONES_ON_DARK
        return Hct.from(
                color.hue,
                minOf(color.chroma * CALM_SHARE, CALM_CHROMA),
                color.tone.coerceIn(tones)).toInt()
    }
}
