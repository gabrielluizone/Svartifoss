package com.svartifoss.snfell.common.scene

import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * The numbers the scenes share. Every place and size of a scene is in dp of a round screen
 * [SIZE] dp wide, the one the approved drawings in `tools/new-layouts` were made for. Any other
 * screen draws the same thing smaller or larger.
 */
object SceneMath {
    const val SIZE = 225f
    const val CENTER = SIZE / 2f
    const val RADIUS = SIZE / 2f

    /**
     * The smallest text a scene may write by itself: 10 sp on the smallest watch, which is 192 dp
     * wide. The ordinary lines know their screen and have a floor of their own.
     */
    const val LEAST_TEXT = 11.75f

    /** The same for a title, 12 sp. */
    const val LEAST_TITLE = 14.1f

    fun lerp(from: Float, to: Float, amount: Float): Float = from + (to - from) * amount

    /** 0 below [from], 1 above [to] and an eased step between them. */
    fun smooth(from: Float, to: Float, value: Float): Float {
        val t = ((value - from) / (to - from)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    /** Half the width of the glass at the height [y], with [margin] left free at the edge. */
    fun halfWidth(y: Float, margin: Float = 0f): Float {
        val radius = RADIUS - margin
        val fromCenter = y - RADIUS
        return sqrt(max(0f, radius * radius - fromCenter * fromCenter))
    }

    /** The room of a line of text on [baseline], which the glass narrows at both its ends. */
    fun lineWidth(baseline: Float, size: Float, margin: Float): Float = 2f * min(
            halfWidth(baseline, margin), halfWidth(baseline - size * .75f, margin))
}

/**
 * Numbers that look random and are always the same ones for a song, so that both devices draw the
 * same picture of it. The values are those of `tools/new-layouts/base.js`.
 */
class SongRandom(seed: Int) {
    private var state = seed

    /** Starts again from [seed], for what draws a new scatter each frame without making one. */
    fun reset(seed: Int): SongRandom = apply { state = seed }

    /** The next number, from 0 up to 1. */
    fun next(): Float = nextDouble().toFloat()

    fun nextDouble(): Double {
        state += 0x6D2B79F5
        var t = (state xor (state ushr 15)) * (1 or state)
        t = (t + (t xor (t ushr 7)) * (61 or t)) xor t
        return ((t xor (t ushr 14)).toLong() and 0xFFFFFFFFL) / 4294967296.0
    }

    companion object {
        /** FNV-1a over the letters of the title and the artist. */
        fun seedOf(title: String, artist: String): Int {
            var hash = -2128831035
            val text = title + artist
            var index = 0
            while (index < text.length) {
                val letter = text.codePointAt(index)
                hash = (hash xor letter) * 16777619
                index += Character.charCount(letter)
            }
            return hash
        }

        fun of(title: String, artist: String): SongRandom = SongRandom(seedOf(title, artist))
    }
}
