package com.svartifoss.snfell.music

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaRouter
import android.os.Build
import com.svartifoss.snfell.R
import timber.log.Timber

/**
 * Reads what the sound of the phone can come out of, for the watch to show on a phone that lets no
 * app move it ([PhoneAudioOutputs] does both on Android 15). Everything here is an answer Android
 * already has: nothing is searched for, and nothing stays open. To be used on the main thread, as
 * `MediaRouter` asks.
 */
internal class ConnectedAudioOutputs(private val context: Context) {

    /** [playsElsewhere] is the playing session saying that its volume is that of another device. */
    fun read(playsElsewhere: Boolean): List<AudioOutput> {
        val audio = context.getSystemService(AudioManager::class.java) ?: return emptyList()
        val connected = audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).map(::plain)
        return ConnectedOutputs.offer(
                connected,
                destination(audio, playsElsewhere),
                ConnectedOutputs.Names(
                        model = Build.MODEL,
                        phone = context.getString(R.string.audio_output_phone),
                        wired = context.getString(R.string.audio_output_wired)),
                BluetoothKinds.read(context))
    }

    private fun destination(audio: AudioManager, playsElsewhere: Boolean): MediaDestination {
        val route = context.getSystemService(MediaRouter::class.java)
                ?.let { router -> router.getSelectedRoute(MediaRouter.ROUTE_TYPE_LIVE_AUDIO)
                        ?.takeIf { it !== router.defaultRoute } }
        return when {
            route?.playbackType == MediaRouter.RouteInfo.PLAYBACK_TYPE_REMOTE -> MediaDestination.Remote(
                    route.name.toString(),
                    isTv = Build.VERSION.SDK_INT >= 24 &&
                            route.deviceType == MediaRouter.RouteInfo.DEVICE_TYPE_TV)
            playsElsewhere -> MediaDestination.Unknown
            Build.VERSION.SDK_INT >= 33 ->
                MediaDestination.Devices(audio.getAudioDevicesForAttributes(MUSIC).map(::plain))
            route != null -> MediaDestination.Bluetooth(route.name.toString())
            else -> MediaDestination.Phone
        }
    }

    private fun plain(device: AudioDeviceInfo) =
            ConnectedOutput(device.type, device.productName?.toString().orEmpty())

    private companion object {
        val MUSIC: AudioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
    }
}

/**
 * What the paired Bluetooth devices are, by their name. The audio side of Android says that
 * something is connected over Bluetooth and never whether it is a pair of earbuds or a car, which
 * is all the icon of a row is about.
 */
internal object BluetoothKinds {

    /** Empty where the person was never asked for the access (Android 12 and newer). */
    @SuppressLint("MissingPermission")
    fun read(context: Context): Map<String, AudioOutput.Kind> = try {
        context.getSystemService(BluetoothManager::class.java)?.adapter?.bondedDevices.orEmpty()
                .mapNotNull { device ->
                    val name = device.name ?: return@mapNotNull null
                    val type = device.bluetoothClass ?: return@mapNotNull null
                    name.trim().lowercase() to AudioOutput.bluetoothKind(type.majorDeviceClass, type.deviceClass)
                }.toMap()
    } catch (e: SecurityException) {
        Timber.d("The paired devices do not say what they are: %s", e.message)
        emptyMap()
    }
}
