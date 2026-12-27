package com.svartifoss.snfell.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.util.zip.GZIPOutputStream

class WatchPreferenceMessageTest {

    @Test
    fun roundTripsEverySupportedType() {
        val values = mapOf(
                "anInt" to 7,
                "aLong" to 9_000_000_000L,
                "aBool" to true,
                "aFloat" to 1.5f,
                "aString" to "hello@face",
                "aSet" to setOf("a", "b", "c")
        )
        val decoded = WatchPreferenceMessage.decode(WatchPreferenceMessage.encode(42L, values))!!
        assertEquals(42L, decoded.sequence)
        assertEquals(7, decoded.values["anInt"])
        assertEquals(9_000_000_000L, decoded.values["aLong"])
        assertEquals(true, decoded.values["aBool"])
        assertEquals(1.5f, decoded.values["aFloat"])
        assertEquals("hello@face", decoded.values["aString"])
        assertEquals(setOf("a", "b", "c"), decoded.values["aSet"])
    }

    @Test
    fun skipsUnsupportedAndNullValues() {
        val values = mapOf<String, Any?>(
                "ok" to "value",
                "nullValue" to null,
                "unsupported" to WatchPreferenceMessageTest()
        )
        val decoded = WatchPreferenceMessage.decode(WatchPreferenceMessage.encode(1L, values))!!
        assertEquals(1, decoded.values.size)
        assertEquals("value", decoded.values["ok"])
    }

    @Test
    fun malformedInputDecodesToNull() {
        assertNull(WatchPreferenceMessage.decode(null))
        assertNull(WatchPreferenceMessage.decode(ByteArray(0)))
        assertNull(WatchPreferenceMessage.decode(byteArrayOf(9, 9, 9, 9)))
    }

    @Test
    fun unknownLastValueCannotTurnADurableSnapshotIntoAPartialReset() {
        val bytes = payload(2) {
            writeUTF("theme")
            writeByte(5)
            writeUTF("classic")
            writeUTF("language")
            writeByte(99)
        }
        assertRejected(bytes)
    }

    @Test
    fun countMustCoverTheEntirePayloadAndKeysMustBeUnique() {
        val entry: DataOutputStream.() -> Unit = {
            writeUTF("enabled")
            writeByte(3)
            writeBoolean(true)
        }
        assertRejected(payload(0, entry))
        assertRejected(payload(2) {
            entry()
            entry()
        })
        assertRejected(payload(1) {
            writeUTF("enabled")
            writeByte(3)
            writeByte(2)
        })
    }

    @Test
    fun emptyCollectionsRemainValidAndImpossibleSizesAreRejected() {
        assertEquals(emptyMap<String, Any>(), WatchPreferenceMessage.decode(payload(0) {})!!.values)
        val values = mapOf("" to false, "apps" to emptySet<String>(), "other" to setOf(""))
        val encoded = WatchPreferenceMessage.encodeCompressed(1L, values)
        assertEquals(values, WatchPreferenceMessage.decode(encoded)!!.values)
        for (count in listOf(-1, Int.MAX_VALUE)) {
            assertRejected(payload(count) {})
            assertRejected(payload(1) {
                writeUTF("apps")
                writeByte(6)
                writeInt(count)
            })
        }
    }

    private fun payload(count: Int, entries: DataOutputStream.() -> Unit): ByteArray {
        val out = ByteArrayOutputStream()
        DataOutputStream(out).use {
            it.writeByte(1)
            it.writeLong(42L)
            it.writeInt(count)
            it.entries()
        }
        return out.toByteArray()
    }

    private fun assertRejected(plain: ByteArray) {
        val compressed = ByteArrayOutputStream()
        compressed.write(2)
        GZIPOutputStream(compressed).use { it.write(plain) }
        assertNull(WatchPreferenceMessage.decode(plain))
        assertNull(WatchPreferenceMessage.decode(compressed.toByteArray()))
    }

    @Test
    fun sequenceIsPreservedForOrderingGuard() {
        // The watch compares this to decide whether a message is newer; a later encode must carry
        // a larger sequence for that guard to work.
        val older = WatchPreferenceMessage.decode(WatchPreferenceMessage.encode(100L, mapOf("k" to 1)))!!
        val newer = WatchPreferenceMessage.decode(WatchPreferenceMessage.encode(200L, mapOf("k" to 2)))!!
        assertTrue(newer.sequence > older.sequence)
    }

    @Test
    fun aCompressedSnapshotSaysTheSame() {
        val values = mapOf("aBool" to true, "aSet" to setOf("a", "b"), "aLong" to 9L,
                "aString" to "caf\u00e9")
        val decoded = WatchPreferenceMessage.decode(
                WatchPreferenceMessage.encodeCompressed(42L, values))!!
        assertEquals(42L, decoded.sequence)
        assertEquals(values, decoded.values)
    }

    /** What the format is for: the keys of a real snapshot repeat the same words over and over. */
    @Test
    fun aRealSizedSnapshotShrinksToAFraction() {
        val values = FaceScopedPreferences.SCOPED_KEYS.associate { "$it@expressive" to "follow" }
        val plain = WatchPreferenceMessage.encode(1L, values).size
        val compressed = WatchPreferenceMessage.encodeCompressed(1L, values).size
        assertTrue("$plain -> $compressed", compressed * 3 < plain)
    }

    @Test
    fun aDamagedOrOversizedCompressedSnapshotIsRefused() {
        val good = WatchPreferenceMessage.encodeCompressed(1L, mapOf("k" to "value"))
        assertNull(WatchPreferenceMessage.decode(good.copyOf(good.size / 2)))
        assertNull(WatchPreferenceMessage.decode(byteArrayOf(2)))

        val bomb = ByteArrayOutputStream()
        bomb.write(2)
        GZIPOutputStream(bomb).use { it.write(ByteArray(4 * 1024 * 1024)) }
        assertNull(WatchPreferenceMessage.decode(bomb.toByteArray()))
    }
}
