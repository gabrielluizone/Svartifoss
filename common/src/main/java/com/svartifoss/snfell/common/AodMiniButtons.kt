package com.svartifoss.snfell.common

/**
 * The mini buttons on the always-on screen: the same ones in the same place and shape as on the
 * player, as an outline, in the one colour everything has there.
 *
 * What is behind a button is seen inside it, the cover above all, as in the buttons beside play. The
 * lines and the words of the layout end at its edge, so that none runs through the icon: both apps
 * take them out from under it. Over black there is nothing to see and it is simply painted black. The
 * watch draws the buttons as Views, or in Compose on Chat, and the phone on a Canvas, so the numbers
 * are here.
 */
object AodMiniButtons {
    const val OUTLINE_DP = 1.25f
    const val OUTLINE_ALPHA = .46f
    const val ICON_ALPHA = .78f

    /**
     * Whether the theme shows them there. A group that is fully transparent on the player stays so:
     * it is how somebody keeps the places and hides the drawing.
     */
    fun isShown(chosen: Boolean, active: Boolean, opacity: Float): Boolean = chosen && active && opacity > 0f

    /** Whether a button painted like [surface] has an outline there. An icon without a ground has none. */
    fun hasOutline(surface: MiniButtonSurfaces.Surface): Boolean =
            surface.followsFaceNeutral || surface.glass != null ||
                    surface.fillArgb != 0 || surface.strokeArgb != 0

    /** What gives a picture the shades of [tint], the one colour of the always-on screen. */
    fun iconMatrix(tint: Int): FloatArray {
        val red = (tint shr 16 and 0xFF) / 255f
        val green = (tint shr 8 and 0xFF) / 255f
        val blue = (tint and 0xFF) / 255f
        return floatArrayOf(
                LUMA_RED * red, LUMA_GREEN * red, LUMA_BLUE * red, 0f, 0f,
                LUMA_RED * green, LUMA_GREEN * green, LUMA_BLUE * green, 0f, 0f,
                LUMA_RED * blue, LUMA_GREEN * blue, LUMA_BLUE * blue, 0f, 0f,
                0f, 0f, 0f, 1f, 0f)
    }

    private const val LUMA_RED = .2126f
    private const val LUMA_GREEN = .7152f
    private const val LUMA_BLUE = .0722f
}
