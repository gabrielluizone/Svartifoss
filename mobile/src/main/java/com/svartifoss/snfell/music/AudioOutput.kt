package com.svartifoss.snfell.music

import android.bluetooth.BluetoothClass
import android.media.AudioDeviceInfo
import android.media.MediaRoute2Info

/** A place the sound of the playing app can come out of. */
internal data class AudioOutput(val id: String, val name: String, val kind: Kind, val selected: Boolean) {
    enum class Kind { PHONE, HEADPHONES, EARBUDS, SPEAKER, TV, CAR, WATCH }

    companion object {
        /**
         * What the watch lists: the one in use first, and one row per device. A device that several
         * apps can play to is reported once by each of them, under the same name.
         */
        fun offer(found: List<AudioOutput>): List<AudioOutput> =
                found.sortedByDescending { it.selected }.distinctBy { it.name.trim().lowercase() }

        /** What a Bluetooth device says it is, from its class. Most earbuds say very little. */
        fun bluetoothKind(major: Int, device: Int): Kind = when {
            major == BluetoothClass.Device.Major.WEARABLE -> Kind.WATCH
            else -> when (device) {
                BluetoothClass.Device.AUDIO_VIDEO_LOUDSPEAKER,
                BluetoothClass.Device.AUDIO_VIDEO_PORTABLE_AUDIO,
                BluetoothClass.Device.AUDIO_VIDEO_HIFI_AUDIO -> Kind.SPEAKER
                BluetoothClass.Device.AUDIO_VIDEO_CAR_AUDIO,
                BluetoothClass.Device.AUDIO_VIDEO_HANDSFREE -> Kind.CAR
                BluetoothClass.Device.AUDIO_VIDEO_VIDEO_DISPLAY_AND_LOUDSPEAKER,
                BluetoothClass.Device.AUDIO_VIDEO_VIDEO_MONITOR,
                BluetoothClass.Device.AUDIO_VIDEO_SET_TOP_BOX -> Kind.TV
                else -> Kind.EARBUDS
            }
        }

        /** The kind of a route of Android 15. [bluetooth] is what the device of that name says it
         *  is, where the phone lets the app ask. */
        fun routeKind(type: Int, bluetooth: Kind?): Kind = when (type) {
            MediaRoute2Info.TYPE_BUILTIN_SPEAKER,
            MediaRoute2Info.TYPE_REMOTE_SMARTPHONE,
            MediaRoute2Info.TYPE_REMOTE_TABLET -> Kind.PHONE
            MediaRoute2Info.TYPE_WIRED_HEADSET,
            MediaRoute2Info.TYPE_WIRED_HEADPHONES,
            MediaRoute2Info.TYPE_USB_HEADSET -> Kind.HEADPHONES
            MediaRoute2Info.TYPE_BLUETOOTH_A2DP,
            MediaRoute2Info.TYPE_BLE_HEADSET -> bluetooth ?: Kind.EARBUDS
            MediaRoute2Info.TYPE_HEARING_AID -> Kind.EARBUDS
            MediaRoute2Info.TYPE_HDMI,
            MediaRoute2Info.TYPE_HDMI_ARC,
            MediaRoute2Info.TYPE_HDMI_EARC,
            MediaRoute2Info.TYPE_REMOTE_TV,
            MediaRoute2Info.TYPE_REMOTE_GAME_CONSOLE -> Kind.TV
            MediaRoute2Info.TYPE_REMOTE_CAR -> Kind.CAR
            MediaRoute2Info.TYPE_REMOTE_SMARTWATCH -> Kind.WATCH
            else -> Kind.SPEAKER
        }
    }
}

/** An output Android says is connected, in plain values. */
internal data class ConnectedOutput(val type: Int, val name: String)

/** Where the media of the phone goes, as far as an app can tell. */
internal sealed interface MediaDestination {
    /** Android names the devices themselves (Android 13 and newer). */
    data class Devices(val devices: List<ConnectedOutput>) : MediaDestination

    data class Bluetooth(val name: String) : MediaDestination

    /** The phone's own route: whatever is plugged in, and the speaker when nothing is. */
    data object Phone : MediaDestination

    /** A route outside the phone, such as a TV it casts to. */
    data class Remote(val name: String, val isTv: Boolean) : MediaDestination

