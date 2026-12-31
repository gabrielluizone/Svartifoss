package com.svartifoss.snfell.common.scene

import com.svartifoss.snfell.common.panel.PanelSkins
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The parts of the ten layouts chosen on 2026-12-30 that can be checked without drawing. */
class ChosenScenesTest {
    private val chosen = listOf("geysir", "hourglass", "sonar", "instant", "rose_window", "lava", "neon_sign",
            "console", "contour", "enso")

    @Test
    fun `each is a layout with panels and a queue of its own`() {
        chosen.forEach { key ->
            assertTrue(key, SceneFaces.of(key) != null)
            assertEquals(key, key, PanelSkins.of(key)?.key)
        }
    }

    @Test
    fun `the sand runs down and piles up as the song goes on`() {
        var surface = HourglassScene.surfaceAt(0f)
        var pile = HourglassScene.pileAt(0f)
        for (step in 1..20) {
            val heard = step / 20f
            assertTrue(HourglassScene.surfaceAt(heard) >= surface)
            assertTrue(HourglassScene.pileAt(heard) >= pile)
            surface = HourglassScene.surfaceAt(heard)
            pile = HourglassScene.pileAt(heard)
        }
        assertEquals(0f, HourglassScene.pileAt(0f), 0f)
    }

    @Test
    fun `one more petal is lit for each twelfth of the song`() {
        assertEquals(0f, RoseWindowScene.litAt(0f), 0f)
        assertEquals(6f, RoseWindowScene.litAt(.5f), 1e-4f)
        assertEquals(RoseWindowScene.PETALS.toFloat(), RoseWindowScene.litAt(1.4f), 0f)
    }

    @Test
    fun `the bar of hashes says how much was heard`() {
        assertEquals("[--------------]   0%", ConsoleScene.bar(0))
        assertEquals("[#######-------]  50%", ConsoleScene.bar(7))
        assertEquals("[##############] 100%", ConsoleScene.bar(99))
    }

    @Test
    fun `a contour line runs between the higher and the lower ground`() {
        // A slope from left to right: the line at a half lies down the middle, straight.
        val across = 5
        val values = FloatArray(across * across) { (it % across) / (across - 1f) }
        val pieces = ContourScene.contour(values, across, .5f, 10f)
        assertTrue(pieces.isNotEmpty())
        for (index in pieces.indices step 2) assertEquals(20f, pieces[index], 1e-3f)
        assertTrue(ContourScene.contour(values, across, 1.5f, 10f).isEmpty())
    }

    @Test
    fun `the photo develops in its first seconds and stays developed`() {
        assertEquals(0f, InstantScene.developed(0L), 0f)
        assertTrue(InstantScene.developed(InstantScene.DEVELOPING_MS / 2) in .3f..0.7f)
        assertEquals(1f, InstantScene.developed(InstantScene.DEVELOPING_MS), 0f)
        assertEquals(1f, InstantScene.developed(10 * 60_000L), 0f)
    }
}
