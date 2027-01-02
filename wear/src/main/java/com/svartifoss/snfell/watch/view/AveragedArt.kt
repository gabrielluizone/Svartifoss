package com.svartifoss.snfell.watch.view

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect

/**
 * The [source] square of [art] in [px] by [px], each pixel the average of what it stands for. Drawn
 * in one step a pixel only sees the few under its centre, and a cover with a pattern came out as
 * the dots of it. [paint] carries the filter of the cover and is used once.
 */
internal fun averagedArt(art: Bitmap, source: Rect, px: Int, paint: Paint): Bitmap {
    var from = art
    var part = source
    var side = minOf(source.width(), source.height())
    var drawn: Paint? = paint
    val plain by lazy { Paint(Paint.FILTER_BITMAP_FLAG) }
    do {
        side = if (side / 2 > px) (side + 1) / 2 else px
        val next = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        Canvas(next).drawBitmap(from, part, Rect(0, 0, side, side), drawn ?: plain)
        if (from !== art) from.recycle()
        from = next
        part = Rect(0, 0, side, side)
        drawn = null
    } while (side > px)
    return from
}
