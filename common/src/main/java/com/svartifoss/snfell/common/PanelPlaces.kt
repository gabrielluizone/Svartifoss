package com.svartifoss.snfell.common

import kotlin.math.min

/** A place on the glass, in dp from the middle of the screen: right and down are positive. */
data class PanelPlace(val x: Float, val y: Float) {
    fun mirrored() = PanelPlace(-x, y)

    companion object {
        val MIDDLE = PanelPlace(0f, 0f)
    }
}

/**
 * Where the volume panel keeps what goes with its meter: the louder and quieter glyphs and the
 * percentage.
 *
 * The panel is drawn twice, by the overlay the crown opens and by the volume screen, and each used
 * to place these by itself. The screen knew three of the eighteen layouts, so in the others its
 * number lay across the meter and its buttons stood where the overlay has none. Pure, in dp, by the
 * stored value of the layout.
 */
object VolumePanelPlaces {

    /** The side of one glyph. */
    const val GLYPH_DP = 24f

    /** From the glass to a glyph's middle: above and below, at the sides, and beside an upright
     *  meter, where the glass is already curving away. */
    private const val POLE_DP = 24f
    private const val SIDE_DP = 20f
    private const val CORNER_DP = 36f

    /** How far the flat meters push their glyphs, level with the bar or clear of it. */
    private const val METER_TOP_DP = -42f
    private const val METER_BOTTOM_DP = 42f
    private const val METER_DP = 29f

    /**
     * The middle of the glyph that means louder.
     *
     * [centered] is the meter of the faces with a transport row, which is drawn as a group round the
     * middle of the screen (see [MeterShape.METER_STEP_X]) and not across it.
     */
    fun louder(layout: String, centered: Boolean, width: Float, height: Float): PanelPlace {
        val size = min(width, height)
        val halfWidth = width / 2f
        val halfHeight = height / 2f
        return when (layout) {
            "vertical_left" -> PanelPlace(CORNER_DP - halfWidth, CORNER_DP - halfHeight)
            "vertical_right" -> PanelPlace(halfWidth - CORNER_DP, CORNER_DP - halfHeight)
            "meter" -> if (centered) {
                PanelPlace(size * MeterShape.METER_STEP_X, size * MeterShape.METER_STEP_Y)
            } else {
                PanelPlace(halfWidth - SIDE_DP, METER_DP)
            }
            "meter_top" -> PanelPlace(halfWidth - SIDE_DP, METER_TOP_DP)
            "meter_bottom" -> PanelPlace(halfWidth - SIDE_DP, METER_BOTTOM_DP)
            "edge_top", "edge_bottom", "basalt" -> PanelPlace(halfWidth - SIDE_DP, 0f)
            else -> PanelPlace(0f, POLE_DP - halfHeight)
        }
    }

    /** The middle of the glyph that means quieter: across from [louder] on the panel's own axis. */
    fun quieter(layout: String, centered: Boolean, width: Float, height: Float): PanelPlace {
        val louder = louder(layout, centered, width, height)
        return if (sideways(layout)) louder.mirrored() else PanelPlace(louder.x, -louder.y)
    }

    /** Whether the panel fills from left to right, and so asks for its pair at the sides. */
    fun sideways(layout: String): Boolean = layout in
            setOf("meter", "meter_top", "meter_bottom", "edge_top", "edge_bottom", "basalt")

    /** The middle of the percentage, which steps aside for a meter that stands where it would. */
    fun readout(layout: String, centered: Boolean, width: Float, height: Float): PanelPlace =
            when (layout) {
                "meter" -> PanelPlace(0f, if (centered) {
                    min(width, height) * MeterShape.METER_READOUT_Y
                } else {
                    -16f
                })
                "meter_top" -> PanelPlace(0f, 18f)
                "meter_bottom" -> PanelPlace(0f, -18f)
                "basalt" -> PanelPlace(0f, MeterShape.BASALT_READOUT_SHIFT_Y_DP)
                "pillar" -> PanelPlace(MeterShape.PILLAR_READOUT_SHIFT_X_DP, 0f)
                else -> PanelPlace.MIDDLE
            }
}

