package com.svartifoss.snfell.res

import com.svartifoss.snfell.common.color.Legibility
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The watch that Controls is set up on is part of the page, so it is light in the light theme. It was
 * dark in both, with white icons. The system's colours are checked by [SystemColorsContractTest].
 */
class ControlsWatchColorsTest {

    private val res = File("src/main/res")

    private fun colors(folder: String): Map<String, String> =
            Regex("<color name=\"(\\w+)\">([^<]+)</color>").findAll(File(res, "$folder/colors.xml").readText())
                    .associate { it.groupValues[1] to it.groupValues[2] }

    private fun Map<String, String>.color(name: String): Int {
        val value = getValue(name)
        return if (value.startsWith("@color/")) color(value.removePrefix("@color/"))
        else value.removePrefix("#").toLong(16).toInt() or 0xFF000000.toInt()
    }

    @Test
    fun `it follows the theme, and its icons can be read on it`() {
        val light = colors("values")
        for ((mode, dark) in listOf(light to false, light + colors("values-night") to true)) {
            val glass = mode.color("controls_watch_glass")
            assertEquals(dark, Legibility.luminance(glass) < Legibility.INK_PIVOT_LUMINANCE)
            assertTrue(Legibility.ratio(mode.color("controls_watch_ink"), glass) >= 12.0)
        }
    }

    @Test
    fun `no part of it has a colour of its own`() {
        for (part in listOf("watch_round_background", "watch_round_border", "watch_square_background",
                "watch_square_border", "center_button_bg")) {
            val own = Regex("#[0-9A-Fa-f]{6,8}").findAll(File(res, "drawable/$part.xml").readText())
                    .map { it.value }.filter { it != "#00000000" }.toList()
            assertEquals(part, emptyList<String>(), own)
        }
    }
}
