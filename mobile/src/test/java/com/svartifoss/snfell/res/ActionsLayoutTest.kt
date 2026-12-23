package com.svartifoss.snfell.res

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.w3c.dom.Element

class ActionsLayoutTest {
    private fun view(layout: String, id: String): Element {
        val path = "src/main/res/layout/$layout.xml"
        val file = File(path).takeIf { it.exists() } ?: File("mobile/$path")
        val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(file).getElementsByTagName("*")
        return (0 until nodes.length).map { nodes.item(it) as Element }
                .single { it.getAttribute("android:id") == "@+id/$id" }
    }

    @Test
    fun pasteLabelUsesTheSameCenterAsTheLinkIcon() {
        val button = view("fragment_saved_shortcuts", "button_paste")
        assertEquals("false", button.getAttribute("android:includeFontPadding"))
        assertEquals("center", button.getAttribute("android:gravity"))
        assertEquals(button.getAttribute("android:insetTop"), button.getAttribute("android:insetBottom"))
    }

    @Test
    fun menuMembershipIsAnIconWithAnAccessibleLabelInBothPlaces() {
        for ((layout, id) in listOf("item_playlist_shortcut" to "shortcut_in_menu",
                "sheet_streaming_link" to "sheet_in_menu")) {
            val marker = view(layout, id)
            assertEquals("@drawable/ic_playlist_add_check", marker.getAttribute("android:src"))
            assertEquals("@string/add_menu_in_menu", marker.getAttribute("android:contentDescription"))
            assertFalse(marker.hasAttribute("android:text"))
        }
    }
}
