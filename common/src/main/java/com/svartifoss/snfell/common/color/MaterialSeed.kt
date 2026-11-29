/*
 * The seed scoring below is ported to Kotlin from the Android Open Source Project's
 * frameworks/libs/systemui monet/src/com/android/systemui/monet/ColorScheme.java
 * (getSeedColors / score / huePopulations), and the cluster count from
 * frameworks/base core/java/android/app/WallpaperColors.java.
 *
 * Copyright (C) 2021 The Android Open Source Project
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

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Which colour of a cover Android's media controls build their whole colour scheme from.
 *
 * This is the step that decides what a cover "is", and it is where the old pipeline and Android
 * disagree most. Android scores every quantized colour by how much of the image shares its hue
 * (within 15 degrees either side, so a gradient counts as one colour) and by its chroma, then
 * takes the highest score. Two properties follow, and both are what the media controls look like:
 *
 *  - **Grey is a legitimate answer.** The media player asks with `filter = false` (its scheme
 *    style is CONTENT), so a black-and-white cover produces a grey seed and therefore a grey
 *    scheme. The old pipeline's grey covers turned red or blue because something downstream had
 *    to invent a hue for them; here nothing is invented.
 *  - **Area beats a small bright detail.** A cream cover with red rays across a fifth of it seeds
 *    from the cream: proportion counts 70 points per unit of image, chroma only 0.1 to 0.3 per
 *    unit above 48.
 */
object MaterialSeed {

    /** Android's fallback when an image yields nothing at all (its Google Blue 500). */
    const val GOOGLE_BLUE: Int = 0xFF1B6EF3.toInt()

    /** `WallpaperColors` scales any bitmap larger than this down to it before quantizing. */
    const val MAX_EXTRACTION_AREA: Int = 112 * 112

    private const val ACCENT1_CHROMA = 48.0
    private const val MIN_CHROMA = 5

    /**
     * `WallpaperColors.calculateOptimalSize`: the size whose area is at most
     * [MAX_EXTRACTION_AREA], keeping the aspect ratio, never zero.
     */
    fun optimalSize(width: Int, height: Int): Pair<Int, Int> {
        val requestedArea = width.toLong() * height.toLong()
        var scale = 1.0
        if (requestedArea > MAX_EXTRACTION_AREA) {
            scale = sqrt(MAX_EXTRACTION_AREA / requestedArea.toDouble())
        }
        val newWidth = (width * scale).toInt().coerceAtLeast(1)
        val newHeight = (height * scale).toInt().coerceAtLeast(1)
        return newWidth to newHeight
    }

    /** The cluster count `WallpaperColors.fromBitmap` asks for: 5 to 128, ~16 pixels each. */
    fun clusterCount(pixelCount: Int): Int = max(5, min(128, pixelCount / 16))

    /**
     * The seed for an already scaled-down image, as `ColorScheme(WallpaperColors, dark, CONTENT)`
     * chooses it. [pixels] are ARGB; callers scale to at most [MAX_EXTRACTION_AREA] first.
     */
    fun fromPixels(pixels: IntArray): Int =
            fromPopulations(QuantizerCelebi.quantize(pixels, clusterCount(pixels.size)))

    /** The best seed for quantized colours and their pixel counts. */
    fun fromPopulations(populations: Map<Int, Int>): Int =
            seedsFromPopulations(populations).first()

    /**
     * Up to four seeds, best first, distinct in hue - `ColorScheme.getSeedColors`.
     *
     * [filter] true is the wallpaper behaviour (drop near-greys, so a theme is never grey);
     * the media controls pass false, which is the default here because that is what this app is
     * reproducing.
     */
    fun seedsFromPopulations(
            populations: Map<Int, Int>,
            filter: Boolean = false
    ): List<Int> {
        val totalPopulation = populations.values.sumOf { it.toDouble() }
        if (totalPopulation <= 0.0) {
            // The reference trusts the image's main colours in this case; quantized input with no
            // population carries none, so it falls through to the fallback the same way an empty
            // image does there.
            return listOf(GOOGLE_BLUE)
        }

        val intToProportion = populations.mapValues { it.value / totalPopulation }
        val intToHct = populations.keys.associateWith { Hct.fromInt(it) }

        // 360 slots, each holding the share of the image with that hue.
        val hueProportions = huePopulations(intToHct, intToProportion, filter)
        // Each colour's share of the image *in its hue neighbourhood*.
        val intToHueProportion = populations.keys.associateWith { color ->
            val hue = intToHct.getValue(color).hue.roundToInt()
            var proportion = 0.0
            for (i in hue - 15..hue + 15) proportion += hueProportions[wrapDegrees(i)]
            proportion
        }

        // Low-chroma colours look greyscale, and raising their chroma would invent a much louder
        // colour than the image has - but only the wallpaper path filters them.
        val candidates = if (filter) {
            intToHct.filter { (color, hct) ->
                hct.chroma >= MIN_CHROMA && intToHueProportion.getValue(color) > 0.01
            }
        } else {
            intToHct
        }

        // Highest score first. A stable sort, as the reference's stream sort is.
        val byScore = candidates.keys.sortedByDescending { color ->
            score(intToHct.getValue(color), intToHueProportion.getValue(color))
        }

        // Pick colours distinct in hue from those already picked, relaxing the distance required
        // until at least one is found - which always happens at the first, widest step.
        val seeds = mutableListOf<Int>()
        for (minimumDistance in 90 downTo 15) {
            seeds.clear()
            for (color in byScore) {
                val hue = intToHct.getValue(color).hue
                val nearby = seeds.any { seed ->
                    hueDiff(hue, intToHct.getValue(seed).hue) < minimumDistance
                }
                if (nearby) continue
                seeds.add(color)
                if (seeds.size >= 4) break
            }
            if (seeds.isNotEmpty()) break
        }
        if (seeds.isEmpty()) seeds.add(GOOGLE_BLUE)
        return seeds
    }

    /** `ColorScheme.score`: area dominates, chroma above 48 is a bonus, below it a small cost. */
    internal fun score(hct: Hct, proportion: Double): Double {
        val proportionScore = 0.7 * 100.0 * proportion
        val chromaScore = if (hct.chroma < ACCENT1_CHROMA) {
            0.1 * (hct.chroma - ACCENT1_CHROMA)
        } else {
            0.3 * (hct.chroma - ACCENT1_CHROMA)
        }
        return chromaScore + proportionScore
    }

    private fun huePopulations(
            hctByColor: Map<Int, Hct>,
            populationByColor: Map<Int, Double>,
            filter: Boolean
    ): DoubleArray {
        val huePopulation = DoubleArray(360)
        for ((color, population) in populationByColor) {
            val hct = hctByColor.getValue(color)
            val hue = hct.hue.roundToInt() % 360
            if (filter && hct.chroma <= MIN_CHROMA) continue
            huePopulation[hue] += population
        }
        return huePopulation
    }

    private fun wrapDegrees(degrees: Int): Int = when {
        degrees < 0 -> degrees % 360 + 360
        degrees >= 360 -> degrees % 360
        else -> degrees
    }

    private fun hueDiff(a: Double, b: Double): Double {
        val diff = abs(a - b)
        // 0 and 360 are the same hue.
        return if (diff > 180.0) 360.0 - diff else diff
    }
}
