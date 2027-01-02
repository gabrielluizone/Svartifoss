package com.svartifoss.snfell.watch.communication

import android.content.Context
import android.net.Uri
import android.os.SystemClock
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataItem
import com.google.android.gms.wearable.DataItemAsset
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import com.matejdro.wearutils.messages.sendMessageToNearestClient
import com.svartifoss.snfell.common.CatalogFontContract
import com.svartifoss.snfell.common.CommPaths
import com.svartifoss.snfell.common.DeviceLocalAppearance
import com.svartifoss.snfell.common.FaceScopedPreferences
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.watch.config.PreferencesBus
import com.svartifoss.snfell.watch.theme.FetchedFonts
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import timber.log.Timber

/** A stored item and a live notification can describe the same revision of a font. */
internal class CatalogFontTransfers(private val holds: (String) -> Boolean) {
    private val lock = Mutex()

    suspend fun remove(key: String) {
        lock.withLock { FetchedFonts.removeImported(key) }
    }

    suspend fun receive(key: String, download: suspend () -> Unit) {
        lock.withLock {
            if (!holds(key)) download()
        }
    }
}

/**
 * What this watch asked the phone for, so the same family is not asked for again while it is on its
 * way. A request that did not leave the watch does not count: with the phone out of reach, the next
 * screen that opens has to be able to ask again.
 */
internal class CatalogFontAsks(private val pauseMs: Long) {
    private val asked = HashMap<String, Long>()

    /** Sends the first of [missing] that are due through [send], which tells whether it was sent. */
    suspend fun ask(missing: List<String>, now: Long, send: suspend (List<String>) -> Boolean): List<String> {
        val due = missing.filter { key -> asked[key]?.let { now - it > pauseMs } ?: true }
                .take(CatalogFontContract.MAX_PER_REQUEST)
        if (due.isEmpty() || !send(due)) return emptyList()
        due.forEach { asked[it] = now }
        return due
    }
}

/** Receives the font families this watch asked for (see [CatalogFontContract]). */
class CatalogFontReceiver : WearableListenerService() {

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        val changes = dataEvents.mapNotNull { event ->
            if (event.type == DataEvent.TYPE_DELETED) {
                val key = CatalogFontContract.keyFrom(event.dataItem.uri.path)
                key?.takeIf(DeviceLocalAppearance::isLibraryFont)?.let { it to null }
            } else fontIn(event.dataItem)
        }
        if (changes.isEmpty()) return
        val context = applicationContext
        scope.launch {
            changes.forEach { (key, asset) ->
                if (asset == null) transfers.remove(key) else receive(context, key, asset)
            }
        }
    }

    companion object {
        private const val ASK_AGAIN_MS = 60_000L

        /** Outlives the service, which is gone long before a font has crossed. */
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private val transfers = CatalogFontTransfers(FetchedFonts::holds)
        private val asks = CatalogFontAsks(ASK_AGAIN_MS)
        private val requests = Channel<Context>(Channel.CONFLATED)

        init {
            // Always re-read the current settings. A burst while a download runs needs one recheck.
            scope.launch {
                for (app in requests) {
                    try {
                        requestMissing(app)
                    } catch (e: Exception) {
                        currentCoroutineContext().ensureActive()
                        Timber.i("Could not ask the phone for fonts: %s", e.message)
                    }
                }
            }
        }

        /**
         * Asks the phone for the families the settings name and this watch does not have. Cheap when
         * there is none, so it runs whenever the settings change and whenever a screen opens - the
         * second for a phone that was out of reach the first time.
         */
        fun fetchMissing(context: Context) {
            requests.trySend(context.applicationContext)
        }

        private suspend fun requestMissing(app: Context) {
            val needed = missing()
            if (needed.isEmpty()) return
            readStored(app, needed.toSet())
            val asked = asks.ask(missing(), SystemClock.elapsedRealtime()) { keys ->
                // Null when no phone is connected or the link failed.
                Wearable.getMessageClient(app).sendMessageToNearestClient(
                        Wearable.getNodeClient(app),
                        CommPaths.MESSAGE_REQUEST_CATALOG_FONTS,
                        CatalogFontContract.encodeRequest(keys)) != null
            }
            if (asked.isNotEmpty()) Timber.i("Asked the phone for the fonts %s", asked)
        }

        private fun wanted(): List<String> {
            val preferences = PreferencesBus.value ?: return emptyList()
            return CatalogFontContract.wanted(preferences.all,
                    FaceScopedPreferences.scopeFor(ThemeAppearance.resolve(preferences)))
        }

        private fun missing(): List<String> = wanted().filterNot(FetchedFonts::holds)

        /** An item that arrived while its file could not be read, or before this app was reinstalled. */
        private suspend fun readStored(context: Context, needed: Set<String>) {
            val items = Wearable.getDataClient(context).getDataItems(
                    Uri.parse("wear://*${CommPaths.DATA_CATALOG_FONT_PREFIX}"),
                    DataClient.FILTER_PREFIX).await()
            val stored = try {
                items.mapNotNull { fontIn(it, needed) }
            } finally {
                items.release()
            }
            stored.forEach { (key, asset) -> receive(context, key, asset) }
        }

        /** Frozen, because the buffer it comes from is closed before the file is read. */
        private fun fontIn(item: DataItem, needed: Set<String>? = null): Pair<String, DataItemAsset>? {
            val key = CatalogFontContract.keyFrom(item.uri.path) ?: return null
            if (needed != null && key !in needed) return null
            return item.freeze().assets[CommPaths.ASSET_CATALOG_FONT]?.let { key to it }
        }

        private suspend fun receive(context: Context, key: String, asset: DataItemAsset) {
            transfers.receive(key) {
                val stored = try {
                    Wearable.getDataClient(context).getFdForAsset(asset).await().inputStream
                            ?.use { input -> FetchedFonts.store(key, input) { wanted().toSet() } } ?: false
                } catch (e: Exception) {
                    currentCoroutineContext().ensureActive()
                    Timber.i("Could not read the font %s: %s", key, e.message)
                    false
                }
                // The View layouts resolve their fonts when the settings are announced, and any
                // family still missing is asked for by the same signal.
                if (stored) PreferencesBus.value?.let { PreferencesBus.postValue(it) }
            }
        }
    }
}
