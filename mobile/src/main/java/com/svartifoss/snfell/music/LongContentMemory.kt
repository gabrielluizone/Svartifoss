package com.svartifoss.snfell.music

import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.svartifoss.snfell.music.UnfinishedTracker.Address
import com.svartifoss.snfell.music.UnfinishedTracker.Subject

/**
 * What this phone remembers about long things: where they were left ([UnfinishedTracker]) and the
 * speed chosen for them ([SpeedMemory]).
 *
 * In a preferences file of its own, because the default one is what travels to the watch and into
 * backups. Main thread only.
 */
internal class LongContentMemory(private val context: Context) {
    private val stored = context.getSharedPreferences("long_content", Context.MODE_PRIVATE)
    private val handler = Handler(Looper.getMainLooper())

    private val tracker = UnfinishedTracker(
            UnfinishedItems.decode(stored.getString(KEY_ITEMS, null))) {
        stored.edit().putString(KEY_ITEMS, UnfinishedItems.encode(it)).apply()
    }

    private val speeds = SpeedMemory(SpeedMemory.decode(stored.getStringSet(KEY_SPEEDS, null))) {
        stored.edit().putStringSet(KEY_SPEEDS, SpeedMemory.encode(it)).apply()
    }

    private val check: Runnable = Runnable {
        tracker.check(SystemClock.elapsedRealtime(), System.currentTimeMillis())
        scheduleCheck()
    }

    /** The app last observed and what it was playing, for a speed chosen meanwhile. */
    private var observed: Pair<String, ContentKind>? = null

    val items: List<UnfinishedItem> get() = tracker.items

    /**
     * Takes in what the session the watch controls says now, null for everything when there is
     * none. Returns the speed to set on it, if any.
     */
    fun observe(
            controller: MediaController?,
            metadata: MediaMetadata?,
            kind: ContentKind,
            playback: PlaybackReading?
    ): Float? {
        tracker.observe(
                subjectOf(controller, metadata, kind, playback),
                SystemClock.elapsedRealtime(), System.currentTimeMillis())
        scheduleCheck()
        observed = controller?.let { it.packageName to kind }
        if (controller == null || playback == null) return null
        return speeds.speedFor(controller.packageName, kind, playback)
    }

    /** [speed] was chosen on the watch for what [packageName] is playing. */
    fun speedChosen(packageName: String, speed: Float) {
        observed?.takeIf { (app, _) -> app == packageName }
                ?.let { (app, kind) -> speeds.chosen(app, kind, speed) }
    }

    fun remove(id: String) = tracker.remove(id)

    fun failed(id: String) = tracker.failed(id)

    /** Notes where playback is and stops following it, until the next [observe]. */
    fun stopFollowing() {
        observe(null, null, ContentKind.MUSIC, null)
        handler.removeCallbacks(check)
    }

    private fun scheduleCheck() {
        handler.removeCallbacks(check)
        tracker.nextCheckInMs(SystemClock.elapsedRealtime())?.let { handler.postDelayed(check, it) }
    }

    private fun subjectOf(
            controller: MediaController?,
            metadata: MediaMetadata?,
            kind: ContentKind,
            playback: PlaybackReading?
    ): Subject? {
        if (controller == null || metadata == null || playback == null || playback.live) return null
        val app = controller.packageName
        val title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        if (title.isBlank() || !UnfinishedItems.isLong(app, kind, playback.durationMs)) return null
        return Subject(
                packageName = app,
                title = title,
                artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty(),
                playback = playback) { addressOf(controller, metadata, title) }
    }

    /** What the app calls what it is playing. Null when it says nothing and has no library to look
     *  the title up in either. */
    private fun addressOf(
            controller: MediaController,
            metadata: MediaMetadata,
            title: String
    ): Address? {
        val address = Address(
                mediaId = metadata.getString(MediaMetadata.METADATA_KEY_MEDIA_ID).orEmpty(),
                mediaUri = metadata.getString(MediaMetadata.METADATA_KEY_MEDIA_URI).orEmpty())
        if (address != Address()) return address
        val row = playingRowOf(controller)?.takeIf { it.title?.toString() == title }
        val hasLibrary = MediaBrowserSearch
                .findBrowserServices(context, controller.packageName).isNotEmpty()
        return Address(
                mediaId = row?.mediaId.orEmpty(),
                mediaUri = row?.mediaUri?.toString().orEmpty())
                .takeIf { it != Address() || hasLibrary }
    }

    private companion object {
        const val KEY_ITEMS = "unfinished"
        const val KEY_SPEEDS = "speeds"
    }
}
