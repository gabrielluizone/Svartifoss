package com.svartifoss.snfell.common.actions

object StandardActions {
    const val ACTION_PLAY = "com.svartifoss.snfell.actions.playback.PlayAction"
    const val ACTION_PAUSE = "com.svartifoss.snfell.actions.playback.PauseAction"
    const val ACTION_SKIP_TO_PREV = "com.svartifoss.snfell.actions.playback.SkipToPrevAction"
    const val ACTION_SKIP_TO_NEXT = "com.svartifoss.snfell.actions.playback.SkipToNextAction"
    const val ACTION_VOLUME_UP = "com.svartifoss.snfell.actions.volume.IncreaseVolumeAction"
    const val ACTION_VOLUME_DOWN = "com.svartifoss.snfell.actions.volume.DecreaseVolumeAction"
    const val ACTION_OPEN_MENU = "com.svartifoss.snfell.actions.OpenMenuAction"
    /** Opens the watch's quick-actions panel without requiring the center double tap. */
    const val ACTION_OPEN_QUICK_ACTIONS_PANEL =
            "com.svartifoss.snfell.actions.OpenQuickActionsPanelAction"
    const val ACTION_SKIP_30_SECONDS = "com.svartifoss.snfell.actions.playback.SkipThirtySecondsAction"
    const val ACTION_REVERSE_30_SECONDS = "com.svartifoss.snfell.actions.playback.ReverseThirtySecondsAction"
    const val ACTION_PLAY_PAUSE = "com.svartifoss.snfell.actions.playback.PlayPauseToggleAction"
    const val ACTION_STOP = "com.svartifoss.snfell.actions.playback.StopAction"
    const val ACTION_RESTART = "com.svartifoss.snfell.actions.playback.RestartTrackAction"
    const val ACTION_FAST_FORWARD = "com.svartifoss.snfell.actions.playback.FastForwardAction"
    const val ACTION_REWIND = "com.svartifoss.snfell.actions.playback.RewindAction"
    const val ACTION_SET_PLAYBACK_SPEED =
            "com.svartifoss.snfell.actions.playback.SetPlaybackSpeedAction"
    const val ACTION_SEEK_TO_PERCENT =
            "com.svartifoss.snfell.actions.playback.SeekToPercentAction"
    const val ACTION_MUTE = "com.svartifoss.snfell.actions.volume.MuteToggleAction"
    const val ACTION_SET_VOLUME_PERCENT =
            "com.svartifoss.snfell.actions.volume.SetVolumePercentAction"
    const val ACTION_SEARCH = "com.svartifoss.snfell.actions.SearchAction"
    const val ACTION_LIKE = "com.svartifoss.snfell.actions.playback.LikeAction"
    const val ACTION_SHUFFLE = "com.svartifoss.snfell.actions.playback.ShuffleAction"
    const val ACTION_REPEAT = "com.svartifoss.snfell.actions.playback.RepeatAction"
    const val ACTION_REPEAT_ONE = "com.svartifoss.snfell.actions.playback.RepeatOneAction"
    const val ACTION_SET_SHUFFLE_MODE =
            "com.svartifoss.snfell.actions.playback.SetShuffleModeAction"
    const val ACTION_SET_REPEAT_MODE =
            "com.svartifoss.snfell.actions.playback.SetRepeatModeAction"

    /** Not watch-local like the others above in the sense of never reaching the phone - it still
     *  requests a fresh queue from the phone - but the watch intercepts it to launch its own
     *  QueueActivity screen directly instead of running OpenPlaylistAction's normal round trip
     *  (which would instead push a plain custom-list popup). */
    const val ACTION_OPEN_PLAYLIST_MENU = "com.svartifoss.snfell.actions.OpenPlaylistAction"
    /** Opens the persistent Streaming shortcuts cache locally, then refreshes it from the phone. */
    const val ACTION_OPEN_STREAMING_SHORTCUTS =
            "com.svartifoss.snfell.actions.OpenPlaylistShortcutsAction"

    /**
     * Opens the watch's synced-lyrics screen.
     *
     * Watch-local in the same sense as [ACTION_OPEN_PLAYLIST_MENU]: the watch launches its own
     * LyricsActivity directly instead of round-tripping, and that screen then asks the phone for
     * the lyric text. The phone-side handler only runs for paths that always execute on the phone
     * (the actions menu), where it bounces an "open lyrics" message back.
     */
    const val ACTION_OPEN_LYRICS = "com.svartifoss.snfell.actions.OpenLyricsAction"

