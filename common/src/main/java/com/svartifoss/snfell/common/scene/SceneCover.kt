package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Shader
import kotlin.math.max
import kotlin.math.min

/** A cover as the scenes cut it: always from the square in its middle. */
class SceneCover(val bitmap: Bitmap) {
    private val side = min(bitmap.width, bitmap.height)
    private val left = (bitmap.width - side) / 2f
    private val top = (bitmap.height - side) / 2f

    /**
     * Fills whatever is drawn with the cover, as if it lay on the rectangle at [x], [y] and covered
     * all of it. [zoom] enlarges it further. [focusX] and [focusY] say which part of the cover is
     * in the middle.
     */
    fun shader(
            x: Float, y: Float, width: Float, height: Float,
            zoom: Float = 1f, focusX: Float = .5f, focusY: Float = .5f
    ): Shader = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
        val scale = max(width, height) / side * zoom
        val shownWidth = width / scale
        val shownHeight = height / scale
        val fromLeft = (side * focusX - shownWidth / 2f).coerceIn(0f, side - shownWidth)
        val fromTop = (side * focusY - shownHeight / 2f).coerceIn(0f, side - shownHeight)
        setLocalMatrix(Matrix().apply {
            setTranslate(-left - fromLeft, -top - fromTop)
            postScale(scale, scale)
            postTranslate(x, y)
        })
    }

    override fun equals(other: Any?): Boolean = other is SceneCover && other.bitmap === bitmap
    override fun hashCode(): Int = System.identityHashCode(bitmap)
}
