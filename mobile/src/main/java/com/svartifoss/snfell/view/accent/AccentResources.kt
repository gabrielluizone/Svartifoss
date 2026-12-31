package com.svartifoss.snfell.view.accent

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.content.res.loader.ResourcesLoader
import android.content.res.loader.ResourcesProvider
import android.os.Build
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.system.Os
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import androidx.preference.PreferenceManager
import com.svartifoss.snfell.R
import com.svartifoss.snfell.view.SvtfsAccent
import com.svartifoss.snfell.view.settings.PhoneTheme
import timber.log.Timber
import java.io.FileOutputStream
import java.util.Collections
import java.util.WeakHashMap

/**
 * Puts the accent on screen in the place of the colour resource `svtfs_accent` itself, in every
 * activity of the phone app (Android 11+).
 *
 * Every control the platform draws takes its selected colour from the theme, once, when it is
 * inflated: the text cursor, the selection handles and highlight, radio and check marks, the
 * focused underline, a stock button's label, a section title, and every layout that names
 * `@color/svtfs_accent`. The accent the user sees (the cover's, the one they picked, the watch
 * theme's) only exists at run time, so each of those stayed on the static sage until something
 * found the view and repainted it - [com.svartifoss.snfell.view.mainactivity.MainActivity]'s
 * traversal, [com.svartifoss.snfell.view.applySvtfsDialogStyling], [SvtfsAccent.applyToEditText] -
 * and anything none of them reached (a popup, a dialog's own field, a text selection, a new
 * screen) stayed green.
 *
 * A [ResourcesLoader] replaces the value of a resource for the [android.content.res.Resources] it
 * is added to, theme attributes included, so `colorAccent`, `colorPrimary` and
 * `colorControlActivated` follow too. Material does the same for its dynamic colours; the table is
 * built by its [ColorResourcesTableCreator], copied because Material keeps it package-private.
 *
 * Two rules keep it honest:
 * - What must stay green names `svtfs_brand`, which this never touches: the launcher icon and its
 *   previews (the launcher reads the app's own resources, so a preview on the accent would show an
 *   icon the home screen never shows) and the Svartifoss waterfall.
 * - With the system's colours chosen, `svtfs_accent` is already the system's, so nothing is added.
 *
 * Views already on screen keep the colour they were inflated with; the screens that repaint live
 * ([com.svartifoss.snfell.view.mainactivity.MainActivity]) ask [staticAccentValues] which colours
 * mean "this was the accent".
 */
object AccentResources : Application.ActivityLifecycleCallbacks,
        SharedPreferences.OnSharedPreferenceChangeListener {

    val supported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

    private class Applied(val loader: ResourcesLoader, val color: Int)

    private val live: MutableSet<Activity> = Collections.newSetFromMap(WeakHashMap())
    private val applied = WeakHashMap<Activity, Applied>()
    private val history = WeakHashMap<Activity, MutableSet<Int>>()

    fun install(application: Application) {
        if (!supported) return
        application.registerActivityLifecycleCallbacks(this)
        PreferenceManager.getDefaultSharedPreferences(application)
                .registerOnSharedPreferenceChangeListener(this)
    }

    /** Before the activity's onCreate, so its theme and first layout already read the accent. */
    override fun onActivityPreCreated(activity: Activity, savedInstanceState: Bundle?) {
        live += activity
        refresh(activity)
    }

    override fun onActivityDestroyed(activity: Activity) {
        live -= activity
        applied.remove(activity)
        history.remove(activity)
    }

    override fun onSharedPreferenceChanged(prefs: SharedPreferences?, key: String?) {
        if (SvtfsAccent.affectsResolvedColor(key) || key == PhoneTheme.TRUE_BLACK_KEY) {
            live.toList().forEach(::refresh)
        }
    }

    /**
     * Every colour `svtfs_accent` has had in [activity], so a view inflated with any of them is
     * recognised as following the accent: the app's own value, the system's when chosen, and
     * each value this has put in its place since the activity started.
     */
    fun staticAccentValues(activity: Activity): Set<Int> = buildSet {
        add(ContextCompat.getColor(activity, R.color.svtfs_brand))
        add(ContextCompat.getColor(activity, R.color.svtfs_accent))
        history[activity]?.let(::addAll)
    }

    private fun refresh(activity: Activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val wanted = try {
            target(activity)
        } catch (e: RuntimeException) {
            Timber.w(e, "Could not resolve the accent for %s", activity.javaClass.simpleName)
            return
        }
        val current = applied[activity]
        if (current?.color == wanted || (current == null && wanted == null)) return
        try {
            val loader = wanted?.let { create(activity, it) ?: return }
            current?.let { activity.resources.removeLoaders(it.loader) }
            if (loader != null && wanted != null) {
                activity.resources.addLoaders(loader)
                applied[activity] = Applied(loader, wanted)
                history.getOrPut(activity) { linkedSetOf() }.add(wanted)
            } else {
                applied.remove(activity)
            }
        } catch (e: RuntimeException) {
            Timber.w(e, "Could not put the accent in the resources of %s", activity.javaClass.simpleName)
        }
    }

    /** The value for `svtfs_accent`, or null where the resource is already right. */
    private fun target(activity: Activity): Int? {
        if (PhoneTheme.usesSystemColors(activity)) return null
        val brand = ContextCompat.getColor(activity, R.color.svtfs_brand)
        // The resource is read for small labels and section titles as much as for marks, so it is
        // held to the text contrast the static value was chosen for, as MainActivity does.
        val value = SvtfsAccent.contrastSafe(SvtfsAccent.resolve(activity), pageColour(activity), 4.5)
        return if (value == brand) null else value
    }

    /** [PhoneTheme.background] before the theme has its True Black overlay. */
    private fun pageColour(context: Context): Int {
        val trueBlack = PhoneTheme.isDark(context) && PreferenceManager
                .getDefaultSharedPreferences(context).getBoolean(PhoneTheme.TRUE_BLACK_KEY, false)
        return if (trueBlack) ContextCompat.getColor(context, R.color.black)
        else ContextCompat.getColor(context, R.color.svtfs_background)
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun create(context: Context, color: Int): ResourcesLoader? {
        return try {
            val table = ColorResourcesTableCreator.create(context, mapOf(R.color.svtfs_accent to color))
            if (table.isEmpty()) return null
            val memory = Os.memfd_create("svtfs_accent.arsc", 0) ?: return null
            try {
                // A stream made from a descriptor does not own it, so closing the stream leaves
                // the memory file open until Os.close below; the provider reads its own duplicate.
                FileOutputStream(memory).use { stream ->
                    stream.write(table)
                    ParcelFileDescriptor.dup(memory).use { descriptor ->
                        ResourcesLoader().apply {
                            addProvider(ResourcesProvider.loadFromTable(descriptor, null))
                        }
                    }
                }
            } finally {
                Os.close(memory)
            }
        } catch (e: Exception) {
            Timber.w(e, "Could not build the accent resource table")
            null
        }
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityStarted(activity: Activity) = Unit
    override fun onActivityResumed(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
}
