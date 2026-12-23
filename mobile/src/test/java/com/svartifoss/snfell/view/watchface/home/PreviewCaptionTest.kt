package com.svartifoss.snfell.view.watchface.home

import com.svartifoss.snfell.view.watchface.PanelEditorModel
import com.svartifoss.snfell.view.watchface.WatchFacePrefsFragment
import com.svartifoss.snfell.view.watchface.WatchPreviewView.PreviewSurface
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PreviewCaptionTest {

    /** A surface added to the preview without a name would make the caption fall silent there. */
    @Test
    fun `every surface has a label`() {
        PreviewSurface.entries.forEach { surface ->
            assertNotEquals("$surface has no label", 0, PreviewCaption.labelRes(surface))
        }
    }

    @Test
    fun `labels are distinct`() {
        val labels = PreviewSurface.entries.map(PreviewCaption::labelRes)
        assertEquals(labels.size, labels.toSet().size)
    }

    @Test
    fun `browsing visits each screen once and returns to the player in either direction`() {
        for (step in listOf(-1, 1)) {
            val seen = mutableSetOf<PreviewSurface>()
            var screen = PreviewSurface.PLAYER
            repeat(PreviewSurface.entries.size) {
                seen.add(screen)
                val next = PreviewCaption.adjacent(screen, step)
                assertEquals(screen, PreviewCaption.adjacent(next, -step))
                screen = next
            }
            assertEquals(PreviewSurface.entries.toSet(), seen)
            assertEquals(PreviewSurface.PLAYER, screen)
        }
    }

    @Test
    fun `editing every panel preview selects the matching editor tab including lyrics`() {
        PreviewSurface.entries.forEach { surface ->
            val key = PreviewCaption.panelKey(surface)
            if (PreviewCaption.editorSection(surface) == WatchFacePrefsFragment.SECTION_PANELS) {
                val target = requireNotNull(PanelEditorModel.searchTargetFor(requireNotNull(key)))
                assertEquals(surface, PanelEditorModel.previewSurfaceFor(target.target))
            } else {
                assertNull(key)
            }
        }
    }

    /** The player is what the preview shows unless told otherwise, so it adds nothing. */
    @Test
    fun `the player surface adds no suffix`() {
        assertNull(PreviewCaption.suffixRes(PreviewSurface.PLAYER))
    }

    @Test
    fun `every other surface is named after the theme`() {
        PreviewSurface.entries.filter { it != PreviewSurface.PLAYER }.forEach { surface ->
            assertEquals(PreviewCaption.labelRes(surface), PreviewCaption.suffixRes(surface))
        }
    }
}
