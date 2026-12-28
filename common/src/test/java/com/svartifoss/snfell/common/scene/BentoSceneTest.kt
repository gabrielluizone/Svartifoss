package com.svartifoss.snfell.common.scene

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BentoSceneTest {
    @Test
    fun playbackTileLeavesTheSideAndCenterActionsToTheHost() {
        val face = SceneFaces.of("bento")!!
        assertFalse(face.hasButtons)
        assertNull(face.scene.buttons)
    }

    @Test
    fun theTileStillFillsTheSpaceOfTheHiddenClock() {
        val now = SceneMoment()
        val withoutClock = BentoScene.playTop(now)
        now.clock = "10:09"
        assertTrue(withoutClock < BentoScene.playTop(now))
    }
}
