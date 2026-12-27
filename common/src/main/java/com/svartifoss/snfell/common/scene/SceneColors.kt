package com.svartifoss.snfell.common.scene

import com.svartifoss.snfell.common.color.Hct
import com.svartifoss.snfell.common.color.HctSolver
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.common.color.SchemeProvenance
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * One of the player's three colours, at the lightness a scene asks for.
 *
 * A Material palette already knows its own tones. Any other colour keeps its hue, and its strength
 * within the limits the approved drawings used: without them the dark tones came out stronger than
 * what was approved.
 */
class SceneTones(private val color: Int) {
    private val source = SchemeProvenance.sourceOf(color or OPAQUE)
    private val hue: Double
    private val chroma: Double
    // The thread that makes the pictures and the one that draws ask for the same tones, and either
    // may write one twice.
    private val made = IntArray(101)

    init {
        val hct = Hct.fromInt(color or OPAQUE)
        hue = hct.hue
        chroma = hct.chroma
    }

    operator fun get(tone: Int): Int {
        if (made[tone] == 0) {
            made[tone] = source?.atTone(tone.toDouble())
                    ?: HctSolver.solveToInt(hue, chromaAt(tone, chroma), tone.toDouble())
        }
        return made[tone]
    }

    companion object {
        private const val OPAQUE = 0xFF shl 24

        internal fun chromaAt(tone: Int, chroma: Double): Double {
            // A cover without colour stays without colour.
            val grey = chroma < 6.0
            fun atLeast(floor: Double) = if (grey) chroma else max(chroma, floor)
            return when {
                tone >= 85 -> min(chroma, 34.0)
                tone >= 75 -> if (grey) chroma else max(min(chroma, 64.0), 28.0)
                tone >= 65 -> atLeast(48.0)
                tone >= 55 -> atLeast(56.0)
                tone >= 45 -> atLeast(60.0)
                tone >= 35 -> atLeast(44.0)
                tone >= 25 -> min(chroma, 40.0)
                tone >= 16 -> min(chroma, 30.0)
                tone >= 9 -> min(chroma, 22.0)
                else -> min(chroma, 14.0)
            }
        }
    }
}

/** The colours a scene is drawn with, which are the ones the player's colour settings give. */
class SceneColors(val main: Int, val second: Int, val third: Int) {
    val m = SceneTones(main)
    val s = SceneTones(second)
    val t = SceneTones(third)

    override fun equals(other: Any?): Boolean = other is SceneColors &&
            other.main == main && other.second == second && other.third == third

    override fun hashCode(): Int = (main * 31 + second) * 31 + third

    companion object {
        /** [from] moved towards [to], as the drawings mix their colours: in plain RGB. */
        fun mix(from: Int, to: Int, amount: Float): Int {
            fun part(shift: Int): Int {
                val a = from ushr shift and 0xFF
                val b = to ushr shift and 0xFF
                return (a + (b - a) * amount).roundToInt().coerceIn(0, 255) shl shift
            }
            return 0xFF shl 24 or part(16) or part(8) or part(0)
        }

        /**
         * How much black small text in [ink] needs over [ground] to be read, and no less than
         * [drawn]. A light cover gets more of it than a dark one.
         */
        fun veil(ground: Int, drawn: Float, ink: Int = Legibility.WHITE): Float {
            var alpha = drawn
            while (alpha < 1f) {
                val under = mix(ground, Legibility.BLACK, alpha)
                if (Legibility.meets(Legibility.composite(ink, under), under, Legibility.TEXT)) return alpha
                alpha += .01f
            }
            return 1f
        }

        /** [color] with [alpha] from 0 to 1. */
        fun faded(color: Int, alpha: Float): Int =
                (color and 0xFFFFFF) or ((alpha * 255f).roundToInt().coerceIn(0, 255) shl 24)
    }
}
