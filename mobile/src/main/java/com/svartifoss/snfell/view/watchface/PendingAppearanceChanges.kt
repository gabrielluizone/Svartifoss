package com.svartifoss.snfell.view.watchface

/** One UI callback for any number of preference changes, in their original display order. */
internal class PendingAppearanceChanges {
    private var pending: LinkedHashSet<String>? = null

    /** True only for the first key, when the caller needs to schedule a refresh. */
    fun add(baseKey: String): Boolean {
        val current = pending
        if (current != null) {
            current.add(baseKey)
            return false
        }
        pending = linkedSetOf(baseKey)
        return true
    }

    // A reentrant write during rendering starts its own batch.
    fun take(): Set<String> = pending?.also { clear() } ?: emptySet()

    fun clear() {
        pending = null
    }
}
