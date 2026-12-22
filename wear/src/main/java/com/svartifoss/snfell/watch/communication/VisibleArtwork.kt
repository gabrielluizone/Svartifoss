package com.svartifoss.snfell.watch.communication

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Keep only the latest frozen DataItem while no screen needs its pictures. Let an already
 * displayed list survive a brief switch between screens, then drop the decoded bitmaps.
 * All callbacks run on the connection's main dispatcher.
 */
internal class VisibleArtwork<T : Any>(
        private val scope: () -> CoroutineScope?,
        private val retainMs: Long,
        private val load: suspend (T) -> Unit,
        private val release: () -> Unit
) {
    private var latest: T? = null
    private var visible = false
    private var loaded = false
    private var loading: Job? = null
    private var eviction: Job? = null

    fun submit(item: T) {
        loading?.cancel()
        latest = item
        loaded = false
        if (visible) loadLatest()
    }

    fun setVisible(showing: Boolean) {
        if (visible == showing) return
        visible = showing
        if (showing) {
            eviction?.cancel()
            if (!loaded) loadLatest()
        } else {
            loading?.cancel()
            eviction = scope()?.launch {
                delay(retainMs)
                loaded = false
                release()
            }
        }
    }

    private fun loadLatest() {
        val item = latest ?: return
        loading = scope()?.launch {
            load(item)
            loaded = true
        }
    }

    fun reset() {
        loading?.cancel()
        eviction?.cancel()
        latest = null
        loaded = false
        release()
    }
}
