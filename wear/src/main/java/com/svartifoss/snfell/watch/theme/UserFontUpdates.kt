package com.svartifoss.snfell.watch.theme

import com.svartifoss.snfell.common.STAGED_FONT_SUFFIX
import com.svartifoss.snfell.common.UserFontContract
import com.svartifoss.snfell.common.copyFontTo
import java.io.File
import java.io.IOException
import java.io.InputStream

/** Register each change on arrival, before a slow asset read can reorder imports and clears. */
internal class UserFontUpdates {
    @Volatile
    private var latest = 0L

    @Synchronized
    fun next(): Long = ++latest

    @Synchronized
    fun commit(version: Long, change: () -> Boolean): Boolean = version == latest && change()

    fun store(version: Long, input: InputStream, target: File, onStored: () -> Unit): Boolean {
        if (version != latest) return false
        val folder = target.parentFile ?: return false
        if (!folder.isDirectory && !folder.mkdirs() && !folder.isDirectory) {
            throw IOException("Could not create the imported font directory")
        }
        val staged = File.createTempFile("font", STAGED_FONT_SUFFIX, folder)
        try {
            val size = staged.outputStream().use { input.copyFontTo(it, UserFontContract.MAX_FONT_BYTES) }
            if (!UserFontContract.isAcceptableSize(size)) return false
            // Only the rename and cache change need to exclude a new selection.
            return commit(version) {
                if (!staged.renameTo(target)) throw IOException("Could not install the imported font")
                onStored()
                true
            }
        } finally {
            staged.delete()
        }
    }
}
