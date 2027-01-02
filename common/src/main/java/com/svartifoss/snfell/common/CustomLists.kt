package com.svartifoss.snfell.common

object CustomLists {
    /** Queue insertion values carried by [CustomListItemAction.queuePosition]. */
    const val QUEUE_NEXT = 1
    const val QUEUE_AT_END = 2

    /** Entry ids are encoded by [QueueEntry] - see MusicService.onCustomMenuItemPresed for why a
     *  queue tap needs more than the position id most players accept. */
    const val PLAYLIST = "Playlist"

    /**
     * Fallback shown instead of [PLAYLIST] when the playing app doesn't expose its queue
     * (a common restriction on Android 10+ for many apps) - a locally tracked list of
     * recently played tracks rather than the live upcoming queue.
     */
    const val HISTORY = "History"

    /** Results of a [com.svartifoss.snfell.actions.SearchAction] library search. Selecting
     *  an entry plays it via `playFromMediaId` instead of `skipToQueueItem` - see
     *  MusicService.onCustomMenuItemPresed. */
    const val SEARCH_RESULTS = "SearchResults"

    /** User-defined streaming shortcuts (name + deep link) configured in the phone app. The entry
     *  id is either the launch link or `targetPackage|link` when the phone knows which installed
     *  app should receive a visible fallback; selecting it still runs the phone playback ladder
     *  before the watch opens anything. */
    const val PLAYLIST_SHORTCUTS = "PlaylistShortcuts"

    /** Recently searched queries, newest first (see SearchHistoryStorage). The entry id IS the
     *  original query text; selecting one re-runs that search, and the watch can delete
     *  individual entries (see CommPaths.MESSAGE_DELETE_CUSTOM_LIST_ITEM). */
    const val SEARCH_HISTORY = "SearchHistory"

    /**
     * One page of the playing app's browsable library (the MediaBrowserService tree Android Auto
     * uses). Entry ids are encoded by [LibraryEntry] because the *watch* has to know whether a row
     * opens a folder or starts playback: selecting a folder must leave the menu open so the next
     * page can swap in, while selecting a track closes it.
     */
    const val LIBRARY = "Library"

    /** The players open on the phone. The entry id is opaque to the watch; selecting one makes it
     *  the player the watch controls, without starting or pausing anything. Below them can be
     *  things left before their end (see [UnfinishedEntry]), which selecting does start. */
    const val OPEN_PLAYERS = "OpenPlayers"

    /** Where the phone's sound can go. Asked for only while `MusicState.audioOutputList` is set;
     *  `MusicState.audioOutputs` says whether a pick moves it. */
    const val AUDIO_OUTPUTS = "AudioOutputs"

    const val SPECIAL_ITEM_ERROR = "ErrorItem"

    /**
     * Whether a list is the playback queue or what stands in for it. Those have a screen of their
     * own and the phone publishes them unasked on every track change, so no other screen may take
     * one for the list it is waiting for.
     */
    fun isPlaybackQueue(listId: String): Boolean = listId == PLAYLIST || listId == HISTORY
}

/**
 * Encoding for [CustomLists.LIBRARY] entry ids, shared so the phone and the watch cannot disagree
 * about what a row does.
 *
 * A prefix rather than a new protobuf field: the id is already an opaque token the watch round-trips
 * untouched, and the same `<kind>|<payload>` shape is what action `remoteUri` values use. The media
 * id itself may contain further `|` characters, so decoding splits once and only once.
 */
object LibraryEntry {
    private const val BROWSABLE_PREFIX = "b|"
    private const val PLAYABLE_PREFIX = "p|"

    /** Row that goes back up one level. Carries no media id. */
    const val UP = "^up"

    fun browsable(mediaId: String): String = BROWSABLE_PREFIX + mediaId

    fun playable(mediaId: String): String = PLAYABLE_PREFIX + mediaId

    /** Whether selecting this row opens another page rather than starting playback. */
    fun isBrowsable(entryId: String): Boolean =
            entryId == UP || entryId.startsWith(BROWSABLE_PREFIX)

    /**
     * The underlying media id, or null for [UP] and for anything not produced by this object -
     * an unrecognised id must never be handed to the media browser as if it were a real node.
     */
    fun mediaId(entryId: String): String? = when {
        entryId.startsWith(BROWSABLE_PREFIX) -> entryId.removePrefix(BROWSABLE_PREFIX)
        entryId.startsWith(PLAYABLE_PREFIX) -> entryId.removePrefix(PLAYABLE_PREFIX)
        else -> null
    }
}

/**
 * Encoding for the entries of [CustomLists.OPEN_PLAYERS] that are not open players but something
 * long that was left before its end. The watch has to tell them apart: these can be taken off the
 * list there, and a player cannot.
 */
object UnfinishedEntry {
    /** No package name looks like this, and those start the ids of the players. */
    private const val PREFIX = "unfinished|"

    fun encode(id: String): String = PREFIX + id

    /** What the phone calls the item, or null for an entry that is a player. */
    fun id(entryId: String): String? =
            if (entryId.startsWith(PREFIX)) entryId.removePrefix(PREFIX) else null
}

/**
 * Encoding for [CustomLists.PLAYLIST] entry ids: the queue position id every player accepts via
 * `skipToQueueItem` *when it implements that action at all*, paired with the item's own media id
 * for the one player known not to (Retro Music, on neither of its two sessions - see
 * docs/player-integration-notes.md). Not implementing skip-to-queue-item is not the same as
 * publishing no queue: Retro Music's browser session still hands out real, playable queue items,
 * it just never answers that specific transport command, so the tap needs a second way to reach
 * the same track.
 *
 * `<queueId>|<mediaId>`, split once on the first `|` since the media id itself may contain further
 * `|` characters - the same shape and reasoning as [LibraryEntry]. [mediaId] is empty exactly when
 * the queue item never had one, which some sessions omit.
 */
