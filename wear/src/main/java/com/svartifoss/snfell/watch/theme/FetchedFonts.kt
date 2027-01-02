package com.svartifoss.snfell.watch.theme

import android.content.Context
import android.graphics.Typeface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.svartifoss.snfell.common.CatalogFontContract
import com.svartifoss.snfell.common.DeviceLocalAppearance
import com.svartifoss.snfell.common.STAGED_FONT_SUFFIX
import com.svartifoss.snfell.common.copyFontTo
import com.svartifoss.snfell.common.deleteStagedFonts
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.ConcurrentHashMap
import timber.log.Timber

/**
 * The font families this watch got from the phone (see [CatalogFontContract]), one file each.
 *
 * Holds the application context for the reason [UserFont] does: [watchFontFamily] takes none. Null
 * from either resolver means "not here (yet)", and the caller draws Google Sans.
 */
object FetchedFonts {
    /** Trying fonts out leaves files behind. Past this, the ones no setting names are deleted. */
    private const val MAX_KEPT = 16

    @Volatile
    private var directory: File? = null
    private val families = ConcurrentHashMap<String, FontFamily>()
    private val typefaces = ConcurrentHashMap<String, Typeface>()

    /** Both Compose text and scenes drawn with a Typeface need repainting on delivery.
     *  The face's state names the same font before and after, and is equal. */
    private var arrivals by mutableIntStateOf(0)

    /** Rises with every font that arrives, for drawings that have to be made again. */
    val revision: Int get() = arrivals

    fun initialize(context: Context) {
        val parent = File(context.applicationContext.filesDir, "catalogFonts")
        val current = File(parent, CatalogFontContract.REVISION.toString())
        directory = current
        parent.listFiles()?.filter { it != current }?.forEach { it.deleteRecursively() }
        current.deleteStagedFonts()
    }

    fun holds(key: String): Boolean = file(key) != null

    private fun file(key: String): File? =
            directory?.let { File(it, "$key.ttf") }?.takeIf { it.isFile }

    /** Keeps a family that arrived. False when it is not a font this watch can read. */
    @Synchronized
    fun store(key: String, input: InputStream, inUse: () -> Set<String>): Boolean {
        val folder = directory ?: return false
        val incoming = File(folder, key + STAGED_FONT_SUFFIX)
        try {
            folder.mkdirs()
            val size = incoming.outputStream().use { input.copyFontTo(it, CatalogFontContract.MAX_FONT_BYTES) }
            if (!CatalogFontContract.isAcceptableSize(size.toInt())) return false
            // Read before it takes its name, so a file under that name is always a font. Platform
            // versions differ in how they say no: an exception, or the default typeface.
            val typeface = Typeface.createFromFile(incoming)
            if (typeface == null || typeface == Typeface.DEFAULT) return false
            if (!incoming.renameTo(File(folder, "$key.ttf"))) return false
        } catch (e: IOException) {
            Timber.w(e, "Could not keep the font %s", key)
            return false
        } catch (e: RuntimeException) {
            Timber.w(e, "The phone sent a font this watch cannot read: %s", key)
            return false
        } finally {
            incoming.delete()
        }
        families.remove(key)
        typefaces.remove(key)
        arrivals++
        prune(folder, inUse, key)
        return true
    }

    @Synchronized
    internal fun removeImported(key: String) {
        require(DeviceLocalAppearance.isLibraryFont(key))
        file(key)?.delete()
        families.remove(key)
        typefaces.remove(key)
        arrivals++
    }

    private fun prune(folder: File, inUse: () -> Set<String>, arrived: String) {
        val kept = folder.listFiles().orEmpty()
        if (kept.size <= MAX_KEPT) return
        val keep = inUse() + arrived
        kept.filter { it.nameWithoutExtension !in keep }.forEach {
            it.delete()
            families.remove(it.nameWithoutExtension)
            typefaces.remove(it.nameWithoutExtension)
        }
    }

    fun fontFamily(key: String): FontFamily? {
        arrivals
        families[key]?.let { return it }
        val file = file(key) ?: return null
        // One file for both weights, like the bundled families of one weight.
        return FontFamily(Font(file, FontWeight.Normal), Font(file, FontWeight.Bold))
                .also { families[key] = it }
    }

    fun typeface(key: String): Typeface? {
        arrivals
        typefaces[key]?.let { return it }
        val file = file(key) ?: return null
        return try {
            Typeface.createFromFile(file)?.also { typefaces[key] = it }
        } catch (e: RuntimeException) {
            Timber.w(e, "Could not load the font %s", key)
            null
        }
    }
}
