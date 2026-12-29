package com.svartifoss.snfell.common.color

import com.svartifoss.snfell.common.ColorModifier
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * How an [AlbumColorScheme] turns its seed into palettes.
 *
 * [CONTENT] is the one Android's media player uses and the Material You treatment paints with. The
 * others are the colour harmonies, built with the same tools - HCT, tonal palettes, Material's
 * colour temperature - and the same rule that every role sits at a fixed tone, so they differ from
 * Material You only in which hues they choose, never in how light or how loud the result is.
 */
enum class SchemeVariant {
    /** Material's Content scheme: the seed's own hue and chroma. */
    CONTENT,

    /** The seed's complement in temperature as the main colour, the seed's own hue behind it. */
    COMPLEMENTARY,

    /** Three hues a third of the wheel apart: seed + 120, seed + 240, and the seed. */
    TRIADIC,

    /** The seed's neighbours: seed + 30 as the main colour, the seed, and seed + 60. */
    ANALOGOUS,

    /** The seed's palette alone, at three tones. Also what a harmony draws with no hue to use. */
    MONOCHROME,

    /** The seed and a second colour from the cover, each with its own palette. */
    DUOTONE,

    /** Material's Neutral: the seed's hue at chroma 12, 8 and 16 - almost grey, a hint of the cover. */
    NEUTRAL,

    /**
     * Material's Vibrant: the seed's hue at the most chroma each tone can show, with companions
     * turned a little round the wheel by Material's own table - read at [AlbumColorScheme.VIVID_TONE]
     * rather than tone 80, because at tone 80 sRGB holds so little chroma that a vivid cover's
     * Content scheme is already at the limit and Vibrant would look exactly like Material You.
     */
    VIBRANT,

    /**
     * Material's Fidelity: Content's palettes, the complement as tertiary, and every slot at the
     * seed's *own* tone (kept inside a legible range) rather than at tone 80 - a deep red cover
     * gives a deep red, not a pink.
     */
    FIDELITY
}

/**
 * The colour scheme Android's own media controls build from a cover - and, through [variant], the
 * harmonies built the same way.
 *
 * Android's media player (SystemUI `MediaControlPanel`, `MediaColorSchemes.kt`) asks for
 * `ColorScheme(wallpaperColors, darkTheme = true, Style.CONTENT)`: one seed colour from the cover
 * ([MaterialSeed]), five tonal palettes derived from it by Material's Content scheme, and then a
 * fixed *tone* for every role - the play button at primary tone 90, the title at neutral tone 95,
 * the artist at neutral-variant tone 80, the background gradient at tone 30. That last part is
 * what makes it look consistent: tone is perceptual lightness, so every cover produces the same
 * lightness for the same element and only hue and colourfulness change with the album. It is also
 * why a grey cover stays grey - the Content scheme keeps the seed's own chroma, and a grey seed
 * has none to keep.
 *
 * The palettes follow `SchemeContent` (Material Color Utilities, 2021 spec, which is the one
 * `ColorScheme` uses):
 *  - primary: the seed's hue and chroma;
 *  - secondary: the seed's hue, chroma `max(c - 32, c / 2)`;
 *  - tertiary: an analogous colour one temperature step away ([TemperatureCache]), corrected away
 *    from dark yellow-green ([DislikeAnalyzer]);
 *  - neutral: the seed's hue at chroma `c / 8`; neutral variant at `c / 8 + 4`.
 *
 * The harmony variants keep every one of those rules except the choice of hue, which is theirs
 * (see [SchemeVariant]); their neutral palettes take the *primary's* hue, since a softened accent
 * is a softened version of the colour on screen. Three more of Android's own styles are built the
 * way Material builds them - Neutral and Vibrant at their fixed chromas, Fidelity at the seed's own
 * tone - and they share the grey rule below (Fidelity excepted, whose own chroma already keeps a
 * grey grey). Tonal Spot, Android's default, was tried and left out: on the black face its
 * primary at tone 80 is the same colour Material You gives a vivid cover. A harmony needs a hue to work with: on a seed
 * below [NEUTRAL_CHROMA] every variant but Content is drawn as the [SchemeVariant.MONOCHROME]
 * ladder ([layout]), which on a grey is a grey ladder - three tones instead of three identical
 * greys, and no colour the cover does not have.
 *
 * Instances are cheap to read and moderately expensive to build (a temperature table walks the
 * whole hue wheel), so they are shared through [forSeed]/[forVariant], which keep the last few.
 */
