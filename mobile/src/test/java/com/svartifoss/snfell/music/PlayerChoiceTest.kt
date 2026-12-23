package com.svartifoss.snfell.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerChoiceTest {
    private val alive = setOf("podcast", "music", "video")

    /** The podcast is paused, the music plays, and the user picks the podcast. */
    private val picked = PlayerChoice("podcast", madeAtMs = 0, tolerated = setOf("music"))

    @Test
    fun `a paused player stays picked over the one that was already playing`() {
        assertEquals(picked, picked.next(alive, setOf("music"), 5_000))
    }

    @Test
    fun `the other player pausing between tracks does not end the pick`() {
        val between = picked.next(alive, emptySet(), 5_000)!!
        assertNotNull(between.next(alive, setOf("music"), 6_000))
    }

    @Test
    fun `a player started after the pick takes over`() {
        assertNull(picked.next(alive, setOf("music", "video"), 5_000))
    }

    @Test
    fun `after the picked player has played, the old one starting again takes over`() {
        // Its first moments overlap with the music, which loses the audio focus only then.
        val playing = picked.next(alive, setOf("podcast", "music"), 5_000)!!
        assertNull(playing.next(alive, setOf("music"), 60_000))
    }

    @Test
    fun `pausing the picked player keeps it, however long ago it was picked`() {
        val playing = picked.next(alive, setOf("podcast"), 5_000)!!
        assertNotNull(playing.next(alive, emptySet(), 10 * PlayerChoice.UNUSED_AFTER_MS))
    }

    @Test
    fun `a pick nobody played gives way to the music in the end`() {
        assertNotNull(picked.next(alive, setOf("music"), PlayerChoice.UNUSED_AFTER_MS - 1))
        assertNull(picked.next(alive, setOf("music"), PlayerChoice.UNUSED_AFTER_MS))
        // With nothing else playing there is nothing better to show.
        assertNotNull(picked.next(alive, emptySet(), PlayerChoice.UNUSED_AFTER_MS))
    }

    @Test
    fun `a player that was closed is no longer picked`() {
        assertNull(picked.next(setOf("music"), setOf("music"), 5_000))
    }

    private fun player(id: String, app: String = id, title: String = "Track", playing: Boolean = false,
                       controlled: Boolean = false) =
            OpenPlayer(id, app, title, "Artist", playing, controlled)

    @Test
    fun `the controlled player comes first, then those playing`() {
        val offered = OpenPlayers.offer(listOf(
                player("a"), player("b", playing = true), player("c", controlled = true), player("d")))
        assertEquals(listOf("c", "b", "a", "d"), offered.map { it.session })
    }

    @Test
    fun `an empty session is not a player, unless it plays`() {
        assertTrue(OpenPlayers.offer(listOf(player("a", title = ""))).isEmpty())
        assertEquals(1, OpenPlayers.offer(listOf(player("a", title = "", playing = true))).size)
    }

    @Test
    fun `two sessions of one app on one track are one player`() {
        val offered = OpenPlayers.offer(listOf(
                player("library", app = "retro"), player("playback", app = "retro", playing = true),
                player("other", app = "retro", title = "Another")))
        assertEquals(listOf("playback", "other"), offered.map { it.session })
    }
}
