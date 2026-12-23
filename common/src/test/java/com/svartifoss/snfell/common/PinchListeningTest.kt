package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.PinchSurroundings.Front
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinchListeningTest {
    private fun counts(detector: PinchDetector, scope: PinchScope, front: Front, screenOn: Boolean = true,
                       armDown: Boolean = false) =
            PinchListening.counts(detector, scope, PinchSurroundings(screenOn, front), armDown)

    private fun listens(detector: PinchDetector, scope: PinchScope, front: Front, screenOn: Boolean = true,
                        armDown: Boolean = false) =
            PinchListening.listens(detector, scope, PinchSurroundings(screenOn, front), armDown)

    @Test
    fun `unknown values fall back to the defaults`() {
        assertEquals(PinchScope.SCREEN, PinchScope.parse(null))
        assertEquals(PinchScope.SCREEN, PinchScope.parse("somewhere"))
        assertEquals(PinchMode.NATIVE, PinchMode.parse("future"))
        PinchScope.entries.forEach { assertEquals(it, PinchScope.parse(it.value)) }
        PinchMode.entries.forEach { assertEquals(it, PinchMode.parse(it.value)) }
    }

    @Test
    fun `nothing listens or counts while nobody wears the watch`() {
        for (detector in PinchDetector.entries) for (scope in PinchScope.entries) {
            for (screenOn in listOf(true, false)) {
                val off = PinchSurroundings(screenOn, Front.PLAYER, worn = false)
                assertFalse(PinchListening.listens(detector, scope, off, armDown = true))
                assertFalse(PinchListening.counts(detector, scope, off, armDown = true))
            }
        }
    }

    @Test
    fun `the watch's sensor stays warm while the screen is on and is asked about the scope later`() {
        assertTrue(listens(PinchDetector.SENSOR, PinchScope.PLAYER, Front.ELSEWHERE))
        assertFalse(counts(PinchDetector.SENSOR, PinchScope.PLAYER, Front.ELSEWHERE))
        assertFalse(counts(PinchDetector.SENSOR, PinchScope.PLAYER, Front.OTHER_SCREEN))
        assertTrue(counts(PinchDetector.SENSOR, PinchScope.PLAYER, Front.PLAYER))
        assertTrue(counts(PinchDetector.SENSOR, PinchScope.SCREEN, Front.ELSEWHERE))
    }

    @Test
    fun `only the last scope listens with the screen off, and only through the sensor`() {
        for (front in listOf(Front.ELSEWHERE, Front.PLAYER, Front.OTHER_SCREEN)) {
            for (scope in PinchScope.entries) {
                val expected = scope == PinchScope.ALWAYS
                assertEquals(expected, listens(PinchDetector.SENSOR, scope, front, screenOn = false))
                assertEquals(expected, counts(PinchDetector.SENSOR, scope, front, screenOn = false))
                assertFalse(listens(PinchDetector.WINDOW, scope, front, screenOn = false))
                assertFalse(listens(PinchDetector.MOTION, scope, front, screenOn = false))
            }
        }
    }

    @Test
    fun `the other two never listen outside the app's own screens`() {
        for (detector in listOf(PinchDetector.WINDOW, PinchDetector.MOTION)) {
            for (scope in PinchScope.entries) {
                assertFalse(listens(detector, scope, Front.ELSEWHERE))
                assertTrue(listens(detector, scope, Front.PLAYER))
            }
            assertTrue(listens(detector, PinchScope.SCREEN, Front.OTHER_SCREEN))
            assertFalse(listens(detector, PinchScope.PLAYER, Front.OTHER_SCREEN))
        }
    }

    @Test
    fun `the arm-down detector listens with the screen off only, whatever the scope`() {
        for (scope in PinchScope.entries) for (front in listOf(Front.ELSEWHERE, Front.PLAYER, Front.OTHER_SCREEN)) {
            assertTrue(listens(PinchDetector.RESTING, scope, front, screenOn = false, armDown = true))
            assertTrue(counts(PinchDetector.RESTING, scope, front, screenOn = false, armDown = true))
            assertFalse(listens(PinchDetector.RESTING, scope, front, screenOn = false))
            assertFalse(listens(PinchDetector.RESTING, scope, front, armDown = true))
            assertFalse("a touch can turn the screen on",
                    counts(PinchDetector.RESTING, scope, front, armDown = true))
        }
    }

    @Test
    fun `the arm gesture follows the scope, and needs the arm-down option with the screen off`() {
        assertTrue(listens(PinchDetector.ARM, PinchScope.PLAYER, Front.ELSEWHERE))
        assertFalse(counts(PinchDetector.ARM, PinchScope.PLAYER, Front.ELSEWHERE))
        assertTrue(counts(PinchDetector.ARM, PinchScope.PLAYER, Front.PLAYER))
        assertTrue(counts(PinchDetector.ARM, PinchScope.SCREEN, Front.ELSEWHERE))
        for (scope in PinchScope.entries) {
            assertFalse("the scope alone never pays for the gyroscope",
                    listens(PinchDetector.ARM, scope, Front.ELSEWHERE, screenOn = false))
            assertTrue(counts(PinchDetector.ARM, scope, Front.ELSEWHERE, screenOn = false, armDown = true))
        }
    }

    @Test
    fun `nothing runs during a calibration`() {
        for (detector in PinchDetector.entries) for (scope in PinchScope.entries) {
            assertFalse(listens(detector, scope, Front.CALIBRATION))
            assertFalse(counts(detector, scope, Front.CALIBRATION))
            assertFalse(listens(detector, scope, Front.CALIBRATION, screenOn = false, armDown = true))
            assertFalse(counts(detector, scope, Front.CALIBRATION, screenOn = false, armDown = true))
        }
    }

    @Test
    fun `one pinch seen by two detectors runs once, two pinches run twice`() {
        val merger = PinchMerger()
        assertTrue(merger.accept(PinchDetector.SENSOR, 1_000))
        assertFalse(merger.accept(PinchDetector.MOTION, 1_350))
        assertTrue("the same detector reports each pinch once", merger.accept(PinchDetector.SENSOR, 1_400))
        assertTrue(merger.accept(PinchDetector.MOTION, 1_400 + PinchMerger.SAME_PINCH_MS))
    }

    @Test
    fun `a pinch whose samples waited in a batch is still the same pinch`() {
        val merger = PinchMerger()
        assertTrue(merger.accept(PinchDetector.SENSOR, 1_000))
        assertFalse(merger.accept(PinchDetector.RESTING, 2_200))
        assertTrue(merger.accept(PinchDetector.RESTING, 1_000 + PinchMerger.SAME_PINCH_BATCHED_MS))
    }
}
