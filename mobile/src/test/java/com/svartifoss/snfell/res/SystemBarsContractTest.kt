package com.svartifoss.snfell.res

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * From Android 15 on a screen that forgets the system bars has its title under the clock, and looks
 * right on every older phone. So one object handles the bars, for every screen there is or will be.
 */
class SystemBarsContractTest {

    private val sources = listOf("main", "play", "github").flatMap { set ->
        File("src/$set/java").walkTopDown().filter { it.extension == "kt" }.toList()
    }

    @Test
    fun `every screen is looked after from the start of the app`() {
        assertTrue("SystemBars.install(this)" in
                File("src/main/java/com/svartifoss/snfell/SvartifossApp.kt").readText())
    }

    @Test
    fun `the enlarged watch face uses the page background behind both system bars`() {
        val preview = sources.single { it.name == "WatchPreviewFullScreen.kt" }.readText()
        assertTrue("SystemBars.fillDialog(" in preview)
        assertTrue("darkMarks = !PhoneTheme.isDark(activity)" in preview)
    }

    /**
     * The two screens that lay themselves out around the bars: the main screen, whose tabs reach
     * the edge, and the welcome screen, whose photo goes on behind both bars.
     */
    private val handledScreens = setOf("MainActivity.kt", "WelcomeActivity.kt")

    @Test
    fun `no screen handles the bars a second time`() {
        val own = sources.filter { "setOnApplyWindowInsetsListener" in it.readText() }.map { it.name }
        assertEquals(setOf("SystemBars.kt") + handledScreens, own.toSet())
        val handled = sources.filter { "SystemBars.Handled" in it.readText() }.map { it.name }
        assertEquals(handledScreens, handled.toSet())

        val layouts = listOf("main", "play", "github").flatMap { set ->
            File("src/$set/res").walkTopDown().filter { it.extension == "xml" }.toList()
        }
        assertTrue("No resources found", layouts.isNotEmpty())
        val fitted = layouts.filter { "fitsSystemWindows" in it.readText() }
        assertTrue("SystemBars does this already: ${fitted.map { it.name }}", fitted.isEmpty())
    }

    @Test
    fun `every bottom sheet reaches the end of the screen`() {
        val sheets = sources.filter { " BottomSheetDialog(" in it.readText() }
        assertTrue("No sheets found", sheets.isNotEmpty())
        val own = sheets.filterNot { "SvtfsSheet.show(" in it.readText() }
        assertTrue("Open it with SvtfsSheet.show: ${own.map { it.name }}", own.isEmpty())
        assertEquals(listOf("SvtfsSheet.kt"),
                sources.filter { "design_bottom_sheet" in it.readText() }.map { it.name })
    }
}
