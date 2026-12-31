package com.svartifoss.snfell.common.meter

import android.graphics.Canvas
import android.graphics.Paint
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SongRandom

/** The bar code of the Ticket layout, which takes its ink as the song plays. */
object Barcode {
    /**
     * The bars of a song across [width] from [left], each one as where it starts and how wide it is.
     * The same song always has the same bars.
     */
    fun bars(title: String, artist: String, left: Float, width: Float): FloatArray {
        val random = SongRandom.of(title, artist)
        val bars = ArrayList<Float>()
        var x = left
        while (x < left + width - 1f) {
            val bar = .8f + (random.next() * 3f).toInt() * .9f
            bars += x
            bars += minOf(bar, left + width - x)
            x += bar + 1f + (random.next() * 2f).toInt() * .9f
        }
        return bars.toFloatArray()
    }

    /**
     * The [bars] made for [left] and [width], from [top] down by [height]: in [ink] as far as [heard]
     * and faded past it. [paint] fills.
     */
    fun draw(
            canvas: Canvas, paint: Paint, bars: FloatArray, left: Float, width: Float,
            top: Float, height: Float, ink: Int, heard: Float?
    ) {
        for (bar in bars.indices step 2) {
            val inked = heard != null && (bars[bar] - left) / width <= heard
            paint.color = faded(ink, if (inked) 1f else .22f)
            canvas.drawRect(bars[bar], top, bars[bar] + bars[bar + 1], top + height, paint)
        }
    }
}