object QueueEntry {
    fun encode(queueId: Long, mediaId: String?): String = "$queueId|${mediaId.orEmpty()}"

    /** [CustomLists.SPECIAL_ITEM_ERROR]-shaped or otherwise malformed ids decode to
     *  `android.media.session.MediaSession.QueueItem.UNKNOWN_ID`, never a real position - callers
     *  must not act on that value as if it were one. */
    fun queueId(entryId: String): Long = entryId.substringBefore('|').toLongOrNull() ?: -1L

    fun mediaId(entryId: String): String? =
            entryId.substringAfter('|', "").takeIf { it.isNotEmpty() }
}

/**
 * How much of a long playback queue the watch asks for at a time.
 *
 * Shared rather than a phone-side detail because both ends need the same numbers: the watch sizes
 * its "load more" step by them, the phone truncates by them, and a disagreement shows up as a
 * "Load more" row that fetches nothing or one that never appears.
 *
 * The queue is paged at all because every entry carries its own thumbnail asset across Bluetooth -
 * sending a 200-track queue eagerly is a long wait for a list most people never scroll to the end
 * of. Requests are cumulative (each asks for a larger [window], replacing the previous list)
 * rather than incremental, because the phone publishes the queue as one DataItem it replaces
 * wholesale.
 */
object QueuePaging {
    /** Entries in the first page, and the step each "load more" adds. */
    const val PAGE_SIZE = 20

    /** Ceiling on one request, so a pathological queue cannot be paged into a payload large enough
     *  to fail the transfer. Reached only by someone repeatedly asking for more. */
    const val MAX_ENTRIES = 200

    /** The size of the next request after [loaded] entries, clamped to [MAX_ENTRIES]. */
    fun nextLimit(loaded: Int): Int = (loaded + PAGE_SIZE).coerceAtMost(MAX_ENTRIES)

    /**
     * Already-played entries kept above the playing one in a [window].
     *
     * Enough to step back a few tracks from the queue screen and for the faces that draw the
     * neighbouring covers (Carousel, Ribbon, the predicted "previous" skip) - and no more, because
     * every entry is a thumbnail that crosses Bluetooth and is decoded on the watch each time the
     * queue is published.
     */
    const val ENTRIES_BEFORE_ACTIVE = 5

    /**
     * One published slice of a queue: [start] until [endExclusive], plus the [totalEntryCount] to
     * report alongside it.
     *
     * [totalEntryCount] counts from [start], not from the head of the queue, and that is what keeps
     * the wire format unchanged: a watch decides whether "load more" can fetch anything by comparing
     * how many rows it holds against that total, and asks for the next page by growing the size it
     * requests. Measured from the window's own start, both keep working for a watch that has never
     * heard of windows, while the rows it holds simply stop being the head of the queue.
     */
    data class Window(val start: Int, val endExclusive: Int, val totalEntryCount: Int) {
        val size: Int get() = endExclusive - start
    }

    /**
     * The part of a [queueSize]-entry queue to publish for a request of [requestedLimit] rows while
     * the entry at [activeIndex] plays (-1 when it cannot be located).
     *
     * It used to be a *prefix* stretched to reach a page past the playing entry, capped at
     * [MAX_ENTRIES]. Deep in a long playlist that meant every publication carried up to two hundred
     * covers of tracks already played - on every track change - and past the two hundredth track
     * the playing one was not in the payload at all. A window starts [ENTRIES_BEFORE_ACTIVE] above
     * the playing entry instead, so what is sent is always the playing track and what follows it.
     *
     * The first page still reaches [PAGE_SIZE] entries past the playing one, a larger request grows
     * the window downwards from the same start (which is what "load more" asks for), and the ceiling
     * still caps a single publication. An unlocatable playing entry falls back to the head of the
     * queue, exactly as the prefix did.
     */
    fun window(requestedLimit: Int, activeIndex: Int, queueSize: Int): Window {
        if (queueSize <= 0) return Window(0, 0, 0)
        val requested = requestedLimit.coerceIn(1, MAX_ENTRIES)
        val active = activeIndex.takeIf { it in 0 until queueSize }
        val start = if (active == null) 0 else (active - ENTRIES_BEFORE_ACTIVE).coerceAtLeast(0)
        // Rows needed from the start to reach a full page past the playing entry.
        val throughUpcoming = if (active == null) 0 else active + 1 + PAGE_SIZE - start
        val count = maxOf(requested, throughUpcoming).coerceAtMost(MAX_ENTRIES)
        return Window(
                start = start,
                endExclusive = minOf(queueSize, start + count),
                totalEntryCount = minOf(queueSize - start, MAX_ENTRIES))
    }
}

/**
 * The playing entry's place in the whole queue - what the watch's queue header writes as
 * "Track 3 of 47" - when the phone named one.
 *
 * Only ever built from what the phone measured (`CustomList.activeEntryPosition`/`queueSize`):
 * the watch holds a slice of the queue that starts a few entries above the playing one, so a
 * position counted from the rows it received would be off by however many were left out.
 */
data class QueuePosition(val position: Int, val size: Int) {
    companion object {
        /** Null unless [position] is a real place, from 1, in a queue of [size]; 0 is "not said". */
        fun of(position: Int, size: Int): QueuePosition? =
                if (size > 0 && position in 1..size) QueuePosition(position, size) else null
    }
}
