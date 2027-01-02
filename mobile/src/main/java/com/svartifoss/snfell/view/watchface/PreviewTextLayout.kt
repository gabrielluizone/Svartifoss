package com.svartifoss.snfell.view.watchface

import com.svartifoss.snfell.common.FaceGeometry
import com.svartifoss.snfell.common.TitleBand
import com.svartifoss.snfell.common.glass.GlassSheet

/** Try half a watch sp at a time, including the floor even at fractional preview scales. */
internal inline fun fittingPreviewSize(
        maximum: Float,
        minimum: Float,
        pixelsPerDp: Float,
        fits: (Float) -> Boolean
): Float? {
    val step = pixelsPerDp * .5f
    if (step <= 0f || maximum < minimum) return null
    var size = maximum
    while (size > minimum) {
        if (fits(size)) return size
        size -= step
    }
    return minimum.takeIf(fits)
}

/** The watch's text band in watch dp, independent of the phone's pixel density or zoom. */
internal class ExpressivePreviewText(
        screen: Float,
        round: Boolean,
        sheet: Boolean,
        clockBottom: Float
) {
    private val ring = FaceGeometry.Expressive.ringBoxDp(screen)
    private val designedTop = screen * (FaceGeometry.Expressive.TEXT_TOP_FRACTION -
            if (sheet) GlassSheet.LIFT else 0f)
    private val first = if (clockBottom > 0f) clockBottom + 2f else 0f
    private val end = if (sheet) GlassSheet.expressive(screen).top else (screen - ring) / 2f
    val width = screen - 2f * if (round) screen * .16f else 16f
    val band = TitleBand.expressiveBand(screen, ring)

    /** Keep both lines together. On a small watch move them up before reducing their size. */
    fun top(height: Float): Float = minOf(designedTop, end - height).coerceAtLeast(first)

    fun fit(titleHeight: Float, artistHeight: Float): Float {
        val needed = titleHeight + artistHeight
        if (needed <= 0f) return 1f
        val room = (end - first).coerceAtLeast(0f)
        return minOf(1f, room / needed)
    }
}
