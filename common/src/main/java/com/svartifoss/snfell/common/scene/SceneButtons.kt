package com.svartifoss.snfell.common.scene

import com.svartifoss.snfell.common.TransportColors
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.common.glass.GlassShape

/**
 * The room a scene leaves for playback buttons: a circle for play, and a pill that previous and next
 * share. The scene does not draw them. Each app does, with the code that draws the buttons of its
 * other layouts, so every style they come in is also one of these.
 *
 * All of it is in dp of the drawing.
 */
class SceneButtons(val play: GlassShape, val steps: GlassShape) {
    /** Where the icon of previous or next has its middle. */
    fun stepX(next: Boolean): Float = steps.centerX + (if (next) 1f else -1f) * steps.width * .258f

    val playIcon: Float = play.width * .516f
    val stepIcon: Float = steps.height * .68f

    /** The line of the progress goes round inside the play button. */
    val ring: Float = play.half - RING_INSET

    /**
     * What answers to a finger for previous or next, on a screen where one dp of the drawing is
     * [scale] dp. Each has half of the pill, and more where that is less than a finger needs.
     */
    fun touch(next: Boolean, scale: Float): GlassShape {
        val least = LEAST_TOUCH / scale
        val high = maxOf(steps.height, least) / 2f
        val wide = maxOf(steps.width / 2f, least)
        val left = if (next) steps.centerX else steps.centerX - wide
        return GlassShape(left, steps.centerY - high, left + wide, steps.centerY + high, 0f)
    }

    companion object {
        const val RING_WIDTH = 2.6f
        private const val RING_INSET = 4f

        /** How strong the part of the ring is that is still to come. */
        const val RING_REST = .2f

        /** The least a control has to measure, by the quality guideline for watches. */
        private const val LEAST_TOUCH = 48f

        /**
         * The colour of the part of the ring that has been heard: that of the [progress], where it can
         * be told from the button. Through one that is not opaque any cover can be seen, and only its
         * ink was made to be read on that.
         */
        fun heard(colors: TransportColors, progress: Int): Int =
                if (colors.fill ushr 24 == 0xFF) Legibility.on(progress, colors.fill, Legibility.GLYPH)
                else colors.ink
    }
}