/**
 * Where the seek panel keeps the time, and the progress screen its own controls round it.
 *
 * [readoutY] and [edgeStroke] are the overlay's, which the screen did not follow: its time lay
 * across every meter that is not the edge ring. The places of the six skips and the speed belong to
 * the screen alone. They used to be two columns whatever the meter, and six of the layouts drew
 * their bar under the buttons.
 */
object SeekPanelPlaces {

    /** The side of a skip button's room: the ten seconds in the middle size, the others smaller. */
    const val STEP_DP = 36f
    const val MAIN_STEP_DP = 48f

    /** The speed's pill, at its widest ("1.25x"), and how far above the time it stands. */
    const val SPEED_WIDTH_DP = 40f
    const val SPEED_HEIGHT_DP = 20f
    private const val SPEED_RISE = .20f

    /** The same over a layout's plate, which is taller than the plain time. */
    private const val SPEED_RISE_OVER_PLATE = .225f

    /** The watch the places are written for; any other scales them with its glass. */
    private const val REFERENCE_DP = 192f

    /** How far the time gives way to the meter, in dp from the middle. */
    fun readoutY(layout: String): Float = when (layout) {
        "timeline", "segments", "timeline_bottom", "segments_bottom", "wave_timeline" -> -18f
        "timeline_top", "segments_top" -> 20f
        "dial" -> -42f
        else -> 0f
    }

    /** The weight of the edge ring while it is the panel's meter. */
    fun edgeStroke(layout: String): Float = when (layout) {
        "edge_thin" -> .5f
        "edge_thick" -> 1.8f
        else -> 1f
    }

    /** The three skips of one direction. */
    data class Steps(val five: PanelPlace, val ten: PanelPlace, val thirty: PanelPlace) {
        val all: List<PanelPlace> get() = listOf(five, ten, thirty)

        fun mirrored() = Steps(five.mirrored(), ten.mirrored(), thirty.mirrored())
    }

    data class Controls(val back: Steps, val forward: Steps, val speed: PanelPlace)

    /** The controls round [layout]'s meter on a glass [diameter] wide. [plated] is the time on a
     *  layout's own plate. */
    fun controls(layout: String, diameter: Float, plated: Boolean = false): Controls {
        val scale = diameter / REFERENCE_DP
        fun at(x: Float, y: Float) = PanelPlace(x * scale, y * scale)
        val rise = diameter * if (plated) SPEED_RISE_OVER_PLATE else SPEED_RISE
        val overTime = PanelPlace(0f, readoutY(layout) - rise)

        fun pairs(five: PanelPlace, ten: PanelPlace, thirty: PanelPlace, speed: PanelPlace = overTime) =
                Steps(five, ten, thirty).let { Controls(it.mirrored(), it, speed) }

        return when (layout) {
            "timeline", "segments", "wave_timeline" ->
                pairs(at(52f, -50f), at(64f, -8f), at(44f, 56f))
            "timeline_bottom", "segments_bottom" ->
                pairs(at(52f, -48f), at(64f, -4f), at(21f, 70f))
            "timeline_top", "segments_top" ->
                pairs(at(21f, -70f), at(64f, 4f), at(52f, 48f))
            "twin" -> pairs(at(42f, -60f), at(66f, 0f), at(42f, 60f), at(0f, -62f))
            // The bars take the middle, so the sides have room for a small one only.
            "center_stack" -> pairs(at(72f, 0f), at(26f, 62f), at(22f, -70f))
            // The speed has the open middle of the dial.
            "dial" -> pairs(at(58f, -44f), at(68f, 4f), at(56f, 48f), PanelPlace(0f, 22f))
            // One side is the meter's. The others are pairs, and the ten seconds go up and down like
            // the meter they stand across from.
            "vertical_left", "vertical_right" -> {
                val side = if (layout == "vertical_left") 60f else -60f
                Controls(
                        Steps(at(-21f, -70f), at(side, 26f), at(-21f, 70f)),
                        Steps(at(21f, -70f), at(side, -26f), at(21f, 70f)),
                        overTime)
            }
            else -> pairs(at(55f, -46f), at(64f, 0f), at(55f, 46f))
        }
    }
}
