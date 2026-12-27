package com.svartifoss.snfell.notifications

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * "Force stop" takes the notification listener down, and nothing on the way out may ask for it back.
 *
 * The music service ends in the same gesture. As it goes it gives up the player's icons and the
 * covers of the notifications, and each of those looks again at who still needs the listener. With
 * the settings a new install has, somebody always does, so the listener was asked for again after it
 * had been unbound, and the system started the process a moment after it was killed to connect it.
 *
 * A source sweep: Android's notification service is on the other side of every call, and the failure
 * is a request made from one more place.
 */
class ListenerBindingContractTest {
    private val sources = listOf(File("src"), File("mobile/src")).first { it.isDirectory }
    private val listener = File(sources, "main/java/com/svartifoss/snfell/NotificationService.kt").readText()
    private val music = File(sources, "main/java/com/svartifoss/snfell/music/MusicService.kt").readText()

    /** From [signature] to the end of what it declares, which is the next line that is not deeper. */
    private fun declaration(source: String, signature: String): String {
        val lines = source.lines()
        val start = lines.indexOfFirst { it.contains(signature) }
        assertTrue("'$signature' is gone", start >= 0)
        val indent = lines[start].takeWhile { it == ' ' }.length
        val end = (start + 1 until lines.size).first { index ->
            val line = lines[index]
            line.isBlank() || (line.takeWhile { it == ' ' }.length <= indent && !line.trim().startsWith(")"))
        }
        return lines.subList(start, end + 1).joinToString("\n")
    }

    @Test
    fun onlyOnePlaceAsksForTheListenerAndItAsksWhoNeedsItFirst() {
        val requests = sources.walkTopDown().filter { it.extension == "kt" && "/test" !in it.path }
                .flatMap { file -> Regex("""\brequestRebind\(""").findAll(file.readText()).map { file.name } }
                .toList()
        assertEquals(listOf("NotificationService.kt"), requests)
        assertTrue(Regex("""if \(isNeeded\([^{]*\) \{\s*requestRebind\(""")
                .containsMatchIn(declaration(listener, "fun updateQuickActionsBinding(")))
    }

    @Test
    fun nobodyNeedsItOnceForceStopTookItDown() {
        assertTrue(Regex("""=\s*!ending && \(""").containsMatchIn(declaration(listener, "private fun isNeeded(")))
        // A listener that connects between the unbind and the kill asks the same question.
        assertTrue(declaration(listener, "private fun shouldRun()").contains("isNeeded(preferences)"))

        val stop = declaration(listener, "fun requestUnbindNow()")
        assertTrue(stop.indexOf("ending = true") in 0 until stop.indexOf("requestUnbindSafe()"))
        assertEquals("only Force stop sets it", 1, Regex("""\bending = true""").findAll(listener).count())
    }

    @Test
    fun forceStopUnbindsBeforeTheServiceEnds() {
        val branch = music.substringAfter("if (action == ACTION_FORCE_STOP) {\n").substringBefore("killProcess(")
        assertTrue(branch.indexOf("NotificationService.requestUnbindNow()") in 0 until branch.indexOf("stopSelf()"))
    }

    /** Started, it goes on running after the system lets go of it, and nothing ever stops it. */
    @Test
    fun theListenerIsNeverStarted() {
        for (source in listOf(listener, music)) {
            assertFalse(Regex("""startService\(\s*Intent\([^)]*NotificationService::class""").containsMatchIn(source))
        }
        assertFalse(listener.contains("onStartCommand"))
    }
}
