package com.svartifoss.snfell.music

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothManager
import android.companion.AssociationInfo
import android.companion.AssociationRequest
import android.companion.BluetoothDeviceFilter
import android.companion.CompanionDeviceManager
import android.content.Context
import android.content.IntentSender
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.annotation.RequiresApi
import timber.log.Timber

/**
 * A link between this app and the watch, which the person makes in a window of the system. What
 * Android gives for it depends on the [profile] it is asked with.
 */
internal enum class CompanionLink(private val firstSdk: Int, private val profile: String?) {
    /**
     * Android 12 and later refuse to start the music service for an app that has been in the
     * background for a while, which is what a command from the watch needs on a phone that is
     * locked. An app linked to a device may start it
     * (REQUEST_COMPANION_START_FOREGROUND_SERVICES_FROM_BACKGROUND). No profile: a role would give
     * the app far more than that.
     */
    COMMANDS(Build.VERSION_CODES.S, null),

    /** The role behind [WatchAudioAccess]. It does what [COMMANDS] does too. */
    AUDIO_OUTPUT(35, AssociationRequest.DEVICE_PROFILE_WATCH);

    data class PairedDevice(val name: String, val address: String, val isWatch: Boolean)

    /** On a phone whose Android has the link and the window to make it in. */
    fun offered(context: Context): Boolean =
            Build.VERSION.SDK_INT >= firstSdk && manager(context) != null

    fun exists(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < firstSdk) return false
        val manager = manager(context) ?: return false
        return if (Build.VERSION.SDK_INT >= 33) {
            manager.myAssociations.any { it.deviceProfile == profile }
        } else {
            // Only COMMANDS gets this far before Android 15.
            addresses(manager).isNotEmpty()
        }
    }

    fun remove(context: Context) {
        if (Build.VERSION.SDK_INT < firstSdk) return
        val manager = manager(context) ?: return
        if (Build.VERSION.SDK_INT >= 33) {
            manager.myAssociations.filter { it.deviceProfile == profile }
                    .forEach { manager.disassociate(it.id) }
        } else {
            @Suppress("DEPRECATION")
            addresses(manager).forEach(manager::disassociate)
        }
    }

    /**
     * Opens the window where Android links the watch, through [launch]. [onDone] hears whether it
     * was, except before Android 13, where a window that opened answers only as an activity does.
     * The window searches for devices nearby, and a watch that is already paired does not show up
     * in a search: Android only offers one it is asked for by [address].
     */
    @RequiresApi(Build.VERSION_CODES.S)
    fun ask(activity: Activity, address: String?, launch: (IntentSender) -> Unit, onDone: (Boolean) -> Unit) {
        val request = AssociationRequest.Builder()
                .apply { profile?.let(::setDeviceProfile) }
                .setSingleDevice(address != null)
                .addDeviceFilter(BluetoothDeviceFilter.Builder().setAddress(address).build())
                .build()
        val callback = object : CompanionDeviceManager.Callback() {
            private var opened = false

            /** What Android 12 calls [onAssociationPending]. */
            @Deprecated("Deprecated in Java")
            override fun onDeviceFound(intentSender: IntentSender) {
                opened = true
                launch(intentSender)
            }

            override fun onAssociationPending(intentSender: IntentSender) = launch(intentSender)
            override fun onAssociationCreated(associationInfo: AssociationInfo) = onDone(true)
            override fun onFailure(error: CharSequence?) {
                Timber.i("No watch was linked (%s): %s", name, error)
                if (!opened) onDone(false)
            }
        }
        try {
            val manager = activity.getSystemService(CompanionDeviceManager::class.java)
            if (Build.VERSION.SDK_INT >= 33) {
                manager.associate(request, activity.mainExecutor, callback)
            } else {
                manager.associate(request, callback, Handler(Looper.getMainLooper()))
            }
        } catch (e: RuntimeException) {
            Timber.w(e, "Could not ask for the link (%s)", name)
            onDone(false)
        }
    }

    companion object {
        /** Whether [COMMANDS] has something to add: the link for the audio output does the same. */
        fun commandsNeedOne(context: Context): Boolean =
                COMMANDS.offered(context) && !AUDIO_OUTPUT.exists(context)

        /** What reading the paired devices takes. */
        @RequiresApi(Build.VERSION_CODES.S)
        const val PERMISSION = Manifest.permission.BLUETOOTH_CONNECT

        /**
         * The paired devices the watch is one of: the watches, or everything when none says it is
         * one. Needs [PERMISSION].
         */
        @SuppressLint("MissingPermission")
        fun paired(context: Context): List<PairedDevice> = try {
            val bonded = context.getSystemService(BluetoothManager::class.java)
                    ?.adapter?.bondedDevices.orEmpty()
            watchesOf(bonded.map {
                PairedDevice(it.name ?: it.address, it.address,
                        it.bluetoothClass?.majorDeviceClass == BluetoothClass.Device.Major.WEARABLE)
            })
        } catch (e: SecurityException) {
            emptyList()
        }

        internal fun watchesOf(devices: List<PairedDevice>): List<PairedDevice> =
                devices.filter { it.isWatch }.ifEmpty { devices }

        @RequiresApi(Build.VERSION_CODES.O)
        private fun manager(context: Context): CompanionDeviceManager? =
                context.getSystemService(CompanionDeviceManager::class.java)

        @Suppress("DEPRECATION")
        @RequiresApi(Build.VERSION_CODES.O)
        private fun addresses(manager: CompanionDeviceManager): List<String> = manager.associations
    }
}
