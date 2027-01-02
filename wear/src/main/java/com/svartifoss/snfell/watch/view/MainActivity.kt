package com.svartifoss.snfell.watch.view

import com.svartifoss.snfell.watch.view.compose.LocalClockShadow
import com.svartifoss.snfell.watch.view.face.faceTonal
import com.svartifoss.snfell.watch.view.face.moonHeard
import com.svartifoss.snfell.common.MoonPhase
import com.svartifoss.snfell.common.CoverCut
import com.svartifoss.snfell.watch.view.face.softShadow
import com.svartifoss.snfell.watch.view.face.withSystemFontScale
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.CompositionLocalProvider
import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.PointF
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.Typeface
import android.util.TypedValue
import android.graphics.drawable.Animatable
import androidx.compose.ui.unit.dp
import com.svartifoss.snfell.watch.util.WatchMotion
import com.svartifoss.snfell.watch.view.queue.QUEUE_ARTWORK_INSET
import com.svartifoss.snfell.watch.view.queue.QueueRowSize
import com.svartifoss.snfell.watch.view.queue.listRowArtworkSize
import com.svartifoss.snfell.watch.view.queue.QueueStyle
import com.svartifoss.snfell.watch.view.queue.blurredCover
import com.svartifoss.snfell.watch.view.queue.cachedBlurredCover
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.TransitionDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.SystemClock
import android.os.Vibrator
import android.view.GestureDetector
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewPropertyAnimator
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.view.ViewConfiguration
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.view.animation.PathInterpolator
import android.app.ActivityManager
import android.app.RemoteInput
import androidx.activity.OnBackPressedCallback
import androidx.activity.addCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.content.res.AppCompatResources
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.Shadow as ComposeShadow
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.ViewCompat
import androidx.core.view.doOnLayout
import androidx.core.view.doOnPreDraw
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.Observer
import androidx.lifecycle.coroutineScope
import androidx.lifecycle.flowWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import androidx.wear.ambient.AmbientLifecycleObserver
import androidx.wear.input.RemoteInputIntentHelper
import androidx.wear.widget.SwipeDismissFrameLayout
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.GooglePlayServicesRepairableException
import com.google.android.wearable.input.RotaryEncoderHelper
import com.svartifoss.snfell.R
import com.google.android.gms.wearable.MessageClient
import com.google.android.gms.wearable.Wearable
import com.svartifoss.snfell.common.CoverTreatment
import com.svartifoss.snfell.common.CenterTapFeedback
import com.svartifoss.snfell.common.CenterTouchSize
import com.svartifoss.snfell.common.TransportRow
import com.svartifoss.snfell.common.ActionsMode
import com.svartifoss.snfell.common.logging.logSummary
import com.svartifoss.snfell.common.AlbumFillSlot
import com.svartifoss.snfell.common.CenterButton
import com.svartifoss.snfell.common.AdaptiveTextContrast
import com.svartifoss.snfell.common.color.BackdropBand
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.common.arePale
import com.svartifoss.snfell.common.over
import com.svartifoss.snfell.common.glass.GlassLook
import com.svartifoss.snfell.common.glass.GlassStyle
import com.svartifoss.snfell.common.glass.GlassTint
import com.svartifoss.snfell.common.CommPaths
import com.svartifoss.snfell.common.CustomLists
import com.svartifoss.snfell.common.AodArtTreatment
import com.svartifoss.snfell.common.ArmGesture
import com.svartifoss.snfell.common.AppearanceContext
import com.svartifoss.snfell.common.FaceScopedPreferences
import com.svartifoss.snfell.common.FixedInk
import com.svartifoss.snfell.common.TrackTimeFormat
import com.svartifoss.snfell.common.TransportMark
import com.svartifoss.snfell.common.TransportGlyph
import com.svartifoss.snfell.common.TransportGlyphs
import com.svartifoss.snfell.common.FaceElements
import com.svartifoss.snfell.common.FaceGeometry
import com.svartifoss.snfell.common.BitmapBlur
import com.svartifoss.snfell.common.ActivityVisibility
import com.svartifoss.snfell.common.MiniButtonCorners
import com.svartifoss.snfell.common.MiniButtonForm
import com.svartifoss.snfell.common.MiniButtonForms
import com.svartifoss.snfell.common.MiniButtonPlacement
import com.svartifoss.snfell.common.MiniButtonSurfaces
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.OverlayBackdrop
import com.svartifoss.snfell.common.OverlayBackdropResolver
import com.svartifoss.snfell.common.PaletteTransforms
import com.svartifoss.snfell.common.PanelPlace
import com.svartifoss.snfell.common.QuickPanelInk
import com.svartifoss.snfell.common.PlaybackSpeeds
import com.svartifoss.snfell.common.PlayerBackgroundStyle
import com.svartifoss.snfell.common.PlayerShadingIntensity
import com.svartifoss.snfell.common.PlayerShadingStyle
import com.svartifoss.snfell.common.SHADING_MAX_MULTIPLIER
import com.svartifoss.snfell.common.SHADING_MAX_PERCENT
import com.svartifoss.snfell.common.SampledBitmaps
import com.svartifoss.snfell.common.RowGround
import com.svartifoss.snfell.common.ScreenQuadrant
import com.svartifoss.snfell.common.TextBackdropSpec
import com.svartifoss.snfell.common.TextArea
import com.svartifoss.snfell.common.TextAreas
import com.svartifoss.snfell.common.TextOutlineSpec
import com.svartifoss.snfell.common.TextOutlineStyle
import com.svartifoss.snfell.common.TextShadowSpec
import com.svartifoss.snfell.common.TitleBand
import com.svartifoss.snfell.common.SeekMarkerVisibility
import com.svartifoss.snfell.common.SeekPanelPlaces
import com.svartifoss.snfell.common.VolumePanelPlaces
import com.svartifoss.snfell.common.CoverInk
import com.svartifoss.snfell.common.GroundPicture
import com.svartifoss.snfell.common.GroundVeil
import com.svartifoss.snfell.common.RowSurface
import com.svartifoss.snfell.common.WindowColors
import com.svartifoss.snfell.common.ScreenSwipeDirection
import com.svartifoss.snfell.common.ScreenSwipeResolver
import com.svartifoss.snfell.common.FavoritesMode
import com.svartifoss.snfell.common.QuickPanelBlock
import com.svartifoss.snfell.common.QuickPanelBlockType
import com.svartifoss.snfell.common.QuickPanelButtons
import com.svartifoss.snfell.common.QuickPanelGeometry
import com.svartifoss.snfell.common.QuickPanelStack
import com.svartifoss.snfell.common.QuickPanelTool
import com.svartifoss.snfell.common.CoverShape
import com.svartifoss.snfell.common.IconInk
import com.svartifoss.snfell.common.IdleScreenAction
import com.svartifoss.snfell.common.R as commonR
import com.svartifoss.snfell.common.RotaryAction
import com.svartifoss.snfell.common.ScreenButtons
import com.svartifoss.snfell.common.AccentFloorStyle
import com.svartifoss.snfell.common.AppearanceNumericRanges
import com.svartifoss.snfell.common.ProgressShape
import com.svartifoss.snfell.common.BackgroundLayer
import com.svartifoss.snfell.common.BackgroundLayerColor
import com.svartifoss.snfell.common.BackgroundLayerStack
import com.svartifoss.snfell.common.ResolvedBackgroundLayer
import com.svartifoss.snfell.common.resolveLayers
import com.svartifoss.snfell.common.SplitPanelStyle
import com.svartifoss.snfell.common.AlbumAccentSource
import com.svartifoss.snfell.common.AlbumArtFilter
import com.svartifoss.snfell.common.AlbumArtMotion
import com.svartifoss.snfell.common.ColorModifier
import com.svartifoss.snfell.common.SurfaceColorTreatment
import com.svartifoss.snfell.common.SurfacePaletteResolver
import com.svartifoss.snfell.common.SwipeGesture
import com.svartifoss.snfell.common.TrackMetadataFields
import com.svartifoss.snfell.common.WatchTypography
import com.svartifoss.snfell.common.SpecialEliteKeywordPolicy
import com.svartifoss.snfell.common.AlbumArtSource
import com.svartifoss.snfell.common.CoverMotion
import com.svartifoss.snfell.common.TextBlockAlign
import com.svartifoss.snfell.common.RoundScreenText
import com.svartifoss.snfell.common.TextBlockPlacementSupport
import com.svartifoss.snfell.common.TextBlockPosition
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.common.PlaybackPositionEstimate
import com.svartifoss.snfell.common.TitleTextMode
import com.svartifoss.snfell.common.isBehind
import com.svartifoss.snfell.common.resolveAodArtwork
import com.svartifoss.snfell.common.scene.SceneFaces
import com.svartifoss.snfell.common.scene.SceneIcon
import com.svartifoss.snfell.common.resolveAlbumArtFilter
import com.svartifoss.snfell.common.displayArtist
import com.svartifoss.snfell.common.actions.StandardActions
import com.svartifoss.snfell.common.buttonconfig.ButtonInfo
import com.svartifoss.snfell.common.buttonconfig.GESTURE_DOUBLE_TAP
import com.svartifoss.snfell.common.buttonconfig.GESTURE_LONG_TAP
import com.svartifoss.snfell.common.buttonconfig.GESTURE_SINGLE_TAP
import com.svartifoss.snfell.common.buttonconfig.SpecialButtonCodes
import com.svartifoss.snfell.common.view.FourWayTouchLayout
import com.svartifoss.snfell.common.view.TapPulseDrawable
import com.svartifoss.snfell.databinding.ActivityMainBinding
import com.svartifoss.snfell.proto.LikeState
import com.svartifoss.snfell.proto.MediaAction
import com.svartifoss.snfell.proto.MusicState
import com.svartifoss.snfell.watch.communication.SleepTimerReading
import com.svartifoss.snfell.watch.communication.PhoneAudioOutput
import com.svartifoss.snfell.watch.view.shortcut.showContinueOnPhone
import com.svartifoss.snfell.common.PhoneAudioBlock
import com.svartifoss.snfell.common.TransportRefusal
import com.svartifoss.snfell.watch.communication.WatchAppShutdown
import com.svartifoss.snfell.watch.communication.CustomListItemWithIcon
import com.svartifoss.snfell.watch.communication.CustomListWithBitmaps
import com.svartifoss.snfell.watch.communication.UiOpenServiceConnection
import com.svartifoss.snfell.watch.communication.WatchInfoSender
import com.svartifoss.snfell.watch.communication.WatchMusicService
import com.svartifoss.snfell.watch.input.PinchGestures
import com.svartifoss.snfell.watch.input.PinchPlayer
import com.svartifoss.snfell.watch.input.VolumeCrownFeedback
import com.svartifoss.snfell.watch.view.menu.DisplayedMenuList
import com.svartifoss.snfell.watch.view.menu.MenuActivity
import com.svartifoss.snfell.watch.view.shortcut.ShortcutDetailActivity
import com.svartifoss.snfell.watch.view.shortcut.ShortcutDetailUi
import com.svartifoss.snfell.watch.view.queue.QueueActivity
import com.svartifoss.snfell.watch.view.glass.GlassBackdrop
import com.svartifoss.snfell.watch.view.glass.GlassButtonDrawable
import com.svartifoss.snfell.watch.view.glass.GlassScene
import com.svartifoss.snfell.watch.view.panel.ActionRowsLook
import com.svartifoss.snfell.watch.view.panel.AlbumPaletteCache
import com.svartifoss.snfell.watch.view.panel.AlbumPaletteExtraction
import com.svartifoss.snfell.watch.view.panel.GroundReader
import com.svartifoss.snfell.watch.view.panel.PanelAppearanceResolver
import com.svartifoss.snfell.watch.theme.watchUiTypeface
import com.svartifoss.snfell.watch.view.panel.PanelReadout
import com.svartifoss.snfell.watch.view.panel.QuickPanelBlockViews
import com.svartifoss.snfell.watch.view.panel.QuickPanelFavorite
import com.svartifoss.snfell.watch.view.panel.QuickPanelHost
import com.svartifoss.snfell.common.panel.PanelColors
import com.svartifoss.snfell.common.panel.PanelSkin
import com.svartifoss.snfell.common.panel.PanelSkins
import com.svartifoss.snfell.common.panel.SeekSkinMeter
import com.svartifoss.snfell.watch.view.panel.PanelSkinDrawable
import com.svartifoss.snfell.common.QueueAppearance
import com.svartifoss.snfell.watch.view.panel.QuickPanelArtworkView
import com.svartifoss.snfell.watch.view.panel.QuickPanelSkin
import com.svartifoss.snfell.watch.view.progress.ProgressActivity
import com.svartifoss.snfell.watch.view.volume.VolumeActivity
import com.svartifoss.snfell.watch.view.lyrics.LyricsActivity
import com.svartifoss.snfell.watch.config.ButtonAction
import com.svartifoss.snfell.watch.config.LikeLook
import com.svartifoss.snfell.watch.config.WatchActionConfigProvider
import com.svartifoss.snfell.watch.config.asLike
import com.svartifoss.snfell.watch.model.Notification
import com.svartifoss.snfell.watch.theme.WatchTheme
import com.svartifoss.snfell.watch.theme.watchFontTypeface
import com.svartifoss.snfell.watch.theme.flexTypeface
import com.svartifoss.snfell.common.AppLocales
import com.svartifoss.snfell.watch.util.StandardActionTitles
import com.svartifoss.snfell.watch.util.applyKeepScreenOnPreference
import com.svartifoss.snfell.watch.util.applyRecentsVisibilityPreference
import com.svartifoss.snfell.watch.util.WatchLanguage
import com.svartifoss.snfell.watch.view.face.ArtistFace
import com.svartifoss.snfell.watch.view.face.ExpressiveFace
import com.svartifoss.snfell.watch.view.face.FaceSong
import com.svartifoss.snfell.watch.view.face.PosterFace
import com.svartifoss.snfell.watch.view.face.StudioFace
import com.svartifoss.snfell.watch.view.face.MaterialFace
import com.svartifoss.snfell.watch.view.face.ChronoAmbientFace
import com.svartifoss.snfell.watch.view.face.HexFrameAmbientFace
import com.svartifoss.snfell.watch.view.face.MinuteRingAmbientFace
import com.svartifoss.snfell.common.AodArtworkSpec
import com.svartifoss.snfell.common.AmbientRoom
import com.svartifoss.snfell.common.AodClockNotes
import com.svartifoss.snfell.common.AodMiniButtons
import com.svartifoss.snfell.common.AodNightDim
import com.svartifoss.snfell.common.AodShift
import com.svartifoss.snfell.common.AodTap
import com.svartifoss.snfell.common.AodTransportRow
import com.svartifoss.snfell.common.AodStandaloneStyles
import com.svartifoss.snfell.common.CenterLongPressAction
import com.svartifoss.snfell.watch.view.facepicker.FacePickerActivity
import com.svartifoss.snfell.watch.view.guide.GestureGuide
import com.svartifoss.snfell.watch.view.guide.GestureHelpActivity
import com.svartifoss.snfell.watch.view.guide.GestureTip
import com.svartifoss.snfell.watch.view.guide.GestureTips
import com.svartifoss.snfell.watch.view.guide.GuidePage
import com.svartifoss.snfell.watch.view.guide.LessonOverlay
import com.svartifoss.snfell.watch.view.face.CarouselFace
import com.svartifoss.snfell.watch.view.face.ChatFace
import com.svartifoss.snfell.watch.view.face.TransportFace
import com.svartifoss.snfell.watch.view.face.NoteFace
import com.svartifoss.snfell.watch.view.face.VerseFace
import com.svartifoss.snfell.watch.view.face.RibbonFace
import com.svartifoss.snfell.watch.view.face.ScenePlayerFace
import com.svartifoss.snfell.watch.view.face.FrameFace
import com.svartifoss.snfell.watch.view.lyrics.LyricsUiState
import com.svartifoss.snfell.watch.view.face.SplitFace
import com.svartifoss.snfell.watch.view.face.QueueCard
import com.svartifoss.snfell.watch.view.face.ImmersiveFace
import com.svartifoss.snfell.watch.view.face.FaceMiniButton
import com.svartifoss.snfell.watch.view.face.NowPlayingFaceListener
import com.svartifoss.snfell.watch.view.face.MetadataFace
import com.svartifoss.snfell.common.AlbumColorTransition
import com.svartifoss.snfell.watch.view.face.AlbumFaceColors
import androidx.compose.ui.geometry.Rect as ComposeRect
import com.svartifoss.snfell.watch.view.face.AmbientControl
import com.svartifoss.snfell.watch.view.face.AmbientControls
import com.svartifoss.snfell.watch.view.face.AmbientExtras
import com.svartifoss.snfell.watch.view.face.AmbientPlace
import com.svartifoss.snfell.watch.view.face.AmbientSmallClock
import com.svartifoss.snfell.watch.view.face.LocalAmbientControls
import com.svartifoss.snfell.watch.view.face.LocalCoverGround
import com.svartifoss.snfell.watch.view.face.NowPlayingFaceState
import com.svartifoss.snfell.watch.view.face.TRACK_TEXT_SLIDE_IN_MS
import com.svartifoss.snfell.watch.view.face.TRACK_TEXT_SLIDE_IN_RATIO
import com.svartifoss.snfell.watch.view.face.TRACK_TEXT_SLIDE_MAX_DP
import com.svartifoss.snfell.watch.view.face.TRACK_TEXT_SLIDE_OUT_MS
import com.svartifoss.snfell.watch.view.face.TRACK_TEXT_SLIDE_WIDTH_FRACTION
import com.svartifoss.snfell.watch.view.face.TextOutlinePaint
import com.svartifoss.snfell.watch.view.face.ScreenTheme
import com.svartifoss.snfell.watch.view.face.SkipNudge
import com.svartifoss.snfell.watch.view.face.resolveMetadataVisibility
import com.svartifoss.snfell.watch.view.face.shouldShowClassicSourceIcon
import com.svartifoss.snfell.watch.view.face.shouldEnableCentralSeek
import com.svartifoss.snfell.watch.view.face.shouldKeepEdgeSeekView
import com.matejdro.wearutils.companionnotice.WearCompanionWatchActivity
import com.matejdro.wearutils.lifecycle.Resource
import com.matejdro.wearutils.miscutils.VibratorCompat
import com.matejdro.wearutils.preferences.definition.Preferences
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import timber.log.Timber
import java.lang.ref.WeakReference
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Mini buttons follow their config, including on the empty "nothing playing" screen.
 *
 * They used to be suppressed while idle, on the reasoning that they belong to a loaded track. That
 * left the idle screen with no visible control whatsoever - and it is precisely the screen where a
 * user most needs one, because the slots there come from the *stopped* config, which is where
 * playlist shortcuts and "resume" style actions are assigned. [idle] is kept as a parameter so the
 * ambient/overlay rules below can still reason about the state.
 *
 * [enabledForFace] is [MiscPreferences.WEAR_MINI_BUTTONS_MODE] resolved for the active face and
 * playback state - independent from [configured], which reflects the (global) slot assignments.
 */
@Suppress("UNUSED_PARAMETER")
internal fun hasActiveMiniButtons(configured: Boolean, idle: Boolean, enabledForFace: Boolean): Boolean =
        configured && enabledForFace


/** [onAmbient] is whether the always-on screen has them too, see [AodMiniButtons]. */
internal fun shouldShowMiniButtons(
        configured: Boolean,
        idle: Boolean,
        ambient: Boolean,
        overlayActive: Boolean,
        enabledForFace: Boolean,
        onAmbient: Boolean = false
): Boolean = hasActiveMiniButtons(configured, idle, enabledForFace) && (!ambient || onAmbient) &&
        !overlayActive

@AndroidEntryPoint
class MainActivity : WearCompanionWatchActivity(),
        FourWayTouchLayout.UserActionListener, PinchPlayer {

    companion object {
        /** Side of the picture [composedBackdrop] measures the text bands on. */
        private const val COMPOSED_BACKDROP_PX = 48

        /** The widest a layout's plate behind the scrub time grows, as a share of the screen. */
        private const val SEEK_PLATE_WIDTH = .62f

        /** Side the cover is drawn at, then stretched back, to stand in for a blur. */
        private const val BLUR_PROXY_PX = 8

        /** How far a mini button of glass swells under the finger, and how long that takes. */
        private const val GLASS_SWELL = 1.1f
        private const val GLASS_SWELL_MS = 140L
        /** How far a panel button sinks under the finger, and how fast. */
        private const val PRESS_SCALE = .94f
        private const val PRESS_MS = 90L

        const val EXTRA_OPEN_VOICE_SEARCH = "OpenVoiceSearch"
        const val EXTRA_OPEN_LYRICS = "OpenLyrics"

        /** The one face that renders lyrics; see applyScreenFaceNow. */
        private const val FACE_VERSE = "verse"

        /** The one face that renders the track's full metadata; see applyScreenFaceNow. */
        private const val FACE_METADATA = "metadata"

        /**
         * The homage to matejdro's WearMusicCenter, which this app is a fork of.
         *
         * The second *View* face, and deliberately so - see [FaceGeometry.Matejdro]. It shares
         * Classic's whole presentation (which is the original's, grown up) and differs only in
         * [applyClassicBandGeometry]: two proportional text bands filling the screen instead of a
         * centred wrap-content block. Everything else the original looked like ships as this
         * face's per-face defaults, not as code here.
         */
        private const val FACE_MATEJDRO = "matejdro"

        private const val KEY_SEARCH_QUERY = "search_query"

        /** Leading size for a full-colour app-launcher icon in a quick-panel row. Kept in step
         *  with `MenuScreen`'s APP_ICON_SIZE - the two surfaces list the same actions, so an app
         *  icon that differed between them would read as a bug in one of them. */
        private const val APP_ICON_DP = 26f

        /** A quick-panel row's playlist subtitle, at the 65% the menu's subtitles use. */
        private const val QUICK_ROW_SUBTITLE_ALPHA = 166

        /** What a rail reports as the top of the mini-button band: nothing, in practice. The
         *  bottom-row value is clamped to .95 at most, so this is "the whole screen is yours". */
        private const val RAIL_TOP_FRACTION = .95f

        /** The classic face's designed text sizes, which the user's size scale multiplies. Named
         *  so the initial setup and applyClassicTypography cannot drift out of step. */
        private const val CLASSIC_TITLE_MAX_SP = FaceGeometry.Classic.TITLE_MAX_SP
        private const val CLASSIC_TITLE_MIN_SP = FaceGeometry.Classic.TITLE_MIN_SP
        private const val CLASSIC_ARTIST_MAX_SP = FaceGeometry.Classic.ARTIST_MAX_SP
        private const val CLASSIC_ARTIST_MIN_SP = FaceGeometry.Classic.ARTIST_MIN_SP

        /** Matejdro's bands are far taller than Classic's wrap-content lines, so the sizing
         *  cascade is given the original's own ceiling to grow into. Its floor stays the platform
         *  autosize minimum the original inherited by declaring neither bound. */
        private const val MATEJDRO_TEXT_MAX_SP = FaceGeometry.Matejdro.AUTOSIZE_MAX_SP
        private const val MATEJDRO_TEXT_MIN_SP = FaceGeometry.Matejdro.AUTOSIZE_MIN_SP
        private const val MATEJDRO_TITLE_MAX_LINES = FaceGeometry.Matejdro.TITLE_MAX_LINES

        /** The awake clock's designed size - must match activity_main.xml's ambient_clock
         *  textSize, which the clock size percentage scales from. */
        private const val CLASSIC_CLOCK_SP = FaceGeometry.Classic.CLOCK_SP

        /** The elapsed/total readout's designed size, matching text_playback_time in XML. */
        private const val CLASSIC_TRACK_TIME_SP = FaceGeometry.Classic.TRACK_TIME_SP

        private const val MESSAGE_HIDE_VOLUME = 10
        private const val MESSAGE_UPDATE_CLOCK = 11
        private const val MESSAGE_DISMISS_NOTIFICATION = 12
        /** How recent a notification must be to open the card when it never closes by itself. */
        private const val UNTIMED_NOTIFICATION_FRESH_MS = 30_000L
        private const val REQUEST_CODE_POST_NOTIFICATIONS = 1001

        // Local-only prefs file. The default SharedPreferences can't be used for watch-side UI
        // state: viewModel.preferences swaps it for the phone-synced copy, which would wipe
        // anything written locally on the next sync.
        private const val PREFS_LOCAL_UI = "local_ui_state"
        // Versioned so an expanded guide can be presented once to people who completed the old
        // one-screen hint. A version is persisted only after the final page is completed.
        private const val KEY_GESTURE_GUIDE_VERSION = "gesture_guide_version"
        /** [MiscPreferences.WEAR_ARTIST_COLOR_MODE]'s default: the artist follows the face. */
        private const val ARTIST_COLOR_FOLLOW = "follow"
        private const val GESTURE_GUIDE_VERSION = 2

        /** Top edge of the awake Up Next pill as a fraction of screen height: it sits at
         *  BottomCenter with ~.07 bottom padding and ~.25 height, so its top is ~1 - .07 - .25.
         *  Fed to the faces as miniButtonsTopFraction so the track time clears it - and so a
         *  title block stops above it; held in TitleBand so the phone's miniature reserves the same. */
        private const val AWAKE_PILL_TOP_FRACTION = TitleBand.UP_NEXT_PILL_TOP

        private const val ROTARY_SEEK_COMMIT_DELAY_MS = 400L
        private const val SEEK_CANCEL_FADE_MS = 140L
        private const val SEEK_CANCEL_ENTER_SCALE = 0.7f
        private const val SEEK_HINT_SEEN = "seek_cancel_hint_seen"
        private const val SEEK_HINT_READ_MS = 700L
        /**
         * The smallest blur `Paint.setShadowLayer` will treat as a blur at all.
         *
         * Zero there means *no shadow layer*, not a hard-edged one, so a style with no blur
         * of its own still has to ask for a hair of it or the whole shadow disappears - the
         * opposite of what the Hard preset is asking for.
         */
        private const val MIN_SHADOW_LAYER_RADIUS_PX = 0.01f

        private const val OVERLAY_FADE_OUT_MS = 150L

        private const val TIP_DELAY_MS = 2_000L
        private const val TIP_MS = 4_500L
        private const val MESSAGE_FADE_MS = 180L
        /** The lightness of what is said over the player, as dark as the grey it used to be. */
        private const val NOTICE_TONE = .11f

        /** The glass is this wide where the message rests, with its corners inside it. */
        private const val MESSAGE_WIDTH_FRACTION = .68f
        /** What is left between the song's text and the message, and how small the text may get. */
        private const val MESSAGE_GAP_DP = 4f
        private const val MESSAGE_SMALLEST_SONG = .65f

        private const val SECOND_BUZZ_MS = 140L
        private const val CANNOT_BUZZ_MS = 220L
        private const val LIKE_MESSAGE_MS = 1_600L

        /** How long "this app isn't allowing skips" stays up - see actionRefusedListener. */
        private const val REFUSAL_MESSAGE_MS = 2_500

        private const val OVERLAY_FADE_IN_MS = 90L

        /** See [enterQuickActionsPanel]: longer than the backdrop's fade, so the panel lands on it. */
        private const val QUICK_PANEL_ENTER_MS = 160L
        private const val QUICK_PANEL_ENTER_SCALE = 0.96f

        /** Past the tap memory by enough that the phone's answer, if one is coming, has landed. */
        private const val SPEED_RESYNC_SLACK_MS = 300L

        /**
         * The cover transition's length, shared with every Compose face through [AlbumArtMotion].
         *
         * Not a local number any more: the host's full-screen artwork and the faces that draw a
         * cover of their own were each tuned separately, so retuning one left the other behind.
         */
        private const val ALBUM_ART_CROSSFADE_MS = AlbumArtMotion.DURATION_MS

        /** Material 3's emphasized decelerate, from the control points [AlbumArtMotion] shares
         *  with the Compose faces' `CubicBezierEasing` and the phone preview. */
        private val ALBUM_ART_MOTION_INTERPOLATOR = PathInterpolator(
                AlbumArtMotion.EASE_X1, AlbumArtMotion.EASE_Y1,
                AlbumArtMotion.EASE_X2, AlbumArtMotion.EASE_Y2)

        /** How far two covers' aspect ratios may differ and still cross-fade directly - see
         *  [sameAspectRatio]. Wide enough to absorb a rounding difference of a pixel or two, far
         *  narrower than any real shape mismatch. */
        private const val ALBUM_ART_ASPECT_TOLERANCE = 0.01f

        /** The Up Next pill's padding while it shows a glyph and text rather than a cover; see
         *  [applyUpNextTextPadding]. Matches activity_main.xml's own start/end values. */
        private const val UP_NEXT_TEXT_PADDING_START_DP = 18f
        private const val UP_NEXT_TEXT_PADDING_END_DP = 20f
        private const val UP_NEXT_TEXT_PADDING_VERTICAL_DP = 11f
    }

    private lateinit var binding: ActivityMainBinding
    /** Captured before any per-face override is applied, so “Follow the design” can truly restore
     *  the classic readout instead of retaining a font picked on the previously selected face. */
    private lateinit var classicTrackTimeTypeface: Typeface
    private lateinit var vibrator: Vibrator
    private lateinit var ambientObserver: AmbientLifecycleObserver

    /** Our own ambient flag, flipped at the very start of onEnter/onExitAmbient. More reliable than
     *  [AmbientLifecycleObserver.isAmbient], which is not guaranteed set yet inside the enter
     *  callback on every watch - see the source-icon-in-AOD note there. */
    private var inAmbient = false
    private lateinit var stemButtonsManager: StemButtonsManager
    private val handler = TimeoutsHandler(WeakReference(this))

    private var notificationDismissDeadline: Long = Long.MAX_VALUE
    /** The lesson over the player, for whoever has not been through it. */
    private val lesson by lazy {
        LessonOverlay(binding.gestureLesson, preferences, ::guideAccent,
                asksNext = { !mayPostNotifications() }, onClosed = ::onLessonClosed)
    }
    private val restartGuard = RestartGuard()
    private val unlikeGuard = SecondPress()
    private var skipNudges = 0
    private var dimAlbumArt: Boolean = false
    private var albumArtStyle: String = "cover"
    private var albumArtFilter: String = "none"
    /** Carousel's card outline, re-read with the other face-scoped appearance values. */
    private val carouselCardShape = mutableStateOf(CoverShape.ROUNDED)
    /** Note's cover silhouette. Its own state beside [carouselCardShape] for the reason
     *  MiscPreferences.WEAR_NOTE_COVER_SHAPE is its own key: two faces, two shapes. */
    private val noteCoverShape = mutableStateOf(CoverShape.CIRCLE)
    private val noteShowCover = mutableStateOf(true)
    /** Chat's avatar silhouette - its own key/state for the same reason [noteCoverShape] is. */
    private val chatCoverShape = mutableStateOf(CoverShape.CIRCLE)
    private val chatShowCover = mutableStateOf(true)
    /** Metadata's identity-thumbnail silhouette. */
    private val metadataCoverShape = mutableStateOf(CoverShape.ROUNDED)
    private val metadataShowCover = mutableStateOf(true)
    private var playerBackgroundStyle: PlayerBackgroundStyle = PlayerBackgroundStyle.COVER
    private var accentFloor: AccentFloorStyle = AccentFloorStyle.DEFAULT
    /**
     * The background stack as the user composed it, colours not yet resolved.
     *
     * Kept unresolved because album colour lands asynchronously (extraction runs off the main thread),
     * so anything derived from the accent has to be recomputed inside applyAccentColor rather than
     * captured when the preferences were read - the rule the awake clock was fixed by.
     */
    private var backgroundLayerSpecs: List<BackgroundLayer> = emptyList()
    private var backgroundLayersExplicit = false
    private var titleCentered = false
    /** Held as fields as well as published on the face state: the View faces are anchored from
     *  here (see applyClassicTextPlacement) and cannot read that state. */
    private var textBlockAlign = TextBlockAlign.DEFAULT
    private var textBlockPosition = TextBlockPosition.DEFAULT
    private var accentFloorColorMode: String = "album"
    private var accentFloorCustomColor: String = ""
    private var blurAlbumArtBackground: Boolean = false
    private var albumArtHidden: Boolean = false
    private var blurRadiusPx: Float = 35f
    private var overlayBlurRadiusPx: Float = 35f
    private var coverTreatment = CoverTreatment()
    private var cachedTreatment: CoverTreatment? = null
    private var cachedCoverSource: Bitmap? = null
    private var cachedPreparedArt: Bitmap? = null
    private var cachedFilteredArt: Bitmap? = null
    /** The same pairing for the *ambient* cover, which resolves its own filter - see
     *  [ambientArtworkForFace]. Kept apart from the awake cache so entering and leaving ambient
     *  does not evict the one the awake face is about to ask for again. */
    private var cachedAmbientArt: Bitmap? = null
    private var cachedAmbientSource: Bitmap? = null
    private var cachedAmbientStyle: AlbumArtFilter = AlbumArtFilter.NONE
    private var overlayBackdropStyle: String = "follow"
    /** Per-surface backgrounds; "shared" defers to [overlayBackdropStyle]. */
    private var volumeBackdropStyle: String = OverlayBackdropResolver.SHARED
    private var progressBackdropStyle: String = OverlayBackdropResolver.SHARED
    private var quickPanelBackdropStyle: String = OverlayBackdropResolver.SHARED
    private var playerShadingStyle: PlayerShadingStyle = PlayerShadingStyle.FOLLOW
    private var playerShadingIntensity: Float = PlayerShadingIntensity.BALANCED.multiplier
    private var shadingColorMode: String = "black"
    private var shadingCustomColor: String = ""
    private var volumeBarTimeoutMs: Long = 1000L
    private var rotaryDeadzone: Float = 6f
    private var ambientAlbumArtAlpha: Float = 0.55f

    /** Always-on display configuration, all synced from the phone (see MiscPreferences):
     *  [aodStyle] picks the AOD presentation ("follow" resolves against [screenFace] - see
     *  [effectiveAodStyle]), the rest toggle individual elements. */
    private var aodStyle: String = "follow"
    private var aodShowArt = true
    private var aodArtTreatment = AodArtTreatment.BLUR
    private var aodShowClock = true
    private var aodShowDate = false
    private var aodShowBattery = false
    private var aodShowTrackInfo = true
    private var aodColorMode: String = "white"
    private var aodCustomColor: String = ""
    private var aodShowTransport = true
    private var aodShowProgress = true
    private var aodShowPills = true
    private var aodShowMiniButtons = false
    private var aodIntensity: Float = 1f
    private var aodNightDim: AodNightDim = AodNightDim.OFF
    private var aodShift: AodShift = AodShift.STANDARD

    /** Awake-clock appearance (MiscPreferences.WEAR_CLOCK_*). Resolved into a single ARGB colour
     *  by [resolveClock]; the "dynamic" mode also samples [latestAlbumArt]. */
    private var clockColorMode: String = "white"
    private var clockCustomColor: String = ""
    private var clockOpacity: Int = 60

    /** When the mini-buttons row / screen gestures apply on the active face, as an
     *  [ActivityVisibility] value (MiscPreferences.WEAR_MINI_BUTTONS_MODE / WEAR_GESTURES_MODE).
     *  Independent from the configured slots/assignments; resolved for the current playback state
     *  by [miniButtonsEnabledNow] / [gesturesEnabledNow]. */
    private var miniButtonsMode: String = ActivityVisibility.ALWAYS
    private var gesturesMode: String = ActivityVisibility.ALWAYS

    /** MiscPreferences.WEAR_SHOW_UP_NEXT_PILL for the active face. The pill only actually draws
     *  while the mini-buttons row is not (resolved in syncScreenButtonsVisibility). */
    private var showUpNextPillPref = false

    /** The modes resolved against actual playback right now. "playing" is true only during real
     *  playback; a paused session and true idle both count as not-playing (matching the button
     *  configs' split). */
    private fun miniButtonsEnabledNow(): Boolean =
            ActivityVisibility.isActive(miniButtonsMode, isMusicPlaying)

    private fun gesturesEnabledNow(): Boolean =
            ActivityVisibility.isActive(gesturesMode, isMusicPlaying)

    private var centerLongPressQueueEnabled = false

    /** What the centre does when held while it has no action of its own - see
     *  [CenterLongPressAction]. Re-read in the preference pass. */
    private var centerLongPressAction = CenterLongPressAction.FACES

    /**
     * The one place the centre long-press is acted on, shared by the Compose faces' listener and
     * the classic face's own GestureDetector. Both used to carry their own copy of the "is the
     * queue option on" check, which is exactly the kind of duplication that leaves one of them
     * behind when the behaviour grows a third case.
     */
    private fun performCenterLongPress() {
        if (runControl(CenterButton.hold())) return
        val target = when (centerLongPressAction) {
            CenterLongPressAction.NONE -> return
            CenterLongPressAction.RESTART -> return restartTrack(viewModel::restartTrack)
            CenterLongPressAction.LIKE -> {
                likeTrack()
                return
            }
            CenterLongPressAction.QUEUE -> QueueActivity::class.java
            CenterLongPressAction.FACES -> FacePickerActivity::class.java
        }
        buzz()
        startActivity(Intent(this@MainActivity, target))
    }
    private var wearDynamicAccentEnabled = true
    private var albumArtFadeEnabled = true
    private var screenTheme: ScreenTheme = ScreenTheme.DEFAULT
    /** Whether a tap shows its action's icon inside the ripple - see [revealQuadrantActionIcon] for
     *  the four sides and [centerTapIcon] for the middle. Starts at the preference's own default so
     *  a tap that lands before the first appearance read behaves like every one after it. */
    private var quadrantTapFlashEnabled: Boolean = MiscPreferences.WEAR_QUADRANT_TAP_FLASH.defaultValue

    /** Selected now-playing face (see [MiscPreferences.WEAR_SCREEN_FACE] and NowPlayingFace.kt):
     *  "classic" is the original View presentation, "expressive" the Compose face. */
    private var screenFace: String = "classic"
    /** Separates the structural renderer ([screenFace]) from the appearance namespace. Built-in
     * themes keep their historical `key@face` scope; a saved custom theme renders its validated
     * [AppearanceContext.baseFace] while reading the isolated active-theme snapshot. */
    private var appearanceContext: AppearanceContext = AppearanceContext.BuiltIn("classic")
    /** Per-element typography, resolved once per preference read and shared by the classic View
     *  face ([applyClassicTypography]) and every Compose face (through the face state). */
    private var titleTypography = WatchTypography.IDENTITY_TEXT
    private var artistTypography = WatchTypography.IDENTITY_TEXT
    private var trackTimeTypography = WatchTypography.IDENTITY_TEXT
    private var clockTypography = WatchTypography.IDENTITY_TEXT
    /** The user's shadow choice for each line. The *colour* is resolved separately against the
     *  current accent, in [applyAccentColor] - see [resolvedShadowColor]. */
    private var titleShadowSpec = TextShadowSpec.NONE
    private var artistShadowSpec = TextShadowSpec.NONE
    /** The stroke drawn around each line, resolved to a colour in [applyAccentColor] like the
     *  shadow. Its *width* stays a fraction until the draw - see [TextOutlinePaint]. */
    private var titleOutlineSpec = TextOutlineSpec.NONE
    private var artistOutlineSpec = TextOutlineSpec.NONE
    private var titleBackdropSpec = TextBackdropSpec.NONE
    private var artistBackdropSpec = TextBackdropSpec.NONE
    /** Google Sans Flex axes for the global title/artist fallback family. */
    private var flexAxes = WatchTypography.IDENTITY_FLEX_AXES
    /** Axes owned by explicit Flex overrides rather than by the global track family. */
    private var titleFlexAxes = WatchTypography.IDENTITY_FLEX_AXES
    private var artistFlexAxes = WatchTypography.IDENTITY_FLEX_AXES
    private var clockFlexAxes = WatchTypography.IDENTITY_FLEX_AXES
    private var lyricsFlexAxes = WatchTypography.IDENTITY_FLEX_AXES
    private var trackTimeFlexAxes = WatchTypography.IDENTITY_FLEX_AXES
    private var sourceIconTypography = WatchTypography.IDENTITY_ICON
    private var showTrackTitle = true
    private var showTrackArtist = true
    private var playerControlsVisible = true
    private var internalProgressVisible = true
    private var edgeProgressVisible = true
    private var edgeSeekEnabled = true
    private var playbackSeekable = false
    /** True from the first overlay frame until its fade-out completes. The bezel seek view sits
     * above the dim/blur views in z-order, so alpha alone cannot prevent it intercepting touch. */
    private var overlayActive = false
    private var seekCancelArmed = false
    private var seekCancelReached = false
    private var seekHintShownAt = 0L
    private var titleLineIsStatus = false

    /** The artist of the song playing or paused, or null when there is no song. */
    private var songArtist: String? = null

    /** Whether the phone has said what plays, if anything does. */
    private var heardAboutMusic = false

    /** How the expressive face exposes drag-to-seek (see [MiscPreferences.WEAR_EXPRESSIVE_SEEK_MODE]):
     *  "central" makes the expressive ring draggable, "edge" keeps the classic bezel seek ring
     *  visible on the expressive face, "none" leaves seeking to the rotary crown. */
    private var expressiveSeekMode: String = "central"

    /** Global fallback typeface for title/artist text (MiscPreferences.WEAR_FONT). Individual
     *  title and artist selections use this when they are set to "follow". */
    private var wearFontKey: String = "google_sans"
    /** Raw per-title font selection. "follow" keeps [wearFontKey]. */
    private var wearTitleFontKey: String = WatchTypography.TITLE_FONT_FOLLOW
    /** Raw per-artist font selection. "follow" keeps [wearFontKey]. */
    private var wearArtistFontKey: String = WatchTypography.ARTIST_FONT_FOLLOW
    /** Raw MiscPreferences.WEAR_CLOCK_FONT value - "follow" until the user picks a clock typeface.
     *  Resolved against [wearFontKey] through WatchTypography.clockFontKey at the point of use. */
    private var wearClockFontKey: String = WatchTypography.CLOCK_FONT_FOLLOW
    /** Raw MiscPreferences.WEAR_LYRICS_FONT value - "follow" until the user picks a typeface for
     *  song lyrics, which keeps the serif the Verse face was designed around. Resolved by
     *  NowPlayingFaceState.lyricFont at the point of use. */
    private var wearLyricsFontKey: String = WatchTypography.LYRICS_FONT_FOLLOW
    /** Raw track-time choice. “follow” intentionally restores each face's own numeric design. */
    private var wearTrackTimeFontKey: String = WatchTypography.TRACK_TIME_FONT_FOLLOW
    /** Which blocks of the Metadata face are switched on - see TrackMetadataFields.Group. */
    private var metadataGroups: Set<TrackMetadataFields.Group> = emptySet()

    /** Single state snapshot driving the Compose face. Kept up to date by the same observers
     *  that update the classic views, so switching faces is purely a visibility change. */
    private val faceState = mutableStateOf(NowPlayingFaceState())
    private val colorTransition = AlbumColorTransition()
    private val changingColors = mutableStateOf<AlbumFaceColors?>(null)

    private fun resolvedFaceColors() = AlbumFaceColors(
            faceState.value, progressSecondaryAccentColor, progressTertiaryAccentColor)

    private fun showPlayerColors(colors: AlbumFaceColors) {
        binding.seekBar.setPaletteColors(colors.progress, colors.progressSecondary, colors.progressTertiary)
        if (binding.classicTextBlock.visibility == View.VISIBLE) {
            binding.textArtist.setTextColor(colors.artist)
            binding.textTitle.setTextColor(colors.title ?: classicInk)
            binding.ambientClock.setTextColor(colors.clock)
        }
    }

    private fun stopColorTransition() {
        colorTransition.cancel()
        if (changingColors.value != null) showPlayerColors(resolvedFaceColors())
        changingColors.value = null
    }

    private fun transitionAlbumColors(from: AlbumFaceColors) {
        val target = resolvedFaceColors()
        if (from == target) return
        // Do not re-run palette extraction, rebind the panels or republish artwork each frame.
        colorTransition.start { fraction ->
            val visible = if (fraction >= 1f) null else from.towards(target, fraction)
            changingColors.value = visible
            showPlayerColors(visible ?: target)
            // The new title may have moved the lines since the target was settled.
            if (visible == null) applyClassicInk()
        }
    }


    /** Which Compose face the shared ComposeView renders ("expressive"/"poster"/"studio"/...).
     *  Tracks [screenFace] while interactive and the effective AOD style while ambient. */
    private val composeFaceKind = mutableStateOf("expressive")

    /** Face keys rendered by the Compose view (everything except the View-based classic). */
    private val composeFaces = setOf(
            "expressive", "poster", "studio", "material", "immersive", "carousel", "chat", "split", "note", "verse",
            "metadata", "ribbon", "frame", "artist", "now_playing", "kitkat"
    ) + SceneFaces.KEYS

    /** Mirrors [FourWayTouchLayout]'s own tap-feedback pulse at a higher z-order, drawn into
     *  R.id.compose_tap_pulse (see that view's doc comment in activity_main.xml). That layout's
     *  ripple is a child of itself, so it's invisible whenever a Compose face's opaque backdrop
     *  is layered on top - this parallel drawable is driven by onTouchDown/onTouchUp below while a
     *  Compose face is showing (Classic already has a visible ripple and doesn't need a second
     *  one), and by [pressCenter] and [tapCenter] on every face. */
    private val composeTapPulse by lazy {
        TapPulseDrawable(ResourcesCompat.getColor(resources, com.svartifoss.snfell.common.R.color.music_screen_ripple, null))
    }

    private var paletteGeneration = 0
    private var publishedPaletteGeneration = -1
    private var lastPaletteArt: Bitmap? = null

    /**
     * The accent source the cached [lastPaletteArt] extraction was run with.
     *
     * Without this the cache is keyed on the bitmap alone, and changing
     * [MiscPreferences.WEAR_ALBUM_ACCENT_SOURCE] does nothing until the track changes: the
     * preference observer does re-run [updateDynamicAccentFromArt], but the artwork is the same
     * object, so it returns early and the raw accent stays whatever the previous source picked.
     * The treatment/modifier/hue-shift settings are unaffected by that cache because they are
     * applied *after* extraction, over the stored raw accent - this one decides the raw accent
     * itself, so it has to invalidate.
     */
    private var lastPaletteAccentSource: AlbumAccentSource? = null
    private var lastKnownDurationMs: Long = 0L
    private var lastKnownPositionMs: Long = 0L
    private var pendingSeekFraction: Float? = null
    private var latestAlbumArt: Bitmap? = null
    private var latestSourceIcon: Bitmap? = null
    private var latestSourceIconTemplate = false

    /** Last playback rate pushed into the face state, so an unchanged one costs no state copy -
     *  this observer runs on every playback change and the rate almost never moves. */
    private var latestPlaybackSpeed = 1f
    private var rawAccentColor: Int = 0
    private var rawSecondaryAccentColor: Int = 0
    private var rawTertiaryAccentColor: Int = 0

    /**
     * The cover's Material seed, extracted alongside the raw palette when a Material You treatment
     * will read it ([PanelAppearanceResolver.materialSeedNeeded]); null otherwise, and whenever the
     * accent is not album-derived. Kept beside the raw colours so a preference change re-derives
     * from it without extracting again.
     */
    private var rawMaterialSeed: Int? = null
    /** The colour of the cover's background, for the Backdrop color treatment; null without one. */
    private var rawBackdrop: Int? = null
    /** The most colourful part of the cover, for the Highlight color treatment; null without one. */
    private var rawHighlight: Int? = null
    private var currentAccentColor: Int = 0
    /** Additional quantized colours taken from real album-art pixels. Multi-colour surfaces use
     * these instead of manufacturing a complementary/opposite hue from [currentAccentColor]. */
    private var currentSecondaryAccentColor: Int = 0
    private var currentTertiaryAccentColor: Int = 0
    private var shuffleEnabled: Boolean = false
    private var repeatMode: Int = 0
    /** Whether the track is liked, and how that is drawn. */
    private var like = LikeLook(LikeState.LIKE_UNAVAILABLE)
    /** One policy drives every interactive accent consumer. Legacy per-target fields are read
     * only by [resolveLegacyColorTreatment] when a phone has not migrated them yet. */
    private var colorTreatment = "expressive"
    private var normalColor = ""
    private var normalColorMulti = true
    private var colorModifier = ColorModifier.NONE
    /** Degrees the whole album-derived palette is turned by - see [MiscPreferences.WEAR_COLOR_HUE_SHIFT]. */
    private var colorHueShift = 0f

    /** Which cover swatch becomes the accent - see [MiscPreferences.WEAR_ALBUM_ACCENT_SOURCE]. */
    private var albumAccentSource = AlbumAccentSource.BALANCED
    private var titleColorMode = MiscPreferences.TITLE_COLOR_FACE_DEFAULT
    private var titleCustomColor = ""
    /** Per-element Tone, resolved against [colorModifier] - see ColorModifier.resolveElement. */
    private var titleColorModifier = ColorModifier.NONE
    private var artistColorModifier = ColorModifier.NONE
    private var clockColorModifier = ColorModifier.NONE
    private var titleAdaptiveContrast = false
    /** Resolved title colour, or 0 while the title keeps the face's own. */
    private var titleAccentColor = 0
    private var artistColorMode = "follow"
    private var artistCustomColor = ""
    private var artistLegacyDesaturated = false
    /** MiscPreferences.WEAR_ARTIST_ADAPTIVE_CONTRAST - see [resolvedArtistTextColor]. */
    private var artistAdaptiveContrast = false
    private var clockAdaptiveContrast = false
    /** Per-face MiscPreferences.ALWAYS_SHOW_TIME. A field rather than a local because the
     *  clock ticker in the Handler below has to consult the same resolved value. */
    private var alwaysDisplayClock = false
    private var progressColorMode = "follow"
    private var progressCustomColor = ""
    private var progressLegacyDesaturated = false
    private var volumeColorMode = "follow"
    private var volumeCustomColor = ""
    private var quickPanelColorMode = "follow"
    private var quickPanelCustomColor = ""

    private var artistAccentColor = 0
    /**
     * The album colour the clock's "Album color" mode paints in.
     *
     * Separate from [currentAccentColor] because the clock has a Tone of its own: reusing the
     * face-wide accent would have carried the *global* tone, and applying the clock's on top of it
     * would compose two filters rather than substituting one.
     */
    private var clockAlbumAccentColor = 0
    private var progressAccentColor = 0
    private var progressPicked = false
    private var progressSecondaryAccentColor = 0
    private var progressTertiaryAccentColor = 0
    private var volumeAccentColor = 0
    private var volumeSecondaryAccentColor = 0
    private var volumeTertiaryAccentColor = 0
    private var quickPanelAccentColor = 0
    private var quickPanelSecondaryAccentColor = 0
    private var quickPanelTertiaryAccentColor = 0

    /** Synced from the phone (see [MiscPreferences.WEAR_TRACK_TIME_MODE]): "always", "playing",
     *  "paused" or "never". Combined with [isMusicPlaying]/[hasPlaybackPosition] in
     *  [updatePlaybackTimeVisibility] - the single place that decides whether the track time
     *  ("1:23 / 3:45") line shows. */
    private var trackTimeMode: String = "always"

    /** How the track time reads ([MiscPreferences.WEAR_TRACK_TIME_COUNT]): the Classic line here
     *  and every Compose face's readout, through `TrackTimeFormat.readout`. */
    private var trackTimeCount: TrackTimeFormat.Count = TrackTimeFormat.Count.DESIGN
    private var isMusicPlaying: Boolean = false
    private var hasPlaybackPosition: Boolean = false

    /** The session is a stream with no length - the time line says so, see [PlaybackPosition.live]. */
    private var isLiveStream: Boolean = false

    /**
     * The static colour used before a cover palette exists. The phone supplies its custom Accent
     * color in the preference snapshot, so the empty/idle player follows it too; malformed or
     * absent values retain the historical sage fallback.
     */
    private val defaultSeekBarColor: Int
        get() = parseHexColorOrNull(Preferences.getString(
                preferences, MiscPreferences.WEAR_PHONE_ACCENT_COLOR))
                ?: getColor(R.color.theme_accent)

    private lateinit var preferences: SharedPreferences

    /** Language this instance's Resources were built with; a sync that changes it forces a
     *  recreate. Captured in [attachBaseContext], which runs before anything else. */
    private var createdLanguageTag: String = AppLocales.SYSTEM

    override fun attachBaseContext(newBase: Context) {
        createdLanguageTag = WatchLanguage.storedTag(newBase)
        super.attachBaseContext(WatchLanguage.attach(newBase))
    }

    private val viewModel: MusicViewModel by viewModels()

    private var rotatingInputDisabledUntil = 0L

    /** Whether any mini-button slot currently has an action, so ambient exit knows whether to
     *  bring the row back. */
    private var screenButtonsConfigured = false

    /** Mini-button appearance, all synced from the phone (see MiscPreferences): continuous tilt
     *  (0-100, [applyScreenButtonsCurvature]), pill background and color source
     *  ([styleScreenButtons]). */
    private var screenButtonsCurveStyle = "flat"
    private var screenButtonsBgStyle = "glass"
    private var screenButtonsShape = "pill"
    private var screenButtonsOpacity = 1f
    /** Tint policy received with each visible mini-button icon. Gallery/app artwork remains
     * full-colour; shared vectors and picker glyphs adapt to the selected pill surface. */
    private val screenButtonIconTintable = HashMap<Int, Boolean>(ScreenButtons.ALL_SLOTS.size)
    private val screenButtonIconInk = HashMap<Int, IconInk?>(ScreenButtons.ALL_SLOTS.size)

    /** Mini buttons that can do nothing with what is playing. */
    private val faintScreenButtons = mutableSetOf<Int>()
    /** The configured mini buttons in on-screen order, ready for a face that hosts the row (see
     *  [MiniButtonPlacement.isHostedByFace]). Rebuilt whenever the button config changes; whether
     *  it actually reaches the face is decided by [syncScreenButtonsVisibility], the one gate. */
    private var configuredMiniButtons: List<FaceMiniButton> = emptyList()
    /** Automatic round-safe resting margin (px) for the mini-button row, recomputed in
     *  [configureScreenButtonsGeometry]. There is no user position preference. */
    private var autoBottomMarginPx = 0
    private var glanceMiniRow: TransportRow.MiniRow? = null

    /** What each of the three quick-panel button positions does. An unset [QuickPanelButtons]
     *  slot keeps the position's classic default (like/shuffle/repeat with its state ring);
     *  Like/Shuffle/Repeat assignments keep the ring in whatever slot they land; NullAction
     *  hides the slot; anything else is a plain trigger for that action. */
    private enum class QuickSlotMode { LIKE, SHUFFLE, REPEAT, CUSTOM, SESSION, HIDDEN }

    private val quickSlotModes = arrayOf(QuickSlotMode.LIKE, QuickSlotMode.SHUFFLE, QuickSlotMode.REPEAT)
    /** Whether each round slot currently shows a real, already-colored icon (a rasterized
     *  notification bitmap or a user-picked custom action icon) rather than one of this app's own
     *  single-color glyphs. Real icons must never be re-tinted - see [setQuickActionButtonActive]. */
    private val quickSlotUsesRealIcon = BooleanArray(quickSlotModes.size)
    /** Whether each round slot is currently showing the *playing app's own* rasterized icon, as
     *  opposed to one of this app's semantic fallback glyphs. Deliberately separate from
     *  [quickSlotUsesRealIcon]: these icons are white templates and do want the panel's tint, but
     *  they must not be painted over. The repeat slot used to be overwritten with this app's own
     *  repeat glyph unconditionally, purely so repeat-one could be shown - which replaced the
     *  player's own artwork on the one surface whose whole promise is that it mirrors the player.
     *  A player publishes its repeat button per state anyway, so its icon already says which. */
    private val sessionSlotShowsAppIcon = BooleanArray(quickSlotModes.size)
    /** Same distinction as [quickSlotUsesRealIcon], for the full-width row's icon. */
    private var quickActionUpNextUsesRealIcon = false
    /** Selected quick-actions panel style (see [MiscPreferences.WEAR_QUICK_PANEL_STYLE]):
     *  "glass"/"minimal"/"material"/"tonal". Themes the round slot buttons and the long row. */
    private var quickPanelStyle: String = "glass"
    private var quickPanelCoverCorners = QueueAppearance.resolve(quickPanelStyle, null, null).coverCorners
    /** Dedicated Up Next pill background style (MiscPreferences.WEAR_UP_NEXT_PILL_STYLE); "follow"
     *  defers to [quickPanelStyle]. See [upNextPillBackground]. */
    private var upNextPillStyle: String = "follow"
    /** Whether pills that have their own cover art should be filled with it (see
     *  QueueStyle.COVER). Driven by the queue style, which acts as the shared list-style choice. */
    private var coverPillsActive = false
    /** Which cover variation is active, so the View-side pills match the queue's rows. */
    private var coverPillStyle: QueueStyle = QueueStyle.COVER
    /** Whether an eligible quick-panel action row (genuine fetched cover art, not just any
     *  non-tintable icon) is also allowed to fill its pill with it - opt-in, on top of
     *  [coverPillsActive], since not every user wants shortcut rows turned into cover art. */
    private var quickPanelShortcutCoverEnabled = false
    private var listRowSize: QueueRowSize = QueueRowSize.NORMAL
    private var quickPanelLayout: String = "stacked"
    /** "manual" uses assigned slots; "session" mirrors actions exposed by the active player. */
    private var quickPanelSource: String = "manual"
    private var seekOverlayStyle: String = "plain"
    private var seekPanelLayout: String = "edge"

    /** At most three notification/MediaSession actions received from the active phone player. */
    private var sessionQuickActions: List<MediaAction> = emptyList()
    /** The ranked subset currently painted into the three fixed session buttons. Click dispatch
     *  and active-state tinting must use this exact order, never the publisher's original list. */
    private var displayedSessionQuickActions: List<MediaAction> = emptyList()
    private data class CachedSessionQuickIcon(val png: ByteArray, val bitmap: Bitmap)
    private val sessionQuickIconBitmaps = HashMap<String, CachedSessionQuickIcon>()
    private var quickPanelSlots: Array<ButtonAction?> = arrayOfNulls(QuickPanelButtons.ALL_SLOTS.size)

    /** The panel's long row is always Up Next (queue preview, opens the queue) - it used to be
     *  assignable to another action or hideable through [QuickPanelButtons.SLOT_LONG], and an
     *  entry an older phone build left there is now deliberately ignored. [HIDDEN] is not a
     *  choice either: it is what the row becomes while the panel has nothing to show. */
    private enum class QuickLongMode { UP_NEXT, SESSION, HIDDEN }

    private var quickPanelLongMode = QuickLongMode.UP_NEXT
    /** The phone's configurable Actions-menu entries, repeated as large rows below Up Next. */
    private var quickPanelExtraActions: List<ButtonAction> = emptyList()

    /**
     * The panel's explicit block list ([MiscPreferences.WEAR_QUICK_PANEL_BLOCKS]), or null while
     * nobody has composed one - in which case the original arrangement is drawn from the original
     * keys, exactly as before the blocks existed.
     */
    private var quickPanelBlocks: List<QuickPanelBlock>? = null

    /** Views for the blocks the original panel did not have; created the first time one is needed. */
    private var panelBlockViews: QuickPanelBlockViews? = null

    /** Which blocks the panel was last laid out with, so a play/pause flip that changes the visible
     *  set re-lays it out and every other state update does not. */
    private var appliedBlockKey: String = ""

    private val serviceConnection = UiOpenServiceConnection(lifecycle)

    private fun updateFaceState(transform: (NowPlayingFaceState) -> NowPlayingFaceState) {
        faceState.value = transform(faceState.value)
        // A moon cut into the background of a View face follows the song too.
        (binding.playerBackground.background as? PlayerBackgroundDrawable)?.heard = faceState.value.moonHeard
    }

    /** Face events route into the exact same pipelines the classic face's inputs use, so both
     *  faces behave identically (haptics, optimistic state, quick panel, queue long-press). */
    private val expressiveFaceListener = object : NowPlayingFaceListener {
        override fun onCenterTouchDown() = pressCenter()

        override fun onPlayPauseTap() = tapCenter()

        override fun onPlayButtonTap() {
            buzz()
            viewModel.togglePlayPause()
        }

        override fun onCenterDoubleTap() {
            val control = ButtonInfo(false, CenterButton.TAP, GESTURE_DOUBLE_TAP)
            if (!centerDoubleOpensPanel()) {
                runControl(control, ::buzzForDoubleTap)
                return
            }
            buzz()
            GestureTips.noteUsed(localUiPrefs(), GestureTip.QUICK_ACTIONS)
            if (isQuickActionsPanelShowing()) {
                hideOverlay()
            } else {
                showQuickActionsPanel()
            }
        }

        override fun onCenterLongPress() {
            performCenterLongPress()
        }

        override fun onSkipPreviousTap() {
            // Follow the user's Controls config: run the LEFT quadrant's action if one is set,
            // otherwise fall back to the default previous-track behaviour.
            if (!runControl(ButtonInfo(false, ScreenQuadrant.LEFT, GESTURE_SINGLE_TAP))) {
                buzz()
                nudgeSkip(next = false)
                viewModel.skipPrevious()
            }
        }

        override fun onSkipNextTap() {
            if (!runControl(ButtonInfo(false, ScreenQuadrant.RIGHT, GESTURE_SINGLE_TAP))) {
                buzz()
                nudgeSkip(next = true)
                viewModel.skipNext()
            }
        }

        override fun onSkipPreviousHold() {
            if (!holdTrackButton(ScreenQuadrant.LEFT, StandardActions.ACTION_SKIP_TO_PREV)) {
                onSkipPreviousTap()
            }
        }

        override fun onSkipNextHold() {
            if (!holdTrackButton(ScreenQuadrant.RIGHT, StandardActions.ACTION_SKIP_TO_NEXT)) {
                onSkipNextTap()
            }
        }

        override fun onMiniButtonTap(slotCode: Int) {
            performMiniButton(slotCode, longPress = false)
        }

        override fun onMiniButtonLongPress(slotCode: Int) {
            performMiniButton(slotCode, longPress = true)
        }

        override fun onQueueTap() {
            buzz()
            startActivity(Intent(this@MainActivity, QueueActivity::class.java))
        }

        override fun onVolumeTap() {
            buzz()
            showVolumeBar()
        }

        override fun onOverflowTap() {
            buzz()
            startMenu(showCustomList = false)
        }

        override fun onSwipeUp() = this@MainActivity.onUpwardsSwipe()

        override fun onSwipeDown() = this@MainActivity.onDownwardsSwipe()

        override fun onSwipeLeft() = this@MainActivity.onSwipeLeft()

        override fun onSeek(fraction: Float) {
            viewModel.seekTo(fraction)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Before super.onCreate(), which is where the splash library has to swap the launch theme
        // for AppTheme; after it the AppCompat decor would already have been built on the wrong one.
        installSplashScreen()
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        classicTrackTimeTypeface = binding.textPlaybackTime.typeface
        // The anchor depends on the title's measured height and on where the artist above it
        // leaves it, both of which change with the track, the text mode and the font size. A
        // layout listener is the one hook that sees all of those; setting translationY from it is
        // safe because that is a draw-time property and starts no second layout pass.
        binding.classicMetadataBlock.addOnLayoutChangeListener {
            _, _, _, _, _, _, _, _, _ ->
            applyClassicTitleAnchor()
            applyClassicLineInsets()
            settleClassicAreas()
        }
        // The rows themselves too: their own heights change with the track and the sizing cascade
        // without the block's bounds moving at all, and it is the rows' depths the chord is
        // measured at. Without these the inset was only ever right for the first track drawn.
        listOf(binding.classicArtistRow, binding.textTitle, binding.textPlaybackTime).forEach {
            it.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                applyClassicLineInsets()
                settleClassicAreas()
            }
        }

        // "Stop"/"Force stop" on the phone's notification now ends the watch app too; the player
        // is the bottom of the task, so closing here takes the queue/menu/picker with it.
        WatchAppShutdown.closeOn(this, this)

        binding.fourWayTouch.listener = this
        installComposeFullScreenSwipeBridge()
        binding.composeTapPulse.setImageDrawable(composeTapPulse)
        binding.seekBar.onSeekPreview = { fraction ->
            showSeekOverlay(fraction)
            showSeekCancelHint()
        }
        binding.seekBar.onSeekFinished = { fraction ->
            endSeekCancelHint()
            viewModel.seekTo(fraction)
            hideOverlay()
        }
        // Released inside the ring's cancel zone: the track keeps playing from wherever it already
        // was, so there is nothing to send - only the overlay to take down. The ring has already
        // put itself back on the live position, and the next position tick confirms it.
        binding.seekBar.onSeekCancelled = {
            endSeekCancelHint()
            hideOverlay()
        }
        binding.seekBar.onCancelArmedChanged = { armed -> showSeekCancelAffordance(armed) }
        binding.volumeBar.onVolumeChanged = { fraction ->
            viewModel.updateVolume(fraction)
            showVolumeBar()
        }
        binding.seekBar.excludedTouchViews = listOf(
                binding.iconTop,
                binding.iconBottom,
                binding.iconLeft,
                binding.iconRight,
                binding.screenButton1,
                binding.screenButton2,
                binding.screenButton3
        )

        binding.expressiveFace.setContent {
            // The system's font size goes into the faces' own text sizes rather than on top of
            // them, so every band that keeps a title clear of the controls measures it as it is
            // drawn (WO-V16: nothing cut at a large font). The always-on screen is sized by its own
            // settings, and Chat's thread already fills the glass at the designed size.
            val density = LocalDensity.current
            val current = faceState.value
            val state = changingColors.value?.applyTo(current) ?: current
            val sized = if (state.ambient || composeFaceKind.value == "chat") state
                    else state.withSystemFontScale(density.fontScale)
            CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale = 1f),
                    LocalAmbientControls provides ambientControls,
                    LocalCoverGround provides state.coverGround.takeIf {
                        !state.ambient && composeFaceKind.value in CoverInk.LAYOUTS
                    },
                    LocalClockShadow provides if (!state.clockShadowed || state.ambient) null else softShadow(density.density)) {
                // One ComposeView hosts every Compose face; composeFaceKind picks which one renders
                // (the interactive screenFace normally, or the AOD style's face while ambient - see
                // applyScreenFaceNow/applyAmbientPresentation).
                when (composeFaceKind.value) {
                    "poster" -> PosterFace(state = sized, listener = expressiveFaceListener)
                    "studio" -> StudioFace(state = sized, listener = expressiveFaceListener)
                    "material" -> MaterialFace(state = sized, listener = expressiveFaceListener)
                    "immersive" -> ImmersiveFace(state = sized, listener = expressiveFaceListener)
                    "now_playing", "kitkat" -> TransportFace(
                            composeFaceKind.value, sized, expressiveFaceListener)
                    "chat" -> ChatFace(
                            state = sized,
                            listener = expressiveFaceListener,
                            coverShape = chatCoverShape.value,
                            showCover = chatShowCover.value)
                    "split" -> SplitFace(state = sized, listener = expressiveFaceListener)
                    "note" -> NoteFace(
                            state = sized,
                            listener = expressiveFaceListener,
                            coverShape = noteCoverShape.value,
                            showCover = noteShowCover.value)
                    "verse" -> VerseFace(state = sized, listener = expressiveFaceListener)
                    "metadata" -> MetadataFace(
                            state = sized,
                            listener = expressiveFaceListener,
                            coverShape = metadataCoverShape.value,
                            showCover = metadataShowCover.value)
                    "ribbon" -> RibbonFace(state = sized, listener = expressiveFaceListener)
                    "frame" -> FrameFace(state = sized, listener = expressiveFaceListener)
                    "artist" -> ArtistFace(state = sized, listener = expressiveFaceListener)
                    "carousel" -> CarouselFace(
                            state = sized,
                            listener = expressiveFaceListener,
                            cardShape = carouselCardShape.value)
                    in SceneFaces.KEYS -> ScenePlayerFace(
                            composeFaceKind.value, sized, expressiveFaceListener)
                    // Chrono is an AOD-only face (the awake screen never selects it), rendered in the
                    // same ComposeView while ambient - see applyAmbientPresentation.
                    "chrono" -> ChronoAmbientFace(state = sized)
                    "minute_ring" -> MinuteRingAmbientFace(state = sized)
                    "hex_frame" -> HexFrameAmbientFace(state = sized)
                    // Made of Views. Its always-on screen has the same extras as every other one.
                    "classic" -> Unit
                    else -> ExpressiveFace(state = sized, listener = expressiveFaceListener)
                }
                AmbientExtras(state = sized)
            }
        }

        val centerTapGestureDetector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            // Without this, the detector's default onDown() (false) would make onTouchEvent()
            // return false for ACTION_DOWN, so the view never sees the rest of the gesture -
            // the touch would fall through to FourWayTouchLayout underneath instead.
            override fun onDown(e: MotionEvent): Boolean {
                pressCenter()
                return true
            }

            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                tapCenter()
                return true
            }

            override fun onDoubleTap(e: MotionEvent): Boolean {
                expressiveFaceListener.onCenterDoubleTap()
                return true
            }

            override fun onLongPress(e: MotionEvent) {
                performCenterLongPress()
            }

            // The zone consumes the whole touch stream from onDown() on, so a swipe that happens
            // to start on it would otherwise just die here instead of reaching FourWayTouchLayout
            // underneath.
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float): Boolean =
                    runSwipe(e1, e2, velocityX, velocityY)
        })
        // A clickable View consumes rejected downs through View.onTouchEvent. Leave the
        // detector in charge so the four-way controls receive the corners of the square.
        binding.centerTapZone.isClickable = false
        binding.centerTapZone.setOnTouchListener { view, event ->
            if (event.actionMasked == MotionEvent.ACTION_DOWN &&
                    !CenterTouchSize.contains(event.x, event.y, view.width.toFloat())) false
            else centerTapGestureDetector.onTouchEvent(event)
        }

        // Tapping outside the panel or swiping down both remain convenient secondary dismiss
        // paths; the standard rightward back gesture is handled by quickActionsDismissFrame.
        val overlayDismissGestureDetector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean = true

            override fun onSingleTapUp(e: MotionEvent): Boolean {
                if (isQuickActionsPanelShowing()) {
                    hideOverlay()
                }
                return true
            }

            override fun onFling(e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float): Boolean {
                if (isQuickActionsPanelShowing() && velocityY > 400f && velocityY > abs(velocityX)) {
                    hideOverlay()
                    return true
                }
                return false
            }
        })
        binding.overlayBackdrop.setOnTouchListener { _, event ->
            overlayDismissGestureDetector.onTouchEvent(event)
        }

        // Consume the standard rightward Wear gesture inside Quick Actions and dismiss only the
        // overlay. Without a swipe host the gesture escaped the ScrollView and closed MainActivity.
        // Enable it explicitly: the widget otherwise inherits the Activity/window navigation
        // policy, which varies between Wear versions and left some devices dismissing the app.
        binding.quickActionsDismissFrame.isSwipeable = true
        binding.quickActionsDismissFrame.addCallback(
                object : SwipeDismissFrameLayout.Callback() {
                    override fun onDismissed(layout: SwipeDismissFrameLayout) {
                        if (isQuickActionsPanelShowing()) hideOverlay()
                        // SwipeDismissFrameLayout normally hosts an Activity that is destroyed.
                        // This one is reusable, so restore its transformed surface for next open.
                        layout.post {
                            layout.translationX = 0f
                            layout.alpha = 1f
                            // Also the entrance scale - a swipe can land while it is still
                            // running, and the next open would inherit whatever it stopped at.
                            layout.scaleX = 1f
                            layout.scaleY = 1f
                        }
                    }
                }
        )
        binding.quickActionsPanel.setOnDismissRequestListener {
            if (isQuickActionsPanelShowing()) hideOverlay()
        }

        binding.quickActionLike.setOnTouchListener(quickActionPressFeedback)
        binding.quickActionShuffle.setOnTouchListener(quickActionPressFeedback)
        binding.quickActionRepeat.setOnTouchListener(quickActionPressFeedback)

        quickPanelViews.forEachIndexed { index, panelButton ->
            panelButton.setOnClickListener { onQuickPanelButtonClicked(index) }
        }
        binding.quickActionUpNext.setOnClickListener {
            when (quickPanelLongMode) {
                QuickLongMode.UP_NEXT -> {
                    buzz()
                    hideOverlay()
                    // Opens the new Compose queue screen (swipe-to-dismiss closes just it).
                    // QueueActivity requests the queue itself, so no need to prime the old
                    // drawer list here.
                    startActivity(Intent(this, QueueActivity::class.java))
                }
                QuickLongMode.SESSION -> sessionQuickActions.getOrNull(3)?.let {
                    buzz()
                    viewModel.sendQuickAction("session:${it.id}")
                }
                QuickLongMode.HIDDEN -> Unit
            }
        }

        for ((slotCode, slotView) in screenButtonViews()) {
            slotView.setOnTouchListener(quickActionPressFeedback)
            slotView.setOnClickListener { performMiniButton(slotCode, longPress = false) }
            slotView.setOnLongClickListener { performMiniButton(slotCode, longPress = true) }
        }
        binding.screenButtonsRow.viewTreeObserver.addOnPreDrawListener {
            screenButtonViews().forEach { (_, button) ->
                (button.background as? GlassButtonDrawable)?.follow()
            }
            ambientButtonHoles.follow(faceUnderAmbientButtons())
            true
        }
        // A song that begins while the screen is dimmed can have more lines than the one before.
        binding.classicMetadataBlock.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            if (inAmbient) placeClassicAmbient()
        }

        // Anything that changes the vertical space available to the mini buttons - the title
        // wrapping to two lines, the playback time appearing, the bottom quadrant icon
        // toggling, the row's own size/margin changing - re-runs the smart placement.
        val screenButtonsLayoutListener = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            repositionScreenButtonsRow()
        }
        listOf(binding.textArtist, binding.textTitle, binding.textPlaybackTime,
                binding.iconBottom, binding.screenButtonsRow).forEach {
            it.addOnLayoutChangeListener(screenButtonsLayoutListener)
        }

        // Title's floor (22sp) is kept comfortably above artist's ceiling (16sp) so the title
        // stays visually dominant even when a long title has to shrink to fit two lines.
        // applyClassicTypography re-applies these with the user's size scale once preferences load.
        binding.textArtist.enableSmartWordSizing(
                maxSizeSp = CLASSIC_ARTIST_MAX_SP, minSizeSp = CLASSIC_ARTIST_MIN_SP)
        binding.textTitle.enableSmartWordSizing(
                maxSizeSp = CLASSIC_TITLE_MAX_SP, minSizeSp = CLASSIC_TITLE_MIN_SP)
        // The title shares Classic's block with the artist row and the track time, so it may only
        // take the room those two leave - see OutlineTextView.heightBudget. Re-chosen whenever that
        // room changes: the time line appearing, the artist wrapping to a second line.
        binding.classicMetadataBlock.viewTreeObserver.addOnGlobalLayoutListener {
            val room = classicTitleRoom()
            if (room != lastClassicTitleRoom) {
                lastClassicTitleRoom = room
                binding.textTitle.refreshSizing()
            }
        }
        // Same idea for the quick-actions panel's copy of the title/artist - without this a long
        // title just sat there clipped instead of shrinking a bit and then scrolling.
        binding.quickActionPanelTitle.enableSmartWordSizing(maxSizeSp = 18f, minSizeSp = 15f)
        binding.quickActionPanelArtist.enableSmartWordSizing(maxSizeSp = 13f, minSizeSp = 11f)
        // The panel's heading says what is being controlled, so it is where that is changed.
        val switchPlayer = View.OnClickListener {
            buzz()
            hideOverlay()
            viewModel.openPlayersMenu.call()
        }
        binding.quickActionPanelTitle.setOnClickListener(switchPlayer)
        binding.quickActionPanelArtist.setOnClickListener(switchPlayer)

        binding.notificationPopup.clickableFrame.setOnClickListener { onNotificationTapped() }

        preferences = PreferenceManager.getDefaultSharedPreferences(this)
        appearanceContext = ThemeAppearance.resolve(preferences)
        screenFace = appearanceContext.baseFace
        ambientObserver = AmbientLifecycleObserver(this, ambientCallback)
        lifecycle.addObserver(ambientObserver)
        vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator

        stemButtonsManager = StemButtonsManager(WatchInfoSender.getAvailableButtonsOnWatch(this), stemButtonListener, lifecycleScope)

        viewModel.albumArt.observe(this, albumArtObserver)
        viewModel.backdropArt.observe(this, backdropArtObserver)
        viewModel.sourceIcon.observe(this, sourceIconObserver)
        viewModel.actionIcons.observe(this, actionIconsObserver)
        viewModel.like.observe(this, likeObserver)
        viewModel.currentButtonConfig.observe(this, buttonConfigObserver)
        viewModel.miniButtonCounts.observe(this) {
            if (screenFace == TransportRow.GLANCE) configureScreenButtonsGeometry()
        }
        // Preference delivery must remain active while the activity is in ambient/paused state.
        // A lifecycle-bound observer can be suspended there, making an already-received phone
        // edit appear only after the next touch wakes the activity back to STARTED. The observer
        // is explicitly removed in onDestroy, so it cannot retain a dead Activity.
        viewModel.preferences.observeForever(preferencesChangeObserver)
        viewModel.volume.observe(this, phoneVolumeListener)
        viewModel.sleepTimer.observe(this, sleepTimerListener)
        viewModel.audioOutput.observe(this, audioOutputListener)
        viewModel.popupVolumeBar.observe(this, volumeBarPopupListener)
        viewModel.openActionsMenu.observe(this, openActionsMenuListener)
        viewModel.openQuickActionsPanel.observe(this, openQuickActionsPanelListener)
        viewModel.openPlaybackQueueScreen.observe(this, openPlaybackQueueScreenListener)
        viewModel.openLyricsScreen.observe(this, openLyricsScreenListener)
        viewModel.openVolumeScreen.observe(this, openVolumeScreenListener)
        viewModel.openProgressScreen.observe(this, openProgressScreenListener)
        viewModel.openFacePicker.observe(this, openFacePickerListener)
        viewModel.openPhoneAudioOutput.observe(this, openPhoneAudioOutputListener)
        viewModel.actionRefused.observe(this, actionRefusedListener)
        viewModel.lyricsState.observe(this, lyricsStateObserver)
        viewModel.trackMetadata.observe(this, trackMetadataObserver)
        viewModel.openStreamingShortcutsMenu.observe(this, openStreamingShortcutsMenuListener)
        viewModel.openPlayersMenu.observe(this, openPlayersMenuListener)
        viewModel.openShortcutScreen.observe(this, openShortcutScreenListener)
        viewModel.openVoiceSearch.observe(this, openVoiceSearchListener)
        viewModel.closeApp.observe(this, closeAppListener)
        viewModel.notification.observe(this, notificationObserver)
        viewModel.customList.observe(this, customListListener)
        viewModel.menuList.observe(this, menuListListener)
        viewModel.playbackPosition.observe(this, playbackPositionObserver)
        viewModel.actionsMenuConfig.config.observe(this) { actions ->
            quickPanelExtraActions = actions.orEmpty()
            if (isQuickActionsPanelShowing()) {
                renderQuickPanelExtraActions()
                // The favourites block is made of the same entries.
                if (quickPanelBlocks != null) applyQuickPanelLayout()
            }
        }

        onBackPressedDispatcher.addCallback(this, backButtonOverrideCallback)
        // Registered after backButtonOverrideCallback so it takes priority while enabled - the
        // back gesture should close the quick-actions panel instead of exiting the app.
        onBackPressedDispatcher.addCallback(this, quickActionsPanelBackCallback)
        // Last registered = highest priority: Back moves through the lesson before it can exit.
        onBackPressedDispatcher.addCallback(this, lessonBackCallback)

        openLessonIfNew()
        // On a new install the lesson says what the permission is for and asks when it closes, so
        // the system's question never covers it.
        if (!lesson.isOpen) maybeRequestNotificationPermission()
        if (savedInstanceState == null) noteOpening()

        handleVoiceSearchIntent(intent)
    }

    /** Runs the swipe this fling makes, by the one rule of [ScreenSwipeResolver]. */
    private fun runSwipe(
            start: MotionEvent?, end: MotionEvent, velocityX: Float, velocityY: Float
    ): Boolean {
        when (ScreenSwipeResolver.of(
                start, end, velocityX, velocityY, resources.displayMetrics.density)) {
            ScreenSwipeDirection.UP -> onUpwardsSwipe()
            ScreenSwipeDirection.DOWN -> onDownwardsSwipe()
            ScreenSwipeDirection.LEFT -> onSwipeLeft()
            null -> return false
        }
        return true
    }

    /**
     * Observes touch streams claimed by a Compose face so configured swipes keep working when the
     * gesture starts over one of that face's controls, cover cards or other interactive regions.
     *
     * [ClaimedGestureHost] observes dispatch after a Compose or Android child has claimed a stream,
     * without intercepting or consuming it. Controls therefore retain taps, long presses and
     * direct manipulation such as seeking. A rejected stream is not mirrored here and keeps
     * falling through to [FourWayTouchLayout], so each swipe has exactly one detector.
     */
    private fun installComposeFullScreenSwipeBridge() {
        val detector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean {
                // Required for GestureDetector to retain this stream and deliver onFling.
                return true
            }

            override fun onFling(
                    e1: MotionEvent?,
                    e2: MotionEvent,
                    velocityX: Float,
                    velocityY: Float
            ): Boolean {
                return runSwipe(e1, e2, velocityX, velocityY)
            }
        })
        val touchObserver: (MotionEvent) -> Unit = { event ->
            detector.onTouchEvent(event)
            if (event.actionMasked == MotionEvent.ACTION_UP ||
                    event.actionMasked == MotionEvent.ACTION_CANCEL) {
                onTouchUp()
            }
        }
        binding.expressiveFaceGestureHost.touchObserver = touchObserver
        binding.screenButtonsGestureHost.touchObserver = touchObserver
        binding.miniButtonTouchArea.touchObserver = touchObserver
        binding.miniButtonTouchArea.buttons = { screenButtonViews().map { it.second } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // A fresh launch of an existing instance (this activity is singleTask, so reopening from
        // the launcher lands here rather than in onCreate) is exactly the "user opened the app"
        // moment WEAR_IDLE_AUTO_OPEN is about. Resetting in onStart instead would loop: backing
        // out of the destination returns here, sees idle, and would open it straight back up.
        idleAutoOpenConsumed = false
        // Back from the first page closes without completing. Reopening the app should offer the
        // lesson again rather than silently treating that close as completion.
        openLessonIfNew()
        noteOpening()
        handleVoiceSearchIntent(intent)
        handleOpenLyricsIntent(intent)
    }

    /** Set by IdleMessageListener when the phone asks to open search (e.g. Search picked from
     *  the actions menu, which always executes phone-side). */
    private fun handleVoiceSearchIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_OPEN_VOICE_SEARCH, false) == true) {
            intent.removeExtra(EXTRA_OPEN_VOICE_SEARCH)
            openVoiceSearchInput()
        }
    }

    /** Set by IdleMessageListener when the phone asks to open lyrics - the same phone-side paths
     *  that reach [handleVoiceSearchIntent]. */
    private fun handleOpenLyricsIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_OPEN_LYRICS, false) == true) {
            intent.removeExtra(EXTRA_OPEN_LYRICS)
            openLyricsScreen()
        }
    }

    private val voiceSearchLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val query = result.data
                ?.let { RemoteInput.getResultsFromIntent(it)?.getCharSequence(KEY_SEARCH_QUERY) }
                ?.toString()

        if (!query.isNullOrBlank()) {
            viewModel.playFromSearch(query)
        }
    }

    private val openVoiceSearchListener = Observer<Unit?> {
        openVoiceSearchInput()
    }

    private fun openVoiceSearchInput() {
        val remoteInput = RemoteInput.Builder(KEY_SEARCH_QUERY)
                .setLabel(getString(R.string.voice_search_prompt))
                .build()

        val inputIntent = RemoteInputIntentHelper.createActionRemoteInputIntent()
        RemoteInputIntentHelper.putRemoteInputsExtra(inputIntent, listOf(remoteInput))

        voiceSearchLauncher.launch(inputIntent)
    }

    private fun maybeRequestNotificationPermission() {
        // targetSdk 33+ (Android 13) gates notifications behind POST_NOTIFICATIONS. The foreground
        // WatchMusicService posts an OngoingActivity notification, so request it once to preserve
        // the pre-33 behavior of that notification simply showing. If the user denies it, the
        // service still runs - only the notification is suppressed, same as a manual denial.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !mayPostNotifications()) {
            requestPermissions(
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    REQUEST_CODE_POST_NOTIFICATIONS
            )
        }
    }

    private fun mayPostNotifications(): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED

    private var touchGuide: GradientDrawable? = null
    private val clearCenterGuide = Runnable {
        touchGuide?.let(binding.contentFrame.overlay::remove)
        touchGuide = null
    }

    private fun centerDiameter(scale: Float): Int {
        val display = resources.displayMetrics
        return (minOf(display.widthPixels, display.heightPixels) * scale).roundToInt()
    }

    private val previewListener = MessageClient.OnMessageReceivedListener { event ->
        if (event.path != CommPaths.MESSAGE_CENTER_TOUCH_PREVIEW || inAmbient ||
                !lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) {
            return@OnMessageReceivedListener
        }
        val percent = CenterTouchSize.readPreview(screenFace, event.data)
                ?: return@OnMessageReceivedListener
        handler.removeCallbacks(clearCenterGuide)
        clearCenterGuide.run()
        if (percent == 0) return@OnMessageReceivedListener
        val frame = binding.contentFrame
        val diameter = centerDiameter(CenterTouchSize.scale(percent))
        val left = (frame.width - diameter) / 2
        val top = (frame.height - diameter) / 2
        touchGuide = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(androidx.core.graphics.ColorUtils.setAlphaComponent(currentAccentColor, 70))
            setStroke((resources.displayMetrics.density * 2f).roundToInt(), currentAccentColor)
            setBounds(left, top, left + diameter, top + diameter)
            frame.overlay.add(this)
        }
        handler.postDelayed(clearCenterGuide, CenterTouchSize.PREVIEW_MS)
    }

    override fun onStart() {
        super.onStart()
        Wearable.getMessageClient(this).addListener(previewListener)

        applyKeepScreenOnPreference()
        applyRecentsVisibilityPreference()

        if (faceBool(MiscPreferences.ALWAYS_SHOW_TIME)) {
            handler.sendEmptyMessage(MESSAGE_UPDATE_CLOCK)
        }

        val crownDisableTime =
                Preferences.getInt(preferences, MiscPreferences.ROTATING_CROWN_OFF_PERIOD)
        if (crownDisableTime > 0) {
            rotatingInputDisabledUntil = System.currentTimeMillis() + crownDisableTime
        }

        viewModel.updateTimers()
        hideNotificationIfOverdue()

        bindService(Intent(this, WatchMusicService::class.java), serviceConnection, BIND_AUTO_CREATE)
        // Started covers the always-on display too, which draws the position once a minute -
        // and for that it is shown without being checked against the phone (setPositionLive).
        viewModel.setShowingPosition(true)
        if (inAmbient) viewModel.setPositionLive(false)
        if (tipPending) handler.postDelayed(showTip, TIP_DELAY_MS)
    }

    override val inAlwaysOnDisplay: Boolean get() = inAmbient

    override fun runGestureAction(button: ButtonInfo): Boolean {
        val key = viewModel.currentButtonConfig.value?.getAction(button)?.key
        // The gesture has already vibrated by itself.
        if (key == StandardActions.ACTION_LIKE) return likeTrack(confirm = {})
        return viewModel.executeAction(button)
    }

    override fun onStop() {
        stopColorTransition()
        handler.removeCallbacks(showTip)
        Wearable.getMessageClient(this).removeListener(previewListener)
        handler.removeCallbacks(clearCenterGuide)
        clearCenterGuide.run()
        if (isFinishing) {
            viewModel.sendManualCloseMessage()
        }

        super.onStop()

        handler.removeMessages(MESSAGE_UPDATE_CLOCK)
        viewModel.setShowingPosition(false)
        unbindService(serviceConnection)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) {
            buttonIsDown = false
            endHeldSeek()
        }

        // onStop will trigger when screen turns off (But app stays in foreground)
        // and thus disable data transmission

        // Keep one observer alive as long as app has focus.

        if (hasFocus) {
            viewModel.musicState.observeForever(musicStateObserver)
        } else {
            viewModel.musicState.removeObserver(musicStateObserver)
        }

        // While anything else is on top (the queue/menu during their open transition, system
        // dialogs, ...) there's no point animating here: the title marquee and the 500ms
        // position ticker driving the progress ring would just burn battery - and if the window
        // above is see-through, force the compositor to re-blend both layers each frame. Freeze
        // while unfocused; ambient mode manages its own pause/resume via the ambient callbacks.
        if (!ambientObserver.isAmbient) {
            binding.textArtist.setMarqueePaused(!hasFocus)
            binding.textTitle.setMarqueePaused(!hasFocus)
            viewModel.setContinuousPositionTicking(hasFocus)
        }
    }

    override fun onDestroy() {
        // A process-wide flag: a recreated player must not start with its face thought hidden.
        WatchMotion.faceObscured = false
        viewModel.preferences.removeObserver(preferencesChangeObserver)
        super.onDestroy()

        viewModel.musicState.removeObserver(musicStateObserver)
    }

    /** Time left until the wall clock next turns a minute, so a minute clock can refresh exactly
     *  when its reading changes. */
    private fun millisUntilNextMinute(): Long = 60_000L - System.currentTimeMillis() % 60_000L

    /** Follows the system 12/24h setting, but never appends AM/PM - the suffix just adds
     *  clutter without information on a watch-sized clock. */
    private fun updateClock() {
        val pattern = if (android.text.format.DateFormat.is24HourFormat(this)) "HH:mm" else "h:mm"
        val time = java.text.SimpleDateFormat(pattern, java.util.Locale.getDefault())
                .format(java.util.Date())
        binding.ambientClock.text = time
        // Keep the Chrono ambient face's large Compose clock in sync with the per-minute update.
        if (faceState.value.clockText != time) {
            updateFaceState { it.copy(clockText = time) }
        }
        if (inAmbient) syncAmbientExtras()
    }

    private fun updateDeveloperOverlay() {
        val showBounds = Preferences.getBoolean(
                preferences, MiscPreferences.WEAR_DEV_SHOW_LAYOUT_BOUNDS)
        val showInfo = Preferences.getBoolean(
                preferences, MiscPreferences.WEAR_DEV_SHOW_PLAYER_INFO)
        binding.developerOverlay.apply {
            showLayoutBounds = showBounds
            showPlayerInfo = showInfo
            visibility = if (showBounds || showInfo) View.VISIBLE else View.GONE
            if (showInfo) {
                val percent = if (lastKnownDurationMs > 0L) {
                    (lastKnownPositionMs * 100L / lastKnownDurationMs).coerceIn(0L, 100L)
                } else {
                    0L
                }
                playerInfo = buildString {
                    append("face=").append(screenFace)
                    append("  theme=").append(screenTheme.name.lowercase())
                    append('\n').append("playing=").append(isMusicPlaying)
                    append("  ambient=").append(ambientObserver.isAmbient)
                    append('\n').append("position=")
                            .append(formatPlaybackTime(lastKnownPositionMs))
                            .append('/').append(formatPlaybackTime(lastKnownDurationMs))
                            .append("  ").append(percent).append('%')
                    append('\n').append("seekable=").append(playbackSeekable)
                    append("  overlay=").append(activeOverlayKind?.name?.lowercase() ?: "none")
                    append('\n').append("colors=").append(colorTreatment)
                    append("  actions=").append(sessionQuickActions.size)

                    // PlaybackClock's sync-correction bookkeeping - see PlaybackSyncDiagnostics.
                    val diag = viewModel.playbackSyncDiagnostics()
                    append('\n').append("sync=").append(diag.currentIntervalMs / 1000).append('s')
                    diag.lastRoundTripMs?.let { append(" rt=").append(it).append("ms") }
                    diag.lastDriftMs?.let { append(" drift=").append(it).append("ms") }
                    append('\n').append("corr snap/frac/ok/unans=")
                            .append(diag.repliesSnapped).append('/')
                            .append(diag.repliesCorrectedFractionally).append('/')
                            .append(diag.repliesWithinTolerance).append('/')
                            .append(diag.unansweredChecks)
                    if (diag.repliesRefused > 0) {
                        append('\n').append("refused=").append(diag.repliesRefused)
                                .append(" (").append(diag.lastRefusalReason).append(')')
                    }
                }
            }
        }
    }

    private val musicStateObserver = Observer<Resource<MusicState>?> {
        val previousFaceTitle = faceState.value.title
        Timber.d("GUI Music State %s %s", it?.status, it?.data.logSummary())
        if (it == null || it.status == Resource.Status.LOADING) {
            binding.loadingIndicator.visibility = View.VISIBLE
            return@Observer
        }

        binding.loadingIndicator.visibility = View.GONE
        // A Do Not Disturb or mute change arrives as a state of its own, often while the overlay
        // that shows it is up because someone is turning the volume to find out why.
        if (binding.textVolumePercent.visibility == View.VISIBLE) refreshVolumeAudioBlock()

        isMusicPlaying = it.status == Resource.Status.SUCCESS && it.data?.playing == true
        // Three of the four position-mark modes read this, and so do the waves. The seek bar keeps
        // its own copy rather than reaching back here, so it has to be told - the same way
        // updatePlaybackTimeVisibility below is called for the readout that consults the identical
        // flag.
        binding.seekBar.playing = isMusicPlaying
        binding.seekOverlayMeter.playing = isMusicPlaying
        val incomingActions = if (it.status == Resource.Status.SUCCESS) {
            it.data?.mediaActionsList.orEmpty()
        } else {
            emptyList()
        }
        // Position and volume updates usually carry the same controls. Their icons and layout
        // only need rebinding when the session actions change. Toggle states update below.
        if (sessionQuickActions != incomingActions) {
            sessionQuickActions = incomingActions
            sessionQuickIconBitmaps.keys.removeAll { id -> incomingActions.none { it.id == id } }
            if (quickPanelSource == "session" && isQuickActionsPanelShowing()) {
                configureQuickPanelButtons()
            }
        }
        relayoutPanelBlocksIfNeeded()
        updatePlaybackTimeVisibility()
        syncUpNextEqualizerAnimation()

        // "Idle": connected fine, but there is no track at all (as opposed to a *paused* track,
        // which keeps the normal title + "Playback Stopped" presentation). Shows the branded
        // equalizer + hint instead of a bare status line on an empty screen.
        val idle = it.status == Resource.Status.SUCCESS &&
                (it.data == null || (it.data?.playing != true && it.data?.title.isNullOrBlank()))

        // Whether the phone's source icon is a tintable monochrome template (notification small
        // icon) or full-colour launcher artwork. Drives the glyph's tint on every face.
        (it.data as? MusicState)?.let { state ->
            if (state.sourceIconTemplate != latestSourceIconTemplate) {
                latestSourceIconTemplate = state.sourceIconTemplate
                updateFaceState { face -> face.copy(sourceIconTemplate = state.sourceIconTemplate) }
            }
            if (state.playbackSpeed != latestPlaybackSpeed) {
                latestPlaybackSpeed = state.playbackSpeed
                updateFaceState { face -> face.copy(playbackSpeed = state.playbackSpeed) }
                panelBlockViews?.onSpeed(state.playbackSpeed)
            }
        }

        heardAboutMusic = it.status == Resource.Status.SUCCESS
        songArtist = if (heardAboutMusic && !idle) it.data?.displayArtist().orEmpty() else null
        if (it.status == Resource.Status.SUCCESS && it.data != null && !idle) {
            titleLineIsStatus = false
            if ((it.data as MusicState).playing) {
                // Restores the dynamic (palette-extracted) color after a stopped/error message
                // may have forced it to plain white below.
                artistLineIsStatus = false
                binding.textArtist.setTextColor(resolvedArtistTextColor())
                setClassicArtist(it.data?.displayArtist())
            } else {
                setStatusMessageOnArtistLine(getString(R.string.playback_stopped))
            }
            // After the artist colour is set: a template source icon is tinted to whatever colour
            // the artist line now shows, so it follows the per-track palette instead of a stale
            // colour. (It used to be applied only on the source-icon-template *flag* change, which
            // ran before this and left the glyph the wrong colour.)
            applyClassicSourceIcon()

            setClassicTitle(it.data?.title)
            updateRecentsLabel((it.data as MusicState).title)

            val shuffled = it.data?.shuffleEnabled == true
            val repeat = it.data?.repeatMode ?: 0
            val togglesChanged = shuffleEnabled != shuffled || repeatMode != repeat
            shuffleEnabled = shuffled
            repeatMode = repeat
            if (faceState.value.shuffled != shuffled) {
                updateFaceState { state -> state.copy(shuffled = shuffled) }
            }
            if (togglesChanged && isQuickActionsPanelShowing()) updateQuickActionButtonStates()
        } else if (it.status == Resource.Status.ERROR) {
            titleLineIsStatus = true
            setStatusMessageOnArtistLine(getString(R.string.error))
            setClassicTitle(it.message)
            updateRecentsLabel(null)

            val errorData = it.errorData
            if (errorData is GooglePlayServicesRepairableException) {
                GoogleApiAvailability.getInstance().getErrorDialog(this, errorData.connectionStatusCode, 1)?.show()
            }
        } else {
            titleLineIsStatus = false
            setClassicArtist("")
            setClassicTitle("")
            updateRecentsLabel(null)
        }

        setIdleStateVisible(idle)

        applyMetadataVisibility(idle)
        val trackChanged = !idle && faceState.value.title != previousFaceTitle
        if (trackChanged) {
            // Advance immediately from the cached queue (the title matcher handles players whose
            // activeQueueItemId lags behind). The fresh queue is already on its way: the phone
            // republishes it by itself on every track change (MusicService.scheduleQueueRefresh),
            // so it is warm before AOD or Quick Actions is opened. This used to ask for one as
            // well, which made every track change publish the whole queue twice - every cover
            // resolved and encoded on the phone, transferred, and decoded here, two times over.
            viewModel.customList.value?.let(::updateUpNextPreview)
        }
        if (ambientObserver.isAmbient) {
            // Playback/status updates can write the interactive white/artist colors above while
            // the device is ambient. Reassert the AOD palette after the metadata text changes.
            applyAmbientViewColors()
        }
        updateDeveloperOverlay()
    }

    /** Applies the independent title/artist choices without suppressing playback/error status. */
    private fun applyMetadataVisibility(idle: Boolean = faceState.value.idle) {
        val title = classicTitleText
        val artist = classicArtistText
        val artistLineIsStatus = !isMusicPlaying && artist.isNotEmpty()
        val visibility = resolveMetadataVisibility(
                title = title,
                artist = artist,
                showTitle = showTrackTitle,
                showArtist = showTrackArtist,
                titleIsStatus = titleLineIsStatus,
                artistIsStatus = artistLineIsStatus
        )

        binding.textTitle.visibility = if (visibility.title) View.VISIBLE else View.GONE
        binding.textArtist.visibility = if (visibility.artist) View.VISIBLE else View.GONE
        // Unlike Compose's SourceIconGlyph, Classic's mark is a sibling View. Re-evaluate it
        // after the artist line's resolved visibility so hiding an artist cannot leave an orphaned
        // app icon; status copy remains visible and therefore keeps its adjacent mark.
        applyClassicFont()
        applyClassicSourceIcon()

        updateFaceState { face ->
            face.copy(
                    title = title,
                    artist = artist,
                    showTitle = visibility.title,
                    showArtist = visibility.artist,
                    artistColor = binding.textArtist.currentTextColor,
                    titleColor = resolvedTitleTextColor(),
                    playing = isMusicPlaying,
                    idle = idle,
                    titleIsStatus = titleLineIsStatus,
                    artistIsStatus = artistLineIsStatus,
                    song = songArtist?.let {
                        FaceSong(title, it, resolvedArtistTextColor(), showTrackArtist)
                    },
                    idleMessage = if (idle && heardAboutMusic) getString(R.string.idle_nothing_playing) else ""
            )
        }
        syncScreenButtonsVisibility()
    }

    /** Mirrors [NowPlayingFaceState.titleFont]/artistFont for the View-based classic face. */
    private fun applyClassicFont() {
        val specialEliteTriggered = SpecialEliteKeywordPolicy.matches(
                classicTitleText, classicArtistText)
        val titleKey = if (specialEliteTriggered) {
            "love_letter"
        } else {
            WatchTypography.titleFontKey(wearTitleFontKey, wearFontKey) ?: wearFontKey
        }
        val artistKey = if (specialEliteTriggered) {
            "love_letter"
        } else {
            WatchTypography.artistFontKey(wearArtistFontKey, wearFontKey) ?: wearFontKey
        }

        // Flex needs a real variable-font instance per line (wght/slnt from that line's spec,
        // plus the axes owned by the selection that supplied Flex) rather than the generic
        // weight-matching styledClassicTypeface used for every other family.
        binding.textTitle.typeface = classicTrackTextTypeface(
                titleKey,
                titleTypography,
                if (wearTitleFontKey == WatchTypography.FLEX_FONT_KEY) {
                    titleFlexAxes
                } else {
                    flexAxes
                })
        binding.textArtist.typeface = classicTrackTextTypeface(
                artistKey,
                artistTypography,
                if (wearArtistFontKey == WatchTypography.FLEX_FONT_KEY) {
                    artistFlexAxes
                } else {
                    flexAxes
                },
                // Matejdro's artist line is the one place in the View face that is *not* designed
                // bold - the original set textStyle only on its title. See
                // FaceGeometry.Matejdro.ARTIST_DESIGNED_BOLD.
                designedBold = screenFace != FACE_MATEJDRO ||
                        FaceGeometry.Matejdro.ARTIST_DESIGNED_BOLD)
        applyQuickPanelFont()
    }

    private fun classicTrackTextTypeface(
            key: String,
            typography: WatchTypography.TextSpec,
            axes: WatchTypography.FlexAxes,
            designedBold: Boolean = true
    ): Typeface = if (WatchTypography.isFlexFont(key)) {
        flexTypeface(this, typography, axes)
    } else {
        styledClassicTypeface(watchFontTypeface(this, key), typography, designedBold)
    }

    /**
     * Extends the font choice to the quick-actions panel when "Use font everywhere" is on.
     *
     * The panel is a View overlay, not one of the Compose screens, so [LocalWatchUiFontFamily] never
     * reached it - which is why turning that switch on restyled the menu and the queue but left this
     * one surface on Google Sans. Track metadata must also inherit each element's weight,
     * slant and variable axes; a catalog-family lookup loses all of those.
     */
    /** Null means "leave the layout's own typeface", i.e. the switch is off. */
    private fun quickPanelTypeface(): android.graphics.Typeface? =
            if (SpecialEliteKeywordPolicy.matches(classicTitleText, classicArtistText)) {
                watchFontTypeface(this, "love_letter")
            } else if (faceBool(MiscPreferences.WEAR_FONT_ALL_SCREENS)) {
                watchUiTypeface(this, preferences)
            } else {
                null
            }

    private fun applyQuickPanelFont() {
        val typeface = quickPanelTypeface()
        // applyClassicFont has already resolved these with the same settings as the active
        // Compose face. Reuse the complete Typeface, including the Flex variation settings.
        val followTrack = faceBool(MiscPreferences.WEAR_FONT_ALL_SCREENS) ||
                SpecialEliteKeywordPolicy.matches(classicTitleText, classicArtistText)
        binding.quickActionPanelTitle.typeface = if (followTrack) binding.textTitle.typeface else typeface
        binding.quickActionPanelArtist.typeface = if (followTrack) binding.textArtist.typeface else typeface
        binding.quickActionPanelTitle.letterSpacing = if (followTrack) titleTypography.trackingEm else 0f
        binding.quickActionPanelArtist.letterSpacing = if (followTrack) artistTypography.trackingEm else 0f
        binding.quickActionUpNextLabel.typeface = typeface
        binding.quickActionUpNextTrack.typeface = if (followTrack) binding.textTitle.typeface else typeface
    }

    /**
     * [base] with the user's weight/slant applied, for the View-based classic face.
     *
     * The classic face has always drawn both lines bold, so the identity weight (400) must keep
     * producing exactly [Typeface.BOLD] - resolving it to a "normal" 400 face instead would visibly
     * lighten every existing install the moment these controls shipped. Any other weight is a
     * deliberate choice and uses the real numeric-weight API where the platform has it (API 28+),
     * falling back to the coarse bold/normal flags on older watches, which is the most those can
     * express.
     *
     * [designedBold] is what "identity" resolves *to*, because that is a property of the face and
     * not of this function: Matejdro designed a regular artist line against a bold title, the way
     * the original did, and hardcoding bold here would have silently overruled it. Every other
     * caller keeps the default, so Classic is untouched.
     */
    private fun styledClassicTypeface(
            base: Typeface,
            spec: WatchTypography.TextSpec,
            designedBold: Boolean = true
    ): Typeface {
        if (spec.weight == 400) {
            val style = when {
                designedBold && spec.italic -> Typeface.BOLD_ITALIC
                designedBold -> Typeface.BOLD
                spec.italic -> Typeface.ITALIC
                else -> Typeface.NORMAL
            }
            return Typeface.create(base, style)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return Typeface.create(base, spec.weight, spec.italic)
        }
        val style = when {
            spec.weight >= 600 && spec.italic -> Typeface.BOLD_ITALIC
            spec.weight >= 600 -> Typeface.BOLD
            spec.italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        return Typeface.create(base, style)
    }

    /**
     * [styledClassicTypeface] for the clock, differing in exactly one place: weight 400 resolves to
     * NORMAL, not BOLD.
     *
     * Both follow the project's "a default value means keep what this element was designed as"
     * rule - the classic title and artist are drawn bold by design, the clock is not, so the same
     * identity weight has to land on a different style for each.
     */
    private fun styledClockTypeface(
            base: Typeface,
            spec: WatchTypography.TextSpec
    ): Typeface {
        if (spec.weight == 400) {
            return Typeface.create(base, if (spec.italic) Typeface.ITALIC else Typeface.NORMAL)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return Typeface.create(base, spec.weight, spec.italic)
        }
        val style = when {
            spec.weight >= 600 && spec.italic -> Typeface.BOLD_ITALIC
            spec.weight >= 600 -> Typeface.BOLD
            spec.italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        return Typeface.create(base, style)
    }

    /**
     * Applies the independently configurable elapsed/total readout in the View-based Classic
     * face. The identity choice keeps this layout's original family exactly; every picked family
     * (including Flex) receives the same weight, slant, size, opacity and tracking deltas as the
     * Compose faces and the phone preview.
     */
    private fun applyClassicTrackTimeTypography() {
        val selectedKey = WatchTypography.trackTimeFontKey(wearTrackTimeFontKey)
        binding.textPlaybackTime.typeface = when {
            selectedKey == null && trackTimeTypography.isIdentity -> classicTrackTimeTypeface
            WatchTypography.isFlexFont(selectedKey) ->
                flexTypeface(this, trackTimeTypography, trackTimeFlexAxes)
            else -> {
                val base = if (selectedKey == null) {
                    classicTrackTimeTypeface
                } else {
                    watchFontTypeface(this, selectedKey)
                }
                styledClockTypeface(base, trackTimeTypography)
            }
        }
        binding.textPlaybackTime.setTextSize(
                TypedValue.COMPLEX_UNIT_SP,
                trackTimeTypography.scaled(CLASSIC_TRACK_TIME_SP))
        binding.textPlaybackTime.letterSpacing = trackTimeTypography.trackingEm
        binding.textPlaybackTime.alpha = trackTimeTypography.alpha
    }

    /**
     * Applies the size/opacity/tracking half of the typography preferences to the classic face.
     * Weight and slant travel with the typeface instead ([applyClassicFont]), which also has to run
     * on every track change when the selected typography changes.
     *
     * Opacity goes on the View's own alpha rather than into the text colour: the artist line's
     * colour is recomputed from the album palette on every metadata update
     * ([resolvedArtistTextColor]), so baking alpha into it would be overwritten on the next track.
     */
    private fun applyClassicTypography() {
        // Matejdro hands the same cascade a much wider range because its bands are the screen
        // rather than a line of text - see applyClassicBandGeometry. The *mode* is untouched: how
        // a title that will not fit behaves stays the user's setting on this face as on every
        // other, and only the size range the composition allows differs.
        val bandFace = screenFace == FACE_MATEJDRO
        val titleMax = if (bandFace) MATEJDRO_TEXT_MAX_SP else CLASSIC_TITLE_MAX_SP
        val titleMin = if (bandFace) MATEJDRO_TEXT_MIN_SP else CLASSIC_TITLE_MIN_SP
        val artistMax = if (bandFace) MATEJDRO_TEXT_MAX_SP else CLASSIC_ARTIST_MAX_SP
        val artistMin = if (bandFace) MATEJDRO_TEXT_MIN_SP else CLASSIC_ARTIST_MIN_SP
        binding.textTitle.enableSmartWordSizing(
                maxSizeSp = titleTypography.scaled(titleMax),
                minSizeSp = titleTypography.scaled(titleMin))
        binding.textArtist.enableSmartWordSizing(
                maxSizeSp = artistTypography.scaled(artistMax),
                minSizeSp = artistTypography.scaled(artistMin))
        binding.textTitle.letterSpacing = titleTypography.trackingEm
        binding.textArtist.letterSpacing = artistTypography.trackingEm
        binding.textTitle.alpha = titleTypography.alpha
        binding.textArtist.alpha = artistTypography.alpha
        // Another letter case is written at once, unless a new song is on its way in with it.
        if (binding.textTitle !in classicSlideArrivals && binding.textTitle.text?.toString() != classicTitleShown)
            binding.textTitle.text = classicTitleShown
        if (binding.textArtist !in classicSlideArrivals && binding.textArtist.text?.toString() != classicArtistShown)
            binding.textArtist.text = classicArtistShown
        applyClassicFont()
        applyClassicTrackTimeTypography()
        applyClassicSourceIcon()
    }

    /**
     * Shows/hides the idle ("nothing playing") group and runs its equalizer animation only
     * while it is actually on screen and the display is interactive - ambient stops it (see
     * ambientCallback), both to respect the low-power mode and because AVDs don't animate
     * there anyway.
     */
    private fun setIdleStateVisible(visible: Boolean) {
        binding.idleStateGroup.visibility = if (visible) View.VISIBLE else View.GONE
        // Stays up on the idle screen now, because it carries the shading pass as well as the
        // authored backdrop - and the idle group can sit over the last cover, which is what that
        // pass keeps legible. applyPlayerBackground drops every other kind of layer while this is
        // showing, so the deliberate "no authored backdrop on idle" behaviour is unchanged.
        binding.playerBackground.visibility = if (
            ambientObserver.isAmbient || screenFace in composeFaces
        ) View.GONE else View.VISIBLE
        applyPlayerBackground()
        if (visible) {
            applyIdleScreenConfiguration()
            maybeAutoOpenIdleDestination()
        }
        // The resume button replaced the equalizer glyph as the idle screen's focus, so the AVD
        // only runs if something has explicitly put the glyph back on screen - animating a GONE
        // view would be pure battery cost with nothing to show for it.
        val animation = binding.idleStateIcon.drawable as? Animatable ?: return
        if (visible && !ambientObserver.isAmbient &&
                binding.idleStateIcon.visibility == View.VISIBLE) {
            if (!animation.isRunning) animation.start()
        } else {
            animation.stop()
        }
    }

    /**
     * Whether this activity instance has already honoured [MiscPreferences.WEAR_IDLE_AUTO_OPEN].
     *
     * Consumed once per instance on purpose: the destination it opens (menu, shortcuts, queue)
     * comes back to an idle screen when dismissed, so re-firing on every idle state would trap the
     * user in a screen they just backed out of.
     */
    private var idleAutoOpenConsumed = false

    /**
     * Decides what the idle ("nothing playing") state looks like.
     *
     * On a Compose face the face draws it: those layouts already degrade to no-artwork - Carousel
     * to an accent card, the curated set to their own backdrops - and the status line reads
     * "playback stopped" through the shared artistOrStatus helper. Showing a separate black screen
     * over them meant selecting a face had no effect at all whenever music was not playing.
     *
     * Classic keeps the dedicated group, because Classic's own idle presentation *is* that group.
     */
    private fun applyIdleScreenConfiguration() {
        val composeFace = screenFace in composeFaces
        binding.idleStateGroup.visibility =
                if (composeFace) View.GONE else View.VISIBLE
        binding.idleStateHint.setText(R.string.idle_hint)
    }

    /** Runs the configured idle destination through the same events the button and menu use. */
    private fun runIdleScreenAction(action: IdleScreenAction) {
        when (action) {
            IdleScreenAction.RESUME -> viewModel.togglePlayPause()
            IdleScreenAction.SHORTCUTS -> viewModel.openStreamingShortcutsMenu.call()
            IdleScreenAction.MENU -> viewModel.openActionsMenu.call()
            IdleScreenAction.SEARCH -> viewModel.openVoiceSearch.call()
            IdleScreenAction.QUEUE -> viewModel.openPlaybackQueueScreen.call()
            IdleScreenAction.NONE -> Unit
        }
    }

    /**
     * Opens the user's chosen "nothing playing" destination straight away, so the app can be a
     * launcher rather than a dead end for people who always start from the same place. Skipped in
     * ambient: the screen the user is looking at then is a glance, not an interaction.
     */
    private fun maybeAutoOpenIdleDestination() {
        if (idleAutoOpenConsumed || ambientObserver.isAmbient) {
            return
        }
        val destination = IdleScreenAction.forAutoOpen(
                Preferences.getString(preferences, MiscPreferences.WEAR_IDLE_AUTO_OPEN))
        if (destination == IdleScreenAction.NONE) {
            return
        }
        idleAutoOpenConsumed = true
        runIdleScreenAction(destination)
    }

    /** The app label to fall back to in the recents/app-switcher card when nothing is playing. */
    private val defaultRecentsLabel: String by lazy {
        applicationInfo.loadLabel(packageManager).toString()
    }
    private var currentRecentsLabel: String? = null

    /**
     * Sets the task label shown for this app in the Wear OS recents (app-switcher) card to the
     * current track, so the switcher shows the song name instead of just "Svartifoss". A null/blank
     * [trackTitle] restores the app name. This is the actual lever for that surface's text - the
     * media-session metadata drives the system media control chip, not the launcher's recents card.
     */
    private fun updateRecentsLabel(trackTitle: String?) {
        val label = trackTitle?.takeIf { it.isNotBlank() } ?: defaultRecentsLabel
        if (label == currentRecentsLabel) return
        currentRecentsLabel = label
        val description = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityManager.TaskDescription.Builder().setLabel(label).build()
        } else {
            // TaskDescription.Builder only exists since API 33 - the old >= P guard crashed
            // Wear OS 3 (API 30) watches with NoClassDefFoundError on every track change.
            @Suppress("DEPRECATION")
            ActivityManager.TaskDescription(label)
        }
        setTaskDescription(description)
    }

    /** Icons sent by key land after the state that names them; an open panel has to be redrawn,
     *  since nothing about the state changes when they do. */
    private val likeObserver = Observer<LikeLook> { look ->
        like = look
        if (!isQuickActionsPanelShowing()) return@Observer
        // Resolves the slots again, since the heart leaves the panel when it cannot do anything.
        configureQuickPanelButtons()
        if (quickPanelExtraActions.any { it.key == StandardActions.ACTION_LIKE }) {
            renderQuickPanelExtraActions()
            if (quickPanelBlocks != null) applyQuickPanelLayout()
        }
    }

    private val actionIconsObserver = Observer<Map<String, ByteArray>> {
        if (isQuickActionsPanelShowing()) {
            configureQuickPanelButtons()
        }
    }

    private val sourceIconObserver = Observer<Bitmap?> { bitmap ->
        latestSourceIcon = bitmap
        updateFaceState { it.copy(sourceIcon = bitmap?.asImageBitmap()) }
        applyClassicSourceIcon()
    }

    /** Draws the source icon inline with the Classic face's artist line. A real sibling
     *  [ImageView] in the centred row (see activity_main.xml), not a compound drawable on the
     *  TextView - a start-compound drawable on a match_parent centred TextView anchors to the
     *  view's own edge rather than next to the (shorter, centred) text, which is what put it far
     *  from the artist name. Cleared in ambient for the same reason the Compose glyph
     *  ([SourceIconGlyph]) is skipped there: the AOD contract is outline-only, with no filled
     *  artwork - [inAmbient] is the reliable signal for that. */
    private fun applyClassicSourceIcon() {
        val iconView = binding.sourceIconClassic
        val icon = latestSourceIcon
        val artistVisible = binding.textArtist.visibility == View.VISIBLE &&
                classicArtistText.isNotBlank()
        if (!shouldShowClassicSourceIcon(
                        hasSourceIcon = icon != null,
                        artistVisible = artistVisible,
                        ambient = inAmbient)) {
            iconView.visibility = View.GONE
            iconView.setImageDrawable(null)
            return
        }

        // The predicate above has established this, but keep the nullability explicit to make the
        // bitmap hand-off below safe if its implementation changes independently later.
        val sourceIcon = icon ?: return

        // A square box sized off the artist line's own text size, with FIT_CENTER below keeping
        // the icon's own aspect ratio inside it - forcing non-square source art into a square
        // stretched it, which made the glyph look skewed next to the artist name.
        // The box already tracks the artist line's size; the icon's own scale multiplies that, so
        // resizing the icon stays independent of resizing the text next to it.
        val box = (binding.textArtist.textSize *
                FaceGeometry.Classic.SOURCE_ICON_SIZE_ARTIST_FACTOR * sourceIconTypography.scale)
                .toInt().coerceAtLeast(1)
        val params = iconView.layoutParams as LinearLayout.LayoutParams
        params.width = box
        params.height = box
        params.marginEnd = (binding.textArtist.textSize *
                FaceGeometry.Classic.SOURCE_ICON_END_MARGIN_ARTIST_FACTOR).toInt()
        iconView.layoutParams = params

        iconView.alpha = sourceIconTypography.alpha
        iconView.scaleType = ImageView.ScaleType.FIT_CENTER
        iconView.setImageBitmap(sourceIcon)
        // A notification small icon is a flat white template, so it has to be tinted to the
        // artist line's own colour or it reads as a foreign white blob next to accent-coloured
        // text. Launcher artwork is full-colour and must stay untinted.
        tintClassicSourceIcon()
        iconView.visibility = View.VISIBLE
    }

    private fun tintClassicSourceIcon() {
        binding.sourceIconClassic.imageTintList = if (latestSourceIconTemplate) {
            ColorStateList.valueOf(binding.textArtist.currentTextColor)
        } else {
            null
        }
    }

    /**
     * The two pictures the phone sends, before either becomes the backdrop.
     *
     * Kept apart from [latestAlbumArt], which holds whichever of them is actually *on screen*:
     * every consumer downstream of it - the artwork View, the blur, the palette, the ambient
     * treatment, the clock's dynamic sampling - is asking about the picture behind the content, and
     * on the Artist face that is the performer, not the sleeve. Substituting once, here, is what
     * lets all of them keep reading one field and stay right.
     */
    /** Which of the two the face has asked for - see [AlbumArtSource]. */
    private var albumArtSource = AlbumArtSource.DEFAULT

    private var phoneAlbumArt: Bitmap? = null
    private var phoneBackdropArt: Bitmap? = null

    /**
     * The lateral travel published with the artwork - see [NowPlayingFaceState.coverShiftFraction].
     *
     * Held as a field rather than recomputed where the face state is built because that happens
     * again after Palette has finished, by which time the press that set the direction may have
     * aged out of its window.
     */
    private var currentCoverShiftFraction = 0f

    /** The motion a cover delivered right now travels with - see [AlbumArtMotion]. */
    private fun resolveCoverMotion(): CoverMotion = AlbumArtMotion.resolve(
            fadeEnabled = albumArtFadeEnabled,
            direction = AlbumArtMotion.directionFor(
                    lastSkipWasBackward = viewModel.lastSkipWasBackward,
                    msSinceSkip = SystemClock.elapsedRealtime() - viewModel.lastSkipRealtimeMs))

    /**
     * Which picture belongs behind the current face.
     *
     * Driven by [MiscPreferences.WEAR_ALBUM_ART_SOURCE], not by the face: the source is an
     * ordinary face-scoped setting, so any face can wear the performer's picture and the Artist
     * face can be put back on the sleeve - and whichever is chosen, the treatment still applies.
     *
     * It falls back to the cover whenever the phone found no picture, deliberately without
     * distinguishing "no picture for this artist" from "the lookup is switched off" from "the
     * folder you picked is empty": all of them mean the same thing to the screen and none is worth
     * reporting on a watch.
     *
     * The test is [AlbumArtSource.usesBackdropAsset] and **not** `needsLookup`. The two agreed
     * while every non-local source was a network lookup, which made the wrong one look correct;
     * a source that resolves a file on the phone still sends its picture through the very same
     * asset, and asking about lookups discarded it on arrival.
     */
    private fun resolveBackdropArtwork(): Bitmap? =
            albumArtSource.effectiveArtwork(phoneAlbumArt, phoneBackdropArt)

    private val albumArtObserver = Observer<Bitmap?> { bitmap ->
        phoneAlbumArt = bitmap
        applyBackdropArtwork(resolveBackdropArtwork())
    }

    /** The looked-up picture resolves later than the state that announced the track (it is a
     *  network lookup on the phone), so it arrives as its own update rather than with the cover. */
    private val backdropArtObserver = Observer<Bitmap?> { bitmap ->
        phoneBackdropArt = bitmap
        applyBackdropArtwork(resolveBackdropArtwork())
    }

    /**
     * Puts [bitmap] behind the player, as the interactive screen or as the always-on one.
     *
     * [ambient] is a parameter rather than a read of [AmbientLifecycleObserver.isAmbient] because
     * that flag **can still report true inside `onExitAmbient`** - the same trap
     * [applyScreenFaceNow] exists to sidestep, documented on it. This function is called from there,
     * so taking the flag at face value made a wake-up re-apply the *ambient* artwork treatment on
     * top of the interactive one that had just been restored: the AOD art treatment defaults to
     * blur, so the cover came back from the always-on screen blurred and stayed that way until
     * something else re-rendered it.
     */
    private fun applyBackdropArtwork(
            bitmap: Bitmap?,
            ambient: Boolean = ambientObserver.isAmbient
    ) {
        val previous = latestAlbumArt
        if (previous !== bitmap) {
            // A hidden, ambient or artless face might never request a replacement. Drop both
            // treatments now. The outgoing animation can still reference the old bitmaps.
            cachedCoverSource = null
            cachedPreparedArt = null
            cachedFilteredArt = null
            cachedFaceArtSource = null
            cachedFaceArt = null
            cachedAmbientSource = null
            cachedAmbientArt = null
        }
        latestAlbumArt = bitmap
        // Play/pause re-syncs re-deliver the same art as a fresh Bitmap instance - compare
        // pixels so those don't re-trigger the transition (the art used to blink on every
        // pause even though nothing visually changed).
        val samePixels = previous != null && bitmap != null &&
                (previous === bitmap || previous.sameAs(bitmap))
        // Two different animations, because they are two different situations: replacing a cover
        // cross-fades between them, while the first cover of the session has nothing to cross-fade
        // *from* and has to arrive out of the backdrop instead. See artworkTransition.
        val transition = artworkTransition(
                fadeEnabled = albumArtFadeEnabled,
                ambient = ambient,
                hasArtwork = bitmap != null,
                hadArtwork = previous != null,
                samePixels = samePixels)
        // Resolved here, once, and carried to both renderers - the ImageView below and, through
        // face state, every Compose face. The direction belongs to the press that produced *this*
        // cover: a palette callback republishes the face state a moment later, and asking again
        // then would read a press that has since expired, so the same cover would be described as
        // travelling one way while it was drawn travelling the other.
        val motion = when (transition) {
            ArtworkTransition.IMMEDIATE -> CoverMotion.NONE
            // Nothing was skipped past to get here, so nothing should drift: the session's first
            // cover arrives out of the backdrop rather than from a side.
            ArtworkTransition.REVEAL -> resolveCoverMotion().settleOnly()
            ArtworkTransition.CROSSFADE -> resolveCoverMotion()
        }
        currentCoverShiftFraction = motion.enterShiftFraction
        when (transition) {
            ArtworkTransition.REVEAL -> revealFirstAlbumArt(bitmap!!, motion)
            ArtworkTransition.CROSSFADE -> revealNextAlbumArt(bitmap, motion)
            ArtworkTransition.IMMEDIATE -> {
                // A reveal interrupted by the wrist dropping would otherwise freeze part-way and
                // hand the always-on screen a half-transparent cover.
                cancelArtworkReveal()
                if (ambient) {
                    applyAmbientAlbumArt()
                } else {
                    applyMainAlbumArtDisplay(bitmap, forceBlur = blurAlbumArtBackground)
                }
            }
        }
        applyBlurredAlbumArt(bitmap)
        // Faces that draw the art themselves (vinyl disc) read it from the face state. The art is
        // published together with its resolved accent inside updateDynamicAccentFromArt so the two
        // land atomically - see A4 in the blur/color coherence work.
        updateDynamicAccentFromArt(bitmap)
        // The dynamic clock colour is derived from the region under the clock, so a new cover can
        // flip it; album mode also follows the accent, refreshed just above. Cheap enough to run
        // unconditionally rather than branch on the mode.
        applyClockAppearance()
    }

    private fun updateDynamicAccentFromArt(art: Bitmap?) {
        if (!wearDynamicAccentEnabled) {
            paletteGeneration++
            lastPaletteArt = null
            rawMaterialSeed = null
            rawBackdrop = null
            rawHighlight = null
            applyAccentColor(
                    defaultSeekBarColor,
                    albumToneFallback(defaultSeekBarColor, .42f),
                    albumToneFallback(defaultSeekBarColor, .68f),
                    art = art,
                    publishArt = true
            )
            return
        }
        if (art == null) {
            paletteGeneration++
            lastPaletteArt = null
            rawMaterialSeed = null
            rawBackdrop = null
            rawHighlight = null
            applyAccentColor(
                    defaultSeekBarColor,
                    albumToneFallback(defaultSeekBarColor, .42f),
                    albumToneFallback(defaultSeekBarColor, .68f),
                    art = null,
                    publishArt = true
            )
            return
        }
        // A seed is only extracted when a Material You treatment reads it, so switching to one
        // while the same cover plays has to extract again rather than reuse the earlier answer.
        val needSeed = PanelAppearanceResolver.materialSeedNeeded(preferences, appearanceContext)
        if (art === lastPaletteArt && albumAccentSource == lastPaletteAccentSource &&
                (!needSeed || rawMaterialSeed != null)) {
            return
        }
        lastPaletteArt = art
        lastPaletteAccentSource = albumAccentSource

        val generation = ++paletteGeneration
        // Palette swatches are quantized pixels from the cover; the shared extraction trusts the
        // vibrant swatch only when it covers a meaningful share of the artwork, so a tiny
        // high-contrast detail does not turn a mostly-blue cover's UI red while the blurred
        // background stays blue - see AlbumPaletteExtraction.
        AlbumPaletteExtraction.extractAsync(
                art, albumAccentSource, needSeed, defaultSeekBarColor) { triad ->
            if (generation != paletteGeneration || art !== lastPaletteArt) {
                return@extractAsync
            }
            // Published for the dedicated Volume and Progress screens, which are separate
            // Activities and used to re-extract this same cover from scratch - so opening one
            // showed the fallback accent for a moment before snapping to the album's colour. The
            // two extractions agree exactly (down to the fallback), so handing this one over is
            // not an approximation of theirs, it is the same answer computed once.
            AlbumPaletteCache.put(art, albumAccentSource, triad)
            publishedPaletteGeneration = generation
            rawMaterialSeed = triad.materialSeed
            rawBackdrop = triad.backdrop
            rawHighlight = triad.highlight
            applyAccentColor(
                    triad.primary, triad.secondary, triad.tertiary, art = art, publishArt = true)
        }
    }

    /** Both of these moved to [PanelAppearanceResolver] when the dedicated volume/progress screens needed
     *  them: those are separate Activities and could not call a private method here. */
    private fun albumToneFallback(color: Int, lightness: Float): Int =
            PanelAppearanceResolver.albumToneFallback(color, lightness)

    private fun parseHexColorOrNull(hex: String): Int? = PanelAppearanceResolver.parseHexColorOrNull(hex)

    private data class SurfacePalette(
            val primary: Int,
            val secondary: Int,
            val tertiary: Int,
            val treatment: SurfaceColorTreatment
    )

    private fun resolvedGlobalColorTreatment(): SurfaceColorTreatment =
            SurfaceColorTreatment.fromPreference(
                    colorTreatment,
                    default = SurfaceColorTreatment.EXPRESSIVE)

    /** Resolves an individual surface against the global watch policy. A component's saved Normal
     * color wins only when that component explicitly selected Normal; Follow uses the global
     * Normal color, so an old hidden custom value cannot unexpectedly leak back into the UI. */
    private fun resolveSurfacePalette(
            mode: String,
            customColor: String,
            legacyDesaturated: Boolean,
            rawPrimary: Int,
            rawSecondary: Int,
            rawTertiary: Int,
            /** The element's own Tone; the watch-wide one unless it has been overridden. */
            modifier: ColorModifier = colorModifier
    ): SurfacePalette {
        val selected = SurfaceColorTreatment.fromPreference(mode, legacyDesaturated)
        val treatment = selected.resolveAgainst(resolvedGlobalColorTreatment())
        val fixed = (if (selected == SurfaceColorTreatment.FOLLOW) null
                else parseHexColorOrNull(customColor))
                ?: parseHexColorOrNull(normalColor)
                ?: defaultSeekBarColor
        val triad = SurfacePaletteResolver.derive(
                treatment, modifier, rawPrimary, rawSecondary, rawTertiary, fixed,
                colorHueShift, normalColorMulti, rawMaterialSeed, rawBackdrop, rawHighlight)
        return SurfacePalette(
                triad.primary,
                triad.secondary,
                triad.tertiary,
                // FOLLOW can only survive resolveAgainst when the global is FOLLOW too; report the
                // treatment the resolver actually applied so downstream `== NORMAL` checks (which
                // gate palette extraction and the Material surface softening) stay correct.
                if (treatment == SurfaceColorTreatment.FOLLOW) SurfaceColorTreatment.EXPRESSIVE
                else treatment)
    }

    /**
     * The artist line's colour, after the shared lightness floor and - when the user asked for it -
     * the adaptive correction against the artwork actually behind the line.
     *
     * The adaptation runs *last*, on whatever the colour treatment produced, so it composes with
     * every treatment and with a hand-picked custom colour rather than replacing any of them.
     */
    private fun resolvedArtistTextColor(): Int {
        val base = PaletteTransforms.wordsAccent(
                artistAccentColor.takeIf { it != 0 } ?: defaultSeekBarColor,
                picked = SurfaceColorTreatment.fromPreference(artistColorMode).isPicked,
                adapts = artistAdaptiveContrast)
        if (!artistAdaptiveContrast) return base
        artistBackdropSpec.ground(currentAccentColor.takeIf { it != 0 })
                ?.let { return AdaptiveTextContrast.adapt(base, it, Legibility.TEXT) }
        // A face that paints its own ground under the line (Split's panel, the bubbles of Chat) is not
        // measured on the shared backdrop: the cover that band reads is hidden behind it there.
        if (screenFace in BackgroundLayerStack.SELF_BACKDROP_FACES || screenFace == "chat") return base
        return when (screenFace) {
            !in composeFaces ->
                CoverInk.letters(CoverInk.startOf(base, sampleBackdropBand(TextAreas.artist(screenFace)),
                        CoverInk.Size.SMALL), playerGround().band(classicArea(binding.textArtist)),
                        CoverInk.Size.SMALL).ink
            // The line settles its own colour, where it lies.
            in CoverInk.LAYOUTS ->
                CoverInk.startOf(base, sampleBackdropBand(TextAreas.artist(screenFace)), CoverInk.Size.SMALL)
            else -> sampleBackdropBand(TextAreas.artist(screenFace))
                    ?.let { AdaptiveTextContrast.adapt(base, it, Legibility.TEXT) } ?: base
        }
    }

    /**
     * The user's chosen title colour, or null to leave every face its own.
     *
     * Null is the untouched default: "face" mode resolves no palette at all (see applyAccentColor),
     * so nothing here has to know what any individual face draws - each keeps its own literal, and
     * its own alpha, through FaceChrome's titleTextColor.
     */
    private fun resolvedTitleTextColor(): Int? {
        val base = titleAccentColor.takeIf { it != 0 } ?: return null
        val lifted = PaletteTransforms.wordsAccent(
                base,
                picked = SurfaceColorTreatment.fromPreference(titleColorMode).isPicked,
                adapts = titleAdaptiveContrast)
        if (!titleAdaptiveContrast) return lifted
        titleBackdropSpec.ground(currentAccentColor.takeIf { it != 0 })
                ?.let { return AdaptiveTextContrast.adapt(lifted, it, Legibility.GLYPH) }
        if (screenFace in BackgroundLayerStack.SELF_BACKDROP_FACES || screenFace == "chat") return lifted
        return when (screenFace) {
            !in composeFaces -> CoverInk.letters(lifted, playerGround().band(classicArea(binding.textTitle))).ink
            in CoverInk.LAYOUTS ->
                CoverInk.startOf(lifted, sampleBackdropBand(TextAreas.title(screenFace)), CoverInk.Size.LARGE)
            // Large text: WCAG asks 3:1 of a title set this size, where the artist needs 4.5:1.
            else -> sampleBackdropBand(TextAreas.title(screenFace))
                    ?.let { AdaptiveTextContrast.adapt(lifted, it, Legibility.GLYPH) } ?: lifted
        }
    }

    private fun applyAccentColor(
            color: Int,
            secondaryColor: Int? = null,
            tertiaryColor: Int? = null,
            art: Bitmap? = null,
            publishArt: Boolean = false
    ) {
        val animate = publishArt && art != null && faceState.value.albumArt != null &&
                wearDynamicAccentEnabled && !ambientObserver.isAmbient &&
                (binding.expressiveFace.isShown || binding.classicTextBlock.isShown) &&
                lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) &&
                Preferences.getBoolean(preferences, MiscPreferences.WEAR_ALBUM_COLOR_FADE)
        val from = if (animate) changingColors.value ?: resolvedFaceColors() else null
        stopColorTransition()
        rawAccentColor = color
        secondaryColor?.let { rawSecondaryAccentColor = it }
        tertiaryColor?.let { rawTertiaryAccentColor = it }
        val sourceSecondary = rawSecondaryAccentColor.takeIf { it != 0 }
                ?: albumToneFallback(color, .42f)
        val sourceTertiary = rawTertiaryAccentColor.takeIf { it != 0 }
                ?: albumToneFallback(color, .68f)
        // Routed through the shared resolver rather than a local `when` over the raw preference
        // string: that older form treated every unrecognised value as Expressive, so each harmony
        // treatment added later would have silently rendered as the plain album accent here while
        // the per-surface palettes below applied it correctly.
        val globalTriad = SurfacePaletteResolver.derive(
                resolvedGlobalColorTreatment(),
                colorModifier,
                color,
                sourceSecondary,
                sourceTertiary,
                parseHexColorOrNull(normalColor) ?: defaultSeekBarColor,
                colorHueShift,
                normalColorMulti,
                rawMaterialSeed,
                rawBackdrop,
                rawHighlight)
        currentAccentColor = globalTriad.primary
        currentSecondaryAccentColor = globalTriad.secondary
        currentTertiaryAccentColor = globalTriad.tertiary
        lesson.updateAccent()
        // "face" means the title keeps whatever colour each face designed, so there is nothing to
        // derive - the state's titleColor stays null and every face falls back to its own.
        val titlePalette = if (titleColorMode == MiscPreferences.TITLE_COLOR_FACE_DEFAULT) {
            null
        } else {
            resolveSurfacePalette(
                    titleColorMode, titleCustomColor, legacyDesaturated = false,
                    color, sourceSecondary, sourceTertiary, titleColorModifier)
        }
        val artistPalette = resolveSurfacePalette(
                artistColorMode, artistCustomColor, artistLegacyDesaturated,
                color, sourceSecondary, sourceTertiary, artistColorModifier)
        // The clock follows the watch-wide *treatment* but may carry a Tone of its own, so it is
        // resolved here rather than reading currentAccentColor - see clockAlbumAccentColor.
        clockAlbumAccentColor = if (clockColorModifier == colorModifier) {
            globalTriad.primary
        } else {
            resolveSurfacePalette(
                    "follow", "", legacyDesaturated = false,
                    color, sourceSecondary, sourceTertiary, clockColorModifier).primary
        }
        val progressPalette = resolveSurfacePalette(
                progressColorMode, progressCustomColor, progressLegacyDesaturated,
                color, sourceSecondary, sourceTertiary)
        val volumePalette = resolveSurfacePalette(
                volumeColorMode, volumeCustomColor, legacyDesaturated = false,
                color, sourceSecondary, sourceTertiary)
        val quickPalette = resolveSurfacePalette(
                quickPanelColorMode, quickPanelCustomColor, legacyDesaturated = false,
                color, sourceSecondary, sourceTertiary)
        titleAccentColor = titlePalette?.primary ?: 0
        artistAccentColor = artistPalette.primary
        progressAccentColor = progressPalette.primary
        progressPicked = progressPalette.treatment.isPicked
        progressSecondaryAccentColor = progressPalette.secondary
        progressTertiaryAccentColor = progressPalette.tertiary
        volumeAccentColor = volumePalette.primary
        volumeSecondaryAccentColor = volumePalette.secondary
        volumeTertiaryAccentColor = volumePalette.tertiary
        quickPanelAccentColor = quickPalette.primary
        quickPanelSecondaryAccentColor = quickPalette.secondary
        quickPanelTertiaryAccentColor = quickPalette.tertiary

        binding.seekBar.setPaletteColors(
                progressAccentColor, progressSecondaryAccentColor, progressTertiaryAccentColor)
        binding.seekOverlayMeter.accentColor = progressAccentColor
        binding.volumeBar.progressColor = volumeAccentColor
        binding.volumeBar.secondaryColor = volumeSecondaryAccentColor
        binding.volumeBar.tertiaryColor = volumeTertiaryAccentColor
        binding.fourWayTouch.setTapFeedbackColor(currentAccentColor)
        composeTapPulse.accentColor = currentAccentColor
        // This is the three-bar indicator shown while the app waits for its first music state.
        // It is a separate View from the idle equalizer and otherwise kept its XML sage tint
        // throughout startup, even after the phone custom accent had reached the watch.
        binding.loadingIndicator.setBarsColor(currentAccentColor)
        // The animated idle equalizer has an XML sage tint for its very first frame. Once the
        // player palette is resolved it must follow it too; otherwise it is the lone green mark
        // on a phone-custom-colour idle screen.
        binding.idleStateIcon.imageTintList = ColorStateList.valueOf(currentAccentColor)
        tintNotices()
        // Artist name uses the same dark-theme-adapted (lightened) accent as the queue's now-playing row.
        binding.textArtist.setTextColor(resolvedArtistTextColor())
        // The title too, for the View faces (Classic, Matejdro). Its colour used to be applied
        // only on leaving ambient, so a title colour chosen on the phone - or one derived from the
        // album - did nothing on these two faces until the watch had dozed and woken again, while
        // every Compose face picked it up here through `titleColor`. White is the face's own.
        // In ambient the block below re-applies the always-on tint over this.
        binding.textTitle.setTextColor(resolvedTitleTextColor() ?: classicInk)
        // The "album" shadow colour is accent-derived, so it is recomputed here rather than beside
        // the preference read - the same rule the clock's appearance follows further down.
        applyClassicTextShadows()

        if (screenButtonsBgStyle in setOf(
                        "solid_album", "solid_exp_album",
                        "outline", "outline_exp", "outline_exp_album",
                        "icon_exp", "glow_album", "glow_exp",
                        "translucent_album", "translucent_album_exp") ||
                miniButtonGlass() != null) {
            styleScreenButtons()
        }

        if (isQuickActionsPanelShowing()) {
            binding.quickActionUpNext.background = upNextPillBackground()
            renderQuickPanelExtraActions()
            updateQuickActionButtonStates()
            // Rebinding is cheap and repaints every block, favourites rows included.
            if (quickPanelBlocks != null) applyQuickPanelLayout()
        }

        updateFaceState {
            val materialSurfaceSoftened = colorTreatment == "desaturated"
            val base = it.copy(
                    accentColor = currentAccentColor,
                    materialSurfaceColor = if (materialSurfaceSoftened) {
                        currentAccentColor
                    } else {
                        currentAccentColor
                    },
                    materialSurfaceSoftened = materialSurfaceSoftened,
                    secondaryAccentColor = resolvedSecondaryAccent(),
                    tertiaryAccentColor = resolvedTertiaryAccent(),
                    // Album/desaturated/custom shading tones follow the current accent.
                    backdropShadingColor = resolvedShadingColor(),
                    // ...and so does every layer of the stack, which is where those tones and
                    // the accent floor's colour actually reach a Compose face. Only the legacy
                    // single-slot tint above was refreshed here, so `applyPlayerBackground` below
                    // repainted Classic with the new album's colours while the nineteen faces that
                    // read `backgroundLayers` off this state kept the previous track's - the floor
                    // being the one layer big and bright enough for anybody to notice. The stack's
                    // *structure* does not change with a track, so this re-resolves the colours
                    // rather than re-reading the preference.
                    backgroundLayers = resolvedBackgroundLayers(),
                    progressColor = binding.seekBar.progressColor,
                    progressColorChosen = progressColorMode != MiscPreferences.WEAR_PROGRESS_COLOR_MODE.defaultValue,
                    progressPicked = progressPicked,
                    accentPicked = resolvedGlobalColorTreatment().isPicked,
                    artistColor = binding.textArtist.currentTextColor,
                    artistColorChosen = artistColorMode != ARTIST_COLOR_FOLLOW,
                    song = it.song?.copy(artistColor = resolvedArtistTextColor()),
                    titleColor = resolvedTitleTextColor(),
                    titleShadow = composeShadow(titleShadowSpec),
                    artistShadow = composeShadow(artistShadowSpec),
                    titleOutline = composeOutline(titleOutlineSpec),
                    artistOutline = composeOutline(artistOutlineSpec),
                    titleBackdrop = composeBackdrop(titleBackdropSpec),
                    artistBackdrop = composeBackdrop(artistBackdropSpec),
                    // The awake Up Next pill's colours follow the accent, so refresh them here too.
                    upNextPillFill = upNextPillFillColor(),
                    upNextPillTextColor = awakeUpNextPillTint(),
                    upNextPillSkin = awakeUpNextPillSkin(),
                    upNextPillColors = quickPanelSkinColors(),
                    // Track changes can land mid-ambient - keep the AOD's album-mode tint
                    // following the new art's accent.
                    ambientTint = resolvedAodTint()
            )
            // Publish the cover and its accent in the same state update so faces that draw the
            // art themselves never render a new cover with the previous track's tint for a frame.
            // Frosted here as well as in applyMainAlbumArtDisplay: Compose faces draw the artwork
            // themselves from face state, so publishing the raw bitmap would leave Classic frosted
            // and every Compose face sharp. Palette extraction upstream still reads the *raw*
            // cover - frosting the rim must not shift the accent the whole screen is tinted with.
            // Both call sites share one cache, keyed on bitmap identity.
            if (publishArt) {
                base.copy(
                        albumArt = faceArtwork(art),
                        coverShiftFraction = currentCoverShiftFraction)
            } else {
                base
            }
        }
        // Album-based and duotone shading must follow the same palette update as the controls.
        applyPlayerBackground()
        if (ambientObserver.isAmbient) {
            // Keep all host-rendered AOD metadata (including the clock) following a newly
            // extracted album tint, rather than updating only the title line.
            applyAmbientViewColors()
        } else {
            // The awake clock is the one album-derived element resolved *outside* this function
            // (resolveClock reads currentAccentColor, which is only assigned above), and the
            // art-change path calls applyClockAppearance immediately - while the palette extraction is
            // still running. So the clock was painted from the *previous* cover's accent and
            // nothing brought it back: it stayed one track behind until some unrelated preference
            // change happened to refresh it. AOD already had this covered by the branch above.
            applyClockAppearance()
        }
        if (from != null) transitionAlbumColors(from)
    }

    private fun resolvedSecondaryAccent(): Int = currentSecondaryAccentColor.takeIf { it != 0 }
            ?: albumToneFallback(currentAccentColor.takeIf { it != 0 } ?: defaultSeekBarColor, .42f)

    private fun resolvedTertiaryAccent(): Int = currentTertiaryAccentColor.takeIf { it != 0 }
            ?: albumToneFallback(currentAccentColor.takeIf { it != 0 } ?: defaultSeekBarColor, .68f)

    private fun resolvedProgressAccent(): Int =
            progressAccentColor.takeIf { it != 0 } ?: currentAccentColor.takeIf { it != 0 }
            ?: defaultSeekBarColor

    private fun resolvedProgressSecondaryAccent(): Int =
            progressSecondaryAccentColor.takeIf { it != 0 }
            ?: albumToneFallback(resolvedProgressAccent(), .42f)

    private fun resolvedProgressTertiaryAccent(): Int =
            progressTertiaryAccentColor.takeIf { it != 0 }
            ?: albumToneFallback(resolvedProgressAccent(), .68f)

    private fun resolvedVolumeAccent(): Int =
            volumeAccentColor.takeIf { it != 0 } ?: currentAccentColor.takeIf { it != 0 }
            ?: defaultSeekBarColor

    private fun resolvedVolumeSecondaryAccent(): Int =
            volumeSecondaryAccentColor.takeIf { it != 0 }
            ?: albumToneFallback(resolvedVolumeAccent(), .42f)

    private fun resolvedVolumeTertiaryAccent(): Int =
            volumeTertiaryAccentColor.takeIf { it != 0 }
            ?: albumToneFallback(resolvedVolumeAccent(), .68f)

    private fun resolvedQuickPanelAccent(): Int =
            quickPanelAccentColor.takeIf { it != 0 } ?: currentAccentColor.takeIf { it != 0 }
            ?: defaultSeekBarColor

    private fun resolvedQuickPanelSecondaryAccent(): Int =
            quickPanelSecondaryAccentColor.takeIf { it != 0 }
            ?: albumToneFallback(resolvedQuickPanelAccent(), .42f)

    private fun resolvedQuickPanelTertiaryAccent(): Int =
            quickPanelTertiaryAccentColor.takeIf { it != 0 }
            ?: albumToneFallback(resolvedQuickPanelAccent(), .68f)

    /**
     * What the classic face's two track lines are showing, or are about to.
     *
     * The TextViews stopped being the source of truth the moment [slideClassicTrackText] began
     * holding a new value back for the length of its exit: everything that reads the current track
     * off this screen - the face state every Compose face renders from, the quick panel's header,
     * the metadata visibility pass, the Special Elite keyword check - would otherwise read the
     * *previous* track for those few frames.
     */
    private var classicTitleText: String = ""
    private var classicArtistText: String = ""

    /** The two in the letter case that is picked for them. A message in the artist's place is the
     *  app's own sentence and stays as it is written. */
    private val classicTitleShown: String
        get() = if (titleLineIsStatus) classicTitleText else titleTypography.case.apply(classicTitleText)
    private val classicArtistShown: String
        get() = if (artistLineIsStatus) classicArtistText else artistTypography.case.apply(classicArtistText)

    /** The deferred half of an in-flight slide, per line, so a second track change replaces the
     *  first instead of both landing. */
    private val classicSlideArrivals = mutableMapOf<TextView, Runnable>()

    /** Sets the classic face's title, sliding the old one out and the new one in. */
    private fun setClassicTitle(text: CharSequence?) {
        classicTitleText = text?.toString().orEmpty()
        slideClassicTrackText(binding.textTitle, titleTypography.alpha) { classicTitleShown }
    }

    /** Sets the classic face's artist line - see [setClassicTitle]. */
    private fun setClassicArtist(text: CharSequence?) {
        classicArtistText = text?.toString().orEmpty()
        slideClassicTrackText(binding.textArtist, artistTypography.alpha) { classicArtistShown }
    }

    /**
     * The track-change slide for a View face: the old text leaves to the left, the new one arrives
     * from the right.
     *
     * The Compose faces get this from `FaceChrome`'s text helpers and this runs the same numbers,
     * because Classic and Matejdro draw their lines as TextViews. It is all draw-time translation
     * and alpha, so no layout runs and the line travels inside its own band exactly as it does on
     * every other face.
     *
     * Three details are load-bearing. The arrival reads [current] rather than a value captured
     * when it was scheduled, so whichever arrival ends up running applies the newest text rather
     * than the one that started first. The resting opacity is passed in because it is the
     * typography one - [applyClassicTypography] puts WEAR_*_OPACITY on the View's own alpha, and
     * fading back to a flat 1f would quietly undo it. And ambient never animates, checked again at
     * the arrival because a track can change while the watch dozes off mid-slide.
     */
    private fun slideClassicTrackText(
            view: TextView,
            restingAlpha: Float,
            current: () -> String
    ) {
        if (view.text?.toString() == current()) return
        classicSlideArrivals.remove(view)?.let(view::removeCallbacks)
        view.animate().cancel()
        val settle = {
            view.translationX = 0f
            view.alpha = restingAlpha
            view.text = current()
        }
        if (inAmbient || !view.isShown || view.width == 0) {
            settle()
            return
        }
        val distance = minOf(
                view.width * TRACK_TEXT_SLIDE_WIDTH_FRACTION,
                TRACK_TEXT_SLIDE_MAX_DP * resources.displayMetrics.density)
        val arrive = Runnable {
            classicSlideArrivals.remove(view)
            if (inAmbient) {
                // The alpha is ambient's to own from here (applyAmbientPresentation), so this
                // lands the text and the position and leaves it alone.
                view.translationX = 0f
                view.text = current()
                return@Runnable
            }
            view.text = current()
            view.translationX = distance * TRACK_TEXT_SLIDE_IN_RATIO
            view.alpha = 0f
            view.animate()
                    .translationX(0f)
                    .alpha(restingAlpha)
                    .setDuration(TRACK_TEXT_SLIDE_IN_MS.toLong())
                    .setInterpolator(DecelerateInterpolator())
                    .start()
        }
        if (view.text.isNullOrEmpty()) {
            // Nothing to show out: the first track after an idle screen only arrives.
            arrive.run()
            return
        }
        classicSlideArrivals[view] = arrive
        view.postDelayed(arrive, TRACK_TEXT_SLIDE_OUT_MS.toLong())
        view.animate()
                .translationX(-distance)
                .alpha(0f)
                .setDuration(TRACK_TEXT_SLIDE_OUT_MS.toLong())
                .setInterpolator(AccelerateInterpolator())
                .start()
    }

    /** Lands both lines' pending slides at once, wherever they had got to. */
    private fun finishClassicTextSlides() {
        listOf(binding.textTitle, binding.textArtist).forEach { view ->
            classicSlideArrivals.remove(view)?.let(view::removeCallbacks)
            view.animate().cancel()
            view.translationX = 0f
        }
        binding.textTitle.text = classicTitleShown
        binding.textArtist.text = classicArtistShown
    }

    /**
     * "Playback Stopped"/"Error" reuse the artist line, but they're status messages, not an
     * artist name - they should always read in the plain ink, never the dynamic accent color.
     */
    private fun setStatusMessageOnArtistLine(message: String) {
        artistLineIsStatus = true
        binding.textArtist.setTextColor(classicStatusInk)
        setClassicArtist(message)
    }

    /** Pending "settle back to the plain cover drawable" callback from the last [fadeToAlbumArt]
     *  cross-fade, so a rapid follow-up (quick track skips) cancels it instead of letting it
     *  restore a drawable that is no longer the current one. */
    private var albumArtSettleRunnable: Runnable? = null

    /**
     * The session's first cover, arriving rather than appearing.
     *
     * The screen is assembled in stages: the artwork is ready as soon as its asset is decoded,
     * while the mini buttons and quadrant hints wait for the button configuration to be decoded
     * and its icons built. So on a cold open the cover landed at full opacity a moment before the
     * controls did, and the two pops read as the app stuttering into place.
     *
     * Every *later* cover already cross-faded ([revealNextAlbumArt]) - this one did not, because
     * that cross-fade needs an outgoing drawable and the first cover has none. It fades the view in
     * instead, over the same duration, so the artwork settles onto the backdrop while the rest of
     * the screen is still being built rather than beating it there.
     *
     * Not a delay. Holding the cover back for a fixed time would put it *after* the controls on a
     * fast watch and still behind them on a slow one - a race with a different winner, not a
     * smoother one - and would cost that time on every open.
     */
    private fun revealFirstAlbumArt(bitmap: Bitmap, motion: CoverMotion) {
        cancelArtworkReveal()
        albumArtSettleRunnable?.let { binding.albumArt.removeCallbacks(it) }
        albumArtSettleRunnable = null

        applyMainAlbumArtDisplay(bitmap, forceBlur = blurAlbumArtBackground)
        // The background style may hide the artwork, in which case there is nothing to reveal and
        // both views must be left opaque for whatever they are asked to draw next.
        if (binding.albumArt.drawable == null) return

        // The Square style's sharp inset is a second view over the blurred one, and it lands in
        // the same pass - fading one without the other would replace the pop with a mismatch.
        artworkViews().forEach { view ->
            view.alpha = 0f
            beginArtworkMotion(view, motion)
            view.animate()
                    .alpha(1f)
                    .setDuration(ALBUM_ART_CROSSFADE_MS.toLong())
                    .setInterpolator(ALBUM_ART_MOTION_INTERPOLATOR)
                    .also { settleArtworkMotion(it, motion) }
                    .start()
        }
    }

    private fun revealNextAlbumArt(bitmap: Bitmap?, motion: CoverMotion) {
        // A first reveal may still be running - the cover can be replaced within its own fade.
        // Cancelling leaves the views at whatever alpha they reached, so restore them before the
        // cross-fade, which works on drawables and assumes an opaque view.
        cancelArtworkReveal()
        fadeToAlbumArt(bitmap)
        animateArtworkSettle(motion)
    }

    /**
     * Settles the artwork out of a slight overscale, drifting in from whichever side the user last
     * moved, while [fadeToAlbumArt]'s cross-fade runs underneath it.
     *
     * The transform is applied to the *view*, which carries the outgoing cover as well as the
     * incoming one - they are the two layers of one `TransitionDrawable` and there is no way to
     * move only the top one. That is the intended reading rather than a limitation: what settles
     * is the picture behind the player, and a drift applied to the incoming cover alone would show
     * the outgoing one standing still behind it, which looks like two pictures rather than one
     * changing. The whole point of the overscale is that nothing ever exposes an edge while it
     * moves - see [AlbumArtMotion.ENTER_SCALE].
     */
    private fun animateArtworkSettle(motion: CoverMotion) {
        if (!motion.animates) return
        artworkViews().forEach { view ->
            if (view.visibility != View.VISIBLE || view.width == 0 || view.drawable == null) {
                return@forEach
            }
            beginArtworkMotion(view, motion)
            view.animate()
                    .setDuration(motion.durationMs.toLong())
                    .setInterpolator(ALBUM_ART_MOTION_INTERPOLATOR)
                    .also { settleArtworkMotion(it, motion) }
                    .start()
        }
    }

    /** Puts [view] at the start of [motion]: overscaled, and offset by its own share of the width. */
    private fun beginArtworkMotion(view: View, motion: CoverMotion) {
        if (!motion.animates) return
        view.scaleX = motion.enterScale
        view.scaleY = motion.enterScale
        view.translationX = motion.enterShiftFraction * view.width
    }

    /** Adds the return to rest to an already-configured animation, or leaves it alone. */
    private fun settleArtworkMotion(animator: ViewPropertyAnimator, motion: CoverMotion) {
        if (!motion.animates) return
        animator.scaleX(1f).scaleY(1f).translationX(0f)
    }

    /** Stops any running artwork animation and returns the views to rest - opaque, unscaled and
     *  centred. Every path that re-renders the artwork outside a track change goes through here
     *  first, so a transform can never outlive the transition that set it. */
    private fun cancelArtworkReveal() = artworkViews().forEach { view ->
        view.animate().cancel()
        view.alpha = 1f
        view.scaleX = 1f
        view.scaleY = 1f
        view.translationX = 0f
    }

    /** The two views the cover is drawn on: the backdrop, and the Square style's sharp inset. */
    private fun artworkViews() = listOf(binding.albumArt, binding.albumArtSquareInset)

    private fun fadeToAlbumArt(bitmap: Bitmap?) {
        // Cross-fade instead of fade-out-then-in: the old art stays visible underneath while
        // the new one fades in over it, so the artwork never blinks away mid-transition.
        binding.albumArt.animate().cancel()
        albumArtSettleRunnable?.let { binding.albumArt.removeCallbacks(it) }
        albumArtSettleRunnable = null

        // Unwrap a still-running transition so rapid track skips don't nest layers endlessly.
        val oldDrawable = when (val current = binding.albumArt.drawable) {
            is TransitionDrawable -> current.getDrawable(1)
            else -> current
        }

        applyMainAlbumArtDisplay(bitmap, forceBlur = blurAlbumArtBackground)
        val newDrawable = binding.albumArt.drawable
        if (oldDrawable == null || newDrawable == null || oldDrawable === newDrawable) {
            return
        }

        // Covers of matching shape can be handed to a TransitionDrawable directly; covers of
        // differing shape cannot, and the failure is the stretched artwork this guards against -
        // see [sameAspectRatio].
        if (sameAspectRatio(oldDrawable, newDrawable)) {
            val transition = TransitionDrawable(arrayOf(oldDrawable, newDrawable))
            binding.albumArt.setImageDrawable(transition)
            transition.startTransition(ALBUM_ART_CROSSFADE_MS)
            scheduleAlbumArtSettle(transition, newDrawable)
            return
        }

        val oldFrame = composeCoverFrame(binding.albumArt, oldDrawable)
        val newFrame = composeCoverFrame(binding.albumArt, newDrawable)
        if (oldFrame == null || newFrame == null) {
            // Not laid out yet, or a drawable with no intrinsic size. The new cover is already
            // applied above; skipping the cross-fade is the honest outcome.
            return
        }

        val transition = TransitionDrawable(
                arrayOf(BitmapDrawable(resources, oldFrame), BitmapDrawable(resources, newFrame)))
        binding.albumArt.setImageDrawable(transition)
        transition.startTransition(ALBUM_ART_CROSSFADE_MS)

        // Settles to the *real* drawable, not the baked frame that is fading in: that is the
        // cosmetic half of what this does, and it is the whole reason the composed branch
        // exists at all.
        scheduleAlbumArtSettle(transition, newDrawable)
    }

    /**
     * Replaces the cross-fade with its finished frame once the fade is over.
     *
     * Two jobs, and the second is why *both* branches of [fadeToAlbumArt] must call this. The
     * original one is cosmetic: the view returns to its own centerCrop of the true cover rather
     * than staying on a baked, view-resolution frame.
     *
     * The load-bearing one is that a [TransitionDrawable] animates **only while it is being
     * drawn**. Stop drawing it half way - the wrist drops, the watch enters ambient, the activity
     * is stopped - and it freezes at whatever alpha it had reached, which is two covers blended on
     * top of each other. It never recovers on its own, because the transition has no clock of its
     * own to catch up from. This settle is that clock, and it was previously scheduled on the
     * composed-frame branch alone; the direct branch left the drawable in place forever. That went
     * unnoticed while the two covers were usually album art of differing shapes, which takes the
     * other branch - and became visible on every track once a source that returns uniformly square
     * pictures (the artist lookup) made the direct branch the normal path.
     *
     * Guarded on the transition still being what is on screen: several paths re-render the artwork
     * outside a track change (a preference edit, an ambient exit, a face swap), and one landing
     * inside the fade would otherwise be reverted here to a drawable composed before it.
     */
    private fun scheduleAlbumArtSettle(transition: TransitionDrawable, settled: Drawable) {
        albumArtSettleRunnable?.let { binding.albumArt.removeCallbacks(it) }
        val settle = Runnable {
            if (binding.albumArt.drawable === transition) {
                binding.albumArt.setImageDrawable(settled)
            }
            // The transform's own animator stops being driven if the watch stops drawing - the
            // same trap this settle exists for on the drawable side - so rest is asserted here
            // rather than left to the animation to reach.
            artworkViews().forEach { view ->
                view.scaleX = 1f
                view.scaleY = 1f
                view.translationX = 0f
            }
            albumArtSettleRunnable = null
        }
        albumArtSettleRunnable = settle
        binding.albumArt.postDelayed(settle, ALBUM_ART_CROSSFADE_MS.toLong())
    }

    /**
     * Whether two cover drawables can share one [TransitionDrawable] without being distorted.
     *
     * They can only when their aspect ratios agree, and the reason is not obvious.
     * `TransitionDrawable` is a `LayerDrawable`, whose intrinsic size is the maximum of its layers'
     * **per axis, computed independently** - so a 640x360 cover fading into a 450x450 one yields an
     * intrinsic size of 640x450, a shape belonging to neither. `BitmapDrawable`'s default gravity is
     * `FILL`, so each layer is then stretched into that composite box, and the host ImageView's
     * `centerCrop` cannot undo it: it scales the composite, uniformly, against the wrong shape.
     *
     * Covers of differing shape do reach the watch. `BitmapUtils.resizeAndCrop` (wearutils, called
     * from `MusicService.transmitToWear`) returns the source *uncropped* when it is smaller than the
     * aspect-adjusted target, so a 640x360 "art track" thumbnail arrives in 16:9 while an ordinary
     * cover arrives square - which is why the stretch was real but rare, and why it corrected itself
     * on the next track.
     *
     * Sizes may differ freely as long as the ratio holds: that is a uniform scale, which is exactly
     * what the ImageView is for.
     */
    private fun sameAspectRatio(first: Drawable, second: Drawable): Boolean {
        val fw = first.intrinsicWidth
        val fh = first.intrinsicHeight
        val sw = second.intrinsicWidth
        val sh = second.intrinsicHeight
        if (fw <= 0 || fh <= 0 || sw <= 0 || sh <= 0) {
            return false
        }
        return abs(fw.toFloat() / fh - sw.toFloat() / sh) <= ALBUM_ART_ASPECT_TOLERANCE
    }

    /**
     * Renders [drawable] into a [view]-sized frame with the view's own centerCrop fit already
     * baked in.
     *
     * The same trick [composeSquareInsetFrame] uses, for the same reason: two frames of identical
     * dimensions can be cross-faded by a `TransitionDrawable` without its per-axis intrinsic
     * arithmetic having anything left to get wrong, because each frame is already exactly the size
     * the layer will be drawn at.
     *
     * Only used on the shape-mismatch path - it allocates a screen-sized bitmap per layer, which is
     * not worth spending on every track change when the shapes agree and a plain cross-fade is
     * already correct.
     */
    private fun composeCoverFrame(view: ImageView, drawable: Drawable): Bitmap? {
        val viewWidth = view.width
        val viewHeight = view.height
        val intrinsicWidth = drawable.intrinsicWidth
        val intrinsicHeight = drawable.intrinsicHeight
        if (viewWidth <= 0 || viewHeight <= 0 || intrinsicWidth <= 0 || intrinsicHeight <= 0) {
            return null
        }

        val scale = max(
                viewWidth / intrinsicWidth.toFloat(),
                viewHeight / intrinsicHeight.toFloat())
        val width = (intrinsicWidth * scale).roundToInt()
        val height = (intrinsicHeight * scale).roundToInt()
        val left = (viewWidth - width) / 2
        val top = (viewHeight - height) / 2

        val frame = Bitmap.createBitmap(viewWidth, viewHeight, Bitmap.Config.ARGB_8888)
        // The drawable is live - it is (or was) the ImageView's own - so its bounds are borrowed
        // and put back. setImageDrawable reconfigures them anyway, but not before this returns.
        val previousBounds = Rect(drawable.bounds)
        drawable.setBounds(left, top, left + width, top + height)
        drawable.draw(Canvas(frame))
        drawable.bounds = previousBounds
        return frame
    }

    /** Renders the main background album art — sharp cover, full-screen blur, black & white
     *  variants, Square (an uncropped inset over a blurred backdrop), or hidden entirely, per
     *  user setting. */
    private fun applyMainAlbumArtDisplay(source: Bitmap?, forceBlur: Boolean) {
        applyAlbumArtDisplay(
                source = preparedArtwork(source),
                blurred = forceBlur,
                artworkFilter = resolveAlbumArtFilter(albumArtFilter, playerBackgroundStyle),
                hidden = albumArtHidden,
                square = playerBackgroundStyle.squareCornerRadiusFraction != null
        )
    }

    /**
     * The host paints colour and blur itself. Faces need those baked into the bitmap, but can
     * reuse the host's frost and pixels. Drop references only, as Compose can still draw the
     * previous frame during a transition.
     */
    private fun preparedArtwork(source: Bitmap?): Bitmap? {
        if (source == null || source.isRecycled) return null
        if (cachedCoverSource === source && cachedTreatment == coverTreatment) {
            cachedPreparedArt?.takeUnless { it.isRecycled }?.let { return it }
        }
        cachedTreatment = coverTreatment
        cachedCoverSource = source
        cachedFilteredArt = null
        return coverTreatment.prepare(source).also { cachedPreparedArt = it }
    }

    /**
     * The face-state cover, wrapped once per bitmap.
     *
     * `asImageBitmap()` allocates a fresh wrapper on every call, so publishing the face state
     * twice for one cover - which is the ordinary case, since Palette answers after the artwork
     * has already been applied - handed the faces two objects that are equal in every way except
     * identity. Compose compares by identity, so every face re-read its cover and, now that a
     * cover change is a movement rather than a dissolve, would have replayed the whole settle
     * against the picture it was already showing.
     */
    private var cachedFaceArtSource: Bitmap? = null
    private var cachedFaceArt: androidx.compose.ui.graphics.ImageBitmap? = null

    private fun faceArtwork(source: Bitmap?): androidx.compose.ui.graphics.ImageBitmap? {
        val prepared = preparedArtwork(source)
        if (prepared == null) {
            cachedFaceArtSource = null
            cachedFaceArt = null
            return null
        }
        val filtered = cachedFilteredArt?.takeUnless { it.isRecycled }
                ?: coverTreatment.finish(prepared).also { cachedFilteredArt = it }
        cachedFaceArt?.let { if (cachedFaceArtSource === filtered) return it }
        return filtered.asImageBitmap().also {
            cachedFaceArtSource = filtered
            cachedFaceArt = it
        }
    }

    /** Low-level artwork renderer shared by interactive and ambient modes. Ambient treatment is
     * independent from the interactive artwork style, so blur/monochrome/visibility - and
     * [square], which only the interactive caller ever passes true - must be supplied explicitly
     * instead of reading the interactive preference fields directly. */
    private fun applyAlbumArtDisplay(
            source: Bitmap?,
            blurred: Boolean,
            artworkFilter: AlbumArtFilter,
            hidden: Boolean,
            square: Boolean = false
    ) {
        binding.albumArt.colorFilter = artworkFilter.androidColorFilter
        updateSquareInset(if (square && !hidden) source else null)

        if (source == null || hidden) {
            binding.albumArt.setImageBitmap(null)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                binding.albumArt.setRenderEffect(null)
            }
            return
        }

        if (!blurred) {
            binding.albumArt.setImageBitmap(source)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                binding.albumArt.setRenderEffect(null)
            }
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            binding.albumArt.setImageBitmap(source)
            binding.albumArt.setRenderEffect(
                    // CLAMP, not DECAL: the art fills the whole (centerCrop) view, so the blur
                    // kernel samples past the bitmap edges. DECAL treats those samples as
                    // transparent, fading the blur out at the bezel and letting the black backdrop
                    // bleed in as a dark ring; CLAMP extends the edge pixels so the blur stays
                    // opaque edge-to-edge like the reference composition.
                    RenderEffect.createBlurEffect(blurRadiusPx, blurRadiusPx, Shader.TileMode.CLAMP)
            )
        } else {
            // Deliberately NOT recycled. fadeToAlbumArt captures the *current* drawable before
            // calling in here and then puts it into a TransitionDrawable as the outgoing layer, so
            // the previous blur is still being drawn for the length of the cross-fade. Recycling it
            // the moment the new one was set is what produced "Canvas: trying to use a recycled
            // bitmap" on every faded track change on pre-31 watches, which is exactly where this
            // legacy path runs. Bitmap memory has been reclaimed by the GC since API 26, so
            // dropping the reference is all that is needed - and all that is safe.
            binding.albumArt.setImageBitmap(createBlurredBitmapLegacy(source, blurRadiusPx))
        }
    }

    /**
     * Shows a blurred copy of the current album art behind the volume/seek rings.
     *
     * On API 31+ this is a real GPU Gaussian blur via [android.graphics.RenderEffect] - sharp,
     * cheap, no quality loss. Older watches fall back to [createBlurredBitmapLegacy], a software
     * approximation.
     */
    private fun applyBlurredAlbumArt(source: Bitmap?) {
        if (source == null) {
            binding.overlayBlurImage.colorFilter = null
            binding.overlayBlurImage.setImageBitmap(null)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                binding.overlayBlurImage.setRenderEffect(null)
            }
            return
        }

        // When the background is already blurred (album_art_style = blur), match its radius so the
        // overlay blur is pixel-identical to what is already on screen and revealing it never makes
        // the blur "jump" to a different strength. Otherwise use the overlay's own radius.
        val radius = if (blurAlbumArtBackground) blurRadiusPx else overlayBlurRadiusPx
        binding.overlayBlurImage.colorFilter = resolveAlbumArtFilter(
                albumArtFilter, playerBackgroundStyle).androidColorFilter
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            binding.overlayBlurImage.setImageBitmap(source)
            binding.overlayBlurImage.setRenderEffect(
                    // CLAMP so the overlay blur stays opaque to the bezel (see applyMainAlbumArtDisplay).
                    RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP)
            )
        } else {
            // Not recycled, for the same reason as the main blur above.
            binding.overlayBlurImage.setImageBitmap(createBlurredBitmapLegacy(source, radius))
        }
    }

    private fun ambientArtwork(): AodArtworkSpec = resolveAodArtwork(
            showArtwork = aodShowArt,
            effectiveAodStyle = effectiveAodStyle(),
            treatment = aodArtTreatment,
            playerArtworkStyle = albumArtStyle,
            playerArtworkFilter = albumArtFilter)

    /** Whether the always-on screen shows the cover behind what it draws. */
    private fun coverIsBehindAmbient(): Boolean = ambientArtwork().isBehind(effectiveAodStyle())

    /** Applies the resolved AOD artwork policy. Minimal and Eclipse resolve to hidden before this
     * renderer is reached, so entering either style never allocates a legacy blurred bitmap or a
     * GPU blur effect. */
    private fun applyAmbientAlbumArt() {
        val spec = ambientArtwork()
        val filter = if (spec.monochrome) AlbumArtFilter.MONOCHROME else spec.photoFilter
        binding.albumArt.alpha = if (spec.visible) ambientAlbumArtAlpha else 0f
        applyAlbumArtDisplay(
                source = latestAlbumArt,
                blurred = spec.blurred,
                artworkFilter = filter,
                hidden = !spec.visible
        )
        // The same decision, for a face that draws the cover inside its own composition rather
        // than over this backdrop. Carousel's ambient card used to read the *awake* face-state
        // cover, so "Show artwork" and the ambient photo treatment reached the backdrop and left
        // that card alone - a picture the user had switched off, under the wrong filter.
        updateFaceState {
            it.copy(
                    ambientAlbumArt = if (spec.visible) {
                        ambientArtworkForFace(latestAlbumArt, filter)?.asImageBitmap()
                    } else {
                        null
                    },
                    ambientAlbumArtBlurred = spec.blurred,
                    ambientAlbumArtAlpha = ambientAlbumArtAlpha
            )
        }
    }

    /**
     * [latestAlbumArt] with the *ambient* photo treatment applied, cached on the pair it was
     * built from.
     *
     * Deliberately the raw cover rather than [faceArtwork]'s: the always-on treatment
     * is an independent control, so the interactive filter (and the frosted rim, which is an
     * artwork *style*) must not ride along underneath it. Ambient BLUR/CLEAR/MONOCHROME each
     * state the whole answer, and FOLLOW resolves to the interactive filter here, once.
     */
    private fun ambientArtworkForFace(source: Bitmap?, filter: AlbumArtFilter): Bitmap? {
        if (source == null || filter == AlbumArtFilter.NONE) {
            cachedAmbientSource = null
            cachedAmbientArt = null
            return source
        }
        if (cachedAmbientSource === source && cachedAmbientStyle == filter) {
            cachedAmbientArt?.takeIf { !it.isRecycled }?.let { return it }
        }
        return filter.applyTo(source).also {
            cachedAmbientSource = source
            cachedAmbientStyle = filter
            cachedAmbientArt = it
        }
    }

    /**
     * Multi-pass bilinear blur for pre-Android 12 watches. Each pass retains at least roughly half
     * of the source resolution and returns to full size before the next pass. This is smoother
     * than collapsing the cover to 8–16 pixels and, because the result is cached when art or
     * preferences change, no bitmap work occurs during a seek/volume gesture.
     */
    /** Delegates to the shared implementation so the watch, the cover pills and the phone
     *  preview all blur identically for a given radius. */
    private fun createBlurredBitmapLegacy(source: Bitmap, radiusPx: Float): Bitmap =
            BitmapBlur.blur(source, radiusPx)

    /** Pending "settle back to a plain matrix-scaled bitmap" callback from the last
     *  [updateSquareInset] cross-fade, so a rapid follow-up call (quick track skips) cancels it
     *  instead of letting it overwrite a newer bitmap with a stale one. */
    private var squareInsetSettleRunnable: Runnable? = null

    /** Shows/hides and fills the Square style's sharp inset (`album_art_square_inset` in
     *  activity_main.xml) - null hides it. The blurred backdrop stays entirely on
     *  `binding.albumArt`, handled by the ordinary blurred/plain paths in [applyAlbumArtDisplay]
     *  and already cross-fades there (see [fadeToAlbumArt]); this only ever swapped its own
     *  Bitmap outright, so the sharp inset popped instantly on every track change while the
     *  backdrop behind it eased in - this cross-fades the inset too, to match.
     *
     *  Reworked from a straight setImageBitmap: the view's `scaleType="matrix"` means a single
     *  [applySquareInsetMatrix] only ever positions *one* bitmap at a time, so a
     *  [TransitionDrawable] of the raw old/new bitmaps can't be used directly (both would be
     *  forced through whichever bitmap's matrix is current). Instead each frame is pre-composed
     *  into a view-sized [Bitmap] with its own contain-fit already baked in via
     *  [composeSquareInsetFrame], so the two frames the TransitionDrawable cross-fades between
     *  are already positioned identically regardless of the two source bitmaps' own dimensions -
     *  the outgoing frame is a live snapshot ([snapshotView]) of whatever was on screen, so it's
     *  correct even if that was mid cross-fade itself. Settles back to a plain matrix-scaled
     *  bitmap once the transition finishes, ready for the next call. */
    private fun updateSquareInset(source: Bitmap?) {
        val insetView = binding.albumArtSquareInset
        squareInsetSettleRunnable?.let { insetView.removeCallbacks(it) }
        squareInsetSettleRunnable = null

        if (source == null) {
            insetView.visibility = View.GONE
            insetView.setImageBitmap(null)
            return
        }

        insetView.clipToOutline = true
        insetView.outlineProvider = squareInsetOutlineProvider

        val previousFrame = if (insetView.visibility == View.VISIBLE &&
                insetView.width > 0 && insetView.height > 0) {
            snapshotView(insetView)
        } else {
            null
        }
        insetView.visibility = View.VISIBLE

        fun settle() {
            insetView.scaleType = ImageView.ScaleType.MATRIX
            insetView.setImageBitmap(source)
            applySquareInsetMatrix(insetView, source)
            insetView.invalidateOutline()
        }

        val newFrame = previousFrame?.let { composeSquareInsetFrame(insetView, source) }
        if (previousFrame == null || newFrame == null) {
            // First appearance, not laid out yet, or the style just switched on - nothing sane
            // to cross-fade from.
            settle()
            return
        }

        val transition = TransitionDrawable(
                arrayOf(BitmapDrawable(resources, previousFrame), BitmapDrawable(resources, newFrame)))
        insetView.scaleType = ImageView.ScaleType.FIT_XY
        insetView.setImageDrawable(transition)
        insetView.invalidateOutline()
        transition.startTransition(ALBUM_ART_CROSSFADE_MS)

        val runnable = Runnable {
            settle()
            squareInsetSettleRunnable = null
        }
        squareInsetSettleRunnable = runnable
        insetView.postDelayed(runnable, ALBUM_ART_CROSSFADE_MS.toLong())
    }

    /** Renders [view]'s current on-screen content (post-clip, post-transform) into a same-sized
     *  [Bitmap] - used to grab a stable "outgoing frame" for [updateSquareInset]'s cross-fade
     *  that's correct even mid-transition, since it captures whatever is actually drawn rather
     *  than assuming a single static bitmap is showing. */
    private fun snapshotView(view: View): Bitmap {
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        return bitmap
    }

    /** Composes [source] into a [view]-sized frame with the same contain-fit
     *  [squareInsetFitMatrix] gives [applySquareInsetMatrix], so it can stand in as one half of a
     *  [TransitionDrawable] cross-fade without the shared `imageMatrix` a plain Bitmap would need
     *  (and which only ever fits one source bitmap's own dimensions at a time). Null when the
     *  view isn't laid out yet. */
    private fun composeSquareInsetFrame(view: ImageView, source: Bitmap): Bitmap? {
        val bounds = squareInsetBounds(view) ?: return null
        val frame = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        Canvas(frame).drawBitmap(source, squareInsetFitMatrix(bounds, source), null)
        return frame
    }

    /** The largest square that fits inside the round bezel without a corner being cut off (side
     *  = min(width, height) / sqrt(2)) - the target region for the Square style's sharp inset,
     *  shared by [squareInsetOutlineProvider] (which clips the view to it) and
     *  [applySquareInsetMatrix] (which fits the bitmap into it), so the two can never drift
     *  apart into a clip region and a scale that disagree. */
    private fun squareInsetBounds(view: View): RectF? {
        val side = minOf(view.width, view.height) / sqrt(2f)
        if (side <= 0f) return null
        val left = (view.width - side) / 2f
        val top = (view.height - side) / 2f
        return RectF(left, top, left + side, top + side)
    }

    /** Fits the *entire* bitmap into [squareInsetBounds] with contain scaling - the smaller of
     *  the two axis scales, never the larger - so a source that isn't exactly square is
     *  letterboxed inside the inset square rather than cropped; the blurred backdrop underneath
     *  shows through any letterbox gap. The view stays `match_parent` and `scaleType="matrix"`
     *  (see activity_main.xml), so without this the platform's own centerCrop math would scale
     *  against the full screen instead of the much smaller inset, zooming into the art's center
     *  well past what the outline clip below reveals - that was the original bug. Deferred to the
     *  next layout pass if the view hasn't been measured yet (only possible on the very first
     *  call, before content_frame's first layout). */
    private fun applySquareInsetMatrix(view: ImageView, source: Bitmap) {
        if (view.width == 0 || view.height == 0) {
            view.doOnLayout { applySquareInsetMatrix(view, source) }
            return
        }
        val bounds = squareInsetBounds(view) ?: return
        view.imageMatrix = squareInsetFitMatrix(bounds, source)
    }

    /** The contain-fit transform shared by [applySquareInsetMatrix] (applied live as an
     *  ImageView's `imageMatrix`) and [composeSquareInsetFrame] (baked into an offscreen
     *  Bitmap) - kept as one function so the two can never drift into disagreeing about where
     *  the art sits. */
    private fun squareInsetFitMatrix(bounds: RectF, source: Bitmap): Matrix {
        val scale = minOf(bounds.width() / source.width, bounds.height() / source.height)
        return Matrix().apply {
            setScale(scale, scale)
            postTranslate(
                    bounds.centerX() - source.width * scale / 2f,
                    bounds.centerY() - source.height * scale / 2f
            )
        }
    }

    /** Clips the sharp inset to [squareInsetBounds], rounded per the active Square variant's
     *  [PlayerBackgroundStyle.squareCornerRadiusFraction]. Reads [playerBackgroundStyle] fresh on
     *  every call, so switching between Square variants just needs [updateSquareInset] to
     *  invalidate the outline, not a new provider instance. */
    private val squareInsetOutlineProvider = object : android.view.ViewOutlineProvider() {
        override fun getOutline(view: View, outline: android.graphics.Outline) {
            val bounds = squareInsetBounds(view) ?: return
            val radiusFraction = playerBackgroundStyle.squareCornerRadiusFraction ?: 0.10f
            outline.setRoundRect(
                    bounds.left.roundToInt(), bounds.top.roundToInt(),
                    bounds.right.roundToInt(), bounds.bottom.roundToInt(),
                    bounds.width() * radiusFraction
            )
        }
    }

    /** The same drawables feed the visible hints and the flash on tap. Direction follows
     *  the assigned track action, even on the top and bottom zones or with the sides swapped. */
    private fun applyZoneIcons(config: WatchActionConfigProvider, style: String) {
        fun icon(zone: Int): Drawable? {
            val action = config.getAction(ButtonInfo(false, zone, GESTURE_SINGLE_TAP)) ?: return null
            if (action.overridesGlyph) return action.icon
            val glyph = com.svartifoss.snfell.common.SkipGlyphs.overrideFor(
                    style, action.key, next = zone == ScreenQuadrant.RIGHT) ?: return action.icon
            return AppCompatResources.getDrawable(this, glyph)
        }
        val icons = (0 until ScreenQuadrant.COUNT).map(::icon)
        // Some of the layouts drawn once show the zones as a part of their picture.
        val drawn = icons.mapIndexed { zone, drawable ->
            val action = config.getAction(ButtonInfo(false, zone, GESTURE_SINGLE_TAP))
            drawable?.toFaceIcon()?.asAndroidBitmap()?.let {
                SceneIcon(it, action?.iconTintable ?: true, action?.iconInk)
            }
        }
        for ((zone, hint) in quadrantHintViews()) hint.setImageDrawable(icons[zone])
        updateFaceState { it.copy(zoneIcons = drawn) }
        applyZoneInks()
    }

    /** The hints are white glyphs, which turn black where the cover at that edge leaves none of it. */
    private fun applyZoneInks() {
        for ((zone, hint) in quadrantHintViews()) {
            val icon = faceState.value.zoneIcons.getOrNull(zone)?.takeIf { it.tinted }
            val designed = if (screenFace in composeFaces) Color.WHITE
            else CoverInk.of(Color.WHITE, playerGround().band(TextAreas.zone(zone)))
            if (icon != null && (icon.ink != null || designed != Color.WHITE)) {
                hint.setColorFilter(icon.ink.over(designed))
            } else {
                hint.clearColorFilter()
            }
        }
    }

    private val buttonConfigObserver = Observer<WatchActionConfigProvider?> { config ->
        if (config == null) {
            return@Observer
        }

        val topSingle = config.getAction(ButtonInfo(false, ScreenQuadrant.TOP, GESTURE_SINGLE_TAP))
        val bottomSingle =
                config.getAction(ButtonInfo(false, ScreenQuadrant.BOTTOM, GESTURE_SINGLE_TAP))
        val leftSingle =
                config.getAction(ButtonInfo(false, ScreenQuadrant.LEFT, GESTURE_SINGLE_TAP))
        val rightSingle =
                config.getAction(ButtonInfo(false, ScreenQuadrant.RIGHT, GESTURE_SINGLE_TAP))

        applyZoneIcons(config, faceState.value.skipIconChoice)

        // Side transport buttons mirror the LEFT/RIGHT quadrant actions:
        // show the configured action's icon (null falls back to the default skip glyph). The tap
        // itself is routed to the same quadrant action in the expressive listener. With nothing
        // assigned the button changes track, or makes the jump that stands in for that.
        val leftSide = leftSingle ?: config.jumpInstead(StandardActions.ACTION_SKIP_TO_PREV)
        val rightSide = rightSingle ?: config.jumpInstead(StandardActions.ACTION_SKIP_TO_NEXT)
        val center = config.getAction(ButtonInfo(false, CenterButton.TAP, GESTURE_SINGLE_TAP))
        updateFaceState {
            it.copy(
                    centerIconOverride = center?.takeIf { action ->
                        action.overridesGlyph && CenterTapFeedback.mark(action.key, it.playing) != null
                    }?.icon?.toFaceIcon(),
                    playerTransport = if (center?.usePlayerIcon == true &&
                            CenterTapFeedback.mark(center.key, it.playing) != null &&
                            center.key in config.playerIcons) viewModel.playerTransport else null,
                    centerIconTintable = center?.iconTintable ?: true,
                    centerIconInk = center?.iconInk?.takeIf { _ ->
                        CenterTapFeedback.mark(center.key, it.playing) != null
                    },
                    leftIconInk = leftSide?.iconInk,
                    rightIconInk = rightSide?.iconInk,
                    leftOverridesGlyph = leftSide?.overridesGlyph == true,
                    rightOverridesGlyph = rightSide?.overridesGlyph == true,
                    leftActionKey = leftSide?.key,
                    rightActionKey = rightSide?.key,
                    leftActionIcon = leftSide?.icon?.toFaceIcon(),
                    rightActionIcon = rightSide?.icon?.toFaceIcon(),
                    leftActionIconTintable = leftSide?.iconTintable ?: true,
                    rightActionIconTintable = rightSide?.iconTintable ?: true,
                    leftActionDescription = leftSide?.title
                            ?: StandardActionTitles.get(this, leftSide?.key),
                    rightActionDescription = rightSide?.title
                            ?: StandardActionTitles.get(this, rightSide?.key)
            )
        }

        // These icons are the only visible hint of what each quadrant does - name them after
        // their configured action so the main screen isn't silent under a screen reader.
        binding.iconTop.contentDescription = topSingle?.title
                ?: StandardActionTitles.get(this, topSingle?.key)
        binding.iconBottom.contentDescription = bottomSingle?.title
                ?: StandardActionTitles.get(this, bottomSingle?.key)
        binding.iconLeft.contentDescription = leftSingle?.title
                ?: StandardActionTitles.get(this, leftSingle?.key)
        binding.iconRight.contentDescription = rightSingle?.title
                ?: StandardActionTitles.get(this, rightSingle?.key)

        for (i in 0 until 4) {
            binding.fourWayTouch.enabledDoubleTaps[i] =
                    config.isActionActive(ButtonInfo(false, i, GESTURE_DOUBLE_TAP))
            binding.fourWayTouch.enabledLongTaps[i] =
                    config.isActionActive(ButtonInfo(false, i, GESTURE_LONG_TAP)) ||
                            holdDirection(config, ButtonInfo(false, i, GESTURE_SINGLE_TAP)) != 0
        }

        with(stemButtonsManager) {
            for (button in WatchInfoSender.getAvailableButtonsOnWatch(this@MainActivity)) {
                enabledDoublePressActions[button] =
                        config.isActionActive(ButtonInfo(true, button, GESTURE_DOUBLE_TAP))
                enabledLongPressActions[button] =
                        config.isActionActive(ButtonInfo(true, button, GESTURE_LONG_TAP)) ||
                                holdDirection(config, ButtonInfo(true, button, GESTURE_SINGLE_TAP)) != 0
            }
        }

        backButtonOverrideCallback.isEnabled = config.isActionActive(ButtonInfo(true, KeyEvent.KEYCODE_BACK, GESTURE_SINGLE_TAP))

        updateScreenButtons(config)

        quickPanelSlots = Array(QuickPanelButtons.ALL_SLOTS.size) {
            config.getAction(ButtonInfo(false, QuickPanelButtons.ALL_SLOTS[it], GESTURE_SINGLE_TAP))
        }
        if (isQuickActionsPanelShowing()) {
            configureQuickPanelButtons()
        }
        updateLesson()
    }

    private val quickPanelViews by lazy(LazyThreadSafetyMode.NONE) {
        listOf(binding.quickActionLike, binding.quickActionShuffle, binding.quickActionRepeat)
    }

    /** Resolves each quick-panel position's [QuickSlotMode] from the synced slot config and
     *  applies visibility + icon. See [quickSlotModes]'s kdoc for the slot semantics. */
    private fun configureQuickPanelButtons() {
        if (quickPanelSource == "session") {
            if (sessionQuickActions.isEmpty()) {
                configureUnavailableSessionQuickPanel()
            } else {
                configureSessionQuickPanelButtons()
            }
            return
        }

        // Undo any session-mode shrink / overflow buttons before the manual layout.
        resetFixedQuickButtonSizes()

        binding.quickActionUpNext.isEnabled = true
        binding.quickActionUpNext.isClickable = true
        clearQuickUpNextArtwork()

        val defaultModes = arrayOf(QuickSlotMode.LIKE, QuickSlotMode.SHUFFLE, QuickSlotMode.REPEAT)
        for ((index, panelButton) in quickPanelViews.withIndex()) {
            setQuickActionIconPadding(panelButton, remoteTemplate = false)
            val assigned = quickPanelSlots[index]
            val key = assigned?.key.orEmpty()

            val mode = when {
                assigned == null -> defaultModes[index]
                key.endsWith(".NullAction") -> QuickSlotMode.HIDDEN
                key.endsWith(".LikeAction") -> QuickSlotMode.LIKE
                key.endsWith(".ShuffleAction") -> QuickSlotMode.SHUFFLE
                key.endsWith(".RepeatAction") -> QuickSlotMode.REPEAT
                else -> QuickSlotMode.CUSTOM
            }
            quickSlotModes[index] = mode

            when (mode) {
                QuickSlotMode.HIDDEN -> {
                    panelButton.visibility = View.GONE
                    quickSlotUsesRealIcon[index] = false
                    panelButton.contentDescription = null
                }
                QuickSlotMode.LIKE -> {
                    // No heart where nothing outside the player can like the track.
                    panelButton.visibility = if (like.possible) View.VISIBLE else View.GONE
                    panelButton.setImageDrawable(like.drawable(this))
                    setQuickActionIconPadding(panelButton, remoteTemplate = like.playersIcon != null)
                    quickSlotUsesRealIcon[index] = false
                    panelButton.contentDescription = getString(R.string.quick_action_like)
                }
                QuickSlotMode.SHUFFLE -> {
                    panelButton.visibility = View.VISIBLE
                    panelButton.setImageResource(com.svartifoss.snfell.common.R.drawable.action_shuffle)
                    quickSlotUsesRealIcon[index] = false
                    panelButton.contentDescription = getString(R.string.quick_action_shuffle)
                }
                QuickSlotMode.REPEAT -> {
                    panelButton.visibility = View.VISIBLE
                    panelButton.setImageResource(com.svartifoss.snfell.common.R.drawable.action_repeat)
                    quickSlotUsesRealIcon[index] = false
                    panelButton.contentDescription = getString(R.string.quick_action_repeat)
                }
                QuickSlotMode.CUSTOM -> {
                    panelButton.visibility = View.VISIBLE
                    if (assigned?.icon != null) {
                        panelButton.setImageDrawable(assigned.icon)
                        quickSlotUsesRealIcon[index] = !assigned.iconTintable
                    } else {
                        // A missing icon must never inherit Like/Shuffle/Repeat merely because of
                        // its slot position: that promises a different action than the tap runs.
                        panelButton.setImageResource(
                                com.svartifoss.snfell.common.R.drawable.action_custom)
                        quickSlotUsesRealIcon[index] = false
                    }
                    panelButton.contentDescription = assigned?.title
                            ?: StandardActionTitles.get(this, key)
                }
                QuickSlotMode.SESSION -> {
                    panelButton.visibility = View.VISIBLE
                    quickSlotUsesRealIcon[index] = false
                    sessionSlotShowsAppIcon[index] = false
                    displayedSessionQuickActions.getOrNull(index)?.let {
                        quickSlotUsesRealIcon[index] = applySessionQuickIcon(panelButton, it)
                        sessionSlotShowsAppIcon[index] = quickSlotUsesRealIcon[index]
                        panelButton.contentDescription = sessionActionDescription(it)
                    }
                }
            }
        }

        // The wide row is always Up Next here. (Switching to the session layout stops the
        // equalizer itself, in configureUnavailableSessionQuickPanel.)
        quickPanelLongMode = QuickLongMode.UP_NEXT
        binding.quickActionUpNext.visibility = View.VISIBLE
        binding.quickActionUpNextIcon.setImageResource(
                commonR.drawable.ic_equalizer_bars_animated)
        quickActionUpNextUsesRealIcon = false
        syncUpNextEqualizerAnimation()
        binding.quickActionUpNextLabel.setText(R.string.quick_action_up_next)
        binding.quickActionUpNext.contentDescription = getString(R.string.quick_action_up_next)
        viewModel.customList.value?.let { updateUpNextPreview(it) }

        updateQuickActionButtonStates()
    }

    /** Notification actions use their exact rasterized icons; MediaSession fallback actions use
     * a recognizable local icon because their drawable resources live in the remote app. */
    private fun configureSessionQuickPanelButtons() {
        // Three fixed slots preserve a proper Wear touch target. The phone already caps the
        // payload and discards dislike; this watch-side filter is defensive for cached/older
        // states. Transport actions rank after app-specific toggles because the face already owns
        // play/skip, while a player exposing only transports still fills the available slots.
        val actions = sessionQuickActions
                .filterNot { it.semantic == "dislike" }
                .distinctBy { it.id }
                .sortedBy { quickActionDisplayRank(it.semantic) }
                .take(quickPanelViews.size)
        displayedSessionQuickActions = actions
        val (roundW, roundH, margin) =
                fittedRoundQuickSizes(actions.size.coerceIn(1, quickPanelViews.size))

        for ((index, panelButton) in quickPanelViews.withIndex()) {
            sizeRoundQuickButton(panelButton, roundW, roundH, margin, first = index == 0)
            val action = actions.getOrNull(index)
            if (action == null) {
                quickSlotModes[index] = QuickSlotMode.HIDDEN
                panelButton.setImageDrawable(null)
                panelButton.visibility = View.GONE
                quickSlotUsesRealIcon[index] = false
                sessionSlotShowsAppIcon[index] = false
                panelButton.contentDescription = null
            } else {
                quickSlotModes[index] = QuickSlotMode.SESSION
                panelButton.visibility = View.VISIBLE
                sessionSlotShowsAppIcon[index] = applySessionQuickIcon(panelButton, action)
                // Session icons are white templates now (see MediaNotificationActions), so let the
                // panel tint them to its chrome colour (dark on the light tonal panel) like the
                // rest of the glyphs, instead of leaving them raw white on a light surface.
                quickSlotUsesRealIcon[index] = false
                panelButton.contentDescription = sessionActionDescription(action)
            }
        }

        // Wide row: the queue shortcut, protected from being replaced by a media action.
        binding.quickActionUpNext.isEnabled = true
        binding.quickActionUpNext.isClickable = true
        binding.quickActionUpNext.visibility = View.VISIBLE
        clearQuickUpNextArtwork()
        quickPanelLongMode = QuickLongMode.UP_NEXT
        binding.quickActionUpNextIcon.setImageResource(
                commonR.drawable.ic_equalizer_bars_animated)
        quickActionUpNextUsesRealIcon = false
        syncUpNextEqualizerAnimation()
        binding.quickActionUpNextLabel.setText(R.string.quick_action_up_next)
        binding.quickActionUpNext.contentDescription = getString(R.string.quick_action_up_next)
        viewModel.customList.value?.let { updateUpNextPreview(it) }
        updateQuickActionButtonStates()
    }

    /** Display priority for a session quick-action slot: genuinely extra actions first, then
     * transport controls already represented by the face. Dislike has already been discarded. */
    private fun quickActionDisplayRank(semantic: String): Int = when (semantic) {
        "play", "pause", "previous", "next", "stop" -> 2
        else -> 0
    }

    /** Button width / height / inter-button margin such that [count] round quick-panel buttons
     *  (with their margins - see [sizeRoundQuickButton]'s first/end structure) fit the panel's
     *  usable width. The row used to always take the fixed XML size (58dp buttons, 8dp margins),
     *  which is wider than a 192dp screen minus the panel's 12dp side margins - the row overflowed
     *  and the first button drew clipped by the screen edge. Margins shrink before buttons do;
     *  whenever the screen has room, both dimensions retain the Wear OS 48dp minimum target. */
    private fun fittedRoundQuickSizes(count: Int): Triple<Int, Int, Int> {
        val density = resources.displayMetrics.density
        val xmlW = resources.getDimensionPixelSize(R.dimen.quick_action_button_width)
        val xmlH = resources.getDimensionPixelSize(R.dimen.quick_action_button_height)
        val defaultW = xmlW
        val defaultH = xmlH
        val minimumTarget = (48 * density).roundToInt()
        val available = (binding.contentFrame.width.takeIf { it > 0 }
                ?: resources.displayMetrics.widthPixels) - (16 * density).toInt()
        var margin = (8 * density).toInt()
        var width = defaultW
        if (count == 3) {
            // Match the measured width occupied by Up Next on every display size. Only the
            // horizontal dimension grows; height stays the fixed 52dp touch target below.
            if (count * width + margin * (count - 1) > available) {
                margin = (4 * density).toInt()
            }
            width = ((available - margin * (count - 1)) / count)
                    .coerceAtLeast((40 * density).toInt())
        } else if (count * width + margin * (count - 1) > available) {
            margin = (4 * density).toInt()
            width = (available - margin * (count - 1)) / count
            if (width < minimumTarget && available >= count * minimumTarget) {
                margin = if (count > 1) {
                    ((available - count * minimumTarget) / (count - 1)).coerceAtLeast(0)
                } else {
                    0
                }
                width = minimumTarget
            }
            width = width.coerceIn((40 * density).toInt(), defaultW)
        }
        // Width adapts to the round viewport, but height is a deliberate, stable touch target.
        // Scaling both axes made the top pills look shorter/smaller than Up Next on narrow
        // watches even though the user only asked for horizontal fitting.
        val height = maxOf(minimumTarget, defaultH)
        return Triple(width, height, margin)
    }

    private fun sizeRoundQuickButton(button: ImageView, width: Int, height: Int, margin: Int, first: Boolean) {
        val params = (button.layoutParams as? LinearLayout.LayoutParams)
                ?: LinearLayout.LayoutParams(width, height)
        params.width = width
        params.height = height
        params.marginStart = if (first) 0 else margin
        params.marginEnd = 0
        button.layoutParams = params
    }

    /** Sizes the three fixed quick-panel slots for the manual layout (fitted to the panel width -
     *  see [fittedRoundQuickSizes]) and removes any session-mode dynamic buttons. */
    private fun resetFixedQuickButtonSizes() {
        displayedSessionQuickActions = emptyList()
        val (w, h, margin) = fittedRoundQuickSizes(quickPanelViews.size)
        quickPanelViews.forEachIndexed { index, button ->
            sizeRoundQuickButton(button, w, h, margin, first = index == 0)
        }
    }

    /**
     * The user explicitly selected actions from the current media app. Showing the manual
     * defaults here would be a deceptive fallback, so keep one inert explanatory row until the
     * phone reports notification/MediaSession actions.
     */
    private fun configureUnavailableSessionQuickPanel() {
        displayedSessionQuickActions = emptyList()
        quickPanelViews.forEachIndexed { index, panelButton ->
            quickSlotModes[index] = QuickSlotMode.HIDDEN
            panelButton.setImageDrawable(null)
            panelButton.visibility = View.GONE
            quickSlotUsesRealIcon[index] = false
            sessionSlotShowsAppIcon[index] = false
        }
        (binding.quickActionUpNextIcon.drawable as? Animatable)?.stop()
        quickPanelLongMode = QuickLongMode.HIDDEN
        quickActionUpNextUsesRealIcon = false
        clearQuickUpNextArtwork()
        binding.quickActionUpNext.visibility = View.VISIBLE
        binding.quickActionUpNext.isEnabled = false
        binding.quickActionUpNext.isClickable = false
        binding.quickActionUpNextIcon.setImageResource(R.drawable.ic_queue_music)
        binding.quickActionUpNextLabel.setText(R.string.quick_actions_unavailable)
        binding.quickActionUpNextTrack.visibility = View.GONE
        binding.quickActionUpNext.contentDescription = getString(R.string.quick_actions_unavailable)
    }

    /** Uses the exact icon rasterized from the phone's media notification when available.
     *  Returns true when a real, already-colored bitmap was set (must not be re-tinted by
     *  [setQuickActionButtonActive]); false when the local monochrome fallback glyph was used
     *  instead (should be tinted like the rest of the panel chrome). */
    private fun applySessionQuickIcon(view: ImageView, action: MediaAction): Boolean {
        // Session mode is "From current media app": the user explicitly asked for the app's own
        // controls, so the app's rasterized notification icon wins whenever one exists. The local
        // semantic glyph (sessionQuickFallbackIcon) is only the fallback for actions that arrive
        // without a raster (MediaSession custom actions, whose drawables live in the remote app).
        // Inline from an older phone, or by key from one that sends each icon once (see
        // MediaAction.iconKey). A key whose bytes have not landed yet draws the glyph below until
        // they do, and actionIconsObserver then redraws the panel.
        val bytes = when {
            action.hasIconPng() && !action.iconPng.isEmpty -> action.iconPng.toByteArray()
            action.iconKey.isNotEmpty() -> viewModel.actionIcons.value?.get(action.iconKey)
            else -> null
        }
        val bitmap = if (bytes != null) {
            val cached = sessionQuickIconBitmaps[action.id]
            // A cached entry was already checked for visible pixels when it was decoded, and its
            // bytes are compared here, so it cannot have become blank. Re-scanning it was cheap
            // at 48px and is not at 128 - this runs for every session slot on every state change
            // while the panel is open.
            if (cached != null && cached.png.contentEquals(bytes)) {
                cached.bitmap
            } else {
                val decoded = SampledBitmaps.decode(bytes, SampledBitmaps.screenPx(resources))
                if (decoded != null && hasVisiblePixels(decoded)) {
                    sessionQuickIconBitmaps[action.id] = CachedSessionQuickIcon(bytes, decoded)
                    decoded
                } else {
                    decoded?.recycle()
                    sessionQuickIconBitmaps.remove(action.id)
                    null
                }
            }
        } else {
            sessionQuickIconBitmaps.remove(action.id)
            null
        }

        return if (bitmap != null) {
            view.setImageBitmap(bitmap)
            setQuickActionIconPadding(view, remoteTemplate = true)
            true
        } else {
            view.setImageResource(sessionQuickFallbackIcon(action))
            setQuickActionIconPadding(view, remoteTemplate = false)
            false
        }
    }

    /** Defensive counterpart of the phone-side raster check for cached payloads produced by an
     * older app version. Transparent PNG bytes are valid data but not a visible action icon.
     * One getPixels pass rather than per-pixel reads: the icons grew from 48px to 128px, and this
     * runs for every session action whenever the panel is rebuilt. */
    private fun hasVisiblePixels(bitmap: Bitmap): Boolean {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return false
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        return pixels.any { Color.alpha(it) > 12 }
    }

    /**
     * A rasterized player icon is a bitmap and this app's own glyphs are vectors, so they need
     * different fitting to come out the same size.
     *
     * CENTER_INSIDE never scales a bitmap *up*: the phone's raster was drawn at whatever pixel
     * size it arrived at, which put the player's own icons a quarter smaller than the system's
     * media controls show them, and smaller on a denser watch. FIT_CENTER fills the padded box in
     * both directions, which is also why the bitmap branch can afford more padding than the
     * vectors: 10dp of a 52dp button leaves the glyph at the 24dp the system draws.
     */
    private fun setQuickActionIconPadding(view: ImageView, remoteTemplate: Boolean) {
        val paddingDp = if (remoteTemplate) 10f else 13f
        val padding = (paddingDp * resources.displayMetrics.density).roundToInt()
        view.scaleType = if (remoteTemplate) {
            ImageView.ScaleType.FIT_CENTER
        } else {
            ImageView.ScaleType.CENTER_INSIDE
        }
        view.setPadding(padding, padding, padding, padding)
    }

    /** Our own glyph for a known action semantic, or null when the meaning is unknown. Drawing
     *  these instead of each app's rasterized icon is what keeps a given action (shuffle, like,
     *  ...) looking identical across every music app and both delivery paths. */
    private fun localGlyphForSemantic(semantic: String): Int? = when (semantic) {
        "like" -> com.svartifoss.snfell.common.R.drawable.action_like
        "shuffle" -> com.svartifoss.snfell.common.R.drawable.action_shuffle
        "repeat" -> com.svartifoss.snfell.common.R.drawable.action_repeat
        "previous" -> com.svartifoss.snfell.common.R.drawable.action_skip_prev
        "next" -> com.svartifoss.snfell.common.R.drawable.action_skip_next
        "seek_backward" -> com.svartifoss.snfell.common.R.drawable.action_replay_10
        "seek_forward" -> com.svartifoss.snfell.common.R.drawable.action_forward_10
        "pause" -> com.svartifoss.snfell.common.R.drawable.action_pause
        "play" -> com.svartifoss.snfell.common.R.drawable.action_play
        "stop" -> com.svartifoss.snfell.common.R.drawable.action_stop
        "queue" -> R.drawable.ic_queue_music
        else -> null
    }

    /** Never expose publisher-internal action ids (often hashes/UUIDs) to accessibility. */
    private fun sessionActionDescription(action: MediaAction): String {
        action.label.takeIf { it.isNotBlank() }?.let { return it }
        return getString(
                when (action.semantic) {
                    "like" -> R.string.quick_action_like
                    "shuffle" -> R.string.quick_action_shuffle
                    "repeat" -> R.string.quick_action_repeat
                    "previous" -> R.string.action_name_skip_prev
                    "next" -> R.string.action_name_skip_next
                    "pause" -> R.string.action_name_pause
                    "play" -> R.string.action_name_play
                    "stop" -> R.string.action_name_stop
                    "queue" -> R.string.quick_action_up_next
                    else -> R.string.action_name_custom
                }
        )
    }

    private fun sessionQuickFallbackIcon(action: MediaAction): Int {
        localGlyphForSemantic(action.semantic)?.let { return it }
        val hint = "${action.id} ${action.label}".lowercase()
        return when {
            listOf("like", "favorite", "favourite", "heart", "thumb", "curtir", "gostei")
                    .any { hint.contains(it) } ->
                com.svartifoss.snfell.common.R.drawable.action_like
            hint.contains("shuffle") || hint.contains("random") ||
                    hint.contains("aleat") || hint.contains("embaralh") ->
                com.svartifoss.snfell.common.R.drawable.action_shuffle
            hint.contains("repeat") || hint.contains("loop") || hint.contains("repet") ->
                com.svartifoss.snfell.common.R.drawable.action_repeat
            hint.contains("previous") || hint.contains("prev") || hint.contains("back") ||
                    hint.contains("anterior") ->
                com.svartifoss.snfell.common.R.drawable.action_skip_prev
            hint.contains("next") || hint.contains("skip") || hint.contains("forward") ||
                    hint.contains("próxim") || hint.contains("proxim") ->
                com.svartifoss.snfell.common.R.drawable.action_skip_next
            hint.contains("pause") || hint.contains("pausar") ->
                com.svartifoss.snfell.common.R.drawable.action_pause
            hint.contains("play") || hint.contains("tocar") || hint.contains("reproduzir") ->
                com.svartifoss.snfell.common.R.drawable.action_play
            else -> com.svartifoss.snfell.common.R.drawable.action_custom
        }
    }

    /** Starts/stops the Up Next equalizer (see ic_equalizer_bars_animated.xml) to match playback
     *  - a no-op unless the icon is actually showing that drawable right now, so this is safe to
     *  call from the music-state observer on every tick without checking the panel mode first. */
    private fun syncUpNextEqualizerAnimation() {
        val drawable = binding.quickActionUpNextIcon.drawable as? Animatable ?: return
        if (isMusicPlaying && WatchMotion.decoration) {
            if (!drawable.isRunning) drawable.start()
        } else {
            drawable.stop()
        }
    }

    private fun clearQuickUpNextArtwork() {
        binding.quickActionUpNextArtwork.setImageDrawable(null)
        binding.quickActionUpNextArtwork.visibility = View.GONE
        binding.quickActionUpNextIcon.visibility = View.VISIBLE
        // applyListRowArtworkSize replaces the pill's padding with the cover inset on every side;
        // the glyph shown here wants the text keyline back, or it sits further left and tighter
        // than every other row's icon on the next pass.
        applyUpNextTextPadding()
    }

    /**
     * The Up Next pill's padding when it is showing text and a glyph rather than a cover: a text
     * keyline at the start and enough vertical room for the label/track pair.
     *
     * One function because two places set it - the panel layout pass and [clearQuickUpNextArtwork] -
     * and because [applyListRowArtworkSize] deliberately overrides it when a cover is present. Two
     * copies of these numbers would drift the moment one of them was tuned.
     */
    private fun applyUpNextTextPadding() {
        val d = resources.displayMetrics.density
        val compact = usesTransportQuickStack()
        val vertical = if (compact) QuickPanelGeometry.STACK_NEXT_VERTICAL_DP else UP_NEXT_TEXT_PADDING_VERTICAL_DP
        val start = if (compact) QuickPanelGeometry.STACK_NEXT_SIDE_DP else UP_NEXT_TEXT_PADDING_START_DP
        val end = if (compact) QuickPanelGeometry.STACK_NEXT_SIDE_DP else UP_NEXT_TEXT_PADDING_END_DP
        binding.quickActionUpNext.setPadding(
                (start * d).roundToInt(),
                (vertical * d).roundToInt(),
                (end * d).roundToInt(),
                (vertical * d).roundToInt())
    }

    private fun usesTransportQuickStack(): Boolean = screenFace in TransportRow.faces &&
            quickPanelLayout == "stacked" && quickPanelBlocks == null

    private fun onQuickPanelButtonClicked(index: Int) {
        val pressed = quickPanelViews[index]
        if (quickSlotModes[index] == QuickSlotMode.LIKE ||
                quickSlotModes[index] == QuickSlotMode.SESSION &&
                displayedSessionQuickActions.getOrNull(index)?.semantic == "like" && like.possible) {
            likeTrack(seen = true, button = pressed)
            return
        }
        buzz()
        when (quickSlotModes[index]) {
            QuickSlotMode.LIKE -> Unit
            QuickSlotMode.SHUFFLE -> viewModel.sendQuickAction("shuffle")
            QuickSlotMode.REPEAT -> viewModel.sendQuickAction("repeat")
            QuickSlotMode.SESSION -> displayedSessionQuickActions.getOrNull(index)?.let {
                viewModel.sendQuickAction("session:${it.id}")
            }
            QuickSlotMode.CUSTOM -> {
                // Custom actions usually navigate somewhere (playlist, menu, queue...) -
                // close the panel first so the result isn't hidden behind it.
                hideOverlay()
                viewModel.executeAction(
                        ButtonInfo(false, QuickPanelButtons.ALL_SLOTS[index], GESTURE_SINGLE_TAP))
            }
            QuickSlotMode.HIDDEN -> Unit
        }
    }

    private fun screenButtonViews(): List<Pair<Int, ImageView>> = listOf(
            ScreenButtons.SLOT_1 to binding.screenButton1,
            ScreenButtons.SLOT_2 to binding.screenButton2,
            ScreenButtons.SLOT_3 to binding.screenButton3
    )

    /** Compose layouts reserve their lower chrome for shortcuts, so their mini buttons use a
     * compact bezel row instead of the Classic face's larger, user-positioned overlay. This
     * keeps the row away from play controls without shrinking artwork or changing typography. */
    private fun configureScreenButtonsGeometry() {
        val density = resources.displayMetrics.density
        val compact = screenFace in composeFaces
        var baseW = if (compact) 46f else 52f
        var baseH = if (compact) 38f else 42f

        when (screenButtonsShape) {
            in MiniButtonCorners.EQUAL_ASPECT -> {
                baseW = if (compact) 38f else 42f
                baseH = if (compact) 38f else 42f
            }
            "pill_wide_small", "rounded_rect_small" -> {
                baseW = if (compact) 56f else 62f
                baseH = if (compact) 38f else 42f
            }
            "pill_wide_medium", "rounded_rect_medium" -> {
                baseW = if (compact) 66f else 72f
                baseH = if (compact) 38f else 42f
            }
            "pill_wide_large", "rounded_rect_large" -> {
                baseW = if (compact) 76f else 82f
                baseH = if (compact) 38f else 42f
            }
            "pill_wide_xlarge" -> {
                baseW = if (compact) 86f else 92f
                baseH = if (compact) 38f else 42f
            }
        }
        val visibleButtons = screenButtonViews().map { it.second }
                .filter { it.visibility == View.VISIBLE }
        val visibleCount = visibleButtons.size

        // Classic has a large, centered metadata block and therefore cannot use the same
        // one-size-fits-all row as the lower-chrome Compose faces. Make the controls themselves
        // adapt to the number of configured actions: one keeps the requested shape, two use a
        // 40dp band, and three use a 36dp band. Wide/legacy shapes remain supported, but
        // their width is clamped instead of allowing a 210-276dp row to overflow a 192dp watch.
        // Compose geometry deliberately remains unchanged.
        var gapDp = if (visibleCount == 2) 16f else 12f
        if (!compact && visibleCount > 0) {
            val contentWidthPx = binding.contentFrame.width.takeIf { it > 0 }
                    ?: resources.displayMetrics.widthPixels
            val contentWidthDp = contentWidthPx / density
            val equalAspectShape = screenButtonsShape in MiniButtonCorners.EQUAL_ASPECT

            when (visibleCount) {
                2 -> {
                    baseH = minOf(baseH, 42f)
                    gapDp = 16f
                    val maxRowWidth = minOf(contentWidthDp * 0.78f, 150f)
                            .coerceAtLeast(80f)
                    val maxButtonWidth = ((maxRowWidth - gapDp) / 2f).coerceAtLeast(32f)
                    baseW = if (equalAspectShape) baseH else minOf(baseW, maxButtonWidth)
                }
                3 -> {
                    baseH = minOf(baseH, 40f)
                    gapDp = 12f
                    val maxRowWidth = minOf(contentWidthDp * 0.84f, 164f)
                            .coerceAtLeast(108f)
                    val maxButtonWidth = ((maxRowWidth - gapDp * 2f) / 3f)
                            .coerceAtLeast(32f)
                    baseW = if (equalAspectShape) baseH else minOf(baseW, maxButtonWidth)
                }
                else -> {
                    // A single archived extra-wide shape is harmless while it fits; constrain it
                    // only on unusually narrow displays rather than silently changing its look.
                    baseW = minOf(baseW, (contentWidthDp - 12f).coerceAtLeast(30f))
                }
            }
        }

        val placement = MiniButtonPlacement.fromPreference(screenButtonsCurveStyle)
        glanceMiniRow = null
        if (screenFace in TransportRow.faces) {
            val metrics = resources.displayMetrics
            val content = binding.contentFrame
            val screenDp = minOf(content.width.takeIf { it > 0 } ?: metrics.widthPixels,
                    content.height.takeIf { it > 0 } ?: metrics.heightPixels) / density
            val glance = screenFace == TransportRow.GLANCE && visibleCount > 0
            val counts = viewModel.miniButtonCounts.value
            val timeRows = TransportRow.timeRowCounts(counts?.playing ?: 0, counts?.paused ?: 0,
                    miniButtonsMode, trackTimeMode, placement)
            // Not only the rows the time appears above: a row that rested higher while the time is
            // hidden would move on every pause.
            fun glanceRow(count: Int) = TransportRow.glanceMiniRow(screenDp, count, baseW, baseH,
                    screenButtonsShape, placement, resources.configuration.isScreenRound,
                    withTime = timeRows.isNotEmpty())
            val bottomRow = if (glance && !placement.isRail) glanceRow(visibleCount) else null
            glanceMiniRow = bottomRow
            if (screenFace == TransportRow.GLANCE) {
                val rows = timeRows.map { count ->
                    if (count == visibleCount && bottomRow != null) bottomRow else glanceRow(count)
                }
                updateFaceState { it.copy(glanceTimeRows = rows) }
            }
            val size = when {
                bottomRow != null -> bottomRow.size
                glance -> TransportRow.glanceRailMiniSize(screenDp, visibleCount, placement,
                        TransportRow.MiniSize(baseW, baseH, gapDp), resources.configuration.isScreenRound)
                else -> TransportRow.miniSize(screenDp, visibleCount, baseW, baseH, gapDp)
            }
            baseW = size.width
            baseH = size.height
            gapDp = size.gap
        }

        val buttonWidth = (baseW * density).roundToInt()
        val buttonHeight = (baseH * density).roundToInt()
        // This is the complete visual gap between adjacent buttons. Previously both the end of
        // one button and the start of the next received the same margin, doubling the intended
        // spacing (16dp for three buttons and 26dp for two). A single start margin keeps the row
        // compact and makes the geometry below describe what is actually drawn.
        val gap = (gapDp * density).roundToInt()

        for ((_, button) in screenButtonViews()) {
            val params = button.layoutParams as ViewGroup.MarginLayoutParams
            val visibleIndex = visibleButtons.indexOf(button)
            params.width = buttonWidth
            params.height = buttonHeight
            params.marginStart = if (visibleIndex > 0) gap else 0
            params.marginEnd = 0
            button.layoutParams = params
        }

        val rowParams = binding.screenButtonsRow.layoutParams as ViewGroup.MarginLayoutParams
        // Position is fully automatic (there is no user offset preference): sit the row as low as
        // possible while keeping the whole row inside a round screen, so it hugs the bottom of the
        // player's space instead of floating high. repositionScreenButtonsRow then slides it up
        // only as far as it must to clear the track text.
        val isCurved = resources.configuration.isScreenRound && placement.followsCurve
        val effectiveCount = if (isCurved) 1 else visibleButtons.size
        autoBottomMarginPx = autoRowBottomMarginPx(effectiveCount, buttonWidth, gap)
        // A rail is centred on the screen and owns its own bounds - applying the bottom-row margin
        // here would shove it off centre on the next size pass, undoing the placement.
        if (glanceMiniRow != null) {
            applyScreenButtonsRowBounds(placement)
        } else if (!placement.isRail) {
            rowParams.bottomMargin = autoBottomMarginPx
            binding.screenButtonsRow.layoutParams = rowParams
        }
    }

    /** Lowest round-safe resting margin for the mini-button row: the smallest gap from the bottom
     *  edge at which the full row (its widest, lowest corners) still fits inside the circular
     *  display, plus a small breathing inset. Square screens just use a flat inset. */
    private fun autoRowBottomMarginPx(visibleCount: Int, buttonWidthPx: Int, gapPx: Int): Int {
        val density = resources.displayMetrics.density
        if (visibleCount <= 0 || !resources.configuration.isScreenRound) {
            return (16 * density).roundToInt()
        }
        val rowWidthPx = visibleCount * buttonWidthPx + (visibleCount - 1) * gapPx
        val content = binding.contentFrame
        val radius = minOf(
                content.width.takeIf { it > 0 } ?: resources.displayMetrics.widthPixels,
                content.height.takeIf { it > 0 } ?: resources.displayMetrics.heightPixels) / 2f
        val halfWidth = rowWidthPx / 2f
        if (radius <= halfWidth) {
            return (16 * density).roundToInt()
        }
        // Bottom corners at (±rowWidth/2, radius - m) must stay within the circle:
        // (rowWidth/2)^2 + (radius - m)^2 <= radius^2  ->  m >= radius - sqrt(radius^2 - halfWidth^2)
        // Keep a small optical inset beyond the bare round-safe minimum. Six dp leaves the row
        // close to the bezel without letting antialiased/rotated corners touch the screen edge.
        val minMargin = radius - kotlin.math.sqrt(radius * radius - halfWidth * halfWidth)
        return (minMargin + 6 * density).roundToInt()
    }

    /** Round-safe bottom margin for an already measured/scaled visual width. Unlike the legacy
     *  count helper above, an over-wide value is clamped to the circle instead of falling back to
     *  16dp and placing its corners outside the display. */
    private fun autoRowBottomMarginForWidthPx(rowWidthPx: Float): Int {
        val density = resources.displayMetrics.density
        if (!resources.configuration.isScreenRound) {
            return (16f * density).roundToInt()
        }
        val content = binding.contentFrame
        val radius = minOf(
                content.width.takeIf { it > 0 } ?: resources.displayMetrics.widthPixels,
                content.height.takeIf { it > 0 } ?: resources.displayMetrics.heightPixels) / 2f
        if (radius <= 1f) return (16f * density).roundToInt()

        val halfWidth = (rowWidthPx / 2f).coerceIn(0f, radius - 1f)
        val minMargin = radius - kotlin.math.sqrt(radius * radius - halfWidth * halfWidth)
        return (minMargin + 6f * density).roundToInt()
    }

    /** Shared by the View row and the buttons hosted inside a Compose face. */
    private fun performMiniButton(slot: Int, longPress: Boolean): Boolean = if (longPress) {
        hold(ButtonInfo(false, slot, GESTURE_LONG_TAP))
    } else {
        runControl(ButtonInfo(false, slot, GESTURE_SINGLE_TAP))
    }

    /** Shows each configured mini-button slot with its action's icon and hides the rest; the
     *  whole row collapses when nothing is configured, so the screen looks exactly like before
     *  this feature existed. A slot with only a long-press action still shows that icon. */
    private fun updateScreenButtons(config: WatchActionConfigProvider) {
        val visibleButtons = ArrayList<ImageView>(3)
        val faceButtons = ArrayList<FaceMiniButton>(ScreenButtons.ALL_SLOTS.size)

        for ((slotCode, slotView) in screenButtonViews()) {
            val tapAction = config.getAction(ButtonInfo(false, slotCode, GESTURE_SINGLE_TAP))
            val longAction = config.getAction(ButtonInfo(false, slotCode, GESTURE_LONG_TAP))
            val displayedAction = tapAction ?: longAction

            if (displayedAction == null) {
                slotView.visibility = View.GONE
                screenButtonIconTintable.remove(slotCode)
                faintScreenButtons -= slotCode
            } else {
                val description = displayedAction.title
                        ?: StandardActionTitles.get(this, displayedAction.key)
                slotView.visibility = View.VISIBLE
                slotView.setImageDrawable(displayedAction.icon)
                screenButtonIconTintable[slotCode] = displayedAction.iconTintable
                screenButtonIconInk[slotCode] = displayedAction.iconInk
                if (displayedAction.possible) faintScreenButtons -= slotCode else faintScreenButtons += slotCode
                slotView.contentDescription = description
                visibleButtons.add(slotView)
                // The same slot, its same icon and its same description, in a form a Compose face
                // can draw. Built here rather than in the face so both paths read one config.
                faceButtons += FaceMiniButton(
                        slotCode = slotCode,
                        icon = displayedAction.icon?.toFaceIcon(),
                        iconTintable = displayedAction.iconTintable,
                        iconInk = displayedAction.iconInk,
                        description = description)
            }
        }

        configuredMiniButtons = faceButtons
        screenButtonsConfigured = visibleButtons.isNotEmpty()
        configureScreenButtonsGeometry()
        styleScreenButtons()
        syncScreenButtonsVisibility()
    }

    /** Whether the theme has the mini buttons on the always-on screen, with what plays right now. */
    private fun ambientMiniButtons(): Boolean = AodMiniButtons.isShown(
            aodShowMiniButtons,
            hasActiveMiniButtons(screenButtonsConfigured, faceState.value.idle, miniButtonsEnabledNow()),
            screenButtonsOpacity)

    /** Whether they have the bottom of it, where Up Next and the lower end of the ring are otherwise. */
    private fun ambientBottomRow(): Boolean = ambientMiniButtons() &&
            !MiniButtonPlacement.fromPreference(screenButtonsCurveStyle).isRail

    /** How visible the row is as a whole. The always-on screen has a brightness of its own, and the
     *  theme's opacity only says there whether the row is shown ([AodMiniButtons.isShown]). */
    private fun miniButtonsRowAlpha(): Float =
            if (inAmbient) effectiveAodIntensity() else screenButtonsOpacity

    /** Central visibility contract for every playback/AOD/overlay transition. Paused-track actions
     * stay visible, while the truly empty idle screen remains uncluttered. [inAmbient] is read and
     * not AmbientLifecycleObserver, which may still report ambient from inside its exit callback.
     * With [keepPlace] a row that is already shown stays where it is. */
    private fun syncScreenButtonsVisibility(keepPlace: Boolean = false) {
        val miniButtonsEnabled = miniButtonsEnabledNow()
        val active = hasActiveMiniButtons(
                screenButtonsConfigured, faceState.value.idle, miniButtonsEnabled)
        val onAmbient = ambientMiniButtons()
        val visible = shouldShowMiniButtons(
                configured = screenButtonsConfigured,
                idle = faceState.value.idle,
                ambient = inAmbient,
                overlayActive = overlayActive,
                enabledForFace = miniButtonsEnabled,
                onAmbient = onAmbient)
        // A face that hosts the row draws these buttons itself, so the shared View row must not
        // also draw them - that double render is the overlap this exists to fix. Everything else
        // about the row's activation is untouched: the Up Next pill and the faces' lower-chrome
        // reservation still read `active`, because the buttons are on screen either way.
        val hostedByFace = MiniButtonPlacement.isHostedByFace(
                if (inAmbient) effectiveAodStyle() else screenFace)
        publishHostedMiniButtons(active && (!inAmbient || onAmbient) && hostedByFace)
        val wasVisible = binding.screenButtonsRow.visibility == View.VISIBLE
        // Newly shown: keep it transparent until repositionScreenButtonsRow has placed it. The row
        // is laid out at its default XML position first and only nudged into place in a later post,
        // so drawing it in between flashed the outer icons clipped by the round bezel. Alpha 0 lets
        // it measure without being seen; the reposition sets alpha back to 1.
        if (visible && !wasVisible) {
            binding.screenButtonsRow.alpha = 0f
        }
        binding.screenButtonsRow.visibility =
                if (visible && !hostedByFace) View.VISIBLE else View.GONE

        // Curated/Expressive faces reserve their lower chrome only for a row that can actually
        // appear. Only the empty idle state restores their default lower composition.
        // The awake Up Next pill fills that same bottom band, so it shows only when the row does
        // not (and never on the empty idle screen) - and only on a face that draws it, or the
        // faces would reserve the band for a pill nobody paints (see FaceElements.UP_NEXT_PILL_FACES).
        val pillVisible = showUpNextPillPref && !active && !faceState.value.idle &&
                FaceElements.drawsUpNextPill(screenFace)
        updateFaceState { state ->
            state.copy(
                    showDefaultBottomPills = !active,
                    transportRail = if (active && screenFace in TransportRow.faces) {
                        TransportRow.rail(MiniButtonPlacement.fromPreference(screenButtonsCurveStyle),
                                configuredMiniButtons.size)
                    } else null,
                    // The faces read miniButtonsTopFraction to keep the track time / lower content
                    // clear of whatever occupies the bottom band. The pill takes the same band the
                    // mini-button row would (BottomCenter, padding .07, height ~.25 of the screen),
                    // so reserve its top edge (~.66) - otherwise the track time drew behind it.
                    miniButtonsTopFraction = when {
                        active -> state.miniButtonsTopFraction
                        pillVisible -> AWAKE_PILL_TOP_FRACTION
                        else -> 1f
                    },
                    showUpNextPill = pillVisible,
                    ambientRow = ambientBottomRow(),
                    // The buttons take its place wherever they are, as on the player.
                    ambientShowPills = aodShowPills && !onAmbient)
        }
        if (inAmbient) syncAmbientExtras()
        if (visible && !(keepPlace && wasVisible)) {
            binding.screenButtonsRow.post { repositionScreenButtonsRow() }
        }
    }

    /**
     * What the always-on screen has besides its layout, see [AmbientExtras]: the buttons at its foot
     * and what stands by the time. Called whenever one of the things they depend on may have changed,
     * and at least once a minute.
     */
    private fun syncAmbientExtras() {
        val style = effectiveAodStyle()
        val metrics = resources.displayMetrics
        val screenDp = minOf(metrics.widthPixels, metrics.heightPixels) / metrics.density
        val largeClock = AodStandaloneStyles.hasOwnClock(style)
        val song = faceState.value.song
        // Every other screen with the name of the song writes "Paused" in the place of the artist.
        val saysPaused = !largeClock && style != FACE_METADATA && aodShowTrackInfo
        val notes = if (!aodShowClock) AodClockNotes.NONE else AodClockNotes.of(
                paused = song != null && !faceState.value.playing && !saysPaused,
                showDate = aodShowDate,
                now = java.util.Date(),
                battery = if (aodShowBattery) AodClockNotes.batteryOf(this) else null)
        val buttons = song != null &&
                AodTransportRow.isShown(style, aodShowTransport, aodShowPills, ambientMiniButtons())
        val clock = binding.ambientClock
        val smallClock = if (largeClock || notes.isEmpty) null else AmbientSmallClock(
                width = clock.paint.measureText(clock.text.toString()) / metrics.density,
                baseline = (clock.paddingTop - clock.paint.fontMetrics.ascent) / metrics.density,
                size = clock.textSize / metrics.density)
        updateFaceState {
            it.copy(
                    ambientTransportTop = if (!buttons) null else AodTransportRow.topFraction(
                            screenDp, resources.configuration.isScreenRound),
                    ambientCoverBehind = coverIsBehindAmbient(),
                    ambientClockNotes = notes,
                    ambientSmallClock = smallClock)
        }
        placeClassicAmbient()
    }

    /** Classic is made of Views, and its always-on screen ends above the buttons at the foot of it as
     *  every other one does, see [AmbientRoom]. Nothing of it is moved on the player. */
    private fun placeClassicAmbient() {
        val block = binding.classicTextBlock
        val height = binding.contentFrame.height.toFloat()
        val rowTop = faceState.value.ambientTransportTop
        val lines = listOf(binding.textArtist, binding.textTitle).filter { it.isShown && it.height > 0 }
        val place = if (!inAmbient || rowTop == null || height <= 0f || lines.isEmpty()) {
            AmbientRoom.WHOLE
        } else {
            val drawn = lines.map { line ->
                Rect(0, 0, line.width, line.height).also { block.offsetDescendantRectToMyCoords(line, it) }
            }
            AmbientRoom.fit((block.top + drawn.minOf { it.top }) / height,
                    (block.top + drawn.maxOf { it.bottom }) / height, rowTop)
        }
        block.pivotX = block.width / 2f
        block.pivotY = -block.top.toFloat()
        block.translationY = place.shift * height
        block.scaleX = place.scale
        block.scaleY = place.scale
    }

    /** Smart vertical placement for the mini buttons. Classic's title/artist/time block is an
     *  immutable centered layer: this method measures it only as an obstacle and adapts the row,
     *  never the metadata. The row rests as low as the bezel and bottom quadrant allow, then
     *  scales down around its bottom edge when a tall text block needs more room. */
    private fun repositionScreenButtonsRow() {
        val row = binding.screenButtonsRow
        val content = binding.contentFrame
        if (row.visibility != View.VISIBLE || row.height == 0 || content.height == 0) {
            return
        }

        glanceMiniRow?.let { layout ->
            applyGlanceMiniRow(layout)
            return
        }

        if (MiniButtonPlacement.fromPreference(screenButtonsCurveStyle).isRail) {
            // Nothing to dodge and nothing to lift: a rail is placed absolutely against the bezel
            // and occupies no bottom band. Report the band as free so the faces underneath use the
            // full height instead of reserving room for a row that is no longer there.
            applyScreenButtonsCurvature()
            if (row.alpha != miniButtonsRowAlpha()) {
                row.alpha = miniButtonsRowAlpha()
            }
            updateFaceState { state ->
                if (abs(state.miniButtonsTopFraction - RAIL_TOP_FRACTION) < .002f) {
                    state
                } else {
                    state.copy(miniButtonsTopFraction = RAIL_TOP_FRACTION)
                }
            }
            return
        }

        val density = resources.displayMetrics.density
        val gapPx = 6 * density

        val contentLoc = IntArray(2).also { content.getLocationInWindow(it) }
        val viewLoc = IntArray(2)

        // Bottom of the lowest visible line of the centered text block - only meaningful for
        // Classic's static View text, which the row must dodge. Compose faces have no equivalent
        // fixed block to measure (the View-based text block is GONE, and reading its last
        // measured geometry only made the row jump according to stale Classic text); their own
        // content instead reads the resulting miniButtonsTopFraction below and keeps itself clear
        // of wherever the row ends up (see NowPlayingFaceState.miniButtonsTopFraction and
        // CuratedPlayerFaces.TrackFooter), so the row here settles at its preferred offset
        // without chasing a synthetic measurement.
        val textBottom = if (screenFace in composeFaces) {
            null
        } else {
            listOf(binding.textArtist, binding.textTitle, binding.textPlaybackTime)
                    .filter { it.visibility == View.VISIBLE && it.height > 0 }
                    .maxOfOrNull {
                        it.getLocationInWindow(viewLoc)
                        (viewLoc[1] + it.height - contentLoc[1]).toFloat()
                    }
        }

        // Clear the bottom quadrant only when it is really drawn. Compose covers the old View
        // chrome, Hidden has alpha 0, and an unconfigured quadrant has no drawable.
        val bottomIconDrawn = screenFace !in composeFaces &&
                binding.iconBottom.visibility == View.VISIBLE &&
                binding.iconBottom.alpha > 0f &&
                binding.iconBottom.drawable != null
        val iconBottomLimit = if (bottomIconDrawn) {
            binding.iconBottom.getLocationInWindow(viewLoc)
            viewLoc[1] - contentLoc[1] - gapPx
        } else {
            Float.POSITIVE_INFINITY
        }

        // Where the static layout put the row (its automatic bottom margin).
        val baseBottom = (content.height -
                (row.layoutParams as ViewGroup.MarginLayoutParams).bottomMargin).toFloat()

        val visibleButtons = screenButtonViews().map { it.second }
                .filter { it.visibility == View.VISIBLE && it.width > 0 && it.height > 0 }
        if (visibleButtons.isEmpty()) return

        // Curvature is established before calculating the visible extent. Its padding is only a
        // touch-bounds reserve; maxRise is the part that is actually painted above the buttons.
        val maxRise = applyScreenButtonsCurvature()
        val buttonHeight = visibleButtons.maxOf { it.height }.toFloat()
        val buttonWidth = visibleButtons.maxOf { it.width }.toFloat()
        val rowWidth = row.width.toFloat().coerceAtLeast(buttonWidth)
        val isCurved = resources.configuration.isScreenRound && screenButtonsCurveStyle != "flat"

        // Guard against old extra-wide persisted shapes and very small displays even before the
        // vertical collision calculation. Classic already receives count-aware LayoutParams in
        // configureScreenButtonsGeometry; this is the final measured-size safety net.
        val horizontalInset = 6f * density
        val minimumScale = if (screenFace in composeFaces) 0.45f else 0.78f
        val horizontalScale = ((content.width - horizontalInset * 2f) / rowWidth)
                .coerceIn(minimumScale, 1f)
        var scale = horizontalScale
        var bottom = baseBottom

        // Scaling makes a row narrower and therefore lets it rest lower on a round bezel. Iterate
        // a few times because that lower resting line in turn gives Classic more vertical room.
        repeat(4) {
            val safeWidth = (if (isCurved) buttonWidth else rowWidth) * scale
            val safeBottom = (content.height - autoRowBottomMarginForWidthPx(safeWidth)).toFloat()
            bottom = minOf(safeBottom, iconBottomLimit)

            val requiredTop = textBottom?.plus(gapPx)
            if (requiredTop != null) {
                val unscaledVisualExtent = buttonHeight + maxRise
                val availableHeight = (bottom - requiredTop).coerceIn(0f, Float.POSITIVE_INFINITY)
                scale = minOf(scale, availableHeight / unscaledVisualExtent)
                        .coerceIn(minimumScale, 1f)
            }
        }

        // Re-evaluate the resting line once with the final scale from the loop.
        val safeWidth = (if (isCurved) buttonWidth else rowWidth) * scale
        bottom = minOf(
                (content.height - autoRowBottomMarginForWidthPx(safeWidth)).toFloat(),
                iconBottomLimit)

        row.translationY = bottom - baseBottom
        row.pivotX = row.width / 2f
        row.pivotY = row.height.toFloat()
        row.scaleX = scale
        row.scaleY = scale
        // Now placed: reveal it (syncScreenButtonsVisibility hid it at alpha 0 to avoid a flash of
        // the un-positioned row). Restore the user's configured opacity, not a hardcoded 1.
        if (row.alpha != miniButtonsRowAlpha()) {
            row.alpha = miniButtonsRowAlpha()
        }

        val effectiveTop = bottom - (buttonHeight + maxRise) * scale
        val topFraction = (effectiveTop / content.height).coerceIn(.20f, .95f)
        updateFaceState { state ->
            if (abs(state.miniButtonsTopFraction - topFraction) < .002f) {
                state
            } else {
                state.copy(miniButtonsTopFraction = topFraction)
            }
        }
    }

    /**
     * Optional curved arrangement (the "Mini buttons curve" phone setting): each side button
     * is raised by exactly how much the round screen's edge rises at its horizontal position
     * (R - sqrt(R² - dx²), i.e. constant vertical distance to the bezel at any row depth), and
     * depending on the style also rotated toward the circle's tangent - "arc" keeps the pills
     * upright, "curved_soft" applies half the tangent angle, "curved" the full angle. The row
     * gets top padding for the raised buttons so they stay inside its touch bounds (parents
     * only dispatch touches within child bounds), and clipping is cleared all the way up to the
     * content frame ([clearScreenButtonsClipping]) so rotated pill corners aren't shaved. No-op
     * (flat row) when set to "flat" or on square screens.
     */
    private fun applyScreenButtonsCurvature(): Float {
        val row = binding.screenButtonsRow
        val buttons = screenButtonViews().map { it.second }
        val visibleButtons = buttons.filter { it.visibility == View.VISIBLE }

        val requested = MiniButtonPlacement.fromPreference(screenButtonsCurveStyle)
        applyScreenButtonsRowBounds(requested)
        if (requested.isRail) {
            return applyScreenButtonsRail(requested, visibleButtons)
        }
        // Leaving a rail: the pills carry horizontal offsets no bottom-row pass would clear.
        for (button in buttons) {
            button.translationX = 0f
        }

        val placement = MiniButtonPlacement.fromPreference(screenButtonsCurveStyle)
        val tiltFraction = placement.tiltFraction

        if (!placement.followsCurve || !resources.configuration.isScreenRound) {
            for (button in buttons) {
                button.translationX = 0f
                button.translationY = 0f
                button.rotation = 0f
            }
            if (row.paddingTop != 0) {
                row.setPadding(0, 0, 0, 0)
            }
            return 0f
        }

        val content = binding.contentFrame
        val radius = minOf(content.width, content.height) / 2f
        if (radius <= 0 || row.width == 0) {
            return 0f
        }

        clearScreenButtonsClipping()

        // Two passes: first work out every button's rise/rotation WITHOUT touching the views, so
        // maxRise (and therefore the row's top padding) is known and applied *before* any button
        // is actually moved. Applying translationY per-button inside the same pass that was still
        // accumulating maxRise used to move the raised (elevated) buttons into a top area whose
        // padding wasn't reserved yet on that pass - on a round screen with clipToPadding already
        // false this could render a button poking above the row's still-too-short bounds, reading
        // as a wrongly elevated middle button and clipped-looking side buttons until a later pass
        // (if any) caught up.
        data class Placement(val button: ImageView, val rise: Float, val rotation: Float)
        val placements = ArrayList<Placement>(buttons.size)
        var maxRise = 0f
        for (button in buttons) {
            if (button.visibility != View.VISIBLE || button.width == 0) {
                continue
            }

            val buttonCenterX = layoutCenterInContent(button).x
            val dx = buttonCenterX - content.width / 2f
            val clampedDx = dx.coerceIn(-radius + 1f, radius - 1f)

            // For side buttons, calculate the natural rise at the outer edge of the button
            // to ensure it clears the circular bezel.
            val buttonWidth = button.width.toFloat()
            val outerDx = if (dx != 0f) {
                val sign = if (dx > 0f) 1f else -1f
                (dx + sign * buttonWidth / 2f).coerceIn(-radius + 1f, radius - 1f)
            } else {
                clampedDx
            }

            // Extreme changes the tangent angle, not the bezel clearance - see the enum's note.
            val riseScale = placement.riseScale
            val referenceDx = (buttonWidth / 2f).coerceIn(0f, radius - 1f)
            val referenceClearance = radius - kotlin.math.sqrt(
                    radius * radius - referenceDx * referenceDx)
            val outerClearance = radius - kotlin.math.sqrt(
                    radius * radius - outerDx * outerDx)
            // The row's automatic bottom margin already includes the centered button's clearance.
            // Raise a side button only by the additional clearance its outer edge needs.
            val naturalRise = (outerClearance - referenceClearance)
                    .coerceAtLeast(0f) * riseScale
            // Curving a compact bezel row by the full circle equation can lift its side buttons
            // back over the face controls. Keep just enough rise to read as an arc, but enough to avoid clipping.
            // Preserve the arc without floating the outer buttons back into the player. The old
            // 32/64dp caps visually detached a compact row from the lower bezel.
            val maxCap = placement.maxRiseDp
            val baseRise = minOf(naturalRise, maxCap * resources.displayMetrics.density)
            // With three configured buttons, non-Extreme curves lift the two outer pills a final
            // 4dp. Extreme already follows the exact bezel delta, so adding it there would make
            // the controls float inward again.
            val isOuterOfThree = visibleButtons.size == 3 &&
                    (button === visibleButtons.first() || button === visibleButtons.last())
            val rise = baseRise + if (isOuterOfThree &&
                    placement != MiniButtonPlacement.CURVED_EXTREME) {
                4f * resources.displayMetrics.density
            } else {
                0f
            }
            // Tangent to the circle: the outer end of each side pill tips up along the bezel.
            val tangentRotation = tiltFraction *
                    -Math.toDegrees(kotlin.math.asin((clampedDx / radius).toDouble())).toFloat()
            val maxRotation = placement.maxRotationDegrees
            val rotation = tangentRotation.coerceIn(-maxRotation, maxRotation)

            placements.add(Placement(button, rise, rotation))
            maxRise = maxOf(maxRise, rise)
        }

        // Rotated pills stick out past their own height a little; pad enough for both. Committed
        // (and, if it actually changes, laid out) BEFORE any button is moved into that space.
        val paddingDp = 4
        val neededPadding = (maxRise + paddingDp * resources.displayMetrics.density).toInt()
        if (row.paddingTop != neededPadding) {
            row.setPadding(0, neededPadding, 0, 0)
            row.requestLayout()
        }

        val spreadOffsets = if (placement.axis == MiniButtonPlacement.Axis.BOTTOM_ROW_SPREAD) {
            spreadOffsetsFor(visibleButtons, row, content, radius, maxRise)
        } else {
            emptyMap()
        }

        for ((button, rise, rotation) in placements) {
            button.translationX = spreadOffsets[button] ?: 0f
            button.translationY = -rise
            button.rotation = rotation
        }
        return maxRise
    }

    /**
     * Sizes the row itself to whatever the placement needs to stay tappable.
     *
     * A pill is only touchable where its *parent* also receives the event: a `ViewGroup` never
     * dispatches a touch that lands outside its own bounds, however far a child has been
     * translated. The default `wrap_content` row is therefore only correct while the pills stay
     * inside it - the moment one is pushed out to a wall or an edge it would draw in the right
     * place and do nothing when tapped, the least debuggable kind of broken.
     *
     * A full-frame row is safe to leave over the player: the row is not itself clickable, so when
     * no pill is hit it declines the event and the parent carries on down to the gesture layers
     * beneath it.
     */
    /**
     * Clears clipping from the mini-button row up to [content_frame], so a raised or rotated pill
     * is not shaved off.
     *
     * It walks the chain rather than naming two views, and that is the whole point. A parent with
     * `clipChildren` on clips each child to *the child's own* bounds - so the row, whose height is
     * `wrap_content` around the pills, cuts every pixel the curvature lifts above it. The row
     * reserves top padding for exactly that, but `setPadding` schedules a layout while the
     * translations are applied on the spot, so there is at least one frame where the pills are
     * already up and the row's box has not grown yet.
     *
     * This used to set the flags on the row and the content frame, which *were* the whole chain.
     * Then a `ClaimedGestureHost` was inserted between them for the swipe-dispatch work, and a
     * plain FrameLayout defaults to `clipChildren = true` - so the tops of the curved side pills
     * started being cut by an invisible rectangle that is simply the row's own bounds. Naming the
     * endpoints is what made that silent; walking is what stops the next re-parenting doing it
     * again. `ScreenButtonsClippingTest` pins the declarative half.
     */
    /**
     * Centre of [view] in [contentFrame]'s coordinates, from layout position alone.
     *
     * Every mini-button placement is a *relative* move: the code works out where a pill should end
     * up on the round display, subtracts where it currently is, and assigns the difference as a
     * translation. So "where it currently is" has to mean its laid-out position, and two obvious
     * ways of asking are both wrong here.
     *
     * `getLocationInWindow` reports the position *after* the previous pass's translation, so the
     * offsets would accumulate instead of converging - each pass would move a pill that was
     * already where it belonged. And `row.left + button.left`, which these call sites used to add
     * up by hand, is only the answer while the row's parent happens to sit at the frame's origin.
     * That held for years because the row *was* a direct child of the content frame - and then a
     * dispatch host was wrapped around it for the swipe work and it silently stopped being one.
     * The arithmetic survived by luck, because that wrapper is full-bleed at (0,0); the next
     * wrapper need not be, and nothing would have reported it. Walking the chain is the answer
     * that depends on neither.
     *
     * An intermediate scroll is honoured, the ancestor's own is not: the callers compare this
     * against `contentFrame.width / 2f`, which is view space, so subtracting the frame's own
     * scroll would return a coordinate from a different space than the one it is measured against.
     */
    private fun layoutCenterInContent(view: View): PointF {
        val content = binding.contentFrame
        val center = PointF(view.width / 2f, view.height / 2f)
        var current: View = view
        while (current !== content) {
            center.x += current.left
            center.y += current.top
            val parent = current.parent as? View ?: break
            if (parent !== content) {
                center.x -= parent.scrollX
                center.y -= parent.scrollY
            }
            current = parent
        }
        return center
    }

    private fun clearScreenButtonsClipping() {
        val row = binding.screenButtonsRow
        row.clipChildren = false
        row.clipToPadding = false
        var ancestor = row.parent
        while (ancestor is ViewGroup) {
            ancestor.clipChildren = false
            ancestor.clipToPadding = false
            if (ancestor === binding.contentFrame) return
            ancestor = ancestor.parent
        }
    }

    private fun applyScreenButtonsRowBounds(placement: MiniButtonPlacement) {
        val row = binding.screenButtonsRow
        val params = row.layoutParams as? FrameLayout.LayoutParams ?: return
        val wantsFullHeight = placement.isRail || glanceMiniRow != null
        val wantsFullWidth = wantsFullHeight ||
                placement.axis == MiniButtonPlacement.Axis.BOTTOM_ROW_SPREAD
        val targetWidth = if (wantsFullWidth) {
            FrameLayout.LayoutParams.MATCH_PARENT
        } else {
            FrameLayout.LayoutParams.WRAP_CONTENT
        }
        val targetHeight = if (wantsFullHeight) {
            FrameLayout.LayoutParams.MATCH_PARENT
        } else {
            FrameLayout.LayoutParams.WRAP_CONTENT
        }
        val targetGravity = if (wantsFullHeight) {
            Gravity.CENTER
        } else {
            Gravity.CENTER_HORIZONTAL or Gravity.BOTTOM
        }
        // A rail is centred on the screen, so the auto bottom margin that lifts a bottom row clear
        // of the bezel would only push it off-centre.
        val targetBottomMargin = if (wantsFullHeight) 0 else autoBottomMarginPx
        if (params.width == targetWidth && params.height == targetHeight &&
                params.gravity == targetGravity && params.bottomMargin == targetBottomMargin) {
            return
        }
        params.width = targetWidth
        params.height = targetHeight
        params.gravity = targetGravity
        params.bottomMargin = targetBottomMargin
        row.layoutParams = params
        if (wantsFullHeight) {
            // The bottom-row pass owns these; a rail places every pill absolutely and must start
            // from an untransformed row or the offsets compound.
            row.translationY = 0f
            row.scaleX = 1f
            row.scaleY = 1f
        }
    }

    private fun applyGlanceMiniRow(layout: TransportRow.MiniRow) {
        val row = binding.screenButtonsRow
        val content = binding.contentFrame
        val density = resources.displayMetrics.density
        val screenHeight = minOf(content.width, content.height)
        val screenTop = (content.height - screenHeight) / 2f
        val buttons = screenButtonViews().map { it.second }.filter { it.visibility == View.VISIBLE }
        if (buttons.size != layout.positions.size || row.height != content.height) return

        clearScreenButtonsClipping()
        if (row.paddingTop != 0) row.setPadding(0, 0, 0, 0)
        buttons.forEachIndexed { index, button ->
            val position = layout.positions[index]
            val center = layoutCenterInContent(button)
            button.translationX = content.width / 2f + position.x * density - center.x
            button.translationY = screenTop + position.y * density - center.y
            button.rotation = position.rotation
        }
        row.alpha = miniButtonsRowAlpha()
        val top = (screenTop + layout.top * density) / content.height
        updateFaceState { state ->
            if (abs(state.miniButtonsTopFraction - top) < .002f) state
            else state.copy(miniButtonsTopFraction = top)
        }
    }

    /**
     * Horizontal offsets that push a spread row's outer pills out to the screen's edges.
     *
     * The reach is the *chord* at the row's own depth, not the screen width: near the bottom of a
     * round display the usable width has already collapsed well inside the diameter, and spreading
     * to half the width would put the outer pills behind the bezel. Everything is measured from the
     * pill's outer edge for the same reason.
     *
     * The row itself is widened to the full frame by [applyScreenButtonsRowBounds] before this
     * runs - a `wrap_content` row would keep its original narrow touch bounds and the moved pills,
     * drawn correctly, would simply not be tappable (a parent only dispatches touches that land
     * inside a child).
     */
    private fun spreadOffsetsFor(
            visibleButtons: List<ImageView>,
            row: View,
            content: View,
            radius: Float,
            maxRise: Float
    ): Map<ImageView, Float> {
        if (visibleButtons.size < 2) return emptyMap()
        val centerX = content.width / 2f
        // Depth of the highest point the row reaches, so the chord is measured where the pills
        // actually are rather than at their resting line.
        val rowCenterY = layoutCenterInContent(row).y - maxRise
        val dy = abs(rowCenterY - content.height / 2f).coerceAtMost(radius - 1f)
        val halfChord = kotlin.math.sqrt(radius * radius - dy * dy)
        val inset = 6f * resources.displayMetrics.density

        val offsets = HashMap<ImageView, Float>()
        val first = visibleButtons.first()
        val last = visibleButtons.last()
        for (button in visibleButtons) {
            if (button !== first && button !== last) continue
            val sign = if (button === first) -1f else 1f
            val currentCenterX = layoutCenterInContent(button).x
            val targetCenterX = centerX + sign * (halfChord - inset - button.width / 2f)
            // Never pull a pill inwards: on a narrow screen the chord can sit inside where the row
            // already had it, and "spread" that squeezes is worse than one that does nothing.
            val delta = targetCenterX - currentCenterX
            offsets[button] = if (sign < 0f) minOf(delta, 0f) else maxOf(delta, 0f)
        }
        return offsets
    }

    /**
     * Lays the pills out down a wall instead of along the bottom.
     *
     * Each pill is placed at its own depth and then pushed out to the chord at *that* depth, so the
     * rail hugs the bezel rather than running down a straight line that only touches it once. The
     * pills stay upright: a rail is read top-to-bottom and rotating each one to the tangent turned
     * the labels into a fan.
     *
     * Returns 0 for the row's rise because a rail occupies no bottom band at all - which is also
     * why [repositionScreenButtonsRow] reports the full height as free for the faces underneath.
     */
    private fun applyScreenButtonsRail(
            placement: MiniButtonPlacement,
            visibleButtons: List<ImageView>
    ): Float {
        val row = binding.screenButtonsRow
        val content = binding.contentFrame
        if (content.width == 0 || row.width == 0 || visibleButtons.isEmpty()) return 0f

        clearScreenButtonsClipping()
        if (row.paddingTop != 0) {
            row.setPadding(0, 0, 0, 0)
        }

        val density = resources.displayMetrics.density
        val radius = minOf(content.width, content.height) / 2f
        val centerX = content.width / 2f
        val centerY = content.height / 2f
        val gap = 8f * density
        val inset = 6f * density
        val round = resources.configuration.isScreenRound
        val glance = screenFace == TransportRow.GLANCE

        fun place(button: ImageView, targetCenterX: Float, targetCenterY: Float) {
            val current = layoutCenterInContent(button)
            button.translationX = targetCenterX - current.x
            button.translationY = targetCenterY - current.y
            button.rotation = 0f
        }

        /** Stacks [group] down one wall, centred vertically on the screen. */
        fun rail(group: List<ImageView>, onLeft: Boolean) {
            if (group.isEmpty()) return
            val step = group.first().height + gap
            val firstOffset = -(group.size - 1) / 2f
            group.forEachIndexed { index, button ->
                val targetCenterY = centerY + if (glance) {
                    density * TransportRow.glanceRailOffsetDp(2f * radius / density,
                            button.height / density, gap / density, index, group.size)
                } else {
                    (firstOffset + index) * step
                }
                val dy = abs(targetCenterY - centerY).coerceAtMost(radius - 1f)
                val halfExtent = if (round) {
                    // Clear the bezel at the pill's own corners, not at its centre line, or a tall
                    // pill's top and bottom edges cross the glass while its middle looks fine.
                    val corner = (dy + button.height / 2f).coerceAtMost(radius - 1f)
                    kotlin.math.sqrt(radius * radius - corner * corner)
                } else {
                    centerX
                }
                val sign = if (onLeft) -1f else 1f
                place(button,
                        centerX + sign * (halfExtent - inset - button.width / 2f),
                        targetCenterY)
            }
        }

        when (placement.axis) {
            MiniButtonPlacement.Axis.LEFT_RAIL -> rail(visibleButtons, onLeft = true)
            MiniButtonPlacement.Axis.RIGHT_RAIL -> rail(visibleButtons, onLeft = false)
            MiniButtonPlacement.Axis.SPLIT_RAILS -> {
                val left = visibleButtons.filterIndexed { i, _ ->
                    MiniButtonPlacement.splitSideIsLeft(i)
                }
                val right = visibleButtons.filterIndexed { i, _ ->
                    !MiniButtonPlacement.splitSideIsLeft(i)
                }
                rail(left, onLeft = true)
                rail(right, onLeft = false)
            }
            else -> Unit
        }
        return 0f
    }

    /**
     * Applies the user's mini-button appearance: pill background style (glass / solid /
     * transparent) and color source (neutral theme glass, live album accent - optionally
     * desaturated - or a fixed custom color). Re-run whenever the preferences or the dynamic
     * accent change, and to restore a button after the press-feedback highlight.
     */
    private fun styleScreenButtons() {
        binding.screenButtonsRow.alpha = miniButtonsRowAlpha()
        for ((_, button) in screenButtonViews()) styleScreenButton(button)
        publishMiniButtonAppearance()
    }

    /** Hands a hosting face the same surface the row above just painted itself with. Called from
     *  [styleScreenButtons], which [applyAccentColor] already runs, so an album-derived style
     *  follows the artwork instead of lagging a track behind it. */
    private fun publishMiniButtonAppearance() {
        val surface = MiniButtonSurfaces.resolve(screenButtonsBgStyle, miniButtonPalette())
        updateFaceState { state ->
            if (state.miniButtonSurface == surface &&
                    state.miniButtonsAlpha == screenButtonsOpacity) {
                state
            } else {
                state.copy(
                        miniButtonSurface = surface,
                        miniButtonsAlpha = screenButtonsOpacity)
            }
        }
    }

    /** The one gate on whether a face draws the mini buttons, so the row and the face can never
     *  both be showing them (or neither). */
    private fun publishHostedMiniButtons(show: Boolean) {
        val buttons = if (show) configuredMiniButtons else emptyList()
        updateFaceState { state ->
            if (state.miniButtons == buttons) state else state.copy(miniButtons = buttons)
        }
    }

    private fun styleScreenButton(button: ImageView) {
        val slotCode = screenButtonViews().firstOrNull { it.second === button }?.first
        val density = resources.displayMetrics.density
        val compactRow = screenFace in composeFaces
        val visibleCount = screenButtonViews().count { it.second.visibility == View.VISIBLE }
        val paddingDp = when {
            screenFace == "kitkat" && visibleCount >= 3 -> 5f
            !compactRow && visibleCount >= 3 -> 5f
            !compactRow && visibleCount == 2 -> 7f
            compactRow && screenTheme == ScreenTheme.COMPACT -> 8f
            compactRow -> 7f
            screenTheme == ScreenTheme.COMPACT -> 11f
            else -> 9f
        }
        val desiredPadding = (paddingDp * density).roundToInt()
        val padding = if (screenFace == TransportRow.GLANCE && button.layoutParams.height > 0) {
            minOf(desiredPadding, button.layoutParams.height / 5)
        } else desiredPadding
        button.setPadding(padding, padding, padding, padding)
        // layoutParams.height first: it holds the TARGET height configureScreenButtonsGeometry
        // just set, while button.height is the last MEASURED height - stale within the same
        // pass of a shape change (e.g. a "circle" radius computed from the previous shape's
        // height rendered as a lopsided capsule until the next relayout).
        val paramsHeight = (button.layoutParams?.height ?: 0).takeIf { it > 0 }
        val heightPx = paramsHeight?.toFloat()
                ?: if (button.height > 0) button.height.toFloat()
                else (if (screenFace in composeFaces) 38f else 42f) * density
        if (inAmbient) {
            styleAmbientMiniButton(button, slotCode, heightPx, density)
            return
        }
        // Unlike the theme's decorative quadrant icons, mini buttons are the user's own
        // explicitly configured controls - "Hidden" mutes ambient chrome, not actions the user
        // deliberately placed here (same exemption as Expressive's transport icons, see
        // expressiveIconAlpha in ExpressiveFace.kt).
        val miniButtonIconAlpha = screenTheme.tokens.iconAlpha.takeIf { it > 0f } ?: 1f
        val faint = screenButtonViews().any { it.second === button && it.first in faintScreenButtons }
        button.imageAlpha = if (faint) {
            LikeLook.FAINT_ALPHA
        } else {
            (miniButtonIconAlpha * 255).roundToInt().coerceIn(0, 255)
        }
        button.clearColorFilter()

        // The colour of a mini button is decided in common, not here: the Chat face draws these
        // same buttons inside its own composition with Compose, and the phone previews them with
        // Canvas. Three surfaces answering "what does screen_buttons_bg_style look like?" from
        // three copies of one `when` is what let the preview and the wrist disagree.
        val surface = MiniButtonSurfaces.resolve(screenButtonsBgStyle, miniButtonPalette()).on(miniButtonGround)
        val form = miniButtonForm(button, heightPx / density)
        val glass = surface.glass
        button.background = when {
            glass != null -> (button.background as? GlassButtonDrawable ?: GlassButtonDrawable(button))
                    .apply {
                        show(glass, GlassTint(surface.fillArgb, surface.iconTintArgb ?: Color.WHITE),
                                MiniButtonCorners.of(screenButtonsShape, heightPx / density), form)
                        behind = glassBackdrop.pictureFor(glass)
                    }
            surface.followsFaceNeutral -> neutralMiniButtonBackground(form)
            // Neither a fill nor a stroke: an icon on its own, with no shape to paint at all.
            // Distinct from a transparent fill, which still carries the button's outline.
            surface.fillArgb == 0 && surface.strokeArgb == 0 -> null
            form != null -> MiniButtonFormDrawable(form, density, surface.fillArgb, surface.strokeArgb,
                    surface.strokeWidthDp)
            else -> GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(surface.fillArgb)
                if (surface.strokeArgb != 0 && surface.strokeWidthDp > 0f) {
                    setStroke(
                            (surface.strokeWidthDp * density).roundToInt(),
                            surface.strokeArgb)
                }
            }
        }
        surface.iconColor(screenButtonIconTintable[slotCode] ?: true, screenButtonIconInk[slotCode],
                behind = miniButtonGround)
                ?.let(button::setColorFilter)

        (button.background as? GradientDrawable)?.let { applyButtonShape(it, heightPx, density) }
    }

    /** A mini button on the always-on screen: its own shape as a line, and its icon in the one colour
     *  everything has there. See [AodMiniButtons]. */
    private fun styleAmbientMiniButton(
            button: ImageView, slotCode: Int?, heightPx: Float, density: Float
    ) {
        val tint = resolvedAodTint()
        val line = aodTintWithAlpha(AodMiniButtons.OUTLINE_ALPHA)
        val form = miniButtonForm(button, heightPx / density)
        fun shape(fill: Int, line: Int): Drawable = if (form != null) {
            MiniButtonFormDrawable(form, density, fill, line, AodMiniButtons.OUTLINE_DP)
        } else {
            GradientDrawable().apply {
                setColor(fill)
                if (line != 0) setStroke((AodMiniButtons.OUTLINE_DP * density).roundToInt(), line)
                applyButtonShape(this, heightPx, density)
            }
        }
        val outlined = AodMiniButtons.hasOutline(
                MiniButtonSurfaces.resolve(screenButtonsBgStyle, miniButtonPalette()))
        val overCover = coverIsBehindAmbient()
        button.background = if (outlined) shape(if (overCover) 0 else Color.BLACK, line) else null
        if (outlined && overCover) ambientButtonShapes[button] = shape(Color.BLACK, 0)
        else ambientButtonShapes.remove(button)
        button.colorFilter = if (screenButtonIconTintable[slotCode] ?: true) {
            PorterDuffColorFilter(tint, PorterDuff.Mode.SRC_IN)
        } else {
            ColorMatrixColorFilter(AodMiniButtons.iconMatrix(tint))
        }
        val faint = if (slotCode in faintScreenButtons) LikeLook.FAINT_ALPHA / 255f else 1f
        button.imageAlpha = (AodMiniButtons.ICON_ALPHA * faint * 255).roundToInt()
    }

    private val ambientButtonShapes = HashMap<View, Drawable>()
    private val ambientButtonHoles = AmbientButtonHoles {
        ambientButtonShapes.toList().filter { (button, _) -> button.isShown }
    }

    /** What the always-on screen draws under the mini buttons and over the cover, which is to end at
     *  them, or null while there is nothing to take away. */
    private fun faceUnderAmbientButtons(): View? {
        if (!inAmbient || ambientButtonShapes.isEmpty() || !binding.screenButtonsRow.isShown ||
                binding.screenButtonsRow.alpha == 0f || !coverIsBehindAmbient()) return null
        return binding.classicTextBlock.takeIf { it.isShown } ?: binding.expressiveFace.takeIf { it.isShown }
    }

    /** The form of a mini button [size] dp large that is no rectangle, by its place among the ones
     *  that are shown, or null. */
    private fun miniButtonForm(button: ImageView, size: Float): MiniButtonForm? = MiniButtonForms.of(
            screenButtonsShape,
            screenButtonViews().map { it.second }.filter { it.visibility == View.VISIBLE }
                    .indexOf(button).coerceAtLeast(0),
            size)

    private fun applyButtonShape(drawable: GradientDrawable, heightPx: Float, density: Float) {
        drawable.shape = GradientDrawable.RECTANGLE
        val corners = MiniButtonCorners.of(screenButtonsShape, heightPx / density)
        if (corners.all { it == corners[0] }) {
            drawable.cornerRadius = corners[0] * density
        } else {
            drawable.cornerRadii = FloatArray(8) { corners[it / 2] * density }
        }
    }

    /** The colours [MiniButtonSurfaces] draws its styles from. "solid_theme" is the one that is
     *  face-dependent - Expressive paints it as a tonal surface of the theme colour where every
     *  other face uses it raw - so that choice is made here and handed over resolved. */
    private fun miniButtonPalette(): MiniButtonSurfaces.Palette {
        val albumAccent = currentAccentColor.takeIf { it != 0 } ?: defaultSeekBarColor
        val themeAccent = if (screenFace == "expressive") {
            PaletteTransforms.tonalSurface(defaultSeekBarColor, 0.74f, 0.40f, 0.92f)
        } else {
            defaultSeekBarColor
        }
        return MiniButtonSurfaces.paletteFor(albumAccent, themeAccent)
                .copy(uniformGlassFill = getColor(R.color.glass_surface_fill))
    }

    /** The "glass" (Follow layout) mini-button pill. Deliberately independent of the selected
     *  now-playing face - the appearance is the user's own choice, not something the layout
     *  dictates (a face used to force e.g. square Studio pills). It still adapts to the explicit
     *  ScreenTheme choice (minimal/amoled/contrast) since that is a separate user setting. */
    private fun neutralMiniButtonBackground(form: MiniButtonForm?): android.graphics.drawable.Drawable {
        val density = resources.displayMetrics.density
        if (form != null) return when (screenTheme) {
            ScreenTheme.MINIMAL, ScreenTheme.AMOLED ->
                MiniButtonFormDrawable(form, density, Color.TRANSPARENT, 0x66FFFFFF, 1f)
            ScreenTheme.CONTRAST -> MiniButtonFormDrawable(form, density, Color.BLACK, Color.WHITE, 2f)
            else -> MiniButtonFormDrawable(form, density, getColor(R.color.glass_surface_fill))
        }
        return when (screenTheme) {
            ScreenTheme.MINIMAL, ScreenTheme.AMOLED -> capsule(
                    Color.TRANSPARENT,
                    (1f * density).roundToInt(),
                    0x66FFFFFF)
            ScreenTheme.CONTRAST -> capsule(
                    Color.BLACK,
                    (2f * density).roundToInt(),
                    Color.WHITE)
            // mutate(): applyButtonShape mutates the drawable's corner radius, and without a
            // private constant state that mutation leaked into every other user of
            // glass_pill_background (the quick panel's pills picked up the mini buttons' shape).
            else -> AppCompatResources.getDrawable(this, R.drawable.glass_pill_background)!!.mutate()
        }
    }

    // --- Appearance-scoped reads. The active context deliberately separates the structural face
    // from the storage namespace: presets keep `key@face`, while a custom theme uses its isolated
    // active snapshot without modifying (or inheriting mutable values from) the base preset.
    private fun faceString(def: com.matejdro.wearutils.preferences.definition.PreferenceDefinition<String>): String =
            FaceScopedPreferences.getString(preferences, def, appearanceContext)

    private fun faceBool(def: com.matejdro.wearutils.preferences.definition.PreferenceDefinition<Boolean>): Boolean =
            FaceScopedPreferences.getBoolean(preferences, def, appearanceContext)

    private fun faceInt(def: com.matejdro.wearutils.preferences.definition.PreferenceDefinition<Int>): Int =
            FaceScopedPreferences.getInt(preferences, def, appearanceContext)

    /** Runtime migration for a watch paired to an older phone or a config restored before the
     * rewritten Colors page has been opened. */
    private fun resolveColorTreatmentPreference(): String =
            // Artist/progress preferences are independent targets again; never let one legacy
            // custom target silently recolor the whole watch when the unified key is absent.
            PanelAppearanceResolver.colorTreatmentPreference(preferences, appearanceContext)

    private fun resolveNormalColorPreference(): String =
            PanelAppearanceResolver.normalColorPreference(preferences, appearanceContext)

    /** Rasterizes a configured action's icon (BitmapDrawable or vector) to an ImageBitmap so a
     *  Compose face can render it. Null on failure -> the face keeps its default glyph. */
    private fun android.graphics.drawable.Drawable.toFaceIcon(): androidx.compose.ui.graphics.ImageBitmap? =
            try {
                val fallback = (24 * resources.displayMetrics.density).toInt().coerceAtLeast(1)
                val w = intrinsicWidth.takeIf { it > 0 } ?: fallback
                val h = intrinsicHeight.takeIf { it > 0 } ?: fallback
                toBitmap(w, h).asImageBitmap()
            } catch (e: Exception) {
                null
            }

    private val preferencesChangeObserver = Observer<SharedPreferences?> {
        if (it == null) {
            return@Observer
        }

        preferences = it

        // A language change cannot be applied in place: every already-inflated string, and the
        // Resources the activity was created against, are bound to the old locale. Recreating is
        // the only way, and it must happen before any of the appearance work below - that work
        // would just be redone by the new instance.
        if (WatchLanguage.tagFrom(it) != createdLanguageTag) {
            recreate()
            return@Observer
        }

        // Resolve the active theme up front. screenFace remains the validated structural renderer
        // used by Compose dispatch and AOD follow; appearanceContext owns all scoped reads.
        appearanceContext = ThemeAppearance.resolve(preferences)
        screenFace = appearanceContext.baseFace

        stemButtonsManager.enableDoublePressInAmbient = !Preferences.getBoolean(
                preferences,
                MiscPreferences.DISABLE_PHYSICAL_DOUBLE_CLICK_IN_AMBIENT
        )

        // Re-applied here as well as in onStart: these preferences are phone-owned, so they can
        // flip while the player is already on screen and would otherwise only take effect on the
        // next open.
        applyKeepScreenOnPreference()
        applyRecentsVisibilityPreference()

        // Only restyles a screen that is already up; deliberately does not run the auto-open side
        // of the idle config, which would yank the user into another screen just because a
        // preference landed from the phone while they were looking at this one.
        if (binding.idleStateGroup.visibility == View.VISIBLE) {
            applyIdleScreenConfiguration()
        }

        alwaysDisplayClock = faceBool(MiscPreferences.ALWAYS_SHOW_TIME)
        if (!ambientObserver.isAmbient) {
            if (screenFace in composeFaces) {
                // Compose faces render their own FaceClock. Keep the classic View clock (and the
                // top quadrant icon) hidden so the two clocks never stack - they use slightly
                // different top offsets and briefly read as a doubled clock otherwise.
                binding.ambientClock.visibility = View.GONE
                binding.iconTop.visibility = View.GONE
            } else if (alwaysDisplayClock) {
                binding.ambientClock.visibility = View.VISIBLE
                binding.iconTop.visibility = View.GONE
                handler.sendEmptyMessage(MESSAGE_UPDATE_CLOCK)
            } else {
                binding.iconTop.visibility = View.VISIBLE
                binding.ambientClock.visibility = View.GONE
            }
        }

        dimAlbumArt = faceBool(MiscPreferences.DIM_ALBUM_ART)
        albumArtStyle = faceString(MiscPreferences.ALBUM_ART_STYLE)
        albumArtFilter = faceString(MiscPreferences.ALBUM_ART_FILTER)
        carouselCardShape.value = CoverShape.fromPreference(
                faceString(MiscPreferences.WEAR_CAROUSEL_CARD_SHAPE))
        noteCoverShape.value = CoverShape.fromPreference(
                faceString(MiscPreferences.WEAR_NOTE_COVER_SHAPE), CoverShape.CIRCLE)
        noteShowCover.value = faceBool(MiscPreferences.WEAR_NOTE_SHOW_COVER)
        titleCentered = faceBool(MiscPreferences.WEAR_TITLE_CENTERED)
        updateFaceState { it.copy(titleCentered = titleCentered) }
        // Read here, resolved in FaceChrome's blockAlignment/blockTextAlign/blockPlacement. Both
        // default to `follow`, so publishing them changes no face until the user picks a side.
        //
        // Filtered through TextBlockPlacementSupport at the read rather than only in the phone's
        // picker, and per axis: hiding a row stops somebody *choosing* a value, which is not the
        // same as a value never arriving. An imported backup, a published community theme or a
        // phone build that still offered the row all deliver one, and a face that cannot honour it
        // would then draw the mess the picker was hidden to prevent. Unsupported reads back as
        // `follow`, which is always safe - it is the face's own composition.
        textBlockAlign = TextBlockPlacementSupport.resolveAlign(
                screenFace,
                TextBlockAlign.fromPref(faceString(MiscPreferences.WEAR_TEXT_BLOCK_ALIGN)))
        textBlockPosition = TextBlockPlacementSupport.resolvePosition(
                screenFace,
                TextBlockPosition.fromPref(faceString(MiscPreferences.WEAR_TEXT_BLOCK_POSITION)))
        updateFaceState {
            it.copy(
                    textBlockAlign = textBlockAlign,
                    textBlockPosition = textBlockPosition
            )
        }
        // Classic composes in Views, so it cannot read that state: it is anchored here instead.
        applyClassicTitleAnchor()
        applyClassicTextPlacement()
        chatCoverShape.value = CoverShape.fromPreference(
                faceString(MiscPreferences.WEAR_CHAT_COVER_SHAPE), CoverShape.CIRCLE)
        chatShowCover.value = faceBool(MiscPreferences.WEAR_CHAT_SHOW_COVER)
        metadataCoverShape.value = CoverShape.fromPreference(
                faceString(MiscPreferences.WEAR_METADATA_COVER_SHAPE), CoverShape.ROUNDED)
        metadataShowCover.value = faceBool(MiscPreferences.WEAR_METADATA_SHOW_COVER)
        playerBackgroundStyle = PlayerBackgroundStyle.fromPreference(albumArtStyle)
        albumArtSource = AlbumArtSource.fromPref(
                faceString(MiscPreferences.WEAR_ALBUM_ART_SOURCE))
        blurAlbumArtBackground = playerBackgroundStyle.blurredArtwork
        albumArtHidden = playerBackgroundStyle.hidesArtwork
        blurRadiusPx = faceInt(MiscPreferences.ALBUM_ART_BLUR_RADIUS)
                .coerceIn(5, 120).toFloat()
        coverTreatment = CoverTreatment.resolve(playerBackgroundStyle, albumArtFilter, blurRadiusPx)
        // After the style flags above, not before: this re-renders the backdrop, and running it
        // first applied the *previous* style's blur and filter to the new picture.
        //
        // Needed at all because the source decides which of the two bitmaps the pipeline receives,
        // and neither LiveData fires when only the preference changes - they already delivered
        // whatever they held.
        applyBackdropArtwork(resolveBackdropArtwork())
        accentFloor = AccentFloorStyle.fromPreference(
                faceString(MiscPreferences.WEAR_ACCENT_FLOOR))
        accentFloorColorMode = faceString(MiscPreferences.WEAR_ACCENT_FLOOR_COLOR_MODE)
        accentFloorCustomColor = faceString(MiscPreferences.WEAR_ACCENT_FLOOR_CUSTOM_COLOR)
        // The classic host ImageView applies these itself (applyMainAlbumArtDisplay); the Compose
        // faces read the same choice through the shared state instead of ignoring it.
        updateFaceState {
            it.copy(
                    backgroundStyle = playerBackgroundStyle,
                    // Resolved here with the rest of the backdrop for the same reason: Split's
                    // panel *is* its background, it just happens to be the one the shared layer
                    // cannot draw.
                    splitPanelStyle = SplitPanelStyle.fromPref(
                            faceString(MiscPreferences.WEAR_SPLIT_PANEL)),
                    albumArtHidden = albumArtHidden,
                    coverTreatment = coverTreatment,
                    albumArtBlurRadiusPx = blurRadiusPx
            )
        }
        playerShadingStyle = PlayerShadingStyle.fromPreference(
                faceString(MiscPreferences.WEAR_PLAYER_SHADING_STYLE))
        playerShadingIntensity = resolveShadingMultiplier()
        shadingColorMode = faceString(MiscPreferences.WEAR_SHADING_COLOR_MODE)
                ?: MiscPreferences.WEAR_SHADING_COLOR_MODE.defaultValue
        shadingCustomColor = faceString(MiscPreferences.WEAR_SHADING_CUSTOM_COLOR).orEmpty()
        // After every field it is composed from: the stack either replaces all three legacy slots
        // or reproduces them, and reading it earlier would build it from the previous face's
        // values on a face change.
        readBackgroundLayers()
        updateFaceState {
            it.copy(
                    backdropDimEnabled = dimAlbumArt,
                    backdropDimStrength = playerShadingIntensity,
                    backdropShadingStyle = playerShadingStyle,
                    backdropShadingColor = resolvedShadingColor(),
                    backgroundLayers = resolvedBackgroundLayers(),
                    backgroundLayersExplicit = backgroundLayersExplicit
            )
        }
        volumeBarTimeoutMs = AppearanceNumericRanges.clamp(
                MiscPreferences.VOLUME_OVERLAY_TIMEOUT.key,
                Preferences.getInt(preferences, MiscPreferences.VOLUME_OVERLAY_TIMEOUT)).toLong()
        rotaryDeadzone = AppearanceNumericRanges.clamp(
                MiscPreferences.ROTARY_DEADZONE.key,
                Preferences.getInt(preferences, MiscPreferences.ROTARY_DEADZONE)).toFloat()
        ambientAlbumArtAlpha = faceInt(MiscPreferences.AMBIENT_ALBUM_ART_OPACITY)
                .coerceIn(20, 100) / 100f

        aodStyle = faceString(MiscPreferences.WEAR_AOD_STYLE)
        aodShowArt = faceBool(MiscPreferences.WEAR_AOD_SHOW_ART)
        aodArtTreatment = AodArtTreatment.fromPreference(
                faceString(MiscPreferences.WEAR_AOD_ART_TREATMENT))
        aodShowClock = faceBool(MiscPreferences.WEAR_AOD_SHOW_CLOCK)
        aodShowDate = faceBool(MiscPreferences.WEAR_AOD_SHOW_DATE)
        aodShowBattery = faceBool(MiscPreferences.WEAR_AOD_SHOW_BATTERY)
        aodShowTrackInfo = faceBool(MiscPreferences.WEAR_AOD_SHOW_TRACK_INFO)
        aodColorMode = faceString(MiscPreferences.WEAR_AOD_COLOR_MODE)
        aodCustomColor = faceString(MiscPreferences.WEAR_AOD_CUSTOM_COLOR)
        aodShowTransport = faceBool(MiscPreferences.WEAR_AOD_SHOW_TRANSPORT)
        aodShowProgress = faceBool(MiscPreferences.WEAR_AOD_SHOW_PROGRESS)
        aodShowPills = faceBool(MiscPreferences.WEAR_AOD_SHOW_PILLS)
        aodShowMiniButtons = faceBool(MiscPreferences.WEAR_AOD_SHOW_MINI_BUTTONS)
        aodIntensity = faceInt(MiscPreferences.WEAR_AOD_INTENSITY)
                .coerceIn(20, 100) / 100f
        // Global behaviour settings, read plainly rather than through the face scope.
        aodNightDim = AodNightDim.fromPref(
                Preferences.getString(preferences, MiscPreferences.WEAR_AOD_NIGHT_DIM))
        aodShift = AodShift.fromPref(
                Preferences.getString(preferences, MiscPreferences.WEAR_AOD_SHIFT))
        aodTap = AodTap.fromPref(
                Preferences.getString(preferences, MiscPreferences.WEAR_AOD_TAP))
        updateFaceState {
            it.copy(
                    ambientShowTrackInfo = aodShowTrackInfo,
                    ambientShowClock = aodShowClock,
                    ambientTint = resolvedAodTint(),
                    ambientIntensity = effectiveAodIntensity(),
                    ambientShowTransport = aodShowTransport,
                    ambientShowProgress = aodShowProgress
            )
        }

        clockColorMode = faceString(MiscPreferences.WEAR_CLOCK_COLOR_MODE)
        clockCustomColor = faceString(MiscPreferences.WEAR_CLOCK_CUSTOM_COLOR).orEmpty()
        clockOpacity = faceInt(MiscPreferences.WEAR_CLOCK_OPACITY)
        // applyClockAppearance() is deferred until after wearFontKey and the face state's fontKey
        // are refreshed below, so the View clock's typeface uses the just-read font on this pass.

        screenButtonsCurveStyle = faceString(MiscPreferences.WEAR_SCREEN_BUTTONS_CURVE_STYLE)
        screenButtonsBgStyle = faceString(MiscPreferences.WEAR_SCREEN_BUTTONS_BG)
        screenButtonsShape = faceString(MiscPreferences.WEAR_SCREEN_BUTTONS_SHAPE)
        screenButtonsOpacity = faceInt(MiscPreferences.WEAR_SCREEN_BUTTONS_OPACITY)
                .coerceIn(0, 100) / 100f
        miniButtonsMode = faceString(MiscPreferences.WEAR_MINI_BUTTONS_MODE)
        gesturesMode = faceString(MiscPreferences.WEAR_GESTURES_MODE)
        showUpNextPillPref = faceBool(MiscPreferences.WEAR_SHOW_UP_NEXT_PILL)
        // The shape also drives per-button WIDTH/HEIGHT (circle -> square box, wide pills -> wider
        // boxes - see configureScreenButtonsGeometry). Restyling without re-running the geometry
        // left a shape change applying only its corner radius until the next full config sync,
        // which is why shape switches looked half-applied on the watch.
        configureScreenButtonsGeometry()
        styleScreenButtons()
        // The enabled flag doesn't change screenButtonsConfigured itself, so it needs its own
        // visibility pass - configureScreenButtonsGeometry/styleScreenButtons only restyle a row
        // that's already showing, they don't decide whether it should be.
        syncScreenButtonsVisibility()
        binding.screenButtonsRow.post { repositionScreenButtonsRow() }

        overlayBlurRadiusPx = faceInt(MiscPreferences.WEAR_OVERLAY_BLUR_RADIUS)
                .coerceIn(5, 120).toFloat()
        applyBlurredAlbumArt(latestAlbumArt)
        overlayBackdropStyle = faceString(MiscPreferences.WEAR_OVERLAY_BACKDROP_STYLE)
        volumeBackdropStyle = faceString(MiscPreferences.WEAR_VOLUME_BACKDROP_STYLE)
        progressBackdropStyle = faceString(MiscPreferences.WEAR_PROGRESS_BACKDROP_STYLE)
        quickPanelBackdropStyle = faceString(MiscPreferences.WEAR_QUICK_PANEL_BACKDROP_STYLE)

        binding.volumeBar.skin = PanelSkins.of(faceString(MiscPreferences.WEAR_VOLUME_STYLE))
        binding.volumeBar.barStyle = VolumeStyle.fromPref(
                faceString(MiscPreferences.WEAR_VOLUME_STYLE))
        binding.volumeBar.barLayout = VolumeLayout.fromPref(
                faceString(MiscPreferences.WEAR_VOLUME_LAYOUT))
        binding.volumeBar.thickness = AppearanceNumericRanges.clamp(
                MiscPreferences.WEAR_VOLUME_THICKNESS.key,
                Preferences.getInt(preferences, MiscPreferences.WEAR_VOLUME_THICKNESS))
        val progressRingStyle = faceString(MiscPreferences.WEAR_PROGRESS_STYLE)
        binding.seekBar.ringStyle = RingStyle.fromPref(progressRingStyle)
        binding.seekBar.ringLayout = ProgressRingLayout.fromPref(
                faceString(MiscPreferences.WEAR_PROGRESS_LAYOUT))
        binding.seekBar.gradientEnabled = faceBool(MiscPreferences.WEAR_PROGRESS_GRADIENT)
        binding.seekBar.weightScale = ProgressShape.weightScale(
                Preferences.getString(preferences, MiscPreferences.WEAR_PROGRESS_WEIGHT))
        binding.seekBar.markerVisibility = SeekMarkerVisibility.fromPreference(
                faceString(MiscPreferences.WEAR_SEEK_MARKER))
        binding.seekBar.playing = isMusicPlaying
        updateFaceState { it.copy(progressRingStyle = progressRingStyle) }
        seekOverlayStyle = faceString(MiscPreferences.WEAR_SEEK_STYLE)
        seekPanelLayout = faceString(MiscPreferences.WEAR_SEEK_LAYOUT)
        quickPanelStyle = faceString(MiscPreferences.WEAR_QUICK_PANEL_STYLE)
        upNextPillStyle = faceString(MiscPreferences.WEAR_UP_NEXT_PILL_STYLE)
        val panelCoverShape = faceString(MiscPreferences.WEAR_QUEUE_COVER_SHAPE)
        quickPanelCoverCorners = QueueAppearance.resolve(quickPanelStyle, null, panelCoverShape).coverCorners
        binding.quickActionUpNextArtwork.corners = if (upNextPillStyle == "follow") quickPanelCoverCorners
                else QueueAppearance.resolve(upNextPillStyle, null, panelCoverShape).coverCorners
        // The awake player pill shares the quick-panel Up Next style; refresh its resolved colours
        // so a style change updates the player pill too, not only the quick panel.
        updateFaceState {
            it.copy(upNextPillFill = upNextPillFillColor(), upNextPillTextColor = awakeUpNextPillTint(),
                    upNextPillSkin = awakeUpNextPillSkin(), upNextPillColors = quickPanelSkinColors())
        }
        quickPanelLayout = faceString(MiscPreferences.WEAR_QUICK_PANEL_LAYOUT)
        // One switch drives every cover-capable pill (queue, menu, quick panel) rather than a
        // separate picker per surface, so "use the cover" is a single choice for the user.
        coverPillStyle = QueueStyle.fromPref(faceString(MiscPreferences.WEAR_QUEUE_STYLE))
        coverPillsActive = coverPillStyle.isCover
        quickPanelShortcutCoverEnabled = faceBool(MiscPreferences.WEAR_QUICK_PANEL_SHORTCUT_COVER)
        // The standalone row-size preference belongs to QueueActivity only. Keep the Panel,
        // action menu and shortcuts at their normal rhythm; the two legacy cover styles still
        // carry their historical size in the style token itself.
        listRowSize = coverPillStyle.legacyRowSize ?: QueueRowSize.NORMAL
        applyListRowHeight()
        // Source controls a phone-side MediaSession binding and is intentionally global; it is
        // not part of a saved appearance snapshot (see FaceScopedPreferences.SCOPED_KEYS).
        quickPanelSource = Preferences.getString(
                preferences, MiscPreferences.WEAR_QUICK_PANEL_SOURCE)
        // The block list is global for the same reason: what the panel holds belongs to the person,
        // not to the face being worn.
        quickPanelBlocks = QuickPanelStack.parse(
                Preferences.getString(preferences, MiscPreferences.WEAR_QUICK_PANEL_BLOCKS))
        if (isQuickActionsPanelShowing()) {
            configureQuickPanelButtons()
            renderQuickPanelExtraActions()
            applyQuickPanelLayout()
        }
        centerLongPressQueueEnabled = Preferences.getBoolean(
                preferences, MiscPreferences.WEAR_CENTER_LONG_PRESS_QUEUE
        )
        centerLongPressAction = CenterLongPressAction.resolve(
                Preferences.getString(preferences, MiscPreferences.WEAR_CENTER_LONG_PRESS))
        updateLesson()
        colorTreatment = resolveColorTreatmentPreference()
        normalColor = resolveNormalColorPreference()
        // Plain faceBool now that the key is in SCOPED_KEYS: the four-step resolution ends at the
        // definition default (true), which is what the hand-rolled presence check was standing in
        // for while the key was unscoped and faceBool could not see it.
        normalColorMulti = faceBool(MiscPreferences.WEAR_NORMAL_COLOR_MULTI)
        colorModifier = ColorModifier.fromPreference(faceString(MiscPreferences.WEAR_COLOR_MODIFIER))
        titleColorModifier = ColorModifier.resolveElement(
                faceString(MiscPreferences.WEAR_TITLE_COLOR_MODIFIER), colorModifier)
        artistColorModifier = ColorModifier.resolveElement(
                faceString(MiscPreferences.WEAR_ARTIST_COLOR_MODIFIER), colorModifier)
        clockColorModifier = ColorModifier.resolveElement(
                faceString(MiscPreferences.WEAR_CLOCK_COLOR_MODIFIER), colorModifier)
        colorHueShift = faceInt(MiscPreferences.WEAR_COLOR_HUE_SHIFT).toFloat()
        albumAccentSource = AlbumAccentSource.fromPreference(
                faceString(MiscPreferences.WEAR_ALBUM_ACCENT_SOURCE))
        titleColorMode = faceString(MiscPreferences.WEAR_TITLE_COLOR_MODE)
        titleCustomColor = faceString(MiscPreferences.WEAR_TITLE_CUSTOM_COLOR)
        titleAdaptiveContrast = faceBool(MiscPreferences.WEAR_TITLE_ADAPTIVE_CONTRAST)
        artistColorMode = faceString(MiscPreferences.WEAR_ARTIST_COLOR_MODE)
        artistCustomColor = faceString(MiscPreferences.WEAR_ARTIST_CUSTOM_COLOR)
        artistLegacyDesaturated = faceBool(MiscPreferences.WEAR_ARTIST_DESATURATED)
        artistAdaptiveContrast = faceBool(MiscPreferences.WEAR_ARTIST_ADAPTIVE_CONTRAST)
        clockAdaptiveContrast = faceBool(MiscPreferences.WEAR_CLOCK_ADAPTIVE_CONTRAST)
        progressColorMode = faceString(MiscPreferences.WEAR_PROGRESS_COLOR_MODE)
        progressCustomColor = faceString(MiscPreferences.WEAR_PROGRESS_CUSTOM_COLOR)
        progressLegacyDesaturated = faceBool(MiscPreferences.WEAR_PROGRESS_DESATURATED)
        volumeColorMode = faceString(MiscPreferences.WEAR_VOLUME_COLOR_MODE)
        volumeCustomColor = faceString(MiscPreferences.WEAR_VOLUME_CUSTOM_COLOR)
        quickPanelColorMode = faceString(MiscPreferences.WEAR_QUICK_PANEL_COLOR_MODE)
        quickPanelCustomColor = faceString(MiscPreferences.WEAR_QUICK_PANEL_CUSTOM_COLOR)
        // Palette extraction remains enabled when any independently colored surface needs album
        // swatches, even if the face-wide treatment itself is fixed Normal.
        val globalTreatment = resolvedGlobalColorTreatment()
        wearDynamicAccentEnabled = listOf(
                SurfaceColorTreatment.fromPreference(
                        artistColorMode, artistLegacyDesaturated).resolveAgainst(globalTreatment),
                SurfaceColorTreatment.fromPreference(
                        progressColorMode, progressLegacyDesaturated).resolveAgainst(globalTreatment),
                SurfaceColorTreatment.fromPreference(volumeColorMode).resolveAgainst(globalTreatment),
                SurfaceColorTreatment.fromPreference(quickPanelColorMode).resolveAgainst(globalTreatment),
                globalTreatment
        ).any { treatment -> treatment.isAlbumDerived }
        albumArtFadeEnabled = faceBool(MiscPreferences.WEAR_ALBUM_ART_FADE)
        // Faces that draw the cover themselves (Poster & co.) honor the fade through their own
        // Crossfade; the host ImageView keeps handling it for classic/expressive backgrounds.
        updateFaceState { it.copy(albumArtFade = albumArtFadeEnabled) }
        screenTheme = ScreenTheme.fromPreference(
                faceString(MiscPreferences.WEAR_SCREEN_THEME)
        )
        val centerScale = CenterTouchSize.scale(faceInt(MiscPreferences.WEAR_CENTER_TOUCH_SIZE))
        val centerSize = centerDiameter(centerScale)
        binding.centerTapZone.apply {
            if (layoutParams.width != centerSize) {
                layoutParams = layoutParams.apply {
                    width = centerSize
                    height = centerSize
                }
            }
        }
        quadrantTapFlashEnabled = faceBool(MiscPreferences.WEAR_QUADRANT_TAP_FLASH)
        showTrackTitle = faceBool(MiscPreferences.WEAR_SHOW_TRACK_TITLE)
        showTrackArtist = faceBool(MiscPreferences.WEAR_SHOW_TRACK_ARTIST)
        playerControlsVisible = faceBool(MiscPreferences.WEAR_PLAYER_CONTROLS_VISIBLE)
        internalProgressVisible = faceBool(MiscPreferences.WEAR_INTERNAL_PROGRESS_VISIBLE)
        edgeProgressVisible = faceBool(MiscPreferences.WEAR_EDGE_PROGRESS_VISIBLE)
        edgeSeekEnabled = faceBool(MiscPreferences.WEAR_EDGE_SEEK_ENABLED)
        updateEdgeSeekTouchState()
        expressiveSeekMode = faceString(MiscPreferences.WEAR_EXPRESSIVE_SEEK_MODE)
        wearFontKey = faceString(MiscPreferences.WEAR_FONT)
        wearTitleFontKey = faceString(MiscPreferences.WEAR_TITLE_FONT)
        wearArtistFontKey = faceString(MiscPreferences.WEAR_ARTIST_FONT)
        wearClockFontKey = faceString(MiscPreferences.WEAR_CLOCK_FONT)
        wearLyricsFontKey = faceString(MiscPreferences.WEAR_LYRICS_FONT)
        wearTrackTimeFontKey = faceString(MiscPreferences.WEAR_TRACK_TIME_FONT)
        metadataGroups = TrackMetadataFields.Group.entries
                .filterTo(mutableSetOf()) { group ->
                    faceBool(MiscPreferences.metadataGroupPreference(group))
                }
        val skipStyle = faceString(MiscPreferences.WEAR_SKIP_ICON)
        if (skipStyle != faceState.value.skipIconChoice) {
            viewModel.currentButtonConfig.value?.let { applyZoneIcons(it, skipStyle) }
        }
        val keepsEssentialTransport = screenFace == "expressive" || screenFace == "material"
        // Expressive and Material use their center transport as the composition's only obvious
        // playback affordance. Hidden/Show controls off therefore become a deliberate no-op for
        // those two faces, while Poster, Studio, Classic and every other curated face continue to
        // honor both control visibility and style.
        val effectiveFaceTheme = if (keepsEssentialTransport && screenTheme == ScreenTheme.HIDDEN) {
            ScreenTheme.DEFAULT
        } else {
            screenTheme
        }
        val coverShape = CoverCut.shapeOf(screenFace, faceString(MiscPreferences.WEAR_COVER_SHAPE))
        val cutsWindow = CoverCut.hasWindow(screenFace)
        updateFaceState {
            it.copy(
                    screenTheme = effectiveFaceTheme,
                    frameShape = coverShape.takeUnless { cutsWindow },
                    windowShape = coverShape.takeIf { cutsWindow },
                    centerTouchScale = centerScale,
                    transportStyle = faceString(MiscPreferences.WEAR_TRANSPORT_STYLE),
                    // Resolved here, against this face, so every face draws what the registry says
                    // and "follow" cannot mean something different on the wrist and in the preview.
                    skipIconChoice = skipStyle,
                    playGlyph = TransportGlyphs.resolve(
                            TransportMark.PLAY, faceString(MiscPreferences.WEAR_PLAY_ICON), screenFace),
                    pauseGlyph = TransportGlyphs.resolve(
                            TransportMark.PAUSE, faceString(MiscPreferences.WEAR_PAUSE_ICON), screenFace),
                    showControls = playerControlsVisible || keepsEssentialTransport,
                    showInternalProgress = internalProgressVisible,
                    // Cookie and bezel are disjoint targets; neither disables the other.
                    centralSeekEnabled = shouldEnableCentralSeek(expressiveSeekMode),
                    showClock = alwaysDisplayClock,
                    fontKey = wearFontKey,
                    titleFontKey = wearTitleFontKey,
                    artistFontKey = wearArtistFontKey,
                    clockFontKey = wearClockFontKey,
                    lyricsFontKey = wearLyricsFontKey,
                    trackTimeFontKey = wearTrackTimeFontKey,
                    metadataGroups = metadataGroups
            )
        }
        applyMetadataVisibility()

        trackTimeMode = faceString(MiscPreferences.WEAR_TRACK_TIME_MODE)
        // Not scoped to a face: how somebody reads a time goes with them from face to face.
        trackTimeCount = TrackTimeFormat.Count.fromPreference(
                preferences.getString(MiscPreferences.WEAR_TRACK_TIME_COUNT.key, null))
        updatePlaybackTimeVisibility()

        val titleTextModePref = faceString(MiscPreferences.WEAR_TITLE_TEXT_MODE)
        // "static", "wrap3" and "wrap5" are all WRAP with a different line cap. They used to fall
        // into the else branch and behave as "smart", so three of the six choices did nothing on
        // Classic while working on every Compose face - and the phone preview, which implements
        // all six, showed a layout the wrist would not produce.
        val titleWrapLines = TitleTextMode.wrapLines(titleTextModePref)
        val titleTextMode = when {
            titleWrapLines != null -> TextSizingMode.WRAP
            TitleTextMode.isMarquee(titleTextModePref) -> TextSizingMode.MARQUEE
            TitleTextMode.isShrink(titleTextModePref) -> TextSizingMode.SHRINK
            else -> TextSizingMode.SMART
        }
        // Classic's XML declares two lines because that was its historical smart-title ceiling.
        // Matejdro's title is a weighted band with a real height, so two must not be the second
        // ceiling: let the band accept as many lines as its autosize floor can fit. Explicit
        // choices (static/wrap/wrap3/wrap5) keep their requested cap, and marquee remains one
        // scrolling line; only the automatic modes need this larger fallback.
        val effectiveTitleWrapLines = if (
                screenFace == FACE_MATEJDRO && titleWrapLines == null
        ) {
            MATEJDRO_TITLE_MAX_LINES
        } else {
            titleWrapLines
        }
        binding.textTitle.setSizingMode(titleTextMode, effectiveTitleWrapLines)
        // Every Compose face reads the same raw preference value through AdaptiveTitleText now,
        // instead of each hardcoding one fixed overflow strategy the way they used to.
        updateFaceState { it.copy(titleTextMode = titleTextModePref ?: "smart") }

        // The artist line gained the identical control; Classic composes in Views, so its own
        // OutlineTextView is driven here exactly as the title's is above. Its default is "static",
        // which is the single ellipsized line this view already drew.
        val artistTextModePref = faceString(MiscPreferences.WEAR_ARTIST_TEXT_MODE)
        val artistWrapLines = TitleTextMode.wrapLines(artistTextModePref)
        val artistTextMode = when {
            artistWrapLines != null -> TextSizingMode.WRAP
            TitleTextMode.isMarquee(artistTextModePref) -> TextSizingMode.MARQUEE
            TitleTextMode.isShrink(artistTextModePref) -> TextSizingMode.SHRINK
            else -> TextSizingMode.SMART
        }
        binding.textArtist.setSizingMode(artistTextMode, artistWrapLines)
        updateFaceState { it.copy(artistTextMode = artistTextModePref ?: "static") }

        titleTypography = WatchTypography.titleSpec(preferences, appearanceContext)
        artistTypography = WatchTypography.artistSpec(preferences, appearanceContext)
        trackTimeTypography = WatchTypography.trackTimeSpec(preferences, appearanceContext)
        sourceIconTypography = WatchTypography.sourceIconSpec(preferences, appearanceContext)
        clockTypography = WatchTypography.clockSpec(preferences, appearanceContext)
        titleShadowSpec = WatchTypography.titleShadow(preferences, appearanceContext)
        artistShadowSpec = WatchTypography.artistShadow(preferences, appearanceContext)
        titleOutlineSpec = WatchTypography.titleOutline(preferences, appearanceContext)
        artistOutlineSpec = WatchTypography.artistOutline(preferences, appearanceContext)
        titleBackdropSpec = WatchTypography.titleBackdrop(preferences, appearanceContext)
        artistBackdropSpec = WatchTypography.artistBackdrop(preferences, appearanceContext)
        flexAxes = WatchTypography.flexAxes(preferences, appearanceContext)
        titleFlexAxes = WatchTypography.flexAxes(
                preferences, appearanceContext, WatchTypography.FlexAxesTarget.TITLE)
        artistFlexAxes = WatchTypography.flexAxes(
                preferences, appearanceContext, WatchTypography.FlexAxesTarget.ARTIST)
        clockFlexAxes = WatchTypography.flexAxes(
                preferences, appearanceContext, WatchTypography.FlexAxesTarget.CLOCK)
        lyricsFlexAxes = WatchTypography.flexAxes(
                preferences, appearanceContext, WatchTypography.FlexAxesTarget.LYRICS)
        trackTimeFlexAxes = WatchTypography.flexAxes(
                preferences, appearanceContext, WatchTypography.FlexAxesTarget.TRACK_TIME)
        updateFaceState {
            it.copy(
                    titleTypography = titleTypography,
                    artistTypography = artistTypography,
                    trackTimeTypography = trackTimeTypography,
                    countdownTitlePosition = faceString(MiscPreferences.WEAR_COUNTDOWN_TITLE_POSITION),
                    countdownArtistPosition = faceString(MiscPreferences.WEAR_COUNTDOWN_ARTIST_POSITION),
                    countdownDrain = faceBool(MiscPreferences.WEAR_COUNTDOWN_DRAIN),
                    acousticStrings = faceBool(MiscPreferences.WEAR_ACOUSTIC_STRINGS),
                    sceneGround = faceBool(MiscPreferences.WEAR_SCENE_GROUND),
                    sceneDetails = faceBool(MiscPreferences.WEAR_SCENE_DETAILS),
                    timeCount = trackTimeCount,
                    sourceIconTypography = sourceIconTypography,
                    clockTypography = clockTypography,
                    flexAxes = flexAxes,
                    titleFlexAxes = titleFlexAxes,
                    artistFlexAxes = artistFlexAxes,
                    clockFlexAxes = clockFlexAxes,
                    lyricsFlexAxes = lyricsFlexAxes,
                    trackTimeFlexAxes = trackTimeFlexAxes,
                    titleShadow = composeShadow(titleShadowSpec),
                    artistShadow = composeShadow(artistShadowSpec),
                    titleOutline = composeOutline(titleOutlineSpec),
                    artistOutline = composeOutline(artistOutlineSpec),
                    titleBackdrop = composeBackdrop(titleBackdropSpec),
                    artistBackdrop = composeBackdrop(artistBackdropSpec))
        }
        // The View face's own copy. applyAccentColor calls this again once extraction lands, which
        // is what an "album" shadow needs; this call covers the preference change itself.
        applyClassicTextShadows()
        // Resolve after the per-element specs and shared Flex axes above. Calling this while only
        // the raw font key had been refreshed made a Clock-only Flex choice reuse stale axes,
        // which is why its width/optical-size/grade/roundness appeared to work only for the
        // global track font.
        applyClockAppearance()
        applyClassicTypography()

        // Re-apply the last raw palette so changing Normal/Desaturated/Expressive updates every
        // consumer immediately, without waiting for a new album-art callback.
        applyAccentColor(rawAccentColor.takeIf { it != 0 } ?: defaultSeekBarColor)
        activeOverlayKind?.let { kind ->
            activeOverlayUsesBlur = applyOverlayBackdrop(kind)
            binding.overlayBlurImage.visibility =
                    if (activeOverlayUsesBlur) View.VISIBLE else View.GONE
            settlePanelGround(kind)
            when (kind) {
                OverlayKind.VOLUME -> {
                    applyVolumeOverlayStyle()
                    applyVolumePanelLayout()
                }
                OverlayKind.SEEK -> {
                    applySeekOverlayStyle(binding.seekBar.progress)
                    applySeekPanelLayout(binding.seekBar.progress)
                }
                OverlayKind.QUICK_ACTIONS -> applyQuickPanelLayout()
            }
        }

        applyPlayerBackground()
        applyScreenFace()

        updateDynamicAccentFromArt(latestAlbumArt)
        // The same track can acquire a new treatment without a new palette. During an
        // extraction the callback must still publish the new art and its accent together.
        if (publishedPaletteGeneration == paletteGeneration) {
            updateFaceState { it.copy(albumArt = faceArtwork(latestAlbumArt)) }
        }

        if (!ambientObserver.isAmbient) {
            applyMainAlbumArtDisplay(latestAlbumArt, forceBlur = blurAlbumArtBackground)
        } else {
            // A config edit can arrive mid-ambient (ConfigListenerService delivers while idle) -
            // re-style the already-showing AOD instead of waiting for the next round-trip. Last,
            // after every field it depends on (aod*, screenFace) has been re-read above.
            applyAmbientPresentation()
        }
        updateDeveloperOverlay()
    }

    /** Shading strength as a 0..[SHADING_MAX_MULTIPLIER] multiplier from the numeric percentage
     *  preference. A user who set a legacy named level but never touched the numeric slider keeps
     *  that level's equivalent percentage until they do, so the migration is loss-free. */
    private fun resolveShadingMultiplier(): Float {
        val hasNumeric = FaceScopedPreferences.containsExplicitValue(
                preferences, MiscPreferences.ALBUM_ART_DIM_STRENGTH.key, appearanceContext)
        val hasNamed = FaceScopedPreferences.containsExplicitValue(
                preferences, MiscPreferences.WEAR_PLAYER_SHADING_INTENSITY.key, appearanceContext)
        val percent = if (!hasNumeric && hasNamed) {
            PlayerShadingIntensity.percentFor(
                    faceString(MiscPreferences.WEAR_PLAYER_SHADING_INTENSITY))
        } else {
            faceInt(MiscPreferences.ALBUM_ART_DIM_STRENGTH)
        }
        return percent.coerceIn(0, SHADING_MAX_PERCENT) / 100f
    }

    /** Colour that tints the shading gradient. Black by default; album/desaturated resolve to a
     *  dark, still-chromatic tone so the overlay keeps darkening while carrying the hue. One that was
     *  picked is the one that is drawn, a pale one too: the text over it is measured on it. */
    private fun resolvedShadingColor(): Int {
        val accent = currentAccentColor.takeIf { it != 0 } ?: defaultSeekBarColor
        return when (shadingColorMode) {
            "album" -> PaletteTransforms.shadingTone(accent)
            "desaturated" ->
                PaletteTransforms.shadingTone(PaletteTransforms.softenedAlbumAccent(accent))
            "custom" -> parseHexColorOrNull(shadingCustomColor) ?: Color.BLACK
            else -> Color.BLACK
        }
    }

    /**
     * Re-reads the background stack for the current face.
     *
     * `wear_background_layers` empty (or unreadable - a value from a newer build, say) means the
     * user has never composed one, and [BackgroundLayerStack.resolve] then hands back the exact
     * equivalent of the three legacy slots, so nothing about the shipped look depends on which
     * mode is in effect. Split is told its base treatment never reaches the screen: it paints its
     * own opaque panel over the shared layer.
     */
    private fun readBackgroundLayers() {
        val raw = faceString(MiscPreferences.WEAR_BACKGROUND_LAYERS)
        backgroundLayersExplicit = BackgroundLayerStack.isExplicit(raw)
        backgroundLayerSpecs = BackgroundLayerStack.resolve(
                raw = raw,
                background = playerBackgroundStyle,
                dimEnabled = dimAlbumArt,
                dimPercent = (playerShadingIntensity * 100f).toInt(),
                shading = playerShadingStyle,
                shadingColor = BackgroundLayerColor.fromPreference(shadingColorMode),
                floor = accentFloor,
                floorColor = BackgroundLayerColor.fromPreference(accentFloorColorMode),
                baseWashDrawn = screenFace !in BackgroundLayerStack.SELF_BACKDROP_FACES)
    }

    /** The stack with every layer's colour resolved against the accent showing right now. */
    private fun resolvedBackgroundLayers(): List<ResolvedBackgroundLayer> =
            backgroundLayerSpecs.resolveLayers(
                    shadeColor = ::layerShadingColor,
                    floorColor = ::layerFloorColor)

    /** A shading layer's tint, on the same terms as the single `wear_shading_color_mode` row. */
    private fun layerShadingColor(layer: BackgroundLayer): Int {
        val accent = currentAccentColor.takeIf { it != 0 } ?: defaultSeekBarColor
        return when (layer.effectiveColor) {
            BackgroundLayerColor.ALBUM -> PaletteTransforms.shadingTone(accent)
            BackgroundLayerColor.SECONDARY ->
                PaletteTransforms.shadingTone(resolvedSecondaryAccent())
            BackgroundLayerColor.TERTIARY ->
                PaletteTransforms.shadingTone(resolvedTertiaryAccent())
            BackgroundLayerColor.DESATURATED ->
                PaletteTransforms.shadingTone(PaletteTransforms.softenedAlbumAccent(accent))
            BackgroundLayerColor.CUSTOM -> parseHexColorOrNull(layer.customColor) ?: Color.BLACK
            else -> Color.BLACK
        }
    }

    /** An accent-floor layer's colour, on the same terms as `wear_accent_floor_color_mode`. */
    private fun layerFloorColor(layer: BackgroundLayer): Int {
        val accent = currentAccentColor.takeIf { it != 0 } ?: defaultSeekBarColor
        return when (layer.effectiveColor) {
            BackgroundLayerColor.SECONDARY -> resolvedSecondaryAccent()
            BackgroundLayerColor.TERTIARY -> resolvedTertiaryAccent()
            BackgroundLayerColor.DESATURATED -> PaletteTransforms.softenedAlbumAccent(accent)
            BackgroundLayerColor.BLACK -> Color.BLACK
            BackgroundLayerColor.CUSTOM -> parseHexColorOrNull(layer.customColor) ?: accent
            else -> accent
        }
    }

    /**
     * Native background renderer used only by Classic; Compose faces draw the same stack inside
     * their own canvas so layout and background remain independently selectable.
     *
     * It carries the shading pass too, which used to live on its own `album_art_scrim` View above
     * this one. Two sibling Views can only ever be in the order the layout declares, and the order
     * of these treatments is a user choice now - so the whole stack has to be one drawing.
     */
    private fun applyPlayerBackground() {
        binding.playerBackground.background = playerBackgroundDrawable(
                playerBackgroundLayers(), resources.displayMetrics.density)
        updateGlass()
        if (!overlayActive) layRingOnPlayer()
        applyClassicInk()
        if (inAmbient) return
        val ground = playerGround()
        val paleScene = isPaleScene
        updateFaceState {
            it.copy(
                    coverGround = if (screenFace in CoverInk.LAYOUTS || screenFace == "chat" || paleScene) {
                        CoverInk.groundOf(screenFace, ground)
                    } else null,
                    sceneVeil = sceneVeil,
                    rowGround = if (screenFace in CoverInk.WITH_ROW) RowGround.on(ground)
                    else RowGround(),
                    // A plate or an outline of the user's choice is what the line reads on instead.
                    titleHeld = titleBackdropSpec.isNone && titleOutlineSpec.isNone &&
                            (titleAdaptiveContrast || titleAccentColor == 0),
                    artistHeld = artistBackdropSpec.isNone && artistAdaptiveContrast)
        }
        val underButtons = if (screenFace !in CoverInk.WITH_BUTTONS && !paleScene) null else ground.band(
                TextAreas.miniButtons(MiniButtonPlacement.fromPreference(screenButtonsCurveStyle)))
        if (underButtons != miniButtonGround) {
            miniButtonGround = underButtons
            styleScreenButtons()
        }
    }

    /** What the View faces write the title, the time and a status in: see [applyClassicInk]. */
    private var classicInk = Color.WHITE
    private var classicTimeInk = Color.WHITE
    private var classicStatusInk = Color.WHITE
    private var artistLineIsStatus = false

    /**
     * Settles the white of Classic and Matejdro - the title left on its own colour, the time and
     * the "Playback stopped" line - against the cover behind them. On a pale cover with no shading
     * there was nothing left of it. Called with the background, because it changes with the same
     * things, and where a line moves ([settleClassicAreas]): the fade that the background starts
     * with leaves the top of a pale cover pale and the bottom dark, so each line is measured where
     * it is. A plate or an outline of the user's choice is what the text reads on instead.
     */
    private fun applyClassicInk() {
        if (inAmbient || screenFace in composeFaces) return
        val onCover = titleBackdropSpec.isNone && titleOutlineSpec.isNone
        val ground = playerGround()
        fun inkOf(line: TextView): Int = if (!onCover) Color.WHITE
        else CoverInk.letters(Color.WHITE, ground.band(classicArea(line))).ink
        classicInk = inkOf(binding.textTitle)
        classicTimeInk = inkOf(binding.textPlaybackTime)
        classicStatusInk = inkOf(binding.textArtist)
        binding.textPlaybackTime.setTextColor(classicTimeInk)
        if (artistLineIsStatus) binding.textArtist.setTextColor(classicStatusInk)
        if (changingColors.value == null) {
            binding.textTitle.setTextColor(resolvedTitleTextColor() ?: classicInk)
            if (!artistLineIsStatus) binding.textArtist.setTextColor(resolvedArtistTextColor())
        }
        tintClassicSourceIcon()
        applyZoneInks()
        applyClassicTextShadows()
    }

    /** The soft shadow that a line of the View faces needs over this cover, see [CoverInk.letters]. */
    private fun holdClassicLine(line: TextView, held: Boolean) {
        val shadowed = held && screenFace !in composeFaces &&
                CoverInk.letters(line.currentTextColor, playerGround().band(classicArea(line))).shadowed
        if (shadowed) {
            line.setShadowLayer(CoverInk.SHADOW_BLUR_DP * resources.displayMetrics.density, 0f, 0f, CoverInk.SHADOW)
        } else {
            line.setShadowLayer(0f, 0f, 0f, 0)
        }
    }

    /** Where the words of [line] are on the screen. Before they are laid out, the middle of it. */
    private fun classicArea(line: TextView): TextArea {
        val screen = binding.root.height.toFloat()
        val words = line.layout?.height ?: 0
        if (screen <= 0f || words == 0 || line.height == 0) return TextAreas.line(.32f, .70f)
        line.getLocationInWindow(lineLocation)
        val middle = lineLocation[1] + line.height / 2f
        return TextAreas.line((middle - words / 2f) / screen, (middle + words / 2f) / screen)
    }

    private val lineLocation = IntArray(2)
    private var classicAreas: List<TextArea>? = null

    /** Measures the lines again where a longer title or another size has moved them. */
    private fun settleClassicAreas() {
        if (inAmbient || screenFace in composeFaces) return
        val areas = listOf(binding.textTitle, binding.textArtist, binding.textPlaybackTime).map(::classicArea)
        if (areas == classicAreas) return
        classicAreas = areas
        applyClassicInk()
    }

    /** What the player lies on, read small: [composedBackdrop], or what hides the cover. */
    private fun playerGround(): GroundPicture {
        val small = composedBackdrop()
        // Split has its panel even where its cover is hidden, and that is in the picture already. So is a
        // pale colour that was picked for the background.
        val fill = if (playerBackgroundStyle.hidesArtwork && screenFace != "split" && !playerBackgroundLayers().arePale)
            hiddenGroundColor() else null
        playerGround?.takeIf { playerGroundKey == composedBackdropKey && playerGroundFill == fill }?.let { return it }
        val pixels = IntArray(small.width * small.height)
        if (fill != null) pixels.fill(fill)
        else small.getPixels(pixels, 0, small.width, 0, 0, small.width, small.height)
        playerGroundKey = composedBackdropKey
        playerGroundFill = fill
        val bare = GroundPicture(small.width, small.height, pixels)
        sceneVeil = CoverInk.sceneVeil(screenFace, bare, playerBackgroundLayers().arePale)
        return bare.under(sceneVeil).also { playerGround = it }
    }

    /** What is laid over the cover behind a scene, settled with [playerGround]. */
    private var sceneVeil = 0

    private var playerGround: GroundPicture? = null
    private var playerGroundKey: Any? = null
    private var playerGroundFill: Int? = null

    /** What is painted where the background style shows no cover. */
    private fun hiddenGroundColor(): Int = playerBackgroundStyle.flatAlbumFill?.let(::flatAlbumFillColor)
            ?: Color.BLACK

    /**
     * What the player's own ring lies on where all of that is light: a pale cover that nothing
     * darkens, on which a ring in the cover's colours is pale too. Null anywhere else, and the ring
     * is drawn as its style has it.
     */
    private fun playerRingGround(): GroundPicture? =
            if (screenFace in BackgroundLayerStack.SELF_BACKDROP_FACES) null
            else playerGround().takeIf { it.ringInk != null }

    /** A picked colour stays as it is there: only the part that is not played yet turns dark. */
    private fun layRingOnPlayer() {
        binding.seekBar.keepsColor = progressPicked
        binding.seekBar.ground = playerRingGround()
    }

    private val glassBackdrop by lazy(LazyThreadSafetyMode.NONE) {
        GlassBackdrop(lifecycleScope, onReady = ::publishGlass)
    }

    /** The glass that this layout's playback buttons are made of or lie on, if there is any. */
    private fun playbackGlass(): GlassStyle? = faceState.value.transportStyle.let {
        TransportRow.glass(screenFace, it) ?: TransportRow.sheet(screenFace, it)
    }?.style

    private fun miniButtonGlass(): GlassStyle? = GlassLook.ofButton(screenButtonsBgStyle)?.style

    /**
     * Has the picture behind the glass controls made again. It is called with the background,
     * because it changes with the same things: the cover, its colours and the settings about them.
     */
    private fun updateGlass() {
        // No always-on screen has glass, and the picture made there would be the first after it.
        if (inAmbient) return
        glassBackdrop.show(setOfNotNull(playbackGlass(), miniButtonGlass()), ::glassScene)
    }

    private fun glassScene(): GlassScene {
        val accent = currentAccentColor.takeIf { it != 0 } ?: defaultSeekBarColor
        if (screenFace in BackgroundLayerStack.SELF_BACKDROP_FACES) {
            return GlassScene.Plain(Legibility.withTone(accent, 30.0))
        }
        val metrics = resources.displayMetrics
        return GlassScene.Cover(
                art = preparedArtwork(latestAlbumArt).takeUnless { albumArtHidden },
                filter = resolveAlbumArtFilter(albumArtFilter, playerBackgroundStyle),
                blurPx = if (blurAlbumArtBackground) blurRadiusPx else 0f,
                squareCorner = playerBackgroundStyle.squareCornerRadiusFraction,
                layers = playerBackgroundLayers(),
                frame = faceState.value.frameShape,
                primary = accent,
                secondary = resolvedSecondaryAccent(),
                tertiary = resolvedTertiaryAccent(),
                softened = colorTreatment == "desaturated",
                widthPx = binding.root.width.takeIf { it > 0 } ?: metrics.widthPixels,
                heightPx = binding.root.height.takeIf { it > 0 } ?: metrics.heightPixels,
                density = metrics.density)
    }

    private fun publishGlass() {
        val behindMiniButtons = glassBackdrop.pictureFor(miniButtonGlass())
        screenButtonViews().forEach { (_, button) ->
            (button.background as? GlassButtonDrawable)?.behind = behindMiniButtons
        }
        // Chat draws the mini buttons itself, and has no playback buttons of glass.
        updateFaceState {
            it.copy(glassBehind = glassBackdrop.pictureFor(playbackGlass()) ?: behindMiniButtons)
        }
    }

    /**
     * The layers the player's backdrop draws right now.
     *
     * The idle screen is its own presentation - a centred column, not a player - so an authored
     * backdrop behind it was always suppressed. The shading was not, because it used to live on a
     * separate View, and it is what keeps "Nothing playing" readable over the last cover. Keeping
     * only the shading layers preserves both halves of that.
     */
    private fun playerBackgroundLayers(): List<ResolvedBackgroundLayer> =
            resolvedBackgroundLayers().let { resolved ->
                if (binding.idleStateGroup.visibility == View.VISIBLE) {
                    resolved.filterIsInstance<ResolvedBackgroundLayer.Shade>()
                } else {
                    resolved
                }
            }

    private fun playerBackgroundDrawable(
            layers: List<ResolvedBackgroundLayer>,
            density: Float,
            heard: Float = faceState.value.moonHeard
    ): PlayerBackgroundDrawable = PlayerBackgroundDrawable(
            layers = layers,
            frame = faceState.value.frameShape,
            primary = currentAccentColor.takeIf { it != 0 } ?: defaultSeekBarColor,
            secondary = resolvedSecondaryAccent(),
            tertiary = resolvedTertiaryAccent(),
            materialSurface = currentAccentColor.takeIf { it != 0 } ?: defaultSeekBarColor,
            materialSurfaceSoftened = colorTreatment == "desaturated",
            density = density,
            round = resources.configuration.isScreenRound,
            // A Compose layout draws its own, and this one is what its text is measured on.
            wholeGradients = screenFace in composeFaces).also { it.heard = heard }

    /** Keep the bezel scrubber inert whenever another full-screen surface owns input. Merely
     * fading the ring to alpha=0 is insufficient because an invisible View remains hit-testable. */
    private fun updateEdgeSeekTouchState() {
        binding.seekBar.touchSeekingEnabled =
                edgeSeekEnabled && playbackSeekable && !overlayActive
    }

    /**
     * Applies the selected now-playing face (see NowPlayingFace.kt): "classic" keeps the
     * original View presentation; "expressive" swaps the central rendering - text block,
     * bezel seek ring, center tap zone and quadrant hint icons - for the Compose face. The
     * classic views keep being updated while hidden (ambient mode and the quick panel read
     * from them), and every input layer stays shared between faces. Ambient always reverts
     * to the classic presentation - see [ambientCallback].
     */
    private fun applyScreenFace() {
        if (ambientObserver.isAmbient) {
            return
        }
        applyScreenFaceNow()
    }

    /** [applyScreenFace] without the ambient guard - onExitAmbient MUST use this variant:
     *  inside the exit callback [AmbientLifecycleObserver.isAmbient] can still report true,
     *  which made the guarded call a silent no-op and left ambient-only visibilities (e.g. the
     *  force-shown edge seek ring) leaking into the interactive screen. */
    private fun applyScreenFaceNow() {
        val composeFace = screenFace in composeFaces
        if (composeFace) {
            composeFaceKind.value = screenFace
        }
        // Verse is the only face that shows the song's words, and looking them up costs a network
        // request on the phone per track - so the feed follows the face rather than running for
        // everyone. Driven from here because this is the one place the applied face is settled,
        // including when the phone pushes a new choice while the screen is already up.
        updateLyricsFeed()
        // Same rule, same reason: the phone reads a file (and, if the user switched it on,
        // queries a service) to answer this, so nobody who has not selected the face pays.
        viewModel.setMetadataEnabled(showsFace(FACE_METADATA))
        // Ribbon and Carousel make the surrounding covers part of the face, not a secondary queue
        // screen. Warm the cached list immediately when one becomes visible, then refresh it
        // without changing the current player state. Both still degrade to the current cover alone
        // if an app exposes no playback queue.
        if (screenFace in ThemeAppearance.QUEUE_ART_FACES) {
            viewModel.customList.value?.let(::updateUpNextPreview)
            // Asked for once when such a face is chosen - it wants the larger thumbnails a list
            // does not, so the queue already held may be too small to draw. Not again on every
            // wake: onExitAmbient re-applies the face each time the wrist comes up, and a queue
            // republished on each of those was a full publication per glance.
            if (queueRequestedForFace != screenFace) {
                queueRequestedForFace = screenFace
                viewModel.refreshPlaybackQueueSilently()
            }
        } else {
            queueRequestedForFace = null
        }
        // Changing the face - or the artwork source with it - changes *which* picture is the
        // backdrop, and nothing else would notice: both LiveData already delivered whatever they
        // held. Explicitly interactive: this function is the unguarded variant onExitAmbient calls
        // precisely because isAmbient can still be true there, and passing that flag through would
        // re-apply the blurred always-on treatment over the wake-up.
        applyBackdropArtwork(resolveBackdropArtwork(), ambient = false)
        binding.expressiveFace.visibility = if (composeFace) View.VISIBLE else View.GONE
        // Kept up on the idle screen for its shading pass - see setIdleStateVisible.
        binding.playerBackground.visibility = if (composeFace) View.GONE else View.VISIBLE
        applyPlayerBackground()
        binding.classicTextBlock.visibility = if (composeFace) View.GONE else View.VISIBLE
        renderPlaybackTimeText()
        // Both View faces share that block, so which of the two is showing decides its geometry.
        if (!composeFace) applyClassicBandGeometry()
        // Keep the bezel View/hit target present when only the arc is hidden. onTouchEvent passes
        // non-bezel touches through, so this does not steal the layouts' central controls.
        binding.seekBar.drawProgress = edgeProgressVisible
        binding.seekBar.visibility =
                if (shouldKeepEdgeSeekView(edgeProgressVisible, edgeSeekEnabled)) View.VISIBLE else View.GONE
        updateEdgeSeekTouchState()
        // This layer sits below all interactive Compose controls and above the quadrants.
        // It handles the part of the circle outside the face's painted play button.
        binding.centerTapZone.visibility = View.VISIBLE
        configureScreenButtonsGeometry()
        styleScreenButtons()
        syncScreenButtonsVisibility()
        applyScreenThemeNow()
    }

    private fun applyScreenTheme() {
        if (ambientObserver.isAmbient) {
            return
        }
        applyScreenThemeNow()
    }

    /** [applyScreenTheme] without the ambient guard - see [applyScreenFaceNow]. */
    private fun applyScreenThemeNow() {
        val icons = listOf(binding.iconTop, binding.iconBottom, binding.iconLeft, binding.iconRight)
        val alwaysShowTime = faceBool(MiscPreferences.ALWAYS_SHOW_TIME)
        val tokens = screenTheme.tokens

        // The backdrop is never theme-owned. Gesture regions, the center tap zone, seek ring,
        // text and the user-configured mini buttons keep their existing geometry for every theme -
        // only the quadrant hint icons' opacity and size change.

        if (screenFace in composeFaces) {
            // Compose faces resolve the same tokens from NowPlayingFaceState. The host still owns
            // the shared art/scrim, while Vinyl and Poster deliberately paint their own backdrop.
            icons.forEach { it.visibility = View.GONE }
            binding.ambientClock.visibility = View.GONE
            return
        }

        val iconSizeDefault = resources.getDimensionPixelSize(R.dimen.music_screen_icon_size)
        val iconSize = (iconSizeDefault * tokens.iconScale).roundToInt()
        icons.forEach { icon ->
            val hideTop = icon === binding.iconTop && alwaysShowTime
            icon.visibility = if (playerControlsVisible && !hideTop) View.VISIBLE else View.GONE
            icon.alpha = tokens.iconAlpha
            val params = icon.layoutParams
            params.width = iconSize
            params.height = iconSize
            icon.layoutParams = params
        }
        binding.ambientClock.visibility = if (alwaysShowTime) View.VISIBLE else View.GONE
    }

    /** The four quadrant hints, paired with the quadrant each one describes. The hint views are
     *  also where the tap confirmation reads each quadrant's single-tap icon from, which is kept
     *  current by `buttonConfigObserver` whether or not the hint itself is drawn. */
    private fun quadrantHintViews(): List<Pair<Int, ImageView>> = listOf(
            ScreenQuadrant.TOP to binding.iconTop,
            ScreenQuadrant.BOTTOM to binding.iconBottom,
            ScreenQuadrant.LEFT to binding.iconLeft,
            ScreenQuadrant.RIGHT to binding.iconRight)

    private val notificationObserver = Observer<Notification?> {
        if (it == null) {
            return@Observer
        }

        val notificationPopup = binding.notificationPopup

        notificationPopup.title.text = it.title
        notificationPopup.body.text = it.description
        // The tap target covers the text, so it carries the words TalkBack would otherwise skip.
        notificationPopup.clickableFrame.contentDescription =
                listOfNotNull(it.title, it.description).filter { text -> text.isNotBlank() }
                        .joinToString(". ")
        notificationPopup.backgroundImage.setImageBitmap(it.background)

        showNotification(it)
    }

    private val phoneVolumeListener = Observer<Float> {
        binding.volumeBar.volume = it
        if (overlayActive && activeOverlayKind == OverlayKind.VOLUME) applyVolumeOverlayStyle()
        panelBlockViews?.onVolume(it)
    }

    private val sleepTimerListener = Observer<SleepTimerReading> { reading ->
        panelBlockViews?.onSleepTimer(reading)
    }

    private val audioOutputListener = Observer<CustomListItemWithIcon?> { output ->
        panelBlockViews?.onAudioOutput(output?.listItem?.entryTitle, output?.icon)
    }

    private val playbackPositionObserver = Observer<PlaybackPosition?> { position ->
        // While the crown or a held button moves through the track, the ring shows the pending seek
        // target - don't let the live position ticker yank it back to the playing position. The
        // commit runnable clears the pending fraction and seekTo() re-anchors the position, so
        // ticks resume from the scrubbed point right after.
        if (pendingSeekFraction != null) {
            return@Observer
        }

        if (position == null || position.durationMs <= 0) {
            binding.seekBar.seekable = false
            playbackSeekable = false
            updateEdgeSeekTouchState()
            hasPlaybackPosition = false
            // No length is also what a live stream looks like, and there the line is not blank: it
            // says so. Both the host's own line and every face's go through the same flag.
            isLiveStream = position?.live == true
            updatePlaybackTimeVisibility()
            updateFaceState {
                it.copy(
                        seekable = false,
                        live = isLiveStream,
                        liveLabel = if (isLiveStream) getString(R.string.playback_live) else it.liveLabel)
            }
            lastKnownPositionMs = 0L
            lastKnownDurationMs = 0L
            binding.seekBar.trackDurationMs = 0L
            panelBlockViews?.onPosition(0L, 0L, false)
            updateDeveloperOverlay()
            return@Observer
        }

        lastKnownPositionMs = position.positionMs
        lastKnownDurationMs = position.durationMs
        binding.seekBar.trackDurationMs = position.durationMs
        playbackSeekable = position.seekable
        panelBlockViews?.onPosition(position.positionMs, position.durationMs, position.seekable)
        // Duration is enough to draw progress; session seek capability only gates interaction.
        binding.seekBar.seekable = true
        updateEdgeSeekTouchState()
        isLiveStream = false
        hasPlaybackPosition = true

        // Under the quick panel the face is out of sight, and each tick still recomposed it and
        // redrew its ring twice a second, in the middle of the panel's scroll. The panel's own
        // readout above keeps moving; hideOverlay hands the face the position it missed.
        if (isQuickActionsPanelShowing()) return@Observer

        binding.seekBar.progress = position.positionMs.toFloat() / position.durationMs

        updateFaceState {
            it.copy(
                    progress = position.positionMs.toFloat() / position.durationMs,
                    seekable = position.seekable,
                    positionMs = position.positionMs,
                    durationMs = position.durationMs,
                    live = false
            )
        }

        updatePlaybackTimeVisibility()
        renderPlaybackTimeText()
        updateDeveloperOverlay()
    }

    /**
     * Writes the Classic track-time line - only while it is on screen, and only when it reads
     * differently.
     *
     * The position ticks twice a second and this line was rewritten on every tick, visible or not:
     * on every Compose face it sits in a hidden block, and each write still asked the whole View
     * hierarchy for a layout pass. It changes once a second at most, and whoever shows it again
     * (a face switch, the time mode, the wrist coming up) calls this so it never shows a stale time.
     */
    private fun renderPlaybackTimeText() {
        if (!(hasPlaybackPosition || isLiveStream) || !binding.textPlaybackTime.isShown) return
        val text = if (isLiveStream) {
            getString(R.string.playback_live)
        } else {
            // Classic and Matejdro are drawn with both times, as the Compose faces mostly are.
            TrackTimeFormat.readout(trackTimeCount, lastKnownPositionMs, lastKnownDurationMs,
                    drawn = TrackTimeFormat.Count.ELAPSED_WITH_LENGTH)
        }
        if (binding.textPlaybackTime.text?.toString() != text) {
            binding.textPlaybackTime.text = text
        }
    }

    /** Applies [MiscPreferences.WEAR_TRACK_TIME_MODE] on top of the base requirement that a
     *  usable position exists. Ambient mode is left alone: onEnterAmbient force-hides the line
     *  (a once-a-minute position would just look frozen) and onExitAmbient calls back here. */
    private fun updatePlaybackTimeVisibility() {
        if (ambientObserver.isAmbient) {
            return
        }
        val allowedByMode = when (trackTimeMode) {
            "never" -> false
            "playing" -> isMusicPlaying
            "paused" -> !isMusicPlaying
            else -> true
        }
        // A live stream has no position to speak of but still has a line to fill.
        val hasTimeToShow = hasPlaybackPosition || isLiveStream
        binding.textPlaybackTime.visibility =
                if (hasTimeToShow && allowedByMode) View.VISIBLE else View.GONE
        updateFaceState { it.copy(showTrackTime = hasTimeToShow && allowedByMode) }
        renderPlaybackTimeText()
    }

    private fun formatPlaybackTime(timeMs: Long): String = TrackTimeFormat.format(timeMs)

    private val volumeBarPopupListener = Observer<Unit?> {
        showVolumeBar()
    }

    private val openActionsMenuListener = Observer<Unit?> {
        startMenu(showCustomList = false)
    }

    private val openQuickActionsPanelListener = Observer<Unit?> {
        showQuickActionsPanel()
    }

    private val openPlaybackQueueScreenListener = Observer<Unit?> {
        startActivity(Intent(this, QueueActivity::class.java))
    }

    private val openLyricsScreenListener = Observer<Unit?> {
        openLyricsScreen()
    }

    private val openVolumeScreenListener = Observer<Unit?> {
        startActivity(Intent(this, VolumeActivity::class.java))
    }

    private val openProgressScreenListener = Observer<Unit?> {
        startActivity(Intent(this, ProgressActivity::class.java))
    }

    /**
     * Says that the playing app would not skip or seek - see [TransportRefusal]. The system's
     * failure confirmation rather than anything drawn on the face: it is rare, it has to be read,
     * and it must not depend on which of twenty-one faces is on screen.
     */
    private val actionRefusedListener = Observer<TransportRefusal?> { refusal ->
        if (refusal == null || isFinishing || isDestroyed) return@Observer
        val app = viewModel.musicState.value?.data?.sourceAppName?.takeIf { it.isNotBlank() }
        if (refusal == TransportRefusal.LIKE) {
            // Small, over the player: the heart has already gone back to what it was.
            buzzCannot()
            showPlayerMessage(
                    if (app != null) getString(R.string.refused_like_app, app)
                    else getString(R.string.refused_like), REFUSAL_MESSAGE_MS.toLong())
            return@Observer
        }
        val message = when (refusal) {
            TransportRefusal.SKIP_NEXT, TransportRefusal.SKIP_PREVIOUS ->
                if (app != null) getString(R.string.refused_skip_app, app) else getString(R.string.refused_skip)
            TransportRefusal.SEEK ->
                if (app != null) getString(R.string.refused_seek_app, app) else getString(R.string.refused_seek)
            TransportRefusal.AUDIO_OUTPUT -> getString(R.string.refused_audio_output)
            TransportRefusal.LIKE -> return@Observer
        }
        startActivity(Intent(this, androidx.wear.activity.ConfirmationActivity::class.java)
                .putExtra(androidx.wear.activity.ConfirmationActivity.EXTRA_ANIMATION_TYPE,
                        androidx.wear.activity.ConfirmationActivity.FAILURE_ANIMATION)
                .putExtra(androidx.wear.activity.ConfirmationActivity.EXTRA_MESSAGE, message)
                // A sentence to read, not a tick to glance at: the default second is too short.
                .putExtra(androidx.wear.activity.ConfirmationActivity.EXTRA_ANIMATION_DURATION_MILLIS,
                        REFUSAL_MESSAGE_MS))
    }

    private val openPhoneAudioOutputListener = Observer<Unit?> {
        val state = viewModel.musicState.value?.data
        if (state?.audioOutputs == true || state?.audioOutputList == true) {
            startMenu(showCustomList = true, customListId = CustomLists.AUDIO_OUTPUTS)
        } else {
            PhoneAudioOutput.open(this, ::sayContinueOnPhone)
        }
    }

    /** What was opened is on the phone, so the wrist says where to look - the same confirmation a
     *  streaming shortcut opened on the phone shows. */
    private fun sayContinueOnPhone() {
        if (!isFinishing && !isDestroyed) showContinueOnPhone(this)
    }

    private val openFacePickerListener = Observer<Unit?> {
        startActivity(Intent(this, FacePickerActivity::class.java))
    }

    /**
     * Feeds the Verse face its words.
     *
     * Only the synced case produces lines. Unsynced lyrics are deliberately dropped rather than
     * shown as a block: this face's whole composition is "the line being sung", and a wall of
     * untimed text has no line being sung - the face's title card is the honest rendering of that
     * and looks like a design rather than a failure.
     *
     * `pending` is kept distinct from "no lines" so the face can hold its title card back at full
     * strength while an answer is still on its way, instead of asserting a track has no lyrics a
     * moment before its lyrics arrive.
     */
    /** The Metadata face's table. Null until the phone answers - which is that face's own empty
     *  state, not a spinner: the point of the screen is that it draws from what is already here. */
    private val trackMetadataObserver = Observer<com.svartifoss.snfell.proto.TrackMetadata?> { meta ->
        updateFaceState { face -> face.copy(metadata = meta) }
    }

    private val lyricsStateObserver = Observer<LyricsUiState?> { state ->
        panelBlockViews?.onLyrics(state)
        val lines = (state as? LyricsUiState.Synced)?.lines.orEmpty()
        updateFaceState { face ->
            face.copy(lyricLines = lines, lyricsPending = state is LyricsUiState.Loading)
        }
    }

    /**
     * Opens the lyrics screen, handing it the accent already resolved here.
     *
     * Passing the colour rather than letting that screen work it out is what stops it opening on
     * the default accent and correcting itself a moment later: album colour is extracted
     * asynchronously (see applyAccentColor), so a screen starting from scratch has nothing to draw
     * with for the first frames. It re-derives its own once the artwork changes under it.
     */
    private fun openLyricsScreen() {
        startActivity(Intent(this, LyricsActivity::class.java)
                .putExtra(LyricsActivity.EXTRA_ACCENT_COLOR, currentAccentColor))
    }

    private val openStreamingShortcutsMenuListener = Observer<Unit?> {
        startMenu(
                showCustomList = true,
                customListId = CustomLists.PLAYLIST_SHORTCUTS
        )
    }

    private val openPlayersMenuListener = Observer<Unit?> {
        startMenu(showCustomList = true, customListId = CustomLists.OPEN_PLAYERS)
    }

    /**
     * A playlist picked from the quick panel's rows, opened on its own screen. A picker like the
     * menu: the choice comes back here and runs on this activity's view model, so a failure to
     * reach the phone surfaces on the player the same way any other pick's does.
     */
    private val openShortcutScreenListener = Observer<ShortcutDetailUi?> { detail ->
        if (detail == null) return@Observer
        shortcutScreenLauncher.launch(ShortcutDetailActivity.intentFor(this, detail, execute = false))
    }

    private val shortcutScreenLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != RESULT_OK) return@registerForActivityResult
        val entryId = result.data?.getStringExtra(ShortcutDetailActivity.RESULT_EXTRA_ENTRY_ID)
                ?: return@registerForActivityResult
        viewModel.executeItemFromCustomMenu(
                CustomLists.PLAYLIST_SHORTCUTS,
                entryId,
                ShortcutDetailActivity.playModeOf(result.data))
    }

    private val closeAppListener = Observer<Unit?> {
        finish()
    }

    /**
     * MenuActivity is a pure picker - the chosen entry comes back here and is executed on THIS
     * activity's view model, so watch-executed actions (volume, search, open menu) raise their
     * events (volume popup, voice input, ...) where they can actually be shown.
     */
    private val menuLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != RESULT_OK) {
            return@registerForActivityResult
        }
        val data = result.data ?: return@registerForActivityResult

        val actionIndex = data.getIntExtra(MenuActivity.RESULT_EXTRA_ACTION_INDEX, -1)
        if (actionIndex >= 0) {
            runMenuEntry(actionIndex)
            return@registerForActivityResult
        }

        if (data.getBooleanExtra(MenuActivity.RESULT_EXTRA_OPEN_HELP, false)) {
            openGestureHelp()
            return@registerForActivityResult
        }

        if (data.getBooleanExtra(MenuActivity.RESULT_EXTRA_PAIR_OUTPUT, false)) {
            PhoneAudioOutput.pair(this, ::sayContinueOnPhone)
            return@registerForActivityResult
        }

        val listId = data.getStringExtra(MenuActivity.RESULT_EXTRA_LIST_ID)
        val entryId = data.getStringExtra(MenuActivity.RESULT_EXTRA_ENTRY_ID)
        if (listId == CustomLists.AUDIO_OUTPUTS &&
                viewModel.musicState.value?.data?.audioOutputs != true) {
            // This phone shows where the sound can go and lets nobody but the person move it.
            PhoneAudioOutput.open(this, ::sayContinueOnPhone)
            return@registerForActivityResult
        }
        if (listId != null && entryId != null) {
            // Play or Shuffle when the menu showed the shortcut's own screen; as saved otherwise.
            viewModel.executeItemFromCustomMenu(
                    listId, entryId, ShortcutDetailActivity.playModeOf(data))
        }
    }

    private fun startMenu(showCustomList: Boolean, customListId: String? = null) {
        menuLauncher.launch(
                Intent(this, MenuActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        .putExtra(MenuActivity.EXTRA_SHOW_CUSTOM_LIST, showCustomList)
                        .putExtra(MenuActivity.EXTRA_CUSTOM_LIST_ID, customListId)
        )
    }

    private val customListListener = Observer<CustomListWithBitmaps?> { list ->
        list?.let(::updateUpNextPreview)
    }

    /** Opens the menu on a list the phone pushed: search results, a page of the library, ... */
    private val menuListListener = Observer<CustomListWithBitmaps?> { list ->
        // The menu shows a newer list in place by itself, so this one only opens it. Not over the
        // quick panel, which asked for nothing of the kind.
        if (list == null || isQuickActionsPanelShowing() ||
                !DisplayedMenuList.isNew(preferences, list)) {
            return@Observer
        }
        startMenu(showCustomList = true)
        DisplayedMenuList.remember(preferences, list)
    }

    private val stemButtonListener = { buttonKeyCode: Int, gesture: Int ->
        val button = ButtonInfo(true, buttonKeyCode, gesture)
        when {
            // The press was held back to see whether it was one. With nothing to move through it
            // is still a press.
            gesture == GESTURE_LONG_TAP ->
                hold(button) || runControl(ButtonInfo(true, buttonKeyCode, GESTURE_SINGLE_TAP))
            gesture == GESTURE_DOUBLE_TAP -> runControl(button, ::buzzForDoubleTap)
            // The bezel has notches of its own, which the finger already feels.
            buttonKeyCode == SpecialButtonCodes.TURN_ROTARY_CW ||
                    buttonKeyCode == SpecialButtonCodes.TURN_ROTARY_CCW -> runControl(button) {}
            else -> runControl(button)
        }
    }

    val backButtonOverrideCallback = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            stemButtonsManager.simulateKeyPress(KeyEvent.KEYCODE_BACK)
        }
    }

    private val quickActionsPanelBackCallback = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            hideOverlay()
        }
    }

    private val lessonBackCallback = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() = lesson.back()
    }

    /** Opens the lesson for whoever has not been through this version of it. */
    private fun openLessonIfNew() {
        if (lesson.isOpen ||
                localUiPrefs().getInt(KEY_GESTURE_GUIDE_VERSION, 0) >= GESTURE_GUIDE_VERSION) {
            return
        }
        lessonBackCallback.isEnabled = true
        lesson.open(lessonPages())
    }

    /** The pages again, from the controls assigned right now. */
    private fun updateLesson() {
        if (lesson.isOpen) lesson.update(lessonPages())
    }

    private fun lessonPages(): List<GuidePage> =
            gestureGuide().lesson(centerLongPressAction, asksForNotifications = !mayPostNotifications())

    /** Only the end of the lesson, or skipping it, stops it from being offered again. */
    private fun onLessonClosed(completed: Boolean) {
        lessonBackCallback.isEnabled = false
        if (!completed) return
        localUiPrefs().edit().putInt(KEY_GESTURE_GUIDE_VERSION, GESTURE_GUIDE_VERSION).apply()
        maybeRequestNotificationPermission()
    }

    /** What the lesson and the help screen say, from the controls in use right now. */
    private fun gestureGuide(): GestureGuide {
        val config = viewModel.currentButtonConfig.value
        return GestureGuide(
                text = { getString(it) },
                assignment = { control ->
                    config?.getAction(control)?.let {
                        GestureGuide.Assignment(
                                it.key, it.title ?: StandardActionTitles.get(this, it.key),
                                movesTrack = holdDirection(config, control) != 0)
                    }
                })
    }

    /** The controls of this watch that are not on the glass, for the help screen. */
    private fun guideHardware(): GestureGuide.Hardware {
        val config = viewModel.currentButtonConfig.value
        val buttons = WatchInfoSender.getAvailableButtonsOnWatch(this)
        // A bezel with notches is two buttons once the user gave them something to do.
        val turnsAreButtons = SpecialButtonCodes.TURN_ROTARY_CW in buttons && config != null &&
                (config.isPhysicalControlAssigned(SpecialButtonCodes.TURN_ROTARY_CW) ||
                        config.isPhysicalControlAssigned(SpecialButtonCodes.TURN_ROTARY_CCW))
        return GestureGuide.Hardware(
                crown = rotaryAction().takeUnless { turnsAreButtons },
                buttons = buttons.map { it to WatchInfoSender.getButtonLabel(this, it) },
                armGesture = getString(when (ArmGesture.parse(
                        Preferences.getString(preferences, MiscPreferences.WEAR_ARM_GESTURE))) {
                    ArmGesture.TWIST_TWICE -> R.string.guide_twist_twice
                    ArmGesture.TWIST_THREE_TIMES -> R.string.guide_twist_three_times
                    ArmGesture.HAMMER_TWICE -> R.string.guide_hammer_twice
                }))
    }

    private fun openGestureHelp() {
        GestureTips.noteUsed(localUiPrefs(), GestureTip.HELP)
        GestureHelpActivity.open(
                this,
                gestureGuide().help(centerLongPressAction, guideHardware()))
    }

    /** The player's colour as the lesson writes with it, on black. */
    private fun guideAccent(): Int =
            WatchTheme.accentForText(currentAccentColor.takeIf { it != 0 } ?: defaultSeekBarColor)

    private var tipPending = false

    /** The app was opened by the person, not brought back by the system. */
    private fun noteOpening() {
        GestureTips.countOpening(localUiPrefs())
        tipPending = true
    }

    private val showTip = Runnable {
        if (lesson.isOpen || inAmbient || overlayActive || !hasWindowFocus() || !isMusicPlaying) {
            return@Runnable
        }
        tipPending = false
        val tip = GestureTips.read(localUiPrefs()).pick(possibleTips()) ?: return@Runnable
        GestureTips.noteShown(localUiPrefs(), tip)
        showPlayerMessage(getString(when (tip) {
            GestureTip.QUICK_ACTIONS -> R.string.tip_quick_actions
            GestureTip.HOLD_AN_EDGE -> R.string.tip_hold_edge
            GestureTip.HELP -> R.string.tip_help
        }), TIP_MS)
    }

    private fun centerDoubleOpensPanel(): Boolean {
        val control = ButtonInfo(false, CenterButton.TAP, GESTURE_DOUBLE_TAP)
        val key = viewModel.currentButtonConfig.value?.getAction(control)?.key
        return key == null || key == StandardActions.ACTION_OPEN_QUICK_ACTIONS_PANEL
    }

    /** The tips that are true on this watch, with these controls and this song. */
    private fun possibleTips(): Set<GestureTip> = buildSet {
        if (centerDoubleOpensPanel()) add(GestureTip.QUICK_ACTIONS)
        add(GestureTip.HELP)
        val config = viewModel.currentButtonConfig.value
        val holdMoves = gesturesEnabledNow() && playbackSeekable &&
                listOf(ScreenQuadrant.LEFT, ScreenQuadrant.RIGHT).any {
                    holdDirection(config, ButtonInfo(false, it, GESTURE_SINGLE_TAP)) != 0 &&
                            config?.getAction(ButtonInfo(false, it, GESTURE_LONG_TAP)) == null
                }
        if (holdMoves) add(GestureTip.HOLD_AN_EDGE)
    }

    private val hideMessage = Runnable { hidePlayerMessage() }

    /** Says something over the player for a moment. Nothing under it stops working. */
    private fun showPlayerMessage(text: CharSequence, durationMs: Long) {
        if (inAmbient) return
        val message = binding.playerMessage
        message.text = text
        message.maxWidth = (binding.root.width * MESSAGE_WIDTH_FRACTION).roundToInt()
        handler.removeCallbacks(hideMessage)
        message.animate().cancel()
        if (message.visibility != View.VISIBLE) message.alpha = 0f
        message.visibility = View.VISIBLE
        message.animate().alpha(1f).setDuration(MESSAGE_FADE_MS).withEndAction(null).start()
        // Its height is the text's, so how much room the song has is known after the layout.
        message.doOnPreDraw { makeRoomFor(message) }
        handler.postDelayed(hideMessage, durationMs)
    }

    /**
     * Draws the text of Classic and Matejdro as much smaller as it takes to end above [message]. A
     * long title reaches down to where the message rests, and its last line was under it for as
     * long as it was read. Smaller and not higher, because the artist is already as wide as the
     * round glass allows at its height.
     */
    private fun makeRoomFor(message: View) {
        if (message.visibility != View.VISIBLE || binding.classicTextBlock.visibility != View.VISIBLE) return
        val block = binding.classicMetadataBlock
        val lines = listOf(binding.classicArtistRow, binding.textTitle, binding.textPlaybackTime)
                .filter { it.visibility == View.VISIBLE && it.height > 0 }
        if (lines.isEmpty() || block.height == 0) return
        val spot = Rect()
        binding.root.offsetDescendantRectToMyCoords(block, spot)
        val blockTop = spot.top + block.translationY
        val top = lines.minOf { it.top }
        val bottom = lines.maxOf { it.bottom }
        val room = message.top - MESSAGE_GAP_DP * resources.displayMetrics.density - blockTop - top
        block.pivotX = block.width / 2f
        block.pivotY = top.toFloat()
        scaleSong((room / (bottom - top)).coerceIn(MESSAGE_SMALLEST_SONG, 1f))
    }

    /** On the inner block: the fades of the panels run on the outer one's own animator. */
    private fun scaleSong(to: Float) {
        binding.classicMetadataBlock.animate().scaleX(to).scaleY(to)
                .setDuration(MESSAGE_FADE_MS).start()
    }

    /** What is said over the player - a tip, a notification - in the theme's own dark tone. Both
     *  were one fixed grey, the only thing on a tinted screen that belonged to no theme. */
    private fun tintNotices() {
        val tone = PaletteTransforms.tonalSurface(
                currentAccentColor.takeIf { it != 0 } ?: defaultSeekBarColor, NOTICE_TONE)
        fun tint(view: View, alpha: Int) {
            (view.background?.mutate() as? GradientDrawable)
                    ?.setColor(ColorUtils.setAlphaComponent(tone, alpha))
        }
        tint(binding.playerMessage, 0xE6)
        tint(binding.notificationPopup.solidBackground, 0xB3)
    }

    private fun hidePlayerMessage(atOnce: Boolean = false) {
        handler.removeCallbacks(hideMessage)
        val message = binding.playerMessage
        message.animate().cancel()
        if (atOnce) {
            binding.classicMetadataBlock.animate().cancel()
            binding.classicMetadataBlock.scaleX = 1f
            binding.classicMetadataBlock.scaleY = 1f
            message.visibility = View.GONE
        } else if (message.visibility == View.VISIBLE) {
            scaleSong(1f)
            message.animate().alpha(0f).setDuration(MESSAGE_FADE_MS)
                    .withEndAction { message.visibility = View.GONE }.start()
        }
    }

    private fun localUiPrefs(): SharedPreferences =
            getSharedPreferences(PREFS_LOCAL_UI, Context.MODE_PRIVATE)

    /**
     * The brightness the always-on display is drawn at right now: the chosen one, scaled down by
     * the night schedule when the hour falls inside it. The ambient screen refreshes about once a
     * minute, which is all the resolution a schedule needs.
     */
    private fun effectiveAodIntensity(): Float {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        return aodIntensity * aodNightDim.factorAt(hour)
    }

    /** Applies [effectiveAodIntensity] to what is already on the ambient screen, if it has moved. */
    private fun refreshAodIntensity() {
        val intensity = effectiveAodIntensity()
        if (binding.ambientClock.alpha == intensity &&
                binding.classicTextBlock.alpha == intensity) {
            return
        }
        binding.ambientClock.alpha = intensity
        binding.classicTextBlock.alpha = intensity
        // Still at 0 while it waits to be placed, which then gives it this.
        if (binding.screenButtonsRow.alpha > 0f) binding.screenButtonsRow.alpha = intensity
        updateFaceState { it.copy(ambientIntensity = intensity) }
    }

    /** Resolves [MiscPreferences.WEAR_AOD_STYLE]'s "follow" against the selected face; every
     *  other value picks its AOD presentation directly. */
    private fun effectiveAodStyle(): String = when (aodStyle) {
        // Compose faces each bring their own AOD variant; the classic face keeps classic AOD.
        "follow" -> if (screenFace in composeFaces) screenFace else "classic"
        // "minimal" was removed (it read almost identically to classic); a stored value falls back
        // to classic so existing installs keep a working AOD.
        "minimal" -> "classic"
        else -> aodStyle
    }

    /** Whether [face] is the player or its always-on screen, which can be that of another layout. */
    private fun showsFace(face: String): Boolean = screenFace == face || effectiveAodStyle() == face

    /** Resolves [MiscPreferences.WEAR_AOD_COLOR_MODE] into the color the expressive AOD strokes
     *  its outlines/glyphs with. Album/custom colors get their lightness floored so a dark
     *  accent doesn't vanish into the pure-black AOD background. */
    private fun resolvedAodTint(): Int = when (aodColorMode) {
        "album" -> liftForAodLegibility(currentAccentColor.takeIf { it != 0 } ?: defaultSeekBarColor)
        "custom" -> parseHexColorOrNull(aodCustomColor)?.let(::liftForAodLegibility) ?: Color.WHITE
        else -> FixedInk.forAmbient(aodColorMode)?.let(::liftForAodLegibility) ?: Color.WHITE
    }

    private fun liftForAodLegibility(color: Int): Int {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(color, hsl)
        hsl[2] = hsl[2].coerceAtLeast(0.60f)
        return ColorUtils.HSLToColor(hsl)
    }

    private fun aodTintWithAlpha(multiplier: Float): Int = ColorUtils.setAlphaComponent(
            resolvedAodTint(),
            (255f * multiplier.coerceIn(0f, 1f)).roundToInt()
    )

    /**
     * The single ARGB colour (opacity baked in) for the awake clock, resolved from the
     * WEAR_CLOCK_* prefs. Consumed by the Classic View clock and, via the face state, by the
     * Compose [FaceClock] - so both always agree.
     *
     * "dynamic" samples only the strip *under* the clock (top-centre), never the whole cover, and
     * picks whichever of white and black reads better over that strip's worst part. It reads the
     * composed backdrop - the cover with its filter and every shading layer over it - so a dimmed
     * light cover is measured as the dark band it is on screen (see [composedBackdrop]).
     */
    private fun resolveClock(): CoverInk.Letters {
        val letters = when (clockColorMode) {
            // The album colour is the only one derived rather than chosen, so it is the only one
            // the contrast correction is allowed to move - the same rule the artist line follows.
            // "dynamic" already resolves legibility its own way (black or white by the artwork
            // beneath), and correcting a picked colour would override an explicit decision. White
            // is what every clock starts with, so it gives way where the cover leaves none of it.
            "album" -> adaptedClockAlbumColor(
                    clockAlbumAccentColor.takeIf { it != 0 }
                            ?: currentAccentColor.takeIf { it != 0 }
                            ?: defaultSeekBarColor)
            "custom" -> CoverInk.Letters(parseHexColorOrNull(clockCustomColor) ?: Color.WHITE)
            "dynamic" -> TextAreas.clock(screenFace, dynamicClockInk(), ::clockBand)
            else -> FixedInk.of(clockColorMode)?.let { CoverInk.Letters(it) }
                    ?: TextAreas.clock(screenFace, Color.WHITE, ::clockBand)
        }
        return letters.copy(ink = letters.at(clockOpacity.coerceIn(10, 100) / 100f))
    }

    /**
     * The clock's black-or-white ink in "dynamic" mode: whichever reads better over the strip it
     * sits on, judged on that strip's worst part rather than on a fixed luminance cut. White by
     * default when nothing can be measured. See [Legibility.inkOver].
     */
    private fun dynamicClockInk(): Int =
            clockBand()?.let(Legibility::inkOver) ?: Color.WHITE

    /** The strip the top-centre clock sits on. */
    private fun clockBand(): BackdropBand? = if (isPaleScene) null else sampleBackdropBand(TextAreas.CLOCK)

    /** Whether the background of this scene is a pale one that was picked for it. Its words are measured
     *  on the drawing then, each where it lies. */
    private val isPaleScene: Boolean
        get() = SceneFaces.of(screenFace) != null && playerBackgroundLayers().arePale

    /**
     * What is behind a band of the player, measured on what the screen actually shows.
     *
     * Every band below is measured to decide whether text will read against it. A background style
     * that hides the artwork answers with the field it paints instead - see
     * [AdaptiveTextContrast.backdropBand], shared with the phone preview so the two cannot answer
     * differently - and otherwise the band is read off [composedBackdrop].
     */
    private fun sampleBackdropBand(
            leftFraction: Float,
            rightFraction: Float,
            topFraction: Float,
            bottomFraction: Float
    ): BackdropBand? = AdaptiveTextContrast.backdropBand(
            playerBackgroundStyle,
            flatFillLuminance = { slot ->
                AdaptiveTextContrast.relativeLuminance(flatAlbumFillColor(slot))
            },
            covered = playerBackgroundLayers().arePale) {
        val composed = composedBackdrop()
        val samples = FloatArray(BackdropBand.COLUMNS * BackdropBand.ROWS)
        var count = 0
        BackdropBand.forEachSamplePoint(leftFraction, rightFraction, topFraction, bottomFraction) { x, y ->
            val px = (x * composed.width).toInt().coerceIn(0, composed.width - 1)
            val py = (y * composed.height).toInt().coerceIn(0, composed.height - 1)
            samples[count++] = AdaptiveTextContrast.relativeLuminance(composed.getPixel(px, py))
        }
        playerGround()
        BackdropBand.of(samples, count, BackdropBand.ROWS)?.let { GroundVeil.under(sceneVeil, it) }
    }

    /** The colour a flat album fill paints, from the same triad every other surface reads. */
    private fun flatAlbumFillColor(slot: AlbumFillSlot): Int = PaletteTransforms.tonalSurface(
            when (slot) {
                AlbumFillSlot.PRIMARY -> currentAccentColor.takeIf { it != 0 } ?: defaultSeekBarColor
                AlbumFillSlot.SECONDARY -> resolvedSecondaryAccent()
                AlbumFillSlot.TERTIARY -> resolvedTertiaryAccent()
            },
            .24f,
            PaletteTransforms.FACE_MIN_SAT,
            PaletteTransforms.FACE_MAX_SAT)

    /** The album-derived clock colour, lifted or darkened away from what is under the clock when
     *  the user asked for it. Hue and chroma are untouched, so it still reads as the album's colour
     *  rather than as white - see [AdaptiveTextContrast]. */
    private fun adaptedClockAlbumColor(base: Int): CoverInk.Letters = when {
        !clockAdaptiveContrast -> CoverInk.Letters(base)
        SceneFaces.of(screenFace) == null -> TextAreas.clock(screenFace, base, ::clockBand)
        else -> CoverInk.Letters(clockBand()?.let { AdaptiveTextContrast.adapt(base, it, Legibility.TEXT) } ?: base)
    }

    private var composedBackdropCache: Bitmap? = null
    private var composedBackdropKey: List<Any?>? = null

    /**
     * A small picture of the player's backdrop as the screen composes it: the cover with its filter
     * (and a blur approximated by drawing it smaller first), then every wash, shading and floor
     * layer over it, in the stack's order.
     *
     * This is what the text corrections measure, and the cover alone is the wrong thing to measure.
     * The shading exists precisely to make text legible, so leaving it out turned the correction
     * against it: a bright cover under the default bottom fade measured as light, and the artist
     * line was darkened onto a band the screen actually showed as dark. A downscale is enough - a
     * band is read as a percentile of a few dozen points, not pixel by pixel.
     *
     * Rebuilt only when something it draws changes; the bitmap is reused.
     */
    private fun composedBackdrop(): Bitmap {
        val art = latestAlbumArt?.takeIf { !it.isRecycled }
        val layers = playerBackgroundLayers()
        val filter = resolveAlbumArtFilter(albumArtFilter, playerBackgroundStyle)
        // Split draws its cover sharp down to the seam and blurred below it, whatever the style says.
        val sharpTop = screenFace == "split"
        val blurred = sharpTop || blurAlbumArtBackground || playerBackgroundStyle.blurredArtwork
        val shown = art != null && !albumArtHidden && !playerBackgroundStyle.hidesArtwork
        val split = if (screenFace != "split") null else CoverInk.splitWash(
                faceTonal(currentAccentColor.takeIf { it != 0 } ?: defaultSeekBarColor,
                        FaceGeometry.Split.PANEL_LIGHTNESS, minSat = .18f, maxSat = .62f),
                showsCover = shown && faceState.value.splitPanelStyle == SplitPanelStyle.BLUR)
        val key = listOf(
                screenFace, art?.let { System.identityHashCode(it) }, art?.generationId, albumArtHidden, split,
                playerBackgroundStyle, filter, blurred, layers, faceState.value.frameShape, currentAccentColor,
                resolvedSecondaryAccent(), resolvedTertiaryAccent(), colorTreatment)
        composedBackdropCache?.takeIf { !it.isRecycled && key == composedBackdropKey }?.let {
            return it
        }
        val size = COMPOSED_BACKDROP_PX
        val bitmap = composedBackdropCache?.takeIf { !it.isRecycled }
                ?: Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(if (playerBackgroundStyle.hidesArtwork) hiddenGroundColor() else Color.BLACK)
        val canvas = Canvas(bitmap)
        if (art != null && shown) {
            val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = filter.androidColorFilter
            }
            val source = centerCropSource(art.width, art.height)
            if (blurred) {
                // A blur keeps each region's average and loses its detail, which is what drawing
                // the cover a few pixels wide and stretching it back does.
                val small = averagedArt(art, source, BLUR_PROXY_PX, paint)
                canvas.drawBitmap(small, null, Rect(0, 0, size, size),
                        android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
                small.recycle()
            }
            if (!blurred || sharpTop) {
                canvas.save()
                if (sharpTop) canvas.clipRect(0f, 0f, size.toFloat(), size * FaceGeometry.Split.SEAM_FRACTION)
                canvas.drawBitmap(art, source, Rect(0, 0, size, size), paint)
                canvas.restore()
            }
        }
        split?.let {
            canvas.drawRect(0f, size * FaceGeometry.Split.SEAM_FRACTION, size.toFloat(), size.toFloat(),
                    android.graphics.Paint().apply { color = it })
        }
        val screen = resources.displayMetrics.widthPixels.coerceAtLeast(1)
        // Where the song is does not matter to the text, so a moon is measured as it rests.
        playerBackgroundDrawable(layers, resources.displayMetrics.density * size / screen, MoonPhase.RESTING).apply {
            setBounds(0, 0, size, size)
        }.draw(canvas)
        composedBackdropCache = bitmap
        composedBackdropKey = key
        return bitmap
    }

    /** The square, centred part of a [width] x [height] picture that a centre crop shows. */
    private fun centerCropSource(width: Int, height: Int): Rect {
        val side = minOf(width, height)
        val left = (width - side) / 2
        val top = (height - side) / 2
        return Rect(left, top, left + side, top + side)
    }

    private fun sampleBackdropBand(area: TextArea): BackdropBand? =
            sampleBackdropBand(area.left, area.right, area.top, area.bottom)

    /** What the mini buttons lie on, null on a layout that has something of its own under them. */
    private var miniButtonGround: BackdropBand? = null

    /**
     * The resolved shadow for one element, or null when it draws nothing.
     *
     * Resolved against [currentAccentColor] rather than the raw album colour, so an "album" shadow
     * matches the treatment, hue shift and modifier the rest of the screen is wearing. A zero
     * accent means extraction has not produced one yet, which `TextShadowSpec.resolveColor` reads
     * as absent and answers with black.
     */
    private fun resolvedShadowColor(spec: TextShadowSpec): Int? {
        if (spec.isNone) return null
        val base = TextShadowSpec.resolveColor(
                spec.colorMode,
                spec.customColor,
                currentAccentColor.takeIf { it != 0 })
        return ColorUtils.setAlphaComponent(base, (spec.alpha * 255f).toInt().coerceIn(0, 255))
    }

    /** The Compose faces' form of the same shadow. Null keeps a face exactly as it draws today. */
    private fun composeShadow(spec: TextShadowSpec): ComposeShadow? {
        val color = resolvedShadowColor(spec) ?: return null
        val density = resources.displayMetrics.density
        return ComposeShadow(
                color = ComposeColor(color),
                offset = Offset(0f, spec.offsetDp * density),
                blurRadius = spec.radiusDp * density)
    }

    /** The Compose faces' form of one outline. Null keeps a face exactly as it draws today. */
    private fun composeOutline(spec: TextOutlineSpec): TextOutlinePaint? {
        if (spec.isNone) return null
        val color = TextOutlineSpec.resolveColor(
                spec.colorMode,
                spec.customColor,
                currentAccentColor.takeIf { it != 0 })
        return TextOutlinePaint(
                color = ComposeColor(color),
                widthFraction = spec.style.widthFraction,
                minWidthPx = TextOutlineStyle.MIN_WIDTH_DP * resources.displayMetrics.density)
    }

    /** The resolved backdrop fill, or null when nothing is drawn behind the line. */
    private fun resolvedBackdropColor(spec: TextBackdropSpec): Int? {
        if (spec.isNone) return null
        val base = TextBackdropSpec.resolveColor(
                spec.colorMode,
                spec.customColor,
                currentAccentColor.takeIf { it != 0 })
        return ColorUtils.setAlphaComponent(base, (spec.alpha * 255f).toInt().coerceIn(0, 255))
    }

    private fun composeBackdrop(spec: TextBackdropSpec): ComposeColor? =
            resolvedBackdropColor(spec)?.let(::ComposeColor)

    /**
     * The Classic face's title and artist shadows.
     *
     * `setShadowLayer` with a zero radius is not a faint shadow, it is *no shadow layer at all* -
     * which is exactly what clearing one requires, so the none case passes zeros rather than
     * skipping the call. Skipping it would leave a shadow behind after the user turned it off.
     */
    /** Takes the shadow, stroke and backdrop down on both lines, for ambient - see the call site. */
    private fun clearClassicTextShadows() {
        binding.textPlaybackTime.setShadowLayer(0f, 0f, 0f, 0)
        listOf(binding.textTitle, binding.textArtist).forEach { view ->
            view.setShadowLayer(0f, 0f, 0f, 0)
            view.strokeOutlineWidthFraction = 0f
            view.textBackdropColor = 0
        }
    }

    /**
     * Slides Classic's metadata block so the *title* is what lands on the middle of the screen.
     *
     * The block is a full-height column with its children centred as a group, so the point that
     * actually falls on the centre of the display is somewhere between the artist and the title,
     * and it moves the moment a title wraps to a second line. With the switch on, the block is
     * translated by the distance between its own centre and the title's, which pins the title
     * there and lets the artist above and the elapsed time below hang off it.
     *
     * `translationY` rather than a layout change, deliberately: it is a draw-time property, so
     * setting it from a layout listener cannot start a layout loop. It is also a different view
     * from the one ambient burn-in jiggles (`content_frame`), so the two never fight.
     *
     * With no title on screen there is nothing to anchor, and shifting by half the block would
     * push a lone artist line off the centre for no reason - so that case resets to zero.
     */
    /**
     * Retargets the Classic text block's two lines between the two View faces.
     *
     * This is the whole of what the Matejdro face *is*, and the one thing about the original that
     * no preference could express. Classic centres a wrap-content block: the artist row and the
     * title take exactly the height their text needs, and the group sits in the middle. The
     * original filled the screen instead - artist and title as two proportional bands, one third
     * and two thirds, each line sized to fill its own band. Everything else that made the original
     * look the way it did is a setting, and lives in FaceScopedPreferences.MATEJDRO_DEFAULTS.
     *
     * Written as a restore-or-apply pair rather than a one-way switch because the face can change
     * under a running screen (the phone pushes a new choice, or the on-watch picker applies one),
     * and a View whose layout params were rewritten does not go back on its own.
     */
    /** The last room [classicTitleRoom] reported, so a layout pass that changes nothing is free. */
    private var lastClassicTitleRoom = -1

    /**
     * The height Classic's block leaves its title once the artist row and the track time have
     * taken theirs. Zero before the first layout, which the title reads as "no budget yet".
     */
    private fun classicTitleRoom(): Int {
        val block = binding.classicMetadataBlock
        val inner = block.height - block.paddingTop - block.paddingBottom
        if (inner <= 0) return 0
        fun taken(view: View): Int {
            if (view.visibility == View.GONE) return 0
            val params = view.layoutParams as? ViewGroup.MarginLayoutParams
            return view.height + (params?.topMargin ?: 0) + (params?.bottomMargin ?: 0)
        }
        val titleParams = binding.textTitle.layoutParams as? ViewGroup.MarginLayoutParams
        val titleMargins = (titleParams?.topMargin ?: 0) + (titleParams?.bottomMargin ?: 0)
        return (inner - taken(binding.classicArtistRow) - taken(binding.textPlaybackTime) -
                titleMargins - binding.textTitle.paddingTop - binding.textTitle.paddingBottom)
                .coerceAtLeast(0)
    }

    private fun applyClassicBandGeometry() {
        val bands = screenFace == FACE_MATEJDRO
        val artistRow = binding.classicArtistRow
        val title = binding.textTitle
        fun retarget(view: View, weight: Float) {
            val params = view.layoutParams as? LinearLayout.LayoutParams ?: return
            val height = if (bands) 0 else LinearLayout.LayoutParams.WRAP_CONTENT
            val resolvedWeight = if (bands) weight else 0f
            if (params.height == height && params.weight == resolvedWeight) return
            params.height = height
            params.weight = resolvedWeight
            view.layoutParams = params
        }
        retarget(artistRow, FaceGeometry.Matejdro.ARTIST_BAND_WEIGHT)
        retarget(title, FaceGeometry.Matejdro.TITLE_BAND_WEIGHT)
        // The row is not the line. Giving the *row* the weight left `text_artist` inside it at
        // wrap_content on both axes, and both halves of the sizing cascade then had nothing real
        // to work against: its height was a consequence of the current text size rather than the
        // band, and its width was whatever the text already measured - so the artist could never
        // grow into the space the band had just been given, which is exactly how it shipped
        // stuck at a small fixed size. The original had no row at all; `text_artist` *was* the
        // weighted child. Width goes to 0+weight rather than match_parent so the source mark,
        // if the user turns it back on, still takes its own space out of the row first.
        (binding.textArtist.layoutParams as? LinearLayout.LayoutParams)?.let { params ->
            val width = if (bands) 0 else LinearLayout.LayoutParams.WRAP_CONTENT
            val height = if (bands) {
                LinearLayout.LayoutParams.MATCH_PARENT
            } else {
                LinearLayout.LayoutParams.WRAP_CONTENT
            }
            val weight = if (bands) 1f else 0f
            if (params.width != width || params.height != height || params.weight != weight) {
                params.width = width
                params.height = height
                params.weight = weight
                binding.textArtist.layoutParams = params
            }
        }
        // Only meaningful once the lines *have* a fixed height to fill - see the property's own
        // note. Set together with the bands that create that height.
        binding.textArtist.fitsWithinViewHeight = bands
        title.fitsWithinViewHeight = bands
        // Matejdro's bands already give the title a fixed height of its own; Classic's stacked
        // lines do not, so there the title is told what the rest of the block leaves it.
        title.heightBudget = if (bands) null else ::classicTitleRoom
        // A band is a box to fill, so the line centres inside it; Classic's lines are stacked
        // tight against each other and take their spacing from the block's own gravity.
        binding.textArtist.gravity = Gravity.CENTER
        title.gravity = Gravity.CENTER
        // No margin of its own: the block is Classic's block, and the original's own
        // `music_screen_text_margin` is 0dp on a round display. See FaceGeometry.Matejdro.
        applyClassicTypography()
    }

    /**
     * The two placement controls, applied to the View-based Classic and Matejdro faces.
     *
     * The Compose faces get this from `FaceChrome`'s three helpers; these two compose in Views, so
     * they are anchored here for the same reason [applyClassicTitleAnchor] anchors the title here.
     * Only the gravity moves - never the order of the rows or the geometry of the bands - so a
     * face that already sets its own band proportions keeps them.
     *
     * `follow` leaves every view exactly as the layout declares it, which is what makes offering
     * the controls on every face safe: Classic looks identical until a side is chosen.
     */
    private fun applyClassicTextPlacement() {
        val horizontal = when (textBlockAlign) {
            TextBlockAlign.FOLLOW -> null
            TextBlockAlign.START -> Gravity.START
            TextBlockAlign.CENTER -> Gravity.CENTER_HORIZONTAL
            TextBlockAlign.END -> Gravity.END
        }
        val vertical = when (textBlockPosition) {
            TextBlockPosition.FOLLOW -> null
            TextBlockPosition.TOP -> Gravity.TOP
            TextBlockPosition.MIDDLE -> Gravity.CENTER_VERTICAL
            TextBlockPosition.BOTTOM -> Gravity.BOTTOM
        }
        binding.classicMetadataBlock.gravity =
                (horizontal ?: Gravity.CENTER_HORIZONTAL) or (vertical ?: Gravity.CENTER_VERTICAL)
        // The artist row holds the source glyph beside the name, so it is the row's gravity that
        // moves the pair - setting it on the text view alone would leave the glyph behind.
        binding.classicArtistRow.gravity =
                (horizontal ?: Gravity.CENTER_HORIZONTAL) or Gravity.CENTER_VERTICAL
        val textGravity = (horizontal ?: Gravity.CENTER_HORIZONTAL) or Gravity.CENTER_VERTICAL
        binding.textTitle.gravity = textGravity
        binding.textPlaybackTime.gravity = textGravity
        applyClassicLineInsets()
    }

    /**
     * Keep each of Classic's three lines inside the round glass at *its own* depth.
     *
     * Gravity alone was the whole of this face's placement support, and gravity does not know the
     * screen is a circle. `BoxInsetLayout` hands the block the inscribed square, whose corners lie
     * exactly *on* the glass, so a block lined up against an edge - or grounded and then lined up -
     * put its lowest line outside the circle while the layout believed everything was in bounds.
     * The Compose faces answer this through `blockLineInsets`; a View hierarchy has no equivalent,
     * so the same arithmetic runs here against the rows' measured positions.
     *
     * Per row rather than per block for the reason [RoundScreenText.lineSideInsets] exists: the
     * artist row sits a line below the title and the elapsed readout a line below that, so one
     * shared margin is only ever correct for one of the three. Padding each row by its own answer
     * is what makes an edge-aligned block step inwards as it descends instead of squaring off
     * against a bezel that is not square.
     *
     * Runs on measured geometry rather than on declared sizes because this face's text is
     * autosized: the title's height is whatever the sizing cascade settled on, which nothing here
     * can predict. [reentrant] is what keeps that from looping - writing the padding starts
     * another layout pass, and that pass must not write again.
     */
    private fun applyClassicLineInsets() {
        if (applyingClassicLineInsets) return
        val rows = listOf(
                binding.classicArtistRow, binding.textTitle, binding.textPlaybackTime)
        val overridden = textBlockAlign != TextBlockAlign.FOLLOW ||
                textBlockPosition != TextBlockPosition.FOLLOW
        if (!overridden || !resources.configuration.isScreenRound) {
            // Back to the face's own composition, which is the inscribed square and nothing else.
            rows.forEach { row ->
                if (row.paddingLeft != 0 || row.paddingRight != 0) {
                    applyingClassicLineInsets = true
                    row.setPadding(0, row.paddingTop, 0, row.paddingBottom)
                    applyingClassicLineInsets = false
                }
            }
            return
        }
        val host = binding.contentFrame
        val screenHeight = host.height
        val screenWidth = host.width
        if (screenHeight <= 0 || screenWidth <= 0) return
        val hostLocation = IntArray(2).also(host::getLocationInWindow)
        val rowLocation = IntArray(2)
        var changed = false
        rows.forEach { row ->
            if (row.visibility != View.VISIBLE || row.height <= 0) return@forEach
            row.getLocationInWindow(rowLocation)
            val top = (rowLocation[1] - hostLocation[1]).toFloat() / screenHeight
            val bottom = top + row.height.toFloat() / screenHeight
            val inset = RoundScreenText.sideInsetFor(top, bottom)
            val current = row.paddingLeft.toFloat() / screenWidth
            if (RoundScreenText.insetsAreEquivalent(current, inset)) return@forEach
            val px = (inset * screenWidth).toInt()
            applyingClassicLineInsets = true
            row.setPadding(px, row.paddingTop, px, row.paddingBottom)
            applyingClassicLineInsets = false
            changed = true
        }
        // The anchor is computed from the block's measured height, which the padding above can
        // change by rewrapping a title. Re-running it here rather than waiting for the next layout
        // pass keeps the two from disagreeing for a frame.
        if (changed) applyClassicTitleAnchor()
    }

    /** Guards [applyClassicLineInsets] against the layout pass its own writes start. */
    private var applyingClassicLineInsets = false

    private fun applyClassicTitleAnchor() {
        val block = binding.classicMetadataBlock
        val title = binding.textTitle
        block.translationY = if (!titleCentered ||
                // Matejdro's block already *is* the screen: its two bands fill the whole text
                // area, so there is no slack to slide into and the shift would only push the
                // artist band off the top edge. Nothing to anchor, so nothing to move.
                screenFace == FACE_MATEJDRO ||
                title.visibility != View.VISIBLE ||
                block.height == 0) {
            0f
        } else {
            block.height / 2f - (title.top + title.height / 2f)
        }
    }

    private fun applyClassicTextShadows() {
        // applyAccentColor runs on track changes, which can land mid-ambient; without this the
        // shadow onEnterAmbient just cleared would come straight back on the next cover.
        if (ambientObserver.isAmbient) {
            clearClassicTextShadows()
            return
        }
        val density = resources.displayMetrics.density
        val backdrops = mapOf(
                binding.textTitle to titleBackdropSpec,
                binding.textArtist to artistBackdropSpec)
        listOf(
                Triple(binding.textTitle, titleShadowSpec, titleOutlineSpec),
                Triple(binding.textArtist, artistShadowSpec, artistOutlineSpec)
        ).forEach { (view, shadow, outline) ->
            view.textBackdropColor = backdrops[view]?.let(::resolvedBackdropColor) ?: 0
            val color = resolvedShadowColor(shadow)
            if (color == null) {
                holdClassicLine(view, held = outline.isNone && backdrops[view]?.isNone != false)
            } else {
                view.setShadowLayer(
                        (shadow.radiusDp * density).coerceAtLeast(MIN_SHADOW_LAYER_RADIUS_PX),
                        0f,
                        shadow.offsetDp * density,
                        color)
            }
            // The width stays a fraction: this View shrinks its own text, so the stroke has to be
            // resolved against whatever size the cascade settles on rather than the designed one.
            view.strokeOutlineWidthFraction =
                    if (outline.isNone) 0f else outline.style.widthFraction
            view.strokeOutlineMinWidthPx = TextOutlineStyle.MIN_WIDTH_DP * density
            if (!outline.isNone) {
                view.strokeOutlineColor = TextOutlineSpec.resolveColor(
                        outline.colorMode,
                        outline.customColor,
                        currentAccentColor.takeIf { it != 0 })
            }
        }
        holdClassicLine(binding.textPlaybackTime, held = titleBackdropSpec.isNone && titleOutlineSpec.isNone)
    }

    /** Applies the resolved awake-clock colour + font to the Classic View clock and pushes the
     *  colour into the face state for the Compose clock. Called on preference and artwork changes. */
    private fun applyClockAppearance() {
        val (color, shadowed) = resolveClock()
        // A new song calls this on the always-on screen too, where there is only black behind it.
        if (!inAmbient) {
            binding.ambientClock.setTextColor(color)
            if (shadowed) {
                binding.ambientClock.setShadowLayer(
                        CoverInk.SHADOW_BLUR_DP * resources.displayMetrics.density, 0f, 0f, CoverInk.SHADOW)
            } else {
                binding.ambientClock.setShadowLayer(0f, 0f, 0f, 0)
            }
        }
        val clockKey = WatchTypography.clockFontKey(wearClockFontKey, wearFontKey)
        binding.ambientClock.typeface = if (WatchTypography.isFlexFont(clockKey)) {
            // Flex carries wght/slnt as real axes, so it gets an instance rather than a synthesized
            // bold - the same split applyClassicFont makes for the title and artist.
            flexTypeface(
                    this,
                    clockTypography,
                    if (wearClockFontKey == WatchTypography.FLEX_FONT_KEY) {
                        clockFlexAxes
                    } else {
                        flexAxes
                    })
        } else {
            styledClockTypeface(watchFontTypeface(this, clockKey), clockTypography)
        }
        binding.ambientClock.setTextSize(
                TypedValue.COMPLEX_UNIT_SP, clockTypography.scaled(CLASSIC_CLOCK_SP))
        binding.ambientClock.letterSpacing = clockTypography.trackingEm
        val held = clockColorMode != "custom" && (clockColorMode != "album" || clockAdaptiveContrast)
        val state = faceState.value
        if (state.clockColor != color || state.clockShadowed != shadowed || state.clockHeld != held) {
            updateFaceState { it.copy(clockColor = color, clockShadowed = shadowed, clockHeld = held) }
        }
    }

    /** Classic uses Android Views while every other face paints AOD in Compose. Keep the View
     * metadata on the same tint/intensity contract: the parent block supplies global intensity,
     * while secondary metadata retains a quieter relative alpha. The clock sits outside that
     * block, so it receives the intensity directly. */
    private fun applyAmbientViewColors() {
        binding.textTitle.setTextColor(resolvedAodTint())
        // The awake ink can be dark, and there is only black behind it here.
        binding.textPlaybackTime.setTextColor(Color.WHITE)
        binding.textArtist.setTextColor(aodTintWithAlpha(.55f))
        binding.ambientClock.setTextColor(aodTintWithAlpha(.60f))
        binding.ambientClock.setShadowLayer(0f, 0f, 0f, 0)
    }

    /**
     * The style- and toggle-dependent part of the always-on display, split out of
     * [ambientCallback]'s onEnterAmbient so a config edit arriving mid-ambient (via
     * ConfigListenerService) restyles the already-showing AOD immediately. Every variant stays
     * burn-in-audited and battery-lean: outlined/dim rendering only, no animations, and
     * onUpdateAmbient's pixel jiggle moves all of it.
     *
     *  - "classic": the original AOD - dimmed blurred art behind the outlined classic text block.
     *  - "expressive": [ExpressiveFace] with [NowPlayingFaceState.ambient] set - the same layout
     *    reduced to hairline outlines, so the face no longer snaps to the classic look in AOD.
     *  - "chrono": a large centred clock on pure black with just the track title beneath - the
     *    clock-forward AOD that replaced the near-classic "minimal" style.
     */
    private fun applyAmbientPresentation() {
        val style = effectiveAodStyle()

        // Interactive themes never leak into AOD. Ambient has its own intensity, color and
        // element toggles, and keeping those independent also preserves its burn-in budget.
        binding.classicTextBlock.scaleX = 1f
        binding.classicTextBlock.scaleY = 1f
        binding.textTitle.alpha = 1f
        binding.textArtist.alpha = 1f
        binding.textPlaybackTime.alpha = 1f
        binding.ambientClock.alpha = effectiveAodIntensity()
        // The styles with a large clock of their own draw it in Compose, so the small View clock is
        // hidden for them. It is above the faces, so it is the clock of every other one.
        binding.ambientClock.visibility =
                if (aodShowClock && !AodStandaloneStyles.hasOwnClock(style)) View.VISIBLE else View.GONE

        // A cover transition interrupted by the wrist dropping would otherwise freeze part-way
        // and hand the always-on screen an overscaled, off-centre cover - animations stop being
        // driven in ambient, so it would never come back on its own.
        cancelArtworkReveal()
        applyAmbientAlbumArt()
        // Ambient has its own artwork contract and Compose treatment; never leak the interactive
        // Classic background layer into AOD.
        binding.playerBackground.visibility = View.GONE

        // Freeze the View faces' scrolling title and artist. OutlineTextView has had
        // setMarqueePaused since it was written - for exactly this - and nothing ever called it,
        // so a long title went on scrolling all night on an always-on panel: continuous animation
        // is both the burn-in risk the pixel jiggle exists to limit and a wakeup every frame. The
        // pause is the reason it survives the round trip; it keeps the marquee *mode*, so
        // onExitAmbient resumes rather than re-deriving whether the line ever needed to scroll.
        binding.textTitle.setMarqueePaused(true)
        binding.textArtist.setMarqueePaused(true)

        // Chrono is Compose-rendered like the face AODs, just not one of the interactive faces.
        val composeAod = style in composeFaces || AodStandaloneStyles.isStandalone(style)
        composeFaceKind.value = if (composeAod) style else "classic"
        if (composeAod) {
            updateFaceState { it.copy(clockText = binding.ambientClock.text.toString()) }
        }
        updateFaceState {
            it.copy(
                    ambient = true,
                    // AOD is styled by the WEAR_AOD_* controls and never by the awake typography,
                    // and a blur is the wrong thing on an always-on panel besides - it lights more
                    // pixels for longer, which is what the burn-in jiggle exists to avoid.
                    titleShadow = null,
                    artistShadow = null,
                    titleOutline = null,
                    artistOutline = null,
                    titleBackdrop = null,
                    artistBackdrop = null,
                    ambientShowTrackInfo = aodShowTrackInfo,
                    ambientShowClock = aodShowClock,
                    ambientTint = resolvedAodTint(),
                    ambientIntensity = effectiveAodIntensity(),
                    ambientShowTransport = aodShowTransport,
                    ambientShowProgress = aodShowProgress
            )
        }
        // The ones that are already on the screen stay in their place and only change their look.
        styleScreenButtons()
        syncScreenButtonsVisibility(keepPlace = true)
        // Drops the filled source-icon glyph from the Classic artist line for ambient.
        applyClassicSourceIcon()
        // Over Classic it has the buttons at the foot and what stands by the time.
        binding.expressiveFace.visibility = View.VISIBLE
        binding.classicTextBlock.visibility =
                if (!composeAod && aodShowTrackInfo) View.VISIBLE else View.GONE
        binding.classicTextBlock.alpha = effectiveAodIntensity()
        if (!composeAod) {
            binding.textArtist.visibility =
                    if (aodShowTrackInfo && showTrackArtist) View.VISIBLE else View.GONE
        }

        // The title follows the AOD color mode like the outlines do (resolvedAodTint() is plain
        // white in the default mode, and album/custom tints arrive lightness-lifted for
        // legibility on black). onExitAmbient restores the layout's white.
        applyAmbientViewColors()
        binding.textTitle.displayTextOutline = true
        binding.textPlaybackTime.displayTextOutline = true
        // Ambient reuses these same Views, and the awake typography deliberately never reaches
        // AOD - it has its own WEAR_AOD_* controls. A blur left behind here would also be exactly
        // the wrong thing on an always-on panel: it lights more pixels for longer, which is what
        // the burn-in jiggle exists to avoid.
        clearClassicTextShadows()
    }

    private val ambientCallback = object : AmbientLifecycleObserver.AmbientLifecycleCallback {
                override fun onEnterAmbient(ambientDetails: AmbientLifecycleObserver.AmbientDetails) {
                    stopColorTransition()
                    clearCenterGuide.run()
                    endHeldSeek()
                    // Own ambient flag, set before anything else runs. AmbientLifecycleObserver's
                    // isAmbient is not reliably true yet inside this callback on every watch, which
                    // let the Classic source icon survive into AOD (accent-tinted, far from the
                    // centred artist because it rides as a start compound drawable on a
                    // match_parent view) - applyClassicSourceIcon now reads this instead.
                    inAmbient = true
                    // Before applyAmbientPresentation below writes the AOD alphas: a slide still
                    // running would go on driving the same property towards zero behind it, and
                    // its deferred arrival would put the interactive opacity back.
                    finishClassicTextSlides()
                    PinchGestures.refresh()
                    // Order matters: disable first so the refresh below is a true one-shot rather
                    // than restarting the 500ms loop we are trying to stop.
                    viewModel.setContinuousPositionTicking(false)
                    viewModel.refreshPositionOnce()
                    // And nothing asks the phone where playback is while the panel redraws once a
                    // minute: that check is a Bluetooth round trip, kept for a readout that moves.
                    viewModel.setPositionLive(false)
                    stemButtonsManager.onEnterAmbient()
                    overlayActive = false
                    WatchMotion.faceObscured = false
                    activeOverlayKind = null
                    bringBackViewFace()

                    handler.removeMessages(MESSAGE_UPDATE_CLOCK)
                    updateClock()
                    hideNotificationIfOverdue()

                    binding.iconTop.visibility = View.GONE
                    binding.iconBottom.visibility = View.GONE
                    binding.iconLeft.visibility = View.GONE
                    binding.iconRight.visibility = View.GONE

                    applyAmbientPresentation()

                    // Every Compose AOD can show the Up Next pill, not just those two - the pill
                    // was generalised but this refresh was not, so the rest were left drawing
                    // whatever queue data happened to be lying around, or none. Now that any face
                    // can be chosen as the AOD, that gap would be visible on nine more of them.
                    if (effectiveAodStyle() in composeFaces ||
                            AodStandaloneStyles.isStandalone(effectiveAodStyle())) {
                        // Keep the cached row visible. Clearing it here made AOD look empty until
                        // Quick Actions happened to request the queue later.
                        viewModel.customList.value?.let(::updateUpNextPreview)
                        // Asked for only when there is nothing to show yet. It used to be asked
                        // for every time the wrist went down - a full publication of the queue,
                        // covers and all, per glance - while the phone already republishes it on
                        // every track change, which is the only thing that moves Up Next on.
                        if (!hasQueueSnapshot) viewModel.refreshPlaybackQueueSilently()
                    }

                    binding.volumeBar.visibility = View.GONE
                    binding.seekBar.visibility = View.GONE
                    restoreEdgeRing()
                    binding.overlayBackdrop.animate().cancel()
                    binding.overlayBackdrop.visibility = View.GONE
                    binding.overlayBackdrop.alpha = 0f
                    binding.textVolumePercent.visibility = View.GONE
                    binding.textSeekTime.visibility = View.GONE
                    binding.seekOverlayMeter.visibility = View.GONE
                    binding.volumeIconTop.visibility = View.GONE
                    binding.volumeIconBottom.visibility = View.GONE
                    binding.quickActionsDismissFrame.visibility = View.GONE
                    quickActionsPanelBackCallback.isEnabled = false
                    updateLyricsFeed()
                    binding.loadingIndicator.visibility = View.GONE
                    // Hidden (not dismissed) in ambient: bright overlay text is a burn-in risk.
                    // onExitAmbient brings it back as long as the user never dismissed it.
                    lesson.hideInAmbient(true)
                    hidePlayerMessage(atOnce = true)

                    // A continuously scrolling marquee would be both a burn-in risk and a
                    // pointless battery drain on an always-on display - freeze it in place.
                    binding.textArtist.setMarqueePaused(true)
                    binding.textTitle.setMarqueePaused(true)

                    // The system only calls onUpdateAmbient roughly once a minute, so a
                    // playback position display would just look frozen/stale here. The
                    // always-visible ambientClock above already covers "what time is it".
                    // Over the mini buttons the line keeps its room, or the title would sink onto them.
                    binding.textPlaybackTime.visibility =
                            if (ambientBottomRow() &&
                                    binding.textPlaybackTime.visibility == View.VISIBLE) View.INVISIBLE
                            else View.GONE

                    // AVDs don't animate in ambient; also a live equalizer would defeat the
                    // low-power mode. setIdleStateVisible restarts it on ambient exit.
                    (binding.idleStateIcon.drawable as? Animatable)?.stop()

                    // The root is already opaque black from the layout (AMOLED); nothing to
                    // override for ambient.

                    binding.notificationPopup.backgroundImage.visibility = View.GONE
                    binding.notificationPopup.solidBackground.background = ColorDrawable(Color.BLACK)
                    updateDeveloperOverlay()

                }

                override fun onUpdateAmbient() {
                    updateClock()
                    // Once per ambient update - the cadence the platform already wakes us at, so
                    // it costs nothing extra. Anything reading the position (ambient progress, the
                    // ambient track time, Verse's lyric line) is then correct exactly when the
                    // panel redraws, and untouched in between.
                    viewModel.refreshPositionOnce()
                    viewModel.updateTimers()
                    hideNotificationIfOverdue()

                    refreshAodIntensity()
                    // Nothing unless somebody asked for it: the system moves the picture by itself on
                    // the panels that need it.
                    val shift = aodShift.maxPixels
                    binding.contentFrame.translationX = Random.nextInt(-shift, shift + 1).toFloat()
                    binding.contentFrame.translationY = Random.nextInt(-shift, shift + 1).toFloat()
                    updateDeveloperOverlay()
                }

                override fun onExitAmbient() {
                    leftAmbientPlaces = ambientPlaces()
                    inAmbient = false
                    leftAmbientAt = SystemClock.uptimeMillis()
                    PinchGestures.refresh()
                    viewModel.setContinuousPositionTicking(true)
                    // The readout moves again, and went unchecked for as long as the wrist was
                    // down: this is what asks the phone, a moment from now.
                    viewModel.setPositionLive(true)
                    stemButtonsManager.onExitAmbient()

                    updateFaceState {
                        it.copy(
                                ambient = false,
                                // Released here rather than left standing: it is a second full
                                // cover, and nothing awake has any use for it.
                                ambientAlbumArt = null,
                                ambientTransportTop = null,
                                ambientSmallClock = null,
                                // The counterpart to the nulls applyAmbientPresentation writes.
                                titleShadow = composeShadow(titleShadowSpec),
                                artistShadow = composeShadow(artistShadowSpec),
                                titleOutline = composeOutline(titleOutlineSpec),
                                artistOutline = composeOutline(artistOutlineSpec),
                                titleBackdrop = composeBackdrop(titleBackdropSpec),
                                artistBackdrop = composeBackdrop(artistBackdropSpec))
                    }
                    // Restores the source-icon glyph the ambient pass cleared.
                    applyClassicSourceIcon()
                    // The counterpart to the freeze in applyAmbientPresentation.
                    binding.textTitle.setMarqueePaused(false)
                    binding.textArtist.setMarqueePaused(false)
                    binding.classicTextBlock.alpha = 1f
                    placeClassicAmbient()
                    binding.ambientClock.alpha = 1f
                    // Restore the user's awake-clock colour/font, not the raw layout default -
                    // the ambient pass overwrote the colour with the AOD tint.
                    applyClockAppearance()

                    if (faceBool(MiscPreferences.ALWAYS_SHOW_TIME)) {
                        binding.ambientClock.visibility = View.VISIBLE
                        handler.sendEmptyMessage(MESSAGE_UPDATE_CLOCK)
                    } else {
                        binding.ambientClock.visibility = View.GONE
                    }

                    applyScreenThemeNow()

                    binding.albumArt.alpha = 1f
                    applyMainAlbumArtDisplay(latestAlbumArt, forceBlur = blurAlbumArtBackground)
                    // Seek ring visibility is face-dependent - applyScreenFaceNow() below owns it
                    // (the old unconditional VISIBLE here leaked the edge ring onto the
                    // expressive face after every ambient round-trip).
                    binding.seekBar.alpha = 1f
                    binding.volumeBar.visibility = View.GONE
                    binding.volumeBar.alpha = 1f
                    binding.overlayBackdrop.animate().cancel()
                    binding.overlayBackdrop.visibility = View.GONE
                    binding.overlayBackdrop.alpha = 0f
                    binding.textVolumePercent.visibility = View.GONE
                    binding.textSeekTime.visibility = View.GONE
                    binding.seekOverlayMeter.visibility = View.GONE

                    // Root deliberately keeps its opaque black layout background (never null, so
                    // wherever no album art covers the screen it is black rather than whatever
                    // the window behind it holds).
                    setIdleStateVisible(binding.idleStateGroup.visibility == View.VISIBLE)

                    binding.notificationPopup.backgroundImage.visibility = View.VISIBLE
                    binding.notificationPopup.solidBackground.background =
                            AppCompatResources.getDrawable(
                                    this@MainActivity,
                                    R.drawable.notification_popup_background
                            )
                    tintNotices()

                    if (viewModel.musicState.value == null || (viewModel.musicState.value as Resource<MusicState>).status == Resource.Status.LOADING) {
                        binding.loadingIndicator.visibility = View.VISIBLE
                    }

                    val crownDisableTime =
                            Preferences.getInt(preferences, MiscPreferences.ROTATING_CROWN_OFF_PERIOD)
                    if (crownDisableTime > 0) {
                        rotatingInputDisabledUntil = System.currentTimeMillis() + crownDisableTime
                    }

                    // White is the classic face's own designed title colour, so it is what the
                    // "face default" mode resolves to here - same contract as the Compose faces,
                    // which each keep their own literal.
                    binding.textTitle.setTextColor(resolvedTitleTextColor() ?: classicInk)
                    binding.textPlaybackTime.setTextColor(classicTimeInk)
                    binding.textArtist.setTextColor(
                            if (!isMusicPlaying && classicArtistText.isNotEmpty()) {
                                classicStatusInk
                            } else {
                                resolvedArtistTextColor()
                            }
                    )
                    binding.textTitle.displayTextOutline = false
                    binding.textPlaybackTime.displayTextOutline = false
                    // The counterpart to onEnterAmbient's clearClassicTextShadows().
                    applyClassicTextShadows()
                    // Ambient presentation restores alpha to 1 while it freezes the readout.
                    // Put the per-face time typography back before making it visible again.
                    applyClassicTrackTimeTypography()

                    // onEnterAmbient force-hid the track time; the position ticker would bring
                    // it back on its own only while playing, so restore it explicitly.
                    updatePlaybackTimeVisibility()

                    lesson.hideInAmbient(false)

                    // onUpdateAmbient() offsets contentFrame (not root) for burn-in protection -
                    // resetting the wrong view here left it permanently shifted after ambient.
                    binding.contentFrame.translationX = 0f
                    binding.contentFrame.translationY = 0f

                    // Last, so it wins over the classic-view restores above. The unguarded
                    // variant is essential: isAmbient can still be true inside this callback,
                    // and the guarded applyScreenFace() silently no-oped - leaving the edge
                    // seek ring visible on the expressive face after every wake-up.
                    applyScreenFaceNow()
                    styleScreenButtons()
                    syncScreenButtonsVisibility()
                    updateDeveloperOverlay()
                }

            }

    override fun onUserInteraction() {
        super.onUserInteraction()
        PinchGestures.noteUserInteraction()
    }

    override fun onGenericMotionEvent(ev: android.view.MotionEvent): Boolean {
        // Quick Actions is a real scrollable list now. Route rotary input into it before the
        // normal volume/seek mapping, including on watches with a discrete crown.
        if (isQuickActionsPanelShowing()) {
            if (ev.action == android.view.MotionEvent.ACTION_SCROLL &&
                    RotaryEncoderHelper.isFromRotaryEncoder(ev)) {
                val delta = -RotaryEncoderHelper.getRotaryAxisValue(ev) *
                        RotaryEncoderHelper.getScaledScrollFactor(this)
                binding.quickActionsPanel.smoothScrollByRotary(delta.roundToInt())
                return true
            }
            return false
        }

        if (rotatingInputDisabledUntil > System.currentTimeMillis()) {
            return false
        }

        // A touch-bezel watch (every non-Classic Galaxy Watch) reports a finger sliding around the
        // rim as rotary scroll. That is the same physical gesture as an edge-seek drag on the ring,
        // so while a drag is live the rotary mapping below must stay out of the way - otherwise
        // dragging to seek popped the volume overlay and the seek never happened.
        if (binding.seekBar.isSeekDragging) {
            return true
        }

        if (ev.action == android.view.MotionEvent.ACTION_SCROLL && RotaryEncoderHelper.isFromRotaryEncoder(
                        ev
                )
        ) {
            val delta =
                    -RotaryEncoderHelper.getRotaryAxisValue(ev) * RotaryEncoderHelper.getScaledScrollFactor(
                            this
                    )

            // Deliberately ahead of the WEAR_ROTARY_ACTION check below: on a discrete-rotary watch
            // a turn is a *configured button press*, which belongs to the button config rather
            // than to this preference. "Do nothing" turns off the volume/seek mapping this
            // preference owns - it is not a master switch over the user's own crown assignments.
            // A turn nobody assigned falls through to that mapping, so the bezel changes the
            // volume like every other crown instead of doing nothing.
            if (WatchInfoSender.hasDiscreteRotaryInput()) {
                val keyCode = if (delta > 0) {
                    SpecialButtonCodes.TURN_ROTARY_CW
                } else {
                    SpecialButtonCodes.TURN_ROTARY_CCW
                }

                if (viewModel.currentButtonConfig.value
                                ?.isPhysicalControlAssigned(keyCode) == true) {
                    stemButtonsManager.simulateKeyPress(keyCode)
                    return true
                }
            }

            val rotaryAction = rotaryAction()

            // Ahead of the deadzone, which looks at one event at a time: a crown turned slowly
            // sends only small ones, and here they add up to a step.
            val levels = viewModel.volumeLevels
            if (levels > 0 && Preferences.getBoolean(preferences, MiscPreferences.WEAR_NATIVE_VOLUME_STEPS) &&
                    (rotaryAction == RotaryAction.VOLUME ||
                            rotaryAction == RotaryAction.SEEK && !playbackSeekable)) {
                volumeCrownFeedback.stepped(binding.volumeBar.volume, delta, levels, ev.eventTime)?.let {
                    viewModel.updateVolume(it)
                    showVolumeBar()
                }
                return true
            }

            // getScaledScrollFactor() is tuned for scrolling lists by a full screen-ish amount
            // per detent, so even a tiny/accidental crown nudge produces a surprisingly large
            // delta for fine-grained volume control - a deadzone filters out that noise, and the
            // base factor is well below the old list-scrolling-derived value on top of it.
            if (abs(delta) < rotaryDeadzone) {
                return true
            }

            val multipler =
                    Preferences.getInt(preferences, MiscPreferences.ROTATING_CROWN_SENSITIVITY) / 100f

            // Swallowed rather than passed on: on a touch-bezel watch the rim gesture would
            // otherwise reach whatever is underneath, which is the opposite of "off".
            if (rotaryAction == RotaryAction.OFF) {
                return true
            }

            // Optional: scrub the playback timeline with the crown instead of changing volume.
            if (rotaryAction == RotaryAction.SEEK && playbackSeekable) {
                // Accumulate on the pending scrub target, not on seekBar.progress: while music
                // plays, the position ticker keeps rewriting seekBar.progress with the live
                // position between detents, so using the bar as the base made each turn snap
                // back and fight the ticker (the bug only showed during playback - paused had
                // no ticks). The observer below also holds ticker writes off mid-scrub.
                val base = pendingSeekFraction ?: binding.seekBar.progress
                val newFraction = (base + delta * 0.0011f * multipler).coerceIn(0f, 1f)
                binding.seekBar.progress = newFraction
                showSeekOverlay(newFraction)
                scheduleRotarySeekCommit(newFraction)
                return true
            }

            val volumeBefore = binding.volumeBar.volume
            val volumeChange = delta * 0.0011f * multipler
            viewModel.updateVolume(volumeBefore + volumeChange)
            showVolumeBar()
            volumeCrownFeedback.turned(volumeBefore, binding.volumeBar.volume, volumeChange)


            return true
        }

        return super.onGenericMotionEvent(ev)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            // Back button is handled through onBackPressedDispatcher
            return super.onKeyDown(keyCode, event)
        }

        buttonIsDown = true
        if (stemButtonsManager.onKeyDown(keyCode, event)) {
            return true
        }

        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            // Back button is handled through onBackPressedDispatcher. It's super.onKeyUp (not
            // onKeyDown) that fires onBackPressed for a tracked back event - calling onKeyDown
            // here instead swallowed the release, so the configured back action, the quick-panel
            // dismiss and the hints dismiss never ran on watches that deliver BACK as a KeyEvent.
            return super.onKeyUp(keyCode, event)
        }

        buttonIsDown = false
        endHeldSeek()
        if (stemButtonsManager.onKeyUp(keyCode)) {
            return true
        }

        return super.onKeyUp(keyCode, event)
    }

    private fun onNotificationTapped() {
        hideNotification()
    }

    private fun hideNotificationIfOverdue() {
        if (notificationDismissDeadline < System.currentTimeMillis()) {
            hideNotification()
        }
    }

    private fun hideNotification() {
        val card = binding.notificationPopup.notificationCard
        card.animate().scaleX(0f).scaleY(0f).setDuration(200).withEndAction {
            card.visibility = View.GONE
        }.start()
        handler.removeMessages(MESSAGE_DISMISS_NOTIFICATION)
        notificationDismissDeadline = Long.MAX_VALUE
    }

    private fun showNotification(notification: Notification) {
        val timeout = Preferences.getInt(preferences, MiscPreferences.NOTIFICATION_TIMEOUT)
        val deadlineMs = timeout * 1000L
        val now = System.currentTimeMillis()

        if (timeout > 0) {
            notificationDismissDeadline = notification.time + deadlineMs
            if (notificationDismissDeadline < now) return
        } else {
            // 0 means "never close by itself". The deadline used to be the arrival time itself,
            // already past when the observer ran, so the card never appeared at all. Only a
            // fresh arrival opens it, so a notification replayed to a recreated screen after it
            // was dismissed does not come back.
            if (now - notification.time > UNTIMED_NOTIFICATION_FRESH_MS) return
            notificationDismissDeadline = Long.MAX_VALUE
        }

        val card = binding.notificationPopup.notificationCard
        card.animate().scaleX(1f).scaleY(1f).setDuration(200).withStartAction {
            card.visibility = View.VISIBLE
        }.start()

        handler.removeMessages(MESSAGE_DISMISS_NOTIFICATION)
        if (timeout > 0) {
            // What is left of the deadline, so a replayed notification closes on time.
            handler.sendEmptyMessageDelayed(MESSAGE_DISMISS_NOTIFICATION,
                    (notificationDismissDeadline - now).coerceAtLeast(0L))
        }
    }

    /**
     * Fades in the full-screen acrylic scrim that backs both the volume and seek overlays - it
     * sits below them in the layout but above everything else, so showing it alone is enough to
     * visually hide the rest of the screen without touching every other view's visibility.
     */
    private enum class OverlayKind { VOLUME, SEEK, QUICK_ACTIONS }
    private var activeOverlayKind: OverlayKind? = null
    private var activeOverlayUsesBlur = false

    /** The surface's own background preference; "shared" defers to the page-wide choice. */
    private fun surfaceBackdropStyle(kind: OverlayKind): String = when (kind) {
        OverlayKind.VOLUME -> volumeBackdropStyle
        OverlayKind.QUICK_ACTIONS -> quickPanelBackdropStyle
        OverlayKind.SEEK -> progressBackdropStyle
    }

    /** Applies the independently selected full-screen background. The content style is consulted
     * only when the compatibility "follow" option is selected. */
    private fun applyOverlayBackdrop(kind: OverlayKind): Boolean {
        val contentStyle = when (kind) {
            OverlayKind.VOLUME -> binding.volumeBar.skin?.key
                    ?: binding.volumeBar.barStyle.name.lowercase()
            OverlayKind.QUICK_ACTIONS -> quickPanelStyle
            OverlayKind.SEEK -> OverlayBackdropResolver.seekContentStyle(seekOverlayStyle)
        }
        val backdrop = OverlayBackdropResolver.resolveSurface(
                surfaceBackdropStyle(kind), overlayBackdropStyle, contentStyle)
        val density = resources.displayMetrics.density
        val (accent, secondary, tertiary) = when (kind) {
            OverlayKind.VOLUME -> Triple(
                    resolvedVolumeAccent(),
                    resolvedVolumeSecondaryAccent(),
                    resolvedVolumeTertiaryAccent())
            OverlayKind.SEEK -> Triple(
                    resolvedProgressAccent(),
                    resolvedProgressSecondaryAccent(),
                    resolvedProgressTertiaryAccent())
            OverlayKind.QUICK_ACTIONS -> Triple(
                    resolvedQuickPanelAccent(),
                    resolvedQuickPanelSecondaryAccent(),
                    resolvedQuickPanelTertiaryAccent())
        }
        // The table itself lives in OverlayBackdropDrawables so the dedicated volume and progress
        // screens - separate Activities, which cannot reach a private method here - render the
        // identical backdrop rather than their own approximation of it.
        binding.overlayDim.background = OverlayBackdropDrawables.build(
                backdrop, accent, secondary, tertiary, density,
                resources.displayMetrics.widthPixels, resources.configuration.isScreenRound)
        return backdrop.usesAlbumBlur
    }

    /** What the open panel lies on, or null where it could not be read. */
    private var panelGround: GroundPicture? = null

    /** The part of it the panel's text and glyphs stand on. */
    private val panelReadingBand: BackdropBand
        get() = panelGround?.reading ?: WindowColors.BLACK_GROUND

    /**
     * Reads the ground of the panel that is opening, for its meter and its text, and lays a
     * [GroundVeil] on one that no ink could be read all over.
     *
     * The panels used to count on a dark ground. With a clear or a light background over a pale
     * cover there is none, and the crown's panel wrote white on it. This is what the volume and
     * progress screens do with theirs, see [PanelBackdropView.settleGround]. The player's views are
     * read rather than its face: a Compose face has faded out by the time the panel is up.
     */
    private fun settlePanelGround(kind: OverlayKind) {
        val frame = binding.contentFrame
        val width = frame.width
        val height = frame.height
        val backdrop = binding.overlayBackdrop
        if (width > 0 && binding.overlayBlurImage.width != width) {
            // Nothing in a hidden group is laid out, and this one has never been shown.
            backdrop.measure(
                    View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY))
            backdrop.layout(0, 0, width, height)
        }
        val picture = GroundReader.read(width, height) { canvas ->
            listOf(binding.albumArt, binding.albumArtSquareInset, binding.playerBackground)
                    .filter { it.visibility == View.VISIBLE && it.alpha > 0f }
                    .forEach { it.draw(canvas) }
            if (activeOverlayUsesBlur) binding.overlayBlurImage.draw(canvas)
            binding.overlayDim.background?.let {
                it.setBounds(0, 0, width, height)
                it.draw(canvas)
            }
        }
        val veil = picture?.let { GroundVeil.of(it.reading) } ?: 0
        binding.overlayDim.foreground = if (veil == 0) null else ColorDrawable(veil)
        panelGround = picture?.under(veil)
        binding.volumeBar.ground = panelGround
        binding.seekOverlayMeter.ground = panelGround
        // The edge ring is the player's own, which the seek panel borrows.
        if (kind == OverlayKind.SEEK) {
            binding.seekBar.keepsColor = false
            binding.seekBar.ground = panelGround
        }
    }

    private fun rotaryAction(): RotaryAction = RotaryAction.resolve(
            Preferences.getString(preferences, MiscPreferences.WEAR_ROTARY_ACTION),
            Preferences.getBoolean(preferences, MiscPreferences.ROTARY_SEEK))

    private fun showOverlay(kind: OverlayKind) {
        hidePlayerMessage(atOnce = true)
        val continuingSameOverlay = overlayActive && activeOverlayKind == kind &&
                binding.overlayBackdrop.visibility == View.VISIBLE
        val backdropAlreadyEnteringOrVisible = overlayActive &&
                binding.overlayBackdrop.visibility == View.VISIBLE
        overlayActive = true
        activeOverlayKind = kind
        updateDeveloperOverlay()
        updateEdgeSeekTouchState()
        // Persistent chrome that otherwise shows through a translucent backdrop near the edges:
        // the always-on clock (top) and the mini-button row (bottom). Hidden for the overlay's
        // duration so the backdrop reads as a full-screen surface; hideOverlay restores them.
        binding.ambientClock.visibility = View.GONE
        binding.screenButtonsRow.visibility = View.GONE
        val useBlur = if (continuingSameOverlay) {
            activeOverlayUsesBlur
        } else {
            applyOverlayBackdrop(kind).also {
                activeOverlayUsesBlur = it
                settlePanelGround(kind)
            }
        }
        binding.overlayBlurImage.alpha = 1f
        binding.overlayBlurImage.visibility = if (useBlur) View.VISIBLE else View.GONE
        binding.overlayDim.alpha = 1f
        binding.overlayDim.visibility = View.VISIBLE

        // Blur and gradient are children of the same hardware-composited group. Fading the parent
        // guarantees that neither can become visible one frame before the other, which previously
        // looked like two different blur/gradient effects being applied in sequence.
        if (!backdropAlreadyEnteringOrVisible) {
            val wasStillVisible = binding.overlayBackdrop.visibility == View.VISIBLE
            binding.overlayBackdrop.animate().cancel()
            if (!wasStillVisible) binding.overlayBackdrop.alpha = 0f
            binding.overlayBackdrop.visibility = View.VISIBLE
            binding.overlayBackdrop.animate()
                    .alpha(1f)
                    .setDuration(OVERLAY_FADE_IN_MS)
                    .start()

            // A Compose face (ComposeView) can draw over its later sibling Views, so once an
            // overlay owns the screen the face must end hidden or its clock/controls paint over
            // the backdrop. It used to be hidden with an instant GONE, which uncovered the sharp
            // classic album art beneath it for the backdrop's fade-in - read as the cover
            // flashing before the blur appeared. Crossfade it out over the same duration instead:
            // the opaque face keeps occluding the album art until the backdrop has faded fully in.
            if (screenFace !in composeFaces) {
                // What the View faces write goes with it: a clear background showed the title and
                // the time through the panel's own.
                viewFaceContent.forEach {
                    it.animate().cancel()
                    it.animate().alpha(0f).setDuration(OVERLAY_FADE_IN_MS).start()
                }
            }
            if (screenFace in composeFaces) {
                binding.expressiveFace.animate().cancel()
                binding.expressiveFace.animate()
                        .alpha(0f)
                        .setDuration(OVERLAY_FADE_IN_MS)
                        .withEndAction {
                            if (overlayActive) {
                                binding.expressiveFace.visibility = View.GONE
                                WatchMotion.faceObscured = true
                            }
                            binding.expressiveFace.alpha = 1f
                        }
                        .start()
            }
        }
    }

    /** The words and the glyphs of the faces made of Views, over their background. */
    private val viewFaceContent by lazy {
        listOf(binding.classicTextBlock, binding.idleStateGroup, binding.fourWayTouch)
    }

    private fun bringBackViewFace() = viewFaceContent.forEach {
        it.animate().cancel()
        // The always-on screen gives the text a brightness of its own.
        if (it !== binding.classicTextBlock || !inAmbient) it.alpha = 1f
    }

    private fun hideOverlay() {
        val quickPanelWasShowing = isQuickActionsPanelShowing()
        // The drag may end with the overlay, so clear the cancel glyph unconditionally rather than
        // relying on the ring's own "armed = false" reaching us first.
        binding.seekCancelIcon.animate().cancel()
        binding.seekCancelIcon.visibility = View.GONE
        binding.seekCancelHint.visibility = View.GONE
        binding.textSeekTime.animate().cancel()
        binding.textSeekTime.alpha = 1f
        overlayActive = false
        WatchMotion.faceObscured = false
        activeOverlayKind = null
        updateDeveloperOverlay()
        bringBackViewFace()
        // Bring the Compose face and the persistent chrome back (hidden in showOverlay). Ambient
        // handles its own visibility, so only restore when interactive.
        if (!ambientObserver.isAmbient) {
            if (screenFace in composeFaces) {
                // Cancel a still-running show crossfade so its end action can't hide the face
                // again after we bring it back, and reset the alpha it was mid-fading.
                binding.expressiveFace.animate().cancel()
                binding.expressiveFace.alpha = 1f
                binding.expressiveFace.visibility = View.VISIBLE
                // The Compose face owns its own clock; restoring the classic View clock here would
                // stack a second clock on top of it once the overlay finishes closing.
                binding.ambientClock.visibility = View.GONE
            } else {
                binding.ambientClock.visibility =
                        if (faceBool(MiscPreferences.ALWAYS_SHOW_TIME)) View.VISIBLE else View.GONE
            }
            syncScreenButtonsVisibility()
        }
        binding.overlayBackdrop.animate().cancel()
        binding.overlayBackdrop.animate()
                .alpha(0f)
                .setDuration(OVERLAY_FADE_OUT_MS)
                .withEndAction {
                    if (!overlayActive) {
                        binding.overlayBackdrop.visibility = View.GONE
                        updateEdgeSeekTouchState()
                    }
                }
                .start()

        binding.volumeBar.animate().cancel()
        binding.volumeBar.animate()
                .alpha(0f)
                .setDuration(OVERLAY_FADE_OUT_MS)
                .withEndAction {
                    if (!overlayActive) binding.volumeBar.visibility = View.GONE
                }
                .start()

        binding.seekBar.animate().cancel()
        binding.seekBar.animate().alpha(1f).setDuration(OVERLAY_FADE_OUT_MS).start()
        restoreEdgeRing()

        binding.textVolumePercent.visibility = View.GONE
        binding.textSeekTime.visibility = View.GONE
        binding.seekOverlayMeter.visibility = View.GONE
        binding.volumeIconTop.visibility = View.GONE
        binding.volumeIconBottom.visibility = View.GONE
        binding.quickActionsDismissFrame.animate().cancel()
        binding.quickActionsDismissFrame.visibility = View.GONE
        binding.quickActionsDismissFrame.translationX = 0f
        binding.quickActionsDismissFrame.alpha = 1f
        binding.quickActionsDismissFrame.scaleX = 1f
        binding.quickActionsDismissFrame.scaleY = 1f
        quickActionsPanelBackCallback.isEnabled = false
        updateLyricsFeed()

        handler.removeMessages(MESSAGE_HIDE_VOLUME)
        // The face skipped the position ticks while the quick panel covered it.
        if (quickPanelWasShowing) {
            viewModel.playbackPosition.value?.let(playbackPositionObserver::onChanged)
        }
    }

    /** Opened by double-tapping center_tap_zone - like/shuffle/repeat shortcuts plus a way into
     *  the queue, on top of the same blur/dim scrim the volume and seek previews use. Stays open
     *  until the user taps outside it, taps Up Next, or presses back - it does not auto-hide. */
    private fun showQuickActionsPanel() {
        showOverlay(OverlayKind.QUICK_ACTIONS)

        binding.seekBar.animate().cancel()
        binding.seekBar.animate().alpha(0f).setDuration(OVERLAY_FADE_IN_MS).start()

        binding.textVolumePercent.visibility = View.GONE
        binding.textSeekTime.visibility = View.GONE
        binding.seekOverlayMeter.visibility = View.GONE
        binding.volumeBar.visibility = View.GONE
        enterQuickActionsPanel()
        quickActionsPanelBackCallback.isEnabled = true

        // Manual mode uses the configured slots; session mode mirrors controls supplied by the
        // media app itself. Hidden elements collapse and the rest re-center on their own.
        configureQuickPanelButtons()
        binding.quickActionUpNext.background = upNextPillBackground()
        // The Up Next row is the one panel element with a coloured surface behind its own text, so
        // its label/subtitle/icon follow its pill tint (dark on light, white on black/accent, or
        // the quick-panel tint when the pill style is "follow").
        val upNextTint = upNextPillTint()
        binding.quickActionUpNextLabel.setTextColor(upNextTint)
        binding.quickActionUpNextTrack.setTextColor(ColorUtils.setAlphaComponent(upNextTint, 0xB3))
        // A real notification/custom icon must keep its own colours - see setQuickActionButtonActive.
        if (quickActionUpNextUsesRealIcon) {
            binding.quickActionUpNextIcon.clearColorFilter()
        } else {
            binding.quickActionUpNextIcon.setColorFilter(upNextTint)
        }

        // With nothing playing there is no title to tap, and that is when the list of players, with
        // what was left unfinished, is wanted most.
        binding.quickActionPanelTitle.text =
                classicTitleText.ifBlank { getString(R.string.menu_header_open_players) }
        binding.quickActionPanelArtist.text = classicArtistText
        // Unlike the Up Next row and the round buttons, the title/artist sit directly on the
        // overlay BACKDROP (dark blur/tonal/black), not on a per-style capsule - so their colour
        // must contrast with the backdrop. quickPanelInactiveTint() is the capsule chrome colour,
        // which on the "tonal" style is dark ink (for the light capsules) and was unreadable
        // against the dark backdrop behind the text.
        val panelMetadataTint = contrastingIconColor(quickPanelBackdropColor())
        binding.quickActionPanelTitle.setTextColor(panelMetadataTint)
        binding.quickActionPanelTitle.visibility =
                if (faceState.value.showTitle) View.VISIBLE else View.GONE
        binding.quickActionPanelArtist.setTextColor(
                ColorUtils.setAlphaComponent(panelMetadataTint, 0xB3))
        binding.quickActionPanelArtist.visibility =
                if (faceState.value.showArtist &&
                        !binding.quickActionPanelArtist.text.isNullOrEmpty()) View.VISIBLE else View.GONE

        renderQuickPanelExtraActions()
        applyQuickPanelLayout()
        binding.quickActionsPanel.scrollTo(0, 0)
        // The phone keeps the sleep timer. If this app restarted while one was running, the chip
        // would otherwise say "off" until the next time the timer changed.
        if (panelOffersSleepTimer()) viewModel.requestSleepTimer()
        if (panelShows(QuickPanelBlockType.OUTPUT)) viewModel.requestAudioOutput()

        updateQuickActionButtonStates()

        // Show whatever was cached from a previous fetch immediately, then ask the phone for a
        // fresh queue snapshot in the background - customListListener() will update the preview
        // text in place without yanking the user into the full drawer while this panel is open.
        if (quickPanelLongMode == QuickLongMode.UP_NEXT && panelShows(QuickPanelBlockType.UP_NEXT)) {
            viewModel.customList.value?.let { updateUpNextPreview(it) }
            viewModel.openPlaybackQueue()
        }
    }

    /**
     * Brings the panel on screen the way every other overlay arrives: it settles in.
     *
     * The backdrop behind it has always faded ([showOverlay]), and the volume ring fades in on its
     * own, but the panel itself was set straight to full opacity - so the one overlay with the most
     * on it was the one that appeared instantly, over a scrim that was still arriving. It read as
     * the panel having no opening animation at all while its dismiss clearly had one.
     *
     * Alpha and a small scale, the same "settles rather than pops" the tap confirmation uses, and
     * deliberately nothing more: a slide or a spring would be a motion vocabulary this app does not
     * otherwise have. It runs a little longer than the backdrop's own fade so the scrim is
     * established first and the panel arrives onto it rather than with it.
     *
     * Only the entrance. Closing is left instant on purpose: [isQuickActionsPanelShowing] reads the
     * frame's visibility, and fading out would leave it VISIBLE but transparent for the length of
     * the animation - a window in which a tap meant for the player behind it would still be routed
     * to a panel button the user can no longer see.
     */
    private fun enterQuickActionsPanel() {
        val frame = binding.quickActionsDismissFrame
        val reopening = frame.visibility == View.VISIBLE
        frame.animate().cancel()
        frame.translationX = 0f
        if (!reopening) {
            frame.alpha = 0f
            frame.scaleX = QUICK_PANEL_ENTER_SCALE
            frame.scaleY = QUICK_PANEL_ENTER_SCALE
        }
        frame.visibility = View.VISIBLE
        updateLyricsFeed()
        frame.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(QUICK_PANEL_ENTER_MS)
                .start()
    }

    private fun isQuickActionsPanelShowing() =
            binding.quickActionsDismissFrame.visibility == View.VISIBLE

    /**
     * Whether the phone should be looking up lyrics: for the Verse face, which draws them on the
     * player, or while the quick panel is open with a lyric block in it. Every lookup is a network
     * request on the phone per track, so nothing else pays - the panel closing stops the feed
     * again, and a panel without the block never starts it.
     */
    private fun updateLyricsFeed() {
        val panelWantsLyrics = isQuickActionsPanelShowing() &&
                panelShows(QuickPanelBlockType.LYRIC)
        viewModel.setLyricsEnabled(screenFace == FACE_VERSE || panelWantsLyrics)
    }

    /** Mirrors the user-configured Actions menu below the primary media controls. This turns the
     * panel into the scrollable launcher requested by the design without inventing a second set
     * of configuration slots: playlist shortcuts, search, library actions, and future actions
     * appear here automatically in the same order the user already chose. */
    private fun renderQuickPanelExtraActions() {
        val container = binding.quickActionExtraList
        // With an explicit block list, the full list is a block like any other: absent means it is
        // not on the panel at all, and it may be cut to its first few rows.
        val stack = quickPanelBlocks
        val actionsBlock = stack?.firstOrNull { it.type == QuickPanelBlockType.ACTIONS }
        // As a button the rows are not on the panel at all - the button opens the menu they mirror.
        if (stack != null && (actionsBlock == null || actionsBlock.actionsMode == ActionsMode.BUTTON)) {
            container.removeAllViews()
            container.visibility = View.GONE
            return
        }
        val limit = actionsBlock?.maxEntries ?: 0
        val entries = quickPanelExtraActions.withIndex().toList()
                .let { if (limit > 0) it.take(limit) else it }
        renderActionRows(container, entries)
    }

    /**
     * Fills [container] with one full-width row per entry. The entry's index is its place in the
     * actions menu, which is what running it needs - so a row means the same thing whether it is
     * in the full list or among the favourites.
     *
     * Rows that would come out the same stay as they are, see [ActionRowsLook].
     */
    private fun renderActionRows(
            container: LinearLayout,
            entries: List<IndexedValue<ButtonAction>>
    ) {
        if (entries.isEmpty()) {
            container.removeAllViews()
            container.visibility = View.GONE
            return
        }
        container.visibility = View.VISIBLE
        val look = actionRowsLook(entries)
        if (look.isDrawnBy(List(container.childCount) { container.getChildAt(it).tag })) return

        container.removeAllViews()
        val tint = look.tint
        entries.forEach { (sourceIndex, listed) ->
            val action = listed.drawnNow()
            val row = layoutInflater.inflate(
                    R.layout.item_quick_action_row,
                    container,
                    false
            )
            row.tag = look
            row.minimumHeight = listRowHeightPx()
            val icon = row.findViewById<QuickPanelArtworkView>(R.id.quick_extra_icon)
            val title = row.findViewById<TextView>(R.id.quick_extra_title)
            // Inflated rows are created here rather than existing in the layout, so applyQuickPanelFont
            // (which walks fixed binding views) never reached them - the panel's own labels followed
            // the chosen font while its shortcut rows stayed on Google Sans.
            title.typeface = look.typeface
            if (action.icon != null) {
                icon.setImageDrawable(action.icon)
            } else {
                icon.setImageResource(com.svartifoss.snfell.common.R.drawable.action_custom)
            }
            // Genuine cover art (e.g. an online shortcut thumbnail) fills a circle and crops
            // rectangles; everything else stays centered at icon size.
            //
            // Reads isCoverArt, not !iconTintable, which is what it used to do and got wrong the
            // same way MenuScreen.leadsWithArtwork did: an app-launcher icon is full-colour and so
            // untintable too, so an "open app" row grew its icon to album-cover size and had it
            // cropped into a circle - a brand mark rendered larger than the actual album art
            // beside it, with the corners of its squircle sliced off. Note the coverBitmap check
            // below already used isCoverArt, so the pill background was right while the leading
            // icon was not.
            val isArtwork = action.icon != null && action.isCoverArt
            // Full-colour but not artwork: an app icon. Kept smaller than a cover and smaller than
            // the layout's glyph size, the way a launcher list draws them - the row is read by its
            // label, and the icon is there to confirm the choice rather than to be it.
            val isAppIcon = action.icon != null && !action.isCoverArt && !action.iconTintable
            // Cover style + the opt-in shortcut-cover toggle: only a row backed by genuine cover
            // art (action.isCoverArt - never a plain app-launcher icon) fills the whole pill with
            // it, the same treatment the Up Next row gets for the actual track artwork.
            val coverBitmap = if (action.isCoverArt && coverPillsActive && quickPanelShortcutCoverEnabled) {
                (action.icon as? BitmapDrawable)?.bitmap
            } else {
                null
            }
            if (coverBitmap != null) {
                icon.visibility = View.GONE
            } else if (isArtwork) {
                icon.visibility = View.VISIBLE
                icon.clearColorFilter()
                icon.scaleType = ImageView.ScaleType.CENTER_CROP
                icon.corners = look.coverCorners
                applyListRowArtworkSize(row, icon)
            } else {
                icon.visibility = View.VISIBLE
                if (action.iconTintable) icon.setColorFilter(action.iconInk.over(tint, look.iconGround))
                else icon.clearColorFilter()
                icon.scaleType = ImageView.ScaleType.FIT_CENTER
                if (isAppIcon) {
                    // No circular clip either: an app icon carries its own shape and its own
                    // background, so cropping it to a circle cuts the corners off a squircle
                    // rather than tidying it up.
                    val sizePx = (APP_ICON_DP * resources.displayMetrics.density).roundToInt()
                    icon.layoutParams = icon.layoutParams?.apply {
                        width = sizePx
                        height = sizePx
                    }
                }
            }
            title.text = action.title
                    ?: StandardActionTitles.get(this, action.key)
                    ?: getString(R.string.action_name_custom)
            // White over the scrim rather than the panel tint, which is picked to read against
            // the flat pill and can vanish against artwork.
            val titleColor = if (coverBitmap != null) Color.WHITE else tint
            // Faint while the player does not offer the action, as in the menu. Never the row
            // itself: its alpha belongs to the curve of the list, which sets it again as it scrolls.
            title.setTextColor(if (action.possible) titleColor
                    else ColorUtils.setAlphaComponent(titleColor, QUICK_ROW_SUBTITLE_ALPHA))
            // A playlist says which service and what kind it is, as it does in the menu. Without it
            // the panel gave no sign that tapping the pill now offers Play and Shuffle, so a pill
            // per order still looked necessary.
            val subtitle = row.findViewById<TextView>(R.id.quick_extra_subtitle)
            val shortcutLine = action.shortcutSubtitle?.takeIf { it.isNotBlank() }
            subtitle.visibility = if (shortcutLine != null) View.VISIBLE else View.GONE
            if (shortcutLine != null) {
                subtitle.text = shortcutLine
                subtitle.typeface = look.typeface
                subtitle.setTextColor(ColorUtils.setAlphaComponent(titleColor, QUICK_ROW_SUBTITLE_ALPHA))
            }
            if (coverBitmap != null) {
                applyCoverPill(row, coverBitmap)
            } else {
                row.background = quickPanelRowBackground()
            }
            row.contentDescription = listOfNotNull(title.text, shortcutLine).joinToString(", ")
            row.setOnClickListener {
                buzz()
                hideOverlay()
                runMenuEntry(sourceIndex)
            }
            container.addView(row)
        }
    }

    private fun actionRowsLook(entries: List<IndexedValue<ButtonAction>>) = ActionRowsLook(
            entries = entries,
            like = like.takeIf { entries.any { it.value.key == StandardActions.ACTION_LIKE } },
            tint = quickPanelInactiveTint(),
            iconGround = quickPanelIconGround(),
            typeface = quickPanelTypeface(),
            rowSize = listRowSize,
            panelStyle = quickPanelStyle,
            coverCorners = quickPanelCoverCorners,
            accents = listOf(resolvedQuickPanelAccent(), resolvedQuickPanelSecondaryAccent(),
                    resolvedQuickPanelTertiaryAccent()),
            coverStyle = coverPillStyle.takeIf { coverPillsActive && quickPanelShortcutCoverEnabled })

    /** The like shows the state of the track; every other entry is what the phone sent. */
    private fun ButtonAction.drawnNow(): ButtonAction =
            if (key == StandardActions.ACTION_LIKE) asLike(this@MainActivity, like) else this

    // --- Quick panel blocks ---------------------------------------------------------------------
    //
    // The panel can be built from a user-ordered list of blocks (MiscPreferences
    // .WEAR_QUICK_PANEL_BLOCKS, see QuickPanelStack). The four parts the original panel had keep
    // their existing views; the rest are QuickPanelBlockViews. Nothing here runs while no list has
    // been composed.

    /** Surfaces and colours for the block views, taken from the same factories the round buttons and
     *  rows use so a block can never disagree with them about what the chosen style looks like. */
    private val quickPanelSkin = object : QuickPanelSkin {
        override fun rowBackground() = quickPanelRowBackground()
        override fun coverCorners() = quickPanelCoverCorners
        override fun roundBackground() = inactiveQuickButtonBackground()
        override fun activeRoundBackground() = activeQuickButtonBackground()
        override fun tint() = quickPanelInactiveTint()
        override fun iconGround() = quickPanelIconGround()
        override fun activeTint() = activeQuickTint()
        override fun accent() = resolvedQuickPanelAccent()
        override fun typeface() = quickPanelTypeface()
        override fun rowHeightPx() = listRowHeightPx()
    }

    private val resyncSpeedChip = Runnable { panelBlockViews?.onSpeed(latestPlaybackSpeed) }

    private val quickPanelHost = object : QuickPanelHost {
        override fun volume(): Float = viewModel.volume.value ?: 0f
        override fun changeVolumeBy(change: Float) = viewModel.changeVolumeBy(change)
        override fun skipBy(deltaMs: Long) = viewModel.skipBy(deltaMs)
        override fun cycleSpeed() {
            // The chip shows the speed just chosen at once. Once the phone has had time to answer
            // it shows the speed that is in force: a player that does not support the command
            // never reports a change, and a chip that went on saying 1.5x would be claiming one.
            panelBlockViews?.onSpeed(viewModel.cycleSpeed())
            binding.root.removeCallbacks(resyncSpeedChip)
            binding.root.postDelayed(resyncSpeedChip, PlaybackSpeeds.TAP_MEMORY_MS + SPEED_RESYNC_SLACK_MS)
        }
        override fun cycleSleepTimer() = viewModel.cycleSleepTimer()
        override fun openFineSpeed() {
            hideOverlay()
            startActivity(Intent(this@MainActivity, ProgressActivity::class.java)
                    .putExtra(ProgressActivity.EXTRA_FINE_SPEED, true))
        }
        override fun openTool(tool: QuickPanelTool) = runQuickPanelTool(tool)
        override fun openAudioOutputs() {
            hideOverlay()
            viewModel.openPhoneAudioOutput.call()
        }
        override fun runMenuAction(index: Int) {
            hideOverlay()
            runMenuEntry(index)
        }
        override fun buzz() = this@MainActivity.buzz()
    }

    /** What a tools-block chip does. Everything that opens another screen closes the panel first,
     *  as the Up Next row does; speed is handled where it is pressed because it stays open. */
    private fun runQuickPanelTool(tool: QuickPanelTool) {
        hideOverlay()
        when (tool) {
            QuickPanelTool.SPEED, QuickPanelTool.SLEEP -> Unit
            QuickPanelTool.LYRICS -> viewModel.openLyricsScreen.call()
            QuickPanelTool.QUEUE -> viewModel.openPlaybackQueueScreen.call()
            QuickPanelTool.VOLUME -> viewModel.openVolumeScreen.call()
            QuickPanelTool.PROGRESS -> viewModel.openProgressScreen.call()
            QuickPanelTool.FACES -> viewModel.openFacePicker.call()
            QuickPanelTool.SEARCH -> viewModel.openVoiceSearch.call()
            QuickPanelTool.MENU -> viewModel.openActionsMenu.call()
        }
    }

    /** Identifies the set and order of blocks on screen, so a play/pause flip that changes which of
     *  them are visible re-lays the panel out and every other state update does not. */
    private fun blockKey(blocks: List<QuickPanelBlock>?): String =
            blocks?.joinToString(",") { it.type.token }.orEmpty()

    /** Whether the panel currently draws a block of [type] - for the original panel, the four parts
     *  it has always had. Used to skip work for a part that is not on screen. */
    private fun panelShows(type: QuickPanelBlockType): Boolean =
            QuickPanelStack.visibleFor(
                    quickPanelBlocks ?: QuickPanelStack.implicitStack(), isMusicPlaying)
                    .any { it.type == type }

    /** Whether the panel being shown has a tools block carrying the sleep timer chip. */
    private fun panelOffersSleepTimer(): Boolean {
        val blocks = quickPanelBlocks ?: return false
        return QuickPanelStack.visibleFor(blocks, isMusicPlaying).any { block ->
            block.type == QuickPanelBlockType.TOOLS && QuickPanelTool.SLEEP in block.tools
        }
    }

    /** Re-lays the panel out if play/pause changed which of its blocks are visible. */
    private fun relayoutPanelBlocksIfNeeded() {
        val stack = quickPanelBlocks ?: return
        if (!isQuickActionsPanelShowing()) return
        if (blockKey(QuickPanelStack.visibleFor(stack, isMusicPlaying)) != appliedBlockKey) {
            applyQuickPanelLayout()
        }
    }

    /**
     * The views of [blocks], in order. The parts the original panel had are the views it already
     * owns; the rest come from [QuickPanelBlockViews], bound to the current configuration.
     */
    private fun blockViewOrder(
            blocks: List<QuickPanelBlock>,
            title: View,
            artist: View,
            actions: View,
            primaryList: View,
            upNext: View,
            extras: View
    ): List<View> {
        val blockViews = panelBlockViews ?: QuickPanelBlockViews(
                this, quickPanelSkin, quickPanelHost).also { panelBlockViews = it }
        val order = ArrayList<View>()
        for (block in blocks) {
            when (block.type) {
                QuickPanelBlockType.HEADER -> {
                    order += title
                    order += artist
                }
                QuickPanelBlockType.BUTTONS -> {
                    order += actions
                    order += primaryList
                }
                QuickPanelBlockType.UP_NEXT -> order += upNext
                QuickPanelBlockType.ACTIONS -> order += if (block.actionsMode == ActionsMode.BUTTON) {
                    blockViews.bindActionsButton()
                } else {
                    extras
                }
                QuickPanelBlockType.VOLUME -> order += blockViews.bindVolume(block)
                QuickPanelBlockType.SEEK -> order += blockViews.bindSeek(block)
                QuickPanelBlockType.TOOLS -> order += blockViews.bindTools(block)
                QuickPanelBlockType.FAVORITES -> order += bindFavorites(block, blockViews)
                QuickPanelBlockType.LYRIC -> order += blockViews.bindLyric(block)
                QuickPanelBlockType.OUTPUT -> order += blockViews.bindOutput()
            }
        }
        // Bound blocks start from whatever they last drew; bring them up to what is true now.
        blockViews.onVolume(viewModel.volume.value ?: 0f)
        blockViews.onPosition(lastKnownPositionMs, lastKnownDurationMs, playbackSeekable)
        blockViews.onSpeed(latestPlaybackSpeed)
        blockViews.onSleepTimer(viewModel.sleepTimer.value ?: SleepTimerReading())
        blockViews.onLyrics(viewModel.lyricsState.value)
        audioOutputListener.onChanged(viewModel.audioOutput.value)
        return order
    }

    /**
     * The favourites block: the actions starred for the panel, in the order they sit in the actions
     * menu, as a grid of covers or as rows. An empty block takes no room - the phone's editor is
     * where someone is told that nothing is starred yet, not a gap in the panel.
     */
    private fun bindFavorites(block: QuickPanelBlock, views: QuickPanelBlockViews): View {
        val limit = block.maxEntries
        val entries = quickPanelExtraActions.withIndex()
                .filter { it.value.inQuickPanel }
                .let { if (limit > 0) it.take(limit) else it }
        val container = views.favoritesContainer(asGrid = block.favoritesMode == FavoritesMode.GRID)
        when {
            entries.isEmpty() -> {
                container.removeAllViews()
                container.visibility = View.GONE
            }
            block.favoritesMode == FavoritesMode.GRID -> {
                views.bindFavoritesGrid(entries.map { QuickPanelFavorite(it.index, it.value.drawnNow()) })
                container.visibility = View.VISIBLE
            }
            else -> renderActionRows(container, entries)
        }
        return container
    }

    /** Changes the panel's actual information hierarchy independently from its surface paint.
     * Hidden app actions collapse before sizing, so two Spotify actions remain full-size and are
     * centered while three-action players occupy a balanced row. */
    private fun applyQuickPanelLayout() {
        val panelRoot = binding.quickActionsPanel
        val panel = binding.quickActionsContent
        val title = binding.quickActionPanelTitle
        val artist = binding.quickActionPanelArtist
        val actions = binding.quickActionRoundRow
        val upNext = binding.quickActionUpNext
        val extras = binding.quickActionExtraList
        val density = resources.displayMetrics.density

        val primaryList = binding.quickActionPrimaryList

        // "rows" is the only layout that does not use the round slots at all: it mirrors them as
        // labelled full-width rows instead. Everything else keeps the round row and varies its
        // arrangement.
        val asRows = quickPanelLayout == "rows"
        actions.visibility = if (asRows) View.GONE else View.VISIBLE
        primaryList.visibility = if (asRows) View.VISIBLE else View.GONE
        if (asRows) renderQuickPanelPrimaryRows() else primaryList.removeAllViews()

        actions.arrangement = when (quickPanelLayout) {
            "arc" -> QuickActionsRowLayout.Arrangement.ARC
            "grid" -> QuickActionsRowLayout.Arrangement.GRID
            "fan" -> QuickActionsRowLayout.Arrangement.FAN
            "orbit" -> QuickActionsRowLayout.Arrangement.ORBIT
            "dock" -> QuickActionsRowLayout.Arrangement.DOCK
            "column" -> QuickActionsRowLayout.Arrangement.COLUMN
            "split" -> QuickActionsRowLayout.Arrangement.SPLIT
            "diamond" -> QuickActionsRowLayout.Arrangement.DIAMOND
            "carousel" -> QuickActionsRowLayout.Arrangement.CAROUSEL
            "triangle" -> QuickActionsRowLayout.Arrangement.TRIANGLE
            "stair" -> QuickActionsRowLayout.Arrangement.STAIR
            else -> QuickActionsRowLayout.Arrangement.ROW
        }

        // The grid stands on its own as a dense launcher, so metadata would only cost it the room
        // it needs; every other layout keeps both lines.
        val metadataVisible = quickPanelLayout !in setOf(
                "grid", "orbit", "diamond", "triangle", "stair")
        title.visibility = if (metadataVisible && title.text.isNotBlank()) View.VISIBLE else View.GONE
        // Hero deliberately drops to a single metadata line - its point is one dominant action.
        artist.visibility = if (metadataVisible &&
                quickPanelLayout !in setOf("hero", "column", "split") &&
                artist.text.isNotBlank()) View.VISIBLE else View.GONE

        // Every layout now keeps the natural reading order and expresses itself through the
        // arrangement of the slots instead. The old "actions first" / "compact deck" options were
        // only reorderings of this same stack, which is why they never looked meaningfully
        // different from it.
        //
        // With an explicit block list the order is the user's, and blocks the original panel never
        // had join the column; without one, nothing below differs from the original panel.
        val blocks = quickPanelBlocks?.let { QuickPanelStack.visibleFor(it, isMusicPlaying) }
        appliedBlockKey = blockKey(blocks)
        val desiredOrder: List<View> = if (blocks != null) {
            blockViewOrder(blocks, title, artist, actions, primaryList, upNext, extras)
        } else if (quickPanelLayout == "dock") {
            listOf(title, artist, upNext, actions, primaryList, extras)
        } else {
            listOf(title, artist, actions, primaryList, upNext, extras)
        }
        val params = desiredOrder.associateWith { it.layoutParams }
        panel.removeAllViews()
        desiredOrder.forEach { panel.addView(it, params.getValue(it)) }

        val panelParams = panelRoot.layoutParams as FrameLayout.LayoutParams
        panelParams.marginStart = 0
        panelParams.marginEnd = 0
        panelRoot.layoutParams = panelParams
        // Keep the cards at the original safe inset while letting the ScrollView itself reach the
        // physical viewport edge. Its curved indicator can now hug the same bezel as QueueScreen.
        val sideInset = (8f * density).roundToInt()
        panelRoot.setPadding(sideInset, panelRoot.paddingTop, sideInset, panelRoot.paddingBottom)
        val metrics = resources.displayMetrics
        val viewportHeight = panelRoot.height.takeIf { it > 0 } ?: metrics.heightPixels
        val viewportWidth = panelRoot.width.takeIf { it > 0 } ?: metrics.widthPixels
        val diameter = minOf(viewportWidth, viewportHeight)
        val visible = quickPanelViews.filter { it.visibility == View.VISIBLE }
        val stack = if (usesTransportQuickStack()) {
            QuickPanelGeometry.transportStack(diameter / density, visible.size,
                    title.visibility == View.VISIBLE, artist.visibility == View.VISIBLE,
                    listRowHeightPx() / density, quickPanelRowCornerPx() / density,
                    resources.configuration.isScreenRound)
        } else null
        panel.setPadding(
                panel.paddingLeft,
                stack?.let { (it.top * density).roundToInt() } ?: (viewportHeight * when (quickPanelLayout) {
                    "dock" -> .10f
                    "column" -> .08f
                    "orbit", "diamond", "triangle", "stair" -> .14f
                    else -> .17f
                }).roundToInt(),
                panel.paddingRight,
                panel.paddingBottom
        )

        // No layout shrinks text or hides metadata to make room any more - the old compact
        // variant's tiny bubbles were the core legibility regression. Hero is the one exception,
        // and it drops a whole line rather than shrinking one.
        title.textSize = if (quickPanelLayout == "hero") 16f else 18f
        artist.textSize = 13f

        val titleParams = title.layoutParams as LinearLayout.LayoutParams
        val titleGap = if (stack == null) 5f else QuickPanelGeometry.STACK_TITLE_GAP_DP
        titleParams.bottomMargin = (titleGap * density).roundToInt()
        // On a round screen a full-width line runs off the glass this high up.
        titleParams.width = when {
            stack != null -> (diameter * .60f).roundToInt()
            resources.configuration.isScreenRound -> (diameter * .72f).roundToInt()
            else -> ViewGroup.LayoutParams.MATCH_PARENT
        }
        titleParams.gravity = Gravity.CENTER_HORIZONTAL
        title.layoutParams = titleParams
        val artistParams = artist.layoutParams as LinearLayout.LayoutParams
        val artistGap = if (stack == null) 14f else QuickPanelGeometry.STACK_ARTIST_GAP_DP
        artistParams.bottomMargin = (artistGap * density).roundToInt()
        // On a round screen a full-width line runs off the glass this high up.
        artistParams.width = when {
            stack != null -> (diameter * .70f).roundToInt()
            resources.configuration.isScreenRound -> (diameter * .72f).roundToInt()
            else -> ViewGroup.LayoutParams.MATCH_PARENT
        }
        artistParams.gravity = Gravity.CENTER_HORIZONTAL
        artist.layoutParams = artistParams
        val actionParams = actions.layoutParams as LinearLayout.LayoutParams
        // The arc's dipped centre slot already reserves its depth inside the row's measured
        // height, so only the grid needs to be held off the Up Next row below it.
        actionParams.bottomMargin = if (quickPanelLayout in setOf(
                        "grid", "orbit", "column", "split", "diamond", "triangle", "stair")) {
            (10f * density).roundToInt()
        } else {
            0
        }
        actions.layoutParams = actionParams
        val upNextParams = upNext.layoutParams as LinearLayout.LayoutParams
        val upNextGap = if (stack == null) 6f else QuickPanelGeometry.STACK_NEXT_GAP_DP
        upNextParams.topMargin = (upNextGap * density).roundToInt()
        upNextParams.width = stack?.let { (it.nextWidth * density).roundToInt() } ?: ViewGroup.LayoutParams.MATCH_PARENT
        upNextParams.height = stack?.let { (it.nextHeight * density).roundToInt() }
                ?: ViewGroup.LayoutParams.WRAP_CONTENT
        upNextParams.gravity = Gravity.CENTER_HORIZONTAL
        upNext.layoutParams = upNextParams
        upNext.minimumHeight = if (stack == null) listRowHeightPx()
                else (QuickPanelGeometry.STACK_BUTTON_DP * density).roundToInt()
        binding.quickActionUpNextLabel.maxLines = if (stack == null) Int.MAX_VALUE else 1
        binding.quickActionUpNextLabel.ellipsize = if (stack == null) null else android.text.TextUtils.TruncateAt.END
        // The text padding squeezes a cover out of round, and this runs every time the panel is
        // rebuilt - after the artwork update as often as before it. Hand the row back to the
        // artwork ruler whenever there is artwork, so whichever of the two ran last, the cover
        // keeps its square bounds.
        if (binding.quickActionUpNextArtwork.visibility == View.VISIBLE) {
            applyListRowArtworkSize(upNext, binding.quickActionUpNextArtwork)
        } else {
            applyUpNextTextPadding()
        }

        if (visible.isNotEmpty()) {
            // The grid puts at most two slots on a line, so they are fitted for two rather than for
            // the whole row - which is what lets them come out noticeably larger than in a row.
            val fitCount = when (quickPanelLayout) {
                "grid", "split", "diamond", "triangle" -> minOf(visible.size, 2)
                "column" -> 1
                else -> visible.size
            }
            val (width, height, gap) = if (stack == null) fittedRoundQuickSizes(fitCount) else Triple(
                    (stack.buttonWidth * density).roundToInt(),
                    (QuickPanelGeometry.STACK_BUTTON_DP * density).roundToInt(),
                    (stack.buttonGap * density).roundToInt())
            visible.forEachIndexed { index, button ->
                sizeRoundQuickButton(button, width, height, gap, first = index == 0)
            }
            if (quickPanelLayout == "hero") applyHeroSlotEmphasis(visible, height)
        }
    }

    /**
     * Hero layout: the first visible slot becomes the panel's single focus and the rest step back.
     * Sizes are derived from the fitted row height so the emphasised slot still fits the viewport
     * on small watches, and every slot stays at or above the 48dp Wear OS touch target.
     */
    private fun applyHeroSlotEmphasis(visible: List<ImageView>, fittedHeight: Int) {
        val density = resources.displayMetrics.density
        val minimumTarget = (48 * density).roundToInt()
        val available = (binding.contentFrame.width.takeIf { it > 0 }
                ?: resources.displayMetrics.widthPixels) - (16 * density).toInt()
        val gap = (8 * density).roundToInt()

        val heroSize = (fittedHeight * 1.5f).roundToInt()
        val secondaryCount = visible.size - 1
        // Whatever the hero does not take is shared by the remaining slots.
        val secondaryWidth = if (secondaryCount > 0) {
            ((available - heroSize - gap * secondaryCount) / secondaryCount)
                    .coerceIn(minimumTarget, fittedHeight)
        } else {
            fittedHeight
        }

        visible.forEachIndexed { index, button ->
            if (index == 0) {
                sizeRoundQuickButton(button, heroSize, heroSize, gap, first = true)
            } else {
                sizeRoundQuickButton(button, secondaryWidth, secondaryWidth, gap, first = false)
            }
        }
    }

    /**
     * Rebuilds the round slots as labelled full-width rows for the "rows" layout.
     *
     * It reads the already-resolved round buttons rather than re-deriving the slot config: their
     * drawable is the icon the user configured and their content description is the label already
     * computed for accessibility, and the click is forwarded to the button itself. So slot
     * semantics (defaults, NullAction hiding, session mode) stay defined in exactly one place.
     */
    private fun renderQuickPanelPrimaryRows() {
        val container = binding.quickActionPrimaryList
        container.removeAllViews()
        val tint = quickPanelInactiveTint()

        for ((index, button) in quickPanelViews.withIndex()) {
            if (button.visibility != View.VISIBLE) continue
            val row = layoutInflater.inflate(R.layout.item_quick_action_row, container, false)
            row.minimumHeight = listRowHeightPx()
            val icon = row.findViewById<QuickPanelArtworkView>(R.id.quick_extra_icon)
            val title = row.findViewById<TextView>(R.id.quick_extra_title)
            icon.setImageDrawable(button.drawable?.constantState?.newDrawable(resources)?.mutate()
                    ?: button.drawable)
            if (!quickSlotUsesRealIcon[index]) {
                icon.setColorFilter(quickSlotInk(index).over(tint, quickPanelIconGround()))
            } else if (quickSlotModes[index] == QuickSlotMode.CUSTOM) {
                // Button slots carry an icon, with no distinction between a photo and a launcher
                // mark. Keep their normal size and apply the same cut as the other leading images.
                icon.corners = quickPanelCoverCorners
                icon.scaleType = ImageView.ScaleType.FIT_CENTER
            }
            title.text = button.contentDescription ?: getString(R.string.action_name_custom)
            title.setTextColor(tint)
            row.background = quickPanelRowBackground()
            row.setOnClickListener { button.performClick() }
            container.addView(row)
        }
    }

    // Same stadium/capsule shape as glass_pill_background.xml (the inactive state) - this used
    // to be a plain oval, which made the active button look like a different shape from the
    // other two instead of just a different color.
    /** What the rows and the slots at rest are made of, in the styles that have no colour of their
     *  own for it: the theme's, one step off the panel's ground, as in every list of the app. */
    private fun quickPanelSurface(): Int =
            RowSurface.ofPanel(quickPanelStyle, resolvedQuickPanelAccent(), panelReadingBand)
    private fun lightPanelSurface(): Int = RowSurface.light(resolvedQuickPanelAccent())

    /** An outline or a film straight on the panel's ground, see [RowSurface.mark]. */
    private fun onPanel(color: Int): Int = RowSurface.mark(color, panelReadingBand)
    private val LIGHT_PANEL_ON = 0xFF111111.toInt()
    private val MONO_PANEL_SURFACE = 0xFF262626.toInt()
    private val MONO_PANEL_ACTIVE = 0xFFE0E0E0.toInt()
    private val TERMINAL_GREEN = 0xFF33FF66.toInt()
    /** Soft rounded-rectangle corner shared by the quick-panel rows, matching the Menu screen. */
    private val QUICK_PANEL_ROW_CORNER_DP = 26f

    /** A dark, accent-tinted surface for the tonal/gradient quick-panel chrome (saturation clamped
     *  so the white icons/text keep enough contrast). Delegates to the shared transform so the
     *  phone preview and the watch tint the same album accent identically. */
    private fun tonalSurface(accent: Int, lightness: Float = 0.28f): Int =
            PanelReadout.tonalSurface(accent, lightness)

    /** The exact light tonal container the Expressive face paints on its transport buttons
     *  (tonalSurface(accent, .74, .40, .92)). Overlay surfaces reuse it so the quick panel /
     *  volume / seek read as the same shade the player shows, not a darker, stronger accent. */
    private fun expressiveSurface(accent: Int): Int =
            PaletteTransforms.tonalSurface(accent, 0.74f, 0.40f, 0.92f)

    private fun capsule(fill: Int, strokePx: Int = 0, strokeColor: Int = 0, radiusPx: Float = 999f) =
            PanelReadout.capsule(fill, strokePx, strokeColor, radiusPx)

    private fun gradientCapsule(topColor: Int, bottomColor: Int, radiusPx: Float = 999f) =
            PanelReadout.gradientCapsule(topColor, bottomColor, radiusPx)

    /** Three real album swatches, with a thin glass keyline instead of a synthetic opposite hue. */
    private fun prismCapsule(radiusPx: Float = 999f, active: Boolean = false): GradientDrawable {
        val density = resources.displayMetrics.density
        val colors = if (active) {
            intArrayOf(
                    tonalSurface(resolvedQuickPanelTertiaryAccent(), .34f),
                    tonalSurface(resolvedQuickPanelAccent(), .42f),
                    tonalSurface(resolvedQuickPanelSecondaryAccent(), .28f))
        } else {
            intArrayOf(
                    tonalSurface(resolvedQuickPanelTertiaryAccent(), .20f),
                    tonalSurface(resolvedQuickPanelAccent(), .30f),
                    tonalSurface(resolvedQuickPanelSecondaryAccent(), .16f))
        }
        return GradientDrawable(GradientDrawable.Orientation.TL_BR, colors).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx
            setStroke((if (active) 1.5f else 1f).times(density).roundToInt(), 0x66FFFFFF)
        }
    }

    private fun chromeCapsule(radiusPx: Float = 999f, active: Boolean = false): GradientDrawable {
        val d = resources.displayMetrics.density
        val accent = tonalSurface(resolvedQuickPanelAccent(), if (active) .46f else .24f)
        return GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF111318.toInt(), accent, 0xFF8A8E96.toInt(), 0xFF202228.toInt()))
                .apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = radiusPx
                    setStroke((1f * d).roundToInt(), 0xA6FFFFFF.toInt())
                }
    }

    private fun holoCapsule(radiusPx: Float = 999f, active: Boolean = false): GradientDrawable {
        val d = resources.displayMetrics.density
        val alpha = if (active) 0xF0 else 0xB8
        return GradientDrawable(
                GradientDrawable.Orientation.BL_TR,
                intArrayOf(
                        ColorUtils.setAlphaComponent(resolvedQuickPanelTertiaryAccent(), alpha),
                        ColorUtils.setAlphaComponent(resolvedQuickPanelAccent(), alpha),
                        ColorUtils.setAlphaComponent(resolvedQuickPanelSecondaryAccent(), alpha)))
                .apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = radiusPx
                    setStroke((1f * d).roundToInt(), 0x8CFFFFFF.toInt())
                }
    }

    private fun sunsetCapsule(radiusPx: Float = 999f, active: Boolean = false): GradientDrawable {
        val lightness = if (active) .46f else .30f
        return GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(
                        tonalSurface(resolvedQuickPanelTertiaryAccent(), lightness + .10f),
                        tonalSurface(resolvedQuickPanelAccent(), lightness),
                        tonalSurface(resolvedQuickPanelSecondaryAccent(), lightness - .10f)))
                .apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = radiusPx
                }
    }

    private fun bubbleCapsule(fill: Int, radiusPx: Float = 999f): GradientDrawable {
        val small = 6f * resources.displayMetrics.density
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(fill)
            cornerRadii = floatArrayOf(
                    radiusPx, radiusPx,
                    radiusPx, radiusPx,
                    radiusPx, radiusPx,
                    small, small)
        }
    }

    /** Inactive background of a round quick-panel slot button, per [quickPanelStyle]. The active
     *  (accent-filled) look stays shared across styles. */
    private fun inactiveQuickButtonBackground(): android.graphics.drawable.Drawable {
        PanelSkins.of(quickPanelStyle)?.let {
            return PanelSkinDrawable.button(it, false, quickPanelSkinColors(), resources.displayMetrics.density)
        }
        val d = resources.displayMetrics.density
        val hairline = (1.25f * d).roundToInt().coerceAtLeast(1)
        return when (quickPanelStyle) {
            "glass_white" -> capsule(0xB3FFFFFF.toInt())
            "glass_tonal" -> capsule(ColorUtils.setAlphaComponent(
                    expressiveSurface(resolvedQuickPanelAccent()), 0xB3))
            "minimal" -> capsule(Color.TRANSPARENT, hairline, onPanel(0x66FFFFFF))
            "material" -> capsule(quickPanelSurface())
            "tonal" -> capsule(expressiveSurface(resolvedQuickPanelAccent()))
            "neon" -> capsule(Color.TRANSPARENT, (2f * resources.displayMetrics.density).toInt(),
                    onPanel(resolvedQuickPanelAccent()))
            "light" -> capsule(lightPanelSurface())
            "gradient" -> gradientCapsule(tonalSurface(resolvedQuickPanelAccent(), 0.34f), tonalSurface(resolvedQuickPanelSecondaryAccent(), 0.16f))
            "mono" -> capsule(MONO_PANEL_SURFACE)
            "outline" -> capsule(Color.TRANSPARENT, hairline, onPanel(Color.WHITE))
            "outline_glass_white" -> capsule(0x80FFFFFF.toInt(), hairline, Color.WHITE)
            "prism" -> prismCapsule()
            "duotone" -> capsule(tonalSurface(resolvedQuickPanelSecondaryAccent()))
            "contrast" -> capsule(Color.BLACK, (2f * resources.displayMetrics.density).toInt(), Color.WHITE)
            "terminal" -> capsule(Color.TRANSPARENT, hairline, onPanel(TERMINAL_GREEN), radiusPx = 0f)
            "frost" -> capsule(onPanel(0x33FFFFFF))
            // --- Reduced styles. These drop the container rather than restyling it, so the icon
            // itself becomes the control; the touch target is unchanged in every case.
            "ghost" -> capsule(Color.TRANSPARENT)
            "mist" -> capsule(onPanel(0x14FFFFFF))
            "slab" -> capsule(quickPanelSurface(), radiusPx = SLAB_CORNER_DP * d)
            "ink" -> underlineDrawable(
                    onPanel(liftedAccent(resolvedQuickPanelAccent())), (2f * d).roundToInt())
            "dot" -> markerDrawable(
                    onPanel(liftedAccent(resolvedQuickPanelAccent())), (5f * d).roundToInt())
            "soft" -> capsule(expressiveSurface(resolvedQuickPanelAccent()))
            "chrome" -> chromeCapsule()
            "holo" -> holoCapsule()
            "bubble" -> bubbleCapsule(expressiveSurface(resolvedQuickPanelSecondaryAccent()))
            "rail" -> capsule(
                    tonalSurface(resolvedQuickPanelAccent(), .18f),
                    (2f * d).roundToInt(),
                    liftedAccent(resolvedQuickPanelAccent()),
                    radiusPx = 6f * d)
            "sunset" -> sunsetCapsule()
            "outline_album" -> capsule(Color.TRANSPARENT, (2f * d).roundToInt(),
                    onPanel(liftedAccent(resolvedQuickPanelAccent())))
            "glass_dark" -> capsule(0x9905090F.toInt(), hairline, 0x70FFFFFF)
            else -> capsule(quickPanelSurface())
        }
    }

    private val SLAB_CORNER_DP = 10f

    /**
     * A small centred dot along the bottom edge, used by the "dot" quick-panel style: the slot has
     * no container at all, and this marks it as a control instead. Same [LayerDrawable] technique
     * as [underlineDrawable] - a fixed-size, bottom-gravity layer, since the view height is not
     * known when the background is assigned.
     */
    private fun markerDrawable(color: Int, sizePx: Int): LayerDrawable =
            LayerDrawable(arrayOf<android.graphics.drawable.Drawable>(
                    ColorDrawable(Color.TRANSPARENT),
                    GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(color)
                    }
            )).apply {
                setLayerGravity(1, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
                setLayerWidth(1, sizePx)
                setLayerHeight(1, sizePx)
            }

    /** Background of the full-width Up Next / long-slot / action rows, per [quickPanelStyle].
     *
     *  Rows use the Menu screen's soft 26dp rounded-rectangle corners (not a full stadium) so the
     *  quick panel's scrollable list reads as the same interface as the rest of the app. Styles
     *  differ in *surface*, not shape. "terminal" stays square: sharp corners are its identity. */
    /** Height of a full-width quick-panel pill, in px: the user's chosen content height plus the
     *  panel's own 12dp padding rhythm, matching QueueRow's arithmetic on the queue screen. */
    private fun listRowHeightPx(): Int {
        val d = resources.displayMetrics.density
        return ((listRowSize.contentHeight.value + 24f) * d).roundToInt()
    }

    /**
     * Grows a quick-panel row's leading cover to fill the pill, matching the queue and the menu.
     *
     * Only called for genuine artwork (`isArtwork`): a monochrome template glyph stays at the
     * layout's 30dp, because scaling a glyph to the pill's height reads as a rendering fault rather
     * than as a bigger icon. The row's own start padding drops to the shared inset at the same time
     * so the cover sits in an even frame instead of behind a text keyline it does not need.
     */
    private fun applyListRowArtworkSize(row: View, icon: ImageView) {
        val density = resources.displayMetrics.density
        val inset = (QUEUE_ARTWORK_INSET.value * density).roundToInt()
        row.layoutParams = row.layoutParams?.apply { height = ViewGroup.LayoutParams.WRAP_CONTENT }
        row.minimumHeight = listRowHeightPx()
        // The vertical inset is *set*, not preserved. [listRowArtworkSize] derives the cover from
        // `rowHeight - QUEUE_ARTWORK_INSET * 2`, so the row has to actually use that inset for the
        // result to fit. applyQuickPanelLayout gives the Up Next pill 11dp top and bottom for its
        // two lines of text; carrying that forward left the cover 22dp less height than it had been
        // sized for, and a LinearLayout clamps a child's height while honouring its width - so the
        // image came out shorter than wide with centerCrop slicing the artwork's top and bottom
        // off. The inflated extra rows never hit this because nothing gives them vertical padding.
        row.setPaddingRelative(inset, inset, row.paddingEnd, inset)
        // Belt and braces: never ask for more height than the row can actually give, so any future
        // change to the row's padding or minimum height keeps the cover square.
        val available = (listRowHeightPx() - inset * 2).coerceAtLeast(1)
        val sizePx = minOf(
                (listRowArtworkSize(listRowSize.contentHeight + 24.dp).value * density).roundToInt(),
                available)
        icon.layoutParams = icon.layoutParams?.apply {
            width = sizePx
            height = sizePx
        }
    }

    /** Re-applies the pill height to the Up Next row. The inflated extra rows pick it up as they
     *  are created in [renderQuickPanelExtraActions]. */
    private fun applyListRowHeight() {
        binding.quickActionUpNext.layoutParams =
                binding.quickActionUpNext.layoutParams?.apply { height = ViewGroup.LayoutParams.WRAP_CONTENT }
        binding.quickActionUpNext.minimumHeight = listRowHeightPx()
    }

    /** Fills [view] with [artwork] under the cover scrim, honouring the active cover variation
     *  (blur/tonal/square). Keeps the quick panel's pills identical to the queue's rows, which
     *  render the same variations through QueueScreen. */
    private fun applyCoverPill(view: View, artwork: Bitmap) {
        val style = coverPillStyle
        val corner = if (style == QueueStyle.COVER_SQUARE) {
            10f * resources.displayMetrics.density
        } else {
            quickPanelRowCornerPx()
        }
        val scrimTint = if (style == QueueStyle.COVER_TONAL) {
            resolvedQuickPanelAccent()
        } else {
            Color.BLACK
        }
        val blur = style == QueueStyle.COVER_BLUR
        val ready = if (blur) cachedBlurredCover(artwork) else artwork
        if (ready != null) {
            view.background = CoverPillDrawable(ready, corner, scrimTint = scrimTint, softScrim = blur)
            return
        }
        // Like Queue, keep a plain pill while the blur is pending to avoid flashing sharp art.
        val initial = capsule(quickPanelSurface(), radiusPx = corner)
        view.background = initial
        lifecycleScope.launch {
            val blurred = blurredCover(artwork)
            // The next song or a new panel style may have replaced this row meanwhile.
            if (view.background === initial) {
                view.background = CoverPillDrawable(blurred, corner, scrimTint = scrimTint,
                        softScrim = true)
            }
        }
    }

    /** Corner radius the quick-panel pills are drawn with, in px - shared by the flat backgrounds
     *  and the cover-filled ones so both round identically. */
    private fun quickPanelRowCornerPx(): Float = when (quickPanelStyle) {
        "terminal" -> 0f
        // Slab's identity is a tight, flat rectangle rather than the soft list-item corner.
        "slab" -> SLAB_CORNER_DP * resources.displayMetrics.density
        "rail" -> 6f * resources.displayMetrics.density
        "chrome" -> 12f * resources.displayMetrics.density
        "sunset" -> 20f * resources.displayMetrics.density
        "holo" -> 26f * resources.displayMetrics.density
        "bubble" -> 28f * resources.displayMetrics.density
        "soft" -> 30f * resources.displayMetrics.density
        else -> QUICK_PANEL_ROW_CORNER_DP * resources.displayMetrics.density
    }

    private fun quickPanelSkinColors() = PanelColors(
            resolvedQuickPanelAccent(),
            resolvedQuickPanelSecondaryAccent(),
            resolvedQuickPanelTertiaryAccent())

    /** A layout's own panel surface, when the chosen style is one. */
    private fun skinRow(skin: PanelSkin): android.graphics.drawable.Drawable =
            PanelSkinDrawable.row(skin, quickPanelSkinColors(), resources.displayMetrics.density)

    private fun quickPanelRowBackground(): android.graphics.drawable.Drawable {
        PanelSkins.of(quickPanelStyle)?.let { return skinRow(it) }
        val d = resources.displayMetrics.density
        val hairline = (1.25f * d).roundToInt().coerceAtLeast(1)
        val r = quickPanelRowCornerPx()
        return when (quickPanelStyle) {
            "glass_white" -> capsule(0xB3FFFFFF.toInt(), radiusPx = r)
            "glass_tonal" -> capsule(
                    ColorUtils.setAlphaComponent(expressiveSurface(resolvedQuickPanelAccent()), 0xB3),
                    radiusPx = r)
            "minimal" -> capsule(Color.TRANSPARENT, hairline, onPanel(0x66FFFFFF), radiusPx = r)
            "material" -> capsule(quickPanelSurface(), radiusPx = r)
            "tonal" -> capsule(expressiveSurface(resolvedQuickPanelAccent()), radiusPx = r)
            "neon" -> capsule(Color.TRANSPARENT, (2f * d).toInt(),
                    onPanel(resolvedQuickPanelAccent()), radiusPx = r)
            "light" -> capsule(lightPanelSurface(), radiusPx = r)
            "gradient" -> gradientCapsule(tonalSurface(resolvedQuickPanelAccent(), 0.34f), tonalSurface(resolvedQuickPanelSecondaryAccent(), 0.16f), radiusPx = r)
            "mono" -> capsule(MONO_PANEL_SURFACE, radiusPx = r)
            "outline" -> capsule(Color.TRANSPARENT, hairline, onPanel(Color.WHITE), radiusPx = r)
            "outline_glass_white" -> capsule(0x80FFFFFF.toInt(), hairline, Color.WHITE, radiusPx = r)
            "duotone" -> capsule(tonalSurface(resolvedQuickPanelSecondaryAccent()), radiusPx = r)
            "contrast" -> capsule(Color.BLACK, (2f * d).toInt(), Color.WHITE, radiusPx = r)
            "prism" -> prismCapsule(radiusPx = r)
            "terminal" -> capsule(Color.TRANSPARENT, hairline, onPanel(TERMINAL_GREEN), radiusPx = 0f)
            "frost" -> capsule(onPanel(0x33FFFFFF), radiusPx = r)
            // The reduced styles keep a faint surface on the full-width rows even where the round
            // slots have none: a row is a list item, and with zero chrome its tap area would be
            // completely invisible against the backdrop.
            "ghost" -> capsule(onPanel(0x0DFFFFFF), radiusPx = r)
            "mist" -> capsule(onPanel(0x14FFFFFF), radiusPx = r)
            "slab" -> capsule(quickPanelSurface(), radiusPx = r)
            "ink" -> capsule(onPanel(0x0DFFFFFF), hairline,
                    ColorUtils.setAlphaComponent(
                            onPanel(liftedAccent(resolvedQuickPanelAccent())), 0xB3),
                    radiusPx = r)
            "dot" -> capsule(onPanel(0x0DFFFFFF), radiusPx = r)
            "soft" -> capsule(expressiveSurface(resolvedQuickPanelAccent()), radiusPx = r)
            "chrome" -> chromeCapsule(radiusPx = r)
            "holo" -> holoCapsule(radiusPx = r)
            "bubble" -> bubbleCapsule(
                    expressiveSurface(resolvedQuickPanelSecondaryAccent()), radiusPx = r)
            "rail" -> capsule(
                    tonalSurface(resolvedQuickPanelAccent(), .18f),
                    (2f * d).roundToInt(),
                    liftedAccent(resolvedQuickPanelAccent()),
                    radiusPx = r)
            "sunset" -> sunsetCapsule(radiusPx = r)
            "outline_album" -> capsule(Color.TRANSPARENT, (2f * d).roundToInt(),
                    onPanel(liftedAccent(resolvedQuickPanelAccent())), radiusPx = r)
            "glass_dark" -> capsule(0x9905090F.toInt(), hairline, 0x70FFFFFF, radiusPx = r)
            else -> capsule(quickPanelSurface(), radiusPx = r)
        }
    }

    /**
     * Background for the awake Up Next pill, honouring its own [upNextPillStyle] independent of the
     * quick-panel style. "follow" keeps the historical behaviour (the pill follows the panel), so
     * existing installs are unchanged. Paired with [upNextPillTint] for legible text/icon colour.
     *
     * "white_blur" is a *frosted* white rather than a real per-pill GPU blur: the panel already
     * sits over its own (optionally blurred) overlay backdrop, so a translucent white capsule on
     * top reads as frosted glass without the cost of blurring a bitmap for this one row.
     */
    private fun upNextPillBackground(): android.graphics.drawable.Drawable {
        if (upNextPillStyle == "follow") return quickPanelRowBackground()
        PanelSkins.of(upNextPillStyle)?.let { return skinRow(it) }
        val r = quickPanelRowCornerPx()
        val d = resources.displayMetrics.density
        if (upNextPillStyle == "outline_album") {
            return capsule(Color.TRANSPARENT, (1.5f * d).roundToInt(),
                    onPanel(resolvedQuickPanelAccent()), radiusPx = r)
        }
        if (upNextPillStyle == "neon_outline") {
            return capsule(ColorUtils.setAlphaComponent(Color.BLACK, 0x66),
                    (2.5f * d).roundToInt(), liftedAccent(resolvedQuickPanelAccent()), radiusPx = r)
        }
        if (upNextPillStyle == "gradient_album") {
            return gradientCapsule(resolvedQuickPanelAccent(), resolvedQuickPanelSecondaryAccent(),
                    radiusPx = r)
        }
        return capsule(upNextPillFillColor(), radiusPx = r)
    }

    /** The Up Next pill's fill colour for a colour-based style (everything except "follow", which
     *  uses the quick-panel row background). Shared by the quick-panel pill and the awake player
     *  pill so both look identical for a given style. */
    private fun upNextPillFillColor(): Int {
        val accent = resolvedQuickPanelAccent()
        PanelSkins.of(upNextPillStyle)?.let { return it.fill(quickPanelSkinColors()) }
        return when (upNextPillStyle) {
            "accent" -> accent
            "translucent" -> 0x40FFFFFF
            "white" -> 0xF2FFFFFF.toInt()
            "white_blur" -> 0x73FFFFFF
            "black" -> 0xCC000000.toInt()
            "dynamic" -> tonalSurface(accent, lightness = 0.24f)
            "secondary" -> resolvedQuickPanelSecondaryAccent()
            "tertiary" -> resolvedQuickPanelTertiaryAccent()
            "glass_album" -> ColorUtils.setAlphaComponent(tonalSurface(accent, .42f), 0x73)
            "outline_album" -> Color.TRANSPARENT
            "neon_outline" -> ColorUtils.setAlphaComponent(Color.BLACK, 0x66)
            "gradient_album" -> accent
            "transparent" -> Color.TRANSPARENT
            // "follow": the awake pill has no quick-panel context, so it uses the tonal accent.
            else -> ColorUtils.setAlphaComponent(accent, 0x38)
        }
    }

    /** Text/icon colour for the Up Next pill, contrasting with [upNextPillBackground] - and, for
     *  the translucent and outline styles, with the backdrop showing through it. Delegates to the
     *  quick-panel tint in "follow" mode. */
    /** The layout panel look the awake pill takes: its own style, or the panel's it follows. */
    private fun awakeUpNextPillSkin(): PanelSkin? = PanelSkins.of(
            if (upNextPillStyle == "follow") quickPanelStyle else upNextPillStyle)

    private fun upNextPillTint(): Int {
        val designed = designedUpNextPillTint()
        if (upNextPillStyle == "follow" || upNextPillStyle == "gradient_album") return designed
        return QuickPanelInk.label(designed, upNextPillFillColor(), quickPanelBackdropColor())
    }

    private fun designedUpNextPillTint(): Int = PanelSkins.of(upNextPillStyle)
            ?.ink(quickPanelSkinColors()) ?: when (upNextPillStyle) {
        "follow" -> quickPanelInactiveTint()
        "white", "white_blur" -> LIGHT_PANEL_ON
        "translucent", "transparent", "outline_album", "glass_album", "neon_outline" -> Color.WHITE
        "accent" -> contrastingIconColor(resolvedQuickPanelAccent())
        "gradient_album" -> contrastingIconColor(resolvedQuickPanelAccent())
        "secondary" -> contrastingIconColor(resolvedQuickPanelSecondaryAccent())
        "tertiary" -> contrastingIconColor(resolvedQuickPanelTertiaryAccent())
        "black" -> Color.WHITE
        "dynamic" -> contrastingIconColor(tonalSurface(resolvedQuickPanelAccent(), lightness = 0.24f))
        else -> quickPanelInactiveTint()
    }

    /** The awake player pill's text colour, resolved from the same style as the quick-panel pill.
     *  "follow" uses white here (the pill sits over the player art, not the panel backdrop). */
    private fun awakeUpNextPillTint(): Int {
        awakeUpNextPillSkin()?.let { return it.ink(quickPanelSkinColors()) }
        val designed = if (upNextPillStyle == "follow") Color.WHITE else designedUpNextPillTint()
        // This pill sits over the player's own backdrop, not the quick panel's, so it is measured
        // there - its fill over the band at the foot of the screen where it rests.
        val band = sampleBackdropBand(0.25f, 0.75f, 0.80f, 0.92f) ?: return designed
        return Legibility.overFill(designed, upNextPillFillColor(), band, Legibility.GLYPH)
    }

    /** Representative colour of the surface the quick panel's free-floating title/artist text sits
     *  on - the full-screen overlay backdrop, NOT the button capsules. Mirrors the drawables built
     *  in [applyOverlayBackdrop] (for gradients, the accent-toned stop, which is what sits behind
     *  the centered text). Used for contrast decisions so the metadata text auto-flips light/dark
     *  with the backdrop instead of following the capsule chrome tint.
     *
     *  Once the panel is up this is what its ground really came out as: a clear background has no
     *  tone of its own, and over a pale cover it was taken for black. */
    private fun quickPanelBackdropColor(): Int = panelGround?.centre
            ?.takeIf { activeOverlayKind == OverlayKind.QUICK_ACTIONS } ?: QuickPanelInk.backdropCentreTone(
            OverlayBackdropResolver.resolveSurface(
                    quickPanelBackdropStyle, overlayBackdropStyle, quickPanelStyle),
            resolvedQuickPanelAccent(),
            resolvedQuickPanelSecondaryAccent(),
            resolvedQuickPanelTertiaryAccent())

    /**
     * The fill a quick-panel row or inactive slot puts behind its glyph and label, per
     * [quickPanelStyle], or null for the gradient styles (their stops are all dark by design and
     * their ink is fixed white). Mirrors the colours [quickPanelRowBackground] paints; translucent
     * ones are composited over the backdrop by [QuickPanelInk.legible].
     */
    private fun quickPanelRowFill(): Int? {
        PanelSkins.of(quickPanelStyle)?.let { return it.fill(quickPanelSkinColors()) }
        val accent = resolvedQuickPanelAccent()
        return when (quickPanelStyle) {
            "glass_white" -> 0xB3FFFFFF.toInt()
            "glass_tonal" -> ColorUtils.setAlphaComponent(expressiveSurface(accent), 0xB3)
            "minimal", "neon", "outline", "terminal", "outline_album" -> Color.TRANSPARENT
            "material" -> quickPanelSurface()
            "tonal", "soft" -> expressiveSurface(accent)
            "light" -> lightPanelSurface()
            "mono" -> MONO_PANEL_SURFACE
            "outline_glass_white" -> 0x80FFFFFF.toInt()
            "duotone" -> tonalSurface(resolvedQuickPanelSecondaryAccent())
            "contrast" -> Color.BLACK
            "frost" -> onPanel(0x33FFFFFF)
            "ghost", "ink", "dot" -> onPanel(0x0DFFFFFF)
            "mist" -> onPanel(0x14FFFFFF)
            "slab" -> quickPanelSurface()
            "bubble" -> expressiveSurface(resolvedQuickPanelSecondaryAccent())
            "rail" -> tonalSurface(accent, .18f)
            "glass_dark" -> 0x9905090F.toInt()
            "gradient", "prism", "chrome", "holo", "sunset" -> null
            else -> quickPanelSurface()
        }
    }

    /**
     * Icon/text colour for the inactive quick-panel chrome: the style's own ink, kept legible on
     * the row it actually sits on - its fill over the backdrop ([QuickPanelInk.label]). Every
     * style keeps its look where its ink reads; a white glyph on a near-clear capsule over a light
     * backdrop (Spotlight, Horizon, a pale cover's Gradient) is darkened until it does.
     */
    private fun quickPanelInactiveTint(): Int {
        val designed = designedQuickPanelInactiveTint()
        val fill = quickPanelRowFill() ?: return designed
        return QuickPanelInk.label(designed, fill, quickPanelBackdropColor())
    }

    private fun designedQuickPanelInactiveTint(): Int = PanelSkins.of(quickPanelStyle)
            ?.ink(quickPanelSkinColors()) ?: when (quickPanelStyle) {
        "light", "glass_white", "outline_glass_white" -> LIGHT_PANEL_ON
        "neon" -> resolvedQuickPanelAccent()
        "terminal" -> TERMINAL_GREEN
        // The tonal chrome now uses the Expressive face's light container, so its glyphs must be
        // dark to stay legible (matching the face's dark-on-light transport icons).
        "tonal", "glass_tonal" -> contrastingIconColor(
                expressiveSurface(resolvedQuickPanelAccent()))
        "soft" -> contrastingIconColor(expressiveSurface(resolvedQuickPanelAccent()))
        "bubble" -> contrastingIconColor(
                expressiveSurface(resolvedQuickPanelSecondaryAccent()))
        "rail" -> liftedAccent(resolvedQuickPanelAccent())
        "outline_album" -> liftedAccent(resolvedQuickPanelAccent())
        else -> Color.WHITE
    }

    /** The glyph colour on a button that is on. */
    private fun activeQuickTint(): Int = PanelSkins.of(quickPanelStyle)?.onInk(quickPanelSkinColors())
            ?: if (quickPanelStyle in setOf("prism", "chrome", "holo", "sunset")) Color.WHITE
            else contrastingIconColor(activeQuickFillColor())

    /** Fill colour of an *active* quick-panel button, per [quickPanelStyle]: the opposite of the
     *  ones at rest, dark in a light style and the album accent in a dark one. The monochrome styles
     *  keep their own palette so the accent never leaks in. */
    private fun activeQuickFillColor(): Int = PanelSkins.of(quickPanelStyle)
            ?.onFill(quickPanelSkinColors()) ?: when (quickPanelStyle) {
        "contrast" -> Color.WHITE
        "terminal" -> onPanel(TERMINAL_GREEN)
        "mono" -> MONO_PANEL_ACTIVE
        else -> quickPanelRowFill()?.let {
            RowSurface.active(resolvedQuickPanelAccent(), it, panelReadingBand)
        } ?: resolvedQuickPanelAccent()
    }

    private fun activeQuickButtonBackground(): android.graphics.drawable.Drawable =
            PanelSkins.of(quickPanelStyle)?.let {
                PanelSkinDrawable.button(it, true, quickPanelSkinColors(), resources.displayMetrics.density)
            } ?: when (quickPanelStyle) {
                "prism" -> prismCapsule(active = true)
                "chrome" -> chromeCapsule(active = true)
                "holo" -> holoCapsule(active = true)
                "sunset" -> sunsetCapsule(active = true)
                "bubble" -> bubbleCapsule(activeQuickFillColor())
                else -> {
                // The reduced styles are chromeless only while inactive - an active slot always
                // gets a real accent fill, which is what makes the state readable at a glance.
                capsule(activeQuickFillColor(), radiusPx = when (quickPanelStyle) {
                    "terminal" -> 0f
                    "slab" -> SLAB_CORNER_DP * resources.displayMetrics.density
                    "rail" -> 6f * resources.displayMetrics.density
                    else -> 999f
                })
            }
            }

    /** White icons can disappear against a light album-art accent color, so the icon itself
     *  flips to black/white depending on how light or dark [backgroundColor] is. */
    private fun contrastingIconColor(backgroundColor: Int): Int =
            PanelReadout.contrastingIconColor(backgroundColor)

    /** [tintable] must be false for a real, already-colored icon (a rasterized notification
     *  bitmap or a user-picked custom action icon) - forcing a flat colour filter over one
     *  discards all of its original detail and reads as a garbled/blank glyph. The active/inactive
     *  capsule background still applies either way; only the icon's own colour is affected.
     *  [ink] is the colour picked for the icon on the phone. */
    private fun setQuickActionButtonActive(
            view: ImageView, active: Boolean, tintable: Boolean = true, ink: IconInk? = null
    ) {
        if (active) {
            view.background = activeQuickButtonBackground()
            if (tintable) {
                view.setColorFilter(ink.over(activeQuickTint(), activeQuickFillColor()))
            } else {
                view.clearColorFilter()
            }
        } else {
            view.background = inactiveQuickButtonBackground()
            if (tintable) {
                val skin = PanelSkins.of(quickPanelStyle)
                view.setColorFilter(if (skin != null) ink.over(skin.buttonInk(quickPanelSkinColors()))
                        else ink.over(quickPanelInactiveTint(), quickPanelIconGround()))
            } else {
                view.clearColorFilter()
            }
        }
    }

    /** The colour picked for the action on a slot. The player's own actions and the ones that stand
     *  in for an empty slot have none. */
    private fun quickSlotInk(index: Int): IconInk? =
            quickPanelSlots.getOrNull(index)?.iconInk?.takeIf { quickSlotModes[index] != QuickSlotMode.SESSION }

    /** What an icon on a row or on a slot at rest lies on, or null where that is no single colour. */
    private fun quickPanelIconGround(): Int? =
            quickPanelRowFill()?.let { Legibility.composite(it, quickPanelBackdropColor()) }

    /** Reflects confirmed shuffle/repeat/like state (from the phone) on the panel buttons that
     *  currently host those toggles - wherever the user placed them. Shuffle/repeat are
     *  reliable (real MediaSession state); "liked" is a best-effort guess since there's no
     *  generic cross-app API for it - see LikeAction.isCurrentlyLiked(). Custom-action slots
     *  have no state and stay in the inactive glass look. */
    private fun updateQuickActionButtonStates() {
        for ((index, panelButton) in quickPanelViews.withIndex()) {
            val tintable = !quickSlotUsesRealIcon[index]
            val ink = quickSlotInk(index)
            when (quickSlotModes[index]) {
                QuickSlotMode.LIKE -> {
                    panelButton.setImageDrawable(like.drawable(this))
                    setQuickActionButtonActive(panelButton, like.state == LikeState.LIKED, ink = ink)
                    setLikeSemantics(panelButton)
                }
                QuickSlotMode.SHUFFLE -> {
                    setQuickActionButtonActive(panelButton, shuffleEnabled, ink = ink)
                    setToggleSemantics(panelButton, shuffleEnabled)
                }
                QuickSlotMode.REPEAT -> {
                    panelButton.setImageResource(
                            if (repeatMode == 2) {
                                com.svartifoss.snfell.common.R.drawable.action_repeat_one
                            } else {
                                com.svartifoss.snfell.common.R.drawable.action_repeat
                            }
                    )
                    panelButton.contentDescription = getString(
                            if (repeatMode == 2) R.string.quick_action_repeat_one
                            else R.string.quick_action_repeat
                    )
                    setQuickActionButtonActive(panelButton, repeatMode != 0, ink = ink)
                    panelButton.isSelected = repeatMode != 0
                    ViewCompat.setStateDescription(
                            panelButton,
                            getString(
                                    when (repeatMode) {
                                        1 -> R.string.quick_action_repeat_all
                                        2 -> R.string.quick_action_repeat_one
                                        else -> R.string.state_off
                                    }
                            )
                    )
                }
                QuickSlotMode.CUSTOM -> {
                    setQuickActionButtonActive(panelButton, false, tintable, ink)
                    panelButton.isSelected = false
                    ViewCompat.setStateDescription(panelButton, null)
                }
                QuickSlotMode.SESSION -> {
                    val semantic = displayedSessionQuickActions.getOrNull(index)?.semantic
                    // Repeat is the one session slot whose glyph carries three states rather than
                    // two, so the fallback has to be swapped for the repeat-one variant. Only the
                    // fallback: while the player's own icon is on screen it already says which
                    // state it is in - that is what it is drawn per state for - and painting over
                    // it replaced the player's artwork on a panel that promises to mirror it.
                    if (semantic == "repeat" && !sessionSlotShowsAppIcon[index]) {
                        panelButton.setImageResource(
                                if (repeatMode == 2) {
                                    com.svartifoss.snfell.common.R.drawable.action_repeat_one
                                } else {
                                    com.svartifoss.snfell.common.R.drawable.action_repeat
                                }
                        )
                        panelButton.contentDescription = getString(
                                if (repeatMode == 2) R.string.quick_action_repeat_one
                                else R.string.quick_action_repeat
                        )
                    }
                    val active = when (semantic) {
                        "like" -> like.state == LikeState.LIKED
                        "shuffle" -> shuffleEnabled
                        "repeat" -> repeatMode != 0
                        else -> false
                    }
                    setQuickActionButtonActive(panelButton, active, tintable)
                    if (semantic == "like" || semantic == "shuffle" || semantic == "repeat") {
                        if (semantic == "repeat") {
                            panelButton.isSelected = active
                            ViewCompat.setStateDescription(
                                    panelButton,
                                    getString(
                                            when (repeatMode) {
                                                1 -> R.string.quick_action_repeat_all
                                                2 -> R.string.quick_action_repeat_one
                                                else -> R.string.state_off
                                            }
                                    )
                            )
                        } else if (semantic == "like") {
                            setLikeSemantics(panelButton)
                        } else {
                            setToggleSemantics(panelButton, active)
                        }
                    } else {
                        panelButton.isSelected = false
                        ViewCompat.setStateDescription(panelButton, null)
                    }
                }
                QuickSlotMode.HIDDEN -> {
                    panelButton.isSelected = false
                    ViewCompat.setStateDescription(panelButton, null)
                }
            }
        }
    }

    /** Says on or off only when the player does. */
    private fun setLikeSemantics(view: View) {
        if (like.state == LikeState.LIKED || like.state == LikeState.NOT_LIKED) {
            setToggleSemantics(view, like.state == LikeState.LIKED)
        } else {
            view.isSelected = false
            ViewCompat.setStateDescription(view, null)
        }
    }

    private fun setToggleSemantics(view: View, active: Boolean) {
        view.isSelected = active
        ViewCompat.setStateDescription(
                view,
                getString(if (active) R.string.state_on else R.string.state_off)
        )
    }

    private val quickActionPressFeedback = View.OnTouchListener { v, event ->
        val imageView = v as ImageView
        when (event.action) {
            // Glass answers by swelling a little, as the glass playback buttons do.
            MotionEvent.ACTION_DOWN -> if (imageView.background is GlassButtonDrawable) {
                swellGlass(imageView, GLASS_SWELL)
            } else if (screenButtonViews().any { it.second === imageView }) {
                showMiniButtonPressed(imageView)
            } else {
                // A panel button answers in its own style - the look it has when switched on, a
                // touch smaller - so a layout's skin or a capsule style keeps its shape and its
                // colours under the finger. It used to turn into an accent pill on every style.
                imageView.background = activeQuickButtonBackground()
                val quickIndex = quickPanelViews.indexOf(imageView)
                val tintable = quickIndex < 0 || !quickSlotUsesRealIcon[quickIndex]
                if (tintable) {
                    val ink = if (quickIndex < 0) null else quickSlotInk(quickIndex)
                    imageView.setColorFilter(ink.over(activeQuickTint(), activeQuickFillColor()))
                } else {
                    imageView.clearColorFilter()
                }
                imageView.animate().scaleX(PRESS_SCALE).scaleY(PRESS_SCALE).setDuration(PRESS_MS)
                        .setInterpolator(DecelerateInterpolator())
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (imageView.background !is GlassButtonDrawable) {
                    imageView.animate().scaleX(1f).scaleY(1f).setDuration(PRESS_MS)
                            .setInterpolator(DecelerateInterpolator())
                }
                when (imageView) {
                // Panel buttons restore per their current slot mode (state ring or inactive
                // glass) - which toggle lives where is user-configurable now.
                binding.quickActionLike, binding.quickActionShuffle, binding.quickActionRepeat ->
                    updateQuickActionButtonStates()
                // Mini buttons carry user-styled backgrounds (color/opacity) - restore those,
                // not the quick-action glass default.
                binding.screenButton1, binding.screenButton2, binding.screenButton3 -> {
                    imageView.clearColorFilter()
                    styleScreenButton(imageView)
                    if (imageView.background is GlassButtonDrawable) swellGlass(imageView, 1f)
                }
                else -> setQuickActionButtonActive(imageView, false)
                }
            }
        }
        false
    }

    /**
     * A mini button under the finger, in its own shape and style: a filled style darkens or
     * lightens a little, and a clear one gets a wash of its glyph's colour. It used to become an
     * accent pill whatever the shape and style were.
     */
    private fun showMiniButtonPressed(button: ImageView) {
        val density = resources.displayMetrics.density
        val surface = MiniButtonSurfaces.resolve(screenButtonsBgStyle, miniButtonPalette())
        val fill = surface.fillArgb
        val pressed = if (Color.alpha(fill) < 0x60) {
            ColorUtils.setAlphaComponent(surface.iconTintArgb ?: Color.WHITE, 0x5C)
        } else {
            ColorUtils.blendARGB(fill, contrastingIconColor(fill), .24f)
        }
        val heightPx = (button.layoutParams?.height ?: 0).takeIf { it > 0 }?.toFloat()
                ?: if (button.height > 0) button.height.toFloat()
                else (if (screenFace in composeFaces) 38f else 42f) * density
        val form = miniButtonForm(button, heightPx / density)
        button.background = if (form != null) {
            MiniButtonFormDrawable(form, density, pressed, surface.strokeArgb, surface.strokeWidthDp)
        } else GradientDrawable().apply {
            setColor(pressed)
            if (surface.strokeArgb != 0 && surface.strokeWidthDp > 0f) {
                setStroke((surface.strokeWidthDp * density).roundToInt(), surface.strokeArgb)
            }
            applyButtonShape(this, heightPx, density)
        }
    }

    private fun swellGlass(button: View, scale: Float) {
        button.animate().scaleX(scale).scaleY(scale).setDuration(GLASS_SWELL_MS)
                .setInterpolator(if (scale == 1f) OvershootInterpolator(3f) else DecelerateInterpolator())
    }

    /** Whether a queue (or its history fallback) has reached this screen at all - the one case the
     *  always-on display still asks the phone for one. */
    private var hasQueueSnapshot = false

    /** The queue-drawing face the queue was last requested for - see [applyScreenFaceNow]. */
    private var queueRequestedForFace: String? = null

    private fun updateUpNextPreview(data: CustomListWithBitmaps) {
        // Search results and streaming-shortcut lists reuse the same DataItem. They must not wipe a
        // still-valid queue preview while the phone is preparing a fresh PLAYLIST response.
        if (!CustomLists.isPlaybackQueue(data.listId)) {
            return
        }
        hasQueueSnapshot = true

        // History (the fallback shown when the playing app exposes no real queue) is backward
        // looking - there's no "next" track to preview in that case.
        var previousTrack = ""
        val nextItem = if (data.listId == CustomLists.PLAYLIST) {
            // The queue list is the full queue with activeEntryId marking the current track -
            // "Up Next" is the entry AFTER it. Taking items.first() showed whatever happened to
            // sit at the top of the queue (usually the current or even an older track). Without
            // an active id (some apps never set activeQueueItemId), fall back to the first entry.
            val items = data.items
            val activeIndexFromId = data.activeEntryId
                    ?.let { id -> items.indexOfFirst { item -> item.listItem.entryId == id } }
                    ?: -1
            // Several players omit activeQueueItemId even though their queue still starts with (or
            // contains) the current song. Match the visible title before falling back to item 0 so
            // the pill does not label the current track as "Up Next".
            val activeIndexFromTitle = items.indexOfFirst { item ->
                item.listItem.entryTitle.equals(faceState.value.title, ignoreCase = true)
            }
            // The controller often advances metadata before activeQueueItemId. Prefer the title
            // match so the cached preview can advance synchronously on a skip.
            val activeIndex = activeIndexFromTitle.takeIf { it >= 0 } ?: activeIndexFromId
            if (activeIndexFromTitle < 0 && viewModel.queueMissedTrackChange(data)) {
                // Held since before the screen went off, and the song is not in it: what follows
                // is unknown for the moment the new queue takes to arrive.
                null
            } else if (activeIndex >= 0) {
                previousTrack = items.getOrNull(activeIndex - 1)?.listItem?.entryTitle.orEmpty()
                items.getOrNull(activeIndex + 1)
            } else {
                items.firstOrNull()
            }
        } else {
            null
        }?.takeUnless { it.listItem.entryId == CustomLists.SPECIAL_ITEM_ERROR }

        val nextEntry = nextItem?.listItem
        val nextTrack = nextEntry?.entryTitle?.takeIf(String::isNotBlank)
        // The full queue, for faces that draw the queue itself. Built from the same list the pill
        // above reads so the two can never disagree about what is coming next. History is excluded:
        // it is backward-looking, and a carousel of already-played tracks would read as upcoming.
        val cards = if (data.listId == CustomLists.PLAYLIST) {
            data.items
                    .filter { it.listItem.entryId != CustomLists.SPECIAL_ITEM_ERROR }
                    .map { item ->
                        QueueCard(
                                entryId = item.listItem.entryId,
                                title = item.listItem.entryTitle,
                                artist = item.listItem.entrySubtitle.orEmpty(),
                                art = item.icon?.asImageBitmap())
                    }
        } else {
            emptyList()
        }
        updateFaceState { state ->
            state.copy(
                    upNextTitle = nextTrack.orEmpty(),
                    upNextArtist = nextEntry?.entrySubtitle?.takeIf(String::isNotBlank).orEmpty(),
                    upNextCover = nextItem?.icon,
                    previousTitle = previousTrack,
                    queueCards = cards
            )
        }

        // The panel's Up Next row only shows queue data while it is that row: the session layout
        // and its unavailable state repurpose it. The AOD state above still gets refreshed because
        // its Up Next pill is a separate, display-only surface.
        if (quickPanelLongMode != QuickLongMode.UP_NEXT) return

        val artwork = nextItem?.icon
        if (artwork != null && coverPillsActive) {
            // Cover style: the art fills the whole pill instead of sitting in the 30dp slot, and
            // the label goes white because the panel tint is chosen against the flat pill and can
            // disappear over artwork.
            applyCoverPill(binding.quickActionUpNext, artwork)
            binding.quickActionUpNextLabel.setTextColor(Color.WHITE)
            binding.quickActionUpNextTrack.setTextColor(
                    ColorUtils.setAlphaComponent(Color.WHITE, 0xB3))
            binding.quickActionUpNextArtwork.visibility = View.GONE
            binding.quickActionUpNextIcon.visibility = View.GONE
            // The art is the pill's background here, so the text wants its own keyline back - the
            // cover inset applyListRowArtworkSize leaves behind is for a cover in the row, and
            // switching styles would otherwise keep it until the panel was next rebuilt.
            applyUpNextTextPadding()
        } else {
            // No cover to show (this entry has none, or the style is off): stay on the themed
            // pill and its own tint. Forcing the static glass drawable here made a light
            // quick-panel style render dark-on-dark, since the tint is picked for the theme.
            binding.quickActionUpNext.background = upNextPillBackground()
            val upNextTint = upNextPillTint()
            binding.quickActionUpNextLabel.setTextColor(upNextTint)
            binding.quickActionUpNextTrack.setTextColor(
                    ColorUtils.setAlphaComponent(upNextTint, 0xB3))
            if (artwork != null) {
                binding.quickActionUpNextArtwork.setImageBitmap(artwork)
                binding.quickActionUpNextArtwork.visibility = View.VISIBLE
                binding.quickActionUpNextIcon.visibility = View.GONE
                // Same growth the inflated extra rows get in renderQuickPanelExtraActions: this
                // row is a sibling of theirs, so leaving it on the layout's fixed 30dp made the
                // one row showing the *actual* next track carry the smallest cover in the panel.
                applyListRowArtworkSize(
                        binding.quickActionUpNext, binding.quickActionUpNextArtwork)
            } else {
                clearQuickUpNextArtwork()
            }
        }

        binding.quickActionUpNextTrack.apply {
            if (nextTrack == null) {
                visibility = View.GONE
            } else {
                visibility = View.VISIBLE
                text = nextTrack
            }
        }
    }

    private fun showVolumeBar() {
        val continuingVolumeOverlay = overlayActive && activeOverlayKind == OverlayKind.VOLUME
        showOverlay(OverlayKind.VOLUME)

        binding.seekOverlayMeter.visibility = View.GONE

        if (!continuingVolumeOverlay || binding.volumeBar.visibility != View.VISIBLE) {
            val wasVisible = binding.volumeBar.visibility == View.VISIBLE
            binding.volumeBar.animate().cancel()
            if (!wasVisible) binding.volumeBar.alpha = 0f
            binding.volumeBar.visibility = View.VISIBLE
            binding.volumeBar.animate().alpha(1f).setDuration(OVERLAY_FADE_OUT_MS).start()
        }

        // The two rings share the same accent color and would otherwise both be visible at
        // once now that they're drawn on top of the blur overlay - only one should show at a time.
        if (!continuingVolumeOverlay) {
            binding.seekBar.animate().cancel()
            binding.seekBar.animate().alpha(0f).setDuration(OVERLAY_FADE_IN_MS).start()
        }

        binding.textSeekTime.visibility = View.GONE
        binding.textVolumePercent.visibility = View.VISIBLE
        // Once it is up, phoneVolumeListener writes each new level.
        if (!continuingVolumeOverlay) applyVolumeOverlayStyle()
        applyVolumePanelLayout()
        val volumeChromeTint = WindowColors.onGround(
                binding.volumeBar.barStyle.glyphInk, panelReadingBand)
        binding.volumeIconTop.setColorFilter(volumeChromeTint)
        binding.volumeIconBottom.setColorFilter(volumeChromeTint)
        binding.volumeIconTop.visibility = View.VISIBLE
        binding.volumeIconBottom.visibility = View.VISIBLE

        handler.removeMessages(MESSAGE_HIDE_VOLUME)
        handler.sendEmptyMessageDelayed(MESSAGE_HIDE_VOLUME, volumeBarTimeoutMs)
    }

    /**
     * Swaps the seek time for a cancel glyph while the drag sits in the ring's cancel zone.
     *
     * The readout is what has to give way: leaving it up would keep advertising a destination the
     * release is about to discard, which is the one thing the user needs to know is *not* going to
     * happen. Tinted from the progress palette rather than left white, so it reads as part of the
     * same surface as the ring that armed it.
     */
    /**
     * Says during an edge drag that sliding to the centre gives the seek up, which nothing on the
     * screen shows until the finger is already there. It stays until it was read once: a drag that
     * lasted [SEEK_HINT_READ_MS], or one that reached the centre.
     */
    private fun showSeekCancelHint() {
        val hint = binding.seekCancelHint
        if (seekCancelArmed || localUiPrefs().getBoolean(SEEK_HINT_SEEN, false)) {
            hint.visibility = View.GONE
            return
        }
        if (seekHintShownAt == 0L) seekHintShownAt = SystemClock.elapsedRealtime()
        // Clear of the time readout, which sits lower when the meter is along the top.
        val below = seekPanelLayout == "timeline_top" || seekPanelLayout == "segments_top"
        hint.translationY = (if (below) 62f else -62f) * resources.displayMetrics.density
        val ink = Legibility.inkOver(panelReadingBand)
        hint.setTextColor(ink)
        hint.setShadowLayer(4f, 0f, 0f, Legibility.ink(ink))
        hint.visibility = View.VISIBLE
    }

    private fun endSeekCancelHint() {
        val shownAt = seekHintShownAt
        if (shownAt != 0L && (seekCancelReached ||
                        SystemClock.elapsedRealtime() - shownAt >= SEEK_HINT_READ_MS)) {
            localUiPrefs().edit().putBoolean(SEEK_HINT_SEEN, true).apply()
        }
        seekHintShownAt = 0L
        seekCancelReached = false
        seekCancelArmed = false
        binding.seekCancelHint.visibility = View.GONE
    }

    private fun showSeekCancelAffordance(armed: Boolean) {
        seekCancelArmed = armed
        if (armed) {
            seekCancelReached = true
            binding.seekCancelHint.visibility = View.GONE
        }
        val icon = binding.seekCancelIcon
        icon.animate().cancel()
        if (armed) {
            icon.setColorFilter(WindowColors.onGround(
                    liftedAccent(resolvedProgressTertiaryAccent()), panelReadingBand))
            icon.alpha = 0f
            icon.scaleX = SEEK_CANCEL_ENTER_SCALE
            icon.scaleY = SEEK_CANCEL_ENTER_SCALE
            icon.visibility = View.VISIBLE
            icon.animate()
                    .alpha(1f).scaleX(1f).scaleY(1f)
                    .setDuration(SEEK_CANCEL_FADE_MS)
                    .start()
            binding.textSeekTime.animate().cancel()
            binding.textSeekTime.animate()
                    .alpha(0f)
                    .setDuration(SEEK_CANCEL_FADE_MS)
                    .start()
            return
        }
        icon.animate()
                .alpha(0f).scaleX(SEEK_CANCEL_ENTER_SCALE).scaleY(SEEK_CANCEL_ENTER_SCALE)
                .setDuration(SEEK_CANCEL_FADE_MS)
                .withEndAction { icon.visibility = View.GONE }
                .start()
        binding.textSeekTime.animate().cancel()
        binding.textSeekTime.animate()
                .alpha(1f)
                .setDuration(SEEK_CANCEL_FADE_MS)
                .start()
    }

    private fun showSeekOverlay(fraction: Float) {
        showOverlay(OverlayKind.SEEK)

        binding.volumeBar.visibility = View.GONE
        binding.volumeIconTop.visibility = View.GONE
        binding.volumeIconBottom.visibility = View.GONE
        binding.textVolumePercent.visibility = View.GONE
        binding.textSeekTime.visibility = View.VISIBLE
        applySeekOverlayStyle(fraction)
        applySeekPanelLayout(fraction)

        // Auto-hide the seek overlay just like the volume overlay does.
        handler.removeMessages(MESSAGE_HIDE_VOLUME)
        handler.sendEmptyMessageDelayed(MESSAGE_HIDE_VOLUME, volumeBarTimeoutMs)
    }

    /**
     * Styles the scrub-time readout per [MiscPreferences.WEAR_SEEK_STYLE]: "plain" is the
     * original bare centered time, "pill"/"expressive" wrap it in a capsule (see
     * [applyPillReadoutStyle]), "giant" blows it up for at-a-glance reading mid-drag, and "split"
     * stacks the target position over the track's total length (seek-only - there's no
     * equivalent second line for a plain volume percentage).
     */
    private fun applySeekOverlayStyle(fraction: Float) {
        val position = formatPlaybackTime((fraction * lastKnownDurationMs).toLong())
        val text = binding.textSeekTime

        // "split" and "stacked_pill" are the two that stack the target over the track's total
        // length; both are handled by the shared table, which owns the span styling now that the
        // dedicated progress screen renders the same readout.
        if (seekOverlayStyle == "split" || seekOverlayStyle == "stacked_pill") {
            val total = formatPlaybackTime(lastKnownDurationMs)
            applyPillReadoutStyle(
                    text,
                    seekOverlayStyle,
                    "$position\n$total",
                    resolvedProgressAccent())
            return
        }

        applyPillReadoutStyle(text, seekOverlayStyle, position, resolvedProgressAccent())
        // A layout's own seek panel keeps the time on its own plate.
        PanelSkins.of(seekOverlayStyle)?.let { skin ->
            PanelReadout.applySkinPlate(text, skin, PanelColors(resolvedProgressAccent(),
                    resolvedProgressSecondaryAccent(), resolvedProgressTertiaryAccent()),
                    (resources.displayMetrics.widthPixels * SEEK_PLATE_WIDTH).toInt())
        }
    }

    /** Same [MiscPreferences.WEAR_SEEK_STYLE] options, applied to the volume-percentage readout
     *  (there's no "split" equivalent for a single percentage, so it falls back to plain). */
    private fun applyVolumeOverlayStyle() {
        val percent = (binding.volumeBar.volume * 100).roundToInt()
        val percentText = getString(R.string.volume_percent_format, percent)
        applyPillReadoutStyle(
                binding.textVolumePercent, seekOverlayStyle, percentText, resolvedVolumeAccent())
        binding.volumeBar.skin?.let { skin ->
            PanelReadout.applySkinPlate(binding.textVolumePercent, skin, PanelColors(
                    resolvedVolumeAccent(), resolvedVolumeSecondaryAccent(), resolvedVolumeTertiaryAccent()))
        }
        // Why the phone may not be heard, said by the readout itself - a glyph in place of the
        // number, or under it - so it follows every readout style and layout with nothing to place.
        PanelReadout.applyAudioBlock(
                binding.textVolumePercent,
                PhoneAudioBlock.fromCode(viewModel.musicState.value?.data?.audioBlock ?: 0),
                percent)
    }

    /** Stands the glyphs and the percentage where the layout keeps them: [VolumePanelPlaces], which
     *  the volume screen draws from too. */
    private fun applyVolumePanelLayout() {
        val density = resources.displayMetrics.density
        val centeredMeter = screenFace in TransportRow.faces
        binding.volumeBar.centeredMeter = centeredMeter
        val layout = binding.volumeBar.barLayout.token
        val frame = binding.contentFrame
        val metrics = resources.displayMetrics
        val width = (frame.width.takeIf { it > 0 } ?: metrics.widthPixels) / density
        val height = (frame.height.takeIf { it > 0 } ?: metrics.heightPixels) / density

        fun View.standAt(place: PanelPlace) {
            translationX = place.x * density
            translationY = place.y * density
        }
        binding.volumeIconTop.standAt(VolumePanelPlaces.louder(layout, centeredMeter, width, height))
        binding.volumeIconBottom.standAt(VolumePanelPlaces.quieter(layout, centeredMeter, width, height))
        binding.textVolumePercent.standAt(VolumePanelPlaces.readout(layout, centeredMeter, width, height))
    }

    /** Re-says the phone's audio state while the volume readout is up: a Do Not Disturb or mute
     *  change arrives as a music state of its own, with no volume change to restyle the readout. */
    private fun refreshVolumeAudioBlock() {
        if (overlayActive && activeOverlayKind == OverlayKind.VOLUME) applyVolumeOverlayStyle()
    }

    /** Gives the ring back the look it has on the player, once the seek panel is gone. */
    private fun restoreEdgeRing() {
        layRingOnPlayer()
        binding.seekBar.edgeStrokeScale = 1f
        binding.seekBar.panelStyle = null
        binding.seekBar.panelSkin = null
    }

    private fun applySeekPanelLayout(fraction: Float) {
        val density = resources.displayMetrics.density
        // The edge family keeps the bezel ring and only varies its weight; everything else swaps
        // the ring out for the meter. Thickness is orthogonal to WEAR_PROGRESS_STYLE, so each
        // variant works with every ring appearance.
        val customMeter = seekPanelLayout !in SeekPanelPlaces.EDGE_LAYOUTS
        binding.seekBar.edgeStrokeScale = SeekPanelPlaces.edgeStroke(seekPanelLayout)
        binding.seekBar.panelStyle = RingStyle.WAVE.takeIf { seekPanelLayout == "edge_wave" }
        val skin = PanelSkins.of(seekOverlayStyle)
        binding.seekBar.panelSkin = skin.takeIf { SeekSkinMeter.drawsRing(seekPanelLayout) }
        binding.seekBar.animate().cancel()
        binding.seekBar.alpha = if (customMeter) 0f else 1f
        binding.textSeekTime.translationY = SeekPanelPlaces.readoutY(seekPanelLayout) * density
        binding.seekOverlayMeter.apply {
            progress = fraction
            setSong(classicTitleText, songArtist.orEmpty(), lastKnownDurationMs)
            accentColor = binding.seekBar.progressColor
            secondaryColor = resolvedProgressSecondaryAccent()
            tertiaryColor = resolvedProgressTertiaryAccent()
            this.skin = skin
            mode = OverlayProgressMeter.Mode.of(seekPanelLayout)
            playing = isMusicPlaying
            visibility = if (customMeter) View.VISIBLE else View.GONE
        }
    }

    /**
     * Shared "plain" / "pill" (glass capsule) / "giant" / expressive, Material and white
     * pill rendering for a centered overlay readout - used by both the
     * seek-time and volume-percentage text views so they always share one visual language.
     *
     * The table lives in [PanelReadout] so the dedicated volume and progress screens, which are
     * separate Activities, style their readout from the identical branch rather than a plainer
     * approximation of it.
     */
    private fun applyPillReadoutStyle(
            text: TextView,
            style: String,
            content: String,
            accentColor: Int
    ) {
        PanelReadout.apply(
                text, style, content, accentColor,
                secondaryColor = resolvedProgressSecondaryAccent(),
                themeAccentColor = defaultSeekBarColor,
                screenFace = screenFace,
                density = resources.displayMetrics.density,
                // This readout was the last piece of chrome still drawing in the platform default
                // while everything around it followed the chosen font.
                typeface = watchUiTypeface(this, preferences))
        PanelReadout.applyGround(text, style, panelReadingBand)
    }

    /** Light, saturated tint of the album accent - the "expressive" pill style's fill. Lightness
     *  is high enough that dark text stays legible regardless of the accent's own hue. */
    private fun expressivePillFillColor(accentColor: Int): Int =
            PanelReadout.expressivePillFillColor(accentColor)

    /**
     * The album accent raised to a lightness that stays readable when it is used as *text* or a
     * hairline rather than as a fill. Dark album art routinely yields an accent near-black, which
     * is invisible on the overlay backdrop; anything already light is passed through untouched.
     */
    private fun liftedAccent(color: Int): Int = PanelReadout.liftedAccent(color)

    /**
     * A rule drawn along the bottom edge of whatever it backs, used by the "underline" readout.
     * A [LayerDrawable] with a bottom-gravity fixed-height layer rather than an inset drawable,
     * because the inset would have to be computed from a view height that isn't known when the
     * background is assigned.
     */
    private fun underlineDrawable(color: Int, thicknessPx: Int): LayerDrawable =
            PanelReadout.underlineDrawable(color, thicknessPx)

    private val seekCommitRunnable = Runnable {
        // Clear the pending fraction *before* seeking: seekTo() posts the re-anchored position
        // synchronously, and the observer ignores position updates while a scrub is pending.
        val fraction = pendingSeekFraction
        pendingSeekFraction = null
        fraction?.let { viewModel.seekTo(it) }
    }

    /**
     * Rotary seeking fires many events per turn; update the ring instantly but only send the
     * actual seek to the phone once the crown settles, to avoid flooding the Data Layer.
     */
    private fun scheduleRotarySeekCommit(fraction: Float) {
        pendingSeekFraction = fraction
        handler.removeCallbacks(seekCommitRunnable)
        handler.postDelayed(seekCommitRunnable, ROTARY_SEEK_COMMIT_DELAY_MS)
    }

    /** A button that goes back or ahead while it is held: which way, from where and in which track. */
    private class HeldSeek(val direction: Int, val fromMs: Long, val track: String?) {
        val since = SystemClock.elapsedRealtime()
    }

    private var heldSeek: HeldSeek? = null

    /** Whether a finger or a side button is down. A screen reader's long press has neither, and
     *  nothing would ever tell it to stop. */
    private var buttonIsDown = false

    private val heldSeekTick = object : Runnable {
        override fun run() {
            val held = heldSeek ?: return
            val travelled = HoldSeek.travelledMs(
                    SystemClock.elapsedRealtime() - held.since, lastKnownDurationMs)
            val target = PlaybackPositionEstimate.relativeSeekTargetMs(
                    held.fromMs, held.direction * travelled, lastKnownDurationMs)
            val fraction = target.toFloat() / lastKnownDurationMs
            pendingSeekFraction = fraction
            binding.seekBar.progress = fraction
            showSeekOverlay(fraction)
            handler.postDelayed(this, HoldSeek.TICK_MS)
        }
    }

    private fun holdDirection(config: WatchActionConfigProvider?, press: ButtonInfo): Int {
        val action = config?.getAction(press) ?: return 0
        return HoldSeek.direction(
                action.key, action.jumpSeconds?.let { it * 1000L } ?: action.seekOffsetMs)
    }

    /**
     * What holding a button does: the action assigned to it, or else moving through the track for
     * as long as it is held, when a press on it goes back or ahead.
     */
    private fun hold(longPress: ButtonInfo): Boolean = runControl(longPress) ||
            startHeldSeek(holdDirection(viewModel.currentButtonConfig.value,
                    ButtonInfo(longPress.physicalButton, longPress.buttonCode, GESTURE_SINGLE_TAP)))

    /** The same for a drawn previous or next button, which changes track with nothing assigned. */
    private fun holdTrackButton(quadrant: Int, unassigned: String): Boolean {
        val press = ButtonInfo(false, quadrant, GESTURE_SINGLE_TAP)
        val assigned = viewModel.currentButtonConfig.value?.getAction(press) != null
        return hold(ButtonInfo(false, quadrant, GESTURE_LONG_TAP)) ||
                !assigned && startHeldSeek(HoldSeek.direction(unassigned, null))
    }

    private fun startHeldSeek(direction: Int): Boolean {
        if (direction == 0 || !buttonIsDown || inAmbient) return false
        if (!playbackSeekable || lastKnownDurationMs <= 0L) return false
        buzz()
        GestureTips.noteUsed(localUiPrefs(), GestureTip.HOLD_AN_EDGE)
        heldSeek = HeldSeek(direction, lastKnownPositionMs, viewModel.musicState.value?.data?.title)
        heldSeekTick.run()
        return true
    }

    /** The button was let go: the phone hears of the seek only now, as it does for the ring. */
    private fun endHeldSeek() {
        val held = heldSeek ?: return
        heldSeek = null
        handler.removeCallbacks(heldSeekTick)
        // The song can end while the button is held. The place reached was in that one.
        if (held.track != viewModel.musicState.value?.data?.title) pendingSeekFraction = null
        seekCommitRunnable.run()
        hideOverlay()
    }

    /** Keeps the touch that wakes a dimmed screen away from everything on it. */
    private val ambientTouch by lazy { AmbientTouch.forScreen(this) }

    /** When the always-on screen last ended, on the clock of [MotionEvent.getDownTime]. */
    private var leftAmbientAt = 0L

    /** [MiscPreferences.WEAR_AOD_TAP]: what that first tap does. */
    private var aodTap = AodTap.AUTOMATIC

    /** Where the face on the always-on screen drew its buttons. */
    private val ambientControls = AmbientControls()

    /** All the buttons the always-on screen had when it ended. */
    private var leftAmbientPlaces: List<AmbientPlace> = emptyList()

    /** What the finger that is on the always-on screen landed on. */
    private var ambientTarget: AmbientControl? = null

    /** Where this is in the window. The screen is moved a little now and then while it is dimmed, and
     *  the mini buttons are tilted and scaled, so it is not enough to know where it was laid out. */
    private fun View.boundsInWindow(): ComposeRect {
        val bounds = RectF(0f, 0f, width.toFloat(), height.toFloat())
        for (view in generateSequence(this) { it.parent as? View }) {
            view.matrix.mapRect(bounds)
            val container = view.parent as? View
            bounds.offset((view.left - (container?.scrollX ?: 0)).toFloat(),
                    (view.top - (container?.scrollY ?: 0)).toFloat())
        }
        return ComposeRect(bounds.left, bounds.top, bounds.right, bounds.bottom)
    }

    /** The buttons on the always-on screen, in the window. */
    private fun ambientPlaces(): List<AmbientPlace> {
        val drawn = binding.expressiveFace.takeIf { it.isShown }?.boundsInWindow()
                ?.let { ambientControls.places(it.left, it.top) }.orEmpty()
        return drawn + screenButtonViews().filter { (_, view) -> view.isShown }
                .map { (slot, view) -> AmbientPlace(AmbientControl.Mini(slot), view.boundsInWindow()) }
    }

    /** True when [event] belongs to the always-on screen and must go no further. */
    private fun takeAmbientTouch(event: MotionEvent): Boolean {
        val verdict = ambientTouch.onEvent(
                event.actionMasked, event.x, event.y, event.downTime, event.eventTime,
                inAmbient, leftAmbientAt)
        if (verdict == AmbientTouch.Verdict.PASS) return false
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            // What the superclass would have done with it: a finger on the glass shakes the wrist,
            // and the hand gestures have to know that it was one.
            onUserInteraction()
            // Now, because the always-on screen ends before the finger leaves, and its buttons with
            // it. It can even have ended before the finger was reported.
            ambientTarget = AmbientControls.at(
                    if (inAmbient) ambientPlaces() else leftAmbientPlaces, event.x, event.y,
                    TouchTargets.MIN_DP * resources.displayMetrics.density)
        }
        if (verdict == AmbientTouch.Verdict.TAP) tapAmbient(ambientTarget, event)
        return true
    }

    /** A tap on the always-on screen, with the button it landed on. */
    private fun tapAmbient(target: AmbientControl?, event: MotionEvent) {
        val does = aodTap.on(Build.VERSION.SDK_INT)
        if (does == AodTap.WAKE) return
        when (target) {
            AmbientControl.Previous -> expressiveFaceListener.onSkipPreviousTap()
            AmbientControl.Next -> expressiveFaceListener.onSkipNextTap()
            // The button of Glance and KitKat is always play. Around it the middle of their screen
            // does what the user chose, as the whole of it does on the others.
            AmbientControl.PlayPause ->
                if (screenFace in TransportRow.faces) expressiveFaceListener.onPlayButtonTap()
                else expressiveFaceListener.onPlayPauseTap()
            AmbientControl.UpNext -> expressiveFaceListener.onQueueTap()
            is AmbientControl.Mini -> expressiveFaceListener.onMiniButtonTap(target.slotCode)
            null -> if (does == AodTap.PLAYER) {
                val offCentre = hypot(
                        event.x - binding.root.width / 2f, event.y - binding.root.height / 2f)
                if (offCentre <= binding.centerTapZone.layoutParams.width / 2f) {
                    expressiveFaceListener.onPlayPauseTap()
                } else {
                    onSingleTap(binding.fourWayTouch.quadrantAt(event.x, event.y))
                }
            }
        }
    }

    /** Wherever the held button is drawn, pressing it and letting it go pass through here. */
    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (takeAmbientTouch(event)) return true
        buttonIsDown = true
        val handled = super.dispatchTouchEvent(event)
        // DOWN resets interception in the window, so claim the stream only after it has
        // reached the player. Keep the platform's own dismissal, animation and back handling.
        if (event.actionMasked == MotionEvent.ACTION_DOWN && !overlayActive &&
                Preferences.getBoolean(preferences, MiscPreferences.WEAR_EDGE_SWIPE_EXIT)) {
            binding.root.parent?.requestDisallowInterceptTouchEvent(
                    !PlayerExitEdge.contains(event.x, window.decorView.width))
        }
        if (event.actionMasked == MotionEvent.ACTION_UP ||
                event.actionMasked == MotionEvent.ACTION_CANCEL) {
            buttonIsDown = false
            endHeldSeek()
        }
        return handled
    }

    /**
     * Runs what [control] is assigned to and says so on the wrist. False when it has nothing.
     *
     * The vibration used to come first, for every press, so a swipe with nothing on it felt exactly
     * like one that had just done something. "None" counts as an assignment, a silent one: it is
     * how somebody asks for a control to do nothing at all.
     */
    private fun runControl(control: ButtonInfo, confirm: () -> Unit = ::buzz): Boolean {
        val key = viewModel.currentButtonConfig.value?.getAction(control)?.key ?: return false
        when {
            key.endsWith(".NullAction") -> return true
            key == StandardActions.ACTION_RESTART -> {
                restartTrack { viewModel.executeAction(control) }
                return true
            }
            key == StandardActions.ACTION_LIKE -> {
                // A small button shows its heart; an edge or a swipe is made without looking.
                val button = screenButtonViews().firstOrNull {
                    !control.physicalButton && it.first == control.buttonCode
                }?.second?.takeIf { it.isShown }
                likeTrack(seen = button != null, button = button, confirm = confirm)
                return true
            }
            key == StandardActions.ACTION_SKIP_TO_NEXT -> nudgeSkip(next = true)
            key == StandardActions.ACTION_SKIP_TO_PREV -> nudgeSkip(next = false)
        }
        confirm()
        return viewModel.executeAction(control)
    }

    /**
     * Goes back to the start of what is playing, with two short vibrations instead of one, so that
     * somebody who did not look can tell it from a skip. In an episode the first press asks.
     */
    private fun restartTrack(run: () -> Unit) {
        buzz()
        val state = viewModel.musicState.value?.data
        if (!restartGuard.allows(
                        long = (state?.trackBackSeconds ?: 0) > 0, lastKnownPositionMs, state?.title,
                        SystemClock.elapsedRealtime())) {
            showPlayerMessage(getString(R.string.restart_again), SecondPress.WINDOW_MS)
            return
        }
        handler.postDelayed(this::buzz, SECOND_BUZZ_MS)
        hidePlayerMessage()
        run()
    }

    /**
     * Likes the track, or takes the like back. False when the player offers no like at all.
     *
     * [seen] is a press on a heart that shows its state. Any other press is made without looking,
     * and there a second one would quietly undo the first, so taking a like back asks. [button] is
     * the control to answer on; without one the answer is a short message over the player.
     */
    private fun likeTrack(
            seen: Boolean = false,
            button: View? = null,
            confirm: () -> Unit = ::buzz
    ): Boolean {
        val state = viewModel.musicState.value?.data
        if (!like.possible) {
            buzzCannot()
            val app = state?.sourceAppName?.takeIf { it.isNotBlank() }
            showPlayerMessage(
                    if (app != null) getString(R.string.like_unavailable_app, app)
                    else getString(R.string.like_unavailable), REFUSAL_MESSAGE_MS.toLong())
            return false
        }
        confirm()
        val before = like.state
        if (before == LikeState.LIKED && !seen &&
                !unlikeGuard.confirms(state?.title, SystemClock.elapsedRealtime())) {
            showPlayerMessage(getString(R.string.like_again), SecondPress.WINDOW_MS)
            return true
        }
        viewModel.pressLike()
        if (button != null) {
            popButton(button)
            return true
        }
        handler.postDelayed(this::buzz, SECOND_BUZZ_MS)
        showPlayerMessage(getString(when (before) {
            LikeState.LIKED -> R.string.like_removed
            LikeState.NOT_LIKED -> R.string.like_done
            // The player keeps to itself what it did, so this says only what happened here.
            else -> R.string.like_sent
        }), LIKE_MESSAGE_MS)
        return true
    }

    private fun popButton(button: View) {
        if (!WatchMotion.decoration) return
        button.animate().cancel()
        val rest = button.scaleX
        button.scaleX = rest * .8f
        button.scaleY = rest * .8f
        button.animate().scaleX(rest).scaleY(rest).setDuration(260)
                .setInterpolator(OvershootInterpolator(3f)).start()
    }

    /** One long vibration, unlike any that says yes. */
    private fun buzzCannot() {
        if (Preferences.getBoolean(preferences, MiscPreferences.HAPTIC_FEEDBACK)) {
            VibratorCompat.vibrate(vibrator, CANNOT_BUZZ_MS)
        }
    }

    /** Runs an entry of the actions menu, from the menu or from the rows of the quick panel. */
    private fun runMenuEntry(index: Int) {
        when (viewModel.actionsMenuConfig.config.value?.getOrNull(index)?.key) {
            StandardActions.ACTION_LIKE -> likeTrack(seen = true)
            StandardActions.ACTION_RESTART -> restartTrack { viewModel.executeActionFromMenu(index) }
            else -> viewModel.executeActionFromMenu(index)
        }
    }

    /** The arrow of a skip answers the press before the next song has arrived. */
    private fun nudgeSkip(next: Boolean) {
        skipNudges++
        updateFaceState { it.copy(skipNudge = SkipNudge(next, skipNudges)) }
    }

    /** A single tap's vibration comes late, once it is known not to be the first of two. The one
     *  for two taps is as late, or it would feel like a single tap. */
    private fun buzzForDoubleTap() {
        handler.postDelayed(this::buzz, ViewConfiguration.getDoubleTapTimeout().toLong())
    }

    fun buzz() {
        if (!Preferences.getBoolean(preferences, MiscPreferences.HAPTIC_FEEDBACK)) {
            return
        }

        VibratorCompat.vibrate(vibrator, 50)
    }

    /** Ticks under the crown while it moves the volume. */
    private val volumeCrownFeedback by lazy { VolumeCrownFeedback(binding.root, preferences) }

    /**
     * The finger landed in the middle, on the face's own control or on center_tap_zone around it.
     *
     * The ring answers at once because the action cannot: a single tap only runs after the
     * double-tap timeout (~300ms), and play/pause felt dead for that beat.
     */
    private fun pressCenter() {
        if (!CenterTapFeedback.drawsRing(screenFace)) return
        val area = binding.composeTapPulse
        composeTapPulse.press(area.width / 2f, area.height / 2f, boosted = namesCenterTap())
    }

    /** A tap in the middle: the action the user assigned to it, or play and pause. */
    private fun tapCenter() {
        // Before the action runs, because that changes the state the icon is read from.
        centerTapIcon()?.let {
            val area = binding.composeTapPulse
            composeTapPulse.revealIconAt(area.width / 2f, area.height / 2f, it)
        }
        if (!runControl(ButtonInfo(false, CenterButton.TAP, GESTURE_SINGLE_TAP))) {
            buzz()
            viewModel.togglePlayPause()
        }
    }

    private fun centerTapAction() = viewModel.currentButtonConfig.value
            ?.getAction(ButtonInfo(false, CenterButton.TAP, GESTURE_SINGLE_TAP))

    /** Whether a tap in the middle is about to show the icon of what it does. */
    private fun namesCenterTap(): Boolean {
        val face = faceState.value
        return quadrantTapFlashEnabled && !ambientObserver.isAmbient && CenterTapFeedback.showsIcon(
                screenFace,
                centerTapAction()?.key,
                markShown = face.showControls && face.screenTheme.tokens.iconAlpha > 0f)
    }

    private fun centerTapIcon(): Drawable? {
        if (!namesCenterTap()) return null
        val action = centerTapAction()
        val mark = if (action?.overridesGlyph == true) null
                else CenterTapFeedback.mark(action?.key, isMusicPlaying)
        val icon = when (mark) {
            TransportMark.PLAY -> glyphDrawable(TransportMark.PLAY, faceState.value.playGlyph)
            TransportMark.PAUSE -> glyphDrawable(TransportMark.PAUSE, faceState.value.pauseGlyph)
            null -> action?.icon?.constantState?.newDrawable()
        }
        // A copy of its own: the ripple fades it, and something else may be drawing the original.
        return icon?.mutate()?.inked(action?.iconInk?.takeIf { mark != null || action.iconTintable })
    }

    /** This glyph in the colour picked for it, for the dark disc of the answer to a tap. */
    private fun Drawable.inked(ink: IconInk?): Drawable = apply {
        if (ink != null) colorFilter = PorterDuffColorFilter(ink.over(Color.WHITE), PorterDuff.Mode.SRC_IN)
    }

    private fun glyphDrawable(mark: TransportMark, glyph: TransportGlyph): Drawable? =
            AppCompatResources.getDrawable(this, TransportGlyphs.drawable(mark, glyph))

    // Up/down/left are configurable (same ButtonInfo/action pipeline as a quadrant tap - see
    // SwipeGesture), so any of them can be assigned any phone action. Only swipe-up falls back
    // to a hardcoded default (the actions menu) when nothing's configured, matching its
    // long-standing unconditional behavior; the other two simply do nothing until assigned.
    // Swipe-right has no case here at all - see SwipeGesture's kdoc for why.
    override fun onUpwardsSwipe() {
        if (!gesturesEnabledNow()) return
        Timber.d("UpwardsSwipe")
        if (!runControl(ButtonInfo(false, SwipeGesture.UP, GESTURE_SINGLE_TAP))) {
            buzz()
            startMenu(showCustomList = false)
        }
    }

    override fun onDownwardsSwipe() {
        if (!gesturesEnabledNow()) return
        runControl(ButtonInfo(false, SwipeGesture.DOWN, GESTURE_SINGLE_TAP))
    }

    override fun onSwipeLeft() {
        if (!gesturesEnabledNow()) return
        runControl(ButtonInfo(false, SwipeGesture.LEFT, GESTURE_SINGLE_TAP))
    }

    override fun onSingleTap(quadrant: Int) {
        if (!gesturesEnabledNow()) return
        runControl(ButtonInfo(false, quadrant, GESTURE_SINGLE_TAP)) {
            buzz()
            pulseQuadrantIcon(quadrant)
            revealQuadrantActionIcon(quadrant)
        }
    }

    override fun onDoubleTap(quadrant: Int) {
        if (!gesturesEnabledNow()) return
        runControl(ButtonInfo(false, quadrant, GESTURE_DOUBLE_TAP)) {
            buzzForDoubleTap()
            pulseQuadrantIcon(quadrant)
        }
    }

    override fun onLongTap(quadrant: Int) {
        if (!gesturesEnabledNow()) return
        if (hold(ButtonInfo(false, quadrant, GESTURE_LONG_TAP))) {
            pulseQuadrantIcon(quadrant)
        } else {
            onSingleTap(quadrant)
        }
    }

    /** Only Compose faces need the higher-z-order mirror pulse - Classic's own ripple (drawn by
     *  [binding.fourWayTouch] itself) is already visible since nothing opaque sits above it.
     *  Boosted when "Flash icon on tap" is on, because that pulse is about to carry the action's
     *  own glyph (see [revealQuadrantActionIcon]) and needs the room for it.
     */
    override fun onTouchDown(x: Float, y: Float) {
        if (screenFace in composeFaces) {
            composeTapPulse.press(x, y, boosted = quadrantTapFlashEnabled)
        }
    }

    override fun onTouchUp() {
        composeTapPulse.release()
    }

    /**
     * Show the tapped action's own icon inside the tap ripple.
     *
     * The ripple has always said "I felt that" without ever saying *what ran*, and the quadrant
     * hints that would have answered are exactly what a user turns off when they would rather see
     * the album cover than four glyphs on top of it. So the answer goes where the eye already is -
     * at the finger, inside the pulse - and is therefore independent of whether the hint is drawn.
     *
     * Fired from the tap rather than from touch-down on purpose: at touch-down the gesture has not
     * been classified yet, and a press that turns into a swipe would have announced an action that
     * never ran. Only the single tap; a double tap or a long press on the same quadrant runs a
     * different action, and reporting the single-tap one for either would be worse than silence.
     *
     * The hint view's own drawable is reused - it is already the single-tap action's icon, kept
     * current by `buttonConfigObserver` - but as a copy, because that view is still drawing the
     * original at its own size.
     */
    private fun revealQuadrantActionIcon(quadrant: Int) {
        if (!quadrantTapFlashEnabled || ambientObserver.isAmbient) return
        val source = quadrantHintViews().firstOrNull { it.first == quadrant }?.second?.drawable
                ?: return
        val zone = faceState.value.zoneIcons.getOrNull(quadrant)
        val glyph = source.constantState?.newDrawable()?.mutate()
                ?.inked(zone?.ink?.takeIf { zone.tinted }) ?: return
        if (screenFace in composeFaces) {
            composeTapPulse.revealIcon(glyph)
        } else {
            binding.fourWayTouch.revealTapIcon(glyph)
        }
    }

    /** Briefly scales the tapped quadrant's icon up and back, visually tying "I tapped here"
     *  to "that action ran" - the quadrant ripple alone doesn't point at the icon. */
    private fun pulseQuadrantIcon(quadrant: Int) {
        val icon = when (quadrant) {
            ScreenQuadrant.TOP -> binding.iconTop
            ScreenQuadrant.BOTTOM -> binding.iconBottom
            ScreenQuadrant.LEFT -> binding.iconLeft
            ScreenQuadrant.RIGHT -> binding.iconRight
            else -> return
        }

        // This bounce is only ever a *location* cue, so it needs a hint that is actually on screen.
        // Naming the action is revealQuadrantActionIcon's job and does not depend on one - which is
        // the point: it is what a user who hid the hints is left with.
        if (icon.visibility != View.VISIBLE || icon.alpha <= 0f) return

        // Timed to the quadrant ring pulse (~350ms total, decelerating) so ring + icon read as
        // one gesture; the old 110ms bounce was over before the eye caught it.
        icon.animate().cancel()
        icon.scaleX = 1f
        icon.scaleY = 1f
        icon.animate()
                .scaleX(1.25f)
                .scaleY(1.25f)
                .setDuration(150)
                .setInterpolator(DecelerateInterpolator())
                .withEndAction {
                    icon.animate().scaleX(1f).scaleY(1f)
                            .setDuration(250)
                            .setInterpolator(DecelerateInterpolator())
                            .start()
                }
                .start()
    }


    private class TimeoutsHandler(val activity: WeakReference<MainActivity>) :
            Handler(Looper.getMainLooper()) {
        override fun handleMessage(msg: Message) {
            when (msg.what) {
                MESSAGE_HIDE_VOLUME -> {
                    activity.get()?.hideOverlay()
                }
                MESSAGE_UPDATE_CLOCK -> {
                    removeMessages(MESSAGE_UPDATE_CLOCK)

                    val activity = activity.get() ?: return

                    activity.updateClock()

                    // Through the face scope, not the raw global: "always show time" is a per-face
                    // setting, and reading it globally here meant the clock could be visible on
                    // this face (scoped on) while the ticker stopped after a minute because the
                    // legacy global said off - a clock frozen at the time it appeared.
                    if (!activity.ambientObserver.isAmbient &&
                            (activity.isQuickActionsPanelShowing() ||
                                    activity.alwaysDisplayClock)
                    ) {
                        // To the next turn of the minute rather than a minute from now: a fixed
                        // 60 s from whenever the clock was first drawn kept it up to 59 s behind.
                        sendEmptyMessageDelayed(MESSAGE_UPDATE_CLOCK, activity.millisUntilNextMinute())
                    }
                }
                MESSAGE_DISMISS_NOTIFICATION -> {
                    activity.get()?.hideNotification()
                }
                else -> super.handleMessage(msg)
            }

        }
    }

    override fun getPhoneAppPresenceCapability(): String = CommPaths.PHONE_APP_CAPABILITY
}
