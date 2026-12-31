package com.svartifoss.snfell.res

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * `svtfs_accent` is the accent on screen, not a fixed green: AccentResources puts the accent the
 * user sees in its place in every activity (Android 11+), so the text cursor, the selection
 * handles, every mark the theme draws and every layout naming the colour follow the accent.
 * What has to stay green whatever the accent names `svtfs_brand` instead.
 */
class AccentResourcesContractTest {

    private fun text(path: String) = File(path).readText()

    private val color = Regex("<color name=\"(\\w+)\">([^<]+)</color>")

    private fun colorsOf(folder: String): Map<String, String> =
            color.findAll(text("src/main/res/$folder/colors.xml"))
                    .associate { it.groupValues[1] to it.groupValues[2] }

    @Test
    fun `the accent resource is the green under its own name in both modes`() {
        for (folder in listOf("values", "values-night")) {
            val colors = colorsOf(folder)
            assertEquals(folder, "@color/svtfs_brand", colors["svtfs_accent"])
            assertTrue(folder, "svtfs_brand" in colors)
        }
    }

    @Test
    fun `the launcher icon, its previews and the waterfall keep the green`() {
        val green = listOf(
                "src/main/res/mipmap-anydpi-v26/ic_launcher.xml",
                "src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml",
                "src/play/res/mipmap-anydpi-v26/ic_launcher_play_solid.xml",
                "src/play/res/mipmap/ic_launcher_play_solid.xml",
                "src/main/res/drawable/launcher_preview_phone_solid.xml",
                "src/main/java/com/svartifoss/snfell/view/settings/SvartifossWaterfallView.kt")
        for (path in green) {
            val source = text(path)
            assertTrue(path, "svtfs_brand" in source)
            assertFalse(path, Regex("svtfs_accent\\b").containsMatchIn(source))
        }
    }

    @Test
    fun `every activity gets the accent and the live repaint knows every value it had`() {
        val app = text("src/main/java/com/svartifoss/snfell/SvartifossApp.kt")
        assertTrue("AccentResources.install(this)" in app)
        val main = text("src/main/java/com/svartifoss/snfell/view/mainactivity/MainActivity.kt")
        assertTrue("AccentResources.staticAccentValues(this)" in main)
        assertFalse(Regex("ContextCompat\\.getColor\\(this, R\\.color\\.svtfs_accent\\)").containsMatchIn(main))
        val fallback = text("src/main/java/com/svartifoss/snfell/view/SvtfsAccent.kt")
                .substringAfter("fun withoutCover").substringBefore("fun applyToEditText")
        assertTrue("the fallback is the app's green, not the accent on screen",
                fallback.trimEnd().contains("return ContextCompat.getColor(context, R.color.svtfs_brand)"))
    }
}
