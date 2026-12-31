package com.svartifoss.snfell.watch.input

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Display
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.MessageClient
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.Wearable
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.CommPaths
import com.svartifoss.snfell.common.ExperimentalPinchDetector
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.PinchCalibration
import com.svartifoss.snfell.common.PinchCalibrationFailure
import com.svartifoss.snfell.common.PinchCalibrationFitter
import com.svartifoss.snfell.common.PinchCalibrationResult
import com.svartifoss.snfell.common.PinchCalibrationTransfer
import com.svartifoss.snfell.common.PinchDetector
import com.svartifoss.snfell.common.PinchMotionFilter
import com.svartifoss.snfell.watch.communication.PhoneConnection
import com.svartifoss.snfell.watch.config.PreferencesBus
import com.svartifoss.snfell.watch.input.PinchCalibrationTimeline.Kind
import com.svartifoss.snfell.watch.theme.WatchTheme
import com.svartifoss.snfell.watch.util.WatchLanguage
import com.svartifoss.snfell.watch.view.panel.AlbumPaletteCache
import com.svartifoss.snfell.watch.view.panel.PanelAppearanceResolver
import com.svartifoss.snfell.watch.view.panel.PanelTriad
import dagger.hilt.android.AndroidEntryPoint
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import timber.log.Timber

/**
 * Guided local samples; raw IMU data stays in memory and is discarded on completion/exit.
 *
 * The sequence itself is [PinchCalibrationTimeline], the verdict [PinchCalibrationFitter.evaluate]
 * and the screen [PinchCalibrationScreen]; this class only moves samples and state between them.
 */
@AndroidEntryPoint
class PinchCalibrationActivity : AppCompatActivity(), MessageClient.OnMessageReceivedListener {
    /** Read, never observed: observing would open the phone connection just to borrow a colour. */
    @Inject
    lateinit var phoneConnection: PhoneConnection

    private val handler = Handler(Looper.getMainLooper())
    private val trace = SignalTrace()
    private var lastSampleMs = 0L
    private var colors by mutableStateOf(CalibrationColors.from(
            WatchTheme.ACCENT_DEFAULT, WatchTheme.ACCENT_DEFAULT))
    private var input: PinchMotionInput? = null
    private var resumed = false
    private var startedMs = 0L
    private var testing = false
    private var detector: ExperimentalPinchDetector? = null
    private var profile: PinchCalibration? = null
    private var pendingTransfer: PinchCalibrationTransfer? = null
    private var pendingNode: String? = null
    private var acknowledgement: CompletableDeferred<Unit>? = null
    private var sending: Job? = null
    private var recorder: PinchRecorder? = null
    private var fitting: Job? = null

    /** What the watch brings itself. The test counts it too, and needs no calibration for that. */
    private val ownDetector by lazy { PinchInputs.ownDetector(this).detectors.firstOrNull() }
    private var ownInput: PinchRegistration? = null

    /** The signal for the graph while no profile says how to read it. */
    private val preview = PinchMotionFilter(PinchMotionFilter.PREVIEW_CUTOFF_HZ)
    private val restLevels = mutableListOf<Double>()
    private var sampleCount = 0

    private var ui by mutableStateOf(CalibrationUiState(
            mode = CalibrationMode.IDLE,
            step = PinchCalibrationTimeline.stepAt(0),
            testProgress = 0f,
            testSecondsLeft = TEST_SECONDS,
            counts = TestCounts(),
            message = CalibrationMessage("", MessageTone.NEUTRAL),
            detail = null,
            profileReady = false,
            testable = false,
            attempted = false,
            targetLine = null,
            signalLost = false))

