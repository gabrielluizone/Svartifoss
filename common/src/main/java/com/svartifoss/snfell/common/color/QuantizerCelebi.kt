/*
 * Ported to Kotlin from Material Color Utilities (quantize/QuantizerCelebi.java,
 * quantize/QuantizerWu.java, quantize/QuantizerWsmeans.java, quantize/PointProviderLab.java),
 * https://github.com/material-foundation/material-color-utilities, Copyright 2021 Google LLC,
 * and from the Android Open Source Project's framework copy of the same algorithm
 * (core/java/com/android/internal/graphics/palette/), Copyright (C) 2021 The Android Open
 * Source Project - the version `android.app.WallpaperColors` runs.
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

import java.util.Random
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt

/**
 * The quantizer Android itself extracts artwork colours with: Wu's box splitting to find starting
 * clusters, then a weighted k-means in L*a*b* to settle them.
 *
 * This is the step androidx Palette does differently - a median cut in 5-bit RGB, with filters
 * that discard near-black, near-white and a band of warm skin tones before anything is counted.
 * Those filters are the reason a grey cover could hand the old pipeline a stray reddish swatch as
 * its "dominant" colour: the greys had been thrown away first. Nothing is filtered here, as in
 * `WallpaperColors.fromBitmap`, so a grey cover reports grey.
 *
 * Where the two upstream copies differ, the framework's is followed (that is what the phone's
 * media controls run): colours are counted in a `java.util.HashMap`, whose iteration order is
 * the framework's too; Wu returns the distinct colours outright when there are no more of them
 * than were asked for; and k-means prunes its search with a properly paired index matrix.
 * L*a*b* is the D65 L*a*b* of the reference library rather than the framework's D50 ColorSpace
 * conversion, a difference far below what changes which colour is chosen.
 */
object QuantizerCelebi {

    /** Colour -> number of pixels, for at most [maxColors] colours. */
    fun quantize(pixels: IntArray, maxColors: Int): Map<Int, Int> {
        if (pixels.isEmpty() || maxColors <= 0) return emptyMap()
        val pixelToCount = HashMap<Int, Int>()
        for (pixel in pixels) {
            pixelToCount[pixel] = (pixelToCount[pixel] ?: 0) + 1
        }
        val wuClusters = QuantizerWu.quantize(pixelToCount, maxColors)
        return QuantizerWsmeans.quantize(pixelToCount, wuClusters, maxColors)
    }
}

internal object QuantizerWu {

    // A histogram of the input colours shaped like a cube, using 5 of the 8 bits per channel.
    private const val INDEX_BITS = 5
    private const val INDEX_COUNT = 33 // ((1 << INDEX_BITS) + 1)
    private const val TOTAL_SIZE = 35937 // INDEX_COUNT * INDEX_COUNT * INDEX_COUNT

    private class Box {
        var r0 = 0
        var r1 = 0
        var g0 = 0
        var g1 = 0
        var b0 = 0
        var b1 = 0
        var vol = 0
    }

    private enum class Direction { RED, GREEN, BLUE }

    private class MaximizeResult(val cutLocation: Int, val maximum: Double)

    private class State {
        val weights = IntArray(TOTAL_SIZE)
        val momentsR = IntArray(TOTAL_SIZE)
        val momentsG = IntArray(TOTAL_SIZE)
        val momentsB = IntArray(TOTAL_SIZE)
        val moments = DoubleArray(TOTAL_SIZE)
        lateinit var cubes: Array<Box>
    }

    fun quantize(pixelToCount: Map<Int, Int>, colorCount: Int): IntArray {
        // The framework's shortcut: no more distinct colours than were asked for means there is
        // nothing to split, and the algorithm is not designed for that case anyway.
        if (pixelToCount.size <= colorCount) {
            return pixelToCount.keys.toIntArray()
        }
        val state = State()
        constructHistogram(state, pixelToCount)
        createMoments(state)
        val resultCount = createBoxes(state, colorCount)
        return createResult(state, resultCount)
    }

    private fun getIndex(r: Int, g: Int, b: Int): Int =
            (r shl (INDEX_BITS * 2)) + (r shl (INDEX_BITS + 1)) + r + (g shl INDEX_BITS) + g + b

