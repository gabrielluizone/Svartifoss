package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.color.BackdropBand
import com.svartifoss.snfell.common.color.Legibility
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/**
 * What a screen's ground came out as, read small: the cover, every wash and shading over it and the
 * panel background on top, drawn a few dozen pixels wide.
 *
 * One figure for the whole ground answers for the text in the middle of it and for nothing else. A
 * volume arc hugs the rim, where the same theme may be black while the middle is white, so whatever
 * is drawn on the ground asks for the part it lies on.
 */
class GroundPicture(val width: Int, val height: Int, private val pixels: IntArray) {

    init {
        require(width > 0 && height > 0 && pixels.size >= width * height) { "An empty ground" }
    }

    /** The colour at ([x], [y]), both as fractions of the screen. */
    fun colorAt(x: Float, y: Float): Int {
        val column = (x * width).toInt().coerceIn(0, width - 1)
        val row = (y * height).toInt().coerceIn(0, height - 1)
        return pixels[row * width + column] or OPAQUE
    }

    /** The part between these edges, as fractions of the screen, read in [rows] from top to bottom. */
    fun band(left: Float, right: Float, top: Float, bottom: Float, rows: Int = BackdropBand.ROWS): BackdropBand {
        val samples = FloatArray(BackdropBand.COLUMNS * rows)
        var count = 0
        BackdropBand.forEachSamplePoint(left, right, top, bottom, rows) { x, y ->
            samples[count++] = Legibility.luminance(colorAt(x, y)).toFloat()
        }
        return BackdropBand.of(samples, count, rows) ?: WindowColors.BLACK_GROUND
    }

    /** Where a window writes: everything but the rim, which a round watch keeps text away from. */
    val reading: BackdropBand by lazy { band(EDGE, 1f - EDGE, EDGE, 1f - EDGE) }

    /** The part under the meters drawn along [tracks], on a screen of [screenWidth] by
     *  [screenHeight] whose corner is at ([left], [top]). */
    fun along(
            tracks: List<MeterTrack>,
            screenWidth: Float,
            screenHeight: Float,
            left: Float = 0f,
            top: Float = 0f
    ): BackdropBand {
        if (tracks.isEmpty() || screenWidth <= 0f || screenHeight <= 0f) return reading
        val samples = FloatArray(tracks.size * TRACK_SAMPLES)
        val point = FloatArray(2)
        var count = 0
        tracks.forEach { track ->
            repeat(TRACK_SAMPLES) { index ->
                track.pointAt(index / (TRACK_SAMPLES - 1f), point)
                samples[count++] = Legibility.luminance(colorAt(
                        (point[0] - left) / screenWidth, (point[1] - top) / screenHeight)).toFloat()
            }
        }
        return BackdropBand.of(samples, count) ?: reading
    }

    /** The inks of a ring drawn round the rim where all of that is light, so that it is only seen
     *  turned over. Null where any of it is dark. */
    val ringInk: MeterInk? by lazy {
        val rim = along(
                listOf(MeterTrack.Arc(width / 2f, height / 2f, min(width, height) * .48f, -90f, 360f)),
                width.toFloat(), height.toFloat())
        MeterInk.on(rim).takeIf { it.mirrored && it.bed == 0 }
    }

    /** The colour the middle of the screen averages to, for what lies there on a clear capsule. */
    val centre: Int by lazy {
        var red = 0
        var green = 0
        var blue = 0
        var count = 0
        BackdropBand.forEachSamplePoint(EDGE, 1f - EDGE, EDGE, 1f - EDGE) { x, y ->
            val color = colorAt(x, y)
            red += (color shr 16) and 0xFF
            green += (color shr 8) and 0xFF
            blue += color and 0xFF
            count++
        }
        OPAQUE or ((red / count) shl 16) or ((green / count) shl 8) or (blue / count)
    }

    /** This ground with [veil] laid over all of it. */
    fun under(veil: Int): GroundPicture = if ((veil ushr 24) == 0) this else GroundPicture(
            width, height, IntArray(width * height) { Legibility.composite(veil, pixels[it] or OPAQUE) })

    /** This ground with a [veil] that is not the same all over, given as fractions of the screen. */
    fun under(veil: (x: Float, y: Float) -> Int): GroundPicture = GroundPicture(
            width, height, IntArray(width * height) {
                Legibility.composite(veil((it % width + .5f) / width, (it / width + .5f) / height),
                        pixels[it] or OPAQUE)
            })

    /** The part that text in [area] lies on. What is taller than a line is read in every row, or the
     *  steps of a stair that two lines run over would fall between a few of them. */
    fun band(area: TextArea): BackdropBand {
        val tall = area.bottom - area.top
        return band(area.left, area.right, area.top, area.bottom,
                if (tall <= ONE_LINE) BackdropBand.ROWS else max(BackdropBand.ROWS, ceil(tall * height).toInt() + 1))
    }

    companion object {
        /** The side of the small drawing a ground is read off. */
        const val SIDE_PX = 48

        private const val EDGE = .14f
        private const val ONE_LINE = .13f
        private const val TRACK_SAMPLES = 25
        private const val OPAQUE = 0xFF000000.toInt()
    }
}
