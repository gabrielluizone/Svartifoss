package com.svartifoss.snfell.watch.communication

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.media.VolumeProviderCompat
import com.svartifoss.snfell.proto.MusicState
import com.svartifoss.snfell.common.displayArtist
import com.svartifoss.snfell.watch.view.MainActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import timber.log.Timber

private const val VOLUME_MAX = 100
private const val VOLUME_ADJUST_STEP = 5

/**
 * Watch-side [MediaSessionCompat] that mirrors the phone's now-playing state and forwards transport
 * controls back to the phone over the Data Layer.
 *
 * The watch plays nothing itself, so this is a pure proxy: it exists so the system "Media Controls"
 * app and the Wear OS media surfaces can display and control the music the phone is playing. State
 * flows phone -> watch via [update]; control flows watch -> phone via [PhoneConnection].
 */
class WatchMediaSession(
        context: Context,
        private val phoneConnection: PhoneConnection,
        private val scope: CoroutineScope
) {
    private val callback = object : MediaSessionCompat.Callback() {
        // The phone only exposes a play/pause TOGGLE. The system calls onPlay only while paused and
        // onPause only while playing, so forwarding both to the toggle produces the right result.
        override fun onPlay() = forward { phoneConnection.togglePlayPause() }
        override fun onPause() = forward { phoneConnection.togglePlayPause() }
        override fun onSkipToNext() = forward { phoneConnection.sendSkipNext() }
        override fun onSkipToPrevious() = forward { phoneConnection.sendSkipPrevious() }
        override fun onSeekTo(pos: Long) {
            phoneConnection.sendSeek(pos)
        }
    }

    private val volumeProvider =
            object : VolumeProviderCompat(VOLUME_CONTROL_ABSOLUTE, VOLUME_MAX, 0) {
                override fun onSetVolumeTo(volume: Int) {
                    currentVolume = volume.coerceIn(0, VOLUME_MAX)
                    phoneConnection.changeVolume(currentVolume / VOLUME_MAX.toFloat())
                }

                override fun onAdjustVolume(direction: Int) {
                    currentVolume = (currentVolume + direction * VOLUME_ADJUST_STEP)
                            .coerceIn(0, VOLUME_MAX)
                    phoneConnection.changeVolume(currentVolume / VOLUME_MAX.toFloat())
                }
            }

    private val session = MediaSessionCompat(context, "SvartifossWatch").apply {
        // Flags tell the system this session handles both transport controls (play/pause/skip) and
        // hardware media buttons. Without them, Wear OS recents doesn't show the current track
        // under the app name (the system only surfaces metadata from flagged, active sessions).
        @Suppress("DEPRECATION")
        setFlags(
            MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS or
            MediaSessionCompat.FLAG_HANDLES_MEDIA_BUTTONS
        )
        // Link the session to the main activity so the system knows which task it belongs to.
        // This makes the Wear OS recents card show the currently playing song name.
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        setSessionActivity(
            PendingIntent.getActivity(
                context, 0, launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )
        setCallback(callback)
        setPlaybackToRemote(volumeProvider)
    }

    // What the session's metadata was last built from. setMetadata ships the full cover bitmap
    // across binder every call, and update() runs on every state put (volume steps, seeks,
    // play/pause) - so metadata is only re-set when a field it contains actually changed. The
    // bitmap is compared by reference: PhoneConnection keeps the posted Bitmap instance stable
    // while the cover doesn't change.
    private var metadataSet = false
    private var lastMetaTitle: String? = null
    private var lastMetaArtist: String? = null
    private var lastMetaDurationMs = -1L
    private var lastMetaAlbumArt: Bitmap? = null

    /** Pushes the latest phone state into the session. A null [state] deactivates the session. */
    fun update(state: MusicState?, albumArt: Bitmap?) {
        // The phone publishes a valid state with every media field empty when no player is
        // active. Activating the session for it put a blank Svartifoss entry in the system's
        // media controls, so an error, or a stopped state with no track, deactivates it too.
        if (state == null || state.error || (state.title.isBlank() && !state.playing)) {
            session.isActive = false
            return
        }

        session.isActive = true

        val displayArtist = state.displayArtist()
        val durationMs = if (state.durationMs > 0) state.durationMs else -1L
        if (!metadataSet || state.title != lastMetaTitle || displayArtist != lastMetaArtist ||
                durationMs != lastMetaDurationMs || albumArt !== lastMetaAlbumArt) {
            metadataSet = true
            lastMetaTitle = state.title
            lastMetaArtist = displayArtist
            lastMetaDurationMs = durationMs
            lastMetaAlbumArt = albumArt

            session.setMetadata(
                    MediaMetadataCompat.Builder().apply {
                        putString(MediaMetadataCompat.METADATA_KEY_TITLE, state.title)
                        putString(MediaMetadataCompat.METADATA_KEY_ARTIST, displayArtist)
                        if (durationMs > 0) {
                            putLong(MediaMetadataCompat.METADATA_KEY_DURATION, durationMs)
                        }
                        if (albumArt != null) {
                            putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, albumArt)
                        }
                    }.build()
            )
        }

        var actions = PlaybackStateCompat.ACTION_PLAY or
                PlaybackStateCompat.ACTION_PAUSE or
                PlaybackStateCompat.ACTION_PLAY_PAUSE or
                PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS
        if (state.seekable) {
            actions = actions or PlaybackStateCompat.ACTION_SEEK_TO
        }

        session.setPlaybackState(
                PlaybackStateCompat.Builder()
                        .setActions(actions)
                        .setState(
                                if (state.playing) PlaybackStateCompat.STATE_PLAYING
                                else PlaybackStateCompat.STATE_PAUSED,
                                // Corrected for how stale the sample is, not passed through raw.
                                // This overload stamps the position as current *now*, so handing
                                // it the phone's untouched reading tells the system surfaces the
                                // track is a little behind where it really is.
                                //
                                // From the shared clock rather than re-derived here: this used to
                                // repeat the anchoring arithmetic by hand, which agreed with the
                                // player and the lyrics screen only by doing the same sums, and
                                // could not benefit from the periodic correction at all. Reading it
                                // means the Wear OS media controls, the Tile and the player all
                                // report one position.
                                phoneConnection.playbackClock.positionNowMs(),
                                state.playbackSpeed
                        )
                        .build()
        )

        volumeProvider.currentVolume = (state.volume * VOLUME_MAX).toInt().coerceIn(0, VOLUME_MAX)
    }

    fun release() {
        session.isActive = false
        session.release()
    }

    /**
     * Sends one transport command to the phone without letting a failed send escape.
     *
     * These arrive from the system - the Wear OS media controls, a Bluetooth headset's button -
     * with the app's own UI nowhere in sight, and [scope] is the service's. A send to a phone that
     * has just gone out of range fails with an ApiException (the node id is cached until the
     * connection notices), and uncaught here it crashed the whole watch process, taking the
     * ongoing-activity chip and this session with it. There is no screen to report the failure on,
     * so it is logged; the next state from the phone is what the surfaces show either way.
     */
    private fun forward(block: suspend () -> Unit) {
        scope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.w(e, "Media session command could not reach the phone")
            }
        }
    }
}
