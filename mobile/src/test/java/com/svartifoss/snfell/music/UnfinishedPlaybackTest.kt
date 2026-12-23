package com.svartifoss.snfell.music

import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class UnfinishedPlaybackTest {
    private val item = UnfinishedItem("com.example.podcasts", "Episode 12",
            positionMs = 1_800_000L, durationMs = 3_600_000L, artist = "The show",
            mediaId = "42", mediaUri = "https://a/b")

    /** A player that does what [onAsked] says, and otherwise keeps what it has. */
    private class FakePlayer(
            override var title: String?,
            var playing: Boolean = false,
            override val takesSearches: Boolean = true,
            private val onAsked: FakePlayer.(String) -> Unit = {}
    ) : AskedPlayer {
        val asked = mutableListOf<String>()

        override fun observe() = PlaybackObservation(
                active = playing, identity = listOf(title), positionMs = 0L)

        private fun take(request: String) {
            asked += request
            onAsked(request)
        }

        override fun play() = take("play")
        override fun playFromId(mediaId: String) = take("id $mediaId")
        override fun playFromUri(uri: String) = take("uri $uri")
        override fun playFromSearch(query: String) = take("search $query")
    }

    @Test
    fun `an item it still holds only needs play`() = runTest {
        val player = FakePlayer("Episode 12") { playing = true }
        assertTrue(player.holds(item))
        assertTrue(player.plays(item, player::play))
        assertEquals(listOf("play"), player.asked)
    }

    @Test
    fun `an item already playing is not asked for`() = runTest {
        val player = FakePlayer("Episode 12", playing = true)
        assertTrue(player.plays(item, player::play))
        assertTrue(player.asked.isEmpty())
    }

    @Test
    fun `the id is enough when the app takes it`() = runTest {
        val player = FakePlayer("Something else", playing = true) {
            title = "Episode 12"
            playing = true
        }
        assertTrue(player.playsByAddress(item))
        assertEquals(listOf("id 42"), player.asked)
    }

    @Test
    fun `the address is tried when the id does nothing`() = runTest {
        val player = FakePlayer("Something else", playing = true) { request ->
            if (request.startsWith("uri")) title = "Episode 12"
        }
        assertTrue(player.playsByAddress(item))
        assertEquals("uri https://a/b", player.asked.last())
    }

    @Test
    fun `an app that gave the item no name is not asked by one`() = runTest {
        val player = FakePlayer("Something else")
        assertFalse(player.playsByAddress(item.copy(mediaId = "", mediaUri = "")))
        assertTrue(player.asked.isEmpty())
    }

    @Test
    fun `playing something else is not an answer`() = runTest {
        val player = FakePlayer("Something else") {
            title = "The latest episode"
            playing = true
        }
        assertFalse(player.plays(item, player::play))
    }

    @Test
    fun `an app that ignores the request is not said to play it`() = runTest {
        val player = FakePlayer("Something else", playing = true)
        assertFalse(player.playsByAddress(item))
    }

    @Test
    fun `the title may follow the sound`() = runTest {
        val scope: TestScope = this
        val player = FakePlayer(null) {
            if (!playing) {
                playing = true
                scope.launch {
                    delay(1_000L)
                    title = "Episode 12"
                }
            }
        }
        assertTrue(player.plays(item, player::play))
    }

    @Test
    fun `asked by name, only the item itself is an answer`() = runTest {
        val found = FakePlayer("Something else") {
            title = "Episode 12"
            playing = true
        }
        assertTrue(found.playsByName(item))
        assertEquals(listOf("search Episode 12 The show"), found.asked)

        val closest = FakePlayer("Something else") {
            title = "Episode 12 (reaction)"
            playing = true
        }
        assertFalse(closest.playsByName(item))
    }

    @Test
    fun `an app that says it takes no searches is not sent one`() = runTest {
        val player = FakePlayer("Something else", takesSearches = false)
        assertFalse(player.playsByName(item))
        assertTrue(player.asked.isEmpty())
    }
}
