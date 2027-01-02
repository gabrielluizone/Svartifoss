package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.color.BackdropBand
import com.svartifoss.snfell.common.color.Legibility

/**
 * Keeps album-derived text legible against whatever is actually behind it on screen.
 *
 * The artist line takes its colour from the album, and a fixed lightness floor (WatchTheme's
 * `accentForText`) is only ever right for one assumed background. A dark cover with a dark accent
 * leaves the line barely visible; a pale cover with a pale accent does the same in the other
 * direction. The floor cannot fix both because it does not know what is behind the text.
 *
 * This does: given the measured band the line occupies ([BackdropBand] - its mean and its darkest
 * and lightest parts, measured on the composed backdrop, not the bare cover), it moves the colour's
 * *tone* until it reaches a real WCAG contrast ratio against that band, keeping its hue and chroma
 * so the line still reads as the album's colour rather than as white. See [Legibility].
 *
 * It used to move HSL lightness by a fixed 0.42 against a measured luminance - two scales that do
 * not line up. An HSL lightness of 0.62 is a luminance of 0.15 for a blue and 0.80 for a yellow, so
 * the same rule left blues dark over dark artwork and yellows light over light artwork, which is
 * exactly the "dark on dark, light on light" the switch existed to prevent.
 *
 * Per element (`MiscPreferences.WEAR_ARTIST_ADAPTIVE_CONTRAST` and its siblings), on by default
 * since 4.4.2: a colour that already reads is returned untouched, so the switch only ever changes
 * text that would otherwise be hard to read, and turning it off keeps a colour exactly as chosen.
 */
object AdaptiveTextContrast {

    /** The ratio the corrected text reaches - WCAG body text. */
    const val TEXT_RATIO: Double = Legibility.TEXT

    /**
     * sRGB relative luminance of [color] (0..1), gamma-corrected per WCAG.
     *
     * Free of `android.*` so the decisions built on it are pinned by plain JVM tests, and the phone
     * preview and the watch make them identically.
     */
    fun relativeLuminance(color: Int): Float = Legibility.luminance(color).toFloat()

    /**
     * Whether dark text reads better than light text on a solid [background].
     *
     * For a *known* flat fill this is the honest question, and a different one from [adapt]: that
     * keeps the album's hue and only moves tone, which is right for text over arbitrary artwork. A
     * face that paints its own solid panel controls the background exactly, so it wants the most
     * legible answer, not a tinted approximation of one.
     */
    fun prefersDarkText(background: Int): Boolean = Legibility.prefersDarkInk(background)

    /**
     * The luminance at which black and white text are exactly equally legible - see
     * [Legibility.INK_PIVOT_LUMINANCE], which this mirrors as a Float.
     *
     * It was 0.34 once, carrying the same "about equally legible" claim - which is a full band too
     * high: every colour between the real crossover and that value took white text when black read
     * better, and that band is where saturated blues, purples and reds land once they are lifted
     * into a filled surface's lightness range (Frame's artist chip, Split's panel).
     */
    const val DARK_TEXT_LUMINANCE_PIVOT = 0.17913f

    /**
     * The luminance of the ground a face paints where no artwork reaches: black.
     *
     * Both artwork-hiding treatments (`HIDDEN` and Eclipse's true-black AMOLED field) paint the
     * screen black, so this is a measurement rather than a placeholder.
     */
    const val HIDDEN_BACKDROP_LUMINANCE = 0f

    /**
     * The luminance actually behind a line of on-screen chrome, given the selected background
     * treatment, as a single mean - see [backdropBand] for the measurement the corrections use.
     *
     * A background style that hides the artwork paints a black field (or a flat album fill)
     * instead, and sampling the cover then answers about a picture nobody can see: a bright album
     * under Frame's default `HIDDEN` backdrop once darkened the clock into near-invisibility
     * against the black it was actually sitting on. The band sampler is passed lazily because in
     * that case there is nothing to sample and the pixel reads are wasted.
     */
    fun backdropLuminance(
            style: PlayerBackgroundStyle,
            /**
             * The luminance of the flat field a style paints in place of the artwork, for the
             * styles that hide it behind something other than black. Null keeps black, which is
             * what HIDDEN and Eclipse really paint.
             *
             * Declared *before* [artworkBandLuminance] on purpose: that one is the trailing lambda
             * every existing caller passes without naming it, and moving it would silently rebind
             * those call sites to this parameter instead.
             */
            flatFillLuminance: (AlbumFillSlot) -> Float? = { null },
            artworkBandLuminance: () -> Float?
    ): Float? = when {
        !style.hidesArtwork -> artworkBandLuminance()
        else -> style.flatAlbumFill?.let(flatFillLuminance) ?: HIDDEN_BACKDROP_LUMINANCE
    }

