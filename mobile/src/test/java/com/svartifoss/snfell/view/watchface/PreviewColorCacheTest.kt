package com.svartifoss.snfell.view.watchface

import com.svartifoss.snfell.common.AlbumAccentSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class PreviewColorCacheTest {
    private val cache = PreviewColorCache<Any>()
    private val cover = Any()
    private var reads = 0

    private fun read(
            image: Any = cover, side: Int = 320, square: Boolean = true,
            source: AlbumAccentSource = AlbumAccentSource.BALANCED, seed: Boolean = false
    ) = cache.read(image, side, square, source, seed) {
        reads++
        PreviewColorCache.Reading(null, null, seed)
    }

    @Test
    fun previewsShareAReadingAndOnlyTryAMissingSeedOnce() {
        assertSame(read(), read())
        val withSeed = read(seed = true)
        assertSame(withSeed, read(seed = true))
        assertSame(withSeed, read())
        assertEquals(2, reads)
    }

    @Test
    fun changingThePictureOrHowItReachesTheWatchNeedsANewReading() {
        val first = read()
        read(image = Any())
        read(side = 256)
        read(square = false)
        read(source = AlbumAccentSource.VIBRANT)
        assertSame(first, read())
        assertEquals(5, reads)
    }
}
