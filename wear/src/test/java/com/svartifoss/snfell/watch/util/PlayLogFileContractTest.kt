package com.svartifoss.snfell.watch.util

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Play watch app cannot send its log, so it does not write one. The two go together. */
class PlayLogFileContractTest {
    @Test
    fun aBuildThatCannotSendItsLogDoesNotWriteIt() {
        val manifest = File("src/play/AndroidManifest.xml").readText()
        assertTrue("The Play watch app can send its log again, so it has to write it again.",
                Regex("""LogTransmitter"\s+tools:node="remove"""").containsMatchIn(manifest))
        val app = File("src/main/java/com/svartifoss/snfell/watch/SvartifossWatchApp.kt").readText()
        assertTrue(Regex("""if \(isDebuggable \|\| BuildConfig\.FLAVOR != "play"\) \{\s+val fileLogger""")
                .containsMatchIn(app))
    }
}
