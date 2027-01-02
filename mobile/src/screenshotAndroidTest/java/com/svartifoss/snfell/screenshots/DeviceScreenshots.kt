package com.svartifoss.snfell.screenshots

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import androidx.preference.PreferenceManager
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry

/**
 * Screenshots taken on an emulator by the instrumented screenshot tests. The emulator workflow
 * pulls [DIR] off the device afterwards; the app's own folders cannot be used, because Gradle
 * uninstalls the app (and its files) when the tests end. Only built with `-Pscreenshots`.
 */
object DeviceScreenshots {
    const val DIR = "/data/local/tmp/svtfs-screenshots"

    val context: Context get() = ApplicationProvider.getApplicationContext()

    /** Runs [command] as the shell user and waits for it to finish. */
    fun shell(command: String): String {
        val descriptor = InstrumentationRegistry.getInstrumentation().uiAutomation
                .executeShellCommand(command)
        return ParcelFileDescriptor.AutoCloseInputStream(descriptor).use { stream ->
            stream.readBytes().decodeToString()
        }
    }

    fun prepare() {
        shell("mkdir -p $DIR")
        // To draw every screen in the phone app's second design.
        InstrumentationRegistry.getArguments().getString("design")?.let { design ->
            PreferenceManager.getDefaultSharedPreferences(context).edit().putString("app_design", design).commit()
        }
    }

    fun capture(name: String) {
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        shell("screencap -p $DIR/$name.png")
    }

    /** Opens [intent], waits [settleMs] for it to load and draw, takes the picture, closes it. */
    fun shootActivity(name: String, intent: Intent, settleMs: Long = 2_500) {
        // A screen that closes itself or hands over to another (a first-run redirect) never
        // reaches the state ActivityScenario waits for. The picture of whatever shows is still
        // the point, so take it either way and report the failure afterwards.
        var failure: Throwable? = null
        try {
            ActivityScenario.launch<Activity>(intent).use {
                SystemClock.sleep(settleMs)
                capture(name)
            }
        } catch (e: Throwable) {
            failure = e
            capture("${name}__failed")
        }
        failure?.let { failures += "$name: ${it.javaClass.simpleName}: ${it.message?.lineSequence()?.firstOrNull()}" }
    }

    /** Screens that did not open cleanly, so a run can list them without stopping at the first. */
    val failures = mutableListOf<String>()

    fun intentFor(type: Class<out Activity>): Intent =
            Intent(context, type).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

}
