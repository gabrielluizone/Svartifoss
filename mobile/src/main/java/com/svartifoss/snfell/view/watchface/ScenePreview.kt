package com.svartifoss.snfell.view.watchface

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.SparseArray
import androidx.annotation.DrawableRes
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.drawable.toBitmap
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.CoverTreatment
import com.svartifoss.snfell.common.GroundPicture
import com.svartifoss.snfell.common.IconInk
import com.svartifoss.snfell.common.ScreenQuadrant
import com.svartifoss.snfell.common.TransportGlyph
import com.svartifoss.snfell.common.TransportMorph
import com.svartifoss.snfell.common.scene.AppSceneFonts
import com.svartifoss.snfell.common.scene.Scene
import com.svartifoss.snfell.common.scene.SceneAlwaysOn
import com.svartifoss.snfell.common.scene.SceneClock
import com.svartifoss.snfell.common.scene.SceneColors
import com.svartifoss.snfell.common.scene.SceneCover
import com.svartifoss.snfell.common.scene.SceneDeal
import com.svartifoss.snfell.common.scene.SceneFonts
import com.svartifoss.snfell.common.scene.SceneIcon
import com.svartifoss.snfell.common.scene.SceneLine
import com.svartifoss.snfell.common.scene.SceneMath
import com.svartifoss.snfell.common.scene.SceneMoment
import com.svartifoss.snfell.common.scene.ScenePage
import com.svartifoss.snfell.common.scene.ScenePen
import com.svartifoss.snfell.common.scene.ScenePose
import com.svartifoss.snfell.common.scene.SceneSong
import com.svartifoss.snfell.common.scene.SceneStage
import com.svartifoss.snfell.view.settings.WatchFontCatalog

/**
 * What the miniature needs to draw a scene, which is a layout both apps draw with the same code.
 * [redraw] is called when the pictures of a song are ready.
 */
internal class ScenePreview(private val context: Context, redraw: () -> Unit) {
    val fonts: SceneFonts = fontsOf(context)

    /** The frame being drawn. The preview fills it in. */
    val now = SceneMoment()
    val clock = SceneClock()

    /** The songs of a layout that deals them, see [SceneDeal]. */
    val deal = SceneDeal()
    private val pose = ScenePose()

    private val pen = ScenePen(fonts)
    private val stage = SceneStage(fonts, redraw)

    private var filteredFrom: Bitmap? = null
    private var cover: SceneCover? = null
    private var lastColors: SceneColors? = null

    /** A scene worker can still be drawing when the preview frees its copy. */
    fun coverOf(bitmap: Bitmap?): SceneCover? {
        if (bitmap == null || bitmap.isRecycled) return null
        if (cover == null || filteredFrom !== bitmap) {
            cover = SceneCover(bitmap.copy(Bitmap.Config.ARGB_8888, false))
            filteredFrom = bitmap
        }
        return cover
    }

    private var next: SceneCover? = null
    private var nextSource: Bitmap? = null
    private var nextTreatment: CoverTreatment? = null

    /** Drop prepared layers too. A worker can still hold its copy until it finishes. */
    fun clearArtwork() {
        stage.clear()
        deal.clear()
        cover = null
        filteredFrom = null
        next = null
        nextSource = null
        now.next = null
    }

    /** Satellite's next song uses another sample with the same treatment. */
    fun nextOf(bitmap: Bitmap?, treatment: CoverTreatment): SceneCover? {
        if (bitmap == null || bitmap.isRecycled) return null
        if (nextSource !== bitmap || nextTreatment != treatment) {
            next = SceneCover(treatment.applyTo(bitmap))
            nextSource = bitmap
            nextTreatment = treatment
        }
        return next
    }

    private var marks: TransportMorph? = null
    private var marked: Pair<TransportGlyph, TransportGlyph>? = null

    /** The user's play mark on its way to their pause mark. */
    fun marksOf(play: TransportGlyph, pause: TransportGlyph): TransportMorph {
        val chosen = play to pause
        return marks?.takeIf { marked == chosen }
                ?: TransportMorph(play, pause).also { marks = it; marked = chosen }
    }

    private val icons = arrayOfNulls<SceneIcon>(ScreenQuadrant.COUNT)

    /** The icon the user has on a touch [zone]. */
    fun iconOf(zone: Int, picture: Bitmap, tinted: Boolean, ink: IconInk?): SceneIcon =
            icons[zone]?.takeIf { it.picture === picture && it.tinted == tinted && it.ink == ink }
                    ?: SceneIcon(picture, tinted, ink).also { icons[zone] = it }

    private val samples = SparseArray<SceneIcon>()

    /** An icon of our own, for a zone nothing is known about. */
    fun sampleIcon(@DrawableRes drawable: Int): SceneIcon? = samples[drawable]
            ?: AppCompatResources.getDrawable(context, drawable)
                    ?.toBitmap(SAMPLE_ICON_PX, SAMPLE_ICON_PX)
                    ?.let { SceneIcon(it, tinted = true) }
                    ?.also { samples.put(drawable, it) }

    fun colorsOf(main: Int, second: Int, third: Int): SceneColors {
        val colors = SceneColors(main, second, third)
        return lastColors?.takeIf { it == colors } ?: colors.also { lastColors = it }
    }

