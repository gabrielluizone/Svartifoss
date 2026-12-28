package com.svartifoss.snfell.common.panel

import com.svartifoss.snfell.common.MeterTrack
import kotlin.math.min

/**
 * A layout's meter where a position is being chosen: the ring at the edge and the seek panel's own
 * lines. Written once so the watch and the miniature cannot draw them apart.
 */
object SeekSkinMeter {

    /** The seek layouts that are the ring at the edge, which [ring] draws. */
    fun drawsRing(layout: String): Boolean =
            layout == "edge" || layout == "edge_thin" || layout == "edge_thick"

    /** The meter's band on the bezel, from the ring's stroke. */
    private const val BAND = 1.35f

    /**
     * How far a meter's marks reach past its track. Any more inset and the track runs under the
     * progress screen's buttons on a small watch.
     */
    private const val REACH = .75f

    private const val LINE_BAND_DP = 9f

    /** Where the ring's track lies, [outer] being the ring's outer edge and [stroke] its weight. */
    fun ringRadius(outer: Float, stroke: Float): Float = outer - stroke * BAND * REACH

    fun ring(
            pen: SkinPen, skin: PanelSkin, cx: Float, cy: Float, outer: Float, stroke: Float,
            startDeg: Float, sweepDeg: Float, level: Float, colors: PanelColors
    ) {
        skin.meter(pen, MeterTrack.Arc(cx, cy, ringRadius(outer, stroke), startDeg, sweepDeg),
                level, stroke * BAND, cx, cy, colors)
    }

    /**
     * The lines of a seek [layout] with its own place on a screen [width] by [height]. The wave
     * keeps its own drawing, so it is not asked for here.
     */
    fun panel(
            pen: SkinPen, skin: PanelSkin, layout: String, width: Float, height: Float,
            level: Float, colors: PanelColors
    ) {
        val cx = width / 2f
        val cy = height / 2f
        val band = pen.dp(LINE_BAND_DP)
        val long = min(width * .68f, pen.dp(132f))
        fun line(y: Float, length: Float, at: Float, fromRight: Boolean = false) {
            val start = if (fromRight) cx + length / 2f else cx - length / 2f
            skin.meter(pen, MeterTrack.Line(start, y, width - start, y), at, band, cx, cy, colors)
        }
        when (layout) {
            "timeline_top", "segments_top" -> line(height * .27f, long, level)
            "timeline_bottom", "segments_bottom" -> line(height * .73f, long, level)
            "vertical_left", "vertical_right" -> {
                val x = width * if (layout == "vertical_left") .22f else .78f
                val tall = min(height * .55f, pen.dp(118f))
                skin.meter(pen, MeterTrack.Line(x, cy + tall / 2f, x, cy - tall / 2f), level, band,
                        cx, cy, colors)
            }
            "dial" -> {
                val dialY = cy + pen.dp(22f)
                skin.meter(pen, MeterTrack.Arc(cx, dialY, min(width, height) * .20f, 135f, 270f),
                        level, band, cx, dialY, colors)
            }
            "twin" -> {
                line(height * .32f, long, level)
                line(height * .68f, long, 1f - level, fromRight = true)
            }
            "center_stack" -> {
                val short = min(width * .52f, pen.dp(104f))
                line(cy - pen.dp(15f), short, level)
                line(cy + pen.dp(15f), short, level * .72f)
            }
            else -> line(cy + pen.dp(25f), long, level)
        }
    }
}
