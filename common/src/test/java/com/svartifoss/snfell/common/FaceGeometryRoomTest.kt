package com.svartifoss.snfell.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** What a title that was made larger may take of a layout, which at its own size is all it ever had. */
class FaceGeometryRoomTest {

    @Test
    fun `Note keeps its sentence in the room of three designed lines`() {
        assertEquals(FaceGeometry.Note.MAX_LINES, FaceGeometry.Note.linesAt(1f))
        assertEquals(FaceGeometry.Note.MAX_LINES, FaceGeometry.Note.linesAt(.6f))
        assertEquals(2, FaceGeometry.Note.linesAt(1.6f))
        assertEquals(1, FaceGeometry.Note.linesAt(2.2f))
    }

    @Test
    fun `Verse's running head stops above the line being sung`() {
        for (screen in listOf(192f, 225f, 233f)) {
            assertTrue("$screen", FaceGeometry.Verse.headTitleLines(screen, 1f, 1f) >= 3)
            assertTrue("$screen", FaceGeometry.Verse.headTitleLines(screen, 1.6f, 1.6f) in 1..2)
            assertTrue("$screen", FaceGeometry.Verse.headTitleLines(screen, 2.2f, 2.2f) == 1)
        }
    }
}
