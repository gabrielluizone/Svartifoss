package com.svartifoss.snfell.common.panel

import android.graphics.Path
import android.graphics.RectF
import com.svartifoss.snfell.common.MeterTrack
import com.svartifoss.snfell.common.color.Legibility

/** The theme's colours a panel is drawn with, so a skin follows any cover and colour treatment. */
data class PanelColors(val accent: Int, val secondary: Int, val tertiary: Int) {
    /** [accent] light enough to be seen on the dark surfaces the skins are drawn on. */
    val lit: Int get() = bright(accent)
    val litSecond: Int get() = bright(secondary)
    val litThird: Int get() = bright(tertiary)

    private fun bright(color: Int): Int =
            Legibility.on(color or OPAQUE, Legibility.BLACK, Legibility.GLYPH)

    private companion object {
        const val OPAQUE = 0xFF shl 24
    }
}

/**
 * The look of the panels that come with a layout: the quick panel's rows and buttons, the Up Next
 * pill and the volume meter.
 *
 * A skin only draws surfaces. Sizes and places stay those of the panel, so any of them can be
 * mixed with any layout, font or colour without anything overlapping.
 */
abstract class PanelSkin(val key: String) {
    /**
     * A row, chip or pill filling [r]. [quiet] leaves out the ornaments at its ends, for a plate
     * that has a number across all of it.
     */
    abstract fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean = false)

    /** A round control in the circle that fits [r], [on] while it is switched on. */
    abstract fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors)

    /**
     * The volume along [track], [band] pixels wide, lit up to [level]. ([towardX], [towardY]) is
     * the side of the track that points into the screen.
     */
    abstract fun meter(
            pen: SkinPen, track: MeterTrack, level: Float, band: Float,
            towardX: Float, towardY: Float, colors: PanelColors)

    /** What is behind the text of a row and of an idle button. */
    abstract fun fill(colors: PanelColors): Int

    /** What is behind the glyph of a button that is on. */
    abstract fun onFill(colors: PanelColors): Int

    /** The text and glyph colour on [fill]. */
    open fun ink(colors: PanelColors): Int = Legibility.ink(fill(colors))

    /** The glyph colour on an idle button, where it is not the row's surface. */
    open fun buttonInk(colors: PanelColors): Int = ink(colors)

    /** The glyph colour on [onFill]. */
    open fun onInk(colors: PanelColors): Int = Legibility.ink(onFill(colors))

    /** The plate behind the volume readout. */
    open fun plate(pen: SkinPen, r: RectF, colors: PanelColors) = row(pen, r, colors, true)

    /**
     * Whether the playing row of the queue keeps the ornaments at the ends of [row]. Where they
     * would lie under a long title the row is drawn quiet, and the cover alone says whose it is.
     */
    open val queueOrnaments: Boolean get() = true

    /**
     * What the layout puts on a cover in the queue: [box] is the cover, [outline] its cut,
     * [surface] the row's colour behind it and [playing] marks the current song. It may reach a
     * few dp outside [box], which the row leaves free.
     */
    open fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                        surface: Int, playing: Boolean) = Unit
}

/** Every layout's panel skin, under the layout's own key. */
object PanelSkins {
    val ALL: List<PanelSkin> by lazy {
        listOf(BasaltSkin, SatelliteSkin, MovementSkin, SwellSkin, CassetteSkin, AcousticSkin,
                LunarSkin, DeparturesSkin, CutoutSkin, TunerSkin, CountdownSkin, TicketSkin,
                TransitSkin, SideASkin, WheelSkin, StarsSkin, EncoreSkin, BentoSkin, EightBitSkin,
                KaleidoSkin, CookieSkin)
    }

    private val byKey by lazy { ALL.associateBy { it.key } }

    fun of(value: String?): PanelSkin? = if (value == null) null else byKey[value]
}
