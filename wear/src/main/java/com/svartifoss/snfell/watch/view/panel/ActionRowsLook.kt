package com.svartifoss.snfell.watch.view.panel

import android.graphics.Typeface
import com.svartifoss.snfell.common.CoverCorners
import com.svartifoss.snfell.watch.config.ButtonAction
import com.svartifoss.snfell.watch.config.LikeLook
import com.svartifoss.snfell.watch.view.queue.QueueRowSize
import com.svartifoss.snfell.watch.view.queue.QueueStyle

/**
 * Everything the quick panel's action rows are drawn from.
 *
 * Building these rows is most of the time the panel takes to open, and it used to be done at every
 * opening. Each row now carries the look it was drawn from, and rows drawn from an equal one stay.
 *
 * Whatever changes how a row looks has to be in here. Left out, it would not reach the rows until
 * something else changed. `ActionRowsContractTest` reads the drawing code for that.
 */
internal data class ActionRowsLook(
        val entries: List<IndexedValue<ButtonAction>>,
        /** Null when none of the entries is the like. */
        val like: LikeLook?,
        val tint: Int,
        /** What an icon with a colour of its own lies on, or null where that is no single colour. */
        val iconGround: Int?,
        val typeface: Typeface?,
        val rowSize: QueueRowSize,
        val panelStyle: String,
        val coverCorners: CoverCorners,
        val accents: List<Int>,
        /** How a cover fills its row, or null while covers stay beside the text. */
        val coverStyle: QueueStyle?
) {
    /** Whether the rows that carry [drawnFrom], from the first to the last, are the ones to show. */
    fun isDrawnBy(drawnFrom: List<Any?>): Boolean {
        val first = drawnFrom.firstOrNull() ?: return false
        return drawnFrom.size == entries.size && first == this && drawnFrom.all { it === first }
    }
}