class AlbumColorScheme private constructor(
        /** The variant this scheme was asked for. */
        val variant: SchemeVariant,
        val sourceHue: Double,
        val sourceChroma: Double,
        val sourceTone: Double,
        /** [SchemeVariant.DUOTONE]'s second cover colour; null for every other variant. */
        private val pair: Seed?,
        /**
         * The tone modifier's chroma factor, for the variants whose chroma is fixed rather than
         * the seed's ([NEUTRAL][SchemeVariant.NEUTRAL], [VIBRANT][SchemeVariant.VIBRANT]): scaling
         * the seed's chroma, as every other variant is adjusted, would change nothing there.
         */
        private val fixedChromaScale: Double = 1.0
) {
    /**
     * A colour as hue, chroma and tone, kept as numbers rather than solved to a colour: a chroma
     * raised by the Vibrant tone may be more than this tone can show, and the palette built from
     * it should still reach for it at the tones that can.
     */
    data class Seed(val hue: Double, val chroma: Double, val tone: Double)

    /** The five palettes, named as Material names them. */
    enum class Role { PRIMARY, SECONDARY, TERTIARY, NEUTRAL, NEUTRAL_VARIANT }

    /**
     * The variant actually drawn. Content is always Content; a harmony on a colourless seed, and a
     * duotone whose cover offered no second colour, is the monochrome ladder - see the class doc.
     */
    val layout: SchemeVariant = when {
        variant == SchemeVariant.CONTENT -> SchemeVariant.CONTENT
        // Fidelity keeps the seed's own chroma, as Content does, so a grey seed is already a grey
        // scheme - and it keeps the seed's own tone, which the ladder would replace.
        variant == SchemeVariant.FIDELITY -> SchemeVariant.FIDELITY
        sourceChroma < NEUTRAL_CHROMA -> SchemeVariant.MONOCHROME
        variant == SchemeVariant.DUOTONE && pair == null -> SchemeVariant.MONOCHROME
        else -> variant
    }

    val primaryPalette: TonalPalette
    val secondaryPalette: TonalPalette
    val tertiaryPalette: TonalPalette
    val neutralPalette: TonalPalette
    val neutralVariantPalette: TonalPalette

    /** The tones the treatment's three slots are read at - see [primary]. */
    private val triadTones: DoubleArray

    init {
        val source = Hct.from(sourceHue, sourceChroma, sourceTone)
        val own = TonalPalette.fromHueAndChroma(sourceHue, sourceChroma)
        when (layout) {
            SchemeVariant.CONTENT -> {
                primaryPalette = own
                secondaryPalette = TonalPalette.fromHueAndChroma(sourceHue, softerChroma(sourceChroma))
                tertiaryPalette = TonalPalette.fromHct(DislikeAnalyzer.fixIfDisliked(
                        TemperatureCache(source).getAnalogousColors(3, 6)[2]))
            }
            SchemeVariant.COMPLEMENTARY -> {
                // Fidelity's tertiary, promoted to the main colour: a treatment that only showed its
                // complement on the few surfaces that paint a third colour would look exactly like
                // Material You everywhere else.
                primaryPalette = TonalPalette.fromHct(
                        DislikeAnalyzer.fixIfDisliked(TemperatureCache(source).complement))
                secondaryPalette = TonalPalette.fromHueAndChroma(sourceHue, softerChroma(sourceChroma))
                tertiaryPalette = own
            }
            SchemeVariant.TRIADIC -> {
                primaryPalette = TonalPalette.fromHueAndChroma(
                        ColorMath.sanitizeDegreesDouble(sourceHue + TRIADIC_STEP), sourceChroma)
                secondaryPalette = TonalPalette.fromHueAndChroma(
                        ColorMath.sanitizeDegreesDouble(sourceHue + 2 * TRIADIC_STEP), sourceChroma)
                tertiaryPalette = own
            }
            SchemeVariant.ANALOGOUS -> {
                // A fixed turn rather than Material's temperature steps: those are made for one
                // related colour, and measured around the wheel a step is 17 degrees on a green and
                // 77 on a cyan (the second step up to 118), which is not "neighbouring". CAM16's
                // hue is spaced as the eye spaces hues, so a fixed turn looks the same size on every
                // cover.
                primaryPalette = TonalPalette.fromHueAndChroma(
                        ColorMath.sanitizeDegreesDouble(sourceHue + ANALOGOUS_STEP), sourceChroma)
                secondaryPalette = own
                tertiaryPalette = TonalPalette.fromHueAndChroma(
                        ColorMath.sanitizeDegreesDouble(sourceHue + 2 * ANALOGOUS_STEP), sourceChroma)
            }
            SchemeVariant.MONOCHROME -> {
                primaryPalette = own
                secondaryPalette = own
                tertiaryPalette = own
            }
            SchemeVariant.DUOTONE -> {
                val second = requireNotNull(pair).let {
                    TonalPalette.fromHueAndChroma(it.hue, it.chroma)
                }
                primaryPalette = own
                secondaryPalette = second
                tertiaryPalette = second
            }
            SchemeVariant.NEUTRAL -> {
                primaryPalette = TonalPalette.fromHueAndChroma(sourceHue, 12.0 * fixedChromaScale)
                secondaryPalette = TonalPalette.fromHueAndChroma(sourceHue, 8.0 * fixedChromaScale)
                tertiaryPalette = TonalPalette.fromHueAndChroma(sourceHue, 16.0 * fixedChromaScale)
            }
            SchemeVariant.VIBRANT -> {
                // 200 is more chroma than any tone can show; the solver gives each tone its most.
                primaryPalette = TonalPalette.fromHueAndChroma(sourceHue, 200.0)
                secondaryPalette = TonalPalette.fromHueAndChroma(
                        rotatedHue(sourceHue, VIBRANT_HUES, VIBRANT_SECONDARY_ROTATIONS),
                        24.0 * fixedChromaScale)
                tertiaryPalette = TonalPalette.fromHueAndChroma(
                        rotatedHue(sourceHue, VIBRANT_HUES, VIBRANT_TERTIARY_ROTATIONS),
                        32.0 * fixedChromaScale)
            }
            SchemeVariant.FIDELITY -> {
                primaryPalette = own
                secondaryPalette = TonalPalette.fromHueAndChroma(sourceHue, softerChroma(sourceChroma))
                tertiaryPalette = TonalPalette.fromHct(
                        DislikeAnalyzer.fixIfDisliked(TemperatureCache(source).complement))
            }
        }
        // Each Material scheme's own neutrals; the others soften the colour on screen, so their
        // neutrals take the primary's hue at an eighth of the seed's chroma, as Content does.
        val neutralChroma: Double
        val neutralVariantChroma: Double
        when (layout) {
            SchemeVariant.NEUTRAL -> {
                neutralChroma = 2.0 * fixedChromaScale
                neutralVariantChroma = 2.0 * fixedChromaScale
            }
            SchemeVariant.VIBRANT -> {
                neutralChroma = 10.0 * fixedChromaScale
                neutralVariantChroma = 12.0 * fixedChromaScale
            }
            else -> {
                neutralChroma = sourceChroma / 8.0
                neutralVariantChroma = sourceChroma / 8.0 + 4.0
            }
        }
        neutralPalette = TonalPalette.fromHueAndChroma(primaryPalette.hue, neutralChroma)
        neutralVariantPalette =
                TonalPalette.fromHueAndChroma(primaryPalette.hue, neutralVariantChroma)
        triadTones = when (layout) {
            SchemeVariant.MONOCHROME -> doubleArrayOf(ACCENT_TONE, LADDER_DEEP_TONE, LADDER_LIGHT_TONE)
            SchemeVariant.DUOTONE -> doubleArrayOf(ACCENT_TONE, ACCENT_TONE, LADDER_LIGHT_TONE)
            SchemeVariant.FIDELITY -> trueTone(sourceTone).let { doubleArrayOf(it, it, it) }
            SchemeVariant.VIBRANT -> doubleArrayOf(VIVID_TONE, VIVID_TONE, VIVID_TONE)
            else -> doubleArrayOf(ACCENT_TONE, ACCENT_TONE, ACCENT_TONE)
        }
    }

    fun palette(role: Role): TonalPalette = when (role) {
        Role.PRIMARY -> primaryPalette
        Role.SECONDARY -> secondaryPalette
        Role.TERTIARY -> tertiaryPalette
        Role.NEUTRAL -> neutralPalette
        Role.NEUTRAL_VARIANT -> neutralVariantPalette
    }

    /** [role]'s palette at [tone], remembered as belonging to this scheme - see [SchemeProvenance]. */
    fun color(role: Role, tone: Double): Int =
            SchemeProvenance.register(palette(role).tone(tone), this, role)

    // --- The treatment's triad. ---------------------------------------------------------------

    /**
     * Accent text, icons and arcs on black: Material's dark-theme `primary`, tone 80. Secondary and
     * tertiary sit at the same tone for every variant that has three hues; the monochrome ladder
     * reads its one palette at three tones instead (80, 60, 90), and a duotone gives its second
     * colour two (80 and 90) - otherwise those slots would repeat the primary exactly.
     */
    val primary: Int get() = color(Role.PRIMARY, triadTones[0])

    val secondary: Int get() = color(Role.SECONDARY, triadTones[1])

    val tertiary: Int get() = color(Role.TERTIARY, triadTones[2])

    /** The seed itself, at its own tone: the colour this scheme was built from, out of the cover. */
    val sourceColor: Int get() = HctSolver.solveToInt(sourceHue, sourceChroma, sourceTone)

    // --- Android's media-controls roles (SystemUI MediaColorSchemes.kt), for reference and for ---
    // --- surfaces that want the exact player colour. Shade sNNN there is tone (1000 - NNN) / 10. ---

    /** The play button's fill (A1-100). */
    val accentPrimary: Int get() = color(Role.PRIMARY, 90.0)

    /** The output-switcher chip (A1-200). */
    val accentSecondary: Int get() = color(Role.PRIMARY, 80.0)

    /** The album-art frame and chip text (A2-800). */
    val surface: Int get() = color(Role.SECONDARY, 20.0)

    /** Title, seek bar and transport icons (N1-50). */
    val textPrimary: Int get() = color(Role.NEUTRAL, 95.0)

    /** The play button's icon (N1-900). */
    val textPrimaryInverse: Int get() = color(Role.NEUTRAL, 10.0)

    /** The artist line (N2-200). */
    val textSecondary: Int get() = color(Role.NEUTRAL_VARIANT, 80.0)

    /** The seek bar's track (N2-400). */
    val textTertiary: Int get() = color(Role.NEUTRAL_VARIANT, 60.0)

    /** The background gradient over the artwork: start (A2-700) and end (A1-700). */
    val backgroundStart: Int get() = color(Role.SECONDARY, 30.0)

    val backgroundEnd: Int get() = color(Role.PRIMARY, 30.0)

    companion object {
        /** The tone of Material's dark-theme accent roles (primary, secondary, tertiary). */
        const val ACCENT_TONE = 80.0

        /** The monochrome ladder's deeper and lighter steps, either side of [ACCENT_TONE]. */
        const val LADDER_DEEP_TONE = 60.0
        const val LADDER_LIGHT_TONE = 90.0

        /**
         * Below this CAM16 chroma a colour reads as grey. It is `ColorScheme`'s own threshold for
         * "no usable hue": a hue turned, mirrored or paired below it would turn nothing.
         */
        const val NEUTRAL_CHROMA = 5.0

        /** A triad's step around the CAM16 wheel, whose hues are spaced as the eye spaces them. */
        const val TRIADIC_STEP = 120.0

        /** The analogous harmony's step: near enough to read as the cover's neighbour. */
        const val ANALOGOUS_STEP = 30.0

        /**
         * The least hue distance, in CAM16 degrees, at which a second cover colour reads as a
         * second colour rather than a shade of the first. Below it a duotone draws the ladder.
         */
        const val DUOTONE_MIN_HUE_GAP = 20.0

        /**
         * The tone [SchemeVariant.VIBRANT] reads its slots at. Measured on the HCT solver: at tone
         * 80 a red holds a chroma of 29 and a blue 35, which Material You's Content scheme already
         * reaches on any vivid cover; at 70 both hold about half as much again, so "most colourful"
         * shows on every cover. Still 9:1 against the black face.
         */
        const val VIVID_TONE = 70.0

        /**
         * The tones a [SchemeVariant.FIDELITY] slot may sit at. The floor is the least tone that
         * still reads as accent text on the black watch face (about 4.5:1 against black) - below
         * it the cover's own colour would be faithful and unreadable; the ceiling keeps a near-white
         * cover from producing a near-white accent that no longer looks like a colour.
         */
        const val TRUE_COLOR_MIN_TONE = 50.0
        const val TRUE_COLOR_MAX_TONE = 90.0

        /** The tone a [SchemeVariant.FIDELITY] slot takes for a seed of [seedTone]. */
        fun trueTone(seedTone: Double): Double =
                seedTone.coerceIn(TRUE_COLOR_MIN_TONE, TRUE_COLOR_MAX_TONE)

        /**
         * Material's Vibrant table: the hue ranges, and how far its secondary and tertiary turn a
         * seed whose hue falls in each (`SchemeVibrant`).
         */
        private val VIBRANT_HUES = doubleArrayOf(0.0, 41.0, 61.0, 101.0, 131.0, 181.0, 251.0, 301.0, 360.0)
        private val VIBRANT_SECONDARY_ROTATIONS =
                doubleArrayOf(18.0, 15.0, 10.0, 12.0, 15.0, 18.0, 15.0, 12.0, 12.0)
        private val VIBRANT_TERTIARY_ROTATIONS =
                doubleArrayOf(35.0, 30.0, 20.0, 25.0, 30.0, 35.0, 30.0, 25.0, 25.0)

        /**
         * `DynamicScheme.getRotatedHue`: [sourceHue] turned by the rotation of the range it falls
         * in. A hue exactly on a boundary is not turned, as in the reference.
         */
        internal fun rotatedHue(sourceHue: Double, hues: DoubleArray, rotations: DoubleArray): Double {
            if (rotations.size == 1) return ColorMath.sanitizeDegreesDouble(sourceHue + rotations[0])
            for (i in 0..hues.size - 2) {
                if (hues[i] < sourceHue && sourceHue < hues[i + 1]) {
                    return ColorMath.sanitizeDegreesDouble(sourceHue + rotations[i])
                }
            }
            return sourceHue
        }

        /** Whether [variant] paints with fixed chromas rather than the seed's own. */
        private fun hasFixedChroma(variant: SchemeVariant): Boolean = when (variant) {
            SchemeVariant.NEUTRAL, SchemeVariant.VIBRANT -> true
            else -> false
        }

        /** Content's secondary chroma: the seed's, softened. */
        private fun softerChroma(chroma: Double): Double = max(chroma - 32.0, chroma * 0.5)

        // Computed once: the CAM16 hues of the HSL anchors ColorModifier's Warm and Cool pull
        // towards (amber 35 degrees, azure 205 degrees), so the bias heads for the same colours in
        // both colour spaces.
        /** HCT hue of a tone's anchor colour, worked out once per colour. */
        private val anchorHues = java.util.concurrent.ConcurrentHashMap<Int, Double>()
        private fun anchorHue(color: Int): Double = anchorHues.getOrPut(color) { Hct.fromInt(color).hue }

        private const val CACHE_SIZE = 24

        private data class Key(
                val variant: SchemeVariant,
                val hue: Int,
                val chroma: Int,
                val tone: Int,
                val pairHue: Int,
                val pairChroma: Int,
                val pairTone: Int,
                val fixedChromaScale: Int)

        private val cache = object : LinkedHashMap<Key, AlbumColorScheme>(32, 0.75f, true) {
            override fun removeEldestEntry(
                    eldest: MutableMap.MutableEntry<Key, AlbumColorScheme>?
            ): Boolean = size > CACHE_SIZE
        }

        /** The scheme Android's media controls build from [seed]. */
        fun forSeed(seed: Int): AlbumColorScheme = forVariant(SchemeVariant.CONTENT, seed)

        /** [forSeed] after the watch-wide colour controls - see [forVariant]. */
        fun forSeed(seed: Int, hueShiftDegrees: Float, modifier: ColorModifier): AlbumColorScheme =
                forVariant(SchemeVariant.CONTENT, seed, hueShiftDegrees, modifier)

        /**
         * The [variant] scheme for [seed] after the watch-wide colour controls: [hueShiftDegrees]
         * turns the seed's hue, and [modifier] moves its hue or chroma - both in CAM16, so a tone
         * stays a tone. A grey seed is neither turned nor biased, for the reason the HSL path never
         * rotates a grey: there is no hue there to move, and inventing one is the bug this scheme
         * exists to avoid.
         *
         * [pairCandidates] are the cover's other colours, read only by [SchemeVariant.DUOTONE]: the
         * one furthest from the seed in hue becomes its second colour, if any is colourful enough
         * and at least [DUOTONE_MIN_HUE_GAP] away. They are adjusted exactly as the seed is.
         */
        fun forVariant(
                variant: SchemeVariant,
                seed: Int,
                hueShiftDegrees: Float = 0f,
                modifier: ColorModifier = ColorModifier.NONE,
                pairCandidates: IntArray? = null
        ): AlbumColorScheme {
            val source = adjusted(Hct.fromInt(seed), hueShiftDegrees, modifier)
            val pair = if (variant == SchemeVariant.DUOTONE) {
                duotonePair(Hct.fromInt(seed), pairCandidates)
                        ?.let { adjusted(it, hueShiftDegrees, modifier) }
            } else {
                null
            }
            val fixedChromaScale = if (hasFixedChroma(variant)) chromaScaleOf(modifier) else 1.0
            return obtain(variant, source.hue, source.chroma, source.tone, pair, fixedChromaScale)
        }

        /**
         * A tone's chroma factor as a Double. Vibrant and Pastel name their constants rather than
         * widening the Float, which would move every saved Vibrant palette by a few millionths.
         */
        private fun chromaScaleOf(modifier: ColorModifier): Double = when (modifier) {
            ColorModifier.VIBRANT -> VIBRANT_CHROMA_SCALE
            ColorModifier.PASTEL -> PASTEL_CHROMA_SCALE
            else -> modifier.chromaScale.toDouble()
        }

        /** The Content scheme whose seed has [hue], [chroma] and [tone]. */
        fun forSource(hue: Double, chroma: Double, tone: Double): AlbumColorScheme =
                obtain(SchemeVariant.CONTENT, hue, chroma, tone, null)

        /**
         * Of [candidates], the colourful one furthest in hue from [seed], or null when none is at
         * least [DUOTONE_MIN_HUE_GAP] away. Public for the tests: which colour a duotone pairs with
         * is the one decision in it that can quietly go wrong.
         */
        fun duotonePair(seed: Hct, candidates: IntArray?): Hct? {
            if (candidates == null || seed.chroma < NEUTRAL_CHROMA) return null
            var best: Hct? = null
            var bestDistance = DUOTONE_MIN_HUE_GAP
            for (candidate in candidates) {
                val hct = Hct.fromInt(candidate)
                if (hct.chroma < NEUTRAL_CHROMA) continue
                val distance = ColorMath.differenceDegrees(hct.hue, seed.hue)
                if (distance >= bestDistance) {
                    best = hct
                    bestDistance = distance
                }
            }
            return best
        }

        private fun adjusted(hct: Hct, hueShiftDegrees: Float, modifier: ColorModifier): Seed {
            val chromatic = hct.chroma >= NEUTRAL_CHROMA
            var hue = hct.hue
            var chroma = hct.chroma
            if (chromatic && hueShiftDegrees != 0f) {
                hue = ColorMath.sanitizeDegreesDouble(hue + hueShiftDegrees)
            }
            var tone = hct.tone
            if (modifier != ColorModifier.NONE) {
                chroma *= chromaScaleOf(modifier)
                val anchor = modifier.hctAnchorColor
                if (chromatic && anchor != null) {
                    hue = ColorModifier.biasHue(hue.toFloat(), anchorHue(anchor).toFloat(),
                            modifier.hueStrength).toDouble()
                }
                // Only the tones that are about lightness move the seed's tone; Vibrant and Pastel
                // never did here, and the schemes they feed were tuned without it.
                if (modifier.movesSchemeTone) {
                    tone = tone.coerceIn(toneForHslLightness(modifier.lightnessMin),
                            toneForHslLightness(modifier.lightnessMax))
                }
            }
            return Seed(hue, chroma, tone)
        }

        private fun obtain(
                variant: SchemeVariant,
                hue: Double,
                chroma: Double,
                tone: Double,
                pair: Seed?,
                fixedChromaScale: Double = 1.0
        ): AlbumColorScheme {
            val key = Key(
                    variant,
                    (ColorMath.sanitizeDegreesDouble(hue) * 10).roundToInt(),
                    (chroma * 10).roundToInt(),
                    (tone * 10).roundToInt(),
                    pair?.let { (it.hue * 10).roundToInt() } ?: -1,
                    pair?.let { (it.chroma * 10).roundToInt() } ?: -1,
                    pair?.let { (it.tone * 10).roundToInt() } ?: -1,
                    (fixedChromaScale * 100).roundToInt())
            synchronized(cache) { cache[key]?.let { return it } }
            val built = AlbumColorScheme(variant, hue, chroma, tone, pair, fixedChromaScale)
            synchronized(cache) {
                cache[key]?.let { return it }
                cache[key] = built
            }
            return built
        }

        /**
         * The tone an HSL lightness stands for: the L* of a grey at that lightness.
         *
         * The existing surface transforms are written in HSL lightness - 0.22 for a dark panel,
         * 0.62 as the text floor - and those numbers were tuned by eye. Reading each as "the
         * lightness of a grey at that value" keeps every surface exactly as light as it was
         * designed to be, while making it equally light on every hue, which HSL lightness is not.
         */
        fun toneForHslLightness(lightness: Float): Double =
                ColorMath.lstarFromY(ColorMath.linearizedUnit(lightness.coerceIn(0f, 1f).toDouble()))

        /** VIBRANT and PASTEL scale chroma by the factors the HSL modifier scales saturation by. */
        const val VIBRANT_CHROMA_SCALE = 1.45
        const val PASTEL_CHROMA_SCALE = 0.55
    }
}

