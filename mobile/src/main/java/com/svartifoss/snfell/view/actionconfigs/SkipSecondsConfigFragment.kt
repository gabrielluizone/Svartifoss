package com.svartifoss.snfell.view.actionconfigs

import com.svartifoss.snfell.R
import com.svartifoss.snfell.actions.playback.SkipThirtySecondsAction

class SkipSecondsConfigFragment : SecondsConfigFragment<SkipThirtySecondsAction>(R.string.seconds_to_skip) {
    override var SkipThirtySecondsAction.seconds: Int by SkipThirtySecondsAction::secondsToSkip
}
