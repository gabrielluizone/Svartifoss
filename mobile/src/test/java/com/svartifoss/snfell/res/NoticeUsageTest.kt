package com.svartifoss.snfell.res

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/** The system's Toast and Material's Snackbar look like other apps, so the phone app has one of its own. */
class NoticeUsageTest {
    @Test
    fun `everything said in passing goes through Notice`() {
        val sources = listOf("main", "play", "github").flatMap { set ->
            File("src/$set/java").walkTopDown().filter { it.extension == "kt" }.toList()
        }
        assertTrue("No sources found", sources.isNotEmpty())
        val others = sources.filter { it.name != "Notice.kt" }
                .filter { file -> file.readText().let { "Toast.makeText" in it || "Snackbar.make" in it } }
        assertTrue("Use Notice in: ${others.map { it.name }}", others.isEmpty())
    }
}
