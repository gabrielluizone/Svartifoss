package com.svartifoss.snfell.view.watchface

import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.widget.TooltipCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.core.view.isVisible
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceManager
import androidx.preference.TwoStatePreference
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.AppearanceContext
import com.svartifoss.snfell.common.ColorHarmony
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.view.settings.FaceScopedPreferenceDataStore
import com.svartifoss.snfell.view.settings.TreatmentSwatchDrawable
import com.svartifoss.snfell.view.settings.WatchFontCatalog
import com.svartifoss.snfell.view.settings.parseHexOrDefault
import com.svartifoss.snfell.view.watchface.home.WatchHomeModel
import com.svartifoss.snfell.view.watchface.theme.WatchThemeRepository
import java.util.Locale
import kotlin.math.roundToInt

/*
 * The Watch tab's Home, drawn by the preference page created with SECTION_HOME.
 *
 * Kept out of WatchFacePrefsFragment itself, which already holds the seven areas' editors, and
 * written as extensions so Home reaches the same building blocks those editors use - the palette,
 * the group card, the settings row - instead of copies of them.
 */

/** The preference whose own confirmation the Home reset row runs, as the Player page's does. */
private const val RESET_APPEARANCE_KEY = "reset_appearance"

/**
 * The theme strip's row: its heading, the way to the themes library, and the list of themes, which
 * [WatchFaceFragment] fills because it owns the pictures and the live cover they are drawn on.
 */
internal fun WatchFacePrefsFragment.bindHomeThemes(root: View) {
    root.setTag(R.id.tag_handles_accent_locally, true)
    val palette = editorPalette()
    val host = parentFragment as? WatchFaceFragment

    root.findViewById<TextView>(R.id.home_themes_title).setTextColor(palette.textAccent)
    root.findViewById<MaterialButton>(R.id.home_themes_manage).apply {
        setTextColor(palette.textAccent)
        rippleColor = ColorStateList.valueOf(
                ContextCompat.getColor(requireContext(), R.color.lyra_ripple))
        setOnClickListener { host?.openThemeLibrary() }
    }
    host?.showLooksIn(
            root.findViewById<RecyclerView>(R.id.home_themes_list),
            accent = palette.textAccent,
            surface = palette.surface,
            background = ContextCompat.getColor(requireContext(), R.color.lyra_background))
}

/** The pickers delegate to the same dialogs as the editors. The switches likewise use each
 * preference's own validation, scoped storage and live preview listener. */
