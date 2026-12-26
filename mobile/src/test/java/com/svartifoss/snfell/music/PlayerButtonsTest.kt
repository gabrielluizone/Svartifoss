package com.svartifoss.snfell.music

import com.svartifoss.snfell.common.TrackButtonJump
import com.svartifoss.snfell.common.actions.StandardActions
import com.svartifoss.snfell.music.PlayerButtons.Button
import com.svartifoss.snfell.music.PlayerButtons.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The labels are what players write on their buttons, so each one here is a way of writing it. */
class PlayerButtonsTest {
    private fun row(vararg labels: String) = labels.map { PlayerButtons.read(it) }

    @Test
    fun `play in any position mirrors pause while playing and play while paused`() {
        for (playing in listOf(true, false)) {
            val key = PlayerButtons.iconActions(row("Play", "Pause"), null, playing).filterNotNull().single()
            assertEquals(if (playing) StandardActions.ACTION_PAUSE else StandardActions.ACTION_PLAY, key)
            assertEquals(setOf(StandardActions.ACTION_PLAY, StandardActions.ACTION_PAUSE,
                    StandardActions.ACTION_PLAY_PAUSE), PlayerButtons.iconTargets(key))
        }
        val next = StandardActions.ACTION_SKIP_TO_NEXT
        assertEquals(setOf(next), PlayerButtons.iconTargets(next))
    }

    @Test
    fun `icons match the current play state and skip mode`() {
        val controls = row("Previous", "Rewind 10 seconds", "Play", "Pause", "Forward 30 seconds", "Next")
        val prev = StandardActions.ACTION_SKIP_TO_PREV
        val next = StandardActions.ACTION_SKIP_TO_NEXT
        assertEquals(listOf(prev, null, null, StandardActions.ACTION_PAUSE, null, next),
                PlayerButtons.iconActions(controls, null, playing = true))
        assertEquals(listOf(null, prev, StandardActions.ACTION_PLAY, null, next, null),
                PlayerButtons.iconActions(controls, TrackButtonJump(10, 30), playing = false))
        assertEquals(listOf(null, prev, StandardActions.ACTION_PLAY, null, null, null),
                PlayerButtons.iconActions(controls, TrackButtonJump(10, 10), playing = false))
        assertEquals(listOf(prev, null, next),
                PlayerButtons.iconActions(row("15 秒戻る", "Like", "30 秒進む"),
                        TrackButtonJump(15, 30), playing = true))
    }

    @Test
    fun `a jump says its direction and its amount in many ways`() {
        assertEquals(Button(Role.BACK, 10), PlayerButtons.read("Rewind 10 seconds"))
        assertEquals(Button(Role.FORWARD, 30), PlayerButtons.read("Fast forward 30 seconds"))
        assertEquals(Button(Role.BACK, 15), PlayerButtons.read("Seek back", "SEEK_15_BACK"))
        assertEquals(Button(Role.BACK), PlayerButtons.read("Skip back", "jumpBack"))
        assertEquals(Button(Role.FORWARD), PlayerButtons.read("Skip forward", "jumpFwd"))
        assertEquals(Button(Role.BACK, 15), PlayerButtons.read("Voltar 15 segundos"))
        assertEquals(Button(Role.FORWARD, 15), PlayerButtons.read("Avançar 15 segundos"))
        assertEquals(Button(Role.BACK, 10), PlayerButtons.read("10 Sekunden zurück"))
        assertEquals(Button(Role.BACK, 5), PlayerButtons.read("-5s", "replay_5"))
    }

    @Test
    fun `what a Media3 player draws needs no reading`() {
        assertEquals(Button(Role.BACK, 15), PlayerButtons.read("?", "?", media3Icon = 0xfe059))
        assertEquals(Button(Role.FORWARD), PlayerButtons.read("?", "?", media3Icon = 0xf6f4))
        // A heart, which is no jump, is still read by its name.
        assertEquals(Button(Role.OTHER), PlayerButtons.read("Like", "like", media3Icon = 0xe87e))
    }

