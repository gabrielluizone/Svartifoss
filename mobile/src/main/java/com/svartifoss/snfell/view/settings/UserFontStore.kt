package com.svartifoss.snfell.view.settings

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import android.util.LruCache
import androidx.preference.PreferenceManager
import com.google.android.gms.wearable.Asset
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import com.svartifoss.snfell.common.CommPaths
import com.svartifoss.snfell.common.DeviceLocalAppearance
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.UserFontContract
import com.svartifoss.snfell.common.copyFontTo
import com.svartifoss.snfell.view.watchface.theme.WatchThemeRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import timber.log.Timber
import java.io.File
import java.io.IOException

/** Only an absent file tells the watch to clear its copy. A read failure leaves that copy intact. */
internal fun readUserFontForPublication(file: File): ByteArray? {
    if (!file.exists()) return null
    if (!file.isFile || !UserFontContract.isAcceptableSize(file.length())) {
        throw IOException("Invalid stored font")
    }
    return file.readBytes()
}

/** Validated local copies survive removal of the URI grant and travel with app backups. */
object UserFontStore {
    private const val FONT_DIRECTORY = "userFont"

    /**
     * Raised by every import and clear. The drawn layouts keep pictures with their text in them and
     * make them again only when what they are drawn from changes; the imported font changes without
     * any setting changing, so the preview kept the old letters until this was part of it.
     */
    @Volatile
    var revision = 0
        private set

    // Startup and removal publish the legacy file. Read it off the main thread and let
    // a submitted put finish before another can replace it, even if the picker has since closed.
    private val publications = Channel<Context>(Channel.CONFLATED)

