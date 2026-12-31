package com.svartifoss.snfell.common.meter

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import com.svartifoss.snfell.common.MeterTrack
import com.svartifoss.snfell.common.panel.PanelColors
import com.svartifoss.snfell.common.scene.TicketScene
import kotlin.math.min

/** Shared by the crown overlay, the progress screen and the phone preview. The ring under the
 * drawing still handles touch. Each surface owns its paint and its last song's pattern. */
class SongSeekMeter {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private var lastTitle: String? = null
    private var lastArtist: String? = null
    private var bars = FloatArray(0)

    fun draw(
            canvas: Canvas, track: MeterTrack, title: String, artist: String,
            fraction: Float?, colors: PanelColors
    ) {
        when (track) {
            is MeterTrack.Arc -> Rosette.draw(
                    canvas, paint, path, track.cx, track.cy, track.radius / Rosette.MIDDLE,
                    Rosette.stepsAt(fraction), colors.accent, colors.secondary, colors.tertiary)
            is MeterTrack.Line -> {
                if (track.length <= 0f) return
                // Generate in Ticket's original coordinates so changing the screen size does
                // not change the number of bars or the order in which they light up.
                if (lastTitle != title || lastArtist != artist) {
                    bars = Barcode.bars(title, artist, TicketScene.PRINT, TicketScene.ROOM)
                    lastTitle = title
                    lastArtist = artist
                }
                val saved = canvas.save()
                canvas.translate(track.x0, track.y0)
                val scale = track.length / TicketScene.ROOM
                canvas.scale(scale, scale)
                canvas.translate(-TicketScene.PRINT, 0f)
                Barcode.draw(canvas, paint, bars, TicketScene.PRINT, TicketScene.ROOM,
                        -BAR_HEIGHT / 2f, BAR_HEIGHT, colors.accent, fraction)
                canvas.restoreToCount(saved)
            }
        }
    }

    companion object {
        const val ROSETTE = "acoustic_rosette"
        const val BARCODE = "ticket_barcode"
        const val BAR_HEIGHT = 12f

        /** The ground is measured along the very same track that is painted. */
        fun track(layout: String, cx: Float, cy: Float, diameter: Float, density: Float): MeterTrack? =
                when (layout) {
                    ROSETTE -> {
                        val scale = (diameter / 2f - density).coerceAtLeast(0f) / Rosette.OUTSIDE
                        MeterTrack.Arc(cx, cy, Rosette.MIDDLE * scale, -90f, 360f)
                    }
                    BARCODE -> {
                        val half = min(diameter * .34f, 66f * density)
                        val y = cy + 25f * density
                        MeterTrack.Line(cx - half, y, cx + half, y)
                    }
                    else -> null
                }
    }
}