    @Test
    fun `the way to another track is not a jump`() {
        assertEquals(Button(Role.PREVIOUS), PlayerButtons.read("Previous track"))
        assertEquals(Button(Role.NEXT), PlayerButtons.read("Próxima"))
        // Nothing says how far, or that it stays in the same track.
        assertEquals(Button(Role.OTHER), PlayerButtons.read("Back"))
        assertEquals(Button(Role.OTHER), PlayerButtons.read("Voltar"))
    }

    @Test
    fun `a number on another button is not an amount of seconds`() {
        for (label in listOf("1.5x", "Speed 10x", "Playback speed 1,25×", "Sleep timer 30 min",
                "Timer 15min", "Volume 50%", "Like", "Shuffle", "")) {
            assertEquals(label, Button(Role.OTHER), PlayerButtons.read(label))
        }
        // Nor is one in a name nobody sees, unless a word beside it says so.
        assertEquals(Button(Role.OTHER), PlayerButtons.read("Star", "action_42"))
    }

    @Test
    fun `the jumps are found among the other buttons`() {
        assertEquals(JumpButtons(10, 30, insteadOfTracks = true),
                PlayerButtons.jumps(row("Rewind 10 seconds", "Pause", "Fast forward 30 seconds", "1x")))
        assertEquals(JumpButtons(10, 10, insteadOfTracks = false), PlayerButtons.jumps(
                row("Previous", "Rewind 10 seconds", "Pause", "Fast forward 10 seconds", "Next")))
    }

    /** Every player has back on the left, so the order says what the language does not. */
    @Test
    fun `two amounts in an unknown language are back and forward`() {
        assertEquals(JumpButtons(15, 30, insteadOfTracks = true),
                PlayerButtons.jumps(row("15 秒戻る", "一時停止", "30 秒進む")))
        assertEquals(JumpButtons(10, 30, insteadOfTracks = true),
                PlayerButtons.jumps(row("الرجوع ١٠ ثوانٍ", "إيقاف", "تقديم ٣٠ ثانية")))
        // One of them is known.
        assertEquals(JumpButtons(10, 30, insteadOfTracks = true),
                PlayerButtons.jumps(row("10 Sekunden zurück", "Pause", "30 Sekunden vor")))
    }

    @Test
    fun `a jump on one side only says nothing about the other`() {
        assertNull(PlayerButtons.jumps(row("Rewind 10 seconds", "Pause", "Like")))
        assertNull(PlayerButtons.jumps(row("Previous", "Pause", "Next")))
        assertNull(PlayerButtons.jumps(emptyList(), emptyList()))
    }

    @Test
    fun `the notification completes what the session leaves out`() {
        val session = listOf(PlayerButtons.read("Skip back", "jumpBack"),
                PlayerButtons.read("Skip forward", "jumpFwd"), Button(Role.NEXT))
        assertEquals(JumpButtons(null, null, insteadOfTracks = false), PlayerButtons.jumps(session))
        assertEquals(JumpButtons(15, 45, insteadOfTracks = true),
                PlayerButtons.jumps(session, row("Back 15 seconds", "Pause", "Forward 45 seconds")))
    }

    /** The button on the watch shows the amount it moves by, and has a picture for four. */
    @Test
    fun `the watch gets the closest amount it can draw`() {
        val usual = TrackButtonJump(backSeconds = 10, forwardSeconds = 30)
        assertEquals(TrackButtonJump(15, 30), JumpButtons(20, 60, true).onWatch(unless = usual))
        assertEquals(TrackButtonJump(5, 15), JumpButtons(7, 15, true).onWatch(unless = usual))
        assertEquals(usual, JumpButtons(null, null, true).onWatch(unless = usual))
        for (back in 5..90) {
            val jump = JumpButtons(back, 95 - back, true).onWatch(unless = usual)
            assertEquals(jump, TrackButtonJump.of(jump.backSeconds, jump.forwardSeconds))
        }
    }
}
