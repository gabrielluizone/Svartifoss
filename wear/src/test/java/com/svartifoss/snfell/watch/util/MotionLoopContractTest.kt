package com.svartifoss.snfell.watch.util

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Every loop that keeps asking the watch for frames has to ask [WatchMotion] first.
 *
 * A loop like that costs battery for as long as its screen is on, whether or not anyone wants it:
 * battery saver no longer switches animations off by itself, and "remove animations" only reaches
 * the ones Compose or the framework drive. Nothing about a new loop that forgets this looks wrong,
 * so it is pinned as a sweep over the sources.
 */
class MotionLoopContractTest {

    private companion object {
        const val ROOT = "src/main/java/com/svartifoss/snfell/watch"

        /** What a loop is made of. One-shot animations (a press, a cover fading in) end by
         *  themselves and are left alone. */
        val LOOPS = listOf(
                "withFrameNanos", "withFrameMillis", "rememberInfiniteTransition(",
                "infiniteRepeatable(", "WaveClock()", "postInvalidateDelayed(",
                "ValueAnimator.INFINITE", "Animation.INFINITE")

        /** Every file that has one today, so a new one is noticed by name. */
        val KNOWN = setOf(
                "view/OutlineTextView.kt",
                "view/WaveFrames.kt",
                "view/compose/TrackMarquee.kt",
                "view/compose/WatchScreenChrome.kt",
                "view/face/ChatFace.kt",
                "view/face/CuratedPlayerFaces.kt",
                "view/face/ExpressiveFace.kt",
                "view/face/MetadataFace.kt",
                "view/face/SceneFace.kt")

        /** The bars of the loading states: [WatchMotion] says why those keep moving, so their one
         *  owner takes the decision as a parameter instead. */
        const val EQUALIZER = "view/compose/WatchScreenChrome.kt"
    }

    @Test
    fun everyLoopAsksBeforeItRuns() {
        val looping = sources().filter { (_, code) -> LOOPS.any { it in code } }

        assertEquals(
                "A file gained or lost a frame loop. Give a new one a condition on WatchMotion " +
                        "(decoration for motion that says nothing, batterySaver for motion that " +
                        "is information) and add the file here.",
                KNOWN, looping.keys)
        val silent = looping.filterKeys { it != EQUALIZER }
                .filterValues { "WatchMotion." !in it }
                .keys
        assertTrue("These loops never ask WatchMotion whether they may run: $silent",
                silent.isEmpty())
    }

    @Test
    fun theBarsBesideThePlayingTrackAreNotALoadingState() {
        val queue = sources().getValue("view/queue/QueueScreen.kt")

        assertTrue(
                "The queue's marker says nothing by moving, so it rests with the music and with " +
                        "WatchMotion.decoration.",
                Regex("""EqualizerBars\([^)]*moving = musicPlaying && WatchMotion\.decoration""")
                        .containsMatchIn(queue))
        assertTrue(
                "Holding the bars still is what `moving` is for.",
                "LaunchedEffect(moving)" in sources().getValue(EQUALIZER))
    }

    /**
     * What follows the position of the song is a loop too, though none of its words say so: it is
     * aimed again at every sample, and the ease lasts until the next one.
     */
    @Test
    fun whatFollowsTheLineBeingSungRestsWithBatterySaver() {
        val code = sources()
        val bars = code.filterValues { "LyricsParser.lineProgress(" in it }

        assertEquals("Draw the bar under a line with rememberLineProgress, and add the file here.",
                setOf("view/face/VerseFace.kt", "view/lyrics/LyricsScreen.kt"), bars.keys)
        bars.forEach { (file, source) ->
            assertTrue("$file eases its bar by itself", "rememberLineProgress(" in source)
            assertFalse("$file eases its bar by itself", Regex(
                    """animateFloatAsState\(\s*(targetValue = )?(lineProgress|rawFraction|progress)""")
                    .containsMatchIn(source))
        }
        listOf("view/DrawnProgress.kt", "view/compose/KaraokeLyricLine.kt").forEach {
            assertTrue("$it never rests",
                    "if (WatchMotion.batterySaver) snap() else" in code.getValue(it))
        }
    }

    /** Path under the watch package to the code without its comments. */
    private fun sources(): Map<String, String> {
        val root = listOf(File(ROOT), File("wear/$ROOT")).firstOrNull { it.isDirectory }
                ?: throw AssertionError("Watch sources not found from ${File(".").absolutePath}")
        return root.walkTopDown()
                .filter { it.isFile && it.extension == "kt" }
                .associate { file ->
                    file.relativeTo(root).invariantSeparatorsPath to file.readText()
                            .replace(Regex("""/\*.*?\*/""", RegexOption.DOT_MATCHES_ALL), "")
                            .lineSequence()
                            .filterNot {
                                it.trimStart().startsWith("//") || it.startsWith("import ")
                            }
                            .joinToString("\n")
                }
    }
}
