package com.svartifoss.snfell.common.scene

import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executors
import timber.log.Timber

/**
 * The pictures of the song on screen.
 *
 * They take longer to make than a frame may, so they are made on a thread of their own, and the
 * ones before stay until [ready] is called. When several songs are asked for in a row, only the
 * last one is made. All of it is used from the main thread.
 */
class SceneStage(private val fonts: SceneFonts, private val ready: () -> Unit) {
    class Shown(val scene: Scene, val song: SceneSong, val pictures: Scene.Prepared)

    var shown: Shown? = null
        private set

    @Volatile
    private var asked: Pair<Scene, SceneSong>? = null

    /** Asks for the pictures of [song]. With [wait] they are in [shown] when this returns. */
    fun show(scene: Scene, song: SceneSong, wait: Boolean = false) {
        shown?.let {
            if (it.scene === scene && it.song == song) {
                asked = null
                return
            }
        }
        val wanted = scene to song
        if (wait) {
            asked = null
            make(wanted)?.let { shown = it }
            return
        }
        if (asked == wanted) return
        asked = wanted
        maker.execute {
            // Whatever was asked for after this one is what will be seen.
            if (asked !== wanted) return@execute
            val made = make(wanted)
            main.post {
                if (asked === wanted && made != null) {
                    asked = null
                    shown = made
                    ready()
                }
            }
        }
    }

    /** Lets the pictures go, and whatever is still being made. */
    fun clear() {
        asked = null
        shown = null
    }

    private fun make(wanted: Pair<Scene, SceneSong>): Shown? = try {
        val (scene, song) = wanted
        Shown(scene, song, scene.prepare(song, ScenePen(fonts)))
    } catch (e: Exception) {
        // A cover that was freed meanwhile, or no memory for one more picture.
        Timber.w(e, "Could not make the pictures of a layout")
        null
    }

    private companion object {
        val main = Handler(Looper.getMainLooper())
        val maker = Executors.newSingleThreadExecutor { work ->
            Thread(work, "SceneStage").apply {
                isDaemon = true
                priority = Thread.NORM_PRIORITY - 1
            }
        }
    }
}
