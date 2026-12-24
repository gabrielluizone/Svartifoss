package com.svartifoss.snfell.watch.view.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumnDefaults
import androidx.wear.compose.foundation.lazy.ScalingParams
import com.svartifoss.snfell.watch.view.RoundListFit
import com.svartifoss.snfell.watch.view.RowFit

/**
 * Shrinks a list row as it nears the top or bottom of a round screen, so that its content never
 * runs off the glass - see [RoundListFit]. Nothing happens on a square screen.
 *
 * Put it first on the row, so that the background shrinks with the content. The list itself must
 * not scale its rows as well: give it [roundListScalingParams].
 */
@Composable
fun Modifier.fitRoundScreen(cornerRadius: Dp = 26.dp): Modifier {
    if (!LocalConfiguration.current.isScreenRound) return this
    val density = LocalDensity.current
    val corner = with(density) { cornerRadius.toPx() }
    val inset = with(density) { RoundListFit.CONTENT_INSET_DP.dp.toPx() }
    var fit by remember { mutableStateOf(RowFit.NONE) }
    return this
            // Measured outside the layer below, so the row's own shrinking never moves what is
            // measured.
            .onGloballyPositioned { row ->
                fit = RoundListFit.of(
                        top = row.positionInRoot().y,
                        height = row.size.height.toFloat(),
                        width = row.size.width.toFloat(),
                        cornerRadius = corner,
                        diameter = row.findRootCoordinates().size.width.toFloat(),
                        inset = inset)
            }
            // Read while drawing: scrolling redraws the layer without recomposing the row.
            .graphicsLayer {
                scaleX = fit.scale
                scaleY = fit.scale
                alpha = fit.alpha
                transformOrigin = TransformOrigin(.5f, fit.pivotY)
            }
}

/**
 * The scaling a list of [fitRoundScreen] rows asks of its ScalingLazyColumn: none on a round screen,
 * where the rows fit themselves to the circle, and the usual one on a square screen.
 */
@Composable
fun roundListScalingParams(): ScalingParams =
        if (LocalConfiguration.current.isScreenRound) {
            ScalingLazyColumnDefaults.scalingParams(edgeScale = 1f, edgeAlpha = 1f)
        } else {
            ScalingLazyColumnDefaults.scalingParams()
        }
