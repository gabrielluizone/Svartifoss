package com.svartifoss.snfell.view.settings

import android.content.Context
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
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

        override fun onPrepareDialogBuilder(builder: AlertDialog.Builder) {
            val pref = preference as AppIconStylePreference
            val context = requireContext()
            val play = BuildConfig.FLAVOR == "play"
            val accent = LyraAccent.contrastSafe(context, LyraAccent.resolve(context))
            // One row per style; the two KitKat badges share one.
            val rows = AppIconStyle.available(play).filter { it != AppIconStyle.CHOCOLATE }.map { style ->
                val tiles = if (style == AppIconStyle.KITKAT) {
                    listOf(LauncherIcon(style), LauncherIcon(AppIconStyle.CHOCOLATE))
                } else listOf(LauncherIcon(style), LauncherIcon(style, true))
                style to tiles
            }
            val pages = mutableListOf<LinearLayout>()

            /** The phone's pictures serve both tabs: a watch's own look is the phone's other one. */
            fun picture(icon: LauncherIcon, forWatch: Boolean): Drawable? =
                    if (icon.other != forWatch && LauncherIcon.hasOtherLook(icon.style)) {
                        AppIconPreviews.watch(context, icon.style)
                    } else AppIconPreviews.phone(context, icon.style)

            fun fill(page: LinearLayout, forWatch: Boolean) {
                page.removeAllViews()
                val selected = if (forWatch) pref.storedWatchStyle()
                        else LauncherIcon.forBuild(pref.value, play)
                for ((style, tiles) in rows) {
                    val row = LayoutInflater.from(context)
                            .inflate(R.layout.item_icon_style_choice, page, false)
                    val name = pref.entries.getOrNull(pref.entryValues.indexOfFirst {
                        it.toString() == style.preferenceValue
                    }) ?: ""
                    val title = row.findViewById<TextView>(R.id.choice_title)
                    title.text = name
                    if (selected in tiles) title.setTextColor(accent)
                    listOf(R.id.tile_first, R.id.tile_second).zip(tiles).forEach { (id, icon) ->
                        val tile = row.findViewById<ImageView>(id)
                        tile.setImageDrawable(picture(icon, forWatch))
                        tile.clipToOutline = true
                        tile.contentDescription = "$name ${tiles.indexOf(icon) + 1}"
                        tile.isSelected = icon == selected
                        val ring = tile.parent as View
                        ring.background = if (icon == selected) ring(accent) else null
                        tile.setOnClickListener {
                            if (forWatch) pref.applyWatchChoice(icon.preferenceValue)
                            else pref.applyChoice(icon.preferenceValue)
                            fill(page, forWatch)
                        }
                    }
                    page.addView(row)
                }
            }

            val view = LayoutInflater.from(context).inflate(R.layout.dialog_icon_style, null)
            val pager = view.findViewById<ViewPager2>(R.id.icon_pager)
            pager.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
                override fun getItemCount() = 2

                override fun getItemViewType(position: Int) = position

                override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
                    val page = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
                    pages.add(page)
                    val scroll = ScrollView(context).apply {
                        layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                        addView(page)
                    }
                    return object : RecyclerView.ViewHolder(scroll) {}
                }

                override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) =
                        fill((holder.itemView as ScrollView).getChildAt(0) as LinearLayout, position == 1)
            }
            // A pager cannot wrap its pages, so it is given the height of the rows, within the screen.
            val metrics = resources.displayMetrics
            pager.layoutParams = pager.layoutParams.apply {
                height = minOf((rows.size * 68 * metrics.density).toInt(), (metrics.heightPixels * .55f).toInt())
            }

            val tabs = view.findViewById<TabLayout>(R.id.icon_devices)
            tabs.setSelectedTabIndicatorColor(accent)
            tabs.setTabTextColors(ContextCompat.getColor(context, R.color.lyra_text_secondary), accent)
            attachPagerTabs(tabs, pager) { tab, position ->
                tab.setText(if (position == 0) R.string.update_device_phone else R.string.update_device_watch)
            }

            builder.setView(view)
            builder.setPositiveButton(android.R.string.ok, null)
            builder.setNegativeButton(null, null)
        }

        private fun ring(colour: Int) = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setStroke((2 * resources.displayMetrics.density).toInt(), colour)
        }

        override fun onDialogClosed(positiveResult: Boolean) {
            // Rows commit on click via applyChoice; nothing to do when the dialog is dismissed.
        }
    }
}
