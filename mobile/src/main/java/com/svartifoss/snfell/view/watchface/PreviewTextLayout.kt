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

/**
 * The title and the artist over the controls of a layout, in watch dp, independent of the phone's
 * pixel density or zoom: the watch's `hangsOver`. They hang from [designedTop] and end at [end].
 */
internal open class HangingPreviewText(
        private val designedTop: Float,
        private val end: Float,
        clockBottom: Float,
        val width: Float,
        val band: Float
) {
    private val first = if (clockBottom > 0f) clockBottom + 2f else 0f

    /** Keep both lines together. On a small watch move them up before reducing their size. */
    fun top(height: Float): Float = TitleBand.raisedTop(designedTop, end, height, first)

    fun fit(titleHeight: Float, artistHeight: Float): Float {
        val needed = titleHeight + artistHeight
        if (needed <= 0f) return 1f
        val room = (end - first).coerceAtLeast(0f)
        return minOf(1f, room / needed)
    }
}

internal class ExpressivePreviewText(screen: Float, round: Boolean, sheet: Boolean, clockBottom: Float) :
        HangingPreviewText(
                designedTop = screen * (FaceGeometry.Expressive.TEXT_TOP_FRACTION -
                        if (sheet) GlassSheet.LIFT else 0f),
                end = if (sheet) GlassSheet.expressive(screen).top
                        else (screen - FaceGeometry.Expressive.ringBoxDp(screen)) / 2f,
                clockBottom = clockBottom,
                width = screen - 2f * if (round) screen * .16f else 16f,
                band = TitleBand.expressiveBand(screen, FaceGeometry.Expressive.ringBoxDp(screen)))

internal class MaterialPreviewText(screen: Float, sheet: Boolean, clockBottom: Float) :
        HangingPreviewText(
                designedTop = screen * (TitleBand.MATERIAL_TOP - if (sheet) GlassSheet.LIFT else 0f),
                end = if (sheet) GlassSheet.material(screen).top else screen * TitleBand.MATERIAL_FLOOR,
                clockBottom = clockBottom,
                width = screen * .69f,
                band = screen * (TitleBand.MATERIAL_FLOOR - TitleBand.MATERIAL_TOP))
