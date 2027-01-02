package com.svartifoss.snfell.screenshots

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.widget.TextView
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.google.android.material.card.MaterialCardView
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.AppearanceContext
import com.svartifoss.snfell.common.FavoriteThemes
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.config.ConfigBackup
import com.svartifoss.snfell.view.SvtfsActivity
import com.svartifoss.snfell.view.watchface.home.WatchLook
import com.svartifoss.snfell.view.watchface.home.WatchLookThumbnailer
import com.svartifoss.snfell.view.watchface.home.WatchLooks
import com.svartifoss.snfell.view.watchface.home.WatchLooksAdapter
import com.svartifoss.snfell.view.watchface.theme.CommunityGalleryView
import com.svartifoss.snfell.view.watchface.theme.ThemeFavorites
import com.svartifoss.snfell.view.watchface.theme.ThemeRecency
import com.svartifoss.snfell.view.watchface.theme.WatchThemeRepository
import com.svartifoss.snfell.view.watchface.theme.WatchThemesActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.util.concurrent.TimeUnit.MILLISECONDS

/**
 * Favorite themes on the phone: how Watch themes and the Watch tab's row show them, and what each
 * way of changing them leaves in the preferences. Pictures go to `build/screenshots/mobile/`, see
 * [PhoneScreensScreenshotTest].
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w393dp-h852dp-xhdpi")
class FavoriteThemesScreenshotTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val prefs get() = PreferenceManager.getDefaultSharedPreferences(context)
    private val stored get() = FavoriteThemes.parse(
            prefs.getString(MiscPreferences.WEAR_FAVORITE_THEMES.key, null))

    @Before
    fun startFirebase() {
        // Options that reach no project: the theme screens ask for the account at creation.
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context, FirebaseOptions.Builder()
                    .setApplicationId("1:000000000000:android:0000000000000000000000")
                    .setProjectId("placeholder-for-screenshots")
                    .setApiKey("A" + "0".repeat(38)) // Firebase checks only the shape: "A" and 38 more.
                    .build())
        }
    }

    /** Three saved themes and four favorites, two of them built-in. Returns the favorites. */
    private fun seed(): List<String> {
        val repository = WatchThemeRepository(context)
        val ids = listOf("Night drive" to "poster", "Gym with a long name to cut" to "expressive",
                "Rain" to "studio").map { (name, face) -> repository.create(name, face, prefs).id }
        val keys = listOf("poster", "custom:${ids[0]}", "verse", "custom:${ids[1]}")
        ThemeFavorites(prefs).save(keys)
        return keys
    }

    @Test
    fun favorites() {
        seed()
        shoot("themes_favorites")
    }

    @Test
    @Config(qualifiers = "+night")
    fun favoritesDark() {
        seed()
        shoot("themes_favorites_dark")
    }

    @Test
    fun favoritesByLastUse() {
        seed()
        prefs.edit().putString(MiscPreferences.WEAR_FAVORITE_THEMES_ORDER.key, "last_used").commit()
        ThemeRecency.start(context)
        WatchThemeRepository(context).applyBuiltIn(prefs, "verse")
        assertTrue("verse" in ThemeRecency.timestamps(context))
        shoot("themes_favorites_last_used")
    }

    /** A theme of the user's own is on, with a name too long for its row. */
    @Test
    fun applied() {
        apply(seed()[3])
        shoot("themes_applied")
    }

    @Test
    @Config(qualifiers = "+night")
    fun appliedDark() {
        apply(seed()[3])
        shoot("themes_applied_dark")
    }

    /** Only the outline tells the applied theme, so it has to be there and on that card alone. */
    @Test
    fun onlyTheAppliedThemeIsOutlined() {
        apply(seed()[3])
        for (view in CommunityGalleryView.values()) {
            use(view)
            onlyOneCardIsOutlined()
        }
    }

    private fun onlyOneCardIsOutlined() {
        withActivity { activity ->
            val list = activity.findViewById<RecyclerView>(R.id.theme_list)
            if (list.childCount < 6) {
                // A theme to a screen: down to the applied one, the fourth under the heading.
                list.scrollToPosition(4)
                settle()
            }
            val cards = (0 until list.childCount)
                    .mapNotNull { list.getChildAt(it).findViewById<MaterialCardView>(R.id.theme_card) }
            assertTrue(cards.size > 1)
            val (applied, others) = cards.partition { it.isSelected }
            assertEquals(1, applied.size)
            assertEquals(1, others.map { it.strokeWidth to it.strokeColor }.distinct().size)
            assertTrue(applied.single().strokeWidth > others.first().strokeWidth)
            assertTrue(applied.single().strokeColor != others.first().strokeColor)
            for (beside in cards.groupBy { it.top }.values) {
                assertEquals("cards side by side differ in height", 1,
                        beside.map { it.height }.distinct().size)
            }
        }
    }

    private fun use(view: CommunityGalleryView) {
        prefs.edit().putString(CommunityGalleryView.WATCH_THEMES_PREFERENCE_KEY, view.preferenceValue).commit()
    }

    private fun apply(key: String) {
        val repository = WatchThemeRepository(context)
        repository.applyProfile(prefs, repository.load().first { "custom:${it.id}" == key })
    }

    /** Drag, unstar, star, move by accessibility action, delete: what each leaves stored, with the
     *  favorites side by side and one under the other. */
    @Test
    fun whatEachGestureStores() {
        use(CommunityGalleryView.GRID)
        whatEachGestureStores(seed())
    }

    @Test
    fun whatEachGestureStoresInTheList() {
        use(CommunityGalleryView.LIST)
        whatEachGestureStores(seed())
    }

    private fun whatEachGestureStores(keys: List<String>) {
        assertEquals(keys, stored)
        withActivity { activity ->
            val list = activity.findViewById<RecyclerView>(R.id.theme_list)
            fun row(name: String): View = (0 until list.childCount).map(list::getChildAt).first {
                it.findViewById<TextView>(R.id.theme_name)?.text?.toString() == name
            }
            // The first favorite past the second one.
            drag(list, from = row("Poster"), to = row("Night drive"))
            settle()
            assertEquals(listOf(keys[1], keys[0], keys[2], keys[3]), stored)

            row("Verse").findViewById<View>(R.id.theme_favorite).performClick()
            settle()
            assertEquals(listOf(keys[1], keys[0], keys[3]), stored)

            row("Rain").findViewById<View>(R.id.theme_favorite).performClick()
            settle()
            assertEquals(4, stored.size)

            // What a screen reader does in place of the drag. The row was recycled by now, which
            // is when RecyclerView takes an accessibility delegate set only once.
            assertTrue(row("Rain").performAccessibilityAction(R.id.accessibility_action_move_up, Bundle()))
            settle()
            assertEquals(keys[3], stored[3])
        }
        val repository = WatchThemeRepository(context)
        repository.delete(keys[1].removePrefix("custom:"))
        assertTrue(keys[1] !in stored)
    }

    /** What a backup brings back, and what a message from the watch does. */
    @Test
    fun backupAndMessage() {
        val keys = seed()
        prefs.edit().putString(MiscPreferences.WEAR_FAVORITE_THEMES_ORDER.key, "last_used").commit()
        val backup = ConfigBackup.export(context, prefs)
        WatchThemeRepository(context).load().forEach { WatchThemeRepository(context).delete(it) }
        prefs.edit().clear().commit()
        assertTrue(stored.isEmpty())
        ConfigBackup.import(context, prefs, backup)
        assertEquals(keys, stored)
        assertEquals("last_used", prefs.getString(MiscPreferences.WEAR_FAVORITE_THEMES_ORDER.key, null))
        assertEquals(3, WatchThemeRepository(context).load().size)

        ThemeFavorites.receive(context, FavoriteThemes.encodeChange("note", true))
        assertEquals(keys + "note", stored)
        ThemeFavorites.receive(context, FavoriteThemes.encodeChange("not a theme", true))
        ThemeFavorites.receive(context, FavoriteThemes.encodeChange("custom:gone", true))
        assertEquals(keys + "note", stored)
        ThemeFavorites.receive(context, FavoriteThemes.encodeChange("poster", false))
        assertEquals(keys - "poster" + "note", stored)
    }

    @Test
    fun themeRow() {
        seed()
        shadowOf(context.packageManager).addOrUpdateActivity(ActivityInfo().apply {
            packageName = context.packageName
            name = StripActivity::class.java.name
            applicationInfo = context.applicationInfo
        })
        val controller = Robolectric.buildActivity(StripActivity::class.java,
                Intent(context, StripActivity::class.java)).setup()
        settle()
        settle()
        capture(controller.get(), "watch_tab_theme_row")
        controller.pause().stop().destroy()
    }

    class StripActivity : SvtfsActivity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            setTheme(R.style.AppTheme_NoActionBar)
            super.onCreate(savedInstanceState)
            val repository = WatchThemeRepository(this)
            val prefs = PreferenceManager.getDefaultSharedPreferences(this)
            val adapter = WatchLooksAdapter(WatchLookThumbnailer(this), profileFor = { look ->
                when (look) {
                    is WatchLook.BuiltIn -> repository.previewProfile(prefs, AppearanceContext.BuiltIn(look.face))
                    is WatchLook.Saved -> look.profile
                    WatchLook.Community -> null
                }
            }, onPick = {}, onFavorite = {})
            adapter.setColors(0xFFF2A65A.toInt(), 0xFF222222.toInt(), 0xFFFFFFFF.toInt())
            adapter.submit(WatchLooks.build(repository.load(), ThemeAppearance.ALLOWED_BASE_FACES, emptySet(),
                    false, AppearanceContext.BuiltIn("poster"), ThemeFavorites(prefs).keys))
            setContentView(RecyclerView(this).apply {
                layoutManager = LinearLayoutManager(context, RecyclerView.HORIZONTAL, false)
                this.adapter = adapter
            })
        }
    }

    private fun drag(list: RecyclerView, from: View, to: View) {
        val startX = from.left + from.width * .5f
        val startY = from.top + from.height * .5f
        // A little past the middle of the other card, on the way there.
        val acrossX = to.left - from.left + if (to.left == from.left) 0f else to.width * .15f
        val acrossY = to.top - from.top + if (to.top == from.top) 0f else to.height * .3f
        val down = SystemClock.uptimeMillis()
        fun send(action: Int, done: Float) {
            val x = startX + acrossX * done
            val y = startY + acrossY * done
            val event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, x, y, 0)
            list.dispatchTouchEvent(event)
            event.recycle()
        }
        send(MotionEvent.ACTION_DOWN, 0f)
        ShadowLooper.idleMainLooper(700, MILLISECONDS)
        for (step in 1..12) {
            send(MotionEvent.ACTION_MOVE, step / 12f)
            ShadowLooper.idleMainLooper(20, MILLISECONDS)
        }
        send(MotionEvent.ACTION_UP, 1f)
        ShadowLooper.idleMainLooper(500, MILLISECONDS)
    }

    private fun shoot(name: String) = withActivity { capture(it, name) }

    private fun withActivity(block: (Activity) -> Unit) {
        val controller = Robolectric.buildActivity(WatchThemesActivity::class.java,
                Intent(context, WatchThemesActivity::class.java)).setup()
        try {
            settle()
            block(controller.get())
        } finally {
            controller.pause().stop().destroy()
        }
    }

    private fun settle() {
        repeat(5) {
            ShadowLooper.idleMainLooper(300, MILLISECONDS)
            Thread.sleep(80)
        }
        ShadowLooper.idleMainLooper()
    }

    private fun capture(activity: Activity, name: String) {
        activity.window.decorView.captureRoboImage(File(OUTPUT, "$name.png").path)
    }

    private companion object {
        val OUTPUT = File(System.getProperty("screenshots.dir") ?: "build/screenshots/mobile")
    }
}
