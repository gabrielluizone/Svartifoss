package com.svartifoss.snfell.common

interface CommPaths {
    companion object {
        const val PHONE_APP_CAPABILITY = "MusicCenterPhone"
        const val WATCH_APP_CAPABILITY = "MusicCenterWatch"

        const val DATA_MUSIC_STATE = "/Music/State"

        /**
         * Phone -> watch: the same `MusicState` as [DATA_MUSIC_STATE], sent as a message so it
         * arrives *now*.
         *
         * Two transports for one payload, the shape [MESSAGE_APPLY_PREFERENCES] already uses and
         * for the same reason. The DataItem stays the durable source of truth - it survives the
         * watch sleeping, it carries the album-art and source-icon assets, and it is what a
         * freshly started watch seeds itself from. What it is not is prompt: it goes through Play
         * Services' replication layer, and even flagged urgent that costs enough that a track
         * changed on the phone visibly lagged on the wrist.
         *
         * That lag was not only cosmetic. The watch predicts the playback position from the last
         * sample it was sent (see PlaybackPositionEstimate), and the transport time between the
         * phone taking that sample and the watch receiving it is the one part of the delay the
         * prediction cannot account for - so a slow DataItem put a lasting offset on the position
         * itself, which is what made synced lyrics run behind the song.
         *
         * Carries no assets: a message cannot hold them, and the cover legitimately takes longer
         * than the text. The watch applies whichever arrives first and discards the other by
         * content, so the two never fight.
         */
        const val MESSAGE_MUSIC_STATE = "/Messages/MusicState"
        // Phone editor to the visible player only. No DataItem, persistence or background wake.
        const val MESSAGE_CENTER_TOUCH_PREVIEW = "/Messages/CenterTouchPreview"
        const val DATA_WATCH_INFO = "/WatchInfo"
        const val ASSET_WATCH_INFO_BUTTON_PREFIX = "/WatchInfo/Button"

        const val DATA_NOTIFICATION = "/Notification"
        const val ASSET_NOTIFICATION_BACKGROUND = "/Notification/Background"


        const val MESSAGES_PREFIX = "wear://*/Messages/"
        const val MESSAGE_WATCH_OPENED = "/Messages/WatchOpened"
        /**
         * Watch -> phone: one of the app's screens opened, or the last one closed. Payload is
         * [WatchVisibility]. [MESSAGE_WATCH_OPENED] is about the *connection*, which stays up all
         * day while music plays, and carries the same payload for the moment it is made.
         *
         * Outside `/Messages` on purpose: the phone's manifest listener takes that prefix, and only
         * a music service that is already running has any use for this.
         */
        const val MESSAGE_WATCH_VISIBILITY = "/WatchVisibility"
        const val MESSAGE_WATCH_CLOSED = "/Messages/WatchClosed"
        const val MESSAGE_WATCH_CLOSED_MANUALLY = "/Messages/WatchClosedManually"
        const val MESSAGE_ACK = "/Messages/ACK"

        /**
         * Phone -> watch: this command was received and could not be carried out, because the
         * phone could not start [MusicService].
         *
         * Android 12+ refuses a foreground-service start from a fully backgrounded app, which is
         * the ordinary state of a phone that has been locked for a while, and a dropped transport
         * command is not something the watch can otherwise detect: `sendMessage` succeeded - Play
         * Services took the message - so every local signal says the press landed, and the
         * optimistic feedback then shows a skip or a pause that never happened. This is the only
         * thing that can tell it apart from a command that worked.
         *
         * `/Messages`, not `/IdleMessages`: this is only ever a reply to a command the watch just
         * sent, so its UI is running by definition, and the prefix that exists to wake a sleeping
         * watch would only spin the process up to deliver news about a press nobody made.
         *
         * Carries no payload. Which command failed does not change the answer, and the watch
         * localises what it shows (see the metadata codes-not-labels rule).
         */
        const val MESSAGE_COMMAND_NOT_EXECUTED = "/Messages/CommandNotExecuted"

        /**
         * Phone -> watch: the playing app did not carry out a skip or a seek and does not claim to
         * support it (an advert playing, a skip limit). One byte, a [TransportRefusal] code; the
         * watch words it. Sent [TransportRefusal.VERIFY_MS] after the command, only when both the
         * track (or position) stayed put and the session never advertised the action - see that
         * class for why both. `/Messages` for the same reason as [MESSAGE_COMMAND_NOT_EXECUTED].
         */
        const val MESSAGE_ACTION_REFUSED = "/Messages/ActionRefused"
        const val MESSAGE_CHANGE_VOLUME = "/Messages/SetVolume"
        // Watch -> phone: change the live media session by one native volume step. The signed
        // direction is a big-endian int (AudioManager.ADJUST_LOWER/ADJUST_RAISE). A relative
        // command is required for surfaces such as Tiles whose MusicState can be stale: two quick
        // taps must apply twice instead of both setting the same old absolute value.
        const val MESSAGE_ADJUST_VOLUME = "/Messages/AdjustVolume"
        const val MESSAGE_SEEK_TO = "/Messages/SeekTo"
        // Watch -> phone: seek by a signed delta (ms, as a big-endian long payload) relative to
        // the session's LIVE position - senders like the Tile only hold a stale snapshot, so
        // the phone resolves the actual target. Used by the Tile's -10s/+10s buttons.
        const val MESSAGE_SEEK_RELATIVE = "/Messages/SeekRelative"
        // Watch -> phone: an absolute playback-speed multiplier (packed float, see FloatPacker),
        // same shape as MESSAGE_CHANGE_VOLUME - the watch computes the new value itself from the
        // MusicState.playbackSpeed it already has, rather than sending a delta. Issued
        // unconditionally, like every other transport command here: a session that does not honour
        // ACTION_SET_PLAYBACK_SPEED simply reports the same speed back, which is a silent no-op
        // rather than a reason to withhold the command (see MediaSessionCapabilities's reasoning).
        const val MESSAGE_SET_PLAYBACK_SPEED = "/Messages/SetPlaybackSpeed"

        /**
         * Watch -> phone: start, change or cancel the sleep timer. Payload is the length in whole
         * minutes as a big-endian long; 0 cancels it, and [SleepTimerPolicy.END_OF_TRACK] (-1)
         * pauses when the track playing now ends - which a phone build from before it reads as a
         * cancel, the same as any other length of zero or less.
         *
         * The **phone** keeps the timer, not the watch: it is the phone that has to pause the music
         * when it ends, and a timer on the wrist would need the watch to be awake, in range and
         * running at the moment someone has fallen asleep. A length goes over and not a deadline, so
         * the two devices never have to agree about what time it is (see PlaybackPositionEstimate).
         */
        const val MESSAGE_SET_SLEEP_TIMER = "/Messages/SleepTimerSet"

        /** Watch -> phone: "is a sleep timer running?". No payload; answered with
         *  [MESSAGE_SLEEP_TIMER_STATE]. Asked when the quick panel opens. */
        const val MESSAGE_REQUEST_SLEEP_TIMER = "/Messages/SleepTimerRequest"

        /**
         * Phone -> watch: how long the sleep timer has left, in milliseconds as a big-endian long;
         * 0 means none is running. Sent when it is set, cancelled or ends, and when asked. A ninth
         * byte of 1 says the timer waits for the end of the track, and the long is then the
         * track's own time left (0 when its length is unknown) - see
         * [SleepTimerPolicy.encodeState], which is also why the byte goes last.
         *
         * A **duration**, never a deadline: the watch adds it to its own `elapsedRealtime` the moment
         * it arrives and counts down on its own clock, so nothing is ever subtracted across two
         * devices' clocks. It is not pushed every minute for the same reason `MusicState` does not
         * push the position - the watch can count on its own.
         *
         * `/Messages`, not `/IdleMessages`: worthless to a watch whose UI is not running, and the
         * prefix that wakes one would only spin the process up to discard it.
         */
        const val MESSAGE_SLEEP_TIMER_STATE = "/Messages/SleepTimerState"
        const val MESSAGE_TOGGLE_PLAY_PAUSE = "/Messages/TogglePlayPause"

        /** Pauses whatever plays, for a watch that was taken off. Unlike the toggle it can never
         *  start music, however old the watch's idea of the state is. */
        const val MESSAGE_PAUSE = "/Messages/Pause"

        /**
         * One byte: 1 when the wearer seems to have fallen asleep, 0 when they moved right after.
         * The phone fades the music out over a minute and pauses it, or stops doing so. It is not
         * [MESSAGE_SET_SLEEP_TIMER], because a guess must not replace a timer somebody has set.
         */
        const val MESSAGE_ASLEEP = "/Messages/Asleep"
        const val MESSAGE_SKIP_NEXT = "/Messages/SkipNext"
        const val MESSAGE_SKIP_PREVIOUS = "/Messages/SkipPrevious"
        const val MESSAGE_QUICK_ACTION = "/Messages/QuickAction"
        const val MESSAGE_EXECUTE_ACTION = "/Messages/Action"
        const val MESSAGE_EXECUTE_MENU_ACTION = "/Messages/MenuAction"
        const val MESSAGE_SEND_LOGS = "/SendLogs"
        const val MESSAGE_OPEN_APP = "/IdleMessages/OpenApp"
        const val MESSAGE_OPEN_PINCH_CALIBRATION = "/IdleMessages/OpenPinchCalibration"
        // An explicitly saved watch calibration goes to the phone owner, which persists and
        // echoes the validated payload as acknowledgement; normal preference sync follows.
        const val MESSAGE_PINCH_CALIBRATION_RESULT = "/Messages/PinchCalibrationResult"
        const val MESSAGE_PINCH_CALIBRATION_ACK = "/Messages/PinchCalibrationAck"
        const val MESSAGE_START_SERVICE = "/IdleMessages/StartService"
        const val MESSAGE_CUSTOM_LIST_ITEM_SELECTED = "/Messages/CustomListItemSelected"
        // Watch -> phone: delete one entry from a watch-managed deletable custom list (currently
        // just search history). Reuses CustomListItemAction (listId + entryId), same as selection.
        const val MESSAGE_DELETE_CUSTOM_LIST_ITEM = "/Messages/CustomListItemDeleted"
        const val MESSAGE_OPEN_PLAYBACK_QUEUE = "/Messages/OpenPlaybackQueue"
        /** Watch -> phone: which players are open on the phone. No payload; answered with
         *  [MESSAGE_OPEN_PLAYERS_LIST]. */
        const val MESSAGE_OPEN_PLAYERS = "/Messages/OpenPlayers"

        /**
         * Phone -> watch: the answer, as a serialized `CustomList` of [CustomLists.OPEN_PLAYERS]
         * with each app's icon inside its entry.
         *
         * A message and not the [DATA_CUSTOM_LIST] item, for the reasons [MESSAGE_LYRICS_RESULT]
         * documents and one more: the queue travels on that item, and the quick panel this is
         * opened from has just asked for the queue too. Two lists on one path replace each other.
         */
        const val MESSAGE_OPEN_PLAYERS_LIST = "/Messages/OpenPlayersList"

        /** Watch -> phone: where the phone's sound can go. No payload; answered on
         *  [MESSAGE_OPEN_PLAYERS_LIST] with a list of [CustomLists.AUDIO_OUTPUTS]. */
        const val MESSAGE_AUDIO_OUTPUTS = "/Messages/AudioOutputs"

        /** Watch -> phone: the output in use alone, for the quick panel that names it. No payload;
         *  answered on [MESSAGE_AUDIO_OUTPUT_IN_USE]. Unlike [MESSAGE_AUDIO_OUTPUTS] it never makes
         *  the phone look for devices. */
        const val MESSAGE_REQUEST_AUDIO_OUTPUT = "/Messages/AudioOutputRequest"

        /** Phone -> watch: a `CustomList` of [CustomLists.AUDIO_OUTPUTS] with the output in use, or
         *  with nothing when the phone cannot tell which one that is. */
        const val MESSAGE_AUDIO_OUTPUT_IN_USE = "/Messages/AudioOutputInUse"
        const val MESSAGE_PLAY_FROM_SEARCH = "/Messages/PlayFromSearch"

        /**
         * Watch -> phone: fetch the lyrics for the track named in the `LyricsRequest` payload.
         *
         * The **phone** does the network call, not the watch, and that is not an implementation
         * detail: a Bluetooth-only watch has no route to the internet of its own, so a watch-side
         * fetch would work on LTE models and silently fail on every other one. It also keeps this
         * app's whole network surface on the phone, where the privacy docs describe it.
         */
        const val MESSAGE_REQUEST_LYRICS = "/Messages/RequestLyrics"

        /**
         * Watch -> phone: everything known about the track named in the `TrackMetadata` payload.
         *
         * Asked for rather than pushed, and that is the whole cost model of the metadata face: a
         * watch showing any other face never sends this, so the phone never reads a file, never
         * queries anything, and the twenty-odd fields never cross Bluetooth. Same shape as
         * [MESSAGE_REQUEST_LYRICS], and for the same reason - a surface nobody has open should not
         * be paid for.
         */
        const val MESSAGE_REQUEST_TRACK_METADATA = "/Messages/RequestTrackMetadata"

        /**
         * Phone -> watch: the answer, as a serialized `TrackMetadata`.
         *
         * Sent **twice** for one request when the optional online lookup is on: once immediately
         * with what the phone already knows, and again with `enriched` set once the lookup returns.
         * The screen is therefore never waiting on a network call to draw - which is the rule this
         * whole path is built around.
         *
         * `/Messages`, not `/IdleMessages`, for the reason [MESSAGE_LYRICS_RESULT] documents: this
         * is useless to a watch whose UI is not running, so it reaches `PhoneConnection`'s runtime
         * listener and nothing else.
         */
        const val MESSAGE_TRACK_METADATA = "/Messages/TrackMetadata"

        /**
         * Watch -> phone: the songs of the shortcut whose screen just opened, as a serialized
         * `ShortcutTracksRequest`.
         *
         * Asked for, never pushed, for the reason [MESSAGE_REQUEST_LYRICS] gives: a shortcut nobody
         * opens should cost nothing. The phone answers it without starting its music service (see
         * `ShortcutTracksResponder`): listing a playlist starts no playback, and a start refused on
         * a locked phone would otherwise leave the screen waiting for nothing.
         */
        const val MESSAGE_REQUEST_SHORTCUT_TRACKS = "/Messages/RequestShortcutTracks"

        /**
         * Phone -> watch: the answer, as a serialized `ShortcutTracks`, naming the shortcut it is
         * for. `/Messages`, so it reaches only `PhoneConnection`'s runtime listener, for the reason
         * [MESSAGE_LYRICS_RESULT] documents.
         */
        const val MESSAGE_SHORTCUT_TRACKS = "/Messages/ShortcutTracks"

        /**
         * Watch -> phone: font families its settings name and it does not have, one key per line
         * (see [CatalogFontContract]). Answered without the music service, with one
         * [DATA_CATALOG_FONT_PREFIX] item for each.
         */
        const val MESSAGE_REQUEST_CATALOG_FONTS = "/Messages/RequestCatalogFonts"

        /**
         * Watch -> phone: "where is playback actually at?". Payload is an 8-byte token, the
         * watch's own monotonic clock reading at send time.
         *
         * The correction half of the watch's position prediction. The phone deliberately does not
         * retransmit a `MusicState` for a position that only moved on its own (see
         * the phone's `MusicStateDedupe`), which is right - it would be constant Bluetooth
         * traffic to say nothing - but it leaves the watch extrapolating unattended for a whole
         * track. Whatever error the first sample carried then lasts the whole song, and on the
         * lyrics screen a second of error is the difference between the right line and the wrong
         * one.
         *
         * Asked for rather than pushed, because only the watch knows when it needs one: it is the
         * side that holds the estimate, and the round trip it starts here is what lets it measure
         * the transport delay instead of assuming it away.
         */
        const val MESSAGE_REQUEST_PLAYBACK_SYNC = "/Messages/RequestPlaybackSync"

        /**
         * Phone -> watch: the answer, as a serialized `PlaybackSync`.
         *
         * `/Messages`, not `/IdleMessages`, for the same reason [MESSAGE_LYRICS_RESULT] is: this
         * payload corrects a running estimate, so it is worthless to a watch whose UI is not up,
         * and routing it through the manifest listener would wake the process to discard it. It
         * reaches `PhoneConnection`'s runtime listener, which is alive exactly while something is
         * predicting a position.
         */
        const val MESSAGE_PLAYBACK_SYNC = "/Messages/PlaybackSync"

        /**
         * Phone -> watch: the answer, as a serialized `LyricsResponse`.
         *
         * A message rather than a DataItem, for once. Lyrics are transient - fetched when a screen
         * opens and worthless afterwards - so the durability that makes DataItems right for
         * settings and the queue is exactly wrong here: the payload would sit in the Data Layer
         * store being replayed on every reconnect. It also has to arrive *now*, while the user is
         * looking at the screen, which is the same reason MESSAGE_APPLY_PREFERENCES exists beside
         * the /Settings DataItem.
         *
         * Deliberately **not** under /IdleMessages, unlike the other phone -> watch messages here.
         * That prefix exists to wake a watch whose UI is not running, and this payload is useless
         * to a watch with no lyrics screen open - routing it there would spin up the process to
         * throw the answer away. /Messages has no manifest listener on the watch, so it reaches
         * only PhoneConnection's runtime listener, which is alive exactly when the screen is.
         */
        const val MESSAGE_LYRICS_RESULT = "/Messages/LyricsResult"

        /**
         * Watch -> phone: the user picked a now-playing face from the on-watch picker. Payload is
         * the face key as UTF-8 (see [ThemeAppearance.ALLOWED_BASE_FACES]).
         *
         * It has to travel to the phone rather than staying local because preferences are
         * phone-owned and synced one way: `WatchPreferenceSyncCoordinator` re-publishes the whole
         * snapshot once per process start, so a watch-local write would be silently reverted the
         * next time the phone's process came up. The phone persists it and the normal sync brings
         * it straight back, which is also what keeps the phone's own picker and preview honest.
         */
        const val MESSAGE_SET_SCREEN_FACE = "/Messages/SetScreenFace"

        /**
         * Watch -> phone: the user made a theme a favorite, or took it out, by holding its row in
         * the on-watch picker. Payload is [FavoriteThemes.encodeChange].
         *
         * Sent for the reason [MESSAGE_SET_SCREEN_FACE] is: the phone owns the setting. It says
         * which state is wanted rather than "toggle", so a message delivered twice changes nothing.
         * A phone too old to know it ignores it, and the watch keeps the favorites it has.
         */
        const val MESSAGE_SET_FAVORITE_THEME = "/Messages/SetFavoriteTheme"
        // Phone -> watch. Must live under /IdleMessages so IdleMessageListener's manifest
        // path filter matches it even when the watch UI is not running.
        const val MESSAGE_OPEN_VOICE_SEARCH = "/IdleMessages/OpenVoiceSearch"

        /**
         * Phone -> watch: open the lyrics screen.
         *
         * The counterpart of [MESSAGE_OPEN_VOICE_SEARCH], and for the same reason: the watch
         * normally intercepts the "open lyrics" action locally and never sends it anywhere, so this
         * only carries the paths that do execute on the phone. Same /IdleMessages prefix, since
         * those paths are exactly the ones where the watch UI may not be up.
         */
        const val MESSAGE_OPEN_LYRICS = "/IdleMessages/OpenLyrics"

        /**
         * Phone -> watch: the user tapped "Stop" on the phone's persistent notification.
         *
         * Stopping "the app" has always meant only the phone half, which leaves the watch holding
         * an ongoing-activity chip and a proxy media session for a phone service that no longer
         * exists. The watch tears down [WatchMusicService] and closes any open screen.
         *
         * Same /IdleMessages prefix and the same reason as [MESSAGE_OPEN_VOICE_SEARCH]: this has to
         * arrive when the watch UI is *not* running, which is the usual state when someone stops
         * the app from their phone.
         */
        const val MESSAGE_STOP_WATCH_APP = "/IdleMessages/StopApp"

        /**
         * Phone -> watch: the user tapped "Force stop".
         *
         * As on the phone, this is deliberately not an orderly shutdown - the watch process is
         * killed outright once the service is down, so nothing is left to be revived by a pending
         * binding. Anything that must happen before the app dies has to happen on receipt, not in
         * a teardown callback that may never run.
         */
        const val MESSAGE_FORCE_STOP_WATCH_APP = "/IdleMessages/ForceStopApp"

        /**
         * Phone -> watch: the verdict on a streaming shortcut the watch just asked the phone to
         * play. Payload is UTF-8: **empty** means "playback started, do not open anything";
         * anything else is the `targetPackage|uri` the watch should open on the phone.
         *
         * This exists because the visible open is the *last* resort, and only the watch can
         * perform it - `RemoteActivityHelper` is the sanctioned bridge, while the phone's own
         * playback service is barred from starting an Activity by background-start rules. The
         * watch used to fire that open unconditionally, in parallel with sending the action, so
         * `MusicService.playDeepLink`'s whole silent ladder (direct command, then the
         * MediaBrowser route) ran while the app was already being brought to the foreground
         * anyway. With the screen locked that is exactly the wrong outcome: the point of the
         * browser route is that nothing visible happens at all.
         *
         * Same /IdleMessages prefix and reason as [MESSAGE_OPEN_VOICE_SEARCH] - the verdict has to
         * arrive whether or not the watch UI is still up, since the menu closes on selection.
         *
         * A verdict is sent at every terminal point of `playDeepLink`, success included, so the
         * watch can stop waiting rather than sit on a timeout. It is still only advisory: a watch
         * that never hears one falls back to opening on its own (see `PhoneUriOpener`), which is
         * what keeps a new watch working against a phone build from before this path existed.
         */
        const val MESSAGE_DEEP_LINK_VERDICT = "/IdleMessages/DeepLinkVerdict"
        const val MESSAGE_STREAMING_SHORTCUT_VERDICT = "/IdleMessages/StreamingShortcutVerdict"
        const val MESSAGE_RESOLVE_STREAMING_SHORTCUT = "/Messages/ResolveStreamingShortcut"

        /** Immediate MessageClient delivery of a preference snapshot (see WatchPreferenceMessage),
         *  complementing the durable /Settings DataItem. Own prefix so a dedicated manifest
         *  listener wakes the watch for it without entangling the idle-message handler. */
        const val MESSAGE_APPLY_PREFERENCES = "/PreferencesSync/Apply"

        const val CHANNEL_LOGS = "/Channel/Logs"

        // Phone -> watch: streams a newer wear APK for on-watch install (self-update without
        // ADB/Wear Installer). Received by the watch's ApkReceiverService manifest listener.
        const val CHANNEL_WEAR_APK = "/Channel/WearApk"

        const val ASSET_ALBUM_ART = "AlbumArt"

        /**
         * Phone -> watch: the covers of the tracks either side of the one playing, published while
         * it is still playing. Payload is a `PrefetchedArtwork`; see its comment in `music.proto`
         * for why the queue's own thumbnails could not do this job.
         *
         * Its own DataItem rather than more assets on [DATA_MUSIC_STATE], because the two have
         * opposite lifetimes: that item is replaced on every pause, seek and volume nudge, and the
         * neighbouring covers change only when the track does. Keeping them apart also keeps this
         * entirely out of the two-phase artwork delivery and the sequence gating that item needs.
         *
         * Deliberately **not** under the `/Music/State` prefix the manifest listener claims: a
         * watch with no player open has no use for these, and waking its process to decode them
         * would spend battery to prepare for a press nobody is making.
         */
        const val DATA_ADJACENT_ALBUM_ART = "/Music/AdjacentArt"

        /**
         * Start of the asset key each entry of [DATA_ADJACENT_ALBUM_ART] names, completed by that
         * track's offset from the playing one ("AdjacentArt-1", "AdjacentArt2", …).
         *
         * The phone builds the key and puts it in the payload; the watch only ever *reads* it. A
         * key derived independently on both sides is a contract nothing checks, and widening the
         * radius would silently break the half that guessed wrong.
         */
        const val ASSET_ADJACENT_ART_PREFIX = "AdjacentArt"

        /** Icon of the app currently playing, rasterized on the phone and attached to the music
         *  state so faces can show it next to the artist (the Data Layer dedupes it while the
         *  source app is unchanged). */
        const val ASSET_SOURCE_ICON = "SourceAppIcon"

        /** Prefix of a media-action icon attached to the music state by its key - see
         *  `MediaActionIcons` and `MediaAction.iconKey` in music.proto. */
        const val ASSET_ACTION_ICON_PREFIX = "ActionIcon_"

        /**
         * The picture the player draws behind it, when that is not the sleeve in [ASSET_ALBUM_ART].
         *
         * Carries whichever non-local source the face asked for - the performing artist's picture,
         * or an album cover looked up online (see `AlbumArtSource` and `OnlineArtworkFetcher`). One
         * asset rather than one per source, because the watch's question is only ever "is there a
         * backdrop other than the cover"; which source produced it is the phone's business and is
         * already settled by the time the bytes are attached.
         *
         * Only attached while such a source is selected, since it is the only asset here the phone
         * has to leave the device to obtain. The Data Layer addresses assets by content hash, so an
         * artist whose album keeps playing costs one transfer and not one per track.
         */
        const val ASSET_BACKDROP_ART = "BackdropArt"

        /**
         * The typeface the user imported from their own storage, when they have imported one.
         *
         * Its own DataItem rather than a field in the preference snapshot, because it is the one
         * user-supplied *file* the watch has to render with: `UserFontContract.MAX_FONT_BYTES` is
         * twenty times the whole `/Settings` payload, which would blow the transport budget the
         * scope selector exists to protect. It is also the one appearance input with the opposite
         * update rhythm - preferences change constantly, a font is imported once and then never
         * again - so putting it on its own item means the Data Layer's content addressing skips it
         * entirely on every ordinary settings change.
         *
         * Published whenever the font changes and once per phone process start, for the reason
         * `WatchThemeRepository.publishAvailableThemes` is: a font imported before this key existed
         * would otherwise never reach a watch that had already synced.
         *
         * Handled by a manifest-registered listener on the watch, not only by `PhoneConnection` -
         * a font imported while the watch app is closed must be on the wrist by the time it opens,
         * which is the same gap `ConfigListenerService` closes for button configs.
         */
        const val DATA_USER_FONT = "/UserFont"

        /** The imported typeface's bytes, attached to [DATA_USER_FONT]. Absent on that item means
         *  the user cleared their font, which is distinct from the item never having existed. */
        const val ASSET_USER_FONT = "UserFont"

        /** Phone -> watch: `/CatalogFont/<revision>/<key>`, one font family with its file attached.
         *  Handled by a manifest listener on the watch, since the font may land after the screen
         *  that needed it closed. */
        const val DATA_CATALOG_FONT_PREFIX = "/CatalogFont"
        const val ASSET_CATALOG_FONT = "Font"

        const val DATA_ACTION_CONFIG_PREFIX = "/Actions"
        const val DATA_LIST_ITEMS = "/ActionList"

        const val DATA_PLAYING_ACTION_CONFIG = DATA_ACTION_CONFIG_PREFIX + "/Playback"
        const val DATA_STOPPING_ACTION_CONFIG = DATA_ACTION_CONFIG_PREFIX + "/Stopped"
        const val ASSET_BUTTON_ICON_PREFIX = "/Button_Icon_"

        /**
         * Start of the asset key that carries, for one entry of a list that starts a streaming
         * destination, the status-bar glyph of the app it opens in - completed by the entry's
         * index, on both [DATA_LIST_ITEMS] and [DATA_STREAMING_SHORTCUTS]. A white template on
         * transparency, so the watch tints it; absent when the phone has never seen that app post
         * a notification, and the watch then draws a mark of its own for the service.
         */
        const val ASSET_APP_MARK_PREFIX = "/App_Mark_"

        const val DATA_CUSTOM_LIST = "/CustomList/List"
        // Persistent, independently cached streaming-shortcut list. It must not share
        // DATA_CUSTOM_LIST: queue/search pushes frequently replace that transient DataItem.
        const val DATA_STREAMING_SHORTCUTS = "/CustomList/StreamingShortcuts"

        /**
         * Phone -> watch: the last few tracks played, newest first, for the "Recently played" Tile
         * - a [com.svartifoss.snfell.proto.CustomList] of title/artist entries and nothing else
         * (no covers: a Tile row has no room for one, and the bytes would cross on every track).
         *
         * Its own DataItem rather than the custom-list one the queue's history fallback uses,
         * because a Tile is read by the system with no app running and no request sent: it can
         * only show what is already sitting in the Data Layer. Republished a moment after each
         * track change and once per phone service start. The watch's manifest state listener
         * also watches this path, so the Tile is refreshed when it lands rather than a track later.
         */
        const val DATA_RECENT_TRACKS = "/RecentTracks"

        const val PREFERENCES_PREFIX = "/Settings"
    }
}
