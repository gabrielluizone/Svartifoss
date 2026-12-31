package com.svartifoss.snfell.quickstart

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.view.View
import android.widget.ImageView

/**
 * A photo of the welcome screen as the glass sees it: [blur] is [GlassBlur]'s copy of the bitmap
 * [view] shows, and the shader draws it wherever that view puts the photo.
 */
internal class GlassLayer(val view: ImageView, val photo: Bitmap, val blur: Bitmap) {
    val shader = BitmapShader(blur, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
}

/**
 * The frosted glass behind a welcome button: the blurred photo exactly where the photo is behind
 * the button, darkened a little, a white veil over it and a fine white edge. Drawn by hand, so it
 * looks the same on Android 10, which has no platform blur, as on Android 16.
 *
 * It follows the photos as they drift and fade, so whoever moves them calls [View.invalidate] on
 * [owner]. [root] is the view the photos fill.
 */
internal class WelcomeGlass(
        private val owner: View,
        private val root: View,
        private val layers: () -> List<GlassLayer>,
        private val cornerRadius: Float,
        veil: Int,
        edge: Int,
        private val edgeWidth: Float
) : Drawable() {

    private val photoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val shadePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SHADE }
    private val veilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = veil }
    private val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = edgeWidth
        color = edge
    }
    private val shape = RectF()
    private val matrix = Matrix()
    private val ownerAt = IntArray(2)
    private val rootAt = IntArray(2)

    override fun draw(canvas: Canvas) {
        shape.set(bounds)
        if (shape.isEmpty) return
        owner.getLocationInWindow(ownerAt)
        root.getLocationInWindow(rootAt)
        val dx = (ownerAt[0] - rootAt[0]).toFloat()
        val dy = (ownerAt[1] - rootAt[1]).toFloat()

        for (layer in layers()) {
            val opacity = layer.view.alpha
            if (opacity <= 0f || layer.view.visibility != View.VISIBLE) continue
            // Blurred pixel → photo pixel → where the view draws it → where the view itself is
            // scaled to, as it drifts → this button's own coordinates.
            // The image matrix works in the drawable's own size, which is the bitmap's unless a
            // density scaled it.
            val drawn = layer.view.drawable ?: continue
            val drawnWidth = drawn.intrinsicWidth.takeIf { it > 0 } ?: layer.photo.width
            val drawnHeight = drawn.intrinsicHeight.takeIf { it > 0 } ?: layer.photo.height
            matrix.setScale(drawnWidth.toFloat() / layer.blur.width, drawnHeight.toFloat() / layer.blur.height)
            matrix.postConcat(layer.view.imageMatrix)
            matrix.postConcat(layer.view.matrix)
            matrix.postTranslate(layer.view.left - dx - bounds.left, layer.view.top - dy - bounds.top)
            layer.shader.setLocalMatrix(matrix)
            photoPaint.shader = layer.shader
            photoPaint.alpha = (opacity * 255).toInt().coerceIn(0, 255)
            canvas.drawRoundRect(shape, cornerRadius, cornerRadius, photoPaint)
        }
        canvas.drawRoundRect(shape, cornerRadius, cornerRadius, shadePaint)
        canvas.drawRoundRect(shape, cornerRadius, cornerRadius, veilPaint)
        val inset = edgeWidth / 2
        shape.inset(inset, inset)
        canvas.drawRoundRect(shape, cornerRadius - inset, cornerRadius - inset, edgePaint)
    }

    override fun setAlpha(alpha: Int) = Unit

    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    private companion object {
        /** Under the white veil, so that white text reads on the brightest part of any photo where
         *  the buttons are: measured on the six photos, that part is at most 17% luminance. */
        const val SHADE = 0x4D05070A
    }
}
