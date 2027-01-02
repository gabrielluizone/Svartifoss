package com.svartifoss.snfell.common

import com.matejdro.wearutils.preferences.definition.PreferenceDefinition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The newest look of Wear OS is a choice: off until it is asked for, and taken piece by piece. */
class ExpressiveWindowsTest {

    private fun read(vararg changed: Pair<PreferenceDefinition<Boolean>, Boolean>) =
            ExpressiveWindows.read { changed.toMap()[it] ?: it.defaultValue }

    private val on = MiscPreferences.WEAR_WINDOWS_EXPRESSIVE to true

    private fun parts(pieces: ExpressiveWindows) = listOf(
            pieces.scrollBar, pieces.clock, pieces.edgeButton, pieces.backToTop)

    @Test
    fun `an install that never asked for it keeps the app's own look`() {
        assertEquals(ExpressiveWindows.OFF, read())
        assertTrue(parts(ExpressiveWindows.OFF).none { it })
    }

    @Test
    fun `the one switch brings every part`() {
        assertTrue(parts(read(on)).all { it })
    }

    @Test
    fun `a part left on does nothing while the switch is off`() {
        assertEquals(ExpressiveWindows.OFF,
                read(*ExpressiveWindows.PARTS.map { it to true }.toTypedArray()))
    }

    @Test
    fun `each part can be taken out by itself`() {
        ExpressiveWindows.PARTS.forEachIndexed { index, part ->
            val expected = List(ExpressiveWindows.PARTS.size) { it != index }
            assertEquals(part.key, expected, parts(read(on, part to false)))
        }
    }

    @Test
    fun `the settings reach the watch and belong to no theme`() {
        (ExpressiveWindows.PARTS + MiscPreferences.WEAR_WINDOWS_EXPRESSIVE).forEach {
            assertTrue("${it.key} never reaches the watch", it in MiscPreferences.EXPORTABLE)
            assertFalse("${it.key} would change with the theme",
                    it.key in FaceScopedPreferences.SCOPED_KEYS)
        }
    }

    @Test
    fun `the arrow is for a list that is long`() {
        val pieces = read(on)
        assertFalse(pieces.offersBackToTop(ExpressiveWindows.BACK_TO_TOP_ROWS - 1))
        assertTrue(pieces.offersBackToTop(ExpressiveWindows.BACK_TO_TOP_ROWS))
        assertFalse(ExpressiveWindows.OFF.offersBackToTop(200))
    }
}
