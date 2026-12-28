package com.svartifoss.snfell.common.scene

import android.graphics.Canvas
import android.graphics.Path
import android.graphics.RectF
import com.svartifoss.snfell.common.CoverCut
import com.svartifoss.snfell.common.CoverShape
import com.svartifoss.snfell.common.CoverShapePaths
import com.svartifoss.snfell.common.MoonShadow

/**
 * The window a scene shows the cover in, when another shape was chosen for it: the cover fills
 * [box], the shape is its outline, and a moon gets its night.
 */
internal class CoverWindow(private val shape: CoverShape, val box: RectF) {
    /** For a window that was a disc of [radius] around [x], [y]. */
    constructor(shape: CoverShape, x: Float, y: Float, radius: Float) :
            this(shape, CoverCut.inDisc(shape, x, y, radius))

    /** A little wider than the cut, or a bright hair is left along the dark side of a moon. */
    private val shaded = RectF(box).apply { inset(-.4f, -.4f) }
    private val moon = if (shape.isMoon) MoonShadow() else null

    /** The outline, [outset] dp wider all round. Made once, so keep it. */
    fun path(outset: Float = 0f): Path =
            CoverShapePaths.path(shape, RectF(box).apply { inset(-outset, -outset) })

    /** The night of a moon, over what was drawn in the window. Nothing for the other shapes. */
    fun night(canvas: Canvas, heard: Float) {
        moon?.draw(canvas, shaded, heard)
    }
}
