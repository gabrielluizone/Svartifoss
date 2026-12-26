package com.svartifoss.snfell.watch.view.shortcut

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import android.os.Bundle
import android.os.Vibrator
import android.view.KeyEvent
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.preference.PreferenceManager
import androidx.wear.activity.ConfirmationActivity
import androidx.wear.compose.material3.SwipeToDismissBox
import androidx.wear.input.WearableButtons
import com.matejdro.wearutils.miscutils.VibratorCompat
import com.matejdro.wearutils.preferences.definition.Preferences
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.proto.ShortcutPlayMode
import com.svartifoss.snfell.watch.communication.CustomListItemWithIcon
import com.svartifoss.snfell.watch.communication.PhoneConnection
import com.svartifoss.snfell.watch.communication.ShortcutPlayRequest
import com.svartifoss.snfell.watch.communication.UiOpenServiceConnection
import com.svartifoss.snfell.watch.communication.WatchMusicService
import com.svartifoss.snfell.watch.input.PinchGestures
import com.svartifoss.snfell.watch.config.ButtonAction
import com.svartifoss.snfell.watch.theme.LocalWatchUiFontFamily
import com.svartifoss.snfell.watch.theme.WatchTheme
import com.svartifoss.snfell.watch.theme.watchUiFontFamily
import com.svartifoss.snfell.watch.util.WatchLanguage
import com.svartifoss.snfell.watch.util.giveWayInAmbient
import com.svartifoss.snfell.watch.view.panel.AlbumPaletteCache
import com.svartifoss.snfell.watch.view.panel.PanelAppearanceResolver
import com.svartifoss.snfell.watch.view.panel.PanelTriad
import dagger.hilt.android.AndroidEntryPoint
import java.lang.ref.WeakReference
import javax.inject.Inject

/**
 * A streaming shortcut's screen on its own, for the two places that have no list underneath to
 * return to: the Shortcuts Tile and the quick panel's rows. The menu shows the same content inside
 * itself instead (see `MenuScreen`), so a swipe there goes back to the list rather than out.
 *
 * Two ways to finish, chosen by the caller. Opened from the player ([EXTRA_EXECUTE] false) it is a
 * picker: the choice goes back as a result and the player's view model starts it, the way every
 * other pick does, with its error handling. Opened from the Tile there is no player to hand it to,
 * so it starts the shortcut itself through [ShortcutPlayRequest].
 */
@AndroidEntryPoint
class ShortcutDetailActivity : ComponentActivity() {

    @Inject lateinit var phoneConnection: PhoneConnection

