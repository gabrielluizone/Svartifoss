package com.svartifoss.snfell.watch.theme

import android.content.Context
import android.graphics.Typeface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.svartifoss.snfell.common.deleteStagedFonts
import timber.log.Timber
import java.io.File
import java.io.IOException
import java.io.InputStream

/**
 * The watch's copy of the typeface the user imported on their phone.
 *
 * ## Why a process-scoped holder rather than a parameter
 *
 * [watchFontFamily] resolves a catalog key to a Compose [FontFamily] and takes no [Context] - it is
 * called from about thirty places across the faces, the chrome and the panels, and threading a
 * context through all of them to serve one catalog entry would be a large change to the wrong
 * places. So this holds an application context, seeded once in `SvartifossWatchApp.onCreate`, the same
 * shape `AlbumPaletteCache` uses for the same reason. A resolve before that seeding returns null
 * and the caller falls through to its ordinary unknown-key fallback, which is correct rather than
 * merely safe: on a watch that has never been sent a font, that is the honest answer.
 *
 * ## Why the file is written before the typeface is built
 *
 * The bytes arrive on a Data Layer callback, and the font has to survive the app's process dying -
 * which on a watch it does constantly. Writing first and loading from the file means the awake path
 * and the cold-start path load the identical way, so a font that renders after an import also
 * renders after a reboot; building a typeface from the received array and only persisting it
 * afterwards would have left those two paths able to disagree.
 */
object UserFont {

    private const val FONT_DIRECTORY = "userFont"
    private const val FONT_FILE = "user_font.ttf"
    private val updates = UserFontUpdates()
    // Imports and clears leave the preference key unchanged. Wake both kinds of Compose reader.
    private var revision by mutableIntStateOf(0)

    /** Raised by every font that arrives or is cleared, for pictures that have its letters in them. */
    val changes: Int get() = revision

    /** Set once from `SvartifossWatchApp.onCreate`, so the context-free resolvers can reach storage. */
    @Volatile
    private var appContext: Context? = null

    private var cachedTypeface: Typeface? = null
    private var cachedFamily: FontFamily? = null

    /** What each cache above was built from, tracked separately: the two are populated by
     *  different callers at different times, so one shared key would have loading the Compose
     *  family silently validate a stale Typeface (and the reverse). */
    private var cachedTypefaceKey: String? = null
    private var cachedFamilyKey: String? = null

    /** The fingerprint of the file installed by this process. */
    @Volatile
    private var storedFingerprint: String? = null

    fun initialize(context: Context) {
        appContext = context.applicationContext
        fontFile(context).parentFile?.deleteStagedFonts()
    }

    private fun fontFile(context: Context): File =
            File(File(context.applicationContext.filesDir, FONT_DIRECTORY), FONT_FILE)

    /** True when this watch holds a usable imported font. */
    fun isAvailable(): Boolean = appContext?.let { fontFile(it).let { f -> f.isFile && f.length() > 0L } } == true

    /**
     * True when the font this watch already holds is the one [fingerprint] names.
     *
     * Lets the receiver skip a multi-megabyte write and a typeface rebuild for a re-delivery of the
     * same font, which is the ordinary case: the phone republishes the item once per process start
     * so a watch that missed the original import still gets it.
     */
    fun holds(fingerprint: String): Boolean =
            fingerprint.isNotEmpty() && storedFingerprint == fingerprint && isAvailable()

    /** Even a return to the font already on disk supersedes an in-flight replacement. */
    fun nextUpdate(): Long = updates.next()

    fun store(context: Context, input: InputStream, fingerprint: String, version: Long): Boolean {
        return try {
            updates.store(version, input, fontFile(context)) {
                storedFingerprint = fingerprint
                invalidateCaches()
            }
        } catch (e: IOException) {
            Timber.w(e, "Could not store the received user font")
            false
        }
    }

    /** Removes the font, after the phone reports that the user cleared theirs. */
    fun clear(context: Context, version: Long): Boolean = updates.commit(version) {
        val file = fontFile(context)
        val removed = file.delete()
        storedFingerprint = null
        invalidateCaches()
        removed
    }

    private fun invalidateCaches() {
        cachedTypeface = null
        cachedFamily = null
        cachedTypefaceKey = null
        cachedFamilyKey = null
        revision++
    }

    /**
     * The imported font as a Compose [FontFamily], or null when this watch has none.
     *
     * `Font(File)` is API 26 and this module's `minSdk` is 26, so no version guard is needed - but
     * note that it is the *file* overload deliberately: the resource overload cannot see a file
     * that was not compiled into the APK, which is the entire point here.
     */
    fun fontFamily(): FontFamily? {
        revision
        val context = appContext ?: return null
        val file = fontFile(context)
        if (!file.isFile || file.length() == 0L) return null
        val key = "${file.length()}:${file.lastModified()}"
        cachedFamily?.takeIf { cachedFamilyKey == key }?.let { return it }
        val family = try {
            FontFamily(Font(file))
        } catch (e: Exception) {
            // A font the phone accepted can still fail here if the transfer truncated it. Falling
            // back rather than throwing keeps a corrupted delivery from taking down the face.
            Timber.w(e, "Stored user font could not be loaded as a Compose family")
            null
        }
        cachedFamily = family
        cachedFamilyKey = key.takeIf { family != null }
        return family
    }

    /** [fontFamily]'s [Typeface] counterpart, for the View-based classic and matejdro faces and the
     *  seek/volume readouts. Null resolves the same way an unknown catalog key does. */
    fun typeface(): Typeface? {
        revision
        val context = appContext ?: return null
        val file = fontFile(context)
        if (!file.isFile || file.length() == 0L) return null
        val key = "${file.length()}:${file.lastModified()}"
        cachedTypeface?.takeIf { cachedTypefaceKey == key }?.let { return it }
        val typeface = try {
            Typeface.createFromFile(file)
        } catch (e: RuntimeException) {
            Timber.w(e, "Stored user font could not be loaded as a Typeface")
            null
        }
        cachedTypeface = typeface
        cachedTypefaceKey = key.takeIf { typeface != null }
        return typeface
    }
}
