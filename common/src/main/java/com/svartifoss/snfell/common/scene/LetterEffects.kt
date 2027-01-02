package com.svartifoss.snfell.common.scene

import com.svartifoss.snfell.common.TextBackdropSpec
import com.svartifoss.snfell.common.TextOutlineSpec
import com.svartifoss.snfell.common.TextOutlineStyle
import com.svartifoss.snfell.common.TextShadowSpec
import com.svartifoss.snfell.common.WatchTypography

/**
 * What was chosen to lie around the letters of a text that a scene writes by itself: the shadow, the
 * outline and the plate that every other layout's title and artist can have. All of it is resolved,
 * in colours and in dp, so that [ScenePen] only has to draw it.
 */
data class LetterEffects(
        /** A colour with its strength in it, or 0 for none. */
        val shadow: Int = 0,
        val shadowBlur: Float = 0f,
        val shadowDrop: Float = 0f,
        val outline: Int = 0,
        /** In parts of the size of the letters, and the least of it. */
        val outlineWidth: Float = 0f,
        val outlineLeast: Float = 0f,
        val plate: Int = 0
) {
    companion object {
        /** Null where nothing was chosen, which leaves the drawing exactly as it was approved. */
        fun of(
                shadow: TextShadowSpec, outline: TextOutlineSpec, plate: TextBackdropSpec, accent: Int?
        ): LetterEffects? {
            if (shadow.isNone && outline.isNone && plate.isNone) return null
            fun colored(color: Int, alpha: Float) = SceneColors.faded(color, alpha)
            return LetterEffects(
                    shadow = if (shadow.isNone) 0 else colored(
                            TextShadowSpec.resolveColor(shadow.colorMode, shadow.customColor, accent), shadow.alpha),
                    shadowBlur = shadow.radiusDp, shadowDrop = shadow.offsetDp,
                    outline = if (outline.isNone) 0 else colored(
                            TextOutlineSpec.resolveColor(outline.colorMode, outline.customColor, accent), 1f),
                    outlineWidth = outline.style.widthFraction,
                    outlineLeast = TextOutlineStyle.MIN_WIDTH_DP,
                    plate = if (plate.isNone) 0 else colored(
                            TextBackdropSpec.resolveColor(plate.colorMode, plate.customColor, accent), plate.alpha))
        }

        /** The axes a text in Google Sans Flex has of its own, or null for any other and where none was moved. */
        fun axesOf(family: String?, axes: WatchTypography.FlexAxes): WatchTypography.FlexAxes? =
                axes.takeIf { WatchTypography.isFlexFont(family) && !it.isIdentity }
    }
}
