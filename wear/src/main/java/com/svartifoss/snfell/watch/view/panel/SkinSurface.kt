package com.svartifoss.snfell.watch.view.panel

import android.graphics.RectF
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import com.svartifoss.snfell.common.panel.PanelColors
import com.svartifoss.snfell.common.panel.PanelSkin
import com.svartifoss.snfell.common.panel.SkinPen

/** A layout's round button behind a Compose control, under its ripple and free of its clip. */
@Composable
fun Modifier.skinButton(skin: PanelSkin, colors: PanelColors): Modifier =
        skinSurface { pen, box -> skin.button(pen, box, false, colors) }

/** A layout's row or pill behind a Compose control. */
@Composable
fun Modifier.skinRow(skin: PanelSkin, colors: PanelColors): Modifier =
        skinSurface { pen, box -> skin.row(pen, box, colors, true) }

@Composable
private fun Modifier.skinSurface(draw: (SkinPen, RectF) -> Unit): Modifier {
    val density = LocalDensity.current.density
    val pen = remember(density) { SkinPen(density) }
    val box = remember { RectF() }
    return drawBehind {
        drawIntoCanvas {
            box.set(0f, 0f, size.width, size.height)
            draw(pen.on(it.nativeCanvas), box)
        }
    }
}
