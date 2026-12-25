package com.svartifoss.snfell.watch.communication

import com.svartifoss.snfell.common.CommPaths
import com.svartifoss.snfell.proto.MusicState
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MusicNewsTest {

    private val recent = DeliveredItem(CommPaths.DATA_RECENT_TRACKS, data = byteArrayOf(1))

    private fun state(title: String = "Song", volume: Float = 0.5f): MusicState =
            MusicState.newBuilder().setPlaying(true).setSeq(1).setTitle(title).setArtist("Artist")
                    .setVolume(volume).build()

    private fun item(state: MusicState, coverId: String? = "cover") =
            DeliveredItem(CommPaths.DATA_MUSIC_STATE, data = state.toByteArray(), coverId = coverId)

    @Test
    fun theRecentTracksAloneSayNothingAboutTheMusic() {
        assertNull(musicNewsIn(listOf(recent)))
        assertNull(musicNewsIn(emptyList()))
    }

    @Test
    fun theLastMusicStateIsReadAlsoBesideOtherItems() {
        assertEquals("New", musicNewsIn(listOf(item(state("Old")), item(state("New")), recent))?.state?.title)
    }

    @Test
    fun aRemovedStateIsNoMusic() {
        assertEquals(MusicNews(null, null),
                musicNewsIn(listOf(DeliveredItem(CommPaths.DATA_MUSIC_STATE, deleted = true))))
    }

    @Test
    fun anUnreadableStateSaysNothing() {
        assertNull(musicNewsIn(listOf(
                DeliveredItem(CommPaths.DATA_MUSIC_STATE, data = byteArrayOf(10, 127, 1)))))
    }

    @Test
    fun onlyWhatTheSurfacesDrawCounts() {
        val before = musicNewsIn(listOf(item(state())))!!.drawn()
        assertEquals("a volume step", before, musicNewsIn(listOf(item(state(volume = 0.9f))))!!.drawn())
        assertNotEquals("a better cover for the same song", before,
                musicNewsIn(listOf(item(state(), coverId = "sharper")))!!.drawn())
    }

    /** They read the DataItem, so a request made for the message that races it draws the old one. */
    @Test
    fun theMusicServiceLeavesTheRequestsToTheListener() {
        val relative = "src/main/java/com/svartifoss/snfell/watch/communication/WatchMusicService.kt"
        val service = listOf(File(relative), File("wear/$relative")).first { it.isFile }.readText()
        assertFalse(service.contains("GlanceableSurfaces."))
    }
}
