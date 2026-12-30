package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Shader
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix

/*
 * What the ten layouts the owner chose on 2026-12-30 share. Each of them is also a set of pieces
 * that other themes can take: its panels are a panel style ([com.svartifoss.snfell.common.panel]),
 * its letters are families of the font picker, and its grounds are backgrounds of their own.
 */

/** A song without a cover: a soft field of its three colours, so that nothing is left empty. */
internal fun stillCover(song: SceneSong, pen: ScenePen, size: Float = 64f): SceneCover =
        song.cover ?: SceneCover(pen.paint(1f, size, size) {
            canvas.drawRect(0f, 0f, size, size, shade(LinearGradient(0f, 0f, size, size,
                    intArrayOf(song.colors.m[40], song.colors.s[30], song.colors.t[25]), null, Shader.TileMode.CLAMP)))
            glow(size * .32f, size * .3f, size * .6f, song.colors.m[80], .45f)
        })

/** How light a colour is, from 0 to 1. */
internal fun lightOf(color: Int): Float =
        (.3f * (color shr 16 and 0xFF) + .59f * (color shr 8 and 0xFF) + .11f * (color and 0xFF)) / 255f

/** The same scatter for the same [seed], from 0 to 1, with nothing kept. For what moves. */
internal fun scatter(seed: Int): Float {
    var h = seed * -0x61c88647
    h = h xor (h ushr 15)
    h *= 0x2c1b3c6d
    h = h xor (h ushr 12)
    return (h ushr 8) / 16_777_216f
}

/** [bitmap] in one colour: dark parts in [dark], light ones in [light]. */
internal fun toned(colors: IntArray, across: Int, dark: Int, light: Int): Bitmap {
    val pixels = IntArray(colors.size) { mix(dark, light, lightOf(colors[it])) }
    return Bitmap.createBitmap(pixels, across, colors.size / across, Bitmap.Config.ARGB_8888)
}
