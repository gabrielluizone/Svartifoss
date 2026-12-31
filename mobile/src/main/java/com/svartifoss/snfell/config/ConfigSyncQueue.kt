package com.svartifoss.snfell.config

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/**
 * Main-thread owner of a config's commits and retransmits. Requests mean "read current config",
 * never queued old snapshots. A retransmit cannot erase a pending disk save or overtake a commit.
 * The supplied scope must outlive editors; started Data Layer Tasks are allowed to complete.
 */
internal class ConfigSyncQueue(
        private val scope: CoroutineScope,
        private val onFailure: (Exception) -> Unit,
        private val synchronize: suspend (saveToDisk: Boolean) -> Unit
) {
    private var running = false
    private var requested = false
    private var saveRequested = false

    fun request(saveToDisk: Boolean) {
        requested = true
        saveRequested = saveRequested || saveToDisk
        if (running) return
        running = true
        scope.launch {
            try {
                while (requested) {
                    requested = false
                    val save = saveRequested
                    saveRequested = false
                    try {
                        synchronize(save)
                    } catch (e: Exception) {
                        // A cancelled Play services Task throws CancellationException from await()
                        // while this worker is still active. Treated as the worker's own
                        // cancellation it ended the loop and lost the request, so only a
                        // cancelled worker ends it here.
                        currentCoroutineContext().ensureActive()
                        onFailure(e)
                    }
                }
            } finally {
                running = false
            }
        }
    }
}
