package com.svartifoss.snfell.watch.view

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.drawable.Drawable
import android.view.View

/**
 * Takes the mini buttons' shapes out of what the always-on screen of a layout draws, so that its
 * lines and its words end at the buttons and the cover behind both is seen inside them. See
 * [com.svartifoss.snfell.common.AodMiniButtons].
 *
 * It lies on the layout's own view, as the last thing drawn in it. That view keeps a layer of its own
 * meanwhile, or the cover would go too. The buttons are moved, tilted and scaled by the placement
 * code, so where they are is asked before every frame.
 *
 * @param shapes the buttons that are shown, each with its filled shape.
 */
internal class AmbientButtonHoles(private val shapes: () -> List<Pair<View, Drawable>>) : Drawable() {
    private data class Hole(val shape: Drawable, val width: Int, val height: Int, val place: Matrix)

    private val out = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT) }
    private var face: View? = null
    private var holes = emptyList<Hole>()

    /** Follows the buttons over [face], or lets go of it when that is null. To be called before a
     *  frame is drawn. */
    fun follow(face: View?) {
        if (face !== this.face) {
            this.face?.let {
                it.overlay.remove(this)
                it.setLayerType(View.LAYER_TYPE_NONE, null)
            }
            this.face = face
            holes = emptyList()
            face?.setLayerType(View.LAYER_TYPE_HARDWARE, null)
            face?.overlay?.add(this)
        }
        if (face == null) return
        val onFace = Matrix()
        if (!face.toWindow().invert(onFace)) return
        val now = shapes().map { (button, shape) ->
            Hole(shape, button.width, button.height, button.toWindow().apply { postConcat(onFace) })
        }
        if (now != holes || bounds.width() != face.width || bounds.height() != face.height) {
            holes = now
            setBounds(0, 0, face.width, face.height)
            invalidateSelf()
        }
    }

    override fun draw(canvas: Canvas) {
        if (holes.isEmpty()) return
        canvas.saveLayer(0f, 0f, bounds.width().toFloat(), bounds.height().toFloat(), out)
        for (hole in holes) {
            canvas.save()
            canvas.concat(hole.place)
            hole.shape.setBounds(0, 0, hole.width, hole.height)
            hole.shape.draw(canvas)
            canvas.restore()
        }
        canvas.restore()
    }

    /** From this view's own coordinates to those of the window. */
    private fun View.toWindow(): Matrix {
        val matrix = Matrix()
        var view: View? = this
        while (view != null) {
            if (!view.matrix.isIdentity) matrix.postConcat(view.matrix)
            val parent = view.parent as? View
            matrix.postTranslate(view.left.toFloat() - (parent?.scrollX ?: 0),
                    view.top.toFloat() - (parent?.scrollY ?: 0))
            view = parent
        }
        return matrix
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
