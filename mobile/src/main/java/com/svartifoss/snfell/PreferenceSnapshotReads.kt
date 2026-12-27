package com.svartifoss.snfell

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Decides when the settings are read for the watch, one read at a time and in order.
 *
 * A read goes through thousands of settings, so it happens off the main thread and takes a while.
 * That leaves room for an edit to land in the middle of one, or for two of them to overlap. Neither
 * may lose an edit or let an older snapshot be published after a newer one.
 *
 * Everything here runs on the thread of [scope]. Only [read] may go somewhere else.
 */
internal class PreferenceSnapshotReads<T>(
        private val scope: CoroutineScope,
        private val read: suspend () -> T
) {
    private val reading = Mutex()
    private var requested = false

    /** Reads after [delayMs]. Requests made until that read begins are answered by it as well. */
    fun request(delayMs: Long, publish: (T) -> Unit) {
        if (requested) return
        requested = true
        scope.launch {
            delay(delayMs)
            readNow(publish)
        }
    }

    /** Reads as soon as no other read is under way. [publish] runs before the next one begins. */
    suspend fun readNow(publish: (T) -> Unit) {
        reading.withLock {
            // This read may miss an edit made from here on, so that edit has to ask for its own.
            requested = false
            publish(read())
        }
    }
}
