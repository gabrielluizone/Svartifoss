package com.svartifoss.snfell.common

/**
 * The smallest text the watch draws, from the "Font sizes" rule of Google's Wear OS app quality
 * guidelines (WO-V14): 12sp for the text a screen is about, 10sp for the text around it.
 *
 * Nothing used to state a floor, so sizes were chosen by eye and several layouts set the artist in
 * 8sp capitals. `WatchTextFloorTest` (wear) keeps new text above these.
 *
 * A size the user picks is theirs: the title and artist size controls go below 100%, and the text
 * follows them past these numbers.
 */
object WatchTextSize {
    /** The artist, a time, a label: what supports the main text. */
    const val MIN_SP = 10f

    /** The track's title, a sentence to read: what the screen is about. */
    const val MIN_TITLE_SP = 12f

    /** The most the automatic text modes take off a line before they wrap it, scroll it or cut it. */
    private const val SHRINK = .62f

    /**
     * Where a line set at [designed] stops shrinking to fit: [SHRINK] of that size, but never under
     * [minimum]. A line already designed smaller than [minimum] does not shrink at all.
     *
     * Any unit works as long as both are in it. The watch passes sp, the phone's miniature pixels.
     */
    fun shrinkFloor(designed: Float, minimum: Float): Float =
            maxOf(designed * SHRINK, minOf(designed, minimum))

    /**
     * What a line that is [width] wide has for its words. Slanted letters lean out of the width they
     * are measured with, and a view cuts off what is past its edge, so they get a little less.
     */
    fun room(width: Float, slanted: Boolean): Float = if (slanted) width * .96f else width
}
