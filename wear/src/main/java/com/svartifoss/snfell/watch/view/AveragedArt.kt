package com.svartifoss.snfell.watch.view

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect

/**
 * The [source] square of [art] in [px] by [px], each pixel the average of what it stands for. Drawn
 * in one step a pixel only sees the few under its centre, and a cover with a pattern came out as
 * the dots of it. So it is halved, from the largest [px] * 2 * 2 ... that fits: each of those steps
 * is an exact average. [paint] carries the filter of the cover and is used once.
 */
internal fun averagedArt(art: Bitmap, source: Rect, px: Int, paint: Paint): Bitmap {
    var from = art
    var part = source
    var side = px
    while (side * 2 < minOf(source.width(), source.height())) side *= 2
    var drawn = paint
    while (true) {
        val next = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        Canvas(next).drawBitmap(from, part, Rect(0, 0, side, side), drawn)
        if (from !== art) from.recycle()
        if (side == px) return next
        from = next
        part = Rect(0, 0, side, side)
        drawn = Paint(Paint.FILTER_BITMAP_FLAG)
        side /= 2
    }
}