internal fun WatchFacePrefsFragment.bindHomeQuick(root: View) {
    root.setTag(R.id.tag_handles_accent_locally, true)
    val palette = editorPalette()
    val prefs = PreferenceManager.getDefaultSharedPreferences(requireContext())
    val appearance = ThemeAppearance.resolve(prefs)
    val rows = root.findViewById<LinearLayout>(R.id.home_quick_rows)
    rows.removeAllViews()
    WatchHomeModel.ROWS.forEach { key ->
        val picker = findPreference<ListPreference>(key) ?: return@forEach
        val showColor = key == "wear_color_treatment" && WatchHomeModel.showsNormalColor(picker.value)
        val swatch = if (key == "wear_color_treatment" && !showColor) {
            (parentFragment as? WatchFaceFragment)?.currentThemePalette()
        } else null
        val title = when (key) {
            "wear_color_treatment" -> getString(R.string.watch_section_colors)
            "album_art_style" -> getString(R.string.setting_wear_note_show_cover)
            "wear_aod_style" -> getString(R.string.watch_section_aod)
            else -> picker.title ?: key
        }
        rows.addHomeChoice(
                key, title, picker.icon, picker.entry, palette,
                description = picker.title?.takeUnless { it == title }?.toString(),
                fontKey = picker.value.takeIf { key == "wear_font" },
                swatch = swatch) { openPreferenceDialog(key) }
        if (showColor) {
            val colorKey = WatchHomeModel.NORMAL_COLOR_KEY
            val normal = findPreference<Preference>(colorKey) ?: return@forEach
            val color = parseHexOrDefault(FaceScopedPreferenceDataStore(prefs).getString(colorKey, null))
            val hex = String.format(Locale.ROOT, "#%06X", color and 0xFFFFFF)
            rows.addHomeChoice(
                    colorKey, normal.title ?: colorKey, normal.icon, hex, palette,
                    swatch = ColorHarmony.Triad(color, color, color)) { openColorPicker(colorKey) }
        }
    }

    val elements = root.findViewById<LinearLayout>(R.id.home_quick_elements)
    elements.removeAllViews()
    val shown = WatchHomeModel.SWITCHES.filter { WatchHomeModel.appliesToFace(it, appearance.baseFace) }
            .mapNotNull { control -> findPreference<TwoStatePreference>(control.key)?.let { control to it } }
    val columns = WatchHomeModel.elementColumns(shown.size)
    shown.chunked(columns).forEach { line ->
        val row = LinearLayout(requireContext())
        elements.addView(row, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        line.forEach { (control, pref) ->
            row.addHomeElement(control.key, getString(control.labelRes), pref, palette) {
                val next = !pref.isChecked
                if (pref.callChangeListener(next)) pref.isChecked = next
                refreshHomeValues()
            }
        }
        // Keeps a shorter last line under the columns above it.
        repeat(columns - line.size) {
            row.addView(View(requireContext()), LinearLayout.LayoutParams(0, 0, 1f))
        }
    }
    root.findViewById<TextView>(R.id.home_quick_screen_heading).apply {
        isVisible = shown.isNotEmpty()
        setTextColor(palette.textAccent)
    }
    root.findViewById<TextView>(R.id.home_quick_scope).apply {
        text = getString(R.string.watch_home_scope_note, activeThemeName(appearance))
        setTextColor(palette.secondary)
    }
}

/** The applied theme's name, as the caption under the preview gives it. */
private fun WatchFacePrefsFragment.activeThemeName(appearance: AppearanceContext): String =
        when (appearance) {
            is AppearanceContext.Custom ->
                WatchThemeRepository(requireContext())
                        .activeProfile(PreferenceManager.getDefaultSharedPreferences(requireContext()))
                        ?.name ?: getString(R.string.watch_theme_unknown_name)
            is AppearanceContext.BuiltIn ->
                WatchThemeRepository.displayNameForFace(requireContext(), appearance.baseFace)
        }

/** Both Home tabs use the same row, spacing and icon treatment. */
private fun LinearLayout.addHomeRow(
        key: String,
        title: CharSequence,
        icon: Drawable?,
        palette: WatchFacePrefsFragment.EditorPalette
): View {
    val row = LayoutInflater.from(context).inflate(R.layout.item_watch_area, this, false)
    row.tag = key
    row.findViewById<ImageView>(R.id.watch_area_icon).apply {
        setImageDrawable(icon?.constantState?.newDrawable(resources)?.mutate() ?: icon)
        imageTintList = ColorStateList.valueOf(palette.accent)
    }
    row.findViewById<TextView>(R.id.watch_area_title).apply {
        text = title
        setTextColor(palette.onSurface)
    }
    addView(row)
    return row
}

private fun LinearLayout.addHomeChoice(
        key: String,
        title: CharSequence,
        icon: Drawable?,
        entry: CharSequence?,
        palette: WatchFacePrefsFragment.EditorPalette,
        description: String? = null,
        fontKey: String? = null,
        swatch: ColorHarmony.Triad? = null,
        onClick: () -> Unit
) {
    val row = addHomeRow(key, title, icon, palette)
    val value = row.findViewById<TextView>(R.id.watch_area_value)
    value.setTextColor(palette.secondary)
    value.text = entry
    if (fontKey != null) value.typeface = WatchFontCatalog.previewTypefaceFor(context, fontKey)
    if (swatch != null) {
        val density = resources.displayMetrics.density
        val size = (16 * density).roundToInt()
        val disc = TreatmentSwatchDrawable(
                swatch.primary, swatch.secondary, swatch.tertiary, palette.divider, density)
        disc.setBounds(0, 0, size, size)
        value.setCompoundDrawablesRelative(disc, null, null, null)
    }
    row.findViewById<ImageView>(R.id.watch_area_chevron).imageTintList =
            ColorStateList.valueOf(palette.secondary)
    if (description != null) TooltipCompat.setTooltipText(row, description)
    row.contentDescription = listOfNotNull(title, entry, description)
            .filter { it.isNotBlank() }.joinToString(". ")
    ViewCompat.setAccessibilityDelegate(row, object : AccessibilityDelegateCompat() {
        override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
            super.onInitializeAccessibilityNodeInfo(host, info)
            info.className = Button::class.java.name
        }
    })
    row.setOnClickListener { onClick() }
}