    /** The playing app sends its music somewhere by itself and nobody says where. */
    data object Unknown : MediaDestination
}

/**
 * The outputs of a phone that shows them to an app but does not let it choose one: every version
 * before Android 15, and Android 15 without the access of [WatchAudioAccess].
 */
internal object ConnectedOutputs {

    /** What the rows are called where Android has no name for the device but the phone's own. */
    class Names(val model: String, val phone: String, val wired: String)

    fun offer(
            connected: List<ConnectedOutput>,
            destination: MediaDestination,
            names: Names,
            bluetoothKinds: Map<String, AudioOutput.Kind> = emptyMap()
    ): List<AudioOutput> {
        val rows = connected.mapNotNull { row(it, names, bluetoothKinds) }
        val inUse: (Row) -> Boolean = when (destination) {
            is MediaDestination.Devices -> { row -> row.device in destination.devices }
            is MediaDestination.Bluetooth -> {
                val bluetooth = rows.filter { it.link == Link.BLUETOOTH }
                // The route carries the name the phone's owner gave the device, which the audio
                // side does not know. With one device connected there is nothing to tell apart.
                val named = bluetooth.singleOrNull { it.name.equals(destination.name, ignoreCase = true) }
                        ?: bluetooth.singleOrNull();
                { row -> row === named }
            }
            MediaDestination.Phone -> {
                val own = rows.firstOrNull { it.link == Link.CABLE } ?: rows.firstOrNull { it.link == Link.NONE };
                { row -> row === own }
            }
            is MediaDestination.Remote, MediaDestination.Unknown -> { _ -> false }
        }
        val found = rows.map { AudioOutput("${it.device.type}|${it.name}", it.name, it.kind, inUse(it)) }
        val remote = (destination as? MediaDestination.Remote)?.let {
            AudioOutput("remote|${it.name}", it.name,
                    if (it.isTv) AudioOutput.Kind.TV else AudioOutput.Kind.SPEAKER, selected = true)
        }
        return AudioOutput.offer(listOfNotNull(remote) + found)
    }

    private enum class Link { NONE, CABLE, BLUETOOTH }

    private class Row(val device: ConnectedOutput, val name: String, val kind: AudioOutput.Kind, val link: Link)

    /** Null for what music never comes out of: the earpiece, a call, the phone network. */
    private fun row(
            device: ConnectedOutput, names: Names, bluetoothKinds: Map<String, AudioOutput.Kind>
    ): Row? {
        // What has no name of its own carries the phone's.
        val own = device.name.trim().takeUnless { it.isEmpty() || it.equals(names.model, ignoreCase = true) }
        return when (device.type) {
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER ->
                Row(device, names.phone, AudioOutput.Kind.PHONE, Link.NONE)
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_USB_HEADSET ->
                Row(device, own ?: names.wired, AudioOutput.Kind.HEADPHONES, Link.CABLE)
            AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_LINE_ANALOG,
            AudioDeviceInfo.TYPE_LINE_DIGITAL, AudioDeviceInfo.TYPE_AUX_LINE, AudioDeviceInfo.TYPE_DOCK ->
                Row(device, own ?: names.wired, AudioOutput.Kind.SPEAKER, Link.CABLE)
            AudioDeviceInfo.TYPE_HDMI, AudioDeviceInfo.TYPE_HDMI_ARC, AudioDeviceInfo.TYPE_HDMI_EARC ->
                Row(device, own ?: HDMI, AudioOutput.Kind.TV, Link.CABLE)
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLE_HEADSET ->
                own?.let { Row(device, it, bluetoothKinds[it.lowercase()] ?: AudioOutput.Kind.EARBUDS, Link.BLUETOOTH) }
            AudioDeviceInfo.TYPE_BLE_SPEAKER ->
                own?.let { Row(device, it, AudioOutput.Kind.SPEAKER, Link.BLUETOOTH) }
            AudioDeviceInfo.TYPE_HEARING_AID ->
                own?.let { Row(device, it, AudioOutput.Kind.EARBUDS, Link.BLUETOOTH) }
            else -> null
        }
    }

    /** The name of the plug in every language. */
    private const val HDMI = "HDMI"
}