    private fun constructHistogram(state: State, pixelToCount: Map<Int, Int>) {
        for ((pixel, count) in pixelToCount) {
            val red = ColorMath.redFromArgb(pixel)
            val green = ColorMath.greenFromArgb(pixel)
            val blue = ColorMath.blueFromArgb(pixel)
            val bitsToRemove = 8 - INDEX_BITS
            val index = getIndex(
                    (red shr bitsToRemove) + 1,
                    (green shr bitsToRemove) + 1,
                    (blue shr bitsToRemove) + 1)
            state.weights[index] += count
            state.momentsR[index] += red * count
            state.momentsG[index] += green * count
            state.momentsB[index] += blue * count
            state.moments[index] += (count * (red * red + green * green + blue * blue)).toDouble()
        }
    }

    private fun createMoments(state: State) {
        for (r in 1 until INDEX_COUNT) {
            val area = IntArray(INDEX_COUNT)
            val areaR = IntArray(INDEX_COUNT)
            val areaG = IntArray(INDEX_COUNT)
            val areaB = IntArray(INDEX_COUNT)
            val area2 = DoubleArray(INDEX_COUNT)
            for (g in 1 until INDEX_COUNT) {
                var line = 0
                var lineR = 0
                var lineG = 0
                var lineB = 0
                var line2 = 0.0
                for (b in 1 until INDEX_COUNT) {
                    val index = getIndex(r, g, b)
                    line += state.weights[index]
                    lineR += state.momentsR[index]
                    lineG += state.momentsG[index]
                    lineB += state.momentsB[index]
                    line2 += state.moments[index]

                    area[b] += line
                    areaR[b] += lineR
                    areaG[b] += lineG
                    areaB[b] += lineB
                    area2[b] += line2

                    val previousIndex = getIndex(r - 1, g, b)
                    state.weights[index] = state.weights[previousIndex] + area[b]
                    state.momentsR[index] = state.momentsR[previousIndex] + areaR[b]
                    state.momentsG[index] = state.momentsG[previousIndex] + areaG[b]
                    state.momentsB[index] = state.momentsB[previousIndex] + areaB[b]
                    state.moments[index] = state.moments[previousIndex] + area2[b]
                }
            }
        }
    }

    private fun createBoxes(state: State, maxColorCount: Int): Int {
        state.cubes = Array(maxColorCount) { Box() }
        val volumeVariance = DoubleArray(maxColorCount)
        val firstBox = state.cubes[0]
        firstBox.r1 = INDEX_COUNT - 1
        firstBox.g1 = INDEX_COUNT - 1
        firstBox.b1 = INDEX_COUNT - 1

        var generatedColorCount = maxColorCount
        var next = 0
        var i = 1
        while (i < maxColorCount) {
            if (cut(state, state.cubes[next], state.cubes[i])) {
                volumeVariance[next] =
                        if (state.cubes[next].vol > 1) variance(state, state.cubes[next]) else 0.0
                volumeVariance[i] =
                        if (state.cubes[i].vol > 1) variance(state, state.cubes[i]) else 0.0
            } else {
                volumeVariance[next] = 0.0
                i--
            }

            next = 0
            var temp = volumeVariance[0]
            for (j in 1..i) {
                if (volumeVariance[j] > temp) {
                    temp = volumeVariance[j]
                    next = j
                }
            }
            if (temp <= 0.0) {
                generatedColorCount = i + 1
                break
            }
            i++
        }
        return generatedColorCount
    }

    private fun createResult(state: State, colorCount: Int): IntArray {
        val colors = ArrayList<Int>(colorCount)
        for (i in 0 until colorCount) {
            val cube = state.cubes[i]
            val weight = volume(cube, state.weights)
            if (weight > 0) {
                val r = volume(cube, state.momentsR) / weight
                val g = volume(cube, state.momentsG) / weight
                val b = volume(cube, state.momentsB) / weight
                colors.add((255 shl 24) or ((r and 0x0ff) shl 16) or ((g and 0x0ff) shl 8) or
                        (b and 0x0ff))
            }
        }
        return colors.toIntArray()
    }

    private fun variance(state: State, cube: Box): Double {
        val dr = volume(cube, state.momentsR)
        val dg = volume(cube, state.momentsG)
        val db = volume(cube, state.momentsB)
        val m = state.moments
        val xx = m[getIndex(cube.r1, cube.g1, cube.b1)] -
                m[getIndex(cube.r1, cube.g1, cube.b0)] -
                m[getIndex(cube.r1, cube.g0, cube.b1)] +
                m[getIndex(cube.r1, cube.g0, cube.b0)] -
                m[getIndex(cube.r0, cube.g1, cube.b1)] +
                m[getIndex(cube.r0, cube.g1, cube.b0)] +
                m[getIndex(cube.r0, cube.g0, cube.b1)] -
                m[getIndex(cube.r0, cube.g0, cube.b0)]
        // Int arithmetic, overflow included, as in the reference.
        val hypotenuse = dr * dr + dg * dg + db * db
        val volume = volume(cube, state.weights)
        return xx - hypotenuse / volume.toDouble()
    }

