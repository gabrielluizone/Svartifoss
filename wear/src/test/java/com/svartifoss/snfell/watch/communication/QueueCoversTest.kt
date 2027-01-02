package com.svartifoss.snfell.watch.communication

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QueueCoversTest {
    private val reads = mutableListOf<String>()

    /** Every cover weighs [each] bytes; the rows' sources are their own ids. */
    private fun covers(each: Int, near: Int = QueueCovers.NEAR_BYTES, late: Int = QueueCovers.LATE_BYTES) =
            QueueCovers<String, String>({ it }, { each }, { reads += it; "cover of $it" }, near, late)

    private fun rows(range: IntRange) = range.map { "a$it" }

    @Test
    fun theCoversAroundThePlayingRowComeWithTheList() = runTest {
        val list = covers(each = 1, near = 4).readList(rows(0..9), playing = 5)
        assertEquals(listOf("a5", "a6", "a4", "a7"), reads)
        assertEquals("cover of a5", list[5].cover)
        assertNull(list[5].lateId)
        assertNull(list[0].cover)
        assertEquals("a0", list[0].lateId)
    }

    @Test
    fun aFarRowReadsItsCoverOnceAndTheOldestOfThemGoes() = runTest {
        val covers = covers(each = 1, near = 1, late = 2)
        covers.readList(rows(0..9), playing = 0)
        reads.clear()
        listOf("a5", "a6", "a5", "a7").forEach { assertEquals("cover of $it", covers.load(it)) }
        assertEquals(listOf("a5", "a6", "a7"), reads)
        assertEquals("cover of a5", covers.held("a5"))
        assertNull("the least recently drawn", covers.held("a6"))
        assertNull("not in this list", covers.load("b1"))
    }

    @Test
    fun replacingThePlaylistDropsDistantCoversAsWell() = runTest {
        val covers = covers(each = 1, near = 1, late = 4)
        covers.readList(rows(0..4), playing = 0)
        assertEquals("cover of a3", covers.load("a3"))
        covers.readList(listOf("next"), playing = 0)
        assertNull(covers.held("a3"))
        assertNull(covers.load("a3"))
    }

    @Test
    fun farRowsKeepSixLargeCoversWithoutEvictingThePlayingOne() = runTest {
        val covers = covers(each = 320 * 320 * 4, near = 1)
        covers.readList(rows(0..7), playing = 0)
        rows(1..7).forEach { covers.load(it) }
        assertNull(covers.held("a1"))
        assertEquals("cover of a0", covers.held("a0"))
        rows(2..7).forEach { assertEquals("cover of $it", covers.held(it)) }
    }

    @Test
    fun aQueueThatMovedByOneReadsOnlyTheCoverThatCameIn() = runTest {
        val covers = covers(each = 1, near = 4)
        covers.readList(rows(0..9), playing = 5)
        reads.clear()
        covers.readList(rows(1..10), playing = 5)
        assertEquals(listOf("a8"), reads)
        // It was near a moment ago and may still be on screen.
        assertEquals("cover of a4", covers.held("a4"))
    }

    @Test
    fun anAlbumHasOneCover() = runTest {
        val list = covers(each = 1, near = 1).readList(List(30) { "sleeve" }, playing = 3)
        assertEquals(listOf("sleeve"), reads)
        assertTrue(list.all { it.cover == "cover of sleeve" })
    }

    @Test
    fun severalVisibleRowsOfAFarAlbumShareOneRead() = runTest {
        val covers = QueueCovers<String, String>({ it }, { 1 }, {
            reads += it
            delay(10)
            "cover of $it"
        }, nearBytes = 1)
        covers.readList(listOf("playing", "album", "album", "album"), 0)
        reads.clear()
        val requests = List(3) { async { covers.load("album") } }
        assertEquals(List(3) { "cover of album" }, requests.awaitAll())
        assertEquals(listOf("album"), reads)
    }

    @Test
    fun scrollingTheFirstRowAwayLetsAnotherRowFinishItsCover() = runTest {
        val covers = QueueCovers<String, String>({ it }, { 1 }, {
            reads += it
            if (reads.size == 1) awaitCancellation()
            "cover of $it"
        }, nearBytes = 0)
        covers.readList(listOf("album", "album"), 0)
        val first = async(start = CoroutineStart.UNDISPATCHED) { covers.load("album") }
        val second = async(start = CoroutineStart.UNDISPATCHED) { covers.load("album") }
        first.cancel()
        assertEquals("cover of album", second.await())
        assertEquals("cover of album", covers.held("album"))
    }

    @Test
    fun movingACoverNearThePlayerFreesItsPlaceInTheScrollingCache() = runTest {
        val covers = covers(each = 1, near = 1, late = 2)
        covers.readList(rows(0..2), playing = 0)
        covers.load("a2")
        covers.load("a1")
        covers.readList(rows(0..2), playing = 1)
        assertEquals("cover of a2", covers.held("a2"))
        assertEquals("cover of a0", covers.held("a0"))
    }

    @Test
    fun aLateReadCannotRepopulateAClearedQueue() = runTest {
        val started = CompletableDeferred<Unit>()
        val finish = CompletableDeferred<String>()
        val covers = QueueCovers<String, String>({ it }, { 1 }, {
            started.complete(Unit)
            finish.await()
        }, nearBytes = 0)
        covers.readList(listOf("album"), 0)
        val request = async { covers.load("album") }
        started.await()
        covers.clear()
        finish.complete("cover")
        request.await()
        assertNull(covers.held("album"))
    }

    @Test
    fun atTheUsualSizeNoRowOfTheFirstPagesWaits() = runTest {
        val list = covers(each = 96 * 96 * 4).readList(rows(0..105), playing = 5)
        assertTrue(list.none { it.lateId != null })
    }

    @Test
    fun atTheLargeSizeTheLongestQueueStaysWithinItsBounds() = runTest {
        val each = 320 * 320 * 4
        val covers = covers(each)
        val list = covers.readList(rows(0..199), playing = 100)
        assertTrue(list.count { it.cover != null } * each <= QueueCovers.NEAR_BYTES + each)
        // Carousel and Ribbon draw two cards to each side, and a run of skips goes further ahead.
        assertTrue((98..108).all { list[it].cover != null })
        (0..90).forEach { covers.load("a$it") }
        assertTrue((0..90).count { covers.held("a$it") != null } * each <= QueueCovers.LATE_BYTES)
        covers.clear()
        assertNull(covers.held("a100"))
        assertNull(covers.load("a0"))
    }
}
