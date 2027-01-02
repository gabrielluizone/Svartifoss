package com.svartifoss.snfell.res

import com.svartifoss.snfell.common.color.Contrast
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The second design of the phone app takes the place of the first one resource by resource, in
 * folders that come before the others (PhoneTheme.dress). A name that only it has would leave the
 * first one without it, and one that it gives in light only would be light in the dark too.
 */
class ExpressiveDesignContractTest {
    private val res = File("src/main/res")
    private val named = Regex("<(color|dimen|style|bool|drawable) name=\"([\\w.]+)\"")

    private fun folders(vararg qualifiers: String) =
            res.listFiles().orEmpty().filter { dir -> qualifiers.all { it in dir.name.split('-') } }

    private fun names(folder: File): Set<String> = folder.listFiles().orEmpty().flatMap { file ->
        if (folder.name.startsWith("values")) {
            named.findAll(file.readText()).map { "${it.groupValues[1]}/${it.groupValues[2]}" }.toList()
        } else listOf("${folder.name.substringBefore('-')}/${file.nameWithoutExtension}")
    }.toSet()

    private val expressive = folders("mnc998")
    private val inDefault = listOf("values", "drawable", "color").map { File(res, it) }.flatMap(::names).toSet()

    @Test
    fun `everything it changes is there in the first design too`() {
        assertTrue(expressive.isNotEmpty())
        for (folder in expressive) {
            assertEquals(folder.name, emptySet<String>(), names(folder) - inDefault)
        }
    }

    /** A generated binding casts each view to the class in the layout, and a switch is of another
     *  class in this design (PhoneFontInflater). The window of the double pinch closed the app. */
    @Test
    fun `a binding does not ask for the first design's switch`() {
        val code = File("src/main/java").walkTopDown().filter { it.extension == "kt" }.joinToString("") { it.readText() }
        val switch = Regex("<com\\.google\\.android\\.material\\.switchmaterial\\.SwitchMaterial[^>]*>")
        for (layout in folders("layout").flatMap { it.listFiles().orEmpty().toList() }) {
            val binding = layout.nameWithoutExtension.split('_').joinToString("") { it.replaceFirstChar(Char::uppercase) } + "Binding"
            if (binding !in code) continue
            for (found in switch.findAll(layout.readText())) {
                assertTrue("${layout.name}: ${found.value}",
                        "tools:viewBindingType=\"androidx.appcompat.widget.SwitchCompat\"" in found.value)
            }
            for (part in Regex("<include[^>]*android:id=[^>]*>").findAll(layout.readText())) {
                val name = Regex("@layout/(\\w+)").find(part.value)?.groupValues?.get(1) ?: continue
                val included = File("src/main/res/layout", "$name.xml").takeIf { it.exists() } ?: continue
                assertFalse("${layout.name} binds $name", "SwitchMaterial" in included.readText())
            }
        }
    }

    @Test
    fun `no layout colours a box by the platform's attribute`() {
        // Material's box draws its mark over itself, and the platform then paints both the same.
        for (layout in folders("layout").flatMap { it.listFiles().orEmpty().toList() }) {
            assertFalse(layout.name, "android:buttonTint=" in layout.readText())
        }
    }

    @Test
    fun `it exists only with the colours of the system`() {
        for (folder in expressive) {
            val parts = folder.name.split('-')
            assertTrue(folder.name, "mcc998" in parts && "v31" in parts)
        }
    }

    @Test
    fun `light and dark have the same colours`() {
        fun colors(folder: String) = names(File(res, folder)).filter { it.startsWith("color/") }.toSet()
        val light = colors("values-mcc998-mnc998-v31")
        assertEquals(light, colors("values-mcc998-mnc998-night-v31"))
        // Of the ones with the colours of the system it may leave out only the notice's, whose
        // surface is the same in both.
        assertEquals(setOf("color/notice_surface"), colors("values-mcc998-v31") - light)
    }

    @Test
    fun `what turns with the phone turns in it too`() {
        // The design comes before the orientation, so a measure that both change is said again.
        val land = names(File(res, "values-land"))
        val changed = names(File(res, "values-mcc998-mnc998-v31"))
        assertEquals(emptySet<String>(), land.intersect(changed) - names(File(res, "values-mcc998-mnc998-land-v31")))
        val night = names(File(res, "values-night"))
        assertEquals(emptySet<String>(), night.intersect(changed) - names(File(res, "values-mcc998-mnc998-night-v31")))
    }

    /** How light each role of Material's colours is, whatever the wallpaper (0 is black, 100 white). */
    private val tones = mapOf(
            "light" to mapOf("primary" to 40, "on_primary" to 100, "primary_container" to 90, "on_primary_container" to 30,
                    "secondary_container" to 90, "on_secondary_container" to 30, "surface_container_lowest" to 100,
                    "surface_bright" to 98, "surface_container" to 94, "surface_container_high" to 92,
                    "surface_container_highest" to 90, "on_surface" to 10, "on_surface_variant" to 30),
            "dark" to mapOf("primary" to 80, "on_primary" to 20, "primary_container" to 30, "on_primary_container" to 90,
                    "secondary_container" to 30, "on_secondary_container" to 90, "surface" to 6,
                    "surface_container" to 12, "surface_container_high" to 17, "surface_container_highest" to 22,
                    "on_surface" to 90, "on_surface_variant" to 80))

    @Test
    fun `texts and marks can be read whatever the wallpaper is`() {
        val inks = listOf("svtfs_on_surface", "svtfs_text_secondary", "svtfs_pref_summary", "svtfs_nav_inactive", "svtfs_accent")
        val grounds = listOf("svtfs_background", "svtfs_surface", "svtfs_row_block", "svtfs_window",
                "svtfs_window_row_block", "svtfs_bar", "svtfs_tonal", "svtfs_tab_rest", "svtfs_card_rest")
        val pairs = inks.flatMap { ink -> grounds.map { ink to it } } + listOf(
                "svtfs_on_tonal" to "svtfs_tonal", "svtfs_on_strong" to "svtfs_strong", "svtfs_on_fab" to "svtfs_fab",
                "controls_watch_ink" to "controls_watch_glass", "controls_watch_ink" to "svtfs_background")
        for ((mode, folder) in listOf("light" to "values-mcc998-mnc998-v31", "dark" to "values-mcc998-mnc998-night-v31")) {
            val roles = Regex("<color name=\"(\\w+)\">@color/m3_sys_color_dynamic_${mode}_(\\w+)</color>")
                    .findAll(File(res, "$folder/colors.xml").readText())
                    .associate { it.groupValues[1] to it.groupValues[2] }
            fun tone(name: String) = tones.getValue(mode).getValue(roles.getValue(name)).toDouble()
            for ((ink, ground) in pairs) {
                val ratio = Contrast.ratioOfTones(tone(ink), tone(ground))
                assertTrue("$ink on $ground in $mode: $ratio", ratio >= 4.5)
            }
        }
    }
}
