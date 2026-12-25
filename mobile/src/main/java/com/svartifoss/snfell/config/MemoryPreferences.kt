package com.svartifoss.snfell.config

import android.content.SharedPreferences

/** Preferences held in memory, to see what an edit gives before anything is written. */
internal class MemoryPreferences(initial: Map<String, *>) : SharedPreferences {

    private val values = HashMap<String, Any?>(initial)

    override fun getAll(): MutableMap<String, *> = HashMap(values)
    override fun contains(key: String): Boolean = values.containsKey(key)

    // Like the stored ones, they refuse a value of another type instead of answering the default.
    @Suppress("UNCHECKED_CAST")
    private fun <T> read(key: String, default: T): T = if (key in values) values[key] as T else default

    override fun getString(key: String, default: String?): String? = read(key, default)
    override fun getStringSet(key: String, default: MutableSet<String>?): MutableSet<String>? = read(key, default)
    override fun getInt(key: String, default: Int): Int = read(key, default)
    override fun getLong(key: String, default: Long): Long = read(key, default)
    override fun getFloat(key: String, default: Float): Float = read(key, default)
    override fun getBoolean(key: String, default: Boolean): Boolean = read(key, default)

    override fun registerOnSharedPreferenceChangeListener(
            listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit

    override fun unregisterOnSharedPreferenceChangeListener(
            listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit

    override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
        private val changes = LinkedHashMap<String, Any?>()
        private var clears = false

        private fun put(key: String, value: Any?) = apply { changes[key] = value }

        override fun putString(key: String, value: String?) = put(key, value)
        override fun putStringSet(key: String, value: MutableSet<String>?) = put(key, value)
        override fun putInt(key: String, value: Int) = put(key, value)
        override fun putLong(key: String, value: Long) = put(key, value)
        override fun putFloat(key: String, value: Float) = put(key, value)
        override fun putBoolean(key: String, value: Boolean) = put(key, value)
        override fun remove(key: String) = put(key, null)
        override fun clear() = apply { clears = true }

        override fun commit(): Boolean {
            if (clears) values.clear()
            changes.forEach { (key, value) -> if (value == null) values.remove(key) else values[key] = value }
            changes.clear()
            clears = false
            return true
        }

        override fun apply() {
            commit()
        }
    }
}
