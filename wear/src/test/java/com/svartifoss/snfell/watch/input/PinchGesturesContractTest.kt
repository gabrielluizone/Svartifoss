package com.svartifoss.snfell.watch.input

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** What [PinchGestures] needs from the rest of the app. Forgetting any of it compiles and runs. */
class PinchGesturesContractTest {
    private val module = listOf(File("."), File("wear")).first { File(it, ROOT).isDirectory }
    private val sources = File(module, ROOT).walkTopDown().filter { it.extension == "kt" }
            .associate { it.name to it.readText() }

    /** Tapping the watch shakes the wrist the way a pinch does. */
    @Test
    fun everyScreenOfTheAppReportsThatItWasTouched() {
        val screens = sources.filter { (name, source) ->
            name != "UiOpenServiceConnection.kt" && source.contains("UiOpenServiceConnection(")
        }
        assertTrue("Has the sweep gone stale? Found only ${screens.keys}", screens.size >= 8)
        val silent = screens.filterValues { source ->
            !source.substringAfter("override fun onUserInteraction() {", "").substringBefore("}")
                    .contains("PinchGestures.noteUserInteraction()")
        }
        assertTrue("These screens would let a tap pass for a pinch: ${silent.keys}", silent.isEmpty())
    }

    /** Some watches leave the display in its ordinary state, and nothing else would say it. */
    @Test
    fun everyAlwaysOnDisplayIsAnnounced() {
        val ambient = sources.filterValues { it.contains("AmbientLifecycleObserver(this") }
        assertEquals(setOf("MainActivity.kt", "LyricsActivity.kt"), ambient.keys)
        ambient.forEach { (name, source) ->
            for (callback in listOf("onEnterAmbient(", "onExitAmbient(")) {
                val body = source.substringAfter("override fun $callback").substringBefore("override fun")
                assertTrue("$name: $callback has to tell the pinch",
                        body.contains("PinchGestures.refresh()"))
            }
        }
    }

    @Test
    fun theServiceStartsAndStopsIt() {
        val service = sources.getValue("WatchMusicService.kt")
        assertTrue(service.substringAfter("override fun onCreate()").substringBefore("override fun")
                .contains("PinchGestures.start(this, phoneConnection)"))
        assertTrue(service.substringAfter("override fun onDestroy()").contains("PinchGestures.stop()"))
    }

    /** The receiver that lets `adb` pinch is in debug builds only, and only the shell may use it. */
    @Test
    fun theSimulatedPinchIsDebugOnlyAndShellOnly() {
        val name = "SimulatedPinchReceiver"
        val declaration = Regex("<receiver(.*?)/>", RegexOption.DOT_MATCHES_ALL)
                .findAll(File(module, "src/debug/AndroidManifest.xml").readText())
                .map { it.groupValues[1] }.single { it.contains(name) }
        assertTrue(declaration.contains("android:permission=\"android.permission.DUMP\""))

        File(module, "src").listFiles().orEmpty().filter { it.name != "debug" && !it.name.startsWith("test") }
                .flatMap { it.walkTopDown().filter { file -> file.extension == "kt" || file.name == "AndroidManifest.xml" } }
                .forEach { assertFalse("${it.path} must not know $name", it.readText().contains(name)) }
    }

    private companion object {
        const val ROOT = "src/main/java/com/svartifoss/snfell/watch"
    }
}
