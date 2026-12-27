package com.svartifoss.snfell.view.settings

import com.svartifoss.snfell.common.UserFontContract
import java.io.File
import java.io.IOException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class UserFontPublicationTest {
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun onlyAMissingFilePublishesAClear() {
        val font = File(folder.root, "font.ttf")
        assertNull(readUserFontForPublication(font))
        val bytes = ByteArray(UserFontContract.MIN_FONT_BYTES) { it.toByte() }
        font.writeBytes(bytes)
        assertArrayEquals(bytes, readUserFontForPublication(font))
        assertTrue(font.delete())
        assertNull(readUserFontForPublication(font))
    }

    @Test
    fun anInvalidFileDoesNotSendARemovalToTheWatch() {
        val font = folder.newFile("font.ttf")
        for (size in listOf(0, UserFontContract.MIN_FONT_BYTES - 1, UserFontContract.MAX_FONT_BYTES + 1)) {
            font.writeBytes(ByteArray(size))
            val error = runCatching { readUserFontForPublication(font) }.exceptionOrNull()
            assertTrue(error is IOException)
        }
    }
}
