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
import com.svartifoss.snfell.common.FaceScopedPreferences
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.watch.config.PreferencesBus
import com.svartifoss.snfell.watch.theme.FetchedFonts
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import timber.log.Timber

/** Receives the font families this watch asked for (see [CatalogFontContract]). */
class CatalogFontReceiver : WearableListenerService() {

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        val arrived = dataEvents.filter { it.type == DataEvent.TYPE_CHANGED }
                .mapNotNull { fontIn(it.dataItem) }
        if (arrived.isEmpty()) return
        val context = applicationContext
        scope.launch { arrived.forEach { (key, asset) -> receive(context, key, asset) } }
    }

    companion object {
        private const val ASK_AGAIN_MS = 60_000L

        /** Outlives the service, which is gone long before a font has crossed. */
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private val lock = Mutex()
        private val asked = HashMap<String, Long>()

        /**
         * Asks the phone for the families the settings name and this watch does not have. Cheap when
         * there is none, so it runs whenever the settings change and whenever a screen opens - the
         * second for a phone that was out of reach the first time.
         */
        fun fetchMissing(context: Context) {
            val app = context.applicationContext
            scope.launch {
                lock.withLock {
                    try {
                        if (missing().isEmpty()) return@withLock
                        readStored(app)
                        val now = SystemClock.elapsedRealtime()
                        val ask = missing()
                                .filter { key -> asked[key]?.let { now - it > ASK_AGAIN_MS } ?: true }
                                .take(CatalogFontContract.MAX_PER_REQUEST)
                        if (ask.isEmpty()) return@withLock
                        Wearable.getMessageClient(app).sendMessageToNearestClient(
                                Wearable.getNodeClient(app),
                                CommPaths.MESSAGE_REQUEST_CATALOG_FONTS,
                                CatalogFontContract.encodeRequest(ask))
                        ask.forEach { asked[it] = now }
                        Timber.i("Asked the phone for the fonts %s", ask)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Timber.i("Could not ask the phone for fonts: %s", e.message)
                    }
                }
            }
        }

        private fun wanted(): List<String> {
            val preferences = PreferencesBus.value ?: return emptyList()
            return CatalogFontContract.wanted(preferences.all,
                    FaceScopedPreferences.scopeFor(ThemeAppearance.resolve(preferences)))
        }

        private fun missing(): List<String> = wanted().filterNot(FetchedFonts::holds)

        /** An item that arrived while its file could not be read, or before this app was reinstalled. */
        private suspend fun readStored(context: Context) {
            val needed = missing()
            val items = Wearable.getDataClient(context).getDataItems(
                    Uri.parse("wear://*${CommPaths.DATA_CATALOG_FONT_PREFIX}"),
                    DataClient.FILTER_PREFIX).await()
            val stored = try {
                items.mapNotNull(::fontIn).filter { (key, _) -> key in needed }
            } finally {
                items.release()
            }
            stored.forEach { (key, asset) -> receive(context, key, asset) }
        }

        /** Frozen, because the buffer it comes from is closed before the file is read. */
        private fun fontIn(item: DataItem): Pair<String, DataItemAsset>? {
            val key = CatalogFontContract.keyFrom(item.uri.path) ?: return null
            return item.freeze().assets[CommPaths.ASSET_CATALOG_FONT]?.let { key to it }
        }

        private suspend fun receive(context: Context, key: String, asset: DataItemAsset) {
            val bytes = try {
                Wearable.getDataClient(context).getFdForAsset(asset).await().inputStream
                        ?.use { it.readBytes() } ?: return
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.i("Could not read the font %s: %s", key, e.message)
                return
            }
            if (FetchedFonts.store(key, bytes, wanted().toSet())) {
                // The View layouts resolve their fonts when the settings are announced, and any
                // family still missing is asked for by the same signal.
                PreferencesBus.value?.let { PreferencesBus.postValue(it) }
            }
        }
    }
}
