package com.svartifoss.snfell.screenshots

import android.app.Activity
import android.app.Application
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.widget.TextView
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.viewpager2.widget.ViewPager2
import com.github.takahirom.roborazzi.captureRoboImage
import com.google.android.material.button.MaterialButton
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.AppearanceContext
import com.svartifoss.snfell.common.FavoriteThemes
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.view.watchface.sample.SampleSong
import com.svartifoss.snfell.view.watchface.sample.SampleSongChoice
import com.svartifoss.snfell.view.watchface.theme.CommunityGalleryView
import com.svartifoss.snfell.view.watchface.theme.OnlineThemesActivity
import com.svartifoss.snfell.view.watchface.theme.ThemeFavorites
import com.svartifoss.snfell.view.watchface.theme.WatchThemeRepository
import com.svartifoss.snfell.view.watchface.theme.WatchThemesActivity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.util.concurrent.TimeUnit.MILLISECONDS

/**
 * Choosing a watch theme on the phone: the four views of Watch themes, and the large preview that a
 * tap opens, where only the Apply button puts a theme on the watch. Pictures go to
 * `build/screenshots/mobile/`, see [PhoneScreensScreenshotTest].
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w393dp-h852dp-xhdpi")
class WatchThemesScreenshotTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val prefs get() = PreferenceManager.getDefaultSharedPreferences(context)
    private val onTheWatch get() = ThemeAppearance.resolve(prefs)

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

    @Before
    fun seed() {
        val repository = WatchThemeRepository(context)
        val ids = listOf("Night drive" to "poster", "Gym with a long name to cut" to "expressive",
                "Rain" to "studio").map { (name, face) -> repository.create(name, face, prefs).id }
        ThemeFavorites(prefs).save(listOf("poster", "custom:${ids[0]}", "verse"))
        repository.applyBuiltIn(prefs, "poster")
    }

    @Test
    fun views() = CommunityGalleryView.values().forEach { shoot(it, "watch_themes_${it.preferenceValue}") }

    @Test
    @Config(qualifiers = "+night")
    fun viewsDark() =
            CommunityGalleryView.values().forEach { shoot(it, "watch_themes_${it.preferenceValue}_dark") }

    /** A small phone, and one whose owner made everything larger. */
    @Test
    @Config(qualifiers = "w320dp-h640dp-xhdpi")
    fun viewsNarrow() =
            CommunityGalleryView.values().forEach { shoot(it, "watch_themes_${it.preferenceValue}_narrow") }

    @Test
    @Config(qualifiers = "w360dp-h740dp-xhdpi")
    fun viewsLargeText() {
        RuntimeEnvironment.setFontScale(1.5f)
        CommunityGalleryView.values().forEach { shoot(it, "watch_themes_${it.preferenceValue}_large_text") }
    }

    @Test
    @Config(qualifiers = "w852dp-h393dp-land-xhdpi")
    fun gridOnItsSide() = shoot(CommunityGalleryView.GRID, "watch_themes_grid_land")

    @Test
    fun large() = shootLarge("")

    @Test
    @Config(qualifiers = "+night")
    fun largeDark() = shootLarge("_dark")

    @Test
    @Config(qualifiers = "w320dp-h568dp-xhdpi")
    fun largeNarrow() {
        RuntimeEnvironment.setFontScale(1.5f)
        shootLarge("_narrow")
    }

    @Test
    @Config(qualifiers = "w852dp-h393dp-land-xhdpi")
    fun largeOnItsSide() = shootLarge("_land")

    /** A tap opens the theme and a swipe the one after it, and the watch keeps the one it had. */
    @Test
    fun lookingAppliesNothing() = withActivity { activity ->
        val before = prefs.all
        val dialog = open(activity, "Night drive")
        assertEquals("Night drive", dialog.text(R.id.compare_name))
        dialog.turnTo(2)
        assertEquals("Verse", dialog.text(R.id.compare_name))
        for (surface in listOf(R.id.compare_surface_aod, R.id.compare_surface_quick_panel,
                R.id.compare_surface_player)) {
            dialog.findViewById<View>(surface).performClick()
            settle()
        }
        dialog.findViewById<View>(R.id.compare_back).performClick()
        settle()
        assertFalse(dialog.isShowing)
        assertEquals(before, prefs.all)
        assertEquals("poster", (onTheWatch as AppearanceContext.BuiltIn).baseFace)
    }

    /** The swipe itself, which a click on a page or the scroll of the row below must not take. */
    @Test
    fun aSwipeGoesToTheNextTheme() = withActivity { activity ->
        val dialog = open(activity, "Night drive")
        dialog.swipe(from = .75f, to = .2f)
        assertEquals("Verse", dialog.text(R.id.compare_name))
        dialog.swipe(from = .25f, to = .8f)
        dialog.swipe(from = .25f, to = .8f)
        assertEquals("Poster", dialog.text(R.id.compare_name))
        assertEquals("poster", (onTheWatch as AppearanceContext.BuiltIn).baseFace)
    }

    /** Apply is what puts the theme on. The window stays, and its button says that it is done. */
    @Test
    fun onlyApplyApplies() = withActivity { activity ->
        val dialog = open(activity, "Night drive")
        val apply = dialog.findViewById<MaterialButton>(R.id.compare_apply)
        assertTrue(apply.isEnabled)
        apply.performClick()
        settle()
        val applied = onTheWatch as AppearanceContext.Custom
        assertEquals("Night drive",
                WatchThemeRepository(context).load().first { it.id == applied.themeId }.name)
        assertTrue(dialog.isShowing)
        assertFalse(apply.isEnabled)
        assertEquals(context.getString(R.string.watch_theme_compare_applied), apply.text.toString())
        capture(dialog, "watch_theme_large_applied")
        dialog.turnTo(0)
        assertTrue(apply.isEnabled)
        dialog.dismiss()
        settle()
        val cards = cards(activity)
        assertEquals(listOf("Night drive"), cards.filter { it.isSelected }.map(::nameOn))
    }

    /** The covers turn for every theme together, from the large preview or from the list, and a
     *  theme is never changed by it. */
    @Test
    fun oneCoverForAll() = withActivity { activity ->
        val before = prefs.all
        val first = SampleSongChoice.current(context)
        val dialog = open(activity, "Night drive")
        dialog.findViewById<View>(R.id.compare_cover).performClick()
        settle()
        assertEquals(first.next, SampleSongChoice.current(context))
        capture(dialog, "watch_theme_large_cover")
        dialog.dismiss()
        settle()
        capture(activity.window.decorView, "watch_themes_cover")
        activity.findViewById<RecyclerView>(R.id.theme_list).scrollToPosition(0)
        settle()
        activity.findViewById<View>(R.id.theme_cover).performClick()
        settle()
        assertEquals(first.next.next, SampleSongChoice.current(context))
        capture(activity.window.decorView, "watch_themes_cover_next")
        assertEquals(before, prefs.all)
    }

    /** The star of the large preview changes the favorites and leaves the theme in front. */
    @Test
    fun starringKeepsThePage() = withActivity { activity ->
        val dialog = open(activity, "Verse")
        dialog.findViewById<View>(R.id.compare_favorite).performClick()
        settle()
        assertEquals("Verse", dialog.text(R.id.compare_name))
        val stored = FavoriteThemes.parse(prefs.getString(MiscPreferences.WEAR_FAVORITE_THEMES.key, null))
        assertFalse("verse" in stored)
        assertEquals(2, stored.size)
    }

    /** The back arrow and the title stand where the ones of Community themes do. */
    @Test
    fun barMatchesCommunityThemes() {
        fun places(type: Class<out Activity>, ids: List<Int>): List<List<Int>> {
            val controller = Robolectric.buildActivity(type, Intent(context, type)).setup()
            settle()
            val places = ids.map { id ->
                val view = controller.get().findViewById<View>(id)
                val at = IntArray(2).also(view::getLocationInWindow)
                listOf(at[0], at[1], view.height)
            }
            controller.pause().stop().destroy()
            return places
        }
        assertEquals(
                places(OnlineThemesActivity::class.java,
                        listOf(R.id.community_gallery_back, R.id.community_gallery_title)),
                places(WatchThemesActivity::class.java,
                        listOf(R.id.button_back, R.id.watch_themes_title)))
    }

    /** The choice outlives a test, and every other picture is taken on the first cover. */
    @After
    fun firstCover() = SampleSongChoice.choose(context, SampleSong.FIRST)

    private fun shoot(view: CommunityGalleryView, name: String) {
        use(view)
        withActivity { capture(it.window.decorView, name) }
    }

    private fun shootLarge(suffix: String) = withActivity { activity ->
        val dialog = open(activity, "Night drive")
        capture(dialog, "watch_theme_large$suffix")
        dialog.findViewById<View>(R.id.compare_surface_aod).performClick()
        settle()
        capture(dialog, "watch_theme_large_aod$suffix")
        dialog.findViewById<View>(R.id.compare_surface_quick_panel).performClick()
        settle()
        capture(dialog, "watch_theme_large_quick_panel$suffix")
        // Back at the first theme, which is the one that is on.
        dialog.findViewById<View>(R.id.compare_surface_player).performClick()
        dialog.turnTo(0)
        capture(dialog, "watch_theme_large_in_use$suffix")
    }

    private fun use(view: CommunityGalleryView) {
        prefs.edit().putString(CommunityGalleryView.WATCH_THEMES_PREFERENCE_KEY, view.preferenceValue).commit()
    }

    private fun cards(activity: Activity): List<View> {
        val list = activity.findViewById<RecyclerView>(R.id.theme_list)
        return (0 until list.childCount).mapNotNull { list.getChildAt(it).findViewById(R.id.theme_card) }
    }

    private fun nameOn(card: View): String =
            card.findViewById<TextView>(R.id.theme_name).text.toString()

    private fun open(activity: Activity, name: String): Dialog {
        if (cards(activity).none { nameOn(it) == name }) {
            // Past the theme that is on, the two buttons and the heading.
            activity.findViewById<RecyclerView>(R.id.theme_list).scrollToPosition(FIRST_FAVORITE + 1)
            settle()
        }
        cards(activity).first { nameOn(it) == name }.performClick()
        settle()
        return ShadowDialog.getLatestDialog()
    }

    private fun Dialog.text(id: Int): String = findViewById<TextView>(id).text.toString()

    private fun Dialog.turnTo(index: Int) {
        findViewById<ViewPager2>(R.id.compare_pager).setCurrentItem(index, false)
        settle()
    }

    /** Across the watch, from one share of the width to another. */
    private fun Dialog.swipe(from: Float, to: Float) {
        val window = window!!.decorView
        val pager = findViewById<View>(R.id.compare_pager)
        val at = IntArray(2).also(pager::getLocationInWindow)
        val y = at[1] + pager.height / 2f
        val down = SystemClock.uptimeMillis()
        fun send(action: Int, share: Float) {
            val event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, window.width * share, y, 0)
            window.dispatchTouchEvent(event)
            event.recycle()
        }
        send(MotionEvent.ACTION_DOWN, from)
        for (step in 1..10) {
            ShadowLooper.idleMainLooper(20, MILLISECONDS)
            send(MotionEvent.ACTION_MOVE, from + (to - from) * step / 10f)
        }
        send(MotionEvent.ACTION_UP, to)
        settle()
    }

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

    /** Lets every picture in the list draw: one after each frame. */
    private fun settle() {
        repeat(5) {
            ShadowLooper.idleMainLooper(400, MILLISECONDS)
            Thread.sleep(80)
        }
        ShadowLooper.idleMainLooper()
    }

    /** Roborazzi looks a view up in the activity's window, where a dialog's is not found. */
    private fun capture(dialog: Dialog, name: String) {
        val view = dialog.window!!.decorView
        val picture = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(picture))
        OUTPUT.mkdirs()
        File(OUTPUT, "$name.png").outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun capture(view: View, name: String) {
        view.captureRoboImage(File(OUTPUT, "$name.png").path)
    }

    private companion object {
        val OUTPUT = File(System.getProperty("screenshots.dir") ?: "build/screenshots/mobile")

        /** Its place in the list, after what is on the watch and the heading of the favorites. */
        const val FIRST_FAVORITE = 2
    }
}
