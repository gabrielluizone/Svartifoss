package com.svartifoss.snfell.watch.communication

import android.content.Intent
import androidx.core.content.ContextCompat
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.WearableListenerService
import com.svartifoss.snfell.common.CommPaths
import timber.log.Timber

/**
 * Manifest-registered listener (filtered to the music-state DataItem path) that pokes the
 * glanceable surfaces - the album-art complication and the media Tile - whenever the phone
 * publishes new music state.
 *
 * It is the only one that asks. The surfaces read the stored DataItem, and this hears that very
 * item land, no matter what else is running. WatchMusicService also hears the message that
 * races the item, so it used to ask a moment too early, for every change a second time.
 *
 * It also revives WatchMusicService itself when state says music is playing but the service is
 * dead. The service owns the proxy MediaSession that makes recents/media-controls show the
 * current track; the phone only sends MESSAGE_START_SERVICE on a playback-*start* edge while its
 * own MusicService is inactive, so a watch service that died mid-playback (idle timeout after a
 * long pause, system kill, FGS start refusal) otherwise stayed dead - and the track name silently
 * vanished from recents - until the phone-side service also died and playback restarted.
 */
class MusicStateListenerService : WearableListenerService() {

    private companion object {
        /** Last state fingerprint a refresh was requested for. Held on the companion because the
         *  system creates and tears this listener down around delivery, so an instance field would
         *  reset between the very events it is meant to deduplicate. */
        @Volatile
        var lastDrawn: String? = null
    }

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        super.onDataChanged(dataEvents)

        if (dataEvents.any { it.dataItem.uri.path == CommPaths.DATA_RECENT_TRACKS }) {
            GlanceableSurfaces.requestRecentTracksTileUpdate(this)
        }

        val news = musicNewsIn(dataEvents.map {
            DeliveredItem(
                    path = it.dataItem.uri.path,
                    deleted = it.type == DataEvent.TYPE_DELETED,
                    data = it.dataItem.data,
                    coverId = it.dataItem.assets[CommPaths.ASSET_ALBUM_ART]?.id)
        }) ?: return

        // Tile requests go through TileUpdateRequests, which binds on the application context: this
        // service is destroyed as soon as onDataChanged returns, and the library requester that
        // used to be handed `this` crashed the app when it unbound later.
        val drawn = news.drawn()
        if (drawn != lastDrawn) {
            lastDrawn = drawn
            GlanceableSurfaces.requestUpdate(this)
        }
        GlanceableSurfaces.onMusicState(this, news.state)

        val latestState = news.state
        if (latestState?.playing == true && !latestState.error && !WatchMusicService.active) {
            // Same contract as IdleMessageListener: the service promotes itself to foreground, so
            // it must be started with startForegroundService(), and the start can still be
            // refused on API 31+ when the OS considers us fully backgrounded - swallow that
            // rather than crash; the next state change retries.
            try {
                ContextCompat.startForegroundService(
                        this, Intent(this, WatchMusicService::class.java))
            } catch (e: IllegalStateException) {
                Timber.w(e, "Could not revive WatchMusicService from background")
            }
        }
    }
}