    private fun cut(state: State, one: Box, two: Box): Boolean {
        val wholeR = volume(one, state.momentsR)
        val wholeG = volume(one, state.momentsG)
        val wholeB = volume(one, state.momentsB)
        val wholeW = volume(one, state.weights)

        val maxRResult = maximize(
                state, one, Direction.RED, one.r0 + 1, one.r1, wholeR, wholeG, wholeB, wholeW)
        val maxGResult = maximize(
                state, one, Direction.GREEN, one.g0 + 1, one.g1, wholeR, wholeG, wholeB, wholeW)
        val maxBResult = maximize(
                state, one, Direction.BLUE, one.b0 + 1, one.b1, wholeR, wholeG, wholeB, wholeW)

        val maxR = maxRResult.maximum
        val maxG = maxGResult.maximum
        val maxB = maxBResult.maximum
        val cutDirection = if (maxR >= maxG && maxR >= maxB) {
            if (maxRResult.cutLocation < 0) return false
            Direction.RED
        } else if (maxG >= maxR && maxG >= maxB) {
            Direction.GREEN
        } else {
            Direction.BLUE
        }

        two.r1 = one.r1
        two.g1 = one.g1
        two.b1 = one.b1

        when (cutDirection) {
            Direction.RED -> {
                one.r1 = maxRResult.cutLocation
                two.r0 = one.r1
                two.g0 = one.g0
                two.b0 = one.b0
            }
            Direction.GREEN -> {
                one.g1 = maxGResult.cutLocation
                two.r0 = one.r0
                two.g0 = one.g1
                two.b0 = one.b0
            }
            Direction.BLUE -> {
                one.b1 = maxBResult.cutLocation
                two.r0 = one.r0
                two.g0 = one.g0
                two.b0 = one.b1
            }
        }

        one.vol = (one.r1 - one.r0) * (one.g1 - one.g0) * (one.b1 - one.b0)
        two.vol = (two.r1 - two.r0) * (two.g1 - two.g0) * (two.b1 - two.b0)
        return true
    }

    private fun maximize(
            state: State,
            cube: Box,
            direction: Direction,
            first: Int,
            last: Int,
            wholeR: Int,
            wholeG: Int,
            wholeB: Int,
            wholeW: Int
    ): MaximizeResult {
        val bottomR = bottom(cube, direction, state.momentsR)
        val bottomG = bottom(cube, direction, state.momentsG)
        val bottomB = bottom(cube, direction, state.momentsB)
        val bottomW = bottom(cube, direction, state.weights)

        var max = 0.0
        var cut = -1
        for (i in first until last) {
            var halfR = bottomR + top(cube, direction, i, state.momentsR)
            var halfG = bottomG + top(cube, direction, i, state.momentsG)
            var halfB = bottomB + top(cube, direction, i, state.momentsB)
            var halfW = bottomW + top(cube, direction, i, state.weights)
            if (halfW == 0) continue

            // Int products, overflow included, as in the reference.
            var tempNumerator = (halfR * halfR + halfG * halfG + halfB * halfB).toDouble()
            var tempDenominator = halfW.toDouble()
            var temp = tempNumerator / tempDenominator

            halfR = wholeR - halfR
            halfG = wholeG - halfG
            halfB = wholeB - halfB
            halfW = wholeW - halfW
            if (halfW == 0) continue

            tempNumerator = (halfR * halfR + halfG * halfG + halfB * halfB).toDouble()
            tempDenominator = halfW.toDouble()
            temp += tempNumerator / tempDenominator

            if (temp > max) {
                max = temp
                cut = i
            }
        }
        return MaximizeResult(cut, max)
    }

    private fun volume(cube: Box, moment: IntArray): Int =
            moment[getIndex(cube.r1, cube.g1, cube.b1)] -
                    moment[getIndex(cube.r1, cube.g1, cube.b0)] -
                    moment[getIndex(cube.r1, cube.g0, cube.b1)] +
                    moment[getIndex(cube.r1, cube.g0, cube.b0)] -
                    moment[getIndex(cube.r0, cube.g1, cube.b1)] +
                    moment[getIndex(cube.r0, cube.g1, cube.b0)] +
                    moment[getIndex(cube.r0, cube.g0, cube.b1)] -
                    moment[getIndex(cube.r0, cube.g0, cube.b0)]

