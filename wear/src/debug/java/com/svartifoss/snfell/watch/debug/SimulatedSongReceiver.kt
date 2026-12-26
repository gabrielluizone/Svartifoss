package com.svartifoss.snfell.watch.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.SystemClock
import com.matejdro.wearutils.lifecycle.Resource
import com.svartifoss.snfell.proto.MusicState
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
 * `--ez live true` makes it a stream without a length. Exists in debug builds only (`src/debug`),
 * and its manifest entry requires `DUMP`.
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
                .setVolume(.5f)
                .build()
        val cover = intent.getStringExtra("cover")?.let(BitmapFactory::decodeFile)
        Timber.d("Simulated song %s, cover %s", state.title, cover?.width)
        connection.playbackClock.onMusicState(state, SystemClock.elapsedRealtime())
        connection.musicState.postValue(Resource.success(state))
        connection.albumArt.postValue(cover)
    }
}
