package com.svartifoss.snfell.screenshots

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.CompoundButton
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.svartifoss.snfell.R
import com.svartifoss.snfell.view.IconRow
import com.svartifoss.snfell.view.IconRowLayout
import com.svartifoss.snfell.view.SvtfsAccent
import com.svartifoss.snfell.view.SvtfsActivity
import com.svartifoss.snfell.view.buttonconfig.GestureMarkView
import com.svartifoss.snfell.view.credits.CreditsActivity
import com.svartifoss.snfell.view.settings.MiscSettingsFragment
import com.svartifoss.snfell.view.settings.SettingsCatalog
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File
import kotlin.math.abs
import com.svartifoss.snfell.common.R as CommonR

/**
 * The phone's rows that put an icon beside a title: every page of Settings, Credits, and one
 * sample of each other list row, with and without a description and with long texts. In light and
 * dark, with large text, on a narrow phone and from right to left.
 *
 * Each picture is also measured, from what the icon and the title draw: beside a description the
 * icon starts where the letters of the title do, and beside a title alone it is centred on them.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w393dp-h1900dp-xxhdpi")
class ListRowsScreenshotTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun startEmpty() {
        PreferenceManager.getDefaultSharedPreferences(context).edit().clear().commit()
    }

    @Test
    fun light() = shootAll("")

    @Test
    @Config(qualifiers = "+night")
    fun dark() = shootAll("_dark")

    @Test
    @Config(qualifiers = "w393dp-h3000dp-xxhdpi")
    fun largeText() {
        RuntimeEnvironment.setFontScale(1.5f)
        shootAll("_large")
    }

    @Test
    @Config(qualifiers = "w320dp-h2400dp-xxhdpi")
    fun narrow() = shootAll("_narrow")

    @Test
    @Config(qualifiers = "ar-ldrtl-w393dp-h1900dp-xxhdpi")
    fun rightToLeft() = shootAll("_rtl")

    private val crooked = mutableListOf<String>()
    private var measured = 0

    private fun shootAll(suffix: String) {
        for ((section, categories) in SettingsCatalog.SETTINGS_SECTIONS) {
            SettingsPage.categories = categories
            shoot("rows_settings_$section$suffix", SettingsPage::class.java)
        }
        shoot("rows_credits$suffix", CreditsActivity::class.java)
        for ((page, samples) in SAMPLES.chunked(5).withIndex()) {
            SamplesPage.samples = samples
            shoot("rows_lists_${page + 1}$suffix", SamplesPage::class.java)
        }
        assertTrue("Only $measured rows measured", measured > 60)
        assertTrue("Icons off their titles:\n" + crooked.joinToString("\n"), crooked.isEmpty())
    }

    private fun rowsOf(view: View): List<ViewGroup> = when {
        view is IconRow || view is IconRowLayout -> listOf(view as ViewGroup)
        view is ViewGroup -> view.children.flatMap { rowsOf(it) }.toList()
        else -> emptyList()
    }

    /** What is wrong with a row, or null. Whole pixels and the soft edges of letters leave up to 1dp
     *  between two measures, a little more in Arabic; an icon centred on a described title is 4dp off. */
    private fun ViewGroup.fault(): String? {
        val title = (if (this is IconRow) texts().firstOrNull() else findViewById<TextView>(android.R.id.title)) ?: return null
        val icon = (if (this is IconRow) getChildAt(0) else findViewById<View>(android.R.id.icon)) ?: return null
        if (!icon.isVisible || icon.height == 0) return null
        val glyph = icon.inkIn(this) ?: return null
        val letters = title.inkIn(this)?.first ?: return null
        val baseline = letters + title.baseline - title.ink()!!.first
        measured++
        val below = title.lineCount > 1 || (title.parent as ViewGroup).texts().size > 1
        val off = if (below && glyph.last - glyph.first > baseline - letters) glyph.first - letters
                else (glyph.first + glyph.last - letters - baseline) / 2f
        return if (abs(off) <= 1.5f * resources.displayMetrics.density) null else "\"${title.text}\" is off by $off px"
    }

    private fun ViewGroup.texts(): List<TextView> = children.filter { it.isVisible }.flatMap {
        when (it) {
            is CompoundButton -> emptyList()
            is TextView -> if (it.text.isNullOrBlank()) emptyList() else listOf(it)
            is ViewGroup -> it.texts()
            else -> emptyList()
        }
    }.toList()

    private class Extent(val first: Float, val last: Float)

    private fun View.inkIn(row: ViewGroup): Extent? {
        val ink = ink() ?: return null
        var top = y
        var above = parent as View
        while (above !== row) {
            top += above.y
            above = above.parent as View
        }
        return Extent(top + ink.first, top + ink.last)
    }

    /** From the first drawn row of this view, background included, to the end of the last one. */
    private fun View.ink(): Extent? {
        val picture = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        draw(Canvas(picture))
        val pixels = IntArray(width * height)
        picture.getPixels(pixels, 0, width, 0, 0, width, height)
        val drawn = (0 until height).filter { y -> (0 until width).any { x -> Color.alpha(pixels[y * width + x]) > 60 } }
        return if (drawn.isEmpty()) null else Extent(drawn.first().toFloat(), drawn.last() + 1f)
    }

    private fun shoot(name: String, type: Class<out Activity>) {
        val controller = Robolectric.buildActivity(type).setup()
        try {
            ShadowLooper.idleMainLooper()
            val screen = controller.get().window.decorView
            screen.captureRoboImage(File(OUTPUT, "$name.png").path)
            crooked += rowsOf(screen).mapNotNull { row -> row.fault()?.let { "$name: $it" } }
        } finally {
            controller.pause().stop().destroy()
        }
    }

    /** One page of Settings, without the app's own fragment, which needs the Dagger graph. */
    class SettingsPage : SvtfsActivity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            setTheme(R.style.AppTheme_NoActionBar)
            super.onCreate(savedInstanceState)
            setContentView(FrameLayout(this).apply { id = PAGE })
            supportFragmentManager.beginTransaction().replace(PAGE, Rows()).commitNow()
        }

        class Rows : PreferenceFragmentCompat() {
            override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
                addPreferencesFromResource(R.xml.settings)
                (SettingsCatalog.SETTINGS_CATEGORIES + "cat_developer").filter { it !in categories }
                        .forEach { findPreference<PreferenceCategory>(it)?.isVisible = false }
            }
        }

        companion object {
            var categories: Set<String> = SettingsCatalog.SETTINGS_SECTIONS.getValue(MiscSettingsFragment.SECTION_GENERAL)
            private const val PAGE = 0x5c2f1
        }
    }

    /** A row of some list: its layout, and the views that hold its icon and its texts. */
    internal class Sample(val layout: Int, val icon: Int, val title: Int, val summary: Int = 0,
            val drawable: Int = CommonR.drawable.action_play, val accent: Boolean = true,
            val kinds: List<Kind> = listOf(Kind.ALONE, Kind.DESCRIBED, Kind.LONG))

    internal enum class Kind(val title: String, val summary: String?) {
        ALONE("Play / pause", null),
        DESCRIBED("Open the queue", "Spotify • Playlist"),
        LONG("Show the songs that come after this one in the queue",
                "A description that runs on for more than one line, as the long ones in Settings do")
    }

    class SamplesPage : SvtfsActivity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            setTheme(R.style.AppTheme_NoActionBar)
            super.onCreate(savedInstanceState)
            val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            val accent = SvtfsAccent.resolve(this)
            for (sample in samples) {
                for (kind in sample.kinds) {
                    val row = layoutInflater.inflate(sample.layout, list, false)
                    when (val icon = row.findViewById<View>(sample.icon)) {
                        is ImageView -> {
                            icon.setImageResource(sample.drawable)
                            if (sample.accent) icon.imageTintList = ColorStateList.valueOf(accent)
                        }
                        is GestureMarkView -> icon.setColor(accent)
                    }
                    row.findViewById<TextView>(sample.title).text = kind.title
                    if (sample.summary != 0) row.findViewById<TextView>(sample.summary).apply {
                        text = kind.summary
                        visibility = if (kind.summary == null) View.GONE else View.VISIBLE
                    }
                    list.addView(row)
                }
            }
            setContentView(ScrollView(this).apply {
                addView(list, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            })
        }

        companion object {
            internal var samples: List<Sample> = emptyList()
        }
    }

    private companion object {
        val OUTPUT = File(System.getProperty("screenshots.dir") ?: "build/screenshots/mobile")

        val SAMPLES = listOf(
                Sample(R.layout.item_action_list, R.id.icon, R.id.text, R.id.action_detail),
                Sample(R.layout.item_playlist_shortcut, R.id.source_icon, R.id.name, R.id.subtitle),
                Sample(R.layout.item_quick_panel_block, R.id.block_icon, R.id.block_title, R.id.block_summary),
                Sample(R.layout.item_watch_button, R.id.button_icon, R.id.button_title, R.id.button_actions),
                Sample(R.layout.item_action, R.id.icon, android.R.id.text1, R.id.subtitle),
                Sample(R.layout.item_quick_panel_slot, R.id.slot_icon, R.id.slot_title, R.id.slot_summary),
                Sample(R.layout.item_look_change_area, R.id.area_icon, R.id.area_title, R.id.area_names,
                        R.drawable.ic_palette),
                Sample(R.layout.item_gesture_action, R.id.mark, R.id.action_title, R.id.gesture_name),
                Sample(R.layout.item_color_treatment_choice, R.id.choice_swatch, R.id.choice_title, R.id.choice_description,
                        R.drawable.color_dot_circle),
                Sample(R.layout.item_watch_area, R.id.watch_area_icon, R.id.watch_area_title,
                        drawable = R.drawable.ic_palette, kinds = listOf(Kind.ALONE, Kind.LONG)),
                Sample(R.layout.item_whats_new_row, R.id.row_icon, R.id.row_text,
                        drawable = R.drawable.ic_watch, kinds = listOf(Kind.ALONE, Kind.LONG)),
                Sample(R.layout.item_setup_step, R.id.step_icon, R.id.step_title, R.id.step_text, R.drawable.ic_watch),
                Sample(R.layout.item_tutorial_card, R.id.tutorial_card_icon, R.id.tutorial_card_title,
                        R.id.tutorial_card_desc, R.drawable.ic_watch))
    }
}
