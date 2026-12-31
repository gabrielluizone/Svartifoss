package com.svartifoss.snfell.common.scene

import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.QueueStyles
import com.svartifoss.snfell.common.panel.PanelSkins
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The twenty layouts chosen on 2026-12-31, one for each kind of music. Like every theme of the
 * player they are pieces: whatever a layout brings has to work with what another one brings, so
 * none of them may hold on to the cover, its filter, its shape or its ground.
 */
class GenreScenesTest {
    private val genres = listOf("herbarium", "saddle", "stack", "zine", "choir", "lumen", "datamosh", "cypher",
            "eight_oh_eight", "overture", "keys", "hoarfrost", "penzance", "anvil", "porteira", "paredao", "calcadao",
            "laser", "photocard", "lamplight")

    @Test
    fun `each is a layout with panels and a queue of its own`() {
        assertEquals(20, genres.distinct().size)
        genres.forEach { key ->
            assertTrue(key, SceneFaces.of(key) != null)
            assertEquals(key, key, PanelSkins.of(key)?.key)
            assertTrue(key, QueueStyles.isKnown(key))
        }
    }

    /** The ground and the extras switch off, and the cover takes the shape somebody chose. */
    @Test
    fun `nothing of theirs is fixed`() {
        genres.forEach { key ->
            val face = SceneFaces.of(key)!!
            assertTrue(key, face.dressed)
            assertTrue(key, face.grounded)
            assertTrue(key, face.hasCoverWindow)
            assertFalse(key, face.coversGlass)
            assertTrue(key, face.drawsCover)
            assertTrue(key, face.fixed.isEmpty())
        }
    }

    /** A look of their own is only where any other filter can be chosen in its place. */
    @Test
    fun `their filter is a default, never part of the drawing`() {
        val filter = MiscPreferences.ALBUM_ART_FILTER.key
        assertEquals("moonlight", SceneFaces.of("hoarfrost")!!.defaultFor(filter))
        assertEquals("vintage", SceneFaces.of("penzance")!!.defaultFor(filter))
        genres.filterNot { it == "hoarfrost" || it == "penzance" }.forEach {
            assertEquals(it, MiscPreferences.ALBUM_ART_FILTER.defaultValue, SceneFaces.of(it)!!.defaultFor(filter))
        }
    }

    @Test
    fun `nothing beats while the song is paused or where things may not move`() {
        val now = SceneMoment().apply {
            playing = true
            flow = 1f
            seconds = 12.25f
        }
        val playing = (0 until 40).map { beatOf(now.apply { seconds = 12f + it * .05f }, 120f) }
        assertTrue(playing.any { it > .5f })
        playing.forEach { assertTrue(it in 0f..1f) }
        now.flow = 0f
        assertEquals(0f, beatOf(now, 120f), 0f)
        now.flow = 1f
        now.decorated = false
        assertEquals(0f, beatOf(now, 120f), 0f)
        now.decorated = true
        val silent = BooleanArray(16)
        assertEquals(0f, beatOf(now, 120f, silent), 0f)
    }

    @Test
    fun `the progress of each one only goes forward`() {
        var stitches = 0
        var gold = 0
        var pointer = StackScene.pointerAt(0f)
        var bar = OvertureScene.barAt(0f)
        var marks = 0f
        var groove = AnvilScene.angleAt(0f)
        var sun = PorteiraScene.sunAt(0f, ground = true)
        var meter = 0
        var lights = 0
        for (step in 1..40) {
            val heard = step / 40f
            assertTrue(SaddleScene.sewn(heard) >= stitches)
            assertTrue(ChoirScene.goldAt(heard) >= gold)
            assertTrue(StackScene.pointerAt(heard) >= pointer)
            assertTrue(OvertureScene.barAt(heard) >= bar)
            assertTrue(PenzanceScene.litAt(heard) >= marks)
            assertTrue(AnvilScene.angleAt(heard) >= groove)
            assertTrue(PorteiraScene.sunAt(heard, ground = true) >= sun)
            assertTrue(ParedaoScene.litAt(heard) >= meter)
            assertTrue(LaserScene.litAt(heard) >= lights)
            stitches = SaddleScene.sewn(heard)
            gold = ChoirScene.goldAt(heard)
            pointer = StackScene.pointerAt(heard)
            bar = OvertureScene.barAt(heard)
            marks = PenzanceScene.litAt(heard)
            groove = AnvilScene.angleAt(heard)
            sun = PorteiraScene.sunAt(heard, ground = true)
            meter = ParedaoScene.litAt(heard)
            lights = LaserScene.litAt(heard)
        }
        assertEquals(SaddleScene.STITCHES, SaddleScene.sewn(1f))
        assertEquals(ChoirScene.PIPES, ChoirScene.goldAt(1f))
        assertEquals(PenzanceScene.MARKS.toFloat(), PenzanceScene.litAt(1f), 0f)
        assertEquals(ParedaoScene.SEGMENTS, ParedaoScene.litAt(1f))
        assertEquals(LaserScene.LIGHTS, LaserScene.litAt(1f))
        assertEquals(0, ParedaoScene.litAt(0f))
    }

    /** Without the layout's own ground the sun stays above the title, with nothing to set behind. */
    @Test
    fun `the sun sets behind the field only where there is one`() {
        assertTrue(PorteiraScene.sunAt(1f, ground = true) > PorteiraScene.sunAt(1f, ground = false))
        assertEquals(PorteiraScene.sunAt(0f, ground = true), PorteiraScene.sunAt(0f, ground = false), 0f)
    }

    /** The ink of a layout whose text lies on its paper follows the switch of that paper. */
    @Test
    fun `text on paper changes with the paper`() {
        assertNotEquals(ZineScene.inkOn(true), ZineScene.inkOn(false))
        assertNotEquals(OvertureScene.inkOn(true), OvertureScene.inkOn(false))
        assertNotEquals(LamplightScene.inkOn(true), LamplightScene.inkOn(false))
        val moment = SceneMoment().apply { colors = SceneColors(0x808080, 0x606060, 0xA0A0A0) }
        moment.details = true
        val onNote = LamplightScene.lines(moment).first { it.part == SceneLine.Part.TITLE }.color
        moment.details = false
        val bare = LamplightScene.lines(moment).first { it.part == SceneLine.Part.TITLE }.color
        assertNotEquals(onNote, bare)
    }

    /** Snow on a grey cover is grey or white, and on any other the colour of the cover. */
    @Test
    fun `the snow takes the colour of the cover`() {
        val grey = HoarfrostScene.snowOf(SceneColors(0x7A7A7A, 0x5A5A5A, 0x9A9A9A))
        val red = HoarfrostScene.snowOf(SceneColors(0xC62828, 0x8E2424, 0xE57373))
        val r = grey shr 16 and 0xFF
        val g = grey shr 8 and 0xFF
        val b = grey and 0xFF
        assertTrue(maxOf(r, g, b) - minOf(r, g, b) < 12)
        assertTrue((red shr 16 and 0xFF) > (red and 0xFF) + 8)
    }

    @Test
    fun `the waves drift by less than one wave`() {
        for (second in 0..120) assertTrue(CalcadaoScene.driftAt(second * .7f) in 0f..CalcadaoScene.PERIOD)
    }
}
