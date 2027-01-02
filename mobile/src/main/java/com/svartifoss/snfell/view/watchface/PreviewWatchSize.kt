package com.svartifoss.snfell.view.watchface

/** Logical watch dimensions, independent of the phone's density and the size of the preview. */
internal data class PreviewWatchSize(val widthDp: Float, val heightDp: Float) {
    companion object {
        // Use the large round watch from DeveloperPreviews for an unpaired phone. The 192dp
        // layout reserves almost no gap between Expressive's controls and its lower shortcuts.
        val sample = PreviewWatchSize(233f, 233f)

        fun from(widthPx: Int, heightPx: Int, density: Float): PreviewWatchSize {
            if (widthPx <= 0 || heightPx <= 0 || !density.isFinite() || density <= 0f) return sample
            return PreviewWatchSize((widthPx / density).coerceAtLeast(80f),
                    (heightPx / density).coerceAtLeast(80f))
        }
    }
}
