package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.RadialGradient
import android.graphics.Shader
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.SceneMath.lerp
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

/**
 * A lamp box of cut paper, seen a little from above. Sheets in the cover's colours lie one behind the
 * other, each with a smaller and lower opening than the one in front of it and its shadow on the
 * next, and the cover glows at the bottom. The time of day is written on the second sheet, which is
 * dark whatever the cover is. The sheets drift against each other, the nearest the most, which is
 * what makes them deep. Light runs along the cut edge of the front sheet as the song goes on.
 */
internal object DepthScene : Scene() {
    private const val SHEETS = 5
    private const val AROUND = 2f * PI.toFloat()
    private const val STEPS = 120
    private const val SPARE = 1.13f

    /** How far the front sheet drifts to each side, and how far it reaches past the glass for that. */
    private const val ASIDE = 2.7f
    private const val ALONG = 2f
    private const val PAST = 4f

    /** The size of each opening, from the front sheet to the one that lies on the cover. */
    private val OPENING = floatArrayOf(74f, 60.5f, 55f, 49.5f, 44.5f)

    /** The height of the middle of each. */
    private val MIDDLE = floatArrayOf(84f, 94.5f, 95.5f, 96.3f, 97f)

    /**
     * The part of the glass the picture of each sheet is of: what may be seen of it through the
     * opening in front of it once both have drifted, and a margin.
     */
    private class Room(val left: Float, val top: Float, val width: Float, val height: Float)

    private val ROOM = Array(SHEETS) { sheet ->
        if (sheet == 0) Room(-PAST, -PAST, SIZE + 2f * PAST, SIZE + 2f * PAST) else {
            val tall = ceil(OPENING[sheet - 1] * 1.08f * SPARE)
            val wide = ceil(tall * 1.1f)
            Room(CENTER - wide, MIDDLE[sheet - 1] - tall, wide * 2f, tall * 2f)
        }
    }

    /** How far a sheet drifts, as a part of what the front one does. */
    fun driftOf(sheet: Int): Float = 1f - sheet / SHEETS.toFloat()

