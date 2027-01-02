package com.svartifoss.snfell.view

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Build
import android.widget.EditText
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.preference.PreferenceManager
import com.google.android.material.materialswitch.MaterialSwitch
import com.svartifoss.snfell.R
import com.svartifoss.snfell.view.settings.PhoneTheme
import com.svartifoss.snfell.common.color.Legibility
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Single source of truth for the accent color outside MainActivity. The dynamic (album-art)
 * accent only exists in MainActivity's memory, so MainActivity persists whatever accent it
 * currently displays under [CURRENT_ACCENT_PREF]; standalone dialog activities (action
 * picker/editor) call [resolve] to match the accent that is actually on screen instead of
 * mixing the static default with the custom preference.
 */
object SvtfsAccent {
    const val CURRENT_ACCENT_PREF = "current_accent_color"

    /** With the dynamic accent on, take the colour the watch's current theme gives the cover
     *  ([com.svartifoss.snfell.view.watchface.WatchThemeAccent]) rather than reading the cover on
     *  the phone's own terms. Off by default. */
    const val FOLLOWS_WATCH_PREF = "accent_follows_watch"
    private val AFFECTING_PREFERENCES = setOf(
            CURRENT_ACCENT_PREF,
            FOLLOWS_WATCH_PREF,
            "custom_accent_color",
            "dynamic_accent_color",
            "desaturated_color",
            PhoneTheme.SYSTEM_COLORS_KEY,
            PhoneTheme.DESIGN_KEY)

    fun affectsResolvedColor(key: String?): Boolean = key in AFFECTING_PREFERENCES

    fun resolve(context: Context): Int {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)

        // 0 (transparent black) is never a real accent - accents are always opaque colors.
        val current = prefs.getInt(CURRENT_ACCENT_PREF, 0)
        // The stored one is older than the wallpaper when the main screen has not been opened since.
        if (current != 0 && !PhoneTheme.usesSystemColors(context)) {
            return current
        }
        return withoutCover(context)
    }

    /** The accent when no cover gives one: the system's, the one the user picked, or the app's. */
    fun withoutCover(context: Context): Int {
        if (PhoneTheme.usesSystemColors(context)) {
            return ContextCompat.getColor(PhoneTheme.dress(context), R.color.svtfs_accent)
        }
        val customHex = PreferenceManager.getDefaultSharedPreferences(context)
                .getString("custom_accent_color", null)
        if (customHex != null) {
            try {
                return Color.parseColor(customHex)
            } catch (ignored: IllegalArgumentException) {
            }
        }
        // The app's own green, read under its own name: in an activity `svtfs_accent` holds the
        // accent on screen (AccentResources), which may be the cover's this is the fallback for.
        return ContextCompat.getColor(context, R.color.svtfs_brand)
    }

    /**
     * Tints an [EditText]'s selection UI - text-cursor, teardrop handles, selection highlight and
     * the focused underline - to [color], defaulting to the current runtime accent.
     *
     * These all come from the theme's `colorControlActivated`, which is the static Svartifoss sage green
     * resolved once at inflation and can never follow a runtime accent - so an EditText that
     * MainActivity's own accent traversal doesn't reach (standalone dialog activities, the theme
     * name box, etc.) keeps showing sage-green handles under any custom accent. Call this for those.
     */
    fun applyToEditText(editText: EditText, color: Int = resolve(editText.context)) {
        editText.highlightColor = ColorUtils.setAlphaComponent(color, 0x55)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            editText.textCursorDrawable = editText.textCursorDrawable?.mutate()?.apply { setTint(color) }
            editText.textSelectHandle?.mutate()?.apply { setTint(color) }
                    ?.let { editText.setTextSelectHandle(it) }
            editText.textSelectHandleLeft?.mutate()?.apply { setTint(color) }
                    ?.let { editText.setTextSelectHandleLeft(it) }
            editText.textSelectHandleRight?.mutate()?.apply { setTint(color) }
                    ?.let { editText.setTextSelectHandleRight(it) }
        }
        // See-through ink and not a grey: a card has the colour of the dividers, and a line in it hid
        // that there was a field at all.
        // The second design's field is a shape and has no line.
        if (PhoneTheme.isExpressive(editText.context)) return
        val ink = ContextCompat.getColor(editText.context, R.color.svtfs_on_surface)
        editText.backgroundTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_focused), intArrayOf()),
                intArrayOf(color, ColorUtils.setAlphaComponent(ink, 0x6B)))
    }

    /** Only an enabled, checked switch gets a full-colour outline and matching thumb. */
    fun applyToSwitch(toggle: SwitchCompat, color: Int) {
        // The second design's switch already has the accent, in more parts than these two.
        if (toggle is MaterialSwitch) return
        val context = toggle.context
        val active = intArrayOf(android.R.attr.state_enabled, android.R.attr.state_checked)
        toggle.thumbTintList = ColorStateList(
                arrayOf(active, intArrayOf(-android.R.attr.state_enabled), intArrayOf()),
                intArrayOf(color, context.getColor(R.color.svtfs_switch_thumb_disabled),
                        context.getColor(R.color.svtfs_switch_thumb_off)))
        toggle.trackTintList = ColorStateList(
                arrayOf(active, intArrayOf()),
                intArrayOf(color, context.getColor(R.color.svtfs_switch_track_off)))
    }

    /** Keeps an album-derived mark legible on the app background at the non-text 3:1 threshold. */
    fun contrastSafe(context: Context, rawAccent: Int): Int {
        val background = PhoneTheme.background(context)
        return contrastSafe(rawAccent, background, minimumContrast = 3.0)
    }

    /**
     * Returns the smallest adjustment of [rawAccent] that reaches [minimumContrast] on an exact
     * background. Small labels must pass their real surface here rather than assuming that every
     * accent is drawn directly on `svtfs_background`.
     */
    fun contrastSafe(rawAccent: Int, background: Int, minimumContrast: Double = 4.5): Int {
        return SvtfsContrast.contrastSafe(rawAccent, background, minimumContrast)
    }

    /** Chooses the black/white foreground with the stronger WCAG contrast on [background]. */
    fun foregroundFor(background: Int): Int = SvtfsContrast.foregroundFor(background)
}

