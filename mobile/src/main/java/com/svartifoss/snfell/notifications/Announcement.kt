package com.svartifoss.snfell.notifications

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** One message from the developer, as the notifications window keeps it on this phone. */
data class Announcement(
        /** The message's own id, which is also what a tap on its system notification carries. */
        val id: String,
        val title: String,
        val body: String,
        val url: String? = null,
        val imageUrl: String? = null,
        val sentAt: Long,
        /** Seen in the window (or, for an in-app message, on screen). */
        val read: Boolean = false
)

/**
 * The rules of the announcement history: what gets in, what counts as the same announcement, how
 * many are kept and how they are written down. Pure, so all of it is pinned by JVM tests;
 * [AnnouncementStore] only holds the file.
 */
object AnnouncementHistory {
    /** The developer sends a few a year. This only stops the file from growing without end. */
    const val LIMIT = 50

    /**
     * What a message has to say, or null when it has nothing to show.
     *
     * [sentAt] is the server's clock and can be missing or, on a phone whose own clock is behind,
     * in the future; either way it falls back to [now], so a row is never dated wrong or sorted
     * above everything that follows it.
     */
    fun of(
            messageId: String?,
            title: String?,
            body: String?,
            url: String?,
            imageUrl: String?,
            sentAt: Long,
            now: Long,
            appName: String,
            read: Boolean = false
    ): Announcement? {
        val text = body?.trim().orEmpty()
        val heading = title?.trim().orEmpty()
        val picture = AnnouncementLink.picture(imageUrl)
        if (text.isEmpty() && heading.isEmpty() && picture == null) return null
        return Announcement(
                id = messageId?.takeIf { it.isNotBlank() } ?: "$sentAt:${(heading + text).hashCode()}",
                title = heading.ifEmpty { appName },
                body = text,
                url = AnnouncementLink.accepted(url),
                imageUrl = picture,
                sentAt = if (sentAt in 1..now) sentAt else now,
                read = read)
    }

    /**
     * [history] with [announcement] in it, newest first, or [history] itself when it is already
     * there. One message can come by more than once - Firebase delivers at least once, and the same
     * in-app message is shown again after a rotation - and the copy that is kept is the first one,
     * because it is the one that may already have been read.
     */
    fun add(history: List<Announcement>, announcement: Announcement): List<Announcement> {
        if (history.any { it.id == announcement.id }) return history
        return (history + announcement).sortedByDescending { it.sentAt }.take(LIMIT)
    }

    fun markAllRead(history: List<Announcement>): List<Announcement> =
            if (history.all { it.read }) history else history.map { it.copy(read = true) }

    fun hasUnread(history: List<Announcement>): Boolean = history.any { !it.read }

    fun encode(history: List<Announcement>): String = JSONArray().apply {
        history.forEach { entry ->
            put(JSONObject()
                    .put("id", entry.id)
                    .put("title", entry.title)
                    .put("body", entry.body)
                    .putOpt("url", entry.url)
                    .putOpt("image", entry.imageUrl)
                    .put("sentAt", entry.sentAt)
                    .put("read", entry.read))
        }
    }.toString()

    /** Skips an entry it cannot read instead of losing the rest with it. */
    fun decode(text: String?): List<Announcement> {
        if (text.isNullOrBlank()) return emptyList()
        val array = try {
            JSONArray(text)
        } catch (_: JSONException) {
            return emptyList()
        }
        return (0 until array.length()).mapNotNull { index ->
            val entry = array.optJSONObject(index) ?: return@mapNotNull null
            val id = entry.optString("id").ifEmpty { return@mapNotNull null }
            Announcement(
                    id = id,
                    title = entry.optString("title"),
                    body = entry.optString("body"),
                    url = AnnouncementLink.accepted(entry.optString("url")),
                    imageUrl = AnnouncementLink.picture(entry.optString("image")),
                    sentAt = entry.optLong("sentAt"),
                    read = entry.optBoolean("read"))
        }
    }
}

/** Which addresses an announcement may open or load. */
object AnnouncementLink {
    private val OPENABLE = Regex("^(https?|market)://\\S+$", RegexOption.IGNORE_CASE)
    private val PICTURE = Regex("^https://\\S+$", RegexOption.IGNORE_CASE)

    /** A web page or a Play listing. Anything else a message might name is not opened. */
    fun accepted(url: String?): String? = url?.trim()?.takeIf { OPENABLE.matches(it) }

    fun picture(url: String?): String? = url?.trim()?.takeIf { PICTURE.matches(it) }
}
