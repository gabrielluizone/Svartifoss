package com.svartifoss.snfell.music

/**
 * Follows what plays and keeps [items] up to date with where long things were left.
 *
 * Players publish when something happens, which for an hour of a podcast can be twice, so the place
 * is worked out from the last reading and the time since. It is noted when the item pauses or gives
 * way to another one, and once a minute in between, because a phone can end this process without a
 * word.
 *
 * Told the time instead of asking for it, and free of Android, so `UnfinishedTrackerTest` can run an
 * hour of it. Main thread only.
 */
internal class UnfinishedTracker(
        initial: List<UnfinishedItem>,
        private val save: (List<UnfinishedItem>) -> Unit
) {
    /**
     * Something long as its session describes it at one moment.
     *
     * [address] is asked for once, when the item is first noted, since reading it can mean fetching
     * the player's whole queue. Null when the app could never be asked for this again, and then it
     * is not remembered.
     */
    class Subject(
            val packageName: String,
            val title: String,
            val artist: String,
            val playback: PlaybackReading,
            val address: () -> Address?
    )

    /** What the app calls the item - see [UnfinishedItem.mediaId]. */
    data class Address(val mediaId: String = "", val mediaUri: String = "")

    var items: List<UnfinishedItem> = initial
        private set

    private var followed: Followed? = null

    /** Takes in a reading of the session the watch controls, or null when nothing long is on it. */
    fun observe(subject: Subject?, nowRealtimeMs: Long, nowMs: Long) {
        followed?.let { before ->
            if (subject == null || !before.isAbout(subject)) {
                // Paused, its place was noted then, and that is when it was last heard.
                if (before.reading.playing || !before.noted) note(before, nowRealtimeMs, nowMs)
                followed = null
            }
        }
        if (subject == null) return

        val current = followed ?: Followed(subject, nowRealtimeMs).also { followed = it }
        val was = current.reading.positionAt(nowRealtimeMs)
        val isAt = subject.playback.positionAt(nowRealtimeMs)
        if (subject.artist != current.artist && isAt < was - CHAPTER_CHANGE_MS) {
            // The next chapter, under the title of the book: nothing was left, and nothing is over.
            current.inParts = true
        } else if (isAt < UnfinishedItems.MIN_HEARD_MS && was >= UnfinishedItems.MIN_HEARD_MS) {
            // The players that publish a new track's position before its title show the old one as
            // starting over, and this is the last moment its place is known.
            note(current, nowRealtimeMs, nowMs)
        }

        val paused = current.reading.playing && !subject.playback.playing
        current.take(subject)
        if (paused || nowRealtimeMs >= current.nextNoteAtMs) note(current, nowRealtimeMs, nowMs)
    }

    /** Notes the place when it is due. For the timer that runs while nothing is published. */
    fun check(nowRealtimeMs: Long, nowMs: Long) {
        val current = followed ?: return
        if (nowRealtimeMs >= current.nextNoteAtMs) note(current, nowRealtimeMs, nowMs)
    }

    /** How long until [check] has something to do, or null while nothing long plays. */
    fun nextCheckInMs(nowRealtimeMs: Long): Long? = followed
            ?.takeIf { it.reading.playing || !it.noted }
            ?.let { (it.nextNoteAtMs - nowRealtimeMs).coerceAtLeast(0L) }

    fun remove(id: String) = change(items.filter { it.id != id })

    fun failed(id: String) = change(UnfinishedItems.afterFailure(items, id))

    private fun note(what: Followed, nowRealtimeMs: Long, nowMs: Long) {
        // Seen in passing: a skip through a list, or a title that arrived before its own position.
        if (nowRealtimeMs - what.sinceMs < MIN_FOLLOWED_MS) return
        what.noted = true
        what.nextNoteAtMs = nowRealtimeMs + NOTE_EVERY_MS
        val address = what.address ?: return
        val reading = what.reading
        change(UnfinishedItems.afterHearing(items, UnfinishedItem(
                packageName = what.packageName,
                title = what.title,
                artist = what.artist,
                positionMs = reading.positionAt(nowRealtimeMs).coerceIn(0L, reading.durationMs),
                durationMs = reading.durationMs,
                speed = what.speed,
                heardAtMs = nowMs,
                mediaId = address.mediaId,
                mediaUri = address.mediaUri,
                inParts = what.inParts), playing = reading.playing))
    }

    private fun change(updated: List<UnfinishedItem>) {
        if (updated == items) return
        items = updated
        save(updated)
    }

    private class Followed(subject: Subject, val sinceMs: Long) {
        val packageName = subject.packageName
        val title = subject.title
        var artist = subject.artist
            private set
        var reading = subject.playback
            private set
        private var readAddress = lazyAddress(subject)
        val address: Address? get() = readAddress.value

        /** The last one it played at: a paused player reports none, or zero. */
        var speed = 1f
            private set
        var inParts = false
        var noted = false
        var nextNoteAtMs = sinceMs + MIN_FOLLOWED_MS

        init {
            take(subject)
        }

        fun take(subject: Subject) {
            // Another chapter has a name of its own.
            if (subject.artist != artist) readAddress = lazyAddress(subject)
            artist = subject.artist
            reading = subject.playback
            if (reading.playing && reading.speed > 0f) speed = reading.speed
        }

        fun isAbout(subject: Subject): Boolean =
                packageName == subject.packageName && title == subject.title

        private fun lazyAddress(subject: Subject): Lazy<Address?> =
                lazy(LazyThreadSafetyMode.NONE, subject.address)
    }

    companion object {
        const val MIN_FOLLOWED_MS = 10_000L
        const val NOTE_EVERY_MS = 60_000L

        /** An artist that only arrives after the title does not move the position. */
        private const val CHAPTER_CHANGE_MS = 1_000L
    }
}
