package com.svartifoss.snfell.logging

import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceManager
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.matejdro.wearutils.preferences.definition.Preferences
import com.svartifoss.snfell.common.MiscPreferences

/**
 * Single privacy gate for every Crashlytics entry point in the phone process.
 *
 * The manifest starts with collection off, so nothing is uploaded before this object has read the
 * user's choice. It then sets Crashlytics' own collection flag to that choice, which Crashlytics
 * keeps across launches: on (the default), reports upload automatically; off, nothing is collected
 * and every custom entry point is gated at once, and reports still queued on the device are
 * deleted so that changing one's mind later cannot upload them.
 */
object CrashReporting : SharedPreferences.OnSharedPreferenceChangeListener {
    @Volatile
    var enabled: Boolean = true
        private set

    private var preferences: SharedPreferences? = null

    fun initialize(context: Context) {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
        preferences?.unregisterOnSharedPreferenceChangeListener(this)
        preferences = prefs
        prefs.registerOnSharedPreferenceChangeListener(this)
        applyPreference(prefs)
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences, key: String?) {
        if (key == MiscPreferences.CRASH_REPORTING_ENABLED.key) {
            applyPreference(sharedPreferences)
        }
    }

    private fun applyPreference(sharedPreferences: SharedPreferences) {
        val allowReports = Preferences.getBoolean(
                sharedPreferences,
                MiscPreferences.CRASH_REPORTING_ENABLED
        )
        enabled = allowReports

        FirebaseCrashlytics.getInstance().apply {
            // The collection flag governs all of Crashlytics' capture, sessions and release
            // monitoring. The manifest leaves it off, so nothing uploads at startup until this
            // line runs with true.
            setCrashlyticsCollectionEnabled(allowReports)

            if (!allowReports) {
                // An explicit opt-out removes reports queued while consent was enabled; they must
                // not be uploaded if the user changes their mind again later.
                deleteUnsentReports()
            }
        }
    }
}
