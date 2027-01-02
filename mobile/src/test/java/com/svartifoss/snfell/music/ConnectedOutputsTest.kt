package com.svartifoss.snfell.music

import android.bluetooth.BluetoothClass
import android.media.AudioDeviceInfo
import android.media.MediaRoute2Info
import com.svartifoss.snfell.music.AudioOutput.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The list of outputs on a phone that does not let an app move the sound: which rows there are,
 *  what each is called and which one is in use. */
class ConnectedOutputsTest {

    private val names = ConnectedOutputs.Names(model = "Pixel 3", phone = "Phone", wired = "Wired headphones")
    private val speaker = ConnectedOutput(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, "Pixel 3")
    private val earpiece = ConnectedOutput(AudioDeviceInfo.TYPE_BUILTIN_EARPIECE, "Pixel 3")
    private val telephony = ConnectedOutput(AudioDeviceInfo.TYPE_TELEPHONY, "Pixel 3")
    private val wired = ConnectedOutput(AudioDeviceInfo.TYPE_WIRED_HEADPHONES, "Pixel 3")
    private val buds = ConnectedOutput(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, "Galaxy Buds2")
    private val budsCall = ConnectedOutput(AudioDeviceInfo.TYPE_BLUETOOTH_SCO, "Galaxy Buds2")
    private val car = ConnectedOutput(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, "My Car")

    private fun offer(
            connected: List<ConnectedOutput>, destination: MediaDestination,
            kinds: Map<String, Kind> = emptyMap()
    ) = ConnectedOutputs.offer(connected, destination, names, kinds)

    private fun inUse(outputs: List<AudioOutput>) = outputs.filter { it.selected }.map { it.name }

    @Test
    fun `a phone with nothing connected is one row, by its own name and not its model`() {
        val outputs = offer(listOf(earpiece, speaker, telephony), MediaDestination.Phone)

        assertEquals(listOf("Phone"), outputs.map { it.name })
        assertEquals(listOf(Kind.PHONE), outputs.map { it.kind })
        assertEquals(listOf("Phone"), inUse(outputs))
    }

    @Test
    fun `a device that is two to the audio side is one row`() {
        val outputs = offer(listOf(earpiece, speaker, budsCall, buds),
                MediaDestination.Devices(listOf(buds)))

        assertEquals(listOf("Galaxy Buds2", "Phone"), outputs.map { it.name })
        assertEquals(listOf(Kind.EARBUDS, Kind.PHONE), outputs.map { it.kind })
        assertEquals(listOf("Galaxy Buds2"), inUse(outputs))
    }

    @Test
    fun `plugged in headphones take the phone's own route`() {
        val outputs = offer(listOf(speaker, wired), MediaDestination.Phone)

        assertEquals(listOf("Wired headphones", "Phone"), outputs.map { it.name })
        assertEquals(listOf("Wired headphones"), inUse(outputs))
    }

    /** With Bluetooth connected and not chosen, the phone's route is still the phone. */
    @Test
    fun `earbuds that are connected and not in use are not marked`() {
        assertEquals(listOf("Phone"), inUse(offer(listOf(speaker, buds), MediaDestination.Phone)))
    }

    @Test
    fun `a route of a name the audio side does not know is the one device there is`() {
        // The person renamed the earbuds; only the route carries that name.
        assertEquals(listOf("Galaxy Buds2"),
                inUse(offer(listOf(speaker, buds), MediaDestination.Bluetooth("Gabriel's buds"))))
        // With two of them nothing says which it is, and a guess would be a wrong answer.
        assertTrue(inUse(offer(listOf(speaker, buds, car),
                MediaDestination.Bluetooth("Gabriel's buds"))).isEmpty())
        assertEquals(listOf("My Car"), inUse(offer(listOf(speaker, buds, car),
                MediaDestination.Bluetooth("my car"))))
    }

    @Test
    fun `a television it casts to leads the list and nothing else is in use`() {
        val outputs = offer(listOf(speaker, buds), MediaDestination.Remote("Living room", isTv = true))

        assertEquals(listOf("Living room", "Phone", "Galaxy Buds2"), outputs.map { it.name })
        assertEquals(Kind.TV, outputs.first().kind)
        assertEquals(listOf("Living room"), inUse(outputs))
        assertTrue(inUse(offer(listOf(speaker), MediaDestination.Unknown)).isEmpty())
    }

    @Test
    fun `a paired device that says what it is gets its own icon`() {
        val outputs = offer(listOf(speaker, buds, car), MediaDestination.Phone, mapOf("my car" to Kind.CAR))

        assertEquals(Kind.CAR, outputs.single { it.name == "My Car" }.kind)
        assertEquals(Kind.EARBUDS, outputs.single { it.name == "Galaxy Buds2" }.kind)
    }

    @Test
    fun `every row can be told apart, also two devices of one type`() {
        val outputs = offer(listOf(speaker, buds, car), MediaDestination.Phone)
        assertEquals(outputs.size, outputs.map { it.id }.toSet().size)
    }

    @Test
    fun `a Bluetooth class says which icon, and earbuds are what says nothing`() {
        fun kind(device: Int) = AudioOutput.bluetoothKind(BluetoothClass.Device.Major.AUDIO_VIDEO, device)
        assertEquals(Kind.SPEAKER, kind(BluetoothClass.Device.AUDIO_VIDEO_PORTABLE_AUDIO))
        assertEquals(Kind.CAR, kind(BluetoothClass.Device.AUDIO_VIDEO_CAR_AUDIO))
        assertEquals(Kind.TV, kind(BluetoothClass.Device.AUDIO_VIDEO_VIDEO_DISPLAY_AND_LOUDSPEAKER))
        assertEquals(Kind.EARBUDS, kind(BluetoothClass.Device.AUDIO_VIDEO_WEARABLE_HEADSET))
        assertEquals(Kind.WATCH, AudioOutput.bluetoothKind(
                BluetoothClass.Device.Major.WEARABLE, BluetoothClass.Device.WEARABLE_WRIST_WATCH))
    }

    @Test
    fun `a route of Android 15 has the icon of what it is`() {
        assertEquals(Kind.PHONE, AudioOutput.routeKind(MediaRoute2Info.TYPE_BUILTIN_SPEAKER, null))
        assertEquals(Kind.HEADPHONES, AudioOutput.routeKind(MediaRoute2Info.TYPE_WIRED_HEADPHONES, null))
        assertEquals(Kind.EARBUDS, AudioOutput.routeKind(MediaRoute2Info.TYPE_BLUETOOTH_A2DP, null))
        assertEquals(Kind.CAR, AudioOutput.routeKind(MediaRoute2Info.TYPE_BLUETOOTH_A2DP, Kind.CAR))
        assertEquals(Kind.TV, AudioOutput.routeKind(MediaRoute2Info.TYPE_REMOTE_TV, null))
        assertEquals(Kind.WATCH, AudioOutput.routeKind(MediaRoute2Info.TYPE_REMOTE_SMARTWATCH, null))
        assertEquals(Kind.SPEAKER, AudioOutput.routeKind(MediaRoute2Info.TYPE_REMOTE_SPEAKER, null))
    }
}
