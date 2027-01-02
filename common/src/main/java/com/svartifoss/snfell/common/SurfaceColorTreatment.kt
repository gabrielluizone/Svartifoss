package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.color.SchemeVariant

/**
 * Color-treatment vocabulary shared by the phone preview and the watch renderer.
 *
 * Component-specific controls can inherit the face-wide treatment or override it. The parser
 * deliberately understands the previous Colors-page values so a watch can render a setting sent
 * by an older phone before that phone has had a chance to run its migration.
 *
 * Two engines sit behind these values, and which one a treatment uses is [materialVariant]:
 *
 *  - **The Material engine** - [MATERIAL_YOU], Android's other styles ([VIVID], [TRUE_COLOR],
 *    [SUBTLE]) and the five harmonies ([COMPLEMENTARY]..[DUOTONE]). One seed from the
 *    cover, chosen the way Android chooses it, tonal palettes in HCT, every role at a fixed tone
 *    ([com.svartifoss.snfell.common.color.AlbumColorScheme]). The same element is equally light on
 *    every album and a grey cover stays grey; the treatments differ in which hues they pick and how
 *    colourful they let them be ([TRUE_COLOR] keeps the cover's own tone, [VIVID] reads a deeper
 *    one where more colour fits). The harmonies used
 *    to be HSL rotations, which is what made them look loud on one cover and murky on the next;
 *    their names and ideas are unchanged.
 *  - **The classic engine** - [EXPRESSIVE] (shown as "Album palette") and [DESATURATED] ("Soft album
 *    color"). The cover's own Palette swatches as found, or softened, moved around in HSL. This is
 *    the app's original look, kept exactly as it was, including the quirk that a colourless cover
 *    is given a colour (see [ColorHarmony.promoteNeutralAccent]). Expressive is the default.
 *    [BACKDROP] ("Backdrop color") is the third classic treatment: the same swatches, led by the
 *    colour of the cover's background rather than by its most striking colour, and [HIGHLIGHT]
 *    ("Highlight color") is its counterpart, led by the most colourful part of the cover.
 *
 * [NORMAL] is neither: one colour the user picked. An older watch that receives a value it does not
 * know parses it as the [fromPreference] default (Expressive for the face-wide setting), the
 * closest album-derived look - so a mixed-version pair degrades instead of failing.
 */
enum class SurfaceColorTreatment {
    FOLLOW,
    NORMAL,
    DESATURATED,
    EXPRESSIVE,
    COMPLEMENTARY,
    TRIADIC,
    ANALOGOUS,
    MONOCHROME,
    DUOTONE,

    /**
     * The colours Android's media player would give this cover: Material's Content scheme built
     * from the seed Android would pick, every role at a fixed tone. A grey cover stays grey and
     * the same element is equally light on every album. Stored as `material_you`.
     */
    MATERIAL_YOU,

    /** Material's Vibrant - the cover's hue at the most colour each tone can hold. Stored as
     *  `vivid`. */
    VIVID,

    /** Material's Fidelity - the cover's own colour at its own depth, kept legible. Stored as
     *  `true_color`. */
    TRUE_COLOR,

    /** Material's Neutral - almost grey, with a hint of the cover's hue. Stored as `subtle` (the
     *  value `neutral` is an old alias of [NORMAL], so it cannot be reused). */
    SUBTLE,

    /**
     * The colour of the cover's background ([selectBackdropColour]: the visible colour that covers
     * the most of it, however faint) leads, brought up to a clear colour the way the classic engine
     * brings up any near-grey ([ColorHarmony.promoteNeutralAccent]); the cover's own colours
     * follow. Stored as `backdrop`.
     *
     * It is what the watch showed by chance on Sukkubys' *Promise*: a dark grey-green background
     * behind pale olive figures, where Album palette's choice between the two was a near tie and
     * the wrist landed on the background, as a lively mint. Here it is a choice instead of a tie.
     */
    BACKDROP,

