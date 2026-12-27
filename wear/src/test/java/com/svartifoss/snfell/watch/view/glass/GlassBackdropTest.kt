package com.svartifoss.snfell.watch.view.glass

import com.svartifoss.snfell.common.glass.GlassStyle
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import kotlin.coroutines.CoroutineContext

class GlassBackdropTest {
    /** Another thread, as far as the backdrop knows: nothing runs there before [run]. */
    private class Later : CoroutineDispatcher() {
        private val waiting = ArrayDeque<Runnable>()

        override fun dispatch(context: CoroutineContext, block: Runnable) {
            waiting += block
        }

        fun run() {
            while (waiting.isNotEmpty()) waiting.removeFirst().run()
        }
    }

    private val worker = Later()
    private var ready = 0
    private val backdrop = GlassBackdrop(CoroutineScope(Dispatchers.Unconfined), worker) { ready++ }
    private val clear = setOf(GlassStyle.CLEAR)

    private fun show(color: Int, styles: Set<GlassStyle> = clear) =
            backdrop.show(styles) { GlassScene.Plain(color) }

    private fun shown() = backdrop.pictureFor(GlassStyle.CLEAR)

    @Test
    fun nothingIsReadWhileNoControlIsGlass() {
        backdrop.show(emptySet()) { error("The scene was read") }
        worker.run()
        assertEquals(0, ready)
        assertNull(shown())
    }

    @Test
    fun aSceneThatLooksTheSameIsMadeOnce() {
        show(RED)
        worker.run()
        val first = shown()
        assertEquals(RED, first!!.pixels[0])
        show(RED)
        worker.run()
        assertSame(first, shown())
        assertEquals(1, ready)
    }

    @Test
    fun anotherSceneOrStyleIsMadeAgain() {
        show(RED)
        worker.run()
        val first = shown()
        show(RED, setOf(GlassStyle.CLEAR, GlassStyle.FROSTED))
        worker.run()
        assertNotSame(first, shown())
        assertEquals(RED, backdrop.pictureFor(GlassStyle.FROSTED)!!.pixels[0])
        show(BLUE)
        worker.run()
        assertEquals(BLUE, shown()!!.pixels[0])
        assertEquals(3, ready)
    }

    @Test
    fun theLastPictureStaysForAsLongAsTheNextOneTakes() {
        show(RED)
        worker.run()
        show(BLUE)
        assertEquals(RED, shown()!!.pixels[0])
        worker.run()
        assertEquals(BLUE, shown()!!.pixels[0])
    }

    @Test
    fun aSceneThatWasOvertakenIsNeverShown() {
        show(RED)
        show(BLUE)
        worker.run()
        assertEquals(1, ready)
        assertEquals(BLUE, shown()!!.pixels[0])
    }

    @Test
    fun thePicturesAreGivenBackWithTheLastControlOfGlass() {
        show(RED)
        worker.run()
        show(RED, emptySet())
        assertNull(shown())
        assertEquals(2, ready)
        // The same scene is made again for the next one.
        show(RED)
        worker.run()
        assertEquals(RED, shown()!!.pixels[0])
    }

    private companion object {
        const val RED = 0xFFCC2020.toInt()
        const val BLUE = 0xFF2020CC.toInt()
    }
}
