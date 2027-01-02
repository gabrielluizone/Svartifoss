package com.svartifoss.snfell.watch.config

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.annotation.DrawableRes
import androidx.appcompat.content.res.AppCompatResources
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.SampledBitmaps
import com.svartifoss.snfell.proto.LikeState
import com.svartifoss.snfell.proto.MusicState
import com.svartifoss.snfell.watch.util.WatchLanguage

/**
 * Whether the track on screen is liked: what the player says, and what was pressed here while its
 * answer is on the way.
 *
 * A press is drawn at once and stays drawn for as long as the phone needs to see the player do it.
 * After that the phone's word counts again, whatever it is, so a like that did not happen never
 * stays on the screen.
 */
internal class LikeStatus {
    private var reported = LikeState.LIKE_UNAVAILABLE
    private var track: String? = null
    private var asked: Asked? = null

    private class Asked(val wanted: LikeState, val until: Long)

    /** What to draw. [now] never goes back. */
    fun shown(now: Long): LikeState = asked?.takeIf { now < it.until }?.wanted ?: reported

    fun onState(state: MusicState) {
        val playing = "${state.title}\n${state.artist}"
        reported = stateOf(state)
        if (playing != track || asked?.wanted == reported) asked = null
        track = playing
    }

    /** The like was pressed. With a player that does not say what it did there is nothing to draw. */
    fun press(now: Long) {
        val wanted = when (shown(now)) {
            LikeState.LIKED -> LikeState.NOT_LIKED
            LikeState.NOT_LIKED -> LikeState.LIKED
            else -> return
        }
        asked = Asked(wanted, now + ANSWER_MS)
    }

    /** The player did not do it. */
    fun refused() {
        asked = null
    }

    companion object {
        /** The phone looks again three seconds after the press, and what it saw has to cross. */
        const val ANSWER_MS = 4_500L

        /** An older phone app says "liked" or nothing, and its nothing covers three answers. */
        fun stateOf(state: MusicState): LikeState = when {
            state.likeState != LikeState.LIKE_UNSPECIFIED -> state.likeState
            state.liked -> LikeState.LIKED
            else -> LikeState.LIKE_UNKNOWN
        }
    }
}

/**
 * How every like button on the watch is drawn. [playersIcon] is the player's own picture of its
 * button, used while the player does not say whether the track is liked: whatever it means there,
 * it shows here.
 */
internal data class LikeLook(val state: LikeState, val playersIcon: BitmapDrawable? = null) {

    /** False when nothing outside the player can like the track. */
    val possible: Boolean get() = state != LikeState.LIKE_UNAVAILABLE

    @get:DrawableRes
    val glyph: Int
        get() = if (state == LikeState.LIKED) {
            com.svartifoss.snfell.common.R.drawable.action_like_filled
        } else {
            com.svartifoss.snfell.common.R.drawable.action_like
        }

    /** A drawable of its own each time, as every button tints and sizes the one it has. */
    fun drawable(context: Context): Drawable? {
        val drawable = playersIcon?.constantState?.newDrawable(context.resources)?.mutate()
                ?: AppCompatResources.getDrawable(context, glyph)?.mutate()
        if (!possible) drawable?.alpha = FAINT_ALPHA
        return drawable
    }

    companion object {
        /** Material's disabled content, 38 percent. */
        const val FAINT_ALPHA = 97
    }
}

/** Reads the player's own picture of its like button, once for each picture. */
internal class LikeButtonIcon(private val context: Context) {
    private var key: String? = null
    private var icon: BitmapDrawable? = null

    /** Null when the state says whether the track is liked, or while the picture is on its way. */
    fun of(state: MusicState, icons: Map<String, ByteArray>): BitmapDrawable? {
        if (LikeStatus.stateOf(state) != LikeState.LIKE_UNKNOWN || !state.hasLikeButton()) return null
        val wanted = state.likeButton.iconKey
        if (wanted == key && icon != null) return icon
        val bytes = icons[wanted] ?: return null
        key = wanted
        icon = SampledBitmaps.decode(bytes, SampledBitmaps.screenPx(context.resources))
                ?.let { BitmapDrawable(context.resources, it) }
        return icon
    }
}

/** This button as the like of the track that is playing. A picture picked on the phone stays. */
internal fun ButtonAction.asLike(context: Context, look: LikeLook): ButtonAction {
    val picked = icon is BitmapDrawable
    return ButtonAction(
            key = key,
            icon = if (picked) icon else look.drawable(context),
            title = if (look.state == LikeState.LIKED) {
                WatchLanguage.localized(context).getString(R.string.like_remove)
            } else {
                title
            },
            iconTintable = !picked || iconTintable,
            iconInk = iconInk,
            possible = look.possible)
}
