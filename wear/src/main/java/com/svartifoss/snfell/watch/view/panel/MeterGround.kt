package com.svartifoss.snfell.watch.view.panel

import android.graphics.Canvas
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import com.svartifoss.snfell.common.GroundPicture
import com.svartifoss.snfell.common.MeterInk
import com.svartifoss.snfell.common.MeterTrack
import com.svartifoss.snfell.common.VolumeFx

/**
 * Lays a meter's drawing on the ground it is really over: the three views that draw one (the volume
 * bar, the progress ring and the seek panel's own meter) hand it their drawing and their tracks.
 *
 * See [MeterInk] for what is done to it. Without a [picture] the meter is drawn as it was designed,
 * which is what the player's own ring wants.
 */
internal class MeterGround {

    var picture: GroundPicture? = null
        private set

    private var ink: MeterInk? = null
    private var measuredFor: List<Any?>? = null

    private val turned by lazy {
        Paint().apply { colorFilter = ColorMatrixColorFilter(MeterInk.MIRROR) }
    }
    private val bedPaint by lazy { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val bedPath by lazy { Path() }

    /** Whether the ground is another one now, and the meter has to be drawn again. */
    fun lieOn(ground: GroundPicture?): Boolean {
        if (picture === ground) return false
        picture = ground
        measuredFor = null
        return true
    }

    /**
     * Runs [draw] with the ink for this ground, or null for the meter's own colours.
     *
     * [shape] is whatever the [tracks] depend on besides the size: a wave is drawn on every frame,
     * and its ground is measured once.
     */
    fun draw(
            canvas: Canvas,
            width: Int,
            height: Int,
            strokePx: Float,
            shape: Any?,
            tracks: () -> List<MeterTrack>,
            draw: (MeterInk?) -> Unit
    ) {
        val ground = picture
        if (ground == null) {
            draw(null)
            return
        }
        val key = listOf(width, height, shape)
        if (key != measuredFor) {
            measuredFor = key
            ink = MeterInk.on(ground.along(tracks(), width.toFloat(), height.toFloat()))
        }
        val inks = ink
        if (inks != null && inks.bed != 0) {
            tracks().forEach {
                VolumeFx.bed(canvas, it, strokePx * BED_WIDTH, inks.bed, bedPaint, bedPath)
            }
        }
        if (inks?.mirrored != true) {
            draw(inks)
            return
        }
        val saved = canvas.saveLayer(null, turned)
        draw(inks)
        canvas.restoreToCount(saved)
    }

    private companion object {
        /** How much wider than the meter its bed is. */
        const val BED_WIDTH = 2.2f
    }
}
