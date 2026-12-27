package com.svartifoss.snfell.watch.view.metadata

import androidx.lifecycle.MutableLiveData
import com.matejdro.wearutils.lifecycle.Resource
import com.svartifoss.snfell.proto.MusicState
import com.svartifoss.snfell.proto.TrackMetadata
import com.svartifoss.snfell.watch.view.LiveDataWithoutAndroid
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MetadataFeedTest {

    @get:Rule
    val liveData = LiveDataWithoutAndroid()

    private val answers = MutableLiveData<TrackMetadata>()
    private val music = MutableLiveData<Resource<MusicState>>()
    private val asked = mutableListOf<String>()

    @Test
    fun aPlayerOpenedAgainShowsTheTableItHadAndStillAsks() = runTest {
        play("Song")
        openPlayer().release()
        val onSpeaker = table("Song", output = 1)
        answers.value = onSpeaker

        val player = openPlayer()
        assertEquals(onSpeaker, player.state.value)
        assertEquals("the output may have changed", listOf("Song", "Song"), asked)

        val onHeadphones = table("Song", output = 2)
        answers.value = onHeadphones
        assertEquals(onHeadphones, player.state.value)
    }

    @Test
    fun theTableOfAnotherTrackIsNotUsed() = runTest {
        play("Song")
        openPlayer().release()
        answers.value = table("Song", output = 1)
        play("Next")

        assertNull(openPlayer().state.value)
        assertEquals(listOf("Song", "Next"), asked)
    }

    /** An old table with the online rows would otherwise stay above the new answer without them. */
    @Test
    fun aTableWithTheOnlineRowsWaitsForTheNewAnswer() = runTest {
        play("Song")
        answers.value = table("Song", output = 1).toBuilder().setEnriched(true).build()

        val player = openPlayer()
        assertNull(player.state.value)
        val onHeadphones = table("Song", output = 2)
        answers.value = onHeadphones
        assertEquals(onHeadphones, player.state.value)
    }

    private fun play(title: String) {
        music.value = Resource.success(MusicState.newBuilder()
                .setPlaying(true).setTitle(title).setArtist("Artist").build())
    }

    private fun table(title: String, output: Int): TrackMetadata = TrackMetadata.newBuilder()
            .setTitle(title).setArtist("Artist").setAlbum("Album").setOutputKind(output).build()

    private fun TestScope.openPlayer() = MetadataFeed(answers, music,
            CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler))
    ) { asked += it.title }.apply { setEnabled(true) }
}
