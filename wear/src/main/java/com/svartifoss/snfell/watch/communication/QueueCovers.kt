package com.svartifoss.snfell.watch.communication

import android.graphics.Bitmap
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The covers a queue's far rows read for themselves when they are drawn. See [QueueCovers]. */
interface LateCovers {
    /** The cover, when it is already in memory. */
    fun held(id: String): Bitmap?

    /** The cover, read now if it has to be. Null when it cannot be had. */
    suspend fun load(id: String): Bitmap?
}

/**
 * The covers of the queue, without holding every one of them.
 *
 * The cover styles, Carousel and Ribbon ask for covers of 320 px, 400 KB each once decoded, and a
 * queue paged to its end has two hundred rows: 78 MiB for a screen that shows four of them. So only
 * the covers around the playing row are read with the list, up to [nearBytes]. The player needs
 * those at once, for its cards, for Up Next and for the cover of a skip. A row further away reads
 * its own when it is drawn, and the last [lateBytes] of those are kept for scrolling back.
 *
 * At the usual 96 px more than a hundred rows fit in the first part, so nothing waits there.
 *
 * Generic so that a JVM test can run it. Main thread only, like the connection that owns it; [read]
 * does its own work elsewhere.
 */
internal class QueueCovers<S : Any, C : Any>(
        private val idOf: (S) -> String,
        private val sizeOf: (C) -> Int,
        private val read: suspend (S) -> C?,
        private val nearBytes: Int = NEAR_BYTES,
        private val lateBytes: Int = LATE_BYTES
) {
    /** One row's [cover], or the [lateId] to [load] it by. Neither, for a row that has none. */
    class Row<C>(val cover: C?, val lateId: String?)

    private var near: Map<String, C> = emptyMap()
    private var sources: Map<String, S> = emptyMap()
    private val late = LinkedHashMap<String, C>(16, .75f, true)
    private val lateReads = mutableMapOf<String, Mutex>()

    /**
     * The covers of a list that has just arrived, one [Row] for each of [rows], of which [playing]
     * is the one playing. A cover already held is used again, since the id names its content.
     */
    suspend fun readList(rows: List<S?>, playing: Int): List<Row<C>> {
        val nextNear = HashMap<String, C>()
        val nextSources = HashMap<String, S>()
        val result = MutableList(rows.size) { Row<C>(null, null) }
        var bytes = 0L
        for (index in order(rows.size, playing)) {
            val source = rows[index] ?: continue
            val id = idOf(source)
            var cover = nextNear[id]
            if (cover == null && bytes >= nearBytes) {
                nextSources[id] = source
                result[index] = Row(null, id)
                continue
            }
            if (cover == null) {
                cover = held(id) ?: read(source)
                if (cover != null) {
                    nextNear[id] = cover
                    bytes += sizeOf(cover)
                }
            }
            result[index] = Row(cover, null)
        }
        // Only now, so that a list replaced while it was being read changes nothing. A row that is
        // no longer near may be on screen, so its cover moves over instead of going.
        val before = near
        near = nextNear
        sources = nextSources
        lateReads.keys.retainAll(nextSources.keys)
        // Promoted rows are already counted in near. Rows from a replaced playlist have
        // no remaining consumer and otherwise stay resident until another long scroll.
        late.keys.retainAll(nextSources.keys)
        before.forEach { (id, cover) -> if (id in nextSources) keep(id, cover) }
        return result
    }

    fun held(id: String): C? = near[id] ?: late[id]

    suspend fun load(id: String): C? {
        held(id)?.let { return it }
        if (id !in sources) return null
        // Several visible rows can name one album. Only serialize reads of the same picture.
        // If the first row scrolls away, its cancellation releases the next row to try.
        val lock = lateReads.getOrPut(id) { Mutex() }
        return lock.withLock {
            held(id)?.let { return it }
            if (lateReads[id] !== lock) return null
            val cover = read(sources.getValue(id)) ?: return null
            // The list may have been released or replaced while the asset was being read.
            if (lateReads[id] !== lock) return held(id)
            keep(id, cover)
            cover
        }
    }

    fun clear() {
        near = emptyMap()
        sources = emptyMap()
        lateReads.clear()
        late.clear()
    }

    private fun keep(id: String, cover: C) {
        late[id] = cover
        var bytes = late.values.sumOf { sizeOf(it) }
        val oldest = late.values.iterator()
        while (bytes > lateBytes && oldest.hasNext()) {
            bytes -= sizeOf(oldest.next())
            oldest.remove()
        }
    }

    companion object {
        /** Thirteen covers of 320 px. */
        const val NEAR_BYTES = 5 * 1024 * 1024
        /** Six large covers for scrolling back. The player keeps its own neighbourhood. */
        const val LATE_BYTES = 6 * 320 * 320 * 4

        /** The rows in the order their covers are wanted: the playing one, then outwards, two ahead
         *  for each one behind, because the music and most skips go that way. */
        fun order(size: Int, playing: Int): List<Int> =
                (0 until size).sortedBy { if (it >= playing) it - playing else (playing - it) * 2 }
    }
}
