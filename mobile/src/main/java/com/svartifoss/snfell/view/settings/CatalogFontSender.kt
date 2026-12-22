package com.svartifoss.snfell.view.settings

import android.content.Context
import com.google.android.gms.wearable.Asset
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import com.svartifoss.snfell.common.CatalogFontContract
import com.svartifoss.snfell.common.CommPaths
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import timber.log.Timber

/**
 * Sends the watch the font families it asked for (see [CatalogFontContract]).
 *
 * One item per family and one after the other, so the one on screen, which the watch names first,
 * does not wait for the rest. Like `ShortcutTracksResponder`, it needs no music service.
 */
internal object CatalogFontSender {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Mutex()

    // The manifest listener and the running music service both receive the message.
    private var lastRequest: String? = null

    @Synchronized
    private fun firstDelivery(event: MessageEvent): Boolean {
        val id = "${event.sourceNodeId}/${event.requestId}"
        if (id == lastRequest) return false
        lastRequest = id
        return true
    }

    fun receive(context: Context, event: MessageEvent) {
        if (!firstDelivery(event)) return
        val app = context.applicationContext
        scope.launch {
            lock.withLock {
                CatalogFontContract.decodeRequest(event.data).forEach { send(app, it) }
            }
        }
    }

    private suspend fun send(context: Context, key: String) {
        val resource = WatchFontCatalog.bundledResourceFor(key) ?: run {
            Timber.i("The watch asked for a font this version does not have: %s", key)
            return
        }
        try {
            val bytes = context.resources.openRawResource(resource).use { it.readBytes() }
            val request = PutDataRequest.create(CatalogFontContract.pathFor(key)).apply {
                // New every time: a put equal to the stored one is not announced, and a watch that
                // asks does not have the file.
                data = System.currentTimeMillis().toString().toByteArray(Charsets.UTF_8)
                putAsset(CommPaths.ASSET_CATALOG_FONT, Asset.createFromBytes(bytes))
                setUrgent()
            }
            Wearable.getDataClient(context).putDataItem(request).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "Could not send the font %s", key)
        }
    }
}
