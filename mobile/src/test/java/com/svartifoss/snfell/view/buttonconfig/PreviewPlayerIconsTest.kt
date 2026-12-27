package com.svartifoss.snfell.view.buttonconfig

import com.svartifoss.snfell.common.TrackButtonJump
import com.svartifoss.snfell.common.actions.StandardActions.ACTION_PAUSE
import com.svartifoss.snfell.common.actions.StandardActions.ACTION_PLAY
import com.svartifoss.snfell.common.actions.StandardActions.ACTION_PLAY_PAUSE
import com.svartifoss.snfell.common.actions.StandardActions.ACTION_SKIP_TO_NEXT
import com.svartifoss.snfell.common.actions.StandardActions.ACTION_SKIP_TO_PREV
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PreviewPlayerIconsTest {
    private val drawn = mapOf(ACTION_PLAY to "play", ACTION_PAUSE to "pause",
            ACTION_SKIP_TO_PREV to "previous", ACTION_SKIP_TO_NEXT to "next")

    @Test
    fun bothPagesUseTheMatchingPlayStateForEveryPlayAssignment() {
        val icons = PreviewPlayerIcons(drawn, jump = null)
        for (key in listOf(ACTION_PLAY, ACTION_PAUSE, ACTION_PLAY_PAUSE)) {
            assertEquals("pause", icons.icon(key, playing = true, followsPlayer = false))
            assertEquals("play", icons.icon(key, playing = false, followsPlayer = true))
        }
        for (mode in listOf(true, false)) {
            assertEquals("previous", icons.icon(ACTION_SKIP_TO_PREV, mode, false))
            assertEquals("next", icons.icon(ACTION_SKIP_TO_NEXT, mode, true))
        }
    }

    @Test
    fun aFixedTrackActionNeverShowsThePlayersJumpArrow() {
        val icons = PreviewPlayerIcons(mapOf(ACTION_SKIP_TO_NEXT to "ahead"), TrackButtonJump(10, 30))
        assertNull(icons.icon(ACTION_SKIP_TO_NEXT, true, false))
        assertEquals("ahead", icons.icon(ACTION_SKIP_TO_NEXT, true, true))
    }
}
