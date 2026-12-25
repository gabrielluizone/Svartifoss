package com.svartifoss.snfell.music

import com.svartifoss.snfell.common.TrackButtonJump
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
        assertNull(TrackButtonChoices.resolve(
                TrackButtonMode.TRACKS, seekable = true, kind = ContentKind.SPEECH))
        assertEquals(ContentKind.VIDEO.jump, TrackButtonChoices.resolve(
                TrackButtonMode.VIDEO, seekable = false, kind = ContentKind.MUSIC))
    }

    @Test
    fun `without a choice only a player that can seek gets jumps`() {
        assertEquals(ContentKind.SPEECH.jump,
                TrackButtonChoices.resolve(null, seekable = true, kind = ContentKind.SPEECH))
        assertNull(TrackButtonChoices.resolve(null, seekable = true, kind = ContentKind.MUSIC))
        assertNull(TrackButtonChoices.resolve(null, seekable = false, kind = ContentKind.SPEECH))
    }

    @Test
    fun `the buttons of the player say how far, and where it has jumps instead of tracks`() {
        val beside = JumpButtons(15, 15, insteadOfTracks = false)
        val instead = beside.copy(insteadOfTracks = true)
        assertEquals(TrackButtonJump(15, 15), resolve(ContentKind.SPEECH, beside))
        assertEquals(TrackButtonJump(15, 15), resolve(ContentKind.MUSIC, instead))
        // The jumps are extra there: previous and next are still what the player leads with.
        assertNull(resolve(ContentKind.MUSIC, beside))
        assertEquals(ContentKind.SPEECH.jump,
                resolve(ContentKind.MUSIC, JumpButtons(null, null, insteadOfTracks = true)))
        assertEquals(ContentKind.VIDEO.jump,
                resolve(ContentKind.VIDEO, JumpButtons(null, null, insteadOfTracks = false)))

        assertNull(TrackButtonChoices.resolve(null, seekable = false, ContentKind.SPEECH, instead))
        assertNull(TrackButtonChoices.resolve(
                TrackButtonMode.TRACKS, seekable = true, ContentKind.SPEECH, instead))
    }

    private fun resolve(kind: ContentKind, buttons: JumpButtons) =
            TrackButtonChoices.resolve(null, seekable = true, kind, buttons)
}
