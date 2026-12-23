package com.svartifoss.snfell.config

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import androidx.lifecycle.LiveData
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.wearable.*
import com.svartifoss.snfell.common.CommPaths
import com.svartifoss.snfell.common.SampledBitmaps
import com.svartifoss.snfell.proto.WatchInfo
import com.svartifoss.snfell.util.WearableAvailability
import com.svartifoss.snfell.util.launchWithPlayServicesErrorHandling
import com.matejdro.wearutils.messages.getByteArrayAsset
import dagger.Reusable
import kotlinx.coroutines.*
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

@Reusable
class WatchInfoProvider @Inject constructor(private val context: Context) :
        // Do not publish a synthetic initial null. A connected watch's cached DataItem arrives
        // moments later; emitting null first made Settings briefly claim no watch was connected.
        LiveData<WatchInfoWithIcons?>(), DataClient.OnDataChangedListener {

    private val dataClient = Wearable.getDataClient(context)

    /**
     * Whether the phone knows that no watch has reported in. While the first answer is on its way
     * [value] is null as well, and that must not be read as a missing watch.
     */
    val noWatchReported: Boolean
        get() = isInitialized && value == null

    private var coroutineScope = CoroutineScope(Job())

    private fun parseDataItem(dataItem: DataItem?) {
        if (dataItem == null) {
            this.postValue(null)
            return
        }

        val watchInfo = WatchInfo.parseFrom(dataItem.data)

        // Presence is already known from the DataItem; icon assets are optional decoration and
        // can take noticeably longer to download. Publish the watch immediately (reusing any
        // cached icons) so Settings never interprets "icons still loading" as "disconnected".
        postValue(WatchInfoWithIcons(watchInfo, value?.icons ?: emptyMap()))

        val frozenDataItem = dataItem.freeze()
        coroutineScope.launchWithPlayServicesErrorHandling(context) {
            val icons = frozenDataItem.assets.keys
                    .filter { it.startsWith(CommPaths.ASSET_WATCH_INFO_BUTTON_PREFIX) }
                    .mapNotNull { assetPrefix ->
                        val buttonCode = assetPrefix.removePrefix(CommPaths.ASSET_WATCH_INFO_BUTTON_PREFIX + "/").toIntOrNull()
                                ?: return@mapNotNull null

                        val buttonAssetName =
                                CommPaths.ASSET_WATCH_INFO_BUTTON_PREFIX + "/" + buttonCode

                        val asset = frozenDataItem.assets[buttonAssetName] ?: return@mapNotNull null

                        val iconBytes = dataClient.getByteArrayAsset(asset)
                        val icon = SampledBitmaps.decode(iconBytes,
                                SampledBitmaps.screenPx(this@WatchInfoProvider.context.resources))

                        buttonCode to BitmapDrawable(this@WatchInfoProvider.context.resources, icon)
                    }
                    .toMap()

            postValue(WatchInfoWithIcons(watchInfo, icons))
        }
    }

    private fun retrieveCurrentValue() {
        coroutineScope.launchWithPlayServicesErrorHandling(context) {
            val items = try {
                dataClient.getDataItems(
                        Uri.parse("wear://*" + CommPaths.DATA_WATCH_INFO)
                ).await()
            } catch (e: ApiException) {
                // A phone without the Wear service gets no other answer: no watch can report to it.
                if (value == null && WearableAvailability.isApiUnavailable(e)) postValue(null)
                throw e
            }

            val latestWatchData = items.maxByOrNull { WatchInfo.parseFrom(it.data).time }
            parseDataItem(latestWatchData)
            items.release()
        }
    }

    private fun registerListener() {
        try {
            dataClient.addListener(
                    this,
                    Uri.parse("wear://*" + CommPaths.DATA_WATCH_INFO),
                    DataClient.FILTER_LITERAL
            )
        } catch (e: Exception) {
            timber.log.Timber.w(e, "Failed to register Wearable data client listener")
        }
    }

    override fun onDataChanged(dataBuffer: DataEventBuffer) {
        dataBuffer
                .filter { it.type == DataEvent.TYPE_CHANGED }
                .map { it.dataItem }
                .firstOrNull()?.also(this::parseDataItem)

        dataBuffer.release()
    }

    override fun onInactive() {
        coroutineScope.cancel()
        try {
            dataClient.removeListener(this)
        } catch (e: Exception) {
            timber.log.Timber.w(e, "Failed to remove Wearable data client listener")
        }
    }

    override fun onActive() {
        coroutineScope = CoroutineScope(Job())

        retrieveCurrentValue()
        registerListener()
    }
}
