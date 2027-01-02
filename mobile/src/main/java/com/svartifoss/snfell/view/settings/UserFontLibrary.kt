package com.svartifoss.snfell.view.settings

import com.svartifoss.snfell.common.DeviceLocalAppearance
import com.svartifoss.snfell.common.FaceScopedPreferences
import java.io.File
import java.io.IOException
import java.security.MessageDigest

/** File identities are independent of provider names. Two files called Regular.ttf can coexist. */
internal class UserFontLibrary(private val directory: File) {
    data class Entry(val key: String, val name: String)

    fun file(key: String): File {
        require(DeviceLocalAppearance.isUserFont(key))
        return File(directory, "$key.ttf")
    }

    private fun label(key: String) = File(directory, "$key.name")

    fun entries(legacyName: String?): List<Entry> = directory.listFiles().orEmpty()
            .filter { it.extension == "ttf" && it.isFile && it.length() > 0L }
            .mapNotNull { file ->
                val key = file.nameWithoutExtension
                if (!DeviceLocalAppearance.isUserFont(key)) return@mapNotNull null
                val name = if (key == DeviceLocalAppearance.USER_FONT_KEY) legacyName else try {
                    val label = label(key)
                    if (label.isFile && label.length() <= 1024) label.readText() else null
                } catch (_: IOException) {
                    null
                }
                Entry(key, name?.takeIf { it.isNotBlank() } ?: file.name)
            }.sortedBy { it.name.lowercase() }

    /** The caller has already parsed and size-checked the staged file. */
    fun add(staged: File, name: String, legacyName: String?): Entry {
        val bytes = staged.readBytes()
        val legacy = file(DeviceLocalAppearance.USER_FONT_KEY)
        if (legacy.isFile && legacy.length() == bytes.size.toLong() && legacy.readBytes().contentEquals(bytes)) {
            return Entry(DeviceLocalAppearance.USER_FONT_KEY, legacyName ?: legacy.name)
        }
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val key = "user_font_" + digest.take(15).joinToString("") { "%02x".format(it) }
        val entries = entries(legacyName)
        entries.firstOrNull { it.key == key }?.let { return it }
        val base = name.trim().take(200).ifEmpty { "Font" }
        var display = base
        var number = 2
        while (entries.any { it.name.equals(display, ignoreCase = true) }) {
            display = "$base (${number++})"
        }
        label(key).writeText(display)
        if (!staged.renameTo(file(key))) {
            label(key).delete()
            throw IOException("Could not store imported font")
        }
        return Entry(key, display)
    }

    fun remove(key: String): Boolean {
        if (!file(key).delete()) return false
        if (DeviceLocalAppearance.isLibraryFont(key)) label(key).delete()
        return true
    }
}

/** Includes the active custom theme, per-face overrides and legacy unscoped settings. */
internal fun fontSelectionsUsing(settings: Map<String, *>, font: String): Set<String> =
        settings.filter { (key, value) ->
            value == font && (key == PhoneTypeface.KEY ||
                    key.substringBefore(FaceScopedPreferences.SCOPE_SEPARATOR) in DeviceLocalAppearance.FONT_KEYS)
        }.keys