    private fun bottom(cube: Box, direction: Direction, moment: IntArray): Int = when (direction) {
        Direction.RED -> -moment[getIndex(cube.r0, cube.g1, cube.b1)] +
                moment[getIndex(cube.r0, cube.g1, cube.b0)] +
                moment[getIndex(cube.r0, cube.g0, cube.b1)] -
                moment[getIndex(cube.r0, cube.g0, cube.b0)]
        Direction.GREEN -> -moment[getIndex(cube.r1, cube.g0, cube.b1)] +
                moment[getIndex(cube.r1, cube.g0, cube.b0)] +
                moment[getIndex(cube.r0, cube.g0, cube.b1)] -
                moment[getIndex(cube.r0, cube.g0, cube.b0)]
        Direction.BLUE -> -moment[getIndex(cube.r1, cube.g1, cube.b0)] +
                moment[getIndex(cube.r1, cube.g0, cube.b0)] +
                moment[getIndex(cube.r0, cube.g1, cube.b0)] -
                moment[getIndex(cube.r0, cube.g0, cube.b0)]
    }

    private fun top(cube: Box, direction: Direction, position: Int, moment: IntArray): Int =
            when (direction) {
                Direction.RED -> moment[getIndex(position, cube.g1, cube.b1)] -
                        moment[getIndex(position, cube.g1, cube.b0)] -
                        moment[getIndex(position, cube.g0, cube.b1)] +
                        moment[getIndex(position, cube.g0, cube.b0)]
                Direction.GREEN -> moment[getIndex(cube.r1, position, cube.b1)] -
                        moment[getIndex(cube.r1, position, cube.b0)] -
                        moment[getIndex(cube.r0, position, cube.b1)] +
                        moment[getIndex(cube.r0, position, cube.b0)]
                Direction.BLUE -> moment[getIndex(cube.r1, cube.g1, position)] -
                        moment[getIndex(cube.r1, cube.g0, position)] -
                        moment[getIndex(cube.r0, cube.g1, position)] +
                        moment[getIndex(cube.r0, cube.g0, position)]
            }
}

internal object QuantizerWsmeans {

    private const val MAX_ITERATIONS = 10

    // A point is not moved to a closer cluster when the improvement is below this: an L*a*b*
    // delta E under 3 is considered imperceptible.
    private const val MIN_MOVEMENT_DISTANCE = 3.0

