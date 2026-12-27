package com.svartifoss.snfell.watch.view.queue

import com.svartifoss.snfell.common.QueuePaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** The phone replaces the whole queue. Cover updates may repeat the old window mid-request. */
internal class QueuePageRequest(
        private val scope: CoroutineScope,
        private val loading: (Boolean) -> Unit
) {
    private var pending: Job? = null
    private var requested = 0

    fun start(loaded: Int, send: suspend (Int) -> Boolean) {
        if (pending != null || loaded >= QueuePaging.MAX_ENTRIES) return
        val limit = QueuePaging.nextLimit(loaded)
        val job = scope.launch(start = CoroutineStart.LAZY) {
            try {
                withTimeoutOrNull<Unit>(12_000L) {
                    if (send(limit)) awaitCancellation()
                }
            } finally {
                // An old send may finish after a second tap has started another page.
                if (pending === coroutineContext.job) {
                    pending = null
                    loading(false)
                }
            }
        }
        requested = limit
        pending = job
        loading(true)
        job.start()
    }

    fun onList(size: Int, hasMore: Boolean) {
        if (!hasMore || size >= requested) cancel()
    }

    fun cancel() {
        val old = pending ?: return
        pending = null
        old.cancel()
        loading(false)
    }
}
