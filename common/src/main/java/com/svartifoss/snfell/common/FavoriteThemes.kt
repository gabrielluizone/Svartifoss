package com.svartifoss.snfell.common

/**
 * The one name a theme has wherever it is chosen: the phone's lists, the watch's picker, the
 * messages between them and the favorites below.
 *
 * A built-in theme is its face key ("poster") and a saved one is `custom:<id>`, so the two can
 * never be mistaken for each other.
 */
object ThemeKey {
    const val CUSTOM_PREFIX = "custom:"

    fun custom(themeId: String): String = CUSTOM_PREFIX + themeId

    fun isCustom(key: String): Boolean = key.startsWith(CUSTOM_PREFIX)

    /** The theme [appearance] shows: the saved one, or the layout when no saved one is active. */
    fun of(appearance: AppearanceContext): String = when (appearance) {
        is AppearanceContext.Custom -> custom(appearance.themeId)
        is AppearanceContext.BuiltIn -> appearance.baseFace
    }
}

/** What puts the favorites in order. */
enum class FavoriteThemesOrder(val preferenceValue: String) {
    /** The order the user gave them. */
    MANUAL("manual"),

    /** The one worn last leads. What was never worn keeps the user's order behind those. */
    LAST_USED("last_used");

    companion object {
        /** Anything unknown is the user's own order, which is always there to fall back on. */
        fun fromPreference(value: String?): FavoriteThemesOrder =
                entries.firstOrNull { it.preferenceValue == value } ?: MANUAL
    }
}

/**
 * The themes the user marked as favorites, in their order.
 *
 * The list is one synced preference ([MiscPreferences.WEAR_FAVORITE_THEMES]) that the phone owns,
 * so the phone's lists and the watch's Faces screen read the same thing. It holds only the names of
 * [ThemeKey], never a title: a renamed theme stays a favorite with no write, and one that is gone
 * from the library is skipped by whoever draws the list instead of leaving an empty row.
 *
 * Pure, so what happens to an order is pinned by a JVM test.
 */
object FavoriteThemes {
    private const val SEPARATOR = ","

    fun parse(stored: String?): List<String> = stored.orEmpty()
            .split(SEPARATOR)
            .map(String::trim)
            .filter(String::isNotEmpty)
            .distinct()

    fun encode(keys: List<String>): String = keys.distinct().joinToString(SEPARATOR)

    /** [keys] with [key] added at the end or taken out. A favorite that is already one stays put. */
    fun with(keys: List<String>, key: String, favorite: Boolean): List<String> = when {
        !favorite -> keys - key
        key in keys -> keys
        else -> keys + key
    }

    /**
     * [keys] in the order [shown] gives them.
     *
     * A list on screen leaves out the favorites it cannot name, such as a layout a newer version
     * brought. Those keep their place after the rest rather than being dropped by a drag that never
     * touched them.
     */
    fun reordered(keys: List<String>, shown: List<String>): List<String> {
        val known = shown.filter(keys::contains).distinct()
        return known + (keys - known.toSet())
    }

    /** [keys] with [key] moved by [steps] places, stopping at either end. */
    fun moved(keys: List<String>, key: String, steps: Int): List<String> {
        val from = keys.indexOf(key)
        if (from < 0) return keys
        val to = (from + steps).coerceIn(0, keys.lastIndex)
        return keys.toMutableList().apply { add(to, removeAt(from)) }
    }

    /** The payload of [CommPaths.MESSAGE_SET_FAVORITE_THEME]: one byte for the state, then the key. */
    fun encodeChange(key: String, favorite: Boolean): ByteArray =
            byteArrayOf(if (favorite) 1 else 0) + key.toByteArray(Charsets.UTF_8)

    /** The theme and whether it is to be a favorite, or null for a payload that names no theme. */
    fun decodeChange(payload: ByteArray?): Pair<String, Boolean>? {
        if (payload == null || payload.size < 2) return null
        val key = String(payload, 1, payload.size - 1, Charsets.UTF_8).trim()
        // A separator inside a name would store two favorites for one.
        if (key.isEmpty() || SEPARATOR in key) return null
        return key to (payload[0] != 0.toByte())
    }

    /** The order to show [keys] in. [lastUsed] is when each theme was last put on. */
    fun ordered(
            keys: List<String>,
            order: FavoriteThemesOrder,
            lastUsed: Map<String, Long>
    ): List<String> = when (order) {
        FavoriteThemesOrder.MANUAL -> keys
        FavoriteThemesOrder.LAST_USED -> keys.sortedByDescending { lastUsed[it] ?: Long.MIN_VALUE }
    }
}

/**
 * The parts of a list of themes, in the order every list shows them: favorites, the user's own and
 * downloaded themes, and the built-in ones.
 *
 * A favorite appears once, among the favorites. Repeating it lower down would only make the lists
 * longer, and on a watch the length is the problem the favorites are there to solve.
 */
data class ThemeSections<T>(
        val favorites: List<T>,
        val custom: List<T>,
        val builtIn: List<T>
) {
    companion object {
        /** [favorites] is already in order; a key that neither list has is left out. */
        fun <T> of(
                favorites: List<String>,
                custom: List<T>,
                builtIn: List<T>,
                keyOf: (T) -> String
        ): ThemeSections<T> {
            val byKey = (custom + builtIn).associateBy(keyOf)
            val shown = favorites.mapNotNull(byKey::get)
            val taken = shown.mapTo(HashSet(), keyOf)
            return ThemeSections(
                    favorites = shown,
                    custom = custom.filter { keyOf(it) !in taken },
                    builtIn = builtIn.filter { keyOf(it) !in taken })
        }
    }
}
