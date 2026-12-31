package com.svartifoss.snfell.watch.view.guide

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.content.IntentCompat
import androidx.preference.PreferenceManager
import com.svartifoss.snfell.watch.communication.PhoneConnection
import com.svartifoss.snfell.watch.communication.UiOpenServiceConnection
import com.svartifoss.snfell.watch.communication.WatchMusicService
import com.svartifoss.snfell.watch.input.PinchGestures
import com.svartifoss.snfell.watch.theme.LocalWatchUiFontFamily
import com.svartifoss.snfell.watch.theme.watchUiFontFamily
import com.svartifoss.snfell.watch.util.WatchLanguage
import com.svartifoss.snfell.watch.util.giveWayInAmbient
import com.svartifoss.snfell.watch.view.panel.rememberWindowTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * "How to use", at the end of the actions menu: the lesson for whoever skipped it or forgot it.
 *
 * The player hands over what to show ([open]), because it is the one that knows the controls in use
 * now, which are not the same with music and without.
 */
@AndroidEntryPoint
internal class GestureHelpActivity : ComponentActivity() {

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

    // This window is opaque, so the player underneath is stopped and unbinds the service.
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
        giveWayInAmbient(::close)

        @Suppress("UNCHECKED_CAST")
        val sections = IntentCompat.getSerializableExtra(
                intent, EXTRA_SECTIONS, ArrayList::class.java) as? List<GuidePage> ?: emptyList()
        val prefs = PreferenceManager.getDefaultSharedPreferences(this)

        setContent {
            CompositionLocalProvider(LocalWatchUiFontFamily provides watchUiFontFamily(prefs)) {
                GestureHelpScreen(
                        sections,
                        rememberWindowTheme(
                                prefs, phoneConnection.albumArt, phoneConnection.backdropArt),
                        ::close)
            }
        }
    }

    private fun close() {
        if (isFinishing) return
        // Hidden first, so the emptied window does not flash on the way back to the player.
        window.decorView.visibility = View.INVISIBLE
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    companion object {
        private const val EXTRA_SECTIONS = "Sections"

        fun open(context: Context, sections: List<GuidePage>) = context.startActivity(
                Intent(context, GestureHelpActivity::class.java)
                        .putExtra(EXTRA_SECTIONS, ArrayList(sections)))
    }
}
