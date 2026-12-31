package com.svartifoss.snfell.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class AnnouncementHistoryTest {
    private val now = 1_800_000_000_000L

    private fun message(
            id: String? = "0:1%abc",
            title: String? = "New version",
            body: String? = "It is out.",
            url: String? = null,
            image: String? = null,
            sentAt: Long = now - 60_000L
    ) = AnnouncementHistory.of(id, title, body, url, image, sentAt, now, appName = "Svartifoss")

    private fun entry(id: String, sentAt: Long, read: Boolean = false) =
            Announcement(id, "Title $id", "Body $id", sentAt = sentAt, read = read)

    @Test
    fun `a push becomes an unread announcement`() {
        assertEquals(
                Announcement("0:1%abc", "New version", "It is out.", sentAt = now - 60_000L, read = false),
                message())
    }

    @Test
    fun `a message with nothing to show is not kept`() {
        assertNull(message(title = null, body = null))
        assertNull(message(title = "  ", body = "\n"))
        assertNull(message(title = null, body = null, image = "not an address"))
    }

    @Test
    fun `a picture alone is worth keeping`() {
        assertEquals("https://example.com/a.png",
                message(title = null, body = null, image = "https://example.com/a.png")?.imageUrl)
    }

    @Test
    fun `a message without a title is headed by the app's name`() {
        assertEquals("Svartifoss", message(title = " ")?.title)
    }

    @Test
    fun `a missing or future date becomes the moment it arrived`() {
        assertEquals(now, message(sentAt = 0L)?.sentAt)
        assertEquals(now, message(sentAt = now + 1L)?.sentAt)
        assertEquals(now, message(sentAt = now)?.sentAt)
    }

    @Test
    fun `without an id the same message is still recognized`() {
        assertEquals(message(id = null)?.id, message(id = " ")?.id)
        assertNotEquals(message(id = null)?.id, message(id = null, body = "Something else.")?.id)
    }

    /** Firebase delivers at least once, and a tap on the notification brings the message again. */
    @Test
    fun `the same message is kept once and stays read`() {
        val read = listOf(entry("a", 1, read = true))
        assertSame(read, AnnouncementHistory.add(read, entry("a", 2)))
    }

    @Test
    fun `the newest comes first in whatever order they arrive`() {
        val history = listOf(entry("b", 20), entry("c", 30), entry("a", 10))
                .fold(emptyList<Announcement>(), AnnouncementHistory::add)
        assertEquals(listOf("c", "b", "a"), history.map { it.id })
    }

    @Test
    fun `past the limit the oldest one leaves`() {
        val history = (1..AnnouncementHistory.LIMIT + 3L).map { entry("$it", it) }
                .fold(emptyList<Announcement>(), AnnouncementHistory::add)
        assertEquals(AnnouncementHistory.LIMIT, history.size)
        assertEquals("${AnnouncementHistory.LIMIT + 3}", history.first().id)
        assertEquals("4", history.last().id)
    }

    @Test
    fun `reading clears every mark and then changes nothing`() {
        val history = listOf(entry("b", 2), entry("a", 1, read = true))
        assertTrue(AnnouncementHistory.hasUnread(history))

        val read = AnnouncementHistory.markAllRead(history)
        assertFalse(AnnouncementHistory.hasUnread(read))
        assertEquals(history.map { it.id }, read.map { it.id })
        assertSame(read, AnnouncementHistory.markAllRead(read))
    }

    @Test
    fun `an empty history has nothing to read`() {
        assertFalse(AnnouncementHistory.hasUnread(emptyList()))
    }

    @Test
    fun `what is written down comes back the same`() {
        val history = listOf(
                Announcement("0:2%\"x\"", "Título — 日本語 🎵", "Two\nlines", "https://example.com/?a=1&b=2",
                        "https://example.com/a.png", now, read = true),
                entry("a", 1))
        assertEquals(history, AnnouncementHistory.decode(AnnouncementHistory.encode(history)))
    }

    @Test
    fun `a file that cannot be read is an empty history`() {
        listOf(null, "", "  ", "{}", "[", "not json").forEach {
            assertEquals("$it", emptyList<Announcement>(), AnnouncementHistory.decode(it))
        }
    }

    @Test
    fun `one bad entry does not take the others with it`() {
        val good = AnnouncementHistory.encode(listOf(entry("a", 1))).removeSurrounding("[", "]")
        assertEquals(listOf("a"), AnnouncementHistory.decode("[3, {\"title\":\"no id\"}, $good, null]").map { it.id })
    }

    @Test
    fun `only the web and the store are opened`() {
        assertEquals("https://example.com/a", AnnouncementLink.accepted(" https://example.com/a "))
        assertEquals("http://example.com", AnnouncementLink.accepted("http://example.com"))
        assertEquals("market://details?id=com.example", AnnouncementLink.accepted("market://details?id=com.example"))
        listOf(null, "", "example.com", "javascript:alert(1)", "intent://x#Intent;end", "file:///sdcard/a",
                "content://a/b", "https://", "https://a b").forEach {
            assertNull("$it", AnnouncementLink.accepted(it))
        }
    }

    @Test
    fun `pictures are only fetched over a secure connection`() {
        assertEquals("https://example.com/a.png", AnnouncementLink.picture("https://example.com/a.png"))
        assertNull(AnnouncementLink.picture("http://example.com/a.png"))
        assertNull(AnnouncementLink.picture("market://details?id=a"))
        assertNull(AnnouncementLink.picture(null))
    }
}
