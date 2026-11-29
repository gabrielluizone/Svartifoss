package com.svartifoss.snfell.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the HSL rules the classic colour engine and the surfaces still share. The colour-int entry
 * points delegate to androidx ColorUtils (Android runtime, unavailable here - see
 * [PaletteTransformsTest]), which is why the decisions live in pure functions over HSL components.
 *
 * The harmonies themselves are the Material engine's now, and are pinned in
 * [MaterialHarmonyTreatmentTest].
 */
class ColorHarmonyTest {

    @Test
    fun rotateHueWrapsAroundTheWheelInBothDirections() {
        assertEquals(10f, ColorHarmony.rotateHue(370f, 0f), 1e-4f)
        assertEquals(100f, ColorHarmony.rotateHue(340f, 120f), 1e-4f)
        assertEquals(350f, ColorHarmony.rotateHue(20f, -30f), 1e-4f)
        assertEquals(200f, ColorHarmony.rotateHue(200f, 360f), 1e-4f)
    }

    @Test
    fun shortestHueDistanceTakesTheShorterArc() {
        assertEquals(20f, ColorHarmony.shortestHueDistance(350f, 10f), 1e-4f)
        assertEquals(180f, ColorHarmony.shortestHueDistance(0f, 180f), 1e-4f)
        assertEquals(0f, ColorHarmony.shortestHueDistance(90f, 90f), 1e-4f)
    }

    @Test
    fun nearNeutralSourcesDegradeToTonal() {
        assertTrue(ColorHarmony.degradesToTonal(0f))
        assertTrue(ColorHarmony.degradesToTonal(ColorHarmony.CHROMATIC_SATURATION_FLOOR - 0.01f))
        assertFalse(ColorHarmony.degradesToTonal(ColorHarmony.CHROMATIC_SATURATION_FLOOR))
        assertFalse(ColorHarmony.degradesToTonal(0.8f))
    }

    /**
     * Measured on one watch screen from one accent: artist line at saturation 0.00, quick panel at
     * 0.33, transport buttons at 0.38, phone palette dots at 0.45. Ninety-seven call sites clamp
     * the accent up to thirteen different floors, so a colourless cover had no single colour for
     * anything to report. Promoting it once is what gives the classic engine one answer.
     */
    @Test
    fun promotedNeutralSaturationGivesAColourlessAccentARealOne() {
        assertEquals(
                ColorHarmony.NEUTRAL_ACCENT_SATURATION,
                ColorHarmony.promotedNeutralSaturation(0f),
                1e-4f)
        assertEquals(
                ColorHarmony.NEUTRAL_ACCENT_SATURATION,
                ColorHarmony.promotedNeutralSaturation(ColorHarmony.CHROMATIC_SATURATION_FLOOR - 0.01f),
                1e-4f)
    }

    @Test
    fun promotedNeutralSaturationLeavesEveryChromaticSourceAlone() {
        // The common case has to be a no-op, or fixing the monochrome report would silently
        // restate every other album's palette.
        assertEquals(
                ColorHarmony.CHROMATIC_SATURATION_FLOOR,
                ColorHarmony.promotedNeutralSaturation(ColorHarmony.CHROMATIC_SATURATION_FLOOR),
                1e-4f)
        assertEquals(0.33f, ColorHarmony.promotedNeutralSaturation(0.33f), 1e-4f)
        assertEquals(0.9f, ColorHarmony.promotedNeutralSaturation(0.9f), 1e-4f)
    }

    @Test
    fun aFullTurnLeavesTheHueWhereItStarted() {
        assertEquals(200f, ColorHarmony.rotateHue(200f, 360f), 1e-4f)
        assertEquals(0f, ColorHarmony.shortestHueDistance(200f, ColorHarmony.rotateHue(200f, 360f)), 1e-4f)
    }
}
