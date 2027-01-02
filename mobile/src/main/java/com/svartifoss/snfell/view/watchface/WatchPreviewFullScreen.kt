package com.svartifoss.snfell.view.watchface

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.Bitmap
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.google.android.material.imageview.ShapeableImageView
import com.svartifoss.snfell.R
import com.svartifoss.snfell.view.SystemBars
import com.svartifoss.snfell.view.settings.PhoneTheme
import com.svartifoss.snfell.view.watchface.sample.SampleCoverButton

/**
 * Opens the watch miniature at full-screen size.
 *
 * The miniature is a ~140dp circle docked above a settings list, which is enough to tell that a
 * setting changed and not enough to judge how it looks -- the exact question both the Watch tab
 * and a community theme's detail page exist to answer. This is deliberately the *same*
 * [WatchPreviewView] rather than a scaled bitmap of the small one: it re-renders at the larger
 * size, so text, rings and artwork are drawn at that resolution instead of being magnified.
 *
 * It is a plain [Dialog] rather than a DialogFragment because both callers are ordinary
 * Activity/Fragment screens that already own their own lifecycle, and the only state worth
 * restoring across a rotation is which surface was open -- which the caller re-supplies anyway.
 */
object WatchPreviewFullScreen {

    /**
     * Fraction of the shorter screen edge the face occupies.
     *
     * Not 1.0: a round face touching both edges reads as clipped, and the surfaces that draw to
     * the very edge (the progress ring, the edge-seek arc) need visible background around them to
     * be legible as edge treatments at all.
     */
    private const val FACE_FRACTION = 0.86f

    /**
     * Shows the dialog and hands the caller the enlarged view to configure.
     *
     * [configure] runs before the first frame and receives a view that has been given no content
     * of its own: the caller is responsible for applying either a theme profile or the live
     * preference/now-playing state, exactly as it did for its own small preview. Returns the
     * created [WatchPreviewView] so a caller driving a live ticker can keep feeding it, and null
     * if the Activity is not in a state where a dialog can be shown. [covers] gets the button that
     * changes the cover the face is drawn on; without it there is none.
     */
    fun show(
            activity: Activity,
            onDismiss: () -> Unit = {},
            host: LifecycleOwner? = activity as? LifecycleOwner,
            covers: ((SampleCoverButton) -> Unit)? = null,
            configure: (WatchPreviewView) -> Unit
    ): WatchPreviewView? {
        val content = inflate(activity) ?: return null
        val preview = content.findViewById<WatchPreviewView>(R.id.watch_preview_fullscreen)
        sizeToScreen(activity, preview)
        configure(preview)
        covers?.let { own ->
            val button = content.findViewById<SampleCoverButton>(R.id.watch_preview_fullscreen_cover)
            button.visibility = View.VISIBLE
            placeBeside(activity, button, preview.layoutParams.width)
            own(button)
        }
        return if (present(activity, content, onDismiss, host)) preview else null
    }

    /**
     * The same dialog around an author's photograph instead of a render.
     *
     * It reuses this chrome rather than growing a second one because the question is identical --
     * a circle at card size is not enough to judge a theme by -- and because the two must enlarge
     * to the same geometry, or switching between them at full screen would resize the face.
     */
    fun showImage(
            activity: Activity,
            bitmap: Bitmap,
            contentDescription: String,
            onDismiss: () -> Unit = {}
    ): Boolean {
        val content = inflate(activity) ?: return false
        content.findViewById<WatchPreviewView>(R.id.watch_preview_fullscreen).visibility = View.GONE
        val image = content.findViewById<ShapeableImageView>(R.id.watch_preview_fullscreen_image)
        sizeToScreen(activity, image)
        image.setImageBitmap(bitmap)
        image.contentDescription = contentDescription
        image.visibility = View.VISIBLE
        return present(activity, content, onDismiss)
    }

    private fun inflate(activity: Activity): FrameLayout? {
        if (activity.isFinishing || activity.isDestroyed) return null
        return activity.layoutInflater
                .inflate(R.layout.dialog_watch_preview_fullscreen, null) as FrameLayout
    }

    private fun sizeToScreen(activity: Activity, view: View) {
        val metrics = activity.resources.displayMetrics
        val size = (minOf(metrics.widthPixels, metrics.heightPixels) * FACE_FRACTION).toInt()
        view.layoutParams = (view.layoutParams as FrameLayout.LayoutParams).apply {
            width = size
            height = size
        }
    }

    /** In the empty part of the screen next to the face: under it, or after it in landscape. */
    private fun placeBeside(activity: Activity, button: View, faceSize: Int) {
        val metrics = activity.resources.displayMetrics
        val away = faceSize / 2f + button.layoutParams.height * .6f
        if (metrics.heightPixels >= metrics.widthPixels) button.translationY = away
        else button.translationX = if (activity.resources.configuration.layoutDirection ==
                View.LAYOUT_DIRECTION_RTL) -away else away
    }

    private fun present(
            activity: Activity,
            content: FrameLayout,
            onDismiss: () -> Unit,
            host: LifecycleOwner? = activity as? LifecycleOwner
    ): Boolean {
        val dialog = Dialog(activity, R.style.SvtfsFullScreenPreviewDialog).apply {
            setContentView(content, ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT))
            setCanceledOnTouchOutside(true)
        }
        content.setOnClickListener { dialog.dismiss() }
        // Closed with the screen that opened it: nobody else holds the dialog, so a rotation
        // used to leak its window (WindowLeaked) after its live preview had already stopped.
        val closeWithHost = object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) {
                if (dialog.isShowing) dialog.dismiss()
            }
        }
        host?.lifecycle?.addObserver(closeWithHost)
        dialog.setOnDismissListener {
            host?.lifecycle?.removeObserver(closeWithHost)
            onDismiss()
        }
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            SystemBars.fillDialog(this, content, darkMarks = !PhoneTheme.isDark(activity))
        }
        dialog.show()
        return true
    }
}
