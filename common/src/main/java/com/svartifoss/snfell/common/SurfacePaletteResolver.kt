package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.color.AlbumColorScheme
import com.svartifoss.snfell.common.color.SchemeVariant

/**
 * The single place a [SurfaceColorTreatment] plus a [ColorModifier] turn into the three colours a
 * surface actually paints with.
 *
 * Before the harmony treatments existed, the watch's `MainActivity.resolveSurfacePalette` and the
 * phone's `WatchPreviewView` each had their own `when` over the treatment enum - two short blocks
 * that happened to agree. Adding five more cases to both is precisely the drift this module exists
 * to prevent (the same argument [PaletteTransforms] records), so both sides now call [derive] and
 * keep only their own plumbing: reading preferences, and painting the result.
 *
 * [derive] has two paths, one per engine ([SurfaceColorTreatment.materialVariant]): the Material
 * one hands the seed to [AlbumColorScheme] and is pure; the classic one works on the Palette
 * swatches in HSL and goes through androidx ColorUtils.
 */
object SurfacePaletteResolver {

    /**
     * @param treatment the treatment already resolved against the face-wide policy - [derive]
     *   never sees [SurfaceColorTreatment.FOLLOW] from a correct caller, and treats it as
     *   [SurfaceColorTreatment.EXPRESSIVE] if it does.
     * @param rawPrimary the album accent as extracted, before any softening.
     * @param rawSecondary companion swatch; for [SurfaceColorTreatment.DUOTONE] this is the second
     *   real artwork colour, so passing a synthesized value there would defeat the treatment.
     * @param fixedColor the user's Normal colour, already resolved through its fallback chain.
     * @param hueShiftDegrees turns the whole derived palette around the hue wheel, *including the
     *   primary*, so a harmony keeps its internal angles - on the Material engine by turning the
     *   seed in CAM16 before the scheme is built, on the classic engine by turning each slot in
     *   HSL. Skipped for [SurfaceColorTreatment.NORMAL]: that colour is one the user picked by
     *   hand, so rotating it would silently render a different colour than the one shown in the
     *   picker.
     * @param multiColor whether the surface gets a palette at all. When false every slot is the
     *   primary, so the screen paints one colour - the album's own under an album-derived
     *   treatment, the picked one under [SurfaceColorTreatment.NORMAL]. Applied *last*, after the
     *   treatment, the hue shift and the modifier, so it collapses whatever those produced rather
     *   than bypassing them: the primary a harmony arrives at is still that harmony's primary, and
     *   turning the palette off does not silently change the main colour as well as removing the
     *   companions. Historical key name (`wear_normal_color_multi`) - it began as a Normal-only
     *   switch, kept so existing values and backups migrate losslessly.
     * @param materialSeed the cover's Material seed ([com.svartifoss.snfell.common.color.MaterialSeed]),
     *   read only by the treatments the Material engine draws
     *   ([SurfaceColorTreatment.materialVariant]). Null when nothing extracted one - no cover, a
     *   caller that has not been taught to, or an album accent source of "most vibrant", which
     *   asks for Palette's vibrant swatch instead of Android's choice - in which case [rawPrimary]
     *   stands in: a different choice of colour, but still a Material scheme with every role at
     *   its tone and a grey left grey. [rawSecondary] and [rawTertiary] are also the candidates a
     *   duotone picks its second colour from.
     * @param backdrop the colour of the cover's background ([selectBackdropColour]), read only by
     *   [SurfaceColorTreatment.BACKDROP]. Null when the cover has no visible colour or the caller
     *   has none, in which case that treatment leads with [rawPrimary] like Album palette.
     * @param highlight the most colourful part of the cover ([selectHighlightColour]), read only by
     *   [SurfaceColorTreatment.HIGHLIGHT], with the same fallback.
     */
    fun derive(
            treatment: SurfaceColorTreatment,
            modifier: ColorModifier,
            rawPrimary: Int,
            rawSecondary: Int,
            rawTertiary: Int,
            fixedColor: Int,
            hueShiftDegrees: Float = 0f,
            multiColor: Boolean = true,
            materialSeed: Int? = null,
            backdrop: Int? = null,
            highlight: Int? = null
    ): ColorHarmony.Triad {
        // First, and before the neutral promotion below, because promotion is precisely what the
        // Material engine refuses: it is the step that gives a grey cover a hue. Everything here
        // is CAM16/HCT and pure, so this branch is the part of derive a JVM test can run.
        treatment.materialVariant?.let { variant ->
            val scheme = AlbumColorScheme.forVariant(
                    variant,
                    materialSeed ?: rawPrimary,
                    hueShiftDegrees,
                    modifier,
                    pairCandidates = if (variant == SchemeVariant.DUOTONE) {
                        intArrayOf(rawPrimary, rawSecondary, rawTertiary)
                    } else {
                        null
                    })
            return flatten(
                    ColorHarmony.Triad(scheme.primary, scheme.secondary, scheme.tertiary),
                    multiColor)
        }

        // Promoted before anything reads them, and this is the only place it happens. A cover with
        // no colour hands every downstream transform an undefined hue, which each of them then
        // clamps to a saturation of its own choosing - the artist line got none, the quick panel a
        // third, the buttons more, the palette dots more again. Giving the accent a real value here
        // is what makes the rest of the pipeline agree, because every one of those floors then has
        // nothing left to do. See ColorHarmony.promotedNeutralSaturation.
        //
        // Note the NORMAL branch below reads `fixedColor`, not these: a hand-picked colour is never
        // promoted, because there is nothing undefined about it.
        val rawPrimary = ColorHarmony.promoteNeutralAccent(rawPrimary)
        val rawSecondary = ColorHarmony.promoteNeutralAccent(rawSecondary)
        val rawTertiary = ColorHarmony.promoteNeutralAccent(rawTertiary)

        val base = when (treatment) {
            SurfaceColorTreatment.NORMAL -> if (multiColor) {
                ColorHarmony.Triad(
                        fixedColor,
                        PaletteTransforms.sameHueTone(fixedColor, .42f),
                        PaletteTransforms.sameHueTone(fixedColor, .68f))
            } else {
                ColorHarmony.Triad(fixedColor, fixedColor, fixedColor)
            }

            SurfaceColorTreatment.DESATURATED -> ColorHarmony.Triad(
                    PaletteTransforms.softenedAlbumAccent(rawPrimary),
                    PaletteTransforms.softenedAlbumAccent(rawSecondary),
                    PaletteTransforms.softenedAlbumAccent(rawTertiary))

            SurfaceColorTreatment.EXPRESSIVE,
            SurfaceColorTreatment.FOLLOW ->
                ColorHarmony.Triad(rawPrimary, rawSecondary, rawTertiary)

            SurfaceColorTreatment.BACKDROP,
            SurfaceColorTreatment.HIGHLIGHT -> {
                val chosen = if (treatment == SurfaceColorTreatment.BACKDROP) backdrop else highlight
                val lead = chosen?.let(ColorHarmony::promoteNeutralAccent) ?: rawPrimary
                val companions = companionsAfter(lead, rawPrimary, rawSecondary, rawTertiary)
                ColorHarmony.Triad(
                        lead,
                        companions.getOrNull(0) ?: PaletteTransforms.sameHueTone(lead, .42f),
                        companions.getOrNull(1) ?: PaletteTransforms.sameHueTone(lead, .68f))
            }

            // The Material engine's treatments are answered above, before promotion; listed so this
            // `when` stays exhaustive.
            SurfaceColorTreatment.COMPLEMENTARY,
            SurfaceColorTreatment.TRIADIC,
            SurfaceColorTreatment.ANALOGOUS,
            SurfaceColorTreatment.MONOCHROME,
            SurfaceColorTreatment.DUOTONE,
            SurfaceColorTreatment.MATERIAL_YOU,
            SurfaceColorTreatment.VIVID,
            SurfaceColorTreatment.TRUE_COLOR,
            SurfaceColorTreatment.SUBTLE ->
                ColorHarmony.Triad(rawPrimary, rawSecondary, rawTertiary)
        }

        // A hand-picked Normal colour is never turned - see the hueShiftDegrees doc.
        val shift = if (treatment.isAlbumDerived) hueShiftDegrees else 0f
        val shifted = if (shift == 0f) base else ColorHarmony.Triad(
                ColorHarmony.hueShifted(base.primary, shift),
                ColorHarmony.hueShifted(base.secondary, shift),
                ColorHarmony.hueShifted(base.tertiary, shift))

        val modified = if (modifier == ColorModifier.NONE) shifted else ColorHarmony.Triad(
                modifier.apply(shifted.primary),
                modifier.apply(shifted.secondary),
                modifier.apply(shifted.tertiary))

        // Last, deliberately - see the multiColor doc.
        return flatten(modified, multiColor)
    }

