package com.svartifoss.snfell.view.settings

import android.content.Context
import android.content.res.ColorStateList
import android.os.Bundle
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.preference.ListPreference
import androidx.preference.PreferenceDialogFragmentCompat
import com.matejdro.wearutils.preferences.compat.PreferenceWithDialog
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.DeviceLocalAppearance
import com.svartifoss.snfell.view.SvtfsAccent

/**
 * A [ListPreference] whose modal dialog is a plain, single-line radio list (name only, current
 * choice marked with an accent check) - matching every other selector on the Watch tab (a tinted
 * single-choice dialog) instead of the one-off inline card list it replaced. Per-entry
 * [descriptions] still exist, but only surface in the row's own settings-screen summary
 * ("Name · description") and TalkBack's announcement of each dialog row - the dialog itself stays
 * short and scannable instead of forcing each option onto two or three lines.
 *
 * Selecting a row commits immediately, routing through [callChangeListener] before persisting so
 * WatchFacePrefsFragment's candidate-value preview hook still fires - exactly like every other
 * ListPreference on the screen.
 */
class DescribedListPreference @JvmOverloads constructor(
        context: Context,
        attrs: AttributeSet? = null
) : ListPreference(context, attrs), PreferenceWithDialog {

    /** Per-entry descriptions, parallel to [getEntries] / [getEntryValues]. May be shorter. */
    private val entryDescriptions: Lazy<List<CharSequence>>
    val descriptions: List<CharSequence> get() = entryDescriptions.value

    /**
     * Whether each dialog row renders its own label in the typeface its *value* names (see
     * [WatchFontCatalog]). Only meaningful for the font picker, where a list of names set in one
     * uniform UI font tells the user nothing about what they are choosing.
     */
    val previewTypeface: Boolean
    internal var addFont: (() -> Unit)? = null
    internal var removeFont: ((String, String, () -> Unit) -> Unit)? = null

    init {
        val typed = context.obtainStyledAttributes(attrs, R.styleable.DescribedListPreference)
        val descriptionsRes = typed.getResourceId(R.styleable.DescribedListPreference_descriptions, 0)
        entryDescriptions = lazy(LazyThreadSafetyMode.NONE) {
            if (descriptionsRes != 0) context.resources.getTextArray(descriptionsRes).asList()
            else emptyList()
        }
        previewTypeface = typed.getBoolean(
                R.styleable.DescribedListPreference_previewTypeface, false)
        typed.recycle()

        summaryProvider = SummaryProvider<DescribedListPreference> { pref ->
            val index = pref.findIndexOfValue(pref.value)
            val name = pref.entry ?: pref.entries?.firstOrNull() ?: ""
            val description = if (pref.previewTypeface) null else descriptions.getOrNull(index)
            if (description.isNullOrBlank()) {
                name
            } else {
                context.getString(R.string.described_list_selected_summary, name, description)
            }
        }
    }

    /**
     * Renders the collapsed row's own summary in the selected font too, so the Typography screen
     * shows what is currently in force without opening the dialog at all.
     */
    override fun onBindViewHolder(holder: androidx.preference.PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        if (!previewTypeface) return
        (holder.findViewById(android.R.id.summary) as? TextView)?.typeface =
                WatchFontCatalog.previewTypefaceFor(context, value)
    }

    /** Commits a chosen value through the change listener so the preview hook runs before persist. */
    fun applyChoice(value: String) {
        if (value == this.value) return
        if (callChangeListener(value)) {
            this.value = value
        }
    }

    override fun createDialog(key: String): PreferenceDialogFragmentCompat =
            DescribedListPreferenceDialog.create(key)

    class DescribedListPreferenceDialog : PreferenceDialogFragmentCompat() {
        companion object {
            /** [text] in lower case and without accents, so "Ensō" is found by "enso". */
            internal fun fold(text: CharSequence): String =
                    java.text.Normalizer.normalize(text.toString().trim().lowercase(), java.text.Normalizer.Form.NFD)
                            .replace(Regex("\\p{Mn}+"), "")

            fun create(key: String) = DescribedListPreferenceDialog().apply {
                arguments = Bundle(1).apply { putString(ARG_KEY, key) }
            }
        }

        override fun onPrepareDialogBuilder(builder: AlertDialog.Builder) {
            val pref = preference as DescribedListPreference
            val entries = pref.entries ?: emptyArray()
            val values = pref.entryValues ?: emptyArray()
            val selectedIndex = pref.findIndexOfValue(pref.value)
            val accent = SvtfsAccent.contrastSafe(requireContext(), SvtfsAccent.resolve(requireContext()))
            val onSurface = ContextCompat.getColor(requireContext(), R.color.svtfs_on_surface)

            val removed = mutableSetOf<Int>()
            var shown = entries.indices.toList()
            var hasImports = pref.previewTypeface && values.any { DeviceLocalAppearance.isUserFont(it.toString()) }
            fun group(index: Int): Int? {
                if (!hasImports || index < 0) return null
                val key = values[index].toString()
                return when {
                    key == "follow" || (pref.key == PhoneTypeface.KEY &&
                            (key == PhoneTypeface.SYSTEM || key == PhoneTypeface.DEFAULT)) -> null
                    DeviceLocalAppearance.isUserFont(key) -> R.string.font_group_imported
                    else -> R.string.font_group_included
                }
            }
            val adapter = object : BaseAdapter() {
                override fun getCount() = shown.size
                override fun getItem(row: Int): Any = entries[shown[row]]
                override fun getItemId(row: Int) = shown[row].toLong()

                override fun getView(row: Int, convertView: View?, parent: ViewGroup): View {
                    val position = shown[row]
                    val previous = shown.getOrNull(row - 1) ?: -1
                    val layout = if (pref.previewTypeface) R.layout.item_font_choice else R.layout.item_described_choice
                    val row = convertView ?: LayoutInflater.from(parent.context).inflate(layout, parent, false)
                    val title = row.findViewById<TextView>(R.id.choice_title)
                    val check = row.findViewById<ImageView>(R.id.choice_check)

                    title.text = entries[position]
                    if (pref.previewTypeface) {
                        // Each row shows its own font, resolved per row and deliberately not kept:
                        // the catalog has over a hundred bundled fonts, and the rows' own loader
                        // lets the ones scrolled past be freed - see listRowTypefaceFor.
                        val key = values[position].toString()
                        title.typeface = WatchFontCatalog.listRowTypefaceFor(parent.context, key)
                        val section = group(position)
                        row.findViewById<TextView>(R.id.font_group).apply {
                            visibility = if (section != null && section != group(previous)) View.VISIBLE else View.GONE
                            if (section != null) setText(section)
                            setTextColor(accent)
                        }
                        val remove = row.findViewById<ImageButton>(R.id.font_remove)
                        remove.visibility = if (pref.removeFont != null && DeviceLocalAppearance.isUserFont(key))
                            View.VISIBLE else View.GONE
                        remove.imageTintList = ColorStateList.valueOf(onSurface)
                        remove.contentDescription = getString(R.string.user_font_remove_named, entries[position])
                        remove.setOnClickListener {
                            pref.removeFont?.invoke(key, entries[position].toString()) {
                                removed.add(position)
                                hasImports = pref.entryValues.orEmpty().any { DeviceLocalAppearance.isUserFont(it.toString()) }
                                shown = shown - position
                                notifyDataSetChanged()
                            }
                        }
                    }

                    val selected = if (pref.previewTypeface) values[position].toString() == pref.value
                            else position == selectedIndex
                    check.visibility = if (selected) View.VISIBLE else View.INVISIBLE
                    check.imageTintList = ColorStateList.valueOf(accent)
                    title.setTextColor(if (selected) accent else onSurface)
                    // The description isn't shown in the dialog (kept short and scannable, like
                    // every other picker) but is still worth announcing to TalkBack here.
                    val desc = if (pref.previewTypeface) null else pref.descriptions.getOrNull(position)
                    row.contentDescription = if (pref.previewTypeface) {
                        null // Keep the separate remove button accessible.
                    } else if (desc.isNullOrBlank()) {
                        entries[position]
                    } else {
                        "${entries[position]}. $desc"
                    }
                    return row
                }
            }

            if (pref.previewTypeface) {
                val heading = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_font_title, null)
                heading.findViewById<TextView>(R.id.font_dialog_title).text = pref.dialogTitle
                heading.findViewById<ImageButton>(R.id.font_add).apply {
                    visibility = if (pref.addFont == null) View.GONE else View.VISIBLE
                    imageTintList = ColorStateList.valueOf(accent)
                    setOnClickListener {
                        pref.addFont?.invoke()
                        dismiss()
                    }
                }
                builder.setCustomTitle(heading)
                // A font list runs past a hundred and fifty names, so it can be searched by name.
                // With a library, open at the top so the imported group is immediately visible.
                val start = if (hasImports || pref.key == PhoneTypeface.KEY) 0 else selectedIndex
                builder.setView(searchableList(pref, entries, values, adapter, start, accent) { filtered ->
                    shown = filtered.filterNot { it in removed }
                    adapter.notifyDataSetChanged()
                })
            } else {
                builder.setSingleChoiceItems(adapter, selectedIndex) { dialog, which ->
                    pref.applyChoice(values[shown[which]].toString())
                    dialog.dismiss()
                }
            }
            // Selecting a row commits and closes; only Cancel remains, like a stock ListPreference.
            builder.setPositiveButton(null, null)
        }

        /**
         * A search field over the list. A row commits and closes as in the plain list; the field
         * matches any part of a name, without regard to case or accents.
         */
        private fun searchableList(
                pref: DescribedListPreference,
                entries: Array<CharSequence>,
                values: Array<CharSequence>,
                adapter: BaseAdapter,
                selectedIndex: Int,
                accent: Int,
                show: (List<Int>) -> Unit
        ): View {
            val context = requireContext()
            val density = context.resources.displayMetrics.density
            val search = EditText(context).apply {
                PhoneTypeface.applyTo(this)
                hint = context.getString(R.string.font_search_hint)
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                isSingleLine = true
                setTextColor(ContextCompat.getColor(context, R.color.svtfs_on_surface))
                SvtfsAccent.applyToEditText(this, accent)
            }
            val list = ListView(context).apply {
                this.adapter = adapter
                divider = null
                setOnItemClickListener { _, _, _, id ->
                    pref.applyChoice(values[id.toInt()].toString())
                    dialog?.dismiss()
                }
            }
            val names = entries.map { fold(it) }
            search.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(text: Editable?) {
                    val wanted = fold(text ?: "")
                    show(if (wanted.isEmpty()) entries.indices.toList()
                            else names.indices.filter { names[it].contains(wanted) })
                    list.setSelection(0)
                }
            })
            if (selectedIndex >= 0) list.setSelection(selectedIndex)
            return LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                val side = (20 * density).toInt()
                addView(search, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(side, side / 2, side, 0) })
                addView(list, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        (420 * density).toInt()))
            }
        }

        override fun onDialogClosed(positiveResult: Boolean) {
            // Rows commit on click via applyChoice; nothing to do when the dialog is dismissed.
        }
    }
}
