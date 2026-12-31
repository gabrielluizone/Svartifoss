package com.svartifoss.snfell.view.mainactivity

import kotlin.math.floor

/** How large the title of the main screen can be in the room its actions leave it. */
internal object ToolbarTitleFit {
    /** Below this it stops reading as the title of the screen, and an ellipsis is the lesser evil. */
    private const val SMALLEST = 0.68f

    /** A line of text is not exactly proportional to its size, so it aims a little short. */
    private const val MARGIN = 0.98f

    /** All in pixels: [textWidth] is how wide the title is at [fullSize]. */
    fun size(textWidth: Float, room: Float, fullSize: Float): Float {
        if (textWidth <= room || room <= 0f || textWidth <= 0f) return fullSize
        return floor(fullSize * maxOf(SMALLEST, MARGIN * room / textWidth))
    }
}
