package com.svartifoss.snfell.common

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import com.svartifoss.snfell.common.buttonconfig.ButtonInfo
import com.svartifoss.snfell.common.buttonconfig.GESTURE_DOUBLE_TAP
import com.svartifoss.snfell.common.buttonconfig.GESTURE_LONG_TAP
import com.svartifoss.snfell.common.buttonconfig.GESTURE_SINGLE_TAP
import com.svartifoss.snfell.common.buttonconfig.SpecialButtonCodes
import kotlin.math.cos
import kotlin.math.sin

/** Where on the watch a gesture is made. */
enum class GesturePlace {
    CENTER, LEFT, TOP, RIGHT, BOTTOM,
    SWIPE_UP, SWIPE_DOWN, SWIPE_LEFT,

    /** The system's own way back. No control has it, but the lesson has to show it. */
    SWIPE_RIGHT,
    MINI_BUTTON_1, MINI_BUTTON_2, MINI_BUTTON_3,
    CROWN, CROWN_CLOCKWISE, CROWN_COUNTERCLOCKWISE,

    /** Any button on the case. The watch does not say where it is. */
    SIDE_BUTTON,

    /** A movement of the hand, which is made nowhere on the watch. */
    HAND;

    companion object {
        /** The place of a configurable control, or null for one that is not on the player. */
        fun of(input: ButtonInfo): GesturePlace? = when {
            input.buttonCode == SpecialButtonCodes.TURN_ROTARY_CW -> CROWN_CLOCKWISE
            input.buttonCode == SpecialButtonCodes.TURN_ROTARY_CCW -> CROWN_COUNTERCLOCKWISE
            input.physicalButton -> SIDE_BUTTON
            else -> when (input.buttonCode) {
                ScreenQuadrant.LEFT -> LEFT
                ScreenQuadrant.TOP -> TOP
                ScreenQuadrant.RIGHT -> RIGHT
                ScreenQuadrant.BOTTOM -> BOTTOM
                CenterButton.TAP -> CENTER
                SwipeGesture.UP -> SWIPE_UP
                SwipeGesture.DOWN -> SWIPE_DOWN
                SwipeGesture.LEFT -> SWIPE_LEFT
                ScreenButtons.SLOT_1 -> MINI_BUTTON_1
                ScreenButtons.SLOT_2 -> MINI_BUTTON_2
                ScreenButtons.SLOT_3 -> MINI_BUTTON_3
                DoublePinchGesture.DOUBLE_PINCH, ArmGesture.BUTTON_CODE -> HAND
                else -> null
            }
        }
    }
}

/**
 * A small watch with the place of one gesture lit on it.
 *
 * One drawing for the phone's window of a control, the lesson on the watch and its help screen, so
 * a person who learned one of them can read the others. Everything is measured on a square of 100
 * units. Only a drawing: the words beside it are what a screen reader reads.
 */
class GestureFigure(private val glass: Glass = Glass.BLACK) {

    /** The colours of the watch itself: its face, its edge and what is on the screen. */
    class Glass(val body: Int, val rim: Int, val content: Int, val buttons: Int) {
        companion object {
            /** As on the wrist, and on the phone in the dark. */
            val BLACK = Glass(0xFF000000.toInt(), 0xFF5A5A5A.toInt(), 0xFF7A7A7A.toInt(), 0xFF3A3A3A.toInt())
        }
    }

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()

    /**
     * Draws into the square at [left], [top] with side [size].
     *
     * [showsPlayer] adds what is on the screen (a title, the play mark and the small buttons),
     * which needs the room the phone has. Without it there is only the glass and the gesture, large
     * enough to read at 20dp on the wrist, and [press] is drawn too: once, twice or held. A null
     * [place] is a control that is not on the player: the watch is drawn and nothing is lit.
     */
    fun draw(
            canvas: Canvas,
            left: Float,
            top: Float,
            size: Float,
            place: GesturePlace?,
            press: Int = GESTURE_SINGLE_TAP,
            accent: Int,
            showsPlayer: Boolean
    ) {
        canvas.save()
        canvas.translate(left, top)
        canvas.scale(size / 100f, size / 100f)

        val hand = place == GesturePlace.HAND
        if (place == GesturePlace.SIDE_BUTTON) {
            fill.color = accent
            canvas.drawRoundRect(88f, 41f, 98f, 59f, 4f, 4f, fill)
        }
        fill.color = glass.body
        canvas.drawCircle(50f, 50f, RADIUS, fill)
        val rim = if (showsPlayer) 2f else 4f
        stroke(if (hand) accent else glass.rim, if (hand) rim * 2f else rim)
        canvas.drawCircle(50f, 50f, RADIUS, line)

        if (showsPlayer) drawPlayer(canvas, place, accent)

        when (place) {
            GesturePlace.CENTER -> if (!showsPlayer) drawPress(canvas, press, accent)
            GesturePlace.HAND -> if (!showsPlayer) drawPress(canvas, GESTURE_DOUBLE_TAP, accent)
            GesturePlace.LEFT -> drawEdge(canvas, 180f, press, accent, showsPlayer)
            GesturePlace.TOP -> drawEdge(canvas, 270f, press, accent, showsPlayer)
            GesturePlace.RIGHT -> drawEdge(canvas, 0f, press, accent, showsPlayer)
            GesturePlace.BOTTOM -> drawEdge(canvas, 90f, press, accent, showsPlayer)
            GesturePlace.SWIPE_LEFT -> drawSwipe(canvas, 0f, accent, showsPlayer)
            GesturePlace.SWIPE_UP -> drawSwipe(canvas, 90f, accent, showsPlayer)
            GesturePlace.SWIPE_RIGHT -> drawSwipe(canvas, 180f, accent, showsPlayer)
            GesturePlace.SWIPE_DOWN -> drawSwipe(canvas, 270f, accent, showsPlayer)
            GesturePlace.CROWN_CLOCKWISE -> drawTurn(canvas, accent, forward = true, back = false)
            GesturePlace.CROWN_COUNTERCLOCKWISE -> drawTurn(canvas, accent, forward = false, back = true)
            GesturePlace.CROWN -> drawTurn(canvas, accent, forward = true, back = true)
            GesturePlace.MINI_BUTTON_1, GesturePlace.MINI_BUTTON_2, GesturePlace.MINI_BUTTON_3 ->
                if (!showsPlayer) drawMiniButtons(canvas, place, accent)
            GesturePlace.SIDE_BUTTON, null -> Unit
        }
        canvas.restore()
    }

