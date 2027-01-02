package com.svartifoss.snfell.view.settings

import android.content.Context
import android.content.SharedPreferences
import android.util.AttributeSet
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import com.svartifoss.snfell.R
import com.svartifoss.snfell.proto.WatchInfo
import com.svartifoss.snfell.view.watchface.WatchPreviewView

/**
 * The watch over the switches of "Lists on the watch": the end of a queue that scrolls, in the
 * theme being worn, with the parts that are on. Nothing to press and nothing to search for; the
 * switches under it say in words what it shows.
 */
class WatchListsPreviewPreference @JvmOverloads constructor(
        context: Context,
        attrs: AttributeSet? = null
) : Preference(context, attrs) {

    /** The watch it is drawn as. Before one has answered it is the sample of every preview. */
    internal var watch: WatchInfo? = null
        set(value) {
            if (field == value) return
            field = value
            notifyChanged()
        }

    private var preview: WatchPreviewView? = null
    private val onSetting = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == null || key.startsWith("wear_windows_")) preview?.refresh()
    }

    init {
        layoutResource = R.layout.pref_watch_lists_preview
        isSelectable = false
        isPersistent = false
    }

    override fun onAttached() {
        super.onAttached()
        sharedPreferences?.registerOnSharedPreferenceChangeListener(onSetting)
    }

    override fun onDetached() {
        sharedPreferences?.unregisterOnSharedPreferenceChangeListener(onSetting)
        preview = null
        super.onDetached()
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        preview = (holder.findViewById(R.id.watch_lists_preview) as? WatchPreviewView)?.apply {
            watch?.let {
                setDeviceProfile(it.roundWatch, it.displayWidth, it.displayHeight, it.displayDensity)
            }
            showListsDemo()
        }
    }
}
