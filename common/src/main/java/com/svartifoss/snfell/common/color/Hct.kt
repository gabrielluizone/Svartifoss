/*
 * Ported to Kotlin from Material Color Utilities (hct/Hct.java, palettes/TonalPalette.java,
 * dislike/DislikeAnalyzer.java), https://github.com/material-foundation/material-color-utilities
 *
 * Copyright 2021 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.svartifoss.snfell.common.color

import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

/**
 * A colour described by hue, chroma and tone - the space Material You's dynamic colour works in.
 *
 * Hue and chroma come from CAM16, so two colours of equal chroma *look* equally colourful whatever
 * their hue, and tone is CIE L*, so two colours of equal tone look equally light. HSL has neither
 * property: a "saturation 0.5, lightness 0.6" yellow and blue differ wildly in both, which is the
 * root of the album colours that came out too strong on one cover and too dark on the next.
 *
 * Deliberately *not* a data class: equality is identity, as in the reference, which
 * [TemperatureCache] relies on to key its table.
 */
class Hct private constructor(private val argb: Int) {
    val hue: Double
    val chroma: Double
    val tone: Double

    init {
        val cam = Cam16.fromInt(argb)
        hue = cam.hue
        chroma = cam.chroma
        tone = ColorMath.lstarFromArgb(argb)
    }

    fun toInt(): Int = argb

    companion object {
        /** The colour at [hue], [chroma] and [tone]; chroma is reduced if that one does not exist. */
        fun from(hue: Double, chroma: Double, tone: Double): Hct =
                Hct(HctSolver.solveToInt(hue, chroma, tone))

        fun fromInt(argb: Int): Hct = Hct(argb)
    }
}

/**
 * Every tone of one hue at one chroma - the column of a Material palette.
 *
 * The reference also computes a "key colour" here; nothing in this app reads it, so it is left out.
 * The one other behaviour left out is its special case for tone 99 of a yellow hue, which averages
 * tones 98 and 100: no role in this app asks for tone 99.
 */
class TonalPalette private constructor(val hue: Double, val chroma: Double) {

    // Read from the main thread, Palette callbacks and the Tile service alike.
    private val cache = ConcurrentHashMap<Int, Int>()

    /** The colour at an integer [tone], 0..100. */
    fun tone(tone: Int): Int = cache.getOrPut(tone) {
        HctSolver.solveToInt(hue, chroma, tone.toDouble())
    }

    /**
     * The colour at [tone], rounded to the nearest whole tone so the result is cached - a step of
     * one L* unit is below what anyone can see, and every caller asks for a small set of tones.
     */
    fun tone(tone: Double): Int = tone(tone.coerceIn(0.0, 100.0).roundToInt())

    companion object {
        fun fromHueAndChroma(hue: Double, chroma: Double): TonalPalette = TonalPalette(hue, chroma)

        fun fromHct(hct: Hct): TonalPalette = TonalPalette(hct.hue, hct.chroma)
    }
}

/**
 * Material's one aesthetic correction: dark yellow-greens read as unpleasant, so a tertiary colour
 * that lands there is lifted to tone 70.
 */
internal object DislikeAnalyzer {

    fun isDisliked(hct: Hct): Boolean {
        val huePasses = Math.round(hct.hue) >= 90L && Math.round(hct.hue) <= 111L
        val chromaPasses = Math.round(hct.chroma) > 16L
        val tonePasses = Math.round(hct.tone) < 65L
        return huePasses && chromaPasses && tonePasses
    }

    fun fixIfDisliked(hct: Hct): Hct =
            if (isDisliked(hct)) Hct.from(hct.hue, hct.chroma, 70.0) else hct
}
