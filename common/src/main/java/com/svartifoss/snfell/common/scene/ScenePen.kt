package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.util.SparseArray
import com.svartifoss.snfell.common.AmbientGeometry
import com.svartifoss.snfell.common.AodClockArc
import com.svartifoss.snfell.common.AodClockNotes
import com.svartifoss.snfell.common.IconInk
import com.svartifoss.snfell.common.TransportMorph
import com.svartifoss.snfell.common.over
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** The letters of a line: the family, the size in dp and the space added between them, in dp too. */
class Lettering(
        val font: SceneFont, val size: Float, val tracking: Float = 0f,
        /** What was chosen to lie around them. */
        val effects: LetterEffects? = null
) {
    fun sized(size: Float) = Lettering(font, size, tracking, effects)

    // What it was last asked about. A frame writes the same words as the one before.
    private var last: Pair<String, Typeface>? = null

    internal fun typefaceFor(text: String, fonts: SceneFonts): Typeface =
            last?.takeIf { it.first === text }?.second
                    ?: fonts.typefaceFor(font, text).also { last = text to it }
}

/**
 * What a touch zone does, as a picture. Only one that is [tinted] takes the colour of the drawing, or
 * the [ink] that was picked for it.
 */
class SceneIcon(val picture: Bitmap, val tinted: Boolean, val ink: IconInk? = null)

/**
 * A line of text that a scene writes by itself, with the lettering it was drawn with. It is fitted to
 * its [room] when its words change, and not at every frame.
 */
class SceneLabel(
        private val lettering: Lettering, private val room: Float,
        private val min: Float = SceneMath.LEAST_TEXT
) {
    private var said: String? = null
    private var written = ""
    private var fitting = lettering

    fun draw(
            pen: ScenePen, text: String, x: Float, y: Float, color: Int,
            align: Paint.Align = Paint.Align.CENTER
    ) {
        if (text != said) {
            said = text
            fitting = pen.fitted(text, lettering, room, min)
            written = pen.cut(text, fitting, room)
        }
        if (written.isNotEmpty()) pen.text(written, x, y, fitting, color, align)
    }
}

/**
 * What a scene draws with, in dp of the approved drawings. The same code draws on the watch's
 * hardware canvas and on the bitmaps of the phone's pictures.
 *
 * Its paints are used again for every shape, so a frame makes no garbage. Take one with [fill],
 * [stroke] or [shade] right where it is used and do not keep it.
 */
class ScenePen(val fonts: SceneFonts) {
    lateinit var canvas: Canvas
        private set

    /** How many pixels one dp of the drawing is. */
    var scale = 1f
        private set

    /** Where the lowest text or [heardLine] ends that was drawn since [on], in dp of the drawing. */
    var textEnd = 0f
        private set

    /** What [line] makes its letters larger by, in a drawing that had to become smaller. */
    var lineScale = 1f

