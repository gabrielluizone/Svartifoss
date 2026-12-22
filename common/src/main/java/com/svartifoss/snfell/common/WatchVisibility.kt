package com.svartifoss.snfell.common

/**
 * The payload that says whether one of the watch app's screens is open: one byte, sent with
 * [CommPaths.MESSAGE_WATCH_OPENED] and on every change with [CommPaths.MESSAGE_WATCH_VISIBILITY].
 *
 * No payload is what a watch build from before it sends, and reads as open. The phone leaves data
 * out for a closed screen, so the answer to fall back on is the one that sends everything.
 */
object WatchVisibility {
    private const val CLOSED: Byte = 0
    private const val OPEN: Byte = 1

    fun encode(screenOpen: Boolean): ByteArray = byteArrayOf(if (screenOpen) OPEN else CLOSED)

    fun decode(payload: ByteArray?): Boolean = payload?.firstOrNull() != CLOSED
}
