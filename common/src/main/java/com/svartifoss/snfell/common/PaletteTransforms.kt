package com.svartifoss.snfell.common

import androidx.core.graphics.ColorUtils
import com.svartifoss.snfell.common.color.AlbumColorScheme
import com.svartifoss.snfell.common.color.SchemeProvenance

/**
 * Single source of truth for the album-accent → surface color transforms and the legacy
 * software-blur downscale. These used to be copied verbatim into the wear renderer, each Compose
 * face, and the phone preview, which let them drift apart — the overlay backdrop, the face
 * backdrop and the preview each tinted the same album accent differently. Keeping the math here
 * (consumed identically by `wear` and by `mobile`'s [WatchPreviewView]) is what stops the preview
 * from looking correct while the watch renders a mismatched color.
 *
 * The color functions delegate to [ColorUtils] so their output is bit-for-bit identical to the
 * pre-extraction code. [legacyBlurScale] is pure math with no Android dependency, so the phone
 * preview and the watch cannot diverge on blur strength.
 *
 * **A colour that came from a Material You scheme takes a different path through every function
 * here**, checked first, before any HSL arithmetic: it is answered from its own tonal palette at
 * the tone the HSL lightness stands for ([AlbumColorScheme.toneForHslLightness]), with its chroma
 * left alone. The HSL path is what turned a grey cover red (a saturation floor applied to a colour
 * with no hue) and a pastel loud (HSL saturation is close to 1.0 on every light colour, so a dark
 * surface "of the same saturation" is a strong one). See [SchemeProvenance] for why the scheme is
 * recognised rather than passed in. Every other colour takes exactly the path it always took.
 */
object PaletteTransforms {

    /** Saturation band the Compose faces use for their tonal containers. The album-tinted overlay
     *  backdrops (ACRYLIC/SOLID_ALBUM) reuse it so an overlay opened over a face shares its palette
     *  rather than the narrower, more desaturated chrome band ([tonalSurface]'s default). */
    const val FACE_MIN_SAT: Float = 0.30f
    const val FACE_MAX_SAT: Float = 0.90f

    /**
     * A dark, accent-tinted surface color. Saturation is clamped into [[minSat], [maxSat]] so
     * white icons/text keep contrast; [lightness] sets the tone directly. The default band matches
     * the quick-panel/overlay chrome; the faces pass a wider band for their tonal containers.
     */
    fun tonalSurface(
            accent: Int,
            lightness: Float,
            minSat: Float = 0.25f,
            maxSat: Float = 0.60f
    ): Int {
        SchemeProvenance.sourceOf(accent)?.let {
            return it.atTone(AlbumColorScheme.toneForHslLightness(lightness))
        }
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(accent, hsl)
        hsl[1] = hsl[1].coerceIn(minSat, maxSat)
        hsl[2] = lightness
        return ColorUtils.HSLToColor(hsl)
    }

    /** Dark, still-chromatic tone used to tint the player shading overlay with an album/custom
     *  color instead of plain black. Shared by the watch renderer and the phone preview so a
     *  tinted shading looks identical in both. */
    fun shadingTone(color: Int): Int = tonalSurface(color, lightness = .13f, minSat = .25f, maxSat = .78f)

    /** Same-hue fallback for a monochromatic cover/static accent: varies only lightness, never
     *  inventing a second hue that wasn't in the source. Named spelling of a pattern already
     *  duplicated privately as sameHueTone/albumToneFallback in the wear renderer, the phone
     *  preview and the queue view model - new callers should use this instead of a fourth copy. */
    fun sameHueTone(color: Int, lightness: Float): Int = tonalSurface(color, lightness, .25f, .82f)

    /**
     * Softens an album accent for readable text and progress chrome on a dark watch face.
     *
     * This deliberately works in HSL instead of blending toward RGB gray: the old blend could
     * leave dark blue/green covers just as dark, even though their saturation had fallen enough
     * to make the remaining hue hard to perceive. Chromatic accents keep their original hue,
     * lose roughly half their saturation and are lifted to a legible tone. Near-neutral artwork
     * stays neutral instead of acquiring an arbitrary hue from an HSL saturation floor.
     */
    fun softenedAlbumAccent(accent: Int): Int {
        // Material's softened accent is its neutral variant - the palette Android draws the artist
        // line from - at no darker than the same legibility floor.
        SchemeProvenance.sourceOf(accent)?.let {
            return it.sibling(
                    AlbumColorScheme.Role.NEUTRAL_VARIANT,
                    maxOf(SchemeProvenance.toneOf(accent), SOFTENED_MIN_TONE))
        }
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(accent, hsl)
        val originalSaturation = hsl[1]
        hsl[1] = if (originalSaturation <= 0.04f) {
            0f
        } else {
            // Never increase an already-muted cover. More colourful covers retain enough chroma
            // to remain recognisably album-derived after the lightness lift.
            minOf(
                    originalSaturation,
                    (originalSaturation * 0.55f).coerceIn(0.16f, 0.50f)
            )
        }
        hsl[2] = hsl[2].coerceAtLeast(0.64f)
        return ColorUtils.HSLToColor(hsl)
    }

