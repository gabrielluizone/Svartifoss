package com.svartifoss.snfell.common

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sqrt

/** A place on the glass, in dp from the middle of the screen: right and down are positive. */
data class PanelPlace(val x: Float, val y: Float) {
    fun mirrored() = PanelPlace(-x, y)

    companion object {
        val MIDDLE = PanelPlace(0f, 0f)
    }
}

/** A rectangle on the glass, in dp. */
data class PanelRoom(val middle: PanelPlace, val width: Float, val height: Float)

/** The smallest touch target of Google's Wear OS app quality guidelines (WO-V2): a control may be
 *  drawn smaller, but never answers to less where there is room for this. */
const val TOUCH_TARGET_DP = 48f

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

    /** How far a glyph's target leans off it beside an upright meter. */
    private const val LEAN_DP = 4f

    /** From the glass to a glyph's middle: above and below, and at the sides. */
    private const val POLE_DP = 24f
    private const val SIDE_DP = 20f

    /** The same beside a flat meter: closer to the glass level with the middle, where the bar is
     *  long, and further from it above and below, where the glass is closing in. */
    private const val METER_SIDE_DP = 18f
    private const val HIGH_METER_SIDE_DP = 25f

    /** Beside an upright meter, where the glass is curving away: a share of the watch's half, so
     *  that a wider one does not push the glyph over its rim. */
    private const val CORNER = .625f

    /** How far the flat meters push their glyphs, level with the bar or clear of it. */
    private const val METER_TOP_DP = -42f
    private const val METER_BOTTOM_DP = 42f
    private const val METER_DP = 29f

    /** Above the tallest of the basalt columns, which reaches the side. */
    private const val BASALT_DP = -14f

    /** From the halo's line to a glyph inside it. */
    private const val INSIDE_HALO_DP = 23f

    /** The halo's own circle, smaller on a small watch. */
    fun haloRadius(size: Float): Float = min(size - 52f, 138f).coerceAtLeast(80f) / 2f

    /** How far the raised and the lowered halo leave the middle: as far as they always did, or as
     *  far as the glass lets them. */
    fun haloShift(size: Float): Float =
            min(34f, size / 2f - haloRadius(size) - 8f).coerceAtLeast(0f)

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
        val corner = size / 2f * CORNER
        return when (layout) {
            "vertical_left" -> PanelPlace(-corner, -corner)
            "vertical_right" -> PanelPlace(corner, -corner)
            "meter" -> if (centered) {
                PanelPlace(size * MeterShape.METER_STEP_X, size * MeterShape.METER_STEP_Y)
            } else {
                PanelPlace(halfWidth - METER_SIDE_DP, METER_DP)
            }
            "meter_top" -> PanelPlace(halfWidth - HIGH_METER_SIDE_DP, METER_TOP_DP)
            "meter_bottom" -> PanelPlace(halfWidth - HIGH_METER_SIDE_DP, METER_BOTTOM_DP)
            "edge_top", "edge_bottom" -> PanelPlace(halfWidth - SIDE_DP, 0f)
            "basalt" -> PanelPlace(halfWidth - SIDE_DP, BASALT_DP)
            // The arc runs over the top, where the glyph would lie across it.
            "halo" -> PanelPlace(0f, INSIDE_HALO_DP - haloRadius(size))
            "halo_top" -> PanelPlace(0f, INSIDE_HALO_DP - haloRadius(size) - haloShift(size))
            else -> PanelPlace(0f, POLE_DP - halfHeight)
        }
    }

    /** The middle of the glyph that means quieter: across from [louder] on the panel's own axis. */
    fun quieter(layout: String, centered: Boolean, width: Float, height: Float): PanelPlace =
            across(layout, louder(layout, centered, width, height))

    /**
     * How far what a finger hits stands off its [glyph]. Beside an upright meter it leans inwards
     * and away from the bar: round the glyph it would lie over the bar's end, which is dragged.
     */
    fun lean(layout: String, glyph: PanelPlace): PanelPlace = when (layout) {
        "vertical_left", "vertical_right" ->
            PanelPlace(-sign(glyph.x) * LEAN_DP, sign(glyph.y) * LEAN_DP)
        else -> PanelPlace.MIDDLE
    }

    private fun across(layout: String, louder: PanelPlace) =
            if (sideways(layout)) louder.mirrored() else PanelPlace(louder.x, -louder.y)

    /**
     * Whether the panel fills from left to right, and so asks for its pair at the sides: louder is
     * always pressed in the direction the fill travels.
     */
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

    /**
     * The middle of louder for a style that draws its own buttons on the volume screen, a disc of
     * [MeterShape.VOLUME_STEP_DP]: where the glyph is when a disc fits there, else the nearest place
     * that leaves the meter clear.
     */
    fun louderButton(layout: String, centered: Boolean, width: Float, height: Float): PanelPlace {
        val glyph = louder(layout, centered, width, height)
        val place = when (layout) {
            "vertical_left", "vertical_right" -> PanelPlace(0f, POLE_DP - height / 2f)
            "meter" -> if (centered) glyph else besideReadout(layout, width, height)
            "meter_top", "meter_bottom", "basalt" -> besideReadout(layout, width, height)
            else -> glyph
        }
        val far = hypot(place.x, place.y)
        val reach = min(width, height) / 2f - MeterShape.VOLUME_STEP_DP / 2f - 3f
        return if (far <= reach) place else PanelPlace(place.x * reach / far, place.y * reach / far)
    }

    fun quieterButton(layout: String, centered: Boolean, width: Float, height: Float): PanelPlace =
            across(layout, louderButton(layout, centered, width, height))

    private fun besideReadout(layout: String, width: Float, height: Float) =
            PanelPlace(width / 2f - SIDE_DP, readout(layout, false, width, height).y)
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

    /** The layouts whose meter is the ring round the glass. Every other draws one of its own. */
    val EDGE_LAYOUTS = setOf("edge", "edge_thin", "edge_thick", "edge_wave")

    /** The side of a skip button's room: the ten seconds in the middle size, the others smaller. */
    const val STEP_DP = 36f
    const val MAIN_STEP_DP = 48f

    /** What a finger hits of a smaller one at the least, see [stepTarget]. */
    const val STEP_TARGET_DP = 42f

    /** The speed's pill, at its widest ("1.25x"), and how far above the time it stands. */
    const val SPEED_WIDTH_DP = 40f
    const val SPEED_HEIGHT_DP = 20f
    private const val SPEED_RISE = .20f

    /** The same over a layout's plate, which is taller than the plain time. */
    private const val SPEED_RISE_OVER_PLATE = .225f

    /** Half the height of the time, plain and on a plate. */
    private const val TIME_HALF_DP = 11f
    private const val PLATE_HALF_DP = 15f

    /** The band at the glass that takes a finger for the ring, which is dragged in every layout. */
    private const val RING_BAND_DP = 16f

    /** The watch the places are written for; any other scales them with its glass. */
    private const val REFERENCE_DP = 192f

    /** Half of the largest skip as it is drawn, and what is kept free between it and the time. */
    private const val SKIP_GLYPH_HALF_DP = 13f
    private const val READOUT_GAP_DP = 3f

    /** A skip this close to the time's own height stands beside it and not over or under it. */
    private const val READOUT_REACH_DP = 26f

    /** How far the time gives way to the meter, in dp from the middle. */
    fun readoutY(layout: String): Float = when (layout) {
        "timeline", "segments", "timeline_bottom", "segments_bottom", "wave_timeline", "ticket_barcode" -> -18f
        "timeline_top", "segments_top" -> 20f
        "dial" -> -42f
        else -> 0f
    }

    /**
     * How wide the time may be between the skips beside it on a glass [diameter] wide. The large
     * styles and the ones on a plate are wider than that, and are drawn smaller here than in the
     * player's panel, which has no buttons at its sides.
     */
    fun readoutRoom(layout: String, diameter: Float): Float {
        val controls = controls(layout, diameter)
        val beside = (controls.back.all + controls.forward.all)
                .filter { abs(it.y - readoutY(layout)) < READOUT_REACH_DP }
        return beside.minOfOrNull { 2f * (abs(it.x) - SKIP_GLYPH_HALF_DP - READOUT_GAP_DP) }
                ?: diameter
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
            // Leave the outer band to Acoustic's diamonds, even on a 192 dp watch.
            "acoustic_rosette" -> pairs(at(45f, -44f), at(59.5f, 0f), at(45f, 44f))
            "timeline", "segments", "wave_timeline", "ticket_barcode" ->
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
                        Steps(at(-21f, -71f), at(side, 26f), at(-21f, 71f)),
                        Steps(at(21f, -71f), at(side, -26f), at(21f, 71f)),
                        overTime)
            }
            else -> pairs(at(55f, -46f), at(64f, 0f), at(55f, 46f))
        }
    }

    /**
     * The side of what a finger hits of the smaller skips: [TOUCH_TARGET_DP], or what fits between
     * the ten seconds, each other and the speed on a small watch.
     */
    fun stepTarget(layout: String, diameter: Float, plated: Boolean = false): Float {
        val controls = controls(layout, diameter, plated)
        val small = listOf(controls.back, controls.forward).flatMap { listOf(it.five, it.thirty) }
        val large = listOf(controls.back.ten, controls.forward.ten)
        fun apart(a: PanelPlace, b: PanelPlace) = max(abs(a.x - b.x), abs(a.y - b.y))
        val room = small.minOf { one ->
            minOf(large.minOf { 2f * apart(one, it) - MAIN_STEP_DP },
                    (small - one).minOf { apart(one, it) },
                    2f * max(abs(one.x - controls.speed.x) - SPEED_WIDTH_DP / 2f,
                            abs(one.y - controls.speed.y) - SPEED_HEIGHT_DP / 2f))
        }
        return room.coerceIn(STEP_TARGET_DP, TOUCH_TARGET_DP)
    }

    /**
     * What a finger hits of the speed, whose pill is less than half of that tall. It begins halfway
     * to the time, whose tap pauses the music, and runs away from it: [TOUCH_TARGET_DP] on a side,
     * or as far as the next skip or the ring.
     */
    fun speedTarget(layout: String, diameter: Float, plated: Boolean = false): PanelRoom {
        val controls = controls(layout, diameter, plated)
        val speed = controls.speed
        val time = readoutY(layout)
        // Everything below is measured away from the time, up or down as the speed stands.
        val away = sign(speed.y - time)
        val pill = away * speed.y - SPEED_HEIGHT_DP / 2f
        val near = (pill + away * time + if (plated) PLATE_HALF_DP else TIME_HALF_DP) / 2f
        val inside = diameter / 2f - RING_BAND_DP
        var far = min(near + TOUCH_TARGET_DP,
                sqrt(inside * inside - TOUCH_TARGET_DP * TOUCH_TARGET_DP / 4f))
        var half = TOUCH_TARGET_DP / 2f
        val reach = stepTarget(layout, diameter, plated) / 2f
        (controls.back.all + controls.forward.all).forEach { skip ->
            val radius = if (skip == controls.back.ten || skip == controls.forward.ten) {
                MAIN_STEP_DP / 2f
            } else {
                reach
            }
            val beside = abs(skip.x) - radius
            val from = away * skip.y - radius
            if (from < far && away * skip.y + radius > near) {
                if (beside >= SPEED_WIDTH_DP / 2f) half = min(half, beside) else far = min(far, from)
            }
        }
        // The pill itself is always its own, also where a skip's target laps over it.
        far = max(far, pill + SPEED_HEIGHT_DP)
        return PanelRoom(PanelPlace(speed.x, away * (near + far) / 2f), 2f * half, far - near)
    }
}
