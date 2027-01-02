package com.svartifoss.snfell.watch.view.panel

import com.svartifoss.snfell.common.VolumePanelPlaces
import com.svartifoss.snfell.watch.view.VolumeLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The volume and progress screens are the panels the crown and the edge open over the player, kept
 * open. They are drawn by other code, so everything they have to agree on is asked of one place, and
 * this holds both sides to asking.
 */
class PanelScreensContractTest {

    private companion object {
        const val ROOT = "src/main/java/com/svartifoss/snfell/watch"
    }

    private fun codeOf(path: String) = File("$ROOT/$path").readText()

    @Test
    fun `a panel that fills upwards has its pair above and below, and one that fills sideways beside it`() {
        val sideways = setOf(
                VolumeLayout.EDGE_TOP, VolumeLayout.EDGE_BOTTOM, VolumeLayout.METER,
                VolumeLayout.METER_TOP, VolumeLayout.METER_BOTTOM, VolumeLayout.BASALT)
        VolumeLayout.entries.forEach {
            assertEquals(it.name, it in sideways, VolumePanelPlaces.sideways(it.token))
            assertEquals(it, VolumeLayout.fromPref(it.token))
        }
    }

    @Test
    fun `the player and the screens keep the glyphs and the readouts in one place`() {
        val player = codeOf("view/MainActivity.kt")
        val volume = codeOf("view/volume/VolumeScreen.kt")
        val progress = codeOf("view/progress/ProgressScreen.kt")
        listOf("VolumePanelPlaces.louder(", "VolumePanelPlaces.quieter(", "VolumePanelPlaces.readout(",
                ".glyphInk").forEach {
            assertTrue("the player: $it", player.contains(it))
            assertTrue("the volume screen: $it", volume.contains(it))
        }
        listOf("SeekPanelPlaces.readoutY(", "SeekPanelPlaces.edgeStroke(", "SeekMarkerVisibility.fromPreference(",
                "OverlayProgressMeter.Mode.of(").forEach {
            assertTrue("the player: $it", player.contains(it))
            assertTrue("the progress screen: $it", progress.contains(it))
        }
    }

    /** Beside a View that takes every touch, a small button is hit only where it has a target of its own. */
    @Test
    fun `the small controls take their targets from common`() {
        val volume = codeOf("view/volume/VolumeScreen.kt")
        val progress = codeOf("view/progress/ProgressScreen.kt")
        listOf("TOUCH_TARGET_DP", "VolumePanelPlaces.lean(").forEach { assertTrue(it, volume.contains(it)) }
        listOf("SeekPanelPlaces.stepTarget(", "SeekPanelPlaces.speedTarget(").forEach {
            assertTrue(it, progress.contains(it))
        }
    }

    @Test
    fun `the crown ticks on the volume screen as on the player`() {
        listOf("view/MainActivity.kt", "view/volume/VolumeActivity.kt").forEach {
            assertTrue(it, codeOf(it).contains("VolumeCrownFeedback("))
        }
    }

    @Test
    fun `the screens lie on the picture the player shows, painted once`() {
        listOf("view/volume/VolumeActivity.kt", "view/progress/ProgressActivity.kt").forEach {
            assertTrue(it, codeOf(it).contains("playerArtwork("))
        }
        assertFalse("the ground is painted again on every step of the volume",
                codeOf("view/panel/PanelScaffold.kt").contains("PanelBackdropView("))
    }
}
