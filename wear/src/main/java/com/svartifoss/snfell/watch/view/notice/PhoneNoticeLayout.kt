package com.svartifoss.snfell.watch.view.notice

import android.content.Context
import android.content.res.ColorStateList
import android.util.AttributeSet
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.doOnLayout
import androidx.preference.PreferenceManager
import com.svartifoss.snfell.R
import com.svartifoss.snfell.watch.view.panel.PanelBackdropView
import com.svartifoss.snfell.watch.view.panel.WindowTheme
import com.svartifoss.snfell.watch.view.panel.windowThemeWithoutCover

/**
 * The root of `activity_phone_app_notice`, which wears the theme like every other window.
 *
 * The screen belongs to wearutils' `PhoneAppNoticeActivity`, a plain Activity in a submodule, so
 * there is no Compose here and no place to set colours from. Its layout is this app's, though, and
 * the layout dresses itself: the button was blue because blue is the library's own accent.
 */
class PhoneNoticeLayout @JvmOverloads constructor(
        context: Context,
        attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    override fun onFinishInflate() {
        super.onFinishInflate()
        val theme = windowThemeWithoutCover(
                context, PreferenceManager.getDefaultSharedPreferences(context))
        dress(theme)

        val screen = theme.screen ?: return
        val ground = PanelBackdropView(context)
        addView(ground, 0, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        ground.render(screen.overlay, screen.triad, screen.backdrop, screen.albumArt)
        ground.doOnLayout { ground.settleGround()?.let { dress(theme.copy(ground = it.reading)) } }
    }

    private fun dress(theme: WindowTheme) {
        findViewById<TextView>(R.id.notice_description).setTextColor(theme.ink.toArgb())
        findViewById<Button>(R.id.notice_button).apply {
            backgroundTintList = ColorStateList.valueOf(theme.primary.toArgb())
            setTextColor(theme.onPrimary.toArgb())
        }
        findViewById<ProgressBar>(R.id.progress).indeterminateTintList =
                ColorStateList.valueOf(theme.accent.toArgb())
    }
}