    /**
     * Raises a swatch's saturation to at least [saturation] (clamped to a legible band) and sets
     * its [lightness]. Used to derive the curated faces' palette from real album swatches without
     * inventing a complementary hue.
     */
    fun tunedFaceColor(color: Int, lightness: Float, saturation: Float): Int {
        SchemeProvenance.sourceOf(color)?.let {
            return it.atTone(AlbumColorScheme.toneForHslLightness(lightness.coerceIn(.04f, .92f)))
        }
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(color, hsl)
        hsl[1] = maxOf(hsl[1], saturation).coerceIn(.22f, .88f)
        hsl[2] = lightness.coerceIn(.04f, .92f)
        return ColorUtils.HSLToColor(hsl)
    }

    /**
     * Adapts a raw palette [color] for use as a *filled surface carrying black text* - the queue's
     * now-playing row, the menu's highlight pill: saturation clamped up and lightness into a band
     * where the fill reads clearly against pure black and black text always reads on the fill.
     *
     * The watch's `WatchTheme.accentForSurface` and the phone preview each carried a copy of this,
     * kept in step by a comment; both now call this one.
     */
    fun surfaceAccent(color: Int): Int {
        SchemeProvenance.sourceOf(color)?.let {
            return it.atTone(SchemeProvenance.toneOf(color).coerceIn(
                    SURFACE_ACCENT_MIN_TONE, SURFACE_ACCENT_MAX_TONE))
        }
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(color, hsl)
        hsl[1] = hsl[1].coerceAtLeast(ColorHarmony.NEUTRAL_ACCENT_SATURATION)
        hsl[2] = hsl[2].coerceIn(SURFACE_ACCENT_MIN_LIGHTNESS, SURFACE_ACCENT_MAX_LIGHTNESS)
        return ColorUtils.HSLToColor(hsl)
    }

    private const val SURFACE_ACCENT_MIN_LIGHTNESS = 0.62f
    private const val SURFACE_ACCENT_MAX_LIGHTNESS = 0.82f

    private val SURFACE_ACCENT_MIN_TONE =
            AlbumColorScheme.toneForHslLightness(SURFACE_ACCENT_MIN_LIGHTNESS)
    private val SURFACE_ACCENT_MAX_TONE =
            AlbumColorScheme.toneForHslLightness(SURFACE_ACCENT_MAX_LIGHTNESS)
    private val SOFTENED_MIN_TONE = AlbumColorScheme.toneForHslLightness(0.64f)

    /** The lightness floor accent *text* is lifted to on the black watch face. */
    const val TEXT_ACCENT_MIN_LIGHTNESS: Float = 0.62f
    private val TEXT_ACCENT_MIN_TONE = AlbumColorScheme.toneForHslLightness(TEXT_ACCENT_MIN_LIGHTNESS)

    /**
     * An accent lifted to be read as *text* on the dark face: lightness raised to at least
     * [TEXT_ACCENT_MIN_LIGHTNESS], hue and saturation kept.
     *
     * The watch's `WatchTheme.accentForText` and the phone preview each held this formula; both
     * now call it, so a Material You colour is lifted by tone in both rather than in neither.
     */
    fun textAccent(color: Int): Int {
        SchemeProvenance.sourceOf(color)?.let {
            return it.atTone(maxOf(SchemeProvenance.toneOf(color), TEXT_ACCENT_MIN_TONE))
        }
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(color, hsl)
        hsl[2] = hsl[2].coerceAtLeast(TEXT_ACCENT_MIN_LIGHTNESS)
        return ColorUtils.HSLToColor(hsl)
    }

    /**
     * The ink of the title or the artist in [color]: [textAccent], except for one the user [picked]
     * with the switch that adapts it turned off. That one is drawn as it was picked, dark ones too:
     * on a pale background they are the ones that read.
     */
    fun wordsAccent(color: Int, picked: Boolean, adapts: Boolean): Int =
            if (picked && !adapts) color else textAccent(color)

    /**
     * Downscale factor for the pre-API-31 software blur: shrinks from ~58% of the source at the
     * minimum radius to ~18% at the maximum, so the full slider travel produces a meaningfully
     * different blur strength. The watch's `createBlurredBitmapLegacy` and the phone preview's
     * blur approximation must both use this so a given radius looks the same in both.
     */
    fun legacyBlurScale(radiusPx: Float): Float {
        val strength = radiusPx.coerceIn(0f, 120f) / 120f
        return .58f - strength * .40f
    }
}
