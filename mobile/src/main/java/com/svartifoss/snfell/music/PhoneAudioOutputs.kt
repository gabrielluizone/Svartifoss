package com.svartifoss.snfell.music

import android.app.AppOpsManager
import android.content.Context
import android.media.MediaRoute2Info
import android.media.MediaRouter2
import android.media.RouteDiscoveryPreference
import android.os.Build
import android.os.Process
import androidx.annotation.RequiresApi
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber

/** A place the sound of the playing app can come out of. */
internal data class AudioOutput(val id: String, val name: String, val kind: Kind, val selected: Boolean) {
    enum class Kind { PHONE, HEADPHONES, SPEAKER }

    companion object {
        /**
         * What the watch lists: the one in use first, and one row per device. A device that several
         * apps can play to is reported once by each of them, under the same name.
         */
        fun offer(found: List<AudioOutput>): List<AudioOutput> =
                found.sortedByDescending { it.selected }.distinctBy { it.name.trim().lowercase() }
    }
}

/**
 * Lists where the playing app's sound can go and moves it there, for the watch.
 *
 * Android 15 lets the app of a paired watch route other apps' media (`MEDIA_ROUTING_CONTROL`). The
 * access comes with the role the person gives in [WatchAudioAccess]. Only one app's routes are held
 * at a time, and only for as long as somebody can be looking at the list: finding devices costs
 * battery, which is why nothing here runs until the watch asks.
 */
internal class PhoneAudioOutputs(private val context: Context, private val scope: CoroutineScope) {
    private var routes: AppRoutes? = null
    private var closing: Job? = null

    /** The outputs of [packageName], or null when Android refuses to tell. */
    suspend fun of(packageName: String): List<AudioOutput>? {
        if (Build.VERSION.SDK_INT < 35) return null
        val routes = open(packageName) ?: return null
        delay(FIND_MS)
        return AudioOutput.offer(routes.outputs())
    }

    /** Moves the sound of [packageName] to [id] and says whether it got there. */
    suspend fun moveTo(packageName: String, id: String): Boolean {
        if (Build.VERSION.SDK_INT < 35) return false
        val routes = open(packageName) ?: return false
        // Closed since the list was sent: the device has to be found again.
        if (!routes.knows(id)) delay(FIND_MS)
        return routes.moveTo(id)
    }

    fun close() {
        closing?.cancel()
        if (Build.VERSION.SDK_INT >= 35) routes?.close()
        routes = null
    }

    @RequiresApi(35)
    private fun open(packageName: String): AppRoutes? {
        closing?.cancel()
        closing = scope.launch {
            delay(KEEP_MS)
            close()
        }
        routes?.takeIf { it.packageName == packageName && !it.lost }?.let { return it }
        routes?.close()
        routes = try {
            AppRoutes(context, packageName)
        } catch (e: RuntimeException) {
            // SecurityException without the access, IllegalArgumentException for an app that is gone.
            Timber.w(e, "Could not read the audio outputs")
            null
        }
        return routes
    }

    @RequiresApi(35)
    private class AppRoutes(context: Context, val packageName: String) {
        var lost = false
            private set
        private val executor = context.mainExecutor
        private val router = MediaRouter2.getInstance(context, packageName, executor) { lost = true }
        private val found = LinkedHashMap<String, MediaRoute2Info>()
        private var moving: Pair<String, CompletableDeferred<Boolean>>? = null

        private val routeCallback = object : MediaRouter2.RouteCallback() {
            override fun onRoutesUpdated(routes: List<MediaRoute2Info>) {
                found.clear()
                routes.associateByTo(found) { it.id }
            }
        }
        private val transferCallback = object : MediaRouter2.TransferCallback() {
            override fun onTransfer(
                    oldController: MediaRouter2.RoutingController,
                    newController: MediaRouter2.RoutingController
            ) {
                val target = moving ?: return
                if (newController.selectedRoutes.any { it.id == target.first }) target.second.complete(true)
            }

            override fun onTransferFailure(requestedRoute: MediaRoute2Info) {
                moving?.takeIf { it.first == requestedRoute.id }?.second?.complete(false)
            }
        }

        init {
            router.registerRouteCallback(executor, routeCallback,
                    RouteDiscoveryPreference.Builder(emptyList(), false).build())
            router.registerTransferCallback(executor, transferCallback)
        }

        // The phone is usually locked in a pocket while the watch asks, and an ordinary search only
        // finds network speakers for an app on the screen.
        private val scan = router.requestScan(
                MediaRouter2.ScanRequest.Builder().setScreenOffScan(true).build())

        private fun all(): Map<String, MediaRoute2Info> = found + router.routes.associateBy { it.id }

        fun knows(id: String) = id in all()

        fun outputs(): List<AudioOutput> {
            val selected = selected()
            return (all().values + selected).distinctBy { it.id }.map { route ->
                AudioOutput(route.id, route.name.toString(), kindOf(route.type),
                        selected.any { it.id == route.id })
            }
        }

        /** The last controller is the one in use, the first one is the phone itself. */
        private fun selected(): List<MediaRoute2Info> =
                router.controllers.lastOrNull { !it.isReleased }?.selectedRoutes.orEmpty()

        suspend fun moveTo(id: String): Boolean {
            if (selected().any { it.id == id }) return true
            val route = all()[id] ?: return false
            val done = CompletableDeferred<Boolean>()
            moving = id to done
            return try {
                router.transferTo(route)
                withTimeoutOrNull(MOVE_MS) { done.await() } ?: selected().any { it.id == id }
            } catch (e: RuntimeException) {
                Timber.w(e, "Could not move the sound")
                false
            } finally {
                if (moving?.second === done) moving = null
            }
        }

        fun close() {
            try {
                router.cancelScanRequest(scan)
                router.unregisterRouteCallback(routeCallback)
                router.unregisterTransferCallback(transferCallback)
            } catch (e: RuntimeException) {
                Timber.w(e, "The audio outputs were already closed")
            }
        }
    }

    companion object {
        private const val FIND_MS = 1_800L
        private const val MOVE_MS = 10_000L
        private const val KEEP_MS = 60_000L

        /** Hidden from apps as a constant; the name is the one Android documents for the permission. */
        private const val ROUTING_OP = "android:media_routing_control"

        /** Whether this phone lets the app do it right now. */
        fun allowed(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < 35) return false
            val ops = context.getSystemService(AppOpsManager::class.java) ?: return false
            return try {
                ops.unsafeCheckOpNoThrow(ROUTING_OP,
                        Process.myUid(), context.packageName) == AppOpsManager.MODE_ALLOWED
            } catch (e: RuntimeException) {
                false
            }
        }

        @RequiresApi(34)
        private fun kindOf(type: Int): AudioOutput.Kind = when (type) {
            MediaRoute2Info.TYPE_BUILTIN_SPEAKER -> AudioOutput.Kind.PHONE
            MediaRoute2Info.TYPE_WIRED_HEADSET, MediaRoute2Info.TYPE_WIRED_HEADPHONES,
            MediaRoute2Info.TYPE_USB_HEADSET, MediaRoute2Info.TYPE_BLUETOOTH_A2DP,
            MediaRoute2Info.TYPE_BLE_HEADSET, MediaRoute2Info.TYPE_HEARING_AID -> AudioOutput.Kind.HEADPHONES
            else -> AudioOutput.Kind.SPEAKER
        }
    }
}
