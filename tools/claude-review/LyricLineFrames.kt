import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.AbstractApplier
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composition
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.snapshots.SnapshotStateObserver
import com.svartifoss.snfell.watch.util.WatchMotion
import com.svartifoss.snfell.watch.view.rememberLineProgress
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * The bar under the line being sung, at 60 frames a second: how many of them it asks for and how
 * many times it is drawn. "Agora" is the app's own rememberLineProgress. "Antes" is what the two
 * screens did before. The clock is driven by hand, so every run gives the same numbers.
 */
fun main() {
    println("Barra do verso a 60 Hz: quadros pedidos e redesenhos por segundo")
    // The lyrics screen has one bar for each line. Verse has one for all of them.
    table("Tela de letras, uma leitura a cada 250 ms", tickMs = 250L, barPerLine = true)
    table("Layout Verse, uma leitura a cada 500 ms", tickMs = 500L, barPerLine = false)
}

private fun table(screen: String, tickMs: Long, barPerLine: Boolean) {
    println(screen)
    println("  verso        antes          agora   com economia de bateria")
    for (seconds in listOf(2, 3, 4, 6, 10)) {
        fun run(bar: @Composable (Float) -> State<Float>) =
                count(seconds * 1_000L, tickMs, barPerLine, bar)
        val before = run { animateFloatAsState(it, tween(240), label = "before") }
        val now = run { rememberLineProgress(it, label = "now") }
        batterySaver(true)
        val saving = run { rememberLineProgress(it, label = "saving") }
        batterySaver(false)
        println("  %3d s  %s  %s  %s".format(seconds, before, now, saving))
    }
}

private class Count(private val asked: Double, private val drawn: Double) {
    override fun toString() = "%5.1f / %5.1f".format(asked, drawn)
}

private fun count(
        lineMs: Long,
        tickMs: Long,
        barPerLine: Boolean,
        bar: @Composable (Float) -> State<Float>,
): Count {
    val queue = Queue()
    val clock = BroadcastFrameClock()
    val scope = CoroutineScope(queue + clock + Job())
    val recomposer = Recomposer(scope.coroutineContext)
    scope.launch(start = CoroutineStart.UNDISPATCHED) { recomposer.runRecomposeAndApplyChanges() }

    val position = mutableLongStateOf(0L)
    lateinit var current: State<Float>
    val composition = Composition(NoTree(), recomposer)
    composition.setContent {
        val now = position.longValue
        val progress = (now % lineMs) / lineMs.toFloat()
        if (barPerLine) key(now / lineMs) { current = bar(progress) } else current = bar(progress)
    }

    // The draw pass: it runs again when what it read has changed, or when the bar is another one.
    var stale = true
    val onChange: (Unit) -> Unit = { stale = true }
    val reads = SnapshotStateObserver { it() }.apply { start() }
    var last: State<Float>? = null
    var asked = 0
    var drawn = 0
    var nextTick = tickMs
    for (frame in 1..SECONDS * 60) {
        val nanos = frame * 1_000_000_000L / 60
        while (nextTick * 1_000_000L <= nanos) {
            position.longValue = nextTick
            nextTick += tickMs
        }
        Snapshot.sendApplyNotifications()
        queue.drain()
        if (clock.hasAwaiters) asked++
        clock.sendFrame(nanos)
        queue.drain()
        Snapshot.sendApplyNotifications()
        queue.drain()
        if (stale || last !== current) {
            stale = false
            last = current
            drawn++
            reads.observeReads(Unit, onChange) { current.value }
        }
    }
    reads.stop()
    composition.dispose()
    scope.cancel()
    queue.drain()
    return Count(asked / SECONDS.toDouble(), drawn / SECONDS.toDouble())
}

private fun batterySaver(on: Boolean) {
    WatchMotion::class.java.getDeclaredMethod("setBatterySaver", Boolean::class.java)
            .apply { isAccessible = true }
            .invoke(WatchMotion, on)
}

/** What the composition launches, run between the frames. */
private class Queue : CoroutineDispatcher() {
    private val waiting = ArrayDeque<Runnable>()
    override fun dispatch(context: CoroutineContext, block: Runnable) { waiting.add(block) }
    fun drain() { while (waiting.isNotEmpty()) waiting.removeFirst().run() }
}

private class NoTree : AbstractApplier<Unit>(Unit) {
    override fun insertTopDown(index: Int, instance: Unit) = Unit
    override fun insertBottomUp(index: Int, instance: Unit) = Unit
    override fun remove(index: Int, count: Int) = Unit
    override fun move(from: Int, to: Int, count: Int) = Unit
    override fun onClear() = Unit
}

private const val SECONDS = 30
