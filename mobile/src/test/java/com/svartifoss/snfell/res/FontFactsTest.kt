package com.svartifoss.snfell.res

import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.TrackTimeFormat
import com.svartifoss.snfell.common.scene.FontFacts
import com.svartifoss.snfell.common.scene.SceneFaces
import com.svartifoss.snfell.common.scene.SceneLine
import com.svartifoss.snfell.common.scene.SceneMoment
import com.svartifoss.snfell.view.settings.WatchFontCatalog
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** What [FontFacts] reads out of the fonts both apps carry. */
class FontFactsTest {
    private val folder = listOf(File("src/main/res/font"), File("mobile/src/main/res/font"))
            .first { it.isDirectory }

    private fun facts(name: String) = FontFacts.read { File(folder, "$name.ttf").inputStream() }

    @Test
    fun `it knows which letters a family has`() {
        val grotesk = facts("space_grotesk_regular")
        assertTrue(grotesk.draws("Saudade Elétrica, Vol. 2 …"))
        assertTrue(grotesk.draws("Tiếng Việt"))
        assertFalse(grotesk.draws("Привет"))
        assertFalse("one letter it lacks is enough", grotesk.draws("Harbour Lights 夜"))
        assertTrue(facts("google_sans_regular").draws("Привет Αθήνα Tiếng Việt"))
    }

    @Test
    fun `what has no shape of its own does not count`() {
        // A no-break space, a joiner and the mark that asks for the plain form of a symbol.
        assertTrue(facts("bebas_neue_regular").draws("A\u00A0B\u200D C\uFE0E\n"))
        assertTrue(facts("bebas_neue_regular").draws(""))
    }

    @Test
    fun `it knows how far the axes go`() {
        val grotesk = facts("space_grotesk_regular")
        assertEquals("'wght' 600", grotesk.settings(600, width = 100f, opticalSize = null))
        assertEquals("kept to what the font has", "'wght' 700", grotesk.settings(900, 100f, null))
        // Inter has an optical size and no width.
        assertEquals("'wght' 500, 'opsz' 20", facts("inter_regular").settings(500, 80f, 20f))
        assertEquals("as the font starts", "'wght' 500, 'opsz' 14", facts("inter_regular").settings(500, 80f, null))
        assertNull("one look is all there is", facts("marcellus_regular").settings(700, 100f, null))
    }

    @Test
    fun `it reads every font there is, and each can write a track time`() {
        val fonts = folder.listFiles { file -> file.extension in setOf("ttf", "otf") }!!
        assertTrue(fonts.size > 100)
        fonts.forEach { font ->
            val facts = FontFacts.read { font.inputStream() }
            assertTrue("${font.name} has no letters", facts.draws("Abc 123"))
            assertTrue("${font.name} cannot write a track time", facts.draws("0123456789:/"))
        }
    }

    /** A sign its font lacks would put the whole line in Google Sans. */
    @Test
    fun `every family writes the time that is left in its own letters`() {
        val song = SceneMoment().apply { durationMs = 90_000L }
        val left = SceneFaces.of("satellite")!!.scene.lines(song).single { it.part == SceneLine.Part.TIME }
        val time = TrackTimeFormat.format(song.durationMs)
        assertEquals("the sign of the approved drawing", "−$time", left.text)

        val names = R.font::class.java.fields.associate { it.getInt(null) to it.name }
        val picker = File(folder, "../values").listFiles()!!.firstNotNullOf {
            Regex("<string-array name=\"wear_font_values\"[^>]*>(.*?)</string-array>", RegexOption.DOT_MATCHES_ALL)
                    .find(it.readText())?.groupValues?.get(1)
        }
        val families = Regex("<item>([^<]+)</item>").findAll(picker).map { it.groupValues[1] }
                .mapNotNull { key -> WatchFontCatalog.bundledResourceFor(key)?.let(names::get)?.let { key to it } }
                .toList()
        assertTrue(families.size > 100)
        families.forEach { (family, file) ->
            // A hyphen only where there is no minus sign. Every one of them has the hyphen.
            val sign = if (facts(file).draws("−")) "−" else "-"
            assertEquals(family, sign + time, left.timedIn(family).text)
            assertTrue(family, facts(file).draws(sign))
        }
    }

    /** One that is missing would only show as the wrong letters on the layout. */
    @Test
    fun `both apps carry the fonts of the shared layouts`() {
        val names = R.font::class.java.fields.associate { it.getInt(null) to it.name }
        val onWatch = listOf(File("../wear/src/main/res/font"), File("wear/src/main/res/font"))
                .first { it.isDirectory }
        SceneFaces.ALL.forEach { face ->
            setOf(face.font, face.clockFont, face.timeFont).filter { it != "google_sans" }.forEach { family ->
                val file = WatchFontCatalog.bundledResourceFor(family)?.let(names::get)
                assertNotNull("the phone has no file for $family", file)
                assertTrue("the watch has no file for $family", File(onWatch, "$file.ttf").exists())
            }
        }
    }
}
