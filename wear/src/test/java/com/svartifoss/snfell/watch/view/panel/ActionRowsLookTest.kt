package com.svartifoss.snfell.watch.view.panel

import com.svartifoss.snfell.common.CoverCorners
import com.svartifoss.snfell.common.IconInk
import com.svartifoss.snfell.proto.LikeState
import com.svartifoss.snfell.watch.config.ButtonAction
import com.svartifoss.snfell.watch.config.LikeLook
import com.svartifoss.snfell.watch.view.queue.QueueRowSize
import com.svartifoss.snfell.watch.view.queue.QueueStyle
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ActionRowsLookTest {

    private val entries = listOf(
            ButtonAction("search", icon = null, title = "Search"),
            ButtonAction("like", icon = null, title = "Like")).withIndex().toList()

    private val drawn = ActionRowsLook(
            entries = entries,
            like = LikeLook(LikeState.NOT_LIKED),
            tint = 1,
            iconGround = null,
            typeface = null,
            rowSize = QueueRowSize.NORMAL,
            panelStyle = "glass",
            coverCorners = CoverCorners.uniform(.5f),
            accents = listOf(1, 2, 3),
            coverStyle = null)

    @Test
    fun `rows stay while everything they show is the same`() {
        assertTrue(drawn.copy().isDrawnBy(listOf(drawn, drawn)))
    }

    @Test
    fun `rows are drawn again when anything they show changes`() {
        val changes = mapOf(
                "an entry" to drawn.copy(entries = entries.map { (index, action) ->
                    IndexedValue(index, action.copy(title = "${action.title}!"))
                }),
                "the place of an entry in the menu" to drawn.copy(entries = entries.map { (index, action) ->
                    IndexedValue(index + 1, action)
                }),
                "the like" to drawn.copy(like = LikeLook(LikeState.LIKED)),
                "the tint" to drawn.copy(tint = 2),
                "the ground of the icons" to drawn.copy(iconGround = 3),
                "the color of an icon" to drawn.copy(entries = entries.map { (index, action) ->
                    IndexedValue(index, action.copy(iconInk = IconInk(0xFF2196F3.toInt())))
                }),
                "the row size" to drawn.copy(rowSize = QueueRowSize.entries.first { it != QueueRowSize.NORMAL }),
                "the cover shape" to drawn.copy(coverCorners = CoverCorners.uniform(.2f)),
                "the style" to drawn.copy(panelStyle = "tonal"),
                "a colour" to drawn.copy(accents = listOf(1, 2, 4)),
                "the covers" to drawn.copy(coverStyle = QueueStyle.COVER))

        changes.forEach { (what, look) -> assertFalse(what, look.isDrawnBy(listOf(drawn, drawn))) }
    }

    @Test
    fun `rows that were taken away or put there by something else are not kept`() {
        assertFalse("none", drawn.isDrawnBy(emptyList()))
        assertFalse("one is missing", drawn.isDrawnBy(listOf(drawn)))
        assertFalse("the favourites as a grid", drawn.isDrawnBy(listOf(null, null)))
        assertFalse("one is not ours", drawn.isDrawnBy(listOf(drawn, null)))
        assertFalse("two different drawings", drawn.isDrawnBy(listOf(drawn, drawn.copy())))
    }
}