/**
 * Remembers which palette of which [AlbumColorScheme] a colour came from.
 *
 * The rest of the app was written before this scheme existed: about a hundred call sites take an
 * accent and pass it through one of a handful of shared transforms ([PaletteTransforms
 * ][com.svartifoss.snfell.common.PaletteTransforms] and the text lift) that set an HSL lightness
 * and clamp an HSL saturation. Those are exactly the operations that broke covers - HSL saturation
 * floors give a grey a hue (red at 0 degrees, blue for a cool grey), and HSL saturation reads near
 * 1.0 on every pastel, so darkening one produces a loud colour. Threading the scheme through all
 * of those call sites would touch every face and both apps.
 *
 * Instead, each colour the scheme produces is recorded here, and the shared transforms look their
 * input up first: a colour that came from a scheme is answered *from that scheme* - the same
 * palette at the tone the transform asked for, chroma untouched - and everything else takes the
 * HSL path exactly as before. So every surface follows the Material You treatment without knowing
 * it exists, and no other treatment changes by a single pixel.
 *
 * Keyed by RGB with alpha dropped, so a colour that has been given an alpha on its way through a
 * face is still recognised. Bounded and least-recently-used; an entry that falls out simply
 * takes the HSL path until the scheme produces it again, which it does on every accent change.
 */
