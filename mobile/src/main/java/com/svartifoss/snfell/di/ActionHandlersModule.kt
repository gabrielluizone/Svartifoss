package com.svartifoss.snfell.di

import com.svartifoss.snfell.actions.ActionHandler
import com.svartifoss.snfell.actions.NullAction
import com.svartifoss.snfell.actions.OpenPlaylistAction
import com.svartifoss.snfell.actions.OpenPlaylistShortcutsAction
import com.svartifoss.snfell.actions.OpenLibraryAction
import com.svartifoss.snfell.actions.SwitchPlayerAction
import com.svartifoss.snfell.actions.OpenLyricsAction
import com.svartifoss.snfell.actions.OpenSearchHistoryAction
import com.svartifoss.snfell.actions.PlayDeezerFlowAction
import com.svartifoss.snfell.actions.PlayLikedSongsAction
import com.svartifoss.snfell.actions.PlayLikedSongsShuffledAction
import com.svartifoss.snfell.actions.PlaySoundCloudLikesAction
import com.svartifoss.snfell.actions.PlaySpotifyLikedSongsAction
import com.svartifoss.snfell.actions.PlayPlaylistShortcutAction
import com.svartifoss.snfell.actions.SearchAction
import com.svartifoss.snfell.actions.appplay.AppPlayAction
import com.svartifoss.snfell.actions.playback.LikeAction
import com.svartifoss.snfell.actions.playback.FastForwardAction
import com.svartifoss.snfell.actions.playback.PauseAction
import com.svartifoss.snfell.actions.playback.PlayAction
import com.svartifoss.snfell.actions.playback.PlayPauseToggleAction
import com.svartifoss.snfell.actions.playback.RepeatAction
import com.svartifoss.snfell.actions.playback.RepeatOneAction
import com.svartifoss.snfell.actions.playback.RewindAction
import com.svartifoss.snfell.actions.playback.SeekToPercentAction
import com.svartifoss.snfell.actions.playback.SetPlaybackSpeedAction
import com.svartifoss.snfell.actions.playback.SetRepeatModeAction
import com.svartifoss.snfell.actions.playback.SetShuffleModeAction
import com.svartifoss.snfell.actions.playback.RestartTrackAction
import com.svartifoss.snfell.actions.playback.ReverseThirtySecondsAction
import com.svartifoss.snfell.actions.playback.ShuffleAction
import com.svartifoss.snfell.actions.playback.SkipThirtySecondsAction
import com.svartifoss.snfell.actions.playback.SkipToNextAction
import com.svartifoss.snfell.actions.playback.SkipToPrevAction
import com.svartifoss.snfell.actions.playback.StopAction
import com.svartifoss.snfell.actions.tasker.TaskerTaskAction
import com.svartifoss.snfell.actions.symfonium.SymfoniumMediaStartAction
import com.svartifoss.snfell.actions.symfonium.SymfoniumSyncAction
import com.svartifoss.snfell.actions.volume.MuteToggleAction
import com.svartifoss.snfell.actions.volume.OpenPhoneAudioOutputAction
import com.svartifoss.snfell.actions.volume.SetVolumePercentAction
import dagger.Binds
import dagger.Module
import dagger.multibindings.ClassKey
import dagger.multibindings.IntoMap

