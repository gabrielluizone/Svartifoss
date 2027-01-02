package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.color.BackdropBand
import com.svartifoss.snfell.common.color.ColorMath
import com.svartifoss.snfell.common.color.Contrast
import com.svartifoss.snfell.common.color.Legibility
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The colours of a watch window that is neither the player nor one of its panels: the actions menu
 * and its lists, the face picker, "How to use", the pinch calibration.
 *
 * Such a window wears the queue's rows ([QueueRowSkins]) on the theme's own ground. This holds the
 * two things the queue has no answer for: a row that is marked without being the one playing, and
 * ink on a ground that is not the queue's black. Pure, so a JVM test holds every style to it.
 */
object WindowColors {

    /** The ground while nothing else is known: the window's own black. */
    val BLACK_GROUND: BackdropBand = BackdropBand.uniform(0f)

    /**
     * The row in use (the face being worn, the button a screen is about), from the [playing] and
     * [idle] rows of the queue's style.
     *
     * A style that draws its playing row keeps that drawing. Most styles only fill it with the
     * album's colour, though, lifted and saturated ([lit], `PaletteTransforms.surfaceAccent`) so
     * that it shines among tracks. In a window that is a colour nothing else on the screen has: the
     * sage of a watch with no music came out as a bright mint. Here the row takes the theme's
     * [accent] as it is, moved only as far as it needs to stand apart from the rows round it on
     * [ground].
     */
    fun marked(
            playing: QueueRowSkin,
            idle: QueueRowSkin,
            accent: Int,
            lit: Int,
            ground: BackdropBand = BLACK_GROUND
    ): QueueRowSkin {
        // On a light ground the row in use is already the theme's colour, deep instead of shining.
        if (RowSurface.isLight(ground)) return playing
        if (playing.panel != null || playing.fill != QueueRowFill.Solid(lit)) return playing
        val fill = Legibility.over(
                accent or OPAQUE, groundUnder(idle.fill, ground), Legibility.GLYPH)
        return playing.copy(fill = QueueRowFill.Solid(fill), onColor = Legibility.ink(fill))
    }

    /**
     * What is chosen in a list that is a single choice (the audio output in use), from the [playing]
     * and [idle] rows of the queue's style.
     *
     * Nothing plays there, so a style that only fills its playing row gets the quieter surface of a
     * chosen thing instead ([RowSurface.chosen]): a dark pill in the theme's colour. Where it
     * cannot get far enough from the rows at rest, it would be one more of them, and [marked] says it.
     */
    fun chosen(
            playing: QueueRowSkin,
            idle: QueueRowSkin,
            accent: Int,
            lit: Int,
            ground: BackdropBand = BLACK_GROUND
    ): QueueRowSkin {
        if (playing.panel != null || playing.fill != QueueRowFill.Solid(lit)) return playing
        val rest = ColorMath.lstarFromY(groundUnder(idle.fill, ground).mean * 100.0)
        val fill = RowSurface.chosen(accent, ground, rest)
        val own = ColorMath.lstarFromY(Legibility.luminance(fill) * 100.0)
        if (abs(own - rest) < LEAST_STEP) return marked(playing, idle, accent, lit, ground)
        return playing.copy(fill = QueueRowFill.Solid(fill), onColor = Legibility.ink(fill))
    }

    /** A row that is an offer and not one of the list ("Pair new device"): its outline, in the
     *  theme's [accent], over the bare [ground]. */
    fun outlined(accent: Int, ground: BackdropBand = BLACK_GROUND): QueueRowSkin = QueueRowSkin(
            fill = QueueRowFill.Solid(0),
            onColor = Legibility.inkOver(ground),
            border = QueueRowStroke(1.5f, Legibility.over(accent or OPAQUE, ground, Legibility.GLYPH)))

    /**
     * [skin]'s text colour over [ground].
     *
     * A row that lets the ground through was measured over black by [QueueRowSkins], which is where
     * the queue usually is. Over any other ground its ink is measured again; an opaque row's is
     * returned as it was designed.
     */
    fun rowInk(skin: QueueRowSkin, ground: BackdropBand): Int {
        val opaque = when (val fill = skin.fill) {
            is QueueRowFill.Solid -> isOpaque(fill.color)
            is QueueRowFill.Gradient -> fill.colors.all(::isOpaque)
        }
        return if (opaque) skin.onColor
                else Legibility.over(skin.onColor, groundUnder(skin.fill, ground), Legibility.TEXT)
    }

    /**
     * [color] as text straight on [ground], opaque. White gives way to black where the ground is
     * light, instead of stopping at the first grey that can be read; a colour keeps its hue and
     * moves in tone only as far as it has to for [ratio].
     */
    fun onGround(color: Int, ground: BackdropBand, ratio: Double = Legibility.TEXT): Int {
        val solid = color or OPAQUE
        return if (solid == Legibility.WHITE) Legibility.inkOver(ground)
                else Legibility.over(solid, ground, ratio)
    }

    /**
     * A filled control that stands by itself on [ground], in the theme's colour: [lit]
     * (`PaletteTransforms.surfaceAccent`), which shines as the playing row does, or the deep
     * [accent] where the ground is light.
     */
    fun control(accent: Int, lit: Int, ground: BackdropBand): Int = Legibility.over(
            (if (RowSurface.isLight(ground)) accent else lit) or OPAQUE, ground, Legibility.GLYPH)

    /** What is written on a control of [fill]: its own hue, in a tone that can be read there. */
    fun onControl(fill: Int): Int = Legibility.on(
            Legibility.withTone(fill, if (Legibility.prefersDarkInk(fill)) 12.0 else 97.0),
            fill, Legibility.TEXT)

    /**
     * The transparency of a quieter line written in [ink] over [under]: [alpha], or as much more as
     * it takes to be read there. A subtitle at two thirds of white is quiet on black and gone on a
     * mid tone, where white itself has little to spare.
     */
    fun quietAlpha(ink: Int, alpha: Float, under: BackdropBand, ratio: Double = Legibility.TEXT): Float {
        val solid = ink or OPAQUE
        // The part of the ground that the ink has least to stand out from.
        val beside = if (Legibility.luminance(solid) >= under.mean) under.lightest else under.darkest
        var visible = alpha
        while (visible < 1f) {
            val veil = (ink and 0x00FFFFFF) or ((visible * 255f).roundToInt() shl 24)
            val seen = GroundVeil.under(veil, BackdropBand.uniform(beside)).mean
            if (Contrast.ratioOfYs(seen * 100.0, beside * 100.0) >= ratio) return visible
            visible += QUIET_STEP
        }
        return 1f
    }

    /** What is behind the text of a row filled with [fill] that lies on [ground]. */
    fun groundUnder(fill: QueueRowFill, ground: BackdropBand): BackdropBand {
        val stops = when (fill) {
            is QueueRowFill.Solid -> listOf(fill.color)
            is QueueRowFill.Gradient -> fill.colors
        }
        if (stops.isEmpty()) return ground
        val bands = stops.map { GroundVeil.under(it, ground) }
        return BackdropBand(
                bands.map { it.mean }.average().toFloat(),
                bands.minOf { it.darkest },
                bands.maxOf { it.lightest })
    }

    private fun isOpaque(color: Int) = (color ushr 24) == 0xFF

    private const val OPAQUE = 0xFF000000.toInt()
    private const val QUIET_STEP = .05f

    /** The least difference in tone between two rows that are to be told apart at a glance. */
    private const val LEAST_STEP = 9.0
}
