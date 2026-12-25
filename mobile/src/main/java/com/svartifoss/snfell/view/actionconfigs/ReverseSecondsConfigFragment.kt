package com.svartifoss.snfell.view.actionconfigs

import com.svartifoss.snfell.R
import com.svartifoss.snfell.actions.playback.ReverseThirtySecondsAction

class ReverseSecondsConfigFragment : SecondsConfigFragment<ReverseThirtySecondsAction>(R.string.seconds_to_reverse) {
    override var ReverseThirtySecondsAction.seconds: Int by ReverseThirtySecondsAction::secondsToReverse
}
