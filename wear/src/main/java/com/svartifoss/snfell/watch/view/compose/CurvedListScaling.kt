package com.svartifoss.snfell.watch.view.compose

import androidx.compose.animation.core.Easing
import androidx.wear.compose.foundation.lazy.ScalingLazyColumnDefaults
import androidx.wear.compose.foundation.lazy.ScalingParams
import com.svartifoss.snfell.watch.view.ListCurve

/**
 * [ListCurve] as the scaling of a ScalingLazyColumn. Every list on the watch passes it, and its
 * rows do nothing of their own near the edges.
 */
val CurvedListScaling: ScalingParams = run {
    // The column counts from a little outside the screen, by a margin that also decides how early a
    // row is composed: without one, a row would pop in at the edge. The numbers below are the
    // curve's own, seen from there.
    val margin = 1f / 20f
    val whole = 1f + 2f * margin
    val usualStart = .4f
    val stretch = (usualStart + margin) / usualStart
    ScalingLazyColumnDefaults.scalingParams(
            edgeScale = ListCurve.EDGE_SCALE,
            edgeAlpha = ListCurve.EDGE_ALPHA,
            minElementHeight = ListCurve.SHORT_ROW / whole,
            maxElementHeight = ListCurve.TALL_ROW / whole,
            minTransitionArea = (ListCurve.SHORT_ROW_START + margin) / whole,
            maxTransitionArea = (ListCurve.TALL_ROW_START + margin) / whole,
            scaleInterpolator = Easing {
                ListCurve.EASING.transform((it * stretch).coerceAtMost(1f))
            },
            viewportVerticalOffsetResolver = { (it.maxHeight * margin).toInt() })
}
