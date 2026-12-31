package com.svartifoss.snfell.common.glass

import com.svartifoss.snfell.common.FaceGeometry
import com.svartifoss.snfell.common.TransportRow
import com.svartifoss.snfell.common.scene.SceneButtons
import kotlin.math.min

/**
 * One sheet of glass that previous, play and next lie on together, for the looks that have a
 * [GlassLook.sheet]. The buttons on it are painted, as `TransportColors` says: previous and next are
 * nothing but icons, and play is solid. So the glass itself never moves and never has to be worked out
 * again while a song plays.
 *
 * Everything is in dp of a screen that is `screen` dp large.
 */
object GlassSheet {
    /** How far it reaches past the outer edges of previous and next. */
    private const val ENDS = 3f

    /** The air between its edge and the ring around play. */
    private const val AIR = 4f

    /** How large play is where nothing goes around it, as a part of the height of the sheet. */
    const val PLAY = .8f

    /** The icon on it, as a part of play itself. */
    const val PLAY_ICON = .56f

    /** How much higher the title starts where the sheet comes nearer to it than the ring does, as a
     *  part of the screen. */
    const val LIFT = .04f

    /** How far from the middle of an icon the glass is made to suit it. */
    private const val ICON_ROOM = 20f

    fun expressive(screen: Float): GlassCut = FaceGeometry.Expressive.run {
        under(screen / 2f, screen / 2f, sideOffsetDp(screen), sideDp(screen),
                ringBoxDp(screen) - ringStrokeDp(screen) + 2f * AIR)
    }

    fun material(screen: Float): GlassCut = FaceGeometry.Material.run {
        under(screen / 2f, screen / 2f, sideOffsetDp(screen), SIDE_DP, screen * DISC + 2f * AIR)
    }

    /** For Glance and KitKat. Beside a rail of mini buttons previous and next lie below play, and the
     *  sheet is under those two alone. */
    fun row(layout: TransportRow.Layout, screen: Float): GlassCut {
        val side = layout.stepSize * screen
        val step = (layout.stepX(true) - layout.stepX(false)) / 2f * screen
        val middle = (.5f + (layout.stepX(true) + layout.stepX(false)) / 2f) * screen
        return under(middle, layout.stepY * screen, step, side,
                if (holdsPlay(layout)) layout.centerSize * screen else side, ends = 0f)
    }

    /** The pill that previous and next share in a layout that is drawn once for both apps, where one dp
     *  of the drawing is [scale] dp. Play is a button of its own there. */
    fun scene(buttons: SceneButtons, scale: Float): GlassCut = buttons.steps.run {
        under(centerX * scale, centerY * scale, (buttons.stepX(true) - centerX) * scale,
                2f * (right - buttons.stepX(true)) * scale, height * scale, ends = 0f)
    }

    /** Whether play lies on the sheet too, in a layout with a row of its own. */
    fun holdsPlay(layout: TransportRow.Layout): Boolean = layout.stepY == layout.controls

    /** The sheet around a middle at [x] and [y], with previous and next [step] to its sides. */
    private fun under(
            x: Float, y: Float, step: Float, side: Float, height: Float, ends: Float = ENDS
    ): GlassCut {
        val half = height / 2f
        val wide = step + side / 2f + ends
        fun icon(at: Float) = GlassShape.circle(at, y, min(half, ICON_ROOM))
        // The glass suits what lies behind the two icons on it, and not what play covers.
        return GlassCut(listOf(icon(x - step), icon(x + step)),
                GlassShape(x - wide, y - half, x + wide, y + half, half), parted = 0f)
    }
}
