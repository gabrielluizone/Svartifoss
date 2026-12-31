package com.svartifoss.snfell.watch.view.panel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Every window of the watch app is dressed by the theme, and none of them keeps a colour of its own.
 *
 * The face picker, the menu with all its lists, "How to use" and the pinch calibration each used to
 * paint a black field, a wash of the accent and rows of one grey, so a theme stopped at the edge of
 * the player. This reads their sources, because the way back there is one innocent `Color.Black`.
 */
class WindowThemeContractTest {

    private companion object {
        const val ROOT = "src/main/java/com/svartifoss/snfell/watch"

        /** The windows [WindowTheme] dresses whole. */
        val WINDOWS = listOf(
                "view/menu/MenuScreen.kt",
                "view/facepicker/FacePickerScreen.kt",
                "view/guide/GestureHelpScreen.kt",
                "input/PinchCalibrationScreen.kt")

        /** Those that open one. */
        val HOSTS = listOf(
                "view/menu/MenuActivity.kt",
                "view/facepicker/FacePickerActivity.kt",
                "view/guide/GestureHelpActivity.kt",
                "view/shortcut/ShortcutDetailActivity.kt",
                "input/PinchCalibrationActivity.kt")

        /** A ground, a surface or an ink chosen in the window instead of asked of the theme. */
        val OWN_COLOURS = Regex(
                """Color\.(Black|White|DarkGray|Gray)\b|SURFACE_DARK|ACCENT_DEFAULT|accentForSurface|theme_accent""")

        /** The screens that may put a scrolling page on the glass, dressed by one of the three. */
        val DRESSED = Regex(
                """\bWindowSurface\(|\bWindowGround\(|\bPanelBackdropLayer\(|\bMeasuredBackdrop\(|\bPanelScaffold\(""")
        val PAGE = Regex("""\bSwipeToDismissBox\(""")
    }

    @Test
    fun `a window has no colour of its own`() {
        WINDOWS.forEach { path ->
            val code = codeOf(path)
            assertEquals("$path chooses colours the theme should", emptyList<String>(),
                    OWN_COLOURS.findAll(code).map { it.value }.toList())
            assertTrue("$path does not lie on the theme's ground", code.contains("WindowSurface(theme)"))
        }
    }

    @Test
    fun `whoever opens a window dresses it by the player's own picture`() {
        HOSTS.forEach { path ->
            val code = codeOf(path)
            assertTrue("$path does not ask for the window's theme", code.contains("rememberWindowTheme("))
            assertTrue("$path follows the sleeve where the theme shows another picture",
                    code.contains("backdropArt"))
        }
    }

    @Test
    fun `no screen that closes with a swipe is left out`() {
        val undressed = sources().filter { file ->
            val code = strip(file.readText())
            // The hosts hand the ground to the content they open.
            PAGE.containsMatchIn(code) && !DRESSED.containsMatchIn(code) &&
                    !code.contains("rememberWindowTheme(")
        }.map { it.name }
        assertEquals("These windows paint a ground of their own", emptyList<String>(), undressed)
    }

    private fun root(): File = listOf(File(ROOT), File("wear/$ROOT")).first { it.isDirectory }

    private fun sources(): List<File> =
            root().walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
                    .also { assertTrue("Found no watch sources", it.size > 50) }

    private fun codeOf(path: String): String = strip(File(root(), path).readText())

    private fun strip(source: String): String = source
            .replace(Regex("""/\*.*?\*/""", RegexOption.DOT_MATCHES_ALL), "")
            .replace(Regex("""//.*"""), "")

    /** The activity is the library's, so all that is this app's is the layout and its colours. */
    @Test
    fun `the notice that the phone app is missing wears the theme too`() {
        val layout = File("src/main/res/layout/activity_phone_app_notice.xml").readText()
        assertTrue(layout.contains("<com.svartifoss.snfell.watch.view.notice.PhoneNoticeLayout"))
        // What wearutils' activity looks up.
        listOf("@+id/no_phone_error_view", "@+id/progress", "android:onClick=\"openGithub\"").forEach {
            assertTrue(it, layout.contains(it))
        }
        val root = codeOf("view/notice/PhoneNoticeLayout.kt")
        assertTrue(root.contains("windowThemeWithoutCover("))
        assertEquals(emptyList<String>(), OWN_COLOURS.findAll(root).map { it.value }.toList())
        assertTrue("the library's blue is back",
                File("src/main/res/values/colors.xml").readText()
                        .contains("<color name=\"notice_accent\">@color/theme_accent</color>"))
    }
}
