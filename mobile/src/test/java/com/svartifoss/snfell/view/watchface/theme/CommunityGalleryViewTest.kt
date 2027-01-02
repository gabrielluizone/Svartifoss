package com.svartifoss.snfell.view.watchface.theme

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CommunityGalleryViewTest {

    @Test
    fun `the original grid stays the default and unknown values fall back to it`() {
        assertEquals(CommunityGalleryView.GRID, CommunityGalleryView.DEFAULT)
        assertEquals(CommunityGalleryView.GRID, CommunityGalleryView.fromPreference(null))
        assertEquals(CommunityGalleryView.GRID, CommunityGalleryView.fromPreference("carousel"))
    }

    @Test
    fun `every view round-trips through its stored value`() {
        CommunityGalleryView.values().forEach { view ->
            assertEquals(view, CommunityGalleryView.fromPreference(view.preferenceValue))
        }
        assertEquals(
                CommunityGalleryView.values().size,
                CommunityGalleryView.values().map { it.preferenceValue }.toSet().size)
    }

    @Test
    fun `the grid policy is unchanged`() {
        assertEquals(2, CommunityGalleryView.GRID.spanCount(viewportWidthDp = 360, fontScale = 1f))
        assertEquals(communityGallerySpanCount(600, 1f),
                CommunityGalleryView.GRID.spanCount(600, 1f))
    }

    @Test
    fun `list and showcase are one column on a phone and grow on wide screens`() {
        assertEquals(1, CommunityGalleryView.LIST.spanCount(viewportWidthDp = 411, fontScale = 1f))
        assertEquals(2, CommunityGalleryView.LIST.spanCount(viewportWidthDp = 700, fontScale = 1f))
        assertEquals(3, CommunityGalleryView.LIST.spanCount(viewportWidthDp = 1_600, fontScale = 1f))
        assertEquals(1, CommunityGalleryView.SHOWCASE.spanCount(viewportWidthDp = 411, fontScale = 1f))
        assertEquals(2, CommunityGalleryView.SHOWCASE.spanCount(viewportWidthDp = 1_600, fontScale = 1f))
    }

    @Test
    fun `mosaic fits three watches on an ordinary phone and caps at six`() {
        assertEquals(3, CommunityGalleryView.MOSAIC.spanCount(viewportWidthDp = 360, fontScale = 1f))
        assertEquals(3, CommunityGalleryView.MOSAIC.spanCount(viewportWidthDp = 411, fontScale = 1f))
        assertEquals(6, CommunityGalleryView.MOSAIC.spanCount(viewportWidthDp = 1_600, fontScale = 1f))
    }

    @Test
    fun `no view ever asks for zero columns`() {
        CommunityGalleryView.values().forEach { view ->
            listOf(1f, 1.3f, 2f).forEach { scale ->
                assertTrue("$view at $scale", view.spanCount(viewportWidthDp = 200, fontScale = scale) >= 1)
            }
        }
    }

    @Test
    fun `large text gives list rows and mosaic tiles more room`() {
        assertEquals(1, CommunityGalleryView.LIST.spanCount(viewportWidthDp = 700, fontScale = 1.3f))
        assertEquals(2, CommunityGalleryView.MOSAIC.spanCount(viewportWidthDp = 360, fontScale = 1.3f))
    }

    @Test
    fun `watch themes keep two to a row on a narrow phone and with large text`() {
        assertEquals(2, CommunityGalleryView.GRID.watchThemeSpanCount(393, 1f))
        assertEquals(2, CommunityGalleryView.GRID.watchThemeSpanCount(320, 1f))
        assertEquals(2, CommunityGalleryView.GRID.watchThemeSpanCount(360, 1.3f))
        assertEquals(1, CommunityGalleryView.GRID.watchThemeSpanCount(320, 1.3f))
        assertEquals(3, CommunityGalleryView.MOSAIC.watchThemeSpanCount(320, 1f))
        assertEquals(3, CommunityGalleryView.MOSAIC.watchThemeSpanCount(360, 1.3f))
        assertEquals(1, CommunityGalleryView.LIST.watchThemeSpanCount(393, 1f))
        assertEquals(1, CommunityGalleryView.SHOWCASE.watchThemeSpanCount(393, 1f))
    }

    /** The list's pictures are not scaled, so what the cards keep beside the watch has to add up. */
    @Test
    fun `watch themes are drawn as wide as each card shows them`() {
        val column = (393 - 14) / 2f
        assertEquals(column - 38, CommunityGalleryView.GRID.watchThemePictureDp(column), .01f)
        assertEquals(80f, CommunityGalleryView.LIST.watchThemePictureDp(379f), .01f)
        assertEquals(300f, CommunityGalleryView.SHOWCASE.watchThemePictureDp(379f), .01f)
        assertEquals(1f, CommunityGalleryView.GRID.watchThemePictureDp(0f), .01f)
        mapOf(CommunityGalleryView.GRID to 38, CommunityGalleryView.SHOWCASE to 50,
                CommunityGalleryView.MOSAIC to 22).forEach { (view, inset) ->
            val layout = watchThemeLayout(view)
            val card = Regex("layout_margin(?:Start|End)?=\"(\\d+)dp\"").findAll(
                    layout.substringBefore("<androidx.constraintlayout"))
                    .map { it.groupValues[1].toInt() }.toList()
            val picture = Regex("layout_margin(?:Start|End)=\"(\\d+)dp\"").findAll(
                    layout.substringAfter("@+id/theme_icon").substringBefore("/>"))
                    .map { it.groupValues[1].toInt() }.toList()
            val sides = card.sum() * (if (card.size == 1) 2 else 1) + picture.sum()
            assertEquals("$view", inset, sides)
        }
    }

    @Test
    fun `watch themes remember a view of their own`() {
        assertFalse(CommunityGalleryView.PREFERENCE_KEY == CommunityGalleryView.WATCH_THEMES_PREFERENCE_KEY)
    }

    /** As for the gallery: one holder binds the four cards of Watch themes. */
    @Test
    fun `every card of watch themes declares the views the shared holder binds`() {
        val required = listOf("theme_card", "theme_icon", "theme_name", "theme_subtitle",
                "theme_favorite", "theme_more")
        CommunityGalleryView.values().forEach { view ->
            val layout = watchThemeLayout(view)
            required.forEach { id ->
                assertTrue("$view should declare @+id/$id", layout.contains("@+id/$id\""))
            }
        }
    }

    private fun watchThemeLayout(view: CommunityGalleryView): String {
        val name = if (view == CommunityGalleryView.LIST) "item_watch_theme"
                else "item_watch_theme_${view.preferenceValue}"
        return File(resourceDirectory(), "layout/$name.xml").readText()
    }

    /**
     * One holder binds every view, and it reads these ids with non-null types, so a card layout
     * that dropped one would crash the gallery the moment that view was picked.
     */
    @Test
    fun `every card layout declares the views the shared holder binds`() {
        val required = listOf(
                "community_theme_card",
                "community_theme_artwork",
                "community_theme_preview",
                "community_theme_screenshot",
                "community_theme_preview_placeholder",
                "community_theme_preview_loading",
                "community_theme_name",
                "community_theme_byline",
                "community_theme_likes",
                "community_theme_downloads",
                "community_theme_status",
                "community_theme_installed_marker")
        listOf(
                "item_community_theme_card.xml",
                "item_community_theme_list.xml",
                "item_community_theme_showcase.xml",
                "item_community_theme_mosaic.xml"
        ).forEach { name ->
            val layout = File(resourceDirectory(), "layout/$name").readText()
            required.forEach { id ->
                assertTrue("$name should declare @+id/$id", layout.contains("@+id/$id\""))
            }
            assertTrue("$name should wait with music bars",
                    layout.contains("com.svartifoss.snfell.view.MusicLoadingBarsView"))
            assertFalse("$name should not expose a circular ProgressBar",
                    layout.contains("<ProgressBar"))
            assertTrue("$name should keep the saved marker's spoken label",
                    layout.contains("android:contentDescription=\"@string/online_theme_installed\""))
        }
    }

    @Test
    fun `the view chip opens the shared single-choice dialog and is never drawn as a filter`() {
        val gallery = File(sourceDirectory(),
                "com/svartifoss/snfell/view/watchface/theme/OnlineThemesActivity.kt").readText()
        assertTrue(gallery.contains("galleryViewChip.setOnClickListener { showGalleryViewDialog() }"))
        assertTrue(gallery.contains("styleFilterChip(galleryViewChip, selected = false)"))
        assertTrue(gallery.contains("CommunityGalleryView.PREFERENCE_KEY"))
    }

    private fun resourceDirectory(): File = listOf(
            File("src/main/res"),
            File("mobile/src/main/res")
    ).firstOrNull(File::isDirectory) ?: error("Could not find mobile resources")

    private fun sourceDirectory(): File = listOf(
            File("src/main/java"),
            File("mobile/src/main/java")
    ).firstOrNull(File::isDirectory) ?: error("Could not find mobile sources")
}
