package com.svartifoss.snfell.music

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UnfinishedItemsTest {
    private val podcasts = "de.danoeh.antennapod"
    private val music = "com.example.music"

    private fun minutes(count: Int) = count * 60_000L

    private fun item(
            title: String,
            at: Long = minutes(20),
            of: Long = minutes(60),
            heardAt: Long = 1_000_000L,
            app: String = podcasts,
            mediaId: String = "id of $title"
    ) = UnfinishedItem(app, title, at, of, heardAtMs = heardAt, mediaId = mediaId)

    @Test
    fun `talks are long sooner than videos, and videos sooner than music`() {
        // Chapters are often a few minutes long, and the book is not.
        assertTrue(UnfinishedItems.isLong(podcasts, ContentKind.SPEECH, minutes(3)))
        assertFalse(UnfinishedItems.isLong(music, ContentKind.VIDEO, minutes(19)))
        assertTrue(UnfinishedItems.isLong(music, ContentKind.VIDEO, minutes(20)))
        assertFalse(UnfinishedItems.isLong(music, ContentKind.MUSIC, minutes(23)))
        assertTrue(UnfinishedItems.isLong(music, ContentKind.MUSIC, minutes(30)))
        assertFalse(UnfinishedItems.isLong(podcasts, ContentKind.SPEECH, 0L))
    }

    @Test
    fun `an app that can never be asked is not remembered`() {
        assertFalse(UnfinishedItems.isLong(
                "com.google.android.youtube", ContentKind.VIDEO, minutes(90)))
    }

    @Test
    fun `what was heard last comes first and appears once`() {
        val first = UnfinishedItems.afterHearing(emptyList(), item("A", heardAt = 1L))
        val second = UnfinishedItems.afterHearing(first, item("B", heardAt = 2L))
        val again = UnfinishedItems.afterHearing(second, item("A", at = minutes(30), heardAt = 3L))
        assertEquals(listOf("A", "B"), again.map { it.title })
        assertEquals(minutes(30), again.first().positionMs)
    }

    @Test
    fun `a book is one item however many chapters it is played through`() {
        // Voice publishes the book as the title, and the chapter as the artist.
        val third = UnfinishedItems.afterHearing(emptyList(), item("The book", at = minutes(12)))
        val fourth = UnfinishedItems.afterHearing(third, item("The book", at = minutes(3)))
        assertEquals(listOf(minutes(3)), fourth.map { it.positionMs })
    }

    @Test
    fun `an item that ended is forgotten, and so is one left during its last words`() {
        val known = listOf(item("A"), item("B"))
        assertEquals(listOf("B"), UnfinishedItems.afterHearing(
                known, item("A", at = minutes(60))).map { it.title })
        assertEquals(listOf("B"), UnfinishedItems.afterHearing(
                known, item("A", at = minutes(59))).map { it.title })
        // Two minutes of outro after three hours.
        assertEquals(listOf("B"), UnfinishedItems.afterHearing(
                known, item("A", at = minutes(178), of = minutes(180))).map { it.title })
        assertEquals(listOf("A", "B"), UnfinishedItems.afterHearing(
                known, item("A", at = minutes(57))).map { it.title })
    }

    @Test
    fun `a book is over where its player stops, not where a chapter ends`() {
        val book = item("The book", at = minutes(5), of = minutes(12)).copy(inParts = true)
        val known = listOf(book)
        fun heard(at: Long, playing: Boolean) = UnfinishedItems.afterHearing(
                // Whoever reads the next place need not know that it is a book.
                known, book.copy(positionMs = at, inParts = false), playing)

        assertEquals(minutes(12), heard(minutes(12), playing = true).single().positionMs)
        assertEquals(minutes(11) + 30_000L, heard(minutes(11) + 30_000L, playing = false).single().positionMs)
        assertTrue(heard(minutes(12), playing = false).isEmpty())
        // The first minute of the next chapter is not a book somebody only tried.
        assertEquals(20_000L, heard(20_000L, playing = false).single().positionMs)
        assertTrue(heard(20_000L, playing = false).single().inParts)
    }

    @Test
    fun `an item back at its beginning keeps the place it had`() {
        val known = listOf(item("A", at = minutes(40)))
        val restarted = UnfinishedItems.afterHearing(known, item("A", at = 20_000L))
        assertEquals(minutes(40), restarted.single().positionMs)
        val heardAgain = UnfinishedItems.afterHearing(known, item("A", at = minutes(2)))
        assertEquals(minutes(2), heardAgain.single().positionMs)
        assertTrue(UnfinishedItems.afterHearing(emptyList(), item("New", at = 20_000L)).isEmpty())
    }

    @Test
    fun `a reading without the app's own name for the item keeps the one known`() {
        val known = listOf(item("A", mediaId = "42"))
        val heard = item("A", at = minutes(25), mediaId = "")
        assertEquals("42", UnfinishedItems.afterHearing(known, heard).single().mediaId)
        assertEquals("43", UnfinishedItems.afterHearing(
                known, heard.copy(mediaId = "43")).single().mediaId)
    }

    @Test
    fun `hearing an item again clears the refusals before it`() {
        val refused = UnfinishedItems.afterFailure(listOf(item("A")), item("A").id)
        assertEquals(1, refused.single().failures)
        assertEquals(0, UnfinishedItems.afterHearing(
                refused, item("A", at = minutes(25))).single().failures)
    }

    @Test
    fun `an app that refuses twice in a row loses the item, not the others`() {
        val items = listOf(item("A"), item("B"))
        val once = UnfinishedItems.afterFailure(items, item("A").id)
        assertEquals(listOf("A", "B"), once.map { it.title })
        assertEquals(listOf("B"), UnfinishedItems.afterFailure(once, item("A").id).map { it.title })
    }

    @Test
    fun `only so many are kept, and nothing for longer than a month`() {
        var items = emptyList<UnfinishedItem>()
        for (index in 1..15) {
            items = UnfinishedItems.afterHearing(items, item("$index", heardAt = index.toLong()))
        }
        assertEquals(UnfinishedItems.MAX_KEPT, items.size)
        assertEquals("15", items.first().title)
        val later = UnfinishedItems.afterHearing(
                items, item("later", heardAt = UnfinishedItems.MAX_AGE_MS + 20L))
        assertEquals(listOf("later"), later.map { it.title })
    }

    @Test
    fun `the offer is short, newest first, and leaves out what is open or cannot be asked for`() {
        val items = listOf(
                item("old", heardAt = 10L), item("open", heardAt = 60L), item("newest", heardAt = 50L),
                item("mute", heardAt = 45L, mediaId = ""), item("second", heardAt = 40L),
                item("third", heardAt = 30L), item("fourth", heardAt = 20L))
        fun offered(nowMs: Long) = UnfinishedItems.offered(items, nowMs,
                isOpen = { it.title == "open" }, canBeAsked = { it.mediaId.isNotEmpty() })
        assertEquals(listOf("newest", "second", "third"), offered(100L).map { it.title })
        assertTrue(offered(UnfinishedItems.MAX_AGE_MS + 100L).isEmpty())
    }

    @Test
    fun `the player's own place wins, unless it started from the beginning`() {
        val mix = item("Mix", at = minutes(40), app = music)
        fun placeAfter(startedAt: Long) = UnfinishedItems.placeToGoTo(mix, startedAt, mix.durationMs)
        assertEquals(minutes(40) - 10_000L, placeAfter(1_500L))
        assertNull("a player going back a little after a pause", placeAfter(minutes(40) - 20_000L))
        assertNull("heard further on the phone alone", placeAfter(minutes(55)))
        assertNull("or heard again there from the top", placeAfter(minutes(5)))
    }

    @Test
    fun `a place in one chapter is not used in another`() {
        val book = item("The book", at = minutes(14), of = minutes(15), app = music).copy(inParts = true)
        assertNull(UnfinishedItems.placeToGoTo(book, 1_000L, minutes(22)))
        assertEquals(minutes(14) - 10_000L, UnfinishedItems.placeToGoTo(book, 1_000L, minutes(15)))
        // A player of audiobooks may have gone on to the next chapter without this app seeing it.
        val chapter = item("The book", at = minutes(14), of = minutes(15), app = podcasts)
        assertNull(UnfinishedItems.placeToGoTo(chapter, 1_000L, minutes(22)))
        // Nothing to go back to: the chapter had only begun.
        assertNull(UnfinishedItems.placeToGoTo(book.copy(positionMs = 8_000L), 1_000L, minutes(15)))
    }

    @Test
    fun `what is left is told in minutes begun, and not for a book`() {
        assertEquals(40, UnfinishedItems.minutesLeft(item("A")))
        assertEquals(40, UnfinishedItems.minutesLeft(item("A", at = minutes(20) + 1L)))
        assertNull(UnfinishedItems.minutesLeft(item("The book").copy(inParts = true)))
    }

    @Test
    fun `items survive being written down, and a damaged entry only loses itself`() {
        val items = listOf(
                item("A \"quoted\" | title").copy(
                        speed = 1.5f, failures = 1, mediaUri = "https://a/b?c=d", artist = "Somebody"),
                item("B", at = 0L, mediaId = "").copy(inParts = true))
        assertEquals(items, UnfinishedItems.decode(UnfinishedItems.encode(items)))
        assertTrue(UnfinishedItems.decode(null).isEmpty())
        assertTrue(UnfinishedItems.decode("not json").isEmpty())
        val damaged = UnfinishedItems.encode(items).replaceFirst("\"app\"", "\"other\"")
        assertEquals(listOf("B"), UnfinishedItems.decode(damaged).map { it.title })
    }

    @Test
    fun `a title is compared the way people read it`() {
        assertTrue(UnfinishedItems.isTitleOf(item("Episode 12"), " episode 12 "))
        assertFalse(UnfinishedItems.isTitleOf(item("Episode 12"), "Episode 120"))
        assertFalse(UnfinishedItems.isTitleOf(item("Episode 12"), null))
    }
}
