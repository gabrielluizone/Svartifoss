package com.svartifoss.snfell.watch.screenshots

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.svartifoss.snfell.watch.screenshots.DeviceScreenshots.intentFor
import com.svartifoss.snfell.watch.screenshots.DeviceScreenshots.shootActivity
import com.svartifoss.snfell.watch.view.MainActivity
import com.svartifoss.snfell.watch.view.facepicker.FacePickerActivity
import com.svartifoss.snfell.watch.view.guide.GestureHelpActivity
import com.svartifoss.snfell.watch.view.menu.MenuActivity
import com.svartifoss.snfell.watch.view.queue.QueueActivity
import com.svartifoss.snfell.watch.view.volume.VolumeActivity
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The real watch app on a small round Wear OS emulator (192dp). There is no phone, so the main
 * screen shows its no-phone state and, after a few seconds, the phone-app notice; both are what
 * Google's review sees first. Run by the emulator workflow; pictures are pulled from
 * [DeviceScreenshots.DIR].
 */
@RunWith(AndroidJUnit4::class)
class WatchDeviceScreenshotTest {

    @Test
    fun screens() {
        DeviceScreenshots.prepare()
        shootActivity("main_start", intentFor(MainActivity::class.java), settleMs = 1_500)
        shootActivity("main_after_wait", intentFor(MainActivity::class.java), settleMs = 8_000)
        shootActivity("face_picker", intentFor(FacePickerActivity::class.java))
        shootActivity("gesture_help", intentFor(GestureHelpActivity::class.java))
        shootActivity("menu", intentFor(MenuActivity::class.java))
        shootActivity("volume", intentFor(VolumeActivity::class.java))
        shootActivity("queue", intentFor(QueueActivity::class.java))
        DeviceScreenshots.failures.forEach { android.util.Log.w("Screenshots", it) }
        // No check on DeviceScreenshots.failures: with no phone several of these screens close
        // themselves by design. The `__failed` pictures show what was on screen instead.
    }
}
