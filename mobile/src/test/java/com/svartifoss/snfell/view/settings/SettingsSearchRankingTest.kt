package com.svartifoss.snfell.view.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the ranking half of the settings search - the part where the judgement calls live, kept free
 * of Android types precisely so it can be tested directly rather than through the Activity.
 */
class SettingsSearchRankingTest {

    private fun entry(
            title: String,
            summary: String = "",
            section: String = "General",
            category: String = "Appearance",
            key: String = title.lowercase().replace(' ', '_')
    ) = SettingsSearchEntry(
            key = key,
            title = title,
            summary = summary,
            sectionTitle = section,
            categoryTitle = category,
            destination = SettingsSearchDestination.Settings("general"))

    @Test
    fun `empty query returns nothing rather than everything`() {
        val entries = listOf(entry("Album art style"), entry("Accent colour"))

        assertTrue(SettingsSearchIndex.rank(entries, "").isEmpty())
        assertTrue(SettingsSearchIndex.rank(entries, "   ").isEmpty())
    }

    @Test
    fun `title matches outrank category and summary matches`() {
        val titleHit = entry("Volume step")
        val categoryHit = entry("Something else", category = "Volume")
        val sectionHit = entry("Unrelated row", section = "Volume")
        val summaryHit = entry("Another thing", summary = "Controls the volume on the watch")

        val results = SettingsSearchIndex.rank(
                listOf(summaryHit, sectionHit, categoryHit, titleHit), "volume")

        assertEquals(listOf(titleHit, categoryHit, sectionHit, summaryHit), results)
    }

    @Test
    fun `a title the query starts outranks one it merely appears in`() {
        val startsWith = entry("Clock colour")
        val contains = entry("Show clock")

        val results = SettingsSearchIndex.rank(listOf(contains, startsWith), "clock")

        assertEquals(listOf(startsWith, contains), results)
    }

    /** Extra words have to narrow the result set. Widening would make a longer, more specific
     *  query return *more* rows, which is the opposite of what typing more is for. */
    @Test
    fun `every term must match, so more words narrow the results`() {
        val both = entry("Clock colour", summary = "Colour of the clock")
        val onlyClock = entry("Clock size")

        val results = SettingsSearchIndex.rank(listOf(both, onlyClock), "clock colour")

        assertEquals(listOf(both), results)
    }

    /**
     * The app ships 13 languages; requiring diacritics to be typed exactly would make search close
     * to unusable in most of them.
     */
    @Test
    fun `matching ignores case and diacritics in both directions`() {
        val accented = entry("Reprodução", summary = "Opções de reprodução")

        assertEquals(listOf(accented), SettingsSearchIndex.rank(listOf(accented), "reproducao"))
        assertEquals(listOf(accented), SettingsSearchIndex.rank(listOf(accented), "REPRODUÇÃO"))

        val plain = entry("Reproducao")
        assertEquals(listOf(plain), SettingsSearchIndex.rank(listOf(plain), "reprodução"))
    }

    @Test
    fun `a query matching nothing returns nothing`() {
        val entries = listOf(entry("Album art style"), entry("Accent colour"))

        assertTrue(SettingsSearchIndex.rank(entries, "bluetooth").isEmpty())
    }

    @Test
    fun `section title is searchable for discoverability`() {
        val automation = entry("Open on playback", section = "Automation")
        val general = entry("App theme", section = "General")

        assertEquals(
                listOf(automation),
                SettingsSearchIndex.rank(listOf(general, automation), "automation"))
    }

    @Test
    fun `bare formatting summaries are ignored`() {
        val placeholder = entry("Typeface", summary = "%s")

        assertEquals("", SettingsSearchIndex.cleanSummary("%s"))
        assertEquals("", SettingsSearchIndex.cleanSummary(" %1\$s "))
        assertTrue(SettingsSearchIndex.rank(listOf(placeholder), "s").isEmpty())
    }

    @Test
    fun `summary prose containing a formatting token is retained`() {
        assertEquals(
                "Current value: %1\$s",
                SettingsSearchIndex.cleanSummary("Current value: %1\$s"))
        assertEquals("What it does", SettingsSearchIndex.cleanSummary("%s. What it does"))
    }

    @Test
    fun `a numeric setting is described with its value as on its page`() {
        assertEquals(
                "Closes after 10 seconds. 0 turns this off.",
                SettingsSearchIndex.withValue("Closes after <b>%1\$s seconds</b>. 0 turns this off.", "10"))
        assertEquals(
                "How opaque (10–100%). Currently 60%.",
                SettingsSearchIndex.withValue("How opaque (10–100%%). Currently <b>%1\$s%%</b>.", "60"))
        assertEquals("From 50% to 180%.", SettingsSearchIndex.withValue("From 50%% to 180%%.", "100"))
        // A stray percent sign in a translation leaves the text as it was written.
        assertEquals("Full at 100%.", SettingsSearchIndex.withValue("Full at 100%.", "5"))
    }

    /** Equal scores sort by title, so results do not reshuffle when a preference is moved in the
     *  XML - the index is built in file order, which is not a meaningful ranking. */
    @Test
    fun `ties are broken by title rather than by index order`() {
        val b = entry("Beta rows")
        val a = entry("Alpha rows")

        assertEquals(listOf(a, b), SettingsSearchIndex.rank(listOf(b, a), "rows"))
    }

    @Test
    fun `normalize strips accents and lowercases`() {
        assertEquals("reproducao", SettingsSearchIndex.normalize("Reprodução"))
        assertEquals("aeiou", SettingsSearchIndex.normalize("áéíóu"))
    }
}
