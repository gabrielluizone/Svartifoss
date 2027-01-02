package com.svartifoss.snfell.view.buttonconfig

import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.svartifoss.snfell.view.ExpressiveParts
import com.svartifoss.snfell.view.settings.PhoneTypeface
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.svartifoss.snfell.R
import com.svartifoss.snfell.actions.PhoneAction
import com.svartifoss.snfell.common.CenterTapFeedback
import com.svartifoss.snfell.common.CenterButton
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.ScreenQuadrant
import com.svartifoss.snfell.common.SkipGlyphs
import com.svartifoss.snfell.common.TransportGlyphs
import com.svartifoss.snfell.common.TransportMark
import com.svartifoss.snfell.common.over
import com.svartifoss.snfell.config.CustomIconStorage
import com.svartifoss.snfell.config.actionKeyOf
import com.svartifoss.snfell.config.buttons.PlayerControls
import com.svartifoss.snfell.view.settings.FaceScopedPreferenceDataStore
import kotlin.math.roundToInt

/** One face's fallback drawings. The two playback modes share these values. */
internal class PlaybackGlyphs(val face: String, private val store: FaceScopedPreferenceDataStore) {
    private val play = MiscPreferences.WEAR_PLAY_ICON.key
    private val pause = MiscPreferences.WEAR_PAUSE_ICON.key
    private val skip = MiscPreferences.WEAR_SKIP_ICON.key
    private val original = listOf(play, pause, skip).associateWith {
        store.getString(it, TransportGlyphs.FOLLOW) ?: TransportGlyphs.FOLLOW
    }
    val values = original.toMutableMap()

    fun save() {
        values.forEach { (key, value) ->
            if (value != original[key]) store.putString(key, value)
        }
    }

    /** A draft in Playback icons and a saved touch zone use the same drawing and tint rules. */
    fun show(view: ImageView, code: Int?, action: PhoneAction?, playing: Boolean,
             playerIcons: PreviewPlayerIcons<Bitmap>?, customIcons: CustomIconStorage, tint: Int,
             usePlayerIcon: Boolean = action?.usePlayerIcon == true) {
        val key = action?.let(::actionKeyOf)
        val player = if (usePlayerIcon && key != null) {
            playerIcons?.icon(key, playing, action.followsPlayer)
        } else null
        val custom = action?.customIconUri != null
        val glyph = when {
            player != null || custom -> null
            usePlayerIcon && PlayerControls.isPlayAction(key) -> preview(CenterButton.TAP, null, playing)
            code != null -> preview(code, key, playing)
            else -> null
        }
        val template = when {
            player != null -> { view.setImageBitmap(player); true }
            glyph != null -> { view.setImageResource(glyph); true }
            action != null -> { view.setImageDrawable(customIcons.shown(action)); action.iconTintable }
            else -> { view.setImageResource(R.drawable.ic_plus); true }
        }
        view.imageTintList = if (template) ColorStateList.valueOf(action?.iconInk.over(tint)) else null
        view.alpha = if (action == null && glyph == null) 0.55f else 1f
    }

    private fun preview(code: Int, action: String?, playing: Boolean): Int? = when (code) {
        CenterButton.TAP -> CenterTapFeedback.mark(action, playing)?.let {
            TransportGlyphs.drawableFor(it, values[if (it == TransportMark.PLAY) play else pause], face)
        }
        ScreenQuadrant.TOP, ScreenQuadrant.BOTTOM, ScreenQuadrant.LEFT, ScreenQuadrant.RIGHT ->
            action?.let { SkipGlyphs.overrideFor(values.getValue(skip), it, code == ScreenQuadrant.RIGHT) }
        else -> null
    }

    fun bind(body: LinearLayout, accent: Int, onChange: () -> Unit) {
        val context = body.context
        val ink = ContextCompat.getColor(context, R.color.svtfs_on_surface)
        fun dp(value: Int) = (value * context.resources.displayMetrics.density).roundToInt()
        val names = context.resources.getStringArray(R.array.wear_transport_icon_entries)

        fun group(label: String, key: String, options: List<String>, icon: (String) -> Int) {
            val selected = options.indexOf(values[key]).coerceAtLeast(0)
            val title = TextView(context).apply {
                PhoneTypeface.applyTo(this)
                setTextColor(ink)
                textSize = 14f
                setPadding(dp(4), dp(10), dp(4), dp(4))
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
                title.text = "$label · ${names[index]}"
                buttons.forEachIndexed { i, button ->
                    button.isSelected = i == index
                    button.imageTintList = ColorStateList.valueOf(if (i == index) accent else ink)
                    button.background = if (i != index) null else ExpressiveParts.chosenRow(context) ?: GradientDrawable().apply {
                        cornerRadius = dp(14).toFloat()
                        setColor(ColorUtils.setAlphaComponent(accent, 42))
                        setStroke(dp(1), accent)
                    }
                }
            }
            buttons.forEachIndexed { i, button -> button.setOnClickListener {
                select(i)
                values[key] = options[i]
                onChange()
            } }
            select(selected)
        }

        group(context.getString(R.string.setting_wear_play_icon), play, TransportGlyphs.CHOICES) {
            TransportGlyphs.drawableFor(TransportMark.PLAY, it, face)
        }
        group(context.getString(R.string.setting_wear_pause_icon), pause, TransportGlyphs.CHOICES) {
            TransportGlyphs.drawableFor(TransportMark.PAUSE, it, face)
        }
        val label = context.getString(R.string.action_skip_prev) + " / " +
                context.getString(R.string.action_skip_next)
        group(label, skip, SkipGlyphs.choices) { SkipGlyphs.drawable(it, next = true) }
    }
}
