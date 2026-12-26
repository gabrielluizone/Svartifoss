package com.svartifoss.snfell.view.buttonconfig

import com.svartifoss.snfell.common.TrackButtonJump
import com.svartifoss.snfell.common.actions.StandardActions.ACTION_PAUSE
import com.svartifoss.snfell.common.actions.StandardActions.ACTION_PLAY
import com.svartifoss.snfell.common.actions.StandardActions.ACTION_PLAY_PAUSE
import com.svartifoss.snfell.common.actions.StandardActions.ACTION_SKIP_TO_NEXT
import com.svartifoss.snfell.common.actions.StandardActions.ACTION_SKIP_TO_PREV
import com.svartifoss.snfell.music.PlayerButtons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PreviewPlayerIconsTest {
    private fun icons(session: String, labels: List<String>, previous: PreviewPlayerIcons<String>? = null,
                      jump: TrackButtonJump? = null): PreviewPlayerIcons<String> =
            PreviewPlayerIcons.from(session, labels.map { PlayerButtons.read(it) }, jump, previous) {
                "$session/${labels[it]}"
            }

    @Test
    fun bothPagesUseTheMatchingPlayStateForEveryPlayAssignment() {
        val playing = icons("one", listOf("Previous", "Pause", "Next"))
        val paused = icons("one", listOf("Previous", "Play", "Next"), playing)
        for (key in listOf(ACTION_PLAY, ACTION_PAUSE, ACTION_PLAY_PAUSE)) {
            assertNull(playing.icon(key, playing = false, followsPlayer = true))
            assertEquals("one/Pause", paused.icon(key, playing = true, followsPlayer = false))
            assertEquals("one/Play", paused.icon(key, playing = false, followsPlayer = true))
        }
        for (mode in listOf(true, false)) {
            assertEquals("one/Previous", paused.icon(ACTION_SKIP_TO_PREV, mode, false))
            assertEquals("one/Next", paused.icon(ACTION_SKIP_TO_NEXT, mode, true))
        }
    }

    @Test
    fun changingTheSessionOrRemovingItsNotificationClearsOldArtwork() {
        val old = icons("one", listOf("Play", "Next"))
        val changed = icons("two", listOf("Pause"), old)
        assertNull(changed.icon(ACTION_PLAY, false, true))
        assertNull(changed.icon(ACTION_SKIP_TO_NEXT, true, true))
        assertNull(icons("two", emptyList(), changed).icon(ACTION_PLAY_PAUSE, true, true))
    }

    @Test
    fun aFixedTrackActionNeverShowsThePlayersJumpArrow() {
        val icons = icons("one", listOf("Rewind 10 seconds", "Forward 30 seconds"), jump = TrackButtonJump(10, 30))
        assertNull(icons.icon(ACTION_SKIP_TO_NEXT, true, false))
        assertEquals("one/Forward 30 seconds", icons.icon(ACTION_SKIP_TO_NEXT, true, true))
    }
}
