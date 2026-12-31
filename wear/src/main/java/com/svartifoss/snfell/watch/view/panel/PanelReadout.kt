package com.svartifoss.snfell.watch.view.panel

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.text.SpannableString
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.ReplacementSpan
import android.util.TypedValue
import android.view.Gravity
import android.widget.TextView
import com.svartifoss.snfell.common.panel.PanelColors
import com.svartifoss.snfell.common.panel.PanelSkin
import androidx.annotation.DrawableRes
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.ColorUtils
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.color.BackdropBand
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.common.MeterInk
import com.svartifoss.snfell.common.PaletteTransforms
import com.svartifoss.snfell.common.PhoneAudioBlock
import com.svartifoss.snfell.common.R as commonR
import com.svartifoss.snfell.common.ReadoutPlates
import com.svartifoss.snfell.common.WindowColors
import com.svartifoss.snfell.watch.view.volume.phoneAudioBlockText
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The centred readout of a panel surface - the seek time and the volume percentage - styled by
 * `MiscPreferences.WEAR_SEEK_STYLE`.
 *
 * Extracted out of `MainActivity` for the same reason [OverlayBackdropDrawables] was: the
 * dedicated volume and progress screens are separate Activities and could not reach a private
 * method there, so they shipped with a plain white number while the transient overlay of the very
 * same panel honoured all twenty-odd styles. One table, both surfaces.
 *
 * Everything here is a `TextView` restyled in place, which is why a Compose screen hosts it through
 * an `AndroidView` rather than reimplementing the styles: a second implementation of a twenty-branch
 * visual table is exactly the drift this project keeps paying for elsewhere.
 */
object PanelReadout {

    private const val PILL_ON_LIGHT = 0xFF202124.toInt()
    private val MONO_PANEL_SURFACE = 0xFF262626.toInt()
    private val TERMINAL_GREEN = 0xFF33FF66.toInt()

    /**
     * Black or white by whichever gives the higher WCAG contrast ratio against [backgroundColor]
     * (crossover ~0.179 luminance), not a naive 0.5 split - the latter left white icons on
     * medium-light pills (e.g. the expressive face's tonal surfaces, ~0.45 luminance but visually
     * light) where dark ink is clearly more legible.
     */
    fun contrastingIconColor(backgroundColor: Int): Int = Legibility.ink(backgroundColor)

