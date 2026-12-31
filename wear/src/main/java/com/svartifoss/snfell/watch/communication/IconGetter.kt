package com.svartifoss.snfell.watch.communication

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.core.content.res.ResourcesCompat
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataItem
import com.svartifoss.snfell.common.BitmapBorderTrim
import com.svartifoss.snfell.common.SampledBitmaps
import com.svartifoss.snfell.common.actions.StandardIcons
import com.matejdro.wearutils.messages.getByteArrayAsset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The bitmap [dataItem] carries under [key], or null when there is none or it cannot be read.
 *  No fallback and no trimming: for the pictures that have no stand-in, like an app's glyph. */
suspend fun DataClient.getAssetBitmap(dataItem: DataItem, key: String): Bitmap? {
    val asset = dataItem.assets[key] ?: return null
    return try {
        val bytes = getByteArrayAsset(asset)
        withContext(Dispatchers.Default) {
            SampledBitmaps.decode(bytes, SampledBitmaps.screenPx(applicationContext.resources))
        }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }
}

suspend fun DataClient.getIcon(
        dataItem: DataItem,
        iconKey: String,
        actionKey: String,
        trimCoverArt: Boolean = false
): Drawable? {
    val resources = this.applicationContext.resources

    if (dataItem.assets.containsKey(iconKey)) {
        // We have override custom icon. Lets use that
        // An asset that has not reached the watch yet (phone out of range) or a malformed one
        // throws here. It must fall through to the standard icon rather than crash the
        // ViewModel scope that decodes the whole config, and the decode stays off the main
        // thread because every icon of every config passes through here.
        val iconAsset = dataItem.assets[iconKey]
        val iconBitmap = try {
            val bytes = iconAsset?.let { this.getByteArrayAsset(it) }
            withContext(Dispatchers.Default) {
                SampledBitmaps.decode(bytes, SampledBitmaps.screenPx(resources))
                        ?.let { bitmap -> if (trimCoverArt) BitmapBorderTrim.trim(bitmap) else bitmap }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }

        // A malformed/truncated Data Layer asset used to produce a BitmapDrawable containing a
        // null bitmap. That prevented every fallback and left an empty pill on screen.
        if (iconBitmap != null) {
            return BitmapDrawable(resources, iconBitmap)
        }
    }

    // We did not receive icon via bluetooth. Check if it is one of the standard icons
    // that we have pre-stored on the watch
    val iconRes = StandardIcons.getIcon(actionKey)
    val resolvedRes = if (iconRes != 0) iconRes else
        com.svartifoss.snfell.common.R.drawable.action_custom
    return ResourcesCompat.getDrawable(resources, resolvedRes, null)
}
