package com.svartifoss.snfell.watch.view

/** The physical left edge of the player, independent of layout direction and watch density. */
internal object PlayerExitEdge {
    fun contains(startX: Float, width: Int): Boolean = width <= 0 || startX <= width * 0.1f
}
