package com.svartifoss.snfell.watch.view.compose

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.svartifoss.snfell.common.Lobes

/** The Cookie outline ([Lobes]) as a Compose [Shape], from the same points the miniature draws. */
object LobesShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val points = Lobes.outline(0f, 0f, size.width, size.height)
        return Outline.Generic(Path().apply {
            moveTo(points[0], points[1])
            for (index in 1 until Lobes.STEPS) {
                lineTo(points[index * 2], points[index * 2 + 1])
            }
            close()
        })
    }
}
