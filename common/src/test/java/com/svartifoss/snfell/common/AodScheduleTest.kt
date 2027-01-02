package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.scene.SceneFaces
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AodScheduleTest {

    @Test
    fun `off never dims and unknown values are off`() {
        (0..23).forEach { assertEquals(1f, AodNightDim.OFF.factorAt(it), 0f) }
        assertEquals(AodNightDim.OFF, AodNightDim.fromPref(null))
        assertEquals(AodNightDim.OFF, AodNightDim.fromPref("moon"))
    }

    @Test
    fun `the night window wraps midnight and has exact edges`() {
        val night = AodNightDim.NIGHT
        assertFalse(night.covers(21))
        assertTrue(night.covers(22))
        assertTrue(night.covers(23))
        assertTrue(night.covers(0))
        assertTrue(night.covers(6))
        assertFalse("07:00 is the first bright hour", night.covers(7))
        assertEquals(0.5f, night.factorAt(2), 0f)
        assertEquals(1f, night.factorAt(12), 0f)
    }

    @Test
    fun `the long night starts at dusk and ends after dawn`() {
        val long = AodNightDim.LONG_NIGHT
        assertFalse(long.covers(18))
        assertTrue(long.covers(19))
        assertTrue(long.covers(7))
        assertFalse(long.covers(8))
        assertEquals(0.6f, long.factorAt(20), 0f)
    }

    @Test
    fun `an out of range hour is clamped rather than crashing`() {
        assertTrue(AodNightDim.NIGHT.covers(99))   // clamps to 23
        assertTrue(AodNightDim.NIGHT.covers(-4))   // clamps to 0
    }

    @Test
    fun `the burn-in shift is the watch's own until somebody asks for more`() {
        assertEquals(AodShift.SYSTEM, AodShift.fromPref(MiscPreferences.WEAR_AOD_SHIFT.defaultValue))
        assertEquals(AodShift.SYSTEM, AodShift.fromPref(null))
        assertEquals(0, AodShift.SYSTEM.maxPixels)
        // Whoever chose one before that was the default still has it.
        assertEquals(AodShift.STANDARD, AodShift.fromPref("standard"))
    }

    @Test
    fun `the burn-in shift grows from gentle to wide`() {
        assertTrue(AodShift.GENTLE.maxPixels < AodShift.STANDARD.maxPixels)
        assertTrue(AodShift.STANDARD.maxPixels < AodShift.WIDE.maxPixels)
        assertEquals(5, AodShift.STANDARD.maxPixels)   // what the display has always used
        assertEquals(AodShift.WIDE, AodShift.fromPref("wide"))
    }

    @Test
    fun `standalone styles are recognised`() {
        assertTrue(AodStandaloneStyles.isStandalone("chrono"))
        assertTrue(AodStandaloneStyles.isStandalone("minute_ring"))
        assertTrue(AodStandaloneStyles.isStandalone("hex_frame"))
        assertFalse(AodStandaloneStyles.isStandalone("expressive"))
    }

    @Test
    fun `a layout is offered with an always-on screen of its own or has that of another`() {
        assertEquals("offered twice", AodLayouts.KEYS.size, AodLayouts.KEYS.toSet().size)
        assertEquals(emptySet<String>(), AodLayouts.KEYS.toSet() intersect AodLayouts.SHARED.keys)
        assertTrue(AodLayouts.KEYS.containsAll(SceneFaces.KEYS))
        assertTrue(ThemeAppearance.ALLOWED_BASE_FACES.containsAll(
                AodLayouts.KEYS + AodLayouts.SHARED.keys + AodLayouts.SHARED.values))
    }

    /** The small clock is above every other style, and would be a second one on these. */
    @Test
    fun `a style with a large clock of its own goes without the small one`() {
        (AodStandaloneStyles.ALL + SceneFaces.KEYS).forEach { assertTrue(it, AodStandaloneStyles.hasOwnClock(it)) }
        listOf("classic", "expressive", "poster").forEach { assertFalse(it, AodStandaloneStyles.hasOwnClock(it)) }
    }

    @Test
    fun `the later dimming windows cover the hours they are named for`() {
        assertTrue(AodNightDim.EVENING.covers(20))
        assertFalse(AodNightDim.EVENING.covers(23))
        assertTrue(AodNightDim.LATE_NIGHT.covers(2))
        assertFalse(AodNightDim.LATE_NIGHT.covers(12))
        assertTrue(AodNightDim.SMALL_HOURS.covers(3))
        assertFalse(AodNightDim.SMALL_HOURS.covers(0))
        (0..23).forEach { assertTrue(AodNightDim.ALL_DAY.covers(it)) }
        assertTrue(AodNightDim.SMALL_HOURS.factor < AodNightDim.NIGHT.factor)
        AodNightDim.entries.forEach { assertEquals(it, AodNightDim.fromPref(it.token)) }
    }

    @Test
    fun `the shift widths grow along the list`() {
        val widths = AodShift.entries.map { it.maxPixels }
        assertEquals(widths.sorted(), widths)
        AodShift.entries.forEach { assertEquals(it, AodShift.fromPref(it.token)) }
    }
}
