package com.svartifoss.snfell.pieces

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.ContextThemeWrapper
import android.view.View
import androidx.preference.PreferenceManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.AppearanceContext
import com.svartifoss.snfell.common.FaceScopedPreferences
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.common.pieces.LayoutLimits
import com.svartifoss.snfell.common.pieces.LayoutPiece
import com.svartifoss.snfell.common.pieces.LayoutPieces
import com.svartifoss.snfell.view.watchface.BackgroundPick
import com.svartifoss.snfell.view.watchface.MiniButtonEditorModel
import com.svartifoss.snfell.view.watchface.PlayerEditorModel
import com.svartifoss.snfell.view.watchface.PreviewActionIcon
import com.svartifoss.snfell.view.watchface.PreviewButtonIcons
import com.svartifoss.snfell.view.watchface.TypographyEditorModel
import com.svartifoss.snfell.view.watchface.WatchPreviewView
import com.svartifoss.snfell.view.watchface.WatchPreviewView.PreviewSurface
import com.svartifoss.snfell.view.watchface.WatchSearchTargetResolver
import com.svartifoss.snfell.view.watchface.sample.SampleCovers
import com.svartifoss.snfell.view.watchface.sample.SampleSong
import java.io.File
import kotlin.math.abs
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Every layout with every one of [LayoutPieces] changed, in the phone's preview: nothing may be fixed.
 *
 * A setting the Watch tab offers for a layout has to change what is drawn, one it does not offer may
 * not, and what a layout leaves out has a reason in [LayoutLimits]. A new layout is asked the same
 * the day it is added. Each one's pieces can be looked at in `pieces_phone_<layout>.png`.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w393dp-h852dp-xhdpi")
class LayoutPiecesTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val prefs get() = PreferenceManager.getDefaultSharedPreferences(context)
    private val pixels = IntArray(SIZE * SIZE)

    @Test fun part0() = sweep(0)
    @Test fun part1() = sweep(1)
    @Test fun part2() = sweep(2)
    @Test fun part3() = sweep(3)

    private fun sweep(part: Int) {
        ship()
        OUTPUT.mkdirs()
        val cover = SampleCovers.draw(SampleSong.SUNSET, 480)
        val preview = WatchPreviewView(ContextThemeWrapper(context, R.style.AppTheme)).apply {
            setModerationPreviewMode(true)
            val exactly = View.MeasureSpec.makeMeasureSpec(SIZE, View.MeasureSpec.EXACTLY)
            measure(exactly, exactly)
            layout(0, 0, SIZE, SIZE)
            setNowPlaying(cover, SampleSong.SUNSET.title, SampleSong.SUNSET.artist)
            setPlayback(true, 83_000L, 236_000L)
            val dot = PreviewActionIcon(Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888).apply {
                Canvas(this).drawCircle(24f, 24f, 18f, Paint(1).apply { color = Color.WHITE })
            }, tintable = true)
            setSourceGlyph(dot.bitmap, true)
            setButtonIcons(PreviewButtonIcons(listOf(dot, dot, dot), (0..3).associateWith { dot }, emptyMap()))
        }
        val report = StringBuilder()
        val stuck = ArrayList<String>()
        val faces = LayoutPieces.facesOf(ThemeAppearance.ALLOWED_BASE_FACES)
        faces.filterIndexed { index, _ -> index % PARTS == part }.forEach { face ->
            val cells = ArrayList<Pair<String, List<Bitmap>>>()
            for (piece in LayoutPieces.ALL) {
                val key = piece.key(face)
                try {
                    val pictures = piece.values.map { value ->
                        wear(face, piece.given)
                        wear(face, piece.given + (key to value) + pick(face).companions(key, value.toString()))
                        preview.setPlayback(!piece.paused, 83_000L, 236_000L)
                        preview.setNowPlaying(cover,
                                if (piece.long) LayoutPieces.LONG_TITLE else SampleSong.SUNSET.title,
                                if (piece.long) LayoutPieces.LONG_ARTIST else SampleSong.SUNSET.artist)
                        preview.showPreviewSurface(if (piece.dimmed) PreviewSurface.AOD else PreviewSurface.PLAYER)
                        Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888).also { preview.draw(Canvas(it)) }
                    }
                    val changed = pictures.drop(1).minOf { differs(pictures[0], it) }
                    val offered = offered(face, piece.shownBy?.invoke(face) ?: key)
                    val reason = LayoutLimits.reason(face, piece.id)
                    report.append("$face\t$piece\t$offered\t$changed\t${reason.orEmpty()}\n")
                    problem(offered, changed, reason, piece)?.let { stuck += "$face: $piece ($key) $it" }
                    cells += piece.id to pictures.take(2)
                } catch (e: Exception) {
                    stuck += "$face: $piece ($key) could not be drawn: $e"
                }
            }
            sheet(face, cells)
            asItComes(face, preview)
        }
        File(OUTPUT, "pieces_phone_$part.tsv").writeText(report.toString())
        assertTrue("Pieces that are fixed, or offered for nothing:\n" + stuck.joinToString("\n"), stuck.isEmpty())
    }

    /** What is wrong with a piece that changed [changed] points of the picture, or null. */
    private fun problem(offered: Boolean, changed: Int, reason: String?, piece: LayoutPiece): String? = when {
        reason != null && changed >= SEEN && offered -> "works, and has a reason not to: $reason"
        reason != null -> null
        offered && changed < (if (piece.fine) FINE else SEEN) -> "is offered and changes nothing"
        // A few points are a shadow or an edge, and not a piece.
        !offered && changed >= PLAIN -> "works and is not offered"
        !offered && !piece.some -> "is missing"
        else -> null
    }

    @Test
    fun everyLimitIsOfAPieceOfALayout() {
        val faces = LayoutPieces.facesOf(ThemeAppearance.ALLOWED_BASE_FACES)
        val pieces = LayoutPieces.ALL.map { it.id }
        assertEquals(emptyList<Pair<String, String>>(),
                LayoutLimits.CELLS.filterNot { (face, piece) -> face in faces && piece in pieces })
    }

    /** The layout as it is before anybody changes it, large enough to compare point by point. */
    private fun asItComes(face: String, preview: WatchPreviewView) {
        val strip = Bitmap.createBitmap(LARGE * 5, LARGE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(strip)
        val exactly = View.MeasureSpec.makeMeasureSpec(LARGE, View.MeasureSpec.EXACTLY)
        preview.measure(exactly, exactly)
        preview.layout(0, 0, LARGE, LARGE)
        wear(face, emptyMap())
        val cover = SampleCovers.draw(SampleSong.SUNSET, 480)
        val pale = Bitmap.createBitmap(480, 480, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFFF4EFE6.toInt()) }
        repeat(5) { at ->
            preview.setNowPlaying(if (at == 2) pale else cover,
                    if (at == 1) LayoutPieces.LONG_TITLE else SampleSong.SUNSET.title,
                    if (at == 1) LayoutPieces.LONG_ARTIST else SampleSong.SUNSET.artist)
            preview.setPlayback(at != 3, if (at == 1) 200_000L else 83_000L, 236_000L)
            preview.showPreviewSurface(if (at == 4) PreviewSurface.AOD else PreviewSurface.PLAYER)
            canvas.save()
            canvas.translate((at * LARGE).toFloat(), 0f)
            preview.draw(canvas)
            canvas.restore()
        }
        File(OUTPUT, "base_phone_$face.png").outputStream().use { strip.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val small = View.MeasureSpec.makeMeasureSpec(SIZE, View.MeasureSpec.EXACTLY)
        preview.measure(small, small)
        preview.layout(0, 0, SIZE, SIZE)
        preview.setPlayback(true, 83_000L, 236_000L)
    }

    /** What a new install has. */
    private fun ship() {
        val settings = JSONObject(File("src/main/res/raw/default_config.json").readText()).getJSONObject("preferences")
        prefs.edit().clear().apply {
            for (key in settings.keys()) when (val value = settings.getJSONObject(key).get("value")) {
                is Boolean -> putBoolean(key, value)
                else -> putString(key, value.toString())
            }
        }.commit()
        shipped = HashMap(prefs.all)
    }

    private lateinit var shipped: Map<String, Any?>
    private var worn: Set<String> = emptySet()

    private fun wear(face: String, settings: Map<String, Any>) {
        prefs.edit().apply {
            fun put(key: String, value: Any?) {
                when (value) {
                    null -> remove(key)
                    is Boolean -> putBoolean(key, value)
                    else -> putString(key, value.toString())
                }
            }
            worn.forEach { put(it, shipped[it]) }
            putString("wear_screen_face", face)
            // The one setting here that no layout has for itself.
            val named = settings.mapKeys { (key, _) -> if (FaceScopedPreferences.isScoped(key)) "$key@$face" else key }
            named.forEach { (key, value) -> put(key, value) }
            worn = named.keys
        }.commit()
    }

    private fun read(face: String, name: String): Any? =
            if (name == "wear_screen_face") face
            else FaceScopedPreferences.SCOPED_DEFINITIONS_BY_KEY[name]
                    ?.let { FaceScopedPreferences.resolveValue(prefs, it, AppearanceContext.BuiltIn(face)) } ?: prefs.all[name]

    /** What the Background page writes along with a pick, from the settings as they are now. */
    private fun pick(face: String) = BackgroundPick(face,
            string = { read(face, it.key)?.toString() ?: it.defaultValue },
            boolean = { read(face, it.key) as? Boolean ?: it.defaultValue },
            int = { read(face, it.key)?.toString()?.toIntOrNull() ?: it.defaultValue })

    /** Whether the Watch tab has the row of [key] for the layout, as its settings are now. */
    private fun offered(face: String, key: String): Boolean {
        val target = WatchSearchTargetResolver.resolve("", key,
                { name, default -> read(face, name)?.toString() ?: default },
                { name, default -> read(face, name) as? Boolean ?: default })
        return !target.redirected &&
                PlayerEditorModel.specFor(key)?.let { PlayerEditorModel.appliesToFace(it.control, face) } != false &&
                TypographyEditorModel.specFor(key)
                        ?.let { TypographyEditorModel.appliesToFace(it.target, it.control, face) } != false &&
                MiniButtonEditorModel.specFor(key)?.let { MiniButtonEditorModel.appliesToFace(it.control, face) } != false
    }

    /** How many of the points a person would see a difference in. */
    private fun differs(one: Bitmap, other: Bitmap): Int {
        val first = IntArray(SIZE * SIZE).also { one.getPixels(it, 0, SIZE, 0, 0, SIZE, SIZE) }
        other.getPixels(pixels, 0, SIZE, 0, 0, SIZE, SIZE)
        return first.indices.count { at ->
            val a = first[at]
            val b = pixels[at]
            abs(Color.red(a) - Color.red(b)) + abs(Color.green(a) - Color.green(b)) + abs(Color.blue(a) - Color.blue(b)) > 36
        }
    }

    private fun sheet(face: String, cells: List<Pair<String, List<Bitmap>>>) {
        val across = 10
        val cell = 104
        val rows = (cells.size + across - 1) / across
        val sheet = Bitmap.createBitmap(across * (cell * 2 + 8), rows * (cell + 16), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet).apply { drawColor(0xFF303036.toInt()) }
        val ink = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { color = Color.WHITE; textSize = 12f }
        cells.forEachIndexed { index, (name, pictures) ->
            val x = (index % across * (cell * 2 + 8)).toFloat()
            val y = (index / across * (cell + 16)).toFloat()
            canvas.drawText(name, x + 2f, y + 12f, ink)
            pictures.forEachIndexed { at, picture ->
                val left = x + at * cell
                canvas.drawBitmap(picture, null, android.graphics.RectF(left, y + 15f, left + cell - 2, y + 13f + cell), ink)
            }
        }
        File(OUTPUT, "pieces_phone_$face.png").outputStream().use { sheet.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private companion object {
        val OUTPUT = File(System.getProperty("screenshots.dir") ?: "build/screenshots/mobile")
        const val SIZE = 225
        const val PARTS = 4
        const val LARGE = 320

        /** As many points as somebody would notice, and as many as are more than an edge. */
        const val SEEN = 15
        const val FINE = 2
        const val PLAIN = 120
    }
}
