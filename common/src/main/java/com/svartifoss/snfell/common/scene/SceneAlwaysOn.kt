package com.svartifoss.snfell.common.scene

import android.graphics.Canvas
import com.svartifoss.snfell.common.AmbientRoom
import com.svartifoss.snfell.common.AodClockNotes

/** The always-on screen of a drawn layout, for the watch and for the phone's miniature. */
object SceneAlwaysOn {
    /** Takes what is drawn only to see how far down the text goes. */
    private val nowhere = Canvas()

    /**
     * Draws [scene] on a screen [width] pixels wide. Mini buttons that begin at [rowTop], a part of
     * the height, get their room: the drawing is smaller, its lines of text keep their size.
     *
     * @return how large it is then, from the middle of the top of the screen.
     */
    fun draw(scene: Scene, pen: ScenePen, canvas: Canvas, width: Float, now: SceneMoment, rowTop: Float): Float {
        var scale = 1f
        pen.stand(now.clockNotes, SceneFont(now.titleFamily), now.ink(NOTES))
        if (rowTop < 1f) {
            pen.on(nowhere, SceneMath.SIZE) { scene.drawAlwaysOn(pen, now) }
            scale = AmbientRoom.sceneScale(pen.textEnd / SceneMath.SIZE, rowTop)
        }
        pen.lineScale = 1f / scale
        canvas.save()
        canvas.translate(width * (1f - scale) / 2f, 0f)
        pen.on(canvas, width * scale) { scene.drawAlwaysOn(pen, now) }
        canvas.restore()
        pen.lineScale = 1f
        pen.stand(AodClockNotes.NONE, SceneFont(now.titleFamily), 0)
        return scale
    }

    private const val NOTES = .62f
}