    /** What is playing: a title, an artist, the play mark in the middle and the small buttons. */
    private fun drawPlayer(canvas: Canvas, place: GesturePlace?, accent: Int) {
        fill.color = glass.content
        canvas.drawRoundRect(33f, 25f, 67f, 29f, 2f, 2f, fill)
        canvas.drawRoundRect(39f, 33f, 61f, 36f, 1.5f, 1.5f, fill)
        fill.color = if (place == GesturePlace.CENTER) accent else glass.content
        path.rewind()
        path.moveTo(45f, 42f)
        path.lineTo(58f, 50f)
        path.lineTo(45f, 58f)
        path.close()
        canvas.drawPath(path, fill)
        drawMiniButtons(canvas, place, accent)
    }

    private fun drawMiniButtons(canvas: Canvas, place: GesturePlace?, accent: Int) {
        MINI_BUTTONS.forEachIndexed { index, button ->
            fill.color = if (place == button) accent else glass.buttons
            canvas.drawCircle(33f + 17f * index, if (index == 1) 78f else 71f, 7f, fill)
        }
    }

    /** A press in the middle of the glass: one dot, two dots or a bar for one that is held. */
    private fun drawPress(canvas: Canvas, press: Int, accent: Int) {
        fill.color = accent
        when (press) {
            GESTURE_DOUBLE_TAP -> {
                canvas.drawCircle(36f, 50f, 10f, fill)
                canvas.drawCircle(64f, 50f, 10f, fill)
            }
            GESTURE_LONG_TAP -> canvas.drawRoundRect(24f, 40f, 76f, 60f, 10f, 10f, fill)
            else -> canvas.drawCircle(50f, 50f, 12f, fill)
        }
    }

    /** One arc along the edge, a second one inside it for two taps, a filled edge for a hold. */
    private fun drawEdge(
            canvas: Canvas, middle: Float, press: Int, accent: Int, showsPlayer: Boolean) {
        if (showsPlayer) {
            stroke(accent, 7f)
            canvas.drawArc(14f, 14f, 86f, 86f, middle - 32f, 64f, false, line)
            return
        }
        if (press == GESTURE_LONG_TAP) {
            fill.color = accent
            canvas.drawArc(13f, 13f, 87f, 87f, middle - 48f, 96f, false, fill)
            return
        }
        stroke(accent, 11f)
        canvas.drawArc(19f, 19f, 81f, 81f, middle - 38f, 76f, false, line)
        if (press == GESTURE_DOUBLE_TAP) {
            canvas.drawArc(37f, 37f, 63f, 63f, middle - 34f, 68f, false, line)
        }
    }

    /** An arrow across the screen, pointing left and then turned to its direction. */
    private fun drawSwipe(canvas: Canvas, degrees: Float, accent: Int, showsPlayer: Boolean) {
        val width = if (showsPlayer) 5f else 9f
        val head = if (showsPlayer) 11f else 16f
        canvas.save()
        canvas.rotate(degrees, 50f, 50f)
        if (showsPlayer) {
            stroke(glass.body, 13f)
            canvas.drawLine(26f, 50f, 74f, 50f, line)
        }
        stroke(accent, width)
        canvas.drawLine(26f, 50f, 74f, 50f, line)
        canvas.drawLine(26f, 50f, 26f + head, 50f - head, line)
        canvas.drawLine(26f, 50f, 26f + head, 50f + head, line)
        canvas.restore()
    }

    /** An arrow along the edge, on the side of the crown, for one direction or both. */
    private fun drawTurn(canvas: Canvas, accent: Int, forward: Boolean, back: Boolean) {
        stroke(accent, 5f)
        canvas.drawArc(7f, 7f, 93f, 93f, -45f, 90f, false, line)
        if (forward) drawTurnHead(canvas, 45.0, -1)
        if (back) drawTurnHead(canvas, -45.0, 1)
    }

    private fun drawTurnHead(canvas: Canvas, degrees: Double, back: Int) {
        val end = Math.toRadians(degrees)
        val x = 50f + RADIUS * cos(end).toFloat()
        val y = 50f + RADIUS * sin(end).toFloat()
        canvas.drawLine(x, y, x - 1f, y + back * 13f, line)
        canvas.drawLine(x, y, x + 12f, y + back * 3f, line)
    }

    private fun stroke(color: Int, width: Float) {
        line.color = color
        line.strokeWidth = width
    }

    private companion object {
        const val RADIUS = 43f

        val MINI_BUTTONS = listOf(
                GesturePlace.MINI_BUTTON_1, GesturePlace.MINI_BUTTON_2, GesturePlace.MINI_BUTTON_3)
    }
}
