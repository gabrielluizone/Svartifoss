package com.svartifoss.snfell.common.color

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The port of Material Color Utilities' `Contrast`, pinned against the reference's own test vectors
 * (`ContrastTest.java`) and against the WCAG definition it implements.
 */
class ContrastTest {

    @Test
    fun ratioOfTones_outOfBoundsInput() {
        assertEquals(21.0, Contrast.ratioOfTones(-10.0, 110.0), 0.001)
    }

    @Test
    fun lighter_impossibleRatioErrors() {
        assertEquals(-1.0, Contrast.lighter(90.0, 10.0), 0.001)
    }

    @Test
    fun lighter_outOfBoundsInputAboveErrors() {
        assertEquals(-1.0, Contrast.lighter(110.0, 2.0), 0.001)
    }

    @Test
    fun lighter_outOfBoundsInputBelowErrors() {
        assertEquals(-1.0, Contrast.lighter(-10.0, 2.0), 0.001)
    }

    @Test
    fun lighterUnsafe_returnsMaxTone() {
        assertEquals(100.0, Contrast.lighterUnsafe(100.0, 2.0), 0.001)
    }

    @Test
    fun darker_impossibleRatioErrors() {
        assertEquals(-1.0, Contrast.darker(10.0, 20.0), 0.001)
    }

    @Test
    fun darker_outOfBoundsInputAboveErrors() {
        assertEquals(-1.0, Contrast.darker(110.0, 2.0), 0.001)
    }

    @Test
    fun darker_outOfBoundsInputBelowErrors() {
        assertEquals(-1.0, Contrast.darker(-10.0, 2.0), 0.001)
    }

    @Test
    fun darkerUnsafe_returnsMinTone() {
        assertEquals(0.0, Contrast.darkerUnsafe(0.0, 2.0), 0.001)
    }

    /** Black on white is the WCAG maximum, and a tone against itself the minimum. */
    @Test
    fun theRatioSpansOneToTwentyOne() {
        assertEquals(Contrast.RATIO_MAX, Contrast.ratioOfTones(0.0, 100.0), 0.001)
        assertEquals(Contrast.RATIO_MIN, Contrast.ratioOfTones(42.0, 42.0), 0.001)
        assertEquals(
                Contrast.ratioOfTones(20.0, 80.0), Contrast.ratioOfTones(80.0, 20.0), 1e-9)
    }

    /** A solved tone really reaches the ratio asked for, in both directions, across the range. */
    @Test
    fun aSolvedToneReachesItsRatio() {
        for (ratio in listOf(Contrast.RATIO_30, Contrast.RATIO_45, Contrast.RATIO_70)) {
            var ground = 0.0
            while (ground <= 100.0) {
                val lighter = Contrast.lighter(ground, ratio)
                if (lighter >= 0.0) {
                    assertTrue("lighter($ground, $ratio)", lighter > ground)
                    assertTrue(Contrast.ratioOfTones(lighter, ground) >= ratio - 0.04)
                }
                val darker = Contrast.darker(ground, ratio)
                if (darker >= 0.0) {
                    assertTrue("darker($ground, $ratio)", darker < ground)
                    assertTrue(Contrast.ratioOfTones(darker, ground) >= ratio - 0.04)
                }
                ground += 2.5
            }
        }
    }

    /** At 4.5:1 there is always at least one direction that works - the mid-grey worst case. */
    @Test
    fun bodyTextHasASolutionOnEveryGround() {
        var ground = 0.0
        while (ground <= 100.0) {
            assertTrue(
                    "no 4.5:1 tone for ground $ground",
                    Contrast.lighter(ground, Contrast.RATIO_45) >= 0.0 ||
                            Contrast.darker(ground, Contrast.RATIO_45) >= 0.0)
            ground += 0.5
        }
    }
}
