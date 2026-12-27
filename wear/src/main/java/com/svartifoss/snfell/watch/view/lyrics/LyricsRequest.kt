package com.svartifoss.snfell.watch.view.lyrics

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Both sends and the deadline belong to the same visible track. An answer cancels all three. */
internal class LyricsRequest(private val scope: CoroutineScope, private val onFailure: () -> Unit) {
    private var job: Job? = null

    fun start(send: suspend () -> Unit) {
        cancel()
        val next = scope.launch(start = CoroutineStart.LAZY) {
            try {
                withTimeoutOrNull<Unit>(25_000L) {
                    launch { send() }
                    // A lost message gets one retry. The overall deadline includes time sending it.
                    delay(7_000L)
                    send()
                    awaitCancellation()
                }
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()
            }
            onFailure()
        }
        job = next
        next.start()
    }

    fun cancel() {
        job?.cancel()
        job = null
    }
}
