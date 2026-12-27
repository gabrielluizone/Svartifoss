package com.svartifoss.snfell.watch.config

import com.svartifoss.snfell.common.actions.StandardActions.ACTION_PAUSE
import com.svartifoss.snfell.common.actions.StandardActions.ACTION_PLAY
import com.svartifoss.snfell.common.actions.StandardActions.ACTION_PLAY_PAUSE
import com.svartifoss.snfell.common.actions.StandardActions.ACTION_SKIP_TO_NEXT
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerIconsWhileTest {
    private val sent = mapOf(ACTION_PLAY to "play", ACTION_PAUSE to "pause", ACTION_SKIP_TO_NEXT to "next")

    /** Both sets come from one state, so a pause needs nothing more from the phone. */
    @Test
    fun `every play action shows what a press does now`() {
        val whilePlaying = playerIconsWhile(playing = true, sent)
        val whilePaused = playerIconsWhile(playing = false, sent)
        for (action in listOf(ACTION_PLAY, ACTION_PAUSE, ACTION_PLAY_PAUSE)) {
            assertEquals("pause", whilePlaying[action])
            assertEquals("play", whilePaused[action])
        }
        assertEquals("next", whilePlaying[ACTION_SKIP_TO_NEXT])
        assertEquals("next", whilePaused[ACTION_SKIP_TO_NEXT])
    }

    @Test
    fun `the wrong drawing never stands in for one that is not known yet`() {
        assertEquals(mapOf(ACTION_SKIP_TO_NEXT to "next"),
                playerIconsWhile(playing = false, sent - ACTION_PLAY))
        assertEquals(emptyMap<String, String>(), playerIconsWhile(playing = true, emptyMap()))
    }
}
