package com.svartifoss.snfell.view.settings

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.AttributeSet
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.FrameLayout
import android.widget.GridView
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.preference.ListPreference
import androidx.preference.PreferenceDialogFragmentCompat
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayout
import com.matejdro.wearutils.preferences.compat.PreferenceWithDialog
import com.svartifoss.snfell.BuildConfig
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.AppIconStyle
import com.svartifoss.snfell.common.LauncherIcon
import com.svartifoss.snfell.common.LauncherIconController
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.view.LyraAccent
import com.svartifoss.snfell.view.attachPagerTabs
import com.svartifoss.snfell.view.roundCover

/**
 * The "Launcher icon" picker: one settings row whose dialog has a tab for the phone and one for the
 * watch, each showing its choices as the icon they produce on that device. The row's own value is
 * the phone's; the watch's is stored beside it. The pictures come from [AppIconPreviews], which only
 * references the pictures packaged in the current flavor, so this class has no Play-only reference.
 *
 * Nothing is stored until OK, since changing the phone's icon can close the app. The phone's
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
            LauncherIcon.forBuild(value, BuildConfig.FLAVOR == "play").style.preferenceValue)

    private fun storedWatchStyle() = LauncherIcon.forWatch(
            sharedPreferences?.getString(MiscPreferences.WEAR_APP_ICON_STYLE.key, null),
            sharedPreferences?.getString(MiscPreferences.APP_ICON_STYLE.key,
                    MiscPreferences.APP_ICON_STYLE.defaultValue),
            play = BuildConfig.FLAVOR == "play")

    private fun watchIndex() = super.findIndexOfValue(storedWatchStyle().style.preferenceValue)

    private fun isChoice(value: String) =
            LauncherIcon.available(BuildConfig.FLAVOR == "play").any { it.preferenceValue == value }

    override fun getSummary(): CharSequence {
        val names = entries ?: return ""
        val phone = names.getOrNull(findIndexOfValue(value)) ?: ""
        val watch = names.getOrNull(watchIndex()) ?: ""
        return context.getString(R.string.update_device_phone) + ": " + phone + "\n" +
                context.getString(R.string.update_device_watch) + ": " + watch
    }

    /** The watch's icon travels to it through the preference sync, which also applies it there. */
    fun applyWatchChoice(value: String) {
        if (!isChoice(value)) return
        sharedPreferences?.edit()?.putString(MiscPreferences.WEAR_APP_ICON_STYLE.key, value)?.apply()
        notifyChanged()
    }

    /** Commits a chosen value through the change listener, as a stock ListPreference would. */
    fun applyChoice(value: String) {
        if (value == this.value || !isChoice(value)) return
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

        private var phoneDraft: LauncherIcon? = null
        private var watchDraft: LauncherIcon? = null

        override fun onPrepareDialogBuilder(builder: AlertDialog.Builder) {
            val pref = preference as AppIconStylePreference
            val context = requireContext()
            val play = BuildConfig.FLAVOR == "play"
            val accent = LyraAccent.contrastSafe(context, LyraAccent.resolve(context))
            val density = resources.displayMetrics.density
            fun dp(value: Int) = (value * density).toInt()
            val icons = LauncherIcon.available(play)
            // Nothing is applied until OK: changing the phone's icon can close the app.
            phoneDraft = LauncherIcon.forBuild(pref.value, play)
            watchDraft = pref.storedWatchStyle()

            /** The phone's pictures serve both tabs: a watch's own look is the phone's other one. */
            fun picture(icon: LauncherIcon, forWatch: Boolean): Drawable? {
                val preview = if (icon.other != forWatch && LauncherIcon.hasOtherLook(icon.style)) {
                    AppIconPreviews.watch(context, icon.style)
                } else AppIconPreviews.phone(context, icon.style)
                // Drawn at the size the previews' insets are written for, then cut to a true circle.
                return preview?.let {
                    roundCover(resources, BitmapDrawable(resources, it.toBitmap(dp(44), dp(44))))
                }
            }

            fun name(icon: LauncherIcon): CharSequence = pref.entries.getOrNull(
                    pref.entryValues.indexOfFirst { it.toString() == icon.style.preferenceValue }) ?: ""

            fun page(forWatch: Boolean): View {
                val view = LayoutInflater.from(context).inflate(R.layout.page_icon_choices, null)
                view.layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                val caption = view.findViewById<TextView>(R.id.icon_name)
                val grid = view.findViewById<GridView>(R.id.icon_grid)
                val pictures = icons.map { picture(it, forWatch) }
                fun selected() = if (forWatch) watchDraft else phoneDraft
                val adapter = object : BaseAdapter() {
                    override fun getCount() = icons.size
                    override fun getItem(position: Int): Any = icons[position]
                    override fun getItemId(position: Int) = position.toLong()

                    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                        val cell = convertView as? FrameLayout ?: FrameLayout(context).apply {
                            minimumHeight = dp(68)
                            addView(ImageView(context).apply { setPadding(dp(6), dp(6), dp(6), dp(6)) },
                                    FrameLayout.LayoutParams(dp(60), dp(60), Gravity.CENTER))
                        }
                        val icon = icons[position]
                        val image = cell.getChildAt(0) as ImageView
                        image.setImageDrawable(pictures[position])
                        image.background = if (icon == selected()) ring(accent) else null
                        image.contentDescription = name(icon)
                        image.isSelected = icon == selected()
                        return cell
                    }
                }
                grid.adapter = adapter
                caption.text = selected()?.let { name(it) }
                grid.setOnItemClickListener { _, _, position, _ ->
                    if (forWatch) watchDraft = icons[position] else phoneDraft = icons[position]
                    caption.text = name(icons[position])
                    adapter.notifyDataSetChanged()
                }
                return view
            }

            val view = LayoutInflater.from(context).inflate(R.layout.dialog_icon_style, null)
            val pager = view.findViewById<ViewPager2>(R.id.icon_pager)
            pager.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
                override fun getItemCount() = 2

                override fun getItemViewType(position: Int) = position

                override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
                        object : RecyclerView.ViewHolder(page(forWatch = viewType == 1)) {}

                override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) = Unit
            }
            // A pager cannot wrap its pages, so it is given the height of the grid, within the screen.
            val rows = (icons.size + 3) / 4
            pager.layoutParams = pager.layoutParams.apply {
                height = minOf(dp(56 + rows * 68), (resources.displayMetrics.heightPixels * .55f).toInt())
            }

            val tabs = view.findViewById<TabLayout>(R.id.icon_devices)
            tabs.setSelectedTabIndicatorColor(accent)
            tabs.setTabTextColors(ContextCompat.getColor(context, R.color.lyra_text_secondary), accent)
            attachPagerTabs(tabs, pager) { tab, position ->
                tab.setText(if (position == 0) R.string.update_device_phone else R.string.update_device_watch)
            }

            builder.setView(view)
            builder.setPositiveButton(android.R.string.ok, this)
            builder.setNegativeButton(android.R.string.cancel, this)
        }

        private fun ring(colour: Int) = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setStroke((2 * resources.displayMetrics.density).toInt(), colour)
        }

        override fun onDialogClosed(positiveResult: Boolean) {
            if (!positiveResult) return
            val pref = preference as AppIconStylePreference
            // The watch first: the phone's change may take the app down with it.
            watchDraft?.takeIf { it != pref.storedWatchStyle() }
                    ?.let { pref.applyWatchChoice(it.preferenceValue) }
            phoneDraft?.takeIf { it != LauncherIcon.forBuild(pref.value, BuildConfig.FLAVOR == "play") }
                    ?.let { pref.applyChoice(it.preferenceValue) }
        }
    }
}
