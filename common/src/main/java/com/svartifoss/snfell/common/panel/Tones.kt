package com.svartifoss.snfell.common.panel

import com.svartifoss.snfell.common.scene.SceneColors

internal fun mix(from: Int, to: Int, amount: Float) = SceneColors.mix(from, to, amount)

internal fun faded(color: Int, alpha: Float) = SceneColors.faded(color, alpha)

internal const val WHITE = 0xFFFFFFFF.toInt()
internal const val BLACK = 0xFF000000.toInt()

internal fun white(alpha: Float) = faded(WHITE, alpha)

internal fun black(alpha: Float) = faded(BLACK, alpha)
