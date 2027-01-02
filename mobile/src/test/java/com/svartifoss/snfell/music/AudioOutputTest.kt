package com.svartifoss.snfell.music

import org.junit.Assert.assertEquals
import org.junit.Test

class AudioOutputTest {
    private fun output(id: String, name: String, selected: Boolean = false) =
            AudioOutput(id, name, AudioOutput.Kind.SPEAKER, selected)

    @Test
    fun theOneInUseComesFirstAndTheRestKeepTheirOrder() {
        val offered = AudioOutput.offer(listOf(
                output("phone", "Phone"), output("tv", "TV"), output("kitchen", "Kitchen", selected = true)))

        assertEquals(listOf("kitchen", "phone", "tv"), offered.map { it.id })
    }

    @Test
    fun aDeviceReportedTwiceIsOneRowAndTheOneInUseWins() {
        val offered = AudioOutput.offer(listOf(
                output("a:tv", "TV"), output("b:tv", "tv ", selected = true), output("phone", "Phone")))

        assertEquals(listOf("b:tv", "phone"), offered.map { it.id })
    }

    @Test
    fun onlyWatchesAreOfferedUnlessNoneSaysItIsOne() {
        val buds = CompanionLink.PairedDevice("Buds", "1", isWatch = false)
        val car = CompanionLink.PairedDevice("Car", "2", isWatch = false)
        val watch = CompanionLink.PairedDevice("Watch", "3", isWatch = true)

        assertEquals(listOf(watch), CompanionLink.watchesOf(listOf(buds, watch, car)))
        assertEquals(listOf(buds, car), CompanionLink.watchesOf(listOf(buds, car)))
    }
}
