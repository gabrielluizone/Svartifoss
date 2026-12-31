package com.svartifoss.snfell.watch.view.guide

import android.content.SharedPreferences
import android.view.View
import android.view.ViewStub
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import com.svartifoss.snfell.watch.theme.LocalWatchUiFontFamily
import com.svartifoss.snfell.watch.theme.watchUiFontFamily

/**
 * The lesson over the player ([GestureLesson]): its page, its view and how it comes and goes.
 *
 * The view is made only when the lesson opens, so whoever has been through it never pays for it.
 */
internal class LessonOverlay(
        private val stub: ViewStub,
        private val preferences: SharedPreferences,
        /** The player's colour at the moment, which is also what "How to use" shows. */
        private val accent: () -> Int,
        /** Whether the system has a question about notifications to ask once this ends. */
        private val asksNext: () -> Boolean,
        /** True when the lesson was finished or skipped, false when the person went back out. */
        private val onClosed: (completed: Boolean) -> Unit
) {
    var isOpen = false
        private set

    private var pages by mutableStateOf(emptyList<GuidePage>())
    private var page by mutableIntStateOf(0)
    private var shownAccent by mutableIntStateOf(0)
    private var view: ComposeView? = null

    fun open(pages: List<GuidePage>) {
        isOpen = true
        page = 0
        this.pages = pages
        shownAccent = accent()
        val view = view ?: inflate().also { view = it }
        // A little late, so that it comes over a settled screen and not over the app's own
        // entrance. It takes the touches from the moment it is there.
        view.alpha = 0f
        view.visibility = View.VISIBLE
        view.animate().alpha(1f).setStartDelay(400).setDuration(300).start()
    }

    /** The controls changed while it was open, which on a new install is when the phone answers. */
    fun update(pages: List<GuidePage>) {
        if (!isOpen) return
        this.pages = pages
        page = page.coerceIn(pages.indices)
    }

    /** The player's colour changed under it: a cover arrived, or the phone sent its accent. */
    fun updateAccent() {
        if (isOpen) shownAccent = accent()
    }

    /** Bright text would burn in on the always-on screen. It is back with the wrist. */
    fun hideInAmbient(ambient: Boolean) {
        if (!isOpen) return
        view?.alpha = 1f
        view?.visibility = if (ambient) View.GONE else View.VISIBLE
    }

    /** One page back, and out from the first one. The lesson is offered again next time then. */
    fun back() {
        if (page > 0) page-- else close(completed = false)
    }

    private fun next() {
        if (page < pages.lastIndex) page++ else close(completed = true)
    }

    /** Past every gesture, but never past what the system's question is for. */
    private fun skip() {
        if (asksNext()) page = pages.lastIndex else close(completed = true)
    }

    private fun close(completed: Boolean) {
        if (!isOpen) return
        isOpen = false
        view?.let { view ->
            view.animate().cancel()
            view.animate().alpha(0f).setStartDelay(0).setDuration(200).withEndAction {
                // Reopened from the launcher while it was fading out: it stays.
                if (!isOpen) view.visibility = View.GONE
            }.start()
        }
        onClosed(completed)
    }

    private fun inflate(): ComposeView = (stub.inflate() as ComposeView).apply {
        setContent {
            CompositionLocalProvider(LocalWatchUiFontFamily provides watchUiFontFamily(preferences)) {
                GestureLesson(pages, page, Color(shownAccent), asksNext(),
                        onSkip = ::skip, onBack = ::back, onNext = ::next)
            }
        }
    }
}
