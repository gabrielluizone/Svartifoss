package com.svartifoss.snfell.common.scene

import android.graphics.Canvas

/**
 * How a loose thing in a drawing lies: [turn] degrees around the point [x], [y], then moved by
 * [right] and [down] and made [size] times as large. What is written on it is turned and moved by
 * the same numbers, whoever writes it, so the two cannot come apart.
 */
class ScenePose {
    var turn = 0f
        private set
    var x = SceneMath.CENTER
        private set
    var y = SceneMath.CENTER
        private set
    var right = 0f
        private set
    var down = 0f
        private set
    var size = 1f
        private set

    /** Always true, for [Scene.lies]. */
    fun lie(turn: Float, x: Float, y: Float, right: Float = 0f, down: Float = 0f, size: Float = 1f): Boolean {
        this.turn = turn
        this.x = x
        this.y = y
        this.right = right
        this.down = down
        this.size = size
        return true
    }

    /** Everything drawn on [canvas] after this lies so. [scale] is how large one dp of the drawing is there. */
    fun onto(canvas: Canvas, scale: Float = 1f, left: Float = 0f, top: Float = 0f) {
        canvas.translate(right * scale, down * scale)
        canvas.rotate(turn, left + x * scale, top + y * scale)
        if (size != 1f) canvas.scale(size, size, left + x * scale, top + y * scale)
    }
}