    /**
     * [backdropLuminance] as a band: what the renderer measured where artwork is on screen, and a
     * uniform band of the painted field where a style hides it.
     *
     * [measuredBand] is expected to have been read off the *composed* backdrop - the cover with its
     * filter, and every wash, shading and floor layer over it - because the shading is drawn for
     * exactly this reason, legibility, and leaving it out of the measurement made the correction
     * work against it: a bright cover under the default bottom fade measured as light, so the
     * artist line was darkened onto what the screen actually showed as a dark band.
     */
    fun backdropBand(
            style: PlayerBackgroundStyle,
            flatFillLuminance: (AlbumFillSlot) -> Float? = { null },
            measuredBand: () -> BackdropBand?
    ): BackdropBand? = when {
        !style.hidesArtwork -> measuredBand()
        else -> BackdropBand.uniform(
                style.flatAlbumFill?.let(flatFillLuminance) ?: HIDDEN_BACKDROP_LUMINANCE)
    }

    /** [color] made legible on a flat ground of [backgroundLuminance] - see [adapt]. */
    fun adapt(color: Int, backgroundLuminance: Float): Int =
            Legibility.onLuminance(color, backgroundLuminance.toDouble(), TEXT_RATIO)

    /**
     * [color] with its tone moved until it reaches [minRatio] over [band], keeping hue, chroma and
     * alpha - unchanged when it already reads there, which is what stops this from flattening
     * every carefully chosen accent into the same two tones.
     */
    fun adapt(color: Int, band: BackdropBand, minRatio: Double = TEXT_RATIO): Int =
            Legibility.over(color, band, minRatio)

    /**
     * The ink of a line a face designed as plain white, over [band]: white, until it [isLost], and
     * then black. Null, nothing measured yet, keeps the white.
     */
    fun designedWhite(band: BackdropBand?): Int =
            if (band != null && isLost(Legibility.WHITE, band)) Legibility.BLACK else Legibility.WHITE

    /**
     * Whether a light [ink] has to give way to black over [band]: most of the band is too light for
     * it, and black reads on all of it.
     *
     * The ink is the face's own look and it survives a busy cover, where its shadow carries it, so
     * a bright patch is not reason enough, and neither is a cover that black would not read on
     * either. A pale cover is, also where a fade at the bottom darkens the last of it.
     */
    fun isLost(ink: Int, band: BackdropBand): Boolean =
            Legibility.ratioToLuminance(ink, band.mean.toDouble()) < Legibility.GLYPH &&
                    Legibility.ratioToLuminance(Legibility.BLACK, band.darkest.toDouble()) >= Legibility.GLYPH

    /**
     * The same for an icon at the edge of the cover. It is too small for a few dark spots of the
     * cover to hold it, so most of what is behind it decides.
     */
    fun designedIcon(band: BackdropBand?): Int = designedWhite(band?.let { BackdropBand.uniform(it.mean) })

    /**
     * [adapt] for the artist of Classic and Matejdro, a larger line that lies straight on the cover.
     * On a middle tone no light colour reaches [TEXT_RATIO], and [adapt] turns the name almost
     * black beside a white title. It stays light there, as the title does.
     */
    fun overCover(color: Int, band: BackdropBand): Int {
        val white = Legibility.ratioToLuminance(Legibility.WHITE, band.mean.toDouble())
        return if (white >= Legibility.GLYPH && white < TEXT_RATIO) {
            adapt(color, BackdropBand.uniform(band.mean), Legibility.GLYPH)
        } else {
            adapt(color, band, TEXT_RATIO)
        }
    }

    /** Whether [color] already reads over [band] - i.e. whether [adapt] would leave it alone. */
    fun isLegibleOver(color: Int, band: BackdropBand, minRatio: Double = TEXT_RATIO): Boolean =
            Legibility.isLegibleOver(color, band, minRatio)
}
