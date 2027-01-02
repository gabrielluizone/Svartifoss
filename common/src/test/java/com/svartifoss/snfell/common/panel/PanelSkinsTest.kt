package com.svartifoss.snfell.common.panel

import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.OverlayBackdropResolver
import com.svartifoss.snfell.common.QueueStyles
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.common.scene.SceneFaces
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PanelSkinsTest {

    /** Covers of every kind: bright, dark, grey, white and black. */
    private val covers = listOf(
            PanelColors(0xFFE53935.toInt(), 0xFF1E88E5.toInt(), 0xFFFDD835.toInt()),
            PanelColors(0xFF0D1B3A.toInt(), 0xFF14401C.toInt(), 0xFF3A0D2E.toInt()),
            PanelColors(0xFF808080.toInt(), 0xFF606060.toInt(), 0xFFA0A0A0.toInt()),
            PanelColors(0xFFFFFFFF.toInt(), 0xFFF5F5DC.toInt(), 0xFFE0FFFF.toInt()),
            PanelColors(0xFF000000.toInt(), 0xFF000000.toInt(), 0xFF000000.toInt()))

    private val panels = SceneFaces.ALL.map { it.panels }.toSet()

    @Test
    fun everyLayoutHasItsPanelsUnderItsOwnKey() {
        assertEquals(panels, PanelSkins.ALL.map { it.key }.toSet())
        assertEquals(PanelSkins.ALL.size, PanelSkins.ALL.map { it.key }.distinct().size)
        assertEquals(SceneFaces.ALL.size, panels.size)
    }

    /** Two volume styles had the names of two layouts before those had panels. */
    @Test
    fun onlyPanelsThatCannotHaveTheLayoutsNameHaveOneOfTheirOwn() {
        assertEquals(mapOf("aurora" to "northern_lights", "spectrum" to "analyzer"),
                SceneFaces.ALL.filter { it.panels != it.key }.associate { it.key to it.panels })
        PanelSkins.ALL.forEach { assertEquals(it.key, it.key !in SceneFaces.KEYS, it.label != 0) }
    }

    @Test
    fun theLooksOfNoLayoutHaveTheirOwnKeysAndNames() {
        val extra = PanelSkins.EXTRA.map { it.key }
        assertEquals(extra.size, extra.distinct().size)
        assertTrue(extra.none { it in SceneFaces.KEYS })
        PanelSkins.EXTRA.forEach {
            assertTrue(it.key, it.label != 0)
            assertEquals(it, PanelSkins.of(it.key))
        }
    }

    @Test
    fun textAndGlyphsReadOnEverySurfaceForAnyCover() {
        (PanelSkins.ALL + PanelSkins.EXTRA).forEach { skin ->
            covers.forEach { colors ->
                assertTrue("${skin.key} row", Legibility.meets(skin.ink(colors), skin.fill(colors), Legibility.GLYPH))
                assertTrue("${skin.key} on", Legibility.meets(skin.onInk(colors), skin.onFill(colors), Legibility.GLYPH))
            }
        }
    }

    @Test
    fun everyLayoutHasAQueueUnderItsOwnKey() {
        panels.forEach { assertTrue(it, QueueStyles.isKnown(it)) }
        // Basalt's queue is older than the panels and is drawn by the queue itself. The looks that
        // belong to no layout have their queues too.
        assertEquals(panels - "basalt" + PanelSkins.EXTRA.map { it.key },
                QueueStyles.ALL.filter { it.skinned }.map { it.token }.toSet())
    }

    @Test
    fun everyLayoutHasItsOwnProgressScreen() {
        SceneFaces.ALL.forEach { face ->
            val style = face.defaultFor(MiscPreferences.WEAR_SEEK_STYLE.key)
            assertEquals(face.panels, style)
            assertEquals(face.panels, OverlayBackdropResolver.seekContentStyle(style))
        }
    }
}
