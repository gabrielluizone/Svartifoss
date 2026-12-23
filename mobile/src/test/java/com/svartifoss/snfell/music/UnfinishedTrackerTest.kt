package com.svartifoss.snfell.music

import com.svartifoss.snfell.music.UnfinishedTracker.Address
import com.svartifoss.snfell.music.UnfinishedTracker.Subject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UnfinishedTrackerTest {
    private val app = "com.example.player"
    private var saves = 0
    private var addressReads = 0
    private val tracker = UnfinishedTracker(emptyList()) { saves++ }

    /** The two clocks of the tests run together, the wall one far ahead. */
    private val wall = 1_700_000_000_000L

    private fun minutes(count: Int) = count * 60_000L

    private fun subject(
            title: String,
            position: Long,
            at: Long,
            playing: Boolean = true,
            speed: Float = 1f,
            duration: Long = minutes(60),
            artist: String = "somebody"
    ) = Subject(app, title, artist, PlaybackReading(
            trackKey = "$artist|$title", positionMs = position, durationMs = duration,
            playing = playing, speed = speed, atRealtimeMs = at)) {
        addressReads++
        address("$title by $artist")
    }

    /** What the player answers when it is asked how it calls an item. */
    private var address: (String) -> Address? = { Address(mediaId = "id of $it") }

    private fun observe(subject: Subject?, at: Long) = tracker.observe(subject, at, wall + at)

    /** Runs the timer the service runs, until [until]. */
    private fun runTimer(from: Long, until: Long) {
        var now = from
        while (true) {
            now += tracker.nextCheckInMs(now) ?: return
            if (now > until) return
            tracker.check(now, wall + now)
        }
    }

    private fun place(title: String) = tracker.items.firstOrNull { it.title == title }?.positionMs

    @Test
    fun `an hour nothing is published about is still followed`() {
        observe(subject("A", position = 0L, at = 0L), 0L)
        runTimer(0L, minutes(30))
        val noted = place("A")!!
        assertTrue("$noted", noted in minutes(29)..minutes(30))
        assertEquals("id of A by somebody", tracker.items.single().mediaId)
        assertEquals("the queue is read once", 1, addressReads)
    }

    @Test
    fun `a pause notes the exact place and the timer then rests`() {
        observe(subject("A", position = 0L, at = 0L), 0L)
        runTimer(0L, minutes(10))
        val pausedAt = minutes(10) + 20_000L
        observe(subject("A", position = pausedAt, at = pausedAt, playing = false, speed = 0f), pausedAt)
        assertEquals(pausedAt, place("A"))
        assertEquals(wall + pausedAt, tracker.items.single().heardAtMs)
        assertNull(tracker.nextCheckInMs(pausedAt))
    }

    @Test
    fun `closing the player hours after the pause changes nothing`() {
        observe(subject("A", position = minutes(20), at = 0L), 0L)
        runTimer(0L, minutes(1))
        observe(subject("A", minutes(21), at = minutes(1), playing = false), minutes(1))
        observe(null, minutes(300))
        assertEquals(minutes(21), place("A"))
        assertEquals(wall + minutes(1), tracker.items.single().heardAtMs)
    }

    @Test
    fun `leaving for something else notes where playback had got to by then`() {
        observe(subject("A", position = minutes(20), at = 0L), 0L)
        runTimer(0L, 70_000L)
        observe(subject("B", position = 0L, at = 100_000L), 100_000L)
        assertEquals(minutes(20) + 100_000L, place("A"))
        assertNull("B has only begun", place("B"))
    }

    @Test
    fun `speed counts in the place, and outlives the pause`() {
        observe(subject("A", position = 0L, at = 0L, speed = 1.5f), 0L)
        runTimer(0L, minutes(10))
        observe(subject("A", minutes(15), at = minutes(10), playing = false, speed = 0f), minutes(10))
        assertEquals(minutes(15), place("A"))
        assertEquals(1.5f, tracker.items.single().speed)
    }

    @Test
    fun `something seen in passing is not remembered`() {
        observe(subject("A", position = minutes(20), at = 0L), 0L)
        observe(subject("B", position = minutes(20), at = 5_000L), 5_000L)
        observe(null, 9_000L)
        assertTrue(tracker.items.isEmpty())
        assertEquals(0, saves)
    }

    @Test
    fun `one that was already paused is remembered once it has been there a moment`() {
        observe(subject("A", position = minutes(40), at = 0L, playing = false), 0L)
        runTimer(0L, minutes(5))
        assertEquals(minutes(40), place("A"))
        assertEquals("and only once", 1, saves)
    }

    @Test
    fun `the end of an item takes it off the list`() {
        observe(subject("A", position = minutes(50), at = 0L), 0L)
        runTimer(0L, minutes(5))
        assertEquals(1, tracker.items.size)
        observe(subject("B", position = 0L, at = minutes(10)), minutes(10))
        assertNull(place("A"))
    }

    @Test
    fun `the next item's position under the old title does not lose the old place`() {
        observe(subject("A", position = minutes(20), at = 0L), 0L)
        runTimer(0L, 70_000L)
        // The player moved to B and has published its position before its name.
        observe(subject("A", position = 0L, at = 100_000L), 100_000L)
        observe(subject("B", position = 200L, at = 100_200L), 100_200L)
        assertEquals(minutes(20) + 100_000L, place("A"))
    }

    @Test
    fun `starting over keeps the old place until it has been heard for a while`() {
        observe(subject("A", position = minutes(20), at = 0L), 0L)
        runTimer(0L, 70_000L)
        observe(subject("A", position = 0L, at = 80_000L), 80_000L)
        runTimer(80_000L, 80_000L + 90_000L)
        assertEquals(minutes(20) + 80_000L, place("A"))
        runTimer(170_000L, 80_000L + minutes(5))
        assertTrue(place("A")!! < minutes(6))
    }

    @Test
    fun `a book goes on through its chapters, and is not over at the end of one`() {
        fun chapter(number: Int, position: Long, at: Long, playing: Boolean = true) = subject(
                "The book", position, at, playing, duration = minutes(15), artist = "Chapter $number")

        observe(chapter(3, position = minutes(10), at = 0L), 0L)
        runTimer(0L, minutes(3))
        assertEquals("id of The book by Chapter 3", tracker.items.single().mediaId)

        observe(chapter(4, position = 0L, at = minutes(5)), minutes(5))
        runTimer(minutes(5), minutes(6))
        val begun = tracker.items.single()
        assertTrue("known as a book from here on", begun.inParts)
        assertEquals("id of The book by Chapter 4", begun.mediaId)
        assertTrue("${begun.positionMs}", begun.positionMs <= minutes(1))

        // Closed within the last minute of a chapter.
        runTimer(minutes(6), minutes(19) + 30_000L)
        observe(null, minutes(19) + 30_000L)
        assertEquals(minutes(14) + 30_000L, place("The book"))

        // The last chapter, where the player stops.
        observe(chapter(5, position = minutes(14), at = minutes(30)), minutes(30))
        runTimer(minutes(30), minutes(30) + 20_000L)
        observe(chapter(5, minutes(15), at = minutes(31), playing = false), minutes(31))
        assertNull(place("The book"))
    }

    @Test
    fun `an artist that arrives after its title is not another chapter`() {
        observe(subject("A", position = 0L, at = 0L, artist = ""), 0L)
        observe(subject("A", position = 100L, at = 100L), 100L)
        runTimer(100L, minutes(10))
        assertEquals(false, tracker.items.single().inParts)
    }

    @Test
    fun `what its app could never be asked for is not kept`() {
        address = { null }
        observe(subject("A", position = minutes(20), at = 0L), 0L)
        runTimer(0L, minutes(5))
        observe(null, minutes(6))
        assertTrue(tracker.items.isEmpty())
        assertEquals("and it is asked about once", 1, addressReads)
    }

    @Test
    fun `removing and refusing are saved`() {
        observe(subject("A", position = minutes(20), at = 0L), 0L)
        runTimer(0L, 15_000L)
        val id = tracker.items.single().id
        val before = saves
        tracker.failed(id)
        assertEquals(1, tracker.items.single().failures)
        tracker.remove(id)
        assertTrue(tracker.items.isEmpty())
        assertEquals(before + 2, saves)
        tracker.remove(id)
        assertEquals("nothing to take off", before + 2, saves)
    }
}
