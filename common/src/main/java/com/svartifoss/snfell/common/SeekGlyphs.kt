package com.svartifoss.snfell.common

import androidx.annotation.DrawableRes
import kotlin.math.abs

/**
 * The glyph of a seek chip: a circular arrow with the number of seconds drawn inside it.
 *
 * The quick panel's seek block used to label its chips "−30 −10 +10 +30", which reads as arithmetic
 * and not as an instruction, and as text it was set on whatever the album behind it happened to be.
 * These are the Material "replay" and "forward" arrows, the glyphs every media player has taught
 * people to read as "back" and "forward" by this many seconds, so one shape says both the
 * direction and the amount.
 *
 * Material draws them for 5, 10 and 30 seconds. The 15 is ours, put together from its digits,
 * because many players move by 15 and a button that follows the player has to say so. No other
 * amount has a glyph, and both lookups return null for one rather than a near miss: a chip that
 * draws ten seconds while jumping by twenty is worse than no chip.
 */
object SeekGlyphs {

    /** Every amount with an arrow. */
    val SECONDS = listOf(5, 10, 15, 30)

    /** The amount with an arrow that is closest to [seconds], for a button that then moves by it. */
    fun nearest(seconds: Int): Int = SECONDS.minBy { abs(it - seconds) }

    /** The arrow for jumping back by [seconds], or null when there is none for that amount. */
    @DrawableRes
    fun back(seconds: Int): Int? = when (seconds) {
        5 -> R.drawable.action_replay_5
        10 -> R.drawable.action_replay_10
        15 -> R.drawable.action_replay_15
        30 -> R.drawable.action_replay_30
        else -> null
    }

    /** The arrow for jumping forward by [seconds], or null when there is none for that amount. */
    @DrawableRes
    fun forward(seconds: Int): Int? = when (seconds) {
        5 -> R.drawable.action_forward_5
        10 -> R.drawable.action_forward_10
        15 -> R.drawable.action_forward_15
        30 -> R.drawable.action_forward_30
        else -> null
    }

    /** The arrow for a signed jump: negative goes back. */
    @DrawableRes
    fun forOffset(seconds: Int): Int? =
            if (seconds < 0) back(-seconds) else forward(seconds)

    /** What a button that jumps by any amount shows: the arrow, or two plain ones without a number. */
    @DrawableRes
    fun forAction(seconds: Int): Int = forOffset(seconds)
            ?: if (seconds < 0) R.drawable.action_rewind else R.drawable.action_fast_forward
}