/** One element of the screen: filled while it is shown, outlined while it is hidden. */
private fun LinearLayout.addHomeElement(
        key: String,
        label: CharSequence,
        pref: TwoStatePreference,
        palette: WatchFacePrefsFragment.EditorPalette,
        onClick: () -> Unit
) {
    val on = pref.isChecked
    val tile = LayoutInflater.from(context).inflate(R.layout.item_watch_element, this, false)
    tile.tag = key
    tile.findViewById<ImageView>(R.id.watch_element_icon).apply {
        val icon = pref.icon
        setImageDrawable(icon?.constantState?.newDrawable(resources)?.mutate() ?: icon)
        imageTintList = ColorStateList.valueOf(if (on) palette.accent else palette.secondary)
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            if (on) {
                setColor(ColorUtils.setAlphaComponent(palette.accent, 0x33))
            } else {
                setStroke((1.5f * resources.displayMetrics.density).roundToInt(), palette.divider)
            }
        }
    }
    tile.findViewById<TextView>(R.id.watch_element_label).apply {
        text = label
        setTextColor(if (on) palette.onSurface else palette.secondary)
    }
    tile.contentDescription = pref.title ?: label
    ViewCompat.setAccessibilityDelegate(tile, object : AccessibilityDelegateCompat() {
        override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
            super.onInitializeAccessibilityNodeInfo(host, info)
            info.className = Switch::class.java.name
            info.isCheckable = true
            info.isChecked = pref.isChecked
        }
    })
    tile.setOnClickListener { onClick() }
    addView(tile)
}

/** The seven areas show a representative setting. Long press still gives the full description. */
internal fun WatchFacePrefsFragment.bindHomeAreas(root: View) {
    root.setTag(R.id.tag_handles_accent_locally, true)
    val palette = editorPalette()
    val host = parentFragment as? WatchFaceFragment
    val container = root.findViewById<LinearLayout>(R.id.home_areas_groups)
    container.removeAllViews()

    val rows = root.findViewById<LinearLayout>(R.id.home_area_rows)
    rows.removeAllViews()
    WatchFaceFragment.SECTIONS.forEach { area ->
        val picker = WatchHomeModel.areaPickers[area.key]?.let { findPreference<ListPreference>(it) }
        // A custom theme has its own name in the caption, but an underlying player layout.
        val entry = if (area.key == WatchFacePrefsFragment.SECTION_STYLE) {
            val prefs = PreferenceManager.getDefaultSharedPreferences(requireContext())
            WatchThemeRepository.displayNameForFace(requireContext(), ThemeAppearance.resolve(prefs).baseFace)
        } else picker?.entry
        rows.addHomeChoice(
                area.key, getString(area.title), ContextCompat.getDrawable(requireContext(), area.icon),
                entry, palette, description = getString(area.description),
                fontKey = picker?.value?.takeIf { area.key == WatchFacePrefsFragment.SECTION_TYPOGRAPHY },
                swatch = if (area.key == WatchFacePrefsFragment.SECTION_COLORS) {
                    host?.currentThemePalette()
                } else null) { host?.openArea(area.key) }
    }

    // The reset names itself, so its card has no heading - the arrangement the Mini buttons page
    // uses for its gestures row. It runs the preference's own listener, confirmation included.
    val reset = findPreference<Preference>(RESET_APPEARANCE_KEY) ?: return
    val resetRows = inflateEditorGroupCard(container, null, palette)
    val resetRow = EditorSettingRow.inflate(resetRows, editorRowColors(palette)).bindLink(
            key = RESET_APPEARANCE_KEY,
            titleText = reset.title ?: "",
            descriptionText = reset.summary,
            onClick = { reset.onPreferenceClickListener?.onPreferenceClick(reset) })
    resetRows.addView(resetRow.view)
}