    fun quantize(
            pixelToCount: Map<Int, Int>,
            startingClusters: IntArray,
            maxColorsIn: Int
    ): Map<Int, Int> {
        val pointCount = pixelToCount.size
        // Flat L*a*b* triples (point i at 3i, 3i+1, 3i+2): on a watch this loop is the expensive
        // part of the whole extraction, and an array of arrays costs a pointer chase per read.
        val points = DoubleArray(pointCount * 3)
        val counts = IntArray(pointCount)
        var index = 0
        for ((pixel, count) in pixelToCount) {
            val lab = ColorMath.labFromArgb(pixel)
            points[index * 3] = lab[0]
            points[index * 3 + 1] = lab[1]
            points[index * 3 + 2] = lab[2]
            counts[index] = count
            index++
        }

        var maxColors = min(maxColorsIn, MAX_CLUSTERS)
        if (startingClusters.isNotEmpty()) maxColors = min(maxColors, startingClusters.size)
        maxColors = min(maxColors, pointCount)
        if (maxColors <= 0) return emptyMap()

        val clusters = DoubleArray(maxColors * 3)
        for (i in 0 until maxColors) {
            val lab = ColorMath.labFromArgb(startingClusters[i])
            clusters[i * 3] = lab[0]
            clusters[i * 3 + 1] = lab[1]
            clusters[i * 3 + 2] = lab[2]
        }

        // Uses a seeded random number generator so the result is the same on every run.
        val random = Random(0x42688)
        val clusterIndices = IntArray(pointCount) { random.nextInt(maxColors) }

        val distanceMatrix = Array(maxColors) { DoubleArray(maxColors) }
        // For each cluster, the others nearest-first. Sorted as packed longs - the distance's
        // bits with the cluster index in the low eight - because the order only ever decides
        // which of two *equally* near clusters wins and how early the search below may stop
        // (the stop is exact, see there), so a primitive sort gives the same answer as sorting
        // the indices by distance, without boxing 16,000 integers per iteration.
        val indexMatrix = Array(maxColors) { IntArray(maxColors) }
        val sortKeys = LongArray(maxColors)
        var clusterPopulations = IntArray(maxColors)
        val aSums = DoubleArray(maxColors)
        val bSums = DoubleArray(maxColors)
        val cSums = DoubleArray(maxColors)

        for (iteration in 0 until MAX_ITERATIONS) {
            for (i in 0 until maxColors) {
                for (j in i + 1 until maxColors) {
                    val distance = distance(clusters, i, clusters, j)
                    distanceMatrix[j][i] = distance
                    distanceMatrix[i][j] = distance
                }
            }
            for (i in 0 until maxColors) {
                val row = distanceMatrix[i]
                for (j in 0 until maxColors) {
                    sortKeys[j] = (java.lang.Double.doubleToRawLongBits(row[j]) and INDEX_MASK.inv()) or
                            j.toLong()
                }
                java.util.Arrays.sort(sortKeys)
                val order = indexMatrix[i]
                for (j in 0 until maxColors) order[j] = (sortKeys[j] and INDEX_MASK).toInt()
            }

            var colorMoved = false
            for (i in 0 until pointCount) {
                val previousClusterIndex = clusterIndices[i]
                val previousDistance = distance(points, i, clusters, previousClusterIndex)
                var minimumDistance = previousDistance
                var newClusterIndex = -1
                val order = indexMatrix[previousClusterIndex]
                val fromPrevious = distanceMatrix[previousClusterIndex]
                val limit = 4 * previousDistance
                for (j in 1 until maxColors) {
                    val t = order[j]
                    // Triangle inequality: a centre this far from the point's current one cannot
                    // be closer to the point, and every later one is farther still.
                    if (fromPrevious[t] >= limit) break
                    val distance = distance(points, i, clusters, t)
                    if (distance < minimumDistance) {
                        minimumDistance = distance
                        newClusterIndex = t
                    }
                }
                if (newClusterIndex != -1) {
                    val distanceChange = abs(sqrt(minimumDistance) - sqrt(previousDistance))
                    if (distanceChange > MIN_MOVEMENT_DISTANCE) {
                        colorMoved = true
                        clusterIndices[i] = newClusterIndex
                    }
                }
            }
            if (!colorMoved && iteration != 0) break

            clusterPopulations = IntArray(maxColors)
            aSums.fill(0.0)
            bSums.fill(0.0)
            cSums.fill(0.0)
            for (i in 0 until pointCount) {
                val clusterIndex = clusterIndices[i]
                val count = counts[i]
                clusterPopulations[clusterIndex] += count
                aSums[clusterIndex] += points[i * 3] * count
                bSums[clusterIndex] += points[i * 3 + 1] * count
                cSums[clusterIndex] += points[i * 3 + 2] * count
            }
            for (i in 0 until maxColors) {
                val count = clusterPopulations[i]
                if (count == 0) {
                    clusters[i * 3] = 0.0
                    clusters[i * 3 + 1] = 0.0
                    clusters[i * 3 + 2] = 0.0
                    continue
                }
                clusters[i * 3] = aSums[i] / count
                clusters[i * 3 + 1] = bSums[i] / count
                clusters[i * 3 + 2] = cSums[i] / count
            }
        }

        // An empty cluster is no colour at all; a duplicate keeps its first population.
        val result = LinkedHashMap<Int, Int>()
        for (i in 0 until maxColors) {
            val count = clusterPopulations[i]
            if (count == 0) continue
            val argb = ColorMath.argbFromLab(clusters[i * 3], clusters[i * 3 + 1], clusters[i * 3 + 2])
            if (!result.containsKey(argb)) result[argb] = count
        }
        return result
    }

    /** Room for up to [MAX_CLUSTERS] cluster indices in a sort key's low bits. */
    private const val INDEX_MASK = 0xFFL

    /** More clusters than a sort key can index; `WallpaperColors` never asks for more than 128. */
    const val MAX_CLUSTERS = 256

    /** Squared L*a*b* distance, as both references use for k-means. */
    private fun distance(a: DoubleArray, i: Int, b: DoubleArray, j: Int): Double {
        val dL = a[i * 3] - b[j * 3]
        val dA = a[i * 3 + 1] - b[j * 3 + 1]
        val dB = a[i * 3 + 2] - b[j * 3 + 2]
        return dL * dL + dA * dA + dB * dB
    }
}
