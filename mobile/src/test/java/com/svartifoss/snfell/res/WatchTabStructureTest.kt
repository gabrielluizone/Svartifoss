package com.svartifoss.snfell.res

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

/**
 * The Watch tab's structure, as it lives in XML: the two orientations of its layout, the order of
 * its categories, and the house rule its Home layouts follow.
 *
 * WatchFaceFragment reaches both orientations of `fragment_watch_face.xml` through one binding, so
 * an id that exists in only one of them is a view the code silently does not find on rotation.
 */
class WatchTabStructureTest {

    private companion object {
        /** The rule between the preview and the pages, which only the side-by-side layout draws. */
        val LANDSCAPE_ONLY_IDS = setOf("watch_preview_divider")

        val HOME_LAYOUTS = listOf("pref_home_themes.xml", "pref_home_quick.xml", "pref_home_areas.xml", "item_watch_look.xml",
                "item_watch_area.xml")
    }

    private fun res(path: String): File =
            File("src/main/res/$path").takeIf { it.exists() } ?: File("mobile/src/main/res/$path")

    private fun ids(file: File): Set<String> =
            Regex("""android:id="@\+id/([^"]+)"""").findAll(file.readText())
                    .map { it.groupValues[1] }
                    .toSet()

    @Test
    fun `both orientations of the Watch tab declare the same ids`() {
        val portrait = ids(res("layout/fragment_watch_face.xml"))
        val landscape = ids(res("layout-land/fragment_watch_face.xml")) - LANDSCAPE_ONLY_IDS
        assertTrue("fragment_watch_face.xml should declare ids", portrait.size > 5)
        if (portrait != landscape) {
            fail("fragment_watch_face.xml and its layout-land twin disagree.\n" +
                    "  Only in portrait: ${(portrait - landscape).sorted()}\n" +
                    "  Only in landscape: ${(landscape - portrait).sorted()}")
        }
    }

    @Test
    fun `the watch editor gives the space below the tabs to the settings`() {
        for (layout in listOf("layout", "layout-land")) {
            val views = ids(res("$layout/fragment_watch_face.xml"))
            assertTrue(views.containsAll(setOf("watch_tabs", "watch_pager")))
            assertTrue("Extra description in $layout", "watch_section_description" !in views)
        }
    }

    /** Home is the first thing on screen, so it is the first thing in the file. */
    @Test
    fun `the home category is the first category of the watch settings`() {
        val first = Regex("""<PreferenceCategory\s+[^>]*?android:key="([^"]+)"""")
                .find(res("xml/watch_face_settings.xml").readText())
                ?.groupValues?.get(1)
        assertEquals("cat_wf_home_editor", first)
    }

    /** Both lists are pages of one pager, so a swipe reaches either, with Customize first. */
    @Test
    fun `customize and quick adjustments are pages below the theme strip with customize first`() {
        assertTrue(ids(res("layout/pref_home_pages.xml")).containsAll(setOf("home_tabs", "home_pager")))
        assertTrue("home_tabs" !in ids(res("layout/pref_home_themes.xml")))
        val pages = File("src/main/java/com/svartifoss/snfell/view/watchface/home/WatchHomePages.kt")
                .readText()
        assertTrue(pages.contains(
                "if (position == 0) R.string.watch_home_areas_title else R.string.watch_home_quick_title"))
        assertTrue(pages.contains("listOf(R.layout.pref_home_areas, R.layout.pref_home_quick)"))
    }

    @Test
    fun `both tabs use the same list and the On screen control is a single switch target`() {
        val listStyle = """style="@style/SvtfsWatchHomeList""""
        val quick = res("layout/pref_home_quick.xml").readText()
        assertTrue(res("layout/pref_home_areas.xml").readText().contains(listStyle))
        assertTrue(quick.contains(listStyle))
        assertTrue("On screen still uses chips", "ChipGroup" !in quick)
        val element = res("layout/item_watch_element.xml").readText()
        assertEquals(1, element.split("""android:clickable="true"""").size - 1)
        assertTrue("an element's name wraps", element.contains("""android:maxLines="1""""))
        val toggle = res("layout/editor_row_switch.xml").readText()
        assertTrue(toggle.contains("""android:clickable="false""""))
        assertTrue(toggle.contains("""android:importantForAccessibility="no""""))
    }

    @Test
    fun `title and description center as one block with the control beside them`() {
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(res("layout/editor_setting_row.xml")).documentElement
        fun byId(id: String): Element {
            val nodes = root.getElementsByTagName("*")
            return (0 until nodes.length).map { nodes.item(it) as Element }
                    .single { it.getAttribute("android:id") == "@+id/$id" }
        }
        val title = byId("editor_row_title")
        val pair = title.parentNode as Element
        assertEquals(pair, byId("editor_row_description").parentNode)
        assertEquals("com.svartifoss.snfell.view.CenteredTextBlock", pair.tagName)
        assertEquals("vertical", pair.getAttribute("android:orientation"))
        assertEquals("wrap_content", pair.getAttribute("android:layout_height"))
        assertTrue(!title.hasAttribute("android:minHeight") && !pair.hasAttribute("android:minHeight"))
        assertEquals(root, pair.parentNode)
        assertEquals(root, byId("editor_row_chevron").parentNode)
        assertEquals(root, byId("editor_row_switch").parentNode)
        assertEquals("horizontal", root.getAttribute("android:orientation"))
        assertEquals("center_vertical", root.getAttribute("android:gravity"))
        assertEquals(root.getAttribute("android:paddingTop"), root.getAttribute("android:paddingBottom"))
    }

    @Test
    fun `shared text blocks do not compensate for font padding with negative margins`() {
        val negativeMargin = Regex("""android:layout_margin(Top|Bottom)="-""")
        listOf("editor_setting_row", "pref_item", "pref_switch_item", "item_action",
                "item_quick_panel_slot", "fragment_action_list").forEach { name ->
            val xml = res("layout/$name.xml").readText()
            assertTrue("$name opts out of the shared typography", "@style/SvtfsRowSummary" in xml)
            assertTrue("$name shifts its text", !negativeMargin.containsMatchIn(xml))
        }
    }

    /** The house rule: an indeterminate wait is MusicLoadingBarsView, never a stock ProgressBar. */
    @Test
    fun `no home layout uses a stock progress bar`() {
        HOME_LAYOUTS.forEach { name ->
            val text = res("layout/$name").readText()
            assertTrue("$name declares a ProgressBar", "<ProgressBar" !in text)
        }
    }
}
