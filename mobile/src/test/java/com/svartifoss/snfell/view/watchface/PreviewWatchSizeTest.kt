package com.svartifoss.snfell.view.watchface

import org.junit.Assert.assertEquals
import org.junit.Test

class PreviewWatchSizeTest {
    @Test fun onlyMissingWatchInfoUsesTheLargeSample() {
        val sample = PreviewWatchSize(233f, 233f)
        assertEquals(sample, PreviewWatchSize.from(0, 0, 1f))
        assertEquals(sample, PreviewWatchSize.from(384, 0, 2f))
        assertEquals(sample, PreviewWatchSize.from(384, 384, Float.NaN))
        assertEquals(PreviewWatchSize(192f, 192f), PreviewWatchSize.from(384, 384, 2f))
        assertEquals(PreviewWatchSize(160f, 192f), PreviewWatchSize.from(320, 384, 2f))
    }
}
