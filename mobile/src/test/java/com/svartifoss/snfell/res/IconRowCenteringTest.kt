package com.svartifoss.snfell.res

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/**
 * A plain TextView beside an icon rests a little high, because Google Sans is not centered in its
 * own line. Nothing fails when that happens, it only looks crooked, so the layouts are checked here.
 */
class IconRowCenteringTest {
    /** A badge draws its own outline around the text, and is not read against an icon. */
    private val badges = setOf("@+id/beta_badge", "@+id/list_summary")

    @Test
    fun `a text beside an icon is centered by its capitals`() {
        val layouts = File("src/main/res/layout").listFiles { file -> file.extension == "xml" }.orEmpty()
        assertTrue("No layouts found", layouts.isNotEmpty())
        val crooked = layouts.flatMap { file ->
            val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
            listOf("LinearLayout", "com.svartifoss.snfell.view.IconRow")
                    .map { document.getElementsByTagName(it) }
                    .flatMap { rows -> (0 until rows.length).map { rows.item(it) as Element } }
                    .filter { it.getAttribute("android:orientation") != "vertical" }
                    .flatMap { row ->
                        val children = (0 until row.childNodes.length)
                                .mapNotNull { row.childNodes.item(it) as? Element }
                        if (children.none { it.tagName.endsWith("ImageView") || it.tagName.endsWith("ImageButton") }) {
                            emptyList()
                        } else {
                            children.filter { it.tagName == "TextView" && it.getAttribute("android:id") !in badges }
                                    .map { "${file.name}: ${it.getAttribute("android:id")} ${it.getAttribute("android:text")}" }
                        }
                    }
        }
        assertTrue("Use CenteredLabel (or CenteredTextBlock with a description) in:\n" +
                crooked.joinToString("\n"), crooked.isEmpty())
    }
}
