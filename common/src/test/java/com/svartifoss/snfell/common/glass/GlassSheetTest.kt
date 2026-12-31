package com.svartifoss.snfell.common.glass

import com.svartifoss.snfell.common.FaceGeometry
import com.svartifoss.snfell.common.TitleBand
import com.svartifoss.snfell.common.TransportRow
import com.svartifoss.snfell.common.scene.SceneFaces
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class GlassSheetTest {
    private val screens = listOf(192f, 204f, 213f, 225f, 233f, 240f)

    private fun GlassCut.outline(): GlassShape = shapes!!.single()

    private fun inside(outer: GlassShape, inner: GlassShape) = outer.left <= inner.left + .01f &&
            outer.top <= inner.top + .01f && outer.right >= inner.right - .01f && outer.bottom >= inner.bottom - .01f

    @Test
    fun itIsOneSheetInTheMiddleOfTheScreen() {
        for (screen in screens) for (cut in listOf(GlassSheet.expressive(screen), GlassSheet.material(screen))) {
            val sheet = cut.outline()
            assertEquals(screen / 2f, sheet.centerX, .01f)
            assertEquals(screen / 2f, sheet.centerY, .01f)
            // Its ends are half circles, and they stay on the round glass of the watch.
            assertEquals(sheet.half, sheet.topLeft, .01f)
            val end = sheet.width / 2f - sheet.half
            assertTrue("$screen", hypot(end, 0f) + sheet.half <= screen / 2f - 6f)
            for (icon in cut.pieces) assertTrue(inside(sheet, icon))
        }
    }

    /** The ring around play is part of it, with some air to the edge. */
    @Test
    fun theRingLiesOnIt() {
        for (screen in screens) {
            val ring = FaceGeometry.Expressive.run { ringBoxDp(screen) - ringStrokeDp(screen) }
            assertTrue(GlassSheet.expressive(screen).outline().height >= ring + 6f)
            assertTrue(GlassSheet.material(screen).outline().height >= FaceGeometry.Material.DISC * screen + 6f)
        }
    }

    /** With the title a little higher there is air above it, and the track time below keeps its own. */
    @Test
    fun itTouchesNeitherTheTitleNorTheTime() {
        for (screen in screens) {
            val textEnds = TitleBand.expressiveBand(screen, FaceGeometry.Expressive.ringBoxDp(screen)) +
                    screen * (FaceGeometry.Expressive.TEXT_TOP_FRACTION - GlassSheet.LIFT)
            assertTrue("$screen", textEnds <= GlassSheet.expressive(screen).outline().top + 1f)
            assertTrue("$screen", screen * (TitleBand.MATERIAL_FLOOR - GlassSheet.LIFT) <=
                    GlassSheet.material(screen).outline().top)
            val time = screen / 2f + TitleBand.transportTimeOffsetDp(screen, .95f) - 6f
            assertTrue("$screen", time >= GlassSheet.expressive(screen).outline().bottom + 2f)
        }
    }

    @Test
    fun aRowOfItsOwnKeepsItsPlace() {
        for (screen in screens) for (face in TransportRow.faces) for (mini in listOf(false, true)) {
            val layout = TransportRow.layout(face, mini, progress = true, time = true, screenDp = screen)
            val sheet = GlassSheet.row(layout, screen).outline()
            assertTrue(GlassSheet.holdsPlay(layout))
            assertEquals("$face $screen", layout.controls * screen, sheet.centerY, .01f)
            // From the outer edge of previous to that of next, and as high as play was.
            assertEquals((.5f + layout.stepX(false) - layout.stepSize / 2f) * screen, sheet.left, .01f)
            assertEquals((.5f + layout.stepX(true) + layout.stepSize / 2f) * screen, sheet.right, .01f)
            assertEquals(layout.centerSize * screen, sheet.height, .01f)
        }
    }

    /** Cookie has a pill for the two already, which the sheet takes the place of. */
    @Test
    fun underAScenesPairItIsAsLargeAsTheirPill() {
        val scenes = SceneFaces.WITH_BUTTONS.map { SceneFaces.of(it)!!.scene.buttons!! }
        assertTrue(scenes.isNotEmpty())
        for (buttons in scenes) for (scale in listOf(192f / 225f, 1f, 240f / 225f)) {
            val cut = GlassSheet.scene(buttons, scale)
            val sheet = cut.outline()
            val pill = buttons.steps
            assertEquals(pill.left * scale, sheet.left, .01f)
            assertEquals(pill.right * scale, sheet.right, .01f)
            assertEquals(pill.top * scale, sheet.top, .01f)
            assertEquals(pill.bottom * scale, sheet.bottom, .01f)
            assertEquals(buttons.stepX(false) * scale, cut.pieces[0].centerX, .01f)
            assertEquals(buttons.stepX(true) * scale, cut.pieces[1].centerX, .01f)
        }
    }

    /** Beside a rail of mini buttons KitKat has previous and next below play. */
    @Test
    fun playStaysOffASheetThatLiesBelowIt() {
        for (screen in screens) for (offset in listOf(-.065f, 0f, .05f)) {
            val layout = TransportRow.layout("kitkat", true, progress = true, time = true,
                    rail = TransportRow.Rail(offset, stacked = offset > 0f), screenDp = screen)
            assertTrue(!GlassSheet.holdsPlay(layout))
            val sheet = GlassSheet.row(layout, screen).outline()
            assertEquals(layout.stepY * screen, sheet.centerY, .01f)
            assertEquals(layout.stepSize * screen, sheet.height, .01f)
            assertTrue((layout.controls + layout.centerSize / 2f) * screen <= sheet.top + 1f)
        }
    }
}
