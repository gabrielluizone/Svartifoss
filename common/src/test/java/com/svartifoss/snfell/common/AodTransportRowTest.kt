package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.scene.SceneFaces
import kotlin.math.abs
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The playback buttons at the foot of the always-on screens that have none of their own. */
class AodTransportRowTest {

    private val screens = (180..260 step 4).map(Int::toFloat)

    @Test
    fun `they are on the glass and apart`() {
        for (screen in screens) {
            val diameter = AodTransportRow.diameterDp(screen)
            val centres = (0 until AodTransportRow.COUNT).map {
                AodTransportRow.centreXDp(screen, it) to AodTransportRow.centreYDp(screen, it, round = true)
            }
            centres.forEachIndexed { index, (x, y) ->
                val reached = hypot(x - screen / 2f, y - screen / 2f) + diameter / 2f
                assertTrue("$index on $screen dp reaches $reached",
                        reached <= screen / 2f - AmbientGeometry.EDGE_MARGIN_DP + .01f)
            }
            centres.zipWithNext { (x, y), (nextX, nextY) ->
                assertTrue("$screen dp", hypot(nextX - x, nextY - y) >= diameter + 6f)
            }
            assertEquals(screen / 2f, centres[AodTransportRow.PLAY].first, .01f)
            assertTrue("play hangs a little lower", centres[AodTransportRow.PLAY].second >= centres[0].second)
            assertTrue("a layout has the upper two thirds", AodTransportRow.topFraction(screen, round = true) > .7f)
        }
    }

    @Test
    fun `a drawing with buttons of its own has all three, on the glass`() {
        assertEquals(setOf("wheel"), AodTransportRow.IN_THE_DRAWING)
        SceneFaces.ALL.filter { it.key in AodTransportRow.IN_THE_DRAWING }.forEach { face ->
            val buttons = face.scene.alwaysOnButtons
            assertEquals(face.key, listOf(0, 1, 2), buttons.map { it.index }.sorted())
            buttons.forEach {
                assertTrue(face.key, hypot(it.x - 112.5f, it.y - 112.5f) < 112.5f)
                assertTrue("${face.key}, a finger", it.width >= 24f && it.height >= 24f)
            }
        }
    }

    @Test
    fun `a finger finds them`() {
        // What stands for a button on the dimmed screen reaches past it, up to half of the way to the next.
        val step = abs(AodTransportRow.centreXDp(192f, 1) - AodTransportRow.centreXDp(192f, 0))
        assertTrue("$step", step >= 38f)
    }

    @Test
    fun `one thing at a time is at the foot of the screen`() {
        fun shown(style: String, chosen: Boolean = true, upNext: Boolean = true, mini: Boolean = false) =
                AodTransportRow.isShown(style, chosen, upNext, mini)
        val drawn = SceneFaces.KEYS - AodTransportRow.IN_THE_DRAWING
        (drawn + AodStandaloneStyles.ALL + listOf("classic", "verse", "chat", "carousel")).forEach {
            assertTrue(it, shown(it))
            assertTrue(it, shown(it, upNext = false))
            assertFalse("$it, switched off", shown(it, chosen = false))
            assertFalse("$it with mini buttons", shown(it, mini = true))
        }
        listOf("poster", "studio", "immersive").forEach {
            assertFalse("$it has Up Next there", shown(it))
            assertTrue("$it without it", shown(it, upNext = false))
        }
        listOf("expressive", "material", "now_playing", "wheel").forEach {
            assertFalse("$it has its own", shown(it, upNext = false))
        }
    }
}
