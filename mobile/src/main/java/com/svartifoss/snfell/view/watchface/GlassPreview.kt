package com.svartifoss.snfell.view.watchface

import android.graphics.Canvas
import android.graphics.Path
import android.graphics.RectF
import com.svartifoss.snfell.common.glass.GlassBehind
import com.svartifoss.snfell.common.glass.GlassOrder
import com.svartifoss.snfell.common.glass.GlassPane
import com.svartifoss.snfell.common.glass.GlassSpring
import com.svartifoss.snfell.common.glass.GlassStyle
import java.util.EnumMap

/**
 * The controls of glass on the miniature, drawn with the code that draws them on the watch.
 *
 * It keeps what it has worked out from one frame to the next, so glass that rests costs a few small
 * shapes. A miniature without any glass never makes one of these.
 */
internal class GlassPreview {
    val opening = GlassOpening()

    private val panes = HashMap<String, GlassPane>()
    private val pictures = EnumMap<GlassStyle, GlassBehind>(GlassStyle::class.java)
    private var madeFrom: Any? = null

    fun clearArtwork() {
        pictures.clear()
        panes.clear()
        madeFrom = null
    }

    /** What lies behind the controls, softened for [style]. [picture] is asked for it again only
     *  when [from], everything that decides how it looks, is another one than the last time. */
    fun behind(style: GlassStyle, from: Any, picture: () -> GlassBehind): GlassBehind {
        if (from != madeFrom) {
            pictures.clear()
            madeFrom = from
        }
        return pictures.getOrPut(style) { picture().softenedFor(style) }
    }

    /**
     * Draws a sheet of glass where its order says it lies, on a [screen] with [scale] pixels for each
     * dp of the watch. [name] tells it from the other sheets of the same layout.
     */
    fun draw(
            canvas: Canvas, name: String, order: GlassOrder, behind: GlassBehind, screen: RectF,
            scale: Float, edge: Path? = null, line: Path? = null
    ) {
        val pane = panes.getOrPut(name, ::GlassPane)
        pane.prepare(order, behind)
        canvas.save()
        canvas.translate(screen.left, screen.top)
        canvas.scale(scale, scale)
        canvas.translate(order.place.x, order.place.y)
        canvas.rotate(order.place.degrees)
        pane.draw(canvas, edge = edge, line = line)
        canvas.restore()
    }
}

/**
 * How far the playback buttons lie apart: 1 while the music plays, 0 while it is paused, and on a
 * spring in between. The watch has the same spring in Compose.
 */
internal class GlassOpening {
    var open = 0f
        private set

    private var playing: Boolean? = null
    private var from = 0f
    private var since = 0L

    /**
     * Moves on to [now], in milliseconds, and returns whether the next frame looks different. A
     * picture that does not move, and the first look at a song, show the state as it is.
     */
    fun advance(playing: Boolean, moves: Boolean, now: Long): Boolean {
        val to = if (playing) 1f else 0f
        if (this.playing == null || !moves) {
            open = to
            from = to
        } else if (this.playing != playing) {
            from = open
            since = now
        }
        this.playing = playing
        if (from == to) return false
        val seconds = (now - since) / 1000f
        open = from + (to - from) * GlassSpring.at(seconds)
        if (seconds < GlassSpring.SETTLED) return true
        from = to
        return false
    }
}
