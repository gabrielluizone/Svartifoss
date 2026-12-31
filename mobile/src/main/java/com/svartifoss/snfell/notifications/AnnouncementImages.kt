package com.svartifoss.snfell.notifications

import android.content.Context
import android.graphics.Bitmap
import com.svartifoss.snfell.common.SampledBitmaps
import com.svartifoss.snfell.music.ShortcutImageLimits
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber

/** The pictures the developer attaches to an announcement, fetched once and kept in the cache. */
internal object AnnouncementImages {
    private const val FOLDER = "announcement_images"
    private const val TIMEOUT_MS = 10_000

    /** The picture at [url], no wider than the screen needs, or null when it cannot be had. */
    suspend fun load(context: Context, url: String): Bitmap? = withContext(Dispatchers.IO) {
        val target = SampledBitmaps.screenPx(context.resources) / 2
        val file = File(File(context.cacheDir, FOLDER), nameOf(url))
        try {
            if (!file.isFile) download(url, file)
            SampledBitmaps.decodeFile(file, target) ?: run {
                // Not a picture. Asked for again next time instead of failing from the cache.
                file.delete()
                null
            }
        } catch (e: IOException) {
            Timber.i("Could not load an announcement's picture: %s", e.message)
            null
        }
    }

    private fun download(url: String, file: File) {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.setRequestProperty("User-Agent", "Svartifoss-announcements")
            // A pooled connection can cut a redirected answer short on Android (see ApkDownloader).
            connection.setRequestProperty("Connection", "close")
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("HTTP ${connection.responseCode}")
            }
            val bytes = connection.inputStream.use {
                ShortcutImageLimits.read(it, ShortcutImageLimits.MAX_IMAGE_BYTES)
            }
            file.parentFile?.mkdirs()
            val part = File(file.path + ".part")
            part.writeBytes(bytes)
            if (!part.renameTo(file)) throw IOException("Could not keep the picture")
        } finally {
            connection.disconnect()
        }
    }

    private fun nameOf(url: String): String = MessageDigest.getInstance("SHA-256")
            .digest(url.toByteArray())
            .joinToString("") { "%02x".format(it.toInt() and 0xFF) }
}
