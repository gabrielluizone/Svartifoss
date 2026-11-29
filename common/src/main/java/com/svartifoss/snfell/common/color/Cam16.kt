/*
 * Ported to Kotlin from Material Color Utilities (hct/Cam16.java, hct/ViewingConditions.java),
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
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * The CAM16 colour appearance model, reduced to what HCT reads from it: hue, chroma and J.
 *
 * Only the forward direction (colour in, appearance out) lives here; the reverse direction is
 * [HctSolver], which inlines the model for speed exactly as the reference does.
 */
internal class Cam16 private constructor(
        val hue: Double,
        val chroma: Double,
        val j: Double
) {
    companion object {
        val XYZ_TO_CAM16RGB = arrayOf(
                doubleArrayOf(0.401288, 0.650173, -0.051461),
                doubleArrayOf(-0.250268, 1.204414, 0.045854),
                doubleArrayOf(-0.002079, 0.048952, 0.953127))

        fun fromInt(argb: Int): Cam16 = fromIntInViewingConditions(argb, ViewingConditions.DEFAULT)

        private fun fromIntInViewingConditions(argb: Int, vc: ViewingConditions): Cam16 {
            val redL = ColorMath.linearized(ColorMath.redFromArgb(argb))
            val greenL = ColorMath.linearized(ColorMath.greenFromArgb(argb))
            val blueL = ColorMath.linearized(ColorMath.blueFromArgb(argb))
            val x = 0.41233895 * redL + 0.35762064 * greenL + 0.18051042 * blueL
            val y = 0.2126 * redL + 0.7152 * greenL + 0.0722 * blueL
            val z = 0.01932141 * redL + 0.11916382 * greenL + 0.95034478 * blueL
            return fromXyzInViewingConditions(x, y, z, vc)
        }

        private fun fromXyzInViewingConditions(
                x: Double,
                y: Double,
                z: Double,
                vc: ViewingConditions
        ): Cam16 {
            val m = XYZ_TO_CAM16RGB
            val rT = x * m[0][0] + y * m[0][1] + z * m[0][2]
            val gT = x * m[1][0] + y * m[1][1] + z * m[1][2]
            val bT = x * m[2][0] + y * m[2][1] + z * m[2][2]

            val rD = vc.rgbD[0] * rT
            val gD = vc.rgbD[1] * gT
            val bD = vc.rgbD[2] * bT

            val rAF = (vc.fl * abs(rD) / 100.0).pow(0.42)
            val gAF = (vc.fl * abs(gD) / 100.0).pow(0.42)
            val bAF = (vc.fl * abs(bD) / 100.0).pow(0.42)
            val rA = Math.signum(rD) * 400.0 * rAF / (rAF + 27.13)
            val gA = Math.signum(gD) * 400.0 * gAF / (gAF + 27.13)
            val bA = Math.signum(bD) * 400.0 * bAF / (bAF + 27.13)

            val a = (11.0 * rA + -12.0 * gA + bA) / 11.0
            val b = (rA + gA - 2.0 * bA) / 9.0
            val u = (20.0 * rA + 20.0 * gA + 21.0 * bA) / 20.0
            val p2 = (40.0 * rA + 20.0 * gA + bA) / 20.0

            val hue = ColorMath.sanitizeDegreesDouble(Math.toDegrees(atan2(b, a)))

            val ac = p2 * vc.nbb
            val j = 100.0 * (ac / vc.aw).pow(vc.c * vc.z)

            val huePrime = if (hue < 20.14) hue + 360 else hue
            val eHue = 0.25 * (cos(Math.toRadians(huePrime) + 2.0) + 3.8)
            val p1 = 50000.0 / 13.0 * eHue * vc.nc * vc.ncb
            val t = p1 * hypot(a, b) / (u + 0.305)
            val alpha = (1.64 - 0.29.pow(vc.n)).pow(0.73) * t.pow(0.9)
            val c = alpha * sqrt(j / 100.0)
            return Cam16(hue, c, j)
        }
    }
}

/** The viewing conditions CAM16 is evaluated in; only the reference's defaults are used. */
internal class ViewingConditions private constructor(
        val n: Double,
        val aw: Double,
        val nbb: Double,
        val ncb: Double,
        val c: Double,
        val nc: Double,
        val rgbD: DoubleArray,
        val fl: Double,
        val flRoot: Double,
        val z: Double
) {
    companion object {
        val DEFAULT: ViewingConditions = defaultWithBackgroundLstar(50.0)

        private fun defaultWithBackgroundLstar(lstar: Double): ViewingConditions = make(
                ColorMath.WHITE_POINT_D65,
                200.0 / Math.PI * ColorMath.yFromLstar(50.0) / 100.0,
                lstar,
                2.0,
                false)

        private fun make(
                whitePoint: DoubleArray,
                adaptingLuminance: Double,
                backgroundLstarIn: Double,
                surround: Double,
                discountingIlluminant: Boolean
        ): ViewingConditions {
            val backgroundLstar = maxOf(0.1, backgroundLstarIn)
            val m = Cam16.XYZ_TO_CAM16RGB
            val rW = whitePoint[0] * m[0][0] + whitePoint[1] * m[0][1] + whitePoint[2] * m[0][2]
            val gW = whitePoint[0] * m[1][0] + whitePoint[1] * m[1][1] + whitePoint[2] * m[1][2]
            val bW = whitePoint[0] * m[2][0] + whitePoint[1] * m[2][1] + whitePoint[2] * m[2][2]
            val f = 0.8 + surround / 10.0
            val c = if (f >= 0.9) {
                ColorMath.lerp(0.59, 0.69, (f - 0.9) * 10.0)
            } else {
                ColorMath.lerp(0.525, 0.59, (f - 0.8) * 10.0)
            }
            var d = if (discountingIlluminant) {
                1.0
            } else {
                f * (1.0 - (1.0 / 3.6) * exp((-adaptingLuminance - 42.0) / 92.0))
            }
            d = ColorMath.clampDouble(0.0, 1.0, d)
            val nc = f
            val rgbD = doubleArrayOf(
                    d * (100.0 / rW) + 1.0 - d,
                    d * (100.0 / gW) + 1.0 - d,
                    d * (100.0 / bW) + 1.0 - d)
            val k = 1.0 / (5.0 * adaptingLuminance + 1.0)
            val k4 = k * k * k * k
            val k4F = 1.0 - k4
            val fl = k4 * adaptingLuminance + 0.1 * k4F * k4F * Math.cbrt(5.0 * adaptingLuminance)
            val n = ColorMath.yFromLstar(backgroundLstar) / whitePoint[1]
            val z = 1.48 + sqrt(n)
            val nbb = 0.725 / n.pow(0.2)
            val ncb = nbb
            val rgbAFactors = doubleArrayOf(
                    (fl * rgbD[0] * rW / 100.0).pow(0.42),
                    (fl * rgbD[1] * gW / 100.0).pow(0.42),
                    (fl * rgbD[2] * bW / 100.0).pow(0.42))
            val rgbA = doubleArrayOf(
                    400.0 * rgbAFactors[0] / (rgbAFactors[0] + 27.13),
                    400.0 * rgbAFactors[1] / (rgbAFactors[1] + 27.13),
                    400.0 * rgbAFactors[2] / (rgbAFactors[2] + 27.13))
            val aw = (2.0 * rgbA[0] + rgbA[1] + 0.05 * rgbA[2]) * nbb
            return ViewingConditions(n, aw, nbb, ncb, c, nc, rgbD, fl, fl.pow(0.25), z)
        }
    }
}
