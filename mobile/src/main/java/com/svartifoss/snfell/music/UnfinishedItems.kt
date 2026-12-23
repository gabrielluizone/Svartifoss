package com.svartifoss.snfell.music

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import kotlin.math.abs

/** Something long that was left before its end, and what its app needs to be asked for it again. */
internal data class UnfinishedItem(
        val packageName: String,
        val title: String,
        val positionMs: Long,
        val durationMs: Long,
        val artist: String = "",
        /** The speed it was heard at. */
        val speed: Float = 1f,
        /** The phone's clock when it was last heard. */
        val heardAtMs: Long = 0L,
        /** What the app itself calls it, from its session or its queue. Empty when it does not say. */
        val mediaId: String = "",
        val mediaUri: String = "",
        /** A book whose chapters play one after another under its title. The place and the length
         *  are those of the chapter. */
        val inParts: Boolean = false,
        /** Times in a row that its app was asked for it and did not play it. */
        val failures: Int = 0
) {
    /**
     * What tells one item from another. Not the artist: an audiobook player can publish the book as
     * the title and the chapter as the artist (Voice does), and what people go on with is the book.
     */
    val id: String get() = "$packageName|$title"

    val leftMs: Long get() = (durationMs - positionMs).coerceAtLeast(0L)
}

/**
 * Which long things are remembered, for how long, and which of them the watch offers to go on with.
 *
 * Podcast and audiobook players remember the place themselves, and theirs is better: it also knows
 * what was heard without this app. What is missing on the wrist is a way back to an item whose
 * player has been closed since, and, for mixes and long videos, the place as well.
 *
 * Pure, pinned by `UnfinishedItemsTest`.
 */
internal object UnfinishedItems {
    const val LONG_VIDEO_MS = 20 * 60_000L

    /** Songs of twenty minutes exist, and are skipped like any other. Above this it is a set or a
     *  mix. */
    const val LONG_MUSIC_MS = 30 * 60_000L

    /** An item stopped before this was only tried. */
    const val MIN_HEARD_MS = 2 * 60_000L

    const val MAX_AGE_MS = 30L * 24 * 60 * 60_000L
    const val MAX_KEPT = 10

    /** The list is for switching players, and this is the part below them. */
    const val MAX_OFFERED = 3

    /** A player that starts an item within this much of its beginning did not find the place. */
    private const val STARTED_OVER_MS = 30_000L

    /** Going on a little earlier gives back the sentence that was cut. */
    private const val GO_BACK_MS = 10_000L

    /** Two lengths further apart than this belong to two chapters. */
    private const val SAME_LENGTH_MS = 2_000L

    private const val MAX_FAILURES = 2

    /**
     * Apps that name nothing of what they play and answer no request for it, so an item of theirs
     * could never be started from here. YouTube publishes a title and a channel, and its library is
     * empty to everybody.
     */
    private val CANNOT_BE_ASKED = setOf("com.google.android.youtube")

    /** Speech of any length counts: what makes it worth going on with is what was heard of it. */
    fun isLong(packageName: String, kind: ContentKind, durationMs: Long): Boolean =
            packageName !in CANNOT_BE_ASKED && durationMs > 0L && when (kind) {
                ContentKind.SPEECH -> true
                ContentKind.VIDEO -> durationMs >= LONG_VIDEO_MS
                ContentKind.MUSIC -> durationMs >= LONG_MUSIC_MS
            }

    /**
     * [items] once [heard] has been listened to up to its position, and goes on or not ([playing]).
     *
     * An item back at its beginning keeps the place it had: somebody who opens it again and starts
     * from the top by accident has not lost it until they have listened for a while.
     */
    fun afterHearing(
            items: List<UnfinishedItem>,
            heard: UnfinishedItem,
            playing: Boolean = false
    ): List<UnfinishedItem> {
        val known = items.firstOrNull { it.id == heard.id }
        val others = items.filter {
            it.id != heard.id && heard.heardAtMs - it.heardAtMs < MAX_AGE_MS
        }
        var item = heard.copy(inParts = heard.inParts || known?.inParts == true)
        if (known != null && item.mediaId.isEmpty() && item.mediaUri.isEmpty()) {
            item = item.copy(mediaId = known.mediaId, mediaUri = known.mediaUri)
        }
        // The first minutes of a chapter are not the first minutes of the book.
        if (!item.inParts && item.positionMs < MIN_HEARD_MS) return listOfNotNull(known) + others
        if (isOver(item, playing)) return others
        return (listOf(item) + others).take(MAX_KEPT)
    }

