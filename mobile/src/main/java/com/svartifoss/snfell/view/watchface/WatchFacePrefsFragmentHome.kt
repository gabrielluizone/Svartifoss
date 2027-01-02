package com.svartifoss.snfell.view.watchface

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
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
import androidx.core.view.doOnNextLayout
import androidx.core.view.updatePadding
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceManager
import androidx.preference.TwoStatePreference
import androidx.recyclerview.widget.RecyclerView
import com.svartifoss.snfell.R
import com.svartifoss.snfell.view.RowBlocks
import com.svartifoss.snfell.view.settings.PhoneTheme
import com.svartifoss.snfell.common.AppearanceContext
import com.svartifoss.snfell.common.ColorHarmony
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.view.settings.FaceScopedPreferenceDataStore
import com.svartifoss.snfell.view.settings.TreatmentSwatchDrawable
import com.svartifoss.snfell.view.settings.WatchFontCatalog
import com.svartifoss.snfell.view.settings.parseHexOrDefault
import com.svartifoss.snfell.view.watchface.home.HomeSwitch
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
    root.findViewById<TextView>(R.id.home_themes_manage_label).setTextColor(palette.textAccent)
    root.findViewById<View>(R.id.home_themes_manage).apply {
        ViewCompat.setAccessibilityDelegate(this, buttonForScreenReaders)
        setOnClickListener { host?.openThemeLibrary() }
    }
    host?.showLooksIn(
            root.findViewById<RecyclerView>(R.id.home_themes_list),
            accent = palette.textAccent,
            surface = palette.surface,
            background = PhoneTheme.background(requireContext()))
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

    RowBlocks.group(rows)

    val elements = root.findViewById<LinearLayout>(R.id.home_quick_elements)
    elements.removeAllViews()
    WatchHomeModel.switchesFor(appearance.baseFace)
            .mapNotNull { control -> findPreference<Preference>(control.key)?.let { control to it } }
            .chunked(WatchHomeModel.ELEMENT_COLUMNS)
            .forEach { line ->
                val row = LinearLayout(requireContext())
                elements.addView(row, LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
                line.forEach { (control, pref) ->
                    row.addHomeElement(control, pref, palette) {
                        toggleHomeElement(control, pref, appearance.baseFace)
                        refreshHomeValues()
                    }
                }
            }
    if (elements.width > 0) fitHomeElements(elements)
    else elements.doOnNextLayout { it.post { fitHomeElements(elements) } }
    root.findViewById<TextView>(R.id.home_quick_screen_heading).setTextColor(palette.textAccent)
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
        // On a disc in the second design, which has a colour of its own for what is on it.
        if (!PhoneTheme.isExpressive(context)) imageTintList = ColorStateList.valueOf(palette.accent)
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
    // The disc leaves too little room for two things in large letters beside each other.
    if (PhoneTheme.isExpressive(context) && resources.configuration.fontScale >= 1.3f) {
        putBelow(row.findViewById(R.id.watch_area_title), value)
    }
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
    ViewCompat.setAccessibilityDelegate(row, buttonForScreenReaders)
    row.setOnClickListener { onClick() }
}

