package com.svartifoss.snfell.watch.view.progress

import android.os.SystemClock
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.svartifoss.snfell.common.PlaybackPositionEstimate
import com.svartifoss.snfell.common.PlaybackSpeeds
import com.svartifoss.snfell.common.displayArtist
import com.svartifoss.snfell.watch.communication.PhoneConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

data class ProgressUiState(
        val positionMs: Long = 0L,
        val durationMs: Long = 0L,
        val playing: Boolean = false,
        val speed: Float = 1f,
        val title: String = "",
        val artist: String = ""
)


/**
 * Drives [ProgressActivity]. Reads position, duration, playback state and speed from
 * [PhoneConnection], the same source `MusicViewModel` reads for the primary player, and issues
 * seek/speed commands over direct message paths rather than the generic `ButtonAction` round trip.
 */
@HiltViewModel
class ProgressViewModel @Inject constructor(
        private val phoneConnection: PhoneConnection
) : ViewModel() {

    /** See `VolumeViewModel.albumArt`. */
    val albumArt get() = phoneConnection.albumArt

    /** The image a theme can put in the cover's place - see `playerArtwork`. */
    val backdropArt get() = phoneConnection.backdropArt

    val state = MediatorLiveData<ProgressUiState>().apply {
        addSource(phoneConnection.musicState) { resource ->
            val data = resource?.data ?: return@addSource
            value = ProgressUiState(
                    positionMs = data.positionMs,
                    durationMs = data.durationMs,
                    playing = data.playing,
                    speed = data.playbackSpeed,
                    title = data.title,
                    artist = data.displayArtist())
        }
    }

    /** The live, extrapolated position - see `PlaybackClock`, the single shared anchor every
     *  other position readout in the app extrapolates from rather than each keeping its own. */
    fun livePositionMs(): Long = phoneConnection.playbackClock.positionNowMs()

    /** Tells the connection whether this screen is on display - it pauses the position checks and
     *  the neighbouring-cover decoding while no screen showing the position is. */
    fun setShowingPosition(showing: Boolean) = phoneConnection.setPositionViewer(this, showing)

    override fun onCleared() {
        phoneConnection.setPositionViewer(this, false)
        super.onCleared()
    }

    /**
     * Moves the shared watch clock before starting the Bluetooth round trip. The dedicated screen,
     * main player, lyrics and system media surface therefore all see the same new position on the
     * tap's own frame; the delayed resync remains responsible for correcting a player that clamps
     * or ignores the command.
     */
    fun skipBy(deltaMs: Long) {
        val currentState = state.value ?: return
        val duration = currentState.durationMs
        val target = PlaybackPositionEstimate.relativeSeekTargetMs(
                phoneConnection.playbackClock.positionNowMs(), deltaMs, duration)
        anchorPositionNow(target, currentState)
        launchSilently { phoneConnection.sendSeekRelative(deltaMs) }
    }

    /** Mirrors the primary player's immediate play/pause feedback on the shared playback clock. */
    fun togglePlayPause() {
        val currentState = state.value ?: return
        val positionNow = phoneConnection.playbackClock.positionNowMs()
        val toggled = currentState.copy(positionMs = positionNow, playing = !currentState.playing)
        anchorPositionNow(positionNow, toggled)
        launchSilently { phoneConnection.togglePlayPause() }
    }

    private val speedTaps = PlaybackSpeeds.TapMemory { SystemClock.elapsedRealtime() }

    /**
     * The speed a press just chose, shown in place of the reported one while the press is still
     * remembered; null otherwise. The phone answers a speed change after a Bluetooth round trip,
     * and a fine control whose number only moved when that answer arrived would read as one that
     * ignored the crown - see [PlaybackSpeeds.TapMemory] for the same reasoning about the ladder.
     */
    val chosenSpeed = MutableLiveData<Float?>(null)
    private var forgetChoice: Job? = null

    /** Keeps playback speed available without competing with the six primary seek buttons. */
    fun cycleSpeed() = sendSpeed(speedTaps.next(state.value?.speed ?: 1f))

    /** Moves the speed [steps] tenths - the fine control's buttons and the crown while it is open. */
    fun stepSpeedFine(steps: Int) = sendSpeed(speedTaps.fineStep(state.value?.speed ?: 1f, steps))

    /** Back to normal speed. */
    fun resetSpeed() = sendSpeed(speedTaps.set(1f))

    private fun sendSpeed(speed: Float) {
        chosenSpeed.value = speed
        forgetChoice?.cancel()
        forgetChoice = viewModelScope.launch {
            delay(PlaybackSpeeds.TAP_MEMORY_MS)
            chosenSpeed.value = null
        }
        launchSilently { phoneConnection.sendPlaybackSpeed(speed) }
    }

    /** Absolute seek from a ring drag - non-suspend and self-dispatching, same as `sendVolume`. */
    fun seekToFraction(fraction: Float) {
        val currentState = state.value ?: return
        val duration = currentState.durationMs
        if (duration <= 0L) return
        val target = (fraction.coerceIn(0f, 1f) * duration).toLong()
        anchorPositionNow(target, currentState)
        phoneConnection.sendSeek(target)
    }

    private fun anchorPositionNow(targetMs: Long, currentState: ProgressUiState) {
        phoneConnection.playbackClock.anchorLocally(targetMs, currentState.playing)
        state.value = currentState.copy(positionMs = targetMs)
        phoneConnection.requestPlaybackResync()
    }

    private fun launchSilently(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.w(e, "Progress screen command failed")
            }
        }
    }
}
