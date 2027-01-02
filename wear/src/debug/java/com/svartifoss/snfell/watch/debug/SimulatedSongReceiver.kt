package com.svartifoss.snfell.watch.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.SystemClock
import com.google.android.gms.wearable.DataItem
import com.google.android.gms.wearable.DataItemAsset
import com.matejdro.wearutils.lifecycle.Resource
import com.svartifoss.snfell.common.ScreenButtons
import com.svartifoss.snfell.common.actions.StandardActions
import com.svartifoss.snfell.common.buttonconfig.GESTURE_SINGLE_TAP
import com.svartifoss.snfell.proto.MusicState
import com.svartifoss.snfell.proto.WatchActions
import com.svartifoss.snfell.watch.communication.PhoneConnection
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import timber.log.Timber

/**
 * A song without a phone, from `adb`, to look at a layout on an emulator.
 *
 * It enters where a state from the phone does, so everything after that is the real code. The
 * cover is a picture file that the app may read. With no `title` nothing plays.
 *
 * ```
 * adb push cover.png /data/local/tmp/cover.png
 * adb shell am broadcast -n com.svartifoss.snfell/.watch.debug.SimulatedSongReceiver \
 *     --es title "Harbour Lights" --es artist "The Long Weekend" --es cover /data/local/tmp/cover.png \
 *     --el position 83000 --el duration 236000 --ez playing true
 * ```
 *
 * `--ez live true` makes it a stream without a length, and `--ez buttons true` adds the row of three
 * mini buttons. `--ez shuffled true` has shuffle on. Exists in debug builds only (`src/debug`), and its manifest entry requires `DUMP`.
 */
class SimulatedSongReceiver : BroadcastReceiver() {
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Access {
        fun phoneConnection(): PhoneConnection
    }

    override fun onReceive(context: Context, intent: Intent) {
        val connection = EntryPointAccessors
                .fromApplication(context.applicationContext, Access::class.java).phoneConnection()
        val state = MusicState.newBuilder()
                .setTitle(intent.getStringExtra("title").orEmpty())
                .setArtist(intent.getStringExtra("artist").orEmpty())
                .setPlaying(intent.getBooleanExtra("playing", true) && intent.hasExtra("title"))
                .setPositionMs(intent.getLongExtra("position", 0L))
                .setDurationMs(intent.getLongExtra("duration", 0L))
                .setPositionAgeMs(0L)
                .setLive(intent.getBooleanExtra("live", false))
                .setSeekable(true)
                .setShuffleEnabled(intent.getBooleanExtra("shuffled", false))
                .setVolume(.5f)
                .build()
        val cover = intent.getStringExtra("cover")?.let(BitmapFactory::decodeFile)
        Timber.d("Simulated song %s, cover %s", state.title, cover?.width)
        connection.playbackClock.onMusicState(state, SystemClock.elapsedRealtime())
        connection.musicState.postValue(Resource.success(state))
        connection.albumArt.postValue(cover)
        if (intent.getBooleanExtra("buttons", false)) {
            connection.rawPlaybackConfig.postValue(threeButtons())
            connection.rawStoppedConfig.postValue(threeButtons())
        }
        connection.audioOutput.postValue(intent.getStringExtra("output")?.let { name ->
            val icon = androidx.core.content.ContextCompat.getDrawable(context, when (intent.getStringExtra("outputKind")) {
                "phone" -> com.svartifoss.snfell.common.R.drawable.trial_phone
                "earbuds" -> com.svartifoss.snfell.common.R.drawable.trial_earbuds
                else -> com.svartifoss.snfell.common.R.drawable.trial_headphones
            })!!.mutate().apply { setTint(android.graphics.Color.WHITE); setBounds(0, 0, 96, 96) }
            val picture = android.graphics.Bitmap.createBitmap(96, 96, android.graphics.Bitmap.Config.ARGB_8888)
            icon.draw(android.graphics.Canvas(picture))
            com.svartifoss.snfell.watch.communication.CustomListItemWithIcon(
                    com.svartifoss.snfell.proto.CustomList.ListEntry.newBuilder()
                            .setEntryId("x").setEntryTitle(name).build(), picture)
        })
        if (intent.getBooleanExtra("zones", false)) {
            connection.rawPlaybackConfig.postValue(fourZones())
            connection.rawStoppedConfig.postValue(fourZones())
        }
    }

    private fun fourZones(): DataItem {
        val config = WatchActions.newBuilder().setVolumeStep(.1f)
        listOf(StandardActions.ACTION_SKIP_TO_PREV, StandardActions.ACTION_VOLUME_UP,
                StandardActions.ACTION_SKIP_TO_NEXT, StandardActions.ACTION_VOLUME_DOWN).forEachIndexed { zone, action ->
            config.addActions(WatchActions.ProtoButtonInfo.newBuilder().setPhysicalButton(false)
                    .setButtonIndex(zone).setGesture(GESTURE_SINGLE_TAP)
                    .setActionKey(action).setIconTintable(true))
        }
        return Sent(config.build().toByteArray())
    }

    private fun threeButtons(): DataItem {
        val config = WatchActions.newBuilder().setVolumeStep(.1f)
        listOf(StandardActions.ACTION_LIKE, StandardActions.ACTION_OPEN_PLAYLIST_MENU,
                StandardActions.ACTION_OPEN_MENU).forEachIndexed { index, action ->
            config.addActions(WatchActions.ProtoButtonInfo.newBuilder().setPhysicalButton(false)
                    .setButtonIndex(ScreenButtons.ALL_SLOTS[index]).setGesture(GESTURE_SINGLE_TAP)
                    .setActionKey(action).setIconTintable(true))
        }
        return Sent(config.build().toByteArray())
    }

    /** Something the phone would have sent. */
    private class Sent(private val bytes: ByteArray) : DataItem {
        override fun getUri(): Uri = Uri.EMPTY
        override fun getData(): ByteArray = bytes
        override fun setData(data: ByteArray?): DataItem = this
        override fun getAssets(): Map<String, DataItemAsset> = emptyMap()
        override fun freeze(): DataItem = this
        override fun isDataValid(): Boolean = true
    }
}