    /** Opens the watch's dedicated volume screen - fully watch-local like [ACTION_OPEN_MENU]:
     *  current volume already arrives on every MusicState, so nothing needs to be requested. */
    const val ACTION_OPEN_VOLUME_SCREEN = "com.svartifoss.snfell.actions.OpenVolumeScreenAction"

    /** Opens the watch's dedicated progress screen (skip/seek/speed) - fully watch-local like
     *  [ACTION_OPEN_VOLUME_SCREEN]. */
    const val ACTION_OPEN_PROGRESS_SCREEN = "com.svartifoss.snfell.actions.OpenProgressScreenAction"

    /** Opens the on-watch face picker from an assigned action. */
    const val ACTION_OPEN_FACE_PICKER = "com.svartifoss.snfell.actions.OpenFacePickerAction"

    /**
     * Opens the phone's own audio-output switcher - which speaker, headphones or cast device the
     * phone plays to - on the phone, from the watch.
     *
     * Intercepted by the watch, which opens it through `RemoteActivityHelper` exactly as a
     * streaming shortcut's visible open does: that is the one route by which a screen can appear on
     * a phone whose app is in the background, since the request comes through the companion app.
     * The phone-side handler exists for an older watch that predates the interception, and can
     * only try (see `OpenPhoneAudioOutputAction`), which is why this is not in [WATCH_LOCAL].
     */
    const val ACTION_OPEN_PHONE_AUDIO_OUTPUT =
            "com.svartifoss.snfell.actions.volume.OpenPhoneAudioOutputAction"

    /**
     * The link the watch opens on the phone for [ACTION_OPEN_PHONE_AUDIO_OUTPUT]. A view link and
     * not an explicit component because `RemoteActivityHelper` only starts browsable view intents;
     * the phone's `AudioOutputSwitcherActivity` is the one thing that answers it.
     */
    const val PHONE_AUDIO_OUTPUT_URI = "svartifoss://audio-output"

    /** The same link, for the phone's search for a new Bluetooth device. */
    const val PHONE_AUDIO_OUTPUT_PAIR_URI = "$PHONE_AUDIO_OUTPUT_URI/pair"

    /**
     * Shows the players open on the phone, to choose which one the watch controls.
     *
     * The watch opens its menu at once and the menu asks for the list, so the wait for the phone
     * happens on a screen that says so. The phone-side handler exists for a watch that predates
     * the interception, which is why this is not in [WATCH_LOCAL].
     */
    const val ACTION_SWITCH_PLAYER = "com.svartifoss.snfell.actions.SwitchPlayerAction"

    /** Closes only the watch UI; playback and the phone service keep running. */
    const val ACTION_CLOSE_WATCH_APP = "com.svartifoss.snfell.actions.CloseWatchAppAction"

    /**
     * The actions whose whole effect is on the watch, leaving the phone nothing to run.
     *
     * Every one is intercepted by `MusicViewModel.executeActionOnWatch` before it can be sent, so
     * a current watch never asks the phone to execute one - which is why none of them has an
     * `ActionHandler` bound in `ActionHandlersModule`, and why none can have: the effect is a
     * screen on the other device. An *older* watch build still sends them, because the config it
     * runs is pushed from the phone and can therefore name an action that watch predates, and the
     * phone answered every press by throwing "Action handler for ... missing".
     *
     * The keys are the action class names, the same strings [PhoneAction] serializes itself under.
     *
     * Note which watch-local actions are deliberately absent: lyrics, search, the queue and the
     * streaming shortcuts all reach the phone on purpose - the watch opens its screen locally and
     * still round-trips, for data only the phone can fetch - so each of those does have a handler.
     */
    val WATCH_LOCAL: Set<String> = setOf(
            ACTION_VOLUME_UP,
            ACTION_VOLUME_DOWN,
            ACTION_OPEN_MENU,
            ACTION_OPEN_QUICK_ACTIONS_PANEL,
            ACTION_OPEN_VOLUME_SCREEN,
            ACTION_OPEN_PROGRESS_SCREEN,
            ACTION_OPEN_FACE_PICKER,
            ACTION_CLOSE_WATCH_APP)
}