    /**
     * The most colourful part of the cover ([selectHighlightColour]: the visible colour with the
     * widest spread between its channels, as long as it is more than a speck) leads, brought up
     * the same way; the cover's own colours follow. Stored as `highlight`.
     *
     * [BACKDROP]'s counterpart, asked for on the same cover: where that one always takes the
     * grey-green room of Sukkubys' *Promise*, this one always takes the pale olive of its figures.
     */
    HIGHLIGHT;

    /** True for one colour that the user picked. What is drawn over the cover in it is never given
     *  another one to be read: see [CoverInk.picked]. */
    val isPicked: Boolean
        get() = this == NORMAL

    /** True when this treatment builds its palette from the album art rather than a fixed color. */
    val isAlbumDerived: Boolean
        get() = this != NORMAL && this != FOLLOW

    /**
     * The Material scheme this treatment is drawn with, or null for the classic engine (and for
     * Normal and Follow) - see the class doc.
     */
    val materialVariant: SchemeVariant?
        get() = when (this) {
            MATERIAL_YOU -> SchemeVariant.CONTENT
            VIVID -> SchemeVariant.VIBRANT
            TRUE_COLOR -> SchemeVariant.FIDELITY
            SUBTLE -> SchemeVariant.NEUTRAL
            COMPLEMENTARY -> SchemeVariant.COMPLEMENTARY
            TRIADIC -> SchemeVariant.TRIADIC
            ANALOGOUS -> SchemeVariant.ANALOGOUS
            MONOCHROME -> SchemeVariant.MONOCHROME
            DUOTONE -> SchemeVariant.DUOTONE
            FOLLOW, NORMAL, DESATURATED, EXPRESSIVE, BACKDROP, HIGHLIGHT -> null
        }

    fun resolveAgainst(global: SurfaceColorTreatment): SurfaceColorTreatment =
            if (this == FOLLOW) global.takeUnless { it == FOLLOW } ?: EXPRESSIVE else this

    companion object {
        /** The stored value of [MATERIAL_YOU]. */
        const val MATERIAL_YOU_VALUE = "material_you"

        /** The stored values of Android's other Material styles. */
        const val VIVID_VALUE = "vivid"
        const val TRUE_COLOR_VALUE = "true_color"
        const val SUBTLE_VALUE = "subtle"

        /** The stored value of [BACKDROP]. */
        const val BACKDROP_VALUE = "backdrop"

        /** The stored value of [HIGHLIGHT]. */
        const val HIGHLIGHT_VALUE = "highlight"

        /**
         * Whether any of [values] - the stored face-wide and per-element treatment settings -
         * selects a treatment drawn by the Material engine, and so reads the cover's Material seed.
         * The seed costs a quantization pass of its own, so extraction only runs it when something
         * on screen will read it. A per-element "follow" adds nothing: the face-wide value, which
         * is in the list too, answers for it.
         */
        fun needsMaterialSeed(values: Iterable<String?>): Boolean =
                values.any { fromPreference(it?.trim()).materialVariant != null }

        fun fromPreference(
                value: String?,
                legacyDesaturated: Boolean = false,
                default: SurfaceColorTreatment = FOLLOW
        ): SurfaceColorTreatment = when (value) {
            "follow" -> FOLLOW
            "normal", "neutral", "custom" -> NORMAL
            "desaturated" -> DESATURATED
            "expressive" -> EXPRESSIVE
            "complementary" -> COMPLEMENTARY
            "triadic" -> TRIADIC
            "analogous" -> ANALOGOUS
            "monochrome" -> MONOCHROME
            "duotone" -> DUOTONE
            MATERIAL_YOU_VALUE -> MATERIAL_YOU
            VIVID_VALUE -> VIVID
            TRUE_COLOR_VALUE -> TRUE_COLOR
            SUBTLE_VALUE -> SUBTLE
            BACKDROP_VALUE -> BACKDROP
            HIGHLIGHT_VALUE -> HIGHLIGHT
            "album" -> if (legacyDesaturated) DESATURATED else EXPRESSIVE
            else -> default
        }
    }
}
