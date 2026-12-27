package com.svartifoss.snfell.config

import android.content.Context
import android.net.Uri
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataItem
import com.google.android.gms.wearable.Wearable
import com.google.protobuf.InvalidProtocolBufferException
import com.svartifoss.snfell.common.CommPaths
import com.svartifoss.snfell.proto.WatchInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.tasks.await

/** Keep the source with the parsed report so only the selected watch's assets are opened. */
internal data class WatchReport<T>(val info: WatchInfo, val source: T)

internal fun <T> newestWatchReport(items: Iterable<T>, bytes: (T) -> ByteArray?): WatchReport<T>? {
    var latest: WatchReport<T>? = null
    for (item in items) {
        val data = bytes(item) ?: continue
        val info = try {
            WatchInfo.parseFrom(data)
        } catch (_: InvalidProtocolBufferException) {
            // A damaged report must not hide a valid one from another paired watch.
            continue
        }
        if (latest == null || info.time >= latest.info.time) latest = WatchReport(info, item)
    }
    return latest
}

internal suspend fun DataClient.latestWatchReport(): WatchReport<DataItem>? {
    val uri = Uri.parse("wear://*${CommPaths.DATA_WATCH_INFO}")
    // The Play services task can outlive the observer. Close its buffer even if await is cancelled.
    return getDataItems(uri, DataClient.FILTER_LITERAL).continueWith(Dispatchers.Default.asExecutor()) { task ->
        val items = task.getResult(ApiException::class.java)
        try {
            newestWatchReport(items) { it.data }?.let { it.copy(source = it.source.freeze()) }
        } finally {
            items.release()
        }
    }.await()
}

internal suspend fun reportedWatchVersion(context: Context): String? =
        Wearable.getDataClient(context).latestWatchReport()?.info
                ?.takeIf { it.hasAppVersionName() }?.appVersionName

/** The same asset id always names the same bitmap. Retain only the current report's icons. */
internal class WatchButtonIcons<T : Any> {
    private var cached = emptyMap<String, T>()

    suspend fun update(
            assets: Map<Int, String?>,
            read: suspend (Int) -> T?,
            publish: (Map<Int, T>) -> Unit
    ) {
        currentCoroutineContext().ensureActive()
        val icons = mutableMapOf<Int, T>()
        val next = mutableMapOf<String, T>()
        for ((code, id) in assets) {
            if (id.isNullOrEmpty()) continue
            val icon = cached[id] ?: continue
            icons[code] = icon
            next[id] = icon
        }
        cached = next
        // Presence and capabilities are usable before any new icon has crossed the link.
        publish(icons.toMap())
        val ready = icons.size
        for ((code, id) in assets) {
            if (code in icons) continue
            currentCoroutineContext().ensureActive()
            val icon = next[id] ?: read(code)
            currentCoroutineContext().ensureActive()
            if (icon == null) continue
            icons[code] = icon
            if (!id.isNullOrEmpty()) next[id] = icon
        }
        if (icons.size > ready) publish(icons)
    }
}
