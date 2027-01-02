package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.color.BackdropBand
import com.svartifoss.snfell.common.color.ColorMath
import com.svartifoss.snfell.common.color.Hct
import com.svartifoss.snfell.common.color.HctSolver
import com.svartifoss.snfell.common.color.Legibility
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * The surface of a list's pill at rest, for every style that has no colour of its own to give it.
 *
 * It was one grey, the same over leather, sand or a pale cover, so the pills were the one part of a
 * window the theme did not reach. It takes the theme's colour now and stands one step off the
 * ground it lies on: a brown pill on brown leather, a cream one on a cream cover. A theme with no
 * colour, from a grey cover, still gets a grey.
 *
 * This is the only place that colour is worked out. The queue, the menu and its lists, the faces
 * and the phone's miniature all get it through [QueueRowSkins].
 */
object RowSurface {

    /** As much of the theme's colour as a surface takes: more shouts beside the row in use. */
    private const val MOST_CHROMA = 26.0
    private const val MOST_CHROMA_ON_LIGHT = 16.0

    /** Below this a colour is a grey with a cast, which on a surface reads as dirt. */
    private const val LEAST_CHROMA = 5.0

    /** How much higher the rows of a stacked style stand than the plain pill, in tone. */
    const val RAISED = 4.0

    /** The tone of a list painted in light surfaces whatever the ground. */
    private const val LIGHT_TONE = 93.0

    /** How far a pill stands off its ground, in tone. */
    private const val STEP = 10.0

    /** A pill on black: where Material puts a container. */
    private const val LOWEST_TONE = 17.0

    /** The lightest a pill with white text gets, and the darkest one with black. */
    private const val LIGHTEST_UNDER_WHITE = 34.0
    private const val DARKEST_UNDER_BLACK = 74.0

    /** A little of the ground comes through, its grain with it. */
    private const val ALPHA = 0xE0

    /** And more of it through the quick panel's glass. */
    private const val GLASS_ALPHA = 0xB3

    /** What is chosen among light surfaces: the tone Material gives its dark container, how far it
     *  stays off a ground that is nearly as dark, and the lightest it may get for that. */
    private const val CHOSEN_TONE = 30.0
    private const val CHOSEN_STEP = 14.0
    private const val LIGHTEST_CHOSEN = 44.0
    private const val LIGHTEST_BESIDE = 48.0
    private const val MOST_CHROMA_CHOSEN = 48.0

    /**
     * The pill for the theme's [accent] on [ground]. [lift] moves it further from the ground, for a
     * style whose rows stand higher or have two tones.
     */
    fun resting(accent: Int, ground: BackdropBand = WindowColors.BLACK_GROUND, lift: Double = 0.0): Int {
        val groundTone = ColorMath.lstarFromY(ground.mean.coerceIn(0f, 1f) * 100.0)
        val light = isLight(ground)
        val tone = if (light) {
            // Darker than the ground, unless that would leave the light.
            val under = groundTone - STEP - lift
            if (under >= DARKEST_UNDER_BLACK) under else min(97.0, max(groundTone + STEP, DARKEST_UNDER_BLACK) + lift)
        } else {
            val over = max(groundTone + STEP, LOWEST_TONE) + lift
            if (over <= LIGHTEST_UNDER_WHITE) over else max(4.0, groundTone - STEP - lift)
                    .coerceAtMost(LIGHTEST_UNDER_WHITE)
        }
        return (tinted(accent, tone, light) and 0x00FFFFFF) or (ALPHA shl 24)
    }

    /** The row of a style that is light on any ground. */
    fun light(accent: Int): Int = tinted(accent, LIGHT_TONE, light = true)

    /** What the quick panel's rows and slots are filled with, in the styles without a colour of
     *  their own: Material, Slab and the glass every other one falls back to. */
    fun ofPanel(style: String, accent: Int, ground: BackdropBand): Int = when (style) {
        "material" -> resting(accent, ground, RAISED)
        "slab" -> resting(accent, ground)
        else -> (resting(accent, ground) and 0x00FFFFFF) or (GLASS_ALPHA shl 24)
    }

    /**
     * What a style draws on the ground itself, an outline, a film or a marker, in the [color] it has
     * on a dark one. On a light [ground] white turns black and a colour goes as deep as it has to,
     * with as much of the ground through it as before.
     */
    fun mark(color: Int, ground: BackdropBand): Int =
            if (!isLight(ground)) color
            else (WindowColors.onGround(color, ground, Legibility.GLYPH) and 0x00FFFFFF) or
                    (color and OPAQUE)

    /** A button that is on, beside others filled with [resting]: dark among light ones, and the
     *  theme's [accent] among dark ones. Either way it is the odd one out. */
    fun active(accent: Int, resting: Int, ground: BackdropBand): Int =
            if (isLight(WindowColors.groundUnder(QueueRowFill.Solid(resting), ground))) {
                chosen(accent, ground)
            } else {
                accent
            }

    /**
     * The surface of what is chosen: a dark container in the theme's colour, for white text and
     * glyphs. It keeps its distance from [ground], which can be nearly as dark as it is, and from
     * the tone of what is not chosen beside it ([beside]), as far as white can still be read.
     */
    fun chosen(accent: Int, ground: BackdropBand, beside: Double? = null): Int {
        val color = Hct.fromInt(accent or OPAQUE)
        val chroma = if (color.chroma < LEAST_CHROMA) 0.0 else min(color.chroma, MOST_CHROMA_CHOSEN)
        val groundTone = ColorMath.lstarFromY(ground.mean.coerceIn(0f, 1f) * 100.0)
        val over = max(CHOSEN_TONE, groundTone + CHOSEN_STEP)
        var tone = if (over <= LIGHTEST_CHOSEN) over else min(CHOSEN_TONE, groundTone - CHOSEN_STEP)
        if (beside != null && abs(tone - beside) < CHOSEN_STEP) {
            tone = max(tone, min(beside + CHOSEN_STEP, LIGHTEST_BESIDE))
        }
        return HctSolver.solveToInt(color.hue, chroma, tone)
    }

    /** The theme's colour as an opaque surface of its own, light or dark whatever the ground. */
    fun tinted(accent: Int, tone: Double, light: Boolean): Int {
        val color = Hct.fromInt(accent or OPAQUE)
        val chroma = if (color.chroma < LEAST_CHROMA) 0.0
                else min(color.chroma, if (light) MOST_CHROMA_ON_LIGHT else MOST_CHROMA)
        return HctSolver.solveToInt(color.hue, chroma, tone)
    }

    /** Whether text on [ground] is black, and its pills therefore light. */
    fun isLight(ground: BackdropBand): Boolean = Legibility.inkOver(ground) == Legibility.BLACK

    private const val OPAQUE = 0xFF000000.toInt()
}
