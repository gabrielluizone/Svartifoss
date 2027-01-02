package com.svartifoss.snfell.watch.screenshots

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.svartifoss.snfell.common.PlayerBackgroundStyle
import com.svartifoss.snfell.common.ResolvedBackgroundLayer
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.watch.view.PlayerBackgroundDrawable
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

    private companion object {
        const val TEAL = 0xFF8CB5A8.toInt()
    }
}
