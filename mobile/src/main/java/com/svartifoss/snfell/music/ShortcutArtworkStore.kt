package com.svartifoss.snfell.music

import android.content.Context
import java.io.File
import java.security.MessageDigest

/**
 * On-disk cache of streaming-shortcut thumbnails fetched from the internet (see
 * [ShortcutArtworkFetcher]). Each thumbnail is keyed by its shortcut link so it is downloaded at
 * most once and then reused by the phone list, the assigned-action icon and the watch menu. This
 * only ever holds PNG bytes; it never performs any network access itself.
 *
 * A picture the user chose for a shortcut is kept beside the downloaded one ([setChosen]).
 */
object ShortcutArtworkStore {
    private const val FOLDER = "shortcut_artwork"
    private const val CHOSEN = ".own.png"

    private fun folder(context: Context): File =
            File(context.filesDir, FOLDER).apply { mkdirs() }

    /** Folder included by [com.svartifoss.snfell.config.ConfigBackup] with the shortcut library. */
    internal fun backupDirectory(context: Context): File = File(context.filesDir, FOLDER)

    private fun fileFor(context: Context, link: String): File =
            File(folder(context), hashKey(link) + ".png")

    fun has(context: Context, link: String): Boolean = fileFor(context, link).exists()

    /** The picture the user chose for [link], else the downloaded one, else null. */
    fun get(context: Context, link: String): ByteArray? =
            getChosen(context, link) ?: getFetched(context, link)

    /** Only the downloaded one. */
    fun getFetched(context: Context, link: String): ByteArray? = read(fileFor(context, link))

    /** Only the picture the user chose. It outranks everything, also a cover the app ships. */
    fun getChosen(context: Context, link: String): ByteArray? = read(chosenFileFor(context, link))

    /** Uses [pngBytes] for [link] from now on, or the service's own cover again when null. The
     *  downloaded one stays beside it, so going back needs no network. */
    fun setChosen(context: Context, link: String, pngBytes: ByteArray?) {
        val file = chosenFileFor(context, link)
        if (pngBytes == null) file.delete() else write(file, pngBytes)
    }

    private fun chosenFileFor(context: Context, link: String): File =
            File(folder(context), hashKey(link) + CHOSEN)

    private fun read(file: File): ByteArray? {
        return if (file.exists()) {
            try {
                file.readBytes()
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }
    }

    fun put(context: Context, link: String, pngBytes: ByteArray) =
            write(fileFor(context, link), pngBytes)

    private fun write(target: File, pngBytes: ByteArray) {
        val temp = File(target.parentFile, target.name + ".tmp")
        try {
            temp.writeBytes(pngBytes)
            if (!temp.renameTo(target)) {
                target.delete()
                temp.renameTo(target)
            }
        } catch (_: Exception) {
            temp.delete()
        }
    }

    /**
     * Drops cached files for links no longer present, so a deleted shortcut doesn't leak.
     *
     * Always keeps the collections' official artwork ([StreamingCollection.storeKey]): the
     * built-in liked-songs actions use it without any saved shortcut pointing at it.
     */
    fun retainOnly(context: Context, links: Collection<String>) {
        val keep = (links + StreamingCollection.storeKeys).map(::hashKey)
                .flatMapTo(HashSet()) { listOf("$it.png", it + CHOSEN) }
        folder(context).listFiles()?.forEach { file ->
            if (file.name !in keep) file.delete()
        }
    }

    private fun hashKey(link: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(link.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
