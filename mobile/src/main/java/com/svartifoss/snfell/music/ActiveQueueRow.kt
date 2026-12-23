package com.svartifoss.snfell.music

import android.media.MediaDescription
import android.media.session.MediaController
import android.media.session.PlaybackState

/**
 * Which row of a queue is the track playing now, or -1 when it cannot be identified. The watch's
 * queue (through [com.svartifoss.snfell.actions.OpenPlaylistAction]) and the phone's queue window both ask this, so
 * the two mark the same row.
 *
 * Queue id first, title second, in that order for the reason `QueueScrollPolicy.activeRowIndex`
 * documents: the id is exact where it exists, and the title is the only thing left for the many
 * players that never publish one. Pure, so `ActiveQueueRowTest` pins it.
 */
object ActiveQueueRow {
    /** `MediaSession.QueueItem.UNKNOWN_ID`, written out so this stays free of Android. */
    const val UNKNOWN_ID = -1L

    fun index(
            queueIds: List<Long>,
            titles: List<String?>,
            activeQueueId: Long?,
            playingTitle: String?
    ): Int {
        val byId = activeQueueId
                ?.takeIf { it != UNKNOWN_ID }
                ?.let { id -> queueIds.indexOf(id) }
                ?: -1
        if (byId >= 0) return byId
        val title = playingTitle?.trim()?.takeIf { it.isNotEmpty() } ?: return -1
        return titles.indexOfFirst { it?.trim().equals(title, ignoreCase = true) }
    }
}

/** The row of its own queue that [controller] is on, or null when it does not say. */
internal fun playingRowOf(controller: MediaController): MediaDescription? {
    val state = controller.playbackState ?: return null
    val queue = controller.queue ?: return null
    val row = ActiveQueueRow.index(
            queueIds = queue.map { it.queueId },
            titles = emptyList(),
            activeQueueId = state.activeQueueItemId,
            playingTitle = null)
    return queue.getOrNull(row)?.description
}

/**
 * The track a paused [controller] would go on with, read from its queue.
 *
 * A player that was opened and not played yet (Retro Music does this) restores its queue and its
 * position and publishes no metadata until the first play, so the queue is the only thing that
 * names the track. Only for a paused session: a stopped one is not about to go on.
 */
internal fun queuedTrackOf(controller: MediaController): MediaDescription? =
        controller.takeIf { it.playbackState?.state == PlaybackState.STATE_PAUSED }
                ?.let(::playingRowOf)
