package com.svartifoss.snfell.watch.view

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Classic and MatejDro are drawn by Views, which the letter case of the Compose layouts never
 * reaches. The texts are kept as the song names them, because much else reads them, so each place
 * that shows one has to ask for the shown form.
 */
class ClassicLetterCaseTest {

    @Test
    fun theTwoLinesAreAlwaysShownInTheirLetterCase() {
        val path = "src/main/java/com/svartifoss/snfell/watch/view/MainActivity.kt"
        val source = listOf(File(path), File("wear/$path")).first { it.exists() }.readText()
        val shown = Regex("""binding\.text(Title|Artist)\.text = (\w+)""").findAll(source)
                .map { it.groupValues[1] to it.groupValues[2] }.toSet()
        assertEquals(setOf("Title" to "classicTitleShown", "Artist" to "classicArtistShown"), shown)
        val slid = Regex("""slideClassicTrackText\(binding\.text(Title|Artist),[^{]*\{ (\w+) \}""").findAll(source)
                .map { it.groupValues[1] to it.groupValues[2] }.toSet()
        assertEquals(setOf("Title" to "classicTitleShown", "Artist" to "classicArtistShown"), slid)
    }
}