    /** How what is being drawn is [turned]. */
    private var turn = 0f
    private var turnX = 0f
    private var turnY = 0f

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)

    // Laid out at the size it is drawn at. Without these two flags the letters are placed on whole
    // pixels of the small size and stand apart unevenly once the canvas enlarges them.
    private val letters = Paint(
            Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG)
    private val shape = Path()
    private val box = RectF()
    private val glows = SparseArray<Shader>()
    private val tints = SparseArray<ColorFilter>()
    private val gels = SparseArray<ColorFilter>()

    /** Draws on [canvas], whose screen is [width] pixels wide and starts at its corner. */
    inline fun on(canvas: Canvas, width: Float, draw: () -> Unit) {
        start(canvas, width / SceneMath.SIZE)
        try {
            draw()
        } finally {
            end()
        }
    }

    @PublishedApi
    internal fun start(canvas: Canvas, scale: Float) {
        this.canvas = canvas
        this.scale = scale
        textEnd = 0f
        canvas.save()
        canvas.scale(scale, scale)
    }

    @PublishedApi
    internal fun end() = canvas.restore()

    fun fill(color: Int): Paint = paint.apply {
        shader = null
        style = Paint.Style.FILL
        this.color = color
    }

    fun stroke(color: Int, width: Float, round: Boolean = false): Paint = paint.apply {
        shader = null
        style = Paint.Style.STROKE
        strokeWidth = width
        strokeCap = if (round) Paint.Cap.ROUND else Paint.Cap.BUTT
        strokeJoin = if (round) Paint.Join.ROUND else Paint.Join.MITER
        this.color = color
    }

    /**
     * Fills with [shader]. A gradient has to reach a little past the shape it fills: where the edge of
     * a shape lay on the end of one, a graphics driver painted a black line.
     */
    fun shade(shader: Shader, alpha: Float = 1f): Paint = paint.apply {
        style = Paint.Style.FILL
        color = faded(BLACK, alpha)
        this.shader = shader
    }

    /**
     * What is painted from here on is seen through [color], until this is called with null: the
     * lights and darks of a cover stay, in that colour alone. For a cover that is itself what shows
     * how far the song is, in the colour chosen for that.
     */
    fun through(color: Int?) {
        paint.colorFilter = color?.let { ink ->
            gels[ink] ?: ColorMatrixColorFilter(FloatArray(20).also { matrix ->
                for (channel in 0..2) {
                    val part = (ink shr (16 - 8 * channel) and 0xFF) / 255f
                    matrix[channel * 5] = part * .31f
                    matrix[channel * 5 + 1] = part * .62f
                    matrix[channel * 5 + 2] = part * .12f
                    matrix[channel * 5 + 4] = part * 82f
                }
                matrix[18] = 1f
            }).also {
                if (gels.size() >= 8) gels.clear()
                gels.put(ink, it)
            }
        }
    }

    /**
     * Fills with soft edges, for shadows and lights: [blur] is as wide as in the drawings, twice the
     * spread of the softness. For pictures, since a frame has no time for it.
     */
    fun soft(color: Int, blur: Float): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        maskFilter = BlurMaskFilter(spread(blur), BlurMaskFilter.Blur.NORMAL)
    }

    fun picture(bitmap: Bitmap, x: Float, y: Float, width: Float, height: Float, alpha: Float = 1f) {
        if (alpha <= 0f) return
        box.set(x, y, x + width, y + height)
        canvas.drawBitmap(bitmap, null, box, shadeless(alpha))
    }

    /** A picture the size of the screen. */
    fun picture(bitmap: Bitmap, alpha: Float = 1f) =
            picture(bitmap, 0f, 0f, SceneMath.SIZE, SceneMath.SIZE, alpha)

    private fun shadeless(alpha: Float): Paint = fill(faded(BLACK, alpha))

    /** Keeps what is drawn next as far from the edge as the always-on screens have to stay. */
    fun clipToGlass(margin: Float = AmbientGeometry.EDGE_MARGIN_DP) {
        shape.rewind()
        shape.addCircle(SceneMath.CENTER, SceneMath.CENTER, SceneMath.RADIUS - margin, Path.Direction.CW)
        canvas.clipPath(shape)
    }

    /** A closed shape through [points], given as x and y in turn. For pictures: it makes an array. */
    fun polygon(vararg points: Float): Path = shape {
        moveTo(points[0], points[1])
        for (index in 2 until points.size step 2) lineTo(points[index], points[index + 1])
        close()
    }

    /** The shape [build] draws. There is one, so draw it before the next is asked for. */
    inline fun shape(build: Path.() -> Unit): Path = emptyShape().apply(build)

    @PublishedApi
    internal fun emptyShape(): Path = shape.apply { rewind() }

    /** Light around a point, which fades to nothing at [radius]. */
    fun glow(x: Float, y: Float, radius: Float, color: Int, alpha: Float) {
        val light = glows[color or BLACK] ?: RadialGradient(0f, 0f, 1f,
                intArrayOf(faded(color, 1f), faded(color, .38f), faded(color, 0f)),
                floatArrayOf(0f, .45f, 1f), Shader.TileMode.CLAMP).also {
            if (glows.size() >= 8) glows.clear()
            glows.put(color or BLACK, it)
        }
        canvas.save()
        canvas.translate(x, y)
        canvas.scale(radius, radius)
        canvas.drawCircle(0f, 0f, 1f, shade(light, alpha))
        canvas.restore()
    }

    /** The width of [text] in dp. It may be a part [of] a longer text, whose font it then has. */
    fun widthOf(text: String, lettering: Lettering, of: String = text): Float {
        prepare(of, lettering)
        return letters.measureText(text) - lettering.tracking
    }

    /** What the letters of [text] cover in [font]. */
    internal fun inkOf(text: String, font: SceneFont, trackingEm: Float = 0f): Ink {
        prepare(text, Lettering(font, MEASURED, trackingEm * MEASURED))
        letters.textAlign = Paint.Align.LEFT
        val covered = Rect().also { letters.getTextBounds(text, 0, text.length, it) }
        return Ink(covered.left / MEASURED, covered.width() / MEASURED, -covered.top / MEASURED, covered.bottom / MEASURED)
    }

    /**
     * [text] with its baseline at [y], centred on [x] unless [align] says otherwise. It may be a part
     * [of] a longer text, whose font it then has.
     */
    fun text(
            text: String, x: Float, y: Float, lettering: Lettering, color: Int,
            align: Paint.Align = Paint.Align.CENTER, of: String = text
    ) {
        prepare(of, lettering)
        letters.textAlign = align
        // The added space sits on both sides of a letter, so a line set from its edge starts late.
        val edge = lettering.tracking / 2f
        val from = when (align) {
            Paint.Align.LEFT -> x - edge
            Paint.Align.RIGHT -> x + edge
            else -> x
        }
        // A letter of a longer text has no plate of its own: who writes them one by one lays it.
        lettering.effects?.takeIf { it.plate != 0 && of === text }?.let { plate(text, from, y, it.plate) }
        withEffects(lettering, color) { canvas.drawText(text, from, y, letters) }
        val end = y + lettering.size * BELOW_BASELINE
        textEnd = maxOf(textEnd, if (turn == 0f) end else {
            // One end of a line that lies askew is lower than its middle.
            val half = abs(x - turnX) + letters.measureText(text) / 2f
            val angle = Math.toRadians(turn.toDouble()).toFloat()
            turnY + (end - turnY) * cos(angle) + half * abs(sin(angle))
        })
    }

    /**
     * Writes in [color] with whatever was chosen for [lettering] under it: first the outline, with the
     * shadow falling from it, and then the letters, as the other layouts' text has them.
     */
    private inline fun withEffects(lettering: Lettering, color: Int, write: () -> Unit) {
        val effects = lettering.effects
        if (effects == null) {
            letters.color = color
            write()
            return
        }
        if (effects.shadow != 0) letters.setShadowLayer(
                maxOf(effects.shadowBlur, LEAST_BLUR), 0f, effects.shadowDrop, under(effects.shadow, color))
        if (effects.outline != 0) {
            val filling = letters.shader
            letters.shader = null
            letters.style = Paint.Style.STROKE
            letters.strokeWidth = maxOf(lettering.size * effects.outlineWidth, effects.outlineLeast)
            letters.strokeJoin = Paint.Join.ROUND
            letters.color = under(effects.outline, color)
            write()
            letters.style = Paint.Style.FILL
            letters.shader = filling
            if (effects.shadow != 0) letters.clearShadowLayer()
        }
        letters.color = color
        write()
        if (effects.shadow != 0) letters.clearShadowLayer()
    }

    /** [color] as strong as the letters in [ink] over it are. */
    private fun under(color: Int, ink: Int): Int = faded(color, (color ushr 24) / 255f * (ink ushr 24) / 255f)

    /** The plate behind a line: as wide as its words and as high as its font. [letters] are ready. */
    private fun plate(text: String, x: Float, y: Float, color: Int) {
        val width = letters.measureText(text)
        val left = when (letters.textAlign) {
            Paint.Align.LEFT -> x
            Paint.Align.RIGHT -> x - width
            else -> x - width / 2f
        }
        val reach = letters.fontMetrics
        canvas.drawRect(left, y + reach.top, left + width, y + reach.bottom, fill(color))
    }

    /** What [draw] draws is turned by [degrees] around [x], [y], and [textEnd] knows of it. */
    fun turned(degrees: Float, x: Float, y: Float, draw: () -> Unit) {
        turn = degrees
        turnX = x
        turnY = y
        canvas.save()
        canvas.rotate(degrees, x, y)
        draw()
        canvas.restore()
        turn = 0f
    }

    /** Where the date, the battery and the paused mark stand by the time of an always-on screen. */
    enum class Notes {
        /** One line over the digits. */
        OVER,

        /** At both sides of them, for a clock that has something right above it. */
        BESIDE,

        /** The same along the glass, for a small clock at the top. */
        ALONG_GLASS,

        /** Where the drawing has room for them, which writes them itself with [notes]. */
        ELSEWHERE
    }

    private var notes = AodClockNotes.NONE
    private var notesFont = SceneFont(AppSceneFonts.GOOGLE_SANS)
    private var notesColor = BLACK
    private val arc = AodClockArc()

    /** What [clock] has by its digits from now on. */
    internal fun stand(notes: AodClockNotes, font: SceneFont, color: Int) {
        this.notes = notes
        notesFont = font
        notesColor = color
    }

    /**
     * The time on an always-on screen. Many of these drawings pass behind it, and a line through the
     * digits is what makes a dim clock hard to read, so the lines stop a little before them.
     *
     * @param place where what stands by it goes, which has [room] there, or as much as the glass has.
     */
    fun clock(
            text: String, x: Float, y: Float, lettering: Lettering, color: Int,
            align: Paint.Align = Paint.Align.CENTER, place: Notes = Notes.OVER, room: Float = SceneMath.SIZE
    ) {
        clear { text(text, x, y, lettering, BLACK, align) }
        text(text, x, y, lettering, color, align)
        if (notes.isEmpty || place == Notes.ELSEWHERE) return
        if (place == Notes.OVER) {
            notes(x, y - inkOf(text, lettering.font).above * lettering.size - NOTES_GAP, align, room)
            return
        }
        val width = widthOf(text, lettering)
        arc.draw(canvas, notes, x, SceneMath.CENTER, y, width, NOTES_SIZE * lineScale,
                fonts.typefaceFor(notesFont, notes.shortDate + notes.battery), notesColor,
                round = place == Notes.ALONG_GLASS, reach = SceneMath.RADIUS - NOTES_MARGIN)
    }

    /**
     * The time at the foot of a drawing that has something right over the digits. What stands by it is
     * at its sides while the drawing makes room for buttons, which has it where the glass is wide, and
     * otherwise over all of the drawing, on [top].
     */
    fun clockAtTheFoot(text: String, x: Float, y: Float, lettering: Lettering, color: Int, top: Float) {
        val raised = lineScale > 1f
        clock(text, x, y, lettering, color, place = if (raised) Notes.BESIDE else Notes.ELSEWHERE)
        if (!raised) notes(x, top)
    }

    /** What stands by the time, as one line on [baseline], for a drawing whose time is no [clock]. */
    fun notes(
            x: Float, baseline: Float, align: Paint.Align = Paint.Align.CENTER, room: Float = SceneMath.SIZE
    ) {
        if (notes.isEmpty) return
        val letters = Lettering(notesFont, NOTES_SIZE * lineScale)
        val half = letters.size * AodClockNotes.BARS
        val marked = if (notes.paused) letters.size * AodClockNotes.BARS_TO_LETTERS + half else 0f
        val glass = SceneMath.lineWidth(baseline, letters.size, NOTES_MARGIN)
        val free = min(room, if (align == Paint.Align.LEFT) SceneMath.CENTER + glass / 2f - x else glass) - marked
        val said = notes.lines.firstOrNull { widthOf(it, letters) <= free } ?: notes.lines.last()
        if (said.isEmpty()) {
            if (notes.paused) bars(if (align == Paint.Align.LEFT) x + half else x, baseline, half * 1.25f)
            return
        }
        val fitting = fitted(said, letters, free, SceneMath.LEAST_TEXT * .8f * lineScale)
        val written = cut(said, fitting, free)
        val left = if (align == Paint.Align.LEFT) x else x - (widthOf(written, fitting) + marked) / 2f
        if (notes.paused) bars(left + half, baseline, half)
        clear { text(written, left + marked, baseline, fitting, BLACK, Paint.Align.LEFT) }
        text(written, left + marked, baseline, fitting, notesColor, Paint.Align.LEFT)
    }

    /** The mark of a paused song, standing on [foot] with its middle at [x] and [half] as high as it is. */
    private fun bars(x: Float, foot: Float, half: Float) {
        box.set(x - half, foot - 2f * half, x + half, foot)
        box.inset(-CLOCK_CLEARANCE, -CLOCK_CLEARANCE)
        canvas.drawRect(box, fill(BLACK))
        playMark(x, foot - half, half / .8f, playing = true, color = notesColor)
    }

    /** What [draw] writes takes away the lines around it. */
    private inline fun clear(draw: () -> Unit) {
        letters.style = Paint.Style.FILL_AND_STROKE
        letters.strokeWidth = CLOCK_CLEARANCE * 2f
        letters.strokeJoin = Paint.Join.ROUND
        draw()
        letters.style = Paint.Style.FILL
    }

    /**
     * How much was [heard], as a line from [left] towards [right] on a fainter one that is as long as
     * the song. Like the text, it needs its room.
     */
    fun heardLine(left: Float, right: Float, y: Float, heard: Float, color: Int, width: Float) {
        canvas.drawLine(left, y, right, y, stroke(trackOf(color), width * .7f, round = true))
        canvas.drawLine(left, y, left + (right - left) * heard.coerceIn(0f, 1f), y, stroke(color, width, round = true))
        textEnd = maxOf(textEnd, y + width / 2f)
    }

    /** The same around [x], [y], from the degree [from] over [sweep] degrees. */
    fun heardArc(
            x: Float, y: Float, radius: Float, heard: Float, color: Int, width: Float,
            from: Float = -90f, sweep: Float = 360f
    ) {
        box.set(x - radius, y - radius, x + radius, y + radius)
        canvas.drawArc(box, from, sweep, false, stroke(trackOf(color), width * .7f, round = true))
        canvas.drawArc(box, from, sweep * heard.coerceIn(.01f, 1f), false, stroke(color, width, round = true))
    }

    private fun trackOf(color: Int): Int = faded(color or BLACK, (color ushr 24) / 255f * TRACK)

    /** Says that something down to [y] has to stay whole, which [textEnd] cannot know by itself. */
    fun reaches(y: Float) {
        textEnd = maxOf(textEnd, y)
    }

    /**
     * One line that has to fit: smaller down to [min], then cut with an ellipsis. Returns the size
     * it was drawn at.
     */
    fun line(
            text: String, x: Float, y: Float, lettering: Lettering, color: Int, room: Float,
            min: Float = 10f, align: Paint.Align = Paint.Align.CENTER
    ): Float {
        val large = if (lineScale == 1f) lettering else lettering.sized(lettering.size * lineScale)
        val fitting = fitted(text, large, room, min * lineScale)
        text(cut(text, fitting, room), x, y, fitting, color, align)
        return fitting.size
    }

    /** [lettering], made smaller until [text] has [room], but no smaller than [min]. */
    fun fitted(text: String, lettering: Lettering, room: Float, min: Float): Lettering {
        var fitting = lettering
        while (fitting.size > min && widthOf(text, fitting) > room) {
            fitting = fitting.sized(maxOf(fitting.size - .5f, min))
        }
        return fitting
    }

    /** [text], shortened until it has [room]. */
    fun cut(text: String, lettering: Lettering, room: Float): String {
        if (widthOf(text, lettering) <= room) return text
        var end = text.length
        while (end > 1) {
            end = text.offsetByCodePoints(end, -1)
            val shorter = text.substring(0, end).trimEnd() + "…"
            if (widthOf(shorter, lettering) <= room) return shorter
        }
        return "…"
    }

    /** [text] filled with [shader], which stays where it is on the screen. */
    fun text(
            text: String, x: Float, y: Float, lettering: Lettering, shader: Shader, alpha: Float = 1f,
            align: Paint.Align = Paint.Align.CENTER
    ) {
        letters.shader = shader
        letters.colorFilter = paint.colorFilter
        text(text, x, y, lettering, faded(BLACK, alpha), align)
        letters.colorFilter = null
        letters.shader = null
    }

    /** [text] along [path], starting [from] dp after its start, in the colours of [shader]. */
    fun textAlong(text: String, path: Path, from: Float, lettering: Lettering, shader: Shader) {
        letters.shader = shader
        textAlong(text, path, from, lettering, BLACK)
        letters.shader = null
    }

    fun textAlong(text: String, path: Path, from: Float, lettering: Lettering, color: Int) {
        prepare(text, lettering)
        letters.textAlign = Paint.Align.LEFT
        withEffects(lettering, color) { canvas.drawTextOnPath(text, path, from, 0f, letters) }
        path.computeBounds(box, false)
        textEnd = maxOf(textEnd, box.bottom + lettering.size * BELOW_BASELINE)
    }

    /**
     * The outer edge of [text]. The letters of a variable font are pieces that lie over one another,
     * and a plain stroke would show every seam. For pictures and always-on screens: it takes a while.
     */
    fun outline(
            text: String, x: Float, y: Float, lettering: Lettering, color: Int, width: Float,
            align: Paint.Align = Paint.Align.CENTER
    ) = canvas.drawPath(shapeOf(text, x, y, lettering, align), stroke(color, width, round = true))

    /** The letters of [text] as one shape without seams. */
    fun shapeOf(
            text: String, x: Float, y: Float, lettering: Lettering, align: Paint.Align = Paint.Align.CENTER
    ): Path {
        prepare(text, lettering)
        letters.textAlign = align
        return Path().apply {
            letters.getTextPath(text, 0, text.length, x, y, this)
            op(Path(), Path.Op.UNION)
        }
    }

    /** What [draw] writes gets a soft shadow, [blur] being as wide as for [soft]. For pictures. */
    fun shadowed(blur: Float, color: Int, draw: () -> Unit) {
        letters.setShadowLayer(spread(blur), 0f, 0f, color)
        draw()
        letters.clearShadowLayer()
    }

    /** A blur of the drawings as Android counts them. */
    private fun spread(blur: Float): Float = maxOf((blur / 2f - .5f) / .57735f, .1f)

    private fun prepare(text: String, lettering: Lettering) {
        letters.typeface = lettering.typefaceFor(text, fonts)
        letters.textSize = lettering.size
        letters.letterSpacing = lettering.tracking / lettering.size
    }

    /** The triangle or the bars, [size] being half as tall as the mark is. */
    fun playMark(x: Float, y: Float, size: Float, playing: Boolean, color: Int) {
        if (!playing) {
            canvas.drawPath(shape {
                moveTo(x - size * .5f, y - size * .82f)
                lineTo(x + size * .86f, y)
                lineTo(x - size * .5f, y + size * .82f)
                close()
            }, fill(color))
            return
        }
        for (left in PAUSE_BARS) {
            box.set(x + size * left, y - size * .8f, x + size * (left + .44f), y + size * .8f)
            canvas.drawRoundRect(box, size * .12f, size * .12f, fill(color))
        }
    }

    /**
     * The user's own play mark turning into their pause mark, as far as the song is [playing] from 0
     * to 1. [size] is the side of the square both were drawn in.
     */
    fun marks(marks: TransportMorph, x: Float, y: Float, size: Float, playing: Float, color: Int) {
        val left = x - size / 2f
        val top = y - size / 2f
        val path = shape {
            fillType = Path.FillType.EVEN_ODD
            marks.outlinesAt(playing).forEach { outline ->
                moveTo(left + outline[0] * size, top + outline[1] * size)
                for (at in 2 until outline.size step 2) {
                    lineTo(left + outline[at] * size, top + outline[at + 1] * size)
                }
                close()
            }
        }
        canvas.drawPath(path, fill(color))
        path.fillType = Path.FillType.WINDING
    }

    /** [icon] in the middle of a square with this [size], in [color] unless it has colours of its own. */
    fun icon(icon: SceneIcon, x: Float, y: Float, size: Float, color: Int) {
        box.set(x - size / 2f, y - size / 2f, x + size / 2f, y + size / 2f)
        val ink = fill(faded(BLACK, (color ushr 24) / 255f))
        if (icon.tinted) ink.colorFilter = tintOf(icon.ink.over(color or BLACK))
        canvas.drawBitmap(icon.picture, null, box, ink)
        ink.colorFilter = null
    }

    private fun tintOf(color: Int): ColorFilter = tints[color]
            ?: PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN).also {
                if (tints.size() >= 8) tints.clear()
                tints.put(color, it)
            }

    /** How a paused song shows on a cover: a dark disc with the triangle on it, as far as it is [shown]. */
    fun pausedMark(x: Float, y: Float, radius: Float, shown: Float = 1f) {
        if (shown <= 0f) return
        canvas.drawCircle(x, y, radius, fill(faded(BLACK, .5f * shown)))
        playMark(x + radius * .02f, y, radius * .56f, playing = false, color = faded(WHITE, shown))
    }

    /**
     * A picture made once and kept, [width] by [height] dp, at the sharpness of a screen with
     * [scale] pixels per dp.
     */
    fun paint(
            scale: Float, width: Float = SceneMath.SIZE, height: Float = SceneMath.SIZE,
            draw: ScenePen.() -> Unit
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(ceil(width * scale).toInt().coerceAtLeast(1),
                ceil(height * scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        ScenePen(fonts).apply {
            start(Canvas(bitmap), scale)
            draw()
            end()
        }
        return bitmap
    }

    /**
     * The same, where [color] says what every point of the picture is. For small pictures: it is
     * asked once for each pixel.
     */
    inline fun dots(scale: Float, width: Float, height: Float, color: (x: Float, y: Float) -> Int): Bitmap {
        val across = ceil(width * scale).toInt().coerceAtLeast(1)
        val down = ceil(height * scale).toInt().coerceAtLeast(1)
        val pixels = IntArray(across * down)
        for (row in 0 until down) {
            for (column in 0 until across) {
                pixels[row * across + column] = color((column + .5f) / scale, (row + .5f) / scale)
            }
        }
        return Bitmap.createBitmap(pixels, across, down, Bitmap.Config.ARGB_8888)
    }

    companion object {
        const val WHITE = -1
        const val BLACK = 0xFF shl 24
        private val PAUSE_BARS = floatArrayOf(-.62f, .18f)

        /** How much of its size a letter has below the line it stands on. */
        private const val BELOW_BASELINE = .24f

        /** How bright what is left of a song is, as a part of what was heard. */
        private const val TRACK = .36f

        /** The letters by the time, the space under them and the one they leave at the glass. */
        private const val NOTES_SIZE = 12f
        private const val NOTES_GAP = 6.5f
        private const val NOTES_MARGIN = 7f

        /** How far a line stays away from the digits of [clock]. */
        private const val CLOCK_CLEARANCE = 3f

        /** A shadow without any blur would be none at all to the platform. */
        private const val LEAST_BLUR = .1f

        /** The size letters are measured at. Their edges come in whole numbers. */
        private const val MEASURED = 200f
    }
}
