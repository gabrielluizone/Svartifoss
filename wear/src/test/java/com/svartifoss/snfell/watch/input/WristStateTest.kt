package com.svartifoss.snfell.watch.input

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WristStateTest {
    private val wrist = WristState()

    @Test
    fun `a watch that stays off was taken off, and says so once`() {
        assertFalse(wrist.onReading(onBody = true, nowMs = 0))
        assertTrue(wrist.onReading(onBody = false, nowMs = 1_000))
        assertFalse(wrist.cameOff(5_999))
        assertTrue(wrist.worn)
        assertTrue(wrist.cameOff(6_000))
        assertFalse(wrist.worn)
        assertFalse(wrist.cameOff(20_000))
    }

    @Test
    fun `the time starts again when the sensor changes its mind`() {
        wrist.onReading(onBody = true, nowMs = 0)
        wrist.onReading(onBody = false, nowMs = 1_000)
        assertFalse(wrist.onReading(onBody = true, nowMs = 3_000))
        assertFalse(wrist.cameOff(6_000))
        assertTrue(wrist.onReading(onBody = false, nowMs = 4_000))
        assertFalse(wrist.cameOff(8_000))
        assertTrue(wrist.cameOff(9_000))
    }

    @Test
    fun `the same answer twice does not start the time again`() {
        wrist.onReading(onBody = true, nowMs = 0)
        wrist.onReading(onBody = false, nowMs = 1_000)
        assertTrue(wrist.onReading(onBody = false, nowMs = 5_000))
        assertTrue(wrist.cameOff(10_000))
    }

    @Test
    fun `a sensor that never saw this wrist is not believed`() {
        assertFalse(wrist.onReading(onBody = false, nowMs = 0))
        assertFalse(wrist.cameOff(60_000))
        assertTrue(wrist.worn)
    }

    @Test
    fun `it can be put on and taken off again`() {
        wrist.onReading(onBody = true, nowMs = 0)
        wrist.onReading(onBody = false, nowMs = 1_000)
        wrist.cameOff(6_000)
        assertFalse(wrist.onReading(onBody = false, nowMs = 7_000))
        assertFalse(wrist.onReading(onBody = true, nowMs = 90_000))
        assertTrue(wrist.worn)
        assertTrue(wrist.onReading(onBody = false, nowMs = 100_000))
        assertTrue(wrist.cameOff(105_000))
    }
}
