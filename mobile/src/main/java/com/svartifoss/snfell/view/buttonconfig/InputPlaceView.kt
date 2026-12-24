package com.svartifoss.snfell.view.buttonconfig

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import com.svartifoss.snfell.common.ArmGesture
import com.svartifoss.snfell.common.CenterButton
import com.svartifoss.snfell.common.DoublePinchGesture
import com.svartifoss.snfell.common.ScreenButtons
import com.svartifoss.snfell.common.ScreenQuadrant
import com.svartifoss.snfell.common.SwipeGesture
import com.svartifoss.snfell.common.buttonconfig.ButtonInfo
import com.svartifoss.snfell.common.buttonconfig.SpecialButtonCodes
import kotlin.math.cos
import kotlin.math.sin

/**
 * A small watch that lights the input being set up, so its place is seen and not read.
 *
 * Drawn on a square of 100 units. The watch does not say where its side buttons are, so any of them
 * is drawn as one on the right, and a movement of the hand lights the whole watch.
 */
class InputPlaceView @JvmOverloads constructor(
        context: Context,
        attrs: AttributeSet? = null
) : View(context, attrs) {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()
    private var input: ButtonInfo? = null
    private var accent = 0

    fun show(input: ButtonInfo, accent: Int) {
        this.input = input
        this.accent = accent
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val input = input ?: return
        val size = minOf(width, height)
        canvas.save()
        canvas.translate((width - size) / 2f, (height - size) / 2f)
        canvas.scale(size / 100f, size / 100f)

        val code = input.buttonCode
        val turn = code == SpecialButtonCodes.TURN_ROTARY_CW || code == SpecialButtonCodes.TURN_ROTARY_CCW
        val hand = !input.physicalButton &&
                (code == DoublePinchGesture.DOUBLE_PINCH || code == ArmGesture.BUTTON_CODE)

        if (input.physicalButton && !turn) {
            fill.color = accent
            canvas.drawRoundRect(88f, 41f, 98f, 59f, 4f, 4f, fill)
        }
        fill.color = BODY
        canvas.drawCircle(50f, 50f, 43f, fill)
        stroke(if (hand) accent else RIM, if (hand) 4f else 2f)
        canvas.drawCircle(50f, 50f, 43f, line)

        // What is playing: a title, an artist and the play mark in the middle.
        fill.color = DIM
        canvas.drawRoundRect(33f, 25f, 67f, 29f, 2f, 2f, fill)
        canvas.drawRoundRect(39f, 33f, 61f, 36f, 1.5f, 1.5f, fill)
        fill.color = if (!input.physicalButton && code == CenterButton.TAP) accent else DIM
        path.rewind()
        path.moveTo(45f, 42f)
        path.lineTo(58f, 50f)
        path.lineTo(45f, 58f)
        path.close()
        canvas.drawPath(path, fill)

        for ((index, slot) in listOf(ScreenButtons.SLOT_1, ScreenButtons.SLOT_2, ScreenButtons.SLOT_3).withIndex()) {
            fill.color = if (!input.physicalButton && code == slot) accent else FAINT
            canvas.drawCircle(33f + 17f * index, if (index == 1) 78f else 71f, 7f, fill)
        }

        when {
            turn -> drawTurn(canvas, clockwise = code == SpecialButtonCodes.TURN_ROTARY_CW)
            input.physicalButton -> Unit
            code in ScreenQuadrant.LEFT..ScreenQuadrant.BOTTOM -> {
                // Left, top, right and bottom are numbered clockwise from the left.
                stroke(accent, 7f)
                canvas.drawArc(14f, 14f, 86f, 86f, 180f + 90f * code - 32f, 64f, false, line)
            }
            code == SwipeGesture.UP -> drawSwipe(canvas, 90f)
            code == SwipeGesture.DOWN -> drawSwipe(canvas, 270f)
            code == SwipeGesture.LEFT -> drawSwipe(canvas, 0f)
        }
        canvas.restore()
    }

    /** An arrow across the screen, pointing left and then turned to its direction. */
    private fun drawSwipe(canvas: Canvas, degrees: Float) {
        canvas.save()
        canvas.rotate(degrees, 50f, 50f)
        stroke(BODY, 13f)
        canvas.drawLine(26f, 50f, 74f, 50f, line)
        stroke(accent, 5f)
        canvas.drawLine(26f, 50f, 74f, 50f, line)
        canvas.drawLine(26f, 50f, 37f, 39f, line)
        canvas.drawLine(26f, 50f, 37f, 61f, line)
        canvas.restore()
    }

    /** An arrow along the edge, on the side of the crown. */
    private fun drawTurn(canvas: Canvas, clockwise: Boolean) {
        stroke(accent, 5f)
        canvas.drawArc(7f, 7f, 93f, 93f, -45f, 90f, false, line)
        val end = Math.toRadians(if (clockwise) 45.0 else -45.0)
        val x = 50f + 43f * cos(end).toFloat()
        val y = 50f + 43f * sin(end).toFloat()
        val back = if (clockwise) -1 else 1
        canvas.drawLine(x, y, x - 1f, y + back * 13f, line)
        canvas.drawLine(x, y, x + 12f, y + back * 3f, line)
    }

    private fun stroke(color: Int, width: Float) {
        line.color = color
        line.strokeWidth = width
    }

    private companion object {
        // The watch is black in both themes, as it is on the wrist.
        const val BODY = 0xFF000000.toInt()
        const val RIM = 0xFF5A5A5A.toInt()
        const val DIM = 0xFF7A7A7A.toInt()
        const val FAINT = 0xFF3A3A3A.toInt()
    }
}
