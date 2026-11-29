/*
 * Ported to Kotlin from Material Color Utilities (temperature/TemperatureCache.java),
 * https://github.com/material-foundation/material-color-utilities
 *
 * Copyright 2022 Google LLC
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
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Colour temperature around the hue wheel, for one input colour's chroma and tone.
 *
 * Material's Content scheme takes its *tertiary* colour from here - an analogous colour one step
 * warmer or cooler than the source - rather than from a fixed hue rotation, which is why its
 * third colour still looks related to the cover on every hue. The Complementary treatment takes
 * its main colour from here too ([complement]), which lands 147 to 178 degrees round the CAM16
 * wheel on every hue - the colour people read as the opposite one. The analogous colours and the
 * complement are ported; the reference's other helpers (key colours, the raw temperature table
 * accessors) are not used by the app.
 */
internal class TemperatureCache(private val input: Hct) {

    private val hctsByHue: List<Hct> by lazy {
        (0..360).map { hue -> Hct.from(hue.toDouble(), input.chroma, input.tone) }
    }

    // Identity-keyed, as in the reference: Hct does not override equals.
    private val tempsByHct: Map<Hct, Double> by lazy {
        val all = hctsByHue + input
        HashMap<Hct, Double>(all.size * 2).apply { all.forEach { put(it, rawTemperature(it)) } }
    }

    private val hctsByTemp: List<Hct> by lazy {
        (hctsByHue + input).sortedBy { tempsByHct.getValue(it) }
    }

    private val coldest: Hct get() = hctsByTemp.first()

    private val warmest: Hct get() = hctsByTemp.last()

    /**
     * [count] colours analogous to the input, spread over a [divisions]th of the wheel's total
     * temperature travel each; index `count / 2` is the input itself.
     */
    fun getAnalogousColors(count: Int, divisions: Int): List<Hct> {
        val startHue = input.hue.roundToInt()
        val startHct = hctsByHue[startHue]
        var lastTemp = getRelativeTemperature(startHct)

        val allColors = mutableListOf(startHct)

        var absoluteTotalTempDelta = 0.0
        for (i in 0 until 360) {
            val hue = ColorMath.sanitizeDegreesInt(startHue + i)
            val temp = getRelativeTemperature(hctsByHue[hue])
            absoluteTotalTempDelta += abs(temp - lastTemp)
            lastTemp = temp
        }

        var hueAddend = 1
        val tempStep = absoluteTotalTempDelta / divisions.toDouble()
        var totalTempDelta = 0.0
        lastTemp = getRelativeTemperature(startHct)
        while (allColors.size < divisions) {
            val hue = ColorMath.sanitizeDegreesInt(startHue + hueAddend)
            val hct = hctsByHue[hue]
            val temp = getRelativeTemperature(hct)
            totalTempDelta += abs(temp - lastTemp)

            var desiredTotalTempDeltaForIndex = allColors.size * tempStep
            var indexSatisfied = totalTempDelta >= desiredTotalTempDeltaForIndex
            var indexAddend = 1
            // Keep adding this hue to the answers until its temperature is insufficient. This
            // ensures consistent behavior when there aren't `divisions` discrete steps between
            // 0 and 360 in hue with `tempStep` delta in temperature between them.
            while (indexSatisfied && allColors.size < divisions) {
                allColors.add(hct)
                desiredTotalTempDeltaForIndex = (allColors.size + indexAddend) * tempStep
                indexSatisfied = totalTempDelta >= desiredTotalTempDeltaForIndex
                indexAddend++
            }
            lastTemp = temp
            hueAddend++
            if (hueAddend > 360) {
                while (allColors.size < divisions) {
                    allColors.add(hct)
                }
                break
            }
        }

        val answers = mutableListOf(input)
        val ccwCount = floor((count.toDouble() - 1.0) / 2.0).toInt()
        for (i in 1 until ccwCount + 1) {
            var index = 0 - i
            while (index < 0) index += allColors.size
            if (index >= allColors.size) index %= allColors.size
            answers.add(0, allColors[index])
        }
        val cwCount = count - ccwCount - 1
        for (i in 1 until cwCount + 1) {
            var index = i
            while (index < 0) index += allColors.size
            if (index >= allColors.size) index %= allColors.size
            answers.add(allColors[index])
        }
        return answers
    }

    /**
     * The input's complement: the colour on the other side of the wheel whose temperature is the
     * input's, mirrored - as warm as the input is cold, and the reverse. Material's Fidelity scheme
     * takes its tertiary colour from here. Unlike a 180-degree turn it lands on the colour people
     * read as the opposite one (a red's complement is a clear blue, not a teal).
     *
     * At the input's chroma and tone, like every colour this class returns.
     */
    val complement: Hct by lazy {
        val coldestHue = coldest.hue
        val coldestTemp = tempsByHct.getValue(coldest)
        val warmestHue = warmest.hue
        val warmestTemp = tempsByHct.getValue(warmest)
        val range = warmestTemp - coldestTemp
        val startHueIsColdestToWarmest = isBetween(input.hue, coldestHue, warmestHue)
        val startHue = if (startHueIsColdestToWarmest) warmestHue else coldestHue
        val endHue = if (startHueIsColdestToWarmest) coldestHue else warmestHue
        val directionOfRotation = 1.0
        var smallestError = 1000.0
        var answer = hctsByHue[input.hue.roundToInt()]

        val complementRelativeTemp = 1.0 - getRelativeTemperature(input)
        // Find the colour in the other section, closest to the inverse percentile of the input
        // colour. This is the complement.
        var hueAddend = 0.0
        while (hueAddend <= 360.0) {
            val hue = ColorMath.sanitizeDegreesDouble(startHue + directionOfRotation * hueAddend)
            if (isBetween(hue, startHue, endHue)) {
                val possibleAnswer = hctsByHue[hue.roundToInt()]
                val relativeTemp = (tempsByHct.getValue(possibleAnswer) - coldestTemp) / range
                val error = abs(complementRelativeTemp - relativeTemp)
                if (error < smallestError) {
                    smallestError = error
                    answer = possibleAnswer
                }
            }
            hueAddend += 1.0
        }
        answer
    }

    private fun getRelativeTemperature(hct: Hct): Double {
        val range = tempsByHct.getValue(warmest) - tempsByHct.getValue(coldest)
        val differenceFromColdest = tempsByHct.getValue(hct) - tempsByHct.getValue(coldest)
        // Handle when there's no difference in temperature between warmest and coldest: for
        // example, at T100, only one color is available, white.
        if (range == 0.0) return 0.5
        return differenceFromColdest / range
    }

    companion object {
        /** Whether [angle] lies between [a] and [b], rotating clockwise from [a]. */
        private fun isBetween(angle: Double, a: Double, b: Double): Boolean =
                if (a < b) a <= angle && angle <= b else a <= angle || angle <= b

        /** Ou-Woodcock-Wright's temperature, from L*a*b* hue and chroma: warm is positive. */
        fun rawTemperature(color: Hct): Double {
            val lab = ColorMath.labFromArgb(color.toInt())
            val hue = ColorMath.sanitizeDegreesDouble(Math.toDegrees(atan2(lab[2], lab[1])))
            val chroma = hypot(lab[1], lab[2])
            return -0.5 + 0.02 * chroma.pow(1.07) *
                    cos(Math.toRadians(ColorMath.sanitizeDegreesDouble(hue - 50.0)))
        }
    }
}
