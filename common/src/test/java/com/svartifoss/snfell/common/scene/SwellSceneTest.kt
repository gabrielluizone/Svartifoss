package com.svartifoss.snfell.common.scene

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SwellSceneTest {
    /** The words in the water are held against it, so it may not be taken for darker or lighter than it is. */
    @Test
    fun `a colour picked for the water is as light as the cover leaves it`() {
        val black = SwellScene.leftOf(IntArray(64) { 0xFF000000.toInt() })
        val white = SwellScene.leftOf(IntArray(64) { -1 })
        assertEquals(.24f, black, .02f)
        assertEquals(1f, white, .03f)
        assertTrue(SwellScene.leftOf(null) in black..white)
    }

    @Test
    fun `only the middle of the cover counts`() {
        val dark = IntArray(64) { if (it in 24 until 48) 0xFF000000.toInt() else -1 }
        assertEquals(SwellScene.leftOf(IntArray(64) { 0xFF000000.toInt() }), SwellScene.leftOf(dark), 0f)
    }
}
