package com.svartifoss.snfell.watch.view.lyrics

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import com.svartifoss.snfell.common.LyricsLookupKey
import com.svartifoss.snfell.common.LyricsParser
import com.svartifoss.snfell.common.LyricsStatus
import com.svartifoss.snfell.proto.LyricsResponse
import com.svartifoss.snfell.proto.MusicState
import com.svartifoss.snfell.watch.communication.PhoneConnection
import com.svartifoss.snfell.watch.view.TrackLookup
import com.matejdro.wearutils.lifecycle.Resource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Keeps [state] holding the lyrics for whatever the phone is currently playing.
 *
 * Extracted from [LyricsViewModel] once the Verse face needed the same thing on the main screen:
 * the request/discard/retry rules here are subtle enough that a second copy would drift, and the
 * two consumers want different things around them - the lyrics screen owns its own position ticker
 * and accent, while the face reads position from the player it lives in.
 *
 * **Nothing is requested until [setEnabled] is called with true.** The fetch happens on the phone
 * and costs a network round trip per track, so a user who has neither opened the lyrics screen nor
 * chosen the Verse face never causes one.
 */
class LyricsFeed internal constructor(
        private val answers: LiveData<LyricsResponse>,
        private val music: LiveData<Resource<MusicState>>,
        private val scope: CoroutineScope,
        private val ask: suspend (MusicState) -> Unit,
) {

    constructor(phoneConnection: PhoneConnection, scope: CoroutineScope) : this(
            phoneConnection.lyrics,
            phoneConnection.musicState,
            scope,
            { phoneConnection.requestLyrics(it.title, it.artist, it.durationMs) },
    )

    private val _state = MutableLiveData<LyricsUiState>(LyricsUiState.Loading)
    val state: LiveData<LyricsUiState> = _state

    private var enabled = false

    private var visible = true
    private var following = false

    private val lookup = TrackLookup<LyricsLookupKey>()
    private val request = LyricsRequest(scope) { _state.value = LyricsUiState.Failed }
    private var parsing: Job? = null
    private var lastResponse: LyricsResponse? = null

    private val stateObserver = Observer<Resource<MusicState>?> { resource ->
        onMusicState(resource?.data)
    }

    private val lyricsObserver = Observer<LyricsResponse?> { response ->
        if (response != null) onLyricsResponse(response)
    }

    /**
     * Starts or stops following the phone's track.
     *
     * Disabling clears the outstanding request rather than only unsubscribing, so re-enabling on
     * the same track fetches again instead of waiting for a track change that may never come.
     */
    fun setEnabled(value: Boolean) {
        if (enabled == value) return
        enabled = value

        follow()
        if (!value) {
            forgetTrack()
            _state.value = LyricsUiState.Loading
        }
    }

    /**
     * Whether the screen that shows this is on. With it off nobody reads the answer, so nothing is
     * asked for and the connection to the phone is no longer held open. What is here stays.
     */
    fun setVisible(value: Boolean) {
        visible = value
        follow()
    }

    fun release() = setEnabled(false)

    private fun follow() {
        val follow = enabled && visible
        if (follow == following) return
        following = follow
        if (follow) {
            lookup.onVisit()
            // The answer before the track: one that came with the screen off is then known, and not
            // asked for again.
            answers.observeForever(lyricsObserver)
            music.observeForever(stateObserver)
        } else {
            music.removeObserver(stateObserver)
            answers.removeObserver(lyricsObserver)
            request.cancel()
        }
    }

    private fun forgetTrack() {
        request.cancel()
        parsing?.cancel()
        lastResponse = null
        lookup.forget()
    }

    private fun onMusicState(state: MusicState?) {
        if (state == null || (state.title.isNullOrBlank() && state.artist.isNullOrBlank())) {
            forgetTrack()
            _state.value = LyricsUiState.NoTrack
            return
        }

        // MusicState arrives on every position update, not only on a track change. Re-requesting
        // per update would mean a request every couple of seconds against a rate-limited service
        // for an answer that cannot have changed - so key on the track's identity, rounding the
        // duration to seconds because the reported length wobbles by a few milliseconds between
        // updates on some players.
        val track = LyricsLookupKey.fromMillis(state.title, state.artist, state.durationMs)
        if (lookup.shouldAsk(track)) {
            parsing?.cancel()
            lastResponse = null
            _state.value = LyricsUiState.Loading
            // A screen that opens again finds the words of the song still playing here already.
            // Asking would only bring the same text over Bluetooth once more.
            val known = answers.value?.takeIf { it.track() == track && it.isFinal() }
            if (known != null) onLyricsResponse(known) else request.start { ask(state) }
        }
    }

    private fun onLyricsResponse(response: LyricsResponse) {
        if (!lookup.accept(response.track(), response.isFinal())) return
        request.cancel()
        // LiveData replays its last value when the wrist comes up. Keep the existing parsed lines.
        if (response == lastResponse) return
        parsing?.cancel()
        lastResponse = response
        parsing = scope.launch {
            _state.value = when (response.status) {
                LyricsStatus.SYNCED -> withContext(Dispatchers.Default) {
                    val lrc = response.lrc.orEmpty()
                    val lines = LyricsParser.parseSynced(lrc)
                    if (lines.isNotEmpty()) LyricsUiState.Synced(lines) else LyricsUiState.Plain(lrc)
                }
                LyricsStatus.PLAIN -> LyricsUiState.Plain(response.plain.orEmpty())
                LyricsStatus.NONE -> LyricsUiState.None
                LyricsStatus.DISABLED -> LyricsUiState.Disabled
                else -> LyricsUiState.Failed
            }
        }
    }
}

private fun LyricsResponse.track() = LyricsLookupKey.fromMillis(title, artist, durationMs)

/**
 * Whether asking again could only bring the same answer. A lookup that failed may work the next
 * time, and one that was switched off may be on by then, because the screen tells people so.
 */
private fun LyricsResponse.isFinal(): Boolean =
        status == LyricsStatus.SYNCED || status == LyricsStatus.PLAIN || status == LyricsStatus.NONE
