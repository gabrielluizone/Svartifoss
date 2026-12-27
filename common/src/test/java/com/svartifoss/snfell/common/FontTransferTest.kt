package com.svartifoss.snfell.common

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FontTransferTest {
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun exactLimitIsAcceptedEvenForShortReadsAndMisleadingAvailableCounts() {
        val data = ByteArray(17_000) { it.toByte() }
        val input = object : ByteArrayInputStream(data) {
            override fun available(): Int = Int.MAX_VALUE
            override fun read(bytes: ByteArray, off: Int, len: Int) = super.read(bytes, off, minOf(len, 23))
        }
        val staged = ByteArrayOutputStream()
        assertEquals(data.size.toLong(), input.copyFontTo(staged, data.size))
        assertArrayEquals(data, staged.toByteArray())
    }

    @Test
    fun theWatchStopsAtTheFirstByteOverBudget() {
        val input = ByteArray(25_000).inputStream()
        val staged = ByteArrayOutputStream()
        assertEquals(10_001L, input.copyFontTo(staged, 10_000))
        assertEquals(14_999, input.available())
        assertTrue(staged.size() <= 10_000)
    }

    @Test
    fun thePhoneCountsAnOversizedFileWithoutKeepingTheExcess() {
        val input = ByteArray(60_000).inputStream()
        val staged = ByteArrayOutputStream()
        assertEquals(60_000L, input.copyFontTo(staged, 10_000, countOversize = true))
        assertTrue(staged.size() <= 10_000)
    }

    @Test
    fun copiesThatNeverEndedAreDeletedAndTheFontsStay() {
        val font = folder.newFile("user_font.ttf")
        folder.newFile("font123$STAGED_FONT_SUFFIX")
        folder.newFile("lobster$STAGED_FONT_SUFFIX")
        folder.root.deleteStagedFonts()
        assertEquals(listOf(font), folder.root.listFiles()!!.toList())
        // Most watches never got a font, so the folder is not there.
        File(folder.root, "missing").deleteStagedFonts()
    }
}
