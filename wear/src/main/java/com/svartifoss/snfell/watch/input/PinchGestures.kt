package com.svartifoss.snfell.watch.input

import android.app.Activity
import android.content.SharedPreferences
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.os.Vibrator
import android.view.Display
import android.view.View
import android.view.ViewTreeObserver
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.wearable.DataItem
import com.matejdro.wearutils.miscutils.VibratorCompat
import com.matejdro.wearutils.preferences.definition.Preferences
import com.svartifoss.snfell.common.ArmGesture
import com.svartifoss.snfell.common.DoublePinchGesture
import com.svartifoss.snfell.common.HandGestureAvailability
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.PinchDetector
import com.svartifoss.snfell.common.PinchInteractionGuard
import com.svartifoss.snfell.common.PinchListening
import com.svartifoss.snfell.common.PinchMerger
import com.svartifoss.snfell.common.PinchRepeatDetector
import com.svartifoss.snfell.common.PinchScope
import com.svartifoss.snfell.common.PinchScreenOnGuard
import com.svartifoss.snfell.common.PinchSurroundings
import com.svartifoss.snfell.common.PinchSurroundings.Front
import com.svartifoss.snfell.common.RestingPinchDetector
import com.svartifoss.snfell.common.TrackButtonJump
import com.svartifoss.snfell.common.actions.StandardActions
import com.svartifoss.snfell.common.buttonconfig.ButtonInfo
import com.svartifoss.snfell.proto.ShortcutPlayMode
import com.svartifoss.snfell.proto.WatchActions
import com.svartifoss.snfell.watch.communication.PhoneAudioOutput
import com.svartifoss.snfell.watch.communication.PhoneConnection
import com.svartifoss.snfell.watch.communication.ShortcutPlayRequest
import com.svartifoss.snfell.watch.communication.WatchInfoSender
import com.svartifoss.snfell.watch.config.PreferencesBus
import com.svartifoss.snfell.watch.util.FrontActivity
import java.util.EnumMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import timber.log.Timber

/** The screen that runs a gesture's action itself, and so shows the result at once. */
interface PinchPlayer {
    /** The always-on display shows the player too, but nobody is using it. */
    val inAlwaysOnDisplay: Boolean

    /** False when there was nothing to run. */
    fun runGestureAction(button: ButtonInfo): Boolean
}

/**
 * The double pinch, and the arm movement beside it, on whatever the watch is showing.
 *
 * It lives as long as `WatchMusicService`: while a screen of the app is open, music plays, or a
 * track is paused. That service is what lets an app in the background hear a sensor at all, and
 * without it nothing would carry the action to the phone.
 *
 * The decisions are elsewhere and tested there. [PinchInputs.capability] says which detectors
 * this watch has, [PinchListening] when each one listens and counts, [PinchCommand] what a pinch
 * can do away from the player. This connects them to the watch. Everything runs on the main
 * thread. Every way to fail is logged, because from the wrist they all look the same.
 */
object PinchGestures {
    /** The vibration that says a pinch was understood, as long as the one of every other control. */
    private const val BUZZ_MS = 50L

    /** How long a watch woken by a pinch stays awake to send it. */
    private const val SEND_AWAKE_MS = 5_000L

    private var session: Session? = null

    /** When the wearer last touched the screen, pressed a button or turned the crown. */
    private var lastInteractionMs: Long? = null

    internal fun start(service: LifecycleService, phoneConnection: PhoneConnection) {
        stop()
        session = Session(service, phoneConnection).also { it.start() }
    }

    internal fun stop() {
        session?.stop()
        session = null
    }

    /** For the changes nothing here is told about: a screen's own always-on display, and the watch
     *  coming off the wrist or back on it. */
    fun refresh() {
        session?.refresh()
    }

    /**
     * Every screen of the app calls this from `onUserInteraction`: a touch, a key or the crown.
     * Only the calibrated detector minds. It reads the motion of the wrist, and tapping the
     * watch moves the wrist the way a pinch does. See [PinchInteractionGuard].
     */
    fun noteUserInteraction() {
        lastInteractionMs = SystemClock.elapsedRealtime()
        session?.onUserInteraction()
    }

