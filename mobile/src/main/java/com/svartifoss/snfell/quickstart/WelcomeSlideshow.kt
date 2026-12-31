package com.svartifoss.snfell.quickstart

/**
 * One photo behind the welcome screen. [key] names its file, `res/drawable-nodpi/welcome_photo_<key>.webp`,
 * and [photographer] and [unsplashId] are its credit, shown in the Credits screen and kept in
 * `licenses/unsplash/README.md` (`WelcomePhotosTest` holds the three together).
 */
internal data class WelcomePhoto(val key: String, val photographer: String, val unsplashId: String)

/**
 * The pure half of the welcome screen ([WelcomeActivity]): which photos it shows, in what order and
 * for how long, and how small a photo can be decoded for a screen. No Android here, so a JVM test
 * pins it.
 */
internal object WelcomeSlideshow {

    /**
     * Night, mist, mountains and cold, as the name is: Svartifoss is a waterfall in Iceland. The
     * peak opens because its subject sits in the upper half, clear of the text; the waterfall's own
     * subject is low in its frame, under the buttons, so it comes later in the round.
     */
    val photos: List<WelcomePhoto> = listOf(
            WelcomePhoto("peak", "Filip Kvasnak", "dvpgwGK7HR8"),
            WelcomePhoto("waterfall", "Sean Gatz", "8wNRDxo9BOk"),
            WelcomePhoto("mist", "Filip Kvasnak", "MzXby629N3E"),
            WelcomePhoto("lamp", "Alexander Fastovets", "HfRZQzAZ0cg"),
            WelcomePhoto("stars", "Peter Herrmann", "F3J8xS_DlsA"),
            WelcomePhoto("road", "chmyphotography", "qI5XixBb6TU"),
    )

    /** How long a photo stays before the next one fades in. */
    const val HOLD_MS = 6_000L

    /** How long one photo takes to fade into the next. */
    const val FADE_MS = 1_400L

    /** How much a photo grows while it is on screen: a slow drift that keeps a still photo alive. */
    const val DRIFT_SCALE = 1.06f

    /** The photo after [index], back to the first after the last. */
    fun next(index: Int, count: Int): Int = if (count <= 0) 0 else (index + 1).mod(count)

    /** Whether the photos change at all. With the system's animations off they hold still, and one
     *  photo has nothing to change to. */
    fun rotates(count: Int, animationsEnabled: Boolean): Boolean = animationsEnabled && count > 1

    /**
     * Whether the welcome screen's buttons fit side by side: each label, at the [needed] width it
     * takes with its padding, has to fit in its half of [available] once the [gap] between them is
     * taken out. Otherwise, on a narrow screen or with large text, they are stacked.
     */
    fun sideBySide(needed: List<Float>, available: Int, gap: Int): Boolean {
        if (needed.isEmpty() || available <= 0) return true
        val half = (available - gap * (needed.size - 1)) / needed.size.toFloat()
        return needed.all { it <= half }
    }

    /**
     * The largest power of two a [photoWidth]×[photoHeight] photo can be divided by while still
     * covering a [viewWidth]×[viewHeight] view without being enlarged. The photo is cropped to fill
     * the view (centre crop), so it has to cover both sides. 1 when either size is unknown.
     */
    fun sampleSize(photoWidth: Int, photoHeight: Int, viewWidth: Int, viewHeight: Int): Int {
        if (photoWidth <= 0 || photoHeight <= 0 || viewWidth <= 0 || viewHeight <= 0) return 1
        var sample = 1
        while (photoWidth / (sample * 2) >= viewWidth && photoHeight / (sample * 2) >= viewHeight) {
            sample *= 2
        }
        return sample
    }
}
