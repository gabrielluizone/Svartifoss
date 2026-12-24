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
import android.content.Intent
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import androidx.annotation.RequiresApi
import timber.log.Timber

/**
 * The access behind [PhoneAudioOutputs]. Android gives it to the app of a watch the person picked
 * in a window of the system, and takes it back when that link is removed.
 */
internal object WatchAudioAccess {
    data class PairedDevice(val name: String, val address: String, val isWatch: Boolean)

    /** From Android 15 on, on a phone that has the window to pick a device in. */
    fun offered(context: Context): Boolean = Build.VERSION.SDK_INT >= 35 &&
            context.getSystemService(CompanionDeviceManager::class.java) != null

    /** What reading the paired devices takes. */
    @RequiresApi(31)
    const val PERMISSION = Manifest.permission.BLUETOOTH_CONNECT

    /**
     * The paired devices the watch is one of: the watches, or everything when none says it is one.
     * Needs [PERMISSION].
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

    /**
     * Opens the window where Android links the watch, through [launch]. [onDone] hears whether it
     * was. The window searches for devices nearby, and a watch that is already paired does not show
     * up in a search: Android only offers one it is asked for by [address].
     */
    @RequiresApi(35)
    fun ask(activity: Activity, address: String?, launch: (IntentSender) -> Unit, onDone: (Boolean) -> Unit) {
        val request = AssociationRequest.Builder()
                .setDeviceProfile(AssociationRequest.DEVICE_PROFILE_WATCH)
                .setSingleDevice(address != null)
                .addDeviceFilter(BluetoothDeviceFilter.Builder().setAddress(address).build())
                .build()
        val callback = object : CompanionDeviceManager.Callback() {
            override fun onAssociationPending(intentSender: IntentSender) = launch(intentSender)
            override fun onAssociationCreated(associationInfo: AssociationInfo) = onDone(true)
            override fun onFailure(error: CharSequence?) {
                Timber.i("No watch was linked for the audio output: %s", error)
                onDone(false)
            }
        }
        try {
            activity.getSystemService(CompanionDeviceManager::class.java)
                    .associate(request, activity.mainExecutor, callback)
        } catch (e: RuntimeException) {
            Timber.w(e, "Could not ask for the audio output access")
            onDone(false)
        }
    }

    /** Where Android switches the access itself on and off. */
    fun settings(context: Context): Intent = Intent("android.settings.REQUEST_MEDIA_ROUTING_CONTROL")
            .setData(Uri.fromParts("package", context.packageName, null))

    /** Removes the links to a watch, and the access with them. */
    @RequiresApi(35)
    fun giveBack(context: Context) {
        val manager = context.getSystemService(CompanionDeviceManager::class.java) ?: return
        manager.myAssociations.forEach { manager.disassociate(it.id) }
    }

    /** Whether the person has it on. After [giveBack] Android keeps the access itself until the app
     *  leaves the screen, so the link is what tells. */
    fun isOn(context: Context): Boolean =
            Build.VERSION.SDK_INT >= 35 && linked(context) && PhoneAudioOutputs.allowed(context)

    @RequiresApi(35)
    fun linked(context: Context): Boolean =
            context.getSystemService(CompanionDeviceManager::class.java)?.myAssociations.orEmpty().isNotEmpty()
}
