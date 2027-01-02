package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * An ensō, the circle of Zen painted in one stroke of a dry brush. It is painted over the song, the
 * title stands inside it, and the artist's initial is pressed beside it as a red seal.
 */
internal object EnsoScene : Scene() {
    private const val CIRCLE_Y = 100f
    private const val CIRCLE = 62f
    private const val START = -105f
    private const val SPAN = 332f
    private const val STRANDS = 9
    private const val STEPS = 160
    private const val SEAL = 22f
    private const val SEAL_X = 150f
    private const val SEAL_Y = 152f

    /** The ink: the cream of rice paper, with a little of the cover in it. */
    fun inkOf(colors: SceneColors): Int = mix(0xFFEFE6D6.toInt(), colors.m[80], .3f)

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Enso(song, pen)

    private class Enso(song: SceneSong, pen: ScenePen) : Prepared() {
        private val ink = inkOf(song.colors)
        private val paper = paper(song, pen)
        private val seal = seal(song, pen)
        private val strands = Array(STRANDS) { Path() }
        private val measures = Array(STRANDS) { PathMeasure() }
        private val lengths = FloatArray(STRANDS)
        private val brushes = Array(STRANDS) { Paint(Paint.ANTI_ALIAS_FLAG) }
        private val painted = Path()

        /** What the brushes were last dipped in. */
        private var dipped = ink

        init {
            val random = SongRandom.of(song.title, song.artist)
            for (strand in 0 until STRANDS) {
                val offset = (strand - 4) * 1.15f
                for (step in 0..STEPS) {
                    val along = step / STEPS.toFloat()
                    val angle = (START + SPAN * along) * PI.toFloat() / 180f
                    val press = sin(PI.toFloat() * min(1f, along * 1.4f + .05f)) * (1f - along * .45f)
                    val radius = CIRCLE + offset * (.4f + press) + sin(along * 9f + strand) * .8f
                    val x = CENTER + radius * cos(angle)
                    val y = CIRCLE_Y + radius * sin(angle)
                    if (step == 0) strands[strand].moveTo(x, y) else strands[strand].lineTo(x, y)
                }
                measures[strand].setPath(strands[strand], false)
                lengths[strand] = measures[strand].length
                val dry = .55f + random.next() * .4f
                brushes[strand].apply {
                    style = Paint.Style.STROKE
                    // Wide enough for the hairs to touch: thinner ones left lines of light between
                    // them, and the stroke read as a ribbed tube rather than ink.
                    strokeWidth = 2.5f
                    strokeCap = Paint.Cap.ROUND
                    color = hairOf(strand, ink)
                    // Every third hair runs dry for a while, which leaves the gaps of a real brush.
                    if (strand % 3 == 0) {
                        val gap = lengths[strand] * (.1f + random.next() * .15f)
                        pathEffect = DashPathEffect(floatArrayOf(lengths[strand] * dry, gap, lengths[strand] * 2f, 1f), 0f)
                    }
                }
            }
        }

        /** The outer hairs of the brush hold less ink. */
        private fun hairOf(strand: Int, ink: Int): Int = faded(ink, .7f + .25f * (1f - abs(strand - 4) / 4f))

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (now.ground) pen.picture(paper)
            val heard = if (now.isMessage) 0f else now.heard.coerceIn(.01f, 1f)
            val ink = now.lit(now.open(ink))
            if (ink != dipped) {
                dipped = ink
                for (strand in 0 until STRANDS) brushes[strand].color = hairOf(strand, ink)
            }
            for (strand in 0 until STRANDS) {
                painted.rewind()
                measures[strand].getSegment(0f, lengths[strand] * heard, painted, true)
                canvas.drawPath(painted, brushes[strand])
            }
            if (!now.isMessage && heard < .999f && now.flow > .01f && now.details) {
                val angle = (START + SPAN * heard) * PI.toFloat() / 180f
                pen.glow(CENTER + CIRCLE * cos(angle), CIRCLE_Y + CIRCLE * sin(angle), 9f, ink, .35f * now.flow)
            }
            if (now.details) pen.picture(seal, SEAL_X, SEAL_Y, SEAL, SEAL)
            if (!now.isMessage) pen.pausedMark(CENTER, CIRCLE_Y + CIRCLE - 12f, 9f, shown = 1f - now.flow)
        }
    }

    /** Paper almost black, with a few fibres in it. */
    private fun paper(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.drawRect(0f, 0f, SIZE, SIZE, fill(0xFF0D0C0B.toInt()))
        val random = SongRandom(3)
        repeat(90) {
            val x = random.next() * SIZE
            val y = random.next() * SIZE
            val dx = (random.next() - .5f) * 30f
            val dy = (random.next() - .5f) * 8f
            canvas.drawLine(x, y, x + dx, y + dy, stroke(faded(0xFFFFF5E6.toInt(), .015f + random.next() * .03f), .5f))
        }
    }

    /**
     * The seal: the artist's initial, cut out of vermilion. It used to be the cover pressed into red,
     * a small dark square that read as a mistake in the corner rather than a seal.
     */
    private fun seal(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale, SEAL, SEAL) {
        val red = mix(0xFFC8372D.toInt(), song.colors.m[50], .12f)
        canvas.drawRoundRect(0f, 0f, SEAL, SEAL, 3f, 3f, fill(red))
        canvas.drawRoundRect(2f, 2f, SEAL - 2f, SEAL - 2f, 2f, 2f, stroke(faded(0xFFFFEDE4.toInt(), .8f), .9f))
        text(initialOf(song), SEAL / 2f, SEAL / 2f + 5.5f, Lettering(SceneFont("instrument_serif"), 16f),
                faded(0xFFFFF4EC.toInt(), .92f))
    }

    /** The letter on the seal: the artist's first, or the title's for a song without one. */
    fun initialOf(song: SceneSong): String =
            song.artist.trim().ifEmpty { song.title.trim() }.firstOrNull { it.isLetterOrDigit() }
                    ?.uppercaseChar()?.toString() ?: "\u266A"

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 24f, size = 14f, color = faded(WHITE, .72f),
                    width = SceneMath.lineWidth(24f, 14f, 6f), top = 10f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = true), y = 198f, size = 12f, color = faded(WHITE, .5f),
                    width = SceneMath.lineWidth(198f, 12f, 16f), top = 185f, marksPause = false))

    override fun block(now: SceneMoment) = SceneBlock(
            top = 70f, bottom = 132f, width = 92f, title = 24f, titleColor = 0xFFF6EFE4.toInt(), smallest = 14f,
            lines = 2, artist = 13f, artistColor = now.colors.m[80])

    override fun speed(now: SceneMoment): Float =
            if (!now.playing || now.isMessage) 0f else now.pace(2f * PI.toFloat() * CIRCLE * SPAN / 360f)

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        canvas.drawCircle(CENTER, CIRCLE_Y, CIRCLE, pen.stroke(now.ink(.12f), 1f))
        if (now.showProgress && !now.isMessage) {
            canvas.drawArc(CENTER - CIRCLE, CIRCLE_Y - CIRCLE, CENTER + CIRCLE, CIRCLE_Y + CIRCLE, START,
                    SPAN * now.heard.coerceIn(.01f, 1f), false, pen.stroke(now.ink(.6f), 1.4f, round = true))
        }
        now.clock?.let {
            pen.clock(it, CENTER, CIRCLE_Y + 12f, Lettering(SceneFont(now.clockFamily), 38f), now.ink(.9f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 190f, Lettering(SceneFont(now.titleFamily), 14f), now.titleInk, 150f, min = 12f)
        }
    }
}
