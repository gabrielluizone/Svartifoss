package com.svartifoss.snfell.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpeedMemoryTest {
    private val app = "org.videolan.vlc"
    private var saved: Map<String, Float>? = null
    private val memory = SpeedMemory(emptyMap()) { saved = it }

    private fun playback(
            title: String,
            speed: Float = 1f,
            position: Long = 2_000L,
            playing: Boolean = true,
            live: Boolean = false
    ) = PlaybackReading(title, position, 3_600_000L, playing, speed, atRealtimeMs = 0L, live = live)

    @Test
    fun `the next long thing starts at the speed chosen for the app, once`() {
        memory.chosen(app, ContentKind.VIDEO, 1.5f)
        assertEquals(mapOf(app to 1.5f), saved)
        assertEquals(1.5f, memory.speedFor(app, ContentKind.VIDEO, playback("next")))
        assertNull(memory.speedFor(app, ContentKind.VIDEO, playback("next")))
        assertNull(memory.speedFor("another.app", ContentKind.VIDEO, playback("else")))
    }

    @Test
    fun `it waits until the item really plays`() {
        memory.chosen(app, ContentKind.VIDEO, 1.5f)
        assertNull(memory.speedFor(app, ContentKind.VIDEO, playback("next", playing = false)))
        assertNull(memory.speedFor(app, ContentKind.VIDEO, playback("next", speed = 0f)))
        assertEquals(1.5f, memory.speedFor(app, ContentKind.VIDEO, playback("next")))
    }

    @Test
    fun `songs and podcast players are left alone`() {
        memory.chosen(app, ContentKind.MUSIC, 1.25f)
        memory.chosen("au.com.shiftyjelly.pocketcasts", ContentKind.SPEECH, 1.5f)
        assertNull(saved)
        memory.chosen(app, ContentKind.VIDEO, 1.5f)
        assertNull(memory.speedFor(app, ContentKind.MUSIC, playback("a song")))
    }

    @Test
    fun `something under way, or with a speed of its own, is not touched`() {
        memory.chosen(app, ContentKind.VIDEO, 1.5f)
        assertNull(memory.speedFor(app, ContentKind.VIDEO, playback("half watched", position = 600_000L)))
        // Going back to its start does not make it a new one.
        assertNull(memory.speedFor(app, ContentKind.VIDEO, playback("half watched", position = 0L)))
        assertNull(memory.speedFor(app, ContentKind.VIDEO, playback("fast already", speed = 2f)))
        assertNull(memory.speedFor(app, ContentKind.VIDEO, playback("live", live = true)))
    }

    @Test
    fun `choosing normal speed forgets it, on the watch or in the app`() {
        memory.chosen(app, ContentKind.VIDEO, 1.5f)
        memory.chosen(app, ContentKind.VIDEO, 1f)
        assertEquals(emptyMap<String, Float>(), saved)

        memory.chosen(app, ContentKind.VIDEO, 1.5f)
        memory.speedFor(app, ContentKind.VIDEO, playback("a", speed = 1.5f))
        memory.speedFor(app, ContentKind.VIDEO, playback("a", speed = 1f, position = 300_000L))
        assertEquals(emptyMap<String, Float>(), saved)
        assertNull(memory.speedFor(app, ContentKind.VIDEO, playback("b")))
    }

    @Test
    fun `a new item starting at normal speed is not taken for a choice`() {
        memory.chosen(app, ContentKind.VIDEO, 1.5f)
        memory.speedFor(app, ContentKind.VIDEO, playback("a", speed = 1.5f))
        // Some players start the next item before they name it.
        assertNull(memory.speedFor(app, ContentKind.VIDEO, playback("a", position = 0L)))
        assertEquals(1.5f, memory.speedFor(app, ContentKind.VIDEO, playback("b")))
        assertEquals(mapOf(app to 1.5f), saved)
    }

    @Test
    fun `what is written down comes back`() {
        val speeds = mapOf(app to 1.5f, "b.c" to 0.75f)
        assertEquals(speeds, SpeedMemory.decode(SpeedMemory.encode(speeds)))
        assertEquals(emptyMap<String, Float>(), SpeedMemory.decode(null))
        assertEquals(emptyMap<String, Float>(), SpeedMemory.decode(setOf("a.b", "a.b=fast", "a.b=0")))
    }
}
