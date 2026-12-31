package com.svartifoss.snfell.view.mainactivity

import com.svartifoss.snfell.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class HelpGuideTest {

    private fun cards(page: HelpPage) = HelpGuide.sections(page).flatMap { it.cards }

    @Test
    fun `both pages have sections and every section has cards`() {
        for (page in HelpPage.entries) {
            val sections = HelpGuide.sections(page)
            assertTrue("$page has no sections", sections.isNotEmpty())
            assertTrue("$page has an empty section", sections.all { it.cards.isNotEmpty() })
        }
    }

    @Test
    fun `each subject is explained once, on one page`() {
        val all = HelpPage.entries.flatMap(::cards)
        assertEquals(all.size, all.map { it.title }.toSet().size)
        assertEquals(all.size, all.map { it.description }.toSet().size)
    }

    @Test
    fun `the phone page leads to each of the app's four tabs`() {
        val steps = cards(HelpPage.PHONE).flatMap { card -> card.path.flatten() }.toSet()
        val tabs = listOf(R.string.nav_watch_face, R.string.controls_header, R.string.nav_actions,
                R.string.action_settings)
        assertTrue(tabs.all { it in steps })
    }

    @Test
    fun `the watch page covers the tiles and the complications`() {
        val titles = cards(HelpPage.WATCH).map { it.title }
        assertTrue(R.string.tutorial_tiles_title in titles)
        assertTrue(R.string.tutorial_complications_title in titles)
        assertTrue(R.string.tutorial_lesson_title in titles)
    }

    /** A card or a page that names a string the base language lacks would not build. */
    @Test
    fun `the guide's strings all exist in the base language`() {
        val base = File("src/main/res/values").listFiles { file -> file.extension == "xml" }.orEmpty()
                .joinToString("\n") { it.readText() }
        val source = File("src/main/java/com/svartifoss/snfell/view/mainactivity/HelpGuide.kt").readText() +
                File("src/main/java/com/svartifoss/snfell/quickstart/QuickStartPages.kt").readText()
        val names = Regex("""R\.string\.([a-z0-9_]+)""").findAll(source).map { it.groupValues[1] }.toSet()
        assertTrue("No strings found", names.isNotEmpty())
        val missing = names.filterNot { """name="$it"""" in base }
        assertTrue("Missing from values/: $missing", missing.isEmpty())
    }

    /** Written together with the English, so a new text is not left out of this language. */
    @Test
    fun `the help screen and the quick start are translated into Brazilian Portuguese`() {
        val base = File("src/main/res/values/help_guide_strings.xml").readText()
        val translated = File("src/main/res/values-pt-rBR/help_guide_strings.xml").readText()
        val names = Regex("""<string name="([a-z0-9_]+)"""").findAll(base).map { it.groupValues[1] }.toList()
        val missing = names.filterNot { """name="$it"""" in translated }
        assertTrue("Missing from values-pt-rBR: $missing", missing.isEmpty())
    }
}