    /**
     * The edge of an opening: a circle with waves of the song's own. They turn a little from one sheet
     * to the next, so that the edges flow around each other without meeting.
     */
    private fun opening(seed: Int, sheet: Int): Path {
        val random = SongRandom(seed)
        val first = random.next() * AROUND
        val second = random.next() * AROUND
        val third = random.next() * AROUND
        val turn = sheet * .32f
        val calm = 1f - sheet * .12f
        return Path().apply {
            for (step in 0..STEPS) {
                // From the top, clockwise, which is the way the light runs.
                val angle = step / STEPS.toFloat() * AROUND - AROUND / 4f
                val wave = .030f * sin(angle * 3f + first + turn) + .024f * sin(angle * 5f + second - turn) +
                        .014f * sin(angle * 8f + third + turn * 2f)
                val radius = OPENING[sheet] * (1f + wave * calm)
                val x = CENTER + radius * 1.1f * cos(angle)
                val y = MIDDLE[sheet] + radius * .96f * sin(angle)
                if (step == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
    }

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Depth(song, pen)

    private class Depth(song: SceneSong, pen: ScenePen) : Prepared() {
        private val seed = SongRandom.seedOf(song.title, song.artist)
        private val middle = MIDDLE[SHEETS - 1]
        private val edges = Array(SHEETS) { sheet ->
            if (sheet == SHEETS - 1 && song.coverShape != null) {
                coverEdge(song, CENTER, middle, OPENING[sheet] + 3f, 0f)
            } else {
                opening(seed, sheet)
            }
        }
        private val sheets = Array(SHEETS) { sheet(song, pen, edges, it) }
        private val reach = OPENING[SHEETS - 1] * 1.25f
        private val cover = stillCover(song, pen).small((reach * 2f * song.scale).toInt().coerceAtLeast(1))
                .shader(CENTER - reach, middle - reach, reach * 2f, reach * 2f)
        private val window = song.coverShape?.let { CoverWindow(it, CENTER, middle, OPENING[SHEETS - 1] + 3f) }
        private val rim = PathMeasure(edges[0], true)
        private val walked = Path()
        private var walkedTo = -1f
        private val end = FloatArray(2)
        private val light = song.colors.m[80]
        private val core = mix(song.colors.m[90], WHITE, .5f)
        private val pace = tempoOf(song, .85f, 1.2f)

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            canvas.drawCircle(CENTER, middle, reach, pen.shade(cover))
            window?.night(canvas, now.moonHeard)
            val drifts = now.details && now.decorated
            val x = if (drifts) ASIDE * sin(now.seconds * .62f * pace) else 1.4f
            val y = if (drifts) ALONG * sin(now.seconds * .43f * pace + 1.1f) else .9f
            for (sheet in SHEETS - 1 downTo 0) {
                // The front sheet is the ground: without it the others float on the chosen background.
                if (sheet == 0 && !now.ground) continue
                val drift = driftOf(sheet)
                canvas.save()
                canvas.translate(x * drift, y * drift)
                val room = ROOM[sheet]
                pen.picture(sheets[sheet], room.left, room.top, room.width, room.height)
                canvas.restore()
            }
            if (now.isMessage) return
            if (now.showHeard) {
                val light = now.lit(light)
                val core = now.lit(core)
                canvas.save()
                canvas.translate(x, y)
                canvas.drawPath(edges[0], pen.stroke(faded(light, .22f), 1f))
                canvas.drawPath(upTo(now.heard), pen.stroke(faded(light, .3f), 4.6f, round = true))
                canvas.drawPath(walked, pen.stroke(core, 1.7f, round = true))
                if (now.details) pen.glow(end[0], end[1], 13f, light, .55f + .25f * now.flow)
                canvas.drawCircle(end[0], end[1], 2.6f, pen.fill(core))
                canvas.restore()
            }
            pen.pausedMark(CENTER, middle, 15f, shown = 1f - now.flow)
        }

        /** The edge of the front sheet as far as the song has come. Cut when that has changed. */
        private fun upTo(share: Float): Path {
            val to = share.coerceIn(0f, 1f)
            if (to != walkedTo) {
                walkedTo = to
                walked.rewind()
                rim.getSegment(0f, rim.length * to, walked, true)
                rim.getPosTan(rim.length * to, end, null)
            }
            return walked
        }
    }

    /**
     * One sheet with its opening and the shadow it throws into it. Only the front one covers the
     * whole glass. The ones behind it end a little past the opening in front of them.
     */
    private fun sheet(song: SceneSong, pen: ScenePen, edges: Array<Path>, sheet: Int): Bitmap = pen.paint(
            song.scale, ROOM[sheet].width, ROOM[sheet].height) {
        canvas.translate(-ROOM[sheet].left, -ROOM[sheet].top)
        val depth = sheet / (SHEETS - 1f)
        if (sheet > 0) {
            canvas.save()
            canvas.scale(SPARE, SPARE, CENTER, MIDDLE[sheet - 1])
            canvas.clipPath(edges[sheet - 1])
            canvas.scale(1f / SPARE, 1f / SPARE, CENTER, MIDDLE[sheet - 1])
        }
        canvas.save()
        canvas.translate(1.6f, 3.4f)
        // The shadow lies inside the opening, on whatever is behind it.
        val shadow = soft(faded(BLACK, .85f), 11f)
        shadow.style = android.graphics.Paint.Style.STROKE
        shadow.strokeWidth = 7f
        canvas.drawPath(edges[sheet], shadow)
        canvas.restore()
        val paper = Path().apply {
            fillType = Path.FillType.EVEN_ODD
            addRect(-PAST - 1f, -PAST - 1f, SIZE + PAST + 1f, SIZE + PAST + 1f, Path.Direction.CW)
            addPath(edges[sheet])
        }
        val near = mix(song.colors.m[14], 0xFF101218.toInt(), .15f)
        val tones = intArrayOf(near, song.colors.m[25], mix(song.colors.m[40], song.colors.s[40], .5f),
                song.colors.s[50], song.colors.t[60])
        val color = tones[sheet]
        canvas.drawPath(paper, shade(LinearGradient(0f, MIDDLE[0] - OPENING[0], 0f, SIZE,
                mix(color, WHITE, .07f + .05f * depth), mix(color, BLACK,
                        if (sheet == 0) .35f else .12f), Shader.TileMode.CLAMP)))
        // Paper has a grain, and the thickness of a cut catches the light on the side away from the lamp.
        canvas.save()
        canvas.clipPath(paper)
        grain(700, 11 + sheet, faded(WHITE, .05f), faded(BLACK, .07f), .9f)
        canvas.restore()
        canvas.save()
        canvas.translate(-.35f, -.6f)
        canvas.drawPath(edges[sheet], stroke(faded(mix(color, WHITE, .55f), .55f), .8f))
        canvas.restore()
        if (sheet > 0) canvas.restore()
        if (sheet == SHEETS - 1) {
            canvas.drawCircle(CENTER, MIDDLE[sheet], OPENING[sheet],
                    shade(RadialGradient(CENTER, MIDDLE[sheet], OPENING[sheet] * 1.1f,
                    intArrayOf(0, faded(BLACK, .32f)), floatArrayOf(.72f, 1f), Shader.TileMode.CLAMP)))
        }
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 31.5f, size = 13f, color = faded(WHITE, .92f), width = 60f, top = 19f),
            SceneLine(SceneLine.Part.TITLE, y = 181f, size = 18f, color = WHITE,
                    width = SceneMath.lineWidth(181f, 18f, 15f), top = 165f, min = 12f),
            SceneLine(SceneLine.Part.ARTIST, y = 196f, size = 12f, color = now.colors.m[80],
                    width = SceneMath.lineWidth(196f, 12f, 15f), top = 185f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = false), y = 209f, size = 10.5f,
                    color = faded(WHITE, .62f), width = SceneMath.lineWidth(209f, 10.5f, 10f), top = 198.5f))

    /** Slow enough to be felt and not watched. */
    override fun speed(now: SceneMoment): Float = when {
        !now.playing || now.isMessage -> 0f
        now.decorated && now.details -> 5f
        else -> now.pace(AROUND * OPENING[0])
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        val seed = SongRandom.seedOf(now.title, now.artist)
        for (sheet in 0 until SHEETS - 1) {
            canvas.drawPath(opening(seed, sheet), pen.stroke(now.ink(lerp(.3f, .1f, sheet / 3f)), 1f))
        }
        if (now.showProgress && !now.isMessage) {
            val rim = PathMeasure(opening(seed, 0), true)
            val walked = Path()
            rim.getSegment(0f, rim.length * now.heard.coerceIn(0f, 1f), walked, true)
            canvas.drawPath(walked, pen.stroke(now.ink(.72f), 1.8f, round = true))
        }
        now.clock?.let {
            pen.clock(it, CENTER, MIDDLE[3] + 11f, Lettering(SceneFont(now.clockFamily, 400), 33f), now.ink(.9f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 182f, Lettering(SceneFont(now.titleFamily), 13f), now.titleInk, 128f,
                    min = 12f)
        }
    }
}