object SchemeProvenance {

    /** A recorded colour's origin, and the means to ask that origin for a different tone. */
    class Source internal constructor(
            val scheme: AlbumColorScheme,
            val role: AlbumColorScheme.Role
    ) {
        val palette: TonalPalette get() = scheme.palette(role)

        /** This colour's palette at [tone] (recorded too, so a chain of transforms stays honest). */
        fun atTone(tone: Double): Int = scheme.color(role, tone)

        /** Another palette of the same scheme at [tone]. */
        fun sibling(role: AlbumColorScheme.Role, tone: Double): Int = scheme.color(role, tone)
    }

    private const val CAPACITY = 512

    private val sources = object : LinkedHashMap<Int, Source>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, Source>?): Boolean =
                size > CAPACITY
    }

    /** Records [color] as [role] of [scheme] and returns it unchanged. */
    fun register(color: Int, scheme: AlbumColorScheme, role: AlbumColorScheme.Role): Int {
        val key = color and 0xFFFFFF
        synchronized(sources) {
            val existing = sources[key]
            if (existing == null || existing.scheme !== scheme || existing.role != role) {
                sources[key] = Source(scheme, role)
            }
        }
        return color
    }

    /** Where [color] came from, or null for a colour no scheme produced. */
    fun sourceOf(color: Int): Source? = synchronized(sources) { sources[color and 0xFFFFFF] }

    /** The tone [color] sits at - its own L*, whatever produced it. */
    fun toneOf(color: Int): Double = ColorMath.lstarFromArgb(color)

    /**
     * The cover colour [color] stands for: the seed of the scheme that produced it, at the seed's
     * own tone, or [color] itself when no scheme did.
     *
     * For a face that reads its accent as a stand-in for how light the artwork is (Note picks its
     * title's ink that way): a Material scheme puts every accent at the same tone whatever the
     * cover, so the accent stops saying anything about the cover's lightness - but the seed came
     * out of the cover, and still does.
     */
    fun coverColorOf(color: Int): Int = sourceOf(color)?.scheme?.sourceColor ?: color

    /** Test hook: forget everything, so one test's colours cannot answer for another's. */
    internal fun clear() = synchronized(sources) { sources.clear() }
}
