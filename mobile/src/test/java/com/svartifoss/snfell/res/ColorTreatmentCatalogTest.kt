package com.svartifoss.snfell.res

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * The colour-treatment picker's names, order and descriptions.
 *
 * The names live in strings the arrays reference rather than in per-locale copies of the arrays,
 * because the copies are what fell out of step before: a picker pairs a label with a value by
 * index, and a locale whose copy was one item short or in the old order offered the wrong treatment
 * under each name. With no copies there is nothing to drift - so this pins that none comes back,
 * that every value has its name and its description, and that every locale has every string (a
 * missing one fails the release build's lint and would show English in the middle of a translated
 * dialog).
 */
class ColorTreatmentCatalogTest {

    private val res = File("src/main/res").takeIf { it.isDirectory } ?: File("mobile/src/main/res")
    private val base = File(res, "values/strings.xml").readText()

    private val catalogSource =
            listOf(
                    File("src/main/java/com/svartifoss/snfell/view/settings/ColorTreatmentCatalog.kt"),
                    File("mobile/src/main/java/com/svartifoss/snfell/view/settings/ColorTreatmentCatalog.kt"))
                    .first { it.isFile }
                    .readText()

    private fun items(text: String, array: String): List<String>? =
            Regex("""<string-array name="$array">(.*?)</string-array>""", RegexOption.DOT_MATCHES_ALL)
                    .find(text)
                    ?.groupValues?.get(1)
                    ?.let { body -> Regex("<item>(.*?)</item>").findAll(body).map { it.groupValues[1] }.toList() }

    private fun stringNames(text: String): Set<String> =
            Regex("""<string name="(wear_color_treatment_[a-z_]+)"""").findAll(text)
                    .map { it.groupValues[1] }.toSet()

    @Test
    fun materialYouSitsRightBelowTheSoftAlbumColor() {
        // The order was asked for: Normal, the soft classic, Material You, the album palette and
        // its backdrop- and highlight-led siblings; Android's other Material styles follow, then the harmonies.
        assertEquals(
                listOf("normal", "desaturated", "material_you", "expressive", "backdrop", "highlight",
                        "vivid",
                        "true_color", "subtle", "complementary", "triadic", "analogous",
                        "monochrome", "duotone"),
                items(base, "wear_color_treatment_values"))
        assertEquals(
                listOf("follow") + items(base, "wear_color_treatment_values")!!,
                items(base, "wear_component_color_treatment_values"))
    }

    @Test
    fun everyEntryIsTheNameStringOfItsValue() {
        for ((entries, values) in listOf(
                "wear_color_treatment_entries" to "wear_color_treatment_values",
                "wear_component_color_treatment_entries" to "wear_component_color_treatment_values")) {
            val labels = items(base, entries)!!
            val stored = items(base, values)!!
            assertEquals(entries, stored.size, labels.size)
            stored.zip(labels).forEach { (value, label) ->
                assertEquals("$entries pairs $value with $label",
                        "@string/wear_color_treatment_name_$value", label)
            }
        }
    }

    @Test
    fun everyValueHasANameAndADescriptionInTheCatalogue() {
        val names = stringNames(base)
        for (value in items(base, "wear_component_color_treatment_values")!!) {
            assertTrue("name of $value", "wear_color_treatment_name_$value" in names)
            assertTrue("catalogue name of $value",
                    "\"$value\" -> R.string.wear_color_treatment_name_$value" in catalogSource ||
                            value == "follow")
            if (value == "follow") continue
            assertTrue("description of $value", "wear_color_treatment_description_$value" in names)
            assertTrue("catalogue description of $value",
                    "\"$value\" -> R.string.wear_color_treatment_description_$value" in catalogSource)
        }
    }

    @Test
    fun materialYouIsNotTranslated() {
        // Google's own name for its design, the same in every language.
        assertTrue(Regex("""<string name="wear_color_treatment_name_material_you" translatable="false">Material You</string>""")
                .containsMatchIn(base))
    }

    @Test
    fun noLocaleCarriesItsOwnCopyOfTheArraysAndEveryLocaleHasEveryString() {
        val translatable = stringNames(base) - "wear_color_treatment_name_material_you"
        val problems = mutableListOf<String>()
        res.listFiles { f -> f.isDirectory && f.name.startsWith("values-") }
                ?.sortedBy { it.name }
                ?.forEach { dir ->
                    val file = File(dir, "strings.xml")
                    if (!file.exists()) return@forEach
                    val text = file.readText()
                    listOf("wear_color_treatment_entries", "wear_color_treatment_values",
                            "wear_component_color_treatment_entries",
                            "wear_component_color_treatment_values").forEach { array ->
                        if (items(text, array) != null) problems += "${dir.name} copies $array"
                    }
                    val missing = translatable - stringNames(text)
                    if (missing.isNotEmpty()) problems += "${dir.name} lacks $missing"
                    if ("wear_color_treatment_name_material_you" in stringNames(text)) {
                        problems += "${dir.name} translates Material You"
                    }
                }
        if (problems.isNotEmpty()) fail(problems.joinToString("\n"))
    }
}