    private val displays by lazy { getSystemService(DisplayManager::class.java) }
    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            if (!interactive()) interruptCapture()
        }
    }

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(WatchLanguage.attach(newBase))

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        profile = PinchCalibration.decode(state?.getString("profile"))
        ui = ui.copy(
                message = CalibrationMessage(
                        getString(if (profile != null) R.string.pinch_cal_ready else R.string.pinch_cal_intro),
                        if (profile != null) MessageTone.SUCCESS else MessageTone.NEUTRAL),
                profileReady = profile != null,
                testable = canTest(),
                attempted = profile != null)
        resolvePlayerColors()
        setContent {
            PinchCalibrationScreen(
                    state = ui,
                    colors = colors,
                    trace = trace,
                    onStart = { beginCapture(false) },
                    onTest = { beginCapture(true) },
                    onSave = ::saveProfile,
                    onClose = ::finish)
        }
        displays?.registerDisplayListener(displayListener, handler)
    }

    override fun onResume() {
        super.onResume()
        resumed = true
    }

    override fun onPause() {
        resumed = false
        interruptCapture()
        // The save is not cancelled here. Lowering the wrist or the screen timing out while the
        // phone's acknowledgement is awaited is normal, and cancelling reported a failure for a
        // profile that had usually reached the phone. onDestroy still cancels it.
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) interruptCapture()
    }

    override fun onDestroy() {
        stopCapture()
        sending?.cancel()
        displays?.unregisterDisplayListener(displayListener)
        super.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        profile?.let { outState.putString("profile", it.encode()) }
        super.onSaveInstanceState(outState)
    }

    private fun interactive() = resumed && window.decorView.hasWindowFocus() &&
            window.decorView.display?.state == Display.STATE_ON

    private fun beginCapture(testOnly: Boolean) {
        if (!interactive() || sending?.isActive == true || fitting?.isActive == true) return
        stopCapture()
        testing = testOnly
        sampleCount = 0
        restLevels.clear()
        preview.reset()
        recorder = if (testOnly) null else PinchRecorder()
        if (testOnly) {
            val options = PinchOptions.read(this)
            detector = (profile ?: options.calibration)?.let { ExperimentalPinchDetector(it, options.settings) }
            ownInput = listenToOwnDetector()
        } else {
            profile = null
            pendingTransfer = null
        }
        startedMs = SystemClock.elapsedRealtime()
        lastSampleMs = startedMs
        trace.clear()
        input = PinchMotionInput.register(this) { sample ->
            if (!interactive()) { interruptCapture(); return@register }
            if (sampleCount++ >= 10_000) { interruptCapture(); return@register }
            lastSampleMs = SystemClock.elapsedRealtime()
            val calibrated = detector
            if (calibrated != null) {
                val found = calibrated.add(sample)
                trace.push(calibrated.level, calibrated.rotation)
                if (found) count { it.copy(calibrated = (it.calibrated ?: 0) + 1) }
                return@register
            }
            val motion = preview.add(sample)
            if (motion != null) trace.push(motion.acceleration(), motion.rotation)
            if (testing) return@register
            val step = PinchCalibrationTimeline.stepAt(lastSampleMs - startedMs)
            if (motion != null && step.kind == Kind.REST) restLevels += motion.acceleration()
            recorder?.add(step, sample)
        }
        if (input == null || (testOnly && detector == null && ownInput == null)) {
            stopCapture()
            showIdle(getString(R.string.pinch_cal_unavailable), MessageTone.ERROR)
            return
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        ui = ui.copy(
                mode = if (testOnly) CalibrationMode.TESTING else CalibrationMode.CAPTURING,
                step = PinchCalibrationTimeline.stepAt(0),
                testProgress = 0f,
                testSecondsLeft = TEST_SECONDS,
                counts = TestCounts(watch = ownInput?.let { 0 }, calibrated = detector?.let { 0 }),
                profileReady = if (testOnly) ui.profileReady else false,
                attempted = true,
                // The test draws the saved detector's own threshold; a capture has none until
                // its resting phase has measured the noise.
                targetLine = detector?.triggerThreshold?.toFloat(),
                signalLost = false)
        handler.post(tick)
    }

    private fun canTest() = ownDetector != null || profile != null || PinchOptions.read(this).calibration != null

    private fun listenToOwnDetector(): PinchRegistration? {
        val onPinch = { count { it.copy(watch = (it.watch ?: 0) + 1) } }
        return try {
            when (ownDetector) {
                PinchDetector.SENSOR -> PinchInputs.sensor(this, wakeUp = false, onPinch = onPinch)
                PinchDetector.WINDOW -> PinchInputs.window(this, window.decorView, onPinch)
                else -> null
            }
        } catch (e: Throwable) {
            Timber.w(e, "Pinch test: could not listen to the watch's own detector")
            null
        }
    }

    private fun count(add: (TestCounts) -> TestCounts) {
        trace.markLatest()
        ui = ui.copy(counts = add(ui.counts))
    }

    private fun testResult(counts: TestCounts): String = when {
        counts.watch != null && counts.calibrated != null ->
            getString(R.string.pinch_cal_test_both, counts.watch, counts.calibrated)
        counts.watch != null -> getString(R.string.pinch_cal_test_watch, counts.watch)
        else -> getString(if (profile != null) R.string.pinch_cal_test_done else R.string.pinch_cal_test_saved,
                counts.calibrated ?: 0)
    }

    private val tick = object : Runnable {
        override fun run() {
            if (input == null) return
            if (!interactive()) { interruptCapture(); return }
            val now = SystemClock.elapsedRealtime()
            val elapsed = now - startedMs
            val lost = now - lastSampleMs > SIGNAL_LOST_MS
            if (lost != ui.signalLost) ui = ui.copy(signalLost = lost)
            if (testing) {
                val total = TEST_SECONDS * 1000L
                ui = ui.copy(
                        testProgress = (elapsed.toFloat() / total).coerceIn(0f, 1f),
                        testSecondsLeft = ((total - elapsed + 999) / 1000).toInt().coerceAtLeast(0))
                if (elapsed >= total) {
                    stopCapture()
                    showIdle(testResult(ui.counts), MessageTone.NEUTRAL)
                    return
                }
            } else {
                val step = PinchCalibrationTimeline.stepAt(elapsed)
                if (step.kind == Kind.DONE) {
                    finishCapture()
                    return
                }
                // Once rest is recorded, draw the level a pinch has to clear to count as strong -
                // the same minimum the fit applies, so the attempts can be judged as they happen.
                val target = if (step.kind != Kind.COUNTDOWN && step.kind != Kind.REST) {
                    ui.targetLine ?: PinchCalibrationFitter.minimumPeakFor(restLevels)?.toFloat()
                } else {
                    null
                }
                ui = ui.copy(step = step, targetLine = target)
            }
            handler.postDelayed(this, 100)
        }
    }

    /** Fits what was recorded and reports either a profile to test or why there is none. */
    private fun finishCapture() {
        val recorded = recorder ?: return
        stopCapture()
        ui = ui.copy(mode = CalibrationMode.BUSY, detail = null, targetLine = null, signalLost = false,
                message = CalibrationMessage(getString(R.string.pinch_cal_checking), MessageTone.NEUTRAL))
        // Runs the detector over the recording a few thousand times: a moment on a watch, and too
        // long for the main thread.
        fitting = lifecycleScope.launch {
            showResult(withContext(Dispatchers.Default) {
                PinchCalibrationFitter.evaluate(recorded.rest, recorded.attempts, recorded.movement)
            })
        }
    }

    private fun showResult(result: PinchCalibrationResult) {
        // The watch forwards its log to the phone on request - the only way a refusal on somebody
        // else's wrist can be looked at.
        Timber.i("Pinch calibration %s: %s", result.failure ?: "fitted", result.diagnostics)
        profile = result.calibration
        if (profile != null) {
            showIdle(getString(R.string.pinch_cal_ready), MessageTone.SUCCESS, detailFor(result))
        } else {
            showIdle(failureText(result.failure), MessageTone.ERROR, detailFor(result))
        }
    }

    /** "Recognised 2 of 6 · taps per attempt: 1 3 0 2 4 1" - null when the fit got nowhere. */
    private fun detailFor(result: PinchCalibrationResult): String? {
        if (result.attemptPulses.isEmpty()) return null
        return getString(R.string.pinch_cal_detail, result.attemptsRecognized,
                result.attemptPulses.size, result.attemptPulses.joinToString(" "))
    }

    /**
     * The player's colours: the album triad the player already extracted, or the same extraction
     * run on the same cover when it has not. The theme accent when nothing is playing.
     */
    private fun resolvePlayerColors() {
        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        val appearance = PanelAppearanceResolver.appearanceContext(prefs)
        val source = PanelAppearanceResolver.accentSource(prefs, appearance)
        val themeAccent = PanelAppearanceResolver.staticAccent(this, prefs)
        val art = phoneConnection.albumArt.value
        fun apply(triad: PanelTriad) {
            colors = CalibrationColors.from(triad.primary, triad.secondary)
        }
        val cached = AlbumPaletteCache.get(art, source)
        if (cached != null) {
            apply(cached)
        } else {
            PanelAppearanceResolver.albumTriad(art, source, themeAccent) { triad ->
                if (!isFinishing && !isDestroyed) apply(triad)
            }
        }
    }

    private fun failureText(failure: PinchCalibrationFailure?): String {
        val reason = getString(when (failure) {
            PinchCalibrationFailure.PINCHES_TOO_WEAK -> R.string.pinch_cal_failed_weak
            PinchCalibrationFailure.PINCHES_NOT_RECOGNIZED -> R.string.pinch_cal_failed_unrecognized
            PinchCalibrationFailure.MOVEMENT_TRIGGERS -> R.string.pinch_cal_failed_movement
            PinchCalibrationFailure.RECORDING_INCOMPLETE, null -> R.string.pinch_cal_failed_incomplete
        })
        val saved = PinchOptions.read(this).calibration != null
        return if (saved) "$reason ${getString(R.string.pinch_cal_failed_kept)}" else reason
    }

    private fun showIdle(message: String, tone: MessageTone, detail: String? = ui.detail) {
        ui = ui.copy(
                mode = CalibrationMode.IDLE,
                message = CalibrationMessage(message, tone),
                detail = detail,
                profileReady = profile != null,
                testable = canTest(),
                targetLine = null,
                signalLost = false)
    }

    private fun stopCapture() {
        input?.unregister()
        input = null
        ownInput?.unregister()
        ownInput = null
        detector = null
        recorder = null
        handler.removeCallbacks(tick)
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    /**
     * The screen turned off or lost focus mid-capture.
     *
     * Once the movement step has a couple of seconds on record, the recording is complete in
     * every part the fitter needs, so it is fitted rather than thrown away. That step asks the
     * user to swing and turn the wrist - precisely the motion that makes Wear OS decide the watch
     * was lowered and turn the screen off - so it was also the step most likely to lose the whole
     * forty seconds before it.
     */
    private fun interruptCapture() {
        if (input == null) return
        if (!testing && (recorder?.movement?.size ?: 0) >= PARTIAL_MOVEMENT_SAMPLES &&
                PinchCalibrationTimeline.stepAt(SystemClock.elapsedRealtime() - startedMs).kind == Kind.MOVE) {
            finishCapture()
            return
        }
        stopCapture()
        showIdle(getString(R.string.pinch_cal_interrupted), MessageTone.ERROR)
    }

    private fun saveProfile() {
        val calibrated = profile ?: return
        if (sending?.isActive == true) return
        val transfer = pendingTransfer?.takeIf { it.profile == calibrated }
                ?: PinchCalibrationTransfer(UUID.randomUUID().toString(), calibrated).also { pendingTransfer = it }
        val client = Wearable.getMessageClient(this)
        // Set synchronously too: an undispatched click cannot queue two sends.
        ui = ui.copy(mode = CalibrationMode.BUSY,
                message = CalibrationMessage(getString(R.string.pinch_cal_sending), MessageTone.NEUTRAL))
        sending = lifecycleScope.launch {
            try {
                withTimeout(8_000) {
                    val nodes = Wearable.getCapabilityClient(this@PinchCalibrationActivity)
                            .getCapability(CommPaths.PHONE_APP_CAPABILITY, CapabilityClient.FILTER_REACHABLE).await().nodes
                    val node = nodes.firstOrNull { it.isNearby } ?: nodes.firstOrNull() ?: error("No phone")
                    pendingNode = node.id
                    acknowledgement = CompletableDeferred()
                    client.addListener(this@PinchCalibrationActivity).await()
                    client.sendMessage(node.id, CommPaths.MESSAGE_PINCH_CALIBRATION_RESULT, transfer.encode()).await()
                    acknowledgement!!.await()
                }
                // Phone is the source of truth. Its ordinary sync may already have landed.
                val prefs = PreferenceManager.getDefaultSharedPreferences(this@PinchCalibrationActivity)
                prefs.edit().putString(MiscPreferences.WEAR_PINCH_CALIBRATION.key, calibrated.encode()).apply()
                PreferencesBus.postValue(prefs)
                // The mode is phone-owned and synced here, so the watch can say which of the two
                // next steps applies instead of always sending the user back to the phone.
                val active = PinchOptions.read(prefs).mode.usesCalibration
                showIdle(getString(if (active) R.string.pinch_cal_saved_active else R.string.pinch_cal_saved),
                        MessageTone.SUCCESS)
            } catch (e: CancellationException) {
                showIdle(getString(R.string.pinch_cal_send_failed), MessageTone.ERROR)
                if (e !is kotlinx.coroutines.TimeoutCancellationException) throw e
            } catch (_: Exception) {
                showIdle(getString(R.string.pinch_cal_send_failed), MessageTone.ERROR)
            } finally {
                client.removeListener(this@PinchCalibrationActivity)
                pendingNode = null
                acknowledgement = null
            }
        }
    }

    override fun onMessageReceived(event: MessageEvent) {
        if (event.path != CommPaths.MESSAGE_PINCH_CALIBRATION_ACK) return
        val reply = PinchCalibrationTransfer.decode(event.data) ?: return
        handler.post {
            if (event.sourceNodeId == pendingNode && reply == pendingTransfer) acknowledgement?.complete(Unit)
        }
    }

    private companion object {
        const val TEST_SECONDS = 20

        /** About two seconds at the IMU's ~50 Hz, lead-in included: enough arm movement to judge false triggers. */
        const val PARTIAL_MOVEMENT_SAMPLES = 125

        /** Five missed samples at ~50 Hz: long enough not to flicker, short enough to notice. */
        const val SIGNAL_LOST_MS = 1_000L
    }
}
