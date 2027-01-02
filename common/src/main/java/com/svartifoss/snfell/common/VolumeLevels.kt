package com.svartifoss.snfell.common

import kotlin.math.roundToInt
import kotlin.math.sign

/**
 * The volume as the output really has it: a row of levels, 15 or 25 of them on most phones.
 *
 * A change smaller than one level is not heard, so what moves the volume by steps moves it by
 * levels. The phone says how many there are (`MusicState.volumeLevels`) and both devices turn a
 * fraction into a level in the same way, which is what lets the watch draw the new level before
 * the phone has answered.
 */
object VolumeLevels {

    /** About how many steps of the crown cross the whole range. An output with many more levels
     *  than this, such as a speaker with a hundred, would take a minute to turn up one by one. */
    private const val STEPS_ACROSS = 25f

    /** The level that [volume], from 0 to 1, stands for. */
    fun levelOf(volume: Float, levels: Int): Int =
            if (volume.isNaN()) 0 else (volume.coerceIn(0f, 1f) * levels).roundToInt()

    /** [volume] after [steps] steps of the crown, down when negative. */
    fun stepped(volume: Float, steps: Int, levels: Int): Float {
        if (levels <= 0) return volume
        val stride = (levels / STEPS_ACROSS).roundToInt().coerceAtLeast(1)
        return (levelOf(volume, levels) + steps * stride).coerceIn(0, levels) / levels.toFloat()
    }

    /** [volume] after a button that changes it by [change]: one level at least, since a press that
     *  asks for less would do nothing. */
    fun changedBy(volume: Float, change: Float, levels: Int): Float {
        if (levels <= 0) return (volume + change).coerceIn(0f, 1f)
        val from = levelOf(volume, levels)
        val to = levelOf(volume + change, levels)
        return (if (to != from) to else from + change.sign.toInt())
                .coerceIn(0, levels) / levels.toFloat()
    }
}
