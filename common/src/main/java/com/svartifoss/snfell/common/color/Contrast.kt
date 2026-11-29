/*
 * Ported to Kotlin from Material Color Utilities (contrast/Contrast.java),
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
import kotlin.math.max

/**
 * WCAG 2 contrast ratios between tones, and the tone that reaches a given ratio.
 *
 * This is the arithmetic Material's dynamic colour guarantees its contrast with. It works on tone
 * (CIE L*, 0..100) rather than on a colour, because a tone found here is applied with [Hct.from] at
 * the colour's own hue and chroma: the colour changes lightness and nothing else, which is what
 * lets a corrected album colour still read as the album's. [Legibility] is the app-facing half.
 *
 * Luminance (Y) is on the reference's 0..100 scale throughout, so the WCAG formula
 * `(L1 + 0.05) / (L2 + 0.05)` appears here as `(Y1 + 5) / (Y2 + 5)`.
 */
object Contrast {

    /** The contrast of a colour with itself. */
    const val RATIO_MIN = 1.0

    /** Black against white. */
    const val RATIO_MAX = 21.0

    /** WCAG large text, and icons and other graphical objects (SC 1.4.3 / 1.4.11). */
    const val RATIO_30 = 3.0

    /** WCAG body text (SC 1.4.3). */
    const val RATIO_45 = 4.5

    /** WCAG enhanced body text (SC 1.4.6). */
    const val RATIO_70 = 7.0

    // How far a solved ratio may fall short of the one asked for before the solve is called
    // impossible - the reference's tolerance for floating-point round trips.
    private const val CONTRAST_RATIO_EPSILON = 0.04

    // The tone a solve returns is pushed this far past the exact answer, because a tone is turned
    // into an 8-bit colour afterwards and that rounding would otherwise land just short of it.
    private const val LUMINANCE_GAMUT_MAP_TOLERANCE = 0.4

    /** The contrast ratio of two luminances on the 0..100 scale, in either order. */
    fun ratioOfYs(y1: Double, y2: Double): Double {
        val lighter = max(y1, y2)
        val darker = if (lighter == y2) y1 else y2
        return (lighter + 5.0) / (darker + 5.0)
    }

    /** The contrast ratio of two tones, in either order. Tones outside 0..100 are clamped. */
    fun ratioOfTones(t1: Double, t2: Double): Double = ratioOfYs(
            ColorMath.yFromLstar(t1.coerceIn(0.0, 100.0)),
            ColorMath.yFromLstar(t2.coerceIn(0.0, 100.0)))

    /**
     * The tone, lighter than [tone], that has [ratio] against it - or -1 when no tone up to 100
     * reaches it (or [tone] is out of range).
     */
    fun lighter(tone: Double, ratio: Double): Double {
        if (tone < 0.0 || tone > 100.0) return -1.0
        val darkY = ColorMath.yFromLstar(tone)
        val lightY = ratio * (darkY + 5.0) - 5.0
        if (lightY < 0.0 || lightY > 100.0) return -1.0
        val realContrast = ratioOfYs(lightY, darkY)
        val delta = abs(realContrast - ratio)
        if (realContrast < ratio && delta > CONTRAST_RATIO_EPSILON) return -1.0
        val returnValue = ColorMath.lstarFromY(lightY) + LUMINANCE_GAMUT_MAP_TOLERANCE
        if (returnValue < 0 || returnValue > 100) return -1.0
        return returnValue
    }

    /** [lighter], or 100 when it cannot reach [ratio]: the lightest tone there is. */
    fun lighterUnsafe(tone: Double, ratio: Double): Double {
        val safe = lighter(tone, ratio)
        return if (safe < 0.0) 100.0 else safe
    }

    /**
     * The tone, darker than [tone], that has [ratio] against it - or -1 when no tone down to 0
     * reaches it (or [tone] is out of range).
     */
    fun darker(tone: Double, ratio: Double): Double {
        if (tone < 0.0 || tone > 100.0) return -1.0
        val lightY = ColorMath.yFromLstar(tone)
        val darkY = ((lightY + 5.0) / ratio) - 5.0
        if (darkY < 0.0 || darkY > 100.0) return -1.0
        val realContrast = ratioOfYs(lightY, darkY)
        val delta = abs(realContrast - ratio)
        if (realContrast < ratio && delta > CONTRAST_RATIO_EPSILON) return -1.0
        val returnValue = ColorMath.lstarFromY(darkY) - LUMINANCE_GAMUT_MAP_TOLERANCE
        if (returnValue < 0 || returnValue > 100) return -1.0
        return returnValue
    }

    /** [darker], or 0 when it cannot reach [ratio]: the darkest tone there is. */
    fun darkerUnsafe(tone: Double, ratio: Double): Double = max(0.0, darker(tone, ratio))
}
