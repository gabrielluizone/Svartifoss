package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.color.Legibility

/**
 * The colour somebody gave an icon.
 *
 * The same icon lies on a black screen in one theme and on a pale pill in the next, and no colour
 * reads on both. While [adapts] is on, the colour has two variants of one hue: [onDark] for dark
 * grounds and [onLight] for light ones. With it off, the colour is drawn as it was picked.
 */
data class IconInk(val color: Int, val adapts: Boolean = true) {

    /** The colour itself where it already reads on a dark ground, and a lighter tone of it if not. */
    val onDark: Int by lazy(LazyThreadSafetyMode.PUBLICATION) { on(DARK_GROUND, Legibility.TEXT) }

    /** The same for a light ground, with a darker tone. */
    val onLight: Int by lazy(LazyThreadSafetyMode.PUBLICATION) { on(LIGHT_GROUND, Legibility.TEXT) }

    /**
     * What to draw the icon in where the surface would have used [designed].
     *
     * The ink a surface chose says what it lies on: a light one only reads on something darker, and
     * the other way round. A caller that knows its [ground] passes it, and the variant then moves on
     * until it reads there too. The transparency of [designed] is kept, since that is how a button
     * says that it is off.
     */
    fun over(designed: Int, ground: Int? = null): Int {
        val ink = when {
            !adapts -> color
            ground != null -> {
                val variant = if (Legibility.prefersDarkInk(ground)) onLight else onDark
                Legibility.on(variant, ground, Legibility.GLYPH)
            }
            Legibility.luminance(designed) < Legibility.INK_PIVOT_LUMINANCE -> onLight
            else -> onDark
        }
        return (designed and ALPHA) or (ink and ALPHA.inv())
    }

    private fun on(ground: Int, ratio: Double): Int =
            if (adapts) Legibility.on(color or ALPHA, ground, ratio) else color or ALPHA

    companion object {
        private const val ALPHA = 0xFF000000.toInt()

        /** What most dark and light surfaces of the watch come close to. */
        const val DARK_GROUND = 0xFF202020.toInt()
        const val LIGHT_GROUND = 0xFFEDEDED.toInt()
    }
}

/** [IconInk.over] for an icon that may have no colour of its own, which keeps the designed one. */
fun IconInk?.over(designed: Int, ground: Int? = null): Int = this?.over(designed, ground) ?: designed
