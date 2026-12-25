package com.svartifoss.snfell.music

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async

/**
 * One piece of work for everybody who asks for the same thing while it is under way.
 *
 * The songs of an album all name the same cover and their rows are resolved at the same moment, so
 * each of them used to download it. The work belongs to [scope] and not to whoever asked first: a
 * row that gives up waiting takes nothing from the others. Nothing is remembered once it is done.
 */
internal class SharedWork<T>(private val scope: CoroutineScope) {
    private val running = HashMap<String, Deferred<T>>()

    suspend fun get(key: String, work: suspend () -> T): T {
        val job = synchronized(running) {
            running[key] ?: scope.async { work() }.also { running[key] = it }
        }
        job.invokeOnCompletion {
            synchronized(running) { if (running[key] === job) running.remove(key) }
        }
        return job.await()
    }
}
