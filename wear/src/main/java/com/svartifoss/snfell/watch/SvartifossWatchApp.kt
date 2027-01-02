package com.svartifoss.snfell.watch

import android.content.pm.ApplicationInfo
import android.preference.PreferenceManager
import com.svartifoss.snfell.BuildConfig
import com.svartifoss.snfell.common.LauncherIconController
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.MatejdroArtistAutosizeMigration
import com.svartifoss.snfell.common.OwnProgressMigration
import com.svartifoss.snfell.common.RemadeFacesMigration
import com.svartifoss.snfell.watch.communication.CatalogFontReceiver
import com.svartifoss.snfell.watch.communication.PhoneConnection
import com.svartifoss.snfell.watch.communication.PreferencesReceiver
import com.svartifoss.snfell.watch.config.PreferencesBus
import com.svartifoss.snfell.watch.theme.FetchedFonts
import com.svartifoss.snfell.watch.theme.UserFont
import com.matejdro.wearutils.logging.FileLogger
import com.svartifoss.snfell.common.logging.ReleaseLogcatTree
import com.svartifoss.snfell.watch.util.ErrorsOnlyExceptionWearTree
import com.svartifoss.snfell.watch.util.FrontActivity
import com.svartifoss.snfell.watch.util.WatchMotion
import com.svartifoss.snfell.watch.util.WindowPieces
import com.svartifoss.snfell.watch.view.queue.releaseBlurredCovers
import com.svartifoss.snfell.watch.view.shortcut.ShortcutGlow
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import pl.tajchert.exceptionwear.ExceptionWear
import timber.log.Timber


@HiltAndroidApp
class SvartifossWatchApp : android.app.Application() {
    override fun onCreate() {
        super.onCreate()


        val isDebuggable = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        Timber.setAppTag("Svartifoss")
        // In release, logcat keeps warnings and errors only - and ReleaseLogcatTree skips the work
        // of formatting the rest, which the plain AndroidDebugTree(false) did before dropping it.
        Timber.plant(if (isDebuggable) Timber.AndroidDebugTree(true) else ReleaseLogcatTree())

        if (!isDebuggable) {
            ExceptionWear.initialize(this)
            Timber.plant(ErrorsOnlyExceptionWearTree(this))
        }

        // The Play build has no part that could send this file to the phone (see its manifest), so
        // there it would only be written, every few seconds, for nobody.
        if (isDebuggable || BuildConfig.FLAVOR != "play") {
            val fileLogger = FileLogger.getInstance(this)
            fileLogger.activate()
            Timber.plant(fileLogger)
        }

        // Before any screen exists, so the first one to be resumed is already known.
        FrontActivity.register(this)
        WatchMotion.start(this)

        // Seeded before anything resolves a face: watchFontFamily takes no Context, so the
        // imported typeface is unreachable until this holder has one. A face composed before this
        // ran would silently fall back to the default family.
        UserFont.initialize(this)
        FetchedFonts.initialize(this)

        val preferences = PreferenceManager.getDefaultSharedPreferences(this)
        LauncherIconController.apply(
                this,
                preferences.getString(MiscPreferences.APP_ICON_STYLE.key,
                        MiscPreferences.APP_ICON_STYLE.defaultValue),
                play = BuildConfig.FLAVOR == "play")
        // The watch may be installed independently while developing, so repair its local copy as
        // well as the phone's source copy before any screen resolves the active face.
        MatejdroArtistAutosizeMigration.repair(preferences)
        RemadeFacesMigration.run(preferences)
        OwnProgressMigration.run(preferences)
        PreferencesBus.value = preferences
        WindowPieces.start()

        // Recover missing durable settings on first install or after a message-only update.
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        scope.launch {
            PreferencesReceiver.applyStoredIfNeeded(this@SvartifossWatchApp)
        }

        PreferencesBus.observeForever { CatalogFontReceiver.fetchMissing(this) }
        scope.launch {
            FrontActivity.anyVisible.collectLatest { visible ->
                if (visible) {
                    CatalogFontReceiver.fetchMissing(this@SvartifossWatchApp)
                } else {
                    // Both are found by the very bitmap they were made from, and the lists let go
                    // of theirs after the same wait, so from then on nothing could find them.
                    delay(PhoneConnection.CONNECTION_CLOSE_DELAY_MS)
                    releaseBlurredCovers()
                    ShortcutGlow.releaseAll()
                }
            }
        }
    }
}
