package com.svartifoss.snfell.common

import java.io.File
import java.io.InputStream
import java.io.OutputStream

/** Ends the name of a font that is still being written. */
const val STAGED_FONT_SUFFIX = ".part"

/**
 * Stream a font to a staging file with a fixed memory budget. Discard the file if the returned
 * size exceeds [maxBytes]. Only the phone's picker needs to count the rest for its error message.
 */
fun InputStream.copyFontTo(output: OutputStream, maxBytes: Int, countOversize: Boolean = false): Long {
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var size = 0L
    while (true) {
        val length = if (countOversize) buffer.size else minOf(buffer.size.toLong(), maxBytes - size + 1).toInt()
        val count = read(buffer, 0, length)
        if (count < 0) return size
        size += count
        if (size <= maxBytes) {
            output.write(buffer, 0, count)
        } else if (!countOversize) {
            return size
        }
    }
}

/**
 * Deletes what a process that died during a copy left in this folder. Nothing else would: every
 * copy has a name of its own, and each one can be megabytes. For the start of the process, before
 * any copy is under way.
 */
fun File.deleteStagedFonts() {
    listFiles()?.filter { it.name.endsWith(STAGED_FONT_SUFFIX) }?.forEach { it.delete() }
}