    /** What a detector calls. Debug builds use it to pinch without a wrist. */
    internal fun onPinch(detector: PinchDetector) {
        session?.onPinch(detector) ?: Timber.d("Double pinch: nothing is listening")
    }

    private class Session(
            private val service: LifecycleService,
            private val phone: PhoneConnection
    ) {
        private class Assignments(val pinch: PinchAssignment? = null, val arm: PinchAssignment? = null) {
            fun of(detector: PinchDetector) = if (detector == PinchDetector.ARM) arm else pinch
        }

        /** Null [registration]: it could not start, and is not tried again until [key] changes. */
        private class Listening(val key: Any, val registration: PinchRegistration?)

        private val displays = service.getSystemService(DisplayManager::class.java)
        private val power = service.getSystemService(PowerManager::class.java)
        private val awake = power?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "svartifoss:pinch")
                ?.apply { setReferenceCounted(false) }

        private var options = PinchOptions.read(service)
        private var capability = PinchInputs.capability(service, options)
        private var whilePlaying = Assignments()
        private var whileStopped = Assignments()
        private var musicPlaying = false
        private var stoppedAtMs: Long? = null

        private val listening = EnumMap<PinchDetector, Listening>(PinchDetector::class.java)
        private val merger = PinchMerger()
        private var gestureSettings: PinchRegistration? = null

        /** The seconds after a pinch in which another one repeats it. */
        private class Repeating(val from: PinchDetector, val assignment: PinchAssignment,
                                val registration: PinchRegistration)

        private val handler = Handler(Looper.getMainLooper())
        private var repeating: Repeating? = null
        private var lastRepeatMs: Long? = null
        private val endOfRepeats = Runnable { stopRepeating() }
        private val endOfPause = Runnable { refresh() }

        private var screenOn = false
        /** Null until the screen has been seen turning on. */
        private var screenOnSinceMs: Long? = null