    /**
     * The colours that follow a chosen [lead] under [SurfaceColorTreatment.BACKDROP] and
     * [SurfaceColorTreatment.HIGHLIGHT]:
     * the cover's own three in their order, without the one that is already leading. Pure, so a
     * JVM test can pin it; the caller fills a missing slot with a tone of [lead].
     */
    fun companionsAfter(lead: Int, primary: Int, secondary: Int, tertiary: Int): List<Int> =
            listOf(primary, secondary, tertiary).distinct().filter { it != lead }

    /**
     * Drops a triad to its primary when the user has turned the palette off.
     *
     * Split out as a pure function over an already-derived triad so it can be pinned by a JVM test:
     * [derive] itself goes through androidx ColorUtils and is therefore untestable off-device (the
     * constraint `ColorHarmonyTest` documents), while *this* decision - collapse to the primary,
     * never to a companion, and only when asked - is the part that can go quietly wrong.
     *
     * Note it makes the harmony treatments collapse into each other. That is correct: with no
     * companion slots there is nothing left for a harmony to be, and one colour is what was asked
     * for.
     */
    fun flatten(triad: ColorHarmony.Triad, multiColor: Boolean): ColorHarmony.Triad =
            if (multiColor) triad
            else ColorHarmony.Triad(triad.primary, triad.primary, triad.primary)
}
