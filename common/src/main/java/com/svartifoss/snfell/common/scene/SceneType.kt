package com.svartifoss.snfell.common.scene

import com.svartifoss.snfell.common.TextCase
import com.svartifoss.snfell.common.TitleTextMode
import com.svartifoss.snfell.common.WatchTypography

/**
 * What somebody chose for a text a scene draws by itself. A drawing has lettering of its own, and
 * whatever is null or 1 here stays as drawn. [SceneFace] gives each layout's designed family, weight
 * and case as the defaults of the settings, so settings nobody touched draw what was approved.
 */
data class SceneType(
        /** A key of the font picker. */
        val family: String? = null,
        val weight: Int? = null,
        val italic: Boolean = false,
        val scale: Float = 1f,
        /** Extra space between the letters, in parts of their size. */
        val trackingEm: Float = 0f,
        val alpha: Float = 1f,
        val case: TextCase? = null,
        /** The axes of Google Sans Flex that were moved for it. */
        val axes: WatchTypography.FlexAxes? = null,
        /** What was chosen to lie around its letters. */
        val effects: LetterEffects? = null,
        /** What was chosen for a text that does not fit, see [com.svartifoss.snfell.common.TitleTextMode]. */
        val mode: String? = null
) {
    /** [designed] in the chosen family and weight, keeping what the drawing says about its shape. */
    fun font(designed: SceneFont): SceneFont = designed.copy(family = family ?: designed.family,
            weight = weight ?: designed.weight, italic = italic || designed.italic, axes = axes)

    /** [designed] in the chosen family at its own weight, for the names and numbers around a text. */
    fun face(designed: SceneFont): SceneFont =
            designed.copy(family = family ?: designed.family, italic = italic || designed.italic, axes = axes)

    /** [designed] with everything chosen. [most] is as large as its place in the drawing lets it be. */
    fun lettering(designed: Lettering, most: Float = MOST): Lettering {
        val size = designed.size * scale.coerceIn(LEAST, most)
        return Lettering(font(designed.font), size,
                designed.tracking * size / designed.size + trackingEm * size, effects)
    }

    /** How many lines this text may take where the drawing gives it [drawn] of them. */
    fun lines(drawn: Int): Int =
            TitleTextMode.wrapLines(mode) ?: if (TitleTextMode.isShrink(mode)) 1 else drawn

    /** The smallest it may become on its way to fitting, where the drawing stops at [drawn]. One that is cut keeps its [size]. */
    fun least(drawn: Float, size: Float): Float =
            if (TitleTextMode.wrapLines(mode) == 1) size else minOf(drawn, size)

    /** How much of the size it is drawn in is left of a text that fills its room, which it cannot outgrow. */
    fun part(least: Float = LEAST, most: Float = 1f): Float = scale.coerceIn(least, most)

    /** [text] in the chosen case, or in the one the drawing has it in. */
    fun said(text: String, drawn: TextCase = TextCase.NORMAL): String = (case ?: drawn).apply(text)

    /** [color] as strong as chosen. */
    fun ink(color: Int): Int = SceneColors.faded(color, (color ushr 24) / 255f * alpha)

    companion object {
        private const val LEAST = .5f
        private const val MOST = 1.25f

        fun of(
                family: String?, spec: WatchTypography.TextSpec,
                axes: WatchTypography.FlexAxes = WatchTypography.IDENTITY_FLEX_AXES,
                effects: LetterEffects? = null, mode: String? = null
        ) = SceneType(family ?: AppSceneFonts.GOOGLE_SANS, spec.weight, spec.italic, spec.scale, spec.trackingEm,
                spec.alpha, spec.case, LetterEffects.axesOf(family, axes), effects, mode)
    }
}

/** [SceneType] for each of the four texts. */
data class SceneTypes(
        val title: SceneType = SceneType(),
        val artist: SceneType = SceneType(),
        val time: SceneType = SceneType(),
        val clock: SceneType = SceneType(),
        val countdownArtistPosition: String = "right",
        val countdownTitlePosition: String = "left"
)
