package com.svartifoss.snfell.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MoonPhaseTest {
    private val across = 40
    private val depth = FloatArray(across * across) { 1f - MoonPhase.NIGHT }

    /** How dark the shadow is at a point of the disc, from 0 to 255. */
    private fun dark(heard: Float, column: Int, row: Int = across / 2): Int {
        val pixels = IntArray(across * across)
        MoonPhase.shadow(MoonPhase.shadowAt(heard), across, depth, pixels)
        return pixels[row * across + column] ushr 24
    }

    @Test
    fun `a song starts on a dark disc and ends on a lit one`() {
        val night = ((1f - MoonPhase.NIGHT) * 255f).toInt()
        assertTrue(dark(0f, across / 2) >= night - 1)
        assertEquals(0, dark(1f, across / 2))
        assertEquals(0, dark(1f, 0))
    }

    @Test
    fun `the light grows from the left`() {
        assertEquals(0, dark(.5f, 1))
        assertTrue(dark(.5f, across - 2) > 0)
    }

    @Test
    fun `a cover with no position is more than half lit`() {
        assertEquals(0, dark(MoonPhase.RESTING, across / 2))
        assertTrue(dark(MoonPhase.RESTING, across - 1) > 0)
    }
}