/**
 * Android-free WCAG color math. Keeping this separate makes the light-accent failure range
 * unit-testable on the JVM instead of depending on the mockable android.jar's Color methods.
 */
internal object SvtfsContrast {
    const val BLACK: Int = -0x1000000
    const val WHITE: Int = -0x1

    /**
     * [rawAccent] at the nearest tone that reaches [minimumContrast] on [background], keeping its
     * hue and chroma ([Legibility.on]) - the same correction the watch applies. It used to blend
     * towards black or white in RGB, which reached the ratio by washing the colour out: a light
     * album accent on the light theme came back as a muddy grey-brown rather than a deeper version
     * of itself.
     */
    fun contrastSafe(rawAccent: Int, background: Int, minimumContrast: Double): Int {
        require(minimumContrast in 1.0..21.0)
        val accent = opaque(rawAccent)
        val opaqueBackground = opaque(background)
        if (contrastRatio(accent, opaqueBackground) >= minimumContrast) return accent
        return opaque(Legibility.on(accent, opaqueBackground, minimumContrast))
    }

    fun foregroundFor(background: Int): Int = Legibility.ink(opaque(background))

    fun contrastRatio(foreground: Int, background: Int): Double {
        val first = relativeLuminance(opaque(foreground))
        val second = relativeLuminance(opaque(background))
        val lighter = maxOf(first, second)
        val darker = minOf(first, second)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun opaque(color: Int): Int = color or BLACK

    private fun relativeLuminance(color: Int): Double =
            0.2126 * linearChannel((color ushr 16) and 0xff) +
                    0.7152 * linearChannel((color ushr 8) and 0xff) +
                    0.0722 * linearChannel(color and 0xff)

    private fun linearChannel(component: Int): Double {
        val normalized = component / 255.0
        return if (normalized <= 0.04045) {
            normalized / 12.92
        } else {
            ((normalized + 0.055) / 1.055).pow(2.4)
        }
    }

}
