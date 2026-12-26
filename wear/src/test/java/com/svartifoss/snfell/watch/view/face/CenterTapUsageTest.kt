package com.svartifoss.snfell.watch.view.face

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A tap in the middle gets one answer on every layout, and the host gives it (`CenterTapFeedback`).
 *
 * A layout that watches for the tap by itself compiles and works, and then answers in a way of its
 * own or not at all, which is how some of them showed play or pause and others nothing.
 */
class CenterTapUsageTest {

    private fun source(path: String): File =
            listOf(File("src/main/java/com/svartifoss/snfell/watch/view/$path"),
                    File("wear/src/main/java/com/svartifoss/snfell/watch/view/$path"))
                    .firstOrNull { it.exists() }
                    ?: throw AssertionError("Could not locate $path from ${File(".").absolutePath}")

    @Test
    fun onlyTheSharedTargetListensForTapsInTheMiddle() {
        val declaration = Regex("""^(?:internal |private )?fun (?:\w+\.)?(\w+)""")
        val listeners = source("face").listFiles { file -> file.extension == "kt" }!!
                .flatMap { file ->
                    val lines = file.readText().split("\n")
                    lines.indices
                            .filter { "detectTapGestures(" in lines[it] }
                            .map { index ->
                                file.name to lines.take(index).mapNotNull(declaration::find).last().groupValues[1]
                            }
                }
                .toSet()
        assertEquals(
                // The second one is the tap on Spectrum's bars, which moves the position.
                setOf("FaceChrome.kt" to "CenterTouchTarget", "CuratedPlayerFaces.kt" to "InteractiveFocus"),
                listeners)
    }

    /** The layout's own button and the circle around it that the host takes are one control. */
    @Test
    fun bothHalvesOfTheMiddleShareTheirAnswer() {
        val host = source("MainActivity.kt").readText()
        assertTrue(host.contains("override fun onCenterTouchDown() = pressCenter()"))
        assertTrue(host.contains("override fun onPlayPauseTap() = tapCenter()"))
        val zone = host.substringAfter("centerTapGestureDetector").substringBefore("override fun onDoubleTap")
        assertTrue("pressCenter()" in zone && "tapCenter()" in zone)
    }
}
