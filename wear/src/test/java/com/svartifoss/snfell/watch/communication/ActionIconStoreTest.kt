package com.svartifoss.snfell.watch.communication

import com.google.protobuf.ByteString
import com.svartifoss.snfell.proto.MediaAction
import com.svartifoss.snfell.proto.MusicState
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ActionIconStoreTest {
    @get:Rule
    val temporary = TemporaryFolder()

    private val folder by lazy { File(temporary.root, "action_icons") }

    private fun key(number: Int) = "%016x".format(number)

    @Test
    fun `an icon is there again after the app was closed`() {
        ActionIconStore(folder).keep(key(1), byteArrayOf(1, 2, 3))

        val reopened = ActionIconStore(folder)
        assertEquals(listOf(key(1), key(2)), reopened.missing(listOf(key(1), key(2), key(1))))
        assertTrue(reopened.restore(listOf(key(1), key(2))))
        assertArrayEquals(byteArrayOf(1, 2, 3), reopened.all()[key(1)])
        assertEquals(listOf(key(2)), reopened.missing(listOf(key(1), key(2))))
        assertFalse("nothing new the second time", reopened.restore(listOf(key(1), key(2))))
    }

    @Test
    fun `every picture a state names is asked for, the like's among them`() {
        fun action(key: String) = MediaAction.newBuilder().setId(key).setIconKey(key)
        val state = MusicState.newBuilder().setPlaying(true)
                .addMediaActions(action(key(1)))
                .addMediaActions(action(key(2)).setIconPng(ByteString.copyFrom(byteArrayOf(1))))
                .setLikeButton(action(key(3)))
                .putPlayerIconKeys("pause", key(4))
                .build()

        assertEquals(listOf(key(1), key(3), key(4)), ActionIconStore.keysIn(state))
        assertEquals(emptyList<String>(), ActionIconStore.keysIn(MusicState.getDefaultInstance()))
    }

    @Test
    fun `neither the memory nor the folder grows without end`() {
        val store = ActionIconStore(folder)
        repeat(100) { store.keep(key(it), byteArrayOf(it.toByte())) }
        assertEquals(ActionIconStore.MOST_HELD, store.all().size)
        assertTrue(key(99) in store.all())
        assertEquals(ActionIconStore.MOST_KEPT, folder.list()!!.size)
    }

    @Test
    fun `a key that is no digest never becomes a file name`() {
        val store = ActionIconStore(folder)
        for (key in listOf("../outside", "", "ABCDEF0123456789", "0123456789abcdef.part")) {
            store.keep(key, byteArrayOf(1))
            assertEquals(emptyList<String>(), store.missing(listOf(key)))
        }
        assertFalse(folder.exists())
        assertFalse(File(temporary.root, "outside").exists())
    }
}
