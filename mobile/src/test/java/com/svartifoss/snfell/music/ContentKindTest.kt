package com.svartifoss.snfell.music

import com.svartifoss.snfell.common.TrackButtonJump
import com.svartifoss.snfell.music.ContentKind.MUSIC
import com.svartifoss.snfell.music.ContentKind.SPEECH
import com.svartifoss.snfell.music.ContentKind.VIDEO
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ContentKindTest {
    private val player = ContentSigns(packageName = "code.name.monkey.retromusic")
    private val hour = 60 * 60_000L

    @Test
    fun `a player that says nothing plays music, however long the track is`() {
        assertEquals(MUSIC, ContentKind.of(player))
        assertEquals(MUSIC, ContentKind.of(player.copy(durationMs = 3 * hour)))
        assertEquals(MUSIC, ContentKind.of(player.copy(live = true)))
    }

    @Test
    fun `a podcast app needs no other sign`() {
        assertEquals(SPEECH, ContentKind.of(ContentSigns("au.com.shiftyjelly.pocketcasts")))
        // Even one that labels every item as music, which some do because it is the default.
        assertEquals(SPEECH, ContentKind.of(ContentSigns("de.danoeh.antennapod", declaredType = 1)))
    }

    @Test
    fun `the type an item declares decides`() {
        assertEquals(MUSIC, ContentKind.of(player.copy(declaredType = 1, videoApp = true, durationMs = hour)))
        for (type in listOf(2L, 3L, 5L)) assertEquals(SPEECH, ContentKind.of(player.copy(declaredType = type)))
        for (type in 6L..9L) {
            assertEquals(VIDEO, ContentKind.of(player.copy(declaredType = type, durationMs = hour)))
        }
        // A radio station has nothing to move inside of.
        assertEquals(MUSIC, ContentKind.of(player.copy(declaredType = 4, live = true)))
    }

    @Test
    fun `an address that names a podcast is one`() {
        for (address in listOf(
                "spotify:episode:512ojhOuo1ktJprKbVcKyQ",
                "https://open.spotify.com/episode/512ojhOuo1ktJprKbVcKyQ?si=1",
                "https://www.deezer.com/en/episode/1",
                "/storage/emulated/0/Podcasts/news.mp3",
                "file:///storage/emulated/0/Audiobooks/Dune/01.mp3")) {
            assertEquals(address, SPEECH, ContentKind.of(player.copy(mediaId = address)))
            assertEquals(address, SPEECH, ContentKind.of(player.copy(mediaUri = address)))
        }
        for (address in listOf(
                "spotify:track:4uLU6hMCjMI75M1A2tKUQC",
                "/storage/emulated/0/Music/The Podcast/01 Episode 1.mp3",
                "content://media/external/audio/media/42",
                "42")) {
            assertEquals(address, MUSIC, ContentKind.of(player.copy(mediaId = address)))
        }
    }

    @Test
    fun `the genre and the kind of sound tell speech apart`() {
        assertEquals(SPEECH, ContentKind.of(player.copy(genre = " Podcast ")))
        assertEquals(MUSIC, ContentKind.of(player.copy(genre = "Pop")))
        assertEquals(SPEECH, ContentKind.of(player.copy(sound = ContentSigns.Sound.SPEECH)))
    }

    @Test
    fun `a video counts from ten minutes on, or while it is live`() {
        val video = ContentSigns("com.google.android.youtube", videoApp = true)
        assertEquals(MUSIC, ContentKind.of(video.copy(durationMs = 4 * 60_000L)))
        assertEquals(MUSIC, ContentKind.of(video.copy(durationMs = ContentKind.LONG_VIDEO_MS - 1)))
        assertEquals(VIDEO, ContentKind.of(video.copy(durationMs = ContentKind.LONG_VIDEO_MS)))
        assertEquals(VIDEO, ContentKind.of(video.copy(live = true)))
        // Not known yet: the player publishes the length a moment after the title.
        assertEquals(MUSIC, ContentKind.of(video))
        assertEquals(VIDEO, ContentKind.of(player.copy(sound = ContentSigns.Sound.FILM, durationMs = hour)))
    }

    /** The watch draws the amount on the button, and has no drawing for most amounts. */
    @Test
    fun `the watch accepts every jump the phone can send`() {
        assertNull(MUSIC.jump)
        for (kind in listOf(SPEECH, VIDEO)) {
            assertEquals(kind.jump, TrackButtonJump.of(kind.jump!!.backSeconds, kind.jump!!.forwardSeconds))
        }
    }

    @Test
    fun `a player with jumps and no tracks is one of long things`() {
        assertEquals(SPEECH, ContentKind.of(player.copy(offersJumps = true, offersTracks = false)))
        assertEquals(MUSIC, ContentKind.of(player.copy(offersJumps = true, offersTracks = true)))
        // Offering neither says nothing: the missing action is as often a forgotten one.
        assertEquals(MUSIC, ContentKind.of(player.copy(offersJumps = false, offersTracks = false)))
    }
}
