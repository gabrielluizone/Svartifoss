package com.svartifoss.snfell.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TrackButtonChoicesTest {
    private val youTube = "com.google.android.youtube"
    private val spotify = "com.spotify.music"

    @Test
    fun `each app keeps one choice, and automatic is no entry at all`() {
        var stored = TrackButtonChoices.with(emptySet(), youTube, TrackButtonMode.VIDEO)
        stored = TrackButtonChoices.with(stored, spotify, TrackButtonMode.TRACKS)
        stored = TrackButtonChoices.with(stored, youTube, TrackButtonMode.SPEECH)
        assertEquals(
                mapOf(youTube to TrackButtonMode.SPEECH, spotify to TrackButtonMode.TRACKS),
                TrackButtonChoices.read(stored))

        stored = TrackButtonChoices.with(stored, youTube, null)
        assertEquals(setOf("$spotify=tracks"), stored)
    }

    @Test
    fun `an entry this version does not know is left out`() {
        assertEquals(emptyMap<String, TrackButtonMode>(),
                TrackButtonChoices.read(setOf("$youTube=chapters", youTube, "")))
    }

    @Test
    fun `a choice wins over what is playing and over what the player offers`() {
        val asked = { throw AssertionError("The content was asked about") }
        assertNull(TrackButtonChoices.resolve(TrackButtonMode.TRACKS, seekable = true, kind = asked))
        assertEquals(ContentKind.VIDEO.jump,
                TrackButtonChoices.resolve(TrackButtonMode.VIDEO, seekable = false, kind = asked))
    }

    @Test
    fun `without a choice only a player that can seek gets jumps`() {
        assertEquals(ContentKind.SPEECH.jump,
                TrackButtonChoices.resolve(null, seekable = true) { ContentKind.SPEECH })
        assertNull(TrackButtonChoices.resolve(null, seekable = true) { ContentKind.MUSIC })
        assertNull(TrackButtonChoices.resolve(null, seekable = false) { ContentKind.SPEECH })
    }
}
