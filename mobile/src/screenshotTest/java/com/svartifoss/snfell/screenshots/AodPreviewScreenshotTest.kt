package com.svartifoss.snfell.screenshots

import android.app.Activity
import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.drawable.toBitmap
import androidx.core.view.drawToBitmap
import androidx.preference.PreferenceManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.AodLayouts
import com.svartifoss.snfell.view.SvtfsActivity
import com.svartifoss.snfell.view.watchface.PreviewActionIcon
import com.svartifoss.snfell.view.watchface.PreviewButtonIcons
import com.svartifoss.snfell.view.watchface.WatchFacePrefsFragment
import com.svartifoss.snfell.view.watchface.WatchPreviewView
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowLooper
import java.io.File
import com.svartifoss.snfell.common.R as commonR

/** The always-on screen as the phone's preview draws it, and the page with its settings. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w393dp-h852dp-xhdpi")
class AodPreviewScreenshotTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun startEmpty() = set("expressive")

    private fun set(face: String, vararg settings: Pair<String, Any>) {
        PreferenceManager.getDefaultSharedPreferences(context).edit().clear()
                .putString("wear_screen_face", face)
                .apply {
                    settings.forEach { (key, value) ->
                        if (value is Boolean) putBoolean("$key@$face", value)
                        else putString("$key@$face", "$value")
                    }
                }.commit()
    }

    /** The styles of another layout, which the theme's own player has nothing to do with. */
    @Test
    fun styles() {
        for (style in STYLES + AodLayouts.KEYS) {
            set("expressive", "wear_aod_style" to style)
            shootPreview("aod_preview_$style")
        }
    }

    @Test
    fun miniButtons() {
        val shown = "wear_aod_show_mini_buttons" to true
        val always = "wear_mini_buttons_mode" to "always"
        // The always-on screens of other layouts, which were drawn with nothing below them.
        for (style in listOf("split", "artist", "ribbon", "frame", "carousel", "chrono", "minute_ring",
                "cassette", "lunar", "side_a", "zine", "cypher", "calcadao", "lamplight", "instant")) {
            set("expressive", always, shown, "wear_aod_style" to style)
            shootPreview("aod_preview_buttons_other_$style")
        }
        for (face in listOf("expressive", "material", "classic", "chat", "basalt")) {
            set(face, always)
            shootPreview("aod_preview_buttons_${face}_without")
            set(face, always, shown)
            shootPreview("aod_preview_buttons_$face")
        }
        for (place in listOf("curved", "side_right", "side_split")) {
            set("expressive", always, shown, "screen_buttons_curve_style" to place)
            shootPreview("aod_preview_buttons_expressive_$place")
        }
        for (shape in listOf("cookie", "squircle", "circle")) {
            set("expressive", always, shown, "screen_buttons_shape" to shape)
            shootPreview("aod_preview_buttons_expressive_$shape")
        }
        set("expressive", always, shown, "screen_buttons_bg_style" to "transparent")
        shootPreview("aod_preview_buttons_expressive_bare")
    }

    /** The buttons and Up Next over the cover and over black, in white and in the cover's colour. */
    @Test
    fun outlines() {
        val always = "wear_mini_buttons_mode" to "always"
        val shown = "wear_aod_show_mini_buttons" to true
        for (face in listOf("expressive", "classic", "material", "chat")) for (cover in listOf(true, false))
            for (tint in listOf("white", "album")) {
                val seen = arrayOf("wear_aod_show_art" to cover, "wear_aod_color_mode" to tint)
                val name = "${face}_${if (cover) "cover" else "black"}_$tint"
                set(face, always, shown, *seen)
                shootPreview("aod_preview_outline_$name")
                set(face, always, *seen)
                shootPreview("aod_preview_up_next_$name")
            }
        for (face in listOf("expressive", "classic", "material")) for (place in listOf("side_right", "side_split")) {
            set(face, always, shown, "screen_buttons_curve_style" to place)
            shootPreview("aod_preview_outline_${face}_$place")
        }
        for (face in listOf("expressive", "material")) {
            set(face)
            shootPreview("aod_preview_up_next_${face}_192", watchDp = 192)
        }
    }

    /** Every style with all it can have by the time and at its foot, on a small and on a large watch. */
    @Test
    fun everythingShown() {
        for (style in STYLES + AodLayouts.KEYS) {
            set("expressive", "wear_aod_style" to style, "wear_aod_show_date" to true, "wear_aod_show_battery" to true)
            for (watchDp in listOf(192, 233)) shootPreview("aod_preview_all_${style}_$watchDp", watchDp = watchDp)
        }
        for (style in AodLayouts.KEYS + "verse" + "classic") {
            set("expressive", "wear_aod_style" to style, "wear_aod_show_transport" to false)
            shootPreview("aod_preview_plain_$style")
        }
        for (style in listOf("lava", "hourglass", "classic")) {
            set("expressive", "wear_aod_style" to style, "wear_aod_show_date" to true, "wear_aod_show_battery" to true,
                    "wear_aod_show_transport" to false)
            shootPreview("aod_preview_bare_$style", watchDp = 192)
        }
        for (style in listOf("poster", "studio", "immersive")) {
            set("expressive", "wear_aod_style" to style, "wear_aod_show_pills" to false)
            shootPreview("aod_preview_no_up_next_$style")
        }
        for (style in listOf("chrono", "minute_ring", "artist")) for (place in listOf("top", "bottom")) {
            set("expressive", "wear_aod_style" to style, "wear_text_block_position" to place,
                    "wear_aod_show_date" to true)
            shootPreview("aod_preview_text_${style}_$place")
        }
        for (style in listOf("classic", "verse", "basalt", "chrono")) for (cover in listOf(true, false)) {
            set("expressive", "wear_aod_style" to style, "wear_aod_show_art" to cover, "wear_aod_color_mode" to "album",
                    "wear_aod_show_date" to true)
            shootPreview("aod_preview_tint_${style}_${if (cover) "cover" else "black"}")
        }
    }

    /** Chat awake, with the circles where its always-on screen has them too. */
    @Test
    fun chatCircles() {
        val awake = WatchPreviewView.PreviewSurface.PLAYER
        val always = "wear_mini_buttons_mode" to "always"
        val clock = "always_show_time" to true
        for (watchDp in listOf(192, 233)) {
            set("chat", clock, "wear_mini_buttons_mode" to "never")
            shootPreview("preview_chat_${watchDp}_own", awake, watchDp)
            set("chat", clock, always, "wear_aod_show_mini_buttons" to true)
            shootPreview("preview_chat_${watchDp}_buttons", awake, watchDp)
            shootPreview("preview_chat_${watchDp}_buttons_aod", watchDp = watchDp)
            set("chat", clock, always, "wear_text_block_position" to "top")
            shootPreview("preview_chat_${watchDp}_buttons_top", awake, watchDp)
        }
    }

    @Test
    @Config(qualifiers = "w393dp-h1700dp-xhdpi")
    fun settings() {
        set("expressive", "wear_mini_buttons_mode" to "always", "wear_aod_show_mini_buttons" to true)
        open(PageActivity::class.java) { activity ->
            capture(activity.window.decorView, "aod_settings")
            activity.findViewById<View>(R.id.aod_editor_style_button)?.performClick()
            settle()
            // Drawn by hand, since the window of a dialog is not one Roborazzi looks in.
            ShadowDialog.getLatestDialog()?.window?.decorView?.takeIf { it.width > 0 }?.let { window ->
                File(OUTPUT, "aod_settings_styles.png").outputStream().use {
                    window.drawToBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
                }
            }
        }
    }

    private fun shootPreview(
            name: String, surface: WatchPreviewView.PreviewSurface = WatchPreviewView.PreviewSurface.AOD,
            watchDp: Int = 233
    ) = open(PreviewActivity::class.java) { activity ->
        val preview = activity.findViewById<WatchPreviewView>(PreviewActivity.PREVIEW)
        preview.setDeviceProfile(true, watchDp * 2, watchDp * 2, 2f)
        preview.showPreviewSurface(surface)
        settle()
        capture(preview, name)
    }

    private fun capture(view: View, name: String) =
            view.captureRoboImage(File(OUTPUT, "$name.png").path)

    private fun settle() {
        repeat(3) {
            ShadowLooper.idleMainLooper()
            Thread.sleep(40)
        }
        ShadowLooper.idleMainLooper()
    }

    private fun open(type: Class<out Activity>, use: (Activity) -> Unit) {
        val controller = Robolectric.buildActivity(type).setup()
        try {
            settle()
            use(controller.get())
        } finally {
            controller.pause().stop().destroy()
        }
    }

    class PreviewActivity : SvtfsActivity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            setTheme(R.style.AppTheme_NoActionBar)
            super.onCreate(savedInstanceState)
            val side = (233 * resources.displayMetrics.density).toInt()
            setContentView(FrameLayout(this).apply {
                addView(WatchPreviewView(context).apply {
                    id = PREVIEW
                    setButtonIcons(PreviewButtonIcons(MINI_BUTTONS.map { icon ->
                        PreviewActionIcon(AppCompatResources.getDrawable(context, icon)!!.toBitmap(96, 96),
                                tintable = true)
                    }, emptyMap(), emptyMap()))
                    showPreviewSurface(WatchPreviewView.PreviewSurface.AOD)
                }, side, side)
            })
        }

        companion object {
            const val PREVIEW = 0x5c2f1
            private val MINI_BUTTONS = listOf(commonR.drawable.action_shuffle,
                    commonR.drawable.action_open_playlist, commonR.drawable.action_open_menu)
        }
    }

    class PageActivity : SvtfsActivity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            setTheme(R.style.AppTheme_NoActionBar)
            super.onCreate(savedInstanceState)
            setContentView(FrameLayout(this).apply { id = PAGE })
            supportFragmentManager.beginTransaction().replace(PAGE,
                    WatchFacePrefsFragment.newInstance(WatchFacePrefsFragment.SECTION_AOD)).commitNow()
        }

        private companion object {
            const val PAGE = 0x5c2f3
        }
    }

    private companion object {
        val OUTPUT = File(System.getProperty("screenshots.dir") ?: "build/screenshots/mobile")

        /** The older list, as `wear_aod_style_values` has it. */
        val STYLES = listOf("classic", "expressive", "material", "chrono", "minute_ring", "hex_frame",
                "poster", "studio", "immersive", "carousel", "chat", "split", "note", "verse", "artist",
                "ribbon", "frame")
    }
}
