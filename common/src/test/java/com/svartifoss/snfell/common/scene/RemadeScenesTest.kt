package com.svartifoss.snfell.common.scene

import com.svartifoss.snfell.common.ArchivedFaces
import com.svartifoss.snfell.common.QueueStyles
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.common.panel.PanelSkins
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The six layouts that were archived for how they looked, and drawn again on 2027-01-02. They have
 * the keys they always had, because everything somebody chose for one is stored under it.
 */
class RemadeScenesTest {
    private val remade = listOf("vinyl", "halo", "aurora", "eclipse", "spectrum", "depth")
    private val steps = (0..40).map { it / 40f }

    @Test
    fun `each is back in the pickers under its old key`() {
        remade.forEach { key ->
            assertTrue(key, SceneFaces.of(key) != null)
            assertTrue(key, key in ThemeAppearance.ALLOWED_BASE_FACES)
            assertFalse(key, key in ArchivedFaces.KEYS)
        }
    }

    /** The ground and the extras switch off, and what they bring can go with any other theme. */
    @Test
    fun `nothing of theirs is fixed`() {
        remade.forEach { key ->
            val face = SceneFaces.of(key)!!
            assertTrue(key, face.dressed)
            assertTrue(key, face.grounded)
            assertFalse(key, face.coversGlass)
            assertTrue(key, face.drawsCover)
            assertTrue(key, face.pictured.isEmpty())
            assertTrue(key, face.fixed.isEmpty())
            assertEquals(key, face.panels, PanelSkins.of(face.panels)?.key)
            assertTrue(key, QueueStyles.isKnown(face.panels))
        }
    }

    @Test
    fun `the progress of each one only goes forward`() {
        fun forward(name: String, place: (Float) -> Float) = steps.zipWithNext { before, after ->
            assertTrue("$name at $after", place(after) > place(before))
        }
        forward("the needle") { -VinylScene.grooveAt(it) }
        forward("the arm") { VinylScene.armAt(VinylScene.grooveAt(it)) }
        forward("the sun dog") { HaloScene.dogAt(it) }
        forward("the lights") { AuroraScene.litTo(it) }
        forward("the bead") { EclipseScene.beadAt(it) }
        forward("the bars") { SpectrumScene.playedTo(it) }
    }

    /** The needle has to lie on the record from the first second to the last. */
    @Test
    fun `the arm reaches every groove`() {
        steps.forEach { assertFalse(VinylScene.armAt(VinylScene.grooveAt(it)).isNaN()) }
    }

    @Test
    fun `a bar stays in its field, moves and is not the same as the next one`() {
        val seed = SongRandom.seedOf("Harbour Lights", "The Long Weekend")
        val bars = (0 until SpectrumScene.BARS).map { bar -> (0..200).map { SpectrumScene.levelAt(seed, bar, it * .05f, 110f) } }
        bars.forEachIndexed { bar, levels ->
            levels.forEach { assertTrue("bar $bar at $it", it in 0f..1f) }
            assertTrue("bar $bar stands still", levels.max() - levels.min() > .25f)
        }
        bars.zipWithNext { one, next -> assertNotEquals(one, next) }
        // Another song moves them another way.
        assertNotEquals(bars, (0 until SpectrumScene.BARS).map { bar -> (0..200).map { SpectrumScene.levelAt(seed + 1, bar, it * .05f, 110f) } })
    }

    @Test
    fun `the nearer a sheet of paper, the more it drifts`() {
        (0..3).forEach { assertTrue(DepthScene.driftOf(it) > DepthScene.driftOf(it + 1)) }
        assertTrue(DepthScene.driftOf(4) > 0f)
    }

    /** Nothing asks for frames while the song is paused, or where things may not move for their looks. */
    @Test
    fun `a still song and a saved battery cost next to no frames`() {
        remade.forEach { key ->
            val scene = SceneFaces.of(key)!!.scene
            val now = SceneMoment().apply {
                colors = SceneColors(0xFFF2A65A.toInt(), 0xFFC4566B.toInt(), 0xFF6D5BA8.toInt())
                durationMs = 236_000L
                progress = .4f
                playing = false
            }
            assertEquals(key, 0f, scene.speed(now), 0f)
            now.playing = true
            assertTrue(key, scene.speed(now) in 1f..20f)
            now.decorated = false
            assertTrue(key, scene.speed(now) <= 4f)
        }
    }
}
