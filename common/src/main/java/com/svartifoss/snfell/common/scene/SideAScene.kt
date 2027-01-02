package com.svartifoss.snfell.common.scene

import android.graphics.RectF
import android.graphics.Paint
import com.svartifoss.snfell.common.TextCase
import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Shader
import com.svartifoss.snfell.common.ScreenQuadrant
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.veil
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.halfWidth
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.max

/**
 * The first side of a record. What is printed around its label is the progress: the letters light up
 * in the order they are read in, the title first and then the artist.
 */
internal object SideAScene : Scene() {
    /** The cover is the label. */
    private const val LABEL = 68f

    /** How dark it is at the foot of the clock, if the cover does not ask for more. */
    private const val CLOCK_DARK = .37f

    /** The title stands on the upper half of this circle and the artist hangs from the lower half of the other. */
    private const val TITLE_RADIUS = 83.5f
    private const val ARTIST_RADIUS = 97f
    private const val TITLE_SPAN = 162f
    private const val ARTIST_SPAN = 146f
    private const val UP = -90f
    private const val DOWN = 90f

    private const val UNLIT = .36f
    private const val ICON_X = 91f
    private const val ICON = 18.5f

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Record(song, pen)

    private class Record(song: SceneSong, pen: ScenePen) : Prepared() {
        private val window = song.coverShape?.let { CoverWindow(it, LABEL, LABEL, LABEL) }
        private val label = label(song, pen, window)
        private val titleType = song.type.title
        private val artistType = song.type.artist
        private val letters = song.title.length
        private val others = song.artist.length
        private val open = song.open(WHITE)
        private val title = ArcText(pen, song.type.title.said(song.title, TextCase.UPPERCASE),
                song.type.title.lettering(Lettering(SceneFont("jost", 600), 21f, 3.2f), most = 1.2f),
                TITLE_RADIUS, UP, TITLE_SPAN, SceneMath.LEAST_TITLE)
                .Light(song.type.title.ink(song.titleInk ?: song.open(WHITE)), unlit(song.type.title, song.titleInk))
        private val artist = ArcText(pen, song.type.artist.said(song.artist, TextCase.UPPERCASE),
                song.type.artist.lettering(Lettering(SceneFont("jost"), 17f, 3f), most = 1.2f),
                ARTIST_RADIUS, DOWN, ARTIST_SPAN, clockwise = false)
                .Light(song.type.artist.ink(song.artistInk ?: song.open(song.colors.m[80])), unlit(song.type.artist, song.artistInk))

        /** What has not been read yet, in the chosen colour too: most of a song passes before the artist is lit. */
        private fun unlit(type: SceneType, ink: Int?): Int = type.ink(faded(ink ?: open, UNLIT))

        override fun draw(pen: ScenePen, now: SceneMoment) {
            pen.picture(label, CENTER - LABEL, CENTER - LABEL, 2f * LABEL, 2f * LABEL)
            if (window != null) {
                pen.canvas.save()
                pen.canvas.translate(CENTER - LABEL, CENTER - LABEL)
                window.night(pen.canvas, now.moonHeard)
                pen.canvas.restore()
            }
            pen.canvas.drawCircle(CENTER, CENTER, LABEL + 4.5f, pen.stroke(faded(open, .22f), .9f))
            pen.zone(now, ScreenQuadrant.LEFT, CENTER - ICON_X)
            pen.zone(now, ScreenQuadrant.RIGHT, CENTER + ICON_X)
            if (now.isMessage) return
            val first = if (now.showTitle) letters else 0
            val second = if (now.showArtist) others else 0
            if (first > 0) title.draw(pen, shareOf(now.heard, first + second, 0, first),
                    now.heardInk?.let(titleType::ink))
            if (second > 0) artist.draw(pen, shareOf(now.heard, first + second, first, second),
                    now.heardInk?.let(artistType::ink))
            pen.pausedMark(CENTER, CENTER, 21f, 1f - now.flow)
        }

        private fun ScenePen.zone(now: SceneMoment, zone: Int, x: Float) {
            now.zones[zone]?.let { icon(it, x, CENTER, ICON, faded(open, .8f)) }
        }
    }

    /**
     * How much of a text is lit when [heard] of the song is over. It has [count] of all the
     * [letters], after [before] others.
     */
    internal fun shareOf(heard: Float, letters: Int, before: Int, count: Int): Float =
            ((heard * letters - before) / count).coerceIn(0f, 1f)

    /** The cover, dark where the clock is. Without one it is a plain label with the hole in its middle. */
    private fun label(song: SceneSong, pen: ScenePen, window: CoverWindow?): Bitmap = pen.paint(song.scale, 2f * LABEL, 2f * LABEL) {
        val outline = window?.path()
        fun disc(paint: Paint) =
                if (outline == null) canvas.drawCircle(LABEL, LABEL, LABEL, paint) else canvas.drawPath(outline, paint)
        val box = window?.box ?: RectF(0f, 0f, 2f * LABEL, 2f * LABEL)
        val paper = song.cover?.shader(box.left, box.top, box.width(), box.height())
                ?: LinearGradient(0f, 0f, 0f, 2f * LABEL, song.colors.m[40], song.colors.m[25], Shader.TileMode.CLAMP)
        disc(shade(paper))
        if (song.cover == null) {
            canvas.drawCircle(LABEL, LABEL, 57f, stroke(faded(song.colors.m[80], .3f), .9f))
            canvas.drawCircle(LABEL, LABEL, 24f, stroke(faded(song.colors.m[80], .3f), .9f))
            canvas.drawCircle(LABEL, LABEL, 4f, fill(BLACK))
        }
        val clock = song.cover?.let { veil(it.lightest(.36f, .05f, .64f, .14f), CLOCK_DARK) } ?: CLOCK_DARK
        disc(shade(LinearGradient(0f, 0f, 0f, 44f,
                intArrayOf(faded(BLACK, max(.62f, clock)), faded(BLACK, clock), faded(BLACK, 0f)),
                floatArrayOf(0f, .4f, 1f), Shader.TileMode.CLAMP)))
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = CENTER - LABEL + 17f, size = 13f, color = WHITE, width = 66f,
                    top = CENTER - LABEL + 4f))

    override fun block(now: SceneMoment): SceneBlock? = message(now, top = 72f, bottom = 158f, width = 112f)

    /** Along both lines of text in one song. */
    override fun speed(now: SceneMoment): Float = now.pace(480f)

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        canvas.drawCircle(CENTER, CENTER, LABEL, pen.stroke(now.ink(.3f), 1f))
        if (now.showProgress && !now.isMessage) {
            canvas.drawArc(CENTER - LABEL, CENTER - LABEL, CENTER + LABEL, CENTER + LABEL, UP, 360f * now.heard,
                    false, pen.stroke(now.ink(.85f), 1.6f))
        }
        if (now.showTitle) {
            ArcText(pen, now.title.uppercase(), Lettering(SceneFont(now.titleFamily), 18f, 3f), TITLE_RADIUS, UP, TITLE_SPAN,
                    SceneMath.LEAST_TITLE).draw(pen, now.ink(.75f))
        }
        if (now.showArtist) {
            ArcText(pen, now.artist.uppercase(), Lettering(SceneFont(now.titleFamily, 300), 15f, 3f), ARTIST_RADIUS, DOWN,
                    ARTIST_SPAN, clockwise = false).draw(pen, now.ink(.5f))
        }
        now.clock?.let {
            pen.clock(it, CENTER, CENTER + 13f, Lettering(SceneFont(now.clockFamily, 300), 40f), now.ink(.88f))
        }
    }
}
