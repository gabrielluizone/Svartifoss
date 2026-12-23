package com.svartifoss.snfell.music

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import com.svartifoss.snfell.common.SampledBitmaps
import java.io.ByteArrayOutputStream
import java.io.IOException
import timber.log.Timber

/** A picture from the phone as the cover of a saved shortcut: square, and no larger than the
 *  covers the services send. */
object ChosenCover {
    /** Null when [uri] cannot be opened or is not a picture. Blocking. */
    fun read(context: Context, uri: Uri): ByteArray? = try {
        decode(context, uri)?.let { png(square(it)) }
    } catch (e: IOException) {
        Timber.w(e, "The picked cover could not be read")
        null
    } catch (e: RuntimeException) {
        Timber.w(e, "The picked cover could not be read")
        null
    }

    private fun decode(context: Context, uri: Uri): Bitmap? {
        val target = ShortcutArtworkFetcher.MAX_THUMBNAIL_PX
        // Turns a photo the right way up, which BitmapFactory leaves to the caller.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.setTargetSampleSize(
                        SampledBitmaps.sampleSizeFor(info.size.width, info.size.height, target))
            }
        }
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        return SampledBitmaps.decode(bytes, target)
    }

    private fun square(picture: Bitmap): Bitmap {
        val side = minOf(picture.width, picture.height)
        val cut = Bitmap.createBitmap(
                picture, (picture.width - side) / 2, (picture.height - side) / 2, side, side)
        val target = ShortcutArtworkFetcher.MAX_THUMBNAIL_PX
        return if (side <= target) cut else Bitmap.createScaledBitmap(cut, target, target, true)
    }

    private fun png(picture: Bitmap): ByteArray = ByteArrayOutputStream().use {
        picture.compress(Bitmap.CompressFormat.PNG, 100, it)
        it.toByteArray()
    }
}
