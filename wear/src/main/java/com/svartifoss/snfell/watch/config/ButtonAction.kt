package com.svartifoss.snfell.watch.config

import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import com.svartifoss.snfell.common.IconInk

data class ButtonAction(
        val key: String,
        val icon: Drawable?,
        val title: String? = null,
        /** Monochrome glyphs follow the destination surface; artwork keeps its own colours. */
        val iconTintable: Boolean = true,
        /** The colour picked on the phone for a template glyph. Null takes the surface's own. */
        val iconInk: IconInk? = null,
        /** Optional safe deep link opened on the paired phone through Wear RemoteIntent. */
        val remoteUri: String? = null,
        /** True only for genuine fetched cover art (e.g. a streaming shortcut's cached
         *  thumbnail) - never a generic app-launcher icon - eligible to fill a whole
         *  quick-panel pill's background. */
        val isCoverArt: Boolean = false,
        /** Signed milliseconds this action moves playback by, when the phone said - the
         *  skip/reverse-by-seconds actions. Lets the press be drawn at once; see
         *  `MusicViewModel.applyOptimisticSeek`. Null for everything else, and for any action
         *  from a phone build that predates it. */
        val seekOffsetMs: Long? = null,
        /** For an entry that starts one streaming destination (a saved shortcut, the account's
         *  liked songs): its service and kind, shown on that destination's own screen. Its
         *  presence is what lets a pick from the actions menu open that screen - see
         *  `ShortcutScreenPolicy`. Null for everything else and for older phone builds. */
        val shortcutSubtitle: String? = null,
        /** Alongside [shortcutSubtitle]: whether that screen offers Shuffle beside Play. */
        val shortcutShuffleable: Boolean = false,
        /** Optional public link-preview byline for the shortcut's own screen. */
        val shortcutCreator: String? = null,
        /** Optional public link-preview description for the shortcut's own screen. */
        val shortcutDescription: String? = null,
        /** Whether the user starred this actions-menu entry for the quick panel's favourites
         *  block. Only meaningful for entries of the actions menu; false from a phone build that
         *  predates the flag, which is the same as nothing being starred. */
        val inQuickPanel: Boolean = false,
        /** For a streaming destination: the status-bar glyph of the app it opens in, a white
         *  template the phone learned from that app's notifications - drawn on the destination's
         *  own screen beside "Open on phone". Null when the phone has not learned it, and from
         *  older phone builds. */
        val appMark: Bitmap? = null,
        /** Set on a previous or next button that moves inside what is playing instead, by this many
         *  seconds (see `TrackButtonJump`). The watch sends that seek itself: the phone knows this
         *  button by its configuration, which still says "change track". */
        val jumpSeconds: Int? = null,
        /** False for a previous or next button that changes track whatever is playing, because the
         *  user said so on the phone. */
        val followsPlayer: Boolean = true,
        /** False while what is playing has no use for the button: a like the player does not offer.
         *  It is drawn faint, and says why when it is pressed. */
        val possible: Boolean = true,
        val usePlayerIcon: Boolean = false,
        /** A matching player icon or an explicit image supplied by the user takes priority
         *  over the theme's play, pause and skip glyphs. */
        val overridesGlyph: Boolean = false
) {
    override fun toString(): String {
        return "ButtonAction(key='$key', icon=$icon, title=$title, " +
                "iconTintable=$iconTintable, remoteUri=$remoteUri, isCoverArt=$isCoverArt, " +
                "seekOffsetMs=$seekOffsetMs, shortcutSubtitle=$shortcutSubtitle, " +
                "shortcutShuffleable=$shortcutShuffleable, shortcutCreator=$shortcutCreator, " +
                "shortcutDescription=$shortcutDescription, inQuickPanel=$inQuickPanel, " +
                "appMark=${appMark != null}, jumpSeconds=$jumpSeconds, " +
                "followsPlayer=$followsPlayer, possible=$possible)"
    }
}
