package com.svartifoss.snfell.watch.view.metadata

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import com.svartifoss.snfell.proto.MusicState
import com.svartifoss.snfell.proto.TrackMetadata
import com.svartifoss.snfell.watch.communication.PhoneConnection
import com.svartifoss.snfell.watch.view.TrackLookup
import com.matejdro.wearutils.lifecycle.Resource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Keeps [state] holding the phone's full metadata for whatever is playing.
 *
 * Deliberately the same shape as `LyricsFeed`, because it has the same job and the same hazards:
 * request once per *track* rather than per state update, discard an answer for a song already
 * skipped past, and cost nothing at all while the surface that wants it is not on screen.
 *
 * **Nothing is requested until [setEnabled] is called with true**, which the host does only while
 * the metadata face is the selected one. That is what keeps the file probe on the phone - and the
 * optional online lookup behind it - unpaid for by everyone else.
 */
class MetadataFeed(
        private val phoneConnection: PhoneConnection,
        private val scope: CoroutineScope,
) {

    private val _state = MutableLiveData<TrackMetadata?>(null)
    val state: LiveData<TrackMetadata?> = _state

    private var enabled = false

    private var visible = true
    private var following = false

    private val lookup = TrackLookup()

    private val stateObserver = Observer<Resource<MusicState>?> { resource ->
        onMusicState(resource?.data)
    }

    private val metadataObserver = Observer<TrackMetadata?> { metadata ->
        if (metadata != null) onMetadata(metadata)
    }

    fun setEnabled(value: Boolean) {
        if (enabled == value) return
        enabled = value

        follow()
        if (!value) {
            // Cleared rather than merely unsubscribed, so re-selecting this face asks again instead
            // of waiting for a track change that may never come.
            lookup.forget()
            _state.value = null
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
            phoneConnection.trackMetadata.observeForever(metadataObserver)
            phoneConnection.musicState.observeForever(stateObserver)
        } else {
            phoneConnection.musicState.removeObserver(stateObserver)
            phoneConnection.trackMetadata.removeObserver(metadataObserver)
        }
    }

    private fun onMusicState(state: MusicState?) {
        if (state == null || (state.title.isNullOrBlank() && state.artist.isNullOrBlank())) {
            lookup.forget()
            _state.value = null
            return
        }

        // MusicState arrives on every playback change, not only on a track change. Keyed on the
        // track's identity so a pause does not re-run a file probe on the phone for an answer that
        // cannot have changed.
        if (lookup.shouldAsk(trackKey(state.title, state.artist))) {
            _state.value = null
            scope.launch {
                try {
                    phoneConnection.requestTrackMetadata(state.title, state.artist)
                } catch (e: Exception) {
                    // Phone out of range. The face shows its "nothing to show" state, which is the
                    // honest reading, and the next track change asks again.
                }
            }
        }
    }

    private fun onMetadata(metadata: TrackMetadata) {
        // Discard an answer for a track already skipped past. The phone echoes the request's fields
        // precisely so this is possible - without it a slow lookup landing after two skips would
        // put a confident, wrong table on screen, and nothing about it would look wrong.
        if (!lookup.accept(trackKey(metadata.title, metadata.artist))) return

        // A second answer for the same track is the enrichment arriving (see
        // TrackMetadata.enriched); it is a superset of the first, so replacing is right. Guarded
        // anyway so a *plain* re-answer can never strip rows the enriched one had added.
        val held = _state.value
        if (held != null && held.enriched && !metadata.enriched) return
        _state.value = metadata
    }

    private fun trackKey(title: String?, artist: String?): String =
            "${title.orEmpty().trim()}|${artist.orEmpty().trim()}"
}
