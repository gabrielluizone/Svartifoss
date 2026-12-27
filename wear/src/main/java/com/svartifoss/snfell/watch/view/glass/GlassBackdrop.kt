package com.svartifoss.snfell.watch.view.glass

import com.svartifoss.snfell.common.glass.GlassBaker
import com.svartifoss.snfell.common.glass.GlassBehind
import com.svartifoss.snfell.common.glass.GlassOrder
import com.svartifoss.snfell.common.glass.GlassRow
import com.svartifoss.snfell.common.glass.GlassRowTints
import com.svartifoss.snfell.common.glass.GlassStyle
import com.svartifoss.snfell.common.glass.GlassTone
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Keeps the picture that the player's glass controls show through them.
 *
 * It is made once for a cover, away from the main thread, and again only when something it shows has
 * changed, so glass that rests costs nothing. Until the first one is there the glass is one plain
 * colour. With a new cover it keeps the last picture for the moment the new one takes.
 */
internal class GlassBackdrop(
        private val scope: CoroutineScope,
        private val worker: CoroutineDispatcher = Dispatchers.Default,
        private val onReady: () -> Unit
) {
    private var shown: Pair<GlassScene, Set<GlassStyle>>? = null
    private var job: Job? = null
    private var pictures: Map<GlassStyle, GlassBehind> = emptyMap()

    fun pictureFor(style: GlassStyle?): GlassBehind? = style?.let(pictures::get)

    /** Asks for the picture of a scene in [styles]. With none of them [scene] is not even read. */
    fun show(styles: Set<GlassStyle>, scene: () -> GlassScene) {
        val next = if (styles.isEmpty()) null else scene() to styles
        if (next == shown) return
        shown = next
        job?.cancel()
        job = null
        if (next == null) {
            pictures = emptyMap()
            onReady()
            return
        }
        job = scope.launch {
            pictures = withContext(worker) { make(next.first, next.second) }
            onReady()
        }
    }

    private fun make(scene: GlassScene, styles: Set<GlassStyle>): Map<GlassStyle, GlassBehind> {
        val picture = scene.picture()
        val made = styles.associateWith(picture::softenedFor)
        if (!warm) {
            // The very first sheet takes many times as long as the ones after it, because its code
            // has yet to be translated. Made here, it does not hold up the screen.
            warm = true
            GlassBaker().bake(GlassOrder(styles.first(), GlassRow.cut(88f, 30f, 176f, 60f, .5f),
                    GlassRowTints(GlassTone.BOTH, WARM_UP_COLOR).at(.5f)), made.values.first())
        }
        return made
    }

    private companion object {
        const val WARM_UP_COLOR = 0xFF6688AA.toInt()

        @Volatile
        var warm = false
    }
}
