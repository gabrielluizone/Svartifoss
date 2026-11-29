/*
 * Ported to Kotlin from Material Color Utilities (utils/ColorUtils.java, utils/MathUtils.java),
 * https://github.com/material-foundation/material-color-utilities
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

import kotlin.math.abs
import kotlin.math.pow

/**
 * The colour-space arithmetic under the HCT engine: sRGB linearisation, XYZ, L*a*b* and L*.
 *
 * Deliberately free of `android.graphics.Color` and androidx `ColorUtils` - the rest of this
 * package is what the Material You colour treatment is built from, and keeping it pure is what
 * lets `common`'s JVM tests pin the actual numbers instead of only the decisions around them (the
 * limit `ColorHarmonyTest` and `PaletteTransformsTest` record for the HSL code).
 *
 * Values follow the reference implementation exactly, including its rounding, so a colour computed
 * here is the colour Android's own media controls compute for the same input.
 */
internal object ColorMath {

    private val SRGB_TO_XYZ = arrayOf(
            doubleArrayOf(0.41233895, 0.35762064, 0.18051042),
            doubleArrayOf(0.2126, 0.7152, 0.0722),
            doubleArrayOf(0.01932141, 0.11916382, 0.95034478))

    private val XYZ_TO_SRGB = arrayOf(
            doubleArrayOf(3.2413774792388685, -1.5376652402851851, -0.49885366846268053),
            doubleArrayOf(-0.9691452513005321, 1.8758853451067872, 0.04156585616912061),
            doubleArrayOf(0.05562093689691305, -0.20395524564742123, 1.0571799111220335))

    val WHITE_POINT_D65 = doubleArrayOf(95.047, 100.0, 108.883)

    fun argbFromRgb(red: Int, green: Int, blue: Int): Int =
            (255 shl 24) or ((red and 255) shl 16) or ((green and 255) shl 8) or (blue and 255)

    fun argbFromLinrgb(linrgb: DoubleArray): Int =
            argbFromRgb(delinearized(linrgb[0]), delinearized(linrgb[1]), delinearized(linrgb[2]))

    fun redFromArgb(argb: Int): Int = (argb shr 16) and 255

    fun greenFromArgb(argb: Int): Int = (argb shr 8) and 255

    fun blueFromArgb(argb: Int): Int = argb and 255

    fun argbFromXyz(x: Double, y: Double, z: Double): Int {
        val m = XYZ_TO_SRGB
        val linearR = m[0][0] * x + m[0][1] * y + m[0][2] * z
        val linearG = m[1][0] * x + m[1][1] * y + m[1][2] * z
        val linearB = m[2][0] * x + m[2][1] * y + m[2][2] * z
        return argbFromRgb(delinearized(linearR), delinearized(linearG), delinearized(linearB))
    }

    fun xyzFromArgb(argb: Int): DoubleArray = matrixMultiply(
            doubleArrayOf(
                    linearized(redFromArgb(argb)),
                    linearized(greenFromArgb(argb)),
                    linearized(blueFromArgb(argb))),
            SRGB_TO_XYZ)

    fun argbFromLab(l: Double, a: Double, b: Double): Int {
        val fy = (l + 16.0) / 116.0
        val fx = a / 500.0 + fy
        val fz = fy - b / 200.0
        return argbFromXyz(
                labInvf(fx) * WHITE_POINT_D65[0],
                labInvf(fy) * WHITE_POINT_D65[1],
                labInvf(fz) * WHITE_POINT_D65[2])
    }

    fun labFromArgb(argb: Int): DoubleArray {
        val linearR = linearized(redFromArgb(argb))
        val linearG = linearized(greenFromArgb(argb))
        val linearB = linearized(blueFromArgb(argb))
        val m = SRGB_TO_XYZ
        val x = m[0][0] * linearR + m[0][1] * linearG + m[0][2] * linearB
        val y = m[1][0] * linearR + m[1][1] * linearG + m[1][2] * linearB
        val z = m[2][0] * linearR + m[2][1] * linearG + m[2][2] * linearB
        val fx = labF(x / WHITE_POINT_D65[0])
        val fy = labF(y / WHITE_POINT_D65[1])
        val fz = labF(z / WHITE_POINT_D65[2])
        return doubleArrayOf(116.0 * fy - 16, 500.0 * (fx - fy), 200.0 * (fy - fz))
    }

