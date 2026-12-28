package com.svartifoss.snfell.watch.view.compose

import android.graphics.RectF
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import com.svartifoss.snfell.common.MoonShadow

/**
 * The shadow of a cover cut as a moon, over everything drawn inside the box it is applied to, so it
 * goes after the clip. [heard] is how far the song is, from 0 to 1. Nothing when [moon] is false.
 */
@Composable
fun Modifier.moonShadow(moon: Boolean, heard: Float): Modifier {
    if (!moon) return this
    val shadow = remember { MoonShadow() }
    val box = remember { RectF() }
    return drawWithContent {
        drawContent()
        // The moon is round, also in a window that is not square.
        val side = size.minDimension
        box.set((size.width - side) / 2f, (size.height - side) / 2f,
                (size.width + side) / 2f, (size.height + side) / 2f)
        drawIntoCanvas { shadow.draw(it.nativeCanvas, box, heard) }
    }
}