    /**
     * People leave during the closing words, which are longer in something longer. A chapter that
     * ends is followed by the next one, so a book is over only where its player stops at the end.
     */
    private fun isOver(item: UnfinishedItem, playing: Boolean): Boolean = if (item.inParts) {
        !playing && item.leftMs < SAME_LENGTH_MS
    } else {
        item.leftMs <= maxOf(60_000L, item.durationMs / 50)
    }

    /**
     * What to offer, the last heard first. [isOpen] is for what an open player holds, which the
     * list already shows as a player.
     */
    fun offered(
            items: List<UnfinishedItem>,
            nowMs: Long,
            isOpen: (UnfinishedItem) -> Boolean,
            canBeAsked: (UnfinishedItem) -> Boolean
    ): List<UnfinishedItem> = items.asSequence()
            .filter { nowMs - it.heardAtMs < MAX_AGE_MS && !isOpen(it) }
            .sortedByDescending { it.heardAtMs }
            .filter(canBeAsked)
            .take(MAX_OFFERED)
            .toList()

    /** [items] after its app was asked for the item with this id and did not play it. The first time
     *  may be a phone without a connection. */
    fun afterFailure(items: List<UnfinishedItem>, id: String): List<UnfinishedItem> = items.mapNotNull {
        when {
            it.id != id -> it
            it.failures + 1 >= MAX_FAILURES -> null
            else -> it.copy(failures = it.failures + 1)
        }
    }

    /**
     * Where to move [item] once its player has started it at [startedAtMs], or null to leave it
     * there: it went on from a place of its own, or with another chapter of the book.
     */
    fun placeToGoTo(item: UnfinishedItem, startedAtMs: Long, durationMs: Long): Long? {
        val mayBeAChapter = item.inParts || ContentKind.isSpeechApp(item.packageName)
        if (mayBeAChapter && abs(durationMs - item.durationMs) > SAME_LENGTH_MS) return null
        if (startedAtMs >= STARTED_OVER_MS) return null
        return (item.positionMs - GO_BACK_MS).takeIf { it > startedAtMs }
    }

    /** Whether a title read from a player is this item's. */
    fun isTitleOf(item: UnfinishedItem, title: String?): Boolean =
            title != null && title.trim().equals(item.title.trim(), ignoreCase = true)

    /** What is left to hear, in minutes begun. Null for a book, whose length nobody published. */
    fun minutesLeft(item: UnfinishedItem): Int? =
            if (item.inParts) null else ((item.leftMs + 59_999L) / 60_000L).toInt()

    fun encode(items: List<UnfinishedItem>): String = JSONArray(items.map {
        JSONObject()
                .put("app", it.packageName)
                .put("title", it.title)
                .put("artist", it.artist)
                .put("position", it.positionMs)
                .put("duration", it.durationMs)
                .put("speed", it.speed.toDouble())
                .put("heardAt", it.heardAtMs)
                .put("mediaId", it.mediaId)
                .put("mediaUri", it.mediaUri)
                .put("inParts", it.inParts)
                .put("failures", it.failures)
    }).toString()

    /** Tolerant: an entry it cannot read is one that was never saved. */
    fun decode(text: String?): List<UnfinishedItem> {
        if (text.isNullOrBlank()) return emptyList()
        val array = try {
            JSONArray(text)
        } catch (_: JSONException) {
            return emptyList()
        }
        return (0 until array.length()).mapNotNull { index ->
            val entry = array.optJSONObject(index) ?: return@mapNotNull null
            val item = UnfinishedItem(
                    packageName = entry.optString("app"),
                    title = entry.optString("title"),
                    artist = entry.optString("artist"),
                    positionMs = entry.optLong("position", -1L),
                    durationMs = entry.optLong("duration"),
                    speed = entry.optDouble("speed", 1.0).toFloat(),
                    heardAtMs = entry.optLong("heardAt"),
                    mediaId = entry.optString("mediaId"),
                    mediaUri = entry.optString("mediaUri"),
                    inParts = entry.optBoolean("inParts"),
                    failures = entry.optInt("failures"))
            item.takeIf {
                it.packageName.isNotBlank() && it.title.isNotBlank() && it.positionMs >= 0L &&
                        it.durationMs > it.positionMs
            }
        }
    }
}