/** [value] under [title], where the row has the one beside the other. */
private fun putBelow(title: TextView, value: TextView) {
    val beside = value.parent as ViewGroup
    val row = beside.parent as LinearLayout
    val column = LinearLayout(row.context).apply { orientation = LinearLayout.VERTICAL }
    val place = title.layoutParams
    row.addView(column, row.indexOfChild(title), place)
    row.removeView(title)
    row.removeView(beside)
    beside.removeView(value)
    column.addView(title, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
    column.addView(value, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
    value.gravity = Gravity.START or Gravity.CENTER_VERTICAL
    value.updatePadding(bottom = title.paddingBottom)
    title.updatePadding(bottom = 0)
}

private val buttonForScreenReaders = object : AccessibilityDelegateCompat() {
    override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
        super.onInitializeAccessibilityNodeInfo(host, info)
        info.className = Button::class.java.name
    }
}

private fun isShown(control: HomeSwitch, pref: Preference): Boolean = when (pref) {
    is TwoStatePreference -> pref.isChecked
    is ListPreference -> pref.value != control.hiddenValue
    else -> false
}

/** Shows or hides [control] through its own preference, so its validation, storage and preview
 *  listener run. An element shown only at times returns to the choice it was hidden from. */
private fun WatchFacePrefsFragment.toggleHomeElement(control: HomeSwitch, pref: Preference, face: String) {
    val show = !isShown(control, pref)
    if (pref is TwoStatePreference) {
        if (pref.callChangeListener(show)) pref.isChecked = show
    } else if (pref is ListPreference) {
        val memory = "${control.key}@$face"
        val next = if (show) hiddenElementChoices.remove(memory) ?: control.shownValue else {
            pref.value?.let { hiddenElementChoices[memory] = it }
            control.hiddenValue
        }
        if (next != null && pref.callChangeListener(next)) pref.value = next
    }
}

/** Gives all names one size, the largest at which the longest still fits its block. */
private fun fitHomeElements(elements: LinearLayout) {
    val rows = (0 until elements.childCount).map { elements.getChildAt(it) as LinearLayout }
    val blocks = rows.flatMap { row -> (0 until row.childCount).map(row::getChildAt) }
    if (blocks.isEmpty() || elements.width == 0) return
    val density = elements.resources.displayMetrics.density
    // Around a name: the block's margins and padding.
    val room = elements.width / WatchHomeModel.ELEMENT_COLUMNS - 28 * density
    val labels = blocks.map { it.findViewById<TextView>(R.id.watch_element_label) }
    val widest = labels.maxOf { it.paint.measureText(it.text.toString()) }
    if (widest <= room) return
    val size = labels.first().textSize * (room / widest).coerceAtLeast(0.72f)
    labels.forEach { it.setTextSize(TypedValue.COMPLEX_UNIT_PX, size) }
}

/** One element of the screen, with its dot lit while it is shown. */
private fun LinearLayout.addHomeElement(
        control: HomeSwitch,
        pref: Preference,
        palette: WatchFacePrefsFragment.EditorPalette,
        onClick: () -> Unit
) {
    val on = isShown(control, pref)
    val density = resources.displayMetrics.density
    val block = LayoutInflater.from(context).inflate(R.layout.item_watch_element, this, false)
    block.tag = control.key
    val expressive = PhoneTheme.isExpressive(context)
    val fill = GradientDrawable().apply {
        cornerRadius = resources.getDimension(R.dimen.home_element_corner)
        setColor(when {
            expressive -> ContextCompat.getColor(context, if (on) R.color.svtfs_tonal else R.color.svtfs_row_block)
            on -> ColorUtils.setAlphaComponent(palette.accent, 0x22)
            else -> ColorUtils.setAlphaComponent(palette.onSurface, 0x0D)
        })
    }
    val mask = GradientDrawable().apply {
        cornerRadius = resources.getDimension(R.dimen.home_element_corner)
        setColor(Color.WHITE)
    }
    block.background = RippleDrawable(
            ColorStateList.valueOf(ContextCompat.getColor(context, R.color.svtfs_ripple)), fill, mask)
    block.findViewById<ImageView>(R.id.watch_element_icon).apply {
        val icon = control.iconRes?.let { ContextCompat.getDrawable(context, it) } ?: pref.icon
        setImageDrawable(icon?.constantState?.newDrawable(resources)?.mutate() ?: icon)
        imageTintList = ColorStateList.valueOf(if (on) palette.accent else palette.secondary)
    }
    block.findViewById<View>(R.id.watch_element_dot).background = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(if (on) palette.accent else ColorUtils.setAlphaComponent(palette.onSurface, 0x33))
    }
    block.findViewById<TextView>(R.id.watch_element_label).apply {
        setText(control.labelRes)
        setTextColor(if (on) palette.onSurface else palette.secondary)
    }
    block.contentDescription = pref.title ?: context.getString(control.labelRes)
    ViewCompat.setAccessibilityDelegate(block, object : AccessibilityDelegateCompat() {
        override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
            super.onInitializeAccessibilityNodeInfo(host, info)
            info.className = Switch::class.java.name
            info.isCheckable = true
            info.isChecked = isShown(control, pref)
        }
    })
    block.setOnClickListener { onClick() }
    addView(block)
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
    RowBlocks.group(rows)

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
