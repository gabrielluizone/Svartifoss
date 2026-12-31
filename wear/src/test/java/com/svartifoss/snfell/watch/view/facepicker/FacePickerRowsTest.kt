package com.svartifoss.snfell.watch.view.facepicker

import com.svartifoss.snfell.common.ThemeSections
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FacePickerRowsTest {

    private fun options(prefix: String, count: Int) =
            (1..count).map { WatchFaceOption("$prefix$it", labelRes = 0, baseFace = "classic") }

    private fun rows(
            favorites: Int = 0,
            custom: Int = 0,
            builtIn: Int = 3,
            favoritesLimit: Int = FacePickerRows.FAVORITES_FIRST,
            customLimit: Int = FacePickerRows.CUSTOM_FIRST
    ) = FacePickerRows.build(
            ThemeSections(options("f", favorites), options("custom:", custom), options("b", builtIn)),
            favoritesLimit, customLimit)

    private fun List<FacePickerRow>.sections() =
            filterIsInstance<FacePickerRow.Heading>().map { it.section }

    private fun List<FacePickerRow>.keys() =
            filterIsInstance<FacePickerRow.Theme>().map { it.option.key }

    private fun List<FacePickerRow>.buttons() =
            filterIsInstance<FacePickerRow.LoadMore>().map { it.section }

    @Test
    fun `favorites come first, then the user's own, then the built-in ones`() {
        assertEquals(
                listOf(FaceSection.FAVORITES, FaceSection.CUSTOM, FaceSection.BUILT_IN),
                rows(favorites = 1, custom = 1).sections())
    }

    /** Whoever has no favorites and no themes of their own sees the plain list they always had. */
    @Test
    fun `an empty part has no heading`() {
        assertEquals(listOf(FaceSection.BUILT_IN), rows().sections())
        assertEquals(listOf(FaceSection.CUSTOM, FaceSection.BUILT_IN), rows(custom = 2).sections())
        assertEquals(listOf(FaceSection.FAVORITES, FaceSection.BUILT_IN), rows(favorites = 2).sections())
    }

    @Test
    fun `long parts open short, each with its button`() {
        val rows = rows(favorites = 20, custom = 20, builtIn = 70)
        assertEquals(
                FacePickerRows.FAVORITES_FIRST + FacePickerRows.CUSTOM_FIRST + 70, rows.keys().size)
        assertEquals(listOf(FaceSection.FAVORITES, FaceSection.CUSTOM), rows.buttons())
    }

    @Test
    fun `a button closes its own part`() {
        val rows = rows(favorites = 20, custom = 20)
        rows.forEachIndexed { index, row ->
            if (row is FacePickerRow.LoadMore) {
                assertTrue(rows[index - 1] is FacePickerRow.Theme)
                assertTrue(rows[index + 1] is FacePickerRow.Heading)
            }
        }
    }

    @Test
    fun `asking for more adds rows after the ones already there`() {
        val before = rows(custom = 20)
        val after = rows(custom = 20, customLimit = FacePickerRows.CUSTOM_FIRST + FacePickerRows.STEP)
        val button = before.indexOfFirst { it is FacePickerRow.LoadMore }
        assertEquals(before.subList(0, button), after.subList(0, button))
        assertEquals(before.keys().size + FacePickerRows.STEP, after.keys().size)
    }

    @Test
    fun `the last press leaves no button and nothing out`() {
        val rows = rows(custom = 11, customLimit = FacePickerRows.CUSTOM_FIRST + FacePickerRows.STEP)
        assertTrue(rows.buttons().isEmpty())
        assertEquals(11, rows.keys().count { it.startsWith("custom:") })
    }

    @Test
    fun `a button never stands in for a single theme`() {
        assertEquals(5, FacePickerRows.shown(total = 5, limit = 4))
        assertEquals(4, FacePickerRows.shown(total = 6, limit = 4))
        assertEquals(2, FacePickerRows.shown(total = 2, limit = 4))
    }

    /** The list keeps its place by these, and two rows with one id would crash it. */
    @Test
    fun `every row has an id of its own`() {
        val ids = rows(favorites = 20, custom = 20, builtIn = 70).map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun `a part opens far enough to show the theme in use`() {
        val custom = options("custom:", 20)
        assertEquals(4, FacePickerRows.openingLimit(custom, 4, "custom:2"))
        assertEquals(4, FacePickerRows.openingLimit(custom, 4, "elsewhere"))
        assertEquals(10, FacePickerRows.openingLimit(custom, 4, "custom:5"))
        val limit = FacePickerRows.openingLimit(custom, 4, "custom:20")
        assertTrue(FacePickerRows.shown(custom.size, limit) == 20)
    }

    @Test
    fun `without favorites the picker opens on the theme in use`() {
        val rows = rows(custom = 2)
        val opening = FacePickerRows.openingRow(rows, "b3")
        assertEquals("b3", (rows[opening!!] as FacePickerRow.Theme).option.key)
        assertNull(FacePickerRows.openingRow(rows, "gone"))
    }

    @Test
    fun `with favorites the picker opens on them`() {
        val rows = rows(favorites = 3, custom = 2)
        val opening = FacePickerRows.openingRow(rows, "f2")
        assertEquals("f2", (rows[opening!!] as FacePickerRow.Theme).option.key)
        assertNull("the theme in use is far below the favorites", FacePickerRows.openingRow(rows, "b3"))
        assertNull(FacePickerRows.openingRow(rows, "custom:1"))
    }

    @Test
    fun `favorites that are all there is still open on the one in use`() {
        val rows = rows(favorites = 3, builtIn = 0)
        assertEquals("f3", (rows[FacePickerRows.openingRow(rows, "f3")!!] as FacePickerRow.Theme).option.key)
    }
}
