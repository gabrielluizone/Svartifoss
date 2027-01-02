package com.svartifoss.snfell.common

import android.graphics.Paint
import android.graphics.Shader

/**
 * A paint whose gradients can be drawn [whole].
 *
 * A [Paint] keeps the alpha of the last colour it was given, and a shader is seen through it. So a
 * background that fills the screen with a faint tint and draws a gradient over it gets a gradient
 * just as faint. A Compose brush has an alpha of its own, and the same background comes out as
 * designed there. Where a canvas stands for what a Compose layout draws, as the ground its text is
 * measured on and the phone's preview do, it has to draw gradients as Compose does, or a screen that
 * is dark is taken for a pale one. Classic and Matejdro are drawn with a [Paint] on the watch too.
 */
class GradientPaint(flags: Int) : Paint(flags) {

    var whole = false

    override fun setShader(shader: Shader?): Shader? {
        if (whole && shader != null) alpha = 255
        return super.setShader(shader)
    }
}
