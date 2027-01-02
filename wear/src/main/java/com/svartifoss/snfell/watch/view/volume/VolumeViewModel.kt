package com.svartifoss.snfell.watch.view.volume

import androidx.lifecycle.MediatorLiveData
import com.svartifoss.snfell.common.PhoneAudioBlock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.svartifoss.snfell.watch.communication.PhoneConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/** One step of an on-screen button tap: five percentage points. */
const val VOLUME_STEP = 0.05f

/**
 * Drives [VolumeActivity]. Reads the current volume from [PhoneConnection] (already arrives on
 * every `MusicState`, so nothing is requested up front - see `QueueViewModel`'s doc for why a
 * fresh screen still injects [PhoneConnection] directly rather than sharing `MusicViewModel`).
 */
@HiltViewModel
class VolumeViewModel @Inject constructor(
        private val phoneConnection: PhoneConnection
) : ViewModel() {

    /** The current cover, for the panel backdrop styles that are composed over a blurred copy of
     *  it. Read straight from [PhoneConnection] rather than routed through `MusicViewModel`, which
     *  belongs to `MainActivity` and is not alive while this screen is. */
    val albumArt get() = phoneConnection.albumArt

    /** The image a theme can put in the cover's place - see `playerArtwork`. */
    val backdropArt get() = phoneConnection.backdropArt

    val volume get() = phoneConnection.volume
    val volumeLevels get() = phoneConnection.volumeLevels

    /** Why the phone may not be heard, as it last said - see [PhoneAudioBlock]. */
    val audioBlock = MediatorLiveData<PhoneAudioBlock>().apply {
        value = PhoneAudioBlock.NONE
        addSource(phoneConnection.musicState) { resource ->
            val next = PhoneAudioBlock.fromCode(resource?.data?.audioBlock ?: 0)
            if (next != value) value = next
        }
    }

    /** Sets an absolute volume (0f..1f), shown before the phone confirms it. */
    fun setVolume(newVolume: Float) = phoneConnection.changeVolume(newVolume)

    /** For the two buttons of the screen. */
    fun step(delta: Float) = phoneConnection.changeVolumeBy(delta)

    fun togglePlayPause() {
        viewModelScope.launch {
            try {
                phoneConnection.togglePlayPause()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.w(e, "Volume screen play/pause command failed")
            }
        }
    }
}