@Module
abstract class ActionHandlersModule {
    @Binds
    @IntoMap
    @ClassKey(AppPlayAction::class)
    abstract fun bindAppPlayActionsHandler(handler: AppPlayAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(PauseAction::class)
    abstract fun bindPauseActionsHandler(handler: PauseAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(PlayAction::class)
    abstract fun bindPlayActionsHandler(handler: PlayAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(PlayPauseToggleAction::class)
    abstract fun bindPlayPauseToggleActionsHandler(handler: PlayPauseToggleAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(StopAction::class)
    abstract fun bindStopActionsHandler(handler: StopAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(RestartTrackAction::class)
    abstract fun bindRestartTrackActionsHandler(handler: RestartTrackAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(FastForwardAction::class)
    abstract fun bindFastForwardActionsHandler(handler: FastForwardAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(RewindAction::class)
    abstract fun bindRewindActionsHandler(handler: RewindAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(SetPlaybackSpeedAction::class)
    abstract fun bindSetPlaybackSpeedActionsHandler(handler: SetPlaybackSpeedAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(SeekToPercentAction::class)
    abstract fun bindSeekToPercentActionsHandler(handler: SeekToPercentAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(SetShuffleModeAction::class)
    abstract fun bindSetShuffleModeActionsHandler(handler: SetShuffleModeAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(SetRepeatModeAction::class)
    abstract fun bindSetRepeatModeActionsHandler(handler: SetRepeatModeAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(MuteToggleAction::class)
    abstract fun bindMuteToggleActionsHandler(handler: MuteToggleAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(OpenPhoneAudioOutputAction::class)
    abstract fun bindOpenPhoneAudioOutputActionsHandler(handler: OpenPhoneAudioOutputAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(SetVolumePercentAction::class)
    abstract fun bindSetVolumePercentActionsHandler(handler: SetVolumePercentAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(LikeAction::class)
    abstract fun bindLikeActionsHandler(handler: LikeAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(ShuffleAction::class)
    abstract fun bindShuffleActionsHandler(handler: ShuffleAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(RepeatAction::class)
    abstract fun bindRepeatActionsHandler(handler: RepeatAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(RepeatOneAction::class)
    abstract fun bindRepeatOneActionsHandler(handler: RepeatOneAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(ReverseThirtySecondsAction::class)
    abstract fun bindReverseThirtySecondsActionsHandler(handler: ReverseThirtySecondsAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(SkipThirtySecondsAction::class)
    abstract fun bindSkipThirtySecondsActionsHandler(handler: SkipThirtySecondsAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(SkipToNextAction::class)
    abstract fun bindSkipToNextActionsHandler(handler: SkipToNextAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(SkipToPrevAction::class)
    abstract fun bindSkipToPrevActionsHandler(handler: SkipToPrevAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(TaskerTaskAction::class)
    abstract fun bindTaskerTaskActionsHandler(handler: TaskerTaskAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(NullAction::class)
    abstract fun bindNullActionsHandler(handler: NullAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(OpenPlaylistAction::class)
    abstract fun bindOpenPlaylistActionsHandler(handler: OpenPlaylistAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(SearchAction::class)
    abstract fun bindSearchActionsHandler(handler: SearchAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(PlayLikedSongsAction::class)
    abstract fun bindPlayLikedSongsActionsHandler(handler: PlayLikedSongsAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(OpenPlaylistShortcutsAction::class)
    abstract fun bindOpenPlaylistShortcutsActionsHandler(handler: OpenPlaylistShortcutsAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(PlayPlaylistShortcutAction::class)
    abstract fun bindPlayPlaylistShortcutActionsHandler(handler: PlayPlaylistShortcutAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(PlayLikedSongsShuffledAction::class)
    abstract fun bindPlayLikedSongsShuffledActionsHandler(handler: PlayLikedSongsShuffledAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(PlaySpotifyLikedSongsAction::class)
    abstract fun bindPlaySpotifyLikedSongsActionsHandler(handler: PlaySpotifyLikedSongsAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(PlaySoundCloudLikesAction::class)
    abstract fun bindPlaySoundCloudLikesActionsHandler(handler: PlaySoundCloudLikesAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(PlayDeezerFlowAction::class)
    abstract fun bindPlayDeezerFlowActionsHandler(handler: PlayDeezerFlowAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(OpenSearchHistoryAction::class)
    abstract fun bindOpenSearchHistoryActionsHandler(handler: OpenSearchHistoryAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(SwitchPlayerAction::class)
    abstract fun bindSwitchPlayerActionsHandler(handler: SwitchPlayerAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(OpenLibraryAction::class)
    abstract fun bindOpenLibraryActionsHandler(handler: OpenLibraryAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(OpenLyricsAction::class)
    abstract fun bindOpenLyricsActionsHandler(handler: OpenLyricsAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(SymfoniumSyncAction::class)
    abstract fun bindSymfoniumSyncActionHandler(handler: SymfoniumSyncAction.Handler): ActionHandler<*>

    @Binds
    @IntoMap
    @ClassKey(SymfoniumMediaStartAction::class)
    abstract fun bindSymfoniumMediaStartActionHandler(handler: SymfoniumMediaStartAction.Handler): ActionHandler<*>
}