    init {
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            for (app in publications) {
                try {
                    sendCurrentFont(app)
                } catch (e: Exception) {
                    currentCoroutineContext().ensureActive()
                    Timber.w(e, "Could not send the imported font to the watch")
                }
            }
        }
    }

    /** Result of an import attempt, with enough detail for the settings screen to say what to do
     *  about it. Each case corresponds to a distinct message; none of them is "something failed". */
    sealed class ImportResult {
        data class Imported(val key: String, val displayName: String) : ImportResult()

        /** The file is larger than [UserFontContract.MAX_FONT_BYTES], with its actual size so the
         *  message can name it - "too large" without a number leaves nothing to act on. */
        data class TooLarge(val byteCount: Long) : ImportResult()

        /** The file is not a font this device can render - a WOFF, a truncated download, or
         *  something with a font's extension and another format's contents. */
        object NotAFont : ImportResult()

        /** The picked URI could not be read at all: a revoked grant, a provider that went away, or
         *  a file removed between the picker showing it and this running. */
        object Unreadable : ImportResult()
    }

    private fun fontDirectory(context: Context): File =
            File(context.applicationContext.filesDir, FONT_DIRECTORY)

    private fun library(context: Context) = UserFontLibrary(fontDirectory(context))

    private fun legacyName(context: Context) = PreferenceManager.getDefaultSharedPreferences(context)
            .getString(MiscPreferences.USER_FONT_NAME.key, null)

    internal fun entries(context: Context) = library(context).entries(legacyName(context))

    internal fun bytesForWatch(context: Context, key: String) =
            readUserFontForPublication(library(context).file(key))

    /** Validate before adding a new entry. Call off the main thread. */
    @Synchronized
    fun import(context: Context, uri: Uri): ImportResult {
        val appContext = context.applicationContext
        val directory = fontDirectory(appContext)
        if (!directory.isDirectory && !directory.mkdirs()) {
            Timber.w("Could not create the imported-font directory")
            return ImportResult.Unreadable
        }

        val staging = File(directory, "font.importing")
        val size = try {
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                staging.outputStream().use { output ->
                    input.copyFontTo(output, UserFontContract.MAX_FONT_BYTES, countOversize = true)
                }
            }
        } catch (e: Exception) {
            staging.delete()
            Timber.w(e, "Could not stage the picked font")
            null
        } ?: return ImportResult.Unreadable

        if (size > UserFontContract.MAX_FONT_BYTES) {
            staging.delete()
            return ImportResult.TooLarge(size)
        }
        if (!UserFontContract.isAcceptableSize(size) || !parsesAsFont(staging)) {
            staging.delete()
            return ImportResult.NotAFont
        }

        return try {
            val entry = library(appContext).add(staging, readDisplayName(appContext, uri).orEmpty(),
                    legacyName(appContext))
            revision++
            ImportResult.Imported(entry.key, entry.name)
        } catch (e: IOException) {
            Timber.w(e, "Could not save the imported font")
            ImportResult.Unreadable
        } finally {
            staging.delete()
        }
    }

    @Synchronized
    fun remove(context: Context, key: String): Boolean {
        val app = context.applicationContext
        if (!library(app).remove(key)) return false
        val prefs = PreferenceManager.getDefaultSharedPreferences(app)
        val editor = prefs.edit()
        fontSelectionsUsing(prefs.all, key).forEach { editor.putString(it, "google_sans") }
        if (key == DeviceLocalAppearance.USER_FONT_KEY) editor.remove(MiscPreferences.USER_FONT_NAME.key)
        editor.apply()
        WatchThemeRepository(app).replaceRemovedFont(key)
        typefaces.remove(key)
        revision++
        if (key == DeviceLocalAppearance.USER_FONT_KEY) publishToWatch(app)
        else CatalogFontSender.removeImported(app, key)
        return true
    }

    /** Older installations use the fixed DataItem. New files are fetched by ID on demand. */
    fun publishToWatch(context: Context) {
        publications.trySend(context.applicationContext)
    }

    private suspend fun sendCurrentFont(appContext: Context) {
        val bytes = bytesForWatch(appContext, DeviceLocalAppearance.USER_FONT_KEY)
        val request = PutDataRequest.create(CommPaths.DATA_USER_FONT).apply {
            // The fingerprint is the item's payload, so an unchanged font produces a byte-identical
            // DataItem that the Data Layer drops rather than re-delivering - which is what makes
            // the once-per-process republish above free when nothing has changed.
            data = (bytes?.let(UserFontContract::fingerprint) ?: "").toByteArray(Charsets.UTF_8)
            bytes?.let { putAsset(CommPaths.ASSET_USER_FONT, Asset.createFromBytes(it)) }
            setUrgent()
        }
        Wearable.getDataClient(appContext).putDataItem(request).await()
    }

    private val typefaces = LruCache<String, Typeface>(12)

    fun typeface(context: Context, key: String): Typeface? {
        typefaces.get(key)?.let { return it }
        val file = library(context).file(key)
        if (!file.isFile) return null
        return try {
            Typeface.createFromFile(file)?.also { typefaces.put(key, it) }
        } catch (e: RuntimeException) {
            Timber.w(e, "Stored user font could not be loaded")
            null
        }
    }

    /**
     * Whether the platform's font loader accepts [file].
     *
     * `createFromFile` does not report failure by returning null - it throws for a malformed font,
     * and for some inputs returns the default typeface instead. Both are treated as a rejection:
     * silently importing something that renders as Roboto would look exactly like the feature not
     * working.
     */
    private fun parsesAsFont(file: File): Boolean = try {
        val typeface = Typeface.createFromFile(file)
        typeface != null && typeface != Typeface.DEFAULT
    } catch (e: RuntimeException) {
        Timber.d(e, "Picked file is not a usable font")
        false
    }

    /**
     * The file's own name, for the picker row.
     *
     * Via [OpenableColumns.DISPLAY_NAME] rather than the URI's last path segment, which for a
     * MediaStore or Downloads URI is a numeric row id far more often than a name - the same trap
     * `TrackMetadataReader` documents for media files.
     */
    private fun readDisplayName(context: Context, uri: Uri): String? = try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst() && cursor.columnCount > 0) {
                        cursor.getString(0)?.takeIf { it.isNotBlank() }
                    } else {
                        null
                    }
                }
    } catch (e: Exception) {
        Timber.d(e, "Could not read the picked font's name")
        null
    }
}
