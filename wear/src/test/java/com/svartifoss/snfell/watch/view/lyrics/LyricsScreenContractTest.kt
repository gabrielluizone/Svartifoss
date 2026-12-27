package com.svartifoss.snfell.watch.view.lyrics

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The lyrics screen stays open for whole songs and keeps the display on, so what it does at every
 * position adds up. Forgetting either of these changes nothing that can be seen, which is why they
 * are read off the code.
 */
class LyricsScreenContractTest {

    private val folder = "src/main/java/com/svartifoss/snfell/watch/view/lyrics"
    private val activity = File("$folder/LyricsActivity.kt").readText()
    private val screen = File("$folder/LyricsScreen.kt").readText()

    @Test
    fun `a new position does not compose the whole screen again`() {
        assertTrue("The activity reads the position while composing",
                "val position = viewModel.positionMs.observeAsState(" in activity &&
                        "positionMs = { position.value }" in activity)
        assertTrue("The position is a number again", Regex("""positionMs: Long\b""")
                .findAll(screen).none())
        assertTrue("The current line is looked for at every position",
                "derivedStateOf { LyricsParser.indexAt(lines, positionMs()) }" in screen)
    }

    @Test
    fun `the always-on screen moves to the next line without scrolling`() {
        assertTrue(Regex("""if \(ambient\) \{\s*listState\.scrollToItem\(currentIndex\)""")
                .containsMatchIn(screen))
    }
}
