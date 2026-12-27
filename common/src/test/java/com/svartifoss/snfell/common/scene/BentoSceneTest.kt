package com.svartifoss.snfell.common.scene

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BentoSceneTest {

    private fun tile(clock: String?) =
            BentoScene.playArea(SceneMoment().apply { this.clock = clock; playing = true })

    @Test
    fun `the play tile takes the place of the clock where that is off`() {
        val with = tile("10:09")
        val without = tile(null)
        assertTrue(without.top < with.top)
        assertEquals("both end on the same line", with.bottom, without.bottom, 0f)
        assertEquals(with.left, without.left, 0f)
    }

    /** It is a button, and has to be large enough for a finger on the smallest watch. */
    @Test
    fun `the play tile is as large as a button has to be`() {
        val tile = tile("10:09")
        val scale = 192f / SceneMath.SIZE
        assertTrue("${tile.height * scale} dp high", tile.height * scale >= 48f)
        assertTrue("${tile.width * scale} dp wide", tile.width * scale >= 48f)
    }
}
