package com.svartifoss.snfell.watch.view.panel

import android.graphics.Canvas
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import com.svartifoss.snfell.common.GroundPicture
import com.svartifoss.snfell.common.MeterInk
import com.svartifoss.snfell.common.MeterTrack
import com.svartifoss.snfell.common.VolumeFx
import com.svartifoss.snfell.common.panel.PanelSkin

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

    /** Draws the meter in its own colours where it would be turned over, and only turns the clear
     *  part of it: [MeterInk.MIRROR_REST]. */
    var keepsColor = false

    private var ink: MeterInk? = null
    private var measuredFor: List<Any?>? = null

    private val turned by lazy {
        Paint().apply { colorFilter = ColorMatrixColorFilter(MeterInk.MIRROR) }
    }
    private val turnedRest by lazy {
        Paint().apply { colorFilter = ColorMatrixColorFilter(MeterInk.MIRROR_REST) }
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
     * and its ground is measured once. [skin] is the layout that draws the meter, if one does.
     */
    fun draw(
            canvas: Canvas,
            width: Int,
            height: Int,
            strokePx: Float,
            shape: Any?,
            skin: PanelSkin?,
            tracks: () -> List<MeterTrack>,
            draw: (MeterInk?) -> Unit
    ) {
        val ground = picture
        if (ground == null || skin?.meterOnPlate == true) {
            draw(null)
            return
        }
        val key = listOf(width, height, shape, skin?.key)
        if (key != measuredFor) {
            measuredFor = key
            ink = MeterInk.on(ground.along(tracks(), width.toFloat(), height.toFloat()),
                    ownColours = skin != null)
        }
        val inks = ink
        if (inks != null && inks.bed != 0) {
            tracks().forEach {
                VolumeFx.bed(canvas, it, strokePx * (if (skin == null) BED_WIDTH else SKIN_BED_WIDTH),
                        inks.bed, bedPaint, bedPath)
            }
        }
        if (inks?.mirrored != true) {
            draw(inks)
            return
        }
        val saved = canvas.saveLayer(null, if (keepsColor) turnedRest else turned)
        draw(inks.takeUnless { keepsColor })
        canvas.restoreToCount(saved)
    }

    private companion object {
        /** How much wider than the meter its bed is. */
        const val BED_WIDTH = 2.2f

        /** A layout's meter is drawn wider than a plain bar, and swings to both sides. */
        const val SKIN_BED_WIDTH = 2.8f
    }
}
