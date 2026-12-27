package com.svartifoss.snfell.music

import android.content.Context
import com.svartifoss.snfell.music.PlayerButtons.Button
import com.svartifoss.snfell.music.PlayerButtons.Role
import timber.log.Timber
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.util.concurrent.Executors

/**
 * The [PlayerIconMemory] of every player this phone has seen, kept for the next time the service
 * starts. Main thread only. The files are written on a thread of their own.
 *
 * They are in `cacheDir`, because the settings backup walks everything in `filesDir`. A file that is
 * gone costs one look at the player.
 */
object PlayerIconStore {
    private const val FOLDER = "player_icons"
    private val SAFE_PACKAGE = Regex("[A-Za-z0-9_.]{1,200}")

    private val players = HashMap<String, PlayerIconMemory>()
    private val writer = Executors.newSingleThreadExecutor()

    fun of(context: Context, packageName: String): PlayerIconMemory = players.getOrPut(packageName) {
        PlayerIconMemory(fileOf(context, packageName)?.let(PlayerIconFile::read).orEmpty())
    }

    /** Writes down what is known of [packageName] now. */
    fun save(context: Context, packageName: String) {
        val file = fileOf(context, packageName) ?: return
        val icons = LinkedHashMap(players[packageName]?.known ?: return)
        writer.execute { PlayerIconFile.write(file, icons) }
    }

    /** The name comes from another app, so anything but a package name is refused. */
    private fun fileOf(context: Context, packageName: String): File? =
            if (packageName.matches(SAFE_PACKAGE)) File(File(context.cacheDir, FOLDER), packageName) else null
}

/** All the drawings of one player in one file. One that cannot be read counts as empty. */
internal object PlayerIconFile {
    private const val VERSION = 1
    private const val MOST_ICONS = 32
    private const val MOST_BYTES = 64 * 1024

    fun write(file: File, icons: Map<Button, PlayerIcon>) {
        try {
            val folder = file.parentFile
            folder?.mkdirs()
            // The new file replaces the old one whole, so a half-written one is never read.
            val part = File(folder, "${file.name}.part")
            DataOutputStream(part.outputStream().buffered()).use { out ->
                val kept = icons.entries.filter { it.value.png.size <= MOST_BYTES }.takeLast(MOST_ICONS)
                out.writeByte(VERSION)
                out.writeByte(kept.size)
                for ((button, icon) in kept) {
                    out.writeUTF(button.role.name)
                    out.writeByte(button.seconds ?: 0)
                    out.writeBoolean(icon.fromSession)
                    out.writeInt(icon.png.size)
                    out.write(icon.png)
                }
            }
            if (!part.renameTo(file)) part.delete()
        } catch (e: Exception) {
            Timber.w(e, "Could not keep the icons of %s", file.name)
        }
    }

    fun read(file: File): Map<Button, PlayerIcon> {
        if (!file.isFile) return emptyMap()
        return try {
            DataInputStream(file.inputStream().buffered()).use { input ->
                if (input.readByte().toInt() != VERSION) return emptyMap()
                buildMap {
                    repeat(input.readByte().toInt()) {
                        val role = input.readUTF()
                        val seconds = input.readByte().toInt().takeIf { it > 0 }
                        val fromSession = input.readBoolean()
                        val size = input.readInt()
                        require(size in 1..MOST_BYTES) { "An icon of $size bytes" }
                        val png = ByteArray(size).also(input::readFully)
                        Role.entries.firstOrNull { it.name == role }?.let {
                            put(Button(it, seconds), PlayerIcon(png, fromSession))
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Timber.w(e, "Could not read the icons of %s", file.name)
            emptyMap()
        }
    }
}
