package com.svartifoss.snfell.common.meter

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/**
 * The rosette around the mouth of the Acoustic layout: [PIECES] diamonds between two circles, and a
 * small triangle on each side of every seam, which light up one after another.
 *
 * Lengths are those of the drawn layouts, on a screen 225 across. A `scale` turns them into those of
 * the screen it is drawn on.
 */
object Rosette {
    const val PIECES = 60

    /** Each piece is lit in three steps: its diamond, then the triangle above the seam, then below. */
    const val STEPS = PIECES * 3

    const val INSIDE = 93.2f
    const val OUTSIDE = 105.4f
    internal const val MIDDLE = (INSIDE + OUTSIDE) / 2f
    private const val SEAM = .05f
    private const val AROUND = 2f * PI.toFloat()
    private const val DEGREES = 360f / AROUND

    /** How many steps are lit [heard] of the way through. */
    fun stepsAt(heard: Float?): Int = if (heard == null) 0
            else floor(heard.coerceIn(0f, 1f) * STEPS + .5f).toInt()

    /**
     * Every piece around ([cx], [cy]), lit as far as [steps] and waiting to be past it. The diamonds
     * take [odd] and [even] by turns and the triangles [seam]. [paint] fills, and [path] is scratch.
     */
    fun draw(
            canvas: Canvas, paint: Paint, path: Path, cx: Float, cy: Float, scale: Float,
            steps: Int, odd: Int, even: Int, seam: Int
    ) {
        fun x(radius: Float, turn: Float) = cx + radius * scale * sin(turn)
        fun y(radius: Float, turn: Float) = cy - radius * scale * cos(turn)
        for (piece in 0 until PIECES) {
            val from = piece * AROUND / PIECES
            val to = from + AROUND / PIECES
            val middle = (from + to) / 2f
            path.rewind()
            path.moveTo(x(INSIDE, middle), y(INSIDE, middle))
            path.lineTo(x(MIDDLE, to - .006f), y(MIDDLE, to - .006f))
            path.lineTo(x(OUTSIDE, middle), y(OUTSIDE, middle))
            path.lineTo(x(MIDDLE, from + .006f), y(MIDDLE, from + .006f))
            path.close()
            paint.color = faded(if (piece % 2 == 1) odd else even, if (steps > piece * 3) 1f else .17f)
            canvas.drawPath(path, paint)
            for (inner in 0..1) {
                val foot = if (inner == 0) INSIDE else OUTSIDE
                val tip = MIDDLE + if (inner == 0) -1.6f else 1.6f
                // The one above the seam, outside, is lit before the one below it.
                val lit = steps > piece * 3 + if (inner == 0) 2 else 1
                path.rewind()
                path.moveTo(x(foot, to - SEAM), y(foot, to - SEAM))
                path.lineTo(x(foot, to + SEAM), y(foot, to + SEAM))
                path.lineTo(x(tip, to), y(tip, to))
                path.close()
                paint.color = faded(seam, if (lit) .8f else .11f)
                canvas.drawPath(path, paint)
            }
        }
    }

    /**
     * Makes [path] what of the ring is lit at [steps], for a drawing that shows a lit rosette only
     * there. Its ends run between the shapes and not through them.
     */
    fun litPart(path: Path, steps: Int, cx: Float, cy: Float, scale: Float) {
        path.rewind()
        if (steps <= 0) return
        if (steps >= STEPS) {
            path.addCircle(cx, cy, (OUTSIDE + 2f) * scale, Path.Direction.CW)
            return
        }
        fun x(radius: Float, turn: Float) = cx + radius * scale * sin(turn)
        fun y(radius: Float, turn: Float) = cy - radius * scale * cos(turn)
        val diamonds = (steps + 2) / 3
        val turn = diamonds * AROUND / PIECES
        val out = OUTSIDE + 1f
        val inside = INSIDE - 1f
        // The band over the lit diamonds, with the seams between them, and no triangle at either end.
        path.moveTo(x(inside, SEAM), y(inside, SEAM))
        path.lineTo(x(MIDDLE, 0f), y(MIDDLE, 0f))
        path.lineTo(x(out, SEAM), y(out, SEAM))
        path.arcTo(cx - out * scale, cy - out * scale, cx + out * scale, cy + out * scale,
                SEAM * DEGREES - 90f, (turn - 2 * SEAM) * DEGREES, false)
        path.lineTo(x(MIDDLE, turn), y(MIDDLE, turn))
        path.lineTo(x(inside, turn - SEAM), y(inside, turn - SEAM))
        path.arcTo(cx - inside * scale, cy - inside * scale, cx + inside * scale, cy + inside * scale,
                (turn - SEAM) * DEGREES - 90f, -(turn - 2 * SEAM) * DEGREES, false)
        path.close()
        // Then the two at the seam after the last diamond, the upper one first.
        fun seam(foot: Float) {
            path.moveTo(x(foot, turn - SEAM), y(foot, turn - SEAM))
            path.lineTo(x(foot, turn + SEAM), y(foot, turn + SEAM))
            path.lineTo(x(MIDDLE, turn), y(MIDDLE, turn))
            path.close()
        }
        if ((steps + 1) / 3 == diamonds) seam(out)
        if (steps / 3 == diamonds) seam(inside)
    }
}
