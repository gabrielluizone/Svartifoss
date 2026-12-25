package com.svartifoss.snfell.view.settings

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.preference.ListPreference
import androidx.preference.PreferenceDialogFragmentCompat
import com.google.android.material.tabs.TabLayout
import com.matejdro.wearutils.preferences.compat.PreferenceWithDialog
import com.svartifoss.snfell.BuildConfig
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.AppIconStyle
import com.svartifoss.snfell.common.LauncherIconController
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.view.LyraAccent

/**
 * The "Launcher icon" picker: one settings row whose dialog has a tab for the phone and one for the
 * watch, each showing its choices as the icon they produce on that device. The row's own value is
 * the phone's; the watch's is stored beside it. The pictures come from [AppIconPreviews], which only
 * references the pictures packaged in the current flavor, so this class has no Play-only reference.
 *
 * Selecting a row commits immediately; the dialog stays open for the other device. The phone's
 * value goes through [callChangeListener] first and is then persisted; this picker applies the
 * alias on the phone itself, and `WatchPreferenceSyncCoordinator` pushes the value to the watch,
 * which applies its own.
 */
class AppIconStylePreference @JvmOverloads constructor(
        context: Context,
        attrs: AttributeSet? = null
) : ListPreference(context, attrs), PreferenceWithDialog {

    // Keep a Play selection in storage across a flavor change. Its visible fallback on GitHub
    // must agree with the applied alias, including the checkmark and the list summary.
    override fun findIndexOfValue(value: String?): Int = super.findIndexOfValue(
            AppIconStyle.forBuild(value, BuildConfig.FLAVOR == "play").preferenceValue)

    private fun storedWatchStyle() = AppIconStyle.forWatch(
            sharedPreferences?.getString(MiscPreferences.WEAR_APP_ICON_STYLE.key, null),
            sharedPreferences?.getString(MiscPreferences.APP_ICON_STYLE.key,
                    MiscPreferences.APP_ICON_STYLE.defaultValue),
            play = BuildConfig.FLAVOR == "play")

    private fun watchIndex() = super.findIndexOfValue(storedWatchStyle().preferenceValue)

    override fun getSummary(): CharSequence {
        val names = entries ?: return ""
        val phone = names.getOrNull(findIndexOfValue(value)) ?: ""
        val watch = names.getOrNull(watchIndex()) ?: ""
        return context.getString(R.string.update_device_phone) + ": " + phone + "\n" +
                context.getString(R.string.update_device_watch) + ": " + watch
    }

    /** The watch's icon travels to it through the preference sync, which also applies it there. */
    fun applyWatchChoice(value: String) {
        if (entryValues.none { it.toString() == value }) return
        sharedPreferences?.edit()?.putString(MiscPreferences.WEAR_APP_ICON_STYLE.key, value)?.apply()
        notifyChanged()
    }

    /** Commits a chosen value through the change listener, as a stock ListPreference would. */
    fun applyChoice(value: String) {
        if (value == this.value || entryValues.none { it.toString() == value }) return
        if (callChangeListener(value)) {
            // A watch without a choice of its own follows the phone. Pin what it shows now, so
            // that changing the phone's icon leaves it alone.
            val preferences = sharedPreferences
            if (preferences != null &&
                    preferences.getString(MiscPreferences.WEAR_APP_ICON_STYLE.key, null).isNullOrEmpty()) {
                preferences.edit()
                        .putString(MiscPreferences.WEAR_APP_ICON_STYLE.key, storedWatchStyle().preferenceValue)
                        .apply()
            }
            this.value = value
            // WatchPreferenceSyncCoordinator applies the alias on every change of this key, but it
            // stops itself on a phone with no Wearable API, and whoever picks an icon should see
            // it change either way. Applying twice is harmless: the second call finds every alias
            // already in its state and changes nothing.
            LauncherIconController.apply(context, value, play = BuildConfig.FLAVOR == "play")
        }
    }

    override fun createDialog(key: String): PreferenceDialogFragmentCompat =
            AppIconStylePreferenceDialog.create(key)

    class AppIconStylePreferenceDialog : PreferenceDialogFragmentCompat() {
        companion object {
            fun create(key: String) = AppIconStylePreferenceDialog().apply {
                arguments = Bundle(1).apply { putString(ARG_KEY, key) }
            }
        }

        override fun onPrepareDialogBuilder(builder: AlertDialog.Builder) {
            val pref = preference as AppIconStylePreference
            val entries = pref.entries ?: emptyArray()
            val values = pref.entryValues ?: emptyArray()
            var forWatch = false
            var selectedIndex = pref.findIndexOfValue(pref.value)
            val accent = LyraAccent.contrastSafe(requireContext(), LyraAccent.resolve(requireContext()))
            val onSurface = ContextCompat.getColor(requireContext(), R.color.lyra_on_surface)

            val adapter = object : BaseAdapter() {
                override fun getCount() = entries.size
                override fun getItem(position: Int): Any = entries[position]
                override fun getItemId(position: Int) = position.toLong()

                override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                    val row = convertView ?: LayoutInflater.from(parent.context)
                            .inflate(R.layout.item_icon_style_choice, parent, false)
                    val title = row.findViewById<TextView>(R.id.choice_title)
                    val check = row.findViewById<ImageView>(R.id.choice_check)
                    val phone = row.findViewById<ImageView>(R.id.preview_phone)
                    val watch = row.findViewById<ImageView>(R.id.preview_watch)

                    title.text = entries[position]

                    // Resolved by value, not by position: the entries array is translated and the
                    // values are the protocol identifiers the enum already owns.
                    val style = AppIconStyle.forBuild(values.getOrNull(position)?.toString(),
                            play = BuildConfig.FLAVOR == "play")
                    bindPreview(phone, if (forWatch) null else AppIconPreviews.phone(parent.context, style))
                    bindPreview(watch, if (forWatch) AppIconPreviews.watch(parent.context, style) else null)

                    val selected = position == selectedIndex
                    check.visibility = if (selected) View.VISIBLE else View.INVISIBLE
                    check.imageTintList = ColorStateList.valueOf(accent)
                    title.setTextColor(if (selected) accent else onSurface)

                    // The pictures are decorative: the name says everything TalkBack needs.
                    row.contentDescription = entries[position]
                    return row
                }
            }

            val view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_icon_style, null)
            val list = view.findViewById<ListView>(R.id.icon_choices)
            list.adapter = adapter
            list.setOnItemClickListener { _, _, which, _ ->
                val value = values[which].toString()
                if (forWatch) pref.applyWatchChoice(value) else pref.applyChoice(value)
                selectedIndex = which
                adapter.notifyDataSetChanged()
            }

            val tabs = view.findViewById<TabLayout>(R.id.icon_devices)
            tabs.setSelectedTabIndicatorColor(accent)
            tabs.setTabTextColors(
                    ContextCompat.getColor(requireContext(), R.color.lyra_text_secondary), accent)
            tabs.addTab(tabs.newTab().setText(R.string.update_device_phone))
            tabs.addTab(tabs.newTab().setText(R.string.update_device_watch))
            tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
                override fun onTabSelected(tab: TabLayout.Tab) {
                    forWatch = tab.position == 1
                    selectedIndex = if (forWatch) pref.watchIndex()
                            else pref.findIndexOfValue(pref.value)
                    adapter.notifyDataSetChanged()
                }

                override fun onTabUnselected(tab: TabLayout.Tab) = Unit

                override fun onTabReselected(tab: TabLayout.Tab) = Unit
            })

            builder.setView(view)
            builder.setPositiveButton(android.R.string.ok, null)
            builder.setNegativeButton(null, null)
        }

        /** A build with nothing to preview gets no empty boxes, just the name. */
        private fun bindPreview(view: ImageView, preview: Drawable?) {
            view.setImageDrawable(preview)
            view.visibility = if (preview == null) View.GONE else View.VISIBLE
        }

        override fun onDialogClosed(positiveResult: Boolean) {
            // Rows commit on click via applyChoice; nothing to do when the dialog is dismissed.
        }
    }
}
