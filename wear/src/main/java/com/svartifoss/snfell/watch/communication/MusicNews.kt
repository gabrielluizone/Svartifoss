package com.svartifoss.snfell.watch.communication

import com.svartifoss.snfell.common.CommPaths
import com.svartifoss.snfell.common.displayArtist
import com.svartifoss.snfell.proto.MusicState
import timber.log.Timber

/** One item of a delivery to [MusicStateListenerService], without the Play services types. */
internal class DeliveredItem(
        val path: String?,
        val deleted: Boolean = false,
        val data: ByteArray? = null,
        val coverId: String? = null
)

/** What a delivery says about the music. A null [state] says that it was removed. */
internal data class MusicNews(val state: MusicState?, val coverId: String?) {

    /**
     * The part of the state that the Tiles and the complications draw. The phone publishes a state
     * for every volume step and seek too, and those change nothing here.
     */
    fun drawn(): String? = state?.let {
        "${it.title}|${it.displayArtist()}|${it.playing}|${it.error}|${it.albumArtPending}|$coverId"
    }
}

/**
 * The music in [items], or null when they say nothing about it.
 *
 * Nothing is not the same as no music. The list of recent tracks arrives on its own a moment after
 * every track change, and reading that as "the music is gone" refreshed every surface once more.
 */
internal fun musicNewsIn(items: List<DeliveredItem>): MusicNews? {
    val item = items.lastOrNull { it.path == CommPaths.DATA_MUSIC_STATE } ?: return null
    if (item.deleted) return MusicNews(null, null)
    return try {
        MusicNews(MusicState.parseFrom(item.data), item.coverId)
    } catch (e: Exception) {
        Timber.w(e, "Could not parse received music state")
        null
    }
}
