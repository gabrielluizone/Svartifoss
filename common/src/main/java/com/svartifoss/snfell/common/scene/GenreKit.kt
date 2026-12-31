package com.svartifoss.snfell.common.scene

import android.graphics.Path
import android.graphics.RectF
import com.svartifoss.snfell.common.CoverCut
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max

/*
 * What the twenty layouts the owner chose on 2026-12-31 share, one for each kind of music. Like the
 * ten before them, each is also a set of pieces that any theme can take: its panels are a panel
 * style, its letters are families of the font picker, its cover window takes the chosen cover shape
 * and the chosen filter, and its own ground and extras can be switched off, which leaves the chosen
 * background behind it. Nothing in them is a fixed colour of their own where the song can give one:
 * what they draw takes the cover's colours, and what moves takes its pace from the song.
 */

/**
 * A beat at [bpm]: 1 on the hit, falling to 0 before the next one. [pattern] says which eighths
 * are hit, for a rhythm that is not on every beat. Nothing beats while the song is paused, or where
 * things may not move only to look good.
 */
internal fun beatOf(now: SceneMoment, bpm: Float, pattern: BooleanArray? = null, decay: Float = 5f): Float {
    if (!now.decorated || now.flow <= 0f || bpm <= 0f) return 0f
    val step = if (pattern == null) 60f / bpm else 30f / bpm
    val count = now.seconds / step
    val hit = floor(count).toInt()
    if (pattern != null && !pattern[Math.floorMod(hit, pattern.size)]) return 0f
    return now.flow * exp(-(count - hit) * decay)
}

/** Which eighth of a beat at [bpm] the song is on, to seed what changes with the music. */
internal fun stepOf(now: SceneMoment, bpm: Float): Int = floor(now.seconds * bpm / 30f).toInt()

/**
 * A tempo of each song's own between [low] and [high], so that two songs of one kind of music do
 * not move alike. It comes from the title and the artist, the same on both devices.
 */
internal fun tempoOf(song: SceneSong, low: Float, high: Float): Float =
        SceneMath.lerp(low, high, SongRandom(SongRandom.seedOf(song.title, song.artist) xor TEMPO_SALT).next())

private const val TEMPO_SALT = 0x7E3A1B5

/** A colour of the cover, made light enough to be seen on the dark grounds, as snow or rain is. */
internal fun lightOfCover(colors: SceneColors, tone: Int = 90, toward: Int = ScenePen.WHITE, amount: Float = .4f): Int =
        mix(colors.m[tone], toward, amount)

/** Speckles over a picture of the whole glass: [count] of them, light or dark, always the same. */
internal fun ScenePen.grain(count: Int, seed: Int, light: Int, dark: Int, size: Float = .8f,
                            width: Float = SIZE, height: Float = SIZE) {
    val random = SongRandom(seed)
    repeat(count) {
        val x = random.next() * width
        val y = random.next() * height
        val side = size * (.5f + random.next())
        canvas.drawRect(x, y, x + side, y + side, fill(if (random.next() < .5f) light else dark))
    }
}

/** A dark edge around a picture of the whole glass, as old photographs and lenses have. */
internal fun ScenePen.vignette(strength: Float, inner: Float = .55f) {
    canvas.drawRect(0f, 0f, SIZE, SIZE, shade(android.graphics.RadialGradient(SceneMath.CENTER, SceneMath.CENTER,
            SceneMath.RADIUS, intArrayOf(faded(ScenePen.BLACK, 0f), faded(ScenePen.BLACK, strength)),
            floatArrayOf(inner, 1f), android.graphics.Shader.TileMode.CLAMP)))
}

/** A star of four points, built in [into], which is returned. */
internal fun sparklePath(into: Path, x: Float, y: Float, radius: Float): Path = into.apply {
    rewind()
    moveTo(x, y - radius)
    quadTo(x, y, x + radius, y)
    quadTo(x, y, x, y + radius)
    quadTo(x, y, x - radius, y)
    quadTo(x, y, x, y - radius)
    close()
}

/**
 * The cover in a box of the layout's own, with rounded [corner]s, or cut to the shape somebody chose
 * for the layout's window, which then fills the square in the middle of [box].
 */
internal class CoverBox(song: SceneSong, pen: ScenePen, box: RectF, private val corner: Float, zoom: Float = 1f) {
    private val window = song.coverShape?.let {
        val side = minOf(box.width(), box.height())
        CoverWindow(it, RectF(box.centerX() - side / 2f, box.centerY() - side / 2f,
                box.centerX() + side / 2f, box.centerY() + side / 2f))
    }

    /** Where the cover is drawn. */
    val bounds = RectF(window?.box ?: box)

    /** Whether it has the layout's own box, and not a chosen shape. */
    val own: Boolean get() = window == null

    private val outline = window?.path()
    private val shader = stillCover(song, pen)
            .small(ceil(max(bounds.width(), bounds.height()) * song.scale * zoom).toInt().coerceAtLeast(1))
            .shader(bounds.left, bounds.top, bounds.width(), bounds.height(), zoom)

    fun draw(pen: ScenePen, now: SceneMoment, alpha: Float = 1f) {
        if (outline == null) {
            pen.canvas.drawRoundRect(bounds, corner, corner, pen.shade(shader, alpha))
        } else {
            pen.canvas.drawPath(outline, pen.shade(shader, alpha))
            window?.night(pen.canvas, now.moonHeard)
        }
    }

    /** The dark side of a cover cut as a moon, for a layout that draws the cover in its own way. */
    fun night(pen: ScenePen, now: SceneMoment) {
        window?.night(pen.canvas, now.moonHeard)
    }

    /** The edge of the cover, [outset] dp outside it, for a frame. Made once, so keep it. */
    fun edge(outset: Float): Path = window?.path(outset) ?: Path().apply {
        addRoundRect(RectF(bounds).apply { inset(-outset, -outset) }, corner + outset, corner + outset, Path.Direction.CW)
    }

    /** Keeps what is drawn next inside the cover. */
    fun clip(pen: ScenePen) {
        if (outline == null) pen.canvas.clipRect(bounds) else pen.canvas.clipPath(outline)
    }
}

/**
 * The edge of a round cover window of [radius] around [x], [y], [outset] dp outside it: a circle, or
 * the outline of the shape somebody chose. Made once, so keep it.
 */
internal fun coverEdge(song: SceneSong, x: Float, y: Float, radius: Float, outset: Float): Path =
        song.coverShape?.let { CoverCut.discPath(it, x, y, radius, outset) }
                ?: Path().apply { addCircle(x, y, radius + outset, Path.Direction.CW) }
