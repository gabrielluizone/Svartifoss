package com.svartifoss.snfell.config

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import androidx.lifecycle.LiveData
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.wearable.*
import com.svartifoss.snfell.common.CommPaths
import com.svartifoss.snfell.common.SampledBitmaps
import com.svartifoss.snfell.util.WearableAvailability
import com.svartifoss.snfell.util.launchWithPlayServicesErrorHandling
import com.matejdro.wearutils.messages.getByteArrayAsset
import dagger.Reusable
import kotlinx.coroutines.*
import timber.log.Timber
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

    private var scope: CoroutineScope? = null
    private var refresh: Job? = null
    private val icons = WatchButtonIcons<Bitmap>()

    /**
     * Reads what the watches reported. Replaces a read that is still running, including its icons.
     *
     * Every value goes through [postValue], although this already runs on the main thread. The
     * error handling around it is for Play services, and it would also swallow an exception thrown
     * by an observer. LiveData never delivers again after one escapes from a value being set.
     */
    private fun update() {
        val active = scope ?: return
        refresh?.cancel()
        refresh = active.launchWithPlayServicesErrorHandling(context) {
            val current = try {
                dataClient.latestWatchReport()
            } catch (e: ApiException) {
                currentCoroutineContext().ensureActive()
                // A phone without the Wear service gets no other answer: no watch can report to it.
                if (value == null && WearableAvailability.isApiUnavailable(e)) postValue(null)
                throw e
            }
            val prefix = CommPaths.ASSET_WATCH_INFO_BUTTON_PREFIX + "/"
            val assets = current?.source?.assets.orEmpty().mapNotNull { (key, asset) ->
                if (!key.startsWith(prefix)) return@mapNotNull null
                val code = key.removePrefix(prefix).toIntOrNull() ?: return@mapNotNull null
                code to asset
            }.toMap()
            icons.update(assets.mapValues { it.value.id }, read = { code ->
                try {
                    // Let wearutils close the asset stream even when a live update supersedes us.
                    val bytes = withContext(NonCancellable) {
                        dataClient.getByteArrayAsset(assets.getValue(code))
                    }
                    withContext(Dispatchers.Default) {
                        SampledBitmaps.decode(bytes, SampledBitmaps.screenPx(context.resources))
                    }
                } catch (e: Exception) {
                    currentCoroutineContext().ensureActive()
                    Timber.w(e, "Could not load watch button %d", code)
                    null
                }
            }) { ready ->
                // Each view tints its own drawable. Only the immutable pixels are shared.
                postValue(current?.let {
                    WatchInfoWithIcons(it.info, ready.mapValues { (_, bitmap) ->
                        BitmapDrawable(context.resources, bitmap)
                    })
                })
            }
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
            Timber.w(e, "Failed to register Wearable data client listener")
        }
    }

    override fun onDataChanged(dataBuffer: DataEventBuffer) {
        dataBuffer.release()
        // All of the stored reports decide, not the ones in this batch. After a deletion another
        // watch may be left, and a second watch can deliver late what it reported earlier.
        update()
    }

    override fun onInactive() {
        scope?.cancel()
        scope = null
        refresh = null
        try {
            dataClient.removeListener(this)
        } catch (e: Exception) {
            Timber.w(e, "Failed to remove Wearable data client listener")
        }
    }

    override fun onActive() {
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        registerListener()
        update()
    }
}
