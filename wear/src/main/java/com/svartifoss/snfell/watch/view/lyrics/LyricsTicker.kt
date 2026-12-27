package com.svartifoss.snfell.watch.view.lyrics

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** A new playback sample can be a seek. Refresh now, but only reschedule a changed cadence. */
internal class LyricsTicker(private val scope: CoroutineScope, private val tick: () -> Unit) {
    private var job: Job? = null
    private var interval: Long? = null

    fun update(visible: Boolean, synced: Boolean, playing: Boolean, ambient: Boolean) {
        val next = when {
            !visible || !synced || !playing -> null
            ambient -> 30_000L
            else -> 250L
        }
        if (next != interval) {
            job?.cancel()
            interval = next
            job = next?.let { period ->
                scope.launch {
                    while (isActive) {
                        delay(period)
                        tick()
                    }
                }
            }
        }
        if (visible) tick()
    }
}
