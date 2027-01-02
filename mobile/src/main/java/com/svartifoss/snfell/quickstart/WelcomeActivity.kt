package com.svartifoss.snfell.quickstart

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Shader
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.PaintDrawable
import android.graphics.drawable.ShapeDrawable
import android.graphics.drawable.shapes.RectShape
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.activity.addCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityOptionsCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.preference.PreferenceManager
import com.google.android.material.button.MaterialButton
import com.svartifoss.snfell.NotificationService
import com.svartifoss.snfell.R
import com.svartifoss.snfell.config.ConfigImport
import com.svartifoss.snfell.view.animationsEnabled
import com.svartifoss.snfell.view.Notice
import com.svartifoss.snfell.view.SvtfsAccent
import com.svartifoss.snfell.view.SvtfsActivity
import com.svartifoss.snfell.view.SystemBars
import com.svartifoss.snfell.view.applySvtfsDialogStyling
import com.svartifoss.snfell.view.settings.PhoneTheme
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * The first screen of a new install, before the quick start: a photo from edge to edge, the logo
 * above and the ways in below, as the opening screens of banking apps do. Get started goes on to the
 * quick start ([QuickStartActivity]). Restore backup brings back a previous setup.
 *
 * [QuickStartPrompt] opens it once, in place of the quick start; the help screen still opens the
 * quick start alone. The photos come from Unsplash ([WelcomeSlideshow.photos], credited in the
 * app's Credits screen and in `licenses/unsplash/`) and change slowly while the screen is up, unless
 * the system's animations are off. It is always dark, whatever the app's theme, because it stands on a photo.
 *
 * The buttons carry no colour of the app: they sit side by side ([WelcomeButtonRow]), each on the
 * same pane of frosted glass over the photo ([WelcomeGlass]), with no edge. The logo is in the
 * middle at the top, and comes from the opening animation the first time ([WelcomeIntro]).
 */
class WelcomeActivity : SvtfsActivity(), SystemBars.Handled {

    private val drawables = mapOf(
            "waterfall" to R.drawable.welcome_photo_waterfall,
            "mist" to R.drawable.welcome_photo_mist,
            "stars" to R.drawable.welcome_photo_stars,
            "road" to R.drawable.welcome_photo_road,
            "peak" to R.drawable.welcome_photo_peak,
            "lamp" to R.drawable.welcome_photo_lamp,
    )
    private val photos = WelcomeSlideshow.photos.filter { it.key in drawables }

    private lateinit var root: View
    private lateinit var column: LinearLayout
    private lateinit var brand: View
    private lateinit var body: View
    private lateinit var mark: View
    private lateinit var wordmark: View
    private lateinit var words: List<View>
    private lateinit var back: ImageView
    private lateinit var front: ImageView
    private var accent = 0
    private var animate = true

    private var index = 0
    private var shown: ImageView? = null
    private var drift: ObjectAnimator? = null
    private var insets: WindowInsetsCompat? = null

    /** The introduction while it runs, and then null. */
    private var intro: WelcomeIntro? = null
    private val introOver = CompletableDeferred<Unit>()
    private var ignoringTouch = false
    private var darkMarks: Boolean? = null

    /** What the glass shows of each photo view, while that view holds a photo. */
    private val glassLayers = HashMap<ImageView, GlassLayer>()
    private var glasses: List<View> = emptyList()

    private val restoreLauncher = registerForActivityResult(
            ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(::restoreFrom) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        animate = animationsEnabled(this)
        val introduces = animate && savedInstanceState == null
        window.setBackgroundDrawable(ColorDrawable(if (introduces) openingBackground() else Color.BLACK))
        setContentView(R.layout.activity_welcome)

        root = findViewById(R.id.welcome_root)
        column = findViewById(R.id.welcome_column)
        brand = findViewById(R.id.welcome_brand)
        body = findViewById(R.id.welcome_body)
        mark = findViewById(R.id.welcome_mark)
        wordmark = findViewById(R.id.welcome_wordmark)
        words = listOf(R.id.welcome_title, R.id.welcome_subtitle, R.id.welcome_buttons).map(::findViewById)
        back = findViewById(R.id.welcome_photo_back)
        front = findViewById(R.id.welcome_photo_front)
        index = savedInstanceState?.getInt(STATE_INDEX, 0)?.coerceIn(0, max(photos.lastIndex, 0)) ?: 0

        layOutAroundBars()

        accent = SvtfsAccent.resolve(this)
        // Glass rather than a colour: the buttons take the photo's own colours, blurred, and both
        // the same pane, side by side.
        val density = resources.displayMetrics.density
        glasses = listOf(
                glass(R.id.welcome_start_glass, density),
                glass(R.id.welcome_restore_glass, density))
        findViewById<MaterialButton>(R.id.welcome_start).setOnClickListener { openQuickStart() }
        findViewById<MaterialButton>(R.id.welcome_restore).setOnClickListener {
            if (intent.getBooleanExtra(EXTRA_PREVIEW, false)) {
                Notice.info(this, R.string.dev_preview_restore)
            } else restoreLauncher.launch(arrayOf("application/json", "*/*"))
        }
        findViewById<View>(R.id.welcome_scroll).setOnScrollChangeListener { _, _, _, _, _ -> refreshGlass() }
        // Back from a developer preview returns to Settings. First access stays at the welcome screen.
        if (!intent.getBooleanExtra(EXTRA_PREVIEW, false)) {
            QuickStartPrompt.markSeen(this)
            onBackPressedDispatcher.addCallback(this) { moveTaskToBack(true) }
        }
        findViewById<View>(R.id.welcome_scrim).background = scrim()
        if (introduces) introduce() else {
            introOver.complete(Unit)
            reveal()
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { runSlideshow() }
        }
    }

    override fun onStart() {
        super.onStart()
        // Asked again on every start, because the theme puts its own marks on the window too.
        darkMarks = null
        markBars()
    }

    /** White marks on both bars, because the screen is dark in the light theme too, except while the
     *  light theme's opening draws its strokes. They turn white before the logo leaves, and show up
     *  with the photo: the system lays the whole window out again for it, and in the middle of the
     *  way up that held the logo for a moment. */
    private fun markBars() {
        val dark = intro?.traces == true && !PhoneTheme.isDark(this)
        if (dark == darkMarks) return
        darkMarks = dark
        WindowCompat.getInsetsController(window, root).apply {
            isAppearanceLightStatusBars = dark
            isAppearanceLightNavigationBars = dark
        }
    }

    override fun onStop() {
        // Whoever comes back finds the screen ready, not the middle of a movement.
        intro?.finish()
        drift?.cancel()
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(STATE_INDEX, index)
    }

    override fun finish() {
        super.finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

    /** A touch during the introduction goes to its end. Once the buttons show, a touch on one also
     *  presses it; before that, the whole touch is spent on the introduction, or it could press a
     *  button nobody has seen yet. */
    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            val running = intro
            ignoringTouch = running != null && !running.showsActions
            if (ignoringTouch) running?.skip() else running?.finish()
        }
        return ignoringTouch || super.dispatchTouchEvent(event)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && !event.isSystem) intro?.finish()
        return super.dispatchKeyEvent(event)
    }

    /** The photo goes on behind both bars; the logo and the buttons stay clear of them, and on a
     *  wide screen the column keeps to a readable width in the middle. */
    private fun layOutAroundBars() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            WindowCompat.setDecorFitsSystemWindows(window, false)
            SystemBars.clear(window)
        }
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, given ->
            insets = given
            placeColumn()
            WindowInsetsCompat.CONSUMED
        }
        root.addOnLayoutChangeListener { _, left, _, right, _, oldLeft, _, oldRight, _ ->
            if (right - left != oldRight - oldLeft) placeColumn()
        }
        ViewCompat.requestApplyInsets(root)
    }

    private fun placeColumn() {
        val density = resources.displayMetrics.density
        val taken = insets?.let(SystemBars::taken)
        val margin = (24 * density).roundToInt()
        val widest = (MAX_COLUMN_DP * density).roundToInt()
        val centring = if (root.width > 0) max(0, (root.width - widest) / 2) else 0
        column.updatePadding(
                left = max(margin + (taken?.left ?: 0), centring),
                right = max(margin + (taken?.right ?: 0), centring),
                top = taken?.top ?: 0,
                bottom = taken?.bottom ?: 0)
    }

    private suspend fun runSlideshow() {
        if (photos.isEmpty()) return
        if (shown == null) show(index, first = true)
        else startDrift(shown!!)
        introOver.await()
        if (!WelcomeSlideshow.rotates(photos.size, animate)) return
        while (true) {
            delay(WelcomeSlideshow.HOLD_MS)
            index = WelcomeSlideshow.next(index, photos.size)
            show(index, first = false)
        }
    }

    /**
     * Puts photo [at] on screen. The two image views take turns: the front one fades in over the
     * back one, or the back one is filled under the front one and the front one fades out, so the
     * change is a real crossfade either way.
     */
    private suspend fun show(at: Int, first: Boolean) {
        val photo = photos[at]
        val decoded = decode(photo)
        val covered = intro?.takeIf { it.coversPhoto }
        if (decoded == null) {
            covered?.photoReady()
            return
        }
        val incoming = if (shown === front) back else front
        val outgoing = shown
        incoming.setImageBitmap(decoded.photo)
        glassLayers.remove(incoming)
        decoded.blur?.let { glassLayers[incoming] = GlassLayer(incoming, decoded.photo, it) }
        incoming.scaleX = 1f
        incoming.scaleY = 1f
        val fade = if (first) FIRST_FADE_MS else WelcomeSlideshow.FADE_MS
        if (incoming === front) {
            front.animate().cancel()
            if (animate && covered == null) front.animate().alpha(1f).setDuration(fade)
                    .setInterpolator(FastOutSlowInInterpolator()).setUpdateListener { refreshGlass() }.start()
            else front.alpha = 1f
        } else {
            back.alpha = 1f
            front.animate().cancel()
            if (animate) front.animate().alpha(0f).setDuration(fade)
                    .setInterpolator(FastOutSlowInInterpolator()).setUpdateListener { refreshGlass() }.start()
            else front.alpha = 0f
        }
        shown = incoming
        refreshGlass()
        startDrift(incoming)
        covered?.photoReady()
        if (outgoing != null && outgoing !== incoming) outgoing.postDelayed({
            // The photo that left keeps no bitmap it no longer shows.
            if (shown !== outgoing) {
                outgoing.setImageDrawable(null)
                glassLayers.remove(outgoing)
            }
        }, fade + 50L)
    }

    private fun startDrift(view: ImageView) {
        drift?.cancel()
        // The introduction moves the first photo itself.
        if (!animate || intro != null) return
        drift = ObjectAnimator.ofPropertyValuesHolder(view,
                PropertyValuesHolder.ofFloat(View.SCALE_X, view.scaleX, WelcomeSlideshow.DRIFT_SCALE),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, view.scaleY, WelcomeSlideshow.DRIFT_SCALE)).apply {
            duration = WelcomeSlideshow.HOLD_MS + 2 * WelcomeSlideshow.FADE_MS
            interpolator = LinearInterpolator()
            addUpdateListener { refreshGlass() }
            start()
        }
    }

    /** The first open: the opening's logo draws itself, goes up to its place here and brings the rest
     *  of the screen with it. Nothing waits for it: a touch goes to its end. */
    private fun introduce() {
        val host = root as FrameLayout
        val view = WelcomeIntroView(this, openingBackground(), SvtfsAccent.resolve(this))
        // Over the photo and its shade, and under the words and the logo's own place.
        host.addView(view, host.indexOfChild(findViewById(R.id.welcome_scroll)))
        brand.alpha = 1f
        body.alpha = 1f
        mark.alpha = 0f
        // As pictures while they move: text drawn in place jumps from one line of pixels to the next,
        // which shows when it is slow, and fading it needs a picture on every frame anyway.
        val texts = words.take(2) + wordmark
        texts.forEach { it.setLayerType(View.LAYER_TYPE_HARDWARE, null) }
        intro = WelcomeIntro(this, view, mark, place = ::place, onEnd = {
            intro = null
            mark.alpha = 1f
            texts.forEach { it.setLayerType(View.LAYER_TYPE_NONE, null) }
            host.removeView(view)
            window.setBackgroundDrawable(ColorDrawable(Color.BLACK))
            markBars()
            shown?.let(::startDrift)
            introOver.complete(Unit)
        })
        intro?.start(afterSplash = !intent.getBooleanExtra(EXTRA_PREVIEW, false))
    }

    /** From Android 12 on the system draws the first strokes, in front of a colour of its own. The same
     *  one behind it keeps the screen still while the system hands them over. */
    private fun openingBackground(): Int =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !intent.getBooleanExtra(EXTRA_PREVIEW, false)) {
                getColor(R.color.launch_background)
            } else PhoneTheme.background(this)

    private fun place(frame: WelcomeIntroFrame, below: Float) {
        val density = resources.displayMetrics.density
        // The name comes out from behind the logo, and goes the last of the way up with it.
        val side = if (root.layoutDirection == View.LAYOUT_DIRECTION_RTL) 1 else -1
        wordmark.alpha = max(frame.name, UNSEEN)
        wordmark.translationX = (1f - frame.name) * NAME_SHIFT_DP * density * side
        wordmark.translationY = below
        words.zip(listOf(frame.headline, frame.lede, frame.actions)) { view, arrived ->
            view.alpha = max(arrived, UNSEEN)
            view.translationY = (1f - arrived) * RISE_DP * density
        }
        shown?.let {
            it.scaleX = 1f + (WelcomeIntroMotion.PHOTO_SCALE - 1f) * (1f - frame.settle)
            it.scaleY = it.scaleX
        }
        markBars()
        refreshGlass()
    }

    /** The logo and actions appear immediately while the first photo decodes. */
    private fun reveal() {
        if (brand.alpha == 1f && body.alpha == 1f) return
        if (!animate) {
            brand.alpha = 1f
            body.alpha = 1f
            return
        }
        val rise = RISE_DP * resources.displayMetrics.density
        brand.translationY = -rise / 2
        body.translationY = rise
        brand.animate().alpha(1f).translationY(0f)
                .setDuration(REVEAL_MS).setInterpolator(FastOutSlowInInterpolator()).start()
        // The glass shows the photo behind wherever the button is, so it follows the rise.
        body.animate().alpha(1f).translationY(0f)
                .setDuration(REVEAL_MS).setInterpolator(FastOutSlowInInterpolator())
                .setUpdateListener { refreshGlass() }.start()
    }

    private class Decoded(val photo: Bitmap, val blur: Bitmap?)

    /** Decodes off the main thread, divided down only as far as the screen still needs, with the
     *  blurred copy the glass shows. */
    private suspend fun decode(photo: WelcomePhoto): Decoded? {
        val id = drawables.getValue(photo.key)
        val metrics = resources.displayMetrics
        val width = root.width.takeIf { it > 0 } ?: metrics.widthPixels
        val height = root.height.takeIf { it > 0 } ?: metrics.heightPixels
        val res = resources
        return withContext(Dispatchers.Default) {
            try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeResource(res, id, bounds)
                val options = BitmapFactory.Options().apply {
                    inSampleSize = WelcomeSlideshow.sampleSize(bounds.outWidth, bounds.outHeight, width, height)
                }
                val bitmap = BitmapFactory.decodeResource(res, id, options) ?: return@withContext null
                // On the GPU before it is drawn, or its first frame would hold up the movement over it.
                bitmap.prepareToDraw()
                Decoded(bitmap, blurOf(bitmap))
            } catch (e: OutOfMemoryError) {
                Timber.w(e, "Could not decode the welcome photo %s", photo.key)
                null
            }
        }
    }

    private fun blurOf(photo: Bitmap): Bitmap? = try {
        val width = GlassBlur.WIDTH.coerceAtMost(photo.width)
        val height = max(1, (photo.height.toLong() * width / photo.width).toInt())
        val small = Bitmap.createScaledBitmap(photo, width, height, true)
        val pixels = IntArray(width * height)
        small.getPixels(pixels, 0, width, 0, 0, width, height)
        if (small !== photo) small.recycle()
        GlassBlur.blur(pixels, width, height)
        Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    } catch (e: RuntimeException) {
        Timber.w(e, "Could not blur a welcome photo")
        null
    }

    private fun glass(id: Int, density: Float): View =
            findViewById<View>(id).also { frame ->
                frame.background = WelcomeGlass(frame, root, { listOfNotNull(glassLayers[back], glassLayers[front]) },
                        cornerRadius = GLASS_CORNER_DP * density, shade = GLASS_SHADE, veil = GLASS_VEIL)
            }

    private fun refreshGlass() = glasses.forEach(View::invalidate)

    private fun scrim(): PaintDrawable = PaintDrawable().apply {
        shape = RectShape()
        shaderFactory = object : ShapeDrawable.ShaderFactory() {
            override fun resize(width: Int, height: Int): Shader {
                val colors = IntArray(SCRIM_ALPHAS.size) { (SCRIM_ALPHAS[it] * 255).roundToInt() shl 24 or SCRIM_RGB }
                return LinearGradient(0f, 0f, 0f, height.toFloat(), colors, SCRIM_STOPS, Shader.TileMode.CLAMP)
            }
        }
    }

    private fun openQuickStart() {
        if (intent.getBooleanExtra(EXTRA_PREVIEW, false)) {
            QuickStartActivity.preview(this, !NotificationService.isEnabled(this))
        } else {
            // MainActivity waits for the whole guide, even when it ends via Back or Skip.
            startActivity(Intent(this, QuickStartActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_FORWARD_RESULT))
        }
        finish()
    }

    private fun restoreFrom(uri: Uri) {
        val sections = try {
            ConfigImport.importFrom(this, PreferenceManager.getDefaultSharedPreferences(this), uri)
        } catch (e: Exception) {
            Timber.e(e, "Config import from the welcome screen failed")
            Notice.error(this, R.string.import_config_failed)
            return
        }
        val appContext = applicationContext
        lifecycleScope.launch {
            ConfigImport.clearWatchConfigIfNeeded(appContext, sections)
            AlertDialog.Builder(this@WelcomeActivity)
                    .setTitle(R.string.import_config_done_title)
                    .setMessage(R.string.import_config_done_message)
                    .setCancelable(false)
                    .setPositiveButton(R.string.action_restart_now) { _, _ -> ConfigImport.restartApp(appContext) }
                    .show()
                    .applySvtfsDialogStyling(accent = accent)
        }
    }

    companion object {
        private const val STATE_INDEX = "welcome_photo"
        private const val EXTRA_PREVIEW = "welcome_preview"

        /** The column's widest, so the lines stay readable on a tablet or a phone on its side. */
        private const val MAX_COLUMN_DP = 460

        private const val FIRST_FADE_MS = 350L

        /** Both panes of glass: a pill, shaded about as much as the photo around them (see
         *  [SCRIM_STOPS]) with a light white veil. Measured on the six photos, white labels keep a
         *  contrast above 10:1 on them, because every photo is dark where the buttons are. */
        private const val GLASS_CORNER_DP = 26
        private const val GLASS_SHADE = 0x3305070A
        private const val GLASS_VEIL = 0x1FFFFFFF

        /** The shade over the photo, from the top of the screen (0) to the bottom (1), as the
         *  opacity of near black: none over the top third, deepest behind the headline and the
         *  line under it, and light again by the buttons, so the photo reaches the bottom of the
         *  screen. White text measured at least 4.9:1 on all but the brightest 0.1% of the six
         *  photos wherever the words can fall, and the text's own soft shadow covers those. */
        private val SCRIM_STOPS = floatArrayOf(0f, 0.34f, 0.56f, 0.80f, 1f)
        private const val SCRIM_RGB = 0x05070A
        private val SCRIM_ALPHAS = floatArrayOf(0f, 0f, 0.55f, 0.52f, 0.24f)
        private const val REVEAL_MS = 350L

        /** How far below its place each part of the screen starts, and how far the name does beside it. */
        private const val RISE_DP = 28
        private const val NAME_SHIFT_DP = 8

        /** The least a part can be there. Nobody sees it, but it is drawn, so the letters are ready
         *  before they move: making them in the middle of the logo's way up would hold it up. */
        private const val UNSEEN = 1f / 255f

        /** Only a developer preview is presented over an existing screen. */
        fun preview(activity: Activity) {
            val options = ActivityOptionsCompat.makeCustomAnimation(
                    activity, android.R.anim.fade_in, android.R.anim.fade_out)
            val intent = Intent(activity, WelcomeActivity::class.java).putExtra(EXTRA_PREVIEW, true)
            activity.startActivity(intent, options.toBundle())
        }
    }
}
