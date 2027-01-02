package com.svartifoss.snfell.view.watchface

import com.svartifoss.snfell.common.FaceGeometry
import com.svartifoss.snfell.common.glass.GlassSheet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PreviewTextLayoutTest {
    @Test fun resizingThePreviewKeepsTheSameWatchTextSize() {
        for (scale in listOf(.73f, 1.8f, 2.496f, 4.95f, 5.65f)) {
            val size = fittingPreviewSize(16f * scale, 12f * scale, scale) { it <= 13.65f * scale }
            assertEquals(13.5f, requireNotNull(size) / scale, .001f)
            val floor = fittingPreviewSize(16f * scale, 12.1f * scale, scale) { it <= 12.1f * scale }
            assertEquals(12.1f, requireNotNull(floor) / scale, .001f)
        }
    }

    @Test fun expressiveTextStaysBetweenTheClockAndTransportOnSmallAndLargeWatches() {
        for (screen in listOf(160f, 180f, 192f, 216f, 225f, 233f)) {
            for (sheet in listOf(true, false)) {
                val text = ExpressivePreviewText(screen, round = true, sheet, clockBottom = 23f)
                val height = 34f * text.fit(21f, 13f)
                val end = if (sheet) GlassSheet.expressive(screen).top
                        else (screen - FaceGeometry.Expressive.ringBoxDp(screen)) / 2f
                assertTrue(text.top(height) >= 25f)
                assertTrue(text.top(height) + height <= end + .001f)
                assertEquals(screen * .68f, text.width, .001f)
            }
        }
    }

    @Test fun expressiveUsesTheWatchInsetAndTopWhenThereIsRoom() {
        val large = ExpressivePreviewText(233f, round = false, sheet = false, clockBottom = 0f)
        assertEquals(201f, large.width, .001f)
        assertEquals(233f * .17f, large.top(34f), .001f)
        assertEquals(1f, large.fit(21f, 13f), .001f)
    }

    @Test fun materialTextMovesUpOnASmallWatchAndKeepsItsSize() {
        // A title of 18 sp, an artist of 13 sp and the gap between them, in a font with tall lines.
        val height = 41.4f
        for (screen in listOf(192f, 208f, 225f, 240f)) {
            val text = MaterialPreviewText(screen, sheet = false, clockBottom = 23f)
            assertEquals(1f, text.fit(21f, 15f), .001f)
            assertTrue(text.top(height) >= 25f)
            assertTrue("$screen", text.top(height) + height <= screen * .35f + .5f)
        }
        assertEquals(240f * .17f, MaterialPreviewText(240f, false, 23f).top(40f), .001f)
    }
}
