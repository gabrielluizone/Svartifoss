package com.svartifoss.snfell.common.glass

import android.graphics.Path
import android.graphics.RectF
import kotlin.math.cos
import kotlin.math.sin

private const val STEP_DEGREES = 3

/** Adds the outline of [shape] to this path, or the one that lies [inset] dp inside it. */
fun Path.addOutline(shape: GlassShape, inset: Float = 0f) {
    if (shape.lobes != null) {
        for (degrees in 0 until 360 step STEP_DEGREES) {
            val angle = Math.toRadians(degrees.toDouble()).toFloat()
            val reach = shape.reachAt(angle) - inset
            val x = shape.centerX + reach * sin(angle)
            val y = shape.centerY - reach * cos(angle)
            if (degrees == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
        return
    }
    fun corner(radius: Float) = (minOf(radius, shape.half) - inset).coerceAtLeast(0f)
    val corners = floatArrayOf(shape.topLeft, shape.topRight, shape.bottomRight, shape.bottomLeft)
    addRoundRect(RectF(shape.left + inset, shape.top + inset, shape.right - inset, shape.bottom - inset),
            FloatArray(8) { corner(corners[it / 2]) }, Path.Direction.CW)
}
