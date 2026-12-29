package com.svartifoss.snfell.watch.view.panel

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import com.svartifoss.snfell.common.panel.PanelColors
import com.svartifoss.snfell.common.panel.PanelSkin
import com.svartifoss.snfell.common.panel.SkinPen

/** A layout's panel surface as a background for the View panels. */
class PanelSkinDrawable private constructor(
        density: Float,
        private val paint: (SkinPen, RectF) -> Unit
) : Drawable() {
    private val pen = SkinPen(density)
    private val box = RectF()

    override fun draw(canvas: Canvas) {
        box.set(bounds)
        paint(pen.on(canvas), box)
    }

    override fun setAlpha(alpha: Int) = Unit

    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT

    companion object {
        fun row(skin: PanelSkin, colors: PanelColors, density: Float) =
                PanelSkinDrawable(density) { pen, box -> skin.row(pen, box, colors) }

        fun button(skin: PanelSkin, on: Boolean, colors: PanelColors, density: Float) =
                PanelSkinDrawable(density) { pen, box -> skin.control(pen, box, on, colors) }

        fun plate(skin: PanelSkin, colors: PanelColors, density: Float) =
                PanelSkinDrawable(density) { pen, box -> skin.plate(pen, box, colors) }
    }
}
