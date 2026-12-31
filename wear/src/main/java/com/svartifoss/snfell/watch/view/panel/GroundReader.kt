package com.svartifoss.snfell.watch.view.panel

import android.graphics.Bitmap
import android.graphics.Canvas
import com.svartifoss.snfell.common.GroundPicture

/**
 * Reads a [GroundPicture] off whatever paints a ground: the windows' own backdrop, or the player's
 * views under the panels that open over it.
 */
internal object GroundReader {

    /**
     * What [draw] paints on a screen of [width] by [height] pixels, or null where it cannot be
     * drawn here.
     *
     * Drawn this small the picture is as soft as the ground's blur, which a software canvas leaves
     * out.
     */
    fun read(width: Int, height: Int, draw: (Canvas) -> Unit): GroundPicture? {
        if (width <= 0 || height <= 0) return null
        val side = GroundPicture.SIDE_PX
        val picture = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        // Not inside an apply on the canvas, whose own width and height would answer there.
        val canvas = Canvas(picture)
        canvas.drawColor(android.graphics.Color.BLACK)
        canvas.scale(side / width.toFloat(), side / height.toFloat())
        return try {
            draw(canvas)
            val pixels = IntArray(side * side)
            picture.getPixels(pixels, 0, side, 0, 0, side, side)
            GroundPicture(side, side, pixels)
        } catch (_: RuntimeException) {
            // A cover the platform keeps on the graphics chip cannot be drawn here.
            null
        } finally {
            picture.recycle()
        }
    }
}
