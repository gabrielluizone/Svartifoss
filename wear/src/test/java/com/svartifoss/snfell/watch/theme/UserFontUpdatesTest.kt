package com.svartifoss.snfell.watch.theme

import com.svartifoss.snfell.common.UserFontContract
import java.io.ByteArrayInputStream
import java.io.File
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class UserFontUpdatesTest {
    @get:Rule val folder = TemporaryFolder()
    private val updates = UserFontUpdates()
    private val old = ByteArray(UserFontContract.MIN_FONT_BYTES) { 1 }
    private val fresh = ByteArray(UserFontContract.MIN_FONT_BYTES) { 2 }

    @Test
    fun clearingDuringACopyPreventsTheOldTransferFromRestoringTheFont() {
        val target = folder.newFile("font.ttf").apply { writeBytes(old) }
        val pending = updates.next()
        val input = object : ByteArrayInputStream(fresh) {
            override fun read(bytes: ByteArray, off: Int, len: Int): Int {
                if (pos == 0) {
                    assertArrayEquals(old, target.readBytes())
                    assertTrue(updates.commit(updates.next()) { target.delete() })
                }
                return super.read(bytes, off, len)
            }
        }
        assertFalse(updates.store(pending, input, target) { error("stale cache update") })
        assertTrue(folder.root.listFiles()!!.isEmpty())
    }

    @Test
    fun aSlowPreviousImportCannotOverwriteTheLatestFile() {
        val target = File(folder.root, "font.ttf")
        val pending = updates.next()
        var changes = 0
        assertTrue(updates.store(updates.next(), fresh.inputStream(), target) { changes++ })
        assertFalse(updates.store(pending, old.inputStream(), target) { changes++ })
        assertEquals(1, changes)
        assertArrayEquals(fresh, target.readBytes())
        assertEquals(listOf(target), folder.root.listFiles()!!.toList())
    }

    @Test
    fun anInvalidSizeLeavesThePreviousFileAndNoPartialCopy() {
        val target = folder.newFile("font.ttf").apply { writeBytes(old) }
        for (size in listOf(0, UserFontContract.MIN_FONT_BYTES - 1, UserFontContract.MAX_FONT_BYTES + 1)) {
            assertFalse(updates.store(updates.next(), ByteArray(size).inputStream(), target) {
                error("invalid file installed")
            })
        }
        assertArrayEquals(old, target.readBytes())
        assertEquals(listOf(target), folder.root.listFiles()!!.toList())
    }
}
