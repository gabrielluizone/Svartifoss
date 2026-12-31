package com.svartifoss.snfell.common.glass

import com.svartifoss.snfell.common.color.Legibility
import kotlin.math.roundToInt

/**
 * What a piece of glass is coloured with, and the colour of the icon on it. [next] is the pair it
 * is turning into and [turned] how far it has got, for the button that changes with the music.
 */
data class GlassTint(
        val color: Int, val ink: Int, val next: GlassTint? = null, val turned: Float = 0f
) {
    val shownColor: Int get() = next?.let { mix(color, it.color, turned) } ?: color

    /** The icon changes late and fast. A dark one can still be read on glass that is half way to dark. */
    val shownInk: Int get() = next?.let { mix(ink, it.ink, (turned - INK_TURN) * 4f + .5f) } ?: ink

    fun towards(other: GlassTint, amount: Float): GlassTint = when {
        amount <= 0f -> this
        amount >= 1f -> other
        else -> copy(next = other, turned = amount)
    }

    companion object {
        private const val WHITE_INK = 0xFFF5F5F5.toInt()
        private const val INK_TURN = .7f

        /** Light glass and the dark icon on it. */
        fun light(accent: Int) =
                GlassTint(Legibility.withTone(accent, 80.0), Legibility.withTone(accent, 12.0))

        /** Dark glass and the white icon on it. */
        fun dark(accent: Int) = GlassTint(Legibility.withTone(accent, 40.0), WHITE_INK)

        /** What a sheet that all the buttons lie on is coloured with, and the icons that are nothing
         *  but icons there. It is nearer to white or black than a button, as play lies on it. */
        fun sheet(tone: GlassTone, accent: Int): GlassTint = if (tone == GlassTone.LIGHT) {
            GlassTint(Legibility.withTone(accent, 94.0), Legibility.withTone(accent, 20.0))
        } else {
            GlassTint(Legibility.withTone(accent, 12.0), Legibility.withTone(accent, 90.0))
        }

        /** What a shortcut in this [tone] is coloured with. */
        fun of(tone: GlassTone, accent: Int): GlassTint =
                if (tone == GlassTone.LIGHT) light(accent) else dark(accent)

        internal fun mix(from: Int, to: Int, amount: Float): Int {
            val t = amount.coerceIn(0f, 1f)
            fun part(shift: Int): Int {
                val a = from ushr shift and 0xFF
                val b = to ushr shift and 0xFF
                return (a + (b - a) * t).roundToInt() shl shift
            }
            return part(24) or part(16) or part(8) or part(0)
        }
    }
}