    // ComponentActivity, so AppCompat's pre-33 locale backport would skip this screen - see
    // WatchLanguage, same as the queue and menu screens.
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(WatchLanguage.attach(newBase))
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        PinchGestures.noteUserInteraction()
    }

    @Volatile private var finishCalled = false
    private var closeKeycode = -1
    private var detail by mutableStateOf<ShortcutDetailUi?>(null)

    // Opaque window, so whatever was underneath is stopped - hold the service from here too, the
    // way the queue, menu and face picker do, so the phone connection stays up while it is open.
    private val serviceConnection = UiOpenServiceConnection(lifecycle)

    override fun onStart() {
        super.onStart()
        bindService(Intent(this, WatchMusicService::class.java), serviceConnection, BIND_AUTO_CREATE)
    }

    override fun onStop() {
        super.onStop()
        unbindService(serviceConnection)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        giveWayInAmbient(::safeFinish)

        val entryId = intent.getStringExtra(EXTRA_ENTRY_ID)?.takeIf { it.isNotBlank() }
        if (entryId == null) {
            safeFinish()
            return
        }
        val execute = intent.getBooleanExtra(EXTRA_EXECUTE, false)
        detail = ShortcutDetailUi(
                entryId = entryId,
                title = intent.getStringExtra(EXTRA_TITLE).orEmpty(),
                subtitle = intent.getStringExtra(EXTRA_SUBTITLE),
                shuffleable = intent.getBooleanExtra(EXTRA_SHUFFLEABLE, false),
                creator = intent.getStringExtra(EXTRA_CREATOR),
                description = intent.getStringExtra(EXTRA_DESCRIPTION))
                .let { CoverHandoff.take(it) }
        findCloseButton()

        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        val appearance = ThemeAppearance.resolve(prefs)
        val accentSource = PanelAppearanceResolver.accentSource(prefs, appearance)
        // With no cover to take a colour from, follow the player underneath.  In particular this
        // must go through the same treatment/Normal-colour/Tone pipeline as the player: reading
        // the raw palette here used the old sage fallback for a shortcut launched directly from a
        // Tile, even when the current face was configured with a different accent.
        val themeAccent = PanelAppearanceResolver.parseHexColorOrNull(
                Preferences.getString(prefs, MiscPreferences.WEAR_PHONE_ACCENT_COLOR))
                ?: getColor(R.color.theme_accent)
        val needSeed = PanelAppearanceResolver.materialSeedNeeded(prefs, appearance)
        val rawTriad = AlbumPaletteCache.get(phoneConnection.albumArt.value, accentSource, needSeed)
                ?: PanelTriad(
                        themeAccent,
                        PanelAppearanceResolver.albumToneFallback(themeAccent, .42f),
                        PanelAppearanceResolver.albumToneFallback(themeAccent, .68f))
        val fallbackAccent = PanelAppearanceResolver.globalTriad(
                prefs, appearance, rawTriad, themeAccent).primary

        setContent {
            // The connection is established in onStart, after this Activity's onCreate.  Reading
            // albumArt above seeds the first frame, but observing it here is what replaces the
            // static phone accent with the now-playing cover's accent once that first state lands.
            val playingArt by phoneConnection.albumArt.observeAsState()
            var displayedFallbackAccent by remember { mutableStateOf(Color(fallbackAccent)) }
            LaunchedEffect(playingArt, accentSource) {
                PanelAppearanceResolver.albumTriad(
                        playingArt, accentSource, themeAccent, needSeed) { triad ->
                    displayedFallbackAccent = Color(PanelAppearanceResolver.globalTriad(
                            prefs, appearance, triad, themeAccent).primary)
                }
            }
            // The saved list fills in whatever the caller could not pass: the Tile knows a
            // shortcut's name but not its cover, and the cover can also land after the screen
            // opened (the phone fetches it in the background when the opt-in lookup is on).
            val shortcuts by phoneConnection.streamingShortcuts.observeAsState()
            val listed = shortcuts?.items?.firstOrNull { it.listItem.entryId == entryId }
            val current = detail ?: ShortcutDetailUi(entryId, "", null, false)
            val shown = if (listed == null) current else current.copy(
                    title = current.title.ifBlank { listed.listItem.entryTitle },
                    subtitle = current.subtitle ?: listed.listItem.entrySubtitle
                            .takeIf { listed.listItem.hasEntrySubtitle() },
                    creator = current.creator ?: listed.listItem.entryCreator
                            .takeIf { listed.listItem.hasEntryCreator() },
                    description = current.description ?: listed.listItem.entryDescription
                            .takeIf { listed.listItem.hasEntryDescription() },
                    shuffleable = current.shuffleable ||
                            (listed.listItem.hasShuffleable() && listed.listItem.shuffleable),
                    cover = current.cover ?: listed.icon,
                    mark = current.mark ?: listed.mark)

            val tracksSource = remember {
                ShortcutTracksSource(phoneConnection.shortcutTracks) { link, explicit, id ->
                    phoneConnection.requestShortcutTracks(link, explicit, id)
                }
            }
            val tracks = rememberShortcutTracks(tracksSource, shown.entryId)

            var dismissed by remember { mutableStateOf(false) }
            CompositionLocalProvider(LocalWatchUiFontFamily provides watchUiFontFamily(prefs)) {
                SwipeToDismissBox(onDismissed = {
                    if (!dismissed) {
                        dismissed = true
                        safeFinish()
                    }
                }) { isBackground ->
                    if (!isBackground) {
                        ShortcutDetailContent(
                                detail = shown,
                                accentSource = accentSource,
                                fallbackAccent = displayedFallbackAccent,
                                onPlay = { mode -> choose(shown.entryId, mode, execute) },
                                onOpenOnPhone = { openOnPhone(shown.entryId) },
                                tracks = tracks.state,
                                onShowTracks = tracks.show,
                                // The song inside its playlist, through the same path as Play.
                                onPlayTrack = { row ->
                                    choose(row.entryId, ShortcutPlayMode.IN_ORDER, execute)
                                })
                    }
                }
            }
        }
    }

    private fun choose(entryId: String, mode: ShortcutPlayMode, execute: Boolean) {
        buzz()
        if (execute) {
            ShortcutPlayRequest.start(this, entryId, mode)
        }
        setResult(RESULT_OK, Intent()
                .putExtra(RESULT_EXTRA_ENTRY_ID, entryId)
                .putExtra(RESULT_EXTRA_PLAY_MODE, mode.number))
        safeFinish()
    }

    private fun openOnPhone(entryId: String) {
        buzz()
        ShortcutPlayRequest.openOnPhone(this, entryId)
        showContinueOnPhone(this)
        safeFinish()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val isStemKey = keyCode == KeyEvent.KEYCODE_STEM_PRIMARY ||
                keyCode in KeyEvent.KEYCODE_STEM_1..KeyEvent.KEYCODE_STEM_3
        if (!isStemKey) {
            return super.onKeyDown(keyCode, event)
        }
        // The same split the menu makes: the button furthest from the hand closes, any other one
        // takes the primary action - here, Play.
        val shown = detail
        if (keyCode == closeKeycode || shown == null) {
            safeFinish()
        } else {
            choose(shown.entryId, ShortcutPlayMode.IN_ORDER,
                    intent.getBooleanExtra(EXTRA_EXECUTE, false))
        }
        return true
    }

    private fun buzz() {
        val preferences = PreferenceManager.getDefaultSharedPreferences(this)
        if (!Preferences.getBoolean(preferences, MiscPreferences.HAPTIC_FEEDBACK)) {
            return
        }
        VibratorCompat.vibrate(getSystemService(Context.VIBRATOR_SERVICE) as Vibrator, 50)
    }

    /** See MenuActivity.findCloseButton - the same lowest-Y heuristic. */
    private fun findCloseButton() {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.N) {
            return
        }
        if (WearableButtons.getButtonCount(this) <= 1) {
            return
        }
        closeKeycode = (KeyEvent.KEYCODE_STEM_1..KeyEvent.KEYCODE_STEM_3)
                .mapNotNull { WearableButtons.getButtonInfo(this, it) }
                .minByOrNull { it.y }?.keycode ?: -1
    }

    private fun safeFinish() {
        if (!finishCalled) {
            finishCalled = true
            window.decorView.visibility = View.INVISIBLE
            finish()
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    /**
     * The cover and the app's glyph, handed across the activity boundary by reference.
     *
     * A Bitmap does not belong in an Intent - a 480px cover is most of the Binder transaction
     * limit - and both callers already hold it decoded. Weak, so a screen that is never opened
     * cannot keep a cover alive; when it has gone, the saved list supplies it instead.
     */
    private object CoverHandoff {
        private var entryId: String? = null
        private var cover: WeakReference<Bitmap>? = null
        private var mark: WeakReference<Bitmap>? = null

        fun put(detail: ShortcutDetailUi) {
            entryId = detail.entryId
            cover = detail.cover?.let(::WeakReference)
            mark = detail.mark?.let(::WeakReference)
        }

        /** [detail] with whatever pictures were handed over for it. */
        fun take(detail: ShortcutDetailUi): ShortcutDetailUi {
            val matches = entryId == detail.entryId
            val picture = cover?.get()?.takeIf { matches && !it.isRecycled }
            val appMark = mark?.get()?.takeIf { matches && !it.isRecycled }
            entryId = null
            cover = null
            mark = null
            return detail.copy(cover = picture, mark = appMark)
        }
    }

    companion object {
        const val EXTRA_ENTRY_ID = "com.svartifoss.snfell.watch.shortcut.ENTRY_ID"
        const val EXTRA_TITLE = "com.svartifoss.snfell.watch.shortcut.TITLE"
        const val EXTRA_SUBTITLE = "com.svartifoss.snfell.watch.shortcut.SUBTITLE"
        const val EXTRA_CREATOR = "com.svartifoss.snfell.watch.shortcut.CREATOR"
        const val EXTRA_DESCRIPTION = "com.svartifoss.snfell.watch.shortcut.DESCRIPTION"
        const val EXTRA_SHUFFLEABLE = "com.svartifoss.snfell.watch.shortcut.SHUFFLEABLE"
        const val EXTRA_EXECUTE = "com.svartifoss.snfell.watch.shortcut.EXECUTE"

        const val RESULT_EXTRA_ENTRY_ID = "EntryId"
        const val RESULT_EXTRA_PLAY_MODE = "PlayMode"

        /** The intent that opens [detail]'s screen; [execute] makes it start the pick itself. */
        fun intentFor(context: Context, detail: ShortcutDetailUi, execute: Boolean): Intent {
            CoverHandoff.put(detail)
            return Intent(context, ShortcutDetailActivity::class.java)
                    .putExtra(EXTRA_ENTRY_ID, detail.entryId)
                    .putExtra(EXTRA_TITLE, detail.title)
                    .putExtra(EXTRA_SUBTITLE, detail.subtitle)
                    .putExtra(EXTRA_CREATOR, detail.creator)
                    .putExtra(EXTRA_DESCRIPTION, detail.description)
                    .putExtra(EXTRA_SHUFFLEABLE, detail.shuffleable)
                    .putExtra(EXTRA_EXECUTE, execute)
        }

        /** The play mode a result carries, [ShortcutPlayMode.AS_SAVED] for anything unreadable. */
        fun playModeOf(data: Intent?): ShortcutPlayMode =
                ShortcutPlayMode.forNumber(
                        data?.getIntExtra(RESULT_EXTRA_PLAY_MODE, ShortcutPlayMode.AS_SAVED.number)
                                ?: ShortcutPlayMode.AS_SAVED.number)
                        ?: ShortcutPlayMode.AS_SAVED
    }
}

/**
 * The system's "continue on your phone" confirmation, shown after a shortcut was sent to the
 * phone to be opened there - the standard Wear OS answer to a tap whose result appears on another
 * device, so the wrist does not look as though nothing happened.
 */
fun showContinueOnPhone(context: Context) {
    // Started from the screen that is closing, so it lands in that screen's task: from the Tile,
    // the trampoline's own excluded task, rather than bringing the player's task forward.
    context.startActivity(Intent(context, ConfirmationActivity::class.java)
            .putExtra(ConfirmationActivity.EXTRA_ANIMATION_TYPE,
                    ConfirmationActivity.OPEN_ON_PHONE_ANIMATION)
            .putExtra(ConfirmationActivity.EXTRA_MESSAGE,
                    context.getString(R.string.shortcut_continue_on_phone)))
}

/**
 * This menu entry as its shortcut screen shows it, started through [entryId] - the entry's remote
 * URI, which the phone's shortcut path plays the same way it plays a row of the shortcut list.
 *
 * Only cover art becomes the cover: the entry's icon is otherwise its player's mark or a generic
 * glyph, which as a backdrop would be a smeared logo. The app's glyph for "Open on phone" is the
 * one the phone sent for that purpose ([ButtonAction.appMark]), never the entry's icon, which can
 * be the watch's own stand-in for an icon that did not arrive.
 */
fun ButtonAction.toShortcutDetail(entryId: String): ShortcutDetailUi = ShortcutDetailUi(
        entryId = entryId,
        title = title.orEmpty(),
        subtitle = shortcutSubtitle,
        shuffleable = shortcutShuffleable,
        creator = shortcutCreator,
        description = shortcutDescription,
        cover = if (isCoverArt) (icon as? BitmapDrawable)?.bitmap else null,
        mark = appMark)

/** A row of the shortcut list as its screen shows it. */
fun CustomListItemWithIcon.toShortcutDetail(): ShortcutDetailUi = ShortcutDetailUi(
        entryId = listItem.entryId,
        title = listItem.entryTitle,
        subtitle = listItem.entrySubtitle.takeIf { listItem.hasEntrySubtitle() && it.isNotBlank() },
        shuffleable = listItem.hasShuffleable() && listItem.shuffleable,
        creator = listItem.entryCreator.takeIf { listItem.hasEntryCreator() && it.isNotBlank() },
        description = listItem.entryDescription
                .takeIf { listItem.hasEntryDescription() && it.isNotBlank() },
        cover = icon,
        mark = mark)
