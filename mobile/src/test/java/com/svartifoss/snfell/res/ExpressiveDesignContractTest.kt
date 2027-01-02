package com.svartifoss.snfell.res

import java.io.File
import org.junit.Assert.assertEquals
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
}
