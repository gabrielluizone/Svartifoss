package com.svartifoss.snfell.view.settings

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.Gravity
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.preference.ListPreference
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.SkipGlyphs
import com.svartifoss.snfell.common.TransportGlyphs
import com.svartifoss.snfell.common.TransportMark
import com.svartifoss.snfell.view.LyraAccent
import com.svartifoss.snfell.view.applyLyraDialogStyling
import kotlin.math.roundToInt

/** Keep the two existing preference keys for themes and search. Both open the same editor. */
class TransportGlyphPreference @JvmOverloads constructor(
        context: Context,
        attrs: AttributeSet? = null
) : ListPreference(context, attrs) {
    private fun applyChoice(choice: String) {
        if (choice != value && callChangeListener(choice)) value = choice
    }

    fun showPicker(pause: TransportGlyphPreference, face: String, initialSkip: String,
                   saveSkip: (String) -> Unit) {
        val accent = LyraAccent.contrastSafe(context, LyraAccent.resolve(context))
        val ink = ContextCompat.getColor(context, R.color.lyra_on_surface)
        fun dp(value: Int) = (value * context.resources.displayMetrics.density).roundToInt()
        val body = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(4), dp(16), dp(4))
        }
        val names = context.resources.getStringArray(R.array.wear_transport_icon_entries)

        fun group(label: String, options: List<String>, current: String?, icon: (String) -> Int): () -> String {
            var selected = options.indexOf(current).coerceAtLeast(0)
            val title = TextView(context).apply {
                setTextColor(ink)
                textSize = 14f
                setPadding(dp(4), dp(16), dp(4), dp(6))
            }
            body.addView(title)
            val row = LinearLayout(context).apply { gravity = Gravity.CENTER }
            body.addView(row)
            val buttons = options.mapIndexed { index, choice ->
                ImageButton(context).apply {
                    setImageResource(icon(choice))
                    contentDescription = "$label · ${names[index]}"
                    setPadding(0, 0, 0, 0)
                    row.addView(this, LinearLayout.LayoutParams(0, dp(48), 1f))
                }
            }
            fun select(index: Int) {
                selected = index
                title.text = "$label · ${names[index]}"
                buttons.forEachIndexed { i, button ->
                    button.isSelected = i == index
                    button.imageTintList = ColorStateList.valueOf(if (i == index) accent else ink)
                    button.background = if (i != index) null else GradientDrawable().apply {
                        cornerRadius = dp(14).toFloat()
                        setColor(ColorUtils.setAlphaComponent(accent, 42))
                        setStroke(dp(1), accent)
                    }
                }
            }
            buttons.forEachIndexed { i, button -> button.setOnClickListener { select(i) } }
            select(selected)
            return { options[selected] }
        }

        val playChoice = group(context.getString(R.string.setting_wear_play_icon),
                TransportGlyphs.CHOICES, value) { TransportGlyphs.drawableFor(TransportMark.PLAY, it, face) }
        val pauseChoice = group(context.getString(R.string.setting_wear_pause_icon),
                TransportGlyphs.CHOICES, pause.value) { TransportGlyphs.drawableFor(TransportMark.PAUSE, it, face) }
        val skipChoice = if (face in SkipGlyphs.faces) {
            val label = context.getString(R.string.action_skip_prev) + " / " +
                    context.getString(R.string.action_skip_next)
            group(label, SkipGlyphs.choices, initialSkip) { SkipGlyphs.drawable(it, next = true) }
        } else null

        AlertDialog.Builder(context)
                .setTitle(R.string.setting_playback_icons)
                .setView(ScrollView(context).apply { addView(body) })
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok) { _, _ ->
                    applyChoice(playChoice())
                    pause.applyChoice(pauseChoice())
                    skipChoice?.invoke()?.takeIf { it != initialSkip }?.let(saveSkip)
                }
                .show().applyLyraDialogStyling(accent = accent)
    }
}
