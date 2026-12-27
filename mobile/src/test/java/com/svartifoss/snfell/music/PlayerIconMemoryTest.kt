package com.svartifoss.snfell.music

import com.svartifoss.snfell.common.TrackButtonJump
import com.svartifoss.snfell.common.actions.StandardActions.ACTION_PAUSE
import com.svartifoss.snfell.common.actions.StandardActions.ACTION_PLAY
import com.svartifoss.snfell.common.actions.StandardActions.ACTION_PLAY_PAUSE
import com.svartifoss.snfell.common.actions.StandardActions.ACTION_SKIP_TO_NEXT
import com.svartifoss.snfell.common.actions.StandardActions.ACTION_SKIP_TO_PREV
import com.svartifoss.snfell.music.PlayerButtons.Button
import com.svartifoss.snfell.music.PlayerButtons.Role
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Each button is "label=drawing", so a test reads as what the player shows. */
class PlayerIconMemoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val all = PlayerIconMemory.ALL_ACTIONS
    private var now = 0L

    private fun PlayerIconMemory.sees(playing: Boolean?, vararg buttons: String, session: Boolean = false): Boolean {
        val row = buttons.map { PlayerButtons.read(it.substringBefore('=')) }
        return learn(row, playing, now, session) { buttons[it].substringAfter('=').toByteArray() }
    }

    private fun PlayerIconMemory.shown(wanted: Set<String> = all, jump: TrackButtonJump? = null) =
            forActions(wanted, jump).mapValues { String(it.value.png) }

    /** The order in which a real player reports a pause and a resume. */
    @Test
    fun `a pause and a resume change nothing once both drawings were seen`() {
        val player = PlayerIconMemory()
        val playing = arrayOf("Previous=<", "Pause=II", "Next=>")
        val paused = arrayOf("Previous=<", "Play=|>", "Next=>")
        assertTrue(player.sees(true, *playing))
        assertEquals(mapOf(ACTION_PAUSE to "II", ACTION_SKIP_TO_PREV to "<", ACTION_SKIP_TO_NEXT to ">"),
                player.shown())

        assertFalse("the notification still shows pause", player.sees(false, *playing))
        assertTrue(player.sees(false, *paused))
        val both = player.shown()
        assertEquals("|>", both[ACTION_PLAY])
        assertEquals("II", both[ACTION_PAUSE])

        repeat(3) {
            now += 60_000
            assertFalse(player.sees(true, *paused))
            assertFalse(player.sees(null, *paused))
            assertFalse(player.sees(true, *playing))
            assertFalse(player.sees(false, *playing))
            assertFalse(player.sees(false, *paused))
            assertEquals(both, player.shown())
            assertNull("nothing to wait for", player.settlesInMs(now))
        }
    }

    @Test
    fun `any play button brings both drawings and nothing else`() {
        val player = PlayerIconMemory()
        player.sees(true, "Previous=<", "Play=|>", "Pause=II", "Next=>")
        for (action in listOf(ACTION_PLAY, ACTION_PAUSE, ACTION_PLAY_PAUSE)) {
            assertEquals(mapOf(ACTION_PLAY to "|>", ACTION_PAUSE to "II"), player.shown(setOf(action)))
        }
        assertEquals(mapOf(ACTION_SKIP_TO_NEXT to ">"), player.shown(setOf(ACTION_SKIP_TO_NEXT)))
        assertEquals(emptyMap<String, String>(), player.shown(emptySet()))
    }

    /** Retro Music, Auxio and others: the label never changes, only the drawing does. */
    @Test
    fun `one label for both is told apart by the music`() {
        for (label in listOf("Play/pause", "Reproduzir/pausar", "Play")) {
            now = 0
            val player = PlayerIconMemory()
            player.sees(true, "$label=II")
            now += PlayerIconMemory.SETTLED_MS
            player.sees(true, "$label=II")
            assertEquals(label, mapOf(ACTION_PAUSE to "II"), player.shown())

            assertFalse(label, player.sees(false, "$label=II"))
            assertNull(label, player.settlesInMs(now))
            now += 300
            player.sees(false, "$label=|>")
            player.settlesInMs(now)?.let { now += it }
            player.sees(false, "$label=|>")
            assertEquals(label, mapOf(ACTION_PLAY to "|>", ACTION_PAUSE to "II"), player.shown())
            assertNull(label, player.settlesInMs(now))

            assertFalse(label, player.sees(true, "$label=|>"))
            now += 300
            assertFalse(label, player.sees(true, "$label=II"))
            assertEquals(label, mapOf(ACTION_PLAY to "|>", ACTION_PAUSE to "II"), player.shown())
        }
    }

    @Test
    fun `a drawing that was learned wrong is put right while the music plays`() {
        val player = PlayerIconMemory()
        // Started on a paused player whose notification had not been renewed.
        player.sees(false, "Play/pause=II")
        now += PlayerIconMemory.SETTLED_MS
        player.sees(false, "Play/pause=II")
        assertEquals(mapOf(ACTION_PLAY to "II"), player.shown())

        player.sees(true, "Play/pause=II")
        now += PlayerIconMemory.MISTAKEN_MS
        assertTrue(player.sees(true, "Play/pause=II"))
        assertEquals(mapOf(ACTION_PAUSE to "II"), player.shown())
    }

    @Test
    fun `waiting ends when the button is gone`() {
        val player = PlayerIconMemory()
        player.sees(false, "Play/pause=|>")
        assertEquals(PlayerIconMemory.SETTLED_MS, player.settlesInMs(now))
        player.sees(false)
        assertNull(player.settlesInMs(now))
    }

    @Test
    fun `a new drawing replaces the old one and an empty one does not`() {
        val player = PlayerIconMemory()
        player.sees(true, "Next=>")
        assertFalse(player.sees(true, "Next="))
        assertFalse(player.sees(true))
        assertEquals(mapOf(ACTION_SKIP_TO_NEXT to ">"), player.shown())
        assertTrue(player.sees(true, "Next=>>"))
        assertEquals(mapOf(ACTION_SKIP_TO_NEXT to ">>"), player.shown())
    }

    @Test
    fun `a jump is only drawn where the watch makes the same jump`() {
        val player = PlayerIconMemory()
        player.sees(true, "Previous=<", "Rewind 10 seconds=-10", "Forward 30 seconds=+30", "Next=>")
        val skips = setOf(ACTION_SKIP_TO_PREV, ACTION_SKIP_TO_NEXT)
        assertEquals(mapOf(ACTION_SKIP_TO_PREV to "<", ACTION_SKIP_TO_NEXT to ">"), player.shown(skips))
        assertEquals(mapOf(ACTION_SKIP_TO_PREV to "-10", ACTION_SKIP_TO_NEXT to "+30"),
                player.shown(skips, TrackButtonJump(10, 30)))
        assertEquals(mapOf(ACTION_SKIP_TO_PREV to "-10"), player.shown(skips, TrackButtonJump(10, 10)))

        // In a language nobody here reads, the place among the others gives the direction.
        val other = PlayerIconMemory()
        other.sees(true, "15 秒戻る=-15", "Like=heart", "30 秒進む=+30")
        assertEquals(mapOf(ACTION_SKIP_TO_PREV to "-15", ACTION_SKIP_TO_NEXT to "+30"),
                other.shown(skips, TrackButtonJump(15, 30)))
    }

    @Test
    fun `the session fills in what the notification does not have`() {
        val player = PlayerIconMemory()
        val jump = TrackButtonJump(15, 30)
        val skips = setOf(ACTION_SKIP_TO_PREV, ACTION_SKIP_TO_NEXT)
        player.sees(true, "Back 15 seconds=notification")
        assertFalse(player.isComplete(skips, jump))
        assertTrue(player.sees(true, "Back 15 seconds=session", "Forward 30 seconds=session", session = true))
        assertEquals(mapOf(ACTION_SKIP_TO_PREV to "notification", ACTION_SKIP_TO_NEXT to "session"),
                player.shown(skips, jump))
        assertFalse(player.isComplete(skips, jump))
        assertTrue(player.sees(true, "Forward 30 seconds=notification"))
        assertTrue(player.isComplete(skips, jump))
        assertFalse(player.sees(true, "Forward 30 seconds=session", session = true))
    }

    @Test
    fun `the drawings come back from the file`() {
        val player = PlayerIconMemory()
        player.sees(true, "Previous=<", "Pause=II", "Rewind 10 seconds=-10")
        player.sees(true, "Forward 30 seconds=+30", session = true)
        val file = File(folder.root, "icons/a.player")
        PlayerIconFile.write(file, player.known)

        val back = PlayerIconFile.read(file)
        assertEquals(player.known.keys, back.keys)
        for ((button, icon) in player.known) {
            assertArrayEquals(icon.png, back.getValue(button).png)
            assertEquals(icon.key, back.getValue(button).key)
            assertEquals(icon.fromSession, back.getValue(button).fromSession)
        }
        assertEquals(listOf("a.player"), file.parentFile!!.list()!!.toList())
        assertEquals(player.shown(), PlayerIconMemory(back).shown())
    }

    @Test
    fun `a file that cannot be read is an empty memory`() {
        assertEquals(emptyMap<Button, PlayerIcon>(), PlayerIconFile.read(File(folder.root, "none")))
        val file = folder.newFile()
        PlayerIconFile.write(file, mapOf(Button(Role.PLAY) to PlayerIcon(ByteArray(300) { 7 })))
        val whole = file.readBytes()
        file.writeBytes(whole.copyOf(whole.size - 1))
        assertEquals(emptyMap<Button, PlayerIcon>(), PlayerIconFile.read(file))
        file.writeBytes(byteArrayOf(9) + whole.drop(1))
        assertEquals(emptyMap<Button, PlayerIcon>(), PlayerIconFile.read(file))
        file.writeBytes(ByteArray(0))
        assertEquals(emptyMap<Button, PlayerIcon>(), PlayerIconFile.read(file))
    }
}
