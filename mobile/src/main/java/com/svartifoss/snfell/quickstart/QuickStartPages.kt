package com.svartifoss.snfell.quickstart

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.svartifoss.snfell.R

/** One page of the quick start: a picture, a title and a few sentences. */
data class QuickStartPage(
        @DrawableRes val icon: Int,
        @StringRes val title: Int,
        @StringRes val description: Int
)

/**
 * The quick start's pages, in order: what Svartifoss is, connecting the watch, the first gestures
 * on the watch, where the look and the controls are changed, and what comes next. Short on
 * purpose; the help screen has the rest. The gestures named on the third page are the factory ones
 * (DefaultControls), so a change there is a change here.
 */
object QuickStartPages {

    /**
     * @param setupPending whether the phone still lacks something the setup check asks for, in
     *        which case the last page says that the check comes next, as it does
     */
    fun pages(setupPending: Boolean): List<QuickStartPage> = listOf(
            QuickStartPage(R.drawable.ic_watch_player, R.string.quick_start_welcome_title,
                    R.string.quick_start_welcome_desc),
            QuickStartPage(R.drawable.ic_devices_wearables, R.string.quick_start_connect_title,
                    R.string.quick_start_connect_desc),
            QuickStartPage(R.drawable.ic_swipe_directions, R.string.quick_start_wrist_title,
                    R.string.quick_start_wrist_desc),
            QuickStartPage(R.drawable.ic_palette, R.string.quick_start_yours_title,
                    R.string.quick_start_yours_desc),
            QuickStartPage(R.drawable.ic_check_circle, R.string.quick_start_ready_title,
                    if (setupPending) R.string.quick_start_ready_setup_desc
                    else R.string.quick_start_ready_play_desc))
}
