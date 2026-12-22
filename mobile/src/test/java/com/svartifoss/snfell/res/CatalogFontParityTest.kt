package com.svartifoss.snfell.res

import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.CatalogFontContract
import com.svartifoss.snfell.view.settings.WatchFontCatalog
import java.io.File
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The watch app carries a few of the picker's font families and asks the phone for the others
 * (`CatalogFontContract`). Every way for the two lists to drift is silent: a family that is on
 * neither side renders in Google Sans, and one that is on both is only space.
 */
class CatalogFontParityTest {
    private val resourceNames = R.font::class.java.fields.associate { it.getInt(null) to it.name }

    private fun phoneFile(key: String): File? = WatchFontCatalog.bundledResourceFor(key)
            ?.let(resourceNames::get)?.let { File(root, "mobile/src/main/res/font/$it.ttf") }

    @Test
    fun `the watch carries exactly the families the contract says`() {
        val expected = CatalogFontContract.ON_WATCH.mapNotNull(::phoneFile).map { it.name } +
                // Not in the phone's catalogue table: its own two defaults, and the second weights.
                listOf("google_sans_regular.ttf", "google_sans_bold.ttf", "google_sans_flex.ttf",
                        "montserrat_bold.ttf", "poppins_bold.ttf")
        val actual = File(root, "wear/src/main/res/font").listFiles { file -> file.extension == "ttf" }!!
        assertEquals(expected.toSortedSet(), actual.map { it.name }.toSortedSet())
        actual.forEach {
            assertArrayEquals("${it.name} differs between the two apps",
                    File(root, "mobile/src/main/res/font/${it.name}").readBytes(), it.readBytes())
        }
    }

    @Test
    fun `every other family of the picker can be sent by the phone`() {
        val picker = Regex("<string-array name=\"wear_font_values\"[^>]*>(.*?)</string-array>",
                RegexOption.DOT_MATCHES_ALL)
                .let { array ->
                    File(root, "mobile/src/main/res/values").listFiles()!!
                            .firstNotNullOf { array.find(it.readText())?.groupValues?.get(1) }
                }
                .let { items -> Regex("<item>([^<]+)</item>").findAll(items).map { it.groupValues[1] } }
                .toList()
        assertTrue("the picker's values were not found", picker.size > 100)
        val fetched = picker.filter { it !in CatalogFontContract.ON_WATCH && it !in CatalogFontContract.SYSTEM }
        val broken = fetched.filter { key ->
            val file = phoneFile(key)
            !CatalogFontContract.isFetched(key) || file == null ||
                    !CatalogFontContract.isAcceptableSize(file.length().toInt())
        }
        assertEquals("no font file to send for these", emptyList<String>(), broken)
    }

    /** A new install draws every layout right away, with the phone out of reach too. */
    @Test
    fun `the shipped layouts need no font from the phone`() {
        val defaults = File(root, "mobile/src/main/res/raw/default_config.json").readText()
        val named = Regex("\"wear_(?:\\w+_)?font@\\w+\"\\s*:\\s*\\{[^}]*\"value\"\\s*:\\s*\"([^\"]+)\"")
                .findAll(defaults).map { it.groupValues[1] }.toSet()
        assertTrue("the shipped fonts were not found", "marcellus" in named)
        assertEquals(emptyList<String>(), named.filter(CatalogFontContract::isFetched))
    }

    private companion object {
        val root: File = if (File("mobile/src").isDirectory) File(".") else File("..")
    }
}