    fun apply(
            text: TextView,
            style: String,
            content: String,
            accentColor: Int,
            /** The surface's companion colour - only "split_tone" reads it. */
            secondaryColor: Int,
            /** `R.color.theme_accent`, the app's own accent - the fixed colour "solid_theme"
             *  paints regardless of the album. */
            themeAccentColor: Int,
            screenFace: String,
            density: Float,
            /** The watch's UI font. Null keeps whatever the view already had - the readout used to
             *  render in the platform default while every surface around it followed the chosen
             *  font, which was most obvious on the dedicated screens, where a Compose title in the
             *  theme's font sat directly above a percentage in Roboto. */
            typeface: Typeface? = null
    ) {
        // One TextView is restyled in place every time the style changes, so any property only some
        // branches set has to be cleared here or it leaks into the next style. Background, colour,
        // size and padding are set by every branch; these two are not.
        // Bold regardless of family: this is a large glanceable number over a busy backdrop, and
        // it is the weight the transient overlay has always drawn it at.
        typeface?.let { text.setTypeface(it, Typeface.BOLD) }
        text.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
        text.letterSpacing = 0f
        text.minWidth = 0
        text.minHeight = 0
        text.gravity = Gravity.CENTER
        text.setLineSpacing(0f, 1f)

        when (style) {
            "pill" -> {
                text.textSize = 26f
                text.setTextColor(Color.WHITE)
                text.setBackgroundResource(R.drawable.glass_pill_background)
                val padH = (18 * density).toInt()
                val padV = (8 * density).toInt()
                text.setPadding(padH, padV, padH, padV)
                text.text = content
            }
            "glass_white" -> {
                text.textSize = 26f
                text.setTextColor(Color.WHITE)
                text.background = capsule(Color.argb(0x1A, 0xFF, 0xFF, 0xFF))
                val padH = (20 * density).toInt()
                val padV = (8 * density).toInt()
                text.setPadding(padH, padV, padH, padV)
                text.text = content
            }
            "translucent_album" -> {
                text.textSize = 26f
                val accent = accentColor
                val tintColor = if (screenFace == "expressive") {
                    PaletteTransforms.tonalSurface(accent, 0.74f, 0.40f, 0.92f)
                } else {
                    accent
                }
                text.setTextColor(Color.WHITE)
                text.background = capsule(ColorUtils.setAlphaComponent(tintColor, 0x4D))
                val padH = (20 * density).toInt()
                val padV = (8 * density).toInt()
                text.setPadding(padH, padV, padH, padV)
                text.text = content
            }
            "glow_album" -> {
                text.textSize = 26f
                val accent = accentColor
                val tintColor = if (screenFace == "expressive") {
                    PaletteTransforms.tonalSurface(accent, 0.74f, 0.40f, 0.92f)
                } else {
                    accent
                }
                val glowColor = liftedAccent(tintColor)
                text.setTextColor(glowColor)
                text.background = capsule(
                        Color.TRANSPARENT,
                        (2f * density).roundToInt(),
                        ColorUtils.setAlphaComponent(glowColor, 0xE0)
                )
                val padH = (20 * density).toInt()
                val padV = (8 * density).toInt()
                text.setPadding(padH, padV, padH, padV)
                text.text = content
            }
            "outline" -> {
                text.textSize = 26f
                val accent = accentColor
                text.setTextColor(accent)
                text.background = capsule(
                        Color.TRANSPARENT,
                        (1.5f * density).roundToInt(),
                        ColorUtils.setAlphaComponent(accent, 0xE0)
                )
                val padH = (20 * density).toInt()
                val padV = (8 * density).toInt()
                text.setPadding(padH, padV, padH, padV)
                text.text = content
            }
            "solid_theme" -> {
                text.textSize = 26f
                val accent = themeAccentColor
                val tintColor = if (screenFace == "expressive") {
                    PaletteTransforms.tonalSurface(accent, 0.74f, 0.40f, 0.92f)
                } else {
                    accent
                }
                text.setTextColor(contrastingIconColor(tintColor))
                text.background = capsule(tintColor)
                val padH = (20 * density).toInt()
                val padV = (8 * density).toInt()
                text.setPadding(padH, padV, padH, padV)
                text.text = content
            }
            "solid_album" -> {
                text.textSize = 26f
                val accent = accentColor
                val tintColor = if (screenFace == "expressive") {
                    PaletteTransforms.tonalSurface(accent, 0.74f, 0.40f, 0.92f)
                } else {
                    accent
                }
                text.setTextColor(contrastingIconColor(tintColor))
                text.background = capsule(tintColor)
                val padH = (20 * density).toInt()
                val padV = (8 * density).toInt()
                text.setPadding(padH, padV, padH, padV)
                text.text = content
            }
            "expressive" -> {
                text.textSize = 26f
                text.setTextColor(PILL_ON_LIGHT)
                text.background = capsule(expressivePillFillColor(accentColor))
                val padH = (20 * density).toInt()
                val padV = (8 * density).toInt()
                text.setPadding(padH, padV, padH, padV)
                text.text = content
            }
            "material" -> {
                text.textSize = 26f
                text.setTextColor(PILL_ON_LIGHT)
                text.background = capsule(tonalSurface(accentColor, lightness = 0.92f))
                val padH = (20 * density).toInt()
                val padV = (8 * density).toInt()
                text.setPadding(padH, padV, padH, padV)
                text.text = content
            }
            "white" -> {
                text.textSize = 26f
                text.setTextColor(PILL_ON_LIGHT)
                text.background = capsule(Color.WHITE)
                val padH = (20 * density).toInt()
                val padV = (8 * density).toInt()
                text.setPadding(padH, padV, padH, padV)
                text.text = content
            }
            "giant" -> {
                text.textSize = 52f
                text.setTextColor(Color.WHITE)
                text.background = null
                text.setPadding(0, 0, 0, 0)
                text.text = content
            }
            // --- Minimal readouts: no filled container, the numerals themselves carry the style.
            "micro" -> {
                // Deliberately the smallest readout offered: on a scrub the ring already shows the
                // position, so the numerals only need to confirm it, not announce it.
                text.textSize = 15f
                text.setTextColor(ColorUtils.setAlphaComponent(Color.WHITE, 0xB3))
                text.letterSpacing = 0.08f
                text.background = null
                text.setPadding(0, 0, 0, 0)
                text.text = content
            }
            "shadow" -> {
                // Chromeless but readable over bright artwork: the drop shadow does the work a
                // capsule would, without covering the art.
                text.textSize = 30f
                text.setTextColor(Color.WHITE)
                text.setShadowLayer(
                        6f * density, 0f,
                        1.5f * density,
                        ColorUtils.setAlphaComponent(Color.BLACK, 0xCC))
                text.background = null
                text.setPadding(0, 0, 0, 0)
                text.text = content
            }
            "underline" -> {
                val accent = liftedAccent(accentColor)
                text.textSize = 28f
                text.setTextColor(Color.WHITE)
                text.background = underlineDrawable(
                        accent, (2f * density).roundToInt())
                val padH = (4 * density).toInt()
                val padV = (6 * density).toInt()
                text.setPadding(padH, padV, padH, padV)
                text.text = content
            }
            "hairline" -> {
                text.textSize = 22f
                text.setTextColor(Color.WHITE)
                text.background = capsule(
                        Color.TRANSPARENT,
                        (1f * density).roundToInt(),
                        ColorUtils.setAlphaComponent(Color.WHITE, 0x66))
                val padH = (20 * density).toInt()
                val padV = (7 * density).toInt()
                text.setPadding(padH, padV, padH, padV)
                text.text = content
            }
            "giant_album" -> {
                text.textSize = 52f
                text.setTextColor(liftedAccent(accentColor))
                text.background = null
                text.setPadding(0, 0, 0, 0)
                text.text = content
            }
            // --- Filled counterparts that stay off the album accent entirely, or invert it.
            "mono" -> {
                text.textSize = 26f
                text.setTextColor(Color.WHITE)
                text.background = capsule(MONO_PANEL_SURFACE)
                val padH = (20 * density).toInt()
                val padV = (8 * density).toInt()
                text.setPadding(padH, padV, padH, padV)
                text.text = content
            }
            "tonal_dark" -> {
                // The inverse of "material": a dark tonal container with light accent numerals,
                // for users who find the light pill too bright at night.
                val container = tonalSurface(accentColor, lightness = 0.22f)
                text.textSize = 26f
                text.setTextColor(liftedAccent(accentColor))
                text.background = capsule(container)
                val padH = (20 * density).toInt()
                val padV = (8 * density).toInt()
                text.setPadding(padH, padV, padH, padV)
                text.text = content
            }
            "terminal" -> {
                // Sharp corners and forced green, matching the "terminal" vocabulary the arc and
                // quick panel already speak - the album accent is ignored on purpose.
                text.textSize = 24f
                text.setTextColor(TERMINAL_GREEN)
                text.letterSpacing = 0.12f
                text.background = capsule(
                        ColorUtils.setAlphaComponent(Color.BLACK, 0xCC),
                        (1f * density).roundToInt(),
                        ColorUtils.setAlphaComponent(TERMINAL_GREEN, 0x99),
                        radiusPx = 0f)
                val padH = (16 * density).toInt()
                val padV = (7 * density).toInt()
                text.setPadding(padH, padV, padH, padV)
                text.text = content
            }
            "compact_pill" -> {
                text.textSize = 20f
                text.setTextColor(Color.WHITE)
                text.background = capsule(ColorUtils.setAlphaComponent(
                        tonalSurface(accentColor, .20f), 0xE6))
                val padH = (12 * density).toInt()
                val padV = (5 * density).toInt()
                text.setPadding(padH, padV, padH, padV)
                text.text = content
            }
            "square_album" -> {
                val fill = tonalSurface(accentColor, .44f)
                text.textSize = 26f
                text.setTextColor(contrastingIconColor(fill))
                text.background = capsule(
                        fill, radiusPx = 8f * density)
                val pad = (12 * density).toInt()
                text.setPadding(pad, pad, pad, pad)
                text.text = content
            }
            "stacked_pill" -> {
                text.textSize = 22f
                text.setTextColor(Color.WHITE)
                text.background = capsule(ColorUtils.setAlphaComponent(
                        tonalSurface(accentColor, .22f), 0xE8))
                text.setLineSpacing(0f, .86f)
                val padH = (20 * density).toInt()
                val padV = (8 * density).toInt()
                text.setPadding(padH, padV, padH, padV)
                text.text = content
            }
            "badge" -> {
                val d = density
                text.textSize = 18f
                text.setTextColor(contrastingIconColor(accentColor))
                text.background = capsule(accentColor)
                text.minWidth = (58f * d).roundToInt()
                text.minHeight = (46f * d).roundToInt()
                text.setPadding((10f * d).roundToInt(), 0, (10f * d).roundToInt(), 0)
                text.text = content
            }
            "glass_bar" -> {
                val d = density
                text.textSize = 24f
                text.setTextColor(Color.WHITE)
                text.background = capsule(
                        0x24FFFFFF,
                        (1f * d).roundToInt(),
                        0x70FFFFFF,
                        radiusPx = 12f * d)
                text.setPadding((32f * d).roundToInt(), (7f * d).roundToInt(),
                        (32f * d).roundToInt(), (7f * d).roundToInt())
                text.text = content
            }
            "lcd" -> {
                val d = density
                text.textSize = 24f
                text.setTextColor(TERMINAL_GREEN)
                text.letterSpacing = .14f
                text.background = capsule(
                        0xF0000802.toInt(),
                        (2f * d).roundToInt(),
                        0x8833FF66.toInt(),
                        radiusPx = 3f * d)
                text.setPadding((16f * d).roundToInt(), (8f * d).roundToInt(),
                        (16f * d).roundToInt(), (8f * d).roundToInt())
                text.text = content
            }
            "outline_square" -> {
                val d = density
                val lifted = liftedAccent(accentColor)
                text.textSize = 25f
                text.setTextColor(lifted)
                text.background = capsule(
                        Color.TRANSPARENT,
                        (2f * d).roundToInt(),
                        lifted,
                        radiusPx = 6f * d)
                text.setPadding((17f * d).roundToInt(), (8f * d).roundToInt(),
                        (17f * d).roundToInt(), (8f * d).roundToInt())
                text.text = content
            }
            "ribbon" -> {
                val d = density
                val fill = tonalSurface(accentColor, .34f)
                text.textSize = 24f
                text.setTextColor(contrastingIconColor(fill))
                text.background = GradientDrawable(
                        GradientDrawable.Orientation.LEFT_RIGHT,
                        intArrayOf(
                                tonalSurface(accentColor, .18f),
                                tonalSurface(accentColor, .56f),
                                tonalSurface(accentColor, .18f))).apply {
                    cornerRadius = 4f * d
                }
                text.setPadding((30f * d).roundToInt(), (7f * d).roundToInt(),
                        (30f * d).roundToInt(), (7f * d).roundToInt())
                text.text = content
            }
            "bubble_time" -> {
                val d = density
                val fill = tonalSurface(accentColor, .48f)
                text.textSize = 22f
                text.setTextColor(contrastingIconColor(fill))
                text.background = capsule(fill, (1f * d).roundToInt(),
                        ColorUtils.setAlphaComponent(Color.WHITE, 0x70))
                text.minWidth = (72f * d).roundToInt()
                text.minHeight = (72f * d).roundToInt()
                text.setPadding((10f * d).roundToInt(), 0, (10f * d).roundToInt(), 0)
                text.text = content
            }
            "split_tone" -> {
                val d = density
                val left = tonalSurface(accentColor, .24f)
                val right = tonalSurface(secondaryColor, .52f)
                text.textSize = 25f
                text.setTextColor(Color.WHITE)
                text.background = GradientDrawable(
                        GradientDrawable.Orientation.LEFT_RIGHT,
                        intArrayOf(left, right)).apply { cornerRadius = 18f * d }
                text.setPadding((22f * d).roundToInt(), (8f * d).roundToInt(),
                        (22f * d).roundToInt(), (8f * d).roundToInt())
                text.text = content
            }
            // Position over total length, the second line smaller and dimmed. Seek-only: there is
            // no equivalent second line for a plain volume percentage, so a volume readout asking
            // for it falls through to the bare centred number below.
            "split" -> {
                text.textSize = 30f
                text.setTextColor(Color.WHITE)
                text.background = null
                text.setPadding(0, 0, 0, 0)
                val breakAt = content.indexOf('\n')
                if (breakAt < 0) {
                    text.text = content
                } else {
                    val stacked = SpannableString(content)
                    stacked.setSpan(RelativeSizeSpan(0.55f), breakAt + 1, stacked.length,
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    stacked.setSpan(ForegroundColorSpan(0xB3FFFFFF.toInt()), breakAt + 1,
                            stacked.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    text.text = stacked
                }
            }
            else -> {
                text.textSize = 30f
                text.setTextColor(Color.WHITE)
                text.background = null
                text.setPadding(0, 0, 0, 0)
                text.text = content
            }
        }
    }

    /**
     * Darkens the readout [style] where the theme painted the ground light and the style leaves the
     * ground to be seen, see [ReadoutPlates]. A clear plate is turned over with its text.
     */
    fun applyGround(text: TextView, style: String, ground: BackdropBand) {
        val plate = text.background
        // The same drawable can come back for the same style, still turned.
        plate?.colorFilter = null
        if (text.paint.shader != null || !ReadoutPlates.showsGround(style)) return
        if (plate != null && Legibility.inkOver(ground) == Legibility.BLACK) {
            plate.mutate().colorFilter = ColorMatrixColorFilter(MeterInk.MIRROR)
        }
        fun legible(color: Int) = ColorUtils.setAlphaComponent(
                WindowColors.onGround(color, ground), Color.alpha(color))
        if (style == "shadow" && Legibility.inkOver(ground) == Legibility.BLACK) {
            val density = text.resources.displayMetrics.density
            text.setShadowLayer(6f * density, 0f, 1.5f * density, 0xCCFFFFFF.toInt())
        }
        text.setTextColor(legible(text.currentTextColor))
        val content = text.text as? Spanned ?: return
        val spans = content.getSpans(0, content.length, ForegroundColorSpan::class.java)
        if (spans.isEmpty()) return
        text.text = SpannableString(content).apply {
            spans.forEach {
                val from = content.getSpanStart(it)
                val to = content.getSpanEnd(it)
                removeSpan(it)
                setSpan(ForegroundColorSpan(legible(it.foregroundColor)), from, to,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
    }

    /** The plate of a style that draws its own panels, with the text in the ink it is made for.
     *  [maxWidth] is the room it has, where a control stands beside it. */
    fun applySkinPlate(text: TextView, skin: PanelSkin, colors: PanelColors, maxWidth: Int = 0) {
        val density = text.resources.displayMetrics.density
        text.paint.shader = null
        text.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
        text.background = PanelSkinDrawable.plate(skin, colors, density)
        text.setTextColor(skin.ink(colors))
        val padH = ((if (maxWidth > 0) 14 else 20) * density).toInt()
        val padV = ((if (maxWidth > 0) 6 else 9) * density).toInt()
        text.setPadding(padH, padV, padH, padV)
        if (maxWidth > 0) fitWidth(text, maxWidth - padH * 2)
    }

    /** Shrinks a readout until its longest line fits in [room], whatever its font and length. */
    private fun fitWidth(text: TextView, room: Int) {
        val widest = text.text.toString().split('\n').maxOf { text.paint.measureText(it) }
        if (room > 0 && widest > room) {
            text.setTextSize(TypedValue.COMPLEX_UNIT_PX, text.textSize * room / widest)
        }
    }

    /**
     * Says in the volume readout itself why the phone may not be heard - see [PhoneAudioBlock].
     *
     * A glyph rather than a sentence: a line of text under the percentage had to fit a narrow
     * column in some forty languages and sat awkwardly in every readout style, where a glyph reads
     * at a glance and wears the readout's own colour and pill. The number gives way where it would
     * mislead - Do Not Disturb silences media whatever the level says, and a muted stream or a
     * level of zero is better said by the mute glyph than by "0%" - and stays where it is true: a
     * level held at the hearing-safety limit is the level playing, so that glyph goes under it,
     * inside the same readout, where it cannot collide with the screen's own controls. The words
     * stay as what the readout announces to a screen reader.
     *
     * Call after [apply] and [applySkinPlate], which set the text and the colour the glyph takes. Shared by the player's volume overlay and the dedicated volume screen.
     */
    fun applyAudioBlock(text: TextView, block: PhoneAudioBlock, levelPercent: Int) {
        val context = text.context
        val reason = phoneAudioBlockText(context, block)
        val replacement = when {
            block == PhoneAudioBlock.DO_NOT_DISTURB -> R.drawable.ic_audio_block_dnd
            block == PhoneAudioBlock.MUTED || levelPercent <= 0 -> commonR.drawable.action_volume_off
            else -> null
        }
        if (replacement != null) {
            text.text = glyph(text, replacement, REPLACING_GLYPH_SCALE)
            text.contentDescription = reason ?: context.getString(R.string.audio_block_muted)
            return
        }
        if (block == PhoneAudioBlock.SAFE_VOLUME_HELD) {
            val number = text.text
            text.text = SpannableStringBuilder(number)
                    .append('\n')
                    .append(glyph(text, R.drawable.ic_audio_block_held, FOOTNOTE_GLYPH_SCALE))
            text.contentDescription = "$number. $reason"
            return
        }
        text.contentDescription = null
    }

    /** One [icon] as text, [scale] times the readout's text size, in the readout's colour. */
    private fun glyph(text: TextView, @DrawableRes icon: Int, scale: Float): CharSequence {
        val drawable = AppCompatResources.getDrawable(text.context, icon)?.mutate() ?: return ""
        val size = (text.textSize * scale).roundToInt()
        drawable.setBounds(0, 0, size, size)
        drawable.setTint(text.currentTextColor)
        return SpannableString(GLYPH_PLACEHOLDER).apply {
            setSpan(CenteredGlyphSpan(drawable), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    /** A glyph the height of the digits it replaces: the icon's artwork fills about 5/6 of its
     *  box, so a box slightly larger than the text size matches a bold number's visual weight. */
    private const val REPLACING_GLYPH_SCALE = 1.15f

    /** Small enough to read as a note on the number rather than as a second readout. */
    private const val FOOTNOTE_GLYPH_SCALE = 0.62f

    private const val GLYPH_PLACEHOLDER = "\uFFFC"

    /**
     * Draws a drawable as one character, centred on its line. `ImageSpan` can only centre from
     * API 29 and the watch supports 26; aligned to the baseline instead, the glyph sat visibly low
     * in the pill styles. The line keeps the font's height unless the glyph is taller, so a pill
     * around a glyph is the same size as one around the number it replaced.
     */
    private class CenteredGlyphSpan(private val drawable: Drawable) : ReplacementSpan() {
        override fun getSize(
                paint: Paint,
                text: CharSequence?,
                start: Int,
                end: Int,
                fm: Paint.FontMetricsInt?
        ): Int {
            if (fm != null) {
                val font = paint.fontMetricsInt
                fm.ascent = font.ascent
                fm.descent = font.descent
                fm.top = font.top
                fm.bottom = font.bottom
                val extra = drawable.bounds.height() - (font.descent - font.ascent)
                if (extra > 0) {
                    fm.ascent -= extra / 2
                    fm.descent += extra - extra / 2
                    fm.top = min(fm.top, fm.ascent)
                    fm.bottom = max(fm.bottom, fm.descent)
                }
            }
            return drawable.bounds.width()
        }

        override fun draw(
                canvas: Canvas,
                text: CharSequence?,
                start: Int,
                end: Int,
                x: Float,
                top: Int,
                y: Int,
                bottom: Int,
                paint: Paint
        ) {
            canvas.save()
            canvas.translate(x, top + (bottom - top - drawable.bounds.height()) / 2f)
            drawable.draw(canvas)
            canvas.restore()
        }
    }

    /** Light, saturated tint of the album accent - the "expressive" pill style's fill. Lightness
     *  is high enough that dark text stays legible regardless of the accent's own hue. */
    fun expressivePillFillColor(accentColor: Int): Int =
            tonalSurface(accentColor, lightness = 0.82f)

    /**
     * The album accent raised to a lightness that stays readable when it is used as *text* or a
     * hairline rather than as a fill. Dark album art routinely yields an accent near-black, which
     * is invisible on the overlay backdrop; anything already light is passed through untouched.
     */
    fun liftedAccent(color: Int): Int {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(color, hsl)
        if (hsl[2] >= 0.4f) return color
        hsl[2] = 0.45f
        return ColorUtils.HSLToColor(hsl)
    }

    fun tonalSurface(accent: Int, lightness: Float = 0.28f): Int =
            PaletteTransforms.tonalSurface(accent, lightness)

    fun capsule(fill: Int, strokePx: Int = 0, strokeColor: Int = 0, radiusPx: Float = 999f) =
            GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = radiusPx
                setColor(fill)
                if (strokePx > 0) setStroke(strokePx, strokeColor)
            }

    fun gradientCapsule(topColor: Int, bottomColor: Int, radiusPx: Float = 999f) =
            GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                    intArrayOf(topColor, bottomColor)).apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = radiusPx
            }

    /**
     * A rule drawn along the bottom edge of whatever it backs, used by the "underline" readout.
     * A [LayerDrawable] with a bottom-gravity fixed-height layer rather than an inset drawable,
     * because the inset would have to be computed from a view height that isn't known when the
     * background is assigned.
     */
    fun underlineDrawable(color: Int, thicknessPx: Int): LayerDrawable =
            LayerDrawable(arrayOf<android.graphics.drawable.Drawable>(
                    ColorDrawable(Color.TRANSPARENT),
                    GradientDrawable().apply { setColor(color); cornerRadius = thicknessPx / 2f }
            )).apply {
                setLayerGravity(1, Gravity.BOTTOM)
                setLayerHeight(1, thicknessPx)
            }
}
