package com.svartifoss.snfell.view.watchface

import com.svartifoss.snfell.common.AlbumAccentSource
import java.util.WeakHashMap

/**
 * The dock, theme strip and enlarged previews share the same input cover. Keep the few colours
 * they read from the watch's WebP, never the decoded WebP or a strong reference to the input.
 * All callers render on the main thread.
 */
internal class PreviewColorCache<Cover : Any> {
    data class Reading(val colors: WatchAlbumColors?, val seed: Int?, val seedRequested: Boolean)

    private data class Variant(val side: Int, val square: Boolean, val accent: AlbumAccentSource)
    private val covers = WeakHashMap<Cover, MutableMap<Variant, Reading>>()

    fun read(
            cover: Cover, side: Int, square: Boolean, accent: AlbumAccentSource,
            needSeed: Boolean, extract: () -> Reading
    ): Reading {
        val variants = covers.getOrPut(cover) { mutableMapOf() }
        val key = Variant(side, square, accent)
        val cached = variants[key]
        if (cached != null && (!needSeed || cached.seedRequested)) return cached
        return extract().also { variants[key] = it }
    }
}
