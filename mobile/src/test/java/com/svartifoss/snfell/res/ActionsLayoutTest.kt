package com.svartifoss.snfell.res

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
    fun menuMembershipIsAnIconWithAnAccessibleLabel() {
        val marker = view("sheet_streaming_link", "sheet_in_menu")
        assertEquals("@drawable/ic_playlist_add_check", marker.getAttribute("android:src"))
        assertEquals("@string/add_menu_in_menu", marker.getAttribute("android:contentDescription"))
        assertFalse(marker.hasAttribute("android:text"))
    }

    /** It was a mark that could not be tapped, so a shortcut left the menu on the other page only. */
    @Test
    fun aSavedShortcutEntersAndLeavesTheMenuWithOneButton() {
        assertEquals("ImageButton", view("item_playlist_shortcut", "shortcut_in_menu").tagName)
    }

    /** A dragged row is drawn from a snapshot, which ignores the clip of its views, so a cover that
     *  is only clipped turns square under the finger. */
    @Test
    fun coversInListsThatCanBeReorderedAreRoundPictures() {
        val folder = File("src/main/java/com/svartifoss/snfell/view/actionlist").takeIf { it.exists() }
                ?: File("mobile/src/main/java/com/svartifoss/snfell/view/actionlist")
        for (name in listOf("ActionListFragment", "SavedShortcutsFragment")) {
            val source = File(folder, "$name.kt").readText()
            assertTrue(name, "showRoundCover(" in source)
            assertFalse(name, "clipToOutline" in source)
        }
    }

    /** TabLayout makes tabs equal again whenever the accent is applied, so doing it once was undone. */
    @Test
    fun theTabsOfTheWatchPageAreBalancedAtEveryMeasure() {
        val path = "src/main/java/com/svartifoss/snfell/view/watchface/home/WatchHomePages.kt"
        val source = (File(path).takeIf { it.exists() } ?: File("mobile/$path")).readText()
        assertTrue("balanceTabs()" in source.substringAfter("override fun onMeasure"))
    }
}
