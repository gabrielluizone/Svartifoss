package com.svartifoss.snfell.view

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class RowIconTest {

    // A line whose letters are 11 tall, from 20 down to 31.
    private fun top(height: Float, goesOn: Boolean) = RowIcon.top(20f, 31f, height, goesOn)

    @Test
    fun `beside a description an icon starts with the title and goes down`() {
        for (height in listOf(11f, 18f, 22f, 30f, 40f)) assertEquals(20f, top(height, goesOn = true), 0f)
    }

    @Test
    fun `beside a title alone an icon is centred on it`() {
        for (height in listOf(6f, 11f, 18f, 30f)) {
            assertEquals(25.5f, top(height, goesOn = false) + height / 2f, 0f)
        }
    }

    @Test
    fun `an icon lower than the letters is centred on the title either way`() {
        assertEquals(22.5f, top(6f, goesOn = true), 0f)
        assertEquals(22.5f, top(6f, goesOn = false), 0f)
    }

    /**
     * A row with an icon before a title and a description that is an ordinary LinearLayout centres
     * the icon on the whole block, above the title. Such a row has to be an IconRow.
     */
    @Test
    fun `every row with an icon before a title and a description places it by the title`() {
        val crooked = listOf("layout", "layout-land").flatMap { folder ->
            File("src/main/res/$folder").listFiles { file -> file.extension == "xml" }.orEmpty().toList()
        }.also { assertTrue("No layouts found", it.isNotEmpty()) }.flatMap { file ->
            val rows = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
                    .getElementsByTagName("LinearLayout")
            (0 until rows.length).map { rows.item(it) as Element }
                    .filter { it.getAttribute("android:orientation") != "vertical" }
                    .mapNotNull { row ->
                        val children = row.elements()
                        val lead = children.firstOrNull() ?: return@mapNotNull null
                        val block = children.getOrNull(1) ?: return@mapNotNull null
                        if (lead.isIcon() && block.elements().count { it.isText() } > 1) {
                            file.nameWithoutExtension
                        } else null
                    }
        }.toSet() - PICTURES - OTHERS
        assertTrue("Make these rows an IconRow: $crooked", crooked.isEmpty())
    }

    private fun Element.elements(): List<Element> =
            (0 until childNodes.length).mapNotNull { childNodes.item(it) as? Element }

    private fun Element.isIcon(): Boolean = tagName.endsWith("ImageView") || tagName == "FrameLayout" &&
            elements().let { inside -> inside.isNotEmpty() && inside.all { it.tagName.endsWith("ImageView") } }

    private fun Element.isText(): Boolean = tagName.endsWith("TextView") || tagName.endsWith("CenteredLabel")

    private companion object {
        /** What leads these rows is a picture to look at, whose size is its point: covers, the
         *  look of a theme, the three colours of a treatment. */
        val PICTURES = setOf("activity_main", "dialog_media_details", "dialog_playback_queue", "item_queue_song",
                "item_color_treatment_choice", "pref_color_editor")

        /** The head of a page, not a row of a list, and the theme lists, which have their own badge. */
        val OTHERS = setOf("activity_update", "activity_whats_new", "activity_watch_themes", "item_watch_theme")
    }
}
