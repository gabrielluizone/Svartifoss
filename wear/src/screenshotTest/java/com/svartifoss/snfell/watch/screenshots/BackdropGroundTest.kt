package com.svartifoss.snfell.watch.screenshots

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.svartifoss.snfell.common.PlayerBackgroundStyle
import com.svartifoss.snfell.common.ResolvedBackgroundLayer
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.watch.view.PlayerBackgroundDrawable
import com.svartifoss.snfell.watch.view.averagedArt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The ground that text on a Compose layout is measured on is as dark as what the layout draws. The
 * time of Poster lies on the dark foot of its background, and came out black on it over a pale cover.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class)
class BackdropGroundTest {

    /** How light the foot of Poster is over a white cover. */
    private fun foot(whole: Boolean): Double {
        val size = 48
        val picture = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
        PlayerBackgroundDrawable(
                layers = listOf(ResolvedBackgroundLayer.Wash(PlayerBackgroundStyle.POSTER, 1f)),
                primary = TEAL, secondary = TEAL, tertiary = TEAL, materialSurface = TEAL,
                materialSurfaceSoftened = false, density = 1f, wholeGradients = whole).apply {
            setBounds(0, 0, size, size)
        }.draw(Canvas(picture))
        return Legibility.luminance(picture.getPixel(size / 2, (size * .86f).toInt()))
    }

    @Test
    fun theFootOfPosterIsMeasuredAsDarkAsItIsDrawn() {
        // White under a tint of .12 and a black of .63.
        assertTrue("${foot(whole = true)}", foot(whole = true) in .06..0.16)
    }

    @Test
    fun classicKeepsTheFaintOneItDraws() {
        assertTrue("${foot(whole = false)}", foot(whole = false) > .6)
    }

    /** The cover of Citrus: black dots on yellow, and the small picture had landed on the dots. */
    @Test
    fun aBlurredCoverIsMeasuredByItsAverage() {
        for (side in listOf(480, 300, 1000, 720, 97)) {
            val art = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
            val ink = Paint().apply { color = Color.BLACK }
            val step = side / 16f
            for (row in 0..15) for (column in 0..15) {
                Canvas(art).drawCircle((column + .5f) * step, (row + .5f) * step, step * .3f, ink)
            }
            val small = averagedArt(art, Rect(0, 0, side, side), 8, Paint(Paint.FILTER_BITMAP_FLAG))
            assertEquals(8, small.width)
            // Dots of .3 cover 28 % of it.
            for (x in 1..6) for (y in 1..6) assertEquals("$side $x $y", 184.0, Color.red(small.getPixel(x, y)).toDouble(), 12.0)
        }
    }

    private companion object {
        const val TEAL = 0xFF8CB5A8.toInt()
    }
}
