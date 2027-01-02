package com.svartifoss.snfell.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VolumeLevelsTest {

    @Test
    fun everyLevelComesBackFromItsOwnFraction() {
        for (levels in listOf(7, 15, 16, 25, 30, 100, 127, 150)) {
            for (level in 0..levels) {
                assertEquals("$level of $levels", level,
                        VolumeLevels.levelOf(level / levels.toFloat(), levels))
            }
        }
    }

    @Test
    fun aStepOfTheCrownIsOneLevelOfAPhone() {
        for (levels in listOf(15, 16, 25, 30)) {
            for (level in 0 until levels) {
                val up = VolumeLevels.stepped(level / levels.toFloat(), 1, levels)
                assertEquals(level + 1, VolumeLevels.levelOf(up, levels))
                assertEquals(level, VolumeLevels.levelOf(VolumeLevels.stepped(up, -1, levels), levels))
            }
        }
    }

    @Test
    fun anOutputWithManyLevelsIsCrossedInAboutAsManySteps() {
        for (levels in listOf(100, 127, 150, 255)) {
            var volume = 0f
            var steps = 0
            while (volume < 1f) {
                volume = VolumeLevels.stepped(volume, 1, levels)
                steps++
            }
            assertTrue("$steps steps across $levels levels", steps in 24..27)
        }
    }

    @Test
    fun aStepStartsFromTheNearestLevelAndStopsAtTheEnds() {
        assertEquals(8 / 15f, VolumeLevels.stepped(0.47f, 1, 15), 0f)
        assertEquals(1f, VolumeLevels.stepped(0.96f, 3, 15), 0f)
        assertEquals(0f, VolumeLevels.stepped(0.04f, -2, 15), 0f)
        assertEquals(0.3f, VolumeLevels.stepped(0.3f, 2, 0), 0f)
    }

    /** Five per cent of fifteen levels is less than one of them: the press used to do nothing. */
    @Test
    fun aButtonAlwaysReachesAnotherLevel() {
        for (levels in listOf(7, 15, 25, 100)) {
            for (level in 1 until levels) {
                val volume = level / levels.toFloat()
                for (change in listOf(0.01f, 0.05f, 0.1f)) {
                    assertTrue(VolumeLevels.levelOf(
                            VolumeLevels.changedBy(volume, change, levels), levels) > level)
                    assertTrue(VolumeLevels.levelOf(
                            VolumeLevels.changedBy(volume, -change, levels), levels) < level)
                }
            }
        }
        assertEquals(0.5f, VolumeLevels.changedBy(0.4f, 0.1f, 0), 0.0001f)
        assertEquals(1f, VolumeLevels.changedBy(0.98f, 0.1f, 0), 0f)
        assertEquals(1f, VolumeLevels.changedBy(1f, 0.1f, 15), 0f)
    }

    /** A malformed message must not take the phone's service down. */
    @Test
    fun somethingThatIsNoNumberIsSilence() {
        assertEquals(0, VolumeLevels.levelOf(Float.NaN, 15))
    }
}
