package com.svartifoss.snfell.actions.playback

import android.content.Context
import android.graphics.drawable.Drawable
import android.os.PersistableBundle
import androidx.appcompat.content.res.AppCompatResources
import com.svartifoss.snfell.R
import com.svartifoss.snfell.actions.ActionHandler
import com.svartifoss.snfell.actions.PhoneAction
import com.svartifoss.snfell.actions.SelectableAction
import com.svartifoss.snfell.common.SeekGlyphs
import com.svartifoss.snfell.music.MusicService
import com.svartifoss.snfell.view.actionconfigs.ActionConfigFragment
import com.svartifoss.snfell.view.actionconfigs.SkipSecondsConfigFragment
import javax.inject.Inject


/**
 * Class name needs to be kept at "thirty seconds" for backwards compatibility
 */
class SkipThirtySecondsAction : SelectableAction {
    constructor(context: Context) : super(context)
    constructor(context: Context, bundle: PersistableBundle) : super(context, bundle) {
        secondsToSkip = bundle.getInt(KEY_SECONDS_TO_SKIP, DEFAULT_SECONDS_TO_SKIP)
    }

    var secondsToSkip: Int = DEFAULT_SECONDS_TO_SKIP

    override fun retrieveTitle(): String = context.getString(R.string.action_skip_seconds, secondsToSkip)
    override val defaultIcon: Drawable
        get() = AppCompatResources.getDrawable(context, defaultIconRes)!!

    /** Declared because it varies by the amount, and the watch would draw a 30 for every one. */
    override val defaultIconRes: Int
        get() = SeekGlyphs.forAction(secondsToSkip)

    override val configFragment: Class<out ActionConfigFragment<out PhoneAction>>
        get() = SkipSecondsConfigFragment::class.java

    override val seekOffsetMs: Long
        get() = secondsToSkip * 1_000L

    override fun writeToBundle(bundle: PersistableBundle) {
        super.writeToBundle(bundle)

        bundle.putInt(KEY_SECONDS_TO_SKIP, secondsToSkip)
    }

    class Handler @Inject constructor(private val service: MusicService) : ActionHandler<SkipThirtySecondsAction> {
        override suspend fun handleAction(action: SkipThirtySecondsAction) {
            service.seekRelative(action.seekOffsetMs)
        }
    }

}

private const val KEY_SECONDS_TO_SKIP = "SECONDS_TO_SKIP"
private const val DEFAULT_SECONDS_TO_SKIP = 30
