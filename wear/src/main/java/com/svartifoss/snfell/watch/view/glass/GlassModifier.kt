package com.svartifoss.snfell.watch.view.glass

import android.graphics.Path
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import com.svartifoss.snfell.common.glass.GlassBehind
import com.svartifoss.snfell.common.glass.GlassCut
import com.svartifoss.snfell.common.glass.GlassOrder
import com.svartifoss.snfell.common.glass.GlassPane
import com.svartifoss.snfell.common.glass.GlassPlace
import com.svartifoss.snfell.common.glass.GlassShape
import com.svartifoss.snfell.common.glass.GlassStyle
import com.svartifoss.snfell.common.glass.GlassTint

/** The outline of a control that is not cut like a rectangle: its edge and the line of light just
 *  inside it, in dp from the control's corner. */
internal class GlassEdge(val edge: Path, val line: Path)

/**
 * Lays glass under the content. [behind] is what it shows through it, or null while nobody knows.
 *
 * [orders] says what the glass is cut to, in dp from this element's corner, and is given the place
 * where that corner lies on the screen. It is read while drawing. So a spring or a press that it
 * reads moves the glass without composing or measuring anything, and glass that nothing moves is not
 * worked out a second time.
 *
 * Its shadow falls past the element. Put it before a clip and not after it.
 */
@Composable
internal fun Modifier.glass(
        behind: GlassBehind?,
        edge: (() -> GlassEdge)? = null,
        orders: (GlassPlace) -> List<GlassOrder>
): Modifier {
    val panes = remember { ArrayList<GlassPane>() }
    var place by remember { mutableStateOf<GlassPlace?>(null) }
    val density = LocalDensity.current.density
    // A layer of its own, or every step of a spring would have the whole face drawn again.
    return graphicsLayer().onGloballyPositioned {
        val corner = it.positionInRoot()
        place = GlassPlace(corner.x / density, corner.y / density)
    }.drawBehind {
        val sheets = orders(place ?: return@drawBehind)
        while (panes.size < sheets.size) panes += GlassPane()
        val own = edge?.invoke()
        drawIntoCanvas {
            val canvas = it.nativeCanvas
            canvas.save()
            canvas.scale(density, density)
            sheets.forEachIndexed { i, order ->
                panes[i].prepare(order, behind)
                if (own == null) panes[i].draw(canvas)
                else panes[i].draw(canvas, edge = own.edge, line = own.line)
            }
            canvas.restore()
        }
    }
}

/** One piece of glass for a control that is not cut from a row. [tint] is read while drawing. */
@Composable
internal fun Modifier.glass(
        behind: GlassBehind?, style: GlassStyle, piece: GlassShape, tint: () -> GlassTint,
        edge: (() -> GlassEdge)? = null
): Modifier = glass(behind, edge) { place ->
    listOf(GlassOrder(style, GlassCut(piece), listOf(tint()), place))
}
