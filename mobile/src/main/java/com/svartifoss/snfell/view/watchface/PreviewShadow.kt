package com.svartifoss.snfell.view.watchface

import kotlin.math.roundToInt

/**
 * The soft shadow under the miniature of the watch: how far down it falls and how far out it
 * spreads. The view keeps only a thin margin around the watch, so the whole shadow is drawn past
 * its edges, wherever the parent does not clip its children. Where it does, and in the pictures
 * drawn off screen, the shadow shrinks to the room there is: cut, it ends in a straight line.
 */
internal data class PreviewShadow(val offset: Float, val spread: Float) {

    companion object {
        /** Both in dp of the watch, so that a small miniature casts a small shadow. */
        const val OFFSET_DP = 6f
        const val SPREAD_DP = 16f

        /** How dark it is right at the edge of the watch, out of 255. */
        private const val EDGE_ALPHA = 0x42

        /** Where the falloff is sampled, from the edge of the watch to the end of the shadow. */
        val STOPS = floatArrayOf(0f, .2f, .4f, .6f, .8f, 1f)

        /** [room] is what there is below the watch, or null when nothing clips the shadow. */
        fun within(room: Float?, dpScale: Float): PreviewShadow {
            val reach = (OFFSET_DP + SPREAD_DP) * dpScale
            val scale = if (room == null || reach <= 0f) 1f else (room / reach).coerceIn(0f, 1f)
            return PreviewShadow(OFFSET_DP * dpScale * scale, SPREAD_DP * dpScale * scale)
        }

        /** Falls fast at first and then slowly, which is what makes an edge look soft. */
        fun colorAt(stop: Float): Int {
            val left = 1f - stop.coerceIn(0f, 1f)
            return (EDGE_ALPHA * left * left).roundToInt() shl 24
        }
    }
}
