package com.svartifoss.snfell.common.glass

import com.svartifoss.snfell.common.glass.GlassBaker.Companion.contrast
import com.svartifoss.snfell.common.glass.GlassBaker.Companion.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassTintTest {
    private val accents = listOf(0xFF000000, 0xFFFFFFFF, 0xFF808080, 0xFFFF0000, 0xFFFFE100, 0xFF00FF66,
            0xFF0000FF, 0xFF8855CC, 0xFF331100).map { it.toInt() }

    /** The choice between the two is a choice between dark and white icons, whatever the cover is. */
    @Test
    fun lightGlassAlwaysHasADarkIconAndDarkGlassAWhiteOne() {
        for (accent in accents) {
            val light = GlassTint.light(accent)
            val dark = GlassTint.dark(accent)
            assertTrue(luminance(light.color) > .4f && luminance(light.ink) < .03f)
            assertTrue(luminance(dark.color) < .2f && luminance(dark.ink) > .85f)
            assertTrue(contrast(luminance(light.color), luminance(light.ink)) >= 7f)
            assertTrue(contrast(luminance(dark.color), luminance(dark.ink)) >= 5f)
        }
    }

    /** Previous and next are nothing but icons on a sheet, so they have to be read from further away. */
    @Test
    fun aSheetIsNearlyWhiteOrNearlyBlack() {
        for (accent in accents) for (tone in listOf(GlassTone.LIGHT, GlassTone.DARK)) {
            val sheet = GlassTint.sheet(tone, accent)
            assertTrue(contrast(luminance(sheet.color), luminance(sheet.ink)) >= 9f)
            assertEquals(tone == GlassTone.LIGHT, luminance(sheet.color) > .5f)
        }
    }

    @Test
    fun aTintOnItsWayIsBetweenTheTwo() {
        val from = GlassTint(0xFF000000.toInt(), 0xFFFFFFFF.toInt())
        val to = GlassTint(0xFFFFFFFF.toInt(), 0xFF000000.toInt())
        assertEquals(from, from.towards(to, 0f))
        assertEquals(to, from.towards(to, 1f))
        assertEquals(0xFF808080.toInt(), from.towards(to, .5f).shownColor)
        assertEquals(0xFF808080.toInt(), from.towards(to, .7f).shownInk)
    }

    /** Glass and icon trade places, so for a moment they are alike. That moment has to be short. */
    @Test
    fun theIconCanBeReadForNearlyTheWholeTurn() {
        for (accent in accents) {
            val lost = (0..100).count {
                val tint = GlassTint.light(accent).towards(GlassTint.dark(accent), it / 100f)
                contrast(luminance(tint.shownColor), luminance(tint.shownInk)) < 3f
            }
            assertTrue("$lost% with accent ${Integer.toHexString(accent)}", lost <= 20)
        }
    }

    @Test
    fun theStoredValuesNeverChange() {
        assertEquals(listOf("clear_glass", "clear_glass_light", "clear_glass_dark",
                "frosted_glass", "frosted_glass_light", "frosted_glass_dark",
                "glass_pill_light", "glass_pill_dark"), GlassLook.entries.map { it.value })
        // The names of older, plain looks that have the word in them.
        for (other in listOf("glass", "uniform_glass", "uniform_glass_light", "filled", "", null)) {
            assertNull(GlassLook.of(other))
        }
        assertEquals(GlassTone.DARK, GlassLook.of("frosted_glass_dark")!!.tone)
        assertEquals(GlassStyle.CLEAR, GlassLook.of("clear_glass_light")!!.style)
        for (look in GlassLook.entries) {
            assertEquals(look.takeIf { !it.sheet }, GlassLook.ofButton(look.value))
        }
    }
}