    /**
     * Draws [scene] on the round screen of [size] pixels whose corner is at [left], [top]. A preview
     * that only makes one picture of itself has to [wait] for the scene's own. In a scene that deals
     * its songs the next one is dealt at [nowMs] where [dealt], and its cards are drawn by [drawCard].
     */
    fun draw(
            canvas: Canvas, scene: Scene, song: SceneSong, left: Float, top: Float, size: Float, wait: Boolean,
            dealt: Boolean = false, nowMs: Long = 0L
    ) {
        stage.show(scene, song, wait)
        // The last song's are shown until then, and nothing in place of another layout's.
        val shown = stage.shown?.takeIf { it.scene === scene && it.song.scale == song.scale }
        deal.show(shown?.takeIf { scene.deals }, dealt)
        if (shown == null) return
        if (scene.deals) deal.advance(nowMs, dealt, hasNext = now.next != null && now.details && !now.isMessage)
        canvas.save()
        canvas.translate(left, top)
        pen.on(canvas, size) { shown.pictures.draw(pen, now) }
        canvas.restore()
    }

    /** One card of the pile, [SceneMoment.card]. Its text goes over it, and the next card over both. */
    fun drawCard(canvas: Canvas, left: Float, top: Float, size: Float) {
        val card = now.card ?: return
        canvas.save()
        canvas.translate(left, top)
        pen.on(canvas, size) { card.shown.pictures.drawCard(pen, now) }
        canvas.restore()
    }

    private var page: GroundPicture? = null
    private var pageKey: List<Any?>? = null

    /** What the words of [scene] lie on over a pale [background], see [ScenePage]. Call it after [draw]. */
    fun pageOf(scene: Scene, background: GroundPicture): GroundPicture {
        val shown = stage.shown?.takeIf { it.scene === scene } ?: return background
        val key = listOf(background, shown, deal.cards.lastOrNull(), now.ground, now.details, now.showHeard,
                now.heardInk, now.colors, now.isMessage)
        page?.takeIf { key == pageKey }?.let { return it }
        return ScenePage.of(background, pen) {
            shown.pictures.draw(pen, now)
            if (scene.deals) {
                for (card in deal.cards) {
                    now.card = card
                    card.shown.pictures.drawCard(pen, now)
                }
                now.card = null
            }
        }.also {
            page = it
            pageKey = key
        }
    }

    /** What [write] writes lies as the thing it is written on does, where that is not straight. */
    inline fun lying(
            canvas: Canvas, scene: Scene, part: SceneLine.Part, left: Float, top: Float, size: Float, write: () -> Unit
    ) {
        val turned = lay(canvas, scene, part, left, top, size)
        write()
        if (turned) canvas.restore()
    }

    fun lay(
            canvas: Canvas, scene: Scene, part: SceneLine.Part, left: Float, top: Float, size: Float
    ): Boolean {
        if (!scene.lies(part, now, pose)) return false
        canvas.save()
        pose.onto(canvas, scaleOf(size), left, top)
        return true
    }

    /** The ordinary text of [scene]. Call it after [draw]. */
    fun linesOf(scene: Scene): List<SceneLine> =
            stage.shown?.takeIf { it.scene === scene }?.pictures?.lines(now) ?: scene.lines(now)

    /** What [scene] has over its text. Call it after [draw] and the text. */
    fun drawOver(canvas: Canvas, scene: Scene, left: Float, top: Float, size: Float) {
        val shown = stage.shown?.takeIf { it.scene === scene } ?: return
        canvas.save()
        canvas.translate(left, top)
        pen.on(canvas, size) { shown.pictures.drawOver(pen, now) }
        canvas.restore()
    }

    /** Mini buttons at the bottom begin at [rowTop], a part of the height, which is 1 without them. */
    fun drawAlwaysOn(canvas: Canvas, scene: Scene, left: Float, top: Float, size: Float, rowTop: Float) {
        canvas.save()
        canvas.translate(left, top)
        SceneAlwaysOn.draw(scene, pen, canvas, size, now, rowTop)
        canvas.restore()
    }

    /** The triangle a paused song has before one of its lines. All of it in pixels of [canvas]. */
    fun drawPausedMark(canvas: Canvas, x: Float, y: Float, size: Float, color: Int) =
            pen.on(canvas, SceneMath.SIZE) {
                pen.playMark(x, y, size, playing = false, color = color)
            }

    companion object {
        private const val SAMPLE_ICON_PX = 72
        private var shared: SceneFonts? = null

        /** One set of them for all the previews, since each family takes memory. */
        @Synchronized
        fun fontsOf(context: Context): SceneFonts {
            val app = context.applicationContext
            return shared ?: AppSceneFonts(app, WatchFontCatalog::sceneResourceFor,
                    { WatchFontCatalog.typefaceFor(app, it) },
                    R.font.google_sans_regular, R.font.google_sans_bold).also { shared = it }
        }

        /** Pixels per dp of the drawing on a screen [size] pixels wide. */
        fun scaleOf(size: Float): Float = size / SceneMath.SIZE
    }
}
