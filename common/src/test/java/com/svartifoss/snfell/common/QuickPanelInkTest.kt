package com.svartifoss.snfell.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickPanelInkTest {
    private val pale = 0xFFECEEF0.toInt()

    @Test
    fun `a glyph that reads is left alone`() {
        assertEquals(-1, QuickPanelInk.legible(-1, 0x14FFFFFF, 0xFF101014.toInt()))
        assertEquals(0xFFF2A65A.toInt(), QuickPanelInk.legible(0xFFF2A65A.toInt(), 0, 0xFF101014.toInt()))
    }

    @Test
    fun `white turns black on a light panel, not a grey`() {
        assertEquals(0xFF000000.toInt(), QuickPanelInk.legible(-1, 0xB3D0D8E0.toInt(), pale))
        assertEquals(-1, QuickPanelInk.legible(0xFF111111.toInt(), 0, 0xFF101014.toInt()))
    }

    @Test
    fun `a colour keeps its hue`() {
        val turned = QuickPanelInk.legible(0xFFF2A65A.toInt(), 0, pale)
        assertTrue((turned shr 16 and 0xFF) > (turned and 0xFF))
    }
}
