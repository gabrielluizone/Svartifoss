package com.svartifoss.snfell.common

import android.content.SharedPreferences
import java.lang.reflect.Proxy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** How the shared file is looked through and read, whatever put the values there. */
class StoredPreferencesTest {

    @Test
    fun aSettingIsFoundForNoFaceAndForEveryFaceEvenOneThatIsGone() {
        val stored = listOf("album_art_style", "album_art_style@vinyl", "album_art_style@custom_active",
                "album_art_style@a_retired_face", "album_art_style_extra@vinyl", "wear_album_art_style",
                "album_art", "wear_chat_cover_shape@chat")
        assertEquals(stored.take(4),
                FaceScopedPreferences.storedKeysOf(listOf("album_art_style"), stored))
        assertEquals(listOf("album_art", "wear_chat_cover_shape@chat"),
                FaceScopedPreferences.storedKeysOf(listOf("wear_chat_cover_shape", "album_art"), stored))
        assertEquals(emptyList<String>(), FaceScopedPreferences.storedKeysOf(emptyList(), stored))
    }

    @Test
    fun aNumberIsReadHoweverItWasStored() {
        val prefs = preferences(mapOf("text" to "55", "plain" to 40, "word" to "none", "switch" to true))
        assertEquals(55, FaceScopedPreferences.storedInt(prefs, "text"))
        assertEquals(40, FaceScopedPreferences.storedInt(prefs, "plain"))
        assertNull(FaceScopedPreferences.storedInt(prefs, "word"))
        assertNull(FaceScopedPreferences.storedInt(prefs, "switch"))
        assertNull(FaceScopedPreferences.storedInt(prefs, "missing"))
    }

    /** The settings rows store numbers as text, so an exception here is one for every number. */
    @Test
    fun aNumberStoredAsTextCostsNoException() {
        var refused = 0
        val prefs = preferences(mapOf("text" to "55"), onRefusal = { refused++ })
        FaceScopedPreferences.storedInt(prefs, "text")
        assertEquals(0, refused)
    }

    /** Refuses a value of another type, as Android's own does. */
    private fun preferences(values: Map<String, Any>, onRefusal: () -> Unit = {}): SharedPreferences =
            Proxy.newProxyInstance(javaClass.classLoader, arrayOf(SharedPreferences::class.java)) { _, method, args ->
                val value = values[args[0]]
                when (method.name) {
                    "contains" -> value != null
                    "getString", "getInt" -> {
                        val wanted = if (method.name == "getInt") Int::class.javaObjectType else String::class.java
                        if (value != null && !wanted.isInstance(value)) {
                            onRefusal()
                            throw ClassCastException()
                        }
                        value ?: args[1]
                    }
                    else -> error("not expected: ${method.name}")
                }
            } as SharedPreferences
}