        private var focusView: View? = null
        private val focusListener = ViewTreeObserver.OnWindowFocusChangeListener { refresh() }
        private val displayListener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) = Unit
            override fun onDisplayRemoved(displayId: Int) = Unit
            override fun onDisplayChanged(displayId: Int) {
                if (displayId == Display.DEFAULT_DISPLAY) refresh()
            }
        }

        fun start() {
            displays?.registerDisplayListener(displayListener, handler)
            screenOn = surroundings().screenOn
            FrontActivity.onChange = ::refresh
            if (PinchDetector.WINDOW in PinchInputs.ownDetector(service).detectors) {
                gestureSettings = PinchInputs.watchGestureSettings(service, ::onGestureSettingsChanged)
            }
            PreferencesBus.observe(service, ::configure)
            phone.rawPlaybackConfig.observe(service) {
                whilePlaying = assignmentsIn(it)
                refresh()
            }
            phone.rawStoppedConfig.observe(service) {
                whileStopped = assignmentsIn(it)
                refresh()
            }
            phone.musicState.observe(service) {
                val playing = it?.data?.playing == true
                if (playing != musicPlaying) {
                    musicPlaying = playing
                    stoppedAtMs = if (playing) null else SystemClock.elapsedRealtime()
                    handler.removeCallbacks(endOfPause)
                    if (!playing) {
                        handler.postDelayed(endOfPause, RestingPinchDetector.AFTER_PAUSE_MS)
                    }
                    refresh()
                }
            }
            refresh()
        }

        fun stop() {
            // First, because it brings the detectors in line once more.
            stopRepeating()
            handler.removeCallbacks(endOfPause)
            displays?.unregisterDisplayListener(displayListener)
            FrontActivity.onChange = null
            watchFocusOf(null)
            quietly { gestureSettings?.unregister() }
            PinchDetector.entries.forEach(::close)
        }

        private fun assignmentsIn(config: DataItem?): Assignments = try {
            config?.data?.let { WatchActions.parseFrom(it) }?.let {
                Assignments(PinchAssignment.from(it, DoublePinchGesture.buttonInfo()),
                        PinchAssignment.from(it, ArmGesture.buttonInfo()))
            } ?: Assignments()
        } catch (e: Exception) {
            Timber.w(e, "Double pinch: could not read the controls")
            Assignments()
        }

        private fun configure(preferences: SharedPreferences?) {
            val updated = PinchOptions.read(preferences ?: return)
            if (updated == options) return
            options = updated
            updateCapability()
            refresh()
        }

        /** The subscription may be live already. Making it again replaces it, and costs nothing. */
        private fun onGestureSettingsChanged() {
            close(PinchDetector.WINDOW)
            updateCapability()
            refresh()
        }

        private fun updateCapability() {
            val before = capability.availability
            capability = PinchInputs.capability(service, options)
            if (capability.availability != before) tellPhone()
        }

        /** The phone shows what the watch can do beside the pinch's action. */
        private fun tellPhone() = send("what it can do") {
            WatchInfoSender(service, true).sendWatchInfoToPhone()
        }

        private fun currentAssignment(detector: PinchDetector) =
                (if (musicPlaying) whilePlaying else whileStopped).of(detector)

        /** Brings what is listening in line with what the watch is showing. */
        fun refresh() {
            watchFocusOf(FrontActivity.current())
            val around = surroundings()
            if (around.screenOn != screenOn) {
                screenOn = around.screenOn
                if (screenOn) screenOnSinceMs = SystemClock.elapsedRealtime()
            }
            for (detector in PinchDetector.entries) {
                val wanted = detector in capability.detectors && isAssigned(detector, around) &&
                        PinchListening.listens(detector, options.scope, around, options.armDown)
                val key = if (wanted) keyOf(detector) else null
                if (key == listening[detector]?.key) continue
                close(detector)
                if (key != null) open(detector, key)
            }
        }

        /**
         * The watch's sensor stays on when playback starts or stops, since switching it on again
         * restarts the recognition inside the watch. The other two only listen when they can act.
         */
        private fun isAssigned(detector: PinchDetector, around: PinchSurroundings): Boolean = when (detector) {
            PinchDetector.SENSOR -> whilePlaying.pinch != null || whileStopped.pinch != null
            PinchDetector.WINDOW, PinchDetector.MOTION -> currentAssignment(detector) != null
            // Not while pinching on: the repeats are heard live, and each would come again here.
            PinchDetector.RESTING -> currentAssignment(detector) != null && repeating == null &&
                    playsOrJustStopped()
            PinchDetector.ARM -> currentAssignment(detector) != null &&
                    (around.screenOn || playsOrJustStopped())
        }

        /** A paused track can stay for hours, and this detector would run through all of them. */
        private fun playsOrJustStopped(): Boolean = musicPlaying || stoppedAtMs.let {
            it != null && SystemClock.elapsedRealtime() - it < RestingPinchDetector.AFTER_PAUSE_MS
        }

        /** What a subscription was made with; it is made again only when this changes. */
        private fun keyOf(detector: PinchDetector): Any? = when (detector) {
            PinchDetector.SENSOR -> options.scope == PinchScope.ALWAYS
            PinchDetector.WINDOW -> focusView
            PinchDetector.MOTION -> options.calibration to options.settings
            PinchDetector.RESTING -> true
            // Not the screen: the gesture itself often turns it on, and must not be cut in half.
            PinchDetector.ARM -> Triple(options.armGesture, options.armSensitivity, options.armDown)
        }

        private fun open(detector: PinchDetector, key: Any) {
            val report = { onPinch(detector) }
            val registration = try {
                when (detector) {
                    PinchDetector.SENSOR -> PinchInputs.sensor(
                            service, wakeUp = options.scope == PinchScope.ALWAYS, onPinch = report)
                    PinchDetector.WINDOW -> focusView?.let { PinchInputs.window(service, it, report) }
                    PinchDetector.MOTION -> options.calibration?.let {
                        PinchInputs.motion(service, it, options.settings, report)
                    }
                    PinchDetector.RESTING -> PinchInputs.resting(service, report)
                    PinchDetector.ARM -> PinchInputs.arm(
                            service, options.armGesture, options.armSensitivity,
                            screenOff = options.armDown, onGesture = report)
                }
            } catch (e: Throwable) {
                Timber.w(e, "Double pinch: could not start listening")
                null
            }
            listening[detector] = Listening(key, registration)
            // Accepted while the gesture is off is common, and different from failing: the watch
            // simply reports nothing until the wearer turns it on.
            Timber.i("Double pinch: %s %s", detector, when {
                registration == null -> "unavailable"
                detector == PinchDetector.WINDOW &&
                        capability.availability == HandGestureAvailability.DISABLED ->
                    "listening, but the gesture is off in the watch's settings"
                else -> "listening"
            })
        }

        private fun close(detector: PinchDetector) {
            val registration = listening.remove(detector)?.registration ?: return
            quietly { registration.unregister() }
            Timber.d("Double pinch: %s stopped", detector)
        }

        fun onUserInteraction() {
            listening.values.forEach { it.registration?.onUserInteraction() }
            stopRepeating()
        }

        fun onPinch(detector: PinchDetector) {
            val now = SystemClock.elapsedRealtime()
            val around = surroundings()
            val refusal = when {
                !PinchListening.counts(detector, options.scope, around, options.armDown) -> "not on this screen"
                detector == PinchDetector.MOTION &&
                        !PinchInteractionGuard.allows(now, lastInteractionMs) -> "right after a touch"
                detector == PinchDetector.SENSOR && around.screenOn &&
                        !PinchScreenOnGuard.allows(now, screenOnSinceMs) -> "the screen has just turned on"
                detector != PinchDetector.ARM && lastRepeatMs.let { it != null && now - it < PinchRepeatDetector.SAME_PINCH_MS } ->
                    "already ran as a repeat"
                !merger.accept(detector, now) -> "already reported by the other detector"
                else -> null
            }
            if (refusal != null) {
                Timber.i("Double pinch: %s ignored, %s", detector, refusal)
                return
            }
            // Read before running: the action itself can change what is assigned.
            val assignment = currentAssignment(detector)
            if (!run(detector, around)) {
                Timber.i("Double pinch: %s, with nothing to run here", detector)
                return
            }
            // The sensor woke the watch for this event alone. Without this it can be asleep again
            // before the message has left.
            if (!around.screenOn) awake?.acquire(SEND_AWAKE_MS)
            Timber.i("Double pinch: %s ran the assigned action", detector)
            buzz()
            quietly { listening[detector]?.registration?.notifyConsumed() }
            // Moving the arm again is quick enough, and nothing like the taps the repeats hear.
            if (detector != PinchDetector.ARM && assignment?.repeatable == true) startRepeating(detector, assignment) else stopRepeating()
        }

        private fun startRepeating(from: PinchDetector, assignment: PinchAssignment) {
            handler.removeCallbacks(endOfRepeats)
            if (repeating?.from != from || repeating?.assignment != assignment) {
                stopRepeating()
                val registration = PinchInputs.repeats(service, ::onRepeat) ?: return
                repeating = Repeating(from, assignment, registration)
                refresh()
            }
            handler.postDelayed(endOfRepeats, PinchRepeatDetector.WINDOW_MS)
        }

        private fun stopRepeating() {
            handler.removeCallbacks(endOfRepeats)
            val ended = repeating ?: return
            repeating = null
            quietly { ended.registration.unregister() }
            refresh()
        }

        private fun onRepeat() {
            val active = repeating ?: return
            val around = surroundings()
            if (!PinchListening.counts(active.from, options.scope, around, options.armDown)) return stopRepeating()
            if (!repeat(active.from, active.assignment, around)) return stopRepeating()
            lastRepeatMs = SystemClock.elapsedRealtime()
            if (!around.screenOn) awake?.acquire(SEND_AWAKE_MS)
            Timber.i("Double pinch: repeated")
            buzz()
            startRepeating(active.from, active.assignment)
        }

        /**
         * Many players report a pause for a moment at each skip, and the assignment for stopped
         * music, often "play", would then run instead. What was pinched for is what is repeated.
         */
        private fun repeat(from: PinchDetector, assignment: PinchAssignment,
                           around: PinchSurroundings): Boolean {
            if (currentAssignment(from) == assignment) return run(from, around)
            val jumpSeconds = trackButtons()?.secondsFor(assignment.actionKey)
            when {
                jumpSeconds != null -> jump(jumpSeconds)
                assignment.actionKey == StandardActions.ACTION_SKIP_TO_NEXT ->
                    send("the skip") { phone.sendSkipNext() }
                assignment.actionKey == StandardActions.ACTION_SKIP_TO_PREV ->
                    send("the skip") { phone.sendSkipPrevious() }
                else -> return false
            }
            return true
        }

        private fun trackButtons(): TrackButtonJump? = phone.musicState.value?.data?.let {
            TrackButtonJump.of(it.trackBackSeconds, it.trackForwardSeconds)
        }

        private fun jump(seconds: Int) = send("the jump") { phone.sendSeekRelative(seconds * 1000L) }

        private fun run(detector: PinchDetector, around: PinchSurroundings): Boolean {
            val player = FrontActivity.current() as? PinchPlayer
            if (player != null && around.screenOn && around.front == Front.PLAYER) {
                return player.runGestureAction(detector.button)
            }
            val assignment = currentAssignment(detector) ?: return false
            when (val command = PinchCommand.of(assignment, trackButtons())) {
                PinchCommand.OnlyInPlayer -> return false
                PinchCommand.AskPhone -> send("the action") {
                    phone.executeButtonAction(detector.button)
                }
                is PinchCommand.ChangeVolume -> {
                    val volume = phone.musicState.value?.data?.volume ?: return false
                    phone.sendVolume((volume + command.by).coerceIn(0f, 1f))
                }
                is PinchCommand.Jump -> jump(command.seconds)
                is PinchCommand.PlayShortcut -> ShortcutPlayRequest.start(
                        service, command.uri, ShortcutPlayMode.AS_SAVED, command.title)
                PinchCommand.OpenPhoneAudioOutput -> PhoneAudioOutput.open(service)
            }
            return true
        }

        private fun surroundings(): PinchSurroundings {
            val activity = FrontActivity.current()
            val player = activity as? PinchPlayer
            val front = when {
                // Whether it has the focus or not: a recording must never run an action.
                activity is PinchCalibrationActivity -> Front.CALIBRATION
                activity?.hasWindowFocus() != true -> Front.ELSEWHERE
                player != null -> Front.PLAYER
                else -> Front.OTHER_SCREEN
            }
            // Not interactive covers the always-on display of the watch face and of any app,
            // even on a watch that leaves the panel itself in its ordinary state.
            val screenOn = power?.isInteractive == true &&
                    displays?.getDisplay(Display.DEFAULT_DISPLAY)?.state == Display.STATE_ON &&
                    player?.inAlwaysOnDisplay != true
            return PinchSurroundings(screenOn, front, Wrist.worn)
        }

        /** The notification shade or a system dialog takes the focus without pausing the screen. */
        private fun watchFocusOf(activity: Activity?) {
            val view = activity?.window?.decorView
            if (view === focusView) return
            focusView?.viewTreeObserver?.removeOnWindowFocusChangeListener(focusListener)
            focusView = view
            view?.viewTreeObserver?.addOnWindowFocusChangeListener(focusListener)
        }

        private fun buzz() {
            val preferences = PreferencesBus.value ?: return
            if (!Preferences.getBoolean(preferences, MiscPreferences.HAPTIC_FEEDBACK)) return
            service.getSystemService(Vibrator::class.java)?.let { VibratorCompat.vibrate(it, BUZZ_MS) }
        }

        private fun send(what: String, block: suspend () -> Unit) {
            service.lifecycleScope.launch {
                try {
                    block()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Usually the phone is out of reach. There may be no screen to say it on.
                    Timber.w(e, "Double pinch: could not send %s to the phone", what)
                }
            }
        }

        private inline fun quietly(block: () -> Unit) = try {
            block()
        } catch (e: Throwable) {
            Timber.w(e, "Double pinch: the watch refused a call")
        }
    }
}
