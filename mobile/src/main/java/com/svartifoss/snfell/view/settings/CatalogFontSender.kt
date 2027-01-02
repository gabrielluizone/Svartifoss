package com.svartifoss.snfell.view.settings

import android.content.Context
import android.net.Uri
import com.google.android.gms.wearable.Asset
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import com.svartifoss.snfell.common.CatalogFontContract
import com.svartifoss.snfell.common.CommPaths
import com.svartifoss.snfell.common.DeviceLocalAppearance
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import timber.log.Timber

/** The manifest listener and the running service may see A, B, A, B for two requests. */
internal class CatalogFontRequests {
    private val answered = LinkedHashSet<Pair<String, Int>>()

    @Synchronized
    fun firstDelivery(node: String, request: Int): Boolean {
        if (!answered.add(node to request)) return false
        if (answered.size > 32) answered.remove(answered.first())
        return true
    }
}

/**
 * Sends the watch the font families it asked for (see [CatalogFontContract]).
 *
 * One item per family and one after the other, so the one on screen, which the watch names first,
 * does not wait for the rest. Like `ShortcutTracksResponder`, it needs no music service.
 */
internal object CatalogFontSender {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Mutex()

    private val requests = CatalogFontRequests()

    fun receive(context: Context, event: MessageEvent) {
        val node = event.sourceNodeId ?: return
        if (!requests.firstDelivery(node, event.requestId)) return
        val keys = CatalogFontContract.decodeRequest(event.data)
        if (keys.isEmpty()) return
        val app = context.applicationContext
        scope.launch {
            lock.withLock {
                keys.forEach { send(app, it) }
            }
        }
    }

    /** Serialize removal with replies to requests that were already in flight. */
    fun removeImported(context: Context, key: String) {
        require(DeviceLocalAppearance.isLibraryFont(key))
        scope.launch {
            lock.withLock {
                try {
                    val node = Wearable.getNodeClient(context).localNode.await()
                    val uri = Uri.Builder().scheme("wear").authority(node.id)
                            .path(CatalogFontContract.pathFor(key)).build()
                    Wearable.getDataClient(context).deleteDataItems(uri).await()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Timber.w(e, "Could not remove a watch font")
                }
            }
        }
    }

    private suspend fun send(context: Context, key: String) {
        try {
            val bytes = if (DeviceLocalAppearance.isLibraryFont(key)) {
                UserFontStore.bytesForWatch(context, key) ?: return
            } else {
                val resource = WatchFontCatalog.bundledResourceFor(key) ?: return
                context.resources.openRawResource(resource).use { it.readBytes() }
            }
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
