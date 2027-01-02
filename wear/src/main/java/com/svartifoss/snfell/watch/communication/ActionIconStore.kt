package com.svartifoss.snfell.watch.communication

import com.svartifoss.snfell.proto.MusicState
import timber.log.Timber
import java.io.File

/**
 * The icons that the phone has sent for the buttons of the playing app. Each has a key made from its
 * content (see `MediaAction.iconKey` in music.proto), so one that is here never has to be fetched
 * again.
 *
 * They are held in memory for the screens and in a [folder] for the next start of the app. With the
 * memory alone the buttons began with the watch's own icons every time the app was opened, and
 * changed to the player's a moment later.
 */
internal class ActionIconStore(private val folder: File) {
    /** Ordered by use, so the icons in use are the last to be dropped. */
    private val held = object : LinkedHashMap<String, ByteArray>(16, .75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ByteArray>?) =
                size > MOST_HELD
    }

    /** Those of [keys] that this watch does not have in memory. */
    @Synchronized
    fun missing(keys: Collection<String>): List<String> = keys.filter { held[it] == null }.distinct()

    @Synchronized
    fun all(): Map<String, ByteArray> = HashMap(held)

    /** Takes [keys] back out of the folder. False when it added nothing. */
    @Synchronized
    fun restore(keys: Collection<String>): Boolean {
        var restored = false
        for (key in missing(keys)) {
            val file = fileOf(key)?.takeIf { it.isFile } ?: continue
            try {
                held[key] = file.readBytes()
                restored = true
            } catch (e: Exception) {
                Timber.w(e, "Could not read an action icon")
            }
        }
        return restored
    }

    @Synchronized
    fun keep(key: String, png: ByteArray) {
        held[key] = png
        val file = fileOf(key) ?: return
        try {
            folder.mkdirs()
            // The name is only given to a whole file, since the key says what is in it.
            val part = File(folder, "$key.part")
            part.writeBytes(png)
            if (!part.renameTo(file)) part.delete()
            folder.listFiles().orEmpty().sortedByDescending { it.lastModified() }
                    .drop(MOST_KEPT).forEach { it.delete() }
        } catch (e: Exception) {
            Timber.w(e, "Could not keep an action icon")
        }
    }

    /** The key comes from the phone. Anything but the digest it is meant to be is no file name. */
    private fun fileOf(key: String): File? = if (key.matches(KEY)) File(folder, key) else null

    companion object {
        /** A playing app shows three icons and swaps a few (like, unlike); this is several apps'. */
        const val MOST_HELD = 24
        const val MOST_KEPT = 64
        private val KEY = Regex("[0-9a-f]{16}")

        /** Every icon that [state] names by its key: the session's buttons, the player's own like
         *  and the ones drawn in place of this app's transport icons. */
        fun keysIn(state: MusicState): List<String> = (state.mediaActionsList + state.likeButton)
                .filter { !it.hasIconPng() && it.iconKey.isNotEmpty() }
                .map { it.iconKey }
                .plus(state.playerIconKeysMap.values)
    }
}
