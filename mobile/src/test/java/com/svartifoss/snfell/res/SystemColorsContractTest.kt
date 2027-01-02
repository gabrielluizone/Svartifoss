package com.svartifoss.snfell.res

import com.svartifoss.snfell.common.color.Contrast
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** "Colors from your wallpaper" answers every colour of the app from one resource folder per mode. */
class SystemColorsContractTest {

    /** Greys of controls and of a touch, which stay as they are, a colour nothing draws, and the
     *  Svartifoss green, which the icon and the waterfall keep with any colours. */
    private val leftAlone = setOf(
            "svtfs_ripple", "svtfs_switch_thumb_off", "svtfs_switch_thumb_disabled", "svtfs_switch_track_off",
            "watch_background", "svtfs_accent_highlight", "svtfs_brand")

    private val color = Regex("<color name=\"(\\w+)\">([^<]+)</color>")

    private fun colorsOf(folder: String): Map<String, String> =
            color.findAll(File("src/main/res/$folder/colors.xml").readText())
                    .associate { it.groupValues[1] to it.groupValues[2] }

    private val modes = listOf("values-mcc998-v31", "values-mcc998-night-v31")

    @Test
    fun `both modes take every colour the app adapts from the system`() {
        val adapted = colorsOf("values-night").keys - leftAlone
        for (mode in modes) {
            val colors = colorsOf(mode)
            assertEquals(mode, adapted, colors.keys)
            assertTrue(mode, colors.values.all { it.startsWith("@android:color/system_") })
        }
    }

    @Test
    fun `texts and marks can be read whatever the wallpaper is`() {
        // Android names a colour by its distance from white: 0, 10 and 50 are tones 100, 99 and 95.
        fun tone(value: String): Double = 100.0 - value.substringAfterLast('_').toInt() / 10.0
        for (mode in modes) {
            val tones = colorsOf(mode).mapValues { tone(it.value) }
            for (ink in listOf("svtfs_on_surface", "svtfs_text_secondary", "svtfs_nav_inactive",
                    "svtfs_pref_summary", "svtfs_accent")) {
                for (ground in listOf("svtfs_background", "svtfs_surface", "notice_surface")) {
                    val ratio = Contrast.ratioOfTones(tones.getValue(ink), tones.getValue(ground))
                    assertTrue("$ink on $ground in $mode: $ratio", ratio >= 4.5)
                }
            }
            val controls = Contrast.ratioOfTones(
                    tones.getValue("controls_watch_ink"), tones.getValue("controls_watch_glass"))
            assertTrue("The watch of Controls in $mode: $controls", controls >= 7.0)
        }
    }

    @Test
    fun `every screen is dressed`() {
        val screens = listOf("main", "play", "github").flatMap { set ->
            File("src/$set/java").walkTopDown().filter { it.extension == "kt" }.toList()
        }.filter { Regex("class \\w+ : (AppCompat|WearCompanionPhone)Activity\\(\\)").containsMatchIn(it.readText()) }
        assertEquals("Extend SvtfsActivity", setOf("SvtfsActivity.kt", "MainActivity.kt"),
                screens.map { it.name }.toSet())
        assertTrue(screens.all { "PhoneTheme.dress(newBase)" in it.readText() })
    }
}
