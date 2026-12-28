package com.svartifoss.snfell.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.ContextThemeWrapper
import android.view.View
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.MeterTrack
import com.svartifoss.snfell.common.panel.PanelColors
import com.svartifoss.snfell.common.panel.PanelSkins
import com.svartifoss.snfell.common.panel.SkinPen
import com.svartifoss.snfell.view.watchface.WatchPreviewView
import java.io.File
import timber.log.Timber

/**
 * One picture with every panel skin of `common/panel`: the volume meter and readout plate, then the
 * quick panel's buttons and rows, two skins to a line of four circles.
 *
 * ```
 * adb shell am broadcast -n com.svartifoss.snfell/.debug.PanelSheetReceiver \
 *     [--es layouts cassette] [--es colors ff8a80,80cbc4,ffd54f] [--ei size 300] [--ef level .62]
 * With `--ez preview true` each layout is instead the Watch tab's miniature of it, showing its
 * volume and its quick panel; `--es cover /data/local/tmp/cover.png` gives it a song's cover, and
 * `--es keys wear_queue_style --ei per 6` shows other style settings, that many layouts a line.
 * adb shell run-as com.svartifoss.snfell cat files/panel_sheet.png > panel_sheet.png
 * ```
 */
class PanelSheetReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val wanted = intent.getStringExtra("layouts")?.split(',')
        val skins = PanelSkins.ALL.filter { wanted == null || it.key in wanted }
        val picked = (intent.getStringExtra("colors") ?: "f48fb1,b39ddb,ffcc80").split(',')
                .map { Color.parseColor("#$it") }
        val colors = PanelColors(picked[0], picked[1], picked[2])
        val size = intent.getIntExtra("size", 300)
        if (intent.getBooleanExtra("preview", false)) {
            miniatures(context.applicationContext, skins.map { it.key }, size,
                    intent.getStringExtra("cover")?.let { BitmapFactory.decodeFile(it) },
                    intent.getStringExtra("keys")?.split(',')
                            ?: listOf("wear_volume_style", "wear_quick_panel_style"),
                    intent.getIntExtra("per", 3))
            return
        }
        val level = intent.getFloatExtra("level", .62f)
        val perLine = 2
        val lines = (skins.size + perLine - 1) / perLine
        val sheet = Bitmap.createBitmap(size * 2 * perLine, size * lines, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet)
        canvas.drawColor(0xFF2A2A2E.toInt())
        val d = size / 225f
        val pen = SkinPen(d).on(canvas)
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; isFakeBoldText = true }
        val black = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK }
        skins.forEachIndexed { index, skin ->
            val x0 = (index % perLine) * 2f * size
            val y0 = (index / perLine) * size.toFloat()
            fun dp(v: Float) = v * d
            // The volume: the meter on the left edge arc, another along the bottom, the plate.
            val cx = x0 + size / 2f
            val cy = y0 + size / 2f
            canvas.drawCircle(cx, cy, size / 2f - 1f, black)
            val radius = size / 2f - dp(10f)
            skin.meter(pen, MeterTrack.Arc(cx, cy, radius, 130f, 100f), level, dp(9.6f), cx, cy, colors)
            skin.meter(pen, MeterTrack.Arc(cx, cy, radius, 50f, -100f), level, dp(9.6f), cx, cy, colors)
            skin.meter(pen, MeterTrack.Line(cx - dp(55f), cy + dp(62f), cx + dp(55f), cy + dp(62f)),
                    level, dp(11f), cx, cy, colors)
            val plate = RectF(cx - dp(42f), cy - dp(24f), cx + dp(42f), cy + dp(22f))
            skin.plate(pen, plate, colors)
            text.textSize = dp(24f)
            text.color = skin.ink(colors)
            canvas.drawText("${(level * 100).toInt()}%", cx, cy + dp(8f), text)
            text.textSize = dp(11f)
            text.color = Color.WHITE
            canvas.drawText(skin.key, cx, cy - dp(62f), text)

            // The quick panel: three buttons, the middle one on, over two rows.
            val qx = cx + size
            canvas.drawCircle(qx, cy, size / 2f - 1f, black)
            for (i in -1..1) {
                val on = i == 0
                val bx = qx + i * dp(56f)
                val by = cy - dp(42f)
                skin.button(pen, RectF(bx - dp(24f), by - dp(24f), bx + dp(24f), by + dp(24f)), on, colors)
                text.textSize = dp(18f)
                text.color = if (on) skin.onInk(colors) else skin.buttonInk(colors)
                canvas.drawText(arrayOf("♥", "⇄", "↻")[i + 1], bx, by + dp(6f), text)
            }
            for (i in 0..1) {
                val top = cy - dp(8f) + i * dp(50f)
                val half = dp(if (i == 0) 92f else 80f)
                val row = RectF(qx - half, top, qx + half, top + dp(44f))
                skin.row(pen, row, colors)
                text.textAlign = Paint.Align.LEFT
                text.color = skin.ink(colors)
                text.textSize = dp(13f)
                canvas.drawText(if (i == 0) "Up Next" else "Sleep timer", row.left + dp(34f), top + dp(21f), text)
                text.textSize = dp(10f)
                canvas.drawText(if (i == 0) "Paper Moons" else "30 min", row.left + dp(34f), top + dp(35f), text)
                canvas.drawText("≡", row.left + dp(16f), top + dp(28f), text)
                text.textAlign = Paint.Align.CENTER
            }
        }
        save(context, sheet, skins.size)
    }

    private fun save(context: Context, sheet: Bitmap, skins: Int) {
        File(context.filesDir, "panel_sheet.png").outputStream().use {
            sheet.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        Timber.i("Panel sheet ready: %d skins", skins)
    }

    /** The miniature's screens of each layout named by [keys], [perLine] layouts to a line. */
    private fun miniatures(app: Context, layouts: List<String>, size: Int, cover: Bitmap?,
                           keys: List<String>, perLine: Int) {
        val sheet = Bitmap.createBitmap(size * keys.size * perLine,
                size * ((layouts.size + perLine - 1) / perLine), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet).apply { drawColor(0xFF2A2A2E.toInt()) }
        val preview = WatchPreviewView(ContextThemeWrapper(app, R.style.AppTheme)).apply {
            setModerationPreviewMode(true)
            val exactly = View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY)
            measure(exactly, exactly)
            layout(0, 0, size, size)
        }
        preview.setNowPlaying(cover, "Harbour Lights", "The Long Weekend")
        layouts.forEachIndexed { index, layout ->
            keys.forEachIndexed { column, key ->
                preview.showPreference(key, layout, mapOf(MiscPreferences.WEAR_SCREEN_FACE.key to layout))
                canvas.save()
                canvas.translate(((index % perLine) * keys.size + column) * size.toFloat(),
                        (index / perLine) * size.toFloat())
                preview.draw(canvas)
                canvas.restore()
            }
        }
        save(app, sheet, layouts.size)
    }
}
