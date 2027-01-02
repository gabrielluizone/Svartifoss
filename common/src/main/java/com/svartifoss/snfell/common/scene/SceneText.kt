package com.svartifoss.snfell.common.scene

import android.graphics.Matrix
import android.graphics.Path
import android.graphics.Shader
import android.graphics.SweepGradient
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import java.text.Bidi
import kotlin.math.PI
import kotlin.math.pow

// The letters some scenes draw by themselves, because the drawing is made of them.

private const val DEGREES = 180f / PI.toFloat()

/** Whether [text] is read from the right, where its first letter is then. */
internal fun readsFromRight(text: String): Boolean =
        !Bidi(text, Bidi.DIRECTION_DEFAULT_LEFT_TO_RIGHT).baseIsLeftToRight()

/** Whether the letters of [text] hang together, so that none of them can stand alone. */
internal fun joinsLetters(text: String): Boolean =
        text.any { it in '\u0600'..'\u0DFF' || it in '\u0F00'..'\u109F' || it in '\u1780'..'\u18AF' }

/** What the letters of a text cover at size 1, from its start and its baseline. */
internal class Ink(val left: Float, val width: Float, val above: Float, val below: Float)

/**
 * A line of text on a circle around the middle of the screen, fitted to it once. It is always drawn
 * whole, or the letters of some scripts would come apart.
 */
internal class ArcText(
        pen: ScenePen, text: String, lettering: Lettering,
        private val radius: Float,
        /** Where the middle of the text is, in degrees from three o'clock. */
        private val middle: Float,
        /** How many degrees it may take. */
        span: Float,
        min: Float = SceneMath.LEAST_TEXT,
        /** Which way it runs. Letters that run the other way stand with their heads to the middle. */
        private val clockwise: Boolean = true
) {
    private val fitting = fit(pen, text, lettering, radius * span / DEGREES, min)
    private val written = if (text.isEmpty()) "" else pen.cut(text, fitting, radius * span / DEGREES)
    private val width = if (written.isEmpty()) 0f else pen.widthOf(written, fitting)

    // Longer than any text on it, whose middle is the middle of the path.
    private val path = Path().apply {
        val sweep = if (clockwise) PATH else -PATH
        addArc(CENTER - radius, CENTER - radius, CENTER + radius, CENTER + radius, middle - sweep / 2f, sweep)
    }
    private val from = (radius * PATH / DEGREES - width - fitting.tracking) / 2f

    /** How many degrees it takes. */
    private val sweep = width / radius * DEGREES

    fun draw(pen: ScenePen, color: Int) {
        if (written.isEmpty()) return
        plate(pen)
        pen.textAlong(written, path, from, fitting, color)
    }

    /** The plate that was chosen for the text, bent like the line it lies under. */
    private fun plate(pen: ScenePen) {
        val color = fitting.effects?.plate ?: return
        if (color == 0) return
        // The middle of the letters is a little above the line they stand on, which is further out
        // where their heads point away from the middle of the screen.
        val at = radius + fitting.size * if (clockwise) .33f else -.33f
        val wide = sweep + fitting.size * .5f / radius * DEGREES
        pen.canvas.drawArc(CENTER - at, CENTER - at, CENTER + at, CENTER + at, middle - wide / 2f, wide, false,
                pen.stroke(color, fitting.size * 1.25f))
    }

    /**
     * What lights it in the order it is read in, one letter after the other. Ask [Light.at] for each
     * frame how it looks at that point.
     */
    inner class Light(private val lit: Int, private val unlit: Int) {
        private val forward = clockwise != readsFromRight(written)
        private var shown = lit
        private var shader = lightOf(lit)
        private val turn = Matrix()

        private fun lightOf(lit: Int): Shader = if (forward) {
            SweepGradient(CENTER, CENTER, intArrayOf(lit, lit, unlit, unlit), floatArrayOf(0f, .5f - SOFT / 360f, .5f, 1f))
        } else {
            SweepGradient(CENTER, CENTER, intArrayOf(unlit, unlit, lit, lit), floatArrayOf(0f, .5f, .5f + SOFT / 360f, 1f))
        }

        /** With [share] of it lit, in [ink] where a colour was chosen for that. */
        fun draw(pen: ScenePen, share: Float, ink: Int? = null) {
            if (written.isEmpty()) return
            plate(pen)
            pen.textAlong(written, path, from, fitting, at(share, ink ?: lit))
        }

        private fun at(share: Float, ink: Int): Shader {
            if (ink != shown) {
                shown = ink
                shader = lightOf(ink)
            }
            // The edge is in the middle of the gradient, as far as it can be from where it starts over.
            turn.setRotate(edgeOf(middle, sweep, share, forward) - 180f, CENTER, CENTER)
            shader.setLocalMatrix(turn)
            return shader
        }
    }

    internal companion object {
        private const val PATH = 340f

        /** The degrees a letter takes to light up, about its own width. */
        const val SOFT = 7f

        /**
         * Where the unlit part of a text begins once [share] of it is lit, for one around [middle]
         * that takes [sweep] degrees. Nothing is lit at 0 and all of it is at 1.
         */
        fun edgeOf(middle: Float, sweep: Float, share: Float, forward: Boolean): Float {
            val lit = share * (sweep + SOFT) - sweep / 2f
            return if (forward) middle + lit else middle - lit
        }

        /** Smaller down to [min]. The space between the letters goes faster than their size. */
        private fun fit(pen: ScenePen, text: String, lettering: Lettering, room: Float, min: Float): Lettering {
            var fitting = lettering
            while (fitting.size > min && pen.widthOf(text, fitting) > room) {
                val size = maxOf(fitting.size - .5f, min)
                fitting = Lettering(lettering.font, size, lettering.tracking * (size / lettering.size).pow(1.8f),
                        lettering.effects)
            }
            return if (pen.widthOf(text, fitting) <= room) fitting
                    else Lettering(lettering.font, fitting.size, minOf(fitting.tracking, .4f), lettering.effects)
        }
    }
}
