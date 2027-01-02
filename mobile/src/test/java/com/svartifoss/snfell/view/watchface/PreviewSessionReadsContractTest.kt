package com.svartifoss.snfell.view.watchface

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The preview follows the session through its callbacks. Reading it on every tick works just as
 * well to look at, and costs hundreds of calls to another process a minute, each metadata read
 * with a new copy of the cover.
 */
class PreviewSessionReadsContractTest {

    private val fragment: String = run {
        val relative = "src/main/java/com/svartifoss/snfell/view/watchface/WatchFaceFragment.kt"
        listOf(File(relative), File("mobile/$relative")).first { it.isFile }.readText()
    }

    private fun body(from: String) = fragment.substringAfter(from).substringBefore("\n    }\n")

    @Test
    fun aTickAsksTheSessionNothing() {
        val sessionRead = Regex("""(mediaController|controller)\??\.(playbackState|metadata)""")
        for (part in listOf("private val playbackTick = object", "private fun pushPlayback()",
                "private fun restartPlaybackTicker()")) {
            assertEquals(part, null, sessionRead.find(body(part))?.value)
        }
    }

    @Test
    fun theSameCoverIsHandedOnAsTheSameBitmap() {
        assertTrue(body("private fun pushNowPlaying(").contains("val art = keepIfSame("))
    }

    @Test
    fun zoomInheritsTheWatchWithoutWaitingForAnotherReport() {
        val opening = body("private fun openFullScreenPreview()")
        assertTrue(opening.contains("large.mirrorPreview(docked)"))
        val relative = "src/main/java/com/svartifoss/snfell/view/watchface/WatchPreviewView.kt"
        val view = listOf(File(relative), File("mobile/$relative")).first { it.isFile }.readText()
        assertTrue(view.substringAfter("fun mirrorPreview(").substringBefore("\n    }")
                .contains("copyLiveContentFrom(source)"))
        val copy = view.substringAfter("fun copyLiveContentFrom(").substringBefore("\n    }")
        for (dimension in listOf("deviceWidthDp", "deviceHeightDp", "deviceRound")) {
            assertTrue(copy.contains("$dimension = source.$dimension"))
        }
    }
}