    fun argbFromLstar(lstar: Double): Int {
        val component = delinearized(yFromLstar(lstar))
        return argbFromRgb(component, component, component)
    }

    fun lstarFromArgb(argb: Int): Double = 116.0 * labF(xyzFromArgb(argb)[1] / 100.0) - 16.0

    fun yFromLstar(lstar: Double): Double = 100.0 * labInvf((lstar + 16.0) / 116.0)

    fun lstarFromY(y: Double): Double = labF(y / 100.0) * 116.0 - 16.0

    /** An 8-bit sRGB channel as linear light, 0..100. */
    fun linearized(rgbComponent: Int): Double = linearizedUnit(rgbComponent / 255.0)

    /** A 0..1 sRGB channel as linear light, 0..100 - [linearized] without the 8-bit step. */
    fun linearizedUnit(normalized: Double): Double =
            if (normalized <= 0.040449936) {
                normalized / 12.92 * 100.0
            } else {
                ((normalized + 0.055) / 1.055).pow(2.4) * 100.0
            }

    fun delinearized(rgbComponent: Double): Int {
        val normalized = rgbComponent / 100.0
        val delinearized = if (normalized <= 0.0031308) {
            normalized * 12.92
        } else {
            1.055 * normalized.pow(1.0 / 2.4) - 0.055
        }
        // java.lang.Math.round, not Kotlin's roundToLong: the reference's `(int) Math.round` maps
        // NaN to 0, where roundToLong throws.
        return clampInt(0, 255, Math.round(delinearized * 255.0).toInt())
    }

    fun labF(t: Double): Double {
        val e = 216.0 / 24389.0
        val kappa = 24389.0 / 27.0
        return if (t > e) t.pow(1.0 / 3.0) else (kappa * t + 16) / 116
    }

    fun labInvf(ft: Double): Double {
        val e = 216.0 / 24389.0
        val kappa = 24389.0 / 27.0
        val ft3 = ft * ft * ft
        return if (ft3 > e) ft3 else (116 * ft - 16) / kappa
    }

    // --- MathUtils -----------------------------------------------------------------------------

    fun signum(num: Double): Int = when {
        num < 0 -> -1
        num == 0.0 -> 0
        else -> 1
    }

    fun lerp(start: Double, stop: Double, amount: Double): Double =
            (1.0 - amount) * start + amount * stop

    fun clampInt(min: Int, max: Int, input: Int): Int = when {
        input < min -> min
        input > max -> max
        else -> input
    }

    fun clampDouble(min: Double, max: Double, input: Double): Double = when {
        input < min -> min
        input > max -> max
        else -> input
    }

    fun sanitizeDegreesInt(degrees: Int): Int {
        val wrapped = degrees % 360
        return if (wrapped < 0) wrapped + 360 else wrapped
    }

    fun sanitizeDegreesDouble(degrees: Double): Double {
        val wrapped = degrees % 360.0
        return if (wrapped < 0) wrapped + 360.0 else wrapped
    }

    /** Shortest angular distance between two hues, 0..180. */
    fun differenceDegrees(a: Double, b: Double): Double = 180.0 - abs(abs(a - b) - 180.0)

    fun matrixMultiply(row: DoubleArray, matrix: Array<DoubleArray>): DoubleArray = doubleArrayOf(
            row[0] * matrix[0][0] + row[1] * matrix[0][1] + row[2] * matrix[0][2],
            row[0] * matrix[1][0] + row[1] * matrix[1][1] + row[2] * matrix[1][2],
            row[0] * matrix[2][0] + row[1] * matrix[2][1] + row[2] * matrix[2][2])
}
