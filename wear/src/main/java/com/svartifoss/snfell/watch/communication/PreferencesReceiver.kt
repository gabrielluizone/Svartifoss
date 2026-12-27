package com.svartifoss.snfell.watch.communication

import android.content.Context
import android.net.Uri
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataItem
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import com.matejdro.wearutils.preferencesync.PreferencePusher
import com.svartifoss.snfell.common.CommPaths
import com.svartifoss.snfell.common.WatchPreferenceMessage
import com.svartifoss.snfell.common.WatchPreferenceSyncProtocol
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import timber.log.Timber

/** Durable settings share the fast message path's ordering guard and atomic preference commit. */
class PreferencesReceiver : WearableListenerService() {
    override fun onDataChanged(dataEvents: DataEventBuffer) {
        applyNewest(this, dataEvents.mapNotNull { event ->
            if (event.type != DataEvent.TYPE_CHANGED ||
                    event.dataItem.uri.path != CommPaths.PREFERENCES_PREFIX) return@mapNotNull null
            decode(event.dataItem)
        })
    }

    companion object {
        /**
         * A listener hears changes only. Recover a DataItem that predates installation or whose
         * message reached the watch before the previous process stopped. A newer delivery during
         * this read still wins through the normal receiver's sequence check.
         */
        suspend fun applyStoredIfNeeded(context: Context) {
            if (!WatchPreferenceReceiver.needsStoredSnapshot(context)) return
            try {
                val items = Wearable.getDataClient(context).getDataItems(
                        Uri.parse("wear://*${CommPaths.PREFERENCES_PREFIX}"),
                        DataClient.FILTER_LITERAL).await()
                try {
                    applyNewest(context, items.mapNotNull(::decode))
                } finally {
                    items.release()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.w(e, "Could not read the stored settings")
            }
        }

        // Collapse a delivery batch before any disk writes or UI notifications. Across batches,
        // the shared guard also rejects old durable copies after a newer fast message landed.
        private fun applyNewest(context: Context, snapshots: List<ReceivedPreferenceSnapshot>) {
            snapshots.maxWithOrNull(compareBy<ReceivedPreferenceSnapshot> { it.sharedProtocol }
                    .thenBy { if (it.sharedProtocol) it.sequence else it.legacyRevision })
                    ?.let { WatchPreferenceReceiver.receive(context, it) }
        }

        private fun decode(dataItem: DataItem): ReceivedPreferenceSnapshot? = try {
            val dataMap = DataMapItem.fromDataItem(dataItem).dataMap
            val sharedSequence = dataMap.get(WatchPreferenceSyncProtocol.SEQUENCE_KEY) as? Long
            require(!dataMap.containsKey(WatchPreferenceSyncProtocol.SEQUENCE_KEY) || sharedSequence != null) {
                "Invalid preference snapshot sequence"
            }
            if (dataMap.containsKey(WatchPreferenceSyncProtocol.COMPACT_KEY)) {
                compactPreferenceSnapshot(
                        dataMap.getByteArray(WatchPreferenceSyncProtocol.COMPACT_KEY), sharedSequence)
            } else {
                val values = dataMap.keySet().mapNotNull entry@ { key ->
                    if (key == PreferencePusher.SYNC_KEYS_KEY || key == PreferencePusher.SYNC_REVISION_KEY ||
                            !WatchPreferenceReceiver.isPreferenceKey(key)) return@entry null
                    val value: Any = when (val raw = dataMap.get<Any>(key)) {
                        is Int, is Long, is Boolean, is Float, is String -> raw
                        is ArrayList<*> -> {
                            require(raw.all { it is String }) { "Unsupported preference list for $key" }
                            raw.filterIsInstance<String>().toSet()
                        }
                        else -> error("Unsupported preference type for $key")
                    }
                    key to value
                }.toMap()
                ReceivedPreferenceSnapshot(values, sharedSequence ?: Long.MIN_VALUE,
                        durable = true, sharedProtocol = sharedSequence != null,
                        legacyRevision = dataMap.getLong(PreferencePusher.SYNC_REVISION_KEY, Long.MIN_VALUE))
            }
        } catch (e: Exception) {
            Timber.w(e, "Could not decode preference DataItem")
            null
        }
    }
}

/** The outer DataItem, encoded header and shared marker must name the same revision. */
internal fun compactPreferenceSnapshot(bytes: ByteArray?, sequence: Long?): ReceivedPreferenceSnapshot {
    val snapshot = requireNotNull(WatchPreferenceMessage.decode(bytes)) {
        "Unreadable compact preference snapshot"
    }
    require(sequence == snapshot.sequence &&
            snapshot.values[WatchPreferenceSyncProtocol.SEQUENCE_KEY] == snapshot.sequence) {
        "Inconsistent compact preference snapshot sequence"
    }
    // WatchPreferenceReceiver strips transport metadata once for both delivery paths.
    return ReceivedPreferenceSnapshot(snapshot.values, snapshot.sequence, durable = true, sharedProtocol = true)
}
