package com.svartifoss.snfell.watch.view.lyrics

import androidx.lifecycle.MutableLiveData
import com.matejdro.wearutils.lifecycle.Resource
import com.svartifoss.snfell.common.LyricsStatus
import com.svartifoss.snfell.proto.LyricsResponse
import com.svartifoss.snfell.proto.MusicState
import com.svartifoss.snfell.watch.view.LiveDataWithoutAndroid
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LyricsFeedTest {

    @get:Rule
    val liveData = LiveDataWithoutAndroid()

    private val answers = MutableLiveData<LyricsResponse>()
    private val music = MutableLiveData<Resource<MusicState>>()
    private val asked = mutableListOf<String>()

    @Test
    fun aScreenOpenedAgainShowsTheWordsItAlreadyHasWithoutAskingForThem() = runTest {
        play("Song")
        val first = openScreen()
        answers.value = words("Song", "la la la")
        first.release()

        assertEquals(LyricsUiState.Plain("la la la"), openScreen().state.value)
        assertEquals("only the first screen asked", listOf("Song"), asked)
    }

    @Test
    fun turningTheWordsOffAndOnAgainDoesNotAskEither() = runTest {
        play("Song")
        val panel = openScreen()
        answers.value = answer("Song", LyricsStatus.NONE)
        panel.setEnabled(false)
        assertEquals(LyricsUiState.Loading, panel.state.value)

        panel.setEnabled(true)
        assertEquals(LyricsUiState.None, panel.state.value)
        assertEquals(listOf("Song"), asked)
    }

    @Test
    fun theWordsOfAnotherSongAreNotUsed() = runTest {
        play("Song")
        openScreen().release()
        answers.value = words("Song", "la la la")
        play("Next")

        assertEquals(LyricsUiState.Loading, openScreen().state.value)
        assertEquals(listOf("Song", "Next"), asked)
    }

    /** The words may be found this time, or the lookup may have been switched on in between. */
    @Test
    fun aFailureAndALookupThatWasOffAreAskedAgain() = runTest {
        play("Song")
        for (status in listOf(LyricsStatus.FAILED, LyricsStatus.DISABLED)) {
            asked.clear()
            val screen = openScreen()
            answers.value = answer("Song", status)
            screen.setVisible(false)
            assertEquals(listOf("Song"), asked)

            screen.setVisible(true)
            assertEquals("the same screen, back on", LyricsUiState.Loading, screen.state.value)
            screen.release()
            assertEquals("a new screen", LyricsUiState.Loading, openScreen().state.value)
            assertEquals(listOf("Song", "Song", "Song"), asked)
        }
    }

    @Test
    fun aScreenThatComesBackKeepsTheWordsItHad() = runTest {
        play("Song")
        val screen = openScreen()
        answers.value = words("Song", "la la la")
        screen.setVisible(false)
        screen.setVisible(true)

        assertEquals(LyricsUiState.Plain("la la la"), screen.state.value)
        assertEquals(listOf("Song"), asked)
    }

    private fun play(title: String) {
        music.value = Resource.success(MusicState.newBuilder()
                .setPlaying(true).setTitle(title).setArtist("Artist").setDurationMs(200_400).build())
    }

    private fun words(title: String, text: String): LyricsResponse =
            answer(title, LyricsStatus.PLAIN).toBuilder().setPlain(text).build()

    private fun answer(title: String, status: Int): LyricsResponse = LyricsResponse.newBuilder()
            .setTitle(title).setArtist("Artist").setDurationMs(200_400).setStatus(status).build()

    /** Like a view model's scope, this one runs what is launched at once. */
    private fun TestScope.openScreen() = LyricsFeed(answers, music,
            CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler))
    ) { asked += it.title }.apply { setEnabled(true) }
}
