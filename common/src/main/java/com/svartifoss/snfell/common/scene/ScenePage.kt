package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.Canvas
import com.svartifoss.snfell.common.GroundPicture

/**
 * What the words of a scene lie on where somebody gave it a pale background of their own, read small.
 *
 * A scene is drawn for a dark ground, and over a pale cover it gets one (`CoverInk.sceneVeil`). A
 * background that was picked stays as it was picked, so there the words turn over instead. Some of
 * them lie on that background and some on a plate, a disc or a card of the drawing, so each one is
 * measured on the drawing itself. Nothing of this runs for a background that is dark.
 */
object ScenePage {
    private const val SIDE = 90

    /** [page] with what [draw] draws over it, where its pen is [pen]. */
    inline fun of(page: GroundPicture, pen: ScenePen, draw: () -> Unit): GroundPicture {
        val bitmap = begin(page)
        pen.on(Canvas(bitmap), bitmap.width.toFloat(), draw)
        return read(bitmap)
    }

    @PublishedApi
    internal fun begin(page: GroundPicture): Bitmap {
        val pixels = IntArray(SIDE * SIDE) { page.colorAt((it % SIDE + .5f) / SIDE, (it / SIDE + .5f) / SIDE) }
        return Bitmap.createBitmap(SIDE, SIDE, Bitmap.Config.ARGB_8888)
                .apply { setPixels(pixels, 0, SIDE, 0, 0, SIDE, SIDE) }
    }

    @PublishedApi
    internal fun read(bitmap: Bitmap): GroundPicture {
        val pixels = IntArray(SIDE * SIDE)
        bitmap.getPixels(pixels, 0, SIDE, 0, 0, SIDE, SIDE)
        bitmap.recycle()
        return GroundPicture(SIDE, SIDE, pixels)
    }
}
