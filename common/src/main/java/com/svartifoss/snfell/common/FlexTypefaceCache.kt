package com.svartifoss.snfell.common

/**
 * Reuses native Flex fonts across frames, rows and screens, on the watch and in the phone's
 * preview, without retaining every slider value forever.
 * Only font variation settings identify a font; size, opacity and tracking live on the Paint.
 * The value is generic so the allocation and eviction policy can be exercised without Android.
 */
class FlexTypefaceCache<T>(private val maxEntries: Int = 32) {
    init {
        require(maxEntries > 0)
    }

    private val entries = object : LinkedHashMap<String, T>(maxEntries, .75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, T>?): Boolean =
                size > maxEntries
    }

    fun getOrLoad(
            spec: WatchTypography.TextSpec,
            axes: WatchTypography.FlexAxes,
            load: (String) -> T
    ): T = getOrLoad(WatchTypography.flexVariationSettings(spec, axes), load)

    /** For a font [key] says everything about. */
    @Synchronized
    fun getOrLoad(key: String, load: (String) -> T): T {
        // A null fallback is also a result: retrying an unsupported font every frame is expensive.
        if (entries.containsKey(key)) return entries.getValue(key)
        return load(key).also { entries[key] = it }
    }
}
