package com.svartifoss.snfell.view.watchface

import com.svartifoss.snfell.common.ChatThread
import com.svartifoss.snfell.common.CoverFrame
import com.svartifoss.snfell.common.CoverCut
import com.svartifoss.snfell.common.CoverPixels
import com.svartifoss.snfell.common.CoverTreatment
import com.svartifoss.snfell.common.MoonPhase
import com.svartifoss.snfell.common.MoonShadow
import com.svartifoss.snfell.common.panel.PanelColors
import com.svartifoss.snfell.common.panel.PanelSkin
import com.svartifoss.snfell.common.panel.PanelSkins
import com.svartifoss.snfell.common.meter.SongSeekMeter
import com.svartifoss.snfell.common.panel.SeekSkinMeter
import com.svartifoss.snfell.common.panel.SkinPen
import com.svartifoss.snfell.common.scene.SceneTypes
import com.svartifoss.snfell.common.scene.SceneType
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrixColorFilter
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuffXfermode
import android.util.SizeF
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import android.os.SystemClock
import android.text.TextPaint
import android.text.TextUtils
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import androidx.preference.PreferenceManager
import com.svartifoss.snfell.R
import com.svartifoss.snfell.music.WatchCoverPicture
import com.svartifoss.snfell.view.animationsEnabled
import com.svartifoss.snfell.view.settings.WatchFontCatalog
import com.svartifoss.snfell.view.settings.UserFontStore
import com.svartifoss.snfell.view.watchface.sample.SampleCovers
import com.svartifoss.snfell.view.watchface.sample.SampleSong
import com.svartifoss.snfell.view.watchface.sample.SampleSongChoice
import com.svartifoss.snfell.view.watchface.theme.WatchThemeProfile
import com.svartifoss.snfell.view.watchface.theme.WatchThemeValue
import com.svartifoss.snfell.common.CenterTapFeedback
import com.svartifoss.snfell.common.CenterTouchSize
import com.svartifoss.snfell.common.TransportColors
import com.svartifoss.snfell.common.TransportRow
import com.svartifoss.snfell.common.TitleBand
import com.svartifoss.snfell.common.MarqueeMotion
import com.svartifoss.snfell.common.MetadataColumn
import com.svartifoss.snfell.common.ActionsMode
import com.svartifoss.snfell.common.AlbumFillSlot
import com.svartifoss.snfell.common.ActivityVisibility
import com.svartifoss.snfell.common.AmbientGeometry
import com.svartifoss.snfell.common.AmbientRoom
import com.svartifoss.snfell.common.AodArtTreatment
import com.svartifoss.snfell.common.AodClockArc
import com.svartifoss.snfell.common.AodClockNotes
import com.svartifoss.snfell.common.AodTransportRow
import com.svartifoss.snfell.common.AodStandaloneStyles
import com.svartifoss.snfell.common.AppearanceContext
import com.svartifoss.snfell.common.BitmapBlur
import com.svartifoss.snfell.common.ExpressiveWindows
import com.svartifoss.snfell.common.FaceElements
import com.svartifoss.snfell.common.FaceGeometry
import com.svartifoss.snfell.common.FaceScopedPreferences
import com.svartifoss.snfell.common.FixedInk
import com.svartifoss.snfell.common.FrostedEdges
import com.svartifoss.snfell.common.IconInk
import com.svartifoss.snfell.common.MeterShape
import com.svartifoss.snfell.common.MeterTrack
import com.svartifoss.snfell.common.AodMiniButtons
import com.svartifoss.snfell.common.MiniButtonCorners
import com.svartifoss.snfell.common.MiniButtonForm
import com.svartifoss.snfell.common.MiniButtonForms
import com.svartifoss.snfell.common.MiniButtonPlacement
import com.svartifoss.snfell.common.MiniButtonSurfaces
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.OverlayBackdrop
import com.svartifoss.snfell.common.ProgressFx
import com.svartifoss.snfell.common.ProgressScale
import com.svartifoss.snfell.common.ProgressShape
import com.svartifoss.snfell.common.OverlayBackdropPatterns
import com.svartifoss.snfell.common.GlassEdge
import com.svartifoss.snfell.common.CoverInk
import com.svartifoss.snfell.common.GroundPicture
import com.svartifoss.snfell.common.GroundVeil
import com.svartifoss.snfell.common.MeterInk
import com.svartifoss.snfell.common.ReadoutPlates
import com.svartifoss.snfell.common.RowSurface
import com.svartifoss.snfell.common.WindowColors
import com.svartifoss.snfell.common.OverlayBackdropTextures
import com.svartifoss.snfell.common.OverlayBackdropResolver
import com.svartifoss.snfell.common.PaletteTransforms
import com.svartifoss.snfell.common.over
import com.svartifoss.snfell.common.glass.GlassBehind
import com.svartifoss.snfell.common.glass.GlassCut
import com.svartifoss.snfell.common.glass.GlassLook
import com.svartifoss.snfell.common.glass.GlassOrder
import com.svartifoss.snfell.common.glass.GlassPane
import com.svartifoss.snfell.common.glass.GlassPlace
import com.svartifoss.snfell.common.glass.GlassRow
import com.svartifoss.snfell.common.glass.GlassRowTints
import com.svartifoss.snfell.common.glass.GlassShape
import com.svartifoss.snfell.common.glass.GlassSheet
import com.svartifoss.snfell.common.glass.GlassStyle
import com.svartifoss.snfell.common.glass.GlassTint
import com.svartifoss.snfell.common.glass.addOutline
import com.svartifoss.snfell.common.scene.AppSceneFonts
import com.svartifoss.snfell.common.scene.SceneBlock
import com.svartifoss.snfell.common.scene.SceneButtons
import com.svartifoss.snfell.common.scene.SceneFace
import com.svartifoss.snfell.common.scene.SceneFaces
import com.svartifoss.snfell.common.scene.SceneFont
import com.svartifoss.snfell.common.scene.SceneLine
import com.svartifoss.snfell.common.scene.SceneMath
import com.svartifoss.snfell.common.scene.SceneMoment
import com.svartifoss.snfell.common.PlayerBackgroundStyle
import com.svartifoss.snfell.common.PlayerShadingIntensity
import com.svartifoss.snfell.common.PlayerShadingStyle
import com.svartifoss.snfell.common.SHADING_MAX_MULTIPLIER
import com.svartifoss.snfell.common.SHADING_MAX_PERCENT
import com.svartifoss.snfell.common.FavoritesMode
import com.svartifoss.snfell.common.QueueShape
import com.svartifoss.snfell.common.CoverCorners
import com.svartifoss.snfell.common.QueueRouteColors
import com.svartifoss.snfell.common.QueueRowSkins
import com.svartifoss.snfell.common.QueueStyles
import com.svartifoss.snfell.common.ScrollBarShape
import com.svartifoss.snfell.common.WindowFx
import com.svartifoss.snfell.common.QuickPanelInk
import com.svartifoss.snfell.common.QueueRowSkin
import com.svartifoss.snfell.common.QueueRowOutline
import com.svartifoss.snfell.common.QueueRowLayout
import com.svartifoss.snfell.common.QueueRowFill
import com.svartifoss.snfell.common.QueueRowAppearance
import com.svartifoss.snfell.common.QueueAppearance
import com.svartifoss.snfell.common.QuickPanelBlock
import com.svartifoss.snfell.common.QuickPanelBlockType
import com.svartifoss.snfell.common.QuickPanelButtons
import com.svartifoss.snfell.common.QuickPanelGeometry
import com.svartifoss.snfell.common.QuickPanelStack
import com.svartifoss.snfell.common.QuickPanelTool
import com.svartifoss.snfell.common.ScreenQuadrant
import com.svartifoss.snfell.common.SeekGlyphs
import com.svartifoss.snfell.common.SeekMarkerVisibility
import com.svartifoss.snfell.common.RowGround
import com.svartifoss.snfell.common.TextArea
import com.svartifoss.snfell.common.TextAreas
import com.svartifoss.snfell.common.TextBackdropSpec
import com.svartifoss.snfell.common.VolumeFx
import com.svartifoss.snfell.common.VolumePanelPlaces
import com.svartifoss.snfell.common.SeekPanelPlaces
import com.svartifoss.snfell.common.WaveClock
import com.svartifoss.snfell.common.WavyProgress
import com.svartifoss.snfell.common.TextBackdropStyle
import com.svartifoss.snfell.common.TextOutlineSpec
import com.svartifoss.snfell.common.TextOutlineStyle
import com.svartifoss.snfell.common.TextShadowColorMode
import com.svartifoss.snfell.common.TextShadowSpec
import com.svartifoss.snfell.common.TextShadowStyle
import com.svartifoss.snfell.common.ScreenTheme as SharedScreenTheme
import com.svartifoss.snfell.common.ScreenThemeTokens
import com.svartifoss.snfell.common.SpecialEliteKeywordPolicy
import android.os.Build
import com.svartifoss.snfell.common.AlbumAccentSource
import com.svartifoss.snfell.common.AlbumArtFilter
import com.svartifoss.snfell.common.AlbumColorMotion
import com.svartifoss.snfell.common.AlbumColorTransition
import com.svartifoss.snfell.common.ColorHarmony
import com.svartifoss.snfell.common.color.AlbumSeedExtraction
import com.svartifoss.snfell.common.color.BackdropBand
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.common.color.SchemeProvenance
import com.svartifoss.snfell.common.AccentFloorStyle
import com.svartifoss.snfell.common.BackgroundLayer
import com.svartifoss.snfell.common.BackgroundLayerColor
import com.svartifoss.snfell.common.BackgroundLayerStack
import com.svartifoss.snfell.common.ResolvedBackgroundLayer
import com.svartifoss.snfell.common.resolveLayers
import com.svartifoss.snfell.common.SplitPanelStyle
import com.svartifoss.snfell.common.AdaptiveTextContrast
import com.svartifoss.snfell.common.CoverShape
import com.svartifoss.snfell.common.CoverShapePaths
import com.svartifoss.snfell.common.AlbumArtSource
import com.svartifoss.snfell.common.TextBlockAlign
import com.svartifoss.snfell.common.TextBlockPlacementSupport
import com.svartifoss.snfell.common.TextBlockPosition
import com.svartifoss.snfell.common.TextCase
import com.svartifoss.snfell.common.RoundScreenText
import com.svartifoss.snfell.common.WatchTextSize
import com.svartifoss.snfell.common.WatchTypography
import com.svartifoss.snfell.common.ColorModifier
import com.svartifoss.snfell.common.SurfaceColorTreatment
import com.svartifoss.snfell.common.SurfacePaletteResolver
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.common.TitleTextMode
import com.svartifoss.snfell.common.TrackMetadataFields
import com.svartifoss.snfell.common.TrackTimeFormat
import com.svartifoss.snfell.common.TransportMark
import com.svartifoss.snfell.common.TransportGlyphs
import com.svartifoss.snfell.common.isBehind
import com.svartifoss.snfell.common.resolveAodArtwork
import com.svartifoss.snfell.common.resolveAlbumArtFilter
import com.svartifoss.snfell.common.R as commonR
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh
import com.svartifoss.snfell.view.NEUTRAL_WATCH_ACCENT

/**
 * Live miniature of the watch's now-playing screen, driving the "Watch face" customization tab.
 * Renders a sample track over a cover drawn by the app ([SampleCovers]), honoring the active-player
 * preference keys the watch reads. It switches contextually between the active player, AOD,
 * volume/seek overlays, quick panel, queue and mini-button demonstration so every visual Watch
 * preference has an immediate phone-side representation.
 *
 * Without connected-device data the watch is modeled as a 233dp round screen. [setDeviceProfile]
 * switches to the real round/square shape, aspect ratio and dp extent. Geometry mirrors the real
 * classic View face and Compose faces in `wear/`. Purely decorative - not interactive.
 */
class WatchPreviewView @JvmOverloads constructor(
        context: Context,
        attrs: AttributeSet? = null
) : View(context, attrs) {

    /**
     * A representative watch surface that can be rendered from the same complete appearance
     * snapshot. Community-theme details use these to show how a look carries beyond the player
     * itself, without taking or uploading a screenshot from the person's real watch.
     */
    enum class PreviewSurface {
        PLAYER,
        AOD,
        VOLUME,
        SEEK,
        QUICK_PANEL,
        QUEUE,
        LYRICS,
        MINI_BUTTONS
    }

    /** One sample-cover picture: sharp when [blurRadius] is null, else blurred at it, and
     *  [frosted] for the frosted-rim composition of the sharp cover. */
    private data class SampleArtKey(
            val size: Int,
            val song: SampleSong,
            val blurRadius: Int? = null,
            val frosted: Boolean = false
    )

    private companion object {
        /** The quick-panel styles whose rows are gradients with a fixed white ink. */
        val QUICK_GRADIENT_STYLES = setOf("gradient", "prism", "chrome", "holo", "sunset")

        /** The ones that are an outline or a film on the panel's ground, see [RowSurface.mark]. */
        val QUICK_STYLES_ON_THE_GROUND = setOf("minimal", "neon", "outline", "outline_album",
                "terminal", "frost", "ghost", "dot", "mist", "ink")

        /** Side of the picture [composedBackdrop] measures the text bands on, as on the watch. */
        const val COMPOSED_BACKDROP_PX = 48

        /** The sample covers and everything derived from them, shared by every preview in the
         *  process (the gallery's cards are all one size) - see [SharedArtworkCache]. */
        val sampleArtwork = SharedArtworkCache<SampleArtKey, Bitmap> { !it.isRecycled }

        val liveColors = PreviewColorCache<Bitmap>()

        /** The colours of each sample cover. They are read once, whatever size it is drawn at. */
        val sampleColors = PreviewColorCache<SampleSong>()

        /** Side of the sample cover its colours are read from. */
        const val SAMPLE_COLORS_PX = 256

        /** The demo mini-button glyphs, identical for every preview - see [buildDemoMiniButtonIcons]. */
        @Volatile
        var sharedDemoMiniButtonIcons: List<PreviewActionIcon> = emptyList()

        /** WatchTheme.ACCENT_DEFAULT on the wear side - the static "neutral" accent. */
        const val ACCENT_NEUTRAL = NEUTRAL_WATCH_ACCENT

        const val SPECTRUM_REFERENCE_DP = 192f

        /** LyricsScreen.LINE_SPACING_DP - the gap between lyric lines on the watch. */
        const val LYRIC_LINE_SPACING_DP = 11f
        const val SAMPLE_PROGRESS = 0.35f

        /** The moment of a scene that its still pictures show, with everything in motion. */
        const val SAMPLE_SCENE_SECONDS = 2.3f

        /** Letters grow evenly with their size here, so one measure of a text does for all of them. */
        const val MEASURED_TEXT_SIZE = 100f
        const val SAMPLE_VOLUME = 0.65f

        /** A deliberately non-personal time for the Firestore moderation thumbnail. */
        const val MODERATION_PREVIEW_CLOCK = "10:09"

        /** A day for it, for the same reason: 10 October 2026. */
        const val MODERATION_PREVIEW_DATE = 1_791_633_600_000L

        /** How full the watch in the preview is. */
        const val PREVIEW_BATTERY = 82

        const val TERMINAL_GREEN = 0xFF33FF66.toInt()
        const val LIGHT_ON = 0xFF111111.toInt()
        /** The track of the Light volume style. */
        const val LIGHT_TRACK = 0x88CCCCCC.toInt()
        const val MONO_SURFACE = 0xFF262626.toInt()
        const val MONO_ACTIVE = 0xFFE0E0E0.toInt()
        /** The tight corner of the "slab" quick-panel style. */
        const val SLAB_CORNER_DP = 10f

        /**
         * The miniature draws the queue's rows at this share of their height on the wrist: three
         * of them have to fit under the header of a watch drawn a few centimetres across. Widths
         * are not scaled, so a row reads as the same pill, only flatter - every vertical number in
         * QueueRowLayout and every corner is scaled alike, so shapes keep their proportions.
         */
        const val QUEUE_PREVIEW_ROW_SCALE = .72f

        /** Between the rows of a list and the side of the watch. */
        const val LIST_SIDE_DP = 10f

        /** The share of the view left empty round the watch. */
        const val PREVIEW_MARGIN = .035f

        /**
         * A picker's mini-button cell, in watch dp: the widest pill with a little air round it, so
         * the buttons are drawn as large as the cell allows. Classic's pills are larger than the
         * other faces', and Chat's circles are taller than any pill.
         */
        const val ELEMENT_BUTTON_WIDTH_DP = 90f
        const val ELEMENT_CLASSIC_BUTTON_WIDTH_DP = 96f
        const val ELEMENT_BUTTON_HEIGHT_DP = 46f

        /** How the three buttons of [MiniButtonForms.MIXED] share the room of one. */
        const val ELEMENT_MIXED_SCALE = .64f
        const val ELEMENT_MIXED_STEP = 1.16f
        const val ELEMENT_HOSTED_BUTTON_HEIGHT_DP = 52f

        /** Air round a row drawn alone in a picker cell, in watch dp. */
        const val ELEMENT_ROOM_DP = 12f

        /** The corners of a button whose ends are half circles. */
        val ROUND_CORNERS = List(4) { MiniButtonCorners.PILL }

        /** The empty watch's edge behind the mini buttons of a picker cell. */
        const val ELEMENT_OUTLINE = 0x40FFFFFF

        // Face geometry lives in FaceGeometry (common), which both this preview and the Wear
        // faces read - these were two copies of the same numbers kept in step by hand until the
        // module boundary stopped being treated as a reason they had to be.
        private val CAROUSEL_CARD_FRACTION = FaceGeometry.Carousel.CARD_FRACTION
        private val CAROUSEL_RAIL_CENTER = FaceGeometry.Carousel.RAIL_CENTER
        private val CAROUSEL_ARTIST_ROW = FaceGeometry.Carousel.ARTIST_ROW_FRACTION
        private val CAROUSEL_ARTIST_TOP = FaceGeometry.Carousel.ARTIST_TOP
        private val CAROUSEL_TITLE_TOP = FaceGeometry.Carousel.TITLE_TOP
        private val CAROUSEL_NEAR_SHADE = FaceGeometry.Carousel.NEAR_SHADE
        private val CAROUSEL_FAR_SHADE = FaceGeometry.Carousel.FAR_SHADE
        private val CAROUSEL_SOURCE_ICON_SIZE = FaceGeometry.Carousel.SOURCE_ICON_SIZE_DP

        private val CLASSIC_TITLE_MAX_SP = FaceGeometry.Classic.TITLE_MAX_SP
        private val CLASSIC_TITLE_MIN_SP = FaceGeometry.Classic.TITLE_MIN_SP
        private val CLASSIC_ARTIST_MAX_SP = FaceGeometry.Classic.ARTIST_MAX_SP
        private val CLASSIC_ARTIST_MIN_SP = FaceGeometry.Classic.ARTIST_MIN_SP
        private val CLASSIC_ARTIST_MAX_LINES = FaceGeometry.Classic.ARTIST_MAX_LINES
        private val CLASSIC_SOURCE_ICON_SIZE_ARTIST_FACTOR =
                FaceGeometry.Classic.SOURCE_ICON_SIZE_ARTIST_FACTOR
        private val CLASSIC_SOURCE_ICON_END_MARGIN_ARTIST_FACTOR =
                FaceGeometry.Classic.SOURCE_ICON_END_MARGIN_ARTIST_FACTOR
        private val CLASSIC_CLOCK_SP = FaceGeometry.Classic.CLOCK_SP
        private val CLASSIC_CLOCK_TOP_PADDING_DP = FaceGeometry.Classic.CLOCK_TOP_PADDING_DP
        private val CLASSIC_TRACK_TIME_SP = FaceGeometry.Classic.TRACK_TIME_SP
        private val CLASSIC_ROUND_BOX_INSET_FRACTION =
                FaceGeometry.Classic.ROUND_BOX_INSET_FRACTION
        private val CLASSIC_SQUARE_TEXT_MARGIN_DP = FaceGeometry.Classic.SQUARE_TEXT_MARGIN_DP

        /** The Matejdro face's two proportional text bands - see [FaceGeometry.Matejdro]. */
        private val MATEJDRO_TEXT_MAX_SP = FaceGeometry.Matejdro.AUTOSIZE_MAX_SP
        private val MATEJDRO_TEXT_MIN_SP = FaceGeometry.Matejdro.AUTOSIZE_MIN_SP
        private val MATEJDRO_ARTIST_BAND_FRACTION = FaceGeometry.Matejdro.ARTIST_BAND_FRACTION

        /**
         * How many times the band fit may re-plan before it settles for the floor.
         *
         * The watch steps its size down 1sp at a time until the text fits both the width and the
         * band (OutlineTextView.fitsWithinLineLimit with `fitsWithinViewHeight`). Doing that here
         * would re-run the whole wrap plan up to a hundred times inside onDraw, so this instead
         * corrects the ceiling proportionally - line height scales linearly with text size - and
         * converges in two or three passes. The cap is what stops a pathological string from
         * looping; it falls through to the floor, which is where the watch would end up too.
         */
        private const val MATEJDRO_BAND_FIT_STEPS = 6

        private val IMMERSIVE_BOTTOM_PADDING_FRACTION =
                FaceGeometry.Immersive.BOTTOM_PADDING_FRACTION
        private val IMMERSIVE_SIDE_PADDING_FRACTION =
                FaceGeometry.Immersive.SIDE_PADDING_FRACTION
        private val IMMERSIVE_TITLE_SP = FaceGeometry.Immersive.TITLE_SP
        private val IMMERSIVE_TITLE_LINE_HEIGHT_SP =
                FaceGeometry.Immersive.TITLE_LINE_HEIGHT_SP
        private val IMMERSIVE_ARTIST_TOP_PADDING_DP =
                FaceGeometry.Immersive.ARTIST_TOP_PADDING_DP
        private val IMMERSIVE_ARTIST_SP = FaceGeometry.Immersive.ARTIST_SP
        private val IMMERSIVE_ARTIST_LINE_HEIGHT_SP =
                FaceGeometry.Immersive.ARTIST_LINE_HEIGHT_SP
        private val IMMERSIVE_SOURCE_ICON_SIZE_DP =
                FaceGeometry.Immersive.SOURCE_ICON_SIZE_DP
        private val IMMERSIVE_TRACK_TIME_TOP_PADDING_DP =
                FaceGeometry.Immersive.TRACK_TIME_TOP_PADDING_DP
        private val IMMERSIVE_TRACK_TIME_SP = FaceGeometry.Immersive.TRACK_TIME_SP
        private val IMMERSIVE_TRACK_TIME_LINE_HEIGHT_SP =
                FaceGeometry.Immersive.TRACK_TIME_LINE_HEIGHT_SP

        private val ARTIST_SIDE_PADDING_FRACTION = FaceGeometry.Artist.SIDE_PADDING_FRACTION
        private val ARTIST_EDGE_PADDING_FRACTION = FaceGeometry.Artist.EDGE_PADDING_FRACTION
        private val ARTIST_NAME_SP = FaceGeometry.Artist.NAME_SP
        private val ARTIST_NAME_LINE_HEIGHT_SP = FaceGeometry.Artist.NAME_LINE_HEIGHT_SP
        private val ARTIST_SOURCE_ICON_SIZE_DP = FaceGeometry.Artist.SOURCE_ICON_SIZE_DP
        private val ARTIST_TRACK_TOP_PADDING_DP = FaceGeometry.Artist.TRACK_TOP_PADDING_DP
        private val ARTIST_TRACK_SP = FaceGeometry.Artist.TRACK_SP
        private val ARTIST_TRACK_LINE_HEIGHT_SP = FaceGeometry.Artist.TRACK_LINE_HEIGHT_SP
        private val ARTIST_TRACK_TIME_TOP_PADDING_DP =
                FaceGeometry.Artist.TRACK_TIME_TOP_PADDING_DP
        private val ARTIST_TRACK_TIME_SP = FaceGeometry.Artist.TRACK_TIME_SP
        private val ARTIST_TRACK_TIME_LINE_HEIGHT_SP =
                FaceGeometry.Artist.TRACK_TIME_LINE_HEIGHT_SP

        private val CHAT_INCOMING_LIGHTNESS = FaceGeometry.Chat.INCOMING_LIGHTNESS
        private val CHAT_OUTGOING_LIGHTNESS = FaceGeometry.Chat.OUTGOING_LIGHTNESS
        private val CHAT_WAVE_PATTERN = FaceGeometry.Chat.WAVE_PATTERN
        private val CHAT_SIDE_PADDING_FRACTION = FaceGeometry.Chat.SIDE_PADDING_FRACTION
        private val CHAT_DAY_TEXT_SP = FaceGeometry.Chat.DAY_CHIP_TEXT_SP
        private val CHAT_DAY_HORIZONTAL_PADDING_DP = FaceGeometry.Chat.DAY_CHIP_HORIZONTAL_PADDING_DP
        private val CHAT_DAY_VERTICAL_PADDING_DP = FaceGeometry.Chat.DAY_CHIP_VERTICAL_PADDING_DP
        private val CHAT_TITLE_SP = FaceGeometry.Chat.CURRENT_BUBBLE_TITLE_SP
        private val CHAT_ARTIST_SP = FaceGeometry.Chat.CURRENT_BUBBLE_ARTIST_SP
        private val CHAT_CURRENT_BUBBLE_MAX_WIDTH_DP =
                FaceGeometry.Chat.CURRENT_BUBBLE_MAX_WIDTH_DP
        private val CHAT_BUBBLE_HORIZONTAL_PADDING_DP =
                FaceGeometry.Chat.CURRENT_BUBBLE_HORIZONTAL_PADDING_DP
        private val CHAT_BUBBLE_VERTICAL_PADDING_DP =
                FaceGeometry.Chat.CURRENT_BUBBLE_VERTICAL_PADDING_DP
        private val CHAT_BUBBLE_CORNER_DP = FaceGeometry.Chat.BUBBLE_CORNER_DP
        private val CHAT_BUBBLE_TAIL_CORNER_DP = FaceGeometry.Chat.BUBBLE_TAIL_CORNER_DP
        private val CHAT_VOICE_HORIZONTAL_PADDING_DP =
                FaceGeometry.Chat.VOICE_BUBBLE_HORIZONTAL_PADDING_DP
        private val CHAT_AVATAR_SIZE_DP = FaceGeometry.Chat.AVATAR_SIZE_DP
        private val CHAT_AVATAR_TO_WAVE_GAP_DP = FaceGeometry.Chat.AVATAR_TO_WAVE_GAP_DP
        private val CHAT_WAVE_TO_GLYPH_GAP_DP = FaceGeometry.Chat.WAVE_TO_GLYPH_GAP_DP
        private val CHAT_WAVE_HEIGHT_DP = FaceGeometry.Chat.WAVE_HEIGHT_DP
        private val CHAT_WAVE_PLAYHEAD_PULSE_MIN_SCALE =
                FaceGeometry.Chat.WAVE_PLAYHEAD_PULSE_MIN_SCALE
        private val CHAT_WAVE_PLAYHEAD_PULSE_HALF_CYCLE_MS =
                FaceGeometry.Chat.WAVE_PLAYHEAD_PULSE_HALF_CYCLE_MS
        private val CHAT_GLYPH_SIZE_DP = FaceGeometry.Chat.PLAY_GLYPH_SIZE_DP
        private val CHAT_GLYPH_ICON_DP = FaceGeometry.Chat.PLAY_GLYPH_ICON_DP
        private val CHAT_TIME_END_PADDING_DP = FaceGeometry.Chat.TIME_END_PADDING_DP
        private val CHAT_TIME_TO_TICKS_GAP_DP = FaceGeometry.Chat.TIME_TO_TICKS_GAP_DP
        private val CHAT_TIME_SP = FaceGeometry.Chat.TIME_TEXT_SP
        private val CHAT_TICK_WIDTH_DP = FaceGeometry.Chat.TICK_WIDTH_DP
        private val CHAT_TICK_HEIGHT_DP = FaceGeometry.Chat.TICK_HEIGHT_DP
        private val CHAT_ACTION_DIAMETER_FRACTION = FaceGeometry.Chat.ACTION_DIAMETER_FRACTION
        private val CHAT_ACTION_GAP_FRACTION = FaceGeometry.Chat.ACTION_GAP_FRACTION
        private val CHAT_ACTION_MIN_DIAMETER_DP = FaceGeometry.Chat.ACTION_MIN_DIAMETER_DP
        private val CHAT_ACTION_MIN_DESIGNED_DIAMETER_DP =
                FaceGeometry.Chat.ACTION_MIN_DESIGNED_DIAMETER_DP
        private val CHAT_ACTION_MAX_DESIGNED_DIAMETER_DP =
                FaceGeometry.Chat.ACTION_MAX_DESIGNED_DIAMETER_DP

        private val SPLIT_SEAM_FRACTION = FaceGeometry.Split.SEAM_FRACTION
        /** The panel's artwork alpha as an 8-bit Canvas value; the face states it as a fraction. */
        private val SPLIT_PANEL_ART_ALPHA =
                (FaceGeometry.Split.PANEL_ART_ALPHA * 255f).roundToInt()
        private val SPLIT_PANEL_LIGHTNESS = FaceGeometry.Split.PANEL_LIGHTNESS
        private val SPLIT_BADGE_FRACTION = FaceGeometry.Split.BADGE_FRACTION

        private val NOTE_COVER_FRACTION = FaceGeometry.Note.COVER_FRACTION
        private val NOTE_BLOCK_EDGE_FRACTION = FaceGeometry.Note.MOVED_BLOCK_EDGE_FRACTION
        private val NOTE_MAX_LINES = FaceGeometry.Note.MAX_LINES

        private val VERSE_BAND_TOP = FaceGeometry.Verse.BAND_TOP
        private val VERSE_BAND_BOTTOM = FaceGeometry.Verse.BAND_BOTTOM
        private val VERSE_BAND_CENTER = FaceGeometry.Verse.BAND_CENTER
        const val VERSE_PREVIEW_LINE_PROGRESS = 0.55f



        private val COOKIE_LOBES = FaceGeometry.Expressive.COOKIE_LOBES
        private val COOKIE_SOFTNESS = FaceGeometry.Expressive.COOKIE_SOFTNESS
        private val COOKIE_MODULATION = FaceGeometry.Expressive.COOKIE_MODULATION
        private val RING_MODULATION = FaceGeometry.Expressive.RING_MODULATION
    }

    private val prefs: SharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    /** The shadow of a cover cut as a moon, mirroring the watch's `moonShadow`. One follows the
     *  song and one stands still, so that neither is made again for the other. */
    private val songMoon = MoonShadow()
    private val restingMoon = MoonShadow()
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val previewMeterPath = android.graphics.Path()
    // Keep advances fractional so zooming does not change which words fit on a line.
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG)
            .apply { textAlign = Paint.Align.CENTER }

    /** The alpha mask that dissolves a scrolling line's ends - see [drawMarqueeFade]. Its
     *  xfermode is permanent; only the shader changes per line. */
    private val marqueeFadePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
    }
    /** Clears what falls outside a picker cell's shape. */
    private val elementCutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
    }
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val iconDst = RectF()

    private val fontRegular: Typeface? = WatchFontCatalog.bundledTypeface(context, R.font.google_sans_regular)
    private val fontBold: Typeface? = WatchFontCatalog.bundledTypeface(context, R.font.google_sans_bold)

    /** What is shown where there is no live song: the one chosen for every preview, see [useSample]. */
    private var sampleSong = SampleSongChoice.current(context)

    /** Keeps one sample song whatever is chosen, for a picture that must be the same for everyone. */
    private var fixedSample: SampleSong? = null

    // A preview with a live cover or a plain background may never need either demo image.
    private var sampleArt: Bitmap? = null
        get() = field ?: sampleCover(sampleSong)?.also { field = it }
    private var sampleNextArt: Bitmap? = null
        get() = field ?: sampleCover(sampleSong.next)?.also { field = it }
    private var sampleArtBlurred: Bitmap? = null
        get() = field ?: sampleArt?.let { sampleBlur(it, sampleSong, albumBlurRadius) }?.also { field = it }
    private var sampleOverlayArtBlurred: Bitmap? = null
    private var sampleNextArtBlurred: Bitmap? = null
        get() = field ?: sampleNextArt?.let { sampleBlur(it, sampleSong.next, albumBlurRadius) }?.also { field = it }

    private fun sampleCover(song: SampleSong): Bitmap? {
        val size = min(min(width, height), SampleCovers.MAX_PX)
        if (size <= 0) return null
        return sampleArtwork.obtain(SampleArtKey(size, song)) { SampleCovers.draw(song, size) }
    }

    /** Takes [song] as the sample. Every setting read and every cover change passes here. */
    private fun useSample(song: SampleSong) {
        if (song == sampleSong) return
        sampleSong = song
        forgetSampleArt()
        // Whatever was made from the old sample goes the way it does when a live cover changes.
        rebuildLiveArt()
    }

    /** The covers of the other sample songs in the queue, small, and held while this view shows them. */
    private val sampleRowCovers = HashMap<SampleArtKey, Bitmap>()

    private fun sampleRowCover(song: SampleSong, blurred: Boolean): Bitmap {
        val cover = sampleRowCovers.getOrPut(SampleArtKey(0, song)) { SampleCovers.small(song) }
        if (!blurred) return cover
        val radius = overlayArtRadius()
        return sampleRowCovers.getOrPut(SampleArtKey(cover.width, song, radius)) { sampleBlur(cover, song, radius) }
    }

    private fun forgetSampleArt() {
        sampleArt = null
        sampleNextArt = null
        clearSampleBlurs()
    }

    private fun sampleReading(needSeed: Boolean = false): PreviewColorCache.Reading {
        val accent = AlbumAccentSource.fromPreference(albumAccentSource)
        return sampleColors.read(sampleSong, SAMPLE_COLORS_PX, square = false, accent = accent, needSeed = needSeed) {
            val picture = SampleCovers.draw(sampleSong, SAMPLE_COLORS_PX)
            PreviewColorCache.Reading(WatchAlbumColors.read(picture, accent),
                    if (needSeed) AlbumSeedExtraction.seedOf(picture) else null, needSeed)
                    .also { picture.recycle() }
        }
    }

    /** Where the sample song is, [SAMPLE_PROGRESS] of the way through. */
    private val samplePositionMs: Long get() = (sampleSong.durationMs * SAMPLE_PROGRESS).toLong()

    /** Shows [song] and no other, whichever sample this phone's previews are on. */
    internal fun fixSampleSong(song: SampleSong) {
        fixedSample = song
        readPreferenceSnapshot()
    }

    /**
     * An in-memory profile supplied by the online gallery. It deliberately never materializes into
     * the default preference file: gallery cards may render many profiles before the user decides
     * to install one. While present, [readPreferenceSnapshot] reads only this profile's appearance
     * values (falling back to built-in defaults for a malformed/incomplete input).
     */
    private var themeProfile: WatchThemeProfile? = null

    /**
     * The gallery's ordinary cards and moderation renderer must be deterministic and impersonal.
     * A full detail screen may opt into the *locally held* album cover so a person can see how an
     * uninstalled theme reacts to it. This flag never changes the profile, preferences, uploaded
     * review thumbnail, catalogue, or watch sync; title, artist, progress, and queue stay on the
     * bundled sample even when the cover is enabled.
     */
    private var themeProfileUsesLocalArtwork = false

    /**
     * When set, replaces the device clock everywhere it appears in this preview. This exists only
     * for the uploaded moderation thumbnail: its pixels must not reveal the author's local time
     * or 12/24-hour preference.
     */
    private var moderationPreviewMode = false

    // --- Live now-playing data (see setNowPlaying()/setPlayback()) ---
    /** The playing app's mark and whether it is a tintable template - the pair the watch's
     *  `sourceIcon`/`sourceIconTemplate` carry, kept together for the reason `AppMark` does: a
     *  glyph taken as an image and its tintability decided separately is how a flat-white template
     *  ends up invisible on a light surface. */
    private var sourceGlyph: Bitmap? = null
    private var sourceGlyphTintable = true

    private var nowPlayingSource: Bitmap? = null
    private var nowPlayingTitle: String? = null
    private var nowPlayingArtist: String? = null
    private var liveArt: Bitmap? = null
    /** What [liveArt] was made from, kept after [nowPlayingSource] moves on - see [recycleOwned]. */
    private var liveArtSource: Bitmap? = null
    private var liveArtBlurred: Bitmap? = null
    /** Frosted-rim composition plus the source and radius it was built from - see [frostedPreviewArt]. */
    private var frostedPreviewArt: Bitmap? = null
    private var frostedPreviewSource: Bitmap? = null
    private var frostedPreviewRadius: Int = -1
    private var liveOverlayArtBlurred: Bitmap? = null
    private var liveAccent: Int? = null
    private var liveSecondaryAccent: Int? = null
    private var liveTertiaryAccent: Int? = null
    /** The colour of the live cover's background, for the Backdrop color treatment. */
    private var liveBackdrop: Int? = null
    /** The most colourful part of the live cover, for the Highlight color treatment. */
    private var liveHighlight: Int? = null
    private var livePlaying: Boolean? = null
    private var livePositionMs: Long = -1
    private var liveDurationMs: Long = -1

    /** Icons from the same playing/stopped action config currently active on the watch. */
    private var miniButtonIcons: List<PreviewActionIcon> = emptyList()
    private var quadrantIcons: Map<Int, PreviewActionIcon> = emptyMap()
    private var centerIcon: PreviewActionIcon? = null
    private var quickPanelIcons: Map<Int, PreviewActionIcon> = emptyMap()
    private var demoMiniButtonIcons: List<PreviewActionIcon> = emptyList()

    /**
     * Told whenever the screen this miniature shows changes, so the Watch tab's caption can name
     * it. Every route that switches the surface writes through [surface], so this one setter
     * covers them all.
     */
    var onSurfaceChanged: ((PreviewSurface) -> Unit)? = null

    private var surface = PreviewSurface.PLAYER
        set(value) {
            if (field == value) return
            field = value
            onSurfaceChanged?.invoke(value)
        }
    /** Lets a full-screen copy of this preview open on whatever surface is currently shown. */
    val currentSurface: PreviewSurface get() = surface
    private var focusedPreference: String? = null
    private var candidateKey: String? = null
    private var candidateValue: Any? = null
    private var candidateActive = false

    /**
     * Values that travel with the candidate because picking it would write them too - see
     * [showPreference]. Cleared with the candidate everywhere it is cleared.
     */
    private var companionCandidates: Map<String, Any?> = emptyMap()

    /** A reported device keeps its real aspect ratio, even on a rectangular watch. */
    private var deviceRound: Boolean? = null
    private var deviceWidthDp = PreviewWatchSize.sample.widthDp
    private var deviceHeightDp = PreviewWatchSize.sample.heightDp

    // --- Preference snapshot (see refresh()) ---
    private var face = "classic"
    /** Storage namespace for appearance values. Saved themes render [face] while reading an
     * isolated, fully materialized snapshot so their edits never mutate the built-in layout. */
    private var appearanceScope = "classic"
    private var expressiveSeekMode = "central"
    private var centerTouchScale = .30f
    private var centerGuideVisible = false
    private val hideCenterGuide = Runnable {
        centerGuideVisible = false
        invalidate()
    }
    private var transportStyle = TransportColors.OWN
    private var playerControlsVisible = true
    private var showTrackTitle = true
    private var showTrackArtist = true
    private var showSourceIcon = true
    private var internalProgressVisible = true
    private var edgeProgressVisible = true
    private var edgeSeekEnabled = true
    private var screenTheme = "default"
    /** The stored choice for the play and pause marks ("follow", or a style letter) - resolved
     *  against [face] by [TransportGlyphs], the same call the watch makes. */
    private var playIconChoice = TransportGlyphs.FOLLOW
    private var skipIconChoice = TransportGlyphs.FOLLOW
    private var pauseIconChoice = TransportGlyphs.FOLLOW
    private var wearFontKey = "google_sans"
    private var fontAllScreens = false
    private var wearTitleFontKey = WatchTypography.TITLE_FONT_FOLLOW
    private var wearArtistFontKey = WatchTypography.ARTIST_FONT_FOLLOW
    private var wearClockFontKey = WatchTypography.CLOCK_FONT_FOLLOW
    private var wearLyricsFontKey = WatchTypography.LYRICS_FONT_FOLLOW
    private var wearTrackTimeFontKey = WatchTypography.TRACK_TIME_FONT_FOLLOW
    /** How the track time reads, for every face as on the watch - see [TrackTimeFormat.readout]. */
    private var timeCount: TrackTimeFormat.Count = TrackTimeFormat.Count.DESIGN
    private var acousticStrings = true
    private var sceneGround = true
    private var sceneDetails = true
    private var countdownTitlePosition = "left"
    private var countdownArtistPosition = "right"
    private var countdownDrain = true
    private var artStyle = "cover"
    private var artFilter = "none"
    private var coverTreatment = CoverTreatment()
    private var accentFloor = AccentFloorStyle.DEFAULT
    /**
     * The resolved background stack - see [BackgroundLayerStack].
     *
     * Read here rather than derived at draw time because this miniature exists to show what the
     * watch will do, and "which treatments, in which order" is now a preference like any other.
     */
    private var backgroundLayers: List<ResolvedBackgroundLayer> = emptyList()
    private var accentFloorColorMode = "album"
    private var accentFloorCustomColor = ""
    private var splitPanel = SplitPanelStyle.DEFAULT
    private var dimArt = true
    private var dimStrength = 80
    private var playerShadingStyle = PlayerShadingStyle.FOLLOW
    private var playerShadingIntensity = PlayerShadingIntensity.BALANCED.multiplier
    private var shadingColorMode = "black"
    private var shadingCustomColor = ""
    private var colorTreatment = "expressive"
    private var normalColor = ""
    private var normalColorMulti = true
    private var colorModifier = "none"
    private var colorHueShift = 0f
    /** Which cover swatch becomes the accent - see MiscPreferences.WEAR_ALBUM_ACCENT_SOURCE. */
    private var albumAccentSource = AlbumAccentSource.BALANCED_VALUE

    /** The accent source [extractLiveAccent] last ran with, so a changed source invalidates the
     *  per-bitmap cache the same way the watch's `lastPaletteAccentSource` does. */
    private var liveAccentSource: String? = null

    /**
     * The Material seed of [nowPlayingSource]. Extracted only while a Material
     * You treatment is selected somewhere ([materialSeedWanted]) or the treatment picker asks
     * ([currentMaterialSeed]) - it is a quantization pass of its own, run here on the main thread
     * like the Palette pass beside it.
     */
    private var liveMaterialSeed: Int? = null

    /** The side, in pixels, of the cover the connected watch is sent; 0 while no watch has said. */
    private var watchCoverSidePx = 0
    /** Per-element typography, mirroring what the watch resolves through WatchTypography. */
    private var titleTypographySpec = WatchTypography.IDENTITY_TEXT
    private var clockTypographySpec = WatchTypography.IDENTITY_TEXT
    private var artistTypographySpec = WatchTypography.IDENTITY_TEXT
    private var titleShadowSpec = TextShadowSpec.NONE
    private var artistShadowSpec = TextShadowSpec.NONE
    private var titleOutlineSpec = TextOutlineSpec.NONE
    private var artistOutlineSpec = TextOutlineSpec.NONE
    private var titleBackdropSpec = TextBackdropSpec.NONE
    private var artistBackdropSpec = TextBackdropSpec.NONE
    private var trackTimeTypographySpec = WatchTypography.IDENTITY_TEXT
    private var sourceIconTypographySpec = WatchTypography.IDENTITY_ICON
    private var flexAxesSpec = WatchTypography.IDENTITY_FLEX_AXES
    private var titleFlexAxesSpec = WatchTypography.IDENTITY_FLEX_AXES
    private var artistFlexAxesSpec = WatchTypography.IDENTITY_FLEX_AXES
    private var clockFlexAxesSpec = WatchTypography.IDENTITY_FLEX_AXES
    private var lyricsFlexAxesSpec = WatchTypography.IDENTITY_FLEX_AXES
    private var trackTimeFlexAxesSpec = WatchTypography.IDENTITY_FLEX_AXES
    private var titleColorMode = MiscPreferences.TITLE_COLOR_FACE_DEFAULT
    private var titleCustomColor = ""
    private var titleAdaptiveContrast = false
    private var artistMode = "follow"
    private var artistCustom = ""
    private var artistDesaturated = false
    private var artistAdaptiveContrast = false
    private var clockAdaptiveContrast = false
    private var carouselCardShape = "rounded"
    private var noteCoverShape = "circle"
    private var noteShowCover = true
    private var titleCentered = false
    /** The user's block placement, resolved through the same common enums the watch reads. */
    private var textBlockAlign = TextBlockAlign.DEFAULT
    private var textBlockPosition = TextBlockPosition.DEFAULT
    private var chatCoverShape = "circle"
    private var chatShowCover = true
    private var metadataCoverShape = "rounded"
    private var metadataShowCover = true
    private var progressGradientEnabled = true
    private var progressMode = "follow"
    private var progressCustom = ""
    private var progressDesaturated = false
    private var volumeColorMode = "follow"
    private var volumeCustomColor = ""
    private var quickPanelColorMode = "follow"
    private var quickPanelCustomColor = ""
    private var lyricsColorMode = "follow"
    private var lyricsCustomColor = ""
    private var queueColorMode = "follow"
    private var queueCustomColor = ""
    /** Per-element Tone, already resolved against the global one - ColorModifier.resolveElement. */
    private var titleColorModifier = ColorModifier.NONE
    private var artistColorModifier = ColorModifier.NONE
    private var clockColorModifier = ColorModifier.NONE
    private var progressStyle = "solid"
    private var progressLayout = "edge"
    private var progressWeight = "regular"
    private var trackTimeMode = "always"
    private var seekMarker = "drag"

    /** Mirrors MainActivity.MIN_SHADOW_LAYER_RADIUS_PX; see [applyTrackTextShadow]. */
    private val MIN_SHADOW_LAYER_RADIUS_PX = 0.01f

    /** Mirrors CircularProgressSeekBar.MARKER_WIDTH_DP / MARKER_LENGTH_SCALE. */
    private val EDGE_MARKER_WIDTH_DP = 2.5f
    private val EDGE_MARKER_LENGTH_SCALE = 2.4f
    private var titleTextMode = "smart"
    /** The artist line's own overflow behaviour. Only the three single-line modes, so unlike the
     *  title this never changes how many lines the block occupies. */
    private var artistTextMode = "static"
    /**
     * Which picture the watch will put behind the player.
     *
     * The miniature cannot show it: the looked-up sources resolve on the phone *for the watch*, and
     * there is no picture on hand here for a preview. What it can do is not lie about the treatment
     * - every style, filter and shading layer applies to whichever picture arrives - so the
     * miniature keeps drawing the local cover under all three, which is also exactly what the wrist
     * shows whenever a lookup finds nothing.
     */
    private var albumArtSource = AlbumArtSource.DEFAULT
    private var alwaysShowTime = false
    private var clockColorMode = "white"
    private var clockCustomColor = ""
    private var clockOpacity = 60
    private var albumBlurRadius = 35
    private var overlayBlurRadius = 35
    private var overlayBackdropStyle = "follow"
    /** Per-surface backgrounds; "shared" defers to [overlayBackdropStyle]. */
    private var volumeBackdropStyle = OverlayBackdropResolver.SHARED
    private var progressBackdropStyle = OverlayBackdropResolver.SHARED
    private var quickPanelBackdropStyle = OverlayBackdropResolver.SHARED
    private var queueBackdropStyle = OverlayBackdropResolver.SHARED
    private var lyricsBackdropStyle = OverlayBackdropResolver.SHARED
    private var albumArtFade = true
    private val colorTransition = AlbumColorTransition()
    private var changingTriad: ColorHarmony.Triad? = null

    private fun stopColorTransition() {
        colorTransition.cancel()
        changingTriad = null
    }

    private var aodStyle = "follow"
    private var aodColorMode = "white"
    private var aodCustomColor = ""
    private var aodIntensity = 100
    private var aodShowTransport = true
    private var aodShowProgress = true
    private var aodShowPills = true
    private var aodShowMiniButtons = false
    private var aodShowArt = true
    private var aodArtTreatment = AodArtTreatment.BLUR
    private var ambientArtOpacity = 55
    private var aodShowClock = true
    private var aodShowDate = false
    private var aodShowBattery = false
    private var aodShowTrackInfo = true

    private var volumeStyle = "glass"
    private var volumeLayout = "edge"
    private var volumeThickness = MeterShape.THICKNESS_DEFAULT
    private var seekStyle = "plain"
    private var seekLayout = "edge"
    private var quickPanelStyle = "glass"
    private var upNextPillStyle = "follow"
    private var showUpNextPill = false
    private var quickPanelLayout = "stacked"
    private var queueStyle = "glass"
    /** The queue rows' outline and cover cut, apart from [queueStyle] - see QueueAppearance. */
    private var queueRowShape = QueueAppearance.FOLLOW
    private var queueCoverShape = QueueAppearance.FOLLOW
    private var quickPanelCoverCorners = QueueAppearance.resolve(quickPanelStyle, null, null).coverCorners
    private var coverShapeValue = CoverCut.AS_DESIGNED
    private val coverFrame = CoverFrame()
    private var queueDimPlayed = false
    private var listRowSize = "normal"
    /** How the windows of the watch behave, which no theme carries - see [ExpressiveWindows]. */
    private var windowPieces = ExpressiveWindows.OFF
    private var listsDemo = false
    private val listsDemoStart = SystemClock.uptimeMillis()
    private val scrollBarShape = ScrollBarShape()

    private var quickPanelSource = "manual"
    private var quickPanelShortcutCover = false

    /** The quick panel's encoded block list (`wear_quick_panel_blocks`); empty while nobody has
     *  composed one, which draws the original arrangement. See [QuickPanelStack]. */
    private var quickPanelBlocksRaw = ""

    /** The actions menu, for the blocks that list it (favourites and the full list). */
    private var menuEntries: List<PreviewMenuEntry> = emptyList()
    private var previewVolumeArcStart = 130f
    private var previewVolumeArcSweep = 100f
    /** Set while the current frame drew a scrolling title - schedules the next frame. */
    private var marqueeDelayMs = Long.MAX_VALUE
    private val advanceMarquee = Runnable { invalidate() }

    override fun onDetachedFromWindow() {
        stopColorTransition()
        removeCallbacks(advanceMarquee)
        super.onDetachedFromWindow()
    }

    /**
     * When each scrolling line first appeared, so it starts from rest the way the watch's does
     * rather than at whatever phase the clock happened to be in. Keyed by text and width; a line
     * not drawn in a frame is forgotten, so it rests again when it comes back.
     */
    private val marqueeEpochs = HashMap<String, Long>()
    private val marqueeSeen = HashSet<String>()
    private var transientAnimationActive = false
    /** Set by a wave drawn this frame that still moves; see [previewWave]. */
    private var wavePreviewActive = false
    private val volumeWave = WaveClock()
    private val progressWave = WaveClock()
    private var buttonsCurveStyle = MiniButtonPlacement.ARC.value
    private var buttonsBgStyle = "glass"
    private var buttonsShape = "pill"
    private var buttonsOpacity = 100
    private var miniButtonsMode = ActivityVisibility.ALWAYS


    /** Preview-side mirror of the Wear ScreenTheme tokens. Themes layer on top of the user's
     * own dim/color choices; they never change actions, progress tint or mini-button setup. */
    // The control-style theme only carries icon alpha/scale (see common ScreenTheme); the preview
    // reads those two directly. The richer per-theme background/scrim/outline spec that used to
    // live here was never populated - it produced no visual difference - so it was removed.
    private fun screenThemeSpec(): ScreenThemeTokens =
            SharedScreenTheme.fromPreference(screenTheme).tokens

    /** Base typeface for title or artist, or null for Google Sans (the preloaded
     *  fontBold/fontRegular already cover that case). */
    private fun trackTextFontBase(title: Boolean): Typeface? {
        // Shared with the font picker's per-row rendering, so a font can never look one way in the
        // list and another in the preview.
        return WatchFontCatalog.typefaceFor(context, trackTextFontKey(title))
    }

    private fun trackTextFontKey(title: Boolean): String? = if (title) {
        WatchTypography.titleFontKey(wearTitleFontKey, wearFontKey)
    } else {
        WatchTypography.artistFontKey(wearArtistFontKey, wearFontKey)
    }

    /**
     * Title/artist typeface for the current font choice, matching the bold/regular Google Sans
     * variants this class already preloads. Use at every title/artist draw site instead of the
     * raw fontBold/fontRegular fields; leave chrome text (readouts, labels) on Google Sans.
     *
     * [title] chooses the user's Title or Artist family independently of [bold], which preserves
     * the visual emphasis authored by each face. It also applies that element's letter spacing to
     * [textPaint], since callers configure the shared paint through this function anyway; size and
     * opacity are applied by the callers that own those values.
     */
    private fun trackTextTypeface(title: Boolean, bold: Boolean): Typeface? {
        val spec = if (title) titleTypographySpec else artistTypographySpec
        textPaint.letterSpacing = spec.trackingEm
        // The one place both elements pass through, which is why the shadow is applied here rather
        // than at each of the two dozen call sites that draw a title. It is paired with
        // [resetTrackTextPaint], and onDraw clears it once per frame so a caller that forgets the
        // reset can never carry a shadow into the next frame's unrelated text.
        applyTrackTextShadow(if (title) titleShadowSpec else artistShadowSpec)
        return trackTextTypeface(title, bold, spec)
    }

    /**
     * The title's or the artist's family on its own, for the track time of the faces that were drawn
     * with it. The watch hands the time that family and nothing else, so the weight, the slant, the
     * spacing and the shadow picked for the line stay with the line. In Google Sans Flex the weight
     * is part of the font, on both sides.
     */
    private fun trackTextFamily(title: Boolean): Typeface? =
            trackTextTypeface(title, bold = false, spec = WatchTypography.IDENTITY_TEXT)

    private fun trackTextTypeface(
            title: Boolean, bold: Boolean, spec: WatchTypography.TextSpec
    ): Typeface? {
        if (SpecialEliteKeywordPolicy.matches(
                displayTitle(),
                if (isPlayingShown()) displayArtist() else "")) {
            val specialElite = WatchFontCatalog.typefaceFor(context, "love_letter")
            return styledPreviewTypeface(specialElite, bold, spec)
        }
        sceneTypeface(trackTextFontKey(title), spec, bold) { if (title) displayTitle() else displayArtist() }
                ?.let { return it }
        if (WatchTypography.isFlexFont(trackTextFontKey(title))) {
            val axes = when {
                title && wearTitleFontKey == WatchTypography.FLEX_FONT_KEY -> titleFlexAxesSpec
                !title && wearArtistFontKey == WatchTypography.FLEX_FONT_KEY -> artistFlexAxesSpec
                else -> flexAxesSpec
            }
            return flexPreviewTypeface(if (title) titleTypographySpec else artistTypographySpec, axes)
        }
        val base = trackTextFontBase(title) ?: return styledPreviewTypeface(
                if (bold) fontBold else fontRegular, bold, spec)
        return styledPreviewTypeface(base, bold, spec)
    }

    /**
     * Puts one element's shadow on the shared text paint, mirroring the watch's
     * `applyClassicTextShadows`.
     *
     * A zero radius means *no shadow layer at all* to `Paint`, not a hard-edged one, so a style
     * with no blur of its own still has to ask for a hair of it - otherwise the Hard preset would
     * silently draw nothing.
     */
    private fun applyTrackTextShadow(spec: TextShadowSpec) {
        if (spec.isNone) {
            textPaint.clearShadowLayer()
            return
        }
        val density = previewDpScale
        val base = TextShadowSpec.resolveColor(
                spec.colorMode,
                spec.customColor,
                // The face-wide primary, so an "album" shadow wears the same treatment, hue shift
                // and modifier as everything else on screen - the watch resolves it against exactly
                // this value.
                albumAccent().takeIf { it != 0 })
        textPaint.setShadowLayer(
                (spec.radiusDp * density).coerceAtLeast(MIN_SHADOW_LAYER_RADIUS_PX),
                0f,
                spec.offsetDp * density,
                ColorUtils.setAlphaComponent(base, (spec.alpha * 255f).toInt().coerceIn(0, 255)))
    }

    /**
     * Runs [draw] twice when an outline is configured - stroke first, then the fill - mirroring
     * the watch's two passes.
     *
     * The stroke width resolves against `textPaint.textSize`, so this has to run *after* the
     * caller has set the size it settled on; both entry points do. Style, width and colour are put
     * back before the fill pass, so [draw] never has to know which pass it is in.
     */
    /**
     * Fills the box one line of text occupies, mirroring `OutlineTextView.drawTextBackdrop` and
     * Compose's `TextStyle.background`.
     *
     * Uses the paint's own font metrics rather than the glyph bounds, so the box runs from the
     * line's top to its bottom exactly as the other two renderers' line boxes do - measuring the
     * glyphs would hug the letters and read as a different effect on the phone than on the wrist.
     */
    private fun drawTrackTextBackdrop(
            canvas: Canvas,
            spec: TextBackdropSpec,
            text: String,
            x: Float,
            baselineY: Float
    ) {
        if (spec.isNone) return
        val width = textPaint.measureText(text)
        val left = when (textPaint.textAlign) {
            Paint.Align.LEFT -> x
            Paint.Align.RIGHT -> x - width
            else -> x - width / 2f
        }
        drawTrackTextBackdropBox(canvas, spec, left, width, baselineY)
    }

    /** [drawTrackTextBackdrop] for a box already measured - a line made of several runs. */
    private fun drawTrackTextBackdropBox(
            canvas: Canvas,
            spec: TextBackdropSpec,
            left: Float,
            width: Float,
            baselineY: Float
    ) {
        if (spec.isNone) return
        val metrics = textPaint.fontMetrics
        fillPaint.shader = null
        fillPaint.color = ColorUtils.setAlphaComponent(
                TextBackdropSpec.resolveColor(
                        spec.colorMode,
                        spec.customColor,
                        albumAccent().takeIf { it != 0 }),
                (spec.alpha * 255f).toInt().coerceIn(0, 255))
        canvas.drawRect(
                left,
                baselineY + metrics.top,
                left + width,
                baselineY + metrics.bottom,
                fillPaint)
    }

    private inline fun withTrackTextOutline(spec: TextOutlineSpec, draw: () -> Unit) {
        if (spec.isNone) {
            draw()
            return
        }
        val fillColor = textPaint.color
        textPaint.style = Paint.Style.STROKE
        textPaint.strokeWidth = spec.strokeWidthPx(
                textPaint.textSize,
                previewDpScale)
        textPaint.strokeJoin = Paint.Join.ROUND
        textPaint.color = TextOutlineSpec.resolveColor(
                spec.colorMode,
                spec.customColor,
                albumAccent().takeIf { it != 0 })
        draw()

        textPaint.style = Paint.Style.FILL
        textPaint.color = fillColor
        // The shadow rides the stroke pass alone, as it does on the watch: one cast by the fill
        // would sit inside its own outline and never be seen.
        textPaint.clearShadowLayer()
        draw()
    }

    /** Returns the shared paint to its neutral track-text state. Both halves have to be undone:
     *  a stale shadow is far louder than stale letter spacing. */
    private fun resetTrackTextPaint() {
        textPaint.letterSpacing = 0f
        textPaint.clearShadowLayer()
        // The outline pass below leaves the paint stroking; a later fill draw would come out
        // hollow without this.
        textPaint.style = Paint.Style.FILL
    }

    /**
     * The baseline of a line whose box starts at [top], as Compose sets it on the watch: the box is
     * [leading] tall with the letters centred in it, or as tall as the font when the face gives no
     * leading. Reads [textPaint]'s typeface and size.
     */
    private fun baselineUnder(top: Float, leading: Float? = null): Float {
        val metrics = textPaint.fontMetrics
        val slack = leading?.let { (it - (metrics.descent - metrics.ascent)) / 2f } ?: 0f
        return top + slack - metrics.ascent
    }

    /** How tall a line is when the face gives it no leading. Reads [textPaint] too. */
    private fun naturalLineHeight(): Float =
            textPaint.fontMetrics.descent - textPaint.fontMetrics.ascent

    private fun titleTypeface(bold: Boolean): Typeface? = trackTextTypeface(title = true, bold = bold)

    private fun artistTypeface(bold: Boolean): Typeface? = trackTextTypeface(title = false, bold = bold)

    /**
     * Draws a track-artist line the way the watch's `ArtistLineText` does, so the Text tab's artist
     * controls reach the miniature from one place instead of each face remembering to apply them.
     *
     * The merge is the same "a default means keep what this face designed" rule the title side
     * follows: [designedSize] and [designedTracking] are what the face composed with and survive
     * until the user moves that control off its identity value. Weight and slant ride on
     * [artistTypeface]; opacity is folded in here through [artistAlpha], so callers pass the colour
     * the face designed rather than an already-dimmed one.
     */
    /**
     * The horizontal alignment for a block of track text, honouring the user's override.
     *
     * The mirror of `FaceChrome.blockTextAlign` on the watch: a caller passes the alignment its
     * face designed and gets back either that or the override. Kept to the same shape so the two
     * cannot drift into disagreeing about what `follow` means.
     */
    private fun blockAlign(designed: Paint.Align): Paint.Align = when (textBlockAlign) {
        TextBlockAlign.FOLLOW -> designed
        TextBlockAlign.START -> Paint.Align.LEFT
        TextBlockAlign.CENTER -> Paint.Align.CENTER
        TextBlockAlign.END -> Paint.Align.RIGHT
    }

    /** Where one line of a moved text block ends up: its alignment, its anchor and its width. */
    private data class BlockLine(val align: Paint.Align, val x: Float, val width: Float)

    /**
     * The watch's `blockLineInsets`, for a renderer that draws a line at a time.
     *
     * Compose gets most of this free - a `Text` filling a padded parent is already inside the
     * padding - so the wear side expresses it as per-element padding on the container. A `Canvas`
     * has neither a container nor a parent: it is handed an anchor point and a band, so the same
     * decision has to be re-made here as "which anchor, and how wide". Every face's title, artist
     * and elapsed line passes through one of three helpers, and all three call this, which is what
     * makes the mirror one function rather than twenty-one.
     *
     * The clamp is measured at *this line's own* baseline rather than for the block as a whole, so
     * the artist line - one line further from the middle of the circle than the title above it -
     * stops where the glass actually ends instead of on a margin borrowed from the title. That is
     * the difference between a block that has been moved and one that has been organised.
     *
     * Identity while both axes still follow the face: the same rule the sentinel encodes
     * everywhere else, so an unmoved face draws from exactly the point it always did.
     */
    private fun blockLine(
            designed: Paint.Align,
            designedX: Float,
            availWidth: Float,
            top: Float,
            bottom: Float,
            fitToScreen: Boolean = false
    ): BlockLine {
        val geometry = frameGeometry
        if (!fitToScreen && textBlockAlign == TextBlockAlign.FOLLOW &&
                textBlockPosition == TextBlockPosition.FOLLOW ||
                geometry == null ||
                geometry.bounds.height() <= 0f) {
            return BlockLine(designed, designedX, availWidth)
        }
        // The band the face laid out, normalised to its left edge: a caller's anchor means
        // different things at different alignments, and the override has to act on the band rather
        // than on whichever end of it the face happened to hand over.
        val bandLeft = when (designed) {
            Paint.Align.LEFT -> designedX
            Paint.Align.RIGHT -> designedX - availWidth
            else -> designedX - availWidth / 2f
        }
        val bounds = geometry.bounds
        val inset = if (geometry.round) {
            RoundScreenText.sideInsetFor(
                    (top - bounds.top) / bounds.height(),
                    (bottom - bounds.top) / bounds.height()) * bounds.width()
        } else {
            0f
        }
        val left = maxOf(bandLeft, bounds.left + inset)
        val right = minOf(bandLeft + availWidth, bounds.right - inset)
        val width = (right - left).coerceAtLeast(1f)
        val align = blockAlign(designed)
        val x = when (align) {
            Paint.Align.LEFT -> left
            Paint.Align.RIGHT -> left + width
            else -> left + width / 2f
        }
        return BlockLine(align, x, width)
    }

    /** This frame's screen geometry, published by [onDraw] for [blockLine]. */
    private var frameGeometry: PreviewGeometry? = null
    private val previewDpScale: Float get() = frameGeometry?.dpScale ?: 1f

    /**
     * [frameGeometry], or a stand-in built around a caller's own centre.
     *
     * The stand-in exists for the drawing paths that run outside [onDraw] (a measurement pass, a
     * unit-test harness); it is never the value a real frame uses.
     */
    private fun geometryFor(cx: Float, cy: Float): PreviewGeometry = frameGeometry ?: run {
        val radius = min(width, height) / 2f
        PreviewGeometry(
                bounds = RectF(cx - radius, cy - radius, cx + radius, cy + radius),
                cx = cx,
                cy = cy,
                radius = radius,
                dpScale = 1f,
                round = deviceRound != false)
    }

    /**
     * Where the text anchor sits once [blockAlign] has moved it off centre.
     *
     * Compose gets this for free - a `Text` filling its parent aligns inside the width it already
     * has - but a `Canvas` draws from a point, so the point has to move with the alignment or a
     * left-aligned line would start at the centre and run off the right edge. [availWidth] is the
     * band the caller laid out for the text, which every text helper here already receives.
     */
    /**
     * The vertical anchor for a block the user has moved, or null while they have not.
     *
     * Null rather than a computed centre so a caller keeps its own composition untouched under
     * `follow` - returning a value would make every face's block jump to a shared position the
     * moment this existed.
     */
    private fun blockAnchorY(geometry: PreviewGeometry, blockHeight: Float, inset: Float): Float? =
            when (textBlockPosition) {
                TextBlockPosition.FOLLOW -> null
                TextBlockPosition.TOP -> geometry.bounds.top + inset + blockHeight
                TextBlockPosition.MIDDLE -> geometry.cy + blockHeight / 2f
                TextBlockPosition.BOTTOM -> geometry.bounds.bottom - inset
            }

    /**
     * Runs [block] with the title, the artist and the app mark scaled by [fit] - the shrink
     * TitleBand.fitScale asks for once the user's sizes no longer fit a face's band, applied the
     * way the watch's `withTextFit` applies it, so the miniature stops growing the text where the
     * wrist does. [title] or [artist] false leaves that line alone (the artist taking the app mark
     * with it) - Ribbon's two lines have bands of their own.
     */
    private inline fun withTextFit(
            fit: Float,
            title: Boolean = true,
            artist: Boolean = true,
            block: () -> Unit
    ) {
        if (!(fit < 1f)) {
            block()
            return
        }
        val titleSpec = titleTypographySpec
        val artistSpec = artistTypographySpec
        val iconSpec = sourceIconTypographySpec
        if (title) titleTypographySpec = titleSpec.copy(scale = titleSpec.scale * fit)
        if (artist) {
            artistTypographySpec = artistSpec.copy(scale = artistSpec.scale * fit)
            sourceIconTypographySpec = iconSpec.copy(scale = iconSpec.scale * fit)
        }
        try {
            block()
        } finally {
            titleTypographySpec = titleSpec
            artistTypographySpec = artistSpec
            sourceIconTypographySpec = iconSpec
        }
    }

    private fun drawArtistLine(
            canvas: Canvas,
            text: String,
            x: Float,
            baselineY: Float,
            availWidth: Float,
            color: Int,
            designedSize: Float,
            designedTracking: Float = 0f,
            bold: Boolean = false,
            align: Paint.Align = Paint.Align.CENTER,
            /** Whether this face puts the playing app's mark before the line, as the watch does by
             *  placing SourceIconGlyph in the same Row. Off by default: the Metadata face's
             *  identity line and Verse's running head deliberately carry no glyph. */
            sourceGlyph: Boolean = false,
            /** The glyph's designed diameter, mirroring the size that face passes to
             *  SourceIconGlyph. Its own scale control is applied on top. */
            glyphSize: Float = designedSize * 1.25f,
            /** SourceIconGlyph's normal trailing spacer is .33 of the mark. Classic has a
             *  historical View margin of .28 of the artist text size, so it passes its own ratio. */
            glyphGapFraction: Float = .33f
    ) {
        val text = artistTypographySpec.case.apply(text)
        textPaint.typeface = artistTypeface(bold = bold)
        textPaint.textSize = artistTypographySpec.scaled(designedSize)
        val glyph = if (sourceGlyph && showSourceIcon) this.sourceGlyph else null
        val diameter = if (glyph != null) glyphSize * sourceIconTypographySpec.scale else 0f
        val gap = diameter * glyphGapFraction
        val glyphCenterY = baselineY - textPaint.textSize * .34f
        val rowTop = minOf(baselineY + textPaint.fontMetrics.ascent,
                if (glyph != null) glyphCenterY - diameter / 2f else baselineY)
        val rowBottom = maxOf(baselineY + textPaint.fontMetrics.descent,
                if (glyph != null) glyphCenterY + diameter / 2f else baselineY)
        // The user's block placement, resolved against this line's own depth. It used to be
        // applied only where the face designed a *centred* line, so a face that anchors its
        // artist to an edge (Split's panel, the Artist face's own block) opted out of the
        // override the watch was applying to it. blockLine normalises the band to its left edge
        // instead, so the designed anchor no longer decides whether the setting is honoured -
        // only where the line starts from when it is not.
        val line = blockLine(
                align,
                x,
                availWidth,
                top = if (face == "immersive") rowTop
                        else baselineY - artistTypographySpec.scaled(designedSize),
                bottom = if (face == "immersive") rowBottom else baselineY,
                fitToScreen = face == "immersive")
        @Suppress("NAME_SHADOWING") val align = line.align
        @Suppress("NAME_SHADOWING") val x = line.x
        @Suppress("NAME_SHADOWING") val availWidth = line.width
        textPaint.typeface = artistTypeface(bold = bold)
        textPaint.textSize = artistTypographySpec.scaled(designedSize)
        textPaint.textAlign = align
        textPaint.letterSpacing =
                if (artistTypographySpec.trackingEm == 0f) designedTracking
                else artistTypographySpec.trackingEm

        // The three modes are all single-line, so unlike the title this needs no wrap plan - only
        // a decision about the size and whether to ellipsize. "shrink" reduces the size until the
        // line fits and ellipsizes at the floor; "marquee" scrolls on the wrist, which a still
        // miniature cannot show, so it draws the line unellipsized and lets the caller's clip cut
        // it - the honest stand-in, since an ellipsis would claim text is being dropped when on
        // the watch it scrolls past.
        val textAvailWidth = (availWidth - diameter - gap).coerceAtLeast(1f)
        val fittingWidth = if (face == "immersive") textAvailWidth else availWidth
        val artistFits = { size: Float ->
            textPaint.textSize = size
            textPaint.measureText(text) <= fittingWidth
        }
        if (artistTextMode == "shrink" && !artistFits(textPaint.textSize)) {
            val designed = artistTypographySpec.scaled(designedSize)
            val floor = artistTypographySpec.scaled(shrinkFloor(designedSize, WatchTextSize.MIN_SP))
            textPaint.textSize = findFittingTextSize(text, fittingWidth, designed, floor) ?: floor
        } else {
            textPaint.textSize = artistTypographySpec.scaled(designedSize)
        }
        val ellipsizeArtist = artistTextMode != "marquee"

        // In one ink with the mark before it, for the middle that the two stand in.
        val ink = if (!artistHeld) color else lineOnCover(color, x, baselineY,
                minOf(textPaint.measureText(text) + diameter + gap, availWidth), CoverInk.Size.SMALL,
                free = artistShadowSpec.isNone)
        textPaint.color = artistAlpha(ink)

        if (glyph == null) {
            val label = if (ellipsizeArtist) ellipsize(text, availWidth) else text
            drawTrackTextBackdrop(canvas, artistBackdropSpec, label, x, baselineY)
            withTrackTextOutline(artistOutlineSpec) {
                canvas.drawText(label, x, baselineY, textPaint)
            }
            resetTrackTextPaint()
            return
        }
        // Glyph and line are one centred unit, the way the watch's Row lays them out - the glyph
        // emits its own trailing spacer there, so the gap keeps its proportion to the mark rather
        // than being a fixed inset that reads as misaligned once the mark is resized.
        val label = if (ellipsizeArtist) {
            ellipsize(text, textAvailWidth)
        } else text
        val textWidth = textPaint.measureText(label)
        val unit = diameter + gap + textWidth
        val left = when (align) {
            Paint.Align.LEFT -> x
            Paint.Align.RIGHT -> x - unit
            else -> x - unit / 2f
        }
        // `ArtistLineText` owns the artist typography opacity; SourceIconGlyph has a separate
        // opacity control and only inherits the face's designed tint. Passing textPaint.color
        // here multiplied the artist opacity into the icon too, unlike the watch's sibling Image.
        drawSourceGlyph(canvas, left + diameter / 2f, baselineY - textPaint.textSize * .34f,
                diameter, ink)
        val previousAlign = textPaint.textAlign
        textPaint.textAlign = Paint.Align.LEFT
        drawTrackTextBackdrop(
                canvas, artistBackdropSpec, label, left + diameter + gap, baselineY)
        withTrackTextOutline(artistOutlineSpec) {
            canvas.drawText(label, left + diameter + gap, baselineY, textPaint)
        }
        textPaint.textAlign = previousAlign
        resetTrackTextPaint()
    }

    /**
     * The playing app's mark, mirroring `FaceChrome.SourceIconGlyph`.
     *
     * A notification small icon is a flat white template, so it takes [tint] - the face's designed
     * colour, before the artist line's independent opacity - which is what makes it read as part
     * of that line instead of a foreign white blob. A launcher-icon fallback is real artwork and
     * is left untinted; both kinds then receive only the source-icon opacity. The rounded clip
     * matches the watch's .27 corner.
     */
    private fun drawSourceGlyph(
            canvas: Canvas,
            centerX: Float,
            centerY: Float,
            diameter: Float,
            tint: Int,
            /** .27 is the corner every face's inline mark uses. Split passes its own: a template
             *  there is left unclipped and only the launcher-icon fallback is rounded to a circle. */
            cornerFraction: Float = .27f
    ) {
        val glyph = sourceGlyph ?: return
        if (glyph.isRecycled || diameter <= 0f) return
        val half = diameter / 2f
        val rect = RectF(centerX - half, centerY - half, centerX + half, centerY + half)
        val corner = diameter * cornerFraction
        val saved = canvas.save()
        canvas.clipPath(Path().apply { addRoundRect(rect, corner, corner, Path.Direction.CW) })
        val alpha = (Color.alpha(tint) * sourceIconTypographySpec.alpha)
                .roundToInt().coerceIn(0, 255)
        if (sourceGlyphTintable) {
            bitmapPaint.colorFilter = PorterDuffColorFilter(
                    ColorUtils.setAlphaComponent(tint, 255), PorterDuff.Mode.SRC_IN)
        }
        bitmapPaint.alpha = alpha
        // SourceIconGlyph uses ContentScale.Fit on the watch. A notification mark can be
        // rectangular, so Crop (max) loses its edge pixels before this rounded clip runs.
        val scale = min(diameter / glyph.width, diameter / glyph.height)
        canvas.drawBitmap(glyph, Matrix().apply {
            setScale(scale, scale)
            postTranslate(
                    rect.centerX() - glyph.width * scale / 2f,
                    rect.centerY() - glyph.height * scale / 2f)
        }, bitmapPaint)
        bitmapPaint.colorFilter = null
        bitmapPaint.alpha = 255
        canvas.restoreToCount(saved)
    }

    /**
     * Typeface for non-player watch surfaces. The real Wear UI supplies the selected family to
     * menus and Queue (and applies it to the View-based Quick actions panel) only when
     * `wear_font_all_screens` is enabled. Keeping this separate from [titleTypeface] avoids
     * leaking title/artist weight, slant and tracking into list chrome.
     */
    private fun watchUiTypeface(bold: Boolean): Typeface? {
        if (!fontAllScreens) return if (bold) fontBold else fontRegular
        if (face in SceneFaces.KEYS && !WatchTypography.isFlexFont(wearFontKey)) {
            return scenes.fonts.typefaceFor(SceneFont(wearFontKey, if (bold) 700 else 400), text = "")
        }
        val base = WatchFontCatalog.previewTypefaceFor(context, wearFontKey)
        return WatchFontCatalog.styledTypefaceFor(context, base,
                if (bold) Typeface.BOLD else Typeface.NORMAL)
    }

    /** The shared catalog reuses each native Flex variant across frames and preview instances. */
    private fun flexPreviewTypeface(
            spec: WatchTypography.TextSpec,
            axes: WatchTypography.FlexAxes = flexAxesSpec
    ): Typeface? = WatchFontCatalog.flexTypefaceFor(context, spec, axes)

    /** Mirrors the watch's `styledClassicTypeface`: the identity weight (400) keeps the preview's
     *  designed bold/regular split, and any other weight uses the numeric API where available. */
    private fun styledPreviewTypeface(
            base: Typeface?,
            bold: Boolean,
            spec: WatchTypography.TextSpec
    ): Typeface? {
        if (base == null) return null
        if (spec.weight == 400) {
            val style = when {
                bold && spec.italic -> Typeface.BOLD_ITALIC
                bold -> Typeface.BOLD
                spec.italic -> Typeface.ITALIC
                else -> Typeface.NORMAL
            }
            return WatchFontCatalog.styledTypefaceFor(context, base, style)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return WatchFontCatalog.weightedTypefaceFor(context, base, spec.weight, spec.italic)
        }
        val style = when {
            spec.weight >= 600 && spec.italic -> Typeface.BOLD_ITALIC
            spec.weight >= 600 -> Typeface.BOLD
            spec.italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        return WatchFontCatalog.styledTypefaceFor(context, base, style)
    }

    /** [color] with the artist line's configured opacity applied. */
    private fun artistAlpha(color: Int): Int = Color.argb(
            artistTypographySpec.applyAlpha(Color.alpha(color)),
            Color.red(color), Color.green(color), Color.blue(color))

    /**
     * [color] with the track title's configured opacity applied, and its hue swapped for the user's
     * chosen title colour when there is one.
     *
     * Every title draw in the preview already funnels through here, so this is the one place the
     * substitution has to happen - and it keeps the *incoming* alpha, exactly as the watch's
     * FaceChrome.titleTextColor does, so a face that draws its title at .88 stays at .88.
     */
    private fun titleAlpha(color: Int): Int {
        val chosen = resolvedTitleColor()
        val base = if (chosen == null) {
            color
        } else {
            Color.argb(Color.alpha(color), Color.red(chosen), Color.green(chosen), Color.blue(chosen))
        }
        return Color.argb(
                titleTypographySpec.applyAlpha(Color.alpha(base)),
                Color.red(base), Color.green(base), Color.blue(base))
    }

    init {
        refresh()
    }

    /**
     * Previews a complete theme profile without applying it or writing any default preferences.
     *
     * This is the gallery entry point: it isolates the supplied settings from the user's active
     * appearance. [useLocalArtwork] is intentionally opt-in and affects only the in-memory cover
     * bitmap already supplied through [setNowPlaying]; it never exposes current title, artist,
     * timing, or queue data. [clearThemeProfile] restores the normal default-preference and
     * live-media preview.
     */
    fun setThemeProfile(profile: WatchThemeProfile, useLocalArtwork: Boolean = false) {
        themeProfile = profile
        themeProfileUsesLocalArtwork = useLocalArtwork
        candidateActive = false
        candidateKey = null
        candidateValue = null
        companionCandidates = emptyMap()
        focusedPreference = null
        surface = PreviewSurface.PLAYER
        readPreferenceSnapshot()
    }

    /**
     * Renders [surface] from the current profile or preference snapshot.
     *
     * This deliberately keeps [themeProfile] intact: a detail screen can switch between the
     * player, overlays and queue while looking at exactly the same uninstalled community theme.
     */
    fun showPreviewSurface(surface: PreviewSurface) {
        candidateActive = false
        candidateKey = null
        candidateValue = null
        companionCandidates = emptyMap()
        focusedPreference = null
        this.surface = surface
        readPreferenceSnapshot()
    }

    /** The end of a queue that scrolls, to show what the parts of [ExpressiveWindows] do. */
    fun showListsDemo() {
        listsDemo = true
        showPreviewSurface(PreviewSurface.QUEUE)
    }

    /** Enables the non-personal, fixed clock and animation phase used in a moderation thumbnail. */
    fun setModerationPreviewMode(enabled: Boolean) {
        moderationPreviewMode = enabled
        invalidate()
    }

    /**
     * Whether what moves on the watch moves here too. Off, the picture stands as it is and costs
     * nothing: for a page beside the one in front, or a preview behind another window.
     */
    var animated = true
        set(value) {
            if (field == value) return
            field = value
            if (value) invalidate()
        }

    /** Clears a profile supplied through [setThemeProfile] and returns to the active preferences. */
    fun clearThemeProfile() {
        themeProfile = null
        themeProfileUsesLocalArtwork = false
        refresh()
    }

    /** Selects the representative surface for a whole Watch tab section. */
    fun showSection(section: String) {
        candidateActive = false
        candidateKey = null
        candidateValue = null
        companionCandidates = emptyMap()
        focusedPreference = null
        surface = when (section) {
            "aod" -> PreviewSurface.AOD
            "panels" -> PreviewSurface.VOLUME
            "miniButtons" -> PreviewSurface.MINI_BUTTONS
            else -> PreviewSurface.PLAYER
        }
        readPreferenceSnapshot()
    }

    /** Shows the watch surface affected by [key]. [candidateValue] is a transient, non-persisted
     *  value used by open list/color/numeric dialogs, so the preview can update before Apply.
     *
     *  [companions] are other keys that picking [candidateValue] would also write - an album art
     *  style that brings its wash into the background stack, for one - so a picture of the
     *  choice shows what choosing it does rather than half of it. They apply only alongside a
     *  candidate. */
    @JvmOverloads
    fun showPreference(
            key: String,
            candidateValue: Any? = null,
            companions: Map<String, Any?> = emptyMap()
    ) {
        focusedPreference = key
        centerGuideVisible = key == MiscPreferences.WEAR_CENTER_TOUCH_SIZE.key
        removeCallbacks(hideCenterGuide)
        if (centerGuideVisible) postDelayed(hideCenterGuide, CenterTouchSize.PREVIEW_MS)
        candidateKey = key
        this.candidateValue = candidateValue
        candidateActive = candidateValue != null
        companionCandidates = if (candidateActive) companions else emptyMap()
        surface = surfaceForPreference(key)
        readPreferenceSnapshot()
    }

    /** Re-reads all watched preferences and redraws. Any dialog candidate is cleared because a
     *  refresh means the persisted source of truth has changed (or the view was resumed). */
    @JvmOverloads
    fun refresh(changedKey: String? = null) {
        candidateActive = false
        candidateKey = null
        candidateValue = null
        companionCandidates = emptyMap()
        if (changedKey != null) {
            focusedPreference = changedKey
            surface = surfaceForPreference(changedKey)
        }
        readPreferenceSnapshot()
    }

    /**
     * Re-reads everything after one edit of [changedKeys]. It turns to the screen they are about, and
     * stays where it is when they are about several, as after a reset.
     */
    fun refreshAfter(changedKeys: List<String>) = refresh(changedKeys.lastOrNull()
            ?.takeIf { changedKeys.map(::surfaceForPreference).distinct().size == 1 })

    /** Applies the real connected-watch geometry reported by WatchInfo. Invalid/incomplete
     *  dimensions use the same sample as a new preview. */
    @JvmOverloads
    fun setDeviceProfile(
            round: Boolean?,
            displayWidthPx: Int = 0,
            displayHeightPx: Int = 0,
            density: Float = 1f
    ) {
        screenGeometry = null
        deviceRound = round
        val size = PreviewWatchSize.from(displayWidthPx, displayHeightPx, density)
        deviceWidthDp = size.widthDp
        deviceHeightDp = size.heightDp
        useWatchCoverSide(min(displayWidthPx, displayHeightPx).coerceAtLeast(0))
        invalidate()
    }

    /**
     * Which panel the Panels editor currently has open, for the two controls that sit above its
     * tab rail and therefore belong to no single surface.
     *
     * Deliberately held here rather than passed at each call: five separate places route a key to
     * a surface (an interaction, a committed change, a page change, a restore, the enlarged
     * preview), and a parameter would have had to be remembered at all five, where the one that
     * forgot would be silently wrong.
     *
     * Never cleared, and it does not need to be: the only keys that read it exist on one page, and
     * the editor pushes the current tab every time that page renders.
     */
    private var pageWidePanelSurface: PreviewSurface? = null

    /** See [pageWidePanelSurface]. Null restores the fixed default. */
    fun setPanelEditorSurface(surface: PreviewSurface?) {
        if (pageWidePanelSurface == surface) return
        pageWidePanelSurface = surface
        if (focusedPreference in PanelEditorModel.pageWideKeys) {
            this.surface = surfaceForPreference(focusedPreference!!)
            readPreferenceSnapshot()
        }
    }

    private fun surfaceForPreference(key: String): PreviewSurface = when {
        // Shown on every tab of the Panels editor, so the surface they preview is whichever tab is
        // open - not a fixed one. Volume when nothing says otherwise, which is the first tab.
        key in PanelEditorModel.pageWideKeys ->
            pageWidePanelSurface ?: PreviewSurface.VOLUME
        key.startsWith("wear_aod_") || key == "ambient_album_art_opacity" ->
            PreviewSurface.AOD
        // The awake clock lives on the player surface; editing its prefs previews the player.
        key.startsWith("wear_clock_") -> PreviewSurface.PLAYER
        key == "wear_volume_style" || key == "wear_volume_layout" ||
                key == "wear_volume_color_mode" || key == "wear_volume_custom_color" ||
                key == "wear_volume_thickness" ->
            PreviewSurface.VOLUME
        // The resting progress ring is drawn on the player, not on the seek overlay, even though
        // the editor groups all three with the seek controls - so these preview the player on
        // purpose. wear_progress_gradient is listed with its two siblings rather than left to the
        // fallback below, so the grouping is stated instead of being true by coincidence.
        key == "wear_progress_style" || key == "wear_progress_layout" ||
                key == "wear_progress_gradient" || key == "wear_progress_weight" ->
            PreviewSurface.PLAYER
        key == "wear_seek_style" || key == "wear_seek_layout" -> PreviewSurface.SEEK
        key == "wear_quick_panel_style" || key == "wear_quick_panel_layout" ||
                key == "wear_quick_panel_source" || key == "wear_quick_panel_color_mode" ||
                key == "wear_quick_panel_custom_color" || key == "wear_up_next_pill_style" ||
                key == "wear_quick_panel_shortcut_cover" || key == "wear_quick_panel_blocks" ->
            PreviewSurface.QUICK_PANEL
        // queue_remote_artwork is declared on both settings screens and is not per-face, but on
        // the Watch tab it sits in the queue category beside the two rows above - editing it there
        // previewed the player, which is the one surface it has nothing to do with.
        key == "wear_queue_style" || key == "wear_list_row_size" ||
                key == "queue_remote_artwork" || key == "wear_queue_color_mode" ||
                key == "wear_queue_custom_color" || key == "wear_queue_row_shape" ||
                key == "wear_queue_cover_shape" || key == "wear_queue_dim_played" ->
            PreviewSurface.QUEUE
        key == "wear_lyrics_color_mode" || key == "wear_lyrics_custom_color" ->
            PreviewSurface.LYRICS
        key == "wear_font_all_screens" -> PreviewSurface.QUEUE
        // Each surface's own background previews on that surface, not on the shared one.
        key == "wear_volume_backdrop_style" -> PreviewSurface.VOLUME
        key == "wear_progress_backdrop_style" -> PreviewSurface.SEEK
        key == "wear_quick_panel_backdrop_style" -> PreviewSurface.QUICK_PANEL
        key == "wear_queue_backdrop_style" -> PreviewSurface.QUEUE
        key == "wear_lyrics_backdrop_style" -> PreviewSurface.LYRICS
        key.startsWith("screen_buttons_") || key == "wear_mini_buttons_mode" ->
            PreviewSurface.MINI_BUTTONS
        key == "wear_show_up_next_pill" -> PreviewSurface.PLAYER
        else -> PreviewSurface.PLAYER
    }

    /**
     * The mark an awake face draws while [playing] - pause when it is, play when it is not - as the
     * watch resolves it. The AOD miniatures keep their own fixed glyphs, as the watch's do.
     */
    private fun transportGlyphRes(playing: Boolean): Int =
            if (playing) TransportGlyphs.drawableFor(TransportMark.PAUSE, pauseIconChoice, face)
            else TransportGlyphs.drawableFor(TransportMark.PLAY, playIconChoice, face)

    private fun readPreferenceSnapshot() {
        stopColorTransition()
        useSample(fixedSample ?: SampleSongChoice.current(context))
        val previousAlbumBlur = albumBlurRadius
        val previousOverlayBlur = overlayArtRadius()

        val suppliedProfile = themeProfile
        if (suppliedProfile != null) {
            face = ThemeAppearance.normalizeBaseFace(suppliedProfile.baseFace)
            appearanceScope = ThemeAppearance.CUSTOM_SCOPE
        } else {
            val persistedContext = ThemeAppearance.resolve(prefs)
            face = ThemeAppearance.normalizeBaseFace(
                    candidateFor("wear_screen_face")?.toString() ?: persistedContext.baseFace)
            appearanceScope = if (FaceScopedPreferences.scopeFor(persistedContext) ==
                    ThemeAppearance.CUSTOM_SCOPE) {
                ThemeAppearance.CUSTOM_SCOPE
            } else {
                // While the layout dialog is open, its candidate should preview the candidate's own
                // built-in namespace before Android commits wear_screen_face.
                face
            }
        }
        expressiveSeekMode = readString("wear_expressive_seek_mode", "central")
        centerTouchScale = CenterTouchSize.scale(readInt(
                MiscPreferences.WEAR_CENTER_TOUCH_SIZE.key, CenterTouchSize.DEFAULT))
        transportStyle = readString(MiscPreferences.WEAR_TRANSPORT_STYLE.key, TransportColors.OWN)
        skipIconChoice = readString(MiscPreferences.WEAR_SKIP_ICON.key, TransportGlyphs.FOLLOW)
        playerControlsVisible = readBoolean("wear_classic_icons_visible", true)
        showTrackTitle = readBoolean("wear_show_track_title", true)
        showTrackArtist = readBoolean("wear_show_track_artist", true)
        showSourceIcon = readBoolean("wear_show_source_icon", true)
        internalProgressVisible = readBoolean("wear_internal_progress_visible", true)
        edgeProgressVisible = readBoolean("wear_edge_progress_visible", true)
        edgeSeekEnabled = readBoolean("wear_edge_seek_enabled", true)
        screenTheme = readString("wear_screen_theme", "default")
        playIconChoice = readString(MiscPreferences.WEAR_PLAY_ICON.key, TransportGlyphs.FOLLOW)
        pauseIconChoice = readString(MiscPreferences.WEAR_PAUSE_ICON.key, TransportGlyphs.FOLLOW)
        wearFontKey = readString("wear_font", "google_sans")
        fontAllScreens = readBoolean("wear_font_all_screens", false)
        wearTitleFontKey = readString("wear_title_font", WatchTypography.TITLE_FONT_FOLLOW)
        wearArtistFontKey = readString("wear_artist_font", WatchTypography.ARTIST_FONT_FOLLOW)
        wearClockFontKey = readString("wear_clock_font", WatchTypography.CLOCK_FONT_FOLLOW)
        wearLyricsFontKey = readString("wear_lyrics_font", WatchTypography.LYRICS_FONT_FOLLOW)
        wearTrackTimeFontKey = readString(
                "wear_track_time_font", WatchTypography.TRACK_TIME_FONT_FOLLOW)
        countdownTitlePosition = readString("wear_countdown_title_position", "left")
        countdownArtistPosition = readString("wear_countdown_artist_position", "right")
        countdownDrain = readBoolean("wear_countdown_drain", true)
        acousticStrings = readBoolean("wear_acoustic_strings", true)
        sceneGround = readBoolean("wear_scene_ground", true)
        sceneDetails = readBoolean("wear_scene_details", true)
        timeCount = TrackTimeFormat.Count.fromPreference(readString("wear_track_time_count", "design"))
        val squareBefore = PlayerBackgroundStyle.fromPreference(artStyle).squareCornerRadiusFraction != null
        artStyle = readString("album_art_style", "cover")
        // A square style sends the watch the whole cover rather than a crop, so the colours are
        // read from other pixels there too.
        if (nowPlayingSource != null && squareBefore !=
                (PlayerBackgroundStyle.fromPreference(artStyle).squareCornerRadiusFraction != null)) {
            extractLiveAccent()
        }
        artFilter = readString("album_art_filter", "none")
        accentFloor = AccentFloorStyle.fromPreference(
                readString("wear_accent_floor", AccentFloorStyle.DEFAULT.preferenceValue))
        accentFloorColorMode = readString("wear_accent_floor_color_mode", "album")
        accentFloorCustomColor = readString("wear_accent_floor_custom_color", "")
        splitPanel = SplitPanelStyle.fromPref(
                readString("wear_split_panel", SplitPanelStyle.DEFAULT.preferenceValue))
        albumBlurRadius = readInt("album_art_blur_radius", 35).coerceIn(5, 120)
        coverTreatment = CoverTreatment.resolve(
                PlayerBackgroundStyle.fromPreference(artStyle), artFilter, albumBlurRadius.toFloat())
        dimArt = readBoolean("dim_album_art", true)
        dimStrength = readInt("album_art_dim_strength", 80).coerceIn(0, SHADING_MAX_PERCENT)
        playerShadingStyle = PlayerShadingStyle.fromPreference(
                readString("wear_player_shading_style", "follow"))
        // Mirror the watch: numeric percentage is the live source; a legacy named level migrates
        // in only when the user never touched the numeric slider (see resolveShadingMultiplier).
        val hasNumericShading = candidateFor("album_art_dim_strength") != null ||
                if (suppliedProfile != null) {
                    suppliedProfile.settings["album_art_dim_strength"] is WatchThemeValue.Number
                } else {
                    prefs.contains(effectiveKey("album_art_dim_strength"))
                }
        val hasNamedShading = candidateFor("wear_player_shading_intensity") != null ||
                if (suppliedProfile != null) {
                    suppliedProfile.settings["wear_player_shading_intensity"] is WatchThemeValue.Text
                } else {
                    prefs.contains(effectiveKey("wear_player_shading_intensity"))
                }
        val shadingPercent = if (!hasNumericShading && hasNamedShading) {
            PlayerShadingIntensity.percentFor(readString("wear_player_shading_intensity", "balanced"))
        } else {
            dimStrength
        }
        playerShadingIntensity = shadingPercent.coerceIn(0, SHADING_MAX_PERCENT) / 100f
        // After every value it is composed from. Split is told its base treatment never reaches
        // the screen - drawSplitPlayer paints an opaque two-band backdrop over the shared layer.
        backgroundLayers = BackgroundLayerStack.resolve(
                raw = readString("wear_background_layers", ""),
                background = PlayerBackgroundStyle.fromPreference(artStyle),
                dimEnabled = dimArt,
                dimPercent = shadingPercent.coerceIn(0, SHADING_MAX_PERCENT),
                shading = playerShadingStyle,
                shadingColor = BackgroundLayerColor.fromPreference(shadingColorMode),
                floor = accentFloor,
                floorColor = BackgroundLayerColor.fromPreference(accentFloorColorMode),
                baseWashDrawn = face !in BackgroundLayerStack.SELF_BACKDROP_FACES)
                .resolveLayers(
                        shadeColor = ::layerShadingColor,
                        floorColor = ::layerFloorColor)
        shadingColorMode = readString("wear_shading_color_mode", "black")
        shadingCustomColor = readString("wear_shading_custom_color", "")
        albumArtFade = readBoolean("wear_album_art_fade", true)
        overlayBlurRadius = readInt("overlay_blur_radius", 35).coerceIn(5, 120)
        overlayBackdropStyle = readString("wear_overlay_backdrop_style", "follow")
        volumeBackdropStyle = readString(
                "wear_volume_backdrop_style", OverlayBackdropResolver.SHARED)
        progressBackdropStyle = readString(
                "wear_progress_backdrop_style", OverlayBackdropResolver.SHARED)
        quickPanelBackdropStyle = readString(
                "wear_quick_panel_backdrop_style", OverlayBackdropResolver.SHARED)
        queueBackdropStyle = readString(
                "wear_queue_backdrop_style", OverlayBackdropResolver.SHARED)
        lyricsBackdropStyle = readString(
                "wear_lyrics_backdrop_style", OverlayBackdropResolver.SHARED)
        colorTreatment = readColorTreatment()
        normalColor = readString("wear_normal_color", "")
        normalColorMulti = readBoolean("wear_normal_color_multi", true)
        colorModifier = readString("wear_color_modifier", "none")
        colorHueShift = readInt("wear_color_hue_shift", 0).toFloat()
        albumAccentSource = readString(
                "wear_album_accent_source", AlbumAccentSource.BALANCED_VALUE)

        // Read through the preview's own candidate-aware readers rather than WatchTypography's
        // SharedPreferences accessors, so an option being previewed live (before Android commits
        // it) shows up here the way every other appearance preference does.
        titleTypographySpec = WatchTypography.TextSpec(
                weight = WatchTypography.normalizeWeight(readInt("wear_title_font_weight", 400)),
                italic = face == "aurora" || readBoolean("wear_title_font_italic", false),
                scale = WatchTypography.normalizeScale(readInt("wear_title_font_scale", 100)),
                alpha = WatchTypography.normalizeOpacity(readInt("wear_title_font_opacity", 100)),
                trackingEm = WatchTypography.normalizeTracking(readInt("wear_title_font_tracking", 0)),
                case = TextCase.fromPreference(readString("wear_title_text_case", "normal")))
        artistTypographySpec = WatchTypography.TextSpec(
                weight = WatchTypography.normalizeWeight(readInt("wear_artist_font_weight", 400)),
                italic = readBoolean("wear_artist_font_italic", false),
                scale = WatchTypography.normalizeScale(readInt("wear_artist_font_scale", 100)),
                alpha = WatchTypography.normalizeOpacity(readInt("wear_artist_font_opacity", 100)),
                trackingEm = WatchTypography.normalizeTracking(readInt("wear_artist_font_tracking", 0)),
                case = TextCase.fromPreference(readString("wear_artist_text_case", "normal")))
        trackTimeTypographySpec = WatchTypography.TextSpec(
                weight = WatchTypography.normalizeWeight(readInt("wear_track_time_font_weight", 400)),
                italic = readBoolean("wear_track_time_font_italic", false),
                scale = WatchTypography.normalizeScale(readInt("wear_track_time_font_scale", 100)),
                alpha = WatchTypography.normalizeOpacity(readInt("wear_track_time_font_opacity", 100)),
                trackingEm = WatchTypography.normalizeTracking(
                        readInt("wear_track_time_font_tracking", 0)))
        sourceIconTypographySpec = WatchTypography.IconSpec(
                scale = WatchTypography.normalizeScale(readInt("wear_source_icon_scale", 100)),
                alpha = WatchTypography.normalizeOpacity(readInt("wear_source_icon_opacity", 100)))
        // Alpha stays at identity: the clock's opacity lives in wear_clock_opacity and is already
        // baked into resolveClock, exactly as WatchTypography.clockSpec does on the watch.
        clockTypographySpec = WatchTypography.TextSpec(
                weight = WatchTypography.normalizeWeight(readInt("wear_clock_font_weight", 400)),
                italic = readBoolean("wear_clock_font_italic", false),
                scale = WatchTypography.normalizeScale(readInt("wear_clock_font_scale", 100)),
                alpha = 1f,
                trackingEm = WatchTypography.normalizeTracking(readInt("wear_clock_font_tracking", 0)))
        fun readFlexAxes(prefix: String) = WatchTypography.FlexAxes(
                width = readInt("${prefix}_width", 100)
                        .toFloat().coerceIn(WatchTypography.FLEX_WIDTH_MIN, WatchTypography.FLEX_WIDTH_MAX),
                opticalSize = readInt("${prefix}_optical_size", 18)
                        .toFloat().coerceIn(
                                WatchTypography.FLEX_OPTICAL_SIZE_MIN, WatchTypography.FLEX_OPTICAL_SIZE_MAX),
                grade = readInt("${prefix}_grade", 0)
                        .toFloat().coerceIn(WatchTypography.FLEX_GRADE_MIN, WatchTypography.FLEX_GRADE_MAX),
                roundness = readInt("${prefix}_roundness", 0)
                        .toFloat().coerceIn(
                                WatchTypography.FLEX_ROUNDNESS_MIN, WatchTypography.FLEX_ROUNDNESS_MAX))
        flexAxesSpec = readFlexAxes("wear_font_flex")
        titleFlexAxesSpec = readFlexAxes("wear_title_font_flex")
        artistFlexAxesSpec = readFlexAxes("wear_artist_font_flex")
        clockFlexAxesSpec = readFlexAxes("wear_clock_font_flex")
        lyricsFlexAxesSpec = readFlexAxes("wear_lyrics_font_flex")
        trackTimeFlexAxesSpec = readFlexAxes("wear_track_time_font_flex")
        titleColorMode = readString(
                "wear_title_color_mode", MiscPreferences.TITLE_COLOR_FACE_DEFAULT)
        titleCustomColor = readString("wear_title_custom_color", "")
        titleAdaptiveContrast = readBoolean("wear_title_adaptive_contrast", MiscPreferences.WEAR_TITLE_ADAPTIVE_CONTRAST.defaultValue)
        artistMode = readString("wear_artist_color_mode", "follow")
        artistCustom = readString("wear_artist_custom_color", "")
        artistDesaturated = readBoolean("wear_artist_desaturated", false)
        artistAdaptiveContrast = readBoolean("wear_artist_adaptive_contrast", MiscPreferences.WEAR_ARTIST_ADAPTIVE_CONTRAST.defaultValue)
        clockAdaptiveContrast = readBoolean("wear_clock_adaptive_contrast", MiscPreferences.WEAR_CLOCK_ADAPTIVE_CONTRAST.defaultValue)
        carouselCardShape = readString("wear_carousel_card_shape", "rounded")
        noteCoverShape = readString("wear_note_cover_shape", "circle")
        noteShowCover = readBoolean("wear_note_show_cover", true)
        titleCentered = readBoolean("wear_title_centered", false)
        // Through the same support registry the watch reads them through, and for the same reason:
        // the picker hides the row, but a stored value still arrives from a backup, a published
        // theme or an older build, and a miniature that acted on one the wrist ignores would be
        // lying in the one screen built to show what a setting does.
        textBlockAlign = TextBlockPlacementSupport.resolveAlign(
                face, TextBlockAlign.fromPref(readString("wear_text_block_align", "follow")))
        textBlockPosition = TextBlockPlacementSupport.resolvePosition(
                face, TextBlockPosition.fromPref(readString("wear_text_block_position", "follow")))
        chatCoverShape = readString("wear_chat_cover_shape", "circle")
        coverShapeValue = readString("wear_cover_shape", CoverCut.AS_DESIGNED)
        chatShowCover = readBoolean("wear_chat_show_cover", true)
        metadataCoverShape = readString("wear_metadata_cover_shape", "rounded")
        metadataShowCover = readBoolean("wear_metadata_show_cover", true)
        progressGradientEnabled = readBoolean("wear_progress_gradient", true)
        progressMode = readString("wear_progress_color_mode", "follow")
        progressCustom = readString("wear_progress_custom_color", "")
        progressDesaturated = readBoolean("wear_progress_desaturated", false)
        volumeColorMode = readString("wear_volume_color_mode", "follow")
        volumeCustomColor = readString("wear_volume_custom_color", "")
        quickPanelColorMode = readString("wear_quick_panel_color_mode", "follow")
        quickPanelCustomColor = readString("wear_quick_panel_custom_color", "")
        lyricsColorMode = readString("wear_lyrics_color_mode", "follow")
        lyricsCustomColor = readString("wear_lyrics_custom_color", "")
        queueColorMode = readString("wear_queue_color_mode", "follow")
        queueCustomColor = readString("wear_queue_custom_color", "")
        val globalTone = ColorModifier.fromPreference(colorModifier)
        titleColorModifier = ColorModifier.resolveElement(
                readString("wear_title_color_modifier", ColorModifier.FOLLOW), globalTone)
        artistColorModifier = ColorModifier.resolveElement(
                readString("wear_artist_color_modifier", ColorModifier.FOLLOW), globalTone)
        clockColorModifier = ColorModifier.resolveElement(
                readString("wear_clock_color_modifier", ColorModifier.FOLLOW), globalTone)
        progressStyle = readString("wear_progress_style", "solid")
        progressLayout = readString("wear_progress_layout", "edge")
        progressWeight = readGlobalString("wear_progress_weight", "regular")
        trackTimeMode = readString("wear_track_time_mode", "always")
        seekMarker = readString("wear_seek_marker", "drag")
        titleShadowSpec = TextShadowSpec(
                style = TextShadowStyle.fromPreference(
                        readString("wear_title_shadow_style", "none")),
                colorMode = TextShadowColorMode.fromPreference(
                        readString("wear_title_shadow_color_mode", "black")),
                customColor = readString("wear_title_shadow_custom_color", ""),
                strengthPercent = readInt("wear_title_shadow_strength", 100))
        artistShadowSpec = TextShadowSpec(
                style = TextShadowStyle.fromPreference(
                        readString("wear_artist_shadow_style", "none")),
                colorMode = TextShadowColorMode.fromPreference(
                        readString("wear_artist_shadow_color_mode", "black")),
                customColor = readString("wear_artist_shadow_custom_color", ""),
                strengthPercent = readInt("wear_artist_shadow_strength", 100))
        titleOutlineSpec = TextOutlineSpec(
                style = TextOutlineStyle.fromPreference(
                        readString("wear_title_outline_style", "none")),
                colorMode = TextShadowColorMode.fromPreference(
                        readString("wear_title_outline_color_mode", "black")),
                customColor = readString("wear_title_outline_custom_color", ""))
        artistOutlineSpec = TextOutlineSpec(
                style = TextOutlineStyle.fromPreference(
                        readString("wear_artist_outline_style", "none")),
                colorMode = TextShadowColorMode.fromPreference(
                        readString("wear_artist_outline_color_mode", "black")),
                customColor = readString("wear_artist_outline_custom_color", ""))
        titleBackdropSpec = TextBackdropSpec(
                style = TextBackdropStyle.fromPreference(
                        readString("wear_title_text_bg_style", "none")),
                colorMode = TextShadowColorMode.fromPreference(
                        readString("wear_title_text_bg_color_mode", "black")),
                customColor = readString("wear_title_text_bg_custom_color", ""),
                opacityPercent = readInt("wear_title_text_bg_opacity", 100))
        artistBackdropSpec = TextBackdropSpec(
                style = TextBackdropStyle.fromPreference(
                        readString("wear_artist_text_bg_style", "none")),
                colorMode = TextShadowColorMode.fromPreference(
                        readString("wear_artist_text_bg_color_mode", "black")),
                customColor = readString("wear_artist_text_bg_custom_color", ""),
                opacityPercent = readInt("wear_artist_text_bg_opacity", 100))
        titleTextMode = readString("wear_title_text_mode", "smart")
        artistTextMode = readString("wear_artist_text_mode", "static")
        albumArtSource = AlbumArtSource.fromPref(readString("wear_album_art_source", "local"))
        alwaysShowTime = readBoolean("always_show_time", false)
        clockColorMode = readString("wear_clock_color_mode", "white")
        clockCustomColor = readString("wear_clock_custom_color", "")
        clockOpacity = readInt("wear_clock_opacity", 60).coerceIn(10, 100)

        aodStyle = readString("wear_aod_style", "follow")
        aodColorMode = readString("wear_aod_color_mode", "white")
        aodCustomColor = readString("wear_aod_custom_color", "")
        aodIntensity = readInt("wear_aod_intensity", 100).coerceIn(20, 100)
        aodShowTransport = readBoolean("wear_aod_show_transport", true)
        aodShowProgress = readBoolean("wear_aod_show_progress", true)
        aodShowPills = readBoolean("wear_aod_show_pills", true)
        aodShowMiniButtons = readBoolean("wear_aod_show_mini_buttons", false)
        aodShowArt = readBoolean("wear_aod_show_art", true)
        aodArtTreatment = AodArtTreatment.fromPreference(
                readString("wear_aod_art_treatment", AodArtTreatment.BLUR.preferenceValue))
        ambientArtOpacity = readInt("ambient_album_art_opacity", 55).coerceIn(20, 100)
        aodShowClock = readBoolean("wear_aod_show_clock", true)
        aodShowDate = readBoolean("wear_aod_show_date", false)
        aodShowBattery = readBoolean("wear_aod_show_battery", false)
        aodShowTrackInfo = readBoolean("wear_aod_show_track_info", true)

        volumeStyle = readString("wear_volume_style", "glass")
        volumeLayout = readString("wear_volume_layout", "edge")
        volumeThickness = readGlobalInt("wear_volume_thickness", MeterShape.THICKNESS_DEFAULT)
                .coerceIn(MeterShape.THICKNESS_MIN, MeterShape.THICKNESS_MAX)
        seekStyle = readString("wear_seek_style", "plain")
        seekLayout = readString("wear_seek_layout", "edge")
        quickPanelSource = readString("wear_quick_panel_source", "manual")
        quickPanelBlocksRaw = readString("wear_quick_panel_blocks", "")
        quickPanelShortcutCover = readBoolean("wear_quick_panel_shortcut_cover", false)
        quickPanelStyle = readString("wear_quick_panel_style", "glass")
        upNextPillStyle = readString("wear_up_next_pill_style", "follow")
        showUpNextPill = readBoolean("wear_show_up_next_pill", false)
        quickPanelLayout = readString("wear_quick_panel_layout", "stacked")
        queueStyle = readString("wear_queue_style", "glass")
        queueRowShape = readString(
                MiscPreferences.WEAR_QUEUE_ROW_SHAPE.key,
                MiscPreferences.WEAR_QUEUE_ROW_SHAPE.defaultValue)
        queueCoverShape = readString(
                MiscPreferences.WEAR_QUEUE_COVER_SHAPE.key,
                MiscPreferences.WEAR_QUEUE_COVER_SHAPE.defaultValue)
        quickPanelCoverCorners = QueueAppearance.resolve(quickPanelStyle, null, queueCoverShape).coverCorners
        queueDimPlayed = readGlobalBoolean("wear_queue_dim_played", false)
        listRowSize = readString("wear_list_row_size", "normal")
        windowPieces = ExpressiveWindows.read { readGlobalBoolean(it.key, it.defaultValue) }

        buttonsCurveStyle = readString("screen_buttons_curve_style", MiniButtonPlacement.ARC.value)
        buttonsBgStyle = readString("screen_buttons_bg_style", "glass")
        buttonsShape = readString("screen_buttons_shape", "pill")
        buttonsOpacity = readInt("screen_buttons_opacity", 100).coerceIn(0, 100)
        miniButtonsMode = readString("wear_mini_buttons_mode", ActivityVisibility.ALWAYS)


        if (albumBlurRadius != previousAlbumBlur || overlayArtRadius() != previousOverlayBlur) {
            clearSampleBlurs()
            clearLiveBlurs()
        }
        // The live accent is extracted once per bitmap, so a changed accent *source* would
        // otherwise not show until the track changed - the preview would keep reporting the colour
        // the previous source picked, which is exactly the setting the user is watching.
        if (!usesSyntheticGalleryMedia() && albumAccentSource != liveAccentSource) {
            extractLiveAccent()
        } else if (!usesSyntheticGalleryMedia()) {
            // Switching to Material You on the same cover needs the seed nobody extracted yet.
            updateLiveMaterialSeed()
        }
        invalidate()
    }

    /** Whether any colour setting selects a treatment the Material engine draws, with the accent
     *  source on Balanced - mirrors the watch's `PanelAppearanceResolver.materialSeedNeeded`. */
    private fun materialSeedWanted(): Boolean = seedSourceIsBalanced() &&
            SurfaceColorTreatment.needsMaterialSeed(listOf(
                    colorTreatment, titleColorMode, artistMode, progressMode, volumeColorMode,
                    quickPanelColorMode, lyricsColorMode, queueColorMode))

    /** "Most vibrant" asks for Palette's vibrant swatch instead of Android's choice of colour, so
     *  the Material engine builds from [rawAlbumAccent] and no seed is read. */
    private fun seedSourceIsBalanced(): Boolean =
            AlbumAccentSource.fromPreference(albumAccentSource) == AlbumAccentSource.BALANCED

    private fun updateLiveMaterialSeed() {
        if (materialSeedWanted()) readLiveMaterialSeed()
    }

    private fun readLiveMaterialSeed(): Int? {
        if (liveMaterialSeed == null) liveMaterialSeed = coverReading(needSeed = true)?.seed
        return liveMaterialSeed
    }

    private fun coverReading(needSeed: Boolean): PreviewColorCache.Reading? {
        val source = nowPlayingSource ?: return null
        val square = PlayerBackgroundStyle.fromPreference(artStyle).squareCornerRadiusFraction != null
        val accent = AlbumAccentSource.fromPreference(albumAccentSource)
        return liveColors.read(source, watchCoverSidePx, square, accent, needSeed) {
            readColors(source, square) { picture ->
                PreviewColorCache.Reading(WatchAlbumColors.read(picture, accent),
                        if (needSeed) AlbumSeedExtraction.seedOf(picture) else null, needSeed)
            }
        }
    }

    /**
     * Runs [read] on the picture the album colours come from: the very picture the watch reads
     * them from ([WatchCoverPicture]), whatever size this view is drawn at. Read from the drawn
     * crop, a small picture, a large preview and a view not yet measured each read other pixels,
     * and one cover came out olive in one and lavender in the next. Reading the phone's own
     * full-quality crop was not enough either: on a cover with almost no colour, the compression
     * the cover goes through on its way to the watch moves enough pixels to change which swatch
     * wins, and a dark grey-green cover was olive here and mint on the wrist.
     */
    private fun <T> readColors(source: Bitmap, square: Boolean, read: (Bitmap) -> T): T {
        val picture = WatchCoverPicture.of(source, watchCoverSidePx, square)
        return try {
            read(picture)
        } finally {
            if (picture !== source) picture.recycle()
        }
    }

    private fun useWatchCoverSide(side: Int) {
        if (side == watchCoverSidePx) return
        watchCoverSidePx = side
        if (nowPlayingSource != null) extractLiveAccent()
    }

    /** The seed the Material You treatment reads; null where [rawAlbumAccent] is the seed, as on a
     *  watch that read none. */
    private fun rawMaterialSeed(): Int? =
            when {
                !seedSourceIsBalanced() -> null
                showsSampleCover() -> if (materialSeedWanted()) sampleReading(needSeed = true).seed else null
                else -> liveMaterialSeed
            }

    /**
     * The Material seed of the cover on show for the treatment picker, read now if nothing needed
     * it before - the picker draws a Material You row whatever is currently selected.
     */
    fun currentMaterialSeed(): Int? = when {
        !seedSourceIsBalanced() -> null
        showsSampleCover() -> sampleReading(needSeed = true).seed
        else -> readLiveMaterialSeed()
    }

    /**
     * Feeds the preview the phone's actual current track (album art, title, artist from the
     * active media session) so it mirrors what the watch is really showing right now. Any null
     * piece falls back to the built-in sample. Passing the same art instance again is cheap -
     * scaling and palette extraction only rerun when the bitmap changes.
     */
    /**
     * The mark of the app currently playing, as the watch's faces draw it beside the artist line.
     *
     * [tintable] must describe [glyph] rather than being assumed: a notification small icon is a
     * flat white template and has to take the artist colour, while a launcher-icon fallback is real
     * artwork and must be left alone. Null clears it, which is also what a face shows before the
     * phone has learned that app's glyph - the same state the watch is in.
     */
    fun setSourceGlyph(glyph: Bitmap?, tintable: Boolean) {
        if (glyph === sourceGlyph && tintable == sourceGlyphTintable) return
        sourceGlyph = glyph
        sourceGlyphTintable = tintable
        invalidate()
    }

    /** [fromSample] says that a sample song was on show over this one, so the colours fade back. */
    fun setNowPlaying(art: Bitmap?, title: String?, artist: String?, fromSample: Boolean = false) {
        nowPlayingTitle = title?.takeIf { it.isNotBlank() }
        nowPlayingArtist = artist?.takeIf { it.isNotBlank() }
        if (art !== nowPlayingSource) {
            changeCover(fade = art != null && (nowPlayingSource != null || fromSample)) {
                nowPlayingSource = art
                rebuildLiveArt()
                extractLiveAccent()
            }
        }
        invalidate()
    }

    /**
     * Turns to the sample song chosen for every preview ([SampleSongChoice]), as if the song had
     * changed: cover, title, artist, time, colours and the next song together. A live song given
     * to [setNowPlaying] still covers it, so whoever shows a sample over one takes that off too.
     */
    fun showChosenSample() {
        changeCover(fade = true) {
            nowPlayingSource = null
            nowPlayingTitle = null
            nowPlayingArtist = null
            useSample(fixedSample ?: SampleSongChoice.current(context))
            rebuildLiveArt()
            extractLiveAccent()
        }
        invalidate()
    }

    /** Runs [change], which puts another cover on show, and lets the colours follow it softly. */
    private inline fun changeCover(fade: Boolean, change: () -> Unit) {
        val fades = fade && isShown && isAttachedToWindow &&
                windowVisibility == VISIBLE && surface == PreviewSurface.PLAYER &&
                !moderationPreviewMode && !usesSyntheticGalleryMedia() &&
                prefs.getBoolean(MiscPreferences.WEAR_ALBUM_COLOR_FADE.key, true)
        val from = if (fades) globalTriad() else null
        stopColorTransition()
        change()
        if (from == null) return
        val target = globalTriad()
        if (from != target) colorTransition.start { fraction ->
            changingTriad = if (fraction >= 1f) null else AlbumColorMotion.blend(from, target, fraction)
            invalidate()
        }
    }

    /**
     * Live playback state driving the dynamic parts of the preview - the progress ring, the
     * track time line and the play/pause presentation. The owning fragment ticks this every
     * 500ms while music plays (same cadence as the watch's position ticker), so the ring and
     * time advance in real time. A non-positive [durationMs] falls back to the fixed sample
     * progress; [playing] null resets to the sample "playing" state.
     */
    fun setPlayback(playing: Boolean?, positionMs: Long, durationMs: Long) {
        livePlaying = playing
        livePositionMs = positionMs
        liveDurationMs = durationMs
        if (surface == PreviewSurface.PLAYER ||
                surface == PreviewSurface.MINI_BUTTONS ||
                surface == PreviewSurface.AOD) {
            invalidate()
        }
    }

    /** The actions menu, as the favourites and full-list blocks would list it. */
    internal fun setMenuEntries(entries: List<PreviewMenuEntry>) {
        menuEntries = entries
        invalidate()
    }

    /** Keep the exact watch and edit that were visible on tap. Only the canvas gets bigger. */
    internal fun mirrorPreview(source: WatchPreviewView) {
        copyLiveContentFrom(source)
        val key = source.focusedPreference
        if (key == null) {
            showPreviewSurface(source.currentSurface)
        } else {
            showPreference(key, source.candidateValue.takeIf { source.candidateActive }, source.companionCandidates)
        }
    }

    /**
     * Takes what [source] shows that no preference holds - the song, the playback position, the
     * button icons, the app's mark, the watch - so a picker's large preview starts as the docked
     * one is.
     */
    internal fun copyLiveContentFrom(source: WatchPreviewView) {
        screenGeometry = null
        deviceRound = source.deviceRound
        deviceWidthDp = source.deviceWidthDp
        deviceHeightDp = source.deviceHeightDp
        useWatchCoverSide(source.watchCoverSidePx)
        miniButtonIcons = source.miniButtonIcons
        quadrantIcons = source.quadrantIcons
        centerIcon = source.centerIcon
        quickPanelIcons = source.quickPanelIcons
        menuEntries = source.menuEntries
        pageWidePanelSurface = source.pageWidePanelSurface
        setSourceGlyph(source.sourceGlyph, source.sourceGlyphTintable)
        setPlayback(source.livePlaying, source.livePositionMs, source.liveDurationMs)
        setNowPlaying(source.nowPlayingSource, source.nowPlayingTitle, source.nowPlayingArtist)
        invalidate()
    }

    /** Real mini-button and quadrant icons from the currently active action config. */
    internal fun setButtonIcons(icons: PreviewButtonIcons) {
        miniButtonIcons = icons.miniButtons
        quadrantIcons = icons.quadrants
        centerIcon = icons.center
        quickPanelIcons = icons.quickPanel
        invalidate()
    }

    private fun isPlayingShown(): Boolean {
        if (focusedPreference == "wear_track_time_mode") {
            return trackTimeMode != "paused"
        }
        // The play mark is drawn only while paused and the pause mark only while playing, so each
        // picker shows the state in which its own mark is on screen - otherwise every play glyph
        // previewed the pause one and the picker looked broken.
        if (focusedPreference == MiscPreferences.WEAR_PLAY_ICON.key) return false
        if (focusedPreference == MiscPreferences.WEAR_PAUSE_ICON.key) return true
        // Glass in both tones has its dark one only while the music plays.
        if (focusedPreference == MiscPreferences.WEAR_TRANSPORT_STYLE.key) return true
        // A public profile always keeps the sample playback state. The optional detail-only cover
        // is deliberately visual-only: it must not turn a community preview into a disclosure of
        // the person's current playback state.
        return if (themeProfile != null) true else livePlaying ?: true
    }

    private fun progressFraction(): Float = if (
            themeProfile == null &&
            (surface == PreviewSurface.PLAYER ||
                    surface == PreviewSurface.MINI_BUTTONS ||
                    surface == PreviewSurface.AOD) && liveDurationMs > 0
    ) {
        (livePositionMs.toFloat() / liveDurationMs).coerceIn(0f, 1f)
    } else {
        SAMPLE_PROGRESS
    }

    /** The `1:07 / 3:12` readout of most faces, or what the user chose instead - as the watch's
     * `faceTrackTime` writes it, through the same [TrackTimeFormat.readout]. */
    private fun timeText(): String = previewTrackTime(TrackTimeFormat.Count.ELAPSED_WITH_LENGTH)

    /** Chat's voice-note timestamp and Verse's running time are elapsed time only on the wrist, so
     * reusing [timeText] for them added a duration the watch never shows. */
    private fun elapsedTimeText(): String = previewTrackTime(TrackTimeFormat.Count.ELAPSED)

    private fun previewTrackTime(drawn: TrackTimeFormat.Count): String {
        val live = themeProfile == null && liveDurationMs > 0
        return TrackTimeFormat.readout(timeCount,
                if (live) livePositionMs.coerceAtLeast(0) else samplePositionMs,
                if (live) liveDurationMs else sampleSong.durationMs, drawn)
    }

    /** Mirrors the watch's WEAR_TRACK_TIME_MODE handling against the shown playing state. */
    private fun trackTimeVisible(): Boolean = when (trackTimeMode) {
        "never" -> false
        "playing" -> isPlayingShown()
        "paused" -> !isPlayingShown()
        else -> true
    }

    /** Called when the owner has stopped and will feed the current song again on start. */
    internal fun releaseArtwork() {
        stopColorTransition()
        previewIcons.evictAll()
        nowPlayingSource = null
        rebuildLiveArt()
        extractLiveAccent()
        forgetSampleArt()
        composedBackdropCache = null
        if (scenePreview.isInitialized()) scenes.clearArtwork()
        if (glassPreview.isInitialized()) glass.clearArtwork()
        invalidate()
    }

    private fun rebuildLiveArt() {
        composedBackdropKey = null
        faceArt = null
        faceArtSource = null
        panelBlurSource = null
        panelBlur = null
        pixelArt = null
        pixelSource = null
        recycleOwned(liveArt)
        clearLiveBlurs()
        // The frosted copy is derived from liveArt, so it dies with it.
        recycleOwned(frostedPreviewArt)
        frostedPreviewArt = null
        frostedPreviewSource = null
        liveArt = null
        liveArtSource = nowPlayingSource
        val source = nowPlayingSource ?: return
        val size = min(width, height)
        if (size <= 0) {
            return // onSizeChanged() rebuilds once measured
        }
        liveArt = centerCrop(source, size)
    }

    /**
     * The radius under the overlays. As on the watch, a background that is already blurred lends
     * them its own, so that a given radius reads the same and the two never look like different
     * blurs.
     */
    private fun overlayArtRadius(): Int =
            if (PlayerBackgroundStyle.fromPreference(artStyle).blurredArtwork) {
                albumBlurRadius
            } else {
                overlayBlurRadius
            }

    /** Generate each blur only if the current surface actually draws it. */
    private fun clearLiveBlurs() {
        recycleOwned(liveArtBlurred)
        recycleOwned(liveOverlayArtBlurred)
        liveArtBlurred = null
        liveOverlayArtBlurred = null
    }

    /** Center-crops [source] into a size×size square, like the watch's centerCrop ImageView. */
    private fun centerCrop(source: Bitmap, size: Int): Bitmap {
        val scale = size.toFloat() / min(source.width, source.height)
        val w = (source.width * scale).toInt().coerceAtLeast(size)
        val h = (source.height * scale).toInt().coerceAtLeast(size)
        val scaled = Bitmap.createScaledBitmap(source, w, h, true)
        val cropped = Bitmap.createBitmap(scaled, (w - size) / 2, (h - size) / 2, size, size)
        if (cropped !== scaled && scaled !== source) {
            scaled.recycle()
        }
        return cropped
    }

    /** The watch's own accent selection, run on the preview's art.
     *
     *  This used to claim to match the watch while quietly doing something else: it took the first
     *  named swatch (always Vibrant when the cover has one), where the watch ran that swatch
     *  through a population guard and fell back to the dominant colour. One cover could therefore
     *  come out beige here and grey on the wrist. Both sides now call the shared
     *  [selectPrimaryAccent] with the user's [MiscPreferences.WEAR_ALBUM_ACCENT_SOURCE], so the two
     *  can only differ if the preference does.
     *
     *  Synchronous rather than [Palette.generate]'s async callback: the art is watch-sized (see
     *  [readColors], and Palette's own internal downsampling), so the extraction is fast enough
     *  not to jank - and doing it inline avoids a visible flash of the default/static accent
     *  before the real one lands a frame later. */
    private fun extractLiveAccent() {
        liveAccent = null
        liveSecondaryAccent = null
        liveTertiaryAccent = null
        liveBackdrop = null
        liveHighlight = null
        liveAccentSource = albumAccentSource
        val reading = coverReading(materialSeedWanted())
        liveMaterialSeed = reading?.seed
        val colors = reading?.colors ?: return
        liveAccent = colors.primary
        liveSecondaryAccent = colors.secondary
        liveTertiaryAccent = colors.tertiary
        liveBackdrop = colors.backdrop
        liveHighlight = colors.highlight
    }

    private fun candidateFor(key: String): Any? = when {
        !candidateActive -> null
        candidateKey == key -> candidateValue
        else -> companionCandidates[key]
    }

    /** The complete supplied profile wins over the active default preferences, but dialog
     * candidates still win over both so the existing preference editor remains live-previewable. */
    private fun profileValue(key: String): WatchThemeValue? = themeProfile?.settings?.get(key)

    /** Whether this profile must use fixed sample media rather than its local cover preview. */
    private fun usesSyntheticGalleryMedia(): Boolean =
            themeProfile != null && !themeProfileUsesLocalArtwork

    /** Whether the cover on show, and with it every album colour, is the sample song's. */
    private fun showsSampleCover(): Boolean = usesSyntheticGalleryMedia() || nowPlayingSource == null

    /** Gallery cards and moderation previews remain deterministic. A detail page may opt in to
     * the current cover only; its other media fields still use the bundled sample below. */
    private var faceArtSource: Bitmap? = null
    private var faceArtTreatment: CoverTreatment? = null
    private var faceArt: Bitmap? = null
    private var pixelSource: Bitmap? = null
    private var pixelArt: Bitmap? = null

    private fun rawArt(): Bitmap? =
            if (usesSyntheticGalleryMedia()) sampleArt else liveArt ?: sampleArt

    /** The cover, already in points under the 8-bit filter, which no paint could do at the draw. */
    private fun displayedArt(): Bitmap? {
        val art = rawArt() ?: return null
        val filter = resolveAlbumArtFilter(artFilter, PlayerBackgroundStyle.fromPreference(artStyle))
        if (filter != AlbumArtFilter.PIXEL || art.isRecycled) return art
        if (pixelSource !== art) {
            pixelArt = CoverPixels.compose(art)
            pixelSource = art
        }
        return pixelArt
    }

    /** The finished foreground picture. Draw it without a second paint filter. */
    private fun faceArtwork(): Bitmap? {
        val source = rawArt()?.takeUnless { it.isRecycled } ?: return null
        if (source === faceArtSource && faceArtTreatment == coverTreatment) {
            faceArt?.takeUnless { it.isRecycled }?.let { return it }
        }
        // Reuse the gallery's shared sample blur and frost wherever the order allows it.
        val result = when {
            coverTreatment.blurRadius > 0f && coverTreatment.filter == AlbumArtFilter.NONE ->
                displayedBlurredArt() ?: coverTreatment.applyTo(source)
            coverTreatment.frostRadius > 0f && coverTreatment.filter != AlbumArtFilter.PIXEL ->
                coverTreatment.finish(frostedPreviewArt() ?: source)
            coverTreatment.frostRadius > 0f -> coverTreatment.applyTo(source)
            else -> coverTreatment.finish(displayedArt() ?: source)
        }
        faceArtSource = source
        faceArtTreatment = coverTreatment
        faceArt = result
        return result
    }

    private fun displayedBlurredArt(): Bitmap? {
        if (usesSyntheticGalleryMedia()) return sampleArtBlurred
        val cover = liveArt ?: return sampleArtBlurred
        return liveArtBlurred ?: blurArtwork(cover, albumBlurRadius).also { liveArtBlurred = it }
    }

    private var panelBlurSource: Bitmap? = null
    private var panelBlurRadius = 0
    private var panelBlur: Bitmap? = null

    /** Split blurs its lower panel over the treated cover. Square and other blurred
     * backdrops also need a separate pass when their input is an 8-bit picture. */
    private fun blurredPanel(source: Bitmap?, radius: Int): Bitmap? {
        if (source == null || source.isRecycled) return null
        if (source === rawArt() && radius == albumBlurRadius) return displayedBlurredArt()
        if (panelBlurSource === source && panelBlurRadius == radius) {
            panelBlur?.takeUnless { it.isRecycled }?.let { return it }
        }
        panelBlurSource = source
        panelBlurRadius = radius
        return BitmapBlur.blur(source, radius.toFloat()).also { panelBlur = it }
    }

    private fun blurredBackdrop(): Bitmap? = when {
        coverTreatment.filter != AlbumArtFilter.PIXEL -> displayedBlurredArt()
        coverTreatment.blurRadius > 0f -> faceArtwork()
        else -> blurredPanel(displayedArt(), albumBlurRadius)
    }

    private fun displayedOverlayBlurredArt(): Bitmap? {
        val radius = overlayArtRadius()
        if (radius == albumBlurRadius) return displayedBlurredArt()
        val cover = liveArt
        if (usesSyntheticGalleryMedia() || cover == null) {
            return sampleOverlayArtBlurred ?: sampleArt?.let { sampleBlur(it, sampleSong, radius) }
                    ?.also { sampleOverlayArtBlurred = it }
        }
        return liveOverlayArtBlurred ?: blurArtwork(cover, radius).also { liveOverlayArtBlurred = it }
    }

    private fun displayedSourceArt(): Bitmap? =
            if (usesSyntheticGalleryMedia()) sampleArt else nowPlayingSource ?: sampleArt

    /** Appearance keys are stored scoped per face ("<baseKey>@<face>"). Resolves the key actually
     *  present for the current [face]: the scoped entry if set, else the scoped key itself when a
     *  per-face default exists (so [scopedDefault] below wins over any pre-existing *global*
     *  legacy value - see FaceScopedPreferences.getString for why), else the legacy global entry,
     *  else the scoped key again (both absent -> the supplied default is used). Non-scoped keys
     *  pass through untouched. */
    private fun effectiveKey(baseKey: String): String {
        // Profile preview never reaches into the user's active namespace. The readers below
        // consume [profileValue] directly; this branch also protects any future contains() caller.
        if (themeProfile != null) return baseKey
        if (!FaceScopedPreferences.isScoped(baseKey)) return baseKey
        val scoped = FaceScopedPreferences.scopedKey(baseKey, appearanceScope)
        // A custom snapshot must never inherit a mutable base preset or a legacy global. Missing
        // values fall through to the supplied/per-face default, matching the watch resolver.
        if (appearanceScope == ThemeAppearance.CUSTOM_SCOPE) return scoped
        if (baseKey == MiscPreferences.ALBUM_ART_STYLE.key &&
                !prefs.contains(scoped) &&
                FaceScopedPreferences.hasLegacyAlbumArtOverride(prefs, face)) {
            return baseKey
        }
        val hasPerFaceDefault = FaceScopedPreferences.perFaceDefault(face, baseKey) != null
        return if (prefs.contains(scoped) || hasPerFaceDefault || !prefs.contains(baseKey)) {
            scoped
        } else {
            baseKey
        }
    }

    /** Per-face default for a scoped key (album-accent surface consistency), else the given one. */
    private fun scopedDefault(baseKey: String, default: String): String =
            if (FaceScopedPreferences.isScoped(baseKey))
                FaceScopedPreferences.perFaceDefault(face, baseKey) ?: default
            else default

    /**
     * [scopedDefault] for booleans and ints.
     *
     * These used to take the caller's literal default straight through, so a per-face default only
     * reached the preview when it happened to be a String key - which is why Carousel's "edge ring
     * and edge seek off" showed as ON here while the watch drew them off. Exactly the omission the
     * watch's own Boolean resolver had, in the other renderer.
     */
    private fun scopedDefaultBoolean(baseKey: String, default: Boolean): Boolean =
            if (FaceScopedPreferences.isScoped(baseKey))
                FaceScopedPreferences.perFaceDefault(face, baseKey)?.toBooleanStrictOrNull()
                        ?: default
            else default

    private fun scopedDefaultInt(baseKey: String, default: Int): Int =
            if (FaceScopedPreferences.isScoped(baseKey))
                FaceScopedPreferences.perFaceDefault(face, baseKey)?.toIntOrNull() ?: default
            else default

    /**
     * Mirrors `MainActivity.resolveColorTreatmentPreference`, including the migration underneath it.
     *
     * `wear_color_treatment` replaced the older `wear_dynamic_accent` boolean, and the watch still
     * falls back to that boolean whenever the new key has never been written - an install that
     * turned the dynamic accent off and has not opened the rewritten Colors page since is on
     * "normal", not "expressive". Reading only the new key here gave that install a miniature in a
     * treatment its watch does not use, which is exactly the disagreement this preview exists to
     * rule out. A supplied theme profile and an open picker's candidate both count as an explicit
     * choice, so neither reaches the fallback.
     */
    private fun readColorTreatment(): String {
        val key = MiscPreferences.WEAR_COLOR_TREATMENT.key
        // A supplied profile is a complete snapshot and an open picker's candidate is an explicit
        // choice. Neither has any business consulting *this* phone's legacy boolean - a gallery
        // theme would otherwise be previewed through the viewer's own migration state.
        if (themeProfile != null || candidateFor(key) != null) {
            return readString(key, "expressive")
        }
        val context = if (appearanceScope == ThemeAppearance.CUSTOM_SCOPE) {
            ThemeAppearance.resolve(prefs)
        } else {
            // The candidate face while the layout picker is open, which is the scope every other
            // read in this snapshot is using - not the persisted one resolve() would return.
            AppearanceContext.BuiltIn(face)
        }
        if (FaceScopedPreferences.usesColorTreatment(prefs, context)) {
            return readString(key, "expressive")
        }
        return if (readBoolean(MiscPreferences.WEAR_DYNAMIC_ACCENT.key, true)) "expressive"
        else "normal"
    }

    private fun readString(key: String, default: String): String {
        candidateFor(key)?.let { return it.toString() }
        val resolvedDefault = scopedDefault(key, default)
        if (themeProfile != null) {
            return (profileValue(key) as? WatchThemeValue.Text)?.value ?: resolvedDefault
        }
        val readKey = effectiveKey(key)
        return try {
            prefs.getString(readKey, resolvedDefault) ?: resolvedDefault
        } catch (ignored: ClassCastException) {
            prefs.all[readKey]?.toString() ?: resolvedDefault
        }
    }

    private fun readBoolean(key: String, default: Boolean): Boolean {
        candidateFor(key)?.let { candidate ->
            return when (candidate) {
                is Boolean -> candidate
                is Number -> candidate.toInt() != 0
                else -> candidate.toString().toBooleanStrictOrNull() ?: default
            }
        }
        val resolvedDefault = scopedDefaultBoolean(key, default)
        if (themeProfile != null) {
            return (profileValue(key) as? WatchThemeValue.Flag)?.value ?: resolvedDefault
        }
        val readKey = effectiveKey(key)
        return try {
            prefs.getBoolean(readKey, resolvedDefault)
        } catch (ignored: ClassCastException) {
            prefs.all[readKey]?.toString()?.toBooleanStrictOrNull() ?: resolvedDefault
        }
    }

    private fun readInt(key: String, default: Int): Int {
        candidateFor(key)?.let { candidate ->
            return when (candidate) {
                is Number -> candidate.toInt()
                else -> candidate.toString().toIntOrNull() ?: default
            }
        }
        val resolvedDefault = scopedDefaultInt(key, default)
        if (themeProfile != null) {
            return (profileValue(key) as? WatchThemeValue.Number)?.value ?: resolvedDefault
        }
        return FaceScopedPreferences.storedInt(prefs, effectiveKey(key)) ?: resolvedDefault
    }

    /**
     * Reads a setting that is the user's alone: the same on every face and never part of a saved
     * theme. It still honours an unsaved [candidateFor] value, so a dialog can preview what it is
     * about to save, but it deliberately does not defer to a theme being previewed - the watch
     * would show the user's own value there too.
     */
    private fun readGlobalInt(key: String, default: Int): Int {
        candidateFor(key)?.let { candidate ->
            return when (candidate) {
                is Number -> candidate.toInt()
                else -> candidate.toString().toIntOrNull() ?: default
            }
        }
        return FaceScopedPreferences.storedInt(prefs, key) ?: default
    }

    private fun readGlobalString(key: String, default: String): String {
        candidateFor(key)?.let { return it.toString() }
        return try {
            prefs.getString(key, default) ?: default
        } catch (ignored: ClassCastException) {
            prefs.all[key]?.toString() ?: default
        }
    }

    private fun readGlobalBoolean(key: String, default: Boolean): Boolean {
        candidateFor(key)?.let { candidate ->
            return when (candidate) {
                is Boolean -> candidate
                is Number -> candidate.toInt() != 0
                else -> candidate.toString().toBooleanStrictOrNull() ?: default
            }
        }
        return try {
            prefs.getBoolean(key, default)
        } catch (ignored: ClassCastException) {
            prefs.all[key]?.toString()?.toBooleanStrictOrNull() ?: default
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        screenGeometry = null
        if (min(w, h) == min(oldw, oldh)) return
        forgetSampleArt()
        if (demoMiniButtonIcons.isEmpty()) {
            demoMiniButtonIcons = sharedDemoMiniButtonIcons.ifEmpty {
                buildDemoMiniButtonIcons().also { sharedDemoMiniButtonIcons = it }
            }
        }
        rebuildLiveArt()
    }

    /**
     * The shared artwork blur, not a second copy of it.
     *
     * [BitmapBlur] exists precisely so a given radius looks the same on the wrist and here, and
     * this used to reimplement its loop rather than call it - already drifting, since it truncated
     * the sampled dimensions where the shared one rounds them, and repeated the 96px floor as a
     * literal. The result is cached; this work never runs while the user is dragging on the watch.
     */
    private fun blurArtwork(source: Bitmap, radius: Int): Bitmap {
        val blurred = BitmapBlur.blur(source, radius.toFloat())
        // BitmapBlur hands the source straight back at radius 0 - which the numeric field accepts,
        // and an imported profile can carry. Every caller here stores the result in a cache that
        // recycleOwned later frees, and that guard only spares nowPlayingSource, so returning the
        // shared bitmap would recycle artwork the rest of the view is still drawing from. The
        // hand-rolled loop this replaced always allocated, so the hazard is new with the call.
        if (blurred !== source) return blurred
        return source.copy(source.config ?: Bitmap.Config.ARGB_8888, false) ?: blurred
    }

    private fun clearSampleBlurs() {
        sampleArtBlurred = null
        sampleNextArtBlurred = null
        sampleOverlayArtBlurred = null
        sampleRowCovers.clear()
    }

    /** [song]'s [cover] blurred at [radius], shared like the cover itself. */
    private fun sampleBlur(cover: Bitmap, song: SampleSong, radius: Int): Bitmap =
            sampleArtwork.obtain(SampleArtKey(cover.width, song, blurRadius = radius)) {
                blurArtwork(cover, radius)
            }

    /**
     * The frosted-rim composition for whichever artwork the preview is currently showing, built
     * through the same [FrostedEdges] the watch uses so the two cannot drift.
     *
     * Cached against the bitmap it was built from *and* the blur radius, since the radius slider
     * is live on this screen - unlike the watch, where a radius change arrives as a whole
     * preference sync.
     */
    private fun frostedPreviewArt(): Bitmap? {
        val base = rawArt() ?: return null
        if (frostedPreviewSource === base && frostedPreviewRadius == albumBlurRadius) {
            frostedPreviewArt?.takeIf { !it.isRecycled }?.let { return it }
        }
        val frosted = if (base !== liveArt) {
            // Every gallery card frosting the sample at one radius would otherwise make its own.
            sampleArtwork.obtain(SampleArtKey(base.width, sampleSong,
                    blurRadius = albumBlurRadius, frosted = true)) {
                FrostedEdges.compose(base, albumBlurRadius.toFloat())
            }
        } else {
            FrostedEdges.compose(base, albumBlurRadius.toFloat())
        }
        // Not recycled, for the same reason the watch does not - see preparedArtwork. The
        // previous composition may still be the one a queued draw pass is about to paint.
        frostedPreviewSource = base
        frostedPreviewRadius = albumBlurRadius
        frostedPreviewArt = frosted
        return frosted
    }

    /**
     * Frees [bitmap] unless something else may still draw it: the caller's cover, or a shared
     * sample picture. The second check has to live here rather than at the call sites:
     * [FrostedEdges.compose] and [BitmapBlur] hand their input straight back at radius 0, so a
     * "derived" bitmap a caller believes it owns can be the shared sample itself.
     *
     * The cover is asked about twice, because this runs when the next one has already replaced it
     * in [nowPlayingSource]: a cover of exactly this view's size comes out of [centerCrop] as the
     * same bitmap, and the mini player may still be drawing it.
     */
    private fun recycleOwned(bitmap: Bitmap?) {
        if (bitmap != null && !bitmap.isRecycled && bitmap !== nowPlayingSource &&
                bitmap !== liveArtSource && !sampleArtwork.holds(bitmap)) {
            bitmap.recycle()
        }
    }

    private fun buildDemoMiniButtonIcons(): List<PreviewActionIcon> = buildButtonIcons(listOf(
            commonR.drawable.action_skip_prev,
            commonR.drawable.action_play,
            commonR.drawable.action_skip_next))

    private fun buildButtonIcons(icons: List<Int>): List<PreviewActionIcon> = icons.mapNotNull { resId ->
        val drawable = AppCompatResources.getDrawable(context, resId) ?: return@mapNotNull null
        val bitmap = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888).also { bitmap ->
            drawable.mutate()
            drawable.setTint(Color.WHITE)
            drawable.setBounds(0, 0, bitmap.width, bitmap.height)
            drawable.draw(Canvas(bitmap))
        }
        PreviewActionIcon(bitmap, tintable = true)
    }

    // --- Color resolution (mirrors the wear-side logic) ---

    private fun parseHexOrNull(hex: String): Int? =
            if (hex.isBlank()) null else try { Color.parseColor(hex) } catch (ignored: Exception) { null }

    private fun rawAlbumAccent(): Int =
            if (showsSampleCover()) sampleReading().colors?.primary ?: ACCENT_NEUTRAL
            else liveAccent ?: ACCENT_NEUTRAL

    /**
     * The face-wide palette, mirroring `MainActivity.applyAccentColor` on the watch. Both sides
     * call the shared resolver rather than switching on the raw preference string, which used to
     * treat any unrecognised value as Expressive - so a treatment the phone offers but this `when`
     * had not learned yet would preview as a plain album accent while the watch rendered it.
     */
    internal fun globalTriad(): ColorHarmony.Triad = changingTriad ?: settledTriad()

    /** [globalTriad] once the colours have finished changing to those of the cover on show. */
    internal fun settledTriad(): ColorHarmony.Triad = SurfacePaletteResolver.derive(
            SurfaceColorTreatment.fromPreference(
                    colorTreatment, default = SurfaceColorTreatment.EXPRESSIVE),
            ColorModifier.fromPreference(colorModifier),
            rawAlbumAccent(),
            rawSecondaryAccent(),
            rawTertiaryAccent(),
            parseHexOrNull(normalColor) ?: ACCENT_NEUTRAL,
            colorHueShift,
            normalColorMulti,
            rawMaterialSeed(),
            rawBackdrop(),
            rawHighlight())

    private fun albumAccent(): Int = globalTriad().primary

    /**
     * The album colour the clock's "Album color" mode paints in.
     *
     * Separate from [albumAccent] because the clock has a Tone of its own: reusing the face-wide
     * accent would carry the *global* tone, and applying the clock's on top of it would compose
     * two filters rather than substituting one. Mirrors MainActivity.clockAlbumAccentColor.
     */
    private fun clockAlbumAccent(): Int =
            if (clockColorModifier == ColorModifier.fromPreference(colorModifier)) {
                albumAccent()
            } else {
                resolveTint("follow", "", legacyDesaturated = false, clockColorModifier)
            }

    /** Real secondary/tertiary cover swatches, run through the face-wide treatment. A monochromatic
     * cover falls back to a same-hue tone (see [rawSecondaryAccent]). */
    private fun albumSecondaryAccent(): Int = globalTriad().secondary

    private fun albumTertiaryAccent(): Int = globalTriad().tertiary

    private fun sameHueTone(color: Int, lightness: Float): Int =
            PaletteTransforms.sameHueTone(color, lightness)

    /**
     * Whether the sample song goes by its own name. It does wherever its cover is shown, except
     * under a live song that has no cover of its own, and never over somebody else's cover.
     */
    private fun showsSampleSong(): Boolean = showsSampleCover() &&
            (themeProfile != null || nowPlayingTitle == null && nowPlayingArtist == null)

    private fun songTitle(): String = nowPlayingTitle?.takeIf { themeProfile == null }
            ?: if (showsSampleSong()) sampleSong.title else context.getString(R.string.preview_sample_title)

    private fun songArtist(): String = nowPlayingArtist?.takeIf { themeProfile == null }
            ?: if (showsSampleSong()) sampleSong.artist else context.getString(R.string.preview_sample_artist)

    private fun nextSongTitle(): String =
            if (showsSampleSong()) sampleSong.next.title else context.getString(R.string.preview_sample_next_title)

    private fun nextSongArtist(): String =
            if (showsSampleSong()) sampleSong.next.artist else context.getString(R.string.preview_sample_artist)

    /** A row of the queue. [sample] is the other sample song it stands for, which has its own cover. */
    private class QueuedSong(val title: String, val artist: String, val sample: SampleSong? = null)

    /** The song [offset] places after the one on show, or before it. */
    private fun queuedSong(offset: Int): QueuedSong = when {
        offset == 0 -> QueuedSong(displayTitle(), displayArtist())
        showsSampleSong() -> sampleSong.after(offset).let {
            QueuedSong(it.title, if (showTrackArtist) it.artist else "", it)
        }
        else -> QueuedSong(context.getString(R.string.preview_sample_title), displayArtist())
    }

    private fun displayTitle(): String {
        if (!showTrackTitle) return ""
        val title = songTitle()
        return if (focusedPreference == "wear_title_text_mode") {
            "$title · $title · $title"
        } else {
            title
        }
    }

    private fun displayArtist(): String = if (showTrackArtist) songArtist() else ""

    /** Truncates real track/artist names to the watch circle - uses [textPaint]'s current
     *  size/typeface, so set those first. */
    private fun ellipsize(text: String, maxWidth: Float): String =
            TextUtils.ellipsize(text, TextPaint(textPaint), maxWidth, TextUtils.TruncateAt.END).toString()

    // --- Title rendering (mirrors the watch's WEAR_TITLE_TEXT_MODE behaviors) ---

    /**
     * Scrolling title, like the watch's marquee: the text loops leftward inside a clip window,
     * drawn twice for a seamless wrap, resting at its start between passes. Sets [marqueeDelayMs]
     * so onDraw schedules the next animation frame - this is the only continuously animating
     * piece of the preview (the mini player's marquee titles already set that precedent).
     */
    private fun drawMarqueeText(canvas: Canvas, text: String, cx: Float, baseline: Float, availWidth: Float) =
            drawMarqueeRuns(
                    canvas,
                    listOf(TextRun(text, textPaint.color, textPaint.typeface,
                            textPaint.letterSpacing)),
                    cx,
                    baseline,
                    availWidth)

    /** The middle of a line [width] wide that hangs from [x] by [align]. */
    private fun middleOf(align: Paint.Align, x: Float, width: Float): Float = when (align) {
        Paint.Align.LEFT -> x + width / 2f
        Paint.Align.RIGHT -> x - width / 2f
        else -> x
    }

    /** One coloured run of a line built from more than one typeface or colour - the Note face's
     *  `Artist: Title` sentence is the only such line, and the reason these exist. */
    private class TextRun(
            val text: String,
            val color: Int,
            val typeface: Typeface?,
            val letterSpacing: Float)

    /** Applies [run]'s paint state and returns its width at the current text size. */
    private fun measureRun(run: TextRun): Float {
        textPaint.typeface = run.typeface
        textPaint.letterSpacing = run.letterSpacing
        textPaint.color = run.color
        return textPaint.measureText(run.text)
    }

    /**
     * Draws [runs] as one line centred on [cx], each run in its own colour and typeface - behind
     * [backdrop]'s plate and inside [outline]'s stroke when given, which is how the watch's Note
     * sentence carries the title's effects across both of its spans.
     */
    private fun drawTextRuns(
            canvas: Canvas,
            runs: List<TextRun>,
            cx: Float,
            baseline: Float,
            outline: TextOutlineSpec = TextOutlineSpec.NONE,
            backdrop: TextBackdropSpec = TextBackdropSpec.NONE
    ) {
        val widths = runs.map { measureRun(it) }
        val left = cx - widths.sum() / 2f
        textPaint.textAlign = Paint.Align.LEFT
        if (!backdrop.isNone && runs.isNotEmpty()) {
            measureRun(runs.first())
            drawTrackTextBackdropBox(canvas, backdrop, left, widths.sum(), baseline)
        }
        fun pass(stroke: Boolean) {
            var x = left
            runs.forEachIndexed { index, run ->
                measureRun(run)
                if (stroke) {
                    textPaint.style = Paint.Style.STROKE
                    textPaint.strokeWidth = outline.strokeWidthPx(
                            textPaint.textSize, previewDpScale)
                    textPaint.strokeJoin = Paint.Join.ROUND
                    textPaint.color = TextOutlineSpec.resolveColor(
                            outline.colorMode, outline.customColor,
                            albumAccent().takeIf { it != 0 })
                } else {
                    textPaint.style = Paint.Style.FILL
                }
                canvas.drawText(run.text, x, baseline, textPaint)
                x += widths[index]
            }
        }
        if (!outline.isNone) {
            pass(stroke = true)
            // The shadow rides the stroke pass alone, as in withTrackTextOutline.
            textPaint.clearShadowLayer()
        }
        pass(stroke = false)
        textPaint.textAlign = Paint.Align.CENTER
        resetTrackTextPaint()
    }

    /** [drawMarqueeText]'s scroll, for a line of several runs. The single-run case delegates here
     *  so the loop, the gap and the phase have one implementation. A line that fits stands still
     *  where the paint aligns it, as it does on the watch. */
    private fun drawMarqueeRuns(
            canvas: Canvas,
            runs: List<TextRun>,
            cx: Float,
            baseline: Float,
            availWidth: Float
    ) {
        val align = textPaint.textAlign
        val widths = runs.map { measureRun(it) }
        val textWidth = widths.sum()
        val left = cx - availWidth / 2f
        fun drawFrom(start: Float) {
            var x = start
            runs.forEachIndexed { index, run ->
                measureRun(run)
                canvas.drawText(run.text, x, baseline, textPaint)
                x += widths[index]
            }
        }
        textPaint.textAlign = Paint.Align.LEFT
        if (!MarqueeMotion.overflows(textWidth, availWidth)) {
            drawFrom(when (align) {
                Paint.Align.LEFT -> left
                Paint.Align.RIGHT -> left + availWidth - textWidth
                else -> cx - textWidth / 2f
            })
            textPaint.textAlign = Paint.Align.CENTER
            return
        }
        val dpScale = frameGeometry?.dpScale ?: 1f
        // The watch's own motion (MarqueeMotion), scaled to the miniature: the same rest, speed
        // and gap, and a fade that is only there while the line is moving.
        val loop = MarqueeMotion.loopPx(textWidth, availWidth)
        val pxPerSecond = MarqueeMotion.VELOCITY_DP_PER_SECOND * dpScale
        val now = previewAnimationTimeMillis()
        val key = runs.joinToString("") { it.text } + "@" + availWidth.toInt()
        marqueeSeen += key
        val elapsed = now - marqueeEpochs.getOrPut(key) { now }
        val offset = MarqueeMotion.offsetAt(elapsed, loop, pxPerSecond)
        val fadeWidth = MarqueeMotion.fadeWidthPx(MarqueeMotion.FADE_WIDTH_DP * dpScale, availWidth)
        val strength = MarqueeMotion.fadeStrength(offset, loop, fadeWidth)

        val top = baseline - textPaint.textSize * 1.2f
        val bottom = baseline + textPaint.textSize * 0.45f
        // A layer rather than a plain clip while the ends are dissolved, because that is done with
        // DST_IN and has to address the text's own pixels - applied straight to the canvas it
        // would punch a hole through the artwork behind the line as well.
        val layer = if (strength > 0f) {
            canvas.saveLayer(left, top, left + availWidth, bottom, null)
        } else {
            canvas.save().also { canvas.clipRect(left, top, left + availWidth, bottom) }
        }
        // Drawn twice, a loop apart, so the tail of one copy meets the head of the next.
        for (copy in 0..(if (offset > 0f) 1 else 0)) drawFrom(left - offset + copy * loop)
        textPaint.textAlign = Paint.Align.CENTER
        if (strength > 0f) drawMarqueeFade(canvas, left, top, availWidth, bottom - top, fadeWidth, strength)
        canvas.restoreToCount(layer)

        marqueeDelayMs = minOf(marqueeDelayMs, MarqueeMotion.millisUntilMoving(elapsed, loop, pxPerSecond))
    }

    /**
     * Dissolves the ends of a scrolling line while it moves, mirroring the watch.
     *
     * The wrist does this in `FaceChrome.trackMarquee` and `OutlineTextView`, neither reachable from
     * here, so the miniature draws the same mask itself, at the strength [MarqueeMotion] gives for
     * the line's position: none at rest, full once it has moved a fade width.
     */
    private fun drawMarqueeFade(
            canvas: Canvas,
            left: Float,
            top: Float,
            width: Float,
            height: Float,
            edge: Float,
            strength: Float
    ) {
        if (edge <= 0f || width <= 0f) {
            return
        }
        val outer = Color.argb(((1f - strength) * 255f).toInt(), 0, 0, 0)
        marqueeFadePaint.shader = LinearGradient(
                left, 0f, left + width, 0f,
                intArrayOf(outer, Color.BLACK, Color.BLACK, outer),
                floatArrayOf(0f, edge / width, 1f - edge / width, 1f),
                Shader.TileMode.CLAMP)
        canvas.drawRect(left, top, left + width, top + height, marqueeFadePaint)
        marqueeFadePaint.shader = null
    }

    /** Largest size in [maxSize]..[floorSize] at which [text] fits [availWidth], or null. */
    private fun findFittingTextSize(text: String, availWidth: Float, maxSize: Float, floorSize: Float): Float? {
        return fittingPreviewSize(maxSize, floorSize, previewDpScale) { size ->
            textPaint.textSize = size
            textPaint.measureText(text) <= availWidth
        }
    }

    /** Greedy word-boundary split into up to [maxLines] lines at the current text size: each of
     *  the first `maxLines - 1` lines packs as many leading words as fit [availWidth]; whatever
     *  is left over is returned as the final line, raw and not itself guaranteed to fit (the
     *  caller ellipsizes it) - generalizes the old fixed two-line split the same way
     *  "wrap"/"wrap3"/"wrap5" generalize the watch's AdaptiveTitleText. */
    private fun splitLines(text: String, availWidth: Float, maxLines: Int): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var index = 0
        while (index < words.size && lines.size < maxLines - 1) {
            var line = ""
            var lastIndex = index
            for (i in index until words.size) {
                val candidate = if (line.isEmpty()) words[i] else "$line ${words[i]}"
                if (textPaint.measureText(candidate) <= availWidth || line.isEmpty()) {
                    line = candidate
                    lastIndex = i + 1
                } else {
                    break
                }
            }
            lines.add(line)
            index = lastIndex
        }
        val remainder = words.drop(index).joinToString(" ")
        if (remainder.isNotEmpty()) lines.add(remainder)
        return lines
    }

    /** Largest size in [maxSize]..[floorSize] at which [text] wraps to [maxLines] lines (or
     *  fewer) that all fit [availWidth] fully (no ellipsis) - the watch's "shrink until it wraps
     *  cleanly" behavior. Null if even at [floorSize] a line still overflows (caller then
     *  scrolls). */
    private fun findFittingWrapSize(
            text: String, availWidth: Float, maxSize: Float, floorSize: Float, maxLines: Int
    ): Float? {
        return fittingPreviewSize(maxSize, floorSize, previewDpScale) { size ->
            textPaint.textSize = size
            val lines = splitLines(text, availWidth, maxLines)
            lines.size > 1 && lines.all { textPaint.measureText(it) <= availWidth }
        }
    }

    /** Fills every line to its last letter, for an address: it has no spaces to break at. */
    private fun breakAnywhere(text: String, availWidth: Float, maxLines: Int): List<String> {
        val lines = mutableListOf<String>()
        var rest = text
        while (rest.isNotEmpty() && lines.size < maxLines - 1) {
            val fits = textPaint.breakText(rest, true, availWidth, null).coerceAtLeast(1)
            lines += rest.take(fits)
            rest = rest.drop(fits)
        }
        if (rest.isNotEmpty()) lines += ellipsize(rest, availWidth)
        return lines
    }

    /** A resolved title layout: the chosen font [size], the line(s) to draw, and whether it
     *  scrolls. Leaves [textPaint]'s text size at [size]. [designedSize] is the size the face
     *  wrote its title at, before the user's scale, a text fit or any shrink step. */
    private class TitlePlan(
            val size: Float,
            val lines: List<String>,
            val marquee: Boolean,
            val designedSize: Float = size
    ) {
        /**
         * A face's authored leading at [size] - the watch's `proportionalTo`. A fixed leading
         * stayed put while the title grew there, so a wrapped title at 220% drew its second line
         * over its first; restated against the size it was written beside, it follows every size.
         */
        fun leading(designed: Float): Float =
                if (designedSize > 0f) designed * size / designedSize else designed
    }

    /**
     * The Classic artist is an [OutlineTextView] of its own: it always uses the View renderer's
     * smart two-line rule, independently of the title's selected overflow mode. Keep the plan
     * separate from [TitlePlan] because the source-icon sibling changes the available width as
     * the artist itself shrinks.
     */
    private class ClassicArtistPlan(
            val size: Float,
            val lines: List<String>,
            val marquee: Boolean,
            val labelWidth: Float
    )

    private fun planClassicArtist(
            text: String,
            totalWidth: Float,
            hasSourceGlyph: Boolean,
            dp: (Float) -> Float,
            /** Matejdro's band is far taller than Classic's line, so it grows into the original's
             *  own range instead of Classic's 16/9sp pair. Null keeps Classic's. */
            maxSizeOverride: Float? = null,
            minSizeOverride: Float? = null,
            /** The band's height, when the face has one. Mirrors OutlineTextView's
             *  `fitsWithinViewHeight`: a fixed band is a real ceiling on the size, where a
             *  wrap-content line's height is only a consequence of it. */
            maxHeight: Float? = null
    ): ClassicArtistPlan {
        val maxSize = artistTypographySpec.scaled(maxSizeOverride ?: dp(CLASSIC_ARTIST_MAX_SP))
        val minSize = artistTypographySpec.scaled(minSizeOverride ?: dp(CLASSIC_ARTIST_MIN_SP))
        val sourceScale = sourceIconTypographySpec.scale

        textPaint.typeface = artistTypeface(bold = true)
        textPaint.letterSpacing = artistTypographySpec.trackingEm

        fun labelWidth(size: Float): Float {
            if (!hasSourceGlyph) return totalWidth.coerceAtLeast(1f)
            val icon = size * CLASSIC_SOURCE_ICON_SIZE_ARTIST_FACTOR * sourceScale
            val gap = size * CLASSIC_SOURCE_ICON_END_MARGIN_ARTIST_FACTOR
            return (totalWidth - icon - gap).coerceAtLeast(1f)
        }

        fun linesThatFit(size: Float, available: Float): List<String>? {
            textPaint.textSize = size
            val words = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (words.isEmpty()) return listOf(text)

            val lines = mutableListOf<String>()
            var line = ""
            words.forEach { word ->
                if (textPaint.measureText(word) > available) return null
                val candidate = if (line.isEmpty()) word else "$line $word"
                if (line.isNotEmpty() && textPaint.measureText(candidate) > available) {
                    lines += line
                    if (lines.size >= CLASSIC_ARTIST_MAX_LINES) return null
                    line = word
                } else {
                    line = candidate
                }
            }
            if (line.isNotEmpty()) lines += line
            val fitted = lines.takeIf { it.size <= CLASSIC_ARTIST_MAX_LINES } ?: return null
            if (maxHeight != null) {
                val metrics = textPaint.fontMetrics
                if (fitted.size * (metrics.descent - metrics.ascent) > maxHeight) return null
            }
            return fitted
        }

        val step = dp(1f).coerceAtLeast(.01f)
        var size = maxSize
        while (size > minSize) {
            val available = labelWidth(size)
            linesThatFit(size, available)?.let { lines ->
                return ClassicArtistPlan(size, lines, marquee = false, labelWidth = available)
            }
            size = (size - step).coerceAtLeast(minSize)
        }

        val minimumWidth = labelWidth(minSize)
        return linesThatFit(minSize, minimumWidth)?.let { lines ->
            ClassicArtistPlan(minSize, lines, marquee = false, labelWidth = minimumWidth)
        } ?: ClassicArtistPlan(minSize, listOf(text), marquee = true, labelWidth = minimumWidth)
    }

    /**
     * The line ceiling the watch gives a title block that must stop at [floor] - the same
     * [TitleBand] call `curatedTitleCeiling` makes there, in this device's own dp, so the miniature
     * stops at the line the wrist does. Centred, the block may grow twice the distance from the
     * middle to the floor; moved to the top or the bottom, it has what lies between the clock's
     * clearance and the floor (the watch's `blockRoomAbove`).
     */
    private fun curatedTitleCeiling(
            floor: Float,
            titleLineDp: Float,
            artistRowDp: Float,
            artistShown: Boolean
    ): Int {
        val moved = textBlockPosition == TextBlockPosition.TOP ||
                textBlockPosition == TextBlockPosition.BOTTOM
        val anchored = titleCentered && artistShown && !moved
        val room = if (moved) {
            TitleBand.movedBand(TitleBand.movedTop(alwaysShowTime), floor)
        } else {
            TitleBand.centredBand(floor)
        }
        val band = min(deviceWidthDp, deviceHeightDp) * room -
                (if (anchored) artistRowDp * artistTypographySpec.scale else 0f)
        return TitleBand.lineCeiling(
                bandDp = band,
                titleLineDp = titleLineDp,
                titleScale = titleTypographySpec.scale,
                artistRowDp = if (artistShown) artistRowDp else 0f,
                artistScale = artistTypographySpec.scale)
    }

    /**
     * Resolves how a title renders per the synced WEAR_TITLE_TEXT_MODE - "smart", "marquee",
     * "wrap"/"wrap3"/"wrap5" (up to two/three/five lines), "static" (one line) or "shrink" -
     * without drawing, so the caller can lay out the whole text block first. [textOverride] lets
     * curated faces pass their own case-transformed (e.g. uppercased) copy of [displayTitle].
     *
     * The watch has **two** title renderers and they agree on everything except one branch, which
     * is why [smartFallsBackToMarquee] exists rather than a single hardcoded cascade: the classic
     * face's OutlineTextView.applyShrinkOrWrapMode scrolls when a "smart" title cannot be made to
     * fit, while Compose's SmartTitleText accepts an ellipsis on two lines and never scrolls.
     * Pass true only for the classic face; every Compose face wants the default.
     *
     * Neither renderer shrinks in the wrap modes - OutlineTextView.applyWrapMode is documented as
     * "never shrinks or scrolls" and AdaptiveTitleText just hands Compose a maxLines - so this
     * deliberately does not search for a smaller fitting size there. It used to, which made the
     * preview draw a title at a size the wrist never renders.
     */
    private fun planTitle(
            availWidth: Float,
            maxSize: Float,
            floorSize: Float,
            textOverride: String? = null,
            bold: Boolean = true,
            smartFallsBackToMarquee: Boolean = false,
            /** Mirrors AdaptiveTitleText's own ceiling: a face with a fixed title band caps the
             *  mode's line count rather than letting it grow into whatever sits below. */
            maxLines: Int? = null,
            /** False only for Note's combined "Artist: Title" sentence, which has already cased
             *  its artist and title parts independently (their own typography specs) before
             *  concatenating them - applying the title's case here again would re-case the artist
             *  half by the wrong setting. Every other caller passes pure title text and wants the
             *  normal behaviour. */
            applyCase: Boolean = true
    ): TitlePlan = planTitleAt(
            availWidth, maxSize, floorSize, textOverride, bold, smartFallsBackToMarquee, maxLines,
            applyCase).let { TitlePlan(it.size, it.lines, it.marquee, designedSize = maxSize) }

    private fun planTitleAt(
            availWidth: Float,
            maxSize: Float,
            floorSize: Float,
            textOverride: String?,
            bold: Boolean,
            smartFallsBackToMarquee: Boolean,
            maxLines: Int?,
            applyCase: Boolean
    ): TitlePlan {
        val raw = textOverride ?: displayTitle()
        val text = if (applyCase) titleTypographySpec.case.apply(raw) else raw
        textPaint.typeface = titleTypeface(bold = bold)
        // Scaling the whole size band (not just the ceiling) keeps the shrink/wrap cascade's
        // proportions, so a scaled title still degrades the way the unscaled one does.
        val maxSize = titleTypographySpec.scaled(maxSize)
        val floorSize = titleTypographySpec.scaled(floorSize)

        fun linesPlan(size: Float, maxLines: Int): TitlePlan {
            textPaint.textSize = size
            // splitLines returns nothing at all for empty text at a one-line limit, which a real
            // session with a blank title reaches through "static".
            val rawLines = splitLines(text, availWidth, maxLines).ifEmpty { listOf(text) }
            // The final line is ellipsized even when the split produced only one, because
            // "static" is a one-line limit: skipping it there let a long title run off the face.
            return TitlePlan(
                    size,
                    rawLines.dropLast(1) + ellipsize(rawLines.last(), availWidth),
                    false)
        }

        fun capped(lines: Int) = if (maxLines == null) lines else minOf(lines, maxLines)

        val wrapLines = TitleTextMode.wrapLines(titleTextMode)
        return when {
            titleTextMode == "marquee" -> TitlePlan(maxSize, listOf(text), marquee = true)
            // One line for a title that asked for more: the size gives way, as on the watch.
            wrapLines != null && wrapLines > 1 && maxLines == 1 -> linesPlan(
                    findFittingTextSize(text, availWidth, maxSize, floorSize) ?: floorSize, 1)
            wrapLines != null -> linesPlan(maxSize, capped(wrapLines))
            titleTextMode == "shrink" -> {
                // OutlineTextView's shrink mode accepts a word-safe wrapped block before it
                // reaches the floor; it is not a single-line-only mode. Keep the miniature in
                // step with that renderer, including Matejdro's larger band ceiling.
                val fittedSingle = findFittingTextSize(text, availWidth, maxSize, floorSize)
                if (fittedSingle != null) {
                    textPaint.textSize = fittedSingle
                    TitlePlan(fittedSingle, listOf(ellipsize(text, availWidth)), false)
                } else {
                    val shrinkWrapLines = capped(maxLines ?: 2)
                    val fittedWrap = findFittingWrapSize(
                            text, availWidth, maxSize, floorSize, shrinkWrapLines)
                    val size = fittedWrap ?: floorSize
                    linesPlan(size, shrinkWrapLines)
                }
            }
            smartFallsBackToMarquee -> {
                // Classic: the largest size that wraps cleanly within the line limit, else scroll.
                val fitted = findFittingTextSize(text, availWidth, maxSize, floorSize)
                when {
                    fitted != null -> TitlePlan(fitted, listOf(text), false)
                    else -> {
                        // Most View/Compose faces intentionally keep smart mode's historical
                        // two-line escalation. A face may pass a larger composition ceiling (the
                        // Matejdro weighted band does) so long titles can continue to wrap until
                        // that band's height, rather than being truncated at two lines.
                        val smartWrapLines = capped(maxLines ?: 2)
                        findFittingWrapSize(text, availWidth, maxSize, floorSize, smartWrapLines)
                                ?.let { linesPlan(it, smartWrapLines) }
                                ?: TitlePlan(maxSize, listOf(text), marquee = true)
                    }
                }
            }
            else -> {
                // Compose: shrink on one line down to the floor, then two lines *at that floor*,
                // then accept the ellipsis. SmartTitleText never scrolls.
                val fitted = findFittingTextSize(text, availWidth, maxSize, floorSize)
                if (fitted != null) TitlePlan(fitted, listOf(text), false)
                else linesPlan(floorSize, capped(2))
            }
        }
    }

    /** Where a line set at [designed] pixels stops shrinking, as the watch decides it. */
    private fun shrinkFloor(designed: Float, minimumSp: Float): Float =
            WatchTextSize.shrinkFloor(designed, minimumSp * previewDpScale)

    private fun titleFloor(designed: Float): Float =
            shrinkFloor(designed, WatchTextSize.MIN_TITLE_SP)

    /** Draws a title at [baselineY] honoring the synced text mode via [planTitle] - the shared
     *  entry point every curated/expressive title block uses, so the preview matches the watch's
     *  AdaptiveTitleText (marquee/wrap/static/shrink/smart) instead of each face only ever
     *  shrinking-or-scrolling with no wrap tier. Returns the total height of every line drawn, so
     *  the caller can push whatever follows (e.g. the artist line) down accordingly.
     *
     *  [color] is the face's already-resolved colour (callers run it through [titleAlpha]).
     *  [minSize] mirrors AdaptiveTitleText's `minFontSize`, with the same default - a face that
     *  passes its own explicit floor on the watch must pass it here too. [designedTracking] is the tracking that face composed with: it survives unless the
     *  user actually moved the title tracking off zero, which is the same "a default means keep
     *  what this face designed" merge AdaptiveTitleText performs. */
    private fun drawAdaptiveTitle(
            canvas: Canvas,
            cx: Float,
            baselineY: Float,
            availWidth: Float,
            maxSize: Float,
            color: Int,
            textOverride: String? = null,
            bold: Boolean = true,
            minSize: Float = titleFloor(maxSize),
            designedTracking: Float = 0f,
            smartFallsBackToMarquee: Boolean = false,
            align: Paint.Align = Paint.Align.CENTER,
            bottomAnchored: Boolean = false,
            lineHeight: Float? = null,
            maxLines: Int? = null
    ): Float = drawTitlePlan(
            canvas,
            planTitle(availWidth, maxSize, minSize, textOverride, bold, smartFallsBackToMarquee,
                    maxLines),
            cx,
            baselineY,
            availWidth,
            color,
            bold,
            designedTracking,
            lineHeight,
            align = align,
            bottomAnchored = bottomAnchored)

    /** Draws an already-resolved [plan]. Split out of [drawAdaptiveTitle] for the faces that
     *  cannot pick their text width until they know how many lines the title settled on: on a
     *  round screen the usable chord narrows with depth, so those plan first, re-measure, and then
     *  draw - the same settle CarouselFace performs through AdaptiveTitleText's `onLineCount`.
     *
     *  [lineHeight] overrides the font's own leading for a face that composed a fixed one, given
     *  at the size the face designed and scaled to the size the plan settled on
     *  ([TitlePlan.leading]), as the watch's AdaptiveTitleText restates it in `em`. */
    private fun drawTitlePlan(
            canvas: Canvas,
            plan: TitlePlan,
            x: Float,
            baselineY: Float,
            availWidth: Float,
            color: Int,
            bold: Boolean = true,
            designedTracking: Float = 0f,
            lineHeight: Float? = null,
            align: Paint.Align = Paint.Align.CENTER,
            bottomAnchored: Boolean = false
    ): Float {
        // Same resolver drawArtistLine uses, and measured over the title's *whole* run rather
        // than one line of it: a title that wrapped reaches further down the circle than its first
        // baseline suggests, which is exactly the case a shared block inset used to get wrong in
        // the other direction.
        textPaint.typeface = titleTypeface(bold = bold)
        textPaint.textSize = plan.size
        // The face's leading at the size the title settled on, not at the one it was written for.
        @Suppress("NAME_SHADOWING") val lineHeight = lineHeight?.let(plan::leading)
        val planLineHeight = lineHeight
                ?: (textPaint.fontMetrics.descent - textPaint.fontMetrics.ascent)
        val runBottom = baselineY + planLineHeight * (plan.lines.size - 1)
        val line = blockLine(
                align,
                x,
                availWidth,
                top = if (bottomAnchored) baselineY - planLineHeight * plan.lines.size
                        else baselineY - plan.size,
                bottom = if (bottomAnchored) baselineY else runBottom,
                fitToScreen = face == "immersive")
        @Suppress("NAME_SHADOWING") val align = line.align
        @Suppress("NAME_SHADOWING") val x = line.x
        @Suppress("NAME_SHADOWING") val availWidth = line.width
        textPaint.textAlign = align
        textPaint.letterSpacing =
                if (titleTypographySpec.trackingEm == 0f) designedTracking
                else titleTypographySpec.trackingEm
        val fm = textPaint.fontMetrics
        val lineH = lineHeight ?: (fm.descent - fm.ascent)
        // Depth and Immersive stack their metadata upward from the bottom edge, so a title that
        // wrapped has to grow towards the top - their watch counterparts are bottom-aligned
        // Columns, where an extra line pushes everything above it up rather than overrunning the
        // artist line below.
        val baselineY = if (bottomAnchored) {
            baselineY - lineH * (plan.lines.size - 1)
        } else {
            baselineY
        }
        textPaint.color = titleOnCover(color, x, baselineY,
                minOf(plan.lines.maxOf { textPaint.measureText(it) }, availWidth), plan.lines.size, lineH)
        if (!titleBackdropSpec.isNone) {
            plan.lines.forEachIndexed { index, line ->
                drawTrackTextBackdrop(
                        canvas, titleBackdropSpec, line, x, baselineY + index * lineH)
            }
        }
        withTrackTextOutline(titleOutlineSpec) {
            if (plan.marquee) {
                // drawMarqueeText leaves the paint centred; the fill pass needs the line's own.
                drawMarqueeText(
                        canvas,
                        plan.lines.first(),
                        middleOf(align, x, availWidth),
                        baselineY,
                        availWidth)
                textPaint.textAlign = align
            } else {
                plan.lines.forEachIndexed { index, line ->
                    canvas.drawText(line, x, baselineY + index * lineH, textPaint)
                }
            }
        }
        resetTrackTextPaint()
        return lineH * plan.lines.size
    }

    /** [lineOnCover] for a title whose [color] has the user's opacity in it already. The watch settles
     *  the ink before that opacity, which is the user's own and stays what it is. */
    private fun titleOnCover(
            color: Int, x: Float, baseline: Float, width: Float, lines: Int = 1, lineHeight: Float = 0f
    ): Int {
        val own = titleTypographySpec.alpha
        if (faceOnCover == null || !titleHeld || own <= 0f) return color
        val designed = ColorUtils.setAlphaComponent(
                color, (Color.alpha(color) / own).roundToInt().coerceIn(0, 255))
        val ink = lineOnCover(designed, x, baseline, width, CoverInk.Size.LARGE,
                lines = lines, lineHeight = lineHeight, free = titleShadowSpec.isNone)
        return ColorUtils.setAlphaComponent(ink, titleTypographySpec.applyAlpha(Color.alpha(ink)))
    }

    /** [drawTitlePlan] for a title whose box starts at [top]. Returns where the box ends. */
    private fun drawTitleUnder(
            canvas: Canvas,
            plan: TitlePlan,
            x: Float,
            top: Float,
            availWidth: Float,
            color: Int,
            lineHeight: Float? = null
    ): Float {
        textPaint.typeface = titleTypeface(bold = false)
        textPaint.textSize = plan.size
        val baseline = baselineUnder(top, lineHeight?.let(plan::leading))
        return top + drawTitlePlan(
                canvas, plan, x, baseline, availWidth, color, bold = false, lineHeight = lineHeight)
    }

    /** [drawArtistLine] for a line whose box starts at [top]. Returns where the box ends. */
    private fun drawArtistUnder(
            canvas: Canvas,
            text: String,
            x: Float,
            top: Float,
            availWidth: Float,
            color: Int,
            designedSize: Float,
            designedTracking: Float = 0f
    ): Float {
        val height = artistLineHeight(designedSize)
        drawArtistLine(canvas, text, x, baselineUnder(top), availWidth, color, designedSize,
                designedTracking)
        return top + height
    }

    /** The artist line's height at [designedSize]. Leaves [textPaint] set for that line. */
    private fun artistLineHeight(designedSize: Float): Float {
        textPaint.typeface = artistTypeface(bold = false)
        textPaint.textSize = artistTypographySpec.scaled(designedSize)
        return naturalLineHeight()
    }

    private fun resolvedTreatment(mode: String, legacyDesaturated: Boolean): SurfaceColorTreatment {
        val global = SurfaceColorTreatment.fromPreference(
                colorTreatment, default = SurfaceColorTreatment.EXPRESSIVE)
        return SurfaceColorTreatment.fromPreference(mode, legacyDesaturated).resolveAgainst(global)
    }

    /**
     * The full three-colour palette for a surface, derived by the same `common` resolver the watch
     * uses. The preview previously had its own `when` over the treatment enum for the primary and
     * another for the companions; every treatment added since would have needed both to be edited
     * in step with the watch's copy, which is the drift this shared resolver removes.
     */
    private fun surfaceTriad(
            mode: String,
            custom: String,
            legacyDesaturated: Boolean,
            /** The element's own Tone; the watch-wide one unless it has been overridden. */
            modifier: ColorModifier = ColorModifier.fromPreference(colorModifier)
    ): ColorHarmony.Triad {
        val selected = SurfaceColorTreatment.fromPreference(mode, legacyDesaturated)
        if (selected == SurfaceColorTreatment.FOLLOW && modifier == ColorModifier.fromPreference(colorModifier)) {
            return globalTriad()
        }
        val fixed = (if (selected == SurfaceColorTreatment.FOLLOW) null else parseHexOrNull(custom))
                ?: parseHexOrNull(normalColor)
                ?: ACCENT_NEUTRAL
        return SurfacePaletteResolver.derive(
                resolvedTreatment(mode, legacyDesaturated),
                modifier,
                rawAlbumAccent(),
                rawSecondaryAccent(),
                rawTertiaryAccent(),
                fixed,
                colorHueShift,
                normalColorMulti,
                rawMaterialSeed(),
                rawBackdrop(),
                rawHighlight())
    }

    private fun resolveTint(
            mode: String,
            custom: String,
            legacyDesaturated: Boolean,
            modifier: ColorModifier = ColorModifier.fromPreference(colorModifier)
    ): Int = lit(surfaceTriad(mode, custom, legacyDesaturated, modifier).primary)

    private fun volumeAccent(): Int =
            resolveTint(volumeColorMode, volumeCustomColor, legacyDesaturated = false)

    private fun quickPanelAccent(): Int =
            resolveTint(quickPanelColorMode, quickPanelCustomColor, legacyDesaturated = false)

    private fun resolveSecondaryTint(mode: String, custom: String, legacyDesaturated: Boolean): Int =
            lit(surfaceTriad(mode, custom, legacyDesaturated).secondary)

    private fun resolveTertiaryTint(mode: String, custom: String, legacyDesaturated: Boolean): Int =
            lit(surfaceTriad(mode, custom, legacyDesaturated).tertiary)

    /** The inks of the volume or progress meter being drawn over a panel's own ground, which every
     *  colour of the meter goes through. Null anywhere else. */
    private var meterInk: MeterInk? = null

    private fun lit(color: Int): Int = meterInk?.lit(color) ?: color

    private fun lit(vararg colors: Int): IntArray = IntArray(colors.size) { lit(colors[it]) }

    private fun onLightTrack(color: Int): Int = meterInk?.lit(color, LIGHT_TRACK) ?: color

    private fun rawSecondaryAccent(): Int =
            (if (showsSampleCover()) sampleReading().colors?.secondary else liveSecondaryAccent)
                    ?: sameHueTone(rawAlbumAccent(), .42f)

    private fun rawTertiaryAccent(): Int =
            (if (showsSampleCover()) sampleReading().colors?.tertiary else liveTertiaryAccent)
                    ?: sameHueTone(rawAlbumAccent(), .68f)

    /** The raw (untreated) album accent triple currently driving this preview, with the same
     *  sample-art fallback used when nothing's playing - exposed so the color-treatment picker's
     *  per-option swatches (see ColorTreatmentPreference) match this preview exactly instead of
     *  re-extracting their own, possibly different, palette. */
    fun currentAlbumAccents(): Triple<Int, Int, Int> =
            Triple(rawAlbumAccent(), rawSecondaryAccent(), rawTertiaryAccent())

    /** The cover's background colour, read by the Backdrop color treatment. */
    private fun rawBackdrop(): Int? =
            if (showsSampleCover()) sampleReading().colors?.backdrop else liveBackdrop

    /** [rawBackdrop], for the treatment picker's swatches. */
    fun currentBackdrop(): Int? = rawBackdrop()

    /** The cover's most colourful part, read by the Highlight color treatment. */
    private fun rawHighlight(): Int? =
            if (showsSampleCover()) sampleReading().colors?.highlight else liveHighlight

    /** [rawHighlight], for the treatment picker's swatches. */
    fun currentHighlight(): Int? = rawHighlight()

    private fun volumeSecondaryAccent(): Int =
            resolveSecondaryTint(volumeColorMode, volumeCustomColor, false)

    private fun volumeTertiaryAccent(): Int =
            resolveTertiaryTint(volumeColorMode, volumeCustomColor, false)

    private fun quickPanelSecondaryAccent(): Int =
            resolveSecondaryTint(quickPanelColorMode, quickPanelCustomColor, false)

    private fun quickPanelTertiaryAccent(): Int =
            resolveTertiaryTint(quickPanelColorMode, quickPanelCustomColor, false)

    /** WatchTheme.accentForText: lift lightness so accents read on the dark screen. */
    private fun accentForText(color: Int): Int = PaletteTransforms.textAccent(color)

    /** Mirrors the watch's `artistColorChosen`: an artist colour the user picked, not "follow". */
    private fun artistColorChosen(): Boolean = artistMode != "follow"

    /**
     * The artist line's colour, mirroring the watch's `resolvedArtistTextColor`: the resolved tint
     * through the shared lightness floor, then the adaptive correction when the user enabled it.
     *
     * A dedicated funnel rather than folding the correction into [accentForText], which the AOD
     * tint and the queue accent also use - only the artist line has a measured background band.
     */
    private fun artistTextColor(): Int {
        val base = accentForText(
                resolveTint(artistMode, artistCustom, artistDesaturated, artistColorModifier))
        if (!artistAdaptiveContrast) return base
        // Mirrors the watch: Split's panel, not the shared backdrop, is under its artist line, and a
        // layout that writes on the cover settles the colour where the line lies (see onCover).
        if (face in BackgroundLayerStack.SELF_BACKDROP_FACES || face == "chat") return base
        val cover = sampleBackdropBand(TextAreas.artist(face))
        if (face in CoverInk.LAYOUTS) return CoverInk.lifted(base, cover, CoverInk.Size.SMALL)
        return cover?.let { AdaptiveTextContrast.adapt(base, it, Legibility.TEXT) } ?: base
    }

    /**
     * The user's chosen title colour, or null to leave every face its own - mirroring the watch's
     * `resolvedTitleTextColor`.
     *
     * "face" resolves no tint at all, which is what keeps an untouched install pixel-identical:
     * each miniature keeps drawing the literal its face was designed with.
     */
    private fun resolvedTitleColor(): Int? {
        if (titleColorMode == MiscPreferences.TITLE_COLOR_FACE_DEFAULT) return null
        val base = accentForText(
                resolveTint(titleColorMode, titleCustomColor, false, titleColorModifier))
        if (!titleAdaptiveContrast) return base
        if (face in BackgroundLayerStack.SELF_BACKDROP_FACES || face == "chat") return base
        val cover = sampleBackdropBand(TextAreas.title(face))
        if (face in CoverInk.LAYOUTS) return CoverInk.lifted(base, cover, CoverInk.Size.LARGE)
        // Large text: 3:1, as on the watch's resolvedTitleTextColor.
        return cover?.let { AdaptiveTextContrast.adapt(base, it, Legibility.GLYPH) } ?: base
    }

    // --- Ink on the cover ---------------------------------------------------------------------------
    //
    // The watch's rememberCoverLine, for a Canvas: a layout of CoverInk.LAYOUTS hands every line, icon
    // and progress bar over with the colour it was designed in and where it lies.

    /** The layout whose own text is being drawn on the cover, null on any other surface. */
    private var faceOnCover: String? = null

    private var playerGroundRead: GroundPicture? = null
    private var playerGroundKey: List<Any?>? = null
    private var coverGroundRead: GroundPicture? = null
    private var coverGroundFace: String? = null

    /** The player's backdrop as it can be measured, mirroring `MainActivity.playerGround`. */
    private fun playerGround(): GroundPicture? {
        val small = composedBackdrop() ?: return null
        playerGroundRead?.takeIf { playerGroundKey === composedBackdropKey }?.let { return it }
        val style = PlayerBackgroundStyle.fromPreference(artStyle)
        val pixels = IntArray(small.width * small.height)
        // Split has its panel even where its cover is hidden, and that is in the picture already.
        if (style.hidesArtwork && face != "split") pixels.fill(style.flatAlbumFill?.let(::flatAlbumFillColor) ?: Color.BLACK)
        else small.getPixels(pixels, 0, small.width, 0, 0, small.width, small.height)
        playerGroundKey = composedBackdropKey
        coverGroundFace = null
        val bare = GroundPicture(small.width, small.height, pixels)
        sceneVeil = CoverInk.sceneVeil(face, bare)
        return bare.under(sceneVeil).also { playerGroundRead = it }
    }

    /** What is laid over the cover behind a scene, settled with [playerGround]. */
    private var sceneVeil = 0

    private fun coverGround(): GroundPicture? {
        val drawn = faceOnCover ?: return null
        val ground = playerGround() ?: return null
        if (coverGroundFace != drawn) {
            coverGroundRead = CoverInk.groundOf(drawn, ground)
            coverGroundFace = drawn
        }
        return coverGroundRead
    }

    /** [designed] as it is drawn between these edges of the canvas. */
    private fun onCover(
            designed: Int, left: Float, top: Float, right: Float, bottom: Float,
            size: CoverInk.Size = CoverInk.Size.LARGE
    ): Int {
        val ground = coverGround() ?: return designed
        val bounds = frameGeometry?.bounds?.takeIf { it.height() > 0f } ?: return designed
        return CoverInk.of(designed, ground.band(TextAreas.row(
                (left - bounds.left) / bounds.width(), (right - bounds.left) / bounds.width(),
                (top - bounds.top) / bounds.height(), (bottom - bounds.top) / bounds.height())), size)
    }

    /** [onCover] for letters. */
    private fun lettersAt(
            designed: Int, left: Float, top: Float, right: Float, bottom: Float, size: CoverInk.Size,
            lead: Int = designed
    ): CoverInk.Letters {
        val ground = coverGround() ?: return CoverInk.Letters(designed)
        val bounds = frameGeometry?.bounds?.takeIf { it.height() > 0f } ?: return CoverInk.Letters(designed)
        val from = (top - bounds.top) / bounds.height()
        val to = (bottom - bounds.top) / bounds.height()
        // The View faces measure every line in one width, see classicBand.
        if (faceOnCover == "classic" || faceOnCover == "matejdro") {
            if (!titleBackdropSpec.isNone || !titleOutlineSpec.isNone) return CoverInk.Letters(designed)
            return CoverInk.letters(designed, ground.band(TextAreas.line(from, to)), size, lead)
        }
        return CoverInk.letters(designed, ground.band(TextAreas.row(
                (left - bounds.left) / bounds.width(), (right - bounds.left) / bounds.width(), from, to)), size, lead)
    }

    /** The ink of [lettersAt], with the soft shadow that goes with it on [textPaint]. [free] says that
     *  the user has not chosen a shadow of their own. */
    private fun lettersOnCover(
            designed: Int, left: Float, top: Float, right: Float, bottom: Float, size: CoverInk.Size,
            free: Boolean = true
    ): Int = if (faceOnCover == null) designed
            else holdLetters(lettersAt(designed, left, top, right, bottom, size), free)

    private fun holdLetters(drawn: CoverInk.Letters, free: Boolean): Int {
        if (free) {
            if (drawn.shadowed) {
                textPaint.setShadowLayer(CoverInk.SHADOW_BLUR_DP * previewDpScale, 0f, 0f, CoverInk.SHADOW)
            } else {
                textPaint.clearShadowLayer()
            }
        }
        return drawn.ink
    }

    /** [lettersOnCover] for a line of [width] on [baseline], written by [textPaint] as it stands. */
    private fun lineOnCover(
            designed: Int, x: Float, baseline: Float, width: Float, size: CoverInk.Size,
            align: Paint.Align = textPaint.textAlign, lines: Int = 1, lineHeight: Float = 0f,
            free: Boolean = true
    ): Int {
        if (faceOnCover == null) return designed
        val left = when (align) {
            Paint.Align.LEFT -> x
            Paint.Align.RIGHT -> x - width
            else -> x - width / 2f
        }
        return lettersOnCover(designed, left, baseline + textPaint.ascent(), left + width,
                baseline + lineHeight * (lines - 1) + textPaint.descent(), size, free)
    }

    /** As the watch's `titleHeld` and `artistHeld`: a plate or an outline of the user's choice is what
     *  the line reads on instead, and a colour of theirs follows their own switch. */
    private val titleHeld: Boolean
        get() = titleBackdropSpec.isNone && titleOutlineSpec.isNone &&
                (titleAdaptiveContrast || titleColorMode == MiscPreferences.TITLE_COLOR_FACE_DEFAULT)
    private val artistHeld: Boolean get() = artistBackdropSpec.isNone && artistAdaptiveContrast

    /** What lies behind the row of buttons of the layouts with one, as the watch's `rowGround` has it. */
    private fun rowGround(): RowGround =
            playerGround()?.takeIf { face in CoverInk.WITH_ROW }?.let(RowGround::on) ?: RowGround()

    /** What lies behind a line of Classic or Matejdro from [top] to [bottom] of the canvas. */
    private fun classicBand(geometry: PreviewGeometry, top: Float, bottom: Float): BackdropBand? =
            playerGround()?.band(TextAreas.line((top - geometry.bounds.top) / geometry.bounds.height(),
                    (bottom - geometry.bounds.top) / geometry.bounds.height()))

    /** What they write in there where their design says white: the watch's `applyClassicInk`. The
     *  letters get their soft shadow with it, unless the user chose one ([free]). */
    private fun classicInk(band: BackdropBand?, free: Boolean = true): Int =
            if (!titleBackdropSpec.isNone || !titleOutlineSpec.isNone) Color.WHITE
            else holdLetters(CoverInk.letters(Color.WHITE, band), free)

    private fun classicTitle(band: BackdropBand?): Int {
        val free = titleShadowSpec.isNone && titleBackdropSpec.isNone && titleOutlineSpec.isNone
        val ink = titleAlpha(classicInk(band, free))
        return if (titleAdaptiveContrast && resolvedTitleColor() != null) {
            holdLetters(CoverInk.letters(ink, band), free)
        } else ink
    }

    private fun classicArtist(band: BackdropBand?): Int {
        val free = artistShadowSpec.isNone && artistBackdropSpec.isNone && artistOutlineSpec.isNone
        return when {
            !isPlayingShown() -> classicInk(band, free)
            artistAdaptiveContrast ->
                holdLetters(CoverInk.letters(artistTextColor(), band, CoverInk.Size.SMALL), free)
            else -> artistTextColor()
        }
    }

    private fun sampleBackdropBand(area: TextArea): BackdropBand? =
            sampleBackdropBand(area.left, area.right, area.top, area.bottom)

    /** The strip the top-centre clock sits on, matching the watch's `clockBand`. */
    private fun clockBand(): BackdropBand? = sampleBackdropBand(TextAreas.CLOCK)

    /**
     * [composedBackdrop] read over a band, mirroring the watch's `sampleBackdropBand` through the
     * shared [AdaptiveTextContrast.backdropBand] and [BackdropBand.forEachSamplePoint] - the same
     * points of the same band, so the two answer alike over a busy cover.
     */
    private fun sampleBackdropBand(
            leftFraction: Float,
            rightFraction: Float,
            topFraction: Float,
            bottomFraction: Float
    ): BackdropBand? = AdaptiveTextContrast.backdropBand(
            PlayerBackgroundStyle.fromPreference(artStyle),
            flatFillLuminance = { slot ->
                AdaptiveTextContrast.relativeLuminance(flatAlbumFillColor(slot))
            }) {
        val composed = composedBackdrop() ?: return@backdropBand null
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

    /** Mirrors `MainActivity.flatAlbumFillColor`. */
    private fun flatAlbumFillColor(slot: AlbumFillSlot): Int = PaletteTransforms.tonalSurface(
            when (slot) {
                AlbumFillSlot.PRIMARY -> albumAccent()
                AlbumFillSlot.SECONDARY -> albumSecondaryAccent()
                AlbumFillSlot.TERTIARY -> albumTertiaryAccent()
            },
            .24f,
            PaletteTransforms.FACE_MIN_SAT,
            PaletteTransforms.FACE_MAX_SAT)

    private var composedBackdropCache: Bitmap? = null
    private var composedBackdropKey: List<Any?>? = null

    /**
     * A small picture of the miniature's backdrop - the artwork as drawn and every background
     * layer over it - mirroring the watch's `MainActivity.composedBackdrop`, which is what the
     * text corrections measure there. Rebuilt only when something it draws changes.
     */
    private fun composedBackdrop(): Bitmap? {
        if (deviceWidthDp <= 0f || deviceHeightDp <= 0f) return null
        val w = COMPOSED_BACKDROP_PX
        val h = composedHeight(w)
        val key = composedKey(w, h)
        composedBackdropCache?.takeIf { !it.isRecycled && key == composedBackdropKey }?.let {
            return it
        }
        val bitmap = composedBackdropCache
                ?.takeIf { !it.isRecycled && it.width == w && it.height == h }
                ?: Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        composeBackdrop(bitmap)
        composedBackdropCache = bitmap
        composedBackdropKey = key
        return bitmap
    }

    private fun composedHeight(width: Int): Int = (width *
            (deviceHeightDp / deviceWidthDp).coerceIn(0.5f, 2f)).roundToInt().coerceAtLeast(1)

    /** Everything that decides how the backdrop looks. */
    private fun composedKey(w: Int, h: Int): List<Any?> = listOf(
            displayedArt()?.let { System.identityHashCode(it) },
            albumBlurRadius,
            artStyle, artFilter, focusedPreference, backgroundLayers, face, coverShapeValue, splitPanel,
            albumAccent(), albumSecondaryAccent(), albumTertiaryAccent(), w, h, deviceRound)

    /** Fills [bitmap] with the player's backdrop. */
    private fun composeBackdrop(bitmap: Bitmap) = drawSmall(bitmap) { canvas, geometry ->
        drawPlayerBackdrop(canvas, geometry) { value -> value * geometry.dpScale }
        if (face == "split") {
            fillPaint.shader = null
            fillPaint.color = CoverInk.splitWash(
                    tonal(albumAccent(), SPLIT_PANEL_LIGHTNESS, .18f, .62f),
                    showsCover = splitPanel == SplitPanelStyle.BLUR && faceArtwork() != null &&
                            !PlayerBackgroundStyle.fromPreference(artStyle).hidesArtwork)
            canvas.drawRect(geometry.bounds.left, geometry.bounds.height() * SPLIT_SEAM_FRACTION,
                    geometry.bounds.right, geometry.bounds.bottom, fillPaint)
        }
        drawBackgroundLayers(canvas, geometry)
        drawCoverFrame(canvas, geometry, face)
    }

    /**
     * Fills [bitmap] with a backdrop, drawn by this view's own backdrop functions, so the picture
     * measured is the picture shown.
     *
     * Those functions share this view's Paints, and a text colour can be asked for in the middle
     * of a face's drawing, between a Paint being set up and used; the Paints are therefore put back
     * exactly as they were.
     */
    private fun drawSmall(bitmap: Bitmap, draw: (Canvas, PreviewGeometry) -> Unit) {
        val w = bitmap.width
        val h = bitmap.height
        bitmap.eraseColor(Color.BLACK)
        val canvas = Canvas(bitmap)
        val scale = w / deviceWidthDp
        val bounds = RectF(0f, 0f, w.toFloat(), h.toFloat())
        val geometry = PreviewGeometry(
                bounds = bounds,
                cx = bounds.centerX(),
                cy = bounds.centerY(),
                radius = min(w, h) / 2f,
                dpScale = scale,
                round = deviceRound != false)
        val paints = listOf(fillPaint, strokePaint, bitmapPaint, textPaint)
        val saved = paints.map { Paint(it) }
        try {
            draw(canvas, geometry)
        } finally {
            paints.forEachIndexed { index, paint -> paint.set(saved[index]) }
        }
    }

    // --- What a panel lies on. The watch reads its panels' grounds in PanelBackdropView and
    // MainActivity.settlePanelGround; this is the same reading of this view's own drawing. ---

    /** The ground of [panel] with the veil on it, and that veil. */
    private class PanelGround(val key: List<Any?>, val picture: GroundPicture, val veil: Int)

    private var panelGroundRead: PanelGround? = null

    private val turnedOver by lazy {
        Paint().apply { colorFilter = ColorMatrixColorFilter(MeterInk.MIRROR) }
    }

    private fun panelGround(panel: PreviewSurface): PanelGround? {
        if (deviceWidthDp <= 0f || deviceHeightDp <= 0f) return null
        val w = GroundPicture.SIDE_PX
        val h = composedHeight(w)
        val key = composedKey(w, h) + listOf(
                panel, overlayBackdropStyle, volumeStyle, volumeBackdropStyle, seekStyle,
                progressStyle, progressBackdropStyle, quickPanelStyle, quickPanelBackdropStyle,
                queueStyle, queueBackdropStyle, lyricsBackdropStyle, volumeAccent(),
                resolveTint(progressMode, progressCustom, progressDesaturated),
                quickPanelAccent(), queueAccent(), lyricsAccent())
        panelGroundRead?.takeIf { it.key == key }?.let { return it }
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        drawSmall(bitmap) { canvas, geometry -> drawPanelBackdrop(canvas, geometry, panel) }
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        bitmap.recycle()
        val bare = GroundPicture(w, h, pixels)
        val veil = GroundVeil.of(bare.reading)
        return PanelGround(key, bare.under(veil), veil).also { panelGroundRead = it }
    }

    /** Where [panel] writes, or black where its ground cannot be read. */
    private fun panelReading(panel: PreviewSurface): BackdropBand =
            panelGround(panel)?.picture?.reading ?: WindowColors.BLACK_GROUND

    /** The ground of [panel] as the watch shows it, with the veil that lets its text be read. */
    private fun drawPanelGround(canvas: Canvas, geometry: PreviewGeometry, panel: PreviewSurface) {
        drawPanelBackdrop(canvas, geometry, panel)
        val veil = panelGround(panel)?.veil ?: 0
        if (veil == 0) return
        fillPaint.shader = null
        fillPaint.style = Paint.Style.FILL
        fillPaint.color = veil
        canvas.drawRect(geometry.bounds, fillPaint)
    }

    /**
     * Runs [draw], a meter along [tracks], in inks that are seen on the ground of [panel]. Mirrors
     * the watch's MeterGround. Without tracks the meter is taken to lie in the middle.
     */
    private inline fun drawMeterOn(
            canvas: Canvas,
            geometry: PreviewGeometry,
            panel: PreviewSurface,
            tracks: List<MeterTrack>,
            strokePx: Float,
            skin: PanelSkin?,
            draw: () -> Unit
    ) {
        val ground = panelGround(panel)?.picture
        if (ground == null || skin?.meterOnPlate == true) {
            draw()
            return
        }
        val bounds = geometry.bounds
        val ink = MeterInk.on(
                ground.along(tracks, bounds.width(), bounds.height(), bounds.left, bounds.top),
                ownColours = skin != null)
        if (ink.bed != 0) {
            tracks.forEach {
                VolumeFx.bed(canvas, it, strokePx * (if (skin == null) 2.2f else 2.8f), ink.bed,
                        strokePaint, previewMeterPath)
            }
        }
        val layer = if (ink.mirrored) canvas.saveLayer(null, turnedOver) else -1
        // As on the watch, a layout's own meter is only given other colours where it is turned over.
        meterInk = ink.takeIf { skin == null || it.mirrored }
        draw()
        meterInk = null
        if (layer >= 0) canvas.restoreToCount(layer)
    }

    /** The player's own ring, in inks that are seen where all of the cover round it is light.
     *  Mirrors the watch's `playerRingGround`. */
    private fun drawPlayerRing(canvas: Canvas, geometry: PreviewGeometry, dp: (Float) -> Float) {
        val ink = playerRingInk()
        val layer = if (ink == null) -1 else canvas.saveLayer(null, turnedOver)
        meterInk = ink
        drawEdgeSeekRing(canvas, geometry.cx, geometry.cy, geometry.radius, dp)
        meterInk = null
        if (layer >= 0) canvas.restoreToCount(layer)
    }

    private fun playerRingInk(): MeterInk? =
            if (face in BackgroundLayerStack.SELF_BACKDROP_FACES) null else playerGround()?.ringInk

    /** Runs [draw], a readout of [style], turned over where [ReadoutPlates] and the ground of
     *  [panel] ask for it. */
    private inline fun drawReadoutOn(
            canvas: Canvas,
            panel: PreviewSurface,
            style: String,
            draw: () -> Unit
    ) {
        val turned = ReadoutPlates.showsGround(style) &&
                Legibility.inkOver(panelReading(panel)) == Legibility.BLACK
        val layer = if (turned) canvas.saveLayer(null, turnedOver) else -1
        draw()
        if (layer >= 0) canvas.restoreToCount(layer)
    }

    private fun tonal(accent: Int, lightness: Float, minSat: Float, maxSat: Float): Int =
            PaletteTransforms.tonalSurface(accent, lightness, minSat, maxSat)

    /** Mirrors MainActivity.liftedAccent on the watch: raises a near-black album accent to a
     *  lightness that survives being used as text or a hairline rather than as a fill. */
    private fun liftedAccent(color: Int): Int {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(color, hsl)
        if (hsl[2] >= 0.4f) return color
        hsl[2] = 0.45f
        return ColorUtils.HSLToColor(hsl)
    }

    // --- Drawing ---

    private data class PreviewGeometry(
            val bounds: RectF,
            val cx: Float,
            val cy: Float,
            val radius: Float,
            val dpScale: Float,
            val round: Boolean
    )

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return
        marqueeDelayMs = Long.MAX_VALUE
        transientAnimationActive = false
        wavePreviewActive = false
        // A shadow set for track text and not reset cannot survive into the next frame's unrelated
        // text. Within a frame the pairing above is what keeps it honest.
        textPaint.clearShadowLayer()

        val geometry = previewGeometry()
        // Held for the frame so the shared text helpers can ask where the glass is. They receive a
        // baseline and a band but not the screen, and the round-screen inset a moved block needs
        // is a function of both - see blockLine.
        frameGeometry = geometry
        val dp: (Float) -> Float = { value -> value * geometry.dpScale }

        drawDeviceShadow(canvas, geometry)

        canvas.save()
        canvas.clipPath(screenClip)

        when (surface) {
            PreviewSurface.PLAYER, PreviewSurface.MINI_BUTTONS ->
                drawPlayerSurface(canvas, geometry, dp)
            PreviewSurface.AOD -> drawAodSurface(canvas, geometry, dp)
            PreviewSurface.VOLUME -> drawVolumeSurface(canvas, geometry, dp)
            PreviewSurface.SEEK -> drawSeekSurface(canvas, geometry, dp)
            PreviewSurface.QUICK_PANEL -> drawQuickPanelSurface(canvas, geometry, dp)
            PreviewSurface.QUEUE -> drawQueueSurface(canvas, geometry, dp)
            PreviewSurface.LYRICS -> drawLyricsSurface(canvas, geometry, dp)
        }

        canvas.restore()
        marqueeEpochs.keys.retainAll(marqueeSeen)
        marqueeSeen.clear()

        // A playback tick can redraw us before the previous request fires. Keep just one
        // pending frame. The marquee travels by elapsed time, independent of refresh rate.
        removeCallbacks(advanceMarquee)
        if (animated && isShown && windowVisibility == VISIBLE && !moderationPreviewMode) {
            when {
                transientAnimationActive || wavePreviewActive -> postInvalidateOnAnimation()
                marqueeDelayMs != Long.MAX_VALUE ->
                    postDelayed(advanceMarquee, marqueeDelayMs.coerceAtLeast(32L))
            }
        }
    }

    /**
     * Moves [wave] on to this frame, and asks for the next one for as long as it moves. A miniature
     * that only makes a picture shows the wave standing: it has no next frame, and would catch one
     * that starts to rise lying flat.
     */
    private fun previewWave(wave: WaveClock, playing: Boolean): WaveClock {
        if (wave.advance(playing, isShown, previewAnimationTimeMillis())) {
            wavePreviewActive = true
        }
        return wave
    }

    /** The progress wave lies flat while the music is paused, but not while it is being chosen: a
     *  flat one looks like the other styles. */
    private fun previewProgressWave(): WaveClock = previewWave(progressWave,
            isPlayingShown() || focusedPreference == MiscPreferences.WEAR_PROGRESS_STYLE.key ||
                    focusedPreference == MiscPreferences.WEAR_SEEK_LAYOUT.key)

    private var screenGeometry: PreviewGeometry? = null
    private val screenClip = Path()

    private fun previewGeometry(): PreviewGeometry {
        screenGeometry?.let { return it }
        val viewMin = min(width, height).toFloat()
        val margin = viewMin * PREVIEW_MARGIN
        val availableWidth = (width - margin * 2f).coerceAtLeast(1f)
        val availableHeight = (height - margin * 2f).coerceAtLeast(1f)
        val scale = min(availableWidth / deviceWidthDp, availableHeight / deviceHeightDp)
        val screenWidth = deviceWidthDp * scale
        val screenHeight = deviceHeightDp * scale
        val left = (width - screenWidth) / 2f
        val top = (height - screenHeight) / 2f
        val bounds = RectF(left, top, left + screenWidth, top + screenHeight)
        return PreviewGeometry(
                bounds = bounds,
                cx = bounds.centerX(),
                cy = bounds.centerY(),
                radius = min(bounds.width(), bounds.height()) / 2f,
                dpScale = scale,
                round = deviceRound != false
        ).also { geometry ->
            screenClip.rewind()
            if (geometry.round) {
                screenClip.addCircle(geometry.cx, geometry.cy, geometry.radius, Path.Direction.CW)
            } else {
                screenClip.addRoundRect(bounds, 10f * scale, 10f * scale, Path.Direction.CW)
            }
            screenGeometry = geometry
        }
    }

    // --- One element at a time, for a style picker's cells ----------------------------------------
    //
    // A cell of a picker shows only the thing being chosen - one mini button, one queue row, the
    // ring alone - drawn by the very functions that draw it on the whole screen, at a scale where it
    // can be read. The whole watch stands above the grid, where the choice is seen in place.

    /**
     * The size [element] is drawn at, in the watch's own dp, or null when this face has nothing of
     * that kind to show alone and the cell should draw the whole watch.
     */
    internal fun elementBox(element: PreviewElement): SizeF? {
        // The whole screen with the margin onDraw leaves round it, so a round element fills a cell
        // as the watch fills the preview.
        val disc = SizeF(deviceWidthDp / (1f - PREVIEW_MARGIN * 2f),
                deviceHeightDp / (1f - PREVIEW_MARGIN * 2f))
        return when (element) {
            PreviewElement.WATCH -> null
            // Wide enough for the widest pill, and the same for every shape, so their sizes can
            // be compared cell against cell.
            PreviewElement.BUTTON -> SizeF(
                    if (face == "classic") ELEMENT_CLASSIC_BUTTON_WIDTH_DP
                    else ELEMENT_BUTTON_WIDTH_DP,
                    if (MiniButtonPlacement.isHostedByFace(face)) ELEMENT_HOSTED_BUTTON_HEIGHT_DP
                    else ELEMENT_BUTTON_HEIGHT_DP)
            PreviewElement.BUTTON_ARRANGEMENT, PreviewElement.RING, PreviewElement.BACKDROP -> disc
            // Split paints an opaque backdrop of its own, which no artwork style reaches. A layout
            // of the shared drawings lays its whole picture over the artwork, so a cell with the
            // artwork alone would show a screen the watch never draws: those cells are the watch.
            PreviewElement.ARTWORK -> if (face == "split" || face in SceneFaces.KEYS) null else disc
            PreviewElement.TRANSPORT_ROW -> transportRowSizeDp()?.let {
                SizeF(it.width + ELEMENT_ROOM_DP, it.height + ELEMENT_ROOM_DP)
            }
            PreviewElement.QUEUE_ROW -> SizeF(queueRowWidthDp() + ELEMENT_ROOM_DP,
                    queueRowPlan().second.heightDp * QUEUE_PREVIEW_ROW_SCALE + ELEMENT_ROOM_DP)
            PreviewElement.UP_NEXT_ROW -> upNextRowSizeDp().let {
                SizeF(it.width + ELEMENT_ROOM_DP, it.height + ELEMENT_ROOM_DP)
            }
        }
    }

    /**
     * Draws [element] alone into [canvas], which is [widthPx] by [heightPx] in [elementBox]'s
     * proportions, on black as on the watch. Whatever is outside its shape is left transparent.
     */
    internal fun drawElement(canvas: Canvas, element: PreviewElement, widthPx: Int, heightPx: Int) {
        val box = elementBox(element) ?: return
        val scale = widthPx / box.width
        val screenWidth = deviceWidthDp * scale
        val screenHeight = deviceHeightDp * scale
        val cx = widthPx / 2f
        val cy = heightPx / 2f
        val bounds = RectF(cx - screenWidth / 2f, cy - screenHeight / 2f,
                cx + screenWidth / 2f, cy + screenHeight / 2f)
        val geometry = PreviewGeometry(bounds, cx, cy, min(screenWidth, screenHeight) / 2f,
                scale, deviceRound != false)
        frameGeometry = geometry
        textPaint.clearShadowLayer()
        val dp: (Float) -> Float = { value -> value * scale }

        val shape = Path().apply {
            when {
                element.isDisc && geometry.round ->
                    addCircle(cx, cy, geometry.radius, Path.Direction.CW)
                element.isDisc -> addRoundRect(bounds, dp(10f), dp(10f), Path.Direction.CW)
                else -> addRoundRect(RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat()),
                        dp(12f), dp(12f), Path.Direction.CW)
            }
        }
        fillPaint.shader = null
        fillPaint.style = Paint.Style.FILL
        fillPaint.color = Color.BLACK
        canvas.drawPath(shape, fillPaint)

        when (element) {
            PreviewElement.WATCH -> Unit
            PreviewElement.BUTTON -> drawElementButton(canvas, geometry, dp)
            PreviewElement.BUTTON_ARRANGEMENT -> {
                if (GlassLook.ofButton(buttonsBgStyle) != null) drawBehindControls(canvas, geometry, dp)
                strokePaint.shader = null
                strokePaint.pathEffect = null
                strokePaint.style = Paint.Style.STROKE
                strokePaint.strokeWidth = dp(2f)
                strokePaint.color = ELEMENT_OUTLINE
                canvas.drawCircle(cx, cy, geometry.radius - dp(1f), strokePaint)
                drawMiniButtons(canvas, cx, cy, geometry.radius, dp, elementMiniIcons())
            }
            PreviewElement.TRANSPORT_ROW -> {
                val layout = if (face in TransportRow.faces) elementTransportLayout() else null
                canvas.save()
                layout?.let { canvas.translate(0f, -2f * geometry.radius * (it.controls - .5f)) }
                // They always lie on the cover, and some of them let it show.
                drawBehindControls(canvas, geometry, dp)
                when {
                    layout != null -> drawTransportButtons(canvas, geometry, dp, layout)
                    face == "expressive" -> drawExpressiveTransport(canvas, cx, cy, dp)
                    else -> drawMaterialTransport(canvas, cx, cy, geometry.radius, dp)
                }
                canvas.restore()
            }
            PreviewElement.RING -> drawPlayerRing(canvas, geometry, dp)
            PreviewElement.QUEUE_ROW -> drawElementQueueRow(canvas, geometry, dp)
            PreviewElement.UP_NEXT_ROW -> {
                drawPanelGround(canvas, geometry, PreviewSurface.QUICK_PANEL)
                val size = upNextRowSizeDp()
                drawQuickPanelUpNextRow(canvas, RectF(cx - dp(size.width) / 2f,
                        cy - dp(size.height) / 2f, cx + dp(size.width) / 2f,
                        cy + dp(size.height) / 2f), dp, quickPanelAccent())
            }
            PreviewElement.BACKDROP -> drawPanelBackdrop(canvas, geometry, surface,
                    // The shared choice has no panel of its own: its picture is that background,
                    // not whatever the panel on screen chose for itself.
                    own = OverlayBackdropResolver.SHARED.takeIf {
                        focusedPreference == MiscPreferences.WEAR_OVERLAY_BACKDROP_STYLE.key
                    })
            PreviewElement.ARTWORK -> {
                drawPlayerBackdrop(canvas, geometry, dp)
                drawBackgroundLayers(canvas, geometry)
                drawCoverFrame(canvas, geometry, face)
            }
        }

        // Cut to the shape afterwards, with a smooth edge: a clip would leave it jagged.
        shape.fillType = Path.FillType.INVERSE_WINDING
        canvas.drawPath(shape, elementCutPaint)
        frameGeometry = null
    }

    /** The configured buttons, or the sample ones, whatever the playback state shows. */
    private fun elementMiniIcons(): List<PreviewActionIcon> =
            miniButtonIcons.ifEmpty { demoMiniButtonIcons }

    private fun drawElementButton(canvas: Canvas, geometry: PreviewGeometry, dp: (Float) -> Float) {
        val icons = elementMiniIcons()
        val icon = icons.firstOrNull() ?: return
        if (GlassLook.ofButton(buttonsBgStyle) != null) drawBehindControls(canvas, geometry, dp)
        if (MiniButtonPlacement.isHostedByFace(face)) {
            val diameter = (2f * geometry.radius * CHAT_ACTION_DIAMETER_FRACTION).coerceIn(
                    dp(CHAT_ACTION_MIN_DESIGNED_DIAMETER_DP),
                    dp(CHAT_ACTION_MAX_DESIGNED_DIAMETER_DP))
            drawChatMiniButtons(canvas, listOf(icon), { geometry.cx }, { geometry.cy }, diameter,
                    albumAccent(), dp)
            return
        }
        val mini = previewMiniGeometry(icons.size, geometry.cy, geometry.radius, dp)
        val layer = saveMiniOpacityLayer(canvas, geometry.cx, geometry.cy, geometry.radius)
        val paint = miniButtonPaint(dp)
        if (buttonsShape == MiniButtonForms.MIXED) {
            // One button would show one form, and nothing of what this choice is about.
            canvas.save()
            canvas.scale(ELEMENT_MIXED_SCALE, ELEMENT_MIXED_SCALE, geometry.cx, geometry.cy)
            for (i in MiniButtonForms.row.indices) {
                drawMiniButton(canvas, icons[i % icons.size], i,
                        geometry.cx + (i - 1) * mini.pillWidth * ELEMENT_MIXED_STEP, geometry.cy, 0f, mini,
                        paint, dp)
            }
            canvas.restore()
        } else {
            drawMiniButton(canvas, icon, 0, geometry.cx, geometry.cy, 0f, mini, paint, dp)
        }
        layer?.let(canvas::restoreToCount)
    }

    /** The room that previous, play and next take in the largest of their styles, in dp, or null where
     *  the layout has no such row. */
    private fun transportRowSizeDp(): SizeF? {
        val screen = min(deviceWidthDp, deviceHeightDp)
        return when (face) {
            "expressive" -> GlassSheet.expressive(screen).run { SizeF(right - left, bottom - top) }
            "material" -> GlassSheet.material(screen).run { SizeF(right - left, bottom - top) }
            in TransportRow.faces -> {
                val layout = elementTransportLayout()
                val side = screen * layout.stepSize
                SizeF(2f * screen * maxOf(abs(layout.stepX(true)), abs(layout.stepX(false))) + side,
                        maxOf(screen * layout.centerSize,
                                side + 2f * screen * abs(layout.stepY - layout.controls)))
            }
            else -> null
        }
    }

    private fun elementTransportLayout(): TransportRow.Layout {
        val screen = min(deviceWidthDp, deviceHeightDp)
        // Laid out as on the watch, in its own dp, with the screen's middle at its radius.
        val geometry = PreviewGeometry(RectF(0f, 0f, screen, screen), screen / 2f, screen / 2f,
                screen / 2f, 1f, deviceRound != false)
        return transportLayout(face, geometry, { it }, if (trackTimeVisible()) timeText() else null)
    }

    private fun drawElementQueueRow(canvas: Canvas, geometry: PreviewGeometry, dp: (Float) -> Float) {
        drawPanelGround(canvas, geometry, PreviewSurface.QUEUE)
        val ground = panelReading(PreviewSurface.QUEUE)
        val (appearance, layout) = queueRowPlan()
        val unit = dp(1f) * QUEUE_PREVIEW_ROW_SCALE
        val width = dp(queueRowWidthDp())
        val height = layout.heightDp * unit
        val rect = RectF(geometry.cx - width / 2f, geometry.cy - height / 2f,
                geometry.cx + width / 2f, geometry.cy + height / 2f)
        val accent = queueAccent()
        val route = if (appearance.style.route) QueueRowSkins.routeColors(accent, ground) else null
        route?.let {
            drawPreviewRoute(canvas, listOf(rect.left + layout.stationCenterDp * unit to rect.centerY()),
                    playingIndex = 0, colors = it, unit = unit)
        }
        drawQueueRow(canvas, rect, appearance, layout,
                QueueRowSkins.resolve(queueStyle, true, accent, queueSecondaryAccent(),
                        queueTertiaryAccent(), ground),
                unit, true, QueueShape.node(0), queuedSong(0), route, dp)
    }

    private fun upNextRowSizeDp(): SizeF {
        val stack = if (face in TransportRow.faces && quickPanelLayout == "stacked") {
            QuickPanelGeometry.transportStack(deviceWidthDp, quickPanelPreviewButtons().size,
                    showTrackTitle, showTrackArtist,
                    QueueRowLayout.contentHeightDp(listRowSize) + 24f,
                    quickPanelRowCornerDp(quickPanelStyle), deviceRound != false)
        } else null
        return SizeF(stack?.nextWidth ?: (deviceWidthDp * .88f), stack?.nextHeight ?: 54f)
    }

    private fun drawDeviceShadow(canvas: Canvas, geometry: PreviewGeometry) {
        val clipped = (parent as? ViewGroup)?.clipChildren != false
        val shadow = PreviewShadow.within(
                if (clipped) height - geometry.bounds.bottom else null, geometry.dpScale)
        if (shadow.spread <= 0f) return
        val stops = PreviewShadow.STOPS
        if (geometry.round) {
            val edge = geometry.radius
            val reach = edge + shadow.spread
            // The colours go on past the shadow, see-through. Right at their end some graphics chips
            // start them over, which drew a dotted arc around the watch.
            val end = reach * 1.2f
            // A gradient takes the paint's opacity too, and the last frame left its own there.
            fillPaint.color = Color.BLACK
            fillPaint.shader = RadialGradient(
                    geometry.cx,
                    geometry.cy + shadow.offset,
                    end,
                    IntArray(stops.size + 1) { PreviewShadow.colorAt(stops.getOrElse(it) { 1f }) },
                    FloatArray(stops.size + 1) { index ->
                        stops.getOrNull(index)?.let { (edge + shadow.spread * it) / end } ?: 1f
                    },
                    Shader.TileMode.CLAMP
            )
            canvas.drawCircle(geometry.cx, geometry.cy + shadow.offset, reach, fillPaint)
            fillPaint.shader = null
        } else {
            // Each layer adds what the falloff gains there, from the outside in.
            fillPaint.shader = null
            for (index in stops.size - 2 downTo 0) {
                val gained = (PreviewShadow.colorAt(stops[index]) ushr 24) -
                        (PreviewShadow.colorAt(stops[index + 1]) ushr 24)
                fillPaint.color = Color.argb(gained, 0, 0, 0)
                val out = shadow.spread * stops[index + 1]
                val layer = RectF(geometry.bounds).apply {
                    inset(-out, -out)
                    offset(0f, shadow.offset)
                }
                val corner = 10f * geometry.dpScale + out
                canvas.drawRoundRect(layer, corner, corner, fillPaint)
            }
        }
    }

    private fun drawPlayerSurface(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        // Some controls are intentionally face-specific on the watch. While that preference is
        // focused, use the face that can actually demonstrate it; the normal player remains the
        // user's selected face everywhere else.
        val demonstratedFace = when (focusedPreference) {
            "wear_expressive_seek_mode" -> "expressive"
            "wear_title_text_mode" -> "classic"
            "wear_progress_style" -> face
            else -> face
        }
        drawPlayerBackdrop(canvas, geometry, dp)

        // Immediately after the artwork and before any face draws, exactly where the watch
        // renders them (inside PlayerBackgroundTreatment). Split is the exception: it paints an
        // opaque backdrop of its own, so its stack goes on afterwards, from inside its own draw.
        if (demonstratedFace != "split") {
            drawBackgroundLayers(canvas, geometry)
            drawCoverFrame(canvas, geometry, demonstratedFace)
        }
        if (playerGround() != null && sceneVeil != 0) {
            fillPaint.shader = null
            fillPaint.color = sceneVeil
            canvas.drawRect(geometry.bounds, fillPaint)
        }
        faceOnCover = demonstratedFace.takeIf { it in CoverInk.LAYOUTS }
        when (demonstratedFace) {
            "expressive" -> drawExpressive(canvas, geometry, dp)
            "now_playing", "kitkat" -> drawTransportPlayer(canvas, geometry, dp, demonstratedFace)
            "carousel" -> drawCarouselPlayer(canvas, geometry, dp)
            "chat" -> drawChatPlayer(canvas, geometry, dp)
            "split" -> drawSplitPlayer(canvas, geometry, dp)
            "note" -> drawNotePlayer(canvas, geometry, dp)
            "verse" -> drawVersePlayer(canvas, geometry, dp)
            "metadata" -> drawMetadataPlayer(canvas, geometry, dp)
            "ribbon" -> drawRibbonPlayer(canvas, geometry, dp)
            "frame" -> drawFramePlayer(canvas, geometry, dp)
            "matejdro" -> drawMatejdroPlayer(canvas, geometry, dp)
            "artist" -> drawArtistPlayer(canvas, geometry, dp)
            in SceneFaces.KEYS -> drawScenePlayer(canvas, geometry, dp, demonstratedFace)
            "vinyl", "poster", "studio", "halo", "aurora", "eclipse", "spectrum", "material", "immersive", "depth" ->
                drawCuratedPlayer(canvas, geometry, dp, demonstratedFace)
            else -> drawClassic(canvas, geometry, dp)
        }
        faceOnCover = null
        if (edgeProgressVisible || ringPreviewForced()) drawPlayerRing(canvas, geometry, dp)
        if (centerGuideVisible && focusedPreference == MiscPreferences.WEAR_CENTER_TOUCH_SIZE.key) {
            drawCenterTouchArea(canvas, geometry, dp)
        }
    }

    /**
     * True while one of the ring's own controls is being edited and the ring would otherwise not
     * be drawn - the clock's [clockPreviewForced] for the ring.
     *
     * The Player page offers the ring's style, layout, weight and gradient whenever edge seek is
     * on, even with the resting ring off, because a drag on the bezel draws it. The preview never
     * drags, so on those faces (Split, Verse, Note, Chat, Ribbon, Frame, Artist and Matejdro all
     * default the resting ring off) every picture of every style was the same screen with no ring.
     * Shown here it is the ring the user will see while dragging.
     */
    private fun ringPreviewForced(): Boolean = edgeSeekEnabled && focusedPreference in setOf(
            MiscPreferences.WEAR_PROGRESS_STYLE.key,
            MiscPreferences.WEAR_PROGRESS_LAYOUT.key,
            MiscPreferences.WEAR_PROGRESS_WEIGHT.key,
            MiscPreferences.WEAR_PROGRESS_GRADIENT.key)

    private fun drawPlayerBackdrop(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        fillPaint.shader = null
        fillPaint.color = Color.BLACK
        canvas.drawRect(geometry.bounds, fillPaint)

        val demonstratingBlur = focusedPreference == "album_art_blur_radius"
        val demonstratingFade = focusedPreference == "wear_album_art_fade"
        val effectiveStyle = when {
            demonstratingBlur -> if (
                PlayerBackgroundStyle.fromPreference(artStyle).usesBlurRadius
            ) artStyle else "blur"
            demonstratingFade &&
                    PlayerBackgroundStyle.fromPreference(artStyle).hidesArtwork -> "cover"
            else -> artStyle
        }
        val backgroundStyle = PlayerBackgroundStyle.fromPreference(effectiveStyle)
        val blurred = backgroundStyle.blurredArtwork

        if (!backgroundStyle.hidesArtwork) {
            if (demonstratingFade) {
                // Square's inset isn't shown while demonstrating the fade duration specifically -
                // that preview only needs the blurred backdrop, same as plain Blur.
                val first = if (blurred) sampleArtBlurred else sampleArt
                val second = if (blurred) sampleNextArtBlurred else sampleNextArt
                drawFadeDemonstration(
                        canvas, first, second, geometry.bounds,
                        resolveAlbumArtFilter(artFilter, backgroundStyle))
            } else if (backgroundStyle.squareCornerRadiusFraction != null) {
                drawArtwork(canvas, blurredBackdrop(), geometry.bounds, 255,
                        filter = resolveAlbumArtFilter(artFilter, backgroundStyle))
                // Keep the original aspect ratio unless the filter itself produced a square
                // picture. The watch passes that same pixel grid to the inset and backdrop.
                drawSquareInsetArtwork(
                        canvas,
                        if (coverTreatment.filter == AlbumArtFilter.PIXEL) displayedArt() else displayedSourceArt(),
                        geometry.bounds,
                        backgroundStyle.squareCornerRadiusFraction ?: 0.10f,
                        resolveAlbumArtFilter(artFilter, backgroundStyle)
                )
            } else {
                val art = when {
                    backgroundStyle.frostedEdges && coverTreatment.filter == AlbumArtFilter.PIXEL -> faceArtwork()
                    backgroundStyle.frostedEdges -> frostedPreviewArt()
                    blurred -> blurredBackdrop()
                    else -> displayedArt()
                }
                drawArtwork(
                        canvas, art, geometry.bounds, 255,
                        filter = resolveAlbumArtFilter(artFilter, backgroundStyle))
            }
        }

    }

    /**
     * The chosen cover shape cut out of the whole picture, as the watch does on a layout without a
     * window of its own ([CoverCut]).
     */
    private fun drawCoverFrame(canvas: Canvas, geometry: PreviewGeometry, drawn: String) {
        val shape = CoverCut.shapeOf(drawn, coverShapeValue)?.takeUnless { CoverCut.hasWindow(drawn) } ?: return
        canvas.save()
        canvas.translate(geometry.cx - geometry.radius, geometry.cy - geometry.radius)
        coverFrame.draw(canvas, shape, geometry.radius * 2f, progressFraction())
        canvas.restore()
    }

    /** The chosen cover shape where it cuts the window [drawn] shows the cover in. */
    private fun windowShape(drawn: String): CoverShape? =
            CoverCut.shapeOf(drawn, coverShapeValue)?.takeIf { CoverCut.hasWindow(drawn) }

    /**
     * Every treatment between the artwork and the face, in the order the user put them in.
     *
     * The watch draws these in one pass for a reason the preview inherits: the order is a choice
     * now, so it cannot be expressed by which function this file happens to call first.
     */
    private fun drawBackgroundLayers(canvas: Canvas, geometry: PreviewGeometry) {
        backgroundLayers.forEach { layer ->
            when (layer) {
                is ResolvedBackgroundLayer.Wash ->
                    drawPlayerBackgroundTreatment(canvas, geometry, layer.style, layer.strength)

                is ResolvedBackgroundLayer.Shade -> drawPlayerShading(
                        canvas, geometry.bounds, geometry.cx, geometry.cy, geometry.radius,
                        layer.style, layer.strength, layer.color)

                is ResolvedBackgroundLayer.Floor ->
                    drawAccentFloor(canvas, geometry, layer.style, layer.color, layer.strength)
            }
        }
    }

    /** A shading layer's tint, mirroring the watch's own `layerShadingColor`. */
    private fun layerShadingColor(layer: BackgroundLayer): Int = when (layer.effectiveColor) {
        BackgroundLayerColor.ALBUM -> PaletteTransforms.shadingTone(albumAccent())
        BackgroundLayerColor.SECONDARY ->
            PaletteTransforms.shadingTone(albumSecondaryAccent())
        BackgroundLayerColor.TERTIARY -> PaletteTransforms.shadingTone(albumTertiaryAccent())
        BackgroundLayerColor.DESATURATED -> PaletteTransforms.shadingTone(
                PaletteTransforms.softenedAlbumAccent(albumAccent()))
        BackgroundLayerColor.CUSTOM -> parseHexOrNull(layer.customColor)
                ?.let { PaletteTransforms.shadingTone(it) } ?: Color.BLACK
        else -> Color.BLACK
    }

    /**
     * An accent-floor layer's colour, mirroring the watch's own `layerFloorColor` exactly.
     *
     * It used to be lifted here against black, a correction the watch never applied - so a floor
     * set to Black previewed as a grey glow, and a deep album colour as a lighter one, than the
     * wrist showed.
     */
    private fun layerFloorColor(layer: BackgroundLayer): Int = when (layer.effectiveColor) {
        BackgroundLayerColor.SECONDARY -> albumSecondaryAccent()
        BackgroundLayerColor.TERTIARY -> albumTertiaryAccent()
        BackgroundLayerColor.DESATURATED -> PaletteTransforms.softenedAlbumAccent(albumAccent())
        BackgroundLayerColor.BLACK -> Color.BLACK
        BackgroundLayerColor.CUSTOM -> parseHexOrNull(layer.customColor) ?: albumAccent()
        else -> albumAccent()
    }

    /** Mirrors Wear's Compose/native independent background renderers. */
    private fun drawPlayerBackgroundTreatment(
            canvas: Canvas,
            geometry: PreviewGeometry,
            style: PlayerBackgroundStyle,
            authoredStrength: Float
    ) {
        val bounds = geometry.bounds
        val cx = geometry.cx
        val cy = geometry.cy
        val radius = geometry.radius
        fun alpha(base: Float): Int =
                (255f * base).toInt().coerceIn(0, 255)
        fun authoredAlpha(base: Float): Int =
                (255f * base * authoredStrength).toInt().coerceIn(0, 255)
        val accent = albumAccent()
        val primary = tunedPreviewColor(accent, .62f, .74f)
        val secondary = tunedPreviewColor(albumSecondaryAccent(), .58f, .70f)
        val tertiary = tunedPreviewColor(albumTertiaryAccent(), .62f, .72f)
        val deep = tunedPreviewColor(accent, .075f, .48f)
        val surfaceColor = tunedPreviewColor(albumSecondaryAccent(), .16f, .42f)

        fillPaint.shader = null
        when (style) {
            PlayerBackgroundStyle.COVER,
            PlayerBackgroundStyle.BLUR,
            // Frosting is baked into the bitmap (FrostedEdges), so nothing is drawn on top.
            PlayerBackgroundStyle.FROSTED,
            PlayerBackgroundStyle.BLACK_AND_WHITE,
            PlayerBackgroundStyle.BLURRED_BLACK_AND_WHITE,
            PlayerBackgroundStyle.SQUARE_SHARP,
            PlayerBackgroundStyle.SQUARE_SOFT,
            PlayerBackgroundStyle.SQUARE,
            PlayerBackgroundStyle.FILTER_WARM,
            PlayerBackgroundStyle.FILTER_COOL,
            PlayerBackgroundStyle.FILTER_GOLDEN,
            PlayerBackgroundStyle.FILTER_ROSE,
            PlayerBackgroundStyle.FILTER_VINTAGE,
            PlayerBackgroundStyle.FILTER_FADED,
            PlayerBackgroundStyle.FILTER_MATTE,
            PlayerBackgroundStyle.FILTER_VIVID,
            PlayerBackgroundStyle.FILTER_PUNCH,
            PlayerBackgroundStyle.FILTER_PASTEL,
            PlayerBackgroundStyle.FILTER_SEPIA,
            PlayerBackgroundStyle.FILTER_CYANOTYPE,
            PlayerBackgroundStyle.FILTER_TEAL_ORANGE,
            PlayerBackgroundStyle.FILTER_HIGH_CONTRAST,
            PlayerBackgroundStyle.FILTER_SOFT_LIGHT,
            PlayerBackgroundStyle.FILTER_NIGHT -> Unit

            PlayerBackgroundStyle.EXPRESSIVE,
            PlayerBackgroundStyle.EXPRESSIVE_NO_BLUR -> {
                fillPaint.color = ColorUtils.setAlphaComponent(
                        tonal(accent, .30f, .30f, .90f), alpha(.45f))
                canvas.drawRect(bounds, fillPaint)
                fillPaint.color = ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.30f))
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = RadialGradient(
                        cx, cy, radius * 1.36f,
                        intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT,
                                ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.88f))),
                        floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.MATERIAL -> {
                fillPaint.color = Color.BLACK
                canvas.drawRect(bounds, fillPaint)
                val softened = colorTreatment == "desaturated"
                val materialColor = PaletteTransforms.tonalSurface(
                        accent,
                        if (softened) .36f else .26f,
                        if (softened) 0f else .30f,
                        .80f)
                fillPaint.shader = RadialGradient(
                        cx, cy, radius * 1.70f,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(materialColor, 184),
                                ColorUtils.setAlphaComponent(materialColor, 97),
                                ColorUtils.setAlphaComponent(materialColor, 31),
                                Color.TRANSPARENT),
                        floatArrayOf(0f, .50f, .80f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.POSTER -> {
                fillPaint.color = ColorUtils.setAlphaComponent(primary, alpha(.12f))
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = LinearGradient(
                        0f, bounds.top, 0f, bounds.bottom,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.48f)),
                                ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.06f)),
                                ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.25f)),
                                ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.94f))),
                        floatArrayOf(0f, .36f, .68f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = LinearGradient(
                        bounds.left, 0f, bounds.right, 0f,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.36f)),
                                Color.TRANSPARENT,
                                ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.36f))),
                        null, Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.STUDIO -> {
                fillPaint.color = ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.48f))
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = LinearGradient(
                        bounds.right, bounds.top, bounds.left, bounds.bottom,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(primary, 112),
                                ColorUtils.setAlphaComponent(secondary, 38),
                                Color.TRANSPARENT),
                        null, Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.VINYL -> {
                fillPaint.color = ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.68f))
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = RadialGradient(
                        bounds.left + bounds.width() * .64f,
                        bounds.top + bounds.height() * .38f,
                        radius * 1.38f,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(primary, 82),
                                ColorUtils.setAlphaComponent(deep, 51),
                                Color.TRANSPARENT),
                        floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.HALO -> {
                fillPaint.color = ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.68f))
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = RadialGradient(
                        cx, cy, radius * 1.24f,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(primary, 128),
                                ColorUtils.setAlphaComponent(secondary, 46),
                                Color.TRANSPARENT),
                        floatArrayOf(0f, .48f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.AURORA -> {
                fillPaint.color = ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(1f))
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = RadialGradient(
                        bounds.left + bounds.width() * .18f,
                        bounds.top + bounds.height() * .14f,
                        radius * 1.56f,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(primary, 122),
                                ColorUtils.setAlphaComponent(deep, 77),
                                Color.TRANSPARENT),
                        floatArrayOf(0f, .42f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = RadialGradient(
                        bounds.left + bounds.width() * .88f,
                        bounds.top + bounds.height() * .72f,
                        radius * 1.44f,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(secondary, 97),
                                ColorUtils.setAlphaComponent(tertiary, 46),
                                Color.TRANSPARENT),
                        floatArrayOf(0f, .48f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
                listOf(
                        Triple(.30f, .52f, primary),
                        Triple(.43f, .63f, secondary),
                        Triple(.56f, .72f, tertiary)
                ).forEachIndexed { index, (startY, endY, color) ->
                    val ribbon = Path().apply {
                        moveTo(bounds.left - bounds.width() * .14f,
                                bounds.top + bounds.height() * startY)
                        cubicTo(
                                bounds.left + bounds.width() * .18f,
                                bounds.top + bounds.height() * (startY - .24f + index * .025f),
                                bounds.left + bounds.width() * .58f,
                                bounds.top + bounds.height() * (endY + .18f - index * .02f),
                                bounds.left + bounds.width() * 1.14f,
                                bounds.top + bounds.height() * endY)
                    }
                    strokePaint.shader = LinearGradient(
                            bounds.left, cy, bounds.right, cy,
                            intArrayOf(color, primary, secondary), null, Shader.TileMode.CLAMP)
                    strokePaint.strokeWidth = radius * 2f * (.085f - index * .012f)
                    strokePaint.strokeCap = Paint.Cap.ROUND
                    strokePaint.alpha = ((.32f - index * .045f) * 255).toInt()
                    canvas.drawPath(ribbon, strokePaint)
                }
                strokePaint.shader = null
                strokePaint.alpha = 255
                fillPaint.shader = LinearGradient(
                        0f, bounds.top, 0f, bounds.bottom,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.06f)),
                                Color.TRANSPARENT,
                                ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.78f))),
                        floatArrayOf(0f, .62f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.SPECTRUM -> {
                fillPaint.color = ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.58f))
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = LinearGradient(
                        0f, bounds.top, 0f, bounds.bottom,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(surfaceColor, alpha(.78f)),
                                ColorUtils.setAlphaComponent(deep, alpha(.90f)),
                                ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.88f))),
                        null, Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.CORONA -> {
                // Color lives only in a soft ring hugging the rim - a wide stroked circle, not a
                // full-bleed fill - so the cover stays fully legible through its center and only
                // the border picks up the sweep's hues.
                fillPaint.color = ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.16f))
                canvas.drawRect(bounds, fillPaint)
                strokePaint.shader = SweepGradient(
                        cx, cy, intArrayOf(tertiary, primary, secondary, tertiary), null)
                strokePaint.strokeWidth = radius * .48f
                strokePaint.strokeCap = Paint.Cap.ROUND
                strokePaint.alpha = alpha(.58f)
                canvas.drawCircle(cx, cy, radius * .88f, strokePaint)
                strokePaint.shader = null
                strokePaint.alpha = 255
            }

            PlayerBackgroundStyle.DUSK -> {
                // No base fill at all - the fade itself is the only treatment, so the top of the
                // cover stays untouched and only the lower band darkens toward black.
                fillPaint.shader = LinearGradient(
                        0f, bounds.top, 0f, bounds.bottom,
                        intArrayOf(
                                Color.TRANSPARENT,
                                ColorUtils.setAlphaComponent(deep, alpha(.38f)),
                                ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.70f))),
                        floatArrayOf(0f, .60f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.BLOOM -> {
                fillPaint.color = ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.16f))
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = RadialGradient(
                        bounds.left + bounds.width() * .22f, bounds.top + bounds.height() * .26f,
                        radius * 1.04f,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(primary, alpha(.38f)),
                                Color.TRANSPARENT),
                        floatArrayOf(0f, .85f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = RadialGradient(
                        bounds.left + bounds.width() * .80f, bounds.top + bounds.height() * .22f,
                        radius * .92f,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(secondary, alpha(.32f)),
                                Color.TRANSPARENT),
                        floatArrayOf(0f, .85f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = RadialGradient(
                        bounds.left + bounds.width() * .50f, bounds.top + bounds.height() * .88f,
                        radius * .96f,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(tertiary, alpha(.28f)),
                                Color.TRANSPARENT),
                        floatArrayOf(0f, .85f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.HORIZON -> {
                fillPaint.shader = LinearGradient(
                        0f, bounds.top, 0f, bounds.bottom,
                        intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT,
                                ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.62f))),
                        floatArrayOf(0f, .72f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.EMBER -> {
                fillPaint.shader = RadialGradient(
                        bounds.left + bounds.width() * .82f, bounds.top + bounds.height() * .84f,
                        radius * .92f,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(primary, alpha(.40f)),
                                ColorUtils.setAlphaComponent(deep, alpha(.22f)),
                                Color.TRANSPARENT),
                        floatArrayOf(0f, .5f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.OCEAN -> {
                fillPaint.shader = LinearGradient(0f, bounds.top, 0f, bounds.bottom,
                        intArrayOf(Color.TRANSPARENT,
                                ColorUtils.setAlphaComponent(tertiary, alpha(.22f)),
                                ColorUtils.setAlphaComponent(0xFF063C4C.toInt(), authoredAlpha(.78f))),
                        floatArrayOf(0f, .48f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.SUNSET -> {
                fillPaint.shader = LinearGradient(bounds.left, bounds.top, bounds.right, bounds.bottom,
                        intArrayOf(Color.TRANSPARENT,
                                ColorUtils.setAlphaComponent(0xFFFF6F61.toInt(), alpha(.28f)),
                                ColorUtils.setAlphaComponent(0xFFFFB347.toInt(), alpha(.34f)),
                                ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.62f))),
                        floatArrayOf(0f, .46f, .72f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.SPOTLIGHT -> {
                fillPaint.shader = RadialGradient(cx, cy, radius * 1.44f,
                        intArrayOf(Color.TRANSPARENT,
                                ColorUtils.setAlphaComponent(deep, alpha(.16f)),
                                ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.90f))),
                        floatArrayOf(0f, .44f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.GLASS_VEIL -> {
                fillPaint.color = ColorUtils.setAlphaComponent(Color.WHITE, alpha(.12f))
                canvas.drawRect(bounds, fillPaint)
                strokePaint.shader = SweepGradient(cx, cy,
                        intArrayOf(Color.WHITE, primary, Color.WHITE, secondary, Color.WHITE), null)
                strokePaint.strokeWidth = radius * .036f
                strokePaint.alpha = alpha(.72f)
                canvas.drawCircle(cx, cy, radius * .97f, strokePaint)
                strokePaint.shader = null
                strokePaint.alpha = 255
            }

            PlayerBackgroundStyle.VELVET -> {
                fillPaint.color = ColorUtils.setAlphaComponent(0xFF120B16.toInt(), authoredAlpha(.74f))
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = RadialGradient(bounds.left + bounds.width() * .34f,
                        bounds.top + bounds.height() * .76f, radius * 1.24f,
                        intArrayOf(ColorUtils.setAlphaComponent(primary, alpha(.34f)),
                                Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.NOIR -> {
                fillPaint.color = ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.58f))
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = RadialGradient(cx, cy - bounds.height() * .08f, radius * 1.16f,
                        intArrayOf(ColorUtils.setAlphaComponent(Color.WHITE, alpha(.10f)),
                                Color.TRANSPARENT,
                                ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.82f))),
                        floatArrayOf(0f, .52f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.ICE -> {
                fillPaint.shader = LinearGradient(0f, bounds.top, 0f, bounds.bottom,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(0xFFB9F3FF.toInt(), alpha(.34f)),
                                ColorUtils.setAlphaComponent(0xFF3B82C4.toInt(), alpha(.22f)),
                                ColorUtils.setAlphaComponent(0xFF061426.toInt(), authoredAlpha(.76f))),
                        floatArrayOf(0f, .48f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.ROSE -> {
                fillPaint.shader = RadialGradient(bounds.left + bounds.width() * .72f,
                        bounds.top + bounds.height() * .74f, radius * 1.44f,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(0xFFFF8CAB.toInt(), alpha(.42f)),
                                ColorUtils.setAlphaComponent(primary, alpha(.18f)),
                                ColorUtils.setAlphaComponent(0xFF1B0810.toInt(), authoredAlpha(.68f))),
                        floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.PRISMATIC -> {
                fillPaint.color = ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.28f))
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = LinearGradient(bounds.left, bounds.top, bounds.right, bounds.bottom,
                        intArrayOf(ColorUtils.setAlphaComponent(primary, alpha(.48f)),
                                ColorUtils.setAlphaComponent(secondary, alpha(.22f)),
                                ColorUtils.setAlphaComponent(tertiary, alpha(.36f)),
                                ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.72f))),
                        floatArrayOf(0f, .34f, .67f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
                strokePaint.shader = SweepGradient(cx, cy,
                        intArrayOf(primary, secondary, tertiary, primary), null)
                strokePaint.strokeWidth = radius * .10f
                strokePaint.alpha = alpha(.42f)
                canvas.drawCircle(cx, cy, radius * .82f, strokePaint)
                strokePaint.shader = null
                strokePaint.alpha = 255
            }

            PlayerBackgroundStyle.CRESCENT -> {
                fillPaint.color = ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.34f))
                canvas.drawRect(bounds, fillPaint)
                strokePaint.shader = SweepGradient(cx, cy, intArrayOf(Color.TRANSPARENT,
                        ColorUtils.setAlphaComponent(primary, alpha(.72f)),
                        ColorUtils.setAlphaComponent(secondary, alpha(.28f)),
                        Color.TRANSPARENT), null)
                strokePaint.style = Paint.Style.STROKE
                strokePaint.strokeWidth = radius * .24f
                strokePaint.alpha = alpha(.72f)
                canvas.drawArc(RectF(cx - radius * 1.08f, cy - radius * 1.08f,
                        cx + radius * 1.08f, cy + radius * 1.08f), 138f, 196f, false, strokePaint)
                strokePaint.style = Paint.Style.FILL
                strokePaint.shader = null
                strokePaint.alpha = 255
            }

            PlayerBackgroundStyle.TIDAL -> {
                fillPaint.color = ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.20f))
                canvas.drawRect(bounds, fillPaint)
                listOf(
                        Triple(.34f, primary, .11f),
                        Triple(.55f, secondary, .08f),
                        Triple(.76f, tertiary, .06f)
                ).forEachIndexed { index, (y, color, width) ->
                    val wave = OverlayBackdropPatterns.tidalWave(bounds, y, index)
                    strokePaint.color = color
                    strokePaint.strokeWidth = radius * width
                    strokePaint.alpha = authoredAlpha(.78f)
                    canvas.drawPath(wave, strokePaint)
                }
                strokePaint.alpha = 255
            }

            PlayerBackgroundStyle.PAPER -> {
                fillPaint.color = ColorUtils.setAlphaComponent(0xFFFFF3DF.toInt(), authoredAlpha(.18f))
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = LinearGradient(0f, bounds.top, 0f, bounds.bottom,
                        intArrayOf(Color.TRANSPARENT,
                                Color.TRANSPARENT,
                                ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.62f))),
                        floatArrayOf(0f, .64f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
                strokePaint.color = Color.WHITE
                strokePaint.style = Paint.Style.STROKE
                strokePaint.strokeWidth = radius * .018f
                strokePaint.alpha = alpha(.44f)
                GlassEdge.draw(canvas, bounds, inset = radius * .13f, corner = 0f,
                        geometry.round, strokePaint)
                strokePaint.style = Paint.Style.FILL
                strokePaint.alpha = 255
            }

            PlayerBackgroundStyle.LANTERN -> {
                fillPaint.shader = LinearGradient(0f, bounds.top, 0f, bounds.bottom,
                        intArrayOf(ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.55f)),
                                Color.TRANSPARENT,
                                ColorUtils.setAlphaComponent(deep, authoredAlpha(.72f))),
                        floatArrayOf(0f, .46f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = RadialGradient(cx, bounds.top + bounds.height() * .82f,
                        radius * .82f, intArrayOf(ColorUtils.setAlphaComponent(0xFFFFC857.toInt(),
                        alpha(.52f)), ColorUtils.setAlphaComponent(primary, alpha(.18f)),
                        Color.TRANSPARENT), floatArrayOf(0f, .45f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.MIRAGE -> {
                fillPaint.color = ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.18f))
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = RadialGradient(bounds.left + bounds.width() * .08f,
                        bounds.top + bounds.height() * .38f, radius * 1.15f,
                        intArrayOf(ColorUtils.setAlphaComponent(primary, alpha(.46f)),
                                Color.TRANSPARENT), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = RadialGradient(bounds.right - bounds.width() * .08f,
                        bounds.top + bounds.height() * .62f, radius * 1.15f,
                        intArrayOf(ColorUtils.setAlphaComponent(secondary, alpha(.42f)),
                                Color.TRANSPARENT), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.GRID -> {
                fillPaint.color = ColorUtils.setAlphaComponent(deep, authoredAlpha(.64f))
                canvas.drawRect(bounds, fillPaint)
                strokePaint.color = ColorUtils.setAlphaComponent(primary, alpha(.22f))
                strokePaint.strokeWidth = radius * .012f
                strokePaint.alpha = authoredAlpha(.72f)
                for (step in 1..5) {
                    val x = bounds.left + bounds.width() * step / 6f
                    val y = bounds.top + bounds.height() * step / 6f
                    canvas.drawLine(x, bounds.top, x, bounds.bottom, strokePaint)
                    canvas.drawLine(bounds.left, y, bounds.right, y, strokePaint)
                }
                strokePaint.alpha = 255
            }

            PlayerBackgroundStyle.NOCTURNE -> {
                fillPaint.color = ColorUtils.setAlphaComponent(0xFF070B25.toInt(), authoredAlpha(.72f))
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = RadialGradient(bounds.left + bounds.width() * .68f,
                        bounds.top + bounds.height() * .28f, radius * 1.10f,
                        intArrayOf(ColorUtils.setAlphaComponent(tertiary, alpha(.36f)),
                                Color.TRANSPARENT), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = null
                listOf(.16f to .22f, .72f to .18f, .37f to .58f, .82f to .72f).forEach { (x, y) ->
                    fillPaint.color = ColorUtils.setAlphaComponent(Color.WHITE, alpha(.62f))
                    canvas.drawCircle(bounds.left + bounds.width() * x,
                            bounds.top + bounds.height() * y, radius * .018f, fillPaint)
                }
            }

            PlayerBackgroundStyle.CLOUD -> {
                fillPaint.color = ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.16f))
                canvas.drawRect(bounds, fillPaint)
                listOf(Triple(.22f, .34f, primary), Triple(.74f, .30f, secondary),
                        Triple(.50f, .78f, tertiary)).forEach { (x, y, color) ->
                    fillPaint.shader = RadialGradient(bounds.left + bounds.width() * x,
                            bounds.top + bounds.height() * y, radius * .98f,
                            intArrayOf(ColorUtils.setAlphaComponent(color, alpha(.32f)),
                                    Color.TRANSPARENT), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                    canvas.drawRect(bounds, fillPaint)
                }
            }

            PlayerBackgroundStyle.LIQUID -> {
                fillPaint.color = ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.30f))
                canvas.drawRect(bounds, fillPaint)
                listOf(Triple(.18f, .72f, primary), Triple(.62f, .42f, secondary),
                        Triple(.86f, .76f, tertiary)).forEach { (x, y, color) ->
                    fillPaint.shader = RadialGradient(bounds.left + bounds.width() * x,
                            bounds.top + bounds.height() * y, radius * .76f,
                            intArrayOf(ColorUtils.setAlphaComponent(color, alpha(.52f)),
                                    ColorUtils.setAlphaComponent(color, alpha(.12f)),
                                    Color.TRANSPARENT), floatArrayOf(0f, .48f, 1f), Shader.TileMode.CLAMP)
                    canvas.drawRect(bounds, fillPaint)
                }
            }

            PlayerBackgroundStyle.MONOLITH -> {
                fillPaint.color = ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.58f))
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = LinearGradient(bounds.left, 0f, bounds.left + bounds.width() * .34f, 0f,
                        intArrayOf(ColorUtils.setAlphaComponent(primary, alpha(.58f)),
                                ColorUtils.setAlphaComponent(secondary, alpha(.12f)),
                                Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
                canvas.drawRect(bounds.left, bounds.top, bounds.left + bounds.width() * .48f,
                        bounds.bottom, fillPaint)
                fillPaint.shader = LinearGradient(0f, bounds.top, 0f, bounds.bottom,
                        intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT,
                                ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.76f))),
                        floatArrayOf(0f, .64f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.SPLIT_TONE -> {
                fillPaint.shader = LinearGradient(0f, bounds.top, 0f, bounds.bottom,
                        intArrayOf(ColorUtils.setAlphaComponent(primary, alpha(.36f)),
                                ColorUtils.setAlphaComponent(secondary, alpha(.20f)),
                                ColorUtils.setAlphaComponent(deep, authoredAlpha(.78f))),
                        floatArrayOf(0f, .49f, .51f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
                strokePaint.color = ColorUtils.setAlphaComponent(Color.WHITE, alpha(.48f))
                strokePaint.strokeWidth = radius * .012f
                strokePaint.alpha = authoredAlpha(.76f)
                canvas.drawLine(bounds.left, bounds.top + bounds.height() * .50f,
                        bounds.right, bounds.top + bounds.height() * .50f, strokePaint)
                strokePaint.alpha = 255
            }

            PlayerBackgroundStyle.GRADIENT -> {
                fillPaint.shader = LinearGradient(bounds.left, bounds.top, bounds.right, bounds.bottom,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(primary, alpha(.46f)),
                                ColorUtils.setAlphaComponent(secondary, alpha(.30f))),
                        floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.DUOTONE -> {
                fillPaint.shader = LinearGradient(bounds.left, bounds.centerY(),
                        bounds.right, bounds.centerY(),
                        intArrayOf(
                                ColorUtils.setAlphaComponent(primary, alpha(.40f)),
                                ColorUtils.setAlphaComponent(secondary, alpha(.40f))),
                        floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.BANDS -> {
                fillPaint.shader = LinearGradient(0f, bounds.top, 0f, bounds.bottom,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(tertiary, alpha(.30f)),
                                ColorUtils.setAlphaComponent(primary, alpha(.44f)),
                                ColorUtils.setAlphaComponent(primary, alpha(.18f)),
                                ColorUtils.setAlphaComponent(secondary, alpha(.38f)),
                                ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.82f))),
                        floatArrayOf(0f, .25f, .5f, .75f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.VIGNETTE -> {
                fillPaint.shader = null
                fillPaint.color = ColorUtils.setAlphaComponent(primary, alpha(.20f))
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = RadialGradient(bounds.centerX(), bounds.centerY(),
                        radius * 1.36f,
                        intArrayOf(
                                Color.TRANSPARENT,
                                ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.14f)),
                                ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.90f))),
                        floatArrayOf(0f, .52f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.GRAPHITE -> {
                fillPaint.shader = null
                fillPaint.color = ColorUtils.setAlphaComponent(0xFF111318.toInt(), authoredAlpha(.86f))
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = LinearGradient(bounds.left, bounds.top, bounds.right, bounds.bottom,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(0xFF292D34.toInt(), authoredAlpha(.62f)),
                                Color.TRANSPARENT,
                                ColorUtils.setAlphaComponent(0xFF1D2026.toInt(), authoredAlpha(.62f))),
                        floatArrayOf(0f, .5f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.CINEMA -> {
                fillPaint.shader = LinearGradient(0f, bounds.top, 0f, bounds.bottom,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.94f)),
                                ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.88f)),
                                ColorUtils.setAlphaComponent(primary, alpha(.34f)),
                                ColorUtils.setAlphaComponent(secondary, alpha(.24f)),
                                ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.88f)),
                                ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.94f))),
                        floatArrayOf(0f, .2f, .4f, .6f, .8f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.ACRYLIC -> {
                fillPaint.shader = LinearGradient(bounds.left, bounds.top, bounds.right, bounds.bottom,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(primary, alpha(.40f)),
                                ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.72f))),
                        floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.MESH -> {
                fillPaint.shader = null
                fillPaint.color = ColorUtils.setAlphaComponent(primary, alpha(.14f))
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = RadialGradient(bounds.left + bounds.width() * .18f,
                        bounds.top + bounds.height() * .22f, radius * 1.44f,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(secondary, alpha(.44f)),
                                Color.TRANSPARENT,),
                        floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = RadialGradient(bounds.left + bounds.width() * .86f,
                        bounds.top + bounds.height() * .78f, radius * 1.36f,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(tertiary, alpha(.38f)),
                                Color.TRANSPARENT,),
                        floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.NEBULA -> {
                fillPaint.shader = null
                fillPaint.color = ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.42f))
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = RadialGradient(bounds.left + bounds.width() * .16f,
                        bounds.top + bounds.height() * .24f, radius * 1.40f,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(primary, alpha(.42f)),
                                Color.TRANSPARENT,),
                        floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = RadialGradient(bounds.left + bounds.width() * .84f,
                        bounds.top + bounds.height() * .32f, radius * 1.28f,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(secondary, alpha(.38f)),
                                Color.TRANSPARENT,),
                        floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = RadialGradient(bounds.left + bounds.width() * .50f,
                        bounds.top + bounds.height() * .94f, radius * 1.16f,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(tertiary, alpha(.34f)),
                                Color.TRANSPARENT,),
                        floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.BIOLUMINESCENCE -> {
                fillPaint.shader = null
                fillPaint.color = ColorUtils.setAlphaComponent(0xFF041A19.toInt(), authoredAlpha(.66f))
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = RadialGradient(bounds.left + bounds.width() * .20f,
                        bounds.top + bounds.height() * .74f, radius * 1.24f,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(primary, alpha(.52f)),
                                ColorUtils.setAlphaComponent(0xFF0A6A62.toInt(), alpha(.26f)),
                                Color.TRANSPARENT,),
                        floatArrayOf(0f, .5f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = RadialGradient(bounds.left + bounds.width() * .82f,
                        bounds.top + bounds.height() * .24f, radius * 1.08f,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(tertiary, alpha(.44f)),
                                ColorUtils.setAlphaComponent(0xFF1AB5A2.toInt(), alpha(.18f)),
                                Color.TRANSPARENT,),
                        floatArrayOf(0f, .5f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.IRIDESCENT -> {
                fillPaint.shader = LinearGradient(bounds.left, bounds.top, bounds.right, bounds.bottom,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(tertiary, alpha(.36f)),
                                ColorUtils.setAlphaComponent(0xFF4A2F72.toInt(), alpha(.44f)),
                                ColorUtils.setAlphaComponent(primary, alpha(.42f)),
                                ColorUtils.setAlphaComponent(secondary, alpha(.30f)),
                                ColorUtils.setAlphaComponent(0xFF0B101A.toInt(), authoredAlpha(.82f))),
                        floatArrayOf(0f, .25f, .5f, .75f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.ORBIT -> {
                fillPaint.shader = null
                fillPaint.color = ColorUtils.setAlphaComponent(primary, alpha(.13f))
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = RadialGradient(bounds.left + bounds.width() * .16f,
                        bounds.top + bounds.height() * .30f, radius * 1.28f,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(secondary, alpha(.46f)),
                                Color.TRANSPARENT,),
                        floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = RadialGradient(bounds.left + bounds.width() * .84f,
                        bounds.top + bounds.height() * .72f, radius * 1.24f,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(tertiary, alpha(.38f)),
                                Color.TRANSPARENT,),
                        floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = RadialGradient(bounds.left + bounds.width() * .50f,
                        bounds.top + bounds.height() * .50f, radius * .52f,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(primary, alpha(.34f)),
                                Color.TRANSPARENT,),
                        floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.INK_WASH -> {
                fillPaint.shader = null
                fillPaint.color = ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.34f))
                canvas.drawRect(bounds, fillPaint)
                fillPaint.shader = LinearGradient(bounds.left, bounds.top, bounds.right, bounds.bottom,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(primary, alpha(.44f)),
                                ColorUtils.setAlphaComponent(secondary, alpha(.16f)),
                                Color.TRANSPARENT),
                        floatArrayOf(0f, .5f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.BLOSSOM -> {
                fillPaint.shader = LinearGradient(bounds.left, bounds.bottom, bounds.right, bounds.top,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(0xFF160B1D.toInt(), authoredAlpha(.80f)),
                                ColorUtils.setAlphaComponent(0xFF542047.toInt(), alpha(.52f)),
                                ColorUtils.setAlphaComponent(0xFFB84B74.toInt(), alpha(.44f)),
                                ColorUtils.setAlphaComponent(tertiary, alpha(.34f)),
                                ColorUtils.setAlphaComponent(0xFF08050B.toInt(), authoredAlpha(.84f))),
                        floatArrayOf(0f, .25f, .5f, .75f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.FJORD -> {
                fillPaint.shader = LinearGradient(bounds.left, bounds.top, bounds.right, bounds.bottom,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(0xFF0A2030.toInt(), authoredAlpha(.76f)),
                                ColorUtils.setAlphaComponent(tertiary, alpha(.34f)),
                                ColorUtils.setAlphaComponent(0xFF0A5960.toInt(), alpha(.44f)),
                                ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.86f))),
                        floatArrayOf(0f, .33f, .66f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            // Same shared implementation the watch calls, so a hand-drawn pattern exists once.
            PlayerBackgroundStyle.DOT_MATRIX -> {
                fillPaint.shader = null
                OverlayBackdropPatterns.drawDotMatrix(
                        canvas, bounds, geometry.dpScale,
                        baseColor = Color.TRANSPARENT,
                        dotColor = ColorUtils.setAlphaComponent(primary, alpha(.44f)))
            }

            PlayerBackgroundStyle.SCANLINES -> {
                fillPaint.shader = null
                OverlayBackdropPatterns.drawScanlines(
                        canvas, bounds, geometry.dpScale,
                        baseColor = ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.34f)),
                        lineColor = ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.52f)))
            }

            PlayerBackgroundStyle.RADAR -> {
                fillPaint.shader = null
                OverlayBackdropPatterns.drawRadarRings(
                        canvas, bounds, geometry.dpScale,
                        cx = bounds.centerX(), cy = bounds.centerY(), radius = radius,
                        baseColor = ColorUtils.setAlphaComponent(primary, alpha(.12f)),
                        ringColor = ColorUtils.setAlphaComponent(tertiary, alpha(.50f)),
                        sweepColor = ColorUtils.setAlphaComponent(primary, alpha(.42f)))
            }

            PlayerBackgroundStyle.CONTOUR -> {
                fillPaint.shader = null
                OverlayBackdropPatterns.drawContourLines(
                        canvas, bounds, geometry.dpScale,
                        cx = bounds.centerX(), cy = bounds.centerY(), radius = radius,
                        baseColor = ColorUtils.setAlphaComponent(primary, alpha(.12f)),
                        lineColor = ColorUtils.setAlphaComponent(secondary, alpha(.46f)),
                        accent = primary)
            }

            PlayerBackgroundStyle.FACETED -> {
                fillPaint.shader = null
                OverlayBackdropPatterns.drawFacetedCrystal(
                        canvas, bounds, geometry.dpScale,
                        primary = ColorUtils.setAlphaComponent(primary, alpha(.42f)),
                        secondary = ColorUtils.setAlphaComponent(secondary, alpha(.38f)),
                        tertiary = ColorUtils.setAlphaComponent(tertiary, alpha(.34f)),
                        accent = primary)
            }

            PlayerBackgroundStyle.SOLID_ALBUM,
            PlayerBackgroundStyle.SOLID_SECONDARY,
            PlayerBackgroundStyle.SOLID_TERTIARY -> {
                fillPaint.shader = null
                fillPaint.color = style.flatAlbumFill?.let(::flatAlbumFillColor) ?: Color.BLACK
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.GLASS -> {
                fillPaint.shader = LinearGradient(0f, bounds.top, 0f, bounds.bottom,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(Color.WHITE, alpha(.18f)),
                                ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.72f))),
                        floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.MIDNIGHT -> {
                fillPaint.shader = LinearGradient(0f, bounds.top, 0f, bounds.bottom,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(tertiary, alpha(.30f)),
                                ColorUtils.setAlphaComponent(0xFF070914.toInt(), authoredAlpha(.66f)),
                                ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.86f))),
                        floatArrayOf(0f, .5f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.SMOKE -> {
                fillPaint.shader = LinearGradient(bounds.left, bounds.top, bounds.right, bounds.bottom,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(tertiary, alpha(.24f)),
                                ColorUtils.setAlphaComponent(0xFF323238.toInt(), authoredAlpha(.56f)),
                                ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.82f))),
                        floatArrayOf(0f, .5f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.TIDELINE -> {
                fillPaint.shader = LinearGradient(0f, bounds.top, 0f, bounds.bottom,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(0xFF031423.toInt(), authoredAlpha(.72f)),
                                ColorUtils.setAlphaComponent(0xFF07516A.toInt(), alpha(.52f)),
                                ColorUtils.setAlphaComponent(secondary, alpha(.30f)),
                                ColorUtils.setAlphaComponent(Color.BLACK, authoredAlpha(.84f))),
                        floatArrayOf(0f, .33f, .66f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(bounds, fillPaint)
            }

            PlayerBackgroundStyle.ECLIPSE,
            PlayerBackgroundStyle.HIDDEN -> {
                fillPaint.shader = null
                fillPaint.color = Color.BLACK
                canvas.drawRect(bounds, fillPaint)
            }
        }
        fillPaint.shader = null
    }

    /** Mirrors PlayerShadingDrawable and the Compose PlayerShadingOverlay. */
    private fun drawPlayerShading(
            canvas: Canvas,
            bounds: RectF,
            cx: Float,
            cy: Float,
            radius: Float,
            shadingStyle: PlayerShadingStyle,
            layerStrength: Float,
            shadingRgb: Int
    ) {
        val style = shadingStyle
        val strength = layerStrength.coerceIn(0f, SHADING_MAX_MULTIPLIER)
        fun shade(maxAlpha: Float) = ColorUtils.setAlphaComponent(
                shadingRgb, (255f * maxAlpha * strength).toInt().coerceIn(0, 255))
        fun darkTone(color: Int) = PaletteTransforms.shadingTone(color)

        fillPaint.shader = when (style) {
            PlayerShadingStyle.EDGE_VIGNETTE,
            PlayerShadingStyle.EDGE_VIGNETTE_STRONG,
            PlayerShadingStyle.EDGE_VIGNETTE_HEAVY -> {
                val baseStop = when (style) {
                    PlayerShadingStyle.EDGE_VIGNETTE_HEAVY -> 0.0f
                    PlayerShadingStyle.EDGE_VIGNETTE_STRONG -> 0.15f
                    else -> 0.46f
                }
                val radiusMult = when (style) {
                    PlayerShadingStyle.EDGE_VIGNETTE_HEAVY -> 0.95f
                    PlayerShadingStyle.EDGE_VIGNETTE_STRONG -> 1.05f
                    else -> 1.34f
                }
                val outerAlpha = when (style) {
                    PlayerShadingStyle.EDGE_VIGNETTE_HEAVY -> 1.0f
                    PlayerShadingStyle.EDGE_VIGNETTE_STRONG -> 1.0f
                    else -> 0.82f
                }
                RadialGradient(
                        cx, cy, radius * radiusMult,
                        intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, shade(outerAlpha)),
                        floatArrayOf(0f, baseStop, 1f), Shader.TileMode.CLAMP)
            }
            PlayerShadingStyle.BOTTOM_CORNER -> LinearGradient(
                    bounds.left, bounds.top, bounds.right, bounds.bottom,
                    intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, shade(.94f)),
                    floatArrayOf(0f, .42f, 1f), Shader.TileMode.CLAMP)
            PlayerShadingStyle.BOTTOM_FADE -> LinearGradient(
                    0f, bounds.top, 0f, bounds.bottom,
                    intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, shade(.94f)),
                    floatArrayOf(0f, .34f, 1f), Shader.TileMode.CLAMP)
            PlayerShadingStyle.FLOOR_CEILING -> LinearGradient(
                    0f, bounds.top, 0f, bounds.bottom,
                    intArrayOf(shade(.55f), Color.TRANSPARENT, Color.TRANSPARENT, shade(.88f)),
                    floatArrayOf(0f, .30f, .60f, 1f), Shader.TileMode.CLAMP)
            PlayerShadingStyle.DUOTONE -> LinearGradient(
                    bounds.left, bounds.top, bounds.right, bounds.bottom,
                    ColorUtils.setAlphaComponent(darkTone(albumAccent()),
                            (255f * .58f * strength).toInt().coerceIn(0, 255)),
                    ColorUtils.setAlphaComponent(darkTone(albumSecondaryAccent()),
                            (255f * .58f * strength).toInt().coerceIn(0, 255)),
                    Shader.TileMode.CLAMP)
            PlayerShadingStyle.SIDE_CURTAINS -> LinearGradient(
                    bounds.left, 0f, bounds.right, 0f,
                    intArrayOf(shade(.72f), Color.TRANSPARENT, Color.TRANSPARENT, shade(.72f)),
                    floatArrayOf(0f, .34f, .66f, 1f), Shader.TileMode.CLAMP)
            PlayerShadingStyle.TOP_FADE -> LinearGradient(
                    0f, bounds.top, 0f, bounds.bottom,
                    intArrayOf(shade(.94f), Color.TRANSPARENT, Color.TRANSPARENT),
                    floatArrayOf(0f, .58f, 1f), Shader.TileMode.CLAMP)
            PlayerShadingStyle.CENTER_SPOTLIGHT -> RadialGradient(
                    cx, cy, radius * 1.28f,
                    intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, shade(.90f)),
                    floatArrayOf(0f, .38f, 1f), Shader.TileMode.CLAMP)
            PlayerShadingStyle.DIAGONAL -> LinearGradient(
                    bounds.right, bounds.top, bounds.left, bounds.bottom,
                    intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, shade(.92f)),
                    floatArrayOf(0f, .40f, 1f), Shader.TileMode.CLAMP)
            PlayerShadingStyle.LEFT_CURTAIN -> LinearGradient(
                    bounds.left, 0f, bounds.right, 0f,
                    intArrayOf(shade(.90f), Color.TRANSPARENT, Color.TRANSPARENT),
                    floatArrayOf(0f, .56f, 1f), Shader.TileMode.CLAMP)
            PlayerShadingStyle.RIGHT_CURTAIN -> LinearGradient(
                    bounds.left, 0f, bounds.right, 0f,
                    intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, shade(.90f)),
                    floatArrayOf(0f, .44f, 1f), Shader.TileMode.CLAMP)
            PlayerShadingStyle.CENTER_BAND -> LinearGradient(
                    0f, bounds.top, 0f, bounds.bottom,
                    intArrayOf(shade(.84f), Color.TRANSPARENT, Color.TRANSPARENT, shade(.84f)),
                    floatArrayOf(0f, .40f, .60f, 1f), Shader.TileMode.CLAMP)
            PlayerShadingStyle.CROSSFADE -> LinearGradient(
                    bounds.left, bounds.top, bounds.right, bounds.bottom,
                    intArrayOf(shade(.78f), Color.TRANSPARENT, shade(.78f)),
                    floatArrayOf(0f, .5f, 1f), Shader.TileMode.CLAMP)
            else -> style.recipe?.let { recipe ->
                val colors = IntArray(recipe.alphas.size) { shade(recipe.alphas[it]) }
                if (recipe.radial) {
                    RadialGradient(bounds.left + bounds.width() * recipe.x0,
                            bounds.top + bounds.height() * recipe.y0,
                            maxOf(bounds.width(), bounds.height()) * recipe.x1, colors,
                            recipe.stops, Shader.TileMode.CLAMP)
                } else {
                    LinearGradient(bounds.left + bounds.width() * recipe.x0,
                            bounds.top + bounds.height() * recipe.y0,
                            bounds.left + bounds.width() * recipe.x1,
                            bounds.top + bounds.height() * recipe.y1, colors, recipe.stops,
                            Shader.TileMode.CLAMP)
                }
            }
        }
        fillPaint.color = when (style) {
            PlayerShadingStyle.FULL_FILTER -> shade(.55f)
            PlayerShadingStyle.ALBUM_TINT -> ColorUtils.setAlphaComponent(
                    darkTone(albumAccent()), (255f * .52f * strength).toInt().coerceIn(0, 255))
            else -> Color.WHITE
        }
        canvas.drawRect(bounds, fillPaint)
        fillPaint.shader = null
    }

    private fun drawFadeDemonstration(
            canvas: Canvas,
            first: Bitmap?,
            second: Bitmap?,
            bounds: RectF,
            filter: AlbumArtFilter
    ) {
        val halfCycle = 1800L
        val cycle = previewAnimationTimeMillis() % (halfCycle * 2L)
        val reverse = cycle >= halfCycle
        val local = cycle % halfCycle
        val transition = if (albumArtFade) {
            (local / 550f).coerceIn(0f, 1f)
        } else {
            if (local < 180L) 0f else 1f
        }
        val from = if (reverse) second else first
        val to = if (reverse) first else second
        drawArtwork(canvas, from, bounds, 255, filter = filter)
        drawArtwork(canvas, to, bounds, (transition * 255).toInt(), filter = filter)
        transientAnimationActive = true
    }

    private fun drawArtwork(
            canvas: Canvas,
            bitmap: Bitmap?,
            bounds: RectF,
            alpha: Int,
            grayscale: Boolean = false,
            filter: AlbumArtFilter = resolveAlbumArtFilter(
                    artFilter, PlayerBackgroundStyle.fromPreference(artStyle))
    ) {
        if (bitmap == null || bitmap.isRecycled || alpha <= 0) return
        val scale = max(bounds.width() / bitmap.width, bounds.height() / bitmap.height)
        val matrix = Matrix().apply {
            setScale(scale, scale)
            postTranslate(
                    bounds.centerX() - bitmap.width * scale / 2f,
                    bounds.centerY() - bitmap.height * scale / 2f
            )
        }
        bitmapPaint.alpha = alpha.coerceIn(0, 255)
        bitmapPaint.colorFilter = when {
            filter != AlbumArtFilter.NONE -> filter.androidColorFilter
            grayscale -> AlbumArtFilter.MONOCHROME.androidColorFilter
            else -> null
        }
        canvas.drawBitmap(bitmap, matrix, bitmapPaint)
        bitmapPaint.alpha = 255
        bitmapPaint.colorFilter = null
    }

    /** Draws one face-owned artwork window. Unlike the player backdrop, this never expands the
     * cover beyond [bounds]: Ribbon's queue capsules and Frame's wide card must crop the same
     * current preview cover into their individual slots. */
    private fun drawClippedFaceArtwork(
            canvas: Canvas,
            bitmap: Bitmap?,
            bounds: RectF,
            cornerRadius: Float,
            alpha: Int = 255,
            grayscale: Boolean = false,
            filter: AlbumArtFilter = AlbumArtFilter.NONE,
            fallbackColor: Int? = null,
            window: CoverShape? = null
    ) {
        val saved = canvas.save()
        canvas.clipPath(if (window != null) CoverShapePaths.path(window, bounds) else Path().apply {
            addRoundRect(bounds, cornerRadius, cornerRadius, Path.Direction.CW)
        })
        if (bitmap != null) {
            drawArtwork(canvas, bitmap, bounds, alpha, grayscale, filter)
        } else if (fallbackColor != null) {
            fillPaint.shader = null
            fillPaint.color = fallbackColor
            canvas.drawRect(bounds, fillPaint)
        }
        if (window?.isMoon == true) {
            val side = min(bounds.width(), bounds.height())
            songMoon.draw(canvas, RectF(bounds.centerX() - side / 2f, bounds.centerY() - side / 2f,
                    bounds.centerX() + side / 2f, bounds.centerY() + side / 2f), progressFraction())
        }
        canvas.restoreToCount(saved)
    }

    /** A Square variant's sharp inset: the largest square that fits inside the round [bounds]
     *  without a corner being clipped by it (side = min(width, height) / sqrt(2)), contain-fit
     *  (the smaller of the two axis scales, never the larger) and rounded by
     *  [cornerRadiusFraction] of its own side - mirrors the watch's squareInsetOutlineProvider /
     *  applySquareInsetMatrix. Contain, not cover: the whole point of this style is that [bitmap]
     *  is never cropped, only letterboxed within the square if it isn't already one - the blurred
     *  backdrop callers are expected to have already painted via [drawArtwork] shows through any
     *  gap. */
    private fun drawSquareInsetArtwork(
            canvas: Canvas, bitmap: Bitmap?, bounds: RectF, cornerRadiusFraction: Float,
            filter: AlbumArtFilter = AlbumArtFilter.NONE
    ) {
        if (bitmap == null || bitmap.isRecycled) return
        val side = minOf(bounds.width(), bounds.height()) / sqrt(2f)
        val insetLeft = bounds.centerX() - side / 2f
        val insetTop = bounds.centerY() - side / 2f
        val insetRect = RectF(insetLeft, insetTop, insetLeft + side, insetTop + side)

        val scale = min(insetRect.width() / bitmap.width, insetRect.height() / bitmap.height)
        val matrix = Matrix().apply {
            setScale(scale, scale)
            postTranslate(
                    insetRect.centerX() - bitmap.width * scale / 2f,
                    insetRect.centerY() - bitmap.height * scale / 2f
            )
        }

        canvas.save()
        val cornerRadius = side * cornerRadiusFraction
        val clipPath = Path().apply {
            addRoundRect(insetRect, cornerRadius, cornerRadius, Path.Direction.CW)
        }
        canvas.clipPath(clipPath)
        bitmapPaint.colorFilter = filter.androidColorFilter
        canvas.drawBitmap(bitmap, matrix, bitmapPaint)
        bitmapPaint.colorFilter = null
        canvas.restore()
    }

    // --- Contextual always-on preview ---

    private fun effectiveAodStyle(): String = when (aodStyle) {
        "follow" -> when (face) {
            in TransportRow.faces -> "material"
            // The two layouts made of ordinary Views share the classic one.
            "classic", "matejdro" -> "classic"
            else -> face
        }
        // Removed style; a stored value falls back to classic (matches the watch).
        "minimal" -> "classic"
        else -> aodStyle
    }

    private fun resolvedAodTint(): Int = when (aodColorMode) {
        "album" -> accentForText(albumAccent())
        "custom" -> accentForText(parseHexOrNull(aodCustomColor) ?: Color.WHITE)
        else -> FixedInk.forAmbient(aodColorMode)?.let(::accentForText) ?: Color.WHITE
    }

    private fun ambientColor(color: Int, multiplier: Float = 1f): Int =
            ColorUtils.setAlphaComponent(
                    color,
                    (255f * (aodIntensity / 100f) * multiplier).toInt().coerceIn(0, 255)
            )

    private fun drawAodSurface(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        val style = effectiveAodStyle()
        fillPaint.shader = null
        fillPaint.color = Color.BLACK
        canvas.drawRect(geometry.bounds, fillPaint)

        val artwork = resolveAodArtwork(
                showArtwork = aodShowArt,
                effectiveAodStyle = style,
                treatment = aodArtTreatment,
                playerArtworkStyle = artStyle,
                playerArtworkFilter = artFilter
        )
        // Ribbon and Frame use the AOD artwork only inside their own cover slots - a full-screen
        // backdrop would erase the black negative space that defines both compositions - and the
        // four after them paint their own black canvas on the wrist (Carousel keeps its cover as a
        // card, the rest drop the artwork entirely), so drawing one here would only be covered up.
        val overCover = artwork.isBehind(style)
        if (overCover) {
            drawArtwork(
                    canvas,
                    if (artwork.blurred) {
                        displayedBlurredArt()
                    } else {
                        displayedArt()
                    },
                    geometry.bounds,
                    ambientArtOpacity * 255 / 100,
                    artwork.monochrome,
                    artwork.photoFilter
            )
        }

        // One branch per style that has its own ambient composable on the watch. The six after
        // Frame used to share the curated branch, which drew all of them - and Eclipse and
        // Immersive besides - as the same screen: picking Chat, Split, Note or Verse in the
        // always-on picker changed nothing the miniature could show.
        val rowTop = aodRowTop(geometry, dp)
        val place = AmbientRoom.of(style, rowTop, textBlockPosition, notes = !aodClockNotes(style).isEmpty)
        // The lines and words of the layout end at the mini buttons, and the cover does not.
        val layer = if (overCover && aodMiniIcons().isNotEmpty()) canvas.saveLayer(geometry.bounds, null) else null
        canvas.save()
        if (!AmbientRoom.outlineStays(style)) canvas.moveInto(place, geometry)
        when (style) {
            "expressive" -> drawExpressiveAod(canvas, geometry, dp)
            "ribbon" -> drawRibbonAod(canvas, geometry, dp)
            "frame" -> drawFrameAod(canvas, geometry, dp)
            "carousel" -> drawCarouselAod(canvas, geometry, dp)
            "chat" -> drawChatAod(canvas, geometry, dp)
            "split" -> drawSplitAod(canvas, geometry, dp)
            "note" -> drawNoteAod(canvas, geometry, dp)
            "verse" -> drawVerseAod(canvas, geometry, dp)
            "metadata" -> drawMetadataAod(canvas, geometry, dp)
            "artist" -> drawArtistAod(canvas, geometry, dp)
            in SceneFaces.KEYS -> drawSceneAod(canvas, geometry, style, rowTop)
            "vinyl", "poster", "studio", "halo", "aurora", "eclipse", "spectrum", "material", "immersive", "depth" ->
                drawCuratedAod(canvas, geometry, dp)
            "chrono" -> drawChronoAod(canvas, geometry, dp)
            "minute_ring" -> drawMinuteRingAod(canvas, geometry, dp, place)
            "hex_frame" -> drawHexFrameAod(canvas, geometry, dp, place)
            else -> drawClassicAod(canvas, geometry, dp, minimal = false)
        }
        canvas.restore()
        if (layer != null) {
            drawAodMiniButtons(canvas, geometry, dp, style, AodButtonPart.HOLE)
            canvas.restoreToCount(layer)
        }

        drawAodMiniButtons(canvas, geometry, dp, style,
                if (overCover) AodButtonPart.OUTLINE else AodButtonPart.OUTLINE_ON_BLACK)
        if (aodTransportRowShown()) drawAodTransportRow(canvas, geometry, dp, overCover)

        // Some styles have a large clock of their own. The host's small one is above every other
        // face, whatever that face paints.
        if (aodShowClock && !AodStandaloneStyles.hasOwnClock(style)) {
            val baseline = geometry.bounds.top + dp(20f)
            drawAmbientClock(canvas, geometry.cx, baseline, dp)
            drawAodClockSides(canvas, geometry, baseline, style)
        }
    }

    /** What stands by the time there, see [AodClockNotes]: the host's `syncAmbientExtras`. */
    private fun aodClockNotes(style: String): AodClockNotes {
        if (!aodShowClock) return AodClockNotes.NONE
        // Every other screen with the name of the song writes "Paused" in the place of the artist.
        val saysPaused = !AodStandaloneStyles.hasOwnClock(style) && style != "metadata" && aodShowTrackInfo
        return AodClockNotes.of(
                paused = !isPlayingShown() && !saysPaused,
                showDate = aodShowDate,
                now = if (moderationPreviewMode) java.util.Date(MODERATION_PREVIEW_DATE) else java.util.Date(),
                battery = if (aodShowBattery) PREVIEW_BATTERY else null)
    }

    private val aodClockArc = AodClockArc()

    /** The date and the battery beside the small clock, right after that was drawn. */
    private fun drawAodClockSides(canvas: Canvas, geometry: PreviewGeometry, baseline: Float, style: String) {
        val notes = aodClockNotes(style)
        if (notes.isEmpty) return
        aodClockArc.draw(canvas, notes, geometry.cx, geometry.cy, baseline,
                textPaint.measureText(previewClockText()), textPaint.textSize * AodClockArc.SIZE, fontRegular,
                ambientColor(resolvedAodTint(), .55f), geometry.round)
    }

    /** The same as one line over the large clock of Chrono and the two like it. Its foot is at [baseline]. */
    private fun drawAodNotesOverClock(
            canvas: Canvas, geometry: PreviewGeometry, baseline: Float, dp: (Float) -> Float, style: String
    ) {
        val notes = aodClockNotes(style)
        if (notes.isEmpty) return
        val said = notes.lines.first()
        textPaint.style = Paint.Style.FILL
        textPaint.typeface = fontRegular
        textPaint.textSize = dp(11f)
        textPaint.color = ambientColor(resolvedAodTint(), .55f)
        val bars = if (!notes.paused) 0f else if (said.isEmpty()) dp(6f) else dp(11f)
        var left = geometry.cx - (bars + textPaint.measureText(said)) / 2f
        if (notes.paused) {
            fillPaint.shader = null
            fillPaint.color = textPaint.color
            for (at in listOf(0f, dp(3.8f))) {
                canvas.drawRect(left + at, baseline - dp(8f), left + at + dp(2.2f), baseline, fillPaint)
            }
            left += bars
        }
        textPaint.textAlign = Paint.Align.LEFT
        canvas.drawText(said, left, baseline, textPaint)
        textPaint.textAlign = Paint.Align.CENTER
    }

    /** Whether previous, play and next are at the foot of that screen, see [AodTransportRow]. */
    private fun aodTransportRowShown(): Boolean = AodTransportRow.isShown(
            effectiveAodStyle(), aodShowTransport, aodShowPills, miniButtons = aodMiniIcons().isNotEmpty())

    /** Mirrors `AmbientTransportRow`. */
    private fun drawAodTransportRow(
            canvas: Canvas, geometry: PreviewGeometry, dp: (Float) -> Float, overCover: Boolean
    ) {
        val screenDp = geometry.radius * 2f / geometry.dpScale
        val radius = dp(AodTransportRow.diameterDp(screenDp)) / 2f
        val size = radius * 2f * AodTransportRow.GLYPH_FRACTION
        val tint = resolvedAodTint()
        val alpha = (255f * AodMiniButtons.ICON_ALPHA * aodIntensity / 100f).toInt().coerceIn(0, 255)
        for (index in 0 until AodTransportRow.COUNT) {
            val x = geometry.cx - geometry.radius + dp(AodTransportRow.centreXDp(screenDp, index))
            val y = geometry.cy - geometry.radius + dp(AodTransportRow.centreYDp(screenDp, index, geometry.round))
            if (!overCover) {
                fillPaint.shader = null
                fillPaint.color = Color.BLACK
                canvas.drawCircle(x, y, radius, fillPaint)
            }
            configureAmbientStroke(dp, AodMiniButtons.OUTLINE_DP)
            strokePaint.color = ambientColor(tint, AodMiniButtons.OUTLINE_ALPHA)
            canvas.drawCircle(x, y, radius - strokePaint.strokeWidth / 2f, strokePaint)
            when (index) {
                AodTransportRow.PREVIOUS -> drawActionIcon(canvas, quadrantIcons[ScreenQuadrant.LEFT],
                        commonR.drawable.action_skip_prev, x, y, size, tint, alpha, forceTint = true)
                AodTransportRow.NEXT -> drawActionIcon(canvas, quadrantIcons[ScreenQuadrant.RIGHT],
                        commonR.drawable.action_skip_next, x, y, size, tint, alpha, forceTint = true)
                else -> drawIcon(canvas,
                        if (isPlayingShown()) commonR.drawable.action_pause else commonR.drawable.action_play,
                        x, y, size, tint, alpha)
            }
        }
    }

    /** Moves what is drawn next to its [place] above the mini buttons, as `ambientRoom` does there. */
    private fun Canvas.moveInto(place: AmbientRoom.Place, geometry: PreviewGeometry) {
        val top = geometry.cy - geometry.radius
        translate(geometry.cx * (1f - place.scale),
                top * (1f - place.scale) + place.shift * geometry.radius * 2f)
        scale(place.scale, place.scale)
    }

    /** The mini buttons of the always-on screen, or none. They are those of the theme, so what the
     *  player would not show is not here either. */
    private fun aodMiniIcons(): List<PreviewActionIcon> {
        val icons = activeMiniButtonIcons()
        return if (AodMiniButtons.isShown(aodShowMiniButtons, icons.isNotEmpty(), buttonsOpacity / 100f)) icons
        else emptyList()
    }

    /** Whether they have the bottom of it, where Up Next and the lower end of the ring are otherwise. */
    private fun aodBottomRow(): Boolean = aodMiniIcons().isNotEmpty() &&
            !MiniButtonPlacement.fromPreference(buttonsCurveStyle).isRail

    /** Whether Up Next is there. The mini buttons take its place, as they do on the player. */
    private fun aodPillShown(): Boolean = aodShowPills && aodMiniIcons().isEmpty()

    /** Where that row begins, as a part of the height, or 1 without one. */
    private fun aodRowTop(geometry: PreviewGeometry, dp: (Float) -> Float): Float {
        val diameter = geometry.radius * 2f
        if (aodTransportRowShown()) return AodTransportRow.topFraction(diameter / geometry.dpScale, geometry.round)
        return miniRowTopY(aodBottomRow(), geometry.radius, geometry.cy, dp)
                ?.let { (it - geometry.cy) / diameter + .5f } ?: 1f
    }

    /** What [drawAodMiniButtons] draws of each: the button, or what it takes out from under it. */
    private enum class AodButtonPart { HOLE, OUTLINE, OUTLINE_ON_BLACK }

    /** The mini buttons as the always-on screen has them, see [AodMiniButtons]. */
    private fun drawAodMiniButtons(
            canvas: Canvas, geometry: PreviewGeometry, dp: (Float) -> Float, style: String,
            part: AodButtonPart
    ) {
        val icons = aodMiniIcons()
        if (icons.isEmpty()) return
        val tint = resolvedAodTint()
        val outlined = AodMiniButtons.hasOutline(
                MiniButtonSurfaces.resolve(buttonsBgStyle, miniButtonPalette()))
        if (part == AodButtonPart.HOLE && !outlined) return
        val paint = MiniButtonPaint(
                fill = if (outlined && part != AodButtonPart.OUTLINE) Color.BLACK else Color.TRANSPARENT,
                stroke = ambientColor(tint, AodMiniButtons.OUTLINE_ALPHA),
                strokeWidth = if (outlined) dp(AodMiniButtons.OUTLINE_DP) else 0f,
                surface = MiniButtonSurfaces.Surface(),
                behind = null,
                ambientTint = tint,
                isHole = part == AodButtonPart.HOLE)
        if (MiniButtonPlacement.isHostedByFace(style)) {
            drawChatAodButtons(canvas, geometry, dp, icons, paint)
        } else {
            drawMiniButtonRow(canvas, geometry.cx, geometry.cy, geometry.radius, dp, icons, paint)
        }
    }

    /** Chat's own row of circles, where `AmbientActionRow` has it on the watch. */
    private fun drawChatAodButtons(
            canvas: Canvas, geometry: PreviewGeometry, dp: (Float) -> Float,
            icons: List<PreviewActionIcon>, paint: MiniButtonPaint
    ) {
        val circles = chatCircles(geometry, icons.size, dp)
        val diameter = dp(circles.diameter)
        val iconSize = diameter * FaceGeometry.Chat.ACTION_GLYPH_FRACTION
        icons.forEachIndexed { index, icon ->
            val x = geometry.cx + dp(circles.offset(index))
            val centre = geometry.cy - geometry.radius + dp(circles.centre(index))
            if (paint.strokeWidth > 0f) {
                strokePaint.shader = null
                strokePaint.pathEffect = null
                strokePaint.style = Paint.Style.STROKE
                strokePaint.strokeWidth = paint.strokeWidth
                strokePaint.color = paint.stroke
                canvas.drawCircle(x, centre, (diameter - paint.strokeWidth) / 2f, strokePaint)
            }
            iconDst.set(x - iconSize / 2f, centre - iconSize / 2f, x + iconSize / 2f, centre + iconSize / 2f)
            drawMiniIcon(canvas, icon, paint)
        }
    }

    /** Ambient Ribbon retains the awake face's rails and cover window, but moves them to the
     * selected low-power tint and empties them: `RibbonAmbient` draws the five silhouettes as
     * hairlines and no cover, so the miniature must not fill them either - a rail of covers here
     * against five outlines on the wrist is the same lie in the opposite direction. */
    private fun drawRibbonAod(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        val screen = geometry.radius * 2f
        val screenLeft = geometry.cx - geometry.radius
        val screenTop = geometry.cy - geometry.radius
        val tint = resolvedAodTint()
        val columnWidth = screen * FaceGeometry.Ribbon.COLUMN_WIDTH_FRACTION
        val columnHeight = screen * FaceGeometry.Ribbon.COLUMN_HEIGHT_FRACTION
        val columnTop = screenTop + screen * FaceGeometry.Ribbon.COLUMN_TOP_FRACTION
        val columnCorner = min(columnWidth, columnHeight) *
                FaceGeometry.Ribbon.COLUMN_CORNER_FRACTION
        val outerCenter = screenLeft + screen * FaceGeometry.Ribbon.OUTER_COLUMN_CENTER_X
        val innerCenter = screenLeft + screen * FaceGeometry.Ribbon.INNER_COLUMN_CENTER_X
        val columns = listOf(outerCenter, innerCenter, screenLeft + screen - innerCenter + screenLeft,
                screenLeft + screen - outerCenter + screenLeft).map { centerX ->
            RectF(
                    centerX - columnWidth / 2f,
                    columnTop,
                    centerX + columnWidth / 2f,
                    columnTop + columnHeight
            )
        }

        val coverWidth = screen * FaceGeometry.Ribbon.CENTER_COVER_WIDTH_FRACTION
        val coverHeight = screen * FaceGeometry.Ribbon.CENTER_COVER_HEIGHT_FRACTION
        val coverTop = screenTop + screen * FaceGeometry.Ribbon.CENTER_COVER_TOP_FRACTION
        val cover = RectF(
                geometry.cx - coverWidth / 2f,
                coverTop,
                geometry.cx + coverWidth / 2f,
                coverTop + coverHeight
        )
        val coverCorner = min(coverWidth, coverHeight) *
                FaceGeometry.Ribbon.CENTER_COVER_CORNER_FRACTION

        configureAmbientStroke(dp, 1.15f)
        strokePaint.color = ambientColor(tint, .46f)
        columns.forEach { column ->
            canvas.drawRoundRect(column, columnCorner, columnCorner, strokePaint)
        }
        strokePaint.color = ambientColor(tint, .64f)
        canvas.drawRoundRect(cover, coverCorner, coverCorner, strokePaint)

        textPaint.style = Paint.Style.FILL
        textPaint.textAlign = Paint.Align.CENTER
        if (aodShowTrackInfo && (showTrackArtist || !isPlayingShown())) {
            val artist = if (isPlayingShown()) displayArtist()
            else context.getString(R.string.preview_playback_stopped)
            // Match Ribbon's awake metadata: its leading mark is the streaming-app glyph rather
            // than a literal @. The glyph is naturally absent when the player did not provide one.
            drawArtistLine(
                    canvas,
                    artist,
                    geometry.cx,
                    screenTop + screen * FaceGeometry.Ribbon.ARTIST_BASELINE_FRACTION,
                    screen * .76f,
                    ambientColor(tint, .72f),
                    dp(11f),
                    sourceGlyph = isPlayingShown() && sourceGlyphTintable,
                    glyphSize = dp(11f)
            )
        }
        if (aodShowTrackInfo && showTrackTitle) {
            textPaint.typeface = titleTypeface(bold = true)
            textPaint.textSize = titleTypographySpec.scaled(dp(16f))
            drawAmbientOutlinedText(
                    canvas,
                    ellipsize(displayTitle(),
                            screen * (1f - 2f * FaceGeometry.Ribbon.AMBIENT_TITLE_INSET_FRACTION)),
                    geometry.cx,
                    screenTop + screen * FaceGeometry.Ribbon.TITLE_BASELINE_FRACTION,
                    ambientColor(tint, .86f),
                    dp
            )
        }
        resetTrackTextPaint()
    }

    /** Ambient Frame keeps the card's hierarchy in outline form: the card, the image well and the
     * text, all as hairlines. `FrameAmbient` fills none of them - "no filled cover or tonal
     * surface" is the whole point of the variant - so neither does this. */
    private fun drawFrameAod(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        val screen = geometry.radius * 2f
        val screenTop = geometry.cy - geometry.radius
        val screenLeft = geometry.cx - geometry.radius
        val tint = resolvedAodTint()
        val card = RectF(
                screenLeft + screen * FaceGeometry.Frame.CARD_INSET_FRACTION,
                screenTop + screen * FaceGeometry.Frame.CARD_TOP_FRACTION,
                screenLeft + screen * (1f - FaceGeometry.Frame.CARD_INSET_FRACTION),
                screenTop + screen * FaceGeometry.Frame.CARD_BOTTOM_FRACTION
        )
        val cardCorner = min(card.width(), card.height()) * FaceGeometry.Frame.CARD_CORNER_FRACTION
        val contentInset = screen * FaceGeometry.Frame.CONTENT_INSET_FRACTION
        val art = RectF(
                card.left + contentInset,
                screenTop + screen * FaceGeometry.Frame.ARTWORK_TOP_FRACTION,
                card.right - contentInset,
                screenTop + screen * FaceGeometry.Frame.ARTWORK_BOTTOM_FRACTION
        )
        val artCorner = screen * FaceGeometry.Frame.artworkCornerFraction()

        configureAmbientStroke(dp, 1.15f)
        strokePaint.color = ambientColor(tint, .58f)
        canvas.drawRoundRect(card, cardCorner, cardCorner, strokePaint)
        strokePaint.color = ambientColor(tint, .48f)
        canvas.drawRoundRect(art, artCorner, artCorner, strokePaint)

        textPaint.style = Paint.Style.FILL
        textPaint.textAlign = Paint.Align.LEFT
        if (aodShowTrackInfo && (showTrackArtist || !isPlayingShown())) {
            val artist = if (isPlayingShown()) displayArtist()
            else context.getString(R.string.preview_playback_stopped)
            textPaint.typeface = artistTypeface(bold = true)
            textPaint.textSize = artistTypographySpec.scaled(dp(10f))
            textPaint.letterSpacing = artistTypographySpec.trackingEm
            val chipPadding = dp(7f)
            val maxChipWidth = card.width() - contentInset * 2f
            // Ambient only carries a template source glyph, mirroring AmbientSourceIconGlyph on
            // the watch; a full-colour launcher icon stays out of the low-power composition.
            val sourceDiameter = if (isPlayingShown() && showSourceIcon && sourceGlyph != null &&
                    sourceGlyphTintable) {
                dp(10f) * sourceIconTypographySpec.scale
            } else {
                0f
            }
            val sourceGap = if (sourceDiameter > 0f) sourceDiameter * .33f else 0f
            val label = ellipsize(
                    artist,
                    (maxChipWidth - chipPadding * 2f - sourceDiameter - sourceGap)
                            .coerceAtLeast(1f))
            val chipHeight = maxOf(
                    dp(19f),
                    textPaint.fontMetrics.descent - textPaint.fontMetrics.ascent + dp(7f)
            )
            val chipTop = screenTop + screen * FaceGeometry.Frame.ART_TOP_FRACTION
            val chipWidth = (textPaint.measureText(label) + sourceDiameter + sourceGap +
                    chipPadding * 2f)
                    .coerceAtMost(maxChipWidth)
            val chip = RectF(card.left + contentInset, chipTop,
                    card.left + contentInset + chipWidth, chipTop + chipHeight)
            strokePaint.color = ambientColor(tint, .60f)
            canvas.drawRoundRect(chip, chipHeight / 2f, chipHeight / 2f, strokePaint)
            drawArtistLine(
                    canvas,
                    label,
                    chip.left + chipPadding,
                    chip.centerY() - (textPaint.fontMetrics.ascent + textPaint.fontMetrics.descent) / 2f,
                    (chip.width() - chipPadding * 2f).coerceAtLeast(1f),
                    ambientColor(tint, .78f),
                    dp(10f),
                    bold = true,
                    align = Paint.Align.LEFT,
                    sourceGlyph = sourceDiameter > 0f,
                    glyphSize = dp(10f)
            )
        }
        if (aodShowTrackInfo && showTrackTitle) {
            textPaint.typeface = titleTypeface(bold = true)
            val titleSize = titleTypographySpec.scaled(dp(18f))
            textPaint.textSize = titleSize
            val titleTop = screenTop + screen * FaceGeometry.Frame.TITLE_TOP_FRACTION
            drawAmbientOutlinedText(
                    canvas,
                    ellipsize(displayTitle(), card.width() - contentInset * 2f),
                    card.left + contentInset,
                    titleTop - textPaint.fontMetrics.ascent,
                    ambientColor(tint, .88f),
                    dp
            )
        }
        textPaint.textAlign = Paint.Align.CENTER
        resetTrackTextPaint()
    }

    private fun drawAmbientClock(
            canvas: Canvas,
            x: Float,
            baseline: Float,
            dp: (Float) -> Float
    ) {
        // The same View as Classic's awake clock, so the clock's own font and size reach it.
        textPaint.style = Paint.Style.FILL
        textPaint.typeface = clockTypeface(clockTypographySpec)
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = dp(clockTypographySpec.scaled(FaceGeometry.Classic.CLOCK_SP))
        textPaint.letterSpacing = clockTypographySpec.trackingEm
        textPaint.color = ambientColor(resolvedAodTint(), .60f)
        canvas.drawText(previewClockText(), x, baseline, textPaint)
        textPaint.letterSpacing = 0f
    }

    /** The "chrono" AOD: a large centred clock on black with only the track title beneath it.
     *  Mirrors applyAmbientPresentation's chrono branch on the watch. */
    private fun drawChronoAod(canvas: Canvas, geometry: PreviewGeometry, dp: (Float) -> Float) {
        // Mirrors ChronoAmbientFace on the watch: a large clock hero, then a smaller title, then
        // the artist (with the app glyph), as a centred column on black.
        textPaint.textAlign = Paint.Align.CENTER
        if (aodShowClock) {
            val time = previewClockText()
            textPaint.style = Paint.Style.FILL
            textPaint.typeface = clockTypeface()
            textPaint.textSize = dp(40f)
            textPaint.color = ambientColor(resolvedAodTint(), .92f)
            val fm = textPaint.fontMetrics
            val baseline = geometry.cy - dp(8f) - (fm.ascent + fm.descent) / 2f
            canvas.drawText(time, geometry.cx, baseline, textPaint)
            drawAodNotesOverClock(canvas, geometry, baseline - dp(37f), dp, effectiveAodStyle())
        }
        if (aodShowTrackInfo && showTrackTitle) {
            textPaint.typeface = titleTypeface(bold = true)
            textPaint.textSize = dp(13f)
            drawAmbientOutlinedText(
                    canvas,
                    ellipsize(displayTitle(), geometry.radius * 1.5f),
                    geometry.cx,
                    geometry.cy + dp(26f),
                    ambientColor(resolvedAodTint(), .80f),
                    dp
            )
        }
        if (aodShowTrackInfo && showTrackArtist) {
            textPaint.typeface = artistTypeface(bold = false)
            textPaint.textSize = dp(10f)
            drawAmbientOutlinedText(
                    canvas,
                    ellipsize(displayArtist(), geometry.radius * 1.5f),
                    geometry.cx,
                    geometry.cy + dp(42f),
                    ambientColor(resolvedAodTint(), .55f),
                    dp
            )
        }
    }

    /** Mirrors MinuteRingAmbientFace: a hair-thin ring cut into one piece per minute of the track,
     *  with the clock and title inside it. */
    private fun drawMinuteRingAod(
            canvas: Canvas, geometry: PreviewGeometry, dp: (Float) -> Float, text: AmbientRoom.Place
    ) {
        val tint = resolvedAodTint()
        val stroke = dp(2.2f)
        val inset = stroke / 2f + dp(6f)
        val ring = RectF(geometry.bounds.left + inset, geometry.bounds.top + inset,
                geometry.bounds.right - inset, geometry.bounds.bottom - inset)
        strokePaint.shader = null
        strokePaint.pathEffect = null
        ProgressFx.minutes(canvas, ring, -90f, 360f, progressFraction(), sampleSong.durationMs,
                stroke, ambientColor(tint, .78f), ambientColor(tint, .22f), strokePaint)
        canvas.moveInto(text, geometry)
        drawChronoAod(canvas, geometry, dp)
    }

    /** Mirrors HexFrameAmbientFace: one hexagon outline, brighter along the part already played. */
    private fun drawHexFrameAod(
            canvas: Canvas, geometry: PreviewGeometry, dp: (Float) -> Float, text: AmbientRoom.Place
    ) {
        val tint = resolvedAodTint()
        val radius = min(geometry.bounds.width(), geometry.bounds.height()) * .47f
        val outline = Path()
        val vertex = FloatArray(2)
        for (corner in 0..6) {
            ProgressShape.hexVertex(geometry.cx, geometry.cy, radius, -90f, corner % 6, vertex)
            if (corner == 0) outline.moveTo(vertex[0], vertex[1]) else outline.lineTo(vertex[0], vertex[1])
        }
        strokePaint.shader = null
        strokePaint.pathEffect = null
        strokePaint.style = Paint.Style.STROKE
        strokePaint.strokeJoin = Paint.Join.ROUND
        strokePaint.strokeCap = Paint.Cap.ROUND
        strokePaint.strokeWidth = dp(1.6f)
        strokePaint.color = ambientColor(tint, .28f)
        canvas.drawPath(outline, strokePaint)
        val progress = progressFraction()
        if (progress > 0.002f) {
            val measure = android.graphics.PathMeasure(outline, false)
            val played = Path()
            measure.getSegment(0f, measure.length * progress, played, true)
            strokePaint.strokeWidth = dp(2.2f)
            strokePaint.color = ambientColor(tint, .82f)
            canvas.drawPath(played, strokePaint)
        }
        canvas.moveInto(text, geometry)
        drawChronoAod(canvas, geometry, dp)
    }

    private fun drawClassicAod(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float,
            minimal: Boolean
    ) {
        if (!aodShowTrackInfo) return
        val alphaMultiplier = if (minimal) 0.6f else 1f
        val tint = ambientColor(resolvedAodTint(), alphaMultiplier)
        val artist = ambientColor(resolvedAodTint(), 0.55f * alphaMultiplier)
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.typeface = artistTypeface(bold = true)
        textPaint.textSize = dp(14f)
        drawAmbientOutlinedText(
                canvas,
                ellipsize(displayArtist(), geometry.radius * 1.55f),
                geometry.cx,
                geometry.cy - dp(17f),
                artist,
                dp
        )
        textPaint.typeface = titleTypeface(bold = true)
        textPaint.textSize = dp(32f)
        // The title is an outline there and nothing else, which is what makes so large a line fit for it.
        textPaint.style = Paint.Style.STROKE
        textPaint.strokeWidth = dp(1f)
        textPaint.color = tint
        canvas.drawText(ellipsize(displayTitle(), geometry.radius * 1.55f),
                geometry.cx, geometry.cy + dp(18f), textPaint)
        textPaint.style = Paint.Style.FILL
    }

    /** The two lines of Expressive's always-on screen, where and as large as the watch has them. */
    private fun drawAmbientTrackInfo(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        if (!aodShowTrackInfo) return
        val width = geometry.radius * 2f - dp(52f)
        var top = geometry.cy - geometry.radius +
                geometry.radius * 2f * FaceGeometry.Expressive.TEXT_TOP_FRACTION
        fun line(text: String, color: Int) {
            val metrics = textPaint.fontMetrics
            val bottom = top + metrics.descent - metrics.ascent
            val place = blockLine(Paint.Align.CENTER, geometry.cx, width, top, bottom)
            textPaint.textAlign = place.align
            drawAmbientOutlinedText(
                    canvas, ellipsize(text, place.width), place.x, top - metrics.ascent, color, dp)
            top = bottom
        }
        if (showTrackTitle) {
            textPaint.typeface = titleTypeface(bold = true)
            textPaint.textSize = dp(16f)
            line(displayTitle(), ambientColor(resolvedAodTint(), .85f))
        }
        if (showTrackArtist || !isPlayingShown()) {
            textPaint.typeface = artistTypeface(bold = false)
            textPaint.textSize = dp(13f)
            line(if (isPlayingShown()) displayArtist() else context.getString(R.string.preview_playback_stopped),
                    ambientColor(resolvedAodTint(), .55f))
        }
        textPaint.textAlign = Paint.Align.CENTER
    }

    private fun drawAmbientOutlinedText(
            canvas: Canvas,
            text: String,
            x: Float,
            baseline: Float,
            color: Int,
            dp: (Float) -> Float
    ) {
        textPaint.style = Paint.Style.STROKE
        textPaint.strokeWidth = dp(1.1f)
        textPaint.color = ColorUtils.setAlphaComponent(Color.BLACK, Color.alpha(color))
        canvas.drawText(text, x, baseline, textPaint)
        textPaint.style = Paint.Style.FILL
        textPaint.color = color
        canvas.drawText(text, x, baseline, textPaint)
    }

    private fun configureAmbientStroke(dp: (Float) -> Float, widthDp: Float = 1.6f) {
        strokePaint.shader = null
        strokePaint.pathEffect = null
        strokePaint.style = Paint.Style.STROKE
        strokePaint.strokeWidth = dp(widthDp)
        strokePaint.strokeCap = Paint.Cap.ROUND
        strokePaint.color = ambientColor(resolvedAodTint())
    }

    /** AOD deliberately reuses the universal progress-style preference. This keeps Material and
     * the curated ambient ring in lockstep with the interactive bezel without adding a second,
     * easily-divergent picker. */
    private fun drawAmbientStyledProgressArc(
            canvas: Canvas,
            arc: RectF,
            startAngle: Float,
            totalSweep: Float,
            progress: Float,
            baseWidth: Float,
            trackColor: Int,
            playedColor: Int
    ) {
        val playedFraction = progress.coerceIn(0f, 1f)
        when (progressStyle) {
            "watch_dots_60" -> {
                drawAmbientWatchMarks(
                        canvas, arc, startAngle, totalSweep, playedFraction,
                        fullCircleCount = 60, kind = "dots", baseWidth, trackColor, playedColor)
                return
            }
            "watch_ticks_60" -> {
                drawAmbientWatchMarks(
                        canvas, arc, startAngle, totalSweep, playedFraction,
                        fullCircleCount = 60, kind = "ticks", baseWidth, trackColor, playedColor)
                return
            }
            "hour_segments_12" -> {
                drawAmbientWatchMarks(
                        canvas, arc, startAngle, totalSweep, playedFraction,
                        fullCircleCount = 12, kind = "hours", baseWidth, trackColor, playedColor)
                return
            }
        }

        strokePaint.shader = null
        strokePaint.pathEffect = when (progressStyle) {
            "dashed" -> DashPathEffect(
                    floatArrayOf(baseWidth * 1.9f, baseWidth * 1.5f), 0f)
            "dots" -> DashPathEffect(
                    floatArrayOf(0.01f, baseWidth * 2.6f), 0f)
            else -> null
        }
        val cap = when (progressStyle) {
            "dashed" -> Paint.Cap.BUTT
            else -> Paint.Cap.ROUND
        }
        val trackWidth = when (progressStyle) {
            "hairline" -> baseWidth * .30f
            "comet" -> baseWidth * .50f
            else -> baseWidth
        }
        val playedWidth = if (progressStyle == "hairline") baseWidth * .45f else baseWidth

        strokePaint.style = Paint.Style.STROKE
        strokePaint.strokeCap = cap
        strokePaint.strokeWidth = trackWidth
        strokePaint.color = trackColor
        canvas.drawArc(arc, startAngle, totalSweep, false, strokePaint)

        val playedSweep = totalSweep * playedFraction
        if (playedSweep > 0f) {
            strokePaint.strokeWidth = playedWidth
            strokePaint.color = playedColor
            canvas.drawArc(arc, startAngle, playedSweep, false, strokePaint)
            if (progressStyle == "comet") {
                val angle = Math.toRadians((startAngle + playedSweep).toDouble())
                fillPaint.shader = null
                fillPaint.color = playedColor
                canvas.drawCircle(
                        arc.centerX() + arc.width() / 2f * cos(angle).toFloat(),
                        arc.centerY() + arc.height() / 2f * sin(angle).toFloat(),
                        baseWidth * .9f,
                        fillPaint
                )
            }
        }
        strokePaint.pathEffect = null
    }

    /** Exact dial marks for the watch-inspired styles. Partial rings keep the same density as a
     * full 60/12-mark dial, and mark color itself conveys played vs remaining progress. */
    private fun drawAmbientWatchMarks(
            canvas: Canvas,
            arc: RectF,
            startAngle: Float,
            totalSweep: Float,
            progress: Float,
            fullCircleCount: Int,
            kind: String,
            baseWidth: Float,
            trackColor: Int,
            playedColor: Int
    ) {
        val count = (fullCircleCount * kotlin.math.abs(totalSweep) / 360f)
                .roundToInt().coerceAtLeast(1)
        val closesCircle = kotlin.math.abs(totalSweep) >= 359.5f
        strokePaint.shader = null
        strokePaint.pathEffect = null
        strokePaint.style = Paint.Style.STROKE
        strokePaint.strokeCap = Paint.Cap.ROUND
        fillPaint.shader = null
        val radius = min(arc.width(), arc.height()) / 2f
        repeat(count) { index ->
            val fraction = if (closesCircle) {
                index.toFloat() / count
            } else if (count == 1) {
                0f
            } else {
                index.toFloat() / (count - 1)
            }
            val angle = Math.toRadians((startAngle + totalSweep * fraction).toDouble())
            val cosAngle = cos(angle).toFloat()
            val sinAngle = sin(angle).toFloat()
            val color = if (fraction <= progress) playedColor else trackColor
            val dialIndex = (fraction * fullCircleCount).roundToInt()
            val major = fullCircleCount == 60 && dialIndex % 5 == 0
            when (kind) {
                "dots" -> {
                    fillPaint.color = color
                    canvas.drawCircle(
                            arc.centerX() + radius * cosAngle,
                            arc.centerY() + radius * sinAngle,
                            baseWidth * if (major) .60f else .38f,
                            fillPaint
                    )
                }
                else -> {
                    val length = when (kind) {
                        "hours" -> baseWidth * 2.2f
                        else -> baseWidth * if (major) 1.7f else .9f
                    }
                    strokePaint.color = color
                    strokePaint.strokeWidth = when (kind) {
                        "hours" -> baseWidth * .70f
                        else -> baseWidth * if (major) .52f else .30f
                    }
                    canvas.drawLine(
                            arc.centerX() + (radius - length) * cosAngle,
                            arc.centerY() + (radius - length) * sinAngle,
                            arc.centerX() + radius * cosAngle,
                            arc.centerY() + radius * sinAngle,
                            strokePaint
                    )
                }
            }
        }
    }

    private fun drawExpressiveAod(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        drawAmbientTrackInfo(canvas, geometry, dp)
        if (aodShowTransport) {
            configureAmbientStroke(dp, 1.5f)
            // As bright as on the watch, where the lines are as quiet as those of the mini buttons.
            val line = ambientColor(resolvedAodTint(), .50f)
            val glyph = ambientColor(resolvedAodTint(), .75f)
            strokePaint.color = line
            val largeScreen = min(deviceWidthDp, deviceHeightDp) >= 225f
            val sideWidth = dp(if (largeScreen) 48f else 42f)
            val sideHeight = dp(if (largeScreen) 58f else 50f)
            val ringBox = dp(if (largeScreen) 78f else 62f)
            val cookieSize = dp(CenterTouchSize.cookieDp(min(deviceWidthDp, deviceHeightDp)))
            val sideCorner = sideWidth / 2f
            val sideOffset = ringBox / 2f + dp(4f) + sideWidth / 2f
            for (side in intArrayOf(-1, 1)) {
                val bcx = geometry.cx + side * sideOffset
                canvas.drawRoundRect(bcx - sideWidth / 2f, geometry.cy - sideHeight / 2f,
                        bcx + sideWidth / 2f, geometry.cy + sideHeight / 2f,
                        sideCorner, sideCorner, strokePaint)
            }

            val cookieStroke = dp(1.5f)
            val cookieModulation = if (isPlayingShown()) COOKIE_MODULATION else 0f
            val cookieRadius = (cookieSize / 2f - cookieStroke) / (1f + COOKIE_MODULATION)
            strokePaint.strokeWidth = cookieStroke
            canvas.drawPath(
                    contourPath(
                            geometry.cx, geometry.cy, cookieRadius, cookieModulation, 0f, 360f
                    ).apply { close() },
                    strokePaint
            )
            drawActionIcon(canvas, quadrantIcons[ScreenQuadrant.LEFT],
                        commonR.drawable.action_skip_prev, geometry.cx - sideOffset, geometry.cy,
                    sideHeight * .5f, glyph, forceTint = true
            )
            drawActionIcon(canvas, quadrantIcons[ScreenQuadrant.RIGHT],
                        commonR.drawable.action_skip_next, geometry.cx + sideOffset, geometry.cy,
                    sideHeight * .5f, glyph, forceTint = true
            )
            drawIcon(canvas,
                    if (isPlayingShown()) commonR.drawable.action_pause_expressive
                    else commonR.drawable.action_play,
                    geometry.cx, geometry.cy, cookieSize * .48f, glyph)
            if (aodShowProgress) {
                val ringStroke = dp(2f)
                val ringModulation = if (isPlayingShown()) RING_MODULATION else 0f
                val ringRadius = (ringBox / 2f - ringStroke * 2f) / (1f + RING_MODULATION)
                strokePaint.strokeWidth = ringStroke
                strokePaint.strokeCap = Paint.Cap.ROUND
                FaceGeometry.Expressive.ringArcs(progressFraction()) { from, to, played ->
                    strokePaint.color = if (played) line
                            else ColorUtils.setAlphaComponent(line, (Color.alpha(line) * .4f).toInt())
                    canvas.drawPath(contourPath(geometry.cx, geometry.cy, ringRadius, ringModulation,
                            from, to), strokePaint)
                }
            }
        }
        drawAmbientUpNextPill(canvas, geometry, dp,
                if (aodShowTransport) AmbientGeometry.Play.COOKIE else AmbientGeometry.Play.NONE)
    }

    /** Burn-in-conscious AOD shared by the curated collection: static track info and a thin
     * partial progress arc. Poster and Studio intentionally omit the central playback glyph and
     * its button outline; Eclipse remains true black and other layouts may retain dim artwork. */
    private fun drawCuratedAod(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        val tint = resolvedAodTint()
        val intensity = aodIntensity / 100f
        val cx = geometry.cx
        val cy = geometry.cy
        val radius = geometry.radius
        val style = effectiveAodStyle()
        // Matches CuratedAmbientFace on the watch: Poster/Studio and the AMOLED-identity
        // Eclipse/Immersive centre their AOD metadata AND skip the centre play/pause glyph.
        val centeredMetadata = style in setOf("poster", "studio", "eclipse", "immersive", "depth")
        val showsRing = style != "material" && aodShowTransport && aodShowProgress
        val screenDp = geometry.radius * 2f / geometry.dpScale
        val play = when {
            !aodShowTransport || centeredMetadata -> AmbientGeometry.Play.NONE
            style == "material" -> AmbientGeometry.Play.RING
            else -> AmbientGeometry.Play.CIRCLE
        }
        val pillTop = if (aodPillShown()) AmbientGeometry.pill(screenDp, play, geometry.round).top else null

        if (aodShowTrackInfo) {
            textPaint.typeface = titleTypeface(bold = true)
            // Poster is the one curated layout whose ambient title is set larger (17sp against
            // 15sp everywhere else); the preview used to draw every face at Poster's size.
            textPaint.textSize = dp(if (style == "poster") 17f else 15f)
            textPaint.color = ambientColor(tint, .82f)
            val titleWidth = if (style == "depth") radius * 1.25f else geometry.bounds.width() *
                    if (centeredMetadata) {
                        FaceGeometry.CuratedText.ambientCentredWidth(insideRing = showsRing &&
                                textBlockAlign == TextBlockAlign.FOLLOW &&
                                textBlockPosition == TextBlockPosition.FOLLOW)
                    } else {
                        FaceGeometry.CuratedText.AMBIENT_TOP_WIDTH_FRACTION
                    }
            // CuratedAmbientFace allows the centred layouts two lines and the top-anchored ones
            // one. Forcing a single line everywhere hid how much of a long title the AOD keeps.
            val titleLines = when {
                !showTrackTitle -> emptyList()
                centeredMetadata -> splitLines(displayTitle(), titleWidth, 2)
                else -> listOf(displayTitle())
            }
            val titleFm = textPaint.fontMetrics
            val titleLine = titleFm.descent - titleFm.ascent
            val artistShown = showTrackArtist || !isPlayingShown()
            textPaint.typeface = artistTypeface(bold = false)
            textPaint.textSize = dp(10f)
            val artistFm = textPaint.fontMetrics
            val artistGap = if (artistShown && titleLines.isNotEmpty()) dp(4f) else 0f
            val height = titleLine * titleLines.size + artistGap +
                    if (artistShown) artistFm.descent - artistFm.ascent else 0f
            // The same column as on the watch: centred, or hung from the top, and clear of what is
            // next to it at either end.
            var top = if (centeredMetadata) {
                val lift = if (textBlockPosition != TextBlockPosition.FOLLOW) 0f
                        else AmbientGeometry.centredLiftDp(screenDp, height / geometry.dpScale,
                                pillTop, aodRowTop(geometry, dp))
                cy - height / 2f - dp(lift)
            } else {
                cy - radius + dp(AmbientGeometry.topTextDp(
                        screenDp, aboveRing = style == "material" && aodShowTransport))
            }
            textPaint.typeface = titleTypeface(bold = true)
            textPaint.textSize = dp(if (style == "poster") 17f else 15f)
            titleLines.forEach { line ->
                val baseline = top - titleFm.ascent
                val placement = if (style == "depth") BlockLine(Paint.Align.CENTER, cx, titleWidth)
                        else blockLine(Paint.Align.CENTER, cx, titleWidth, top, top + titleLine)
                textPaint.textAlign = placement.align
                canvas.drawText(ellipsize(line, placement.width), placement.x, baseline, textPaint)
                top += titleLine
            }
            if (artistShown) {
                textPaint.typeface = artistTypeface(bold = false)
                textPaint.textSize = dp(10f)
                textPaint.color = ambientColor(tint, .48f)
                val artistBaseline = top + artistGap - artistFm.ascent
                val artistPlacement = if (style == "depth") {
                    BlockLine(Paint.Align.CENTER, cx, radius * 1.20f)
                } else {
                    blockLine(Paint.Align.CENTER, cx, titleWidth,
                            artistBaseline + artistFm.ascent, artistBaseline + artistFm.descent)
                }
                textPaint.textAlign = artistPlacement.align
                canvas.drawText(ellipsize(
                        if (isPlayingShown()) displayArtist()
                        else context.getString(R.string.preview_playback_stopped),
                        artistPlacement.width
                ), artistPlacement.x, artistBaseline, textPaint)
            }
            textPaint.textAlign = Paint.Align.CENTER
        }

        if (style == "material") {
            if (aodShowTransport) {
                val skipOffset = radius * 0.54f
                val skipSize = dp(30f)
                drawActionIcon(canvas, quadrantIcons[ScreenQuadrant.LEFT],
                        commonR.drawable.action_skip_prev, cx - skipOffset, cy, skipSize, tint,
                        (128f * intensity).toInt().coerceIn(0, 255), forceTint = true
                )

                val centerCircleR = radius * AmbientGeometry.MATERIAL_RING_FRACTION
                val progressRect = RectF(
                        cx - centerCircleR, cy - centerCircleR,
                        cx + centerCircleR, cy + centerCircleR
                )
                if (aodShowProgress) {
                    drawAmbientStyledProgressArc(
                            canvas = canvas,
                            arc = progressRect,
                            startAngle = -90f,
                            totalSweep = 360f,
                            progress = progressFraction(),
                            baseWidth = dp(2f),
                            trackColor = ColorUtils.setAlphaComponent(
                                    tint, (102f * intensity).toInt().coerceIn(0, 255)),
                            playedColor = ColorUtils.setAlphaComponent(
                                    tint, (184f * intensity).toInt().coerceIn(0, 255))
                    )
                } else {
                    strokePaint.pathEffect = null
                    strokePaint.shader = null
                    strokePaint.style = Paint.Style.STROKE
                    strokePaint.strokeCap = Paint.Cap.ROUND
                    strokePaint.color = ColorUtils.setAlphaComponent(
                            tint, (102f * intensity).toInt().coerceIn(0, 255))
                    strokePaint.strokeWidth = dp(2f)
                    canvas.drawCircle(cx, cy, centerCircleR, strokePaint)
                }

                drawIcon(canvas,
                        if (isPlayingShown()) commonR.drawable.action_pause_filled else commonR.drawable.action_play_filled,
                        cx, cy, if (isPlayingShown()) dp(24f) else dp(28f), tint, (168f * intensity).toInt().coerceIn(0, 255))

                drawActionIcon(canvas, quadrantIcons[ScreenQuadrant.RIGHT],
                        commonR.drawable.action_skip_next, cx + skipOffset, cy, skipSize, tint,
                        (128f * intensity).toInt().coerceIn(0, 255), forceTint = true
                )
            }
        } else {
            if (showsRing) {
                val rowTop = aodRowTop(geometry, dp)
                val inset = radius * 2f * AmbientGeometry.RING_INSET_FRACTION
                val arc = RectF(cx - radius + inset, cy - radius + inset,
                        cx + radius - inset, cy + radius - inset)
                drawAmbientStyledProgressArc(
                        canvas = canvas,
                        arc = arc,
                        startAngle = AmbientGeometry.ringStartDegrees(screenDp, pillTop, rowTop),
                        totalSweep = AmbientGeometry.ringSweepDegrees(screenDp, pillTop, rowTop),
                        progress = progressFraction(),
                        baseWidth = dp(1.5f),
                        trackColor = ColorUtils.setAlphaComponent(
                                tint, (46f * intensity).toInt().coerceIn(0, 255)),
                        playedColor = ColorUtils.setAlphaComponent(
                                tint, (173f * intensity).toInt().coerceIn(0, 255))
                )
            }

            // Eclipse/Immersive are already excluded via centeredMetadata above, matching the
            // watch, so this centre play/pause only draws for the remaining curated faces.
            if (aodShowTransport && !centeredMetadata) {
                strokePaint.color = ColorUtils.setAlphaComponent(tint, (107f * intensity).toInt())
                strokePaint.strokeWidth = dp(1.5f)
                canvas.drawCircle(cx, cy, radius * 2f * AmbientGeometry.CENTRE_RADIUS_FRACTION, strokePaint)
                drawIcon(canvas,
                        if (isPlayingShown()) commonR.drawable.action_pause else commonR.drawable.action_play,
                        cx, cy, dp(16f), tint, (168f * intensity).toInt().coerceIn(0, 255))
                val side = radius * 2f * AmbientGeometry.CENTRE_SIDE_FRACTION
                val size = radius * 2f * AmbientGeometry.CENTRE_SIDE_ICON_FRACTION
                val alpha = (128f * intensity).toInt().coerceIn(0, 255)
                drawActionIcon(canvas, quadrantIcons[ScreenQuadrant.LEFT],
                        commonR.drawable.action_skip_prev, cx - side, cy, size, tint, alpha, forceTint = true)
                drawActionIcon(canvas, quadrantIcons[ScreenQuadrant.RIGHT],
                        commonR.drawable.action_skip_next, cx + side, cy, size, tint, alpha, forceTint = true)
            }
        }
        // Every curated face offers the pill, matching CuratedPlayerFaces, and the ring above
        // opens wider while it is there.
        drawAmbientUpNextPill(canvas, geometry, dp, play)
    }

    /**
     * Ambient Carousel: the rail collapsed to one card, with the text moved to the foot.
     *
     * Mirrors `CarouselAmbient`, the one ambient face that draws a cover at all - which is why it
     * is also the only one where the always-on artwork controls have anything to reach. It takes
     * the same `resolveAodArtwork` answer the wrist does, so switching artwork off empties the
     * card here too and the ambient treatment is the one on screen, not the interactive one.
     */
    private fun drawCarouselAod(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        val geo = FaceGeometry.Carousel.Ambient
        val screen = geometry.radius * 2f
        val tint = resolvedAodTint()
        val intensity = aodIntensity / 100f

        val artwork = resolveAodArtwork(
                showArtwork = aodShowArt,
                effectiveAodStyle = "carousel",
                treatment = aodArtTreatment,
                playerArtworkStyle = artStyle,
                playerArtworkFilter = artFilter
        )
        if (artwork.visible) {
            val side = screen * geo.CARD_FRACTION
            val cardCy = geometry.cy - screen * geo.CARD_RISE_FRACTION
            drawClippedFaceArtwork(
                    canvas,
                    if (artwork.blurred) displayedBlurredArt() else displayedArt(),
                    RectF(geometry.cx - side / 2f, cardCy - side / 2f,
                            geometry.cx + side / 2f, cardCy + side / 2f),
                    dp(geo.CARD_CORNER_DP),
                    // The always-on artwork opacity, as on the wrist - the face was authored at
                    // that preference's own default, so this is the same picture until it moves.
                    alpha = (255f * (ambientArtOpacity / 100f) * intensity)
                            .roundToInt().coerceIn(0, 255),
                    grayscale = artwork.monochrome,
                    filter = artwork.photoFilter
            )
        }

        if (!aodShowTrackInfo) return
        textPaint.style = Paint.Style.FILL
        textPaint.textAlign = Paint.Align.CENTER
        val available = screen * (1f - 2f * geo.TEXT_INSET_FRACTION)
        // The watch anchors this block to the bottom of the screen, so the artist is placed first
        // and the title stacked on top of it rather than the other way round.
        var bottom = geometry.bounds.bottom - screen * geo.TEXT_BOTTOM_FRACTION

        if (showTrackArtist || !isPlayingShown()) {
            textPaint.typeface = artistTypeface(bold = false)
            textPaint.textSize = dp(geo.ARTIST_SP)
            // CarouselAmbient tracks both lines in sp; Paint states letter spacing in ems of the
            // current size, which is the same distance expressed against the text it applies to.
            textPaint.letterSpacing = FaceGeometry.Carousel.TITLE_TRACKING_SP / geo.ARTIST_SP
            textPaint.color = ambientColor(tint, geo.ARTIST_ALPHA)
            val fm = textPaint.fontMetrics
            val baseline = bottom - fm.descent
            canvas.drawText(
                    ellipsize(
                            if (isPlayingShown()) displayArtist().uppercase()
                            else context.getString(R.string.preview_playback_stopped),
                            available),
                    geometry.cx, baseline, textPaint)
            bottom = baseline + fm.ascent
        }
        if (showTrackTitle) {
            textPaint.typeface = titleTypeface(bold = false)
            textPaint.textSize = dp(geo.TITLE_SP)
            textPaint.letterSpacing = FaceGeometry.Carousel.TITLE_TRACKING_SP / geo.TITLE_SP
            textPaint.color = ambientColor(tint, geo.TITLE_ALPHA)
            canvas.drawText(
                    ellipsize(displayTitle().uppercase(), available),
                    geometry.cx, bottom - textPaint.fontMetrics.descent, textPaint)
        }
        resetTrackTextPaint()
    }

    /**
     * Ambient Chat: the thread reduced to the one outlined bubble.
     *
     * Mirrors `ChatAmbient`. The history bubbles are dropped rather than outlined, so the bubble
     * that survives is centred instead of sitting where the bottom-anchored thread left it.
     */
    private fun drawChatAod(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        val artistShown = showTrackArtist || !isPlayingShown()
        if (!aodShowTrackInfo || !(showTrackTitle || artistShown)) return
        val geo = FaceGeometry.Chat.Ambient
        val screen = geometry.radius * 2f
        val tint = resolvedAodTint()

        val padX = dp(geo.BUBBLE_HORIZONTAL_PADDING_DP)
        val padY = dp(geo.BUBBLE_VERTICAL_PADDING_DP)
        val maxBubble = minOf(
                dp(geo.BUBBLE_MAX_WIDTH_DP),
                screen * (1f - geo.SIDE_PADDING_FRACTION * 2f))
        val maxText = (maxBubble - padX * 2f).coerceAtLeast(1f)

        textPaint.style = Paint.Style.FILL
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.typeface = titleTypeface(bold = true)
        textPaint.textSize = dp(geo.TITLE_SP)
        val title = if (showTrackTitle) ellipsize(displayTitle(), maxText) else ""
        val titleFm = textPaint.fontMetrics
        val titleWidth = textPaint.measureText(title)
        val titleHeight = if (showTrackTitle) titleFm.descent - titleFm.ascent else 0f

        textPaint.typeface = artistTypeface(bold = false)
        textPaint.textSize = dp(geo.ARTIST_SP)
        val artist = if (artistShown) {
            ellipsize(
                    if (isPlayingShown()) displayArtist()
                    else context.getString(R.string.preview_playback_stopped),
                    maxText)
        } else {
            ""
        }
        val artistFm = textPaint.fontMetrics
        val artistWidth = if (artistShown) textPaint.measureText(artist) else 0f
        val artistHeight = if (artistShown) artistFm.descent - artistFm.ascent else 0f

        // The bubble wraps its content, as the Compose Box does, and stops at the max width.
        val bubbleWidth = (maxOf(titleWidth, artistWidth) + padX * 2f).coerceAtMost(maxBubble)
        val bubbleHeight = titleHeight + artistHeight + padY * 2f
        val bubble = RectF(
                geometry.cx - bubbleWidth / 2f, geometry.cy - bubbleHeight / 2f,
                geometry.cx + bubbleWidth / 2f, geometry.cy + bubbleHeight / 2f)

        configureAmbientStroke(dp, geo.BUBBLE_BORDER_DP)
        strokePaint.color = ambientColor(tint)
        val corner = dp(geo.BUBBLE_CORNER_DP)
        val tail = dp(geo.BUBBLE_TAIL_CORNER_DP)
        // One genuinely smaller sender corner, as RoundedCornerShape has it: top-start round,
        // top-end clipped. The radii run top-left, top-right, bottom-right, bottom-left.
        canvas.drawPath(Path().apply {
            addRoundRect(
                    bubble,
                    floatArrayOf(corner, corner, tail, tail, corner, corner, corner, corner),
                    Path.Direction.CW)
        }, strokePaint)

        val textLeft = bubble.left + padX
        if (showTrackTitle) {
            textPaint.typeface = titleTypeface(bold = true)
            textPaint.textSize = dp(geo.TITLE_SP)
            textPaint.color = ambientColor(tint)
            canvas.drawText(title, textLeft, bubble.top + padY - titleFm.ascent, textPaint)
        }
        if (artistShown) {
            textPaint.typeface = artistTypeface(bold = false)
            textPaint.textSize = dp(geo.ARTIST_SP)
            textPaint.color = ambientColor(tint, geo.ARTIST_ALPHA)
            canvas.drawText(
                    artist, textLeft,
                    bubble.top + padY + titleHeight - artistFm.ascent,
                    textPaint)
        }
        textPaint.textAlign = Paint.Align.CENTER
        resetTrackTextPaint()
    }

    /**
     * Ambient Split: the two-tone composition reduced to its seam and the text.
     *
     * Mirrors `SplitAmbient`. The panel is dropped rather than outlined - a filled half-screen
     * band is the most expensive thing an always-on display can draw - so the hairline it created
     * is what is left of the composition, and the text below it is start-aligned as on the face.
     */
    private fun drawSplitAod(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        val geo = FaceGeometry.Split.Ambient
        val screen = geometry.radius * 2f
        val screenTop = geometry.cy - geometry.radius
        val tint = resolvedAodTint()

        val seamY = screenTop + screen * SPLIT_SEAM_FRACTION
        val seamInset = screen * geo.SEAM_INSET_FRACTION
        fillPaint.shader = null
        fillPaint.color = ambientColor(tint, geo.SEAM_ALPHA)
        canvas.drawRect(
                geometry.cx - geometry.radius + seamInset, seamY,
                geometry.cx + geometry.radius - seamInset, seamY + dp(1f), fillPaint)

        if (!aodShowTrackInfo) return
        val screenLeft = geometry.cx - geometry.radius
        val lines = geo.lines(screen / geometry.dpScale)
        val top = screenTop + screen * geo.TEXT_TOP_FRACTION
        val artistLine = dp(geo.ARTIST_LINE_HEIGHT_SP)

        textPaint.style = Paint.Style.FILL
        textPaint.textAlign = Paint.Align.LEFT
        if (showTrackArtist || !isPlayingShown()) {
            textPaint.typeface = artistTypeface(bold = false)
            textPaint.textSize = dp(geo.ARTIST_SP)
            textPaint.color = ambientColor(tint, geo.ARTIST_ALPHA)
            canvas.drawText(
                    ellipsize(
                            if (isPlayingShown()) displayArtist()
                            else context.getString(R.string.preview_playback_stopped),
                            screen * (1f - lines.artistInset * 2f)),
                    screenLeft + screen * lines.artistInset,
                    lineBaseline(top, artistLine), textPaint)
        }
        if (showTrackTitle) {
            textPaint.typeface = titleTypeface(bold = true)
            textPaint.textSize = dp(geo.TITLE_SP)
            val room = screen * (1f - lines.titleInset * 2f)
            val share = room / textPaint.measureText(displayTitle()).coerceAtLeast(1f)
            textPaint.textSize = dp((geo.TITLE_SP * min(share, 1f)).coerceAtLeast(geo.TITLE_LEAST_SP))
            textPaint.color = ambientColor(tint)
            // The artist keeps its line on the watch only while there is one to draw.
            val titleTop = top + if (showTrackArtist || !isPlayingShown()) artistLine else 0f
            canvas.drawText(
                    ellipsize(displayTitle(), room),
                    screenLeft + screen * lines.titleInset,
                    lineBaseline(titleTop, dp(geo.TITLE_LINE_HEIGHT_SP)), textPaint)
        }
        textPaint.textAlign = Paint.Align.CENTER
        resetTrackTextPaint()
    }

    /** The baseline of a line of [height] that starts at [top], for the font set on [textPaint]. */
    private fun lineBaseline(top: Float, height: Float): Float {
        val fm = textPaint.fontMetrics
        return top + (height - (fm.descent - fm.ascent)) / 2f - fm.ascent
    }

    /**
     * Ambient Note: the same `Artist: Title` sentence, wider, with the cover dropped.
     *
     * Mirrors `NoteAmbient` down to the family: the whole sentence is set in the *title* font
     * there, the artist half differing only in weight, so this must not reach for the artist
     * typeface the awake face uses.
     */
    private fun drawNoteAod(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        if (!aodShowTrackInfo) return
        val geo = FaceGeometry.Note.Ambient
        val screen = geometry.radius * 2f
        val tint = ambientColor(resolvedAodTint())
        val available = screen * (1f - geo.SIDE_PADDING_FRACTION * 2f)

        val artistPart = when {
            !isPlayingShown() -> context.getString(R.string.preview_playback_stopped)
            showTrackArtist -> displayArtist()
            else -> ""
        }
        val titlePart = if (showTrackTitle) displayTitle() else ""
        val separator = if (artistPart.isNotEmpty() && titlePart.isNotEmpty()) ": " else ""
        val sentence = artistPart + separator + titlePart
        if (sentence.isEmpty()) return

        textPaint.style = Paint.Style.FILL
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.typeface = titleTypeface(bold = false)
        textPaint.textSize = dp(geo.TEXT_SP)
        val lineHeight = dp(geo.LINE_HEIGHT_SP)
        val lines = splitLines(sentence, available, FaceGeometry.Note.MAX_LINES).toMutableList()
        lines[lines.lastIndex] = ellipsize(lines.last(), available)
        val artistChars = artistPart.length + separator.length
        val fm = textPaint.fontMetrics
        var baseline = geometry.cy - (lines.size - 1) * lineHeight / 2f -
                (fm.ascent + fm.descent) / 2f
        var consumed = 0
        lines.forEach { line ->
            val split = (artistChars - consumed).coerceIn(0, line.length)
            drawTextRuns(
                    canvas,
                    listOf(
                            TextRun(line.take(split), tint, titleTypeface(bold = true), 0f),
                            TextRun(line.drop(split), tint, titleTypeface(bold = false), 0f))
                            .filter { it.text.isNotEmpty() },
                    geometry.cx, baseline)
            // splitLines rejoins each line's words with a single space, so every line boundary
            // swallowed exactly one character of the sentence.
            consumed += line.length + 1
            baseline += lineHeight
        }
        resetTrackTextPaint()
    }

    /**
     * Ambient Verse: the song and who plays it, and none of its words.
     *
     * Mirrors `VerseAmbient`. Like the face, it paints no black of its own, so the AOD artwork
     * controls still reach it in ambient exactly as they do awake.
     */
    private fun drawVerseAod(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        if (!aodShowTrackInfo) return
        val geo = FaceGeometry.Verse.Ambient
        val tint = resolvedAodTint()
        val inset = RoundScreenText.sideInsetFor(geo.BAND_TOP, geo.BAND_BOTTOM)
        val available = geometry.radius * 2f * (1f - 2f * inset)
        textPaint.style = Paint.Style.FILL
        textPaint.textAlign = Paint.Align.CENTER

        textPaint.typeface = titleTypeface(bold = true)
        textPaint.textSize = dp(geo.TITLE_SP)
        val titleFm = textPaint.fontMetrics
        val lineHeight = dp(geo.TITLE_LINE_HEIGHT_SP)
        val lines = if (showTrackTitle) splitLines(displayTitle(), available, geo.TITLE_MAX_LINES) else emptyList()

        val artistShown = showTrackArtist || !isPlayingShown()
        textPaint.typeface = artistTypeface(bold = false)
        textPaint.textSize = dp(geo.ARTIST_SP)
        val artistFm = textPaint.fontMetrics
        val gap = if (artistShown && lines.isNotEmpty()) dp(geo.TITLE_TO_ARTIST_GAP_DP) else 0f
        val artistHeight = if (artistShown) artistFm.descent - artistFm.ascent else 0f
        var top = geometry.cy - (lines.size * lineHeight + gap + artistHeight) / 2f

        textPaint.typeface = titleTypeface(bold = true)
        textPaint.textSize = dp(geo.TITLE_SP)
        textPaint.color = ambientColor(tint, geo.TITLE_ALPHA)
        lines.forEach { line ->
            canvas.drawText(ellipsize(line, available), geometry.cx,
                    top + (lineHeight - (titleFm.descent - titleFm.ascent)) / 2f - titleFm.ascent, textPaint)
            top += lineHeight
        }
        if (artistShown) {
            textPaint.typeface = artistTypeface(bold = false)
            textPaint.textSize = dp(geo.ARTIST_SP)
            textPaint.color = ambientColor(tint, geo.ARTIST_ALPHA)
            canvas.drawText(ellipsize(
                    if (isPlayingShown()) displayArtist() else context.getString(R.string.preview_playback_stopped),
                    available), geometry.cx, top + gap - artistFm.ascent, textPaint)
        }
        resetTrackTextPaint()
    }

    /**
     * Ambient Metadata: the identity and the first couple of rows.
     *
     * Mirrors `MetadataAmbient`: the table is not merely shortened, it is re-centred and its rows
     * lose the label column, becoming one centred "label  value" line each. Like the face, it
     * paints no backdrop, so the AOD artwork still shows behind it.
     */
    private fun drawMetadataAod(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        if (!aodShowTrackInfo) return
        val geo = FaceGeometry.Metadata.Ambient
        val screen = geometry.radius * 2f
        val tint = resolvedAodTint()
        val available = screen * (1f - geo.SIDE_PADDING_FRACTION * 2f)

        textPaint.style = Paint.Style.FILL
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.typeface = titleTypeface(bold = false)
        textPaint.textSize = dp(geo.TITLE_SP)
        // The rows below are the album, the track position and so on - hiding the title leaves
        // the table rather than emptying the screen, which is what the face does.
        val titleLines = if (showTrackTitle) {
            splitLines(displayTitle(), available, geo.TITLE_MAX_LINES)
        } else {
            emptyList()
        }
        val titleFm = textPaint.fontMetrics
        val titleLineHeight = dp(geo.TITLE_LINE_HEIGHT_SP)

        textPaint.typeface = artistTypeface(bold = false)
        textPaint.textSize = dp(geo.ROW_SP)
        val rowFm = textPaint.fontMetrics
        val rowHeight = rowFm.descent - rowFm.ascent
        // Like MetadataAmbient, omit the live position while the display is asleep.
        val rows = previewMetadataRows().filterNot { it.playbackPosition }.take(geo.ROWS)

        var y = geometry.cy - (titleLines.size * titleLineHeight + rows.size * rowHeight) / 2f
        textPaint.typeface = titleTypeface(bold = false)
        textPaint.textSize = dp(geo.TITLE_SP)
        textPaint.color = ambientColor(tint, geo.TITLE_ALPHA)
        titleLines.forEachIndexed { index, line ->
            canvas.drawText(
                    ellipsize(line, available), geometry.cx,
                    y + index * titleLineHeight +
                            (titleLineHeight - (titleFm.descent - titleFm.ascent)) / 2f -
                            titleFm.ascent,
                    textPaint)
        }
        y += titleLines.size * titleLineHeight

        textPaint.typeface = artistTypeface(bold = false)
        textPaint.textSize = dp(geo.ROW_SP)
        textPaint.color = ambientColor(tint, geo.ROW_ALPHA)
        rows.forEachIndexed { index, row ->
            canvas.drawText(
                    ellipsize("${row.label}  ${row.value}", available),
                    geometry.cx, y + index * rowHeight - rowFm.ascent, textPaint)
        }
        resetTrackTextPaint()
    }

    /** Static, non-clickable queue preview matching AmbientUpNextPill on the watch. */
    private fun drawAmbientUpNextPill(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float,
            play: AmbientGeometry.Play
    ) {
        if (!aodPillShown()) return
        val screenDp = geometry.radius * 2f / geometry.dpScale
        val pill = AmbientGeometry.pill(screenDp, play, geometry.round)
        val width = dp(pill.width)
        val height = dp(pill.height)
        val centerY = geometry.cy - geometry.radius + dp(pill.top) + height / 2f
        val bounds = RectF(
                geometry.cx - width / 2f,
                centerY - height / 2f,
                geometry.cx + width / 2f,
                centerY + height / 2f
        )
        configureAmbientStroke(dp, 1.25f)
        strokePaint.color = ambientColor(resolvedAodTint(), .42f)
        canvas.drawRoundRect(bounds, height / 2f, height / 2f, strokePaint)

        val iconX = bounds.left + dp(pill.iconStart + pill.icon / 2f)
        // The watch's AmbientUpNextPill uses the queue-music glyph, not playlist-play.
        drawIcon(
                canvas,
                R.drawable.ic_queue_music,
                iconX,
                centerY,
                dp(pill.icon),
                ambientColor(resolvedAodTint(), .68f)
        )
        val textLeft = iconX + dp(pill.icon / 2f + pill.gap)
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.typeface = fontBold
        textPaint.textSize = dp(11f)
        textPaint.color = ambientColor(resolvedAodTint(), .58f)
        canvas.drawText(context.getString(R.string.quick_panel_default_up_next),
                textLeft, centerY - dp(4f), textPaint)
        textPaint.typeface = titleTypeface(bold = false)
        textPaint.textSize = dp(13f)
        textPaint.color = ambientColor(resolvedAodTint(), .82f)
        val nextDetail = nextSongTitle() + " · " + nextSongArtist()
        canvas.drawText(
                ellipsize(nextDetail, bounds.right - dp(pill.wordsEnd) - textLeft),
                textLeft,
                centerY + dp(12f),
                textPaint
        )
        textPaint.textAlign = Paint.Align.CENTER
    }

    // --- Contextual volume and seek overlays ---

    private fun seekBackdropStyle(): String = OverlayBackdropResolver.seekContentStyle(seekStyle)

    /** Same independent backdrop resolver and album swatches used by the Wear runtime. */
    private fun drawConfiguredOverlayBackdrop(
            canvas: Canvas,
            geometry: PreviewGeometry,
            contentStyle: String,
            accent: Int = albumAccent(),
            secondary: Int = albumSecondaryAccent(),
            tertiary: Int = albumTertiaryAccent(),
            /** The surface's own background; "shared" defers to the page-wide choice. */
            surfaceStyle: String = OverlayBackdropResolver.SHARED
    ) {
        val backdrop = OverlayBackdropResolver.resolveSurface(
                surfaceStyle, overlayBackdropStyle, contentStyle)

        // Transparent means the panel owns no background pixels. Rebuild the same player
        // backdrop that the dedicated Wear panel screens keep beneath their transparent layer so
        // the miniature demonstrates what will actually show through instead of falling back to
        // the black initialization used by ordinary panel surfaces.
        if (backdrop == OverlayBackdrop.TRANSPARENT) {
            drawPlayerBackdrop(canvas, geometry) { value -> value * geometry.dpScale }
            drawBackgroundLayers(canvas, geometry)
            return
        }

        fillPaint.shader = null
        fillPaint.color = Color.BLACK
        canvas.drawRect(geometry.bounds, fillPaint)

        if (backdrop.usesAlbumBlur) {
            drawArtwork(
                    canvas,
                    displayedOverlayBlurredArt(),
                    geometry.bounds,
                    255
            )
        } else if (backdrop == OverlayBackdrop.EXPRESSIVE_NO_BLUR) {
            // The one backdrop that composes over the *sharp* cover. On the watch this comes for
            // free from the player's album-art View sitting under the overlay group; the preview
            // has no layer stack, so it draws the same bitmap here explicitly.
            drawArtwork(canvas, displayedArt(), geometry.bounds, 255)
        }

        fillPaint.shader = null
        when (backdrop) {
            // Handled above because transparency must reveal the configured player composition,
            // not merely draw a zero-alpha rectangle over this function's black fallback.
            OverlayBackdrop.TRANSPARENT -> Unit
            // Mirror the watch: album-tinted backdrops use the faces' saturation band (.30-.90)
            // so the preview shows the same overlay tint the watch renders over a face.
            OverlayBackdrop.ACRYLIC -> fillPaint.shader = LinearGradient(
                    geometry.bounds.left,
                    geometry.bounds.top,
                    geometry.bounds.right,
                    geometry.bounds.bottom,
                    ColorUtils.setAlphaComponent(
                            tonal(accent, .24f, PaletteTransforms.FACE_MIN_SAT, PaletteTransforms.FACE_MAX_SAT), 0x72),
                    ColorUtils.setAlphaComponent(Color.BLACK, 0x9A),
                    Shader.TileMode.CLAMP
            )
            OverlayBackdrop.SOLID_BLACK -> fillPaint.color = Color.BLACK
            OverlayBackdrop.SOLID_ALBUM ->
                fillPaint.color = tonal(accent, .22f, PaletteTransforms.FACE_MIN_SAT, PaletteTransforms.FACE_MAX_SAT)
            OverlayBackdrop.SOLID_SECONDARY ->
                fillPaint.color = tonal(secondary, .24f, .25f, .68f)
            OverlayBackdrop.SOLID_TERTIARY ->
                fillPaint.color = tonal(tertiary, .24f, .25f, .68f)
            // Mirrors the watch's raised alpha (was 0x2A/0x66) - the old values read as barely
            // more than the plain blurred image underneath.
            OverlayBackdrop.GLASS -> fillPaint.shader = LinearGradient(
                    0f,
                    geometry.bounds.top,
                    0f,
                    geometry.bounds.bottom,
                    0x40FFFFFF,
                    0x99000000.toInt(),
                    Shader.TileMode.CLAMP
            )
            OverlayBackdrop.GRADIENT -> fillPaint.shader = LinearGradient(
                    geometry.bounds.left,
                    geometry.bounds.top,
                    geometry.bounds.right,
                    geometry.bounds.bottom,
                    tonal(accent, .42f, .25f, .60f),
                    tonal(secondary, .18f, .25f, .60f),
                    Shader.TileMode.CLAMP
            )
            OverlayBackdrop.DUOTONE -> fillPaint.shader = LinearGradient(
                    geometry.bounds.left,
                    geometry.cy,
                    geometry.bounds.right,
                    geometry.cy,
                    tonal(accent, .30f, .25f, .60f),
                    tonal(secondary, .30f, .25f, .60f),
                    Shader.TileMode.CLAMP
            )
            OverlayBackdrop.PRISM -> fillPaint.shader = LinearGradient(
                    geometry.bounds.left,
                    geometry.bounds.top,
                    geometry.bounds.right,
                    geometry.bounds.bottom,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(
                                    tonal(tertiary, .25f, .25f, .60f), 0xE8),
                            ColorUtils.setAlphaComponent(
                                    tonal(accent, .42f, .25f, .60f), 0xD8),
                            ColorUtils.setAlphaComponent(
                                    tonal(secondary, .22f, .25f, .60f), 0xEA)
                    ),
                    floatArrayOf(0f, .48f, 1f),
                    Shader.TileMode.CLAMP
            )
            OverlayBackdrop.MESH -> fillPaint.shader = LinearGradient(
                    geometry.bounds.left,
                    geometry.bounds.top,
                    geometry.bounds.right,
                    geometry.bounds.bottom,
                    intArrayOf(
                            tonal(tertiary, .18f, .30f, .78f),
                            tonal(accent, .34f, .30f, .78f),
                            tonal(secondary, .16f, .30f, .78f)
                    ),
                    floatArrayOf(0f, .48f, 1f),
                    Shader.TileMode.CLAMP
            )
            // Black under Aurora's two ribbon glows, which are drawn as blooms below.
            OverlayBackdrop.AURORA -> fillPaint.color = Color.BLACK
            // --- Carried over from the player catalogue; same colours and stops as the watch.
            OverlayBackdrop.DUSK -> fillPaint.shader = LinearGradient(
                    0f, geometry.bounds.top, 0f, geometry.bounds.bottom,
                    intArrayOf(
                            tonal(tertiary, .17f, .25f, .60f),
                            tonal(tertiary, .17f, .25f, .60f),
                            tonal(tertiary, .17f, .25f, .60f),
                            tonal(tertiary, .17f, .25f, .60f),
                            tonal(tertiary, .09f, .25f, .60f),
                            0xFF050507.toInt()),
                    floatArrayOf(0f, .2f, .4f, .6f, .8f, 1f),
                    Shader.TileMode.CLAMP)
            OverlayBackdrop.ICE -> fillPaint.shader = LinearGradient(
                    0f, geometry.bounds.top, 0f, geometry.bounds.bottom,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(0xFF2E7C93.toInt(), 0xEE),
                            ColorUtils.setAlphaComponent(0xFF1B4A78.toInt(), 0xF2),
                            0xFF061426.toInt()),
                    floatArrayOf(0f, .5f, 1f),
                    Shader.TileMode.CLAMP)
            // Rose and Monolith are a base here; their bloom and slab are drawn after the fill.
            OverlayBackdrop.ROSE -> fillPaint.color = 0xFF1B0810.toInt()
            OverlayBackdrop.NOIR -> fillPaint.color = Color.BLACK
            OverlayBackdrop.VELVET -> fillPaint.color = 0xFF120B16.toInt()
            OverlayBackdrop.MIRAGE -> fillPaint.color = 0xFF0A0A0E.toInt()
            OverlayBackdrop.BLOOM -> fillPaint.color = 0xFF0B0B0F.toInt()
            OverlayBackdrop.CLOUD -> fillPaint.color = 0xFF0A0A0D.toInt()
            OverlayBackdrop.NOCTURNE -> fillPaint.color = 0xFF070B25.toInt()
            OverlayBackdrop.LIQUID -> fillPaint.color = 0xFF08080B.toInt()
            // Tidal paints its own base inside the shared pattern helper, so nothing here.
            OverlayBackdrop.TIDAL -> fillPaint.color = Color.TRANSPARENT
            OverlayBackdrop.VINYL -> fillPaint.color = 0xFF050506.toInt()
            OverlayBackdrop.MATERIAL -> fillPaint.color = Color.BLACK
            OverlayBackdrop.POSTER -> fillPaint.color =
                    ColorUtils.setAlphaComponent(tonal(accent, .22f, .25f, .60f), 0xF0)
            OverlayBackdrop.STUDIO -> fillPaint.shader = LinearGradient(
                    geometry.bounds.right, geometry.bounds.top,
                    geometry.bounds.left, geometry.bounds.bottom,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(tonal(accent, .40f, .25f, .60f), 0xE2),
                            ColorUtils.setAlphaComponent(tonal(secondary, .16f, .25f, .60f), 0xC8),
                            0xFF060608.toInt()),
                    floatArrayOf(0f, .5f, 1f),
                    Shader.TileMode.CLAMP)
            OverlayBackdrop.SPECTRUM -> fillPaint.shader = LinearGradient(
                    0f, geometry.bounds.top, 0f, geometry.bounds.bottom,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(tonal(accent, .34f, .25f, .60f), 0xE8),
                            ColorUtils.setAlphaComponent(tonal(tertiary, .14f, .25f, .60f), 0xF0),
                            0xFF040405.toInt()),
                    floatArrayOf(0f, .5f, 1f),
                    Shader.TileMode.CLAMP)
            // Corona, Crescent and Grid paint their own base inside the shared pattern helpers.
            OverlayBackdrop.CORONA,
            OverlayBackdrop.CRESCENT,
            OverlayBackdrop.GRID -> fillPaint.color = Color.TRANSPARENT
            OverlayBackdrop.GLASS_VEIL -> fillPaint.shader = LinearGradient(
                    0f, geometry.bounds.top, 0f, geometry.bounds.bottom,
                    intArrayOf(0x40FFFFFF, 0xC4000000.toInt()),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP)
            OverlayBackdrop.LANTERN -> fillPaint.shader = LinearGradient(
                    0f, geometry.bounds.top, 0f, geometry.bounds.bottom,
                    intArrayOf(
                            0xFF07070A.toInt(),
                            tonal(tertiary, .12f, .25f, .60f),
                            0xFF07070A.toInt()),
                    floatArrayOf(0f, .5f, 1f),
                    Shader.TileMode.CLAMP)
            OverlayBackdrop.MONOLITH -> fillPaint.color = 0xFF060608.toInt()
            OverlayBackdrop.PAPER -> fillPaint.shader = LinearGradient(
                    0f, geometry.bounds.top, 0f, geometry.bounds.bottom,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(0xFF4A4336.toInt(), 0xF4),
                            ColorUtils.setAlphaComponent(0xFF4A4336.toInt(), 0xF4),
                            ColorUtils.setAlphaComponent(0xFF241F17.toInt(), 0xF8),
                            0xFF08070A.toInt()),
                    floatArrayOf(0f, .333f, .667f, 1f),
                    Shader.TileMode.CLAMP)
            OverlayBackdrop.SPOTLIGHT -> fillPaint.shader = RadialGradient(
                    geometry.cx,
                    geometry.bounds.top + geometry.bounds.height() * .28f,
                    geometry.radius * 1.22f,
                    intArrayOf(
                            tonal(accent, .62f, .18f, .72f),
                            tonal(accent, .20f, .18f, .72f),
                            Color.BLACK
                    ),
                    floatArrayOf(0f, .48f, 1f),
                    Shader.TileMode.CLAMP
            )
            OverlayBackdrop.VIGNETTE -> fillPaint.shader = RadialGradient(
                    geometry.cx,
                    geometry.cy,
                    geometry.radius,
                    intArrayOf(
                            tonal(accent, .30f, .25f, .70f),
                            tonal(accent, .16f, .25f, .70f),
                            Color.BLACK
                    ),
                    floatArrayOf(0f, .54f, 1f),
                    Shader.TileMode.CLAMP
            )
            // Two tones divided by a line, matching the player's `split_tone`; the divider
            // itself is drawn after the fill, below.
            OverlayBackdrop.SPLIT -> fillPaint.shader = LinearGradient(
                    0f,
                    geometry.bounds.top,
                    0f,
                    geometry.bounds.bottom,
                    intArrayOf(
                            tonal(accent, .30f, .28f, .72f),
                            tonal(secondary, .20f, .28f, .72f),
                            0xFF060608.toInt()
                    ),
                    floatArrayOf(0f, .50f, 1f),
                    Shader.TileMode.CLAMP
            )
            OverlayBackdrop.BANDS -> fillPaint.shader = LinearGradient(
                    0f,
                    geometry.bounds.top,
                    0f,
                    geometry.bounds.bottom,
                    intArrayOf(
                            tonal(tertiary, .22f, .34f, .80f),
                            tonal(tertiary, .22f, .34f, .80f),
                            tonal(accent, .38f, .34f, .80f),
                            tonal(accent, .38f, .34f, .80f),
                            tonal(secondary, .16f, .34f, .80f),
                            tonal(secondary, .16f, .34f, .80f)
                    ),
                    floatArrayOf(0f, .32f, .34f, .65f, .67f, 1f),
                    Shader.TileMode.CLAMP
            )
            OverlayBackdrop.MIDNIGHT -> fillPaint.shader = LinearGradient(
                    geometry.bounds.left,
                    geometry.bounds.top,
                    geometry.bounds.right,
                    geometry.bounds.bottom,
                    intArrayOf(
                            0xFF060716.toInt(),
                            tonal(accent, .13f, .18f, .48f),
                            0xFF010106.toInt()
                    ),
                    floatArrayOf(0f, .54f, 1f),
                    Shader.TileMode.CLAMP
            )
            OverlayBackdrop.HALO -> fillPaint.shader = RadialGradient(
                    geometry.cx,
                    geometry.cy,
                    geometry.radius * 1.02f,
                    intArrayOf(
                            Color.BLACK,
                            tonal(accent, .20f, .46f, .94f),
                            tonal(secondary, .42f, .46f, .94f),
                            Color.BLACK
                    ),
                    floatArrayOf(0f, .48f, .76f, 1f),
                    Shader.TileMode.CLAMP
            )
            OverlayBackdrop.SMOKE -> fillPaint.shader = LinearGradient(
                    geometry.bounds.left,
                    geometry.bounds.bottom,
                    geometry.bounds.right,
                    geometry.bounds.top,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(Color.BLACK, 0xD8),
                            ColorUtils.setAlphaComponent(
                                    tonal(secondary, .36f, .08f, .32f), 0xA8),
                            ColorUtils.setAlphaComponent(
                                    tonal(accent, .20f, .08f, .32f), 0xD0)
                    ),
                    floatArrayOf(0f, .46f, 1f),
                    Shader.TileMode.CLAMP
            )
            OverlayBackdrop.SUNRISE -> fillPaint.shader = LinearGradient(
                    geometry.bounds.left, geometry.bounds.bottom,
                    geometry.bounds.right, geometry.bounds.top,
                    intArrayOf(
                            0xFF35102D.toInt(), 0xFFFF5E62.toInt(),
                            0xFFFFC371.toInt(), tonal(tertiary, .24f, .30f, .80f)),
                    floatArrayOf(0f, .34f, .70f, 1f), Shader.TileMode.CLAMP)
            OverlayBackdrop.DEEP_OCEAN -> fillPaint.shader = LinearGradient(
                    0f, geometry.bounds.top, 0f, geometry.bounds.bottom,
                    intArrayOf(
                            0xFF031B2D.toInt(), 0xFF075D73.toInt(),
                            tonal(tertiary, .20f, .34f, .82f), Color.BLACK),
                    floatArrayOf(0f, .38f, .72f, 1f), Shader.TileMode.CLAMP)
            // These bloom-based treatments draw their additional radial passes below, after the
            // common base rectangle has been painted.
            OverlayBackdrop.NEBULA ->
                fillPaint.color = ColorUtils.setAlphaComponent(Color.BLACK, 0x78)
            // The dark field under Ember's single corner glow; the glow itself is a bloom below.
            OverlayBackdrop.EMBER -> fillPaint.color = 0xFF120A10.toInt()
            OverlayBackdrop.TIDELINE -> fillPaint.shader = LinearGradient(
                    0f, geometry.bounds.top, 0f, geometry.bounds.bottom,
                    intArrayOf(
                            0xFF031423.toInt(),
                            ColorUtils.setAlphaComponent(0xFF07516A.toInt(), 0xEA),
                            tonal(secondary, .20f, .25f, .60f),
                            Color.BLACK),
                    floatArrayOf(0f, .35f, .70f, 1f),
                    Shader.TileMode.CLAMP)
            OverlayBackdrop.BIOLUMINESCENCE ->
                fillPaint.color = ColorUtils.setAlphaComponent(0xFF041A19.toInt(), 0xC0)
            OverlayBackdrop.IRIDESCENT -> fillPaint.shader = LinearGradient(
                    geometry.bounds.left, geometry.bounds.top,
                    geometry.bounds.right, geometry.bounds.bottom,
                    intArrayOf(
                            tonal(tertiary, .28f, .25f, .60f),
                            0xFF4A2F72.toInt(),
                            tonal(accent, .40f, .25f, .60f),
                            tonal(secondary, .24f, .25f, .60f),
                            0xFF0B101A.toInt()),
                    floatArrayOf(0f, .25f, .50f, .75f, 1f),
                    Shader.TileMode.CLAMP)
            OverlayBackdrop.GRAPHITE -> fillPaint.shader = LinearGradient(
                    geometry.bounds.left, geometry.bounds.top,
                    geometry.bounds.right, geometry.bounds.bottom,
                    intArrayOf(0xFF292D34.toInt(), 0xFF111318.toInt(), 0xFF1D2026.toInt()),
                    floatArrayOf(0f, .50f, 1f),
                    Shader.TileMode.CLAMP)
            OverlayBackdrop.CINEMA -> fillPaint.shader = LinearGradient(
                    0f, geometry.bounds.top, 0f, geometry.bounds.bottom,
                    intArrayOf(
                            Color.BLACK,
                            Color.BLACK,
                            ColorUtils.setAlphaComponent(
                                    tonal(accent, .42f, .25f, .60f), 0xE0),
                            ColorUtils.setAlphaComponent(
                                    tonal(secondary, .26f, .25f, .60f), 0xD8),
                            Color.BLACK,
                            Color.BLACK),
                    floatArrayOf(0f, .22f, .40f, .60f, .78f, 1f),
                    Shader.TileMode.CLAMP)
            OverlayBackdrop.ORBIT -> fillPaint.color = tonal(accent, .12f, .25f, .60f)
            // Quiet the whole way up, with the lift held in the lower band the way the player's
            // Horizon does - the stop at .72 is the line the name is about.
            OverlayBackdrop.HORIZON -> fillPaint.shader = LinearGradient(
                    0f, geometry.bounds.top, 0f, geometry.bounds.bottom,
                    intArrayOf(
                            OverlayBackdrop.HORIZON_BASE_COLOR,
                            OverlayBackdrop.HORIZON_BASE_COLOR,
                            tonal(accent, .34f, .25f, .60f),
                            0xFF020204.toInt()),
                    floatArrayOf(0f, .72f, .90f, 1f),
                    Shader.TileMode.CLAMP)
            OverlayBackdrop.INK_WASH ->
                fillPaint.color = ColorUtils.setAlphaComponent(Color.BLACK, 0x82)
            OverlayBackdrop.BLOSSOM -> fillPaint.shader = LinearGradient(
                    geometry.bounds.left, geometry.bounds.bottom,
                    geometry.bounds.right, geometry.bounds.top,
                    intArrayOf(
                            0xFF160B1D.toInt(),
                            0xFF542047.toInt(),
                            ColorUtils.setAlphaComponent(0xFFB84B74.toInt(), 0xD8),
                            tonal(tertiary, .30f, .25f, .60f),
                            0xFF08050B.toInt()),
                    floatArrayOf(0f, .25f, .50f, .75f, 1f),
                    Shader.TileMode.CLAMP)
            OverlayBackdrop.FJORD -> fillPaint.shader = LinearGradient(
                    geometry.bounds.left, geometry.bounds.top,
                    geometry.bounds.right, geometry.bounds.bottom,
                    intArrayOf(
                            0xFF0A2030.toInt(),
                            tonal(tertiary, .25f, .25f, .60f),
                            0xFF0A5960.toInt(),
                            Color.BLACK),
                    floatArrayOf(0f, .32f, .68f, 1f),
                    Shader.TileMode.CLAMP)
            // Mirrors the watch's LIQUID_GLASS drawable: a low-alpha lifted album tint, a white
            // sheen through the middle and a deeper tail, over the blurred cover this backdrop
            // shares with Acrylic/Glass/Prism.
            OverlayBackdrop.LIQUID_GLASS -> fillPaint.shader = LinearGradient(
                    geometry.bounds.left,
                    geometry.bounds.top,
                    geometry.bounds.right,
                    geometry.bounds.bottom,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(
                                    tonal(accent, .62f, .25f, .60f), 0x3D),
                            ColorUtils.setAlphaComponent(Color.WHITE, 0x14),
                            ColorUtils.setAlphaComponent(
                                    tonal(secondary, .30f, .25f, .60f), 0x66)
                    ),
                    floatArrayOf(0f, .48f, 1f),
                    Shader.TileMode.CLAMP
            )
            // Mirrors the watch's Expressive LayerDrawable: the album wash and the black
            // knock-back collapse into one blended colour here (they are flat fills on the watch
            // too), with the vignette drawn as its own pass below.
            OverlayBackdrop.EXPRESSIVE, OverlayBackdrop.EXPRESSIVE_NO_BLUR ->
                fillPaint.color = ColorUtils.compositeColors(
                        ColorUtils.setAlphaComponent(Color.BLACK, 0x4D),
                        ColorUtils.setAlphaComponent(
                                tonal(accent, .30f, PaletteTransforms.FACE_MIN_SAT, PaletteTransforms.FACE_MAX_SAT),
                                0x73))
            OverlayBackdrop.FOLLOW_STYLE -> fillPaint.color = Color.BLACK
            // These five draw themselves directly (base fill and pattern together, via the same
            // OverlayBackdropPatterns functions the watch's Drawable calls) rather than only
            // setting fillPaint for the shared drawRect below - a repeating dot/line/facet
            // pattern is not expressible as a single Shader the way every other backdrop here is.
            // Left fully transparent afterwards so that shared drawRect, which still runs
            // unconditionally right after this `when`, paints nothing over what was just drawn.
            OverlayBackdrop.DOT_MATRIX -> {
                OverlayBackdropPatterns.drawDotMatrix(
                        canvas, geometry.bounds, geometry.dpScale,
                        baseColor = tonal(accent, .10f, .25f, .60f),
                        dotColor = ColorUtils.setAlphaComponent(
                                tonal(tertiary, .62f, .25f, .60f), 0x38))
                fillPaint.shader = null
                fillPaint.color = Color.TRANSPARENT
            }
            OverlayBackdrop.SCANLINES -> {
                OverlayBackdropPatterns.drawScanlines(
                        canvas, geometry.bounds, geometry.dpScale,
                        baseColor = tonal(accent, .09f, .25f, .60f),
                        lineColor = tonal(secondary, .55f, .25f, .60f))
                fillPaint.shader = null
                fillPaint.color = Color.TRANSPARENT
            }
            OverlayBackdrop.RADAR -> {
                OverlayBackdropPatterns.drawRadarRings(
                        canvas, geometry.bounds, geometry.dpScale,
                        cx = geometry.cx, cy = geometry.cy, radius = geometry.radius,
                        baseColor = tonal(accent, .08f, .25f, .60f),
                        ringColor = tonal(tertiary, .58f, .25f, .60f),
                        sweepColor = tonal(accent, .50f, .25f, .60f))
                fillPaint.shader = null
                fillPaint.color = Color.TRANSPARENT
            }
            OverlayBackdrop.CONTOUR -> {
                OverlayBackdropPatterns.drawContourLines(
                        canvas, geometry.bounds, geometry.dpScale,
                        cx = geometry.cx, cy = geometry.cy, radius = geometry.radius,
                        baseColor = tonal(accent, .09f, .25f, .60f),
                        lineColor = tonal(secondary, .60f, .25f, .60f),
                        accent = accent)
                fillPaint.shader = null
                fillPaint.color = Color.TRANSPARENT
            }
            // Drawn whole by the same textures the watch's Drawable calls.
            OverlayBackdrop.HALFTONE, OverlayBackdrop.PINSTRIPE, OverlayBackdrop.HONEYCOMB,
            OverlayBackdrop.CHECKER, OverlayBackdrop.EQUALIZER, OverlayBackdrop.SUNBURST,
            OverlayBackdrop.GROOVES, OverlayBackdrop.BRICKS, OverlayBackdrop.STAINED_GLASS,
            OverlayBackdrop.RIPPLES, OverlayBackdrop.SAND, OverlayBackdrop.WAX, OverlayBackdrop.LEATHER,
            OverlayBackdrop.CONCRETE, OverlayBackdrop.PAVEMENT, OverlayBackdrop.LED_WALL, OverlayBackdrop.SPEAKER_CLOTH,
            OverlayBackdrop.PIPES -> {
                OverlayBackdropTextures.draw(backdrop, canvas, geometry.bounds, geometry.dpScale,
                        accent, secondary, tertiary, geometry.round)
                fillPaint.shader = null
                fillPaint.color = Color.TRANSPARENT
            }
            OverlayBackdrop.FACETED -> {
                OverlayBackdropPatterns.drawFacetedCrystal(
                        canvas, geometry.bounds, geometry.dpScale, accent, secondary, tertiary,
                        accent)
                fillPaint.shader = null
                fillPaint.color = Color.TRANSPARENT
            }
        }
        canvas.drawRect(geometry.bounds, fillPaint)

        // Mesh uses a second independent radial wash; the crossing gradients are what separate it
        // from the ordinary three-stop diagonal backdrop on a watch-sized preview.
        if (backdrop == OverlayBackdrop.MESH) {
            fillPaint.shader = RadialGradient(
                    geometry.bounds.right - geometry.radius * .26f,
                    geometry.bounds.top + geometry.radius * .38f,
                    geometry.radius * .92f,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(
                                    tonal(secondary, .58f, .38f, .86f), 0xB8),
                            ColorUtils.setAlphaComponent(tertiary, 0x40),
                            Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, .48f, 1f),
                    Shader.TileMode.CLAMP
            )
            canvas.drawRect(geometry.bounds, fillPaint)
            fillPaint.shader = null
        }

        if (backdrop == OverlayBackdrop.MATERIAL) {
            drawBackdropBloom(canvas, geometry, .50f, .50f, .85f,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(tonal(accent, .26f, .25f, .60f), 0xB8),
                            ColorUtils.setAlphaComponent(tonal(accent, .26f, .25f, .60f), 0x62),
                            ColorUtils.setAlphaComponent(tonal(accent, .26f, .25f, .60f), 0x1E),
                            Color.TRANSPARENT),
                    floatArrayOf(0f, .50f, .80f, 1f))
        }

        if (backdrop == OverlayBackdrop.POSTER) {
            fillPaint.shader = LinearGradient(
                    0f, geometry.bounds.top, 0f, geometry.bounds.bottom,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(Color.BLACK, 0xC4),
                            ColorUtils.setAlphaComponent(Color.BLACK, 0x1E),
                            ColorUtils.setAlphaComponent(Color.BLACK, 0x66),
                            ColorUtils.setAlphaComponent(Color.BLACK, 0xF0)),
                    floatArrayOf(0f, .333f, .667f, 1f),
                    Shader.TileMode.CLAMP)
            canvas.drawRect(geometry.bounds, fillPaint)
            fillPaint.shader = LinearGradient(
                    geometry.bounds.left, 0f, geometry.bounds.right, 0f,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(Color.BLACK, 0x92),
                            Color.TRANSPARENT,
                            ColorUtils.setAlphaComponent(Color.BLACK, 0x92)),
                    floatArrayOf(0f, .5f, 1f),
                    Shader.TileMode.CLAMP)
            canvas.drawRect(geometry.bounds, fillPaint)
            fillPaint.shader = null
        }

        if (backdrop == OverlayBackdrop.VINYL) {
            drawBackdropBloom(canvas, geometry, .64f, .38f, .69f,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(
                                    tonal(accent, .36f, .25f, .60f), 0xA6),
                            ColorUtils.setAlphaComponent(
                                    tonal(tertiary, .16f, .25f, .60f), 0x52),
                            Color.TRANSPARENT),
                    floatArrayOf(0f, .55f, 1f))
        }

        if (backdrop == OverlayBackdrop.CORONA) {
            OverlayBackdropPatterns.drawSweepRing(
                    canvas,
                    geometry.bounds,
                    0xFF08080B.toInt(),
                    intArrayOf(
                            ColorUtils.setAlphaComponent(tonal(tertiary, .34f, .25f, .60f), 0x96),
                            ColorUtils.setAlphaComponent(tonal(accent, .40f, .25f, .60f), 0x96),
                            ColorUtils.setAlphaComponent(tonal(secondary, .36f, .25f, .60f), 0x96),
                            ColorUtils.setAlphaComponent(tonal(tertiary, .34f, .25f, .60f), 0x96)),
                    radiusFraction = .44f,
                    strokeFraction = .24f,
                    useMaxDimension = true,
                    roundCap = true)
        }

        if (backdrop == OverlayBackdrop.CRESCENT) {
            OverlayBackdropPatterns.drawSweepArc(
                    canvas,
                    geometry.bounds,
                    0xFF07070A.toInt(),
                    intArrayOf(
                            Color.TRANSPARENT,
                            ColorUtils.setAlphaComponent(tonal(accent, .44f, .25f, .60f), 0xB8),
                            ColorUtils.setAlphaComponent(tonal(secondary, .30f, .25f, .60f), 0x50),
                            Color.TRANSPARENT),
                    startAngle = 138f,
                    sweepAngle = 196f,
                    inflateFraction = .04f,
                    strokeFraction = .12f)
        }

        if (backdrop == OverlayBackdrop.GRID) {
            OverlayBackdropPatterns.drawGridLines(
                    canvas,
                    geometry.bounds,
                    tonal(tertiary, .10f, .25f, .60f),
                    ColorUtils.setAlphaComponent(tonal(accent, .34f, .25f, .60f), 0x6E),
                    divisions = 6)
        }

        if (backdrop == OverlayBackdrop.GLASS_VEIL) {
            OverlayBackdropPatterns.drawSweepRing(
                    canvas,
                    geometry.bounds,
                    0,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(Color.WHITE, 0xD2),
                            ColorUtils.setAlphaComponent(tonal(accent, .48f, .25f, .60f), 0xC8),
                            ColorUtils.setAlphaComponent(Color.WHITE, 0xD2),
                            ColorUtils.setAlphaComponent(tonal(secondary, .44f, .25f, .60f), 0xC8),
                            ColorUtils.setAlphaComponent(Color.WHITE, 0xD2)),
                    radiusFraction = .485f,
                    strokeFraction = .018f)
        }

        if (backdrop == OverlayBackdrop.CLOUD) {
            listOf(
                    Triple(.22f, .34f, tonal(accent, .34f, .25f, .60f) to 0x92),
                    Triple(.74f, .30f, tonal(secondary, .32f, .25f, .60f) to 0x8C),
                    Triple(.50f, .78f, tonal(tertiary, .30f, .25f, .60f) to 0x86)
            ).forEach { (x, y, tint) ->
                drawBackdropBloom(canvas, geometry, x, y, .49f,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(tint.first, tint.second),
                                Color.TRANSPARENT),
                        floatArrayOf(0f, 1f))
            }
        }

        if (backdrop == OverlayBackdrop.NOCTURNE) {
            drawBackdropBloom(canvas, geometry, .68f, .28f, .58f,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(
                                    tonal(tertiary, .34f, .25f, .60f), 0x9E),
                            Color.TRANSPARENT),
                    floatArrayOf(0f, 1f))
            OverlayBackdropPatterns.drawNocturneStars(
                    canvas,
                    geometry.bounds,
                    ColorUtils.setAlphaComponent(Color.WHITE, 0xB4))
        }

        if (backdrop == OverlayBackdrop.LIQUID) {
            listOf(
                    Triple(.18f, .72f, Triple(tonal(accent, .44f, .25f, .60f), tonal(accent, .16f, .25f, .60f), 0xC8)),
                    Triple(.62f, .42f, Triple(tonal(secondary, .42f, .25f, .60f), tonal(secondary, .14f, .25f, .60f), 0xC0)),
                    Triple(.86f, .76f, Triple(tonal(tertiary, .40f, .25f, .60f), tonal(tertiary, .14f, .25f, .60f), 0xBA))
            ).forEach { (x, y, tint) ->
                drawBackdropBloom(canvas, geometry, x, y, .38f,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(tint.first, tint.third),
                                ColorUtils.setAlphaComponent(tint.second, 0x3A),
                                Color.TRANSPARENT),
                        floatArrayOf(0f, .48f, 1f))
            }
        }

        if (backdrop == OverlayBackdrop.TIDAL) {
            OverlayBackdropPatterns.drawTidalWaves(
                    canvas,
                    geometry.bounds,
                    0xFF08080B.toInt(),
                    intArrayOf(
                            ColorUtils.setAlphaComponent(tonal(accent, .40f, .25f, .60f), 0xC6),
                            ColorUtils.setAlphaComponent(tonal(secondary, .36f, .25f, .60f), 0xC6),
                            ColorUtils.setAlphaComponent(tonal(tertiary, .34f, .25f, .60f), 0xC6)))
        }

        if (backdrop == OverlayBackdrop.LANTERN) {
            drawBackdropBloom(canvas, geometry, .50f, .82f, .41f,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(0xFFFFC857.toInt(), 0xC8),
                            ColorUtils.setAlphaComponent(
                                    tonal(accent, .34f, .25f, .60f), 0x52),
                            Color.TRANSPARENT),
                    floatArrayOf(0f, .45f, 1f))
        }

        if (backdrop == OverlayBackdrop.NOIR) {
            drawBackdropBloom(canvas, geometry, .50f, .42f, .58f,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(Color.WHITE, 0x2E),
                            Color.TRANSPARENT,
                            ColorUtils.setAlphaComponent(Color.BLACK, 0xD2)),
                    floatArrayOf(0f, .52f, 1f))
        }

        if (backdrop == OverlayBackdrop.VELVET) {
            drawBackdropBloom(canvas, geometry, .34f, .76f, .62f,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(
                                    tonal(accent, .38f, .25f, .60f), 0xA8),
                            Color.TRANSPARENT),
                    floatArrayOf(0f, 1f))
        }

        if (backdrop == OverlayBackdrop.MIRAGE) {
            drawBackdropBloom(canvas, geometry, .08f, .38f, .58f,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(
                                    tonal(accent, .40f, .25f, .60f), 0xBE),
                            Color.TRANSPARENT),
                    floatArrayOf(0f, 1f))
            drawBackdropBloom(canvas, geometry, .92f, .62f, .58f,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(
                                    tonal(secondary, .36f, .25f, .60f), 0xB4),
                            Color.TRANSPARENT),
                    floatArrayOf(0f, 1f))
        }

        if (backdrop == OverlayBackdrop.BLOOM) {
            drawBackdropBloom(canvas, geometry, .22f, .26f, .52f,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(
                                    tonal(accent, .38f, .25f, .60f), 0xAA),
                            Color.TRANSPARENT),
                    floatArrayOf(0f, 1f))
            drawBackdropBloom(canvas, geometry, .80f, .22f, .46f,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(
                                    tonal(secondary, .34f, .25f, .60f), 0x9A),
                            Color.TRANSPARENT),
                    floatArrayOf(0f, 1f))
            drawBackdropBloom(canvas, geometry, .50f, .88f, .48f,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(
                                    tonal(tertiary, .30f, .25f, .60f), 0x8E),
                            Color.TRANSPARENT),
                    floatArrayOf(0f, 1f))
        }

        if (backdrop == OverlayBackdrop.ROSE) {
            drawBackdropBloom(canvas, geometry, .72f, .74f, .72f,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(0xFFFF8CAB.toInt(), 0xB4),
                            ColorUtils.setAlphaComponent(
                                    tonal(accent, .30f, .25f, .60f), 0x5E),
                            Color.TRANSPARENT),
                    floatArrayOf(0f, .55f, 1f))
        }

        if (backdrop == OverlayBackdrop.PAPER) {
            val inset = geometry.bounds.width() * .065f
            val stroke = (geometry.bounds.width() * .009f).coerceAtLeast(1f)
            strokePaint.shader = null
            strokePaint.style = Paint.Style.STROKE
            strokePaint.strokeWidth = stroke
            strokePaint.color = ColorUtils.setAlphaComponent(Color.WHITE, 0x70)
            GlassEdge.draw(canvas, geometry.bounds, inset, corner = 0f, geometry.round, strokePaint)
        }

        if (backdrop == OverlayBackdrop.MONOLITH) {
            val slab = geometry.bounds.left + geometry.bounds.width() * .48f
            fillPaint.shader = LinearGradient(
                    geometry.bounds.left, 0f, slab, 0f,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(
                                    tonal(accent, .42f, .25f, .60f), 0xEE),
                            ColorUtils.setAlphaComponent(
                                    tonal(secondary, .18f, .25f, .60f), 0x66),
                            Color.TRANSPARENT),
                    floatArrayOf(0f, .70f, 1f),
                    Shader.TileMode.CLAMP)
            canvas.drawRect(
                    geometry.bounds.left, geometry.bounds.top, slab, geometry.bounds.bottom,
                    fillPaint)
            fillPaint.shader = LinearGradient(
                    0f, geometry.bounds.top, 0f, geometry.bounds.bottom,
                    intArrayOf(
                            Color.TRANSPARENT, Color.TRANSPARENT, Color.TRANSPARENT,
                            ColorUtils.setAlphaComponent(Color.BLACK, 0xC2)),
                    floatArrayOf(0f, .333f, .667f, 1f),
                    Shader.TileMode.CLAMP)
            canvas.drawRect(geometry.bounds, fillPaint)
            fillPaint.shader = null
        }

        if (backdrop == OverlayBackdrop.SPLIT) {
            val thickness = (geometry.bounds.width() * .006f).coerceAtLeast(1f)
            fillPaint.shader = null
            fillPaint.color = ColorUtils.setAlphaComponent(Color.WHITE, 0x7A)
            canvas.drawRect(
                    geometry.bounds.left,
                    geometry.cy - thickness / 2f,
                    geometry.bounds.right,
                    geometry.cy + thickness / 2f,
                    fillPaint)
        }

        // Ember and Aurora share their geometry with the player faces of the same name: one warm
        // corner glow, and two ribbon glows on black. Before this they were linear washes here and
        // on the watch, so picking "Ember" for the player and for the panel gave two unrelated
        // pictures - the collision this alignment removes.
        if (backdrop == OverlayBackdrop.EMBER) {
            drawBackdropBloom(canvas, geometry, .82f, .84f, .46f,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(
                                    tonal(accent, .46f, .25f, .60f), 0xCC),
                            ColorUtils.setAlphaComponent(0xFFC44536.toInt(), 0x5C),
                            Color.TRANSPARENT),
                    floatArrayOf(0f, .50f, 1f))
        }

        if (backdrop == OverlayBackdrop.AURORA) {
            drawBackdropBloom(canvas, geometry, .18f, .14f, .78f,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(
                                    tonal(accent, .44f, .25f, .60f), 0xC4),
                            ColorUtils.setAlphaComponent(
                                    tonal(accent, .12f, .25f, .60f), 0x4C),
                            Color.TRANSPARENT),
                    floatArrayOf(0f, .42f, 1f))
            drawBackdropBloom(canvas, geometry, .88f, .72f, .72f,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(
                                    tonal(secondary, .38f, .25f, .60f), 0x9C),
                            ColorUtils.setAlphaComponent(
                                    tonal(tertiary, .18f, .25f, .60f), 0x3C),
                            Color.TRANSPARENT),
                    floatArrayOf(0f, .48f, 1f))
        }

        if (backdrop == OverlayBackdrop.NEBULA) {
            drawBackdropBloom(canvas, geometry, .16f, .24f, .70f,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(
                                    tonal(accent, .38f, .25f, .60f), 0xB0),
                            ColorUtils.setAlphaComponent(
                                    tonal(accent, .08f, .25f, .60f), 0x10),
                            Color.TRANSPARENT),
                    floatArrayOf(0f, .52f, 1f))
            drawBackdropBloom(canvas, geometry, .84f, .32f, .64f,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(
                                    tonal(secondary, .34f, .25f, .60f), 0xA0),
                            ColorUtils.setAlphaComponent(
                                    tonal(secondary, .08f, .25f, .60f), 0x10),
                            Color.TRANSPARENT),
                    floatArrayOf(0f, .52f, 1f))
            drawBackdropBloom(canvas, geometry, .50f, .94f, .58f,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(
                                    tonal(tertiary, .30f, .25f, .60f), 0x96),
                            Color.TRANSPARENT),
                    floatArrayOf(0f, 1f))
        }

        if (backdrop == OverlayBackdrop.BIOLUMINESCENCE) {
            drawBackdropBloom(canvas, geometry, .20f, .74f, .62f,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(
                                    tonal(accent, .54f, .25f, .60f), 0xC0),
                            ColorUtils.setAlphaComponent(0xFF0A6A62.toInt(), 0x70),
                            Color.TRANSPARENT),
                    floatArrayOf(0f, .52f, 1f))
            drawBackdropBloom(canvas, geometry, .82f, .24f, .54f,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(
                                    tonal(tertiary, .42f, .25f, .60f), 0xA8),
                            ColorUtils.setAlphaComponent(0xFF1AB5A2.toInt(), 0x40),
                            Color.TRANSPARENT),
                    floatArrayOf(0f, .52f, 1f))
        }

        if (backdrop == OverlayBackdrop.ORBIT) {
            drawBackdropBloom(canvas, geometry, .16f, .30f, .64f,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(
                                    tonal(secondary, .42f, .25f, .60f), 0xB8),
                            Color.TRANSPARENT),
                    floatArrayOf(0f, 1f))
            drawBackdropBloom(canvas, geometry, .84f, .72f, .62f,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(
                                    tonal(tertiary, .34f, .25f, .60f), 0xA8),
                            Color.TRANSPARENT),
                    floatArrayOf(0f, 1f))
            drawBackdropBloom(canvas, geometry, .50f, .50f, .26f,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(
                                    tonal(accent, .48f, .25f, .60f), 0x88),
                            Color.TRANSPARENT),
                    floatArrayOf(0f, 1f))
        }

        if (backdrop == OverlayBackdrop.INK_WASH) {
            fillPaint.shader = LinearGradient(
                    geometry.bounds.left,
                    geometry.bounds.top,
                    geometry.bounds.right,
                    geometry.bounds.bottom,
                    intArrayOf(
                            ColorUtils.setAlphaComponent(
                                    tonal(accent, .35f, .25f, .60f), 0xB0),
                            ColorUtils.setAlphaComponent(
                                    tonal(secondary, .18f, .25f, .60f), 0x42),
                            Color.TRANSPARENT),
                    floatArrayOf(0f, .52f, 1f),
                    Shader.TileMode.CLAMP)
            canvas.drawRect(geometry.bounds, fillPaint)
            fillPaint.shader = null
        }

        if (backdrop == OverlayBackdrop.EXPRESSIVE ||
                backdrop == OverlayBackdrop.EXPRESSIVE_NO_BLUR) {
            fillPaint.shader = RadialGradient(
                    geometry.cx,
                    geometry.cy,
                    maxOf(geometry.bounds.width(), geometry.bounds.height()) * .68f,
                    intArrayOf(
                            Color.TRANSPARENT,
                            Color.TRANSPARENT,
                            ColorUtils.setAlphaComponent(Color.BLACK, 0xE0)),
                    floatArrayOf(0f, .55f, 1f),
                    Shader.TileMode.CLAMP
            )
            canvas.drawRect(geometry.bounds, fillPaint)
            fillPaint.shader = null
        }

        if (backdrop == OverlayBackdrop.PRISM || backdrop == OverlayBackdrop.LIQUID_GLASS) {
            strokePaint.shader = null
            strokePaint.pathEffect = null
            strokePaint.style = Paint.Style.STROKE
            val liquid = backdrop == OverlayBackdrop.LIQUID_GLASS
            // Liquid glass's rim is thicker and brighter - it is the cue that sells the pane
            // as a surface with an edge, where Prism's is only a delineation.
            strokePaint.strokeWidth =
                    (geometry.dpScale * if (liquid) 1.5f else 1f).coerceAtLeast(1f)
            strokePaint.color = if (liquid) 0x8CFFFFFF.toInt() else 0x66FFFFFF
            val inset = strokePaint.strokeWidth / 2f
            if (geometry.round) {
                canvas.drawCircle(geometry.cx, geometry.cy, geometry.radius - inset, strokePaint)
            } else {
                val outline = RectF(geometry.bounds).apply { inset(inset, inset) }
                canvas.drawRoundRect(outline, geometry.dpScale * 10f,
                        geometry.dpScale * 10f, strokePaint)
            }
        }
        if (backdrop == OverlayBackdrop.GRAPHITE) {
            strokePaint.shader = null
            strokePaint.pathEffect = null
            strokePaint.style = Paint.Style.STROKE
            strokePaint.strokeWidth = geometry.dpScale.coerceAtLeast(1f)
            strokePaint.color = 0x44FFFFFF
            val inset = strokePaint.strokeWidth / 2f
            if (geometry.round) {
                canvas.drawCircle(geometry.cx, geometry.cy, geometry.radius - inset, strokePaint)
            } else {
                val outline = RectF(geometry.bounds).apply { inset(inset, inset) }
                canvas.drawRoundRect(outline, geometry.dpScale * 10f,
                        geometry.dpScale * 10f, strokePaint)
            }
        }
        fillPaint.shader = null
    }

    /** Draws one percentage-positioned radial bloom for the procedural backdrop treatments. */
    /**
     * One radial bloom of an overlay backdrop, mirroring a `GradientDrawable` with
     * `RADIAL_GRADIENT` in `OverlayBackdropDrawables`.
     *
     * [radiusFraction] is a fraction of the **screen width**, which is what the watch's
     * `gradientRadius = screenWidthPx * f` means - not of [PreviewGeometry.radius], which is half
     * that. Every caller here was passing the watch's own fraction against the half-width base, so
     * every bloom in this preview was drawn at half the size the wrist renders it: Nebula's clouds,
     * Orbit's orbits and Bioluminescence's blooms all sat in the middle of the screen here while
     * they filled it there. Converting inside this one function is what stops a call site from
     * having to remember which base it is quoting, so the numbers can stay literally the same on
     * both sides and be compared by eye.
     */
    private fun drawBackdropBloom(
            canvas: Canvas,
            geometry: PreviewGeometry,
            centerX: Float,
            centerY: Float,
            radiusFraction: Float,
            colors: IntArray,
            positions: FloatArray
    ) {
        fillPaint.shader = RadialGradient(
                geometry.bounds.left + geometry.bounds.width() * centerX,
                geometry.bounds.top + geometry.bounds.height() * centerY,
                geometry.bounds.width() * radiusFraction,
                colors,
                positions,
                Shader.TileMode.CLAMP)
        canvas.drawRect(geometry.bounds, fillPaint)
        fillPaint.shader = null
    }

    private fun drawVolumeSurface(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        // Runtime volume always keeps the album blur below its style tint; force the same
        // composition here so the phone preview is faithful.
        drawPanelGround(canvas, geometry, PreviewSurface.VOLUME)
        drawMeterOn(canvas, geometry, PreviewSurface.VOLUME, volumeMeterTracks(geometry, dp),
                volumeBaseStroke(dp), PanelSkins.of(volumeStyle).takeIf { volumeLayout != "basalt" }) {
            drawVolumeArc(canvas, geometry, dp)
        }
        val plainColor = if (volumeStyle == "terminal") TERMINAL_GREEN else Color.WHITE
        val chromeColor = WindowColors.onGround(plainColor, panelReading(PreviewSurface.VOLUME))
        // The glyphs and the percentage stand where the watch keeps them.
        val centeredMeter = face in TransportRow.faces
        val width = geometry.bounds.width() / dp(1f)
        val height = geometry.bounds.height() / dp(1f)
        val louder = VolumePanelPlaces.louder(volumeLayout, centeredMeter, width, height)
        val quieter = VolumePanelPlaces.quieter(volumeLayout, centeredMeter, width, height)
        val glyph = dp(VolumePanelPlaces.GLYPH_DP)
        drawIcon(canvas, commonR.drawable.volume_icon_up_outline,
                geometry.cx + dp(louder.x), geometry.cy + dp(louder.y), glyph, chromeColor)
        drawIcon(canvas, commonR.drawable.volume_icon_down_outline,
                geometry.cx + dp(quieter.x), geometry.cy + dp(quieter.y), glyph, chromeColor)
        val readout = VolumePanelPlaces.readout(volumeLayout, centeredMeter, width, height)
        val readoutShiftX = dp(readout.x)
        val readoutShiftY = dp(readout.y)
        if (readoutShiftY != 0f || readoutShiftX != 0f) {
            canvas.save()
            canvas.translate(readoutShiftX, readoutShiftY)
        }
        val readoutSkin = PanelSkins.of(volumeStyle)
        if (readoutSkin != null) {
            val colors = volumeSkinColors()
            resetTrackTextPaint()
            textPaint.style = Paint.Style.FILL
            textPaint.typeface = watchUiTypeface(bold = true)
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = dp(26f)
            val half = textPaint.measureText("65%") / 2f + dp(20f)
            readoutSkin.plate(SkinPen(dp(1f)).on(canvas),
                    RectF(geometry.cx - half, geometry.cy - dp(24f), geometry.cx + half, geometry.cy + dp(24f)),
                    colors)
            textPaint.color = readoutSkin.ink(colors)
            canvas.drawText("65%", geometry.cx, geometry.cy + dp(9f), textPaint)
        } else {
            val readoutStyle = if (seekStyle == "split") "plain" else seekStyle
            drawReadoutOn(canvas, PreviewSurface.VOLUME, readoutStyle) {
                drawOverlayReadout(
                        canvas,
                        "65%",
                        readoutStyle,
                        geometry,
                        dp,
                        plainColor = plainColor,
                        accent = volumeAccent()
                )
            }
        }
        if (readoutShiftY != 0f || readoutShiftX != 0f) canvas.restore()
    }

    private val songSeekMeter by lazy { SongSeekMeter() }

    private fun drawSeekSurface(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        val progressAccent = resolveTint(progressMode, progressCustom, progressDesaturated)
        drawPanelGround(canvas, geometry, PreviewSurface.SEEK)
        // A layout's seek style draws its own meter and plate, as on the watch.
        val skin = PanelSkins.of(seekStyle)
        val skinColors = seekSkinColors()
        val onEdge = seekLayout in SeekPanelPlaces.EDGE_LAYOUTS
        val metrics = edgeSeekRingMetrics(
                geometry.radius, dp, SeekPanelPlaces.edgeStroke(seekLayout))
        val ring = MeterTrack.Arc(geometry.cx, geometry.cy, metrics.radius - metrics.stroke / 2f,
                metrics.startDegrees, metrics.sweepDegrees)
        val songTrack = when (seekLayout) {
            "acoustic_rosette", "ticket_barcode" -> SongSeekMeter.track(
                    seekLayout, geometry.cx, geometry.cy, geometry.radius * 2f, dp(1f))
            else -> null
        }
        val tracks = if (onEdge) listOf(ring) else listOfNotNull(songTrack)
        drawMeterOn(canvas, geometry, PreviewSurface.SEEK, tracks,
                if (songTrack == null) metrics.stroke else dp(7f),
                skin.takeIf { seekLayout != "wave_timeline" && songTrack == null }) {
            if (songTrack == null) {
                drawSeekMeter(canvas, geometry, dp)
            } else {
                songSeekMeter.draw(canvas, songTrack, songTitle(), songArtist(), progressFraction(),
                        PanelColors(lit(skinColors.accent), lit(skinColors.secondary), lit(skinColors.tertiary)))
            }
        }
        val readoutShift = dp(SeekPanelPlaces.readoutY(seekLayout))
        if (readoutShift != 0f) {
            canvas.save()
            canvas.translate(0f, readoutShift)
        }
        if (skin != null) {
            drawSkinReadout(canvas, "1:07", skin, skinColors, geometry, dp)
        } else {
            drawReadoutOn(canvas, PreviewSurface.SEEK, seekStyle) {
                drawOverlayReadout(
                        canvas, "1:07", seekStyle, geometry, dp, total = "3:12",
                        accent = progressAccent)
            }
        }
        if (readoutShift != 0f) canvas.restore()
    }

    private fun seekSkinColors() = PanelColors(
            resolveTint(progressMode, progressCustom, progressDesaturated),
            resolveSecondaryTint(progressMode, progressCustom, progressDesaturated),
            resolveTertiaryTint(progressMode, progressCustom, progressDesaturated))

    private fun drawSeekMeter(canvas: Canvas, geometry: PreviewGeometry, dp: (Float) -> Float) {
        // Mirrors applySeekPanelLayout on the watch: the edge family keeps the bezel ring and only
        // scales its stroke, while the remaining layouts author their own meter geometry.
        val edgeRing = seekLayout in SeekPanelPlaces.EDGE_LAYOUTS
        val strokeScale = SeekPanelPlaces.edgeStroke(seekLayout)
        // A layout's seek style draws its own meter and plate, as on the watch.
        val skin = PanelSkins.of(seekStyle)
        val skinColors = seekSkinColors()
        if (skin != null && SeekSkinMeter.drawsRing(seekLayout)) {
            val metrics = edgeSeekRingMetrics(geometry.radius, dp, strokeScale)
            SeekSkinMeter.ring(SkinPen(dp(1f)).on(canvas), skin, geometry.cx, geometry.cy,
                    metrics.radius, metrics.stroke, metrics.startDegrees, metrics.sweepDegrees,
                    progressFraction(), skinColors)
        } else if (edgeRing) {
            drawEdgeSeekRing(canvas, geometry.cx, geometry.cy, geometry.radius, dp,
                    strokeScale = strokeScale,
                    style = if (seekLayout == "edge_wave") "wave" else progressStyle)
        } else if (skin != null && seekLayout != "wave_timeline") {
            canvas.save()
            canvas.translate(geometry.bounds.left, geometry.bounds.top)
            SeekSkinMeter.panel(SkinPen(dp(1f)).on(canvas), skin, seekLayout,
                    geometry.bounds.width(), geometry.bounds.height(), progressFraction(),
                    skinColors)
            canvas.restore()
        } else {
            when (seekLayout) {
                "segments" -> drawPreviewSeekTimeline(
                        canvas, geometry, dp, segmented = true)
                "timeline_top" -> drawPreviewSeekTimeline(
                        canvas, geometry, dp, segmented = false,
                        centerY = geometry.bounds.top + geometry.bounds.height() * .27f)
                "timeline_bottom" -> drawPreviewSeekTimeline(
                        canvas, geometry, dp, segmented = false,
                        centerY = geometry.bounds.top + geometry.bounds.height() * .73f)
                "segments_top" -> drawPreviewSeekTimeline(
                        canvas, geometry, dp, segmented = true,
                        centerY = geometry.bounds.top + geometry.bounds.height() * .27f)
                "segments_bottom" -> drawPreviewSeekTimeline(
                        canvas, geometry, dp, segmented = true,
                        centerY = geometry.bounds.top + geometry.bounds.height() * .73f)
                "center_stack" -> {
                    drawPreviewSeekTimeline(canvas, geometry, dp, segmented = false,
                            centerY = geometry.cy - dp(15f))
                    drawPreviewSeekTimeline(canvas, geometry, dp, segmented = true,
                            centerY = geometry.cy + dp(15f))
                }
                "vertical_left", "vertical_right" ->
                    drawPreviewVerticalSeekTimeline(canvas, geometry, dp)
                "dial" -> drawPreviewSeekDial(canvas, geometry, dp)
                "twin" -> drawPreviewTwinSeekTimeline(canvas, geometry, dp)
                "wave_timeline" -> drawPreviewSeekWave(canvas, geometry, dp)
                else -> drawPreviewSeekTimeline(canvas, geometry, dp, segmented = false)
            }
        }
    }

    /** The scrub time on a layout's own plate. */
    private fun drawSkinReadout(
            canvas: Canvas,
            content: String,
            skin: PanelSkin,
            colors: PanelColors,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        resetTrackTextPaint()
        textPaint.style = Paint.Style.FILL
        textPaint.typeface = watchUiTypeface(bold = true)
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = dp(30f)
        val pad = dp(14f)
        val half = textPaint.measureText(content) / 2f + pad
        val halfHeight = dp(27f)
        skin.plate(SkinPen(dp(1f)).on(canvas), RectF(geometry.cx - half, geometry.cy - halfHeight,
                geometry.cx + half, geometry.cy + halfHeight), colors)
        textPaint.color = skin.ink(colors)
        canvas.drawText(content, geometry.cx,
                geometry.cy - (textPaint.ascent() + textPaint.descent()) / 2f, textPaint)
    }

    private fun drawOverlayReadout(
            canvas: Canvas,
            content: String,
            style: String,
            geometry: PreviewGeometry,
            dp: (Float) -> Float,
            total: String? = null,
            plainColor: Int = Color.WHITE,
            accent: Int = albumAccent()
    ) {
        textPaint.style = Paint.Style.FILL
        textPaint.typeface = watchUiTypeface(bold = true)
        textPaint.textAlign = Paint.Align.CENTER
        // Scratch paint shared across surfaces: styles that widen the tracking have to hand it
        // back neutral, or the next readout inherits the spacing.
        resetTrackTextPaint()
        when (style) {
            "split" -> {
                textPaint.color = plainColor
                textPaint.textSize = dp(30f)
                canvas.drawText(content, geometry.cx, geometry.cy - dp(2f), textPaint)
                textPaint.typeface = watchUiTypeface(bold = false)
                textPaint.color = 0xB3FFFFFF.toInt()
                textPaint.textSize = dp(16.5f)
                canvas.drawText(total ?: "3:12", geometry.cx, geometry.cy + dp(20f), textPaint)
            }
            "giant" -> {
                textPaint.color = plainColor
                textPaint.textSize = dp(52f)
                canvas.drawText(content, geometry.cx, geometry.cy + dp(18f), textPaint)
            }
            "giant_album" -> {
                textPaint.color = liftedAccent(accent)
                textPaint.textSize = dp(52f)
                canvas.drawText(content, geometry.cx, geometry.cy + dp(18f), textPaint)
            }
            "micro" -> {
                textPaint.color = ColorUtils.setAlphaComponent(plainColor, 0xB3)
                textPaint.textSize = dp(15f)
                textPaint.letterSpacing = 0.08f
                canvas.drawText(content, geometry.cx, geometry.cy + dp(5f), textPaint)
                resetTrackTextPaint()
            }
            "shadow" -> {
                textPaint.textSize = dp(30f)
                textPaint.color = plainColor
                textPaint.setShadowLayer(dp(6f), 0f, dp(1.5f),
                        ColorUtils.setAlphaComponent(Color.BLACK, 0xCC))
                canvas.drawText(content, geometry.cx, geometry.cy + dp(10f), textPaint)
                textPaint.clearShadowLayer()
            }
            "underline" -> {
                textPaint.textSize = dp(28f)
                textPaint.color = plainColor
                val metrics = textPaint.fontMetrics
                val baseline = geometry.cy - (metrics.ascent + metrics.descent) / 2f
                canvas.drawText(content, geometry.cx, baseline, textPaint)
                val ruleWidth = textPaint.measureText(content) + dp(8f)
                val ruleTop = baseline + metrics.descent + dp(4f)
                fillPaint.shader = null
                fillPaint.color = liftedAccent(accent)
                val thickness = dp(2f)
                canvas.drawRoundRect(
                        RectF(geometry.cx - ruleWidth / 2f, ruleTop,
                                geometry.cx + ruleWidth / 2f, ruleTop + thickness),
                        thickness / 2f, thickness / 2f, fillPaint)
            }
            "compact_pill" -> {
                textPaint.textSize = dp(19f)
                val metrics = textPaint.fontMetrics
                val textWidth = textPaint.measureText(content)
                val rect = RectF(
                        geometry.cx - textWidth / 2f - dp(13f),
                        geometry.cy - dp(16f),
                        geometry.cx + textWidth / 2f + dp(13f),
                        geometry.cy + dp(16f))
                fillPaint.shader = null
                fillPaint.color = 0xA6202024.toInt()
                canvas.drawRoundRect(rect, rect.height() / 2f, rect.height() / 2f, fillPaint)
                textPaint.color = plainColor
                val baseline = geometry.cy - (metrics.ascent + metrics.descent) / 2f
                canvas.drawText(content, geometry.cx, baseline, textPaint)
            }
            "square_album" -> {
                val size = dp(76f)
                val rect = RectF(
                        geometry.cx - size / 2f, geometry.cy - size / 2f,
                        geometry.cx + size / 2f, geometry.cy + size / 2f)
                fillPaint.shader = LinearGradient(
                        rect.left, rect.top, rect.right, rect.bottom,
                        tonal(accent, .62f, .30f, .82f),
                        tonal(accent, .25f, .30f, .82f), Shader.TileMode.CLAMP)
                canvas.drawRoundRect(rect, dp(10f), dp(10f), fillPaint)
                fillPaint.shader = null
                textPaint.textSize = dp(24f)
                textPaint.color = contrastingColor(tonal(accent, .62f, .30f, .82f))
                val metrics = textPaint.fontMetrics
                canvas.drawText(content, geometry.cx,
                        geometry.cy - (metrics.ascent + metrics.descent) / 2f, textPaint)
            }
            "stacked_pill" -> {
                val rect = RectF(
                        geometry.cx - dp(51f), geometry.cy - dp(31f),
                        geometry.cx + dp(51f), geometry.cy + dp(31f))
                fillPaint.shader = null
                fillPaint.color = ColorUtils.setAlphaComponent(
                        tonal(accent, .28f, .25f, .72f), 0xE8)
                canvas.drawRoundRect(rect, rect.height() / 2f, rect.height() / 2f, fillPaint)
                textPaint.color = Color.WHITE
                textPaint.textSize = dp(24f)
                canvas.drawText(content, geometry.cx, geometry.cy - dp(1f), textPaint)
                textPaint.typeface = fontRegular
                textPaint.textSize = dp(10f)
                textPaint.color = 0xB3FFFFFF.toInt()
                canvas.drawText(total ?: "VOLUME", geometry.cx, geometry.cy + dp(16f), textPaint)
            }
            "badge" -> {
                val radius = dp(39f)
                fillPaint.shader = RadialGradient(
                        geometry.cx - radius * .28f,
                        geometry.cy - radius * .32f,
                        radius * 1.35f,
                        intArrayOf(
                                tonal(accent, .72f, .30f, .86f),
                                tonal(accent, .32f, .30f, .86f),
                                tonal(accent, .18f, .30f, .86f)),
                        floatArrayOf(0f, .58f, 1f), Shader.TileMode.CLAMP)
                canvas.drawCircle(geometry.cx, geometry.cy, radius, fillPaint)
                fillPaint.shader = null
                strokePaint.shader = null
                strokePaint.pathEffect = null
                strokePaint.style = Paint.Style.STROKE
                strokePaint.strokeWidth = dp(1.5f)
                strokePaint.color = 0x70FFFFFF
                canvas.drawCircle(geometry.cx, geometry.cy, radius - dp(1f), strokePaint)
                textPaint.textSize = dp(23f)
                textPaint.color = Color.WHITE
                val metrics = textPaint.fontMetrics
                canvas.drawText(content, geometry.cx,
                        geometry.cy - (metrics.ascent + metrics.descent) / 2f, textPaint)
            }
            "glass_bar" -> {
                val rect = RectF(
                        geometry.cx - dp(72f), geometry.cy - dp(23f),
                        geometry.cx + dp(72f), geometry.cy + dp(23f))
                fillPaint.shader = LinearGradient(
                        0f, rect.top, 0f, rect.bottom,
                        0x52FFFFFF, 0x52101014, Shader.TileMode.CLAMP)
                canvas.drawRoundRect(rect, dp(17f), dp(17f), fillPaint)
                fillPaint.shader = null
                strokePaint.shader = null
                strokePaint.style = Paint.Style.STROKE
                strokePaint.strokeWidth = dp(1f)
                strokePaint.color = 0x66FFFFFF
                canvas.drawRoundRect(rect, dp(17f), dp(17f), strokePaint)
                textPaint.textSize = dp(25f)
                textPaint.color = Color.WHITE
                val metrics = textPaint.fontMetrics
                canvas.drawText(content, geometry.cx,
                        geometry.cy - (metrics.ascent + metrics.descent) / 2f, textPaint)
            }
            "lcd" -> {
                val rect = RectF(
                        geometry.cx - dp(61f), geometry.cy - dp(27f),
                        geometry.cx + dp(61f), geometry.cy + dp(27f))
                fillPaint.shader = null
                fillPaint.color = 0xED06100A.toInt()
                canvas.drawRoundRect(rect, dp(4f), dp(4f), fillPaint)
                strokePaint.shader = null
                strokePaint.pathEffect = null
                strokePaint.style = Paint.Style.STROKE
                strokePaint.strokeWidth = dp(1.5f)
                strokePaint.color = ColorUtils.setAlphaComponent(TERMINAL_GREEN, 0xA8)
                canvas.drawRoundRect(rect, dp(4f), dp(4f), strokePaint)
                textPaint.typeface = Typeface.MONOSPACE
                textPaint.letterSpacing = .13f
                textPaint.textSize = dp(25f)
                textPaint.color = TERMINAL_GREEN
                textPaint.setShadowLayer(dp(4f), 0f, 0f,
                        ColorUtils.setAlphaComponent(TERMINAL_GREEN, 0x70))
                val metrics = textPaint.fontMetrics
                canvas.drawText(content, geometry.cx,
                        geometry.cy - (metrics.ascent + metrics.descent) / 2f, textPaint)
                textPaint.clearShadowLayer()
                resetTrackTextPaint()
            }
            "outline_square" -> {
                textPaint.textSize = dp(25f)
                val halfWidth = textPaint.measureText(content) / 2f + dp(17f)
                val metrics = textPaint.fontMetrics
                val halfHeight = (metrics.descent - metrics.ascent) / 2f + dp(8f)
                val rect = RectF(
                        geometry.cx - halfWidth, geometry.cy - halfHeight,
                        geometry.cx + halfWidth, geometry.cy + halfHeight)
                strokePaint.shader = null
                strokePaint.pathEffect = null
                strokePaint.style = Paint.Style.STROKE
                strokePaint.strokeWidth = dp(2f)
                strokePaint.color = liftedAccent(accent)
                canvas.drawRoundRect(rect, dp(6f), dp(6f), strokePaint)
                textPaint.color = strokePaint.color
                canvas.drawText(content, geometry.cx,
                        geometry.cy - (metrics.ascent + metrics.descent) / 2f, textPaint)
            }
            "ribbon" -> {
                val halfWidth = dp(73f)
                val halfHeight = dp(23f)
                val notch = dp(10f)
                val ribbon = Path().apply {
                    moveTo(geometry.cx - halfWidth, geometry.cy - halfHeight)
                    lineTo(geometry.cx + halfWidth, geometry.cy - halfHeight)
                    lineTo(geometry.cx + halfWidth - notch, geometry.cy)
                    lineTo(geometry.cx + halfWidth, geometry.cy + halfHeight)
                    lineTo(geometry.cx - halfWidth, geometry.cy + halfHeight)
                    lineTo(geometry.cx - halfWidth + notch, geometry.cy)
                    close()
                }
                fillPaint.shader = LinearGradient(
                        geometry.cx - halfWidth, geometry.cy,
                        geometry.cx + halfWidth, geometry.cy,
                        tonal(accent, .28f, .38f, .86f),
                        tonal(accent, .62f, .38f, .86f), Shader.TileMode.CLAMP)
                canvas.drawPath(ribbon, fillPaint)
                fillPaint.shader = null
                textPaint.textSize = dp(25f)
                textPaint.color = Color.WHITE
                val metrics = textPaint.fontMetrics
                canvas.drawText(content, geometry.cx,
                        geometry.cy - (metrics.ascent + metrics.descent) / 2f, textPaint)
            }
            "bubble_time" -> {
                val radius = dp(36f)
                fillPaint.shader = RadialGradient(
                        geometry.cx - radius * .25f, geometry.cy - radius * .3f,
                        radius * 1.4f,
                        intArrayOf(
                                tonal(accent, .72f, .30f, .86f),
                                tonal(accent, .42f, .30f, .86f),
                                tonal(accent, .20f, .30f, .86f)),
                        floatArrayOf(0f, .56f, 1f), Shader.TileMode.CLAMP)
                canvas.drawCircle(geometry.cx, geometry.cy, radius, fillPaint)
                fillPaint.shader = null
                strokePaint.style = Paint.Style.STROKE
                strokePaint.strokeWidth = dp(1f)
                strokePaint.color = 0x70FFFFFF
                canvas.drawCircle(geometry.cx, geometry.cy, radius, strokePaint)
                textPaint.textSize = dp(22f)
                textPaint.color = contrastingColor(tonal(accent, .48f, .30f, .86f))
                val metrics = textPaint.fontMetrics
                canvas.drawText(content, geometry.cx,
                        geometry.cy - (metrics.ascent + metrics.descent) / 2f, textPaint)
            }
            "split_tone" -> {
                val rect = RectF(geometry.cx - dp(68f), geometry.cy - dp(24f),
                        geometry.cx + dp(68f), geometry.cy + dp(24f))
                fillPaint.shader = LinearGradient(rect.left, rect.centerY(), rect.right, rect.centerY(),
                        tonal(accent, .24f, .30f, .80f),
                        tonal(albumSecondaryAccent(), .52f, .30f, .80f), Shader.TileMode.CLAMP)
                canvas.drawRoundRect(rect, dp(18f), dp(18f), fillPaint)
                fillPaint.shader = null
                textPaint.textSize = dp(25f)
                textPaint.color = Color.WHITE
                val metrics = textPaint.fontMetrics
                canvas.drawText(content, geometry.cx,
                        geometry.cy - (metrics.ascent + metrics.descent) / 2f, textPaint)
            }
            "pill", "expressive", "material", "white", "glass_white", "translucent_album",
            "glow_album", "outline", "solid_theme", "solid_album",
            "mono", "tonal_dark", "terminal", "hairline" -> {
                textPaint.textSize = dp(when (style) {
                    "hairline" -> 22f
                    "terminal" -> 24f
                    else -> 26f
                })
                if (style == "terminal") textPaint.letterSpacing = 0.12f
                val textWidth = textPaint.measureText(content)
                val padH = dp(when (style) {
                    "pill" -> 18f
                    "terminal" -> 16f
                    else -> 20f
                })
                val padV = dp(if (style == "hairline" || style == "terminal") 7f else 8f)
                val fontMetrics = textPaint.fontMetrics
                val textHeight = fontMetrics.descent - fontMetrics.ascent
                val rect = RectF(
                        geometry.cx - textWidth / 2f - padH,
                        geometry.cy - textHeight / 2f - padV,
                        geometry.cx + textWidth / 2f + padH,
                        geometry.cy + textHeight / 2f + padV
                )
                fillPaint.shader = null
                strokePaint.shader = null
                strokePaint.pathEffect = null

                var strokeColor = Color.TRANSPARENT
                var strokeW = 0f
                // Negative means "capsule" - resolved to half the row height once it is known.
                var corner = -1f

                when (style) {
                    "mono" -> {
                        fillPaint.color = MONO_SURFACE
                        textPaint.color = Color.WHITE
                    }
                    "tonal_dark" -> {
                        fillPaint.color = tonal(accent, 0.22f, 0.25f, 0.60f)
                        textPaint.color = liftedAccent(accent)
                    }
                    "terminal" -> {
                        corner = 0f
                        fillPaint.color = ColorUtils.setAlphaComponent(Color.BLACK, 0xCC)
                        textPaint.color = TERMINAL_GREEN
                        strokeColor = ColorUtils.setAlphaComponent(TERMINAL_GREEN, 0x99)
                        strokeW = dp(1f)
                    }
                    "hairline" -> {
                        fillPaint.color = Color.TRANSPARENT
                        textPaint.color = Color.WHITE
                        strokeColor = ColorUtils.setAlphaComponent(Color.WHITE, 0x66)
                        strokeW = dp(1f)
                    }
                    "expressive" -> {
                        fillPaint.color = tonal(accent, 0.82f, 0.25f, 0.60f)
                        textPaint.color = 0xFF202124.toInt()
                    }
                    "material" -> {
                        fillPaint.color = tonal(accent, 0.92f, 0.25f, 0.82f)
                        textPaint.color = 0xFF202124.toInt()
                    }
                    "white" -> {
                        fillPaint.color = Color.WHITE
                        textPaint.color = 0xFF202124.toInt()
                    }
                    "glass_white" -> {
                        fillPaint.color = Color.argb(0x1A, 0xFF, 0xFF, 0xFF)
                        textPaint.color = Color.WHITE
                    }
                    "translucent_album" -> {
                        val baseColor = accent
                        val tintColor = if (face == "expressive") {
                            PaletteTransforms.tonalSurface(baseColor, 0.74f, 0.40f, 0.92f)
                        } else {
                            baseColor
                        }
                        fillPaint.color = ColorUtils.setAlphaComponent(tintColor, 0x4D)
                        textPaint.color = Color.WHITE
                    }
                    "glow_album" -> {
                        fillPaint.color = Color.TRANSPARENT
                        val baseColor = accent
                        val tintColor = if (face == "expressive") {
                            PaletteTransforms.tonalSurface(baseColor, 0.74f, 0.40f, 0.92f)
                        } else {
                            baseColor
                        }
                        val glowColor = liftedAccent(tintColor)
                        textPaint.color = glowColor
                        strokeColor = ColorUtils.setAlphaComponent(glowColor, 0xE0)
                        strokeW = dp(2f)
                    }
                    "outline" -> {
                        fillPaint.color = Color.TRANSPARENT
                        val baseColor = accent
                        textPaint.color = baseColor
                        strokeColor = ColorUtils.setAlphaComponent(baseColor, 0xE0)
                        strokeW = dp(1.5f)
                    }
                    "solid_theme" -> {
                        val baseColor = ACCENT_NEUTRAL
                        val tintColor = if (face == "expressive") {
                            PaletteTransforms.tonalSurface(baseColor, 0.74f, 0.40f, 0.92f)
                        } else {
                            baseColor
                        }
                        fillPaint.color = tintColor
                        textPaint.color = if (ColorUtils.calculateLuminance(tintColor) > .50) Color.BLACK else Color.WHITE
                    }
                    "solid_album" -> {
                        val baseColor = accent
                        val tintColor = if (face == "expressive") {
                            PaletteTransforms.tonalSurface(baseColor, 0.74f, 0.40f, 0.92f)
                        } else {
                            baseColor
                        }
                        fillPaint.color = tintColor
                        textPaint.color = if (ColorUtils.calculateLuminance(tintColor) > .50) Color.BLACK else Color.WHITE
                    }
                    else -> { // pill
                        fillPaint.color = 0xB3161619.toInt()
                        textPaint.color = Color.WHITE
                    }
                }

                val r = if (corner >= 0f) corner else rect.height() / 2f
                if (fillPaint.color != Color.TRANSPARENT) {
                    canvas.drawRoundRect(rect, r, r, fillPaint)
                }
                if (strokeW > 0f) {
                    strokePaint.style = Paint.Style.STROKE
                    strokePaint.strokeWidth = strokeW
                    strokePaint.color = strokeColor
                    canvas.drawRoundRect(rect, r, r, strokePaint)
                }
                val baseline = geometry.cy - (fontMetrics.ascent + fontMetrics.descent) / 2f
                canvas.drawText(content, geometry.cx, baseline, textPaint)
                resetTrackTextPaint()
            }
            else -> {
                textPaint.color = plainColor
                textPaint.textSize = dp(30f)
                canvas.drawText(content, geometry.cx, geometry.cy + dp(10f), textPaint)
            }
        }
    }

    private fun volumeBaseStroke(dp: (Float) -> Float): Float =
            dp(6f) * MeterShape.thicknessScale(volumeThickness)

    /** Where the arcs of the chosen layout run. Empty for one that lies in the middle. */
    private fun volumeMeterTracks(
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ): List<MeterTrack> = when (volumeLayout) {
        "meter", "meter_top", "meter_bottom", "vertical_left", "vertical_right", "pillar",
        "basalt" -> emptyList()
        else -> volumeArcTracks(layVolumeArc(geometry, dp))
    }

    /** The square of the chosen layout's arc, whose ends it leaves in [previewVolumeArcStart] and
     *  [previewVolumeArcSweep]. */
    private fun layVolumeArc(geometry: PreviewGeometry, dp: (Float) -> Float): RectF {
        // Reserves room for the heaviest stroke the setting allows, and never less than the
        // default - the same rule CircularVolumeBar uses, so thin does not shift the arc inwards.
        val maxStroke = dp(6f) * 1.7f * MeterShape.reservedScale(volumeThickness)
        val inset = maxStroke / 2f
        val watchSize = geometry.radius * 2f / dp(1f)
        val diameter = when (volumeLayout) {
            "halo", "halo_top", "halo_bottom" -> dp(VolumePanelPlaces.haloRadius(watchSize) * 2f)
            "dial" -> min(geometry.bounds.width() - dp(76f), dp(104f))
                    .coerceAtLeast(dp(68f))
            else -> geometry.radius * 2f - inset * 2f
        }
        // Mirrors VolumeLayout.activeArcStart/activeArcSweep on the watch, negative sweeps
        // included - those are the arcs that fill counter-clockwise so "up" still means louder.
        previewVolumeArcStart = when (volumeLayout) {
            "halo" -> 135f
            "halo_top", "halo_bottom" -> 155f
            "edge_tall" -> 100f
            "edge_right" -> 50f
            "edge_top" -> 235f
            "edge_bottom" -> 125f
            "ring" -> 270f
            "dial" -> 120f
            else -> 130f
        }
        previewVolumeArcSweep = when (volumeLayout) {
            "halo" -> 270f
            "halo_top", "halo_bottom" -> 230f
            "edge_tall" -> 160f
            "edge_right" -> -100f
            "edge_top" -> 70f
            "edge_bottom" -> -70f
            "ring" -> 360f
            "dial" -> 300f
            else -> 100f
        }
        val haloOffset = when (volumeLayout) {
            "halo_top" -> -dp(VolumePanelPlaces.haloShift(watchSize))
            "halo_bottom" -> dp(VolumePanelPlaces.haloShift(watchSize))
            else -> 0f
        }
        return RectF(
                geometry.cx - diameter / 2f,
                geometry.cy + haloOffset - diameter / 2f,
                geometry.cx + diameter / 2f,
                geometry.cy + haloOffset + diameter / 2f
        )
    }

    private fun drawVolumeArc(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        if (volumeLayout in setOf("meter", "meter_top", "meter_bottom")) {
            drawPreviewVolumeMeter(canvas, geometry, dp)
            return
        }
        if (volumeLayout in setOf("vertical_left", "vertical_right", "pillar")) {
            drawPreviewVerticalVolumeMeter(canvas, geometry, dp)
            return
        }
        if (volumeLayout == "basalt") {
            drawPreviewBasaltVolume(canvas, geometry, dp)
            return
        }
        val baseStroke = volumeBaseStroke(dp)
        val bounds = layVolumeArc(geometry, dp)
        val accent = volumeAccent()
        val secondary = volumeSecondaryAccent()
        val tertiary = volumeTertiaryAccent()

        PanelSkins.of(volumeStyle)?.let { chosen ->
            volumeArcTracks(bounds).forEach {
                drawSkinMeter(canvas, chosen, it, baseStroke * 1.6f, geometry, dp)
            }
            return
        }

        when (volumeStyle) {
            "minimal" -> drawVolumeArcPass(canvas, bounds, baseStroke * 0.5f,
                    Paint.Cap.ROUND, 0x22FFFFFF, accent)
            "material" -> {
                drawVolumeArcPass(canvas, bounds, baseStroke * 1.1f,
                        Paint.Cap.BUTT, 0x33FFFFFF, accent)
                drawVolumeThumb(canvas, bounds, baseStroke, accent)
            }
            "tonal" -> drawVolumeArcPass(canvas, bounds, baseStroke * 1.7f,
                    Paint.Cap.ROUND, tonal(accent, 0.22f, 0.25f, 0.60f),
                    tonal(accent, 0.72f, 0.25f, 0.60f))
            "neon" -> drawVolumeArcPass(canvas, bounds, baseStroke * 0.8f,
                    Paint.Cap.ROUND, ColorUtils.setAlphaComponent(accent, 0x40), accent)
            "light" -> drawVolumeArcPass(canvas, bounds, baseStroke,
                    Paint.Cap.ROUND, LIGHT_TRACK, onLightTrack(accent))
            "gradient" -> drawVolumeArcPass(canvas, bounds, baseStroke * 1.2f,
                    Paint.Cap.ROUND, tonal(accent, 0.18f, 0.25f, 0.60f), 0,
                    LinearGradient(bounds.left, bounds.top, bounds.left, bounds.bottom,
                            tonal(accent, 0.62f, 0.25f, 0.60f),
                            tonal(secondary, 0.30f, 0.25f, 0.60f), Shader.TileMode.CLAMP))
            "mono" -> drawVolumeArcPass(canvas, bounds, baseStroke,
                    Paint.Cap.ROUND, 0x33FFFFFF, MONO_ACTIVE)
            "outline" -> drawVolumeArcPass(canvas, bounds, baseStroke * 1.4f,
                    Paint.Cap.BUTT, 0x55FFFFFF, accent)
            "duotone" -> drawVolumeArcPass(canvas, bounds, baseStroke,
                    Paint.Cap.ROUND, tonal(secondary, 0.30f, 0.25f, 0.60f), accent)
            "prism" -> {
                drawVolumeArcPass(
                        canvas,
                        bounds,
                        baseStroke * 1.7f,
                        Paint.Cap.ROUND,
                        0x22FFFFFF,
                        0,
                        SweepGradient(
                                bounds.centerX(), bounds.centerY(),
                                intArrayOf(tertiary, accent, secondary, tertiary, accent),
                                floatArrayOf(0f, .36f, .50f, .64f, 1f))
                )
                drawVolumeArcPass(canvas, bounds, baseStroke * .35f,
                        Paint.Cap.ROUND, Color.TRANSPARENT, 0xA6FFFFFF.toInt())
            }
            "contrast" -> drawVolumeArcPass(canvas, bounds, baseStroke * 1.3f,
                    Paint.Cap.BUTT, 0x55FFFFFF, Color.WHITE)
            "terminal" -> drawVolumeArcPass(canvas, bounds, baseStroke * 0.9f,
                    Paint.Cap.BUTT, ColorUtils.setAlphaComponent(TERMINAL_GREEN, 0x40), TERMINAL_GREEN)
            "frost" -> drawVolumeArcPass(canvas, bounds, baseStroke,
                    Paint.Cap.ROUND, 0x44FFFFFF, accent)
            "segments" -> {
                strokePaint.pathEffect = DashPathEffect(
                        floatArrayOf(baseStroke * 1.3f, baseStroke * 0.9f), 0f)
                drawVolumeArcPass(canvas, bounds, baseStroke * 1.5f,
                        Paint.Cap.BUTT, ColorUtils.setAlphaComponent(accent, 0x28), accent,
                        preservePathEffect = true)
                strokePaint.pathEffect = null
            }
            "aurora" -> {
                drawVolumeArcPass(canvas, bounds, baseStroke * 1.3f,
                        Paint.Cap.ROUND, 0x22FFFFFF, 0,
                        LinearGradient(bounds.left, bounds.top, bounds.left, bounds.bottom,
                                intArrayOf(
                                        tonal(tertiary, .60f, .25f, .85f),
                                        tonal(accent, .60f, .25f, .85f),
                                        tonal(secondary, .60f, .25f, .85f)
                                ),
                                floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP))
            }
            "ink" -> {
                drawVolumeArcPass(canvas, bounds, baseStroke * 2.1f,
                        Paint.Cap.ROUND, Color.TRANSPARENT,
                        ColorUtils.setAlphaComponent(accent, 0x3A))
                drawVolumeArcPass(canvas, bounds, baseStroke * 0.7f,
                        Paint.Cap.ROUND, 0x22FFFFFF, accent)
            }
            "groove" -> {
                drawVolumeArcPass(canvas, bounds, baseStroke * 1.8f,
                        Paint.Cap.ROUND, 0x55000000, Color.TRANSPARENT)
                drawVolumeArcPass(canvas, bounds, baseStroke * 0.6f,
                        Paint.Cap.ROUND, Color.TRANSPARENT, accent)
            }
            "beads" -> drawVolumeBeads(
                    canvas, bounds, baseStroke, accent, volumeSecondaryAccent())
            "dual" -> {
                drawVolumeArcPass(canvas, bounds, baseStroke * 1.45f,
                        Paint.Cap.ROUND, 0x24FFFFFF,
                        ColorUtils.setAlphaComponent(secondary, 0xD8))
                val inner = RectF(bounds).apply { inset(baseStroke * 1.55f, baseStroke * 1.55f) }
                drawVolumeArcPass(canvas, inner, baseStroke * .58f,
                        Paint.Cap.ROUND, 0x1FFFFFFF, accent)
            }
            "pulse" -> {
                drawVolumeArcPass(canvas, bounds, baseStroke * 2.5f,
                        Paint.Cap.ROUND, Color.TRANSPARENT,
                        ColorUtils.setAlphaComponent(accent, 0x2E))
                drawVolumeArcPass(canvas, bounds, baseStroke * .82f,
                        Paint.Cap.ROUND, 0x20FFFFFF, liftedAccent(accent))
                drawVolumeThumb(canvas, bounds, baseStroke * 1.12f, liftedAccent(accent))
            }
            "chrome" -> drawVolumeArcPass(
                    canvas, bounds, baseStroke * 1.28f, Paint.Cap.ROUND,
                    0x30FFFFFF, Color.TRANSPARENT,
                    SweepGradient(
                            bounds.centerX(), bounds.centerY(),
                            lit(0xFF62666D.toInt(), Color.WHITE, 0xFF888D96.toInt(), Color.WHITE,
                                    0xFF62666D.toInt()),
                            null))
            "spectrum" -> drawVolumeArcPass(
                    canvas, bounds, baseStroke * 1.32f, Paint.Cap.ROUND,
                    0x24FFFFFF, Color.TRANSPARENT,
                    SweepGradient(
                            bounds.centerX(), bounds.centerY(),
                            lit(0xFFFF4D6D.toInt(), 0xFFFFC857.toInt(),
                                    0xFF49D17D.toInt(), 0xFF5BC0EB.toInt(),
                                    0xFF9B5DE5.toInt(), 0xFFFF4D6D.toInt()),
                            null))
            "steps" -> {
                strokePaint.pathEffect = DashPathEffect(
                        floatArrayOf(baseStroke * 2.5f, baseStroke * .72f), 0f)
                drawVolumeArcPass(canvas, bounds, baseStroke * 1.45f,
                        Paint.Cap.BUTT, ColorUtils.setAlphaComponent(accent, 0x24), accent,
                        preservePathEffect = true)
                strokePaint.pathEffect = null
            }
            "candy" -> drawVolumeArcPass(
                    canvas, bounds, baseStroke * 1.35f, Paint.Cap.ROUND,
                    0x24FFFFFF, Color.TRANSPARENT,
                    LinearGradient(bounds.left, bounds.bottom, bounds.right, bounds.top,
                            lit(0xFFFF4F9A.toInt(), 0xFFFFC857.toInt(), 0xFF65D6FF.toInt()),
                            null, Shader.TileMode.CLAMP))
            "wave" -> volumeArcTracks(bounds).forEach { track ->
                drawPreviewVolumeWave(canvas, track, baseStroke * 0.95f, dp, 0x35FFFFFF, accent)
            }
            "ruler" -> volumeArcTracks(bounds).forEach { track ->
                VolumeFx.ruler(canvas, track, SAMPLE_VOLUME, baseStroke * 1.4f,
                        geometry.cx, geometry.cy,
                        0x40FFFFFF, accent, Color.WHITE, strokePaint, previewMeterPath)
            }
            "ghost" -> drawVolumeArcPass(canvas, bounds, baseStroke * .42f,
                    Paint.Cap.ROUND, 0x16FFFFFF, 0xD9FFFFFF.toInt())
            else -> drawVolumeArcPass(canvas, bounds, baseStroke,
                    Paint.Cap.ROUND, 0x33FFFFFF, accent)
        }

        if (volumeLayout == "dial") {
            val angle = Math.toRadians(
                    (previewVolumeArcStart + SAMPLE_VOLUME * previewVolumeArcSweep).toDouble())
            val cosAngle = cos(angle).toFloat()
            val sinAngle = sin(angle).toFloat()
            val dialRadius = bounds.width() / 2f
            val needleColor = if (volumeStyle == "chrome") Color.WHITE else accent
            strokePaint.pathEffect = null
            strokePaint.shader = null
            strokePaint.strokeCap = Paint.Cap.ROUND
            strokePaint.strokeWidth = baseStroke * .72f
            strokePaint.color = 0x66000000
            canvas.drawLine(
                    bounds.centerX() + dialRadius * .13f * cosAngle + baseStroke * .2f,
                    bounds.centerY() + dialRadius * .13f * sinAngle + baseStroke * .2f,
                    bounds.centerX() + dialRadius * .62f * cosAngle + baseStroke * .2f,
                    bounds.centerY() + dialRadius * .62f * sinAngle + baseStroke * .2f,
                    strokePaint)
            strokePaint.strokeWidth = baseStroke * .42f
            strokePaint.color = needleColor
            canvas.drawLine(
                    bounds.centerX() + dialRadius * .13f * cosAngle,
                    bounds.centerY() + dialRadius * .13f * sinAngle,
                    bounds.centerX() + dialRadius * .62f * cosAngle,
                    bounds.centerY() + dialRadius * .62f * sinAngle,
                    strokePaint)
            fillPaint.shader = null
            fillPaint.color = needleColor
            canvas.drawCircle(bounds.centerX(), bounds.centerY(), baseStroke * .62f, fillPaint)
        }


        if (volumeLayout == "double_edge" && volumeStyle != "wave" && volumeStyle != "ruler") {
            // A second counter-facing rail makes the layout legible even for reduced styles.
            val savedStart = previewVolumeArcStart
            val savedSweep = previewVolumeArcSweep
            previewVolumeArcStart = 50f
            previewVolumeArcSweep = -100f
            drawVolumeArcPass(
                    canvas, bounds, baseStroke * .72f, Paint.Cap.ROUND,
                    0x24FFFFFF, volumeSecondaryAccent())
            previewVolumeArcStart = savedStart
            previewVolumeArcSweep = savedSweep
        }
    }

    /** The arc(s) the current layout draws on, as tracks - the same ones the watch builds. */
    private fun volumeArcTracks(bounds: RectF): List<MeterTrack> {
        val tracks = mutableListOf<MeterTrack>(
                MeterTrack.Arc(bounds.centerX(), bounds.centerY(), bounds.width() / 2f,
                        previewVolumeArcStart, previewVolumeArcSweep))
        if (volumeLayout == "double_edge") {
            tracks += MeterTrack.Arc(bounds.centerX(), bounds.centerY(), bounds.width() / 2f,
                    50f, -100f)
        }
        return tracks
    }

    private fun drawPreviewVolumeWave(
            canvas: Canvas, track: MeterTrack, stroke: Float, dp: (Float) -> Float,
            trackColor: Int, fillColor: Int
    ) {
        val wave = previewWave(volumeWave, playing = true)
        WavyProgress.draw(canvas, track, SAMPLE_VOLUME, stroke, dp(1f), trackColor, fillColor,
                strokePaint, previewMeterPath,
                wave.height * MeterShape.waveAmplitude(SAMPLE_VOLUME), wave.phase)
    }

    private fun previewLineTrack(bounds: RectF, vertical: Boolean): MeterTrack = if (vertical) {
        MeterTrack.Line(bounds.centerX(), bounds.bottom, bounds.centerX(), bounds.top)
    } else {
        MeterTrack.Line(bounds.left, bounds.centerY(), bounds.right, bounds.centerY())
    }

    private fun previewMeterTrackColor(): Int = when (volumeStyle) {
        "light" -> LIGHT_TRACK
        "terminal" -> ColorUtils.setAlphaComponent(TERMINAL_GREEN, 0x40)
        "duotone" -> tonal(volumeSecondaryAccent(), .30f, .25f, .60f)
        "tonal" -> tonal(volumeAccent(), .22f, .25f, .60f)
        "ghost" -> 0x16FFFFFF
        else -> 0x35FFFFFF
    }

    private fun previewMeterFillColor(): Int = when (volumeStyle) {
        "mono" -> MONO_ACTIVE
        "contrast" -> Color.WHITE
        "terminal" -> TERMINAL_GREEN
        "tonal" -> tonal(volumeAccent(), .72f, .25f, .60f)
        "ghost" -> 0xD9FFFFFF.toInt()
        "light" -> onLightTrack(volumeAccent())
        else -> volumeAccent()
    }

    /** Mirrors the basalt layout on the watch: seven hexagonal columns below the readout. */
    private fun drawPreviewBasaltVolume(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        val width = min(
                geometry.bounds.width() * MeterShape.BASALT_WIDTH_FRACTION,
                dp(MeterShape.BASALT_WIDTH_DP))
        val bottom = geometry.cy + dp(MeterShape.BASALT_BOTTOM_OFFSET_DP)
        val top = bottom - dp(MeterShape.BASALT_HEIGHT_DP)
        val left = geometry.cx - width / 2f
        VolumeFx.basalt(canvas, left, top, left + width, bottom, SAMPLE_VOLUME,
                previewMeterTrackColor(), previewMeterFillColor(),
                MeterShape.BASALT_OUTLINE_COLOR, dp(MeterShape.BASALT_OUTLINE_DP),
                fillPaint, previewMeterPath)
    }

    private fun drawVolumeArcPass(
            canvas: Canvas,
            bounds: RectF,
            strokeWidth: Float,
            cap: Paint.Cap,
            trackColor: Int,
            fillColor: Int,
            fillShader: Shader? = null,
            preservePathEffect: Boolean = false
    ) {
        if (!preservePathEffect) strokePaint.pathEffect = null
        strokePaint.style = Paint.Style.STROKE
        strokePaint.strokeWidth = strokeWidth
        strokePaint.strokeCap = cap
        strokePaint.shader = null
        strokePaint.color = trackColor
        if (Color.alpha(trackColor) > 0) {
            canvas.drawArc(bounds, previewVolumeArcStart, previewVolumeArcSweep, false, strokePaint)
        }
        strokePaint.shader = fillShader
        // A blend is drawn as clear as the paint's own colour.
        strokePaint.color = if (fillShader != null) Color.BLACK else fillColor
        if (fillShader != null || Color.alpha(fillColor) > 0) {
            canvas.drawArc(
                    bounds, previewVolumeArcStart,
                    SAMPLE_VOLUME * previewVolumeArcSweep, false, strokePaint)
        }
        strokePaint.shader = null
        if (!preservePathEffect) strokePaint.pathEffect = null
    }

    private fun drawVolumeThumb(canvas: Canvas, bounds: RectF, baseStroke: Float, color: Int) {
        val angle = Math.toRadians(
                (previewVolumeArcStart + SAMPLE_VOLUME * previewVolumeArcSweep).toDouble())
        fillPaint.shader = null
        fillPaint.color = color
        canvas.drawCircle(
                bounds.centerX() + bounds.width() / 2f * cos(angle).toFloat(),
                bounds.centerY() + bounds.height() / 2f * sin(angle).toFloat(),
                baseStroke * 0.95f,
                fillPaint
        )
    }

    private fun drawVolumeBeads(
            canvas: Canvas,
            bounds: RectF,
            baseStroke: Float,
            playedColor: Int,
            remainingColor: Int
    ) {
        fillPaint.shader = null
        fillPaint.style = Paint.Style.FILL
        val count = when {
            kotlin.math.abs(previewVolumeArcSweep) >= 350f -> 36
            kotlin.math.abs(previewVolumeArcSweep) >= 250f -> 28
            else -> 14
        }
        val radius = bounds.width() / 2f
        repeat(count) { index ->
            val denominator = if (count > 1) count - 1 else 1
            val fraction = index.toFloat() / denominator
            val angle = Math.toRadians(
                    (previewVolumeArcStart + previewVolumeArcSweep * fraction).toDouble())
            fillPaint.color = if (fraction <= SAMPLE_VOLUME) {
                playedColor
            } else {
                ColorUtils.setAlphaComponent(remainingColor, 0x42)
            }
            canvas.drawCircle(
                    bounds.centerX() + radius * cos(angle).toFloat(),
                    bounds.centerY() + radius * sin(angle).toFloat(),
                    baseStroke * if (index % 4 == 0) .5f else .34f,
                    fillPaint)
        }
    }

    private fun drawPreviewVolumeMeter(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        val width = if (volumeLayout in setOf("meter_top", "meter_bottom")) {
            min(geometry.bounds.width() * .58f, dp(116f))
        } else {
            min(geometry.bounds.width() * .68f, dp(132f))
        }
        val height = dp(11f) * MeterShape.thicknessScale(volumeThickness)
        val cy = when (volumeLayout) {
            "meter_top" -> geometry.cy - dp(45f)
            "meter_bottom" -> geometry.cy + dp(45f)
            else -> geometry.cy + if (face in TransportRow.faces) {
                geometry.radius * 2f * MeterShape.METER_TRACK_Y
            } else dp(29f)
        }
        val bounds = RectF(
                geometry.cx - width / 2f, cy - height / 2f,
                geometry.cx + width / 2f, cy + height / 2f)
        PanelSkins.of(volumeStyle)?.let {
            drawSkinMeter(canvas, it, previewLineTrack(bounds, false), height, geometry, dp)
            return
        }
        drawPreviewLinearVolumeMeter(canvas, bounds, vertical = false, dp = dp)
    }

    private fun volumeSkinColors() =
            PanelColors(volumeAccent(), volumeSecondaryAccent(), volumeTertiaryAccent())

    /** A layout's own meter, the watch's drawing on the watch's track. */
    private fun drawSkinMeter(canvas: Canvas, skin: PanelSkin, track: MeterTrack, band: Float,
                              geometry: PreviewGeometry, dp: (Float) -> Float) {
        skin.meter(SkinPen(dp(1f)).on(canvas), track, SAMPLE_VOLUME, band, geometry.cx, geometry.cy,
                volumeSkinColors())
    }

    private fun drawPreviewVerticalVolumeMeter(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        val pillar = volumeLayout == "pillar"
        val width = (if (pillar) dp(MeterShape.PILLAR_WIDTH_DP) else dp(11f)) *
                MeterShape.thicknessScale(volumeThickness)
        val height = if (pillar) {
            min(geometry.bounds.height() * MeterShape.PILLAR_HEIGHT_FRACTION,
                    dp(MeterShape.PILLAR_HEIGHT_DP))
        } else {
            min(geometry.bounds.height() * .54f, dp(112f))
        }
        val cx = when (volumeLayout) {
            "pillar" -> geometry.cx + dp(MeterShape.PILLAR_OFFSET_X_DP)
            "vertical_left" -> geometry.bounds.left + dp(22f)
            else -> geometry.bounds.right - dp(22f)
        }
        val bounds = RectF(
                cx - width / 2f, geometry.cy - height / 2f,
                cx + width / 2f, geometry.cy + height / 2f)
        PanelSkins.of(volumeStyle)?.let {
            drawSkinMeter(canvas, it, previewLineTrack(bounds, true), min(width, height), geometry, dp)
            return
        }
        drawPreviewLinearVolumeMeter(canvas, bounds, vertical = true, dp = dp)
    }

    /** Mirrors CircularVolumeBar.drawLinearMeter so styles remain distinct when paired with any
     *  horizontal or vertical meter layout. */
    private fun drawPreviewLinearVolumeMeter(
            canvas: Canvas,
            bounds: RectF,
            vertical: Boolean,
            dp: (Float) -> Float
    ) {
        drawPreviewLinearVolumeMeterBody(canvas, bounds, vertical, dp)
    }

    private fun drawPreviewLinearVolumeMeterBody(
            canvas: Canvas,
            bounds: RectF,
            vertical: Boolean,
            dp: (Float) -> Float
    ) {
        val accent = volumeAccent()
        val secondary = volumeSecondaryAccent()
        val tertiary = volumeTertiaryAccent()
        val fillColor = when (volumeStyle) {
            "mono" -> MONO_ACTIVE
            "contrast" -> Color.WHITE
            "terminal" -> TERMINAL_GREEN
            "tonal" -> tonal(accent, .72f, .25f, .60f)
            "ghost" -> 0xD9FFFFFF.toInt()
            "light" -> onLightTrack(accent)
            else -> accent
        }
        val trackColor = when (volumeStyle) {
            "light" -> LIGHT_TRACK
            "terminal" -> ColorUtils.setAlphaComponent(TERMINAL_GREEN, 0x40)
            "duotone" -> tonal(secondary, .30f, .25f, .60f)
            "tonal" -> tonal(accent, .22f, .25f, .60f)
            "ghost" -> 0x16FFFFFF
            else -> 0x35FFFFFF
        }

        fun point(fraction: Float, edgeInset: Float = 0f): Pair<Float, Float> =
                if (vertical) {
                    bounds.centerX() to (bounds.bottom - edgeInset -
                            (bounds.height() - edgeInset * 2f) * fraction.coerceIn(0f, 1f))
                } else {
                    (bounds.left + edgeInset +
                            (bounds.width() - edgeInset * 2f) * fraction.coerceIn(0f, 1f)) to
                            bounds.centerY()
                }

        fun drawBasic(
                rail: RectF,
                railTrack: Int,
                railFill: Int,
                shader: Shader? = null
        ) {
            val radius = min(rail.width(), rail.height()) / 2f
            fillPaint.shader = null
            fillPaint.color = railTrack
            canvas.drawRoundRect(rail, radius, radius, fillPaint)
            if (SAMPLE_VOLUME <= .001f) return
            val played = if (vertical) {
                RectF(
                        rail.left,
                        rail.bottom - rail.height() * SAMPLE_VOLUME,
                        rail.right,
                        rail.bottom)
            } else {
                RectF(
                        rail.left,
                        rail.top,
                        rail.left + rail.width() * SAMPLE_VOLUME,
                        rail.bottom)
            }
            fillPaint.shader = shader
            fillPaint.color = railFill
            canvas.drawRoundRect(played, radius, radius, fillPaint)
            fillPaint.shader = null
        }

        when (volumeStyle) {
            "wave" -> {
                drawPreviewVolumeWave(canvas, previewLineTrack(bounds, vertical),
                        min(bounds.width(), bounds.height()) * MeterShape.WAVE_SHARE, dp,
                        trackColor, fillColor)
                return
            }
            "ruler" -> {
                VolumeFx.ruler(canvas, previewLineTrack(bounds, vertical), SAMPLE_VOLUME,
                        min(bounds.width(), bounds.height()) * 1.1f,
                        bounds.centerX() + if (vertical) dp(60f) else 0f,
                        bounds.centerY() + if (vertical) 0f else dp(60f),
                        trackColor, fillColor, Color.WHITE, strokePaint, previewMeterPath)
                return
            }
            "beads" -> {
                val count = 9
                val beadRadius = min(bounds.width(), bounds.height()) * .48f
                fillPaint.shader = null
                repeat(count) { index ->
                    val fraction = index.toFloat() / (count - 1)
                    val bead = point(fraction, beadRadius)
                    fillPaint.color = if (SAMPLE_VOLUME > .001f &&
                            fraction <= SAMPLE_VOLUME + .001f) {
                        fillColor
                    } else {
                        ColorUtils.setAlphaComponent(fillColor, 0x2C)
                    }
                    val scale = if (index == 0 || index == count - 1) 1f else .78f
                    canvas.drawCircle(bead.first, bead.second, beadRadius * scale, fillPaint)
                }
                return
            }
            "dual" -> {
                val first: RectF
                val second: RectF
                if (vertical) {
                    val railWidth = bounds.width() * .3f
                    first = RectF(bounds.left, bounds.top, bounds.left + railWidth, bounds.bottom)
                    second = RectF(bounds.right - railWidth, bounds.top, bounds.right, bounds.bottom)
                } else {
                    val railHeight = bounds.height() * .3f
                    first = RectF(bounds.left, bounds.top, bounds.right, bounds.top + railHeight)
                    second = RectF(bounds.left, bounds.bottom - railHeight, bounds.right, bounds.bottom)
                }
                drawBasic(first, ColorUtils.setAlphaComponent(accent, 0x28), accent)
                drawBasic(second, ColorUtils.setAlphaComponent(secondary, 0x28), secondary)
                return
            }
            "pulse" -> {
                val slim = RectF(bounds)
                if (vertical) {
                    slim.inset(bounds.width() * .31f, 0f)
                } else {
                    slim.inset(0f, bounds.height() * .31f)
                }
                drawBasic(slim, ColorUtils.setAlphaComponent(accent, 0x22), accent)
                val head = point(SAMPLE_VOLUME)
                val base = min(bounds.width(), bounds.height())
                fillPaint.shader = null
                fillPaint.color = ColorUtils.setAlphaComponent(accent, 0x20)
                canvas.drawCircle(head.first, head.second, base * 1.3f, fillPaint)
                fillPaint.color = ColorUtils.setAlphaComponent(accent, 0x60)
                canvas.drawCircle(head.first, head.second, base * .78f, fillPaint)
                fillPaint.color = accent
                canvas.drawCircle(head.first, head.second, base * .34f, fillPaint)
                return
            }
            "segments", "steps" -> {
                val count = if (volumeStyle == "steps") 9 else 10
                val gap = dp(if (volumeStyle == "steps") 2f else 3f)
                val axisLength = if (vertical) bounds.height() else bounds.width()
                val segmentLength = (axisLength - gap * (count - 1)) / count
                fillPaint.shader = null
                repeat(count) { index ->
                    val fraction = (index + 1f) / count
                    fillPaint.color = if (fraction <= SAMPLE_VOLUME + .001f) {
                        fillColor
                    } else {
                        ColorUtils.setAlphaComponent(fillColor, if (volumeStyle == "steps") 0x2C else 0x28)
                    }
                    val crossScale = if (volumeStyle == "steps") .3f + .7f * fraction else 1f
                    val segment = if (vertical) {
                        val bottom = bounds.bottom - index * (segmentLength + gap)
                        val segmentWidth = bounds.width() * crossScale
                        RectF(
                                bounds.centerX() - segmentWidth / 2f,
                                bottom - segmentLength,
                                bounds.centerX() + segmentWidth / 2f,
                                bottom)
                    } else {
                        val left = bounds.left + index * (segmentLength + gap)
                        val segmentHeight = bounds.height() * crossScale
                        RectF(
                                left,
                                bounds.centerY() - segmentHeight / 2f,
                                left + segmentLength,
                                bounds.centerY() + segmentHeight / 2f)
                    }
                    val radius = if (volumeStyle == "steps") dp(1.08f)
                    else min(segment.width(), segment.height()) / 2f
                    canvas.drawRoundRect(segment, radius, radius, fillPaint)
                }
                return
            }
        }

        val shader = when (volumeStyle) {
            "gradient", "aurora", "prism" -> if (vertical) {
                LinearGradient(
                        bounds.centerX(), bounds.bottom, bounds.centerX(), bounds.top,
                        tertiary, secondary, Shader.TileMode.CLAMP)
            } else {
                LinearGradient(
                        bounds.left, bounds.centerY(), bounds.right, bounds.centerY(),
                        tertiary, secondary, Shader.TileMode.CLAMP)
            }
            "chrome" -> {
                val colors = intArrayOf(
                        0xFF555A60.toInt(), 0xFFF8FAFC.toInt(), 0xFF81868D.toInt(),
                        Color.WHITE, 0xFF4D5258.toInt())
                val stops = floatArrayOf(0f, .2f, .48f, .72f, 1f)
                if (vertical) {
                    LinearGradient(
                            bounds.left, bounds.centerY(), bounds.right, bounds.centerY(),
                            colors, stops, Shader.TileMode.CLAMP)
                } else {
                    LinearGradient(
                            bounds.centerX(), bounds.top, bounds.centerX(), bounds.bottom,
                            colors, stops, Shader.TileMode.CLAMP)
                }
            }
            "spectrum" -> {
                val colors = intArrayOf(
                        0xFFFF3B30.toInt(), 0xFFFFCC00.toInt(), 0xFF34C759.toInt(),
                        0xFF32ADE6.toInt(), 0xFF5856D6.toInt(), 0xFFAF52DE.toInt())
                if (vertical) {
                    LinearGradient(
                            bounds.centerX(), bounds.bottom, bounds.centerX(), bounds.top,
                            colors, null, Shader.TileMode.CLAMP)
                } else {
                    LinearGradient(
                            bounds.left, bounds.centerY(), bounds.right, bounds.centerY(),
                            colors, null, Shader.TileMode.CLAMP)
                }
            }
            "candy" -> {
                val colors = intArrayOf(
                        0xFFFF4F9A.toInt(), 0xFFFFC857.toInt(), 0xFF65D6FF.toInt())
                if (vertical) {
                    LinearGradient(bounds.centerX(), bounds.bottom, bounds.centerX(), bounds.top,
                            colors, null, Shader.TileMode.CLAMP)
                } else {
                    LinearGradient(bounds.left, bounds.centerY(), bounds.right, bounds.centerY(),
                            colors, null, Shader.TileMode.CLAMP)
                }
            }
            else -> null
        }
        drawBasic(bounds, trackColor, fillColor, shader)

        if (volumeStyle == "chrome" && SAMPLE_VOLUME > .001f) {
            val head = point(SAMPLE_VOLUME)
            strokePaint.shader = null
            strokePaint.pathEffect = null
            strokePaint.strokeCap = Paint.Cap.ROUND
            strokePaint.strokeWidth = min(bounds.width(), bounds.height()) * .16f
            strokePaint.color = 0xB3FFFFFF.toInt()
            if (vertical) {
                val x = bounds.centerX() - bounds.width() * .18f
                canvas.drawLine(x, bounds.bottom, x, head.second, strokePaint)
            } else {
                val y = bounds.centerY() - bounds.height() * .18f
                canvas.drawLine(bounds.left, y, head.first, y, strokePaint)
            }
        }

        if (volumeStyle in setOf("material", "glass", "tonal")) {
            val head = point(SAMPLE_VOLUME)
            fillPaint.shader = null
            fillPaint.color = Color.WHITE
            canvas.drawCircle(
                    head.first,
                    head.second,
                    min(bounds.width(), bounds.height()) * .36f,
                    fillPaint)
        }
    }

    /** Mirrors the watch's wave timeline: the played part swings and travels, as the ring's does. */
    private fun drawPreviewSeekWave(canvas: Canvas, geometry: PreviewGeometry, dp: (Float) -> Float) {
        val stroke = dp(WavyProgress.BAR_DP)
        val width = min(geometry.bounds.width() * .68f, dp(132f)) - stroke
        val cy = geometry.cy + dp(25f)
        val wave = previewProgressWave()
        WavyProgress.draw(
                canvas,
                MeterTrack.Line(geometry.cx - width / 2f, cy, geometry.cx + width / 2f, cy),
                SAMPLE_PROGRESS, stroke, dp(1f), 0x38FFFFFF,
                resolveTint(progressMode, progressCustom, progressDesaturated),
                strokePaint, previewMeterPath, wave.height, wave.phase)
    }

    private fun drawPreviewSeekTimeline(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float,
            segmented: Boolean,
            centerY: Float = geometry.cy + dp(25f)
    ) {
        val width = min(geometry.bounds.width() * .68f, dp(132f))
        val height = dp(if (segmented) 9f else 7f)
        val cy = centerY
        val bounds = RectF(
                geometry.cx - width / 2f, cy - height / 2f,
                geometry.cx + width / 2f, cy + height / 2f)
        val accent = resolveTint(progressMode, progressCustom, progressDesaturated)
        if (segmented) {
            val count = 12
            val gap = dp(3f)
            val segmentWidth = (bounds.width() - gap * (count - 1)) / count
            repeat(count) { index ->
                val left = bounds.left + index * (segmentWidth + gap)
                fillPaint.color = if ((index + 1f) / count <= SAMPLE_PROGRESS) {
                    accent
                } else {
                    0x32FFFFFF
                }
                canvas.drawRoundRect(left, bounds.top, left + segmentWidth, bounds.bottom,
                        segmentWidth / 2f, segmentWidth / 2f, fillPaint)
            }
        } else {
            fillPaint.color = 0x38FFFFFF
            canvas.drawRoundRect(bounds, height / 2f, height / 2f, fillPaint)
            val fill = RectF(bounds.left, bounds.top,
                    bounds.left + bounds.width() * SAMPLE_PROGRESS, bounds.bottom)
            fillPaint.color = accent
            canvas.drawRoundRect(fill, height / 2f, height / 2f, fillPaint)
            fillPaint.color = Color.WHITE
            canvas.drawCircle(fill.right, cy, dp(4.5f), fillPaint)
            strokePaint.style = Paint.Style.STROKE
            strokePaint.strokeWidth = dp(1f)
            strokePaint.color = ColorUtils.setAlphaComponent(accent, 0xD8)
            canvas.drawCircle(fill.right, cy, dp(6f), strokePaint)
        }
    }

    private fun drawPreviewVerticalSeekTimeline(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        val width = dp(7f)
        val height = min(geometry.bounds.height() * .55f, dp(118f))
        val cx = if (seekLayout == "vertical_left") {
            geometry.bounds.left + geometry.bounds.width() * .22f
        } else {
            geometry.bounds.left + geometry.bounds.width() * .78f
        }
        val bounds = RectF(
                cx - width / 2f, geometry.cy - height / 2f,
                cx + width / 2f, geometry.cy + height / 2f)
        val accent = resolveTint(progressMode, progressCustom, progressDesaturated)
        fillPaint.shader = null
        fillPaint.color = 0x38FFFFFF
        canvas.drawRoundRect(bounds, width / 2f, width / 2f, fillPaint)
        val played = RectF(
                bounds.left,
                bounds.bottom - bounds.height() * SAMPLE_PROGRESS,
                bounds.right,
                bounds.bottom)
        fillPaint.color = accent
        canvas.drawRoundRect(played, width / 2f, width / 2f, fillPaint)
        fillPaint.color = Color.WHITE
        canvas.drawCircle(cx, played.top, dp(4.5f), fillPaint)
    }

    private fun drawPreviewSeekDial(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        val accent = resolveTint(progressMode, progressCustom, progressDesaturated)
        val stroke = dp(7f)
        val radius = min(geometry.bounds.width(), geometry.bounds.height()) * .20f
        val centerY = geometry.cy + dp(22f)
        val bounds = RectF(
                geometry.cx - radius, centerY - radius,
                geometry.cx + radius, centerY + radius)
        strokePaint.shader = null
        strokePaint.pathEffect = null
        strokePaint.style = Paint.Style.STROKE
        strokePaint.strokeCap = Paint.Cap.ROUND
        strokePaint.strokeWidth = stroke
        strokePaint.color = 0x35FFFFFF
        canvas.drawArc(bounds, 135f, 270f, false, strokePaint)
        strokePaint.color = accent
        canvas.drawArc(bounds, 135f, 270f * SAMPLE_PROGRESS, false, strokePaint)
        val head = Math.toRadians((135f + 270f * SAMPLE_PROGRESS).toDouble())
        fillPaint.shader = null
        fillPaint.color = Color.WHITE
        canvas.drawCircle(
                geometry.cx + radius * cos(head).toFloat(),
                centerY + radius * sin(head).toFloat(),
                dp(4.5f), fillPaint)
    }

    private fun drawPreviewTwinSeekTimeline(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        val width = min(geometry.bounds.width() * .68f, dp(132f))
        val height = dp(7f)
        val accent = resolveTint(progressMode, progressCustom, progressDesaturated)
        val secondary = resolveSecondaryTint(progressMode, progressCustom, progressDesaturated)
        val left = geometry.cx - width / 2f
        val right = geometry.cx + width / 2f
        listOf(
                geometry.bounds.top + geometry.bounds.height() * .32f,
                geometry.bounds.top + geometry.bounds.height() * .68f
        ).forEachIndexed { index, cy ->
            val bounds = RectF(left, cy - height / 2f, right, cy + height / 2f)
            fillPaint.shader = null
            fillPaint.color = 0x2BFFFFFF
            canvas.drawRoundRect(bounds, height / 2f, height / 2f, fillPaint)
            val fraction = if (index == 0) SAMPLE_PROGRESS else 1f - SAMPLE_PROGRESS
            val fill = if (index == 0) {
                RectF(left, bounds.top, left + width * fraction, bounds.bottom)
            } else {
                RectF(right - width * fraction, bounds.top, right, bounds.bottom)
            }
            fillPaint.color = if (index == 0) accent else secondary
            canvas.drawRoundRect(fill, height / 2f, height / 2f, fillPaint)
        }
    }

    // --- Contextual quick-panel and queue previews ---

    private data class PreviewSkin(
            val fill: Int = Color.TRANSPARENT,
            val onColor: Int = Color.WHITE,
            val cornerDp: Float = 20f,
            val bottomLeftCornerDp: Float? = null,
            val strokeColor: Int = Color.TRANSPARENT,
            val strokeDp: Float = 0f,
            val gradientTop: Int? = null,
            val gradientMiddle: Int? = null,
            val gradientBottom: Int? = null,
            /** A layout's own panel look, which then draws the whole surface. */
            val skin: PanelSkin? = null,
            val skinColors: PanelColors? = null,
            val skinRound: Boolean = false,
            val skinOn: Boolean = false
    )

    /**
     * The round buttons the panel's button row shows, as (icon, fallback glyph, active): the
     * playing app's own two sample actions in session mode, otherwise the three assignable slots
     * with hidden ones left out.
     */
    private fun quickPanelPreviewButtons(): List<Triple<PreviewActionIcon?, Int, Boolean>> {
        val defaultIcons = intArrayOf(
                commonR.drawable.action_like,
                commonR.drawable.action_shuffle,
                commonR.drawable.action_repeat
        )
        return if (quickPanelSource == "session") {
            // Two buttons deliberately exercise the same collapse/re-centering used by Spotify.
            listOf(
                    Triple<PreviewActionIcon?, Int, Boolean>(
                            null, commonR.drawable.action_replay_10, false),
                    Triple(null, commonR.drawable.action_forward_10, false)
            )
        } else {
            val buttons = ArrayList<Triple<PreviewActionIcon?, Int, Boolean>>(3)
            for (index in QuickPanelButtons.ALL_SLOTS.indices) {
                val slot = QuickPanelButtons.ALL_SLOTS[index]
                val action = quickPanelIcons[slot]
                val key = action?.actionKey.orEmpty()
                if (!key.endsWith(".NullAction")) {
                    buttons.add(Triple(
                            action,
                            defaultIcons[index],
                            key.endsWith(".ShuffleAction") || (action == null && index == 1)
                    ))
                }
            }
            buttons
        }
    }

    private fun drawQuickPanelSurface(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        val accent = quickPanelAccent()
        drawPanelGround(canvas, geometry, PreviewSurface.QUICK_PANEL)
        // A composed panel is drawn block by block; without one, everything below is the original.
        QuickPanelStack.parse(quickPanelBlocksRaw)?.let { blocks ->
            drawQuickPanelBlocks(canvas, geometry, dp, blocks)
            return
        }
        // The title and artist sit on the backdrop itself, not on a capsule, so they flip black or
        // white with it - MainActivity's panelMetadataTint on the watch.
        val metadataColor = Legibility.ink(quickPanelBackdropTone())

        // Dense spatial layouts stand alone and Hero/Column/Split keep one metadata line,
        // MainActivity.applyQuickPanelLayout on the watch.
        val metadataVisible = quickPanelLayout !in setOf(
                "grid", "orbit", "diamond", "triangle", "stair")
        val showTrackTitle = showTrackTitle && metadataVisible
        val renderArtist = showTrackArtist && metadataVisible &&
                quickPanelLayout !in setOf("hero", "column", "split")
        val previewButtons = quickPanelPreviewButtons()
        val stack = if (face in TransportRow.faces && quickPanelLayout == "stacked") {
            QuickPanelGeometry.transportStack(geometry.bounds.width() / dp(1f), previewButtons.size,
                    showTrackTitle, renderArtist, QueueRowLayout.contentHeightDp(listRowSize) + 24f,
                    quickPanelRowCornerDp(quickPanelStyle), deviceRound != false)
        } else null
        val metadataLines = (if (showTrackTitle) 1 else 0) + (if (renderArtist) 1 else 0)
        val controlsShift = if (quickPanelLayout == "stacked") {
            dp(when (metadataLines) {
                0 -> -20f
                1 -> -8f
                else -> 0f
            })
        } else {
            0f
        }
        // Matches the awake Expressive/Material metadata keyline instead of crowding the
        // upper bezel. Baseline sits around 24% of the common 192dp viewport.
        val titleY = stack?.let { geometry.bounds.top + dp(it.top + QuickPanelGeometry.STACK_TITLE_DP - 3f) }
                ?: if (renderArtist) geometry.cy - dp(49f) else geometry.cy - dp(40f)
        val artistY = stack?.let {
            val titleLine = if (showTrackTitle) QuickPanelGeometry.STACK_TITLE_DP + QuickPanelGeometry.STACK_TITLE_GAP_DP else 0f
            geometry.bounds.top + dp(it.top + titleLine + QuickPanelGeometry.STACK_ARTIST_DP - 3f)
        } ?: if (showTrackTitle) geometry.cy - dp(31f) else geometry.cy - dp(40f)
        val titleWidth = if (stack == null) geometry.radius * 1.55f else geometry.bounds.width() * .60f
        val artistWidth = if (stack == null) geometry.radius * 1.55f else geometry.bounds.width() * .70f

        textPaint.style = Paint.Style.FILL
        textPaint.textAlign = Paint.Align.CENTER
        if (showTrackTitle) {
            textPaint.typeface = watchUiTypeface(bold = true)
            textPaint.textSize = dp(18f)
            textPaint.color = metadataColor
            canvas.drawText(
                    ellipsize(displayTitle(), titleWidth),
                    geometry.cx,
                    titleY,
                    textPaint
            )
        }
        if (renderArtist) {
            textPaint.typeface = watchUiTypeface(bold = true)
            textPaint.textSize = dp(13f)
            textPaint.color = ColorUtils.setAlphaComponent(metadataColor, 0xB3)
            canvas.drawText(
                    ellipsize(displayArtist(), artistWidth),
                    geometry.cx,
                    artistY,
                    textPaint
            )
        }

        val buttonWidth = dp(stack?.buttonWidth ?: 54f)
        val buttonHeight = dp(if (stack == null) 50f else QuickPanelGeometry.STACK_BUTTON_DP)
        val gap = dp(stack?.buttonGap ?: 6f)
        val centerY = stack?.let { geometry.bounds.top + dp(it.buttonsTop) + buttonHeight / 2f }
                ?: geometry.cy + dp(12f) + controlsShift
        // Slot geometry per layout, mirroring QuickActionsRowLayout.Arrangement and
        // applyHeroSlotEmphasis on the watch. "rows" draws no round slots at all - it renders the
        // same actions as labelled full-width rows further below.
        if (quickPanelLayout == "rows") {
            drawPreviewQuickPanelRows(canvas, geometry, dp, previewButtons, centerY, accent)
        } else {
            for ((index, button) in previewButtons.withIndex()) {
                val (action, fallbackIcon, active) = button
                val slotRect = previewQuickSlotRect(
                        index, previewButtons.size, geometry, centerY,
                        buttonWidth, buttonHeight, gap, dp)
                val skin = quickSkin(quickPanelStyle, active, row = false, accent = accent)
                drawSkin(canvas, slotRect, skin, dp)
                if (!active) drawReducedSlotMark(canvas, slotRect, dp, accent)
                val iconSize = when {
                    quickPanelLayout == "hero" && index == 0 -> dp(26f)
                    quickPanelLayout == "carousel" && index == previewButtons.size / 2 -> dp(25f)
                    quickPanelLayout == "split" && index == 0 -> dp(25f)
                    else -> dp(20f)
                }
                drawActionIcon(canvas, action, fallbackIcon,
                        slotRect.centerX(), slotRect.centerY(), iconSize, skin.onColor,
                        ground = iconGroundOf(skin))
            }
        }

        // The wide row is always Up Next: it is not assignable, and an entry an older build left
        // for it is ignored on the watch, so the miniature must not read one either.
        run {
            val rowWidth = stack?.let { dp(it.nextWidth) } ?: geometry.bounds.width() * .88f
            val rowHeight = dp(stack?.nextHeight ?: 54f)
            val rowY = stack?.let { geometry.bounds.top + dp(it.nextTop) + rowHeight / 2f } ?: when (quickPanelLayout) {
                "column", "split" -> geometry.bounds.bottom - dp(22f)
                else -> geometry.cy + dp(70f) + controlsShift
            }
            val rowRect = RectF(
                    geometry.cx - rowWidth / 2f,
                    rowY - rowHeight / 2f,
                    geometry.cx + rowWidth / 2f,
                    rowY + rowHeight / 2f
            )
            drawQuickPanelUpNextRow(canvas, rowRect, dp, accent)
        }
        textPaint.textAlign = Paint.Align.CENTER
    }

    // --- A panel composed of blocks ---------------------------------------------------------------
    //
    // Mirrors MainActivity.applyQuickPanelLayout and QuickPanelBlockViews on the watch: the same
    // order, nominal heights and surfaces. The column starts 17% down, as the watch's does, and is
    // clipped by the round screen; whatever falls below the bottom is not drawn, which is also what
    // the wrist shows before the panel is scrolled.

    private fun drawQuickPanelBlocks(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float,
            blocks: List<QuickPanelBlock>
    ) {
        val accent = quickPanelAccent()
        val left = geometry.bounds.left + dp(8f)
        val right = geometry.bounds.right - dp(8f)
        val gap = dp(6f)
        var y = geometry.bounds.top + geometry.bounds.height() * 0.17f
        for (block in QuickPanelStack.visibleFor(blocks, isPlayingShown())) {
            if (y >= geometry.bounds.bottom) break
            y = when (block.type) {
                QuickPanelBlockType.HEADER -> drawPanelBlockHeader(canvas, geometry, dp, y)
                QuickPanelBlockType.BUTTONS -> drawPanelBlockButtons(canvas, geometry, dp, y, accent)
                QuickPanelBlockType.UP_NEXT -> {
                    val rect = RectF(left, y + gap, right, y + gap + dp(54f))
                    drawQuickPanelUpNextRow(canvas, rect, dp, accent)
                    rect.bottom
                }
                // The blocks made of several controls each sit on one pill, which adds its own
                // gap above itself (QuickPanelGeometry) - the same sum the watch lays out.
                QuickPanelBlockType.VOLUME ->
                    drawPanelBlockVolume(canvas, dp, y, left, right, accent)
                QuickPanelBlockType.SEEK ->
                    drawPanelBlockSeek(canvas, dp, y, left, right, block, accent)
                QuickPanelBlockType.TOOLS ->
                    drawPanelBlockTools(canvas, dp, y, left, right, block, accent)
                QuickPanelBlockType.FAVORITES ->
                    drawPanelBlockFavorites(canvas, geometry, dp, y, left, right, block, accent)
                QuickPanelBlockType.LYRIC ->
                    drawPanelBlockLyric(canvas, dp, y, left, right, accent)
                // A sample, as the song is: the name of a real device stays on this phone's screens.
                QuickPanelBlockType.OUTPUT ->
                    drawPanelBlockPill(canvas, dp, y, left, right, accent,
                            R.drawable.ic_headphones, R.string.audio_output_wired)
                QuickPanelBlockType.ACTIONS ->
                    if (block.actionsMode == ActionsMode.BUTTON) {
                        drawPanelBlockPill(canvas, dp, y, left, right, accent,
                                commonR.drawable.action_open_menu, R.string.quick_block_all_actions)
                    } else {
                        drawPanelRows(
                                canvas, geometry, dp, y, left, right,
                                menuEntries.let {
                                    if (block.maxEntries > 0) it.take(block.maxEntries) else it
                                },
                                accent)
                    }
            }
        }
        textPaint.textAlign = Paint.Align.CENTER
    }

    private fun drawPanelBlockHeader(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float,
            top: Float
    ): Float {
        // The same rules as the watch: dense layouts drop the metadata, and the one-line layouts
        // drop the artist.
        val metadataVisible = quickPanelLayout !in setOf(
                "grid", "orbit", "diamond", "triangle", "stair")
        val showTitle = showTrackTitle && metadataVisible
        val showArtist = showTrackArtist && metadataVisible &&
                quickPanelLayout !in setOf("hero", "column", "split")
        val color = Legibility.ink(quickPanelBackdropTone())
        textPaint.style = Paint.Style.FILL
        textPaint.textAlign = Paint.Align.CENTER
        var y = top
        if (showTitle) {
            textPaint.typeface = watchUiTypeface(bold = true)
            textPaint.textSize = dp(18f)
            textPaint.color = color
            canvas.drawText(
                    ellipsize(displayTitle(), geometry.radius * 1.55f),
                    geometry.cx, y + dp(17f), textPaint)
            y += dp(23f)
        }
        if (showArtist) {
            textPaint.typeface = watchUiTypeface(bold = true)
            textPaint.textSize = dp(13f)
            textPaint.color = ColorUtils.setAlphaComponent(color, 0xB3)
            canvas.drawText(
                    ellipsize(displayArtist(), geometry.radius * 1.55f),
                    geometry.cx, y + dp(11f), textPaint)
            y += dp(19f)
        }
        return y + if (showTitle || showArtist) dp(8f) else 0f
    }

    private fun drawPanelBlockButtons(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float,
            top: Float,
            accent: Int
    ): Float {
        val buttons = quickPanelPreviewButtons()
        if (buttons.isEmpty()) return top
        if (quickPanelLayout == "rows") {
            val rowHeight = dp(44f)
            val spacing = dp(6f)
            val total = buttons.size * rowHeight + (buttons.size - 1) * spacing
            drawPreviewQuickPanelRows(canvas, geometry, dp, buttons, top + total / 2f, accent)
            return top + total + dp(6f)
        }
        val buttonWidth = dp(54f)
        val buttonHeight = dp(50f)
        val centerY = top + buttonHeight / 2f
        for ((index, button) in buttons.withIndex()) {
            val (action, fallbackIcon, active) = button
            val slotRect = previewQuickSlotRect(
                    index, buttons.size, geometry, centerY,
                    buttonWidth, buttonHeight, dp(6f), dp)
            val skin = quickSkin(quickPanelStyle, active, row = false, accent = accent)
            drawSkin(canvas, slotRect, skin, dp)
            if (!active) drawReducedSlotMark(canvas, slotRect, dp, accent)
            drawActionIcon(canvas, action, fallbackIcon,
                    slotRect.centerX(), slotRect.centerY(), dp(20f), skin.onColor,
                    ground = iconGroundOf(skin))
        }
        return top + buttonHeight + dp(8f)
    }

    /**
     * The surface every block made of several controls sits on: the panel's row surface, the one
     * Up Next and the action rows are drawn on. Its ink ([PreviewSkin.onColor]) is what everything
     * on the block is drawn in, so the block reads the same whatever is playing behind it.
     */
    private fun panelPillSkin(accent: Int): PreviewSkin =
            quickSkin(quickPanelStyle, active = false, row = true, accent = accent)

    private fun drawPanelBlockVolume(
            canvas: Canvas,
            dp: (Float) -> Float,
            top: Float,
            left: Float,
            right: Float,
            accent: Int
    ): Float {
        val skin = panelPillSkin(accent)
        val pillTop = top + dp(QuickPanelGeometry.GAP_DP)
        val pill = RectF(left, pillTop, right, pillTop + dp(QuickPanelGeometry.VOLUME_HEIGHT_DP))
        drawSkin(canvas, pill, skin, dp)

        val inset = dp(QuickPanelGeometry.VOLUME_PADDING_H_DP)
        val stepper = dp(QuickPanelGeometry.STEPPER_DP)
        val glyph = dp(QuickPanelGeometry.STEPPER_GLYPH_DP)
        drawActionIcon(canvas, null, commonR.drawable.action_volume_down,
                pill.left + inset + stepper / 2f, pill.centerY(), glyph, skin.onColor)
        drawActionIcon(canvas, null, commonR.drawable.action_volume_up,
                pill.right - inset - stepper / 2f, pill.centerY(), glyph, skin.onColor)

        // Just the bar between the two buttons - the percentage is not drawn, so the bar has the
        // whole stretch to itself, as on the watch.
        val barHeight = dp(QuickPanelGeometry.VOLUME_BAR_DP)
        drawPanelLevelBar(
                canvas,
                RectF(pill.left + inset + stepper + dp(6f), pill.centerY() - barHeight / 2f,
                        pill.right - inset - stepper - dp(6f), pill.centerY() + barHeight / 2f),
                0.65f, skin.onColor)
        return pill.bottom
    }

    /** Mirrors QuickPanelBlockViews.bindLyric: the line being sung over the next one, on one pill. */
    private fun drawPanelBlockLyric(
            canvas: Canvas,
            dp: (Float) -> Float,
            top: Float,
            left: Float,
            right: Float,
            accent: Int
    ): Float {
        val skin = panelPillSkin(accent)
        val pillTop = top + dp(QuickPanelGeometry.GAP_DP)
        val pill = RectF(left, pillTop, right, pillTop + dp(QuickPanelGeometry.LYRIC_HEIGHT_DP))
        drawSkin(canvas, pill, skin, dp)
        textPaint.style = Paint.Style.FILL
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.typeface = watchUiTypeface(bold = true)
        textPaint.textSize = dp(12f)
        textPaint.color = skin.onColor
        val room = pill.width() - dp(QuickPanelGeometry.LYRIC_PADDING_H_DP) * 2f
        canvas.drawText(ellipsize(context.getString(R.string.preview_sample_lyric_current), room),
                pill.centerX(), pill.centerY() - dp(2f), textPaint)
        textPaint.typeface = watchUiTypeface(bold = false)
        textPaint.textSize = dp(10f)
        textPaint.color = ColorUtils.setAlphaComponent(skin.onColor, 0x99)
        canvas.drawText(ellipsize(context.getString(R.string.preview_sample_lyric_next), room),
                pill.centerX(), pill.centerY() + dp(14f), textPaint)
        return pill.bottom
    }

    private fun drawPanelBlockSeek(
            canvas: Canvas,
            dp: (Float) -> Float,
            top: Float,
            left: Float,
            right: Float,
            block: QuickPanelBlock,
            accent: Int
    ): Float {
        val skin = panelPillSkin(accent)
        val readout = if (block.seekShowsBar) {
            QuickPanelGeometry.SEEK_READOUT_DP
        } else {
            QuickPanelGeometry.SEEK_PADDING_TOP_DP
        }
        val pillTop = top + dp(QuickPanelGeometry.GAP_DP)
        val pill = RectF(
                left, pillTop, right,
                pillTop + dp(readout + QuickPanelGeometry.SEEK_CHIP_DP +
                        QuickPanelGeometry.SEEK_PADDING_BOTTOM_DP))
        drawSkin(canvas, pill, skin, dp)

        val sidePadding = dp(QuickPanelGeometry.PILL_PADDING_H_DP)
        if (block.seekShowsBar) {
            // 1:23 ━━━━━━━ 3:33 - a time at each end of the bar, as on the watch.
            val position = if (liveDurationMs > 0) livePositionMs else 103_000L
            val duration = if (liveDurationMs > 0) liveDurationMs else 237_000L
            val elapsedText = previewTime(position)
            val durationText = previewTime(duration)
            val inset = dp(QuickPanelGeometry.SEEK_READOUT_INSET_DP)
            val rowCenterY = pill.top + dp(QuickPanelGeometry.SEEK_READOUT_TOP_DP) +
                    dp(QuickPanelGeometry.SEEK_READOUT_ROW_DP) / 2f

            textPaint.typeface = watchUiTypeface(bold = true)
            textPaint.textSize = dp(11f)
            textPaint.color = skin.onColor
            val baseline = rowCenterY + dp(4f)
            val elapsedLeft = pill.left + sidePadding + inset
            val durationRight = pill.right - sidePadding - inset
            textPaint.textAlign = Paint.Align.LEFT
            canvas.drawText(elapsedText, elapsedLeft, baseline, textPaint)
            textPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(durationText, durationRight, baseline, textPaint)
            textPaint.textAlign = Paint.Align.CENTER

            val gap = dp(QuickPanelGeometry.SEEK_BAR_MARGIN_DP)
            val barHeight = dp(QuickPanelGeometry.SEEK_BAR_DP)
            val bar = RectF(
                    elapsedLeft + textPaint.measureText(elapsedText) + gap,
                    rowCenterY - barHeight / 2f,
                    durationRight - textPaint.measureText(durationText) - gap,
                    rowCenterY + barHeight / 2f)
            drawPanelLevelBar(canvas, bar, position.toFloat() / duration, skin.onColor)
        }

        val steps = block.seekSteps
        val offsets = steps.reversed().map { -it } + steps
        val chipWidth = (pill.width() - sidePadding * 2) / QuickPanelGeometry.SEEK_CHIPS_ACROSS
        val rowCenterY = pill.top + dp(readout) + dp(QuickPanelGeometry.SEEK_CHIP_DP) / 2f
        var x = pill.centerX() - chipWidth * offsets.size / 2f
        offsets.forEach { seconds ->
            drawActionIcon(canvas, null,
                    SeekGlyphs.forOffset(seconds) ?: commonR.drawable.action_fast_forward,
                    x + chipWidth / 2f, rowCenterY, dp(QuickPanelGeometry.SEEK_GLYPH_DP),
                    skin.onColor)
            x += chipWidth
        }
        return pill.bottom
    }

    private fun drawPanelBlockTools(
            canvas: Canvas,
            dp: (Float) -> Float,
            top: Float,
            left: Float,
            right: Float,
            block: QuickPanelBlock,
            accent: Int
    ): Float {
        val skin = panelPillSkin(accent)
        val tools = block.tools
        val lines = tools.chunked(QuickPanelGeometry.TOOLS_PER_ROW)
        val pillTop = top + dp(QuickPanelGeometry.GAP_DP)
        val pill = RectF(
                left, pillTop, right,
                pillTop + dp(QuickPanelGeometry.TOOLS_PADDING_V_DP * 2 +
                        lines.size * QuickPanelGeometry.TOOL_CHIP_DP))
        drawSkin(canvas, pill, skin, dp)

        // Fixed share per chip, so a short last line keeps the size of the others and sits in the
        // middle instead of stretching across the pill.
        val chipWidth = (pill.width() - dp(QuickPanelGeometry.PILL_PADDING_H_DP) * 2) /
                QuickPanelGeometry.toolColumns(tools.size)
        var rowTop = pill.top + dp(QuickPanelGeometry.TOOLS_PADDING_V_DP)
        textPaint.textAlign = Paint.Align.CENTER
        lines.forEach { line ->
            var x = pill.centerX() - chipWidth * line.size / 2f
            line.forEach { tool ->
                // A 20dp glyph, 2dp of space and a 10sp label, centred in the chip's 52dp.
                drawActionIcon(canvas, null, toolIcon(tool),
                        x + chipWidth / 2f, rowTop + dp(21f),
                        dp(QuickPanelGeometry.TOOL_GLYPH_DP), skin.onColor)
                textPaint.typeface = watchUiTypeface(bold = true)
                textPaint.textSize = dp(10f)
                textPaint.color = skin.onColor
                canvas.drawText(
                        ellipsize(toolLabel(tool), chipWidth - dp(4f)),
                        x + chipWidth / 2f, rowTop + dp(43f), textPaint)
                x += chipWidth
            }
            rowTop += dp(QuickPanelGeometry.TOOL_CHIP_DP)
        }
        return pill.bottom
    }

    private fun drawPanelBlockFavorites(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float,
            top: Float,
            left: Float,
            right: Float,
            block: QuickPanelBlock,
            accent: Int
    ): Float {
        val entries = menuEntries.filter { it.inQuickPanel }
                .let { if (block.maxEntries > 0) it.take(block.maxEntries) else it }
        // Nothing starred draws nothing, as on the watch; the editor is where that is explained.
        if (entries.isEmpty()) return top
        if (block.favoritesMode == FavoritesMode.ROWS) {
            return drawPanelRows(canvas, geometry, dp, top, left, right, entries, accent)
        }
        val skin = panelPillSkin(accent)
        val pillTop = top + dp(QuickPanelGeometry.GAP_DP)
        val pill = RectF(
                left, pillTop, right,
                pillTop + dp(QuickPanelGeometry.favoritesGridBlockDp(entries.size) -
                        QuickPanelGeometry.GAP_DP))
        drawSkin(canvas, pill, skin, dp)

        val columns = QuickPanelGeometry.FAVORITES_COLUMNS
        val cell = (pill.width() - dp(QuickPanelGeometry.PILL_PADDING_H_DP) * 2) / columns
        val art = dp(QuickPanelGeometry.FAVORITES_ART_DP)
        var y = pill.top + dp(QuickPanelGeometry.FAVORITES_PADDING_V_DP)
        textPaint.textAlign = Paint.Align.CENTER
        entries.chunked(columns).forEach { line ->
            var x = pill.centerX() - cell * line.size / 2f
            line.forEach { entry ->
                val disc = RectF(x + cell / 2f - art / 2f, y, x + cell / 2f + art / 2f, y + art)
                if (entry.icon.coverArt) {
                    drawThumbnail(canvas, disc, quickPanelCoverCorners, entry.icon.bitmap)
                } else {
                    // The disc a glyph sits on is drawn from the pill's own ink, as on the watch:
                    // the round-button surface is, in most styles, the colour the pill already is.
                    fillPaint.style = Paint.Style.FILL
                    fillPaint.shader = null
                    fillPaint.color = ColorUtils.setAlphaComponent(skin.onColor, 0x26)
                    canvas.drawPath(CoverShapePaths.path(quickPanelCoverCorners, disc), fillPaint)
                    drawActionIcon(canvas, entry.icon, R.drawable.ic_playlist_play,
                            disc.centerX(), disc.centerY(), dp(26f), skin.onColor,
                            ground = iconGroundOf(skin))
                }
                textPaint.typeface = watchUiTypeface(bold = true)
                textPaint.textSize = dp(10f)
                textPaint.color = skin.onColor
                canvas.drawText(
                        ellipsize(entry.icon.title, cell - dp(4f)),
                        disc.centerX(),
                        disc.bottom + dp(QuickPanelGeometry.FAVORITES_LABEL_GAP_DP + 9f),
                        textPaint)
                x += cell
            }
            y += dp(QuickPanelGeometry.FAVORITES_LINE_DP + QuickPanelGeometry.FAVORITES_ROW_GAP_DP)
        }
        return pill.bottom
    }

    private fun drawPanelRowIcon(
            canvas: Canvas, icon: PreviewActionIcon?, fallback: Int, row: RectF,
            dp: (Float) -> Float, glyphSize: Float, skin: PreviewSkin
    ): Float {
        if (icon?.coverArt != true) {
            drawActionIcon(canvas, icon, fallback, row.left + dp(glyphSize * 1.25f),
                    row.centerY(), dp(glyphSize), skin.onColor, ground = iconGroundOf(skin))
            return row.left + dp(52f)
        }
        val inset = dp(QueueRowLayout.ARTWORK_INSET_DP)
        val size = min(row.height() - inset * 2, dp(QueueRowLayout.ARTWORK_MAX_DP))
        val left = row.left + inset
        val top = row.centerY() - size / 2
        drawThumbnail(canvas, RectF(left, top, left + size, top + size), quickPanelCoverCorners, icon.bitmap)
        return left + size + dp(10f)
    }

    /** Full-width rows for [entries] - the favourites in rows mode, and the full actions list. */
    private fun drawPanelRows(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float,
            top: Float,
            left: Float,
            right: Float,
            entries: List<PreviewMenuEntry>,
            accent: Int
    ): Float {
        var y = top
        val rowHeight = dp(54f)
        val gap = dp(6f)
        for (entry in entries) {
            if (y >= geometry.bounds.bottom) break
            val rect = RectF(left, y + gap, right, y + gap + rowHeight)
            val cover = coverPillFor(entry.icon)
            val onColor: Int
            val titleX: Float
            if (cover != null) {
                drawCoverPill(canvas, rect, cover, dp)
                titleX = rect.left + dp(52f)
                onColor = Color.WHITE
            } else {
                val skin = quickSkin(quickPanelStyle, active = false, row = true, accent = accent)
                drawSkin(canvas, rect, skin, dp)
                titleX = drawPanelRowIcon(canvas, entry.icon, R.drawable.ic_playlist_play,
                        rect, dp, 24f, skin)
                onColor = skin.onColor
            }
            textPaint.textAlign = Paint.Align.LEFT
            textPaint.typeface = watchUiTypeface(bold = true)
            textPaint.textSize = dp(12f)
            textPaint.color = onColor
            canvas.drawText(
                    ellipsize(entry.icon.title, rect.right - titleX - dp(14f)),
                    titleX, rect.centerY() + dp(4f), textPaint)
            y = rect.bottom
        }
        textPaint.textAlign = Paint.Align.CENTER
        return y
    }

    /** A block that is one pill to tap: the output in use, and the actions in their button mode. */
    private fun drawPanelBlockPill(
            canvas: Canvas,
            dp: (Float) -> Float,
            top: Float,
            left: Float,
            right: Float,
            accent: Int,
            @DrawableRes icon: Int,
            @StringRes label: Int
    ): Float {
        val rectTop = top + dp(QuickPanelGeometry.GAP_DP)
        val rect = RectF(left, rectTop, right, rectTop + dp(54f))
        val skin = quickSkin(quickPanelStyle, active = false, row = true, accent = accent)
        drawSkin(canvas, rect, skin, dp)
        drawActionIcon(canvas, null, icon,
                rect.left + dp(30f), rect.centerY(), dp(24f), skin.onColor)
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.typeface = watchUiTypeface(bold = true)
        textPaint.textSize = dp(13f)
        textPaint.color = skin.onColor
        canvas.drawText(
                ellipsize(context.getString(label), rect.width() - dp(66f)),
                rect.left + dp(52f), rect.centerY() + dp(4f), textPaint)
        textPaint.textAlign = Paint.Align.CENTER
        return rect.bottom
    }

    /**
     * A pill-shaped level: a faint track and a rounded fill never narrower than the bar is tall,
     * both in the block's [ink]. The fill is the full ink and not the album accent, because the pill
     * is itself drawn from the accent in most styles, and a bar the colour of its own ground is
     * a bar nobody can read.
     */
    private fun drawPanelLevelBar(canvas: Canvas, rect: RectF, fraction: Float, ink: Int) {
        val radius = rect.height() / 2f
        fillPaint.style = Paint.Style.FILL
        fillPaint.shader = null
        fillPaint.color = ColorUtils.setAlphaComponent(ink, 0x40)
        canvas.drawRoundRect(rect, radius, radius, fillPaint)
        if (fraction > 0f) {
            fillPaint.color = ink
            val width = maxOf(rect.height(), rect.width() * fraction.coerceIn(0f, 1f))
            canvas.drawRoundRect(
                    RectF(rect.left, rect.top, minOf(rect.right, rect.left + width), rect.bottom),
                    radius, radius, fillPaint)
        }
    }

    private fun previewTime(ms: Long): String = TrackTimeFormat.format(ms)

    private fun toolIcon(tool: QuickPanelTool): Int = when (tool) {
        QuickPanelTool.SPEED -> commonR.drawable.action_speed
        QuickPanelTool.SLEEP -> commonR.drawable.action_sleep_timer
        QuickPanelTool.LYRICS -> commonR.drawable.action_lyrics
        QuickPanelTool.QUEUE -> R.drawable.ic_queue_music
        QuickPanelTool.VOLUME -> commonR.drawable.action_volume_up
        QuickPanelTool.PROGRESS -> commonR.drawable.action_progress
        QuickPanelTool.FACES -> commonR.drawable.action_face_picker
        QuickPanelTool.SEARCH -> commonR.drawable.action_search
        QuickPanelTool.MENU -> commonR.drawable.action_open_menu
    }

    private fun toolLabel(tool: QuickPanelTool): String = when (tool) {
        QuickPanelTool.SPEED -> "1\u00D7"
        QuickPanelTool.SLEEP -> context.getString(R.string.quick_tool_sleep)
        QuickPanelTool.LYRICS -> context.getString(R.string.quick_tool_lyrics)
        QuickPanelTool.QUEUE -> context.getString(R.string.quick_tool_queue)
        QuickPanelTool.VOLUME -> context.getString(R.string.quick_tool_volume)
        QuickPanelTool.PROGRESS -> context.getString(R.string.quick_tool_progress)
        QuickPanelTool.FACES -> context.getString(R.string.quick_tool_faces)
        QuickPanelTool.SEARCH -> context.getString(R.string.quick_tool_search)
        QuickPanelTool.MENU -> context.getString(R.string.quick_tool_menu)
    }

    /** The Up Next row: glyph, label and the sample (or playing) track beneath it. */
    private fun drawQuickPanelUpNextRow(
            canvas: Canvas,
            rowRect: RectF,
            dp: (Float) -> Float,
            accent: Int
    ) {
        val rowWidth = rowRect.width()
        val rowY = rowRect.centerY()
        val rowSkin = upNextRowSkin(accent)
        drawSkin(canvas, rowRect, rowSkin, dp)
        drawActionIcon(
                canvas,
                null,
                R.drawable.ic_playlist_play,
                rowRect.left + dp(21f),
                rowY,
                dp(20f),
                rowSkin.onColor
        )
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.typeface = watchUiTypeface(bold = true)
        textPaint.textSize = dp(12f)
        textPaint.color = rowSkin.onColor
        val rowTitle = context.getString(R.string.quick_panel_default_up_next)
        canvas.drawText(ellipsize(rowTitle,
                rowWidth - dp(56f)), rowRect.left + dp(37f), rowY - dp(2f), textPaint)
        textPaint.typeface = watchUiTypeface(bold = false)
        textPaint.textSize = dp(9f)
        textPaint.color = ColorUtils.setAlphaComponent(rowSkin.onColor, 0xB3)
        val rowSubtitle = nextSongTitle()
        canvas.drawText(ellipsize(rowSubtitle, rowWidth - dp(56f)),
                rowRect.left + dp(37f), rowY + dp(11f), textPaint)
        textPaint.textAlign = Paint.Align.CENTER
    }

    /** Skin for the Up Next row, honouring its dedicated style (mirrors upNextPillBackground /
     *  upNextPillTint on the watch). "follow" defers to the quick-panel row skin. */
    private fun upNextRowSkin(accent: Int): PreviewSkin {
        if (upNextPillStyle == "follow") {
            return quickSkin(quickPanelStyle, active = false, row = true, accent = accent)
        }
        val designed = designedUpNextRowSkin(accent)
        // Mirrors the watch's upNextPillTint: the pill's ink on its fill over the panel backdrop.
        if (upNextPillStyle == "gradient_album") return designed
        return designed.copy(onColor = QuickPanelInk.label(
                designed.onColor, designed.fill, quickPanelBackdropTone()))
    }

    private fun designedUpNextRowSkin(accent: Int): PreviewSkin {
        if (PanelSkins.of(upNextPillStyle) != null) {
            return quickSkin(upNextPillStyle, active = false, row = true, accent = accent)
        }
        val corner = quickPanelRowCornerDp(quickPanelStyle)
        return when (upNextPillStyle) {
            "transparent" -> PreviewSkin(fill = Color.TRANSPARENT, onColor = Color.WHITE, cornerDp = corner)
            "accent" -> PreviewSkin(fill = accent, onColor = contrastingColor(accent), cornerDp = corner)
            "translucent" -> PreviewSkin(fill = 0x40FFFFFF, onColor = Color.WHITE, cornerDp = corner)
            "white" -> PreviewSkin(fill = 0xF2FFFFFF.toInt(), onColor = LIGHT_ON, cornerDp = corner)
            "white_blur" -> PreviewSkin(fill = 0x73FFFFFF, onColor = LIGHT_ON, cornerDp = corner)
            "black" -> PreviewSkin(fill = 0xCC000000.toInt(), onColor = Color.WHITE, cornerDp = corner)
            "dynamic" -> {
                val fill = tonal(accent, 0.24f, 0.25f, 0.60f)
                PreviewSkin(fill = fill, onColor = contrastingColor(fill), cornerDp = corner)
            }
            "outline_album" -> PreviewSkin(onColor = Color.WHITE, cornerDp = corner,
                    strokeColor = RowSurface.mark(accent, panelReading(PreviewSurface.QUICK_PANEL)),
                    strokeDp = 1.5f)
            "gradient_album" -> PreviewSkin(onColor = contrastingColor(accent), cornerDp = corner,
                    gradientTop = accent, gradientBottom = albumSecondaryAccent())
            "secondary" -> albumSecondaryAccent().let {
                PreviewSkin(fill = it, onColor = contrastingColor(it), cornerDp = corner)
            }
            "glass_album" -> PreviewSkin(
                    fill = ColorUtils.setAlphaComponent(tonal(accent, .42f, .25f, .80f), 0x73),
                    onColor = Color.WHITE, cornerDp = corner)
            "tertiary" -> albumTertiaryAccent().let {
                PreviewSkin(fill = it, onColor = contrastingColor(it), cornerDp = corner)
            }
            "neon_outline" -> PreviewSkin(
                    fill = 0x66000000, onColor = Color.WHITE, cornerDp = corner,
                    strokeColor = liftedAccent(accent), strokeDp = 2.5f)
            else -> quickSkin(quickPanelStyle, active = false, row = true, accent = accent)
        }
    }

    /** The awake player Up Next pill's fill + text, from the shared Up Next pill style (mirrors
     *  MainActivity.upNextPillFillColor / awakeUpNextPillTint). */
    private fun awakePillColors(): Pair<Int, Int> {
        val (fill, designed) = designedAwakePillColors()
        // Mirrors the watch's awakeUpNextPillTint: measured over the player's own backdrop at the
        // foot of the screen, where the pill rests.
        val band = sampleBackdropBand(0.25f, 0.75f, 0.80f, 0.92f) ?: return fill to designed
        return fill to Legibility.overFill(designed, fill, band, Legibility.GLYPH)
    }

    private fun designedAwakePillColors(): Pair<Int, Int> {
        val accent = albumAccent()
        return when (upNextPillStyle) {
            "transparent" -> Color.TRANSPARENT to Color.WHITE
            "accent" -> accent to contrastingColor(accent)
            "translucent" -> 0x40FFFFFF to Color.WHITE
            "white" -> 0xF2FFFFFF.toInt() to LIGHT_ON
            "white_blur" -> 0x73FFFFFF to LIGHT_ON
            "black" -> 0xCC000000.toInt() to Color.WHITE
            "dynamic" -> tonal(accent, 0.24f, 0.25f, 0.60f).let { it to contrastingColor(it) }
            "outline_album" -> Color.TRANSPARENT to Color.WHITE
            "gradient_album" -> accent to contrastingColor(accent)
            "secondary" -> albumSecondaryAccent().let { it to contrastingColor(it) }
            "glass_album" -> ColorUtils.setAlphaComponent(
                    tonal(accent, .42f, .25f, .80f), 0x73) to Color.WHITE
            "tertiary" -> albumTertiaryAccent().let { it to contrastingColor(it) }
            "neon_outline" -> 0x66000000 to Color.WHITE
            else -> ColorUtils.setAlphaComponent(accent, 0x38) to Color.WHITE
        }
    }

    /** What an icon on [skin] lies on, or null where that is no single colour. */
    private fun iconGroundOf(skin: PreviewSkin): Int? =
            if (skin.gradientTop != null || skin.skin != null && skin.skinRound && !skin.skinOn) null
            else Legibility.composite(skin.fill, quickPanelBackdropTone())

    /** Mirrors the watch's `quickPanelBackdropColor`, through the same shared table. */
    private fun quickPanelBackdropTone(): Int = panelGround(PreviewSurface.QUICK_PANEL)
            ?.picture?.centre ?: QuickPanelInk.backdropCentreTone(
            OverlayBackdropResolver.resolveSurface(
                    quickPanelBackdropStyle, overlayBackdropStyle, quickPanelStyle),
            quickPanelAccent(),
            quickPanelSecondaryAccent(),
            quickPanelTertiaryAccent())

    private fun quickSkin(
            style: String,
            active: Boolean,
            row: Boolean,
            accent: Int
    ): PreviewSkin {
        val secondary = albumSecondaryAccent()
        val tertiary = albumTertiaryAccent()
        PanelSkins.of(style)?.let { chosen ->
            val colors = PanelColors(accent, secondary, tertiary)
            val on = active && !row
            return PreviewSkin(
                    fill = if (on) chosen.onFill(colors) else chosen.fill(colors),
                    onColor = when {
                        on -> chosen.onInk(colors)
                        row -> chosen.ink(colors)
                        else -> chosen.buttonInk(colors)
                    },
                    skin = chosen,
                    skinColors = colors,
                    skinRound = !row,
                    skinOn = on)
        }
        // Round slot buttons stay full-stadium; full-width rows use each style's authored
        // silhouette. Terminal keeps its square corners. Mirrors
        // quickPanelRowBackground() / inactiveQuickButtonBackground() on the watch.
        val corner = if (row) {
            quickPanelRowCornerDp(style)
        } else {
            when (style) {
                "terminal" -> 0f
                "slab" -> SLAB_CORNER_DP
                "rail" -> 6f
                else -> 999f
            }
        }
        val bottomLeftCorner = if (style == "bubble") 6f else null
        val ground = panelReading(PreviewSurface.QUICK_PANEL)

        if (active && !row) {
            when (style) {
                "prism", "holo" -> return PreviewSkin(
                        onColor = Color.WHITE,
                        cornerDp = corner,
                        strokeColor = 0x66FFFFFF,
                        strokeDp = 1.5f,
                        gradientTop = tonal(tertiary, if (style == "holo") .58f else .34f, .25f, .78f),
                        gradientMiddle = tonal(accent, if (style == "holo") .44f else .42f, .25f, .78f),
                        gradientBottom = tonal(secondary, if (style == "holo") .52f else .28f, .25f, .78f))
                "chrome" -> return PreviewSkin(
                        onColor = Color.BLACK,
                        cornerDp = corner,
                        strokeColor = 0x99FFFFFF.toInt(),
                        strokeDp = 1f,
                        gradientTop = 0xFF6E737C.toInt(),
                        gradientMiddle = Color.WHITE,
                        gradientBottom = 0xFF737780.toInt())
                "sunset" -> return PreviewSkin(
                        onColor = Color.WHITE,
                        cornerDp = corner,
                        gradientTop = 0xFFFF7A45.toInt(),
                        gradientMiddle = 0xFFFF4D79.toInt(),
                        gradientBottom = 0xFF8C3BE8.toInt())
            }
        }

        if (active && !row) {
            val fill = when (style) {
                "contrast" -> Color.WHITE
                "terminal" -> RowSurface.mark(TERMINAL_GREEN, ground)
                "mono" -> MONO_ACTIVE
                in QUICK_GRADIENT_STYLES -> accent
                else -> RowSurface.active(accent,
                        quickSkin(style, active = false, row = true, accent = accent).fill, ground)
            }
            return PreviewSkin(
                    fill = fill,
                    onColor = contrastingColor(fill),
                    cornerDp = corner,
                    bottomLeftCornerDp = bottomLeftCorner
            )
        }

        // An inactive skin's ink is kept legible on its fill over the panel's backdrop - mirroring
        // the watch's quickPanelInactiveTint through the shared QuickPanelInk. The gradient styles
        // keep their fixed white, as on the watch; an active one returned above already chose its
        // ink for its own fill.
        val surface = RowSurface.ofPanel(style, accent, ground)
        val designed = when (style) {
            "glass_white" -> PreviewSkin(
                    fill = 0xB3FFFFFF.toInt(), onColor = LIGHT_ON, cornerDp = corner)
            "glass_tonal" -> {
                val fill = ColorUtils.setAlphaComponent(
                        tonal(accent, .74f, .40f, .92f), 0xB3)
                PreviewSkin(fill = fill, onColor = contrastingColor(
                        tonal(accent, .74f, .40f, .92f)), cornerDp = corner)
            }
            "minimal" -> PreviewSkin(cornerDp = corner,
                    strokeColor = 0x66FFFFFF, strokeDp = 1.5f)
            "material" -> PreviewSkin(fill = surface, cornerDp = corner)
            "tonal", "soft" -> {
                val fill = tonal(accent, .74f, .40f, .92f)
                PreviewSkin(fill = fill, onColor = contrastingColor(fill), cornerDp = corner)
            }
            "neon" -> PreviewSkin(onColor = accent, cornerDp = corner,
                    strokeColor = accent, strokeDp = 2f)
            "light" -> PreviewSkin(
                    fill = RowSurface.light(accent), onColor = LIGHT_ON, cornerDp = corner)
            "gradient" -> PreviewSkin(cornerDp = corner,
                    gradientTop = tonal(accent, 0.34f, 0.25f, 0.60f),
                    gradientBottom = tonal(secondary, 0.16f, 0.25f, 0.60f))
            "mono" -> PreviewSkin(fill = MONO_SURFACE, cornerDp = corner)
            "outline" -> PreviewSkin(cornerDp = corner,
                    strokeColor = Color.WHITE, strokeDp = 1.25f)
            "outline_glass_white" -> PreviewSkin(
                    fill = 0x80FFFFFF.toInt(), onColor = LIGHT_ON, cornerDp = corner,
                    strokeColor = Color.WHITE, strokeDp = 1.25f)
            "duotone" -> PreviewSkin(
                    fill = tonal(secondary, 0.24f, 0.25f, 0.60f),
                    cornerDp = corner)
            "prism" -> PreviewSkin(
                    onColor = Color.WHITE,
                    cornerDp = corner,
                    strokeColor = 0x66FFFFFF,
                    strokeDp = 1f,
                    gradientTop = tonal(tertiary, .20f, .25f, .60f),
                    gradientMiddle = tonal(accent, .30f, .25f, .60f),
                    gradientBottom = tonal(secondary, .16f, .25f, .60f))
            "contrast" -> PreviewSkin(fill = Color.BLACK, cornerDp = corner,
                    strokeColor = Color.WHITE, strokeDp = 2f)
            "terminal" -> PreviewSkin(onColor = TERMINAL_GREEN, cornerDp = 0f,
                    strokeColor = TERMINAL_GREEN, strokeDp = 1.5f)
            "frost" -> PreviewSkin(fill = 0x33FFFFFF, cornerDp = corner)
            // Reduced styles: the round slots drop their container entirely, but the full-width
            // rows keep a faint surface so a list item's tap area stays visible. Mirrors
            // inactiveQuickButtonBackground() / quickPanelRowBackground() on the watch.
            "ghost", "dot" -> PreviewSkin(
                    fill = if (row) 0x0DFFFFFF else Color.TRANSPARENT, cornerDp = corner)
            "mist" -> PreviewSkin(fill = 0x14FFFFFF, cornerDp = corner)
            "slab" -> PreviewSkin(fill = surface, cornerDp = corner)
            "chrome" -> PreviewSkin(
                    onColor = Color.WHITE,
                    cornerDp = corner,
                    strokeColor = 0x70FFFFFF,
                    strokeDp = 1f,
                    gradientTop = 0xFF4C5058.toInt(),
                    gradientMiddle = 0xFF858A93.toInt(),
                    gradientBottom = 0xFF272A30.toInt())
            "holo" -> PreviewSkin(
                    onColor = Color.WHITE,
                    cornerDp = corner,
                    strokeColor = ColorUtils.setAlphaComponent(liftedAccent(tertiary), 0xA0),
                    strokeDp = 1.25f,
                    gradientTop = ColorUtils.setAlphaComponent(tertiary, 0x8C),
                    gradientMiddle = ColorUtils.setAlphaComponent(accent, 0x70),
                    gradientBottom = ColorUtils.setAlphaComponent(secondary, 0x8C))
            "bubble" -> {
                val fill = tonal(secondary, .74f, .40f, .92f)
                PreviewSkin(fill = fill, onColor = contrastingColor(fill), cornerDp = corner,
                        bottomLeftCornerDp = bottomLeftCorner)
            }
            "rail" -> PreviewSkin(
                    fill = tonal(accent, .18f, .25f, .60f),
                    onColor = liftedAccent(accent),
                    cornerDp = corner,
                    strokeColor = liftedAccent(accent),
                    strokeDp = 2f)
            "sunset" -> PreviewSkin(
                    onColor = Color.WHITE,
                    cornerDp = corner,
                    gradientTop = 0xB8FF7A45.toInt(),
                    gradientMiddle = 0xB8DF3D82.toInt(),
                    gradientBottom = 0xB8783DE8.toInt())
            "outline_album" -> PreviewSkin(
                    onColor = liftedAccent(accent), cornerDp = corner,
                    strokeColor = liftedAccent(accent), strokeDp = 2f)
            "glass_dark" -> PreviewSkin(
                    fill = 0x9905090F.toInt(), onColor = Color.WHITE, cornerDp = corner,
                    strokeColor = 0x70FFFFFF, strokeDp = 1.25f)
            "ink" -> if (row) {
                PreviewSkin(
                        fill = 0x0DFFFFFF, cornerDp = corner,
                        strokeColor = ColorUtils.setAlphaComponent(liftedAccent(accent), 0xB3),
                        strokeDp = 1.25f)
            } else {
                PreviewSkin(fill = Color.TRANSPARENT, cornerDp = corner)
            }
            else -> PreviewSkin(fill = surface, cornerDp = corner)
        }
        if (style in QUICK_GRADIENT_STYLES) return designed
        val placed = if (style !in QUICK_STYLES_ON_THE_GROUND) designed else designed.copy(
                fill = RowSurface.mark(designed.fill, ground),
                strokeColor = RowSurface.mark(designed.strokeColor, ground))
        // A button that is on holds an icon alone; the rest carry the row's words too.
        val behind = quickPanelBackdropTone()
        return placed.copy(onColor =
                if (active) QuickPanelInk.legible(placed.onColor, placed.fill, behind)
                else QuickPanelInk.label(placed.onColor, placed.fill, behind))
    }

    private fun quickPanelRowCornerDp(style: String): Float = when (style) {
        "terminal" -> 0f
        "slab" -> SLAB_CORNER_DP
        "rail" -> 6f
        "chrome" -> 12f
        "sunset" -> 20f
        "holo" -> 26f
        "bubble" -> 28f
        "soft" -> 30f
        else -> 26f
    }

    /**
     * The bottom-edge mark the chromeless "ink" and "dot" styles put under a round slot in place of
     * a container, matching underlineDrawable/markerDrawable on the watch. Only the round slots
     * need it - their rows keep a real surface.
     */
    private fun drawReducedSlotMark(canvas: Canvas, rect: RectF, dp: (Float) -> Float, accent: Int) {
        val mark = liftedAccent(accent)
        fillPaint.shader = null
        fillPaint.color = mark
        when (quickPanelStyle) {
            "ink" -> {
                val thickness = dp(2f)
                canvas.drawRoundRect(
                        RectF(rect.left, rect.bottom - thickness, rect.right, rect.bottom),
                        thickness / 2f, thickness / 2f, fillPaint)
            }
            "dot" -> {
                val radius = dp(2.5f)
                canvas.drawCircle(rect.centerX(), rect.bottom - radius, radius, fillPaint)
            }
        }
    }

    /**
     * The lyrics screen: black, an accent floor, and the line before / now / next.
     *
     * The one surface in the app whose entire job is a wall of text, and the one whose accent
     * appears in exactly two places - the current line and the floor wash - which is what makes a
     * colour choice here so visible and why it needed a preview of its own rather than borrowing
     * the player's. Geometry mirrors `LyricsScreen`'s constants; the accent goes through
     * [lyricsAccent], so both sides answer from the same resolver.
     */
    private fun drawLyricsSurface(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        val accent = lyricsAccent()
        drawPanelGround(canvas, geometry, PreviewSurface.LYRICS)
        val ground = panelReading(PreviewSurface.LYRICS)
        // Shared with the Verse face on the watch - see AccentFloorGlow.
        drawAccentFloor(canvas, geometry, AccentFloorStyle.STANDARD, accent, alphaScale = 1f)

        drawSmallClock(canvas, geometry.cx, geometry.bounds.top + dp(22f), dp, sizeSp = 16f,
                ground = ground)

        val lines = listOf(
                context.getString(R.string.preview_sample_lyric_previous),
                context.getString(R.string.preview_sample_lyric_current),
                context.getString(R.string.preview_sample_lyric_next)
        )
        // CURRENT_LINE_SP / NEIGHBOUR_LINE_SP and the alphas from LyricsScreen.
        val sizes = listOf(15.5f, 17f, 15.5f)
        val alphas = listOf(0.55f, 1f, 0.55f)

        textPaint.style = Paint.Style.FILL
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.typeface = lyricTypeface()

        val maxWidth = geometry.radius * 1.5f
        var y = geometry.cy - dp(20f)
        for (index in lines.indices) {
            val current = index == 1
            textPaint.textSize = dp(sizes[index])
            textPaint.color = if (current) {
                WindowColors.onGround(accent, ground)
            } else {
                ColorUtils.setAlphaComponent(
                        Legibility.inkOver(ground), (alphas[index] * 255).toInt())
            }
            canvas.drawText(ellipsize(lines[index], maxWidth), geometry.cx, y, textPaint)
            y += dp(sizes[index] + LYRIC_LINE_SPACING_DP)
        }
        textPaint.typeface = null
    }

    /** The same three choices the watch reconciles, through the same registry: the rows are
     *  QueueRow's outline, rhythm, cover cut and skin, not a second table of them. */
    private fun queueRowPlan(): Pair<QueueRowAppearance, QueueRowLayout> {
        val appearance = QueueAppearance.resolve(queueStyle, queueRowShape, queueCoverShape)
        return appearance to QueueRowLayout.of(appearance, QueueRowLayout.contentHeightDp(listRowSize))
    }

    private fun queueRowWidthDp(): Float = min(deviceWidthDp - 28f, 174f)

    /** The background of one panel screen, with [own] in place of its stored choice if given. */
    private fun drawPanelBackdrop(
            canvas: Canvas,
            geometry: PreviewGeometry,
            panel: PreviewSurface,
            own: String? = null
    ) {
        when (panel) {
            PreviewSurface.VOLUME -> drawConfiguredOverlayBackdrop(
                    canvas, geometry, volumeStyle,
                    volumeAccent(), volumeSecondaryAccent(), volumeTertiaryAccent(),
                    own ?: volumeBackdropStyle)
            PreviewSurface.SEEK -> {
                val accent = resolveTint(progressMode, progressCustom, progressDesaturated)
                drawConfiguredOverlayBackdrop(
                        canvas, geometry, seekBackdropStyle(),
                        accent, sameHueTone(accent, .42f), sameHueTone(accent, .68f),
                        own ?: progressBackdropStyle)
            }
            PreviewSurface.QUICK_PANEL -> drawConfiguredOverlayBackdrop(
                    canvas, geometry, quickPanelStyle,
                    quickPanelAccent(), quickPanelSecondaryAccent(), quickPanelTertiaryAccent(),
                    own ?: quickPanelBackdropStyle)
            PreviewSurface.QUEUE -> drawConfiguredOverlayBackdrop(
                    // The configured ground, not a flat black field: tinted by the queue's own
                    // accent, following its row style - what "glass" rows have always promised.
                    canvas, geometry, queueStyle,
                    queueAccent(), queueSecondaryAccent(), queueTertiaryAccent(),
                    own ?: queueBackdropStyle)
            PreviewSurface.LYRICS -> {
                val accent = lyricsAccent()
                // No content style of its own, so "Follow style" resolves to solid black - the
                // ground this screen was designed on, kept unless the user names a backdrop.
                // Mirrors LyricsActivity.
                drawConfiguredOverlayBackdrop(
                        canvas, geometry, contentStyle = "",
                        accent = accent,
                        secondary = sameHueTone(accent, .42f),
                        tertiary = sameHueTone(accent, .68f),
                        surfaceStyle = own ?: lyricsBackdropStyle)
            }
            else -> drawPlayerBackdrop(canvas, geometry) { it * geometry.dpScale }
        }
    }

    private fun drawQueueSurface(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        drawPanelGround(canvas, geometry, PreviewSurface.QUEUE)
        val ground = panelReading(PreviewSurface.QUEUE)
        val ink = Legibility.inkOver(ground)
        if (listsDemo) {
            drawListsDemo(canvas, geometry, dp, ground)
            return
        }
        if (windowPieces.clock && !moderationPreviewMode) {
            drawPillClock(canvas, geometry, dp, ink, alpha = 1f)
        } else {
            drawSmallClock(canvas, geometry.cx, geometry.bounds.top + dp(20f), dp, sizeSp = 16f,
                    ground = ground)
        }

        textPaint.style = Paint.Style.FILL
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.typeface = watchUiTypeface(bold = true)
        textPaint.textSize = dp(QueueRowLayout.HEADER_TITLE_SP)
        textPaint.color = ink
        canvas.drawText(ellipsize(displayTitle(), geometry.radius * 1.45f),
                geometry.cx, geometry.bounds.top + dp(38f), textPaint)
        textPaint.typeface = watchUiTypeface(bold = false)
        textPaint.textSize = dp(QueueRowLayout.HEADER_ARTIST_SP)
        textPaint.color = ColorUtils.setAlphaComponent(
                ink, (WindowColors.quietAlpha(ink, QueueRowLayout.HEADER_ARTIST_ALPHA, ground) * 255f)
                        .roundToInt())
        canvas.drawText(ellipsize(displayArtist(), geometry.radius * 1.45f),
                geometry.cx, geometry.bounds.top + dp(52f), textPaint)

        val (appearance, layout) = queueRowPlan()
        val unit = dp(1f) * QUEUE_PREVIEW_ROW_SCALE
        val availableWidth = dp(queueRowWidthDp())
        val rowHeight = layout.heightDp * unit
        val spacing = appearance.spacingDp * unit
        val firstCenter = geometry.bounds.top + dp(75f)
        val accent = queueAccent()
        val secondary = queueSecondaryAccent()
        val tertiary = queueTertiaryAccent()
        val route = if (appearance.style.route) QueueRowSkins.routeColors(accent, ground) else null
        val rows = List(3) { index ->
            val y = firstCenter + index * (rowHeight + spacing)
            RectF(geometry.cx - availableWidth / 2f, y - rowHeight / 2f,
                    geometry.cx + availableWidth / 2f, y + rowHeight / 2f)
        }

        // Under the rows, as on the watch: the stations sit on the line. The sample rows stand
        // in the middle of a longer queue, so it runs on, fading, past both ends.
        route?.let { colors ->
            drawPreviewRoute(canvas, rows.map { it.left + layout.stationCenterDp * unit to it.centerY() },
                    playingIndex = 1, colors = colors, unit = unit)
        }
        rows.forEachIndexed { index, rect ->
            val active = index == 1
            // Entries are placed relative to the playing one, the way the watch labels them.
            val offset = index - 1
            val rowAlpha = QueueShape.rowAlpha(offset, queueDimPlayed)
            val layer = if (rowAlpha < 1f) {
                canvas.saveLayerAlpha(RectF(rect).apply { inset(-dp(6f), -dp(6f)) },
                        (rowAlpha * 255).toInt())
            } else {
                -1
            }
            drawQueueRow(
                    canvas, rect, appearance, layout,
                    QueueRowSkins.resolve(
                            queueStyle, active, accent, secondary, tertiary, ground),
                    unit, active, QueueShape.node(offset), queuedSong(offset), route, dp)
            if (layer >= 0) canvas.restoreToCount(layer)
        }
        textPaint.textAlign = Paint.Align.CENTER
    }

    private fun drawPillClock(
            canvas: Canvas, geometry: PreviewGeometry, dp: (Float) -> Float, ink: Int, alpha: Float
    ) {
        textPaint.style = Paint.Style.FILL
        textPaint.typeface = watchUiTypeface(bold = false)
        ListsPainter.clock(canvas, geometry.cx, geometry.cy, geometry.radius, dp(1f),
                previewClockText(), ink, alpha, textPaint, strokePaint)
        textPaint.textAlign = Paint.Align.CENTER
    }

    /** See [ListsDemo]. The rows are the queue's own, at the size they have on the watch. */
    private fun drawListsDemo(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float,
            ground: BackdropBand
    ) {
        val moment = if (animationsEnabled(context)) {
            ListsDemo.at(SystemClock.uptimeMillis() - listsDemoStart)
        } else {
            ListsDemo.STILL
        }
        if (moment.restMs == 0L) transientAnimationActive = true
        else marqueeDelayMs = min(marqueeDelayMs, moment.restMs)

        val unit = dp(1f)
        val ink = Legibility.inkOver(ground)
        val accent = queueAccent()
        val secondary = queueSecondaryAccent()
        val tertiary = queueTertiaryAccent()
        val (appearance, layout) = queueRowPlan()
        val screen = geometry.bounds.height() / unit
        val places = ListsDemo.place(
                layout.heightDp, appearance.spacingDp, screen, windowPieces, moment.scroll)
        val left = geometry.bounds.left + dp(LIST_SIDE_DP)
        val right = geometry.bounds.right - dp(LIST_SIDE_DP)
        fun rect(top: Float) = (geometry.bounds.top + top * unit).let {
            RectF(left, it, right, it + layout.heightDp * unit)
        }

        /** Draws a row of the list, smaller and dimmer towards the ends of the screen. */
        fun curved(top: Float, alpha: Float = 1f, draw: (RectF) -> Unit) {
            if (top > screen || top + layout.heightDp < 0f) return
            val at = ListsDemo.curve(top, layout.heightDp, screen)
            val row = rect(top)
            val scale = 1f - .3f * at
            val seen = alpha * (1f - .5f * at)
            val layer = if (seen < 1f) canvas.saveLayerAlpha(
                    RectF(row).apply { inset(-dp(6f), -dp(6f)) }, (seen * 255).toInt())
            else canvas.save()
            canvas.scale(scale, scale, geometry.cx,
                    if (row.centerY() < geometry.cy) row.bottom else row.top)
            draw(row)
            canvas.restoreToCount(layer)
        }

        val route = if (appearance.style.route) QueueRowSkins.routeColors(accent, ground) else null
        places.rows.forEachIndexed { index, top ->
            val offset = index - ListsDemo.PLAYING
            curved(top, QueueShape.rowAlpha(offset, queueDimPlayed)) { row ->
                drawQueueRow(canvas, row, appearance, layout,
                        QueueRowSkins.resolve(
                                queueStyle, offset == 0, accent, secondary, tertiary, ground),
                        unit, offset == 0, QueueShape.node(offset), queuedSong(offset), route, dp)
            }
        }
        places.arrow?.let { top ->
            val y = geometry.bounds.top + (top + ExpressiveWindows.BACK_TO_TOP_TARGET_DP / 2f) * unit
            ListsPainter.arrowOutline(canvas, geometry.cx, y, unit, ink, 1f, strokePaint)
            drawIcon(canvas, R.drawable.ic_arrow_upward, geometry.cx, y,
                    dp(ExpressiveWindows.BACK_TO_TOP_ICON_DP), WindowColors.onGround(accent, ground))
        }
        val more = context.getString(R.string.preview_load_more)
        textPaint.style = Paint.Style.FILL
        places.loadMore?.let { top ->
            val skin = QueueRowSkins.resolve(
                    if (appearance.style.fillsWithCover) QueueStyles.DEFAULT_TOKEN else queueStyle,
                    false, accent, accent, accent, ground)
            curved(top) { row ->
                drawQueueRowSurface(canvas, row, appearance.outline, skin, unit)
                drawQueueRowBorder(canvas, row, appearance.outline, skin, unit)
                drawCentred(canvas, more, row, 14f * unit, skin.onColor)
            }
        }
        if (places.button > 0f) {
            val fill = WindowColors.control(accent, accentForSurface(accent), ground)
            val box = ListsPainter.button(canvas, geometry.cx, geometry.bounds.bottom,
                    geometry.radius, unit, places.button, fill, fillPaint)
            val written = ((places.button / ListsPainter.BUTTON_DP - .5f) * 2f).coerceIn(0f, 1f)
            drawCentred(canvas, more, box, 15f * unit, ColorUtils.setAlphaComponent(
                    WindowColors.onControl(fill), (written * 255f).roundToInt()))
        }

        val place = .78f + .22f * moment.scroll
        val mirrored = layoutDirection == View.LAYOUT_DIRECTION_RTL
        if (windowPieces.scrollBar) {
            scrollBarShape.lay(place, ScrollBarShape.MIN_SIZE, min(deviceWidthDp, deviceHeightDp))
            WindowFx.scrollBar(canvas, scrollBarShape, geometry.cx, geometry.cy, unit, ink,
                    moment.bar, mirrored, strokePaint)
        } else {
            ListsPainter.plainBar(canvas, geometry.cx, geometry.cy, geometry.radius, unit, place,
                    ink, moment.bar, mirrored, strokePaint)
        }
        if (windowPieces.clock) drawPillClock(canvas, geometry, dp, ink, moment.clock)
    }

    private fun drawCentred(canvas: Canvas, text: String, box: RectF, size: Float, color: Int) {
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.typeface = watchUiTypeface(bold = true)
        textPaint.textSize = size
        textPaint.color = color
        canvas.drawText(ellipsize(text, box.width() * .86f), box.centerX(),
                baselineUnder(box.centerY() - naturalLineHeight() / 2f), textPaint)
    }

    /**
     * One queue row as [QueueRow] draws it on the watch: the outline, its fill, the cover fill of
     * the Cover styles, the stroke, the marks, the cover or the Route's station, the title and,
     * on the playing row, the equalizer. Every number comes from the shared registry and
     * [QueueRowLayout], scaled by [unit].
     */
    private fun drawQueueRow(
            canvas: Canvas,
            rect: RectF,
            appearance: QueueRowAppearance,
            layout: QueueRowLayout,
            skin: QueueRowSkin,
            unit: Float,
            active: Boolean,
            node: QueueShape.Node,
            song: QueuedSong,
            route: QueueRouteColors?,
            dp: (Float) -> Float
    ) {
        val outline = appearance.outline
        val panel = skin.panel
        val pen = drawQueueRowSurface(canvas, rect, outline, skin, unit)
        if (appearance.style.fillsWithCover) {
            drawQueueCover(canvas, queueOutlinePath(outline, rect, unit), rect, song.sample)
        }
        val cover = song.sample?.let { sampleRowCover(it, blurred = false) } ?: displayedArt()
        drawQueueRowBorder(canvas, rect, outline, skin, unit)
        if (route != null && active) {
            // The playing row's capsule is opaque, so it carries its own stretch of the line.
            val x = rect.left + layout.stationCenterDp * unit
            strokePaint.style = Paint.Style.STROKE
            strokePaint.shader = null
            strokePaint.strokeWidth = QueueShape.ROUTE_LINE_DP * unit
            strokePaint.color = route.travelled
            canvas.drawLine(x, rect.top, x, rect.centerY(), strokePaint)
            strokePaint.color = route.ahead
            canvas.drawLine(x, rect.centerY(), x, rect.bottom, strokePaint)
        }
        drawQueueMarks(canvas, skin, outline, rect, unit)

        val coverSize = layout.artworkDp * unit
        val coverBox = RectF(
                rect.left + layout.coverStartDp * unit,
                rect.centerY() - coverSize / 2f,
                rect.left + layout.coverStartDp * unit + coverSize,
                rect.centerY() + coverSize / 2f)
        val leadsWithCover = route != null || appearance.style.drawsThumbnail
        if (route != null) {
            drawPreviewStation(canvas, coverBox, node, appearance.coverCorners, route, unit, cover)
        } else if (appearance.style.drawsThumbnail) {
            drawThumbnail(canvas, coverBox, appearance.coverCorners, cover)
            if (panel != null && pen != null && cover != null) {
                panel.cover(pen, coverBox, Path(CoverShapePaths.path(appearance.coverCorners, coverBox)))
            }
        }

        val onColor = skin.onColor
        val textInset = layout.textInsetDp * unit
        val left = if (leadsWithCover) coverBox.right + 10f * unit else rect.left + textInset
        var right = rect.right - textInset
        if (active) {
            drawQueueEqualizer(canvas, right - dp(4f), rect.centerY(), onColor, dp)
            right -= dp(4f) * 2 + 8f * unit
        }
        val room = (right - left).coerceAtLeast(0f)
        textPaint.style = Paint.Style.FILL
        textPaint.textAlign = Paint.Align.LEFT
        // The watch's Column of two lines, centred in the row and scaled with it.
        textPaint.typeface = watchUiTypeface(bold = false)
        textPaint.textSize = QueueRowLayout.SUBTITLE_SP * unit
        val subtitleLine = naturalLineHeight()
        textPaint.typeface = watchUiTypeface(bold = true)
        textPaint.textSize = QueueRowLayout.TITLE_SP * unit
        val titleLine = naturalLineHeight()
        val textTop = rect.centerY() - (titleLine + subtitleLine) / 2f
        textPaint.color = onColor
        canvas.drawText(ellipsize(song.title, room), left, baselineUnder(textTop), textPaint)
        textPaint.typeface = watchUiTypeface(bold = false)
        textPaint.textSize = QueueRowLayout.SUBTITLE_SP * unit
        textPaint.color = ColorUtils.setAlphaComponent(
                onColor, (WindowColors.quietAlpha(onColor, QueueRowLayout.SUBTITLE_ALPHA,
                        WindowColors.groundUnder(skin.fill, panelReading(PreviewSurface.QUEUE))) * 255f)
                        .roundToInt())
        canvas.drawText(ellipsize(song.artist, room), left, baselineUnder(textTop + titleLine), textPaint)
    }

    /** The row's fill. A layout's queue is its skin's drawing, as on the watch, and the pen that
     *  drew it comes back for the cover. */
    private fun drawQueueRowSurface(
            canvas: Canvas, rect: RectF, outline: QueueRowOutline, skin: QueueRowSkin, unit: Float
    ): SkinPen? {
        skin.panel?.let { panel ->
            return SkinPen(unit).on(canvas).also { panel.row(it, RectF(rect)) }
        }
        fillPaint.style = Paint.Style.FILL
        fillPaint.shader = queueFillShader(skin.fill, rect)
        fillPaint.color = (skin.fill as? QueueRowFill.Solid)?.color ?: Color.WHITE
        if (fillPaint.shader != null || Color.alpha(fillPaint.color) > 0) {
            canvas.drawPath(queueOutlinePath(outline, rect, unit), fillPaint)
        }
        fillPaint.shader = null
        return null
    }

    private fun drawQueueRowBorder(
            canvas: Canvas, rect: RectF, outline: QueueRowOutline, skin: QueueRowSkin, unit: Float
    ) {
        val border = skin.border ?: return
        strokePaint.style = Paint.Style.STROKE
        strokePaint.shader = null
        strokePaint.pathEffect = null
        strokePaint.strokeCap = Paint.Cap.ROUND
        strokePaint.strokeWidth = border.widthDp * unit
        strokePaint.color = border.color
        val half = strokePaint.strokeWidth / 2f
        canvas.drawPath(
                queueOutlinePath(outline, RectF(rect).apply { inset(half, half) }, unit), strokePaint)
    }

    private fun queueOutlinePath(outline: QueueRowOutline, rect: RectF, unit: Float): Path =
            when (outline) {
                is QueueRowOutline.Rounded -> {
                    val radii = outline.radii(rect.width(), rect.height(), unit)
                    Path().apply {
                        addRoundRect(rect, floatArrayOf(
                                radii[0], radii[0], radii[1], radii[1],
                                radii[2], radii[2], radii[3], radii[3]), Path.Direction.CW)
                    }
                }
                is QueueRowOutline.Hexagon -> {
                    val points = outline.points(rect.left, rect.top, rect.right, rect.bottom, unit)
                    Path().apply {
                        moveTo(points[0], points[1])
                        for (corner in 1..5) lineTo(points[corner * 2], points[corner * 2 + 1])
                        close()
                    }
                }
            }

    /** [QueueRowFill] as a Canvas shader, spread the way Compose's brushes spread it. */
    private fun queueFillShader(fill: QueueRowFill, rect: RectF): Shader? = when (fill) {
        is QueueRowFill.Solid -> null
        is QueueRowFill.Gradient -> {
            val colors = fill.colors.toIntArray()
            when (fill.direction) {
                QueueRowFill.Direction.VERTICAL ->
                    LinearGradient(0f, rect.top, 0f, rect.bottom, colors, null, Shader.TileMode.CLAMP)
                QueueRowFill.Direction.HORIZONTAL ->
                    LinearGradient(rect.left, 0f, rect.right, 0f, colors, null, Shader.TileMode.CLAMP)
                QueueRowFill.Direction.DIAGONAL ->
                    LinearGradient(rect.left, rect.top, rect.right, rect.bottom, colors, null,
                            Shader.TileMode.CLAMP)
                QueueRowFill.Direction.SWEEP ->
                    SweepGradient(rect.centerX(), rect.centerY(), colors, null)
            }
        }
    }

    /** The keyline, underline and strata, placed inside the outline exactly as the watch's
     *  queueSkinMarks places them. */
    private fun drawQueueMarks(
            canvas: Canvas,
            skin: QueueRowSkin,
            outline: QueueRowOutline,
            rect: RectF,
            unit: Float
    ) {
        val width = rect.width()
        val height = rect.height()
        fillPaint.style = Paint.Style.FILL
        fillPaint.shader = null
        skin.strata?.let { layers ->
            val line = QueueShape.STRATA_LINE_DP * unit
            val tops = QueueShape.strataLineTops(height, line, QueueShape.STRATA_GAP_DP * unit)
            layers.forEachIndexed { index, color ->
                val top = tops[index]
                val middle = top + line / 2f
                val left = max(width * .06f, outline.leftInset(middle, width, height, unit))
                val right = min(width * .94f, width - outline.rightInset(middle, width, height, unit))
                if (right > left) {
                    fillPaint.color = color
                    canvas.drawRect(rect.left + left, rect.top + top,
                            rect.left + right, rect.top + top + line, fillPaint)
                }
            }
        }
        skin.keyline?.let { keyline ->
            val top = height * keyline.insetFraction
            val bottom = height * (1f - keyline.insetFraction)
            val x = outline.leftEdgeOver(top, bottom, width, height, unit)
            fillPaint.color = keyline.color
            canvas.drawRoundRect(
                    rect.left + x, rect.top + top,
                    rect.left + x + keyline.widthDp * unit, rect.top + bottom,
                    2f * unit, 2f * unit, fillPaint)
        }
        skin.underline?.let { underline ->
            val thickness = underline.widthDp * unit
            val middle = height - thickness / 2f
            val left = max(width * .12f, outline.leftInset(middle, width, height, unit))
            val right = min(width * .88f, width - outline.rightInset(middle, width, height, unit))
            if (right > left) {
                fillPaint.color = underline.color
                canvas.drawRoundRect(
                        rect.left + left, rect.bottom - thickness,
                        rect.left + right, rect.bottom,
                        thickness / 2f, thickness / 2f, fillPaint)
            }
        }
    }

    /** A row's own cover, cut as the queue cuts its covers. */
    private fun drawThumbnail(
            canvas: Canvas, box: RectF, corners: CoverCorners, art: Bitmap? = displayedArt()
    ) {
        if (art == null) return
        val saved = canvas.save()
        canvas.clipPath(CoverShapePaths.path(corners, box))
        drawArtwork(canvas, art, box, 255, filter = AlbumArtFilter.NONE)
        if (corners.moon) restingMoon.draw(canvas, box, MoonPhase.RESTING)
        canvas.restoreToCount(saved)
    }

    /** Mirrors the watch's RouteStation: the cover ringed in its stretch's colour, lit with a
     *  glow when it is the one playing. */
    private fun drawPreviewStation(
            canvas: Canvas,
            box: RectF,
            node: QueueShape.Node,
            corners: CoverCorners,
            colors: QueueRouteColors,
            unit: Float,
            cover: Bitmap?
    ) {
        val now = node == QueueShape.Node.NOW
        fillPaint.style = Paint.Style.FILL
        fillPaint.shader = null
        if (now) {
            val grow = 4f * unit
            val halo = RectF(box).apply { inset(-grow, -grow) }
            fillPaint.color = colors.halo
            canvas.drawPath(CoverShapePaths.path(corners, halo), fillPaint)
        }
        drawThumbnail(canvas, box, corners, cover)
        strokePaint.style = Paint.Style.STROKE
        strokePaint.shader = null
        strokePaint.pathEffect = null
        strokePaint.strokeWidth = (if (now) 2.5f else 1.5f) * unit
        strokePaint.color = when (node) {
            QueueShape.Node.NOW -> colors.lit
            QueueShape.Node.PAST -> colors.travelled
            QueueShape.Node.UPCOMING -> colors.ahead
        }
        val half = strokePaint.strokeWidth / 2f
        val ring = RectF(box).apply { inset(half, half) }
        canvas.drawPath(CoverShapePaths.path(corners, ring), strokePaint)
    }

    /** Mirrors the watch's QueueRouteLine through the sample rows' stations. */
    private fun drawPreviewRoute(
            canvas: Canvas,
            stations: List<Pair<Float, Float>>,
            playingIndex: Int,
            colors: QueueRouteColors,
            unit: Float
    ) {
        // The samples are three entries from the middle of a longer queue.
        val segments = QueueShape.routeSegments(
                stations.mapIndexed { index, (x, y) -> QueueShape.Station(index + 1, x, y) },
                itemCount = 9,
                playingIndex = playingIndex + 1,
                continuesBelow = true,
                tail = QueueShape.ROUTE_TAIL_DP * unit)
        strokePaint.style = Paint.Style.STROKE
        strokePaint.pathEffect = null
        strokePaint.strokeCap = Paint.Cap.ROUND
        strokePaint.strokeWidth = QueueShape.ROUTE_LINE_DP * unit
        segments.forEach { segment ->
            val color = if (segment.travelled) colors.travelled else colors.ahead
            val clear = ColorUtils.setAlphaComponent(color, 0)
            strokePaint.shader = if (segment.fadesAtStart || segment.fadesAtEnd) {
                LinearGradient(segment.fromX, segment.fromY, segment.toX, segment.toY,
                        if (segment.fadesAtStart) clear else color,
                        if (segment.fadesAtEnd) clear else color,
                        Shader.TileMode.CLAMP)
            } else {
                null
            }
            strokePaint.color = color
            canvas.drawLine(segment.fromX, segment.fromY, segment.toX, segment.toY, strokePaint)
        }
        strokePaint.shader = null
    }

    /** The cover fill of the Cover styles: the art clipped to the row's outline under the same
     *  scrim the watch lays over it ([QueueRowSkins.coverScrim]). [sample] as in [QueuedSong]. */
    private fun drawQueueCover(canvas: Canvas, outline: Path, rect: RectF, sample: SampleSong?) {
        val art = when {
            sample != null -> sampleRowCover(sample, blurred = queueStyle == "cover_blur")
            queueStyle == "cover_blur" -> displayedOverlayBlurredArt() ?: displayedArt()
            else -> displayedArt()
        } ?: return
        val saved = canvas.save()
        canvas.clipPath(outline)
        drawArtwork(canvas, art, rect, 255, filter = AlbumArtFilter.NONE)
        val stops = QueueRowSkins.coverScrim(queueStyle, queueAccent())
        fillPaint.style = Paint.Style.FILL
        fillPaint.shader = LinearGradient(
                rect.left, 0f, rect.right, 0f,
                stops.map { it.second }.toIntArray(),
                stops.map { it.first }.toFloatArray(),
                Shader.TileMode.CLAMP)
        canvas.drawRect(rect, fillPaint)
        fillPaint.shader = null
        canvas.restoreToCount(saved)
    }

    private fun drawQueueEqualizer(
            canvas: Canvas,
            x: Float,
            y: Float,
            color: Int,
            dp: (Float) -> Float
    ) {
        fillPaint.shader = null
        fillPaint.color = color
        val widths = dp(2.2f)
        val heights = floatArrayOf(7f, 12f, 9f)
        for (index in heights.indices) {
            val left = x + dp((index - 1) * 3.8f) - widths / 2f
            val height = dp(heights[index])
            canvas.drawRoundRect(left, y - height / 2f, left + widths, y + height / 2f,
                    widths, widths, fillPaint)
        }
    }

    /** QueueActivity intentionally keeps the extracted album accent even when the player face's
     *  dynamic-accent toggle is off. */
    /**
     * The queue's resolved accent.
     *
     * Was the raw album colour, which meant the miniature
     * showed a queue the global treatment, modifier and hue shift had never touched, matching a
     * watch that was itself ignoring them. Both sides go through the shared resolver now.
     */
    private fun queueAccent(): Int =
            resolveTint(queueColorMode, queueCustomColor, legacyDesaturated = false)

    private fun queueSecondaryAccent(): Int =
            resolveSecondaryTint(queueColorMode, queueCustomColor, false)

    private fun queueTertiaryAccent(): Int =
            resolveTertiaryTint(queueColorMode, queueCustomColor, false)

    /** The lyrics screen's resolved accent, lifted for its black backdrop as the watch does. */
    private fun lyricsAccent(): Int = accentForText(
            resolveTint(lyricsColorMode, lyricsCustomColor, legacyDesaturated = false))

    private fun drawSkin(
            canvas: Canvas,
            rect: RectF,
            skin: PreviewSkin,
            dp: (Float) -> Float
    ) {
        val chosen = skin.skin
        val colors = skin.skinColors
        if (chosen != null && colors != null) {
            val pen = SkinPen(dp(1f)).on(canvas)
            if (skin.skinRound) chosen.control(pen, rect, skin.skinOn, colors) else chosen.row(pen, rect, colors)
            return
        }
        val corner = if (skin.cornerDp >= 900f) rect.height() / 2f else dp(skin.cornerDp)
        val bottomLeftCorner = skin.bottomLeftCornerDp?.let(dp)
        fun asymmetricPath(bounds: RectF, inset: Float = 0f): Path? {
            val bottomLeft = bottomLeftCorner ?: return null
            val maximum = min(bounds.width(), bounds.height()) / 2f
            val mainRadius = (corner - inset).coerceIn(0f, maximum)
            val lowerLeftRadius = (bottomLeft - inset).coerceIn(0f, maximum)
            return Path().apply {
                addRoundRect(
                        bounds,
                        floatArrayOf(
                                mainRadius, mainRadius,
                                mainRadius, mainRadius,
                                mainRadius, mainRadius,
                                lowerLeftRadius, lowerLeftRadius),
                        Path.Direction.CW)
            }
        }
        fillPaint.style = Paint.Style.FILL
        fillPaint.shader = when {
            skin.gradientTop != null && skin.gradientMiddle != null &&
                    skin.gradientBottom != null -> LinearGradient(
                    rect.left, rect.top, rect.right, rect.bottom,
                    intArrayOf(skin.gradientTop, skin.gradientMiddle, skin.gradientBottom),
                    floatArrayOf(0f, .5f, 1f),
                    Shader.TileMode.CLAMP
            )
            skin.gradientTop != null && skin.gradientBottom != null -> LinearGradient(
                    0f, rect.top, 0f, rect.bottom,
                    skin.gradientTop, skin.gradientBottom, Shader.TileMode.CLAMP)
            else -> null
        }
        // A gradient takes its alpha from the paint's colour, and a skin made of a gradient alone
        // has a transparent fill: drawn with it, the album gradient pill vanished in the preview
        // while the watch showed it.
        fillPaint.color = if (fillPaint.shader != null && Color.alpha(skin.fill) == 0) Color.BLACK else skin.fill
        if (fillPaint.shader != null || Color.alpha(skin.fill) > 0) {
            val path = asymmetricPath(rect)
            if (path != null) {
                canvas.drawPath(path, fillPaint)
            } else {
                canvas.drawRoundRect(rect, corner, corner, fillPaint)
            }
        }
        fillPaint.shader = null
        if (skin.strokeDp > 0f && Color.alpha(skin.strokeColor) > 0) {
            strokePaint.style = Paint.Style.STROKE
            strokePaint.shader = null
            strokePaint.pathEffect = null
            strokePaint.strokeWidth = dp(skin.strokeDp)
            strokePaint.strokeCap = Paint.Cap.ROUND
            strokePaint.color = skin.strokeColor
            val inset = strokePaint.strokeWidth / 2f
            val outline = RectF(rect).apply { inset(inset, inset) }
            val path = asymmetricPath(outline, inset)
            if (path != null) {
                canvas.drawPath(path, strokePaint)
            } else {
                canvas.drawRoundRect(outline, corner, corner, strokePaint)
            }
        }
    }

    /** The same lift the watch's `WatchTheme.accentForSurface` applies - one function in common. */
    private fun accentForSurface(color: Int): Int = PaletteTransforms.surfaceAccent(color)

    private fun contrastingColor(background: Int): Int =
            if (ColorUtils.calculateLuminance(background) > 0.5) Color.BLACK else Color.WHITE

    // A scrolling line redraws the whole preview. Keep each vector's raster cache across
    // those frames, bounded even when the user browses through every action in the editor.
    private val previewIcons = android.util.LruCache<Int, android.graphics.drawable.Drawable>(16)

    private fun drawIcon(canvas: Canvas, resId: Int, centerX: Float, centerY: Float, sizePx: Float, tint: Int, alpha: Int = 255) {
        val drawable = previewIcons.get(resId) ?: AppCompatResources.getDrawable(context, resId)
                ?.mutate()?.also { previewIcons.put(resId, it) } ?: return
        drawable.setTint(tint)
        drawable.alpha = alpha
        val half = (sizePx / 2f).toInt()
        drawable.setBounds((centerX - half).toInt(), (centerY - half).toInt(),
                (centerX + half).toInt(), (centerY + half).toInt())
        drawable.draw(canvas)
    }

    /** Previous or next of the layouts with playback buttons. [ground] is the button it lies on. */
    private fun drawStepAction(
            canvas: Canvas, next: Boolean, x: Float, y: Float, size: Float, tint: Int, alpha: Int,
            ground: Int? = null
    ) {
        val icon = quadrantIcons[if (next) ScreenQuadrant.RIGHT else ScreenQuadrant.LEFT]
        val styled = if (icon?.picked == true) null
                else com.svartifoss.snfell.common.SkipGlyphs.overrideFor(skipIconChoice, icon?.actionKey, next)
        if (icon != null && styled == null) {
            drawActionIcon(canvas, icon, commonR.drawable.action_skip_next, x, y, size, tint, alpha,
                    ground = solid(ground))
        } else {
            drawIcon(canvas, styled ?: if (next) commonR.drawable.action_skip_next else commonR.drawable.action_skip_prev,
                    x, y, size, icon?.ink.over(tint, solid(ground)), alpha)
        }
    }

    /** The play or pause mark of a layout, or the icon that somebody picked for the middle. */
    private fun drawPlayMark(
            canvas: Canvas, playing: Boolean, x: Float, y: Float, size: Float, tint: Int, alpha: Int,
            ground: Int? = null
    ) {
        val center = centerIcon?.takeIf { CenterTapFeedback.mark(it.actionKey, playing) != null }
        if (center?.picked == true) {
            drawActionIcon(canvas, center, transportGlyphRes(playing), x, y, size, tint, alpha,
                    ground = solid(ground))
        } else {
            drawIcon(canvas, transportGlyphRes(playing), x, y, size,
                    center?.ink.over(tint, solid(ground)), alpha)
        }
    }

    /** A fill that shows what lies under it says nothing about the ground of an icon. */
    private fun solid(fill: Int?): Int? = fill?.takeIf { it ushr 24 == 0xFF }

    private fun drawActionIcon(
            canvas: Canvas,
            icon: PreviewActionIcon?,
            fallbackRes: Int,
            centerX: Float,
            centerY: Float,
            sizePx: Float,
            tint: Int,
            alpha: Int = 255,
            forceTint: Boolean = false,
            /** What the icon lies on, for one with a colour of its own. Null where it is no single colour. */
            ground: Int? = null
    ) {
        if (icon == null) {
            drawIcon(canvas, fallbackRes, centerX, centerY, sizePx, tint, alpha)
            return
        }
        iconDst.set(
                centerX - sizePx / 2f,
                centerY - sizePx / 2f,
                centerX + sizePx / 2f,
                centerY + sizePx / 2f
        )
        bitmapPaint.alpha = alpha.coerceIn(0, 255)
        bitmapPaint.colorFilter = if (icon.tintable || forceTint) {
            android.graphics.PorterDuffColorFilter(
                    if (forceTint) tint else icon.ink.over(tint, ground), android.graphics.PorterDuff.Mode.SRC_IN)
        } else {
            null
        }
        canvas.drawBitmap(icon.bitmap, null, iconDst, bitmapPaint)
        bitmapPaint.colorFilter = null
        bitmapPaint.alpha = 255
    }

    /**
     * Bezel-hugging progress ring - matches CircularProgressSeekBar: a 6dp band whose outer edge
     * touches the screen edge (inset = strokeWidth/2), track in glass_surface_border with a BUTT
     * cap and the played arc rounded, both starting at 12 o'clock. Used by the classic face and,
     * when the expressive face's seek mode is "edge", by the expressive face too.
     */
    private fun previewMarkIsPlayed(fraction: Float): Boolean =
            ProgressScale.isPlayed(fraction, progressFraction())

    private fun drawPreviewWatchDots(
            canvas: Canvas,
            cx: Float,
            cy: Float,
            radius: Float,
            baseStroke: Float,
            progressColor: Int,
            count: Int = 60,
            emphasizeEvery: Int = if (count >= 30) 5 else 0,
            normalRadiusScale: Float = .22f,
            emphasizedRadiusScale: Float = .36f,
            startDegrees: Float = -90f,
            sweepDegrees: Float = 360f
    ) {
        val orbit = radius - baseStroke / 2f
        fillPaint.shader = null
        fillPaint.style = Paint.Style.FILL
        // The marks are laid out by ProgressScale, as the watch's ring lays them out, so an open arc
        // starts and ends on the same long mark here too.
        val closed = ProgressShape.isClosed(sweepDegrees)
        val divisions = ProgressScale.divisions(count, emphasizeEvery, closed)
        repeat(ProgressScale.markCount(count, emphasizeEvery, closed)) { index ->
            val fraction = ProgressScale.fraction(index, divisions)
            val angle = Math.toRadians((startDegrees + fraction * sweepDegrees).toDouble())
            val major = ProgressScale.isMajor(index, emphasizeEvery)
            fillPaint.color = if (previewMarkIsPlayed(fraction)) {
                progressColor
            } else {
                0x33FFFFFF
            }
            canvas.drawCircle(
                    cx + orbit * cos(angle).toFloat(),
                    cy + orbit * sin(angle).toFloat(),
                    baseStroke * if (major) emphasizedRadiusScale else normalRadiusScale,
                    fillPaint)
        }
    }

    private fun drawPreviewWatchTicks(
            canvas: Canvas,
            cx: Float,
            cy: Float,
            radius: Float,
            baseStroke: Float,
            progressColor: Int,
            count: Int,
            emphasizeEvery: Int,
            normalLength: Float,
            emphasizedLength: Float,
            normalWidth: Float,
            emphasizedWidth: Float,
            startDegrees: Float = -90f,
            sweepDegrees: Float = 360f
    ) {
        val outerRadius = radius - baseStroke * 0.25f
        strokePaint.shader = null
        strokePaint.pathEffect = null
        strokePaint.style = Paint.Style.STROKE
        strokePaint.strokeCap = Paint.Cap.ROUND
        val closed = ProgressShape.isClosed(sweepDegrees)
        val divisions = ProgressScale.divisions(count, emphasizeEvery, closed)
        repeat(ProgressScale.markCount(count, emphasizeEvery, closed)) { index ->
            val fraction = ProgressScale.fraction(index, divisions)
            val angle = Math.toRadians((startDegrees + fraction * sweepDegrees).toDouble())
            val emphasized = ProgressScale.isMajor(index, emphasizeEvery)
            val length = if (emphasized) emphasizedLength else normalLength
            strokePaint.strokeWidth = if (emphasized) emphasizedWidth else normalWidth
            strokePaint.color = if (previewMarkIsPlayed(fraction)) {
                progressColor
            } else {
                0x33FFFFFF
            }
            val cosAngle = cos(angle).toFloat()
            val sinAngle = sin(angle).toFloat()
            canvas.drawLine(
                    cx + (outerRadius - length) * cosAngle,
                    cy + (outerRadius - length) * sinAngle,
                    cx + outerRadius * cosAngle,
                    cy + outerRadius * sinAngle,
                    strokePaint)
        }
    }

    /**
     * Rect for one round quick-panel slot, per the selected layout. Mirrors the watch:
     * [com.svartifoss.snfell.watch.view.QuickActionsRowLayout] for arc/grid and
     * `applyHeroSlotEmphasis` for hero.
     */
    private fun previewQuickSlotRect(
            index: Int,
            count: Int,
            geometry: PreviewGeometry,
            centerY: Float,
            buttonWidth: Float,
            buttonHeight: Float,
            gap: Float,
            dp: (Float) -> Float
    ): RectF = when (quickPanelLayout) {
        "fan" -> {
            val middle = (count - 1) / 2f
            val t = if (middle > 0f) (index - middle) / middle else 0f
            val x = geometry.cx + t * dp(60f)
            val y = centerY + dp(18f) * (1f - kotlin.math.abs(t))
            val size = buttonHeight * (.92f + .08f * (1f - kotlin.math.abs(t)))
            RectF(x - size / 2f, y - size / 2f, x + size / 2f, y + size / 2f)
        }
        "orbit" -> {
            val denominator = (count - 1).coerceAtLeast(1)
            val angle = Math.toRadians((205f + index * 130f / denominator).toDouble())
            val orbit = dp(54f)
            val x = geometry.cx + orbit * cos(angle).toFloat()
            val y = geometry.cy + dp(10f) + orbit * sin(angle).toFloat()
            val size = buttonHeight * .9f
            RectF(x - size / 2f, y - size / 2f, x + size / 2f, y + size / 2f)
        }
        "dock" -> {
            val dockWidth = buttonWidth * .84f
            val dockHeight = buttonHeight * .76f
            val x = geometry.cx + (index - (count - 1) / 2f) * (dockWidth + dp(3f))
            val y = centerY + dp(20f)
            RectF(
                    x - dockWidth / 2f, y - dockHeight / 2f,
                    x + dockWidth / 2f, y + dockHeight / 2f)
        }
        "column" -> {
            val columnWidth = buttonWidth * 1.12f
            val columnHeight = buttonHeight * .7f
            val y = centerY + (index - (count - 1) / 2f) * (columnHeight + dp(5f))
            RectF(
                    geometry.cx - columnWidth / 2f, y - columnHeight / 2f,
                    geometry.cx + columnWidth / 2f, y + columnHeight / 2f)
        }
        "split" -> {
            val heroWidth = buttonWidth * 1.18f
            val heroHeight = buttonHeight * 1.25f
            val smallWidth = buttonWidth * .84f
            val smallHeight = buttonHeight * .58f
            if (index == 0) {
                val x = geometry.cx - dp(34f)
                RectF(
                        x - heroWidth / 2f, centerY - heroHeight / 2f,
                        x + heroWidth / 2f, centerY + heroHeight / 2f)
            } else {
                val x = geometry.cx + dp(41f)
                val secondaryCount = (count - 1).coerceAtLeast(1)
                val y = centerY + (index - (secondaryCount + 1) / 2f) * (smallHeight + dp(5f))
                RectF(
                        x - smallWidth / 2f, y - smallHeight / 2f,
                        x + smallWidth / 2f, y + smallHeight / 2f)
            }
        }
        "diamond" -> {
            val size = buttonHeight * .88f
            val (x, y) = when {
                count == 1 -> geometry.cx to centerY
                count == 2 -> (geometry.cx + if (index == 0) -dp(34f) else dp(34f)) to centerY
                index == 0 -> geometry.cx to (centerY - dp(31f))
                else -> (geometry.cx + if (index == 1) -dp(38f) else dp(38f)) to
                        (centerY + dp(25f))
            }
            RectF(x - size / 2f, y - size / 2f, x + size / 2f, y + size / 2f)
        }
        "carousel" -> {
            val selected = count / 2
            val size = if (index == selected) buttonHeight * 1.28f else buttonHeight * .76f
            val x = geometry.cx + (index - selected) * dp(55f)
            val y = centerY + if (index == selected) 0f else dp(7f)
            RectF(x - size / 2f, y - size / 2f, x + size / 2f, y + size / 2f)
        }
        "triangle" -> {
            val size = buttonHeight * .88f
            val (x, y) = when {
                count <= 2 -> (geometry.cx + (index - (count - 1) / 2f) * dp(60f)) to centerY
                index < 2 -> (geometry.cx + if (index == 0) -dp(32f) else dp(32f)) to
                        (centerY - dp(22f))
                else -> geometry.cx to (centerY + dp(30f))
            }
            RectF(x - size / 2f, y - size / 2f, x + size / 2f, y + size / 2f)
        }
        "stair" -> {
            val size = buttonHeight * .78f
            val t = if (count <= 1) .5f else index / (count - 1f)
            val x = geometry.cx - dp(50f) + dp(100f) * t
            val y = centerY - dp(24f) + dp(48f) * t
            RectF(x - size / 2f, y - size / 2f, x + size / 2f, y + size / 2f)
        }
        "grid" -> {
            // Two columns; an odd final row is centred. Cells are wider than in a row because
            // only two of them share the width.
            val cellW = buttonWidth * 1.28f
            val cellH = buttonHeight * 1.16f
            val row = index / 2
            val rowCount = (count + 1) / 2
            val inRow = index % 2
            val itemsInRow = if (row == rowCount - 1 && count % 2 == 1) 1 else 2
            val rowWidth = itemsInRow * cellW + (itemsInRow - 1) * gap
            val x = geometry.cx - rowWidth / 2f + inRow * (cellW + gap) + cellW / 2f
            // Grid grows downwards from a slightly raised first row so both rows stay on screen.
            val y = centerY - dp(14f) + row * (cellH + gap)
            RectF(x - cellW / 2f, y - cellH / 2f, x + cellW / 2f, y + cellH / 2f)
        }
        "hero" -> {
            val heroSize = buttonHeight * 1.5f
            val secondary = buttonHeight * .82f
            val totalWidth = heroSize + (count - 1) * (secondary + gap)
            var x = geometry.cx - totalWidth / 2f
            repeat(index) { x += (if (it == 0) heroSize else secondary) + gap }
            val size = if (index == 0) heroSize else secondary
            RectF(x, centerY - size / 2f, x + size, centerY + size / 2f)
        }
        else -> {
            val x = geometry.cx + (index - (count - 1) / 2f) * (buttonWidth + gap)
            // The arc bows the row downwards, deepest at its centre - the parabolic falloff
            // QuickActionsRowLayout.applyArcOffsets applies.
            val dip = if (quickPanelLayout == "arc" && count > 1) {
                val t = (index - (count - 1) / 2f) / ((count - 1) / 2f)
                dp(16f) * (1f - t * t)
            } else {
                0f
            }
            RectF(
                    x - buttonWidth / 2f,
                    centerY - buttonHeight / 2f + dip,
                    x + buttonWidth / 2f,
                    centerY + buttonHeight / 2f + dip
            )
        }
    }

    /** The "rows" layout: each configured slot as a labelled full-width row. */
    private fun drawPreviewQuickPanelRows(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float,
            buttons: List<Triple<PreviewActionIcon?, Int, Boolean>>,
            centerY: Float,
            accent: Int
    ) {
        val rowWidth = geometry.bounds.width() * .88f
        val rowHeight = dp(44f)
        val spacing = dp(6f)
        val totalHeight = buttons.size * rowHeight + (buttons.size - 1).coerceAtLeast(0) * spacing
        var y = centerY - totalHeight / 2f + rowHeight / 2f

        buttons.forEach { (action, fallbackIcon, active) ->
            val skin = quickSkin(quickPanelStyle, active, row = true, accent = accent)
            val rect = RectF(
                    geometry.cx - rowWidth / 2f, y - rowHeight / 2f,
                    geometry.cx + rowWidth / 2f, y + rowHeight / 2f)
            if (coverPillFor(action) != null) {
                drawCoverPill(canvas, rect, coverPillFor(action)!!, dp)
            } else {
                drawSkin(canvas, rect, skin, dp)
                drawPanelRowIcon(canvas, action, fallbackIcon, rect, dp, 20f, skin)
            }
            y += rowHeight + spacing
        }
    }

    /**
     * The artwork a quick-panel row fills its whole pill with, or null when it draws an ordinary
     * skin and a leading icon.
     *
     * Three conditions, matching the watch: the row's icon is *genuine* cover art (never a
     * launcher icon - `coverArt` is a different question from `tintable`, and conflating them is
     * what once grew an "open app" row's brand mark to album size), the panel is on a Cover style,
     * and the opt-in toggle is on. The underlying thumbnail fetch is itself opt-in, which is why
     * this defaults off rather than following the style alone.
     */
    private fun coverPillFor(action: PreviewActionIcon?): Bitmap? {
        val icon = action ?: return null
        if (!icon.coverArt || !quickPanelShortcutCover) return null
        if (queueStyle !in MiscPreferences.COVER_LIST_STYLES) return null
        return icon.bitmap
    }

    /** Artwork cropped to the pill, under the same scrim the watch applies so a label stays
     *  readable over it. */
    private fun drawCoverPill(canvas: Canvas, rect: RectF, cover: Bitmap, dp: (Float) -> Float) {
        val corner = dp(14f)
        val saved = canvas.save()
        canvas.clipPath(Path().apply { addRoundRect(rect, corner, corner, Path.Direction.CW) })
        drawArtwork(canvas, cover, rect, 255)
        fillPaint.shader = null
        fillPaint.color = ColorUtils.setAlphaComponent(Color.BLACK, 0x66)
        canvas.drawRect(rect, fillPaint)
        canvas.restoreToCount(saved)
    }

    /** Ring geometry, shared by the band and the position mark drawn across it. */
    private class EdgeRingMetrics(
            val radius: Float,
            val stroke: Float,
            val startDegrees: Float,
            val sweepDegrees: Float
    )

    private fun edgeSeekRingMetrics(
            radius: Float,
            dp: (Float) -> Float,
            strokeScale: Float
    ): EdgeRingMetrics {
        val layoutStrokeScale = when (progressLayout) {
            "bold" -> 1.8f
            "double" -> .72f
            else -> 1f
        } * ProgressShape.weightScale(progressWeight)
        return EdgeRingMetrics(
                radius = (radius - when (progressLayout) {
                    "inset" -> dp(7f)
                    "inner" -> dp(17f)
                    "bold", "open_bottom", "open_top", "open_left", "open_right", "double",
                    "top_arc", "bottom_arc" -> dp(1f)
                    else -> 0f
                }).coerceAtLeast(dp(28f)),
                stroke = dp(6f) * strokeScale * layoutStrokeScale,
                startDegrees = when (progressLayout) {
                    "open_bottom" -> 135f
                    "open_top" -> -45f
                    "left_arc" -> 100f
                    "right_arc" -> 80f
                    "open_left" -> 45f
                    "open_right" -> -135f
                    "top_arc" -> 205f
                    "bottom_arc" -> 155f
                    else -> -90f
                },
                sweepDegrees = when (progressLayout) {
                    "open_bottom", "open_top", "open_left", "open_right" -> 270f
                    "left_arc" -> 160f
                    "right_arc" -> -160f
                    "top_arc" -> 130f
                    "bottom_arc" -> -130f
                    else -> 360f
                })
    }

    /**
     * The ring plus, where the setting says so, the tick marking the playback position.
     *
     * The mark is drawn out here rather than inside the style body below, because that body has a
     * `return` in most of its style branches - a mark appended at its end would have appeared on
     * a handful of ring styles and silently not on the rest.
     */
    private fun drawEdgeSeekRing(
            canvas: Canvas,
            cx: Float,
            cy: Float,
            radius: Float,
            dp: (Float) -> Float,
            strokeScale: Float = 1f,
            style: String = progressStyle
    ) {
        drawEdgeSeekRingStyle(canvas, cx, cy, radius, dp, strokeScale, style)
        if (seekMarkerVisible()) {
            drawEdgeSeekMarker(canvas, cx, cy, edgeSeekRingMetrics(radius, dp, strokeScale), dp)
        }
    }

    /**
     * Mirrors `CircularProgressSeekBar.drawSeekOriginMarker`: a radial tick crossing the band, in
     * the palette's tertiary so it stays legible on the ring styles already painted in the primary
     * at that exact radius.
     *
     * The preview never drags, so this always sits on the current position - the resting case,
     * which is precisely the one this setting exists to change.
     */
    private fun drawEdgeSeekMarker(
            canvas: Canvas,
            cx: Float,
            cy: Float,
            metrics: EdgeRingMetrics,
            dp: (Float) -> Float
    ) {
        val angle = Math.toRadians(
                (metrics.startDegrees + progressFraction() * metrics.sweepDegrees).toDouble())
        val cosA = cos(angle).toFloat()
        val sinA = sin(angle).toFloat()
        val half = (metrics.stroke * EDGE_MARKER_LENGTH_SCALE) / 2f
        val ringRadius = metrics.radius - metrics.stroke / 2f
        strokePaint.shader = null
        strokePaint.pathEffect = null
        strokePaint.style = Paint.Style.STROKE
        strokePaint.strokeCap = Paint.Cap.ROUND
        strokePaint.strokeWidth = dp(EDGE_MARKER_WIDTH_DP)
        strokePaint.color = liftedAccent(
                resolveTertiaryTint(progressMode, progressCustom, progressDesaturated))
        canvas.drawLine(
                cx + cosA * (ringRadius - half), cy + sinA * (ringRadius - half),
                cx + cosA * (ringRadius + half), cy + sinA * (ringRadius + half),
                strokePaint)
    }

    /**
     * Whether the resting mark is on screen, mirroring `SeekMarkerVisibility.shouldDraw`.
     *
     * While the row itself is being edited the preview presents whichever state makes the mark
     * visible - the same trick [isPlayingShown] plays for the track-time modes. A control whose
     * preview is blank at the moment you touch it reads as broken, and for the default mode the
     * honest resting answer *is* blank.
     */
    private fun seekMarkerVisible(): Boolean {
        val mode = SeekMarkerVisibility.fromPreference(seekMarker)
        val demonstrating = focusedPreference == "wear_seek_marker"
        val playing = if (demonstrating) {
            mode == SeekMarkerVisibility.ALWAYS || mode == SeekMarkerVisibility.DURING_SEEK
        } else {
            isPlayingShown()
        }
        return SeekMarkerVisibility.shouldDraw(mode, dragging = demonstrating, playing = playing)
    }

    private fun drawEdgeSeekRingStyle(
            canvas: Canvas,
            cx: Float,
            cy: Float,
            radius: Float,
            dp: (Float) -> Float,
            strokeScale: Float,
            style: String
    ) {
        val progressColor = resolveTint(progressMode, progressCustom, progressDesaturated)
        val metrics = edgeSeekRingMetrics(radius, dp, strokeScale)
        val layoutRadius = metrics.radius
        val baseStroke = metrics.stroke
        val layoutStart = metrics.startDegrees
        val layoutSweep = metrics.sweepDegrees
        val ringInset = baseStroke / 2f
        val ringRect = RectF(cx - layoutRadius + ringInset, cy - layoutRadius + ringInset,
                cx + layoutRadius - ringInset, cy + layoutRadius - ringInset)
        val sweep = progressFraction() * layoutSweep

        when (style) {
            "wave" -> {
                val wave = previewProgressWave()
                val line = baseStroke * WavyProgress.RING_SHARE
                val track = WavyProgress.ringTrack(cx, cy, ringRect.width() / 2f, baseStroke,
                        layoutStart, layoutSweep)
                WavyProgress.draw(canvas, track, progressFraction(), line, dp(1f), 0x33FFFFFF,
                        progressColor, strokePaint, previewMeterPath, wave.height, wave.phase)
                if (progressLayout == "double") {
                    // The outer ring's own wave again, as on the watch.
                    val innerWidth = baseStroke * .76f
                    WavyProgress.draw(canvas,
                            WavyProgress.ringTrack(cx, cy, ringRect.width() / 2f - dp(7f),
                                    innerWidth, layoutStart, layoutSweep),
                            progressFraction(), innerWidth * WavyProgress.RING_SHARE, dp(1f),
                            0x33FFFFFF,
                            resolveSecondaryTint(progressMode, progressCustom, progressDesaturated),
                            strokePaint, previewMeterPath, wave.height, wave.phase,
                            WavyProgress.waves(track, line, dp(1f)),
                            WavyProgress.amplitude(line, dp(1f)))
                }
                return
            }
            "minutes" -> {
                ProgressFx.minutes(canvas, ringRect, layoutStart, layoutSweep,
                        progressFraction(), sampleSong.durationMs, baseStroke,
                        progressColor, 0x33FFFFFF, strokePaint)
                return
            }
            "hex_cells" -> {
                ProgressFx.hexCells(canvas, ringRect.centerX(), ringRect.centerY(),
                        ringRect.width() / 2f, layoutStart, layoutSweep, progressFraction(),
                        baseStroke * .7f, progressColor, 0x33FFFFFF, strokePaint,
                        previewMeterPath)
                return
            }
            "watch_dots_60" -> {
                drawPreviewWatchDots(
                        canvas, cx, cy, layoutRadius, baseStroke, progressColor,
                        startDegrees = layoutStart, sweepDegrees = layoutSweep)
                if (progressLayout == "double") {
                    drawPreviewWatchDots(
                            canvas, cx, cy, layoutRadius - dp(7f), baseStroke * .76f,
                            resolveSecondaryTint(
                                    progressMode, progressCustom, progressDesaturated),
                            startDegrees = layoutStart, sweepDegrees = layoutSweep)
                }
                return
            }
            "watch_ticks_60" -> {
                drawPreviewWatchTicks(
                        canvas, cx, cy, layoutRadius, baseStroke, progressColor,
                        count = 60,
                        emphasizeEvery = 5,
                        normalLength = baseStroke * 0.58f,
                        emphasizedLength = baseStroke * 0.95f,
                        normalWidth = baseStroke * 0.17f,
                        emphasizedWidth = baseStroke * 0.29f,
                        startDegrees = layoutStart,
                        sweepDegrees = layoutSweep)
                if (progressLayout == "double") {
                    val innerWidth = baseStroke * .76f
                    drawPreviewWatchTicks(
                            canvas, cx, cy, layoutRadius - dp(7f), innerWidth,
                            resolveSecondaryTint(
                                    progressMode, progressCustom, progressDesaturated),
                            count = 60,
                            emphasizeEvery = 5,
                            normalLength = innerWidth * .58f,
                            emphasizedLength = innerWidth * .95f,
                            normalWidth = innerWidth * .17f,
                            emphasizedWidth = innerWidth * .29f,
                            startDegrees = layoutStart,
                            sweepDegrees = layoutSweep)
                }
                return
            }
            "hour_segments_12" -> {
                drawPreviewWatchTicks(
                        canvas, cx, cy, layoutRadius, baseStroke, progressColor,
                        count = 12,
                        emphasizeEvery = 1,
                        normalLength = baseStroke,
                        emphasizedLength = baseStroke,
                        normalWidth = baseStroke * 0.4f,
                        emphasizedWidth = baseStroke * 0.4f,
                        startDegrees = layoutStart,
                        sweepDegrees = layoutSweep)
                if (progressLayout == "double") {
                    val innerWidth = baseStroke * .76f
                    drawPreviewWatchTicks(
                            canvas, cx, cy, layoutRadius - dp(7f), innerWidth,
                            resolveSecondaryTint(
                                    progressMode, progressCustom, progressDesaturated),
                            count = 12,
                            emphasizeEvery = 1,
                            normalLength = innerWidth,
                            emphasizedLength = innerWidth,
                            normalWidth = innerWidth * .4f,
                            emphasizedWidth = innerWidth * .4f,
                            startDegrees = layoutStart,
                            sweepDegrees = layoutSweep)
                }
                return
            }
            "ticks_24" -> {
                drawPreviewWatchTicks(
                        canvas, cx, cy, layoutRadius, baseStroke, progressColor,
                        count = 24,
                        emphasizeEvery = 6,
                        normalLength = baseStroke * .75f,
                        emphasizedLength = baseStroke * 1.35f,
                        normalWidth = baseStroke * .25f,
                        emphasizedWidth = baseStroke * .48f,
                        startDegrees = layoutStart,
                        sweepDegrees = layoutSweep)
                if (progressLayout == "double") {
                    val innerWidth = baseStroke * .76f
                    drawPreviewWatchTicks(
                            canvas, cx, cy, layoutRadius - dp(7f), innerWidth,
                            resolveSecondaryTint(
                                    progressMode, progressCustom, progressDesaturated),
                            count = 24,
                            emphasizeEvery = 6,
                            normalLength = innerWidth * .75f,
                            emphasizedLength = innerWidth * 1.35f,
                            normalWidth = innerWidth * .25f,
                            emphasizedWidth = innerWidth * .48f,
                            startDegrees = layoutStart,
                            sweepDegrees = layoutSweep)
                }
                return
            }
            "beads" -> {
                drawPreviewWatchDots(
                        canvas, cx, cy, layoutRadius, baseStroke, progressColor,
                        count = 24,
                        emphasizeEvery = 6,
                        normalRadiusScale = .34f,
                        emphasizedRadiusScale = .58f,
                        startDegrees = layoutStart,
                        sweepDegrees = layoutSweep)
                if (progressLayout == "double") {
                    drawPreviewWatchDots(
                            canvas, cx, cy, layoutRadius - dp(7f),
                            baseStroke * .76f,
                            resolveSecondaryTint(progressMode, progressCustom, progressDesaturated),
                            count = 24,
                            emphasizeEvery = 6,
                            normalRadiusScale = .34f,
                            emphasizedRadiusScale = .58f,
                            startDegrees = layoutStart,
                            sweepDegrees = layoutSweep)
                }
                return
            }
        }

        // Mirrors the watch's RingStyle branches (CircularProgressSeekBar.onDraw) at preview
        // scale - keep the two in sync when adding ring styles.
        strokePaint.pathEffect = null
        strokePaint.shader = null
        var fillWidth = baseStroke
        var trackWidth = baseStroke
        var fillCap = Paint.Cap.ROUND
        var trackCap = Paint.Cap.BUTT
        when (style) {
            "dashed" -> {
                strokePaint.pathEffect = DashPathEffect(
                        floatArrayOf(baseStroke * 1.9f, baseStroke * 1.5f), 0f)
                fillCap = Paint.Cap.BUTT
            }
            "dots" -> {
                strokePaint.pathEffect = DashPathEffect(
                        floatArrayOf(0.01f, baseStroke * 2.6f), 0f)
                trackCap = Paint.Cap.ROUND
            }
            "hairline" -> {
                fillWidth = baseStroke * 0.45f
                trackWidth = baseStroke * 0.3f
            }
            "comet" -> {
                trackWidth = baseStroke * 0.5f
            }
            "double" -> {
                fillWidth = baseStroke * .68f
                trackWidth = baseStroke * .5f
            }
            "dash_dot" -> {
                strokePaint.pathEffect = DashPathEffect(
                        floatArrayOf(
                                baseStroke * 2.1f, baseStroke * .82f,
                                .01f, baseStroke * .82f), 0f)
                fillCap = Paint.Cap.ROUND
                trackCap = Paint.Cap.ROUND
            }
            "progress_only" -> trackWidth = 0f
            "glow" -> {
                fillWidth = baseStroke * .78f
                trackWidth = baseStroke * .38f
            }
            "needle" -> {
                fillWidth = baseStroke * .42f
                trackWidth = baseStroke * .26f
            }
            "alternating" -> {
                strokePaint.pathEffect = DashPathEffect(
                        floatArrayOf(baseStroke * 2.2f, baseStroke * .8f), 0f)
                fillCap = Paint.Cap.BUTT
                trackCap = Paint.Cap.BUTT
            }
            "spark" -> {
                fillWidth = baseStroke * .42f
                trackWidth = baseStroke * .24f
            }
        }

        strokePaint.style = Paint.Style.STROKE
        if (trackWidth > 0f) {
            strokePaint.strokeWidth = trackWidth
            strokePaint.strokeCap = trackCap
            strokePaint.color = 0x33FFFFFF
            canvas.drawArc(ringRect, layoutStart, layoutSweep, false, strokePaint)
        }

        if (style == "glow" && sweep > 1f) {
            strokePaint.pathEffect = null
            strokePaint.strokeWidth = fillWidth * 3.2f
            strokePaint.strokeCap = Paint.Cap.ROUND
            strokePaint.color = ColorUtils.setAlphaComponent(progressColor, 0x2E)
            canvas.drawArc(ringRect, layoutStart, sweep, false, strokePaint)
        }

        strokePaint.strokeWidth = fillWidth
        strokePaint.strokeCap = fillCap
        strokePaint.color = progressColor
        // Angular width of the round stroke cap, as a 0..1 shader position. Mirrors
        // CircularProgressSeekBar.capAngleFraction: an unshifted sweep gradient paints that cap
        // with its LAST stop (the shader wraps just below 1.0), which showed up as a mark of the
        // wrong colour at the very start of the bar.
        val ringRadius = ringRect.width() / 2f
        val capFraction = if (ringRadius > 0f) {
            (Math.toDegrees(atan2(fillWidth / 2f, ringRadius).toDouble()).toFloat() / 360f)
                    .coerceIn(0f, 0.25f)
        } else {
            0f
        }
        if (style == "comet") {
            if (sweep > 1f) {
                val shader = SweepGradient(cx, cy,
                        intArrayOf(
                                progressColor and 0x00FFFFFF,
                                progressColor and 0x00FFFFFF,
                                progressColor),
                        floatArrayOf(
                                0f,
                                capFraction,
                                (capFraction + sweep / 360f).coerceAtMost(1f)))
                val rotate = Matrix()
                rotate.setRotate(layoutStart - capFraction * 360f, cx, cy)
                shader.setLocalMatrix(rotate)
                strokePaint.shader = shader
                canvas.drawArc(ringRect, layoutStart, sweep, false, strokePaint)
                strokePaint.shader = null
            }
            val headRad = Math.toRadians((layoutStart + sweep).toDouble())
            val r = ringRect.width() / 2f
            fillPaint.shader = null
            fillPaint.color = progressColor
            canvas.drawCircle(cx + r * cos(headRad).toFloat(),
                    cy + r * sin(headRad).toFloat(), baseStroke * 0.5f, fillPaint)
        } else if (style == "duotone" && sweep > 1f) {
            val secondary = resolveSecondaryTint(
                    progressMode, progressCustom, progressDesaturated)
            val shader = SweepGradient(cx, cy,
                    intArrayOf(progressColor, progressColor, secondary),
                    floatArrayOf(0f, .48f, 1f))
            val rotate = Matrix()
            rotate.setRotate(layoutStart, cx, cy)
            shader.setLocalMatrix(rotate)
            strokePaint.shader = shader
            canvas.drawArc(ringRect, layoutStart, sweep, false, strokePaint)
            strokePaint.shader = null
        } else if (style == "solid" && sweep > 1f && progressGradientEnabled &&
                (ColorHarmony.hueDistance(progressColor, resolveSecondaryTint(progressMode, progressCustom, progressDesaturated)) >= ColorHarmony.MIN_DUOTONE_HUE_GAP ||
                        ColorHarmony.hueDistance(progressColor, resolveTertiaryTint(progressMode, progressCustom, progressDesaturated)) >= ColorHarmony.MIN_DUOTONE_HUE_GAP)) {
            // Mirrors CircularProgressSeekBar's RingStyle.SOLID gradient: a treatment whose
            // secondary/tertiary sit close to the primary hue draws exactly as before (the `else`
            // below), so this is additive rather than a restyle of Normal/Desaturated/Expressive.
            val shader = SweepGradient(cx, cy,
                    intArrayOf(progressColor,
                            progressColor,
                            resolveSecondaryTint(progressMode, progressCustom, progressDesaturated),
                            resolveTertiaryTint(progressMode, progressCustom, progressDesaturated)),
                    floatArrayOf(
                            0f,
                            capFraction,
                            (capFraction + sweep / 360f * 0.5f).coerceAtMost(1f),
                            (capFraction + sweep / 360f).coerceAtMost(1f)))
            val rotate = Matrix()
            rotate.setRotate(layoutStart - capFraction * 360f, cx, cy)
            shader.setLocalMatrix(rotate)
            strokePaint.shader = shader
            canvas.drawArc(ringRect, layoutStart, sweep, false, strokePaint)
            strokePaint.shader = null
        } else if (style == "alternating" && sweep > 1f) {
            val secondary = resolveSecondaryTint(
                    progressMode, progressCustom, progressDesaturated)
            strokePaint.color = secondary
            canvas.drawArc(ringRect, layoutStart, sweep, false, strokePaint)
            strokePaint.pathEffect = DashPathEffect(
                    floatArrayOf(baseStroke * 2.2f, baseStroke * .8f), baseStroke * 3f)
            strokePaint.color = progressColor
            canvas.drawArc(ringRect, layoutStart, sweep, false, strokePaint)
        } else {
            canvas.drawArc(ringRect, layoutStart, sweep, false, strokePaint)
        }

        if (style == "spark" && sweep > .5f) {
            val angle = Math.toRadians((layoutStart + sweep).toDouble())
            val r = ringRect.width() / 2f
            fillPaint.shader = null
            fillPaint.color = progressColor
            canvas.drawCircle(
                    cx + r * cos(angle).toFloat(), cy + r * sin(angle).toFloat(),
                    baseStroke * 1.15f, fillPaint)
        }

        if (style == "double") {
            val inner = RectF(ringRect).apply { inset(baseStroke * 1.35f, baseStroke * 1.35f) }
            val innerColor = resolveSecondaryTint(
                    progressMode, progressCustom, progressDesaturated)
            strokePaint.pathEffect = null
            strokePaint.shader = null
            strokePaint.strokeCap = Paint.Cap.ROUND
            strokePaint.strokeWidth = baseStroke * .42f
            strokePaint.color = 0x24FFFFFF
            canvas.drawArc(inner, layoutStart, layoutSweep, false, strokePaint)
            strokePaint.color = innerColor
            canvas.drawArc(inner, layoutStart, sweep, false, strokePaint)
        }

        if (progressLayout == "double") {
            val inner = RectF(ringRect).apply { inset(dp(7f), dp(7f)) }
            val innerColor = resolveSecondaryTint(
                    progressMode, progressCustom, progressDesaturated)
            strokePaint.pathEffect = null
            strokePaint.shader = null
            strokePaint.strokeCap = Paint.Cap.ROUND
            strokePaint.strokeWidth = baseStroke * .76f
            strokePaint.color = 0x24FFFFFF
            canvas.drawArc(inner, layoutStart, layoutSweep, false, strokePaint)
            strokePaint.color = innerColor
            canvas.drawArc(inner, layoutStart, sweep, false, strokePaint)
        }

        if (style == "needle" && sweep > 0f) {
            val angle = Math.toRadians((layoutStart + sweep).toDouble())
            val outer = ringRect.width() / 2f
            val cosAngle = cos(angle).toFloat()
            val sinAngle = sin(angle).toFloat()
            strokePaint.pathEffect = null
            strokePaint.strokeWidth = baseStroke * .38f
            strokePaint.strokeCap = Paint.Cap.ROUND
            strokePaint.color = progressColor
            canvas.drawLine(
                    cx + (outer - baseStroke * 2.2f) * cosAngle,
                    cy + (outer - baseStroke * 2.2f) * sinAngle,
                    cx + (outer + baseStroke * .35f) * cosAngle,
                    cy + (outer + baseStroke * .35f) * sinAngle,
                    strokePaint)
        }
        strokePaint.pathEffect = null
        strokePaint.shader = null
    }

    /**
     * The inset the Classic block's `BoxInsetLayout` leaves on every edge.
     *
     * Its 14.6447% round-screen inset yields the central inscribed square; rectangular screens
     * instead retain the 30dp XML margin. (The old fixed .80 diameter approximated neither and made
     * the preview's wrap/sizing decision differ before any text was drawn.)
     *
     * Shared with the Matejdro face rather than given a value of its own, which is the correction
     * to how that face first shipped: `music_screen_text_margin` is 30dp in `values` but **0dp** in
     * `values-round`, so on a round watch the original laid its bands out inside this inset and
     * nothing else. Adding 30dp on top of it is what made every line come out smaller than the
     * face being reproduced.
     */
    private fun classicTextInset(geometry: PreviewGeometry, dp: (Float) -> Float): Float =
            if (geometry.round) {
                maxOf(geometry.bounds.width(), geometry.bounds.height()) *
                        CLASSIC_ROUND_BOX_INSET_FRACTION
            } else {
                dp(CLASSIC_SQUARE_TEXT_MARGIN_DP)
            }

    /**
     * The four quadrant hint icons and the awake clock, shared by both View faces.
     *
     * Extracted rather than copied when the Matejdro face arrived: it reproduces this chrome
     * exactly (the icons *are* the original's control surface), and a second copy here is the
     * drift WatchPreviewParityTest exists to catch, only between two miniatures rather than
     * between a miniature and its face.
     */
    /**
     * The 2017 original: matejdro's WearMusicCenter, the app this one is a fork of.
     *
     * Shares Classic's chrome outright - the quadrant hints and the clock are drawn by the same
     * function - because on the watch it *is* the Classic View presentation. The one thing it
     * composes differently is the text, and that difference is the whole face: artist and title as
     * two proportional bands filling the screen, each line sized to fill its own band, where
     * Classic centres a wrap-content block. Everything else the original looked like reaches this
     * miniature as ordinary preference values, through FaceScopedPreferences.MATEJDRO_DEFAULTS.
     */
    private fun drawMatejdroPlayer(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        drawClassicQuadrantChrome(canvas, geometry, dp)

        // The same block Classic uses, measured on both axes: this face divides that area into
        // bands rather than centring a group inside it, so it needs the height as well.
        val inset = classicTextInset(geometry, dp)
        val textWidth = (geometry.bounds.width() - inset * 2f).coerceAtLeast(1f)
        val areaTop = geometry.bounds.top + inset
        val cx = geometry.cx

        // The elapsed readout defaults off here - the original had none - but it is a setting, and
        // switching it back on puts a third child in the watch's block. That child is
        // wrap_content, so the layout gives it its height *before* the weights divide what is
        // left; the bands therefore shrink rather than the row overflowing them.
        val timeVisible = trackTimeVisible()
        val timeSize = trackTimeTypographySpec.scaled(dp(CLASSIC_TRACK_TIME_SP))
        val timeGap = dp(4f)
        var timeLineH = 0f
        var timeAscent = 0f
        if (timeVisible) {
            textPaint.typeface = trackTimeTypeface(fontRegular)
            textPaint.letterSpacing = trackTimeTypographySpec.trackingEm
            textPaint.textSize = timeSize
            val metrics = textPaint.fontMetrics
            timeLineH = metrics.descent - metrics.ascent
            timeAscent = metrics.ascent
            resetTrackTextPaint()
        }
        val timeBlock = if (timeVisible) timeGap + timeLineH else 0f
        val areaHeight =
                (geometry.bounds.height() - inset * 2f - timeBlock).coerceAtLeast(1f)
        val artistBand = areaHeight * MATEJDRO_ARTIST_BAND_FRACTION
        val titleBand = areaHeight - artistBand

        val artistVisible = showTrackArtist || !isPlayingShown()
        val artistText = if (isPlayingShown()) {
            // The artist case, which the watch's OutlineTextView carries on this face too.
            artistTypographySpec.case.apply(displayArtist())
        } else {
            context.getString(R.string.preview_playback_stopped)
        }
        // The source mark defaults off on this face (the original had none), but it is a setting
        // like any other, so the band still makes room for it when it is switched back on.
        val hasSourceGlyph = artistVisible && showSourceIcon && sourceGlyph != null
        if (artistVisible) {
            val plan = planClassicArtist(
                    artistText,
                    textWidth,
                    hasSourceGlyph,
                    dp,
                    maxSizeOverride = dp(MATEJDRO_TEXT_MAX_SP),
                    minSizeOverride = dp(MATEJDRO_TEXT_MIN_SP),
                    maxHeight = artistBand)
            // The original set textStyle only on its title - see
            // FaceGeometry.Matejdro.ARTIST_DESIGNED_BOLD, which the watch reads at the same point.
            val typeface = artistTypeface(bold = FaceGeometry.Matejdro.ARTIST_DESIGNED_BOLD)
            textPaint.typeface = typeface
            textPaint.letterSpacing = artistTypographySpec.trackingEm
            textPaint.textSize = plan.size
            textPaint.textAlign = Paint.Align.CENTER
            val metrics = textPaint.fontMetrics
            val lineH = metrics.descent - metrics.ascent
            val blockH = plan.lines.size * lineH
            // Centred inside its own band, which is what a weighted LinearLayout child with
            // gravity=center does on the watch.
            var y = areaTop + (artistBand - blockH) / 2f
            val rawColor = classicArtist(classicBand(geometry, y, y + blockH))
            textPaint.color = artistAlpha(rawColor)
            val sourceDiameter = plan.size * CLASSIC_SOURCE_ICON_SIZE_ARTIST_FACTOR *
                    sourceIconTypographySpec.scale
            val sourceGap = plan.size * CLASSIC_SOURCE_ICON_END_MARGIN_ARTIST_FACTOR
            val widestLine = if (plan.marquee || plan.lines.size > 1) {
                plan.labelWidth
            } else {
                plan.lines.maxOfOrNull { textPaint.measureText(it) } ?: 0f
            }
            val groupWidth = widestLine + if (hasSourceGlyph) sourceDiameter + sourceGap else 0f
            // Aligned inside the band and clamped to the glass at this band's own depth, the same
            // way the Classic miniature moves its artist row - this face offers the alignment
            // control (its two bands already fill the text area, so the vertical one is not
            // offered and its band never moves).
            val artistLine = blockLine(
                    Paint.Align.CENTER, cx, textWidth, top = y, bottom = y + blockH)
            val groupLeft = when (artistLine.align) {
                Paint.Align.LEFT -> artistLine.x
                Paint.Align.RIGHT -> artistLine.x - groupWidth
                else -> artistLine.x - groupWidth / 2f
            }
            val labelCx = if (hasSourceGlyph) {
                groupLeft + sourceDiameter + sourceGap + widestLine / 2f
            } else {
                groupLeft + widestLine / 2f
            }
            if (hasSourceGlyph) {
                drawSourceGlyph(
                        canvas, groupLeft + sourceDiameter / 2f, y + blockH / 2f,
                        sourceDiameter, rawColor)
            }
            // Plate and outline, as OutlineTextView draws them on the watch (the shadow is already
            // on the paint from artistTypeface). Bare text here left both effects out.
            if (plan.marquee) {
                drawTrackTextBackdrop(canvas, artistBackdropSpec, artistText, labelCx,
                        y - metrics.ascent)
            } else {
                plan.lines.forEachIndexed { index, line ->
                    drawTrackTextBackdrop(canvas, artistBackdropSpec, line, labelCx,
                            y - metrics.ascent + index * lineH)
                }
            }
            withTrackTextOutline(artistOutlineSpec) {
                if (plan.marquee) {
                    drawMarqueeText(canvas, artistText, labelCx, y - metrics.ascent, plan.labelWidth)
                } else {
                    plan.lines.forEachIndexed { index, line ->
                        canvas.drawText(line, labelCx, y - metrics.ascent + index * lineH, textPaint)
                    }
                }
            }
            resetTrackTextPaint()
        }

        if (showTrackTitle) {
            val plan = planMatejdroTitle(textWidth, titleBand, dp)
            textPaint.typeface = titleTypeface(bold = true)
            textPaint.letterSpacing = titleTypographySpec.trackingEm
            textPaint.textSize = plan.size
            textPaint.textAlign = Paint.Align.CENTER
            val metrics = textPaint.fontMetrics
            val lineH = metrics.descent - metrics.ascent
            val blockH = plan.lines.size * lineH
            val y = areaTop + artistBand + (titleBand - blockH) / 2f
            textPaint.color = classicTitle(classicBand(geometry, y, y + blockH))
            val titleLine = blockLine(
                    Paint.Align.CENTER, cx, textWidth, top = y, bottom = y + blockH)
            textPaint.textAlign = titleLine.align
            plan.lines.forEachIndexed { index, line ->
                drawTrackTextBackdrop(canvas, titleBackdropSpec, line, titleLine.x,
                        y - metrics.ascent + index * lineH)
            }
            withTrackTextOutline(titleOutlineSpec) {
                if (plan.marquee) {
                    drawMarqueeText(
                            canvas,
                            plan.lines.first(),
                            middleOf(titleLine.align, titleLine.x, titleLine.width),
                            y - metrics.ascent,
                            titleLine.width)
                    textPaint.textAlign = titleLine.align
                } else {
                    plan.lines.forEachIndexed { index, line ->
                        canvas.drawText(line, titleLine.x, y - metrics.ascent + index * lineH,
                                textPaint)
                    }
                }
            }
            resetTrackTextPaint()
        }

        if (timeVisible) {
            val timeTop = areaTop + areaHeight + timeGap
            drawTrackTimeText(
                    canvas,
                    timeText(),
                    cx,
                    timeTop - timeAscent,
                    dp(CLASSIC_TRACK_TIME_SP),
                    Color.WHITE,
                    fontRegular)
        }

        drawBottomChrome(canvas, cx, geometry.cy, geometry.radius, dp, "matejdro")
    }

    /**
     * [planTitle] under the extra ceiling of a fixed band height.
     *
     * The watch reaches the same answer by stepping the size down until the wrapped block fits
     * both the width and the band; see [MATEJDRO_BAND_FIT_STEPS] for why this corrects
     * proportionally instead. The mode is still the user's - a marquee title scrolls here exactly
     * as it does on Classic - because the band is the composition and the mode is the setting.
     */
    private fun planMatejdroTitle(
            availWidth: Float,
            bandHeight: Float,
            dp: (Float) -> Float
    ): TitlePlan {
        val floor = MATEJDRO_TEXT_MIN_SP
        var ceiling = MATEJDRO_TEXT_MAX_SP
        var plan = planTitle(
                availWidth,
                dp(ceiling),
                dp(floor),
                smartFallsBackToMarquee = true,
                maxLines = FaceGeometry.Matejdro.TITLE_MAX_LINES)
        repeat(MATEJDRO_BAND_FIT_STEPS) {
            textPaint.typeface = titleTypeface(bold = true)
            textPaint.letterSpacing = titleTypographySpec.trackingEm
            textPaint.textSize = plan.size
            val metrics = textPaint.fontMetrics
            val blockH = plan.lines.size * (metrics.descent - metrics.ascent)
            resetTrackTextPaint()
            if (blockH <= bandHeight || ceiling <= floor) return plan
            // Line height scales with text size, so the ratio is the correction. The margin keeps
            // a value that lands exactly on the boundary from needing another pass.
            ceiling = (ceiling * (bandHeight / blockH) * .98f).coerceAtLeast(floor)
            plan = planTitle(
                    availWidth,
                    dp(ceiling),
                    dp(floor),
                    smartFallsBackToMarquee = true,
                    maxLines = FaceGeometry.Matejdro.TITLE_MAX_LINES)
        }
        return plan
    }

    private fun drawClassicQuadrantChrome(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        val cx = geometry.cx
        val cy = geometry.cy
        val radius = geometry.radius
        val theme = screenThemeSpec()
        // Quadrant hints are visual affordances only; the four touch zones remain unchanged on
        // the watch. The visual style theme only changes how these icon glyphs are drawn -
        // opacity and size - never their position, color or the surrounding chrome.
        val iconAlpha = (theme.iconAlpha * 255).toInt().coerceIn(0, 255)
        val iconSize = dp(24f * theme.iconScale)
        val edge = dp(4f)
        fun hint(quadrant: Int, iconRes: Int, x: Float, y: Float) {
            drawActionIcon(
                    canvas, quadrantIcons[quadrant], iconRes,
                    x, y, iconSize,
                    CoverInk.of(Color.WHITE, playerGround()?.band(TextAreas.zone(quadrant))),
                    iconAlpha
            )
        }
        // Clock: near the top like the watch's ambient_clock (15sp, ~5dp below the very top),
        // shown when Always-show-time is on (which also hides the top quadrant icon), or forced
        // on while a clock preference is being edited so its effect is visible.
        if (alwaysShowTime || clockPreviewForced()) {
            drawFaceClock(canvas, cx, cy - radius, dp)
        } else if (playerControlsVisible) {
            hint(ScreenQuadrant.TOP, commonR.drawable.action_volume_up,
                    cx, cy - radius + edge + iconSize / 2f)
        }
        if (playerControlsVisible) {
            hint(ScreenQuadrant.BOTTOM, commonR.drawable.action_volume_down,
                    cx, cy + radius - edge - iconSize / 2f)
            hint(ScreenQuadrant.LEFT, commonR.drawable.action_skip_prev,
                    cx - radius + edge + iconSize / 2f, cy)
            hint(ScreenQuadrant.RIGHT, commonR.drawable.action_skip_next,
                    cx + radius - edge - iconSize / 2f, cy)
        }
    }

    private fun drawClassic(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        val cx = geometry.cx
        val cy = geometry.cy
        val radius = geometry.radius
        drawClassicQuadrantChrome(canvas, geometry, dp)

        val classicTextWidth =
                (geometry.bounds.width() - 2f * classicTextInset(geometry, dp)).coerceAtLeast(1f)
        drawClassicTextBlock(
                canvas,
                cx,
                cy,
                classicTextWidth,
                dp)

        drawBottomChrome(canvas, cx, cy, radius, dp, "classic")
    }

    /**
     * Draws the [artist, title, time] block exactly like the watch's centered LinearLayout:
     * tight stacking (title directly under artist, time 4dp below the title), the whole block
     * vertically centered on the screen, font padding excluded, at the watch's sp sizes
     * (16 / 40-46 / 13). The title itself follows the synced text mode (see [planTitle]).
     */
    /**
     * How far a centred metadata block has to slide for the *title's* own centre to land on the
     * middle of the screen instead of the block's.
     *
     * The watch's twin of this is `TitleAnchoredMetadata` for the Compose faces and
     * `applyClassicTitleAnchor` for the View one; all three compute the same distance, which is
     * why it is one expression here rather than three sprinkled through the branches. Zero
     * whenever the title is hidden: there is then nothing to anchor, and shifting by half the
     * block would push a lone artist line off the centre for no reason.
     *
     * @param titleTop the title's own offset inside the block - zero where the title leads
     *   (Poster, Studio), the height of everything above it where it does not (Classic).
     */
    private fun titleAnchorShift(
            totalH: Float,
            titleTop: Float,
            titleH: Float,
            titleVisible: Boolean
    ): Float = if (titleCentered && titleVisible) {
        totalH / 2f - (titleTop + titleH / 2f)
    } else {
        0f
    }

    private fun drawClassicTextBlock(
            canvas: Canvas,
            cx: Float,
            cy: Float,
            textWidth: Float,
            dp: (Float) -> Float
    ) {
        // 46/25 are CLASSIC_TITLE_MAX_SP / CLASSIC_TITLE_MIN_SP, the exact pair the watch hands
        // OutlineTextView.enableSmartWordSizing. That one floor serves both the single-line
        // shrink and the wrap-limit search there, so the preview must not use a second, lower
        // wrap floor of its own - it let the preview shrink past what the wrist will ever draw.
        val plan = planTitle(
                textWidth,
                dp(CLASSIC_TITLE_MAX_SP),
                dp(CLASSIC_TITLE_MIN_SP),
                smartFallsBackToMarquee = true
        )

        val artistVisible = showTrackArtist || !isPlayingShown()
        val classicArtistText = if (isPlayingShown()) {
            // OutlineTextView carries the artist case on the watch; this block draws its own text
            // rather than going through drawArtistLine, so it has to apply it itself.
            artistTypographySpec.case.apply(displayArtist())
        } else {
            context.getString(R.string.preview_playback_stopped)
        }
        // The View image sibling stays beside the status text too: the source image is the last
        // playing app's icon, not a playback-state indicator. It is absent only when no icon was
        // sent (or the user disabled it), exactly as the watch's ImageView is.
        val hasClassicSourceGlyph = artistVisible && showSourceIcon && sourceGlyph != null
        val artistPlan = if (artistVisible) {
            planClassicArtist(classicArtistText, textWidth, hasClassicSourceGlyph, dp)
        } else {
            null
        }
        // The View layout's identity artist face is bold, just like the title. Passing false
        // made the preview use a regular typeface even when the watch kept the original bold one.
        val classicArtistTypeface = artistTypeface(bold = true)
        textPaint.typeface = classicArtistTypeface
        textPaint.letterSpacing = artistTypographySpec.trackingEm
        textPaint.textSize = artistPlan?.size ?: artistTypographySpec.scaled(dp(CLASSIC_ARTIST_MAX_SP))
        val artistFm = textPaint.fontMetrics
        val artistLineH = artistFm.descent - artistFm.ascent
        val artistH = (artistPlan?.lines?.size ?: 0) * artistLineH

        val classicTitleTypeface = titleTypeface(bold = true)
        textPaint.typeface = classicTitleTypeface
        textPaint.letterSpacing = titleTypographySpec.trackingEm
        textPaint.textSize = plan.size
        val titleFm = textPaint.fontMetrics
        val titleLineH = titleFm.descent - titleFm.ascent
        val titleH = plan.lines.size * titleLineH

        val timeVisible = trackTimeVisible()
        textPaint.typeface = trackTimeTypeface(fontRegular)
        textPaint.letterSpacing = trackTimeTypographySpec.trackingEm
        val timeSize = trackTimeTypographySpec.scaled(dp(CLASSIC_TRACK_TIME_SP))
        textPaint.textSize = timeSize
        val timeFm = textPaint.fontMetrics
        val timeLineH = timeFm.descent - timeFm.ascent
        val timeGap = dp(4f)
        resetTrackTextPaint()

        val titleVisible = showTrackTitle
        val totalH = artistH +
                (if (titleVisible) titleH else 0f) +
                (if (timeVisible) timeGap + timeLineH else 0f)
        // The watch moves this block with gravity on a BoxInsetLayout child, so the three anchors
        // are the inscribed square's top edge, the screen's middle and the square's bottom edge.
        // The title anchor is a Follow-only refinement: once the user has grounded or raised the
        // block, where its title's centre falls is no longer what they asked to control.
        val geometry = geometryFor(cx, cy)
        val classicInset = classicTextInset(geometry, dp)
        var y = when (textBlockPosition) {
            TextBlockPosition.TOP -> (frameGeometry?.bounds?.top ?: (cy - totalH / 2f)) +
                    classicInset
            TextBlockPosition.BOTTOM ->
                (frameGeometry?.bounds?.bottom ?: (cy + totalH / 2f)) - classicInset - totalH
            TextBlockPosition.MIDDLE -> cy - totalH / 2f
            TextBlockPosition.FOLLOW -> cy - totalH / 2f +
                    titleAnchorShift(totalH, artistH, titleH, titleVisible)
        }

        // Artist (or the "Playback Stopped" status in the plain ink while paused).
        if (artistPlan != null) {
            textPaint.typeface = classicArtistTypeface
            textPaint.letterSpacing = artistTypographySpec.trackingEm
            textPaint.textSize = artistPlan.size
            textPaint.textAlign = Paint.Align.CENTER
            val rawArtistColor = classicArtist(classicBand(geometry, y, y + artistH))
            // textArtist's alpha remains in effect for status copy on the watch, while its sibling
            // ImageView uses only the independent source-icon opacity. Keep those two axes apart.
            textPaint.color = artistAlpha(rawArtistColor)
            val sourceDiameter = artistPlan.size * CLASSIC_SOURCE_ICON_SIZE_ARTIST_FACTOR *
                    sourceIconTypographySpec.scale
            val sourceGap = artistPlan.size * CLASSIC_SOURCE_ICON_END_MARGIN_ARTIST_FACTOR
            val widestLine = if (artistPlan.marquee || artistPlan.lines.size > 1) {
                artistPlan.labelWidth
            } else {
                artistPlan.lines.maxOfOrNull { textPaint.measureText(it) } ?: 0f
            }
            val groupWidth = widestLine + if (hasClassicSourceGlyph) sourceDiameter + sourceGap else 0f
            // The glyph and the name travel together, exactly as the watch's `classic_artist_row`
            // gravity moves the pair rather than the label alone. Measured at this row's own
            // depth, which is what stopped the name being cut off by the bezel when the block was
            // lined up against an edge.
            val artistBand = blockLine(
                    Paint.Align.CENTER, cx, textWidth, top = y, bottom = y + artistH)
            val groupLeft = when (artistBand.align) {
                Paint.Align.LEFT -> artistBand.x
                Paint.Align.RIGHT -> artistBand.x - groupWidth
                else -> artistBand.x - groupWidth / 2f
            }
            val labelCx = if (hasClassicSourceGlyph) {
                groupLeft + sourceDiameter + sourceGap + widestLine / 2f
            } else {
                groupLeft + widestLine / 2f
            }
            if (hasClassicSourceGlyph) {
                drawSourceGlyph(
                        canvas,
                        groupLeft + sourceDiameter / 2f,
                        y + artistH / 2f,
                        sourceDiameter,
                        rawArtistColor)
            }
            // The three text effects, as OutlineTextView draws them on the watch: the plate behind
            // each line, then the outline pass and the fill, the shadow riding the paint. This
            // block used to draw bare text, so none of the six effects showed on Classic or
            // Matejdro - the default face - while the watch drew all of them.
            if (!artistShadowSpec.isNone) applyTrackTextShadow(artistShadowSpec)
            if (artistPlan.marquee) {
                drawTrackTextBackdrop(canvas, artistBackdropSpec, classicArtistText, labelCx,
                        y - artistFm.ascent)
            } else {
                artistPlan.lines.forEachIndexed { index, line ->
                    drawTrackTextBackdrop(canvas, artistBackdropSpec, line, labelCx,
                            y - artistFm.ascent + index * artistLineH)
                }
            }
            withTrackTextOutline(artistOutlineSpec) {
                if (artistPlan.marquee) {
                    drawMarqueeText(
                            canvas,
                            classicArtistText,
                            labelCx,
                            y - artistFm.ascent,
                            artistPlan.labelWidth)
                } else {
                    artistPlan.lines.forEachIndexed { index, line ->
                        canvas.drawText(line, labelCx, y - artistFm.ascent + index * artistLineH,
                                textPaint)
                    }
                }
            }
            resetTrackTextPaint()
            y += artistH
        }

        // Title (as many lines as the text mode allows, or scrolling in marquee mode).
        if (titleVisible) {
            textPaint.typeface = classicTitleTypeface
            textPaint.letterSpacing = titleTypographySpec.trackingEm
            textPaint.color = classicTitle(classicBand(geometry, y, y + titleH))
            textPaint.textSize = plan.size
            val titleBand = blockLine(
                    Paint.Align.CENTER, cx, textWidth, top = y, bottom = y + titleH)
            textPaint.textAlign = titleBand.align
            // Shadow, plate and outline, as for the artist above.
            if (!titleShadowSpec.isNone) applyTrackTextShadow(titleShadowSpec)
            val titleTop = y
            plan.lines.forEachIndexed { index, line ->
                drawTrackTextBackdrop(canvas, titleBackdropSpec, line, titleBand.x,
                        titleTop - titleFm.ascent + index * titleLineH)
            }
            withTrackTextOutline(titleOutlineSpec) {
                if (plan.marquee) {
                    drawMarqueeText(
                            canvas,
                            plan.lines.first(),
                            middleOf(titleBand.align, titleBand.x, titleBand.width),
                            titleTop - titleFm.ascent,
                            titleBand.width)
                    // drawMarqueeText leaves the paint centred; the fill pass needs the line's own.
                    textPaint.textAlign = titleBand.align
                } else {
                    plan.lines.forEachIndexed { index, line ->
                        canvas.drawText(line, titleBand.x,
                                titleTop - titleFm.ascent + index * titleLineH, textPaint)
                    }
                }
            }
            y = titleTop + (if (plan.marquee) 1 else plan.lines.size) * titleLineH
            resetTrackTextPaint()
            textPaint.textAlign = Paint.Align.CENTER
        }

        // Track time, 4dp below the title.
        if (timeVisible) {
            y += timeGap
            val timeBand = blockLine(
                    Paint.Align.CENTER, cx, textWidth, top = y, bottom = y + timeLineH)
            drawTrackTimeText(
                    canvas,
                    timeText(),
                    timeBand.x,
                    y - timeFm.ascent,
                    dp(CLASSIC_TRACK_TIME_SP),
                    Color.WHITE,
                    fontRegular,
                    align = timeBand.align)
        }
    }

    /** True while a clock preference is being edited, so the player preview shows the clock even
     *  when Always-show-time is off - the same "force the surface visible while editing it" trick
     *  the mini buttons use. */
    private fun clockPreviewForced(): Boolean = focusedPreference?.startsWith("wear_clock_") == true

    /**
     * The clock's typeface: its own [MiscPreferences.WEAR_CLOCK_FONT] choice when set, otherwise
     * WEAR_FONT, mirroring the watch's `NowPlayingFaceState.clockFont`. The clock is chrome, not
     * track text.
     *
     * Goes through [WatchFontCatalog] rather than keeping its own copy of the key->typeface map:
     * the copy that used to live here had already fallen behind by five fonts (Bebas Neue,
     * Playfair, Space Grotesk, Orbitron, Caveat all rendered as plain Google Sans in the preview
     * while the watch drew them correctly).
     */
    private fun clockTypeface(
            spec: WatchTypography.TextSpec = WatchTypography.IDENTITY_TEXT
    ): Typeface? {
        val key = WatchTypography.clockFontKey(wearClockFontKey, wearFontKey)
        sceneTypeface(key, spec, says = ::previewClockText)?.let { return it }
        if (WatchTypography.isFlexFont(key)) {
            return flexPreviewTypeface(
                    spec,
                    if (wearClockFontKey == WatchTypography.FLEX_FONT_KEY) {
                        clockFlexAxesSpec
                    } else {
                        flexAxesSpec
                    })
        }
        val base = WatchFontCatalog.typefaceFor(context, key) ?: fontRegular
        // bold = false: the clock's identity weight is normal, unlike the classic title's.
        return styledPreviewTypeface(base, bold = false, spec = spec)
    }

    /**
     * The typeface for song lyrics, mirroring the watch's `NowPlayingFaceState.lyricFont`.
     *
     * Both sides resolve through [WatchTypography.lyricsFontKey], so the preview cannot disagree
     * with the wrist about a choice the user just made - the same class of drift the note on
     * [clockTypeface] records.
     *
     * These are the song's words, not the track's title.
     */
    private fun lyricTypeface(): Typeface? {
        val key = WatchTypography.lyricsFontKey(wearLyricsFontKey, wearFontKey)
        if (WatchTypography.isFlexFont(key)) {
            return flexPreviewTypeface(
                    titleTypographySpec,
                    if (wearLyricsFontKey == WatchTypography.FLEX_FONT_KEY) {
                        lyricsFlexAxesSpec
                    } else {
                        flexAxesSpec
                    })
        }
        return WatchFontCatalog.typefaceFor(context, key) ?: fontRegular
    }

    /**
     * Typeface for an elapsed/total readout. The `follow` default preserves the caller's authored
     * face typeface, while an explicit choice applies the track-time weight/slant and gives Flex
     * its own variable-font instance just as the watch does. A scene was drawn with its time in
     * the theme's font, so there that is what the default follows.
     */
    private fun trackTimeTypeface(
            fallback: Typeface?,
            bold: Boolean = false
    ): Typeface? {
        val chosen = WatchTypography.trackTimeFontKey(wearTrackTimeFontKey)
        val key = chosen ?: wearFontKey.takeIf { sceneLine != null }
        if (key == null && trackTimeTypographySpec.isIdentity) return fallback
        if (key != null) sceneTypeface(key, trackTimeTypographySpec, says = ::timeText)?.let { return it }
        if (WatchTypography.isFlexFont(key)) {
            return flexPreviewTypeface(trackTimeTypographySpec,
                    if (chosen == null) flexAxesSpec else trackTimeFlexAxesSpec)
        }
        val base = if (key == null) {
            fallback
        } else {
            WatchFontCatalog.typefaceFor(context, key) ?: fallback
        }
        return styledPreviewTypeface(base, bold, trackTimeTypographySpec)
    }

    /** What a time readout's y names: its baseline, or the middle or the end of its line box, which
     *  is how the watch's layouts place it. */
    private enum class TimeAnchor { BASELINE, CENTER, BOTTOM }

    /** Draws one elapsed/total readout with the same relative typography contract as the watch. */
    private fun drawTrackTimeText(
            canvas: Canvas,
            text: String,
            x: Float,
            y: Float,
            designedTextSize: Float,
            designedColor: Int,
            fallback: Typeface? = fontRegular,
            bold: Boolean = false,
            /**
             * Resolved by the caller through `blockLine` where the block can be moved.
             *
             * Null means *leave the shared paint's alignment alone*, which is not the same as
             * centring it: Frame's header time and Chat's timestamp both set `Paint.Align.RIGHT`
             * before calling and place their x on that assumption, so a default of centre here
             * would silently shift both of them into the elements beside them.
             */
            align: Paint.Align? = null,
            anchor: TimeAnchor = TimeAnchor.BASELINE,
            tabularFigures: Boolean = false,
            /** The spacing the face set the time in, in em. It gives way to the user's own. */
            designedTracking: Float = 0f
    ) {
        textPaint.typeface = trackTimeTypeface(fallback, bold)
        // The time has no shadow on the watch, and the line drawn before it can leave one here.
        textPaint.clearShadowLayer()
        textPaint.textSize = trackTimeTypographySpec.scaled(designedTextSize)
        textPaint.letterSpacing =
                if (trackTimeTypographySpec.trackingEm == 0f) designedTracking
                else trackTimeTypographySpec.trackingEm
        val restoreAlign = textPaint.textAlign
        val restoreFeatures = textPaint.fontFeatureSettings
        if (tabularFigures) textPaint.fontFeatureSettings = "tnum"
        if (align != null) textPaint.textAlign = align
        val baseline = when (anchor) {
            TimeAnchor.BASELINE -> y
            TimeAnchor.CENTER -> y - (textPaint.ascent() + textPaint.descent()) / 2f
            TimeAnchor.BOTTOM -> y - textPaint.descent()
        }
        val ink = lineOnCover(designedColor, x, baseline, textPaint.measureText(text), CoverInk.Size.SMALL)
        textPaint.color = ColorUtils.setAlphaComponent(
                ink, trackTimeTypographySpec.applyAlpha(Color.alpha(ink)))
        canvas.drawText(text, x, baseline, textPaint)
        if (align != null) textPaint.textAlign = restoreAlign
        if (tabularFigures) textPaint.fontFeatureSettings = restoreFeatures
        // This Paint is shared by all preview drawings. Tracking cannot leak into the next line.
        resetTrackTextPaint()
    }

    /** Mirrors MainActivity.resolveClock: opacity-baked ARGB from the color-mode pref, with
     *  dynamic choosing black or white over the top-centre strip of the composed backdrop. */
    private fun resolveClock(): CoverInk.Letters {
        val letters = when (clockColorMode) {
            // Only the album colour is corrected - it is the one derived rather than chosen.
            // Mirrors MainActivity.adaptedClockAlbumColor.
            "album" -> clockAlbumAccent().let { base ->
                when {
                    !clockAdaptiveContrast -> CoverInk.Letters(base)
                    face !in SceneFaces.KEYS -> TextAreas.clock(face, base, ::clockBand)
                    else -> CoverInk.Letters(clockBand()
                            ?.let { AdaptiveTextContrast.adapt(base, it, Legibility.TEXT) } ?: base)
                }
            }
            "custom" -> CoverInk.Letters(parseHexOrNull(clockCustomColor) ?: Color.WHITE)
            "dynamic" -> TextAreas.clock(
                    face, clockBand()?.let(Legibility::inkOver) ?: Color.WHITE, ::clockBand)
            else -> FixedInk.of(clockColorMode)?.let { CoverInk.Letters(it) }
                    ?: TextAreas.clock(face, Color.WHITE, ::clockBand)
        }
        val chosen = letters.at(clockOpacity.coerceIn(10, 100) / 100f)
        return letters.copy(
                ink = sceneLine?.takeIf { it.part == SceneLine.Part.CLOCK }?.clockIn(chosen) ?: chosen)
    }

    private fun drawSmallClock(
            canvas: Canvas,
            x: Float,
            y: Float,
            dp: (Float) -> Float,
            alpha: Float = 1f,
            sizeSp: Float = CLASSIC_CLOCK_SP,
            /** What a panel with a ground of its own has behind the clock. */
            ground: BackdropBand? = null
    ) {
        textPaint.style = Paint.Style.FILL
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.typeface = clockTypeface(clockTypographySpec)
        textPaint.letterSpacing = clockTypographySpec.trackingEm
        val (clock, shadowed) = resolveClock()
        if (shadowed && ground == null) {
            textPaint.setShadowLayer(CoverInk.SHADOW_BLUR_DP * previewDpScale, 0f, 0f, CoverInk.SHADOW)
        }
        val resolved = clock.let {
            if (ground == null) it
            else ColorUtils.setAlphaComponent(WindowColors.onGround(it, ground), Color.alpha(it))
        }
        textPaint.color = ColorUtils.setAlphaComponent(
                resolved,
                (Color.alpha(resolved) * alpha).toInt().coerceIn(0, 255)
        )
        // FaceClock and the classic ambient_clock are both authored at 15sp. Queue passes its
        // own 16sp curved-clock size. The miniature used a stale 13dp value for both.
        textPaint.textSize = dp(clockTypographySpec.scaled(sizeSp))
        val time = previewClockText()
        canvas.drawText(time, x, y, textPaint)
        // textPaint is shared across the whole preview; leaving the clock's tracking on it would
        // silently space out whatever draws next.
        resetTrackTextPaint()
    }

    /**
     * Canvas positions text by baseline while Compose's [FaceClock] positions its Text's layout
     * box. Convert the shared 5dp layout top using the configured clock font metrics instead of
     * passing a guessed baseline (the former 24dp anchor placed the miniature clock too low).
     */
    private fun drawFaceClock(
            canvas: Canvas,
            x: Float,
            screenTop: Float,
            dp: (Float) -> Float
    ) {
        textPaint.typeface = clockTypeface(clockTypographySpec)
        textPaint.textSize = dp(clockTypographySpec.scaled(CLASSIC_CLOCK_SP))
        val baseline = screenTop + dp(CLASSIC_CLOCK_TOP_PADDING_DP) - textPaint.fontMetrics.ascent
        drawSmallClock(canvas, x, baseline, dp)
    }

    /**
     * Uses the real wall clock for an interactive preview, except for the isolated moderation
     * thumbnail where a fixed value prevents personal device state from leaving the phone.
     */
    private fun previewClockText(): String {
        if (moderationPreviewMode) return MODERATION_PREVIEW_CLOCK
        val pattern = if (android.text.format.DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm"
        return java.text.SimpleDateFormat(pattern, java.util.Locale.getDefault())
                .format(java.util.Date())
    }

    /** The moderation bitmap must not vary with a device's current animation phase. */
    private fun previewAnimationTimeMillis(): Long =
            if (moderationPreviewMode) 0L else SystemClock.uptimeMillis()

    private data class PreviewMiniGeometry(
            val compact: Boolean,
            val pillWidth: Float,
            val pillHeight: Float,
            val gap: Float,
            val iconSize: Float,
            val totalWidth: Float,
            val rowBottom: Float,
            val curved: Boolean,
            val glanceRow: TransportRow.MiniRow?
    )

    /** Resolves the same count-aware geometry used by Wear. Classic keeps its metadata centered;
     *  the shortcut row therefore adapts to two/three buttons while retaining readable 40/36dp
     *  controls, and clamps
     *  legacy wide shapes to the usable screen chord instead of forcing the text out of place. */
    private fun previewMiniGeometry(
            iconCount: Int,
            cy: Float,
            radius: Float,
            dp: (Float) -> Float
    ): PreviewMiniGeometry {
        val compact = face != "classic"
        var baseW = if (compact) 46f else 52f
        var baseH = if (compact) 38f else 42f
        when (buttonsShape) {
            in MiniButtonCorners.EQUAL_ASPECT -> {
                baseW = if (compact) 38f else 42f
                baseH = if (compact) 38f else 42f
            }
            "pill_wide_small", "rounded_rect_small" ->
                baseW = if (compact) 56f else 62f
            "pill_wide_medium", "rounded_rect_medium" ->
                baseW = if (compact) 66f else 72f
            "pill_wide_large", "rounded_rect_large" ->
                baseW = if (compact) 76f else 82f
            "pill_wide_xlarge" -> baseW = if (compact) 86f else 92f
        }

        val gapDp: Float
        val iconDp: Float
        if (!compact) {
            val contentWidthDp = radius * 2f / dp(1f).coerceAtLeast(0.01f)
            val equalAspectShape = buttonsShape in MiniButtonCorners.EQUAL_ASPECT
            when {
                iconCount >= 3 -> {
                    baseH = minOf(baseH, 40f)
                    gapDp = 12f
                    val maxRowWidth = minOf(contentWidthDp * 0.84f, 164f)
                            .coerceAtLeast(108f)
                    val maxButtonWidth = ((maxRowWidth - gapDp * 2f) / 3f)
                            .coerceAtLeast(32f)
                    baseW = if (equalAspectShape) baseH else minOf(baseW, maxButtonWidth)
                    iconDp = 26f
                }
                iconCount == 2 -> {
                    baseH = minOf(baseH, 42f)
                    gapDp = 16f
                    val maxRowWidth = minOf(contentWidthDp * 0.78f, 150f)
                            .coerceAtLeast(80f)
                    val maxButtonWidth = ((maxRowWidth - gapDp) / 2f).coerceAtLeast(32f)
                    baseW = if (equalAspectShape) baseH else minOf(baseW, maxButtonWidth)
                    iconDp = 26f
                }
                else -> {
                    gapDp = 12f
                    baseW = minOf(baseW, (contentWidthDp - 12f).coerceAtLeast(30f))
                    iconDp = 24f
                }
            }
        } else {
            gapDp = if (iconCount == 2) 16f else 12f
            iconDp = 24f
        }

        val screenDp = 2f * radius / dp(1f)
        val placement = MiniButtonPlacement.fromPreference(buttonsCurveStyle)
        val round = deviceRound != false
        val glanceRail = face == TransportRow.GLANCE && placement.isRail
        val glanceRow = if (face == TransportRow.GLANCE && !placement.isRail) {
            val withTime = TransportRow.timeRowCounts(iconCount, iconCount, miniButtonsMode,
                    trackTimeMode, placement).isNotEmpty()
            TransportRow.glanceMiniRow(screenDp, iconCount, baseW, baseH, buttonsShape, placement, round, withTime)
        } else null
        val transport = when {
            glanceRow != null -> glanceRow.size
            glanceRail -> TransportRow.glanceRailMiniSize(screenDp, iconCount, placement,
                    TransportRow.MiniSize(baseW, baseH, gapDp), round)
            face in TransportRow.faces -> TransportRow.miniSize(screenDp, iconCount, baseW, baseH, gapDp)
            else -> null
        }
        val iconPadding = when {
            face == TransportRow.GLANCE -> 7f
            iconCount >= 3 -> 5f
            else -> 7f
        }
        val gap = dp(transport?.gap ?: gapDp)
        val pillW = dp(transport?.width ?: baseW)
        val pillH = dp(transport?.height ?: baseH)
        val padding = if (face == TransportRow.GLANCE) minOf(dp(iconPadding), pillH / 5f) else dp(iconPadding)
        val totalWidth = iconCount * pillW + (iconCount - 1) * gap

        val curved = round && buttonsCurveStyle != "flat"
        // Curved rows determine their resting line from one pill; the side buttons then rise
        // along the bezel with a bounded offset. Classic's row width was already count-clamped.
        val halfWidth = if (curved) pillW / 2f else totalWidth / 2f
        val autoMargin = if (!round) {
            dp(16f)
        } else if (radius > halfWidth) {
            radius - sqrt(radius * radius - halfWidth * halfWidth) + dp(6f)
        } else {
            dp(16f)
        }
        return PreviewMiniGeometry(
                compact = compact,
                pillWidth = pillW,
                pillHeight = pillH,
                gap = gap,
                iconSize = if (transport == null) dp(iconDp) else (pillH - 2f * padding).coerceAtLeast(0f),
                totalWidth = totalWidth,
                rowBottom = cy + radius - autoMargin,
                curved = curved,
                glanceRow = glanceRow
        )
    }

    /**
     * Where the configured mini-button row starts - the top of its highest pill - or null when
     * there is no row in the bottom band (none configured, or a rail against the side bezel). The
     * preview's half of the watch's `miniButtonsTopFraction`.
     */
    private fun miniRowTopY(
        miniConfigured: Boolean,
        radius: Float,
        cy: Float,
        dp: (Float) -> Float
    ): Float? {
        if (!miniConfigured) return null
        val icons = activeMiniButtonIcons()
        if (icons.isEmpty()) return null
        val placement = MiniButtonPlacement.fromPreference(buttonsCurveStyle)
        // A rail sits against the side bezel and blocks nothing at the bottom, so the text keeps
        // the height it asked for - the same thing the watch reports through RAIL_TOP_FRACTION.
        if (placement.isRail) return null
        val geometry = previewMiniGeometry(icons.size, cy, radius, dp)
        geometry.glanceRow?.let { return cy - radius + dp(it.top) }
        // The first button of the row sits furthest out, so it is the one raised highest.
        val maxRise = if (!geometry.curved) {
            0f
        } else {
            miniRise(geometry.totalWidth / 2f - geometry.pillWidth / 2f, 0, icons.size,
                    geometry.pillWidth, radius, placement, dp)
        }
        return geometry.rowBottom - geometry.pillHeight - maxRise
    }

    /** The track time under the transport row of Expressive and Material, where the watch's
     *  `centeredTransportTrackTimeOffset` centres it. */
    private fun drawTransportTime(canvas: Canvas, geometry: PreviewGeometry, dp: (Float) -> Float) {
        val chromeTop = curatedChromeTop(geometry, activeMiniButtonIcons().isNotEmpty(), dp)
        drawTrackTimeText(
                canvas, timeText(), geometry.cx,
                geometry.cy + dp(TitleBand.transportTimeOffsetDp(
                        minOf(deviceWidthDp, deviceHeightDp), chromeTop)),
                dp(FaceGeometry.CuratedText.TRANSPORT_TIME_SP), 0xB3FFFFFF.toInt(), fontRegular,
                align = Paint.Align.CENTER, anchor = TimeAnchor.CENTER)
    }

    /** The plain white track time of the layouts that keep the watch's `TrackFooter` defaults,
     *  centred [designed] of the screen below the middle. */
    private fun drawFooterTime(
            canvas: Canvas,
            geometry: PreviewGeometry,
            designed: Float,
            dp: (Float) -> Float,
            /** Where what the face draws in the middle ends - see the watch's `TrackFooter`. */
            subjectBottom: Float
    ) {
        val diameter = geometry.radius * 2f
        val chromeTop = curatedChromeTop(geometry, activeMiniButtonIcons().isNotEmpty(), dp)
        val offset = curatedFooterOffset(designed, chromeTop, diameter, dp)
        val sizeDp = trackTimeTypographySpec.scaled(FaceGeometry.CuratedText.FOOTER_TIME_SP)
        if (TitleBand.timeLiesOn(subjectBottom, offset, sizeDp, min(deviceWidthDp, deviceHeightDp))) {
            textPaint.typeface = trackTimeTypeface(fontRegular, false)
            textPaint.textSize = dp(sizeDp)
            textPaint.letterSpacing = trackTimeTypographySpec.trackingEm
            val halfWidth = textPaint.measureText(timeText()) / 2f + dp(7f)
            textPaint.letterSpacing = 0f
            val halfHeight = dp(sizeDp / 2f + 2f)
            val middle = geometry.cy + diameter * offset
            fillPaint.shader = null
            fillPaint.style = Paint.Style.FILL
            fillPaint.color = 0xA8000000.toInt()
            canvas.drawRoundRect(geometry.cx - halfWidth, middle - halfHeight,
                    geometry.cx + halfWidth, middle + halfHeight, halfHeight, halfHeight, fillPaint)
        }
        drawTrackTimeText(
                canvas, timeText(), geometry.cx,
                geometry.cy + diameter * offset,
                dp(FaceGeometry.CuratedText.FOOTER_TIME_SP), Color.WHITE, fontRegular,
                align = Paint.Align.CENTER, anchor = TimeAnchor.CENTER)
    }

    /** The player's bottom band: the mini-buttons row if it shows, otherwise the awake Up Next
     *  pill when enabled (the watch shows one or the other, never both - see
     *  MainActivity.syncScreenButtonsVisibility) and [drawingFace] is one that draws it
     *  (FaceElements.UP_NEXT_PILL_FACES). It used to draw the pill on every face that called
     *  this, Classic, Matejdro, Carousel and Note among them, none of which draw it on the wrist. */
    private fun drawBottomChrome(
            canvas: Canvas,
            cx: Float,
            cy: Float,
            radius: Float,
            dp: (Float) -> Float,
            drawingFace: String
    ) {
        val drewMiniButtons = drawMiniButtons(canvas, cx, cy, radius, dp)
        if (!drewMiniButtons && showUpNextPill && isPlayingShown() &&
                FaceElements.drawsUpNextPill(drawingFace)) {
            drawAwakeUpNextPill(canvas, cx, cy, radius, dp)
        }
    }

    /** The awake player Up Next pill, honouring the shared Up Next pill style (mirrors the watch's
     *  AwakeUpNextPill, which now reads the resolved colours from the face state). */
    private fun drawAwakeUpNextPill(canvas: Canvas, cx: Float, cy: Float, radius: Float, dp: (Float) -> Float) {
        val chosen = PanelSkins.of(if (upNextPillStyle == "follow") quickPanelStyle else upNextPillStyle)
        val colors = PanelColors(quickPanelAccent(), albumSecondaryAccent(), albumTertiaryAccent())
        val (fill, onColor) = if (chosen != null) {
            Color.TRANSPARENT to chosen.ink(colors)
        } else {
            awakePillColors()
        }
        val width = radius * 2f * .84f
        val height = (radius * 2f * .25f).coerceIn(dp(44f), dp(52f))
        val centerY = cy + radius - dp(14f) - height / 2f
        val rect = RectF(cx - width / 2f, centerY - height / 2f, cx + width / 2f, centerY + height / 2f)
        chosen?.row(SkinPen(dp(1f)).on(canvas), rect, colors)
        if (Color.alpha(fill) > 0) {
            fillPaint.shader = null
            fillPaint.color = fill
            canvas.drawRoundRect(rect, height / 2f, height / 2f, fillPaint)
        }
        if (chosen == null && (upNextPillStyle == "outline_album" || upNextPillStyle == "neon_outline")) {
            strokePaint.shader = null
            strokePaint.pathEffect = null
            strokePaint.style = Paint.Style.STROKE
            strokePaint.strokeWidth = dp(if (upNextPillStyle == "neon_outline") 2.5f else 1.5f)
            strokePaint.color = liftedAccent(albumAccent())
            canvas.drawRoundRect(rect, height / 2f, height / 2f, strokePaint)
        }
        drawIcon(canvas, R.drawable.ic_queue_music,
                rect.left + dp(20f), centerY, dp(20f),
                ColorUtils.setAlphaComponent(onColor, 0xD1), 0xD1)
        // Two lines matching the watch's AwakeUpNextPill: a small "Up Next" label over the track.
        val textLeft = rect.left + dp(37f)
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.typeface = fontBold
        textPaint.textSize = dp(10f)
        textPaint.color = ColorUtils.setAlphaComponent(onColor, 0x99)
        canvas.drawText(context.getString(R.string.quick_panel_default_up_next),
                textLeft, centerY - dp(4f), textPaint)
        textPaint.typeface = titleTypeface(bold = false)
        textPaint.textSize = dp(12f)
        textPaint.color = ColorUtils.setAlphaComponent(onColor, 0xE6)
        val text = ellipsize(
                nextSongTitle() + " · " + nextSongArtist(),
                width - dp(52f))
        canvas.drawText(text, textLeft, centerY + dp(12f), textPaint)
    }

    /** The colours the mini-button styles draw from, matching wear's `miniButtonPalette`: the
     *  theme colour is resolved for the selected face here, since Expressive paints "solid_theme"
     *  as a tonal surface of it and every other face uses it raw. */
    private fun miniButtonPalette(): MiniButtonSurfaces.Palette {
        val themeAccent = if (face == "expressive") {
            PaletteTransforms.tonalSurface(ACCENT_NEUTRAL, 0.74f, 0.40f, 0.92f)
        } else {
            ACCENT_NEUTRAL
        }
        return MiniButtonSurfaces.paletteFor(albumAccent(), themeAccent)
    }

    /**
     * The mini buttons the preview should be showing, or empty when the row is not active for the
     * playback state being previewed.
     *
     * Shared by the bottom row and by a face that hosts the buttons itself, so the two can never
     * disagree about whether there are any. Mirrors hasActiveMiniButtons on the watch: a face with
     * mini buttons off for the current playback state never shows them regardless of what is
     * configured, and the preview's shown state (playing vs paused) picks which toggle.
     *
     * Paused shows them too, as the watch does: its row follows the stopped config while nothing
     * plays (the Watch tab loads that config's icons then - see previewPlayingConfig). This used to
     * return nothing whenever the preview showed a paused track, a rule the watch dropped when the
     * row came back to the idle screen, so "Only while paused" could never be seen here at all.
     */
    private fun activeMiniButtonIcons(): List<PreviewActionIcon> {
        if (!ActivityVisibility.isActive(miniButtonsMode, isPlayingShown())) return emptyList()
        return when {
            miniButtonIcons.isNotEmpty() -> miniButtonIcons
            surface == PreviewSurface.MINI_BUTTONS -> demoMiniButtonIcons
            else -> emptyList()
        }
    }

    private val holeMode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_OUT)

    /** How one mini button is painted: the chosen background style resolved for this face. */
    private class MiniButtonPaint(
            val fill: Int,
            val stroke: Int,
            val strokeWidth: Float,
            val surface: MiniButtonSurfaces.Surface,
            /** What lies behind a button of glass. */
            val behind: GlassBehind?,
            /** The one colour everything has on the always-on screen, or null on the player. */
            val ambientTint: Int? = null,
            /** Takes its shape out of what was drawn, and draws nothing. */
            val isHole: Boolean = false,
            /** The cover under the buttons of a layout that puts them on it. */
            val cover: BackdropBand? = null
    ) {
        val glass: GlassStyle? get() = surface.glass
    }

    /**
     * The style's colours are decided by the shared resolver, not by a copy of the watch's `when`
     * kept in step by hand - which is how this preview came to stroke glow_exp with the un-lifted
     * tone and pick its icon colour on a naive luminance split where the watch used the WCAG
     * crossover. "Follow layout" is the one value with no colour of its own, and is where the
     * per-face neutral skin still applies.
     */
    private fun miniButtonPaint(dp: (Float) -> Float): MiniButtonPaint {
        val neutralSkin = neutralMiniButtonSkin(dp)
        val cover = if (face !in CoverInk.WITH_BUTTONS) null else playerGround()?.band(
                TextAreas.miniButtons(MiniButtonPlacement.fromPreference(buttonsCurveStyle)))
        val buttonSurface = MiniButtonSurfaces.resolve(buttonsBgStyle, miniButtonPalette()).on(cover)
        val neutral = buttonSurface.followsFaceNeutral
        return MiniButtonPaint(
                fill = if (neutral) neutralSkin.fill else buttonSurface.fillArgb,
                stroke = if (neutral) neutralSkin.stroke else buttonSurface.strokeArgb,
                strokeWidth = when {
                    neutral -> neutralSkin.strokeWidth
                    buttonSurface.strokeArgb == Color.TRANSPARENT -> 0f
                    else -> dp(buttonSurface.strokeWidthDp)
                },
                surface = buttonSurface,
                behind = buttonSurface.glass?.let(::behindGlass),
                cover = cover)
    }

    /** The outline of the mini button at [index] in the chosen shape, from the tables the watch reads. */
    private fun drawMiniShape(canvas: Canvas, paint: Paint, rect: RectF, index: Int, dp: (Float) -> Float) {
        MiniButtonForms.of(buttonsShape, index, rect.height())?.let { form ->
            canvas.save()
            canvas.translate(rect.left, rect.top)
            canvas.rotate(form.degrees, form.shape.centerX, form.shape.centerY)
            // The watch draws the whole of a line inside the button.
            val inset = if (paint.style == Paint.Style.STROKE) paint.strokeWidth / 2f else 0f
            canvas.drawPath(Path().apply { addOutline(form.shape, inset) }, paint)
            canvas.restore()
            return
        }
        val corners = MiniButtonCorners.of(buttonsShape, rect.height() / dp(1f))
        if (corners.all { it == corners[0] }) {
            canvas.drawRoundRect(rect, dp(corners[0]), dp(corners[0]), paint)
        } else {
            canvas.drawPath(Path().apply {
                addRoundRect(rect, FloatArray(8) { dp(corners[it / 2]) }, Path.Direction.CW)
            }, paint)
        }
    }

    /** The mini button at [index], centred on ([cx], [cy]) and tilted by [rotation] degrees. */
    private fun drawMiniButton(
            canvas: Canvas,
            icon: PreviewActionIcon,
            index: Int,
            cx: Float,
            cy: Float,
            rotation: Float,
            geometry: PreviewMiniGeometry,
            paint: MiniButtonPaint,
            dp: (Float) -> Float
    ) {
        val rect = RectF(cx - geometry.pillWidth / 2f, cy - geometry.pillHeight / 2f,
                cx + geometry.pillWidth / 2f, cy + geometry.pillHeight / 2f)
        val iconSize = geometry.iconSize
        fillPaint.shader = null
        strokePaint.shader = null
        strokePaint.pathEffect = null
        val glass = paint.glass
        val behind = paint.behind
        if (glass != null && behind != null) {
            drawGlassButton(canvas, "button$index", glass, behind,
                    GlassTint(paint.fill, paint.surface.iconTintArgb ?: Color.WHITE), rect,
                    MiniButtonCorners.of(buttonsShape, rect.height() / dp(1f)), rotation,
                    MiniButtonForms.of(buttonsShape, index, rect.height() / dp(1f)))
        }
        canvas.save()
        canvas.rotate(rotation, cx, cy)
        if (paint.glass == null && paint.fill != Color.TRANSPARENT) {
            fillPaint.style = Paint.Style.FILL
            fillPaint.color = paint.fill
            fillPaint.xfermode = if (paint.isHole) holeMode else null
            drawMiniShape(canvas, fillPaint, rect, index, dp)
            fillPaint.xfermode = null
        }
        if (paint.isHole) {
            canvas.restore()
            return
        }
        if (paint.strokeWidth > 0f) {
            strokePaint.style = Paint.Style.STROKE
            strokePaint.strokeWidth = paint.strokeWidth
            strokePaint.color = paint.stroke
            drawMiniShape(canvas, strokePaint, rect, index, dp)
        }
        iconDst.set(cx - iconSize / 2f, cy - iconSize / 2f,
                cx + iconSize / 2f, cy + iconSize / 2f)
        drawMiniIcon(canvas, icon, paint)
        canvas.restore()
    }

    /** The icon of a mini button in [iconDst], in the colour its surface gives it. */
    private fun drawMiniIcon(canvas: Canvas, icon: PreviewActionIcon, paint: MiniButtonPaint) {
        val ambient = paint.ambientTint
        bitmapPaint.colorFilter = if (ambient != null && !icon.tintable) {
            android.graphics.ColorMatrixColorFilter(AodMiniButtons.iconMatrix(ambient))
        } else {
            (ambient ?: paint.surface.iconColor(icon.tintable, icon.ink, behind = paint.cover))?.let {
                android.graphics.PorterDuffColorFilter(it, android.graphics.PorterDuff.Mode.SRC_IN)
            }
        }
        val alpha = if (ambient != null) AodMiniButtons.ICON_ALPHA * aodIntensity / 100f
                else screenThemeSpec().iconAlpha.takeIf { it > 0f } ?: 1f
        bitmapPaint.alpha = (alpha * 255).toInt().coerceIn(0, 255)
        canvas.drawBitmap(icon.bitmap, null, iconDst, bitmapPaint)
        bitmapPaint.colorFilter = null
        bitmapPaint.alpha = 255
    }

    /** The buttons' group opacity as a layer, or null when they are fully opaque. */
    private fun saveMiniOpacityLayer(canvas: Canvas, cx: Float, cy: Float, radius: Float): Int? =
            if (buttonsOpacity < 100) {
                canvas.saveLayerAlpha(
                        RectF(cx - radius, cy - radius, cx + radius, cy + radius),
                        (buttonsOpacity * 255 / 100).coerceIn(0, 255))
            } else {
                null
            }

    private fun drawMiniButtons(
            canvas: Canvas,
            cx: Float,
            cy: Float,
            radius: Float,
            dp: (Float) -> Float,
            icons: List<PreviewActionIcon> = activeMiniButtonIcons()
    ): Boolean {
        if (icons.isEmpty()) {
            return false
        }
        // A face that hosts the row draws these buttons inside its own composition instead (Chat's
        // circles), so the shared row must not draw them too - the same single-render rule the
        // watch applies. Reported as "no row", which is what reclaims the band.
        if (MiniButtonPlacement.isHostedByFace(face)) {
            return false
        }
        val opacityLayer = saveMiniOpacityLayer(canvas, cx, cy, radius)
        drawMiniButtonRow(canvas, cx, cy, radius, dp, icons, miniButtonPaint(dp))
        opacityLayer?.let(canvas::restoreToCount)
        return true
    }

    /** The row itself, in the place and the shape the theme gives it. */
    private fun drawMiniButtonRow(
            canvas: Canvas,
            cx: Float,
            cy: Float,
            radius: Float,
            dp: (Float) -> Float,
            icons: List<PreviewActionIcon>,
            paint: MiniButtonPaint
    ) {
        val geometry = previewMiniGeometry(icons.size, cy, radius, dp)
        val pillW = geometry.pillWidth
        val pillH = geometry.pillHeight
        val gap = geometry.gap
        val totalWidth = geometry.totalWidth
        val rowBottom = geometry.rowBottom

        val placement = MiniButtonPlacement.fromPreference(buttonsCurveStyle)
        val curveFraction = if (deviceRound == false || !placement.followsCurve) {
            null
        } else {
            placement.tiltFraction
        }
        // The side buttons of a curved bottom row rise along the bezel; the watch takes the highest
        // of them as the row's own top when it decides how far "spread" can push the ends out.
        val rises = FloatArray(icons.size)
        if (curveFraction != null && !placement.isRail && geometry.glanceRow == null) {
            for (i in icons.indices) {
                val dx = -totalWidth / 2f + pillW / 2f + i * (pillW + gap)
                rises[i] = miniRise(dx, i, icons.size, pillW, radius, placement, dp)
            }
        }
        val maxRise = rises.maxOrNull() ?: 0f

        for ((i, icon) in icons.withIndex()) {
            var pillCx = cx - totalWidth / 2f + pillW / 2f + i * (pillW + gap)
            var pillCy = rowBottom - pillH / 2f
            var rotation = 0f
            val glancePosition = geometry.glanceRow?.positions?.get(i)

            // A rail leaves the bottom band entirely, so it replaces the row geometry rather than
            // adjusting it - and returns before the rise/tilt pass, which has nothing to say about
            // a vertical stack. Mirrors MainActivity.applyScreenButtonsRail; the two are kept in
            // step through the shared MiniButtonPlacement rather than by matching `when` blocks,
            // which is how this preview and the watch drifted apart before.
            if (glancePosition != null) {
                pillCx = cx + dp(glancePosition.x)
                pillCy = cy - radius + dp(glancePosition.y)
                rotation = glancePosition.rotation
            } else if (placement.isRail) {
                val onLeft = when (placement.axis) {
                    MiniButtonPlacement.Axis.LEFT_RAIL -> true
                    MiniButtonPlacement.Axis.RIGHT_RAIL -> false
                    else -> MiniButtonPlacement.splitSideIsLeft(i)
                }
                val group = when (placement.axis) {
                    MiniButtonPlacement.Axis.SPLIT_RAILS ->
                        icons.indices.filter {
                            MiniButtonPlacement.splitSideIsLeft(it) == onLeft
                        }
                    else -> icons.indices.toList()
                }
                val slot = group.indexOf(i).coerceAtLeast(0)
                val step = pillH + dp(8f)
                pillCy = cy + if (face == TransportRow.GLANCE) {
                    dp(TransportRow.glanceRailOffsetDp(2f * radius / dp(1f),
                            pillH / dp(1f), 8f, slot, group.size))
                } else {
                    (-(group.size - 1) / 2f + slot) * step
                }
                val dyFromCenter = kotlin.math.abs(pillCy - cy)
                val corner = (dyFromCenter + pillH / 2f).coerceAtMost(radius - 1f)
                val halfExtent = if (deviceRound == false) {
                    radius
                } else {
                    sqrt(radius * radius - corner * corner)
                }
                pillCx = cx + (if (onLeft) -1f else 1f) *
                        (halfExtent - dp(6f) - pillW / 2f)
            } else if (placement.axis == MiniButtonPlacement.Axis.BOTTOM_ROW_SPREAD &&
                    icons.size >= 2 && (i == 0 || i == icons.lastIndex)) {
                // Reach is the chord at the highest point the row reaches, as on the watch - see
                // MainActivity.spreadOffsetsFor. The row there is the pill plus the padding that
                // holds the raised ones, so its middle sits above the lowest pill's.
                val rowPadding = if (curveFraction != null) maxRise + dp(4f) else 0f
                val rowCenterY = rowBottom - (pillH + rowPadding) / 2f - maxRise
                val dyFromCenter = kotlin.math.abs(rowCenterY - cy).coerceAtMost(radius - 1f)
                val halfChord = if (deviceRound == false) {
                    radius
                } else {
                    sqrt(radius * radius - dyFromCenter * dyFromCenter)
                }
                val sign = if (i == 0) -1f else 1f
                val target = cx + sign * (halfChord - dp(6f) - pillW / 2f)
                // Never pull a pill inwards, as on the watch.
                pillCx = if (sign < 0f) minOf(target, pillCx) else maxOf(target, pillCx)
            }

            if (glancePosition == null && curveFraction != null && !placement.isRail) {
                // The watch measures the clearance and the tangent where the row laid the button
                // out, before any spread offset.
                val dx = -totalWidth / 2f + pillW / 2f + i * (pillW + gap)
                pillCy -= rises[i]
                val clamped = dx.coerceIn(-radius + 1f, radius - 1f)
                val tangentRotation = curveFraction *
                        -Math.toDegrees(asin((clamped / radius).toDouble())).toFloat()
                val maxRotation = placement.maxRotationDegrees
                rotation = tangentRotation.coerceIn(-maxRotation, maxRotation)
            }

            drawMiniButton(canvas, icon, i, pillCx, pillCy, rotation, geometry, paint, dp)
        }
    }

    /**
     * How far a button [dx] from the row's middle is raised along the bezel, as the watch raises it:
     * only the extra clearance its outer edge needs, capped, plus 4dp on the outer pair of three.
     */
    private fun miniRise(
            dx: Float,
            index: Int,
            count: Int,
            pillW: Float,
            radius: Float,
            placement: MiniButtonPlacement,
            dp: (Float) -> Float
    ): Float {
        val clamped = dx.coerceIn(-radius + 1f, radius - 1f)
        // Wear calculates clearance from the outer edge of a side pill, not only its centre.
        // Mirroring that here prevents side buttons from drifting lower/clipping.
        val outerDx = if (dx != 0f) {
            dx + (if (dx > 0f) 1f else -1f) * pillW / 2f
        } else {
            clamped
        }.coerceIn(-radius + 1f, radius - 1f)
        val referenceDx = (pillW / 2f).coerceIn(0f, radius - 1f)
        val referenceClearance = radius - sqrt(radius * radius - referenceDx * referenceDx)
        val outerClearance = radius - sqrt(radius * radius - outerDx * outerDx)
        val naturalRise = (outerClearance - referenceClearance)
                .coerceAtLeast(0f) * placement.riseScale
        val baseRise = minOf(naturalRise, dp(placement.maxRiseDp))
        val isOuterOfThree = count == 3 && (index == 0 || index == count - 1)
        return baseRise + if (isOuterOfThree &&
                placement != MiniButtonPlacement.CURVED_EXTREME) dp(4f) else 0f
    }

    /**
     * The Chat face's circles, drawn as the configured mini buttons.
     *
     * The colours come from the same [MiniButtonSurfaces] resolution the shared row uses, so a
     * button previewed inside this face and one previewed in the row cannot look like two
     * different features. "Follow layout" - the default - has no colour of its own, which is what
     * leaves this face's designed accent circle in place until a style is picked. The circle stays
     * a circle whatever the shape preference says, exactly as on the watch: the shape and curve
     * pickers are hidden for this face rather than silently ignored.
     */
    private fun drawChatMiniButtons(
            canvas: Canvas,
            buttons: List<PreviewActionIcon>,
            centerX: (Int) -> Float,
            centerY: (Int) -> Float,
            diameter: Float,
            faceAccent: Int,
            dp: (Float) -> Float
    ) {
        val surface = MiniButtonSurfaces.resolve(buttonsBgStyle, miniButtonPalette())
        val onAccent = if (AdaptiveTextContrast.prefersDarkText(faceAccent)) {
            ColorUtils.setAlphaComponent(Color.BLACK, 0xD1)
        } else {
            Color.WHITE
        }
        val opacityLayer = if (buttonsOpacity < 100) {
            canvas.saveLayerAlpha(
                    RectF(centerX(0) - diameter, centerY(0) - diameter,
                            centerX(buttons.lastIndex) + diameter,
                            centerY(buttons.size / 2) + diameter),
                    (buttonsOpacity * 255 / 100).coerceIn(0, 255))
        } else {
            null
        }
        val iconSize = diameter * .48f
        val glassStyle = surface.glass
        val behind = glassStyle?.let(::behindGlass)
        fillPaint.shader = null
        strokePaint.shader = null
        strokePaint.pathEffect = null
        buttons.forEachIndexed { index, button ->
            val bx = centerX(index)
            val by = centerY(index)
            val fill = if (surface.followsFaceNeutral) faceAccent else surface.fillArgb
            if (glassStyle != null && behind != null) {
                drawGlassButton(canvas, "button$index", glassStyle, behind,
                        GlassTint(fill, surface.iconTintArgb ?: Color.WHITE),
                        RectF(bx - diameter / 2f, by - diameter / 2f,
                                bx + diameter / 2f, by + diameter / 2f))
            } else if (Color.alpha(fill) > 0) {
                fillPaint.color = fill
                canvas.drawCircle(bx, by, diameter / 2f, fillPaint)
            }
            if (!surface.followsFaceNeutral && Color.alpha(surface.strokeArgb) > 0 &&
                    surface.strokeWidthDp > 0f) {
                strokePaint.style = Paint.Style.STROKE
                strokePaint.strokeWidth = dp(surface.strokeWidthDp)
                strokePaint.color = surface.strokeArgb
                canvas.drawCircle(bx, by, diameter / 2f - strokePaint.strokeWidth / 2f,
                        strokePaint)
            }
            val tint = surface.iconColor(button.tintable, button.ink, onAccent, faceAccent)
            iconDst.set(bx - iconSize / 2f, by - iconSize / 2f,
                    bx + iconSize / 2f, by + iconSize / 2f)
            bitmapPaint.colorFilter = tint?.let {
                android.graphics.PorterDuffColorFilter(it, android.graphics.PorterDuff.Mode.SRC_IN)
            }
            canvas.drawBitmap(button.bitmap, null, iconDst, bitmapPaint)
        }
        opacityLayer?.let(canvas::restoreToCount)
        bitmapPaint.colorFilter = null
    }

    /** The size of Chat's circles, which shrink only where a third one needs the room. */
    private fun chatActionDiameter(screen: Float, count: Int, dp: (Float) -> Float): Float = minOf(
            (screen * CHAT_ACTION_DIAMETER_FRACTION).coerceIn(
                    dp(CHAT_ACTION_MIN_DESIGNED_DIAMETER_DP),
                    dp(CHAT_ACTION_MAX_DESIGNED_DIAMETER_DP)),
            (screen * (1f - CHAT_SIDE_PADDING_FRACTION * 2f) -
                    screen * CHAT_ACTION_GAP_FRACTION * (count - 1)) / count
    ).coerceAtLeast(dp(CHAT_ACTION_MIN_DIAMETER_DP))

    /** Chat's circles, where the watch has them on the player and the always-on screen alike. */
    private fun chatCircles(
            geometry: PreviewGeometry, count: Int, dp: (Float) -> Float
    ): ChatThread.Circles {
        val screen = geometry.radius * 2f
        val unit = dp(1f)
        return ChatThread.circles(
                screen / unit, count, chatActionDiameter(screen, count, dp) / unit,
                screen * CHAT_ACTION_GAP_FRACTION / unit, geometry.round)
    }

    private data class MiniButtonSkin(
            val fill: Int,
            val stroke: Int = Color.TRANSPARENT,
            val strokeWidth: Float = 0f
    )

    /** Mirrors wear's neutralMiniButtonBackground: the "glass" pill is independent of the
     *  selected face (the user's choice, not layout-dictated), adapting only to the explicit
     *  ScreenTheme setting. */
    private fun neutralMiniButtonSkin(dp: (Float) -> Float): MiniButtonSkin = when (screenTheme) {
        "minimal", "amoled" -> MiniButtonSkin(Color.TRANSPARENT, 0x66FFFFFF, dp(1f))
        "contrast" -> MiniButtonSkin(Color.BLACK, Color.WHITE, dp(2f))
        else -> MiniButtonSkin(0x28FFFFFF)
    }

    // --- Expressive face (mirrors wear's ExpressiveFace geometry) ---

    private fun cookieProfile(angleRad: Float, modulation: Float): Float {
        // +PI/2 anchors a lobe crest at 12 o'clock for any lobe count - keep in sync with the
        // wear ExpressiveFace's cookieProfile.
        val angleFromTop = angleRad + (Math.PI / 2.0).toFloat()
        val wave = tanh(COOKIE_SOFTNESS * cos(COOKIE_LOBES * angleFromTop)) / tanh(COOKIE_SOFTNESS)
        return 1f + modulation * wave
    }

    private fun contourPath(cx: Float, cy: Float, radius: Float, modulation: Float, fromDeg: Float, toDeg: Float): Path {
        val path = Path()
        var degrees = fromDeg
        var first = true
        while (degrees <= toDeg) {
            val angleRad = Math.toRadians((degrees - 90f).toDouble()).toFloat()
            val r = radius * cookieProfile(angleRad, modulation)
            val x = cx + r * cos(angleRad)
            val y = cy + r * sin(angleRad)
            if (first) {
                path.moveTo(x, y)
                first = false
            } else {
                path.lineTo(x, y)
            }
            if (degrees == toDeg) break
            degrees = minOf(degrees + 2f, toDeg)
        }
        return path
    }

    /** A temporary outline while editing. The actual icon and its neighbours never resize. */
    private fun drawCenterTouchArea(canvas: Canvas, g: PreviewGeometry, dp: (Float) -> Float) {
        val x = g.cx
        val y = g.cy
        val half = g.radius * centerTouchScale
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val accent = albumAccent()
        paint.color = ColorUtils.setAlphaComponent(accent, 70)
        canvas.drawCircle(x, y, half, paint)
        paint.style = Paint.Style.STROKE
        val stroke = minOf(dp(2f), half)
        paint.strokeWidth = stroke * 2f
        paint.color = if (Legibility.prefersDarkInk(accent)) Color.BLACK else Color.WHITE
        paint.alpha = 166
        canvas.drawCircle(x, y, half - stroke / 2f, paint)
        paint.strokeWidth = stroke
        paint.color = accent
        canvas.drawCircle(x, y, half - stroke / 2f, paint)
    }

    private fun transportLayout(
            kind: String, g: PreviewGeometry, dp: (Float) -> Float, time: String?
    ): TransportRow.Layout {
        val count = activeMiniButtonIcons().size
        val rail = TransportRow.rail(MiniButtonPlacement.fromPreference(buttonsCurveStyle), count)
        val glanceRow = if (kind == TransportRow.GLANCE && count > 0 && rail == null) {
            previewMiniGeometry(count, g.cy, g.radius, dp).glanceRow
        } else null
        val top = glanceRow?.let { g.cy - g.radius + dp(it.top) }
                ?: miniRowTopY(count > 0, g.radius, g.cy, dp)
        val timeWidth = if (time == null) 0f else transportTimeWidth(time, dp)
        return TransportRow.layout(kind, count > 0, internalProgressVisible, time != null, rail,
                min(deviceWidthDp, deviceHeightDp), alwaysShowTime || clockPreviewForced(),
                miniTop = if (top == null) 1f else (top - g.cy + g.radius) / (2f * g.radius),
                headerDp = TransportRow.headerHeight(
                        if (showTrackTitle) titleTypographySpec.scale else 0f,
                        if (showTrackArtist) artistTypographySpec.scale else 0f),
                timeDp = trackTimeTypographySpec.scaled(TransportRow.TIME_LINE_DP),
                timeTextWidthDp = timeWidth, miniTimeLane = glanceRow?.timeLane)
    }

    private fun transportTimeWidth(time: String, dp: (Float) -> Float): Float {
        val restoreFeatures = textPaint.fontFeatureSettings
        textPaint.typeface = trackTimeTypeface(fontRegular, bold = false)
        textPaint.textSize = dp(trackTimeTypographySpec.scaled(TransportRow.TIME_TEXT_SP))
        textPaint.letterSpacing = trackTimeTypographySpec.trackingEm
        textPaint.fontFeatureSettings = "tnum"
        val width = textPaint.measureText(time) / dp(1f)
        textPaint.fontFeatureSettings = restoreFeatures
        resetTrackTextPaint()
        return width + .5f
    }

    /** The previous, play and next buttons of the Glance and KitKat layouts, in their chosen colours. */
    private fun drawTransportButtons(
            canvas: Canvas, g: PreviewGeometry, dp: (Float) -> Float, layout: TransportRow.Layout
    ) {
        val theme = screenThemeSpec()
        if (!playerControlsVisible || theme.iconAlpha <= 0f) return
        TransportRow.glass(face, transportStyle)?.let {
            drawGlassTransport(canvas, g, layout, it)
            return
        }
        val screen = g.radius * 2f
        val sheet = TransportRow.sheet(face, transportStyle)
        sheet?.let { drawTransportSheet(canvas, it, GlassSheet.row(layout, screen / g.dpScale), g.cx, g.cy) }
        val x = g.cx
        fun y(fraction: Float) = g.cy + screen * (fraction - .5f)
        val alpha = (theme.iconAlpha * 255).toInt()
        val rowY = y(layout.controls)
        val side = screen * layout.stepSize
        val stepY = y(layout.stepY)
        val center = screen * layout.centerSize
        val colors = transportColors(face)
        for (direction in intArrayOf(-1, 1)) {
            val buttonX = x + screen * layout.stepX(direction > 0)
            drawRoundButton(canvas, buttonX, stepY, side / 2f, side / 2f, colors.sideFill, colors.sideLine, dp)
            drawStepAction(canvas, direction > 0, buttonX, stepY,
                    side * .5f * theme.iconScale, colors.sideInk, alpha, colors.sideFill)
        }
        if (sheet != null && GlassSheet.holdsPlay(layout)) {
            val solid = center * GlassSheet.PLAY
            val corner = solid * GlassRow.cornerAt(transportOpening())
            fillPaint.shader = null
            fillPaint.style = Paint.Style.FILL
            fillPaint.color = colors.fill
            canvas.drawRoundRect(RectF(x - solid / 2f, rowY - solid / 2f, x + solid / 2f, rowY + solid / 2f),
                    corner, corner, fillPaint)
            drawPlayMark(canvas, isPlayingShown(), x, rowY,
                    solid * GlassSheet.PLAY_ICON * theme.iconScale, colors.ink, alpha, colors.fill)
            return
        }
        drawRoundButton(canvas, x, rowY, center / 2f, center / 2f, colors.fill, colors.line, dp)
        drawPlayMark(canvas, isPlayingShown(), x, rowY,
                center * .5f * theme.iconScale, colors.ink, alpha, colors.fill)
    }

    /** What the playback buttons of [layout] are painted with, as on the watch. */
    private fun transportColors(layout: String): TransportColors {
        val colors = TransportColors.of(layout, transportStyle, albumAccent(),
                listOf(albumSecondaryAccent(), albumTertiaryAccent()),
                resolveTint(progressMode, progressCustom, progressDesaturated))
        // As the watch's `rowColors`. Glass has an ink of its own.
        val glazed = TransportRow.sheet(layout, transportStyle) ?: TransportRow.glass(layout, transportStyle)
        return if (glazed == null) rowGround().row(colors) else colors
    }

    /** A button rounded by half its shorter side. A colour of 0 paints nothing. */
    private fun drawRoundButton(
            canvas: Canvas, cx: Float, cy: Float, halfWidth: Float, halfHeight: Float,
            fill: Int, line: Int, dp: (Float) -> Float
    ) {
        val corner = min(halfWidth, halfHeight)
        val button = RectF(cx - halfWidth, cy - halfHeight, cx + halfWidth, cy + halfHeight)
        fillPaint.shader = null
        fillPaint.style = Paint.Style.FILL
        fillPaint.color = fill
        canvas.drawRoundRect(button, corner, corner, fillPaint)
        if (line == 0) return
        lineOf(line, dp)
        // The whole line lies inside, as Compose draws a border.
        val inset = strokePaint.strokeWidth / 2f
        button.inset(inset, inset)
        canvas.drawRoundRect(button, corner - inset, corner - inset, strokePaint)
    }

    private fun lineOf(color: Int, dp: (Float) -> Float) {
        strokePaint.shader = null
        strokePaint.pathEffect = null
        strokePaint.style = Paint.Style.STROKE
        strokePaint.strokeWidth = dp(TransportColors.LINE_DP)
        strokePaint.color = color
    }

    private fun drawTransportPlayer(
            canvas: Canvas, g: PreviewGeometry, dp: (Float) -> Float, kind: String
    ) {
        val screen = g.radius * 2f
        val time = if (trackTimeVisible()) timeText() else null
        val layout = transportLayout(kind, g, dp, time)
        val x = g.cx
        fun y(fraction: Float) = g.cy + screen * (fraction - .5f)
        if (alwaysShowTime || clockPreviewForced()) drawFaceClock(canvas, x, y(0f), dp)
        val width = screen * layout.headerWidth
        val headerX = x + screen * layout.headerOffset
        val k = if (layout.tile) TransportRow.tileScale(min(deviceWidthDp, deviceHeightDp)) else 1f
        val fit = TitleBand.fitScale(
                bandDp = screen * layout.headerBand / g.dpScale,
                titleLineDp = if (showTrackTitle) 20f * k else 0f, titleScale = titleTypographySpec.scale,
                artistRowDp = if (showTrackArtist) (if (layout.tile) 18f else 15f) * k else 0f,
                artistScale = artistTypographySpec.scale)
        withTextFit(fit) {
            if (showTrackTitle) {
                drawAdaptiveTitle(canvas, headerX,
                        y(layout.header) + dp(if (showTrackArtist) -2f * k else 6f),
                        width, dp(if (layout.tile) 16f * k else 17f),
                        titleAlpha(Color.WHITE), bold = false, minSize = dp(12f), maxLines = 1)
            }
            if (showTrackArtist) {
                drawArtistLine(canvas, displayArtist(), headerX,
                        y(layout.header) + dp(if (showTrackTitle) 14f * k else 4f),
                        width, artistTextColor(), dp(if (layout.tile) 14f * k else 12f), sourceGlyph = true, glyphSize = dp(12f))
            }
        }
        drawTransportButtons(canvas, g, dp, layout)
        if (internalProgressVisible) {
            val barY = y(layout.timeline)
            val barX = x + screen * layout.barOffset
            val half = screen * layout.barWidth / 2f
            val head = barX - half + 2f * half * progressFraction()
            fun ink(designed: Int, size: CoverInk.Size) =
                    onCover(designed, barX - half, barY - dp(4f), barX + half, barY + dp(4f), size)
            val tint = ink(resolveTint(progressMode, progressCustom, progressDesaturated), CoverInk.Size.LARGE)
            fillPaint.color = ink(0x61FFFFFF, CoverInk.Size.FAINT)
            canvas.drawRect(barX - half, barY - dp(.5f), barX + half, barY + dp(.5f), fillPaint)
            fillPaint.color = ColorUtils.setAlphaComponent(tint, 82)
            canvas.drawCircle(head, barY, dp(4f), fillPaint)
            fillPaint.color = tint
            canvas.drawRect(barX - half, barY - dp(.75f), head, barY + dp(.75f), fillPaint)
            canvas.drawCircle(head, barY, dp(2f), fillPaint)
        }
        if (time != null && layout.timeScale > 0f) {
            drawTrackTimeText(canvas, time, x, y(layout.time), dp(TransportRow.TIME_TEXT_SP * layout.timeScale),
                    TransportRow.TIME_COLOR, align = Paint.Align.CENTER, anchor = TimeAnchor.CENTER, tabularFigures = true)
        }
        drawBottomChrome(canvas, x, g.cy, g.radius, dp, kind)
    }

    // --- Glass: controls both apps draw with the same code ---------------------------------------

    private val glassPreview = lazy(LazyThreadSafetyMode.NONE) { GlassPreview() }
    private val glass by glassPreview

    /** What controls of [style] show through them: the backdrop, or one colour on a layout that
     *  covers it with a ground of its own. */
    private fun behindGlass(style: GlassStyle): GlassBehind {
        val ground = ownGround()
        if (ground != null) return glass.behind(style, ground) { GlassBehind.plain(ground) }
        val w = GlassBehind.widthFor(deviceWidthDp)
        val h = composedHeight(w)
        return glass.behind(style, composedKey(w, h)) {
            val picture = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            composeBackdrop(picture)
            val pixels = IntArray(w * h)
            picture.getPixels(pixels, 0, w, 0, 0, w, h)
            picture.recycle()
            GlassBehind(pixels, w, h, w / deviceWidthDp)
        }
    }

    /** Stands for the ground of a layout that covers the backdrop, in the tone the watch takes. */
    private fun ownGround(): Int? = if (face in BackgroundLayerStack.SELF_BACKDROP_FACES) {
        Legibility.withTone(albumAccent(), 30.0)
    } else null

    /** The player without its controls, for a cell that shows one of them in glass. On black there
     *  would be nothing to see through it. */
    private fun drawBehindControls(canvas: Canvas, geometry: PreviewGeometry, dp: (Float) -> Float) {
        val ground = ownGround()
        if (ground == null) {
            drawPlayerBackdrop(canvas, geometry, dp)
            drawBackgroundLayers(canvas, geometry)
            drawCoverFrame(canvas, geometry, face)
        } else {
            fillPaint.shader = null
            fillPaint.color = ground
            canvas.drawRect(geometry.bounds, fillPaint)
        }
    }

    /** One button of glass that fills [rect], turned by [degrees] around its middle. [corners] are in
     *  dp, clockwise from the top left, and a button that is no rectangle has a [form] instead. */
    private fun drawGlassButton(
            canvas: Canvas, name: String, style: GlassStyle, behind: GlassBehind, tint: GlassTint,
            rect: RectF, corners: List<Float> = ROUND_CORNERS, degrees: Float = 0f, form: MiniButtonForm? = null
    ) {
        val screen = geometryFor(rect.centerX(), rect.centerY())
        val halfWidth = rect.width() / screen.dpScale / 2f
        val halfHeight = rect.height() / screen.dpScale / 2f
        val turn = Math.toRadians(degrees.toDouble())
        val c = cos(turn).toFloat()
        val s = sin(turn).toFloat()
        // Its corner goes round the middle with the rest of it.
        val place = GlassPlace(
                (rect.centerX() - screen.bounds.left) / screen.dpScale - halfWidth * c + halfHeight * s,
                (rect.centerY() - screen.bounds.top) / screen.dpScale - halfWidth * s - halfHeight * c,
                degrees)
        val (topLeft, topRight, bottomRight, bottomLeft) = corners
        val shape = form?.shape ?: GlassShape(0f, 0f, 2f * halfWidth, 2f * halfHeight,
                topLeft, topRight, bottomRight, bottomLeft)
        glass.draw(canvas, name, GlassOrder(style, GlassCut(shape), listOf(tint),
                place.turned(form?.degrees ?: 0f, halfWidth, halfHeight)), behind,
                screen.bounds, screen.dpScale)
    }

    /** The sheet of glass that previous, play and next lie on. [cut] is in dp of the round screen around
     *  the middle at [cx], [cy]. */
    private fun drawTransportSheet(canvas: Canvas, look: GlassLook, cut: GlassCut, cx: Float, cy: Float) {
        val screen = geometryFor(cx, cy)
        val tint = GlassTint.sheet(look.tone, albumAccent())
        val place = GlassPlace((cx - screen.radius - screen.bounds.left) / screen.dpScale,
                (cy - screen.radius - screen.bounds.top) / screen.dpScale)
        glass.draw(canvas, "sheet", GlassOrder(look.style, cut, cut.pieces.map { tint }, place),
                behindGlass(look.style), screen.bounds, screen.dpScale)
    }

    /** How far play has turned from a circle into the square it is while the music plays. */
    private fun transportOpening(): Float {
        if (glass.opening.advance(isPlayingShown(), isShown && !moderationPreviewMode,
                        previewAnimationTimeMillis())) {
            transientAnimationActive = true
        }
        return glass.opening.open
    }

    /** Previous, play and next of Glance and KitKat in glass, which part while the music plays and
     *  run together when it pauses. */
    private fun drawGlassTransport(
            canvas: Canvas, g: PreviewGeometry, layout: TransportRow.Layout, look: GlassLook
    ) {
        val playing = isPlayingShown()
        val open = transportOpening()
        val left = g.cx - g.radius
        val top = g.cy - g.radius
        val tints = GlassRowTints(look.tone, albumAccent()).at(open)
        val buttons = GlassRow.buttons(layout, g.radius * 2f / g.dpScale, open)
        val behind = behindGlass(look.style)
        buttons.orders(look.style, tints, GlassPlace((left - g.bounds.left) / g.dpScale,
                (top - g.bounds.top) / g.dpScale)).forEachIndexed { index, order ->
            glass.draw(canvas, "row$index", order, behind, g.bounds, g.dpScale)
        }
        val theme = screenThemeSpec()
        val alpha = (theme.iconAlpha * 255).toInt()
        val half = g.radius * theme.iconScale
        fun x(button: GlassShape) = left + button.centerX * g.dpScale
        fun y(button: GlassShape) = top + button.centerY * g.dpScale
        drawStepAction(canvas, false, x(buttons.previous), y(buttons.previous),
                half * layout.stepSize, tints[0].shownInk, alpha)
        drawStepAction(canvas, true, x(buttons.next), y(buttons.next),
                half * layout.stepSize, tints[2].shownInk, alpha)
        drawPlayMark(canvas, playing, x(buttons.middle), y(buttons.middle),
                half * layout.centerSize, tints[1].shownInk, alpha)
    }

    /** Expressive's cookie in glass. Its body is a circle and only its edge is scalloped. */
    private fun drawGlassCookie(
            canvas: Canvas, look: GlassLook, behind: GlassBehind, tint: GlassTint,
            cx: Float, cy: Float, sizeDp: Float, modulation: Float
    ) {
        val screen = geometryFor(cx, cy)
        val middle = sizeDp / 2f
        fun outline(inset: Float) = contourPath(middle, middle,
                middle / (1f + COOKIE_MODULATION) - inset, modulation, 0f, 360f).apply { close() }
        val place = GlassPlace((cx - screen.bounds.left) / screen.dpScale - middle,
                (cy - screen.bounds.top) / screen.dpScale - middle)
        // The body reaches a little past its own edge, which takes it to the crests.
        val body = GlassCut(GlassShape.circle(middle, middle, middle - 1.2f))
        glass.draw(canvas, "cookie", GlassOrder(look.style, body, listOf(tint), place), behind,
                screen.bounds, screen.dpScale, outline(0f), outline(GlassPane.LINE_WIDTH / 2f))
    }

    // --- Scenes: the layouts both apps draw with the same code -----------------------------------

    private val scenePreview = lazy { ScenePreview(context, ::postInvalidate) }
    private val scenes by scenePreview

    /** The line of a scene being written, or null. */
    private var sceneLine: SceneLine? = null
    private var drawnScene: SceneFace? = null

    /**
     * The font of a text on a scene and on the panels over it, or null on every other layout. It has
     * the weight it is set to, which the other layouts leave at the one its file starts at. Google
     * Sans Flex has controls of its own for that.
     */
    private fun sceneTypeface(
            key: String?, spec: WatchTypography.TextSpec, bold: Boolean = false, says: () -> String
    ): Typeface? {
        val line = sceneLine
        if (line == null && face !in SceneFaces.KEYS || WatchTypography.isFlexFont(key)) return null
        val weight = if (bold && spec.weight == 400) 700 else spec.weight
        val family = key ?: AppSceneFonts.GOOGLE_SANS
        val scene = drawnScene
        val font = if (line == null || scene == null) SceneFont(family, weight, italic = spec.italic)
                else scene.fontOf(line.part, family, weight, spec.italic, line.size)
        return scenes.fonts.typefaceFor(font, line?.text ?: says())
    }

    /** What is on the touch zones of a new install, by [ScreenQuadrant]. */
    private val zoneSamples = intArrayOf(
            commonR.drawable.action_skip_prev, commonR.drawable.action_volume_up,
            commonR.drawable.action_skip_next, commonR.drawable.action_volume_down)

    /** The song and the state a scene is drawn in. */
    private fun sceneMoment(scene: SceneFace): SceneMoment = scenes.now.apply {
        val timed = themeProfile == null && liveDurationMs > 0
        title = songTitle()
        artist = songArtist()
        progress = progressFraction()
        positionMs = if (timed) livePositionMs.coerceAtLeast(0) else samplePositionMs
        durationMs = if (timed) liveDurationMs else sampleSong.durationMs
        playing = isPlayingShown()
        showTitle = showTrackTitle || SceneLine.Part.TITLE in scene.fixed
        showArtist = showTrackArtist
        showTime = scene.drawsTime && trackTimeVisible()
        timeCount = this@WatchPreviewView.timeCount
        acousticStrings = this@WatchPreviewView.acousticStrings
        ground = this@WatchPreviewView.sceneGround
        details = this@WatchPreviewView.sceneDetails
        countdownDrain = this@WatchPreviewView.countdownDrain
        showButtons = playerControlsVisible && screenThemeSpec().iconAlpha > 0f
        next = if (scene.key in SceneFaces.SHOWS_NEXT) scenes.nextOf(sampleNextArt, coverTreatment) else null
        nextTitle = nextSongTitle()
        previousTitle = queuedSong(-1).title
        marks = scenes.marksOf(
                TransportGlyphs.resolve(TransportMark.PLAY, playIconChoice, scene.key),
                TransportGlyphs.resolve(TransportMark.PAUSE, pauseIconChoice, scene.key))
        zoneSamples.forEachIndexed { zone, sample ->
            // Without any icon of the user's, the miniature shows what a new install starts with.
            val icon = quadrantIcons[zone]
            zones[zone] = when {
                icon != null -> scenes.iconOf(zone, icon.bitmap, icon.tintable, icon.ink)
                quadrantIcons.isEmpty() -> scenes.sampleIcon(sample)
                else -> null
            }
        }
        clock = if (alwaysShowTime || clockPreviewForced()) previewClockText() else null
        clockInk = resolveClock().ink
        val triad = globalTriad()
        colors = scenes.colorsOf(triad.primary, triad.secondary, triad.tertiary)
    }

    private fun drawScenePlayer(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float,
            key: String
    ) {
        val face = SceneFaces.of(key) ?: return
        drawnScene = face
        val now = sceneMoment(face)
        val moves = isShown && !moderationPreviewMode
        scenes.clock.advance(previewAnimationTimeMillis(), now.playing, moves)
        now.flow = scenes.clock.flow
        now.seconds = if (moves) scenes.clock.seconds else SAMPLE_SCENE_SECONDS
        now.decorated = moves
        if (moves && (face.scene.speed(now) > 0f || scenes.clock.isEasing(now.playing))) {
            wavePreviewActive = true
        }

        val screen = geometry.radius * 2f
        val background = PlayerBackgroundStyle.fromPreference(artStyle)
        // One that lies on the cover has none where the background hides it.
        val cover = if (!face.drawsCover && background.hidesArtwork) null
                else scenes.coverOf(faceArtwork())
        val song = face.song(now.title, now.artist, cover, now.colors, ScenePreview.scaleOf(screen),
                titleInk = resolvedTitleColor(), artistInk = if (artistColorChosen()) artistTextColor() else null,
                showTitle = now.showTitle, showArtist = now.showArtist, type = sceneTypes(),
                fontRevision = UserFontStore.revision, coverShape = windowShape(key))
        val left = geometry.cx - geometry.radius
        val top = geometry.cy - geometry.radius
        now.deal = scenes.deal
        now.card = null
        scenes.draw(canvas, face.scene, song, left, top, screen, wait = !moves,
                dealt = moves && animated && albumArtFade && animationsEnabled(context),
                nowMs = previewAnimationTimeMillis())
        if (scenes.deal.isMoving) wavePreviewActive = true
        // Cut as a whole, its drawing with it, where it has no window.
        drawCoverFrame(canvas, geometry, key)
        textPaint.style = Paint.Style.FILL
        val timeFamily = WatchTypography.trackTimeFontKey(wearTrackTimeFontKey) ?: wearFontKey
        val (written, ordinary) = scenes.linesOf(face.scene).partition { it.part in face.scene.onCard }
        for (card in scenes.deal.cards) {
            now.card = card
            scenes.drawCard(canvas, left, top, screen)
            for (line in written) {
                val says = card.says(line.part, now)
                scenes.lying(canvas, face.scene, line.part, left, top, screen) {
                    drawSceneLine(canvas, geometry, dp, if (says == null) line else line.copy(text = says), now)
                }
            }
        }
        now.card = null
        for (line in ordinary) scenes.lying(canvas, face.scene, line.part, left, top, screen) {
            drawSceneLine(canvas, geometry, dp, line.timedIn(timeFamily), now)
        }
        face.scene.block(now)?.let {
            scenes.lying(canvas, face.scene, SceneLine.Part.TITLE, left, top, screen) {
                drawSceneBlock(canvas, geometry, dp, it, now)
            }
        }
        if (face.scene.drawsOver) {
            scenes.drawOver(canvas, face.scene, geometry.cx - geometry.radius, geometry.cy - geometry.radius, screen)
        }
        face.scene.buttons?.takeIf { now.showButtons }?.let { drawSceneButtons(canvas, geometry, dp, key, it) }
        drawBottomChrome(canvas, geometry.cx, geometry.cy, geometry.radius, dp, key)
    }

    /** What is chosen for the texts, for a scene that draws some of them by itself. */
    private fun sceneTypes() = SceneTypes(
            countdownArtistPosition = countdownArtistPosition,
            countdownTitlePosition = countdownTitlePosition,
            title = SceneType.of(WatchTypography.titleFontKey(wearTitleFontKey, wearFontKey), titleTypographySpec),
            artist = SceneType.of(WatchTypography.artistFontKey(wearArtistFontKey, wearFontKey), artistTypographySpec),
            time = SceneType.of(WatchTypography.trackTimeFontKey(wearTrackTimeFontKey) ?: wearFontKey,
                    trackTimeTypographySpec),
            clock = SceneType.of(WatchTypography.clockFontKey(wearClockFontKey, wearFontKey), clockTypographySpec))

    /** Play and the pill for previous and next, where a scene has them. */
    private fun drawSceneButtons(
            canvas: Canvas, geometry: PreviewGeometry, dp: (Float) -> Float, key: String, buttons: SceneButtons
    ) {
        val scale = geometry.radius * 2f / SceneMath.SIZE
        fun x(at: Float) = geometry.cx + (at - SceneMath.CENTER) * scale
        fun y(at: Float) = geometry.cy + (at - SceneMath.CENTER) * scale
        val playing = isPlayingShown()
        val colors = transportColors(key)
        val look = TransportRow.glass(key, transportStyle)
        val tints = look?.let { GlassRowTints(it.tone, albumAccent()).at(if (playing) 1f else 0f) }
        val (play, steps) = buttons.play to buttons.steps
        if (look != null && tints != null) {
            val behind = behindGlass(look.style)
            fun piece(name: String, shape: GlassShape, tint: GlassTint) = drawGlassButton(canvas, name,
                    look.style, behind, tint, RectF(x(shape.left), y(shape.top), x(shape.right), y(shape.bottom)))
            piece("steps", steps, tints[0])
            piece("play", play, tints[1])
        } else {
            val sheet = TransportRow.sheet(key, transportStyle)
            if (sheet != null) {
                drawTransportSheet(canvas, sheet, GlassSheet.scene(buttons, scale / geometry.dpScale),
                        geometry.cx, geometry.cy)
            } else drawRoundButton(canvas, x(steps.centerX), y(steps.centerY), steps.width * scale / 2f,
                    steps.height * scale / 2f, colors.sideFill, colors.sideLine, dp)
            drawRoundButton(canvas, x(play.centerX), y(play.centerY), play.half * scale, play.half * scale,
                    colors.fill, colors.line, dp)
        }

        val ink = tints?.get(1)?.shownInk ?: colors.ink
        if (internalProgressVisible) {
            val reach = buttons.ring * scale
            strokePaint.shader = null
            strokePaint.pathEffect = null
            strokePaint.style = Paint.Style.STROKE
            strokePaint.strokeWidth = SceneButtons.RING_WIDTH * scale
            strokePaint.strokeCap = Paint.Cap.ROUND
            strokePaint.color = ColorUtils.setAlphaComponent(ink, (SceneButtons.RING_REST * 255).toInt())
            canvas.drawCircle(x(play.centerX), y(play.centerY), reach, strokePaint)
            strokePaint.color = if (look != null) ink else SceneButtons.heard(colors,
                    resolveTint(progressMode, progressCustom, progressDesaturated))
            canvas.drawArc(RectF(x(play.centerX) - reach, y(play.centerY) - reach,
                    x(play.centerX) + reach, y(play.centerY) + reach),
                    -90f, 360f * progressFraction(), false, strokePaint)
        }
        val theme = screenThemeSpec()
        val alpha = (theme.iconAlpha * 255).toInt()
        drawPlayMark(canvas, playing, x(play.centerX), y(play.centerY),
                buttons.playIcon * scale * theme.iconScale, ink, alpha, colors.fill.takeIf { look == null })
        for (next in listOf(false, true)) {
            drawStepAction(canvas, next, x(buttons.stepX(next)), y(steps.centerY),
                    buttons.stepIcon * scale * theme.iconScale, tints?.get(0)?.ink ?: colors.sideInk, alpha,
                    colors.sideFill.takeIf { look == null })
        }
    }

    private fun alignOf(side: SceneLine.Side): Paint.Align = when (side) {
        SceneLine.Side.START -> Paint.Align.LEFT
        SceneLine.Side.CENTER -> Paint.Align.CENTER
        SceneLine.Side.END -> Paint.Align.RIGHT
    }

    /** Writes one line of a scene with the helpers every other layout's text goes through. */
    private fun drawSceneLine(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float,
            line: SceneLine,
            now: SceneMoment
    ) {
        val spec = when (line.part) {
            SceneLine.Part.TITLE -> titleTypographySpec.takeIf { now.showTitle }
            SceneLine.Part.ARTIST -> artistTypographySpec.takeIf { now.showArtist }
            SceneLine.Part.CLOCK -> clockTypographySpec.takeIf { now.clock != null }
            SceneLine.Part.TIME -> trackTimeTypographySpec.takeIf { now.showTime }
        } ?: return
        val scale = geometry.radius * 2f / SceneMath.SIZE
        val size = dp(line.sizeAt(scale / dp(1f), spec.scale))
        val y = geometry.cy + (line.y - SceneMath.CENTER) * scale
        val width = line.width * scale
        val marked = line.marksPause && !now.playing && !now.isMessage
        // The mark is a part of the line, which begins, ends or has its middle at its place.
        val x = geometry.cx + (line.x - SceneMath.CENTER) * scale + if (!marked) 0f else spec.scaled(size) *
                when (line.side) {
                    SceneLine.Side.START -> 2f * SceneLine.MARK_SHIFT
                    SceneLine.Side.CENTER -> SceneLine.MARK_SHIFT
                    SceneLine.Side.END -> 0f
                }
        val align = alignOf(line.side)
        sceneLine = line
        try {
            when (line.part) {
                SceneLine.Part.TITLE -> drawAdaptiveTitle(
                        canvas, x, y, width, size, titleAlpha(line.color), textOverride = line.text,
                        bold = false, minSize = titleFloor(size), align = align,
                        bottomAnchored = true, maxLines = line.lines)
                SceneLine.Part.ARTIST -> drawArtistLine(
                        canvas, line.text ?: displayArtist(), x, y, width,
                        if (artistColorChosen()) artistTextColor() else line.color, size, align = align)
                SceneLine.Part.CLOCK -> drawSmallClock(canvas, x, y, dp, sizeSp = size / dp(1f))
                SceneLine.Part.TIME -> drawTrackTimeText(
                        canvas, line.text ?: timeText(), x, y, size, line.color, align = align,
                        tabularFigures = true)
            }
            if (marked) {
                val clock = line.part == SceneLine.Part.CLOCK
                val drawn = spec.scaled(size)
                textPaint.typeface = if (clock) clockTypeface(spec) else trackTimeTypeface(fontRegular)
                textPaint.textSize = drawn
                textPaint.letterSpacing = spec.trackingEm
                val written = textPaint.measureText(if (clock) previewClockText() else line.text ?: timeText())
                val left = when (line.side) {
                    SceneLine.Side.START -> x
                    SceneLine.Side.CENTER -> x - written / 2f
                    SceneLine.Side.END -> x - written
                }
                scenes.drawPausedMark(canvas, left - drawn * SceneLine.MARK_BEFORE,
                        y - drawn * SceneLine.MARK_ABOVE, drawn * SceneLine.MARK)
                resetTrackTextPaint()
            }
        } finally {
            sceneLine = null
        }
    }

    /** The title and the artist of a scene that has them in one room. */
    private fun drawSceneBlock(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float,
            block: SceneBlock,
            now: SceneMoment
    ) {
        val scale = geometry.radius * 2f / SceneMath.SIZE
        val title = if (now.showTitle) titleTypographySpec.case.apply(displayTitle()) else null
        val artist = displayArtist().takeIf {
            now.showArtist && it.isNotBlank() && SceneLine.Part.ARTIST !in drawnScene?.pictured.orEmpty()
        }
        if (title == null && artist == null) return
        textPaint.typeface = titleTypeface(bold = false)
        textPaint.letterSpacing = titleTypographySpec.trackingEm
        val written = block.write(title, artist != null, titleTextMode, scale / dp(1f),
                titleTypographySpec.scale, artistTypographySpec.scale) { text, size ->
            textPaint.textSize = MEASURED_TEXT_SIZE
            textPaint.measureText(text) * size / MEASURED_TEXT_SIZE
        }
        fun y(line: Float) = geometry.cy + (line - SceneMath.CENTER) * scale
        val x = geometry.cx + (block.x - SceneMath.CENTER) * scale
        val align = alignOf(block.side)
        if (title != null) {
            drawTitlePlan(canvas,
                    TitlePlan(written.title * scale, written.lines, TitleTextMode.isMarquee(titleTextMode)),
                    x, y(written.titleY), block.width * scale, titleAlpha(block.titleColor), bold = false,
                    lineHeight = written.title * block.leading * scale, align = align, bottomAnchored = true)
        }
        if (artist != null) {
            drawArtistLine(canvas, artist, x, y(written.artistY),
                    block.width * SceneBlock.ARTIST_WIDTH * scale,
                    if (artistColorChosen()) artistTextColor() else block.artistColor,
                    written.artist * scale / artistTypographySpec.scale, align = align)
        }
    }

    private fun drawSceneAod(canvas: Canvas, geometry: PreviewGeometry, key: String, rowTop: Float) {
        val face = SceneFaces.of(key) ?: return
        val now = sceneMoment(face)
        now.deal = scenes.deal
        now.flow = 1f
        now.seconds = 0f
        now.decorated = false
        now.clock = if (aodShowClock) previewClockText() else null
        now.clockNotes = aodClockNotes(key)
        now.showTitle = aodShowTrackInfo && now.showTitle
        now.showArtist = aodShowTrackInfo && showTrackArtist
        now.showProgress = aodShowProgress
        now.ink = resolvedAodTint()
        now.brightness = aodIntensity / 100f
        now.titleFamily = trackTextFontKey(title = true) ?: AppSceneFonts.GOOGLE_SANS
        now.clockFamily = face.aodClockFamily(
                WatchTypography.clockFontKey(wearClockFontKey, wearFontKey) ?: AppSceneFonts.GOOGLE_SANS)
        scenes.drawAlwaysOn(canvas, face.scene, geometry.cx - geometry.radius,
                geometry.cy - geometry.radius, geometry.radius * 2f, rowTop)
    }

    private fun drawExpressive(canvas: Canvas, geometry: PreviewGeometry, dp: (Float) -> Float) {
        val cx = geometry.cx
        val cy = geometry.cy
        val screenTop = cy - geometry.radius
        val clockBottom = if (alwaysShowTime || clockPreviewForced()) {
            drawFaceClock(canvas, cx, screenTop, dp)
            TitleBand.underClock(clockTypographySpec.scale) - 2f
        } else 0f

        drawTextOverControls(canvas, geometry, dp,
                ExpressivePreviewText(min(deviceWidthDp, deviceHeightDp), geometry.round,
                        TransportRow.sheet(TransportRow.EXPRESSIVE, transportStyle) != null, clockBottom),
                titleSp = 16f, titleFloorSp = 12f, titleLineDp = FaceGeometry.Expressive.TITLE_LINE_DP,
                artistSp = 11f, artistRowDp = FaceGeometry.Expressive.ARTIST_ROW_DP,
                glyphDp = FaceGeometry.Expressive.ARTIST_ROW_DP, artistAlpha = 0xFF)

        drawExpressiveTransport(canvas, cx, cy, dp)
        if (trackTimeVisible()) drawTransportTime(canvas, geometry, dp)
        drawBottomChrome(canvas, cx, cy, geometry.radius, dp, "expressive")
    }

    /** The title over the artist, between the clock and the controls of Expressive and Material. */
    private fun drawTextOverControls(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float,
            layout: HangingPreviewText,
            titleSp: Float,
            titleFloorSp: Float,
            titleLineDp: Float,
            artistSp: Float,
            artistRowDp: Float,
            glyphDp: Float,
            artistAlpha: Int
    ) {
        val cx = geometry.cx
        val screenTop = geometry.cy - geometry.radius
        val artistShown = !isPlayingShown() || showTrackArtist
        val titleLine = if (showTrackTitle) titleLineDp else 0f
        val artistLine = if (artistShown) artistRowDp else 0f
        val fit = TitleBand.fitScale(layout.band, titleLine, titleTypographySpec.scale,
                artistLine, artistTypographySpec.scale)
        val iconScale = if (showSourceIcon && sourceGlyph != null) sourceIconTypographySpec.scale else 0f
        val roomFit = layout.fit(titleLine * titleTypographySpec.scale,
                artistLine * maxOf(artistTypographySpec.scale, iconScale))
        withTextFit(minOf(fit, roomFit)) {
            // Compose reserves the artist row first. Measure the actual font before placing the
            // block so the two baselines follow the watch size, including when a row is hidden.
            val width = dp(layout.width)
            val artistHeight = if (artistShown) maxOf(artistLineHeight(dp(artistSp)),
                    if (iconScale > 0f) dp(glyphDp) * sourceIconTypographySpec.scale else 0f) else 0f
            val gap = if (showTrackTitle && artistShown) dp(2f) else 0f
            val title = if (!showTrackTitle) null else planTitle(width, dp(titleSp), dp(titleFloorSp),
                    maxLines = if (artistShown) 1 else TitleBand.lineCeiling(layout.band,
                            titleLine - 2f, titleTypographySpec.scale))
            val titleHeight = if (title == null) 0f else {
                textPaint.typeface = titleTypeface(bold = true)
                textPaint.textSize = title.size
                naturalLineHeight() * title.lines.size
            }
            val heightDp = (titleHeight + gap + artistHeight) / geometry.dpScale
            val top = screenTop + dp(layout.top(heightDp))
            if (title != null) {
                drawTitlePlan(canvas, title, cx, baselineUnder(top), width, titleAlpha(Color.WHITE))
            }
            if (artistShown) {
                artistLineHeight(dp(artistSp))
                val ink = if (isPlayingShown()) artistTextColor() else Color.WHITE
                drawArtistLine(canvas,
                        if (isPlayingShown()) displayArtist() else context.getString(R.string.preview_playback_stopped),
                        cx, baselineUnder(top + titleHeight + gap, artistHeight), width,
                        ColorUtils.setAlphaComponent(ink, artistAlpha),
                        dp(artistSp), sourceGlyph = true, glyphSize = dp(glyphDp))
            }
        }
    }

    /** Expressive's previous, play in its ring and next, around the middle at [cx], [cy]. They are its
     *  one way to play, so Hidden does not take their icons away. */
    private fun drawExpressiveTransport(canvas: Canvas, cx: Float, cy: Float, dp: (Float) -> Float) {
        val accent = albumAccent()
        val theme = screenThemeSpec()
        val alpha = ((theme.iconAlpha.takeIf { it > 0f } ?: 1f) * 255).toInt().coerceIn(0, 255)
        val playing = isPlayingShown()
        val screenDp = min(deviceWidthDp, deviceHeightDp)
        val sideWidth = dp(FaceGeometry.Expressive.sideDp(screenDp))
        val sideHeight = dp(FaceGeometry.Expressive.sideHeightDp(screenDp))
        val sideOffset = dp(FaceGeometry.Expressive.sideOffsetDp(screenDp))
        val cookieDp = CenterTouchSize.cookieDp(screenDp)
        val sheet = TransportRow.sheet(TransportRow.EXPRESSIVE, transportStyle)
        sheet?.let { drawTransportSheet(canvas, it, GlassSheet.expressive(screenDp), cx, cy) }
        val look = TransportRow.glass(TransportRow.EXPRESSIVE, transportStyle)
        val behind = look?.let { behindGlass(it.style) }
        val tints = look?.let { GlassRowTints(it.tone, accent).at(if (playing) 1f else 0f) }
        val colors = transportColors(TransportRow.EXPRESSIVE)
        for (next in listOf(false, true)) {
            val x = cx + if (next) sideOffset else -sideOffset
            val button = RectF(x - sideWidth / 2f, cy - sideHeight / 2f,
                    x + sideWidth / 2f, cy + sideHeight / 2f)
            if (look != null && behind != null && tints != null) {
                drawGlassButton(canvas, if (next) "next" else "previous", look.style, behind,
                        tints[0], button)
            } else {
                drawRoundButton(canvas, x, cy, button.width() / 2f, button.height() / 2f,
                        colors.sideFill, colors.sideLine, dp)
            }
            drawStepAction(canvas, next, x, cy, sideHeight * .5f * theme.iconScale,
                    tints?.get(0)?.ink ?: colors.sideInk, alpha, colors.sideFill.takeIf { look == null })
        }

        // Cookie button + contour-following ring. Paused flattens both into plain circles and
        // swaps the icon, matching the watch face's morph.
        val cookieModulation = if (playing) COOKIE_MODULATION else 0f
        if (look != null && behind != null && tints != null) {
            drawGlassCookie(canvas, look, behind, tints[1], cx, cy, cookieDp, cookieModulation)
        } else {
            fun cookie(inset: Float) = contourPath(cx, cy, dp(cookieDp) / 2f / (1f + COOKIE_MODULATION) - inset,
                    cookieModulation, 0f, 360f).apply { close() }
            fillPaint.shader = null
            fillPaint.style = Paint.Style.FILL
            fillPaint.color = colors.fill
            canvas.drawPath(cookie(0f), fillPaint)
            if (colors.line != 0) {
                lineOf(colors.line, dp)
                canvas.drawPath(cookie(strokePaint.strokeWidth / 2f), strokePaint)
            }
        }
        drawPlayMark(canvas, playing, cx, cy, dp(cookieDp) * .48f * theme.iconScale,
                tints?.get(1)?.shownInk ?: colors.ink, alpha, colors.fill.takeIf { look == null })

        val ringModulation = if (playing) RING_MODULATION else 0f
        val stroke = dp(FaceGeometry.Expressive.ringStrokeDp(screenDp))
        val ringRadius = (dp(FaceGeometry.Expressive.ringBoxDp(screenDp)) / 2f - stroke) / (1f + RING_MODULATION)
        strokePaint.shader = null
        strokePaint.style = Paint.Style.STROKE
        strokePaint.strokeWidth = stroke
        strokePaint.strokeCap = Paint.Cap.ROUND
        val ground = rowGround()
        FaceGeometry.Expressive.ringArcs(progressFraction()) { from, to, played ->
            strokePaint.color = when {
                !played -> if (sheet == null) ground.ringRest(.30f) else colors.ringRest
                sheet != null -> colors.ring
                else -> ground.ring(resolveTint(progressMode, progressCustom, progressDesaturated))
            }
            canvas.drawPath(contourPath(cx, cy, ringRadius, ringModulation, from, to), strokePaint)
        }
    }

    /**
     * Carousel's own miniature: the cover rail with its darkened neighbours, the artist band above
     * it and the chord-inset title below.
     *
     * Its own renderer rather than a branch inside [drawCuratedPlayer], because Carousel shares
     * none of that composition - no transport row, no progress ring, and text anchored to the cover
     * rather than to the screen. It used to fall through to the generic curated layout, so the
     * picker showed a face that looked nothing like what the watch actually draws.
     *
     * The geometry constants are the ones CarouselFace.kt derives its layout from, duplicated here
     * because `mobile` cannot depend on `wear` - keep the two in step, as with the cookie/ring
     * geometry the other faces already duplicate. The *inset* math is shared for real, through
     * [RoundScreenText], so the preview cannot disagree about where a title gets cut.
     */
    private fun drawCarouselPlayer(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        val cx = geometry.cx
        val cy = geometry.cy
        val radius = geometry.radius
        val screen = radius * 2f
        val screenTop = cy - radius

        val art = faceArtwork()
        val shape = CoverShape.fromPreference(carouselCardShape)
        val railCenterY = screenTop + screen * CAROUSEL_RAIL_CENTER

        fun card(size: Float, dx: Float, shade: Float) {
            val rect = RectF(
                    cx + dx - size / 2f, railCenterY - size / 2f,
                    cx + dx + size / 2f, railCenterY + size / 2f)
            canvas.save()
            canvas.clipPath(CoverShapePaths.path(shape, rect))
            if (art != null) {
                drawArtwork(canvas, art, rect, 255, filter = AlbumArtFilter.NONE)
            } else {
                fillPaint.shader = null
                fillPaint.color = ColorUtils.setAlphaComponent(albumAccent(), 0x2E)
                canvas.drawRect(rect, fillPaint)
            }
            if (shade > 0f) {
                fillPaint.shader = null
                fillPaint.color =
                        ColorUtils.setAlphaComponent(Color.BLACK, (shade * 255f).toInt())
                canvas.drawRect(rect, fillPaint)
            }
            if (shape.isMoon && art != null) {
                if (dx == 0f) songMoon.draw(canvas, rect, progressFraction())
                else restingMoon.draw(canvas, rect, MoonPhase.RESTING)
            }
            canvas.restore()
        }

        // Outermost first so each nearer card overlaps the one behind it - the face's own paint
        // order. Every card shows the same cover because the preview has only one bitmap to work
        // with; the miniature is about the composition, not the queue's real contents.
        card(screen * .34f, -screen * .32f, CAROUSEL_FAR_SHADE)
        card(screen * .34f, screen * .32f, CAROUSEL_FAR_SHADE)
        card(screen * .46f, -screen * .17f, CAROUSEL_NEAR_SHADE)
        card(screen * .46f, screen * .17f, CAROUSEL_NEAR_SHADE)
        card(screen * CAROUSEL_CARD_FRACTION, 0f, 0f)

        textPaint.style = Paint.Style.FILL
        textPaint.textAlign = Paint.Align.CENTER

        val artistVisible = showTrackArtist || !isPlayingShown()
        if (artistVisible) {
            val inset = RoundScreenText.sideInsetFor(
                    CAROUSEL_ARTIST_TOP, CAROUSEL_ARTIST_TOP + CAROUSEL_ARTIST_ROW)
            val available = screen * (1f - 2f * inset)
            val baseline =
                    screenTop + screen * (CAROUSEL_ARTIST_TOP + CAROUSEL_ARTIST_ROW * .72f)
            drawArtistLine(
                    canvas,
                    if (isPlayingShown()) displayArtist().uppercase()
                    else context.getString(R.string.preview_playback_stopped),
                    cx, baseline, available,
                    if (isPlayingShown()) artistTextColor() else Color.WHITE,
                    dp(FaceGeometry.Carousel.ARTIST_SP),
                    sourceGlyph = true,
                    glyphSize = dp(CAROUSEL_SOURCE_ICON_SIZE))
        }

        if (showTrackTitle) {
            val title = displayTitle().uppercase()
            val titleSize = dp(FaceGeometry.Carousel.TITLE_SP)
            val titleLine = dp(FaceGeometry.Carousel.TITLE_LINE_HEIGHT_DP)
            val lineFraction = titleTypographySpec.scaled(titleLine) / screen
            fun widthForLines(lines: Int) = screen * (1f - 2f *
                    RoundScreenText.sideInsetForLines(CAROUSEL_TITLE_TOP, lineFraction, lines))
            // The usable chord narrows the deeper the block reaches, and how deep it reaches is
            // decided by the line count the text mode settles on - so plan at the one-line width
            // first and, only if it wrapped, re-plan at the narrower width those lines actually
            // get. This is the settle the face runs through AdaptiveTitleText's onLineCount,
            // whose growth is monotonic for the same reason: a narrower column can add a line,
            // which would narrow it again.
            // The watch stops the title at the lines that fit under the rail at the user's size
            // (CarouselFace's fittingLines).
            val fittingLines = RoundScreenText.linesThatFit(
                    top = CAROUSEL_TITLE_TOP,
                    lineHeight = lineFraction,
                    maxLines = FaceGeometry.Carousel.MAX_TITLE_LINES)
            var plan = planTitle(
                    widthForLines(1), titleSize, titleFloor(titleSize), title, bold = false,
                    maxLines = fittingLines)
            val settledWidth = if (plan.lines.size > 1) {
                widthForLines(plan.lines.size).also {
                    plan = planTitle(it, titleSize, titleFloor(titleSize), title, bold = false,
                            maxLines = fittingLines)
                }
            } else {
                widthForLines(1)
            }
            // No designedTracking: CarouselFace tracks its *artist* line and its ambient variant,
            // but passes no letterSpacing to the awake title's AdaptiveTitleText.
            drawTitleUnder(
                    canvas, plan, cx, screenTop + screen * CAROUSEL_TITLE_TOP, settledWidth,
                    titleAlpha(Color.WHITE), lineHeight = titleLine)
        }

        if (alwaysShowTime || clockPreviewForced()) {
            drawFaceClock(canvas, cx, cy - radius, dp)
        }
        drawBottomChrome(canvas, cx, cy, radius, dp, "carousel")
    }

    /**
     * Ribbon frames the current cover with the same tall queue-card windows the watch uses. The
     * phone preview has no queue payload, so every capsule deliberately reuses the available
     * current/sample cover rather than inventing coloured placeholders that would misrepresent
     * the wrist layout.
     */
    private fun drawRibbonPlayer(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        val cx = geometry.cx
        val radius = geometry.radius
        val screen = radius * 2f
        val screenLeft = cx - radius
        val screenTop = geometry.cy - radius

        val columnWidth = screen * FaceGeometry.Ribbon.COLUMN_WIDTH_FRACTION
        val columnHeight = screen * FaceGeometry.Ribbon.COLUMN_HEIGHT_FRACTION
        val columnTop = screenTop + screen * FaceGeometry.Ribbon.COLUMN_TOP_FRACTION
        val columnCorner = min(columnWidth, columnHeight) *
                FaceGeometry.Ribbon.COLUMN_CORNER_FRACTION
        val outerCenter = screenLeft + screen * FaceGeometry.Ribbon.OUTER_COLUMN_CENTER_X
        val innerCenter = screenLeft + screen * FaceGeometry.Ribbon.INNER_COLUMN_CENTER_X
        val rightInnerCenter = screenLeft + screen * (1f - FaceGeometry.Ribbon.INNER_COLUMN_CENTER_X)
        val rightOuterCenter = screenLeft + screen * (1f - FaceGeometry.Ribbon.OUTER_COLUMN_CENTER_X)
        val art = faceArtwork()
        listOf(outerCenter, innerCenter, rightInnerCenter, rightOuterCenter).forEach { centerX ->
            val column = RectF(
                    centerX - columnWidth / 2f,
                    columnTop,
                    centerX + columnWidth / 2f,
                    columnTop + columnHeight
            )
            drawClippedFaceArtwork(
                    canvas,
                    art,
                    column,
                    columnCorner,
                    fallbackColor = ColorUtils.setAlphaComponent(albumAccent(), 0x55)
            )
        }

        val coverWidth = screen * FaceGeometry.Ribbon.CENTER_COVER_WIDTH_FRACTION
        val coverHeight = screen * FaceGeometry.Ribbon.CENTER_COVER_HEIGHT_FRACTION
        val coverTop = screenTop + screen * FaceGeometry.Ribbon.CENTER_COVER_TOP_FRACTION
        val cover = RectF(
                cx - coverWidth / 2f,
                coverTop,
                cx + coverWidth / 2f,
                coverTop + coverHeight
        )
        drawClippedFaceArtwork(
                canvas,
                art,
                cover,
                min(coverWidth, coverHeight) * FaceGeometry.Ribbon.CENTER_COVER_CORNER_FRACTION,
                fallbackColor = 0xFF242426.toInt(),
                window = windowShape("ribbon")
        )

        // The hairline the watch draws in the gap between the rail and the title. Same switch,
        // same resolved progress colour, same band - see RibbonProgress.
        if (internalProgressVisible) {
            val barWidth = screen * FaceGeometry.Ribbon.PROGRESS_WIDTH_FRACTION
            val barHeight = dp(FaceGeometry.Ribbon.PROGRESS_THICKNESS_DP)
            val barCenterY = screenTop + screen * FaceGeometry.Ribbon.PROGRESS_CENTER_FRACTION
            val bar = RectF(
                    cx - barWidth / 2f,
                    barCenterY - barHeight / 2f,
                    cx + barWidth / 2f,
                    barCenterY + barHeight / 2f)
            fillPaint.shader = null
            fun ink(designed: Int, size: CoverInk.Size) =
                    onCover(designed, bar.left, bar.top, bar.right, bar.bottom, size)
            fillPaint.color = ink(0x38FFFFFF, CoverInk.Size.FAINT)
            canvas.drawRoundRect(bar, barHeight, barHeight, fillPaint)
            val filled = bar.width() * progressFraction()
            if (filled > 0f) {
                fillPaint.color = ink(resolveTint(progressMode, progressCustom, progressDesaturated),
                        CoverInk.Size.LARGE)
                canvas.drawRoundRect(
                        RectF(bar.left, bar.top, bar.left + filled, bar.bottom),
                        barHeight, barHeight, fillPaint)
            }
        }

        // Both text bands take their width from the chord at their own depth, exactly as the face
        // does. They used to carry a third and fourth hand-picked inset (.76/.78 here, .13 on the
        // watch), all of them too wide for the title's depth on a round dial.
        // RibbonMetadata's title: it stops growing where its 100% line ends, and the inset is
        // measured for the size it is then drawn at.
        val titleFit = TitleBand.fitScale(
                bandDp = min(deviceWidthDp, deviceHeightDp) *
                        (TitleBand.RIBBON_TITLE_FLOOR - FaceGeometry.Ribbon.TITLE_TOP_FRACTION),
                titleLineDp = FaceGeometry.Ribbon.TITLE_LINE_HEIGHT_DP,
                titleScale = titleTypographySpec.scale)
        val titleLineFraction = dp(FaceGeometry.Ribbon.TITLE_LINE_HEIGHT_DP) *
                titleTypographySpec.scale * titleFit / screen
        val titleLines = RoundScreenText.linesThatFit(
                top = FaceGeometry.Ribbon.TITLE_TOP_FRACTION,
                lineHeight = titleLineFraction,
                maxLines = FaceGeometry.Ribbon.TITLE_MAX_LINES)
        val titleInset = RoundScreenText.sideInsetForLines(
                top = FaceGeometry.Ribbon.TITLE_TOP_FRACTION,
                lineHeight = titleLineFraction,
                lines = titleLines)

        textPaint.style = Paint.Style.FILL
        textPaint.textAlign = Paint.Align.CENTER
        if (showTrackArtist || !isPlayingShown()) {
            val artist = if (isPlayingShown()) displayArtist()
            else context.getString(R.string.preview_playback_stopped)
            val artistInset = RoundScreenText.sideInsetFor(
                    top = FaceGeometry.Ribbon.ARTIST_TOP_FRACTION,
                    bottom = FaceGeometry.Ribbon.ARTIST_TOP_FRACTION +
                            dp(FaceGeometry.Ribbon.ARTIST_LINE_HEIGHT_DP) / screen)
            // The artist's own band, from its top down to the cover rail: past the size that
            // holds it stops growing, as RibbonFace's TitleBand.fitScale does on the watch.
            val artistFit = TitleBand.fitScale(
                    bandDp = min(deviceWidthDp, deviceHeightDp) * (minOf(
                            FaceGeometry.Ribbon.CENTER_COVER_TOP_FRACTION,
                            FaceGeometry.Ribbon.COLUMN_TOP_FRACTION) -
                            FaceGeometry.Ribbon.ARTIST_TOP_FRACTION),
                    titleLineDp = 0f,
                    artistRowDp = FaceGeometry.Ribbon.ARTIST_LINE_HEIGHT_DP,
                    artistScale = artistTypographySpec.scale)
            withTextFit(artistFit, title = false) {
                drawArtistLine(
                        canvas,
                        artist,
                        cx,
                        screenTop + screen * FaceGeometry.Ribbon.ARTIST_BASELINE_FRACTION,
                        screen * (1f - artistInset * 2f),
                        if (isPlayingShown()) artistTextColor() else Color.WHITE,
                        dp(12f),
                        bold = true,
                        sourceGlyph = isPlayingShown(),
                        glyphSize = dp(18f)
                )
            }
        }
        if (showTrackTitle) {
            withTextFit(titleFit, artist = false) {
                drawAdaptiveTitle(
                        canvas,
                        cx,
                        screenTop + screen * FaceGeometry.Ribbon.TITLE_BASELINE_FRACTION,
                        screen * (1f - titleInset * 2f),
                        dp(18f),
                        titleAlpha(Color.WHITE),
                        bold = true,
                        minSize = dp(11f),
                        maxLines = titleLines
                )
            }
        }
        if (alwaysShowTime || clockPreviewForced()) {
            drawSmallClock(
                    canvas,
                    cx,
                    screenTop + screen * FaceGeometry.Ribbon.CLOCK_BASELINE_FRACTION,
                    dp,
                    sizeSp = 15f
            )
        }
        // The shared mini-button row, as on the watch: MainActivity draws it over every face but
        // the one that hosts it (Chat), so a row switched on here appears over this composition
        // too. This face only defaults it off; leaving it out made "Show mini buttons" and every
        // control under it change nothing in the miniature.
        drawBottomChrome(canvas, geometry.cx, geometry.cy, geometry.radius, dp, "ribbon")
    }

    /**
     * Frame is a self-contained tonal card. Its surface and chip are derived from the same live
     * player swatches the Wear face receives, so the preview never invents a fixed green theme.
     */
    private fun drawFramePlayer(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        val cx = geometry.cx
        val radius = geometry.radius
        val screen = radius * 2f
        val screenLeft = cx - radius
        val screenTop = geometry.cy - radius
        val card = RectF(
                screenLeft + screen * FaceGeometry.Frame.CARD_INSET_FRACTION,
                screenTop + screen * FaceGeometry.Frame.CARD_TOP_FRACTION,
                screenLeft + screen * (1f - FaceGeometry.Frame.CARD_INSET_FRACTION),
                screenTop + screen * FaceGeometry.Frame.CARD_BOTTOM_FRACTION
        )
        val cardCorner = min(card.width(), card.height()) * FaceGeometry.Frame.CARD_CORNER_FRACTION
        val contentInset = screen * FaceGeometry.Frame.CONTENT_INSET_FRACTION
        // Match FrameFace: the card is a dark version of the player's resolved primary accent,
        // and its chip is a readable surface version of that same live colour. Neither is teal.
        val cardColor = tunedPreviewColor(albumAccent(), .16f, .42f)
        // ...unless the user picked an artist colour, which fills the chip as it does on the watch.
        val chipColor = if (artistColorChosen()) artistTextColor() else accentForSurface(albumAccent())
        val chipTextColor = if (AdaptiveTextContrast.prefersDarkText(chipColor)) {
            Color.BLACK
        } else {
            Color.WHITE
        }

        fillPaint.color = cardColor
        canvas.drawRoundRect(card, cardCorner, cardCorner, fillPaint)

        textPaint.style = Paint.Style.FILL
        textPaint.textAlign = Paint.Align.LEFT
        // The chip decides the header row's height; the time centres against whatever it settles
        // on, and falls back to its own line height when there is no chip to measure.
        var frameHeaderRowHeight = 0f
        var frameTimeRoom = card.width() - contentInset * 2f
        if (showTrackArtist || !isPlayingShown()) {
            val artist = if (isPlayingShown()) displayArtist()
            else context.getString(R.string.preview_playback_stopped)
            textPaint.typeface = artistTypeface(bold = true)
            textPaint.textSize = artistTypographySpec.scaled(
                    dp(FaceGeometry.Frame.ARTIST_TEXT_SIZE_SP))
            textPaint.letterSpacing = artistTypographySpec.trackingEm
            val chipPadding = dp(FaceGeometry.Frame.ARTIST_HORIZONTAL_PADDING_DP)
            val chipVerticalPadding = dp(FaceGeometry.Frame.ARTIST_VERTICAL_PADDING_DP)
            val maxChipWidth = card.width() - contentInset * 2f
            val sourceDiameter = if (isPlayingShown() && showSourceIcon && sourceGlyph != null) {
                dp(FaceGeometry.Frame.ARTIST_ICON_SIZE_DP) * sourceIconTypographySpec.scale
            } else {
                0f
            }
            val sourceGap = if (sourceDiameter > 0f) sourceDiameter * .33f else 0f
            val label = ellipsize(
                    artist,
                    (maxChipWidth - chipPadding * 2f - sourceDiameter - sourceGap)
                            .coerceAtLeast(1f))
            val chipHeight = maxOf(
                    sourceDiameter + chipVerticalPadding * 2f,
                    textPaint.fontMetrics.descent - textPaint.fontMetrics.ascent +
                            chipVerticalPadding * 2f
            )
            val chipTop = screenTop + screen * FaceGeometry.Frame.ART_TOP_FRACTION
            val chipWidth = (textPaint.measureText(label) + sourceDiameter + sourceGap +
                    chipPadding * 2f)
                    .coerceAtMost(maxChipWidth)
            val chip = RectF(
                    card.left + contentInset,
                    chipTop,
                    card.left + contentInset + chipWidth,
                    chipTop + chipHeight
            )
            fillPaint.shader = null
            fillPaint.color = chipColor
            canvas.drawRoundRect(chip, chipHeight / 2f, chipHeight / 2f, fillPaint)
            drawArtistLine(
                    canvas,
                    label,
                    chip.left + chipPadding,
                    chip.centerY() - (textPaint.fontMetrics.ascent + textPaint.fontMetrics.descent) / 2f,
                    (chip.width() - chipPadding * 2f).coerceAtLeast(1f),
                    chipTextColor,
                    dp(FaceGeometry.Frame.ARTIST_TEXT_SIZE_SP),
                    bold = true,
                    align = Paint.Align.LEFT,
                    sourceGlyph = isPlayingShown(),
                    glyphSize = dp(FaceGeometry.Frame.ARTIST_ICON_SIZE_DP)
            )
            frameHeaderRowHeight = chipHeight
            frameTimeRoom -= chip.width()
        }
        // Right-aligned on the chip's own row, as FrameHeaderRow lays it out. Drawn even with the
        // artist line hidden - the row still exists, it just has one occupant.
        if (trackTimeVisible()) {
            textPaint.textAlign = Paint.Align.RIGHT
            val rowTop = screenTop + screen * FaceGeometry.Frame.ART_TOP_FRACTION
            val timeSize = dp(FaceGeometry.Frame.TRACK_TIME_TEXT_SIZE_SP)
            textPaint.textSize = trackTimeTypographySpec.scaled(timeSize)
            val metrics = textPaint.fontMetrics
            val rowHeight = frameHeaderRowHeight.takeIf { it > 0f }
                    ?: (metrics.descent - metrics.ascent)
            // What the watch's FirstThatFits leaves of it beside the chip.
            textPaint.typeface = trackTimeTypeface(trackTextFamily(title = false), false)
            textPaint.letterSpacing = trackTimeTypographySpec.trackingEm
            val room = frameTimeRoom - dp(FaceGeometry.Frame.TIME_GAP_DP)
            val time = listOf(timeText(), TrackTimeFormat.withoutLength(timeText()))
                    .firstOrNull { textPaint.measureText(it) <= room }.orEmpty()
            textPaint.letterSpacing = 0f
            drawTrackTimeText(
                    canvas,
                    time,
                    card.right - contentInset,
                    rowTop + rowHeight / 2f - (metrics.ascent + metrics.descent) / 2f,
                    timeSize,
                    0x9EFFFFFF.toInt(),
                    trackTextFamily(title = false)
            )
            textPaint.textAlign = Paint.Align.LEFT
        }
        if (showTrackTitle) {
            val titleSize = dp(FaceGeometry.Frame.TITLE_TEXT_SIZE_SP)
            textPaint.typeface = titleTypeface(bold = true)
            textPaint.textSize = titleTypographySpec.scaled(titleSize)
            val titleTop = screenTop + screen * FaceGeometry.Frame.TITLE_TOP_FRACTION
            drawAdaptiveTitle(
                    canvas,
                    card.left + contentInset,
                    titleTop - textPaint.fontMetrics.ascent,
                    card.width() - contentInset * 2f,
                    titleSize,
                    titleAlpha(Color.WHITE),
                    bold = true,
                    minSize = dp(FaceGeometry.Frame.TITLE_MIN_TEXT_SIZE_SP),
                    align = Paint.Align.LEFT,
                    maxLines = FaceGeometry.Frame.TITLE_MAX_LINES
            )
        }

        val artwork = RectF(
                card.left + contentInset,
                screenTop + screen * FaceGeometry.Frame.ARTWORK_TOP_FRACTION,
                card.right - contentInset,
                screenTop + screen * FaceGeometry.Frame.ARTWORK_BOTTOM_FRACTION
        )
        val artworkCorner = screen * FaceGeometry.Frame.artworkCornerFraction()
        val window = windowShape("frame")
        drawClippedFaceArtwork(
                canvas,
                faceArtwork(),
                artwork,
                artworkCorner,
                fallbackColor = tunedPreviewColor(albumAccent(), .30f, .56f),
                window = window
        )
        // FrameProgress: inside the cover's clip, so it takes the same rounded corners.
        if (internalProgressVisible) {
            val barHeight = dp(FaceGeometry.Frame.PROGRESS_THICKNESS_DP)
            canvas.save()
            // Another cover shape cuts the picture alone, not the bar under it.
            if (window == null) {
                canvas.clipPath(Path().apply {
                    addRoundRect(artwork, artworkCorner, artworkCorner, Path.Direction.CW)
                })
            }
            fillPaint.shader = null
            fillPaint.color = 0x6B000000
            canvas.drawRect(
                    artwork.left, artwork.bottom - barHeight, artwork.right, artwork.bottom,
                    fillPaint)
            val filled = artwork.width() * progressFraction()
            if (filled > 0f) {
                fillPaint.color = resolveTint(progressMode, progressCustom, progressDesaturated)
                canvas.drawRect(
                        artwork.left, artwork.bottom - barHeight, artwork.left + filled,
                        artwork.bottom, fillPaint)
            }
            canvas.restore()
        }

        if (alwaysShowTime || clockPreviewForced()) {
            drawFaceClock(canvas, cx, screenTop, dp)
        }
        textPaint.textAlign = Paint.Align.CENTER
        resetTrackTextPaint()
        // The shared mini-button row, as on the watch: MainActivity draws it over every face but
        // the one that hosts it (Chat), so a row switched on here appears over this composition
        // too. This face only defaults it off; leaving it out made "Show mini buttons" and every
        // control under it change nothing in the miniature.
        drawBottomChrome(canvas, geometry.cx, geometry.cy, geometry.radius, dp, "frame")
    }

    /**
     * Miniature of the Chat face: the day chip, one received title/artist pair and the current
     * track's voice bubble.
     *
     * Geometry mirrors `ChatFace.kt` - same side padding, same bubble corners, same waveform bar
     * count - because `mobile` cannot depend on `wear` and the two are kept in step by hand (the
     * standing rule for every face miniature here). The thread shows exactly one history pair
     * regardless of what has played: the preview has one track to work with, and the point of the
     * miniature is the composition, not the session's real contents.
     */
    private fun drawChatPlayer(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        val cx = geometry.cx
        val cy = geometry.cy
        val radius = geometry.radius
        val screen = radius * 2f
        val screenTop = cy - radius

        val accent = albumAccent()
        val chatPlaying = isPlayingShown()
        // Waveform's filled bars use the independently resolved progress tint, not the face's
        // album accent. That matters whenever the user chose a custom or desaturated progress
        // treatment: ChatFace receives state.progressColor just like every other progress surface.
        val chatProgressColor = resolveTint(progressMode, progressCustom, progressDesaturated)
        val incoming = tonal(accent, CHAT_INCOMING_LIGHTNESS, .25f, .70f)
        val outgoing = tonal(accent, CHAT_OUTGOING_LIGHTNESS, .35f, .70f)
        val sidePad = screen * CHAT_SIDE_PADDING_FRACTION
        val left = cx - radius + sidePad
        val right = cx + radius - sidePad

        fillPaint.shader = null
        textPaint.style = Paint.Style.FILL

        // Bottom-anchored, exactly as the face lays out: the action row sits at the bottom, the
        // voice bubble above it, and history drifts up above that.
        // One circle per configured mini button - this face hosts the row inside its own
        // composition rather than letting the shared row float over the thread - and its own
        // queue + skip pair when nothing is configured. Mirrors ChatActionRow, including the
        // fitting: the designed diameter is kept while it fits and only shrinks for a third
        // circle. It has to be resolved here, before the bubbles, because the thread is laid out
        // against the space the row leaves.
        val chatButtons = activeMiniButtonIcons()
        val chatActionCount = if (chatButtons.isEmpty()) 2 else chatButtons.size
        val unit = dp(1f)
        val circles = chatCircles(geometry, chatActionCount, dp)
        val actionDiameter = dp(circles.diameter)
        val chatTimeVisible = trackTimeVisible()
        val chatTimeTypeface = trackTimeTypeface(trackTextFamily(title = false))
        textPaint.typeface = chatTimeTypeface
        textPaint.textSize = trackTimeTypographySpec.scaled(dp(CHAT_TIME_SP))
        val chatTimeLineHeight = textPaint.fontMetrics.descent - textPaint.fontMetrics.ascent
        val chatTimeRowHeight = maxOf(chatTimeLineHeight, dp(CHAT_TICK_HEIGHT_DP))
        // Full width and right-aligned, as the reference has it.
        val bubbleLeft = left

        fun bubble(l: Float, t: Float, r: Float, b: Float, color: Int, tail: Boolean) {
            val rect = RectF(l, t, r, b)
            val corner = dp(CHAT_BUBBLE_CORNER_DP)
            val tailCorner = dp(CHAT_BUBBLE_TAIL_CORNER_DP)
            val path = Path().apply {
                // Compose's RoundedCornerShape uses one genuinely smaller sender corner. The old
                // preview filled an extra square over an all-large round-rect, which did not have
                // the same curve and made the two bubbles visibly disagree at this scale.
                addRoundRect(
                        rect,
                        if (tail) {
                            floatArrayOf(
                                    tailCorner, tailCorner,
                                    corner, corner,
                                    corner, corner,
                                    corner, corner)
                        } else {
                            floatArrayOf(
                                    corner, corner,
                                    tailCorner, tailCorner,
                                    corner, corner,
                                    corner, corner)
                        },
                        Path.Direction.CW)
            }
            fillPaint.shader = null
            fillPaint.color = color
            canvas.drawPath(path, fillPaint)
        }

        // --- the current track, as one outgoing bubble (ChatFace.CurrentMessageBubble) ---
        // This used to be a pair of *incoming* history bubbles carrying the same track. The face
        // dropped them: on a 192dp screen every past bubble came straight out of the two elements
        // that matter, and looking further back is what the queue button below is for. What
        // replaced them names the current track instead - the voice bubble under it shows a cover
        // and a waveform but says nothing - sent as an outgoing message like that note, same
        // sender, two messages. The preview kept drawing the removed composition.
        val namesTitle = showTrackTitle
        val namesArtist = showTrackArtist || !chatPlaying
        val bubblePadH = dp(CHAT_BUBBLE_HORIZONTAL_PADDING_DP)
        val bubblePadV = dp(CHAT_BUBBLE_VERTICAL_PADDING_DP)
        val titleSize = titleTypographySpec.scaled(dp(CHAT_TITLE_SP))
        val artistSize = artistTypographySpec.scaled(dp(CHAT_ARTIST_SP))
        val artistLabel = if (chatPlaying) {
            displayArtist()
        } else {
            context.getString(R.string.preview_playback_stopped)
        }
        // ChatBubble is widthIn(max = 210.dp) inside the column's side padding. Its content
        // width is therefore the smaller of the actual row and that cap, less its horizontal
        // padding. The old .74f cap was narrower than the wrist on normal screens while the
        // uncapped follow-up let the preview grow wider than the wrist on large ones.
        val maxContent = (minOf(right - left, dp(CHAT_CURRENT_BUBBLE_MAX_WIDTH_DP)) -
                bubblePadH * 2f).coerceAtLeast(1f)

        textPaint.typeface = titleTypeface(bold = true)
        textPaint.textSize = titleSize
        // The case, as TitleLineText applies it in the watch's bubble.
        val titleText = ellipsize(titleTypographySpec.case.apply(displayTitle()), maxContent)
        val titleW = if (namesTitle) textPaint.measureText(titleText) else 0f
        val titleLineH = textPaint.fontMetrics.let { it.descent - it.ascent }

        textPaint.typeface = artistTypeface(bold = false)
        textPaint.textSize = artistSize
        val artistText = ellipsize(artistLabel, maxContent)
        val artistW = if (namesArtist) textPaint.measureText(artistText) else 0f
        val artistLineH = textPaint.fontMetrics.let { it.descent - it.ascent }
        val artistAscent = textPaint.fontMetrics.ascent

        // Wraps its content rather than spanning the row: a bubble sized to the text is what
        // makes the thread read as messages instead of as stacked bars.
        val contentW = maxOf(titleW, artistW)
        val contentH = (if (namesTitle) titleLineH else 0f) +
                (if (namesArtist) artistLineH else 0f)
        val bubbleW = contentW + bubblePadH * 2f
        // CurrentMessageBubble has no layout when both metadata switches are off.
        val bubbleH = if (namesTitle || namesArtist) contentH + bubblePadV * 2f else 0f

        textPaint.typeface = watchUiTypeface(bold = false)
        textPaint.textSize = dp(CHAT_DAY_TEXT_SP)
        val chipLabel = context.getString(R.string.preview_chat_today)
        val chipW = textPaint.measureText(chipLabel) + dp(CHAT_DAY_HORIZONTAL_PADDING_DP * 2f)
        val chipH = (textPaint.fontMetrics.descent - textPaint.fontMetrics.ascent) +
                dp(CHAT_DAY_VERTICAL_PADDING_DP * 2f)

        // The thread has its places from where the watch's ChatFace has them.
        val thread = ChatThread.of(
                screen = screen / unit, circles = circles, day = chipH / unit,
                message = bubbleH / unit,
                time = if (chatTimeVisible) chatTimeRowHeight / unit else 0f,
                clock = alwaysShowTime || clockPreviewForced(), position = textBlockPosition)
        val currentTop = screenTop + dp(thread.message)
        val bubbleTop = screenTop + dp(thread.voice)
        val bubbleBottom = bubbleTop + dp(thread.voiceHeight)

        if (namesTitle || namesArtist) {
            bubble(right - bubbleW, currentTop, right, currentTop + bubbleH, outgoing, tail = false)

            var lineY = currentTop + bubblePadV
            val textLeft = right - bubbleW + bubblePadH
            if (namesTitle) {
                textPaint.typeface = titleTypeface(bold = true)
                textPaint.textSize = titleSize
                textPaint.textAlign = Paint.Align.LEFT
                textPaint.color = titleAlpha(Color.WHITE).let {
                    if (titleHeld) CoverInk.onPanel(it, outgoing) else it
                }
                // TitleLineText draws the title's plate and outline in the bubble on the watch;
                // bare text here left both out of the miniature.
                val titleBaseline = lineY - textPaint.fontMetrics.ascent
                drawTrackTextBackdrop(canvas, titleBackdropSpec, titleText, textLeft, titleBaseline)
                withTrackTextOutline(titleOutlineSpec) {
                    canvas.drawText(titleText, textLeft, titleBaseline, textPaint)
                }
                resetTrackTextPaint()
                lineY += titleLineH
            }
            if (namesArtist) {
                // The face designs this line at .70; drawArtistLine folds the user's own opacity
                // in on top, exactly as ArtistLineText multiplies its own.
                drawArtistLine(
                        canvas, artistText, textLeft,
                        lineY - artistAscent, maxContent,
                        ColorUtils.setAlphaComponent(artistTextColor(), 0xB3).let {
                            if (artistHeld) CoverInk.onPanel(it, outgoing, CoverInk.Size.SMALL) else it
                        },
                        dp(CHAT_ARTIST_SP), align = Paint.Align.LEFT)
            }
        }

        // --- day chip, above the thread ---
        thread.day?.let { day ->
            val chipTop = screenTop + dp(day)
            textPaint.typeface = watchUiTypeface(bold = false)
            textPaint.textSize = dp(CHAT_DAY_TEXT_SP)
            fillPaint.shader = null
            fillPaint.color = ColorUtils.setAlphaComponent(incoming, 0xD9)
            val chipRect = RectF(cx - chipW / 2f, chipTop, cx + chipW / 2f, chipTop + chipH)
            canvas.drawRoundRect(chipRect, chipH / 2f, chipH / 2f, fillPaint)
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.color = ColorUtils.setAlphaComponent(Color.WHITE, 0xBF)
            canvas.drawText(
                    chipLabel,
                    cx, chipTop + dp(CHAT_DAY_VERTICAL_PADDING_DP) - textPaint.fontMetrics.ascent,
                    textPaint)
        }

        // --- voice bubble ---
        bubble(bubbleLeft, bubbleTop, right, bubbleBottom, outgoing, tail = false)

        // Avatar: the cover, or a flat accent disc before any art exists. Hidden entirely is a
        // layout choice, not a shape - mirrors NoteFace's showCover - so the waveform's own left
        // edge simply moves in to meet where the avatar and its gap would have been.
        val avatarSize = if (chatShowCover) dp(CHAT_AVATAR_SIZE_DP) else 0f
        val avatarGap = if (chatShowCover) dp(CHAT_AVATAR_TO_WAVE_GAP_DP) else 0f
        val avatarRect = RectF(
                bubbleLeft + dp(CHAT_VOICE_HORIZONTAL_PADDING_DP),
                (bubbleTop + bubbleBottom) / 2f - avatarSize / 2f,
                bubbleLeft + dp(CHAT_VOICE_HORIZONTAL_PADDING_DP) + avatarSize,
                (bubbleTop + bubbleBottom) / 2f + avatarSize / 2f)
        if (chatShowCover) {
            val art = faceArtwork()
            // A round-rect at half the (square) side is a perfect circle, same as drawNotePlayer's
            // disc - no separate CIRCLE case needed.
            val avatarShape = CoverShape.fromPreference(chatCoverShape, CoverShape.CIRCLE)
            canvas.save()
            canvas.clipPath(CoverShapePaths.path(avatarShape, avatarRect))
            if (art != null) {
                drawArtwork(canvas, art, avatarRect, 255, filter = AlbumArtFilter.NONE)
            } else {
                fillPaint.color = ColorUtils.setAlphaComponent(accent, 0x8C)
                canvas.drawRect(avatarRect, fillPaint)
            }
            if (avatarShape.isMoon) songMoon.draw(canvas, avatarRect, progressFraction())
            canvas.restore()
        }

        // Play/pause disc at the trailing edge.
        val glyphSize = dp(CHAT_GLYPH_SIZE_DP)
        val glyphCx = right - dp(CHAT_VOICE_HORIZONTAL_PADDING_DP) - glyphSize / 2f
        val glyphCy = (bubbleTop + bubbleBottom) / 2f
        fillPaint.color = ColorUtils.setAlphaComponent(Color.BLACK, 0x73)
        canvas.drawCircle(glyphCx, glyphCy, glyphSize / 2f, fillPaint)
        if (playerControlsVisible) {
            val theme = screenThemeSpec()
            drawPlayMark(canvas, chatPlaying, glyphCx, glyphCy,
                    dp(CHAT_GLYPH_ICON_DP) * theme.iconScale, Color.WHITE,
                    (theme.iconAlpha * 255).toInt().coerceIn(0, 255))
        }

        // Waveform between the two, filled up to the current position.
        val waveLeft = avatarRect.right + avatarGap
        val waveRight = glyphCx - glyphSize / 2f - dp(CHAT_WAVE_TO_GLYPH_GAP_DP)
        if (waveRight > waveLeft) {
            val waveH = dp(CHAT_WAVE_HEIGHT_DP)
            // Centred outright: the time moved out from under it, so nothing offsets it now.
            val waveCy = glyphCy
            val slot = (waveRight - waveLeft) / CHAT_WAVE_PATTERN.size
            val barW = (slot * .45f).coerceAtLeast(1f)
            val played = (progressFraction().coerceIn(0f, 1f) * CHAT_WAVE_PATTERN.size).toInt()
            // Match Waveform's 620ms tween/reverse. The Canvas preview must explicitly schedule
            // frames; Compose does that for its infinite transition. Moderation output remains
            // deterministic and therefore does not keep invalidating itself.
            val waveformPulse = if (chatPlaying) {
                if (!moderationPreviewMode) transientAnimationActive = true
                val halfCycle = CHAT_WAVE_PLAYHEAD_PULSE_HALF_CYCLE_MS.toLong()
                val cycle = previewAnimationTimeMillis() % (halfCycle * 2L)
                val rise = if (cycle <= halfCycle) {
                    cycle.toFloat() / halfCycle.toFloat()
                } else {
                    (halfCycle * 2L - cycle).toFloat() / halfCycle.toFloat()
                }
                CHAT_WAVE_PLAYHEAD_PULSE_MIN_SCALE +
                        (1f - CHAT_WAVE_PLAYHEAD_PULSE_MIN_SCALE) * rise
            } else {
                1f
            }
            CHAT_WAVE_PATTERN.forEachIndexed { index, fraction ->
                val scale = if (chatPlaying && index == played) waveformPulse else 1f
                val h = (waveH * fraction * scale).coerceAtLeast(dp(2f))
                fillPaint.color = if (index < played) {
                    chatProgressColor
                } else {
                    ColorUtils.setAlphaComponent(Color.WHITE, 0x59)
                }
                val barLeft = waveLeft + index * slot + (slot - barW) / 2f
                canvas.drawRoundRect(
                        RectF(barLeft, waveCy - h / 2f, barLeft + barW, waveCy + h / 2f),
                        barW / 2f, barW / 2f, fillPaint)
            }
        }
        // Below the bubble and right-aligned, matching the face: the timestamp belongs to the
        // message, not to its contents.
        if (chatTimeVisible) {
            textPaint.typeface = chatTimeTypeface
            textPaint.textSize = trackTimeTypographySpec.scaled(dp(CHAT_TIME_SP))
            val timeTop = screenTop + dp(thread.time)
            val tickWidth = dp(CHAT_TICK_WIDTH_DP)
            // With three circles it stands between the outer two, over the middle one.
            val tickEnd = if (thread.timeInRow) {
                cx + (textPaint.measureText(elapsedTimeText()) + dp(CHAT_TIME_TO_TICKS_GAP_DP) +
                        tickWidth) / 2f
            } else {
                right - dp(CHAT_TIME_END_PADDING_DP)
            }
            val timeRight = tickEnd - tickWidth - dp(CHAT_TIME_TO_TICKS_GAP_DP)
            val textTop = timeTop + (chatTimeRowHeight - chatTimeLineHeight) / 2f
            // The timestamp's right edge sits immediately before the gap and receipt ticks. The day
            // chip above left Paint in centre alignment; set this explicitly rather than inherit
            // it or the preview shifts the time into the ticks.
            val previousTimeAlign = textPaint.textAlign
            textPaint.textAlign = Paint.Align.RIGHT
            // The one line of the thread that stands on the cover, and not in a bubble.
            val bubbles = faceOnCover
            faceOnCover = "chat"
            drawTrackTimeText(
                    canvas,
                    elapsedTimeText(),
                    timeRight,
                    textTop - textPaint.fontMetrics.ascent,
                    dp(CHAT_TIME_SP),
                    ColorUtils.setAlphaComponent(Color.WHITE, 0x99),
                    chatTimeTypeface)
            textPaint.textAlign = previousTimeAlign
            drawChatDoubleTick(
                    canvas,
                    tickEnd - tickWidth / 2f,
                    timeTop + chatTimeRowHeight / 2f,
                    tickWidth,
                    dp(CHAT_TICK_HEIGHT_DP),
                    onCover(if (chatPlaying) accent else ColorUtils.setAlphaComponent(Color.WHITE, 0x59),
                            tickEnd - tickWidth, timeTop, tickEnd, timeTop + chatTimeRowHeight))
            faceOnCover = bubbles
        }

        // --- the round actions ---
        fun chatActionCx(index: Int) = cx + dp(circles.offset(index))
        fun chatActionCy(index: Int) = screenTop + dp(circles.centre(index) - thread.lift)

        if (chatButtons.isNotEmpty()) {
            drawChatMiniButtons(canvas, chatButtons, ::chatActionCx, ::chatActionCy, actionDiameter,
                    accent, dp)
            if (alwaysShowTime || clockPreviewForced()) {
                drawFaceClock(canvas, cx, cy - radius, dp)
            }
            return
        }

        val actionCy = chatActionCy(0)
        val leftActionCx = chatActionCx(0)
        val rightActionCx = chatActionCx(1)
        fillPaint.color = accent
        canvas.drawCircle(leftActionCx, actionCy, actionDiameter / 2f, fillPaint)
        canvas.drawCircle(rightActionCx, actionCy, actionDiameter / 2f, fillPaint)
        val onAccent = if (AdaptiveTextContrast.prefersDarkText(accent)) {
            ColorUtils.setAlphaComponent(Color.BLACK, 0xD1)
        } else {
            Color.WHITE
        }
        val actionGlyphSize = actionDiameter * FaceGeometry.Chat.ACTION_GLYPH_FRACTION
        // The same vector assets as ChatFace. The old hand-plotted line/triangle approximation
        // was visibly off-centre and had a different queue glyph from the one on the watch.
        drawIcon(
                canvas,
                commonR.drawable.ic_face_queue_music,
                leftActionCx,
                actionCy,
                actionGlyphSize,
                onAccent)
        drawIcon(
                canvas,
                commonR.drawable.ic_face_skip_next,
                rightActionCx,
                actionCy,
                actionGlyphSize,
                onAccent)

        if (alwaysShowTime || clockPreviewForced()) {
            drawFaceClock(canvas, cx, cy - radius, dp)
        }
        // Deliberately no drawBottomChrome: this face hosts the mini-button row inside its own
        // composition (see MiniButtonPlacement.isHostedByFace) and falls back to its own two
        // actions when none are configured. Drawing the shared row here would preview something
        // the watch will not render.
    }

    /** Canvas equivalent of ChatFace.DoubleTick. Kept as geometry rather than a text glyph: the
     * delivered receipt must retain its two-stroke shape in every selected watch font. */
    private fun drawChatDoubleTick(
            canvas: Canvas,
            centerX: Float,
            centerY: Float,
            width: Float,
            height: Float,
            color: Int
    ) {
        val left = centerX - width / 2f
        val top = centerY - height / 2f
        strokePaint.shader = null
        strokePaint.style = Paint.Style.STROKE
        strokePaint.strokeCap = Paint.Cap.BUTT
        strokePaint.strokeWidth = height * .18f
        strokePaint.color = color
        fun tick(offsetX: Float) {
            canvas.drawPath(Path().apply {
                moveTo(left + offsetX, top + height * .55f)
                lineTo(left + offsetX + width * .18f, top + height * .85f)
                lineTo(left + offsetX + width * .52f, top + height * .18f)
            }, strokePaint)
        }
        tick(0f)
        tick(width * .33f)
    }

    /**
     * Miniature of the Note face: a small cover disc over one centred `Artist: Title` line, with
     * the track time at the foot.
     *
     * Mirrors `NoteFace.kt` by hand (`mobile` cannot depend on `wear`), including the title-colour
     * decision - both sides ask [AdaptiveTextContrast.prefersDarkText] about the same proxy, so the
     * preview cannot promise white text where the watch draws black.
     */
    /**
     * Verse: three lyric lines over the same black-and-accent floor the lyrics screen uses.
     *
     * The preview has no lyrics to show - they are fetched by the phone for whatever is playing on
     * it, which is not necessarily anything - so the three rows name themselves instead of faking a
     * song. That reads better than placeholder verse anyway: the whole point a user needs to
     * understand before choosing this face is which of the three lines is the one being sung.
     *
     * The floor wash and the accent lift are duplicated from the watch rather than shared, for the
     * usual reason the miniatures are: `mobile` cannot depend on `wear`, and Canvas has no Compose
     * Brush. Keep the four glow constants in step with `accentFloorGlow`.
     */
    private fun drawVersePlayer(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        val cx = geometry.cx
        val cy = geometry.cy
        val radius = geometry.radius
        val screen = radius * 2f

        // Lifted exactly as VerseFace does: a near-black cover would otherwise render the current
        // line - the only thing marking where the song is - invisible on this face's own backdrop.
        val accent = AdaptiveTextContrast.adapt(albumAccent(), 0f)

        fillPaint.shader = null
        textPaint.style = Paint.Style.FILL
        textPaint.textAlign = Paint.Align.CENTER

        // Running head: artist letterspaced above the title, both small, in the line boxes
        // VerseFace's Header stacks them in.
        val geo = FaceGeometry.Verse
        val headerWidth = screen * (1f - 2f * RoundScreenText.sideInsetFor(
                geo.HEADER_BAND_TOP, geo.HEADER_BAND_BOTTOM))
        var y = geometry.bounds.top + screen * geo.HEADER_TOP
        if (showTrackArtist || !isPlayingShown()) {
            val artistText = if (isPlayingShown()) {
                displayArtist()
            } else {
                context.getString(R.string.preview_playback_stopped)
            }
            // The tracking and the .78 alpha are the face's own design; the tracking gives way
            // when the user moves the artist tracking off zero.
            y = drawArtistUnder(
                    canvas, artistText.uppercase(), cx, y, headerWidth,
                    ColorUtils.setAlphaComponent(artistTextColor(), 0xC7),
                    dp(geo.HEADER_ARTIST_SP),
                    designedTracking = geo.HEADER_ARTIST_TRACKING_EM)
        }
        if (showTrackTitle) {
            // VerseFace routes this through AdaptiveTitleText, and designs the line at .92 alpha -
            // titleAlpha preserves an incoming alpha exactly as FaceChrome.titleTextColor does.
            val size = dp(geo.HEADER_TITLE_SP)
            y = drawTitleUnder(
                    canvas, planTitle(headerWidth, size, titleFloor(size), bold = false), cx, y,
                    headerWidth, titleAlpha(ColorUtils.setAlphaComponent(Color.WHITE, 0xEB)))
        }
        val headEnd = y - geometry.bounds.top

        // The reel: the line before, the line being sung with its hairline, and the line after,
        // stacked in VerseBand's boxes and centred on the screen as one block.
        val inset = RoundScreenText.sideInsetFor(VERSE_BAND_TOP, VERSE_BAND_BOTTOM)
        val available = screen * (1f - 2f * inset)
        val neighbourLine = dp(geo.NEIGHBOUR_LINE_HEIGHT_SP)
        val sungLine = dp(geo.CURRENT_LINE_HEIGHT_SP)
        val reelGap = screen * geo.REEL_GAP_FRACTION
        val ruleGap = screen * geo.HAIRLINE_GAP_FRACTION
        val ruleHeight = dp(1f)

        // The words themselves, in the lyrics typeface rather than the track one - see
        // lyricTypeface. letterSpacing is reset because titleTypeface above set the title's.
        textPaint.typeface = lyricTypeface()
        resetTrackTextPaint()
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = dp(geo.CURRENT_SP)
        val sung = splitLines(
                context.getString(R.string.preview_verse_current), available, geo.CURRENT_MAX_LINES)
                .map { ellipsize(it, available) }

        y = cy + screen * (VERSE_BAND_CENTER - 0.5f) -
                (2f * (neighbourLine + reelGap) + sungLine * sung.size +
                        if (internalProgressVisible) ruleGap + ruleHeight else 0f) / 2f

        fun neighbour(text: Int) {
            textPaint.textSize = dp(geo.NEIGHBOUR_SP)
            textPaint.color = onCover(ColorUtils.setAlphaComponent(
                    Color.WHITE, (geo.NEIGHBOUR_ALPHA * 255f).roundToInt()),
                    cx - available / 2f, y, cx + available / 2f, y + neighbourLine, CoverInk.Size.FAINT)
            canvas.drawText(ellipsize(context.getString(text), available), cx,
                    baselineUnder(y, neighbourLine), textPaint)
            y += neighbourLine
        }

        if (geo.showsLineBefore(headEnd / dp(1f), (y - geometry.bounds.top) / dp(1f))) {
            neighbour(R.string.preview_verse_previous)
        } else {
            y += neighbourLine
        }
        y += reelGap
        textPaint.textSize = dp(geo.CURRENT_SP)
        textPaint.color = lettersOnCover(accent, cx - available / 2f, y, cx + available / 2f,
                y + sungLine * sung.size, CoverInk.Size.LARGE)
        sung.forEach { line ->
            canvas.drawText(line, cx, baselineUnder(y, sungLine), textPaint)
            y += sungLine
        }
        textPaint.clearShadowLayer()

        // Hairline: how far through the *current line* playback is, not through the track. The
        // face's own progress indicator, which is why the edge arc defaults off here.
        if (internalProgressVisible) {
            y += ruleGap
            val left = cx - available * geo.HAIRLINE_WIDTH_FRACTION / 2f
            val right = cx + available * geo.HAIRLINE_WIDTH_FRACTION / 2f
            val ruleColor = resolveTint(progressMode, progressCustom, progressDesaturated)
            fillPaint.shader = null
            fun ink(alpha: Int, size: CoverInk.Size) = onCover(
                    ColorUtils.setAlphaComponent(ruleColor, alpha), left, y, right, y + ruleHeight, size)
            fillPaint.color = ink(0x29, CoverInk.Size.FAINT)
            canvas.drawRect(left, y, right, y + ruleHeight, fillPaint)
            fillPaint.color = ink(0xD9, CoverInk.Size.LARGE)
            canvas.drawRect(left, y, left + (right - left) * VERSE_PREVIEW_LINE_PROGRESS,
                    y + ruleHeight, fillPaint)
            y += ruleHeight
        }
        y += reelGap
        neighbour(R.string.preview_verse_next)

        if (trackTimeVisible()) {
            // Back to the track font: the elapsed time is chrome, and the watch draws it through
            // ArtistLineText rather than with the lyric lines. Elapsed only, as on the wrist.
            drawTrackTimeText(
                    canvas, elapsedTimeText(), cx,
                    cy + radius - screen * geo.TIME_BOTTOM_FRACTION, dp(geo.TIME_SP),
                    ColorUtils.setAlphaComponent(Color.WHITE, 0x9E), trackTextFamily(title = false),
                    anchor = TimeAnchor.BOTTOM, designedTracking = geo.TIME_TRACKING_EM)
        }
        // FaceClock, which the watch draws on this face like on every Compose face; the miniature
        // left it out, so the clock's switch, colour and typography changed nothing here.
        if (alwaysShowTime || clockPreviewForced()) {
            drawFaceClock(canvas, geometry.cx, geometry.cy - geometry.radius, dp)
        }
        // The shared mini-button row, as on the watch: MainActivity draws it over every face but
        // the one that hosts it (Chat), so a row switched on here appears over this composition
        // too. This face only defaults it off; leaving it out made "Show mini buttons" and every
        // control under it change nothing in the miniature.
        drawBottomChrome(canvas, geometry.cx, geometry.cy, geometry.radius, dp, "verse")
    }

    /**
     * Canvas twin of the watch's `accentFloorGlow`.
     *
     * The shape comes from [AccentFloorStyle], the one place the watch reads it from too, so the
     * two cannot drift. Only the drawing is duplicated, because `mobile` cannot depend on `wear`
     * and Canvas has no Compose Brush.
     */
    private fun drawAccentFloor(
            canvas: Canvas,
            geometry: PreviewGeometry,
            style: AccentFloorStyle,
            accent: Int,
            alphaScale: Float
    ) {
        if (!style.isVisible) return
        val peak = (style.maxAlpha * alphaScale).coerceIn(0f, 1f)
        if (peak <= 0f) return
        val cx = geometry.cx
        val cy = geometry.cy
        val radius = geometry.radius

        val saved = canvas.saveLayer(geometry.bounds, null)

        fillPaint.xfermode = null
        fillPaint.shader = RadialGradient(
                cx, cy, radius,
                intArrayOf(Color.TRANSPARENT,
                        ColorUtils.setAlphaComponent(accent, (peak * 255).toInt())),
                floatArrayOf(style.innerStop, 1f),
                Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, radius, fillPaint)

        // The mask fractions are of screen height; the screen spans cy-radius..cy+radius.
        fillPaint.shader = LinearGradient(
                0f, cy - radius + radius * 2f * style.maskStart,
                0f, cy - radius + radius * 2f * AccentFloorStyle.MASK_END,
                Color.TRANSPARENT, Color.BLACK, Shader.TileMode.CLAMP)
        fillPaint.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_IN)
        canvas.drawRect(geometry.bounds, fillPaint)

        fillPaint.xfermode = null
        fillPaint.shader = null
        canvas.restoreToCount(saved)
    }

    /**
     * Metadata: a small cover and identity over a table of the track's own details.
     *
     * Drawn with the *live* track's real values where the preview has them and stand-ins where it
     * does not, which is the same compromise drawVersePlayer makes: the phone has no way to run the
     * watch's request/answer round trip from inside a Canvas, and an empty table would tell the user
     * nothing about what the face looks like. The point of the miniature is the arrangement - how
     * many rows fit, how the labels sit against the values - and that is exactly what it shows.
     */
    private fun drawMetadataPlayer(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        val cx = geometry.cx
        val cy = geometry.cy
        val radius = geometry.radius
        val screen = radius * 2f

        fillPaint.shader = null
        textPaint.style = Paint.Style.FILL

        val geo = FaceGeometry.Metadata
        // MetadataFace centres one column on the screen, as wide as the chord its table reaches.
        val width = screen * (1f - 2f * RoundScreenText.sideInsetFor(geo.TABLE_TOP, geo.TABLE_BOTTOM))
        val left = cx - width / 2f

        // Cover, small on purpose: this is the one face where the artwork is the caption and the
        // table is the subject. Hidden entirely is a layout choice, not a shape - see NoteFace's
        // showCover - so the column simply closes up without it.
        val art = if (metadataShowCover && !PlayerBackgroundStyle.fromPreference(artStyle).hidesArtwork)
            faceArtwork() else null
        val coverSide = screen * geo.COVER_FRACTION

        // MetadataFace caps the title at two lines whatever the text mode says: it is this
        // layout's budget, not a behaviour of the text.
        val titleSize = dp(geo.TITLE_SP)
        val titleLine = dp(geo.TITLE_LINE_HEIGHT_SP)
        val titlePlan = if (showTrackTitle) {
            textPaint.typeface = titleTypeface(bold = false)
            textPaint.textSize = titleTypographySpec.scaled(titleSize)
            val lines = splitLines(titleTypographySpec.case.apply(displayTitle()), width,
                    geo.TITLE_MAX_LINES).map { ellipsize(it, width) }
            TitlePlan(textPaint.textSize, lines, marquee = false, designedSize = titleSize)
        } else {
            null
        }
        val artistSize = dp(geo.ARTIST_SP)
        val valueLine = dp(geo.VALUE_SP * geo.VALUE_LINE_HEIGHT)
        val wrappedLine = dp(geo.WRAPPED_VALUE_SP * geo.VALUE_LINE_HEIGHT)
        val rowPadding = dp(geo.ROW_PADDING_DP)
        fun rowHeight(row: PreviewMetadataRow) =
                2f * rowPadding + if (row.wide) wrappedLine * row.lines else valueLine

        val showsClock = alwaysShowTime || clockPreviewForced()
        val header = (if (art != null) coverSide + screen * geo.COVER_GAP_FRACTION else 0f) +
                (titlePlan?.let { it.leading(titleLine) * it.lines.size } ?: 0f) +
                (if (showTrackArtist) artistLineHeight(artistSize) else 0f) +
                screen * geo.TABLE_GAP_FRACTION
        // Asked with the miniature's own measures, as the watch asks with its own.
        val candidates = previewMetadataRows()
        val fit = MetadataColumn.fit(screen, dp(1f), header, candidates.map(::rowHeight),
                clockTypographySpec.scale.takeIf { showsClock })
        val rows = fit.rows.map(candidates::get)
        var y = cy - radius + fit.top

        if (art != null) {
            val rect = RectF(cx - coverSide / 2f, y, cx + coverSide / 2f, y + coverSide)
            val coverShape = CoverShape.fromPreference(metadataCoverShape, CoverShape.ROUNDED)
            canvas.save()
            canvas.clipPath(CoverShapePaths.path(coverShape, rect))
            drawArtwork(canvas, art, rect, 255, filter = AlbumArtFilter.NONE)
            if (coverShape.isMoon) songMoon.draw(canvas, rect, progressFraction())
            canvas.restore()
            y += coverSide + screen * geo.COVER_GAP_FRACTION
        }
        if (titlePlan != null) {
            y = drawTitleUnder(
                    canvas, titlePlan, cx, y, width, titleAlpha(Color.WHITE), lineHeight = titleLine)
        }
        if (showTrackArtist) {
            y = drawArtistUnder(canvas, displayArtist(), cx, y, width, artistTextColor(), artistSize)
        }
        y += screen * geo.TABLE_GAP_FRACTION

        // The table, in the artist's font at its ordinary weight. A right-aligned label column, a
        // gap, and the value in what is left - the split MetadataFace draws, so the miniature
        // shows where a long value will be cut.
        val labelRight = left + dp(geo.LABEL_WIDTH_DP)
        val valueLeft = labelRight + dp(geo.LABEL_GAP_DP)
        val valueWidth = left + width - valueLeft
        val labelColor = ColorUtils.setAlphaComponent(
                Color.WHITE, (geo.LABEL_ALPHA * 255f).roundToInt())
        val valueColor = ColorUtils.setAlphaComponent(
                Color.WHITE, (geo.VALUE_ALPHA * 255f).roundToInt())
        resetTrackTextPaint()
        val tableFont = trackTextFontBase(title = false) ?: fontRegular
        for (row in rows) {
            textPaint.typeface = tableFont
            fun ink(designed: Int) = lettersOnCover(designed, left, y + rowPadding, left + width,
                    y + rowHeight(row) - rowPadding, CoverInk.Size.SMALL)
            if (row.wide) {
                // No label column: the value runs the full width and wraps, which is the whole
                // reason this row is shaped differently on the watch.
                textPaint.textSize = dp(geo.WRAPPED_VALUE_SP)
                textPaint.color = ink(valueColor)
                textPaint.textAlign = Paint.Align.CENTER
                breakAnywhere(row.value, width, row.lines).forEachIndexed { index, line ->
                    canvas.drawText(line, cx,
                            baselineUnder(y + rowPadding + index * wrappedLine, wrappedLine), textPaint)
                }
            } else {
                textPaint.textSize = dp(geo.LABEL_SP)
                textPaint.letterSpacing = geo.LABEL_TRACKING_EM
                textPaint.color = ink(labelColor)
                textPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText(ellipsize(row.label, labelRight - left), labelRight,
                        baselineUnder(y + rowPadding, valueLine), textPaint)

                if (row.playbackPosition) textPaint.typeface = trackTimeTypeface(tableFont)
                textPaint.textSize = dp(geo.VALUE_SP)
                textPaint.letterSpacing = 0f
                textPaint.color = ink(valueColor)
                textPaint.textAlign = Paint.Align.LEFT
                canvas.drawText(ellipsize(row.value, valueWidth), valueLeft,
                        baselineUnder(y + rowPadding, valueLine), textPaint)
            }
            y += rowHeight(row)
        }
        textPaint.clearShadowLayer()
        textPaint.textAlign = Paint.Align.CENTER
        // FaceClock, which the watch draws on this face like on every Compose face; the miniature
        // left it out, so the clock's switch, colour and typography changed nothing here.
        if (showsClock) drawFaceClock(canvas, geometry.cx, geometry.cy - geometry.radius, dp)
        // The shared mini-button row, as on the watch: MainActivity draws it over every face but
        // the one that hosts it (Chat), so a row switched on here appears over this composition
        // too. This face only defaults it off; leaving it out made "Show mini buttons" and every
        // control under it change nothing in the miniature.
        drawBottomChrome(canvas, geometry.cx, geometry.cy, geometry.radius, dp, "metadata")
    }

    /** A stand-in row, carrying what the watch's `MetadataEntry` carries: a label, a value, and how
     *  many lines it may take. [wide] drops the label column. */
    private data class PreviewMetadataRow(
            val label: String,
            val value: String,
            val lines: Int = 1,
            val wide: Boolean = false,
            val playbackPosition: Boolean = false
    )

    /**
     * The rows the miniature stands in with, in the order the watch's `metadataRows` has them
     * compete for the screen, honouring all six group switches so turning any block off is visible
     * here rather than only on the wrist.
     *
     * Credits and Identifiers used to have no sample rows at all, which made their two switches the
     * only ones on the page that changed nothing - on the one face whose entire argument is how
     * much detail fits. Identifiers is off by default, so its row appears only once it is turned
     * on, exactly as on the watch.
     */
    private fun previewMetadataRows(): List<PreviewMetadataRow> {
        val rows = mutableListOf<PreviewMetadataRow>()
        fun group(group: TrackMetadataFields.Group): Boolean {
            val definition = MiscPreferences.metadataGroupPreference(group)
            return readBoolean(definition.key, definition.defaultValue)
        }
        fun add(label: Int, value: String, lines: Int = 1, wide: Boolean = false) {
            rows.add(PreviewMetadataRow(resources.getString(label), value, lines, wide))
        }
        val playback = group(TrackMetadataFields.Group.PLAYBACK)
        if (playback && trackTimeVisible()) {
            // A frozen sample rather than a running counter: the miniature redraws on preference
            // changes, not on a ticker, and animating it here would be a second clock to keep in
            // step with the wrist's for no gain. The point of the row in a preview is that it is
            // there and how much width it wants. It leads, as LivePositionRow does.
            rows.add(PreviewMetadataRow(resources.getString(R.string.preview_metadata_position),
                    "1:23.456 / 3:45", playbackPosition = true))
        }
        if (group(TrackMetadataFields.Group.CORE)) {
            add(R.string.preview_metadata_album,
                    resources.getString(R.string.preview_metadata_album_value))
            add(R.string.preview_metadata_track, "7 / 12")
        }
        if (group(TrackMetadataFields.Group.RELEASE)) {
            add(R.string.preview_metadata_genre,
                    resources.getString(R.string.preview_metadata_genre_value))
            add(R.string.preview_metadata_year, "2019")
        }
        if (group(TrackMetadataFields.Group.CREDITS)) {
            // The already-translated generic artist sample rather than a new string: on a real
            // track the composer is very often the performer, and a name needs no invention.
            add(R.string.preview_metadata_composer,
                    songArtist())
        }
        if (playback) {
            add(R.string.preview_metadata_output,
                    resources.getString(R.string.preview_metadata_output_value))
        }
        if (group(TrackMetadataFields.Group.TECHNICAL)) {
            add(R.string.preview_metadata_format, "FLAC")
            add(R.string.preview_metadata_bitrate, "1041 kbps")
        }
        if (group(TrackMetadataFields.Group.IDENTIFIERS)) {
            add(R.string.preview_metadata_isrc, "GBAYE0601498")
        }
        if (playback) {
            // The full address, three lines of the whole width and no label column - the one value
            // no label column can sit beside. It is what makes the line budget visible: this row
            // alone displaces three others, which is why it comes last.
            add(R.string.preview_metadata_url,
                    "https://cdn.example.com/audio/8f3a91c2/track.m4a?token=b7e4", lines = 3,
                    wide = true)
        }
        return rows
    }

    /**
     * Artist: the performer's picture, their name first, the track underneath.
     *
     * Mirrors `ArtistFace.ArtistTextBlock`. The picture itself is not drawn here - it arrives as
     * the backdrop, exactly as on the watch, where the host substitutes the artist photograph for
     * the album cover in the one artwork pipeline. The miniature substitutes nothing, because the
     * phone has no artist picture to hand for a preview: what it shows is the current cover under
     * this face's typography, which is also what the wrist shows for any artist Deezer does not
     * list. The one thing it must not do is invent a stand-in portrait, which would promise a
     * picture that may never arrive.
     *
     * Both placement controls are honoured, so moving the block on the phone moves it here. The
     * face paints no scrim of its own - legibility over artwork is the shared shading stack's job,
     * which the miniature already draws through drawBackgroundLayers - so neither does this.
     */
    private fun drawArtistPlayer(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        val cx = geometry.cx
        val radius = geometry.radius
        val screen = radius * 2f
        val screenTop = geometry.cy - radius
        val screenDp = min(deviceWidthDp, deviceHeightDp)

        val nameVisible = showTrackArtist || !isPlayingShown()
        val trackVisible = showTrackTitle
        val timeVisible = trackTimeVisible()
        if (nameVisible || trackVisible || timeVisible) {
            // ArtistTextBlock: the block lives between the clock's clearance and a floor that
            // stops at the top of the mini-button row or the Up Next pill, and its height comes
            // from the sizes and the line count actually drawn rather than from the 100% design.
            val miniConfigured = activeMiniButtonIcons().isNotEmpty()
            // Through the mini-button mode, as the watch's `active` is: a row set to "never"
            // reserves no band, and the Up Next pill takes it instead.
            val edgeFraction = ARTIST_EDGE_PADDING_FRACTION
            val topFraction = maxOf(edgeFraction, TitleBand.movedTop(alwaysShowTime))
            val floor = TitleBand.effectiveFloor(
                    1f - edgeFraction, curatedChromeTop(geometry, miniConfigured, dp))
            val band = when (textBlockPosition) {
                TextBlockPosition.MIDDLE -> TitleBand.centredBand(floor)
                else -> TitleBand.movedBand(topFraction, floor)
            }
            val trackPadDp = if (trackVisible) ARTIST_TRACK_TOP_PADDING_DP else 0f
            val timeDp = if (timeVisible) {
                ARTIST_TRACK_TIME_TOP_PADDING_DP +
                        ARTIST_TRACK_TIME_LINE_HEIGHT_SP * trackTimeTypographySpec.scale
            } else 0f
            val nameLineDp = if (nameVisible) ARTIST_NAME_LINE_HEIGHT_SP else 0f
            val textBandDp = (screenDp * band - trackPadDp - timeDp).coerceAtLeast(0f)
            withTextFit(TitleBand.fitScale(
                    bandDp = textBandDp,
                    titleLineDp = if (trackVisible) ARTIST_TRACK_LINE_HEIGHT_SP else 0f,
                    titleScale = titleTypographySpec.scale,
                    artistRowDp = nameLineDp,
                    artistScale = artistTypographySpec.scale)) {
                val ceiling = TitleBand.lineCeiling(
                        bandDp = textBandDp,
                        titleLineDp = ARTIST_TRACK_LINE_HEIGHT_SP,
                        titleScale = titleTypographySpec.scale,
                        artistRowDp = nameLineDp,
                        artistScale = artistTypographySpec.scale)

                fun blockHeight(plan: TitlePlan?): Float =
                        dp(nameLineDp * artistTypographySpec.scale) +
                                (if (plan != null) {
                                    dp(trackPadDp) +
                                            plan.leading(dp(ARTIST_TRACK_LINE_HEIGHT_SP)) *
                                            plan.lines.size
                                } else 0f) +
                                dp(timeDp)

                fun edgesOf(height: Float): Pair<Float, Float> {
                    val fraction = height / screen
                    return when (textBlockPosition) {
                        TextBlockPosition.TOP -> topFraction to (topFraction + fraction)
                        TextBlockPosition.MIDDLE -> (.5f - fraction / 2f) to (.5f + fraction / 2f)
                        else -> (floor - fraction) to floor
                    }
                }

                fun available(plan: TitlePlan?): Float {
                    val (top, bottom) = edgesOf(blockHeight(plan))
                    val inset = maxOf(
                            ARTIST_SIDE_PADDING_FRACTION,
                            if (geometry.round) RoundScreenText.sideInsetFor(top, bottom) else 0f)
                    return screen * (1f - 2f * inset)
                }

                fun plan(width: Float): TitlePlan? = if (trackVisible) {
                    planTitle(width, dp(ARTIST_TRACK_SP), titleFloor(dp(ARTIST_TRACK_SP)),
                            bold = false, maxLines = ceiling)
                } else null

                // The watch settles on the lines its title wrapped to (a deeper block is narrower,
                // which can add a line and never removes one); the same few monotonic passes here.
                var width = available(null)
                var title = plan(width)
                repeat(3) {
                    val narrowed = available(title)
                    if (narrowed < width - .5f) {
                        width = narrowed
                        title = plan(width)
                    }
                }

                val height = blockHeight(title)
                val (_, bottomFraction) = edgesOf(height)
                val bottom = screenTop + screen * bottomFraction
                val align = blockAlign(Paint.Align.LEFT)
                val anchorX = when (align) {
                    Paint.Align.LEFT -> cx - width / 2f
                    Paint.Align.RIGHT -> cx + width / 2f
                    else -> cx
                }

                var y = bottom
                if (timeVisible) {
                    textPaint.textAlign = align
                    drawTrackTimeText(
                            canvas,
                            timeText(),
                            anchorX,
                            y,
                            dp(ARTIST_TRACK_TIME_SP),
                            0x9EFFFFFF.toInt(),
                            // The face's authored family, mirroring the fontFamily ArtistFace
                            // hands TrackTimeText - the fallback the playback-time font key
                            // resolves to while it is `follow`. fontRegular here would show the
                            // system face on the phone and the chosen one on the wrist.
                            trackTextFamily(title = true))
                    y -= dp(timeDp)
                }
                title?.let { plan ->
                    // The track is this face's *title*, drawn one step down from the name - the
                    // inversion the face exists for - with the user's title behaviour, as the
                    // watch's AdaptiveTitleText draws it. Grown upwards from the line above the
                    // time, so a title that wrapped pushes the name up rather than into the time.
                    val leading = plan.leading(dp(ARTIST_TRACK_LINE_HEIGHT_SP))
                    drawTitlePlan(
                            canvas, plan, anchorX, y, width,
                            titleAlpha(ColorUtils.setAlphaComponent(Color.WHITE, 0xC7)),
                            bold = false,
                            lineHeight = dp(ARTIST_TRACK_LINE_HEIGHT_SP),
                            align = align,
                            bottomAnchored = true)
                    y -= dp(trackPadDp) + leading * plan.lines.size
                }
                if (nameVisible) {
                    drawArtistLine(
                            canvas,
                            if (isPlayingShown()) displayArtist()
                            else context.getString(R.string.preview_playback_stopped),
                            anchorX, y, width,
                            artistTextColor(),
                            dp(ARTIST_NAME_SP),
                            bold = true,
                            align = align,
                            sourceGlyph = true,
                            glyphSize = dp(ARTIST_SOURCE_ICON_SIZE_DP))
                }
            }
        }
        // The shared mini-button row draws over this face on the watch, and the face carries the
        // Up Next pill in the same band when no row is configured.
        // FaceClock, which the watch draws on this face like on every Compose face; the miniature
        // left it out, so the clock's switch, colour and typography changed nothing here.
        if (alwaysShowTime || clockPreviewForced()) {
            drawFaceClock(canvas, geometry.cx, geometry.cy - geometry.radius, dp)
        }
        drawBottomChrome(canvas, cx, geometry.cy, radius, dp, "artist")
    }

    /**
     * The Artist always-on: the two lines on black, no picture.
     *
     * Mirrors `ArtistAmbient`, which drops the photograph rather than dimming it - so this must
     * draw no cover either. "artist" is in `AOD_STYLES_OVER_BLACK` for that reason.
     */
    private fun drawArtistAod(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        if (!aodShowTrackInfo) return
        val geo = FaceGeometry.Artist.Ambient
        val screen = geometry.radius * 2f
        val edge = screen * ARTIST_EDGE_PADDING_FRACTION
        val tint = resolvedAodTint()

        val nameSize = dp(geo.NAME_SP)
        val trackSize = dp(geo.TRACK_SP)
        val blockHeight = nameSize + trackSize * 1.6f
        val bottom = blockAnchorY(geometry, blockHeight, edge) ?: (geometry.bounds.bottom - edge)
        // Measured where the two lines are, as on the watch: this low the glass took their first letters.
        val depth = (bottom - geometry.cy) / screen + .5f
        val side = screen * maxOf(ARTIST_SIDE_PADDING_FRACTION,
                RoundScreenText.sideInsetFor(depth - blockHeight / screen, depth))
        val available = screen - side * 2f

        val align = blockAlign(Paint.Align.LEFT)
        val anchorX = when (align) {
            Paint.Align.LEFT -> geometry.cx - available / 2f
            Paint.Align.RIGHT -> geometry.cx + available / 2f
            else -> geometry.cx
        }

        textPaint.style = Paint.Style.FILL
        textPaint.textAlign = align

        val track = if (showTrackTitle) displayTitle() else ""
        var y = bottom
        if (track.isNotEmpty()) {
            textPaint.typeface = titleTypeface(bold = false)
            textPaint.textSize = trackSize
            textPaint.color = ambientColor(tint, geo.TRACK_ALPHA)
            canvas.drawText(ellipsize(track, available), anchorX, y, textPaint)
            y -= trackSize * 1.6f
        }
        val name = when {
            !isPlayingShown() -> context.getString(R.string.preview_playback_stopped)
            showTrackArtist -> displayArtist()
            else -> ""
        }
        if (name.isNotEmpty()) {
            textPaint.typeface = artistTypeface(bold = true)
            textPaint.textSize = nameSize
            textPaint.color = ambientColor(tint, geo.NAME_ALPHA)
            canvas.drawText(ellipsize(name, available), anchorX, y, textPaint)
        }
    }

    private fun drawNotePlayer(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        val cx = geometry.cx
        val cy = geometry.cy
        val radius = geometry.radius
        val screen = radius * 2f

        val accent = albumAccent()
        val backdropHidesArt = PlayerBackgroundStyle.fromPreference(artStyle).hidesArtwork
        val backdropIsDark = backdropHidesArt ||
                !AdaptiveTextContrast.prefersDarkText(SchemeProvenance.coverColorOf(accent))
        // Mirrors NoteFace.noteTitleColor: on a dark backdrop the title takes the palette's
        // tertiary slot so a second colour is visible on a face that paints one line, unless that
        // slot is too close in hue to the artist's colour to read as a second colour. Through
        // accentForText for the same reason the watch does it - Expressive and Desaturated hand
        // over the cover's raw swatches, which on a dark album are near-black.
        val titleColor = when {
            !backdropIsDark -> ColorUtils.setAlphaComponent(Color.BLACK, 0xDE)
            else -> globalTriad().tertiary.takeIf {
                ColorHarmony.hueDistance(it, artistTextColor()) >=
                        ColorHarmony.MIN_DUOTONE_HUE_GAP
            }?.let(::accentForText) ?: Color.WHITE
        }

        fillPaint.shader = null
        textPaint.style = Paint.Style.FILL
        textPaint.textAlign = Paint.Align.CENTER

        // Hiding the cover zeroes both the size and the gap together, mirroring NoteFace: with
        // nothing occupying the top of the block the sentence alone is what the centred block
        // measures, rather than leaving the disc's gap as dead space above it.
        val discSize = if (noteShowCover) {
            (screen * NOTE_COVER_FRACTION).coerceIn(dp(34f), dp(60f))
        } else 0f
        val blockGap = if (noteShowCover) screen * .05f else 0f

        // "Artist: Title", artist bold in the accent. The sentence is this face's *title*, so it
        // follows the user's Title text behaviour exactly as every other face's does - the watch
        // runs it through AdaptiveTitleText, so the miniature plans it with planTitle rather than
        // drawing one fixed ellipsized line. It used to do the latter, which left the setting
        // looking inert here. The plan is measured with the title typeface for the whole sentence
        // while the artist run is drawn bold: a wrap can therefore land a word early on a very
        // long artist, which is the one place this mirror is an approximation rather than a copy.
        val artistText = if (isPlayingShown()) {
            displayArtist()
        } else {
            context.getString(R.string.preview_playback_stopped)
        }
        val showArtist = showTrackArtist || !isPlayingShown()
        val inset = RoundScreenText.sideInsetForLines(.52f, dp(19f) / screen, NOTE_MAX_LINES)
        val available = screen * (1f - 2f * inset)
        // Each half cased by its own typography spec before joining, the same reason NoteFace's
        // NoteLine cases its two spans independently rather than the assembled sentence - the
        // artist and title cases are independent settings, and casing the whole line by only one
        // of them would silently apply it to text it does not own.
        val artistPart =
                if (showArtist) "${artistTypographySpec.case.apply(artistText)}: " else ""
        val titlePart =
                if (showTrackTitle) titleTypographySpec.case.apply(displayTitle()) else ""
        val sentence = artistPart + titlePart
        textPaint.letterSpacing = titleTypographySpec.trackingEm
        val plan = planTitle(
                available,
                dp(16f),
                titleFloor(dp(16f)),
                textOverride = sentence,
                bold = false,
                maxLines = NOTE_MAX_LINES,
                applyCase = false)
        textPaint.typeface = titleTypeface(bold = false)
        textPaint.textSize = plan.size
        val fm = textPaint.fontMetrics
        val lineHeight = fm.descent - fm.ascent

        // Cover disc, sitting above the line - the block as a whole is centred, so a sentence that
        // wrapped lifts the artwork instead of running off the bottom. With both lines hidden the
        // disc is the whole block, as the face's own Column is when NoteLine draws nothing.
        val lineCount = if (sentence.isEmpty()) 0 else plan.lines.size
        // Once the block is moved the elapsed readout travels with it rather than staying a
        // footer, exactly as NoteFace does - so it is part of the block's height here too.
        val movedTime = textBlockPosition != TextBlockPosition.FOLLOW && trackTimeVisible()
        val timeBlock = if (movedTime) screen * .04f + dp(11f) else 0f
        val blockHeight = discSize + (if (lineCount == 0 || !noteShowCover) 0f else
            blockGap + lineHeight * lineCount) + timeBlock
        // Note offers the vertical control only: aligning would drag the cover disc, which is
        // artwork rather than track text. Top and bottom are measured off the glass with the same
        // edge margin the watch's own block keeps.
        val edge = screen * NOTE_BLOCK_EDGE_FRACTION
        val blockTop = when (textBlockPosition) {
            TextBlockPosition.TOP -> geometry.bounds.top + edge
            TextBlockPosition.BOTTOM -> geometry.bounds.bottom - edge - blockHeight
            else -> cy - blockHeight / 2f
        }
        val discCy = blockTop + discSize / 2f
        val art = faceArtwork()
        if (noteShowCover) {
            val discRect = RectF(
                    cx - discSize / 2f, discCy - discSize / 2f,
                    cx + discSize / 2f, discCy + discSize / 2f)
            // The same shared silhouette Carousel's cards are cut to, so one vocabulary answers
            // both faces here as it does on the watch. A circle is only this face's default, not
            // its shape.
            val discShape = CoverShape.fromPreference(noteCoverShape, CoverShape.CIRCLE)
            canvas.save()
            canvas.clipPath(CoverShapePaths.path(discShape, discRect))
            if (art != null) {
                drawArtwork(canvas, art, discRect, 255, filter = AlbumArtFilter.NONE)
            } else {
                fillPaint.color = ColorUtils.setAlphaComponent(accent, 0x80)
                canvas.drawRect(discRect, fillPaint)
            }
            if (discShape.isMoon) songMoon.draw(canvas, discRect, progressFraction())
            canvas.restore()
        }

        val sentenceTop = discCy + discSize / 2f + blockGap
        val sentenceWidth = minOf(plan.lines.maxOfOrNull { textPaint.measureText(it) } ?: 0f, available)
        fun place(ink: Int, lead: Int = ink) = lettersAt(ink, cx - sentenceWidth / 2f, sentenceTop,
                cx + sentenceWidth / 2f, sentenceTop + lineHeight * lineCount, CoverInk.Size.LARGE, lead)
        // One sentence, so the artist goes the way of the title.
        val artistInk = artistTextColor().let {
            if (!artistHeld) it
            else place(it, if (titleHeld && showTrackTitle) titleAlpha(titleColor) else it).ink
        }
        if (lineCount > 0) drawNoteSentence(
                canvas,
                plan,
                artistPart.length,
                cx,
                sentenceTop - fm.ascent,
                available,
                lineHeight,
                artistAlpha(artistInk),
                // Through titleAlpha, like every other face's title draw: this one used the literal
                // colour, so the user's chosen title colour and opacity were the one thing the Note
                // miniature would not show - and the tertiary substitution above must lose to an
                // explicit choice here exactly as it does in NoteFace.noteTitleColor.
                titleOnCover(titleAlpha(titleColor), cx, sentenceTop - fm.ascent, sentenceWidth,
                        lineCount, lineHeight),
                // The sentence is drawn in two inks by one call, which has one shadow: the title's.
                shadowed = titleHeld && titleShadowSpec.isNone && place(titleAlpha(titleColor)).shadowed)

        if (trackTimeVisible()) {
            textPaint.textAlign = Paint.Align.CENTER
            // Follow keeps the designed footer at the foot of the screen, standing on NoteFace's
            // bottom padding; a moved block takes the readout with it, or the sentence and its
            // time end up at opposite ends of the face.
            val timeY = if (movedTime) {
                blockTop + blockHeight - dp(11f) * .2f
            } else {
                cy + radius - screen * .07f
            }
            drawTrackTimeText(
                    canvas, timeText(), cx, timeY, dp(11f),
                    ColorUtils.setAlphaComponent(titleColor, 0x8C), trackTextFamily(title = false),
                    anchor = if (movedTime) TimeAnchor.BASELINE else TimeAnchor.BOTTOM)
        }

        if (alwaysShowTime || clockPreviewForced()) {
            drawFaceClock(canvas, cx, cy - radius, dp)
        }
        // Mini buttons stay on for this face, so the shared bottom chrome is drawn as usual.
        drawBottomChrome(canvas, cx, cy, radius, dp, "note")
    }

    /**
     * Draws the Note face's `Artist: Title` sentence from an already-resolved [plan].
     *
     * Not [drawTitlePlan], which draws one run in one colour: this line is two - the artist in the
     * accent, the title in whatever reads against the backdrop - flowing as a single sentence, and
     * that is the whole composition. [artistChars] is where the artist run ends in the planned
     * text, which is how each wrapped line works out its own split point.
     */
    private fun drawNoteSentence(
            canvas: Canvas,
            plan: TitlePlan,
            artistChars: Int,
            cx: Float,
            baseline: Float,
            availWidth: Float,
            lineHeight: Float,
            artistColor: Int,
            titleColor: Int,
            shadowed: Boolean
    ) {
        textPaint.textSize = plan.size
        fun runs(line: String, consumed: Int): List<TextRun> {
            val split = (artistChars - consumed).coerceIn(0, line.length)
            val runs = listOf(
                    TextRun(line.take(split), artistColor, artistTypeface(bold = true),
                            artistTypographySpec.trackingEm),
                    TextRun(line.drop(split), titleColor, titleTypeface(bold = false),
                            titleTypographySpec.trackingEm))
                    .filter { it.text.isNotEmpty() }
            // After the typefaces, which put the user's own shadow on the paint, or none.
            if (shadowed) {
                textPaint.setShadowLayer(CoverInk.SHADOW_BLUR_DP * previewDpScale, 0f, 0f, CoverInk.SHADOW)
            }
            return runs
        }

        if (plan.marquee) {
            val sentence = runs(plan.lines.first(), 0)
            if (MarqueeMotion.overflows(sentence.map(::measureRun).sum(), availWidth)) {
                drawMarqueeRuns(canvas, sentence, cx, baseline, availWidth)
                return
            }
        }
        var consumed = 0
        plan.lines.forEachIndexed { index, line ->
            // The sentence is this face's title, so it wears the title's outline and plate, as
            // NoteFace's AdaptiveTitleText does; the miniature drew it bare.
            drawTextRuns(canvas, runs(line, consumed), cx, baseline + index * lineHeight,
                    outline = titleOutlineSpec, backdrop = titleBackdropSpec)
            // splitLines rejoins each line's words with a single space, so every line boundary
            // swallowed exactly one character of the sentence.
            consumed += line.length + 1
        }
    }

    /**
     * Miniature of the Split face: cover in the top band, a solid album-coloured panel below it
     * holding artist and title, and the source-app badge straddling the seam right of centre.
     *
     * Mirrors `SplitFace.kt` by hand (`mobile` cannot depend on `wear`), including the text-colour
     * decision: both sides call [AdaptiveTextContrast.prefersDarkText] on the same panel colour, so
     * the preview cannot claim white text where the watch will draw black.
     */
    private fun drawSplitPlayer(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float
    ) {
        val cx = geometry.cx
        val cy = geometry.cy
        val radius = geometry.radius
        val screen = radius * 2f
        val screenTop = cy - radius
        val seamY = screenTop + screen * SPLIT_SEAM_FRACTION

        val panelColor = tonal(albumAccent(), SPLIT_PANEL_LIGHTNESS, .18f, .62f)
        val darkText = AdaptiveTextContrast.prefersDarkText(panelColor)
        val primary = ColorUtils.setAlphaComponent(
                if (darkText) Color.BLACK else Color.WHITE, if (darkText) 0xDE else 0xFF)
        val secondary = ColorUtils.setAlphaComponent(
                if (darkText) Color.BLACK else Color.WHITE, if (darkText) 0x94 else 0xB3)

        fillPaint.shader = null

        val screenRect = RectF(cx - radius, screenTop, cx + radius, cy + radius)
        val coverRect = RectF(cx - radius, screenTop, cx + radius, seamY)
        val panelRect = RectF(cx - radius, seamY, cx + radius, cy + radius)
        val art = faceArtwork()
        val artVisible = art != null && !PlayerBackgroundStyle.fromPreference(artStyle).hidesArtwork

        if (splitPanel == SplitPanelStyle.BLUR && artVisible) {
            // One image across the whole screen, sharp above the seam and blurred below it -
            // mirroring SplitFace.ContinuousBackdrop. Both copies are mapped to the *screen*
            // rectangle and then clipped, never fitted into their own band: fitting the lower one
            // to the panel would crop it differently and the seam would stop being one picture.
            canvas.save()
            canvas.clipRect(coverRect)
            drawArtwork(canvas, art, screenRect, 255, filter = AlbumArtFilter.NONE)
            canvas.restore()

            canvas.save()
            canvas.clipRect(panelRect)
            // Panel first, artwork over it at a fixed alpha - the same order the face composites
            // in, and for the same reason: the panel colour is what the text contrast was decided
            // against, so it has to be the base rather than a wash.
            fillPaint.color = panelColor
            canvas.drawRect(panelRect, fillPaint)
            drawArtwork(
                    canvas,
                    blurredPanel(art, albumBlurRadius.coerceAtLeast(26)),
                    screenRect,
                    SPLIT_PANEL_ART_ALPHA,
                    filter = AlbumArtFilter.NONE)
            canvas.restore()
        } else {
            // Cover band. Painted over a panel-tinted base so a transparent or absent cover still
            // reads as the two-tone composition rather than showing the window through.
            fillPaint.color = ColorUtils.setAlphaComponent(panelColor, 0xB3)
            canvas.drawRect(coverRect, fillPaint)
            if (artVisible) {
                canvas.save()
                canvas.clipRect(coverRect)
                drawArtwork(canvas, art, coverRect, 255, filter = AlbumArtFilter.NONE)
                canvas.restore()
            }

            // Solid panel.
            fillPaint.color = panelColor
            canvas.drawRect(panelRect, fillPaint)
        }

        // Split owns an opaque backdrop, so the shared layers must be placed after it or they
        // are completely covered. Keep them below the card's text and badge, matching the face.
        drawBackgroundLayers(canvas, geometry)
        drawCoverFrame(canvas, geometry, "split")

        // Artist over title, left-aligned, inset for the narrowing round chord.
        val inset = RoundScreenText.sideInsetFor(
                SPLIT_SEAM_FRACTION + .04f, SPLIT_SEAM_FRACTION + .28f)
        val textLeft = cx - radius + screen * inset
        val available = screen * (1f - 2f * inset)
        textPaint.style = Paint.Style.FILL
        textPaint.textAlign = Paint.Align.LEFT
        // Past the sizes the panel holds, the artist and the title shrink together - the same
        // TitleBand.fitScale SplitFace applies.
        val splitArtistDrawn = showTrackArtist || !isPlayingShown()
        val textFit = TitleBand.fitScale(
                bandDp = min(deviceWidthDp, deviceHeightDp) *
                        (TitleBand.SPLIT_FLOOR - TitleBand.SPLIT_TOP),
                titleLineDp = if (showTrackTitle) TitleBand.SPLIT_TITLE_LINE_DP else 0f,
                titleScale = titleTypographySpec.scale,
                artistRowDp = if (splitArtistDrawn) TitleBand.SPLIT_ARTIST_ROW_DP else 0f,
                artistScale = artistTypographySpec.scale)
        withTextFit(textFit) {
            var baseline = seamY + screen * .04f + dp(11f)
            if (showTrackArtist || !isPlayingShown()) {
                // The panel-contrast colour until the user picks an artist colour - as SplitFace does.
                val artistColor = if (artistColorChosen() && isPlayingShown()) {
                    artistTextColor()
                } else {
                    secondary
                }
                val artistText = if (isPlayingShown()) {
                    displayArtist()
                } else {
                    context.getString(R.string.preview_playback_stopped)
                }
                // Through drawArtistLine, the miniature's ArtistLineText, which is what SplitFace
                // draws this line with. It was bare text, so the artist's opacity, case, outline,
                // plate, overflow mode and alignment all changed nothing on this face.
                drawArtistLine(canvas, artistText, textLeft, baseline, available, artistColor,
                        dp(12f), align = Paint.Align.LEFT)
                baseline += dp(16f)
            }
            if (showTrackTitle) {
                // SplitFace uses AdaptiveTitleText here rather than a bare two-line wrap, precisely so
                // the panel never breaks a word badly; the preview has to follow or the two disagree
                // on the one face whose title has a whole panel to itself.
                drawAdaptiveTitle(
                        canvas,
                        textLeft,
                        baseline,
                        available,
                        dp(16f),
                        titleAlpha(primary),
                        align = Paint.Align.LEFT,
                        // The panel's band ends before the bezel - the same TitleBand ceiling
                        // SplitFace passes.
                        maxLines = TitleBand.lineCeiling(
                                bandDp = min(deviceWidthDp, deviceHeightDp) *
                                        (TitleBand.SPLIT_FLOOR - TitleBand.SPLIT_TOP),
                                titleLineDp = TitleBand.SPLIT_TITLE_LINE_DP,
                                titleScale = titleTypographySpec.scale,
                                artistRowDp = if (showTrackArtist || !isPlayingShown()) {
                                    TitleBand.SPLIT_ARTIST_ROW_DP
                                } else 0f,
                                artistScale = artistTypographySpec.scale))
            }
        }

        // Source icon on the seam, right of centre. Drawn bare - no disc, no ring - matching
        // SplitFace.SourceBadge, which dropped both so the glyph is the only mark on the seam.
        // SplitFace scales the glyph before applying its 26–52dp safety bounds, then anchors its
        // right edge. Keeping that order makes the preview honest at the 50%/200% extremes.
        val badgeDiameter = (screen * SPLIT_BADGE_FRACTION * sourceIconTypographySpec.scale)
                .coerceIn(dp(26f), dp(52f))
        val badgeCx = cx + radius - screen * .10f - badgeDiameter / 2f
        if (showSourceIcon) {
            // The playing app's real mark, not this app's launcher icon. SourceBadge tints a
            // template to whatever reads on the panel and leaves a launcher-icon fallback alone,
            // circle-clipping only that fallback - a template is already a shape on transparency
            // and clipping it just cuts the glyph.
            val onPanel = if (darkText) {
                ColorUtils.setAlphaComponent(Color.BLACK, 0xD9)
            } else {
                Color.WHITE
            }
            val half = badgeDiameter / 2f
            drawSourceGlyph(
                    canvas, badgeCx, seamY, badgeDiameter,
                    onCover(onPanel, badgeCx - half, seamY - half, badgeCx + half, seamY + half),
                    cornerFraction = if (sourceGlyphTintable) 0f else .5f)
        }

        if (alwaysShowTime || clockPreviewForced()) {
            drawFaceClock(canvas, cx, cy - radius, dp)
        }
        // The shared mini-button row, as on the watch: MainActivity draws it over every face but
        // the one that hosts it (Chat), so a row switched on here appears over this composition
        // too. This face only defaults it off; leaving it out made "Show mini buttons" and every
        // control under it change nothing in the miniature.
        drawBottomChrome(canvas, geometry.cx, geometry.cy, geometry.radius, dp, "split")
    }

    /** What one curated face designs for its artist line, beyond the size. */
    private data class CuratedArtistStyle(
            val alpha: Int,
            val trackingEm: Float,
            val uppercase: Boolean
    )

    /**
     * The artist treatment each curated layout composes, mirroring its `*Metadata` composable.
     *
     * The preview used to draw one styling for all of them - opaque, untracked, sentence case -
     * because five faces share `header()` here while the watch gives each its own. That flattened
     * exactly the detail these layouts are distinguished by: Eclipse's widely tracked whisper and
     * Vinyl's tight cap-line read as the same row.
     *
     * The size and the tracking are the ones the watch reads, from [FaceGeometry.CuratedText].
     */
    private fun curatedArtistStyle(kind: String): CuratedArtistStyle = when (kind) {
        // .58
        "vinyl" -> CuratedArtistStyle(
                0x94, FaceGeometry.CuratedText.VINYL_ARTIST_TRACKING_EM, uppercase = true)
        // .76
        "poster" -> CuratedArtistStyle(
                0xC2, FaceGeometry.CuratedText.POSTER_ARTIST_TRACKING_EM, uppercase = true)
        // .62
        "studio" -> CuratedArtistStyle(
                0x9E, FaceGeometry.CuratedText.STUDIO_ARTIST_TRACKING_EM, uppercase = true)
        // .70 - the one that stays sentence case
        "halo" -> CuratedArtistStyle(
                0xB3, FaceGeometry.CuratedText.HALO_ARTIST_TRACKING_EM, uppercase = false)
        // .48. The face also sets FontWeight.Light, which this preview has no lighter face to draw
        // with - the two available weights are regular and bold.
        "eclipse" -> CuratedArtistStyle(
                0x7A, FaceGeometry.CuratedText.ECLIPSE_ARTIST_TRACKING_EM, uppercase = true)
        // .70, untracked: Material's line is a plain 13sp row, not a caption.
        "material" -> CuratedArtistStyle(0xB3, 0f, uppercase = false)
        else -> CuratedArtistStyle(0xFF, 0f, uppercase = false)
    }

    /** Shared preview renderer for the curated watch-first layouts. They intentionally expose a
     * single play/pause focus and leave shortcuts to the configured mini-button row. */
    /**
     * Poster's and Studio's block of track text, mirroring the watch's `TitleAnchoredMetadata`.
     *
     * Centred until the user moves it. Sent to the top it starts under the clock (or the edge
     * margin); sent to the bottom it ends where the face's own controls begin, [faceFloor], or
     * where the shared chrome in the bottom band starts when that is higher, [chromeTop] (see
     * [curatedChromeTop]). The title
     * goes through [drawTitlePlan] like every other face's, and a moved block is settled against
     * the chord its lines really reach, as the watch settles on the lines its title wrapped to.
     *
     * Both faces used to draw the title in plain white straight onto the canvas and always centre
     * the block: in the miniature of the default face the title's colour, opacity, outline,
     * backdrop and alignment did nothing, and choosing a position moved nothing.
     */
    private fun drawTitleAnchoredBlock(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float,
            faceFloor: Float,
            chromeTop: Float,
            widthFraction: Float,
            titleSize: Float,
            titleLineDp: Float,
            artistRowDp: Float,
            artistSize: Float,
            artistGap: Float,
            artistStyle: CuratedArtistStyle,
            artistColor: Int,
            titleVisible: Boolean,
            artistVisible: Boolean
    ) {
        val cx = geometry.cx
        val cy = geometry.cy
        val screenTop = cy - geometry.radius
        val screenDiameter = geometry.radius * 2f
        val stop = TitleBand.effectiveFloor(faceFloor, minOf(chromeTop, 1f - TitleBand.EDGE_MARGIN))
        // Past the sizes the room holds, the title and the artist shrink together - the watch's
        // curatedTextFit, the artist row counted twice while "Centre the title" hangs half of it
        // below the block.
        val moved = textBlockPosition == TextBlockPosition.TOP ||
                textBlockPosition == TextBlockPosition.BOTTOM
        val anchored = titleCentered && titleVisible && artistVisible && !moved
        val textFit = TitleBand.fitScale(
                bandDp = min(deviceWidthDp, deviceHeightDp) * if (moved) {
                    TitleBand.movedBand(TitleBand.movedTop(alwaysShowTime), stop)
                } else {
                    TitleBand.centredBand(stop)
                },
                titleLineDp = if (titleVisible) titleLineDp else 0f,
                titleScale = titleTypographySpec.scale,
                artistRowDp = if (artistVisible) artistRowDp * (if (anchored) 2f else 1f) else 0f,
                artistScale = artistTypographySpec.scale)
        withTextFit(textFit) {
            val ceiling = curatedTitleCeiling(stop, titleLineDp, artistRowDp, artistVisible)
            val columnWidth = screenDiameter * widthFraction
            // The watch passes the title an explicit line height, so its lines sit that far apart -
            // at the size the title settled on (TitlePlan.leading), as the watch restates it in em.
            val titleLineH = dp(titleLineDp)
            fun lineHOf(plan: TitlePlan?): Float = plan?.leading(titleLineH) ?: titleLineH

            textPaint.typeface = artistTypeface(bold = false)
            textPaint.textSize = artistTypographySpec.scaled(artistSize)
            val artistFm = textPaint.fontMetrics
            val artistLineH = artistFm.descent - artistFm.ascent

            fun heightOf(plan: TitlePlan?): Float =
                    (if (plan != null) lineHOf(plan) * plan.lines.size else 0f) +
                            (if (plan != null && artistVisible) artistGap else 0f) +
                            (if (artistVisible) artistLineH else 0f)

            // TitleAnchoredMetadata: centred (the title's own centre on the middle when "Centre the
            // title" is on), or against the clock's clearance / the floor once moved.
            fun topOf(height: Float, titleHeight: Float): Float = when (textBlockPosition) {
                TextBlockPosition.TOP -> screenTop + screenDiameter * TitleBand.movedTop(alwaysShowTime)
                TextBlockPosition.BOTTOM -> screenTop + screenDiameter * stop - height
                TextBlockPosition.FOLLOW, TextBlockPosition.MIDDLE ->
                    cy - height / 2f + titleAnchorShift(height, 0f, titleHeight, titleVisible)
            }

            var titleWidth = columnWidth
            var plan: TitlePlan? = if (titleVisible) {
                planTitle(columnWidth, titleSize, titleFloor(titleSize), maxLines = ceiling)
            } else {
                null
            }
            var height = heightOf(plan)
            var top = topOf(height, lineHOf(plan) * (plan?.lines?.size ?: 0))
            // Moved or lined up on a side, the title has to fit the glass at the depth its lines
            // reach, and fitting can add a line, which reaches deeper - a few monotonic passes settle
            // it, the shape of the watch's onLineCount settle. Unmoved, blockLine is the identity.
            if (textBlockAlign != TextBlockAlign.FOLLOW || textBlockPosition != TextBlockPosition.FOLLOW) {
                repeat(3) {
                    val current = plan ?: return@repeat
                    val narrowed = blockLine(Paint.Align.CENTER, cx, columnWidth,
                            top, top + lineHOf(current) * current.lines.size).width
                    if (narrowed < titleWidth - .5f) {
                        titleWidth = narrowed
                        val replanned = planTitle(titleWidth, titleSize, titleFloor(titleSize), maxLines = ceiling)
                        plan = replanned
                        height = heightOf(replanned)
                        top = topOf(height, lineHOf(replanned) * replanned.lines.size)
                    }
                }
            }

            var y = top
            plan?.let { title ->
                textPaint.typeface = titleTypeface(bold = true)
                textPaint.textSize = title.size
                val titleFm = textPaint.fontMetrics
                // The glyphs sit in the middle of each line box, as Compose places them.
                val firstBaseline = y + (lineHOf(title) - (titleFm.descent - titleFm.ascent)) / 2f - titleFm.ascent
                drawTitlePlan(canvas, title, cx, firstBaseline, titleWidth, titleAlpha(Color.WHITE),
                        bold = true, lineHeight = titleLineH)
                y += lineHOf(title) * title.lines.size
            }
            if (artistVisible) {
                if (plan != null) y += artistGap
                val ink = if (isPlayingShown()) artistColor else Color.WHITE
                val label = if (isPlayingShown()) displayArtist()
                else context.getString(R.string.preview_playback_stopped)
                drawArtistLine(
                        canvas,
                        if (artistStyle.uppercase) label.uppercase() else label,
                        cx, y - artistFm.ascent, geometry.radius * 1.35f,
                        ColorUtils.setAlphaComponent(ink, artistStyle.alpha),
                        artistSize,
                        designedTracking = artistStyle.trackingEm,
                        sourceGlyph = true, glyphSize = dp(10f))
            }
        }
    }

    /**
     * Where the shared chrome in a curated face's bottom band begins, as a screen fraction - the
     * preview's half of the watch's `miniButtonsTopFraction`: the configured mini-button row, else
     * the Up Next pill while it shows, else 1.
     */
    private fun curatedChromeTop(
            geometry: PreviewGeometry,
            miniConfigured: Boolean,
            dp: (Float) -> Float
    ): Float {
        val screenTop = geometry.cy - geometry.radius
        val diameter = geometry.radius * 2f
        val chrome = miniRowTopY(miniConfigured, geometry.radius, geometry.cy, dp)
                ?.let { (it - screenTop) / diameter }
                ?: if (!miniConfigured && showUpNextPill && isPlayingShown()) {
                    TitleBand.UP_NEXT_PILL_TOP
                } else {
                    1f
                }
        return chrome
    }

    /**
     * The watch's `TrackFooter` placement for Poster and Studio: the face's own offset below the
     * centre ([designed], a screen fraction), lifted clear of the chrome at [chromeTop] the way
     * the watch lifts it - for the Up Next pill as well as a mini-button row.
     */
    private fun curatedFooterOffset(
            designed: Float,
            chromeTop: Float,
            screenDiameter: Float,
            dp: (Float) -> Float
    ): Float = TitleBand.footerOffset(designed, chromeTop, dp(10f) / screenDiameter)

    private fun drawCuratedPlayer(
            canvas: Canvas,
            geometry: PreviewGeometry,
            dp: (Float) -> Float,
            kind: String
    ) {
        val cx = geometry.cx
        val cy = geometry.cy
        val radius = geometry.radius
        val bounds = geometry.bounds
        val accent = albumAccent()
        val primary = tunedPreviewColor(accent, .62f, .74f)
        val secondary = tunedPreviewColor(
                albumSecondaryAccent(),
                .58f,
                .70f
        )
        val tertiary = tunedPreviewColor(
                albumTertiaryAccent(),
                .62f,
                .72f
        )
        val deep = tunedPreviewColor(accent, .075f, .48f)
        val surfaceColor = tunedPreviewColor(secondary, .16f, .42f)
        val progressColor = resolveTint(progressMode, progressCustom, progressDesaturated)
        val artistColor = if (isPlayingShown()) {
            artistTextColor()
        } else {
            Color.WHITE
        }
        val theme = screenThemeSpec()
        val controlsVisible = playerControlsVisible
        val iconAlpha = (theme.iconAlpha * 255).toInt().coerceIn(0, 255)
        val miniConfigured = activeMiniButtonIcons().isNotEmpty()
        // Through the mini-button mode, as the watch's `active` is: a row set to "never"
        // reserves no band, and the Up Next pill takes it instead.
        val titleVisible = showTrackTitle
        // The stopped/status message remains operational UI even when the artist preference is
        // off, matching the Wear host's metadata visibility policy.
        val artistVisible = showTrackArtist || !isPlayingShown()
        val metadataVisible = titleVisible || artistVisible
        // Mini buttons overlay the layout without switching it to a different compact
        // composition; this mirrors the watch renderer and keeps each theme's identity intact.
        val screenTop = cy - radius
        val screenDiameter = radius * 2f
        val showCompactHeader = metadataVisible

        fillPaint.shader = null
        fun header(topY: Float, compact: Boolean = false, showArtist: Boolean = true) {
            val titleSize = dp(when (kind) {
                "vinyl" -> 12f
                "halo" -> 13f
                "eclipse" -> if (compact) 12f else 15f
                else -> if (compact) 14f else 18f
            })
            val singleLineAdjustment = if (titleVisible.xor(artistVisible && showArtist)) dp(5f) else 0f
            val adjustedTop = topY + singleLineAdjustment
            val artistGap = dp(if (compact) 12f else 14f)
            var artistBaseline = adjustedTop
            if (titleVisible) {
                val rawTitle = displayTitle()
                val title = if (kind == "vinyl" || kind == "eclipse") rawTitle.uppercase() else rawTitle
                val titleWidth = screenDiameter * when (kind) {
                    "vinyl" -> FaceGeometry.CuratedText.VINYL_WIDTH_FRACTION
                    "halo" -> FaceGeometry.CuratedText.HALO_WIDTH_FRACTION
                    "eclipse" -> FaceGeometry.CuratedText.ECLIPSE_WIDTH_FRACTION
                    else -> .69f
                }
                // Every curated header goes through AdaptiveTitleText on the watch, so the whole
                // shrink/wrap/scroll cascade applies here too - this used to be a fixed
                // fits-or-scrolls pair that made the Title text behaviour setting inert on ten
                // faces at once.
                val plan = planTitle(titleWidth, titleSize, titleFloor(titleSize), title)
                val blockHeight = drawTitlePlan(
                        canvas,
                        plan,
                        cx,
                        adjustedTop,
                        titleWidth,
                        titleAlpha(if (kind == "eclipse") 0xE0FFFFFF.toInt() else Color.WHITE))
                // These headers are a Column on the watch, so a wrapped title pushes the artist
                // down rather than being drawn over it. Only the lines past the first add to the
                // designed gap, which keeps the common single-line spacing exactly as tuned.
                artistBaseline = adjustedTop + artistGap +
                        blockHeight / plan.lines.size * (plan.lines.size - 1)
            }
            if (showArtist && artistVisible) {
                val style = curatedArtistStyle(kind)
                val label = if (isPlayingShown()) displayArtist()
                else context.getString(R.string.preview_playback_stopped)
                drawArtistLine(
                        canvas,
                        if (style.uppercase) label.uppercase() else label,
                        cx, artistBaseline, radius * 1.35f,
                        ColorUtils.setAlphaComponent(artistColor, style.alpha),
                        dp(FaceGeometry.CuratedText.CAPTION_SP),
                        designedTracking = style.trackingEm,
                        sourceGlyph = true,
                        glyphSize = dp(10f))
            }
        }

        /** The watch's `rememberHungText`: the text over the disc, the cover or the core of [kind]. */
        fun hungHeader(
                designedTop: Float, subject: Float, titleLineDp: Float, artistRowDp: Float,
                widthFraction: Float, movedBaseline: Float, reach: Float = FaceGeometry.CuratedText.HUNG_REACH
        ) {
            if (textBlockAlign != TextBlockAlign.FOLLOW || textBlockPosition != TextBlockPosition.FOLLOW) {
                header(cy - radius + dp(movedBaseline), compact = kind != "eclipse", showArtist = true)
                return
            }
            val screenDp = min(deviceWidthDp, deviceHeightDp)
            val room = TitleBand.hung(designedTop, subject, alwaysShowTime)
            val titleDp = if (titleVisible) titleLineDp else 0f
            val artistDp = if (artistVisible) artistRowDp else 0f
            withTextFit(TitleBand.fitScale(room.bandDp(screenDp), titleDp, titleTypographySpec.scale,
                    artistDp, artistTypographySpec.scale)) {
                val artistFirst = kind == "vinyl"
                val line = titleDp * titleTypographySpec.scale
                val artist = artistDp * artistTypographySpec.scale
                val ceiling = TitleBand.lineCeiling(room.bandDp(screenDp), titleLineDp,
                        titleTypographySpec.scale, artistDp, artistTypographySpec.scale)
                val alone = if (titleVisible.xor(artistVisible)) 5f else 0f
                val titleSize = dp(if (kind == "vinyl") 12f else 14f)
                val title = if (kind == "halo") displayTitle() else displayTitle().uppercase()
                fun topFor(lines: Int) = room.top(line * lines + artist + alone, screenDp)
                fun widthAt(top: Float, above: Float, tall: Float) = screenDiameter * minOf(widthFraction,
                        TitleBand.widthWithin(reach, top + above / screenDp, tall / screenDp))
                var top = topFor(1)
                var titleWidth = 0f
                var plan: TitlePlan? = null
                if (titleVisible) {
                    // A title that breaks begins higher, where the glass leaves it less width.
                    for (lines in 1..ceiling) {
                        top = topFor(lines)
                        titleWidth = widthAt(top, if (artistFirst) artist else 0f, line)
                        plan = planTitle(titleWidth, titleSize, titleFloor(titleSize), title, maxLines = ceiling)
                        if (plan.lines.size <= lines) break
                    }
                }
                val lines = plan?.lines?.size ?: 1
                var y = screenTop + screenDiameter * top + dp(alone)
                fun artistRow() {
                    if (!artistVisible) return
                    val style = curatedArtistStyle(kind)
                    val label = if (isPlayingShown()) displayArtist()
                            else context.getString(R.string.preview_playback_stopped)
                    val above = (y - screenTop) / screenDiameter - top
                    drawArtistLine(
                            canvas, if (style.uppercase) label.uppercase() else label,
                            cx, y + dp(artist - (if (kind == "halo") 4.5f else 2.5f) * artistTypographySpec.scale),
                            widthAt(top, above * screenDp, artist),
                            ColorUtils.setAlphaComponent(artistColor, style.alpha),
                            dp(FaceGeometry.CuratedText.CAPTION_SP),
                            designedTracking = style.trackingEm, sourceGlyph = true, glyphSize = dp(10f))
                    y += dp(artist)
                }
                if (artistFirst) artistRow()
                plan?.let {
                    drawTitlePlan(canvas, it, cx, y + dp(line) - it.size * .28f, titleWidth,
                            titleAlpha(if (kind == "eclipse") 0xE0FFFFFF.toInt() else Color.WHITE),
                            lineHeight = dp(titleLineDp))
                    y += dp(line) * lines
                }
                if (!artistFirst) artistRow()
            }
        }

        /** The watch's `markShade`: what keeps the white mark on a pale cover. */
        fun markShade(x: Float, y: Float, radius: Float) {
            if (!controlsVisible) return
            fillPaint.shader = RadialGradient(x, y, radius,
                    intArrayOf(0x75000000, 0x6B000000, Color.TRANSPARENT), floatArrayOf(0f, .45f, 1f),
                    Shader.TileMode.CLAMP)
            canvas.drawCircle(x, y, radius, fillPaint)
            fillPaint.shader = null
        }

        fun artwork(rect: RectF, corner: Float, circle: Boolean = false) {
            val path = Path().apply {
                if (circle) addCircle(rect.centerX(), rect.centerY(), rect.width() / 2f, Path.Direction.CW)
                else addRoundRect(rect, corner, corner, Path.Direction.CW)
            }
            canvas.save()
            canvas.clipPath(path)
            val art = if (PlayerBackgroundStyle.fromPreference(artStyle).hidesArtwork) null else faceArtwork()
            if (art != null) {
                drawArtwork(canvas, art, rect, 255, filter = AlbumArtFilter.NONE)
            } else {
                fillPaint.shader = LinearGradient(rect.left, rect.top, rect.right, rect.bottom,
                        intArrayOf(primary, secondary, tertiary), null, Shader.TileMode.CLAMP)
                canvas.drawRect(rect, fillPaint)
                fillPaint.shader = null
            }
            canvas.restore()
        }

        fun playGlyph(x: Float, y: Float, size: Float, tint: Int = Color.WHITE) {
            if (!controlsVisible) return
            val half = size * theme.iconScale / 2f
            drawPlayMark(canvas, isPlayingShown(), x, y, size * theme.iconScale,
                    onCover(tint, x - half, y - half, x + half, y + half), iconAlpha)
        }

        fun progressLine(y: Float, width: Float) {
            if (!internalProgressVisible) return
            val height = dp(4f)
            fun ink(designed: Int, size: CoverInk.Size) = onCover(designed, cx - width / 2f,
                    y - height / 2f, cx + width / 2f, y + height / 2f, size)
            fillPaint.shader = null
            fillPaint.color = ink(0x2CFFFFFF, CoverInk.Size.FAINT)
            canvas.drawRoundRect(cx - width / 2f, y - height / 2f,
                    cx + width / 2f, y + height / 2f, height, height, fillPaint)
            val filled = width * progressFraction()
            if (filled > 0f) {
                fillPaint.shader = null
                fillPaint.color = ink(progressColor, CoverInk.Size.LARGE)
                canvas.drawRoundRect(cx - width / 2f, y - height / 2f,
                        cx - width / 2f + filled, y + height / 2f, height, height, fillPaint)
                fillPaint.shader = null
            }
        }

        when (kind) {
            "depth" -> {
                // Depth owns a full-screen cover even on a hidden backdrop.
                drawArtwork(canvas, faceArtwork(), geometry.bounds, 255, filter = AlbumArtFilter.NONE)
                // Mirrors DepthComposition: two off-axis album hazes, the vignette that makes the
                // rim recede, the floor gradient, grounded text and the hairline progress. Those
                // layers are the whole difference from Immersive at a glance, so the preview has
                // to draw all of them or the two faces look identical in the picker.
                fillPaint.shader = RadialGradient(
                        cx - radius * .40f, cy - radius * .44f, radius * 1.56f,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(rawAlbumAccent(), 0x4D),
                                ColorUtils.setAlphaComponent(rawSecondaryAccent(), 0x29),
                                Color.TRANSPARENT),
                        floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP)
                canvas.drawCircle(cx, cy, radius, fillPaint)
                fillPaint.shader = null

                // Second haze, anchored to the opposite corner at a smaller radius.
                fillPaint.shader = RadialGradient(
                        cx + radius * .56f, cy + radius * .52f, radius * 1.16f,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(rawTertiaryAccent(), 0x38),
                                Color.TRANSPARENT),
                        floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                canvas.drawCircle(cx, cy, radius, fillPaint)
                fillPaint.shader = null

                // The vignette that replaced the parallax as the depth cue - only the outer
                // third darkens, so the centre of the cover reads as sitting forward.
                fillPaint.shader = RadialGradient(
                        cx, cy, radius * 1.24f,
                        intArrayOf(
                                Color.TRANSPARENT,
                                Color.TRANSPARENT,
                                ColorUtils.setAlphaComponent(Color.BLACK, 0x75)),
                        floatArrayOf(0f, .62f, 1f), Shader.TileMode.CLAMP)
                canvas.drawCircle(cx, cy, radius, fillPaint)
                fillPaint.shader = null

                fillPaint.shader = LinearGradient(cx, cy - radius, cx, cy + radius,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(Color.BLACK, 0x4D),
                                Color.TRANSPARENT,
                                Color.TRANSPARENT,
                                ColorUtils.setAlphaComponent(Color.BLACK, 0xCC)),
                        floatArrayOf(0f, .38f, .62f, 1f), Shader.TileMode.CLAMP)
                canvas.drawCircle(cx, cy, radius, fillPaint)
                fillPaint.shader = null

                var y = cy + radius - radius * 2f * .15f
                if (artistVisible) {
                    drawArtistLine(
                            canvas,
                            if (isPlayingShown()) displayArtist()
                            else context.getString(R.string.preview_playback_stopped),
                            cx, y, radius * 1.45f,
                            ColorUtils.setAlphaComponent(artistColor, 0xC7),
                            dp(11f),
                            sourceGlyph = true, glyphSize = dp(13f))
                    y -= dp(16f)
                }
                if (titleVisible) {
                    textPaint.textAlign = Paint.Align.CENTER
                    drawAdaptiveTitle(
                            canvas, cx, y, radius * 1.45f, dp(14f), titleAlpha(Color.WHITE),
                            bottomAnchored = true)
                }
                if (internalProgressVisible) {
                    val half = radius * .78f
                    val lineY = cy + radius - dp(6f)
                    fillPaint.color = ColorUtils.setAlphaComponent(Color.WHITE, 0x2E)
                    canvas.drawRoundRect(cx - half, lineY - dp(1f), cx + half, lineY + dp(1f),
                            dp(1f), dp(1f), fillPaint)
                    fillPaint.color = ColorUtils.setAlphaComponent(liftedAccent(rawAlbumAccent()), 0xEB)
                    canvas.drawRoundRect(cx - half, lineY - dp(1f),
                            cx - half + half * 2f * progressFraction(), lineY + dp(1f),
                            dp(1f), dp(1f), fillPaint)
                }
            }
            "immersive" -> {
                // Mirrors the watch's ImmersiveComposition: the full-bleed cover is already drawn
                // by the background treatment; the title/artist/time sit *grounded at the bottom*
                // of the screen (not under the top bezel), over a soft dark gradient. No centre
                // play/pause - a tap toggles playback. This branch existed on the watch but was
                // missing from the preview, so Immersive previewed with no text at all.
                // The watch's own bottom scrim (transparent → black .74) for text legibility.
                fillPaint.shader = LinearGradient(cx, cy, cx, cy + radius,
                        intArrayOf(Color.TRANSPARENT, ColorUtils.setAlphaComponent(Color.BLACK, 0xBD)),
                        floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(cx - radius, cy, cx + radius, cy + radius, fillPaint)
                fillPaint.shader = null
                val bottomInset = radius * 2f * IMMERSIVE_BOTTOM_PADDING_FRACTION
                val immersiveTextWidth = radius * 2f *
                        (1f - IMMERSIVE_SIDE_PADDING_FRACTION * 2f)
                var y = cy + radius - bottomInset
                if (trackTimeVisible()) {
                    textPaint.textAlign = Paint.Align.CENTER
                    drawTrackTimeText(
                            canvas,
                            timeText(),
                            cx,
                            y,
                            dp(IMMERSIVE_TRACK_TIME_SP),
                            0xA8FFFFFF.toInt(),
                            trackTextFamily(title = false)
                    )
                    y -= dp(
                            IMMERSIVE_TRACK_TIME_TOP_PADDING_DP +
                                    IMMERSIVE_TRACK_TIME_LINE_HEIGHT_SP)
                }
                if (artistVisible) {
                    drawArtistLine(
                            canvas,
                            if (isPlayingShown()) displayArtist()
                            else context.getString(R.string.preview_playback_stopped),
                            cx, y, immersiveTextWidth,
                            ColorUtils.setAlphaComponent(artistColor, 0xD1),
                            dp(IMMERSIVE_ARTIST_SP),
                            sourceGlyph = true,
                            glyphSize = dp(IMMERSIVE_SOURCE_ICON_SIZE_DP))
                    y -= dp(
                            IMMERSIVE_ARTIST_TOP_PADDING_DP + IMMERSIVE_ARTIST_LINE_HEIGHT_SP)
                }
                if (titleVisible) {
                    drawAdaptiveTitle(
                            canvas,
                            cx,
                            y,
                            immersiveTextWidth,
                            dp(IMMERSIVE_TITLE_SP),
                            titleAlpha(Color.WHITE),
                            bottomAnchored = true,
                            lineHeight = dp(IMMERSIVE_TITLE_LINE_HEIGHT_SP))
                }
            }
            "vinyl" -> {
                if (showCompactHeader) {
                    hungHeader(FaceGeometry.CuratedText.VINYL_TOP_FRACTION,
                            FaceGeometry.CuratedText.VINYL_DISC_FRACTION,
                            FaceGeometry.CuratedText.VINYL_TITLE_ROW_DP,
                            FaceGeometry.CuratedText.VINYL_ARTIST_ROW_DP,
                            FaceGeometry.CuratedText.VINYL_WIDTH_FRACTION, movedBaseline = 43f)
                }
                val discR = dp(44f)
                val discY = cy
                val discRect = RectF(cx - discR, discY - discR, cx + discR, discY + discR)
                fillPaint.shader = RadialGradient(cx, discY, discR,
                        intArrayOf(deep, 0xFF18191C.toInt(), 0xFF08090B.toInt(), Color.BLACK),
                        floatArrayOf(0f, .34f, .74f, 1f), Shader.TileMode.CLAMP)
                canvas.drawCircle(cx, discY, discR, fillPaint)
                fillPaint.shader = null
                repeat(11) { index ->
                    strokePaint.strokeWidth = dp(if (index % 3 == 0) .75f else .45f)
                    strokePaint.color = if (index % 3 == 0) 0x13FFFFFF else 0x09FFFFFF
                    canvas.drawCircle(cx, discY, discR * (.36f + index * .056f), strokePaint)
                }
                strokePaint.strokeWidth = discR * .15f
                strokePaint.strokeCap = Paint.Cap.ROUND
                strokePaint.color = 0x1FFFFFFF
                canvas.drawArc(
                        RectF(cx - discR * .82f, discY - discR * .82f,
                                cx + discR * .82f, discY + discR * .82f),
                        206f, 76f, false, strokePaint
                )
                val labelR = discR * .38f
                artwork(
                        RectF(cx - labelR, discY - labelR, cx + labelR, discY + labelR),
                        labelR,
                        circle = true
                )
                fillPaint.color = 0x42000000
                canvas.drawCircle(cx, discY, labelR, fillPaint)
                markShade(cx, discY, labelR)
                strokePaint.strokeWidth = dp(.7f)
                strokePaint.color = 0x38FFFFFF
                canvas.drawCircle(cx, discY, labelR, strokePaint)
                fillPaint.color = 0xB8000000.toInt()
                canvas.drawCircle(cx, discY, labelR * .14f, fillPaint)
                if (internalProgressVisible) {
                    strokePaint.strokeWidth = dp(3f)
                    strokePaint.strokeCap = Paint.Cap.ROUND
                    strokePaint.color = 0x32FFFFFF
                    canvas.drawArc(discRect, -90f, 360f, false, strokePaint)
                    strokePaint.color = progressColor
                    canvas.drawArc(discRect, -90f, progressFraction() * 360f, false, strokePaint)
                }
                playGlyph(cx, discY, dp(15f))
                if (trackTimeVisible()) {
                    drawFooterTime(canvas, geometry, FaceGeometry.CuratedText.VINYL_TIME_OFFSET, dp,
                            .5f + FaceGeometry.CuratedText.VINYL_DISC_FRACTION / 2f)
                }
            }
            "poster" -> {
                // PosterComposition: the block of track text, the play mark lifted off the bottom
                // edge (higher while the progress line is drawn under it), the line and the time.
                val posterProgressShown = !miniConfigured && internalProgressVisible
                val posterChrome = curatedChromeTop(geometry, miniConfigured, dp)
                val posterTime = curatedFooterOffset(
                        if (posterProgressShown) FaceGeometry.Poster.TIME_OFFSET_WITH_LINE
                        else FaceGeometry.Poster.TIME_OFFSET,
                        posterChrome, screenDiameter, dp)
                if (showCompactHeader) {
                    drawTitleAnchoredBlock(
                            canvas, geometry, dp,
                            // The face's controls, or its time line once lifted above the chrome.
                            faceFloor = minOf(
                                    TitleBand.posterFloor(
                                            controls = controlsVisible,
                                            progressLine = posterProgressShown,
                                            trackTime = trackTimeVisible()),
                                    if (trackTimeVisible()) .5f + posterTime - dp(4f) / screenDiameter
                                    else 1f),
                            chromeTop = posterChrome,
                            widthFraction = FaceGeometry.CuratedText.POSTER_WIDTH_FRACTION,
                            titleSize = dp(22f),
                            titleLineDp = FaceGeometry.CuratedText.POSTER_TITLE_LINE_DP,
                            artistRowDp = FaceGeometry.CuratedText.POSTER_ARTIST_ROW_DP,
                            artistSize = dp(FaceGeometry.CuratedText.CAPTION_SP),
                            artistGap = dp(6f),
                            artistStyle = curatedArtistStyle("poster"),
                            artistColor = artistColor,
                            titleVisible = titleVisible,
                            artistVisible = artistVisible)
                }
                // PlayPauseGlyph(state, White, screen * .09f), bottom-centred and lifted .20 of
                // the screen off the edge (.24 with no progress line under it). The miniature used
                // to leave it out on the claim that the watch drew none; it does whenever the
                // player controls are on, and it is what a block sent to the bottom stops above.
                val posterMark = screenDiameter * FaceGeometry.Poster.MARK_FRACTION
                val posterMarkBottom = screenTop + screenDiameter * (1f -
                        if (posterProgressShown) FaceGeometry.Poster.MARK_LIFT_WITH_LINE
                        else FaceGeometry.Poster.MARK_LIFT)
                playGlyph(cx, posterMarkBottom - posterMark / 2f, posterMark)
                if (posterProgressShown) {
                    progressLine(cy + screenDiameter * FaceGeometry.Poster.LINE_OFFSET,
                            screenDiameter * FaceGeometry.Poster.LINE_WIDTH)
                }
                if (trackTimeVisible()) {
                    // On the floor when there's no progress line above it, and lifted clear of
                    // the mini-button row or the Up Next pill (mirrors the watch's TrackFooter).
                    drawTrackTimeText(
                            canvas, timeText(), cx, cy + screenDiameter * posterTime,
                            dp(FaceGeometry.CuratedText.CAPTION_SP), 0xC2FFFFFF.toInt(), trackTextFamily(title = false),
                            anchor = TimeAnchor.CENTER,
                            designedTracking = FaceGeometry.CuratedText.POSTER_TIME_TRACKING_EM)
                }
            }
            "studio" -> {
                // StudioComposition: the block of track text over a progress orb resting .04 of
                // the screen off the bottom edge, the play mark in the bottom of the orb and the
                // time at its centre. The orb used to sit at the miniature's own guess (higher, and
                // larger, than the watch's), so a block that stops above it stopped elsewhere.
                val studioOrbR = screenDiameter * FaceGeometry.Studio.ORB_RADIUS
                val studioOrbBottom = screenTop + screenDiameter * (1f - FaceGeometry.Studio.ORB_LIFT)
                val studioOrbY = studioOrbBottom - studioOrbR
                val studioChrome = curatedChromeTop(geometry, miniConfigured, dp)
                val studioTime = curatedFooterOffset(
                        if (internalProgressVisible) FaceGeometry.Studio.TIME_OFFSET_IN_ORB
                        else FaceGeometry.Studio.TIME_OFFSET,
                        studioChrome, screenDiameter, dp)
                if (showCompactHeader) {
                    drawTitleAnchoredBlock(
                            canvas, geometry, dp,
                            faceFloor = minOf(
                                    TitleBand.studioFloor(
                                            progressOrb = internalProgressVisible,
                                            controls = controlsVisible,
                                            trackTime = trackTimeVisible()),
                                    if (trackTimeVisible()) .5f + studioTime - dp(4f) / screenDiameter
                                    else 1f),
                            chromeTop = studioChrome,
                            widthFraction = FaceGeometry.CuratedText.STUDIO_WIDTH_FRACTION,
                            titleSize = dp(15f),
                            titleLineDp = FaceGeometry.CuratedText.STUDIO_TITLE_LINE_DP,
                            artistRowDp = FaceGeometry.CuratedText.STUDIO_ARTIST_ROW_DP,
                            artistSize = dp(FaceGeometry.CuratedText.CAPTION_SP),
                            artistGap = dp(5f),
                            artistStyle = curatedArtistStyle("studio"),
                            artistColor = artistColor,
                            titleVisible = titleVisible,
                            artistVisible = artistVisible)
                }
                if (internalProgressVisible) {
                    // Drawn inset by its own stroke inside the orb's box, as the watch draws it.
                    val stroke = dp(4f)
                    val arcR = studioOrbR - stroke
                    val arc = RectF(cx - arcR, studioOrbY - arcR, cx + arcR, studioOrbY + arcR)
                    strokePaint.strokeWidth = stroke; strokePaint.strokeCap = Paint.Cap.ROUND
                    fun ink(designed: Int, size: CoverInk.Size) =
                            onCover(designed, arc.left, arc.top, arc.right, arc.bottom, size)
                    strokePaint.color = ink(0x3DFFFFFF, CoverInk.Size.FAINT)
                    canvas.drawArc(arc, -90f, 360f, false, strokePaint)
                    strokePaint.color = ink(progressColor, CoverInk.Size.LARGE)
                    canvas.drawArc(arc, -90f, progressFraction() * 360f, false, strokePaint)
                }
                // PlayPauseGlyph(state, White, orbR * .55f), bottom-centred .04 of the screen off
                // the edge: inside the bottom of the orb when the orb is drawn.
                val studioMark = studioOrbR * FaceGeometry.Studio.MARK_OF_ORB
                playGlyph(cx, studioOrbBottom - studioMark / 2f, studioMark)
                if (trackTimeVisible()) {
                    // Inside the orb when it's drawn, on the floor when it isn't, lifted clear of
                    // the chrome in the bottom band (mirrors the watch's TrackFooter for Studio).
                    drawTrackTimeText(
                            canvas, timeText(), cx, cy + screenDiameter * studioTime,
                            dp(FaceGeometry.CuratedText.CAPTION_SP), 0x9EFFFFFF.toInt(), trackTextFamily(title = false),
                            anchor = TimeAnchor.CENTER,
                            designedTracking = FaceGeometry.CuratedText.STUDIO_TIME_TRACKING_EM)
                }
            }
            "halo" -> {
                if (showCompactHeader) {
                    hungHeader(FaceGeometry.CuratedText.HALO_TOP_FRACTION,
                            FaceGeometry.CuratedText.HALO_COVER_FRACTION,
                            FaceGeometry.CuratedText.HALO_TITLE_LINE_DP,
                            FaceGeometry.CuratedText.HALO_ARTIST_ROW_DP,
                            FaceGeometry.CuratedText.HALO_WIDTH_FRACTION, movedBaseline = 43f)
                }
                val artR = dp(41f)
                val artY = cy
                repeat(3) { index ->
                    strokePaint.strokeWidth = dp(7f - index * 1.5f)
                    strokePaint.color = ColorUtils.setAlphaComponent(
                            intArrayOf(primary, secondary, tertiary)[index], 52 - index * 8)
                    canvas.drawCircle(cx, artY, artR * (.74f + index * .255f), strokePaint)
                }
                val rect = RectF(cx - artR, artY - artR, cx + artR, artY + artR)
                artwork(rect, artR, circle = true)
                if (internalProgressVisible) {
                    strokePaint.strokeWidth = dp(4f); strokePaint.strokeCap = Paint.Cap.ROUND
                    strokePaint.color = 0x30FFFFFF
                    canvas.drawArc(rect, -90f, 360f, false, strokePaint)
                    strokePaint.color = progressColor
                    canvas.drawArc(rect, -90f, progressFraction() * 360f, false, strokePaint)
                }
                markShade(cx, artY, artR * .68f)
                playGlyph(cx, artY, artR * .48f)
                if (trackTimeVisible()) {
                    drawFooterTime(canvas, geometry, FaceGeometry.CuratedText.HALO_TIME_OFFSET, dp,
                            .5f + FaceGeometry.CuratedText.HALO_COVER_FRACTION / 2f)
                }
            }
            "aurora" -> {
                // Mirrors the watch's AuroraComposition: a centered glass card with the metadata
                // Column inside it (artist eyebrow above an italic title, left-aligned), the play
                // focus offset to the card's lower right and the linear progress to its lower
                // left. The old preview drew none of this - see the user-facing mismatch reports.
                val hasMetadata = metadataVisible && showCompactHeader
                val cardW = radius * 1.44f
                val cardH = radius * if (hasMetadata) 1f else .68f
                val cardRect = RectF(cx - cardW / 2f, cy - cardH / 2f, cx + cardW / 2f, cy + cardH / 2f)
                val cardCorner = radius * .15f
                val cardPath = Path().apply {
                    addRoundRect(cardRect, cardCorner, cardCorner, Path.Direction.CW)
                }
                canvas.save()
                canvas.clipPath(cardPath)
                fillPaint.shader = LinearGradient(cardRect.left, cardRect.top,
                        cardRect.right, cardRect.bottom,
                        intArrayOf(
                                ColorUtils.setAlphaComponent(deep, 245),
                                ColorUtils.setAlphaComponent(primary, 133),
                                ColorUtils.setAlphaComponent(secondary, 87),
                                ColorUtils.setAlphaComponent(surfaceColor, 245)
                        ), null, Shader.TileMode.CLAMP)
                canvas.drawRect(cardRect, fillPaint)
                fillPaint.shader = RadialGradient(
                        cardRect.left + cardW * .12f, cardRect.top + cardH * .05f,
                        cardH * .82f,
                        intArrayOf(ColorUtils.setAlphaComponent(tertiary, 143),
                                ColorUtils.setAlphaComponent(primary, 38), Color.TRANSPARENT),
                        floatArrayOf(0f, .42f, 1f), Shader.TileMode.CLAMP)
                canvas.drawRect(cardRect, fillPaint)
                fillPaint.shader = null
                val flare = Path().apply {
                    moveTo(cardRect.left - cardW * .12f, cardRect.top + cardH * .78f)
                    cubicTo(cardRect.left + cardW * .28f, cardRect.top + cardH * .30f,
                            cardRect.left + cardW * .64f, cardRect.top + cardH * 1.08f,
                            cardRect.left + cardW * 1.10f, cardRect.top + cardH * .36f)
                }
                strokePaint.shader = LinearGradient(cardRect.left, cy, cardRect.right, cy,
                        intArrayOf(tertiary, secondary, primary), null, Shader.TileMode.CLAMP)
                strokePaint.strokeWidth = cardH * .12f
                strokePaint.strokeCap = Paint.Cap.ROUND
                strokePaint.alpha = 66
                canvas.drawPath(flare, strokePaint)
                strokePaint.shader = null
                strokePaint.alpha = 255
                canvas.restore()
                strokePaint.strokeWidth = dp(.8f)
                strokePaint.color = 0x3DFFFFFF
                canvas.drawRoundRect(cardRect, cardCorner, cardCorner, strokePaint)

                if (hasMetadata) {
                    val columnWidth = cardW * FaceGeometry.CuratedText.AURORA_CARD_WIDTH_FRACTION
                    val columnLeft = cx - cardW * .06f - columnWidth / 2f
                    textPaint.textAlign = Paint.Align.LEFT
                    val singleLineAdjustment =
                            if (titleVisible.xor(artistVisible)) dp(5f) else 0f
                    var lineY = cy - cardH * .08f + singleLineAdjustment - dp(6f)
                    if (artistVisible) {
                        val artistLabel = if (isPlayingShown()) displayArtist().uppercase()
                        else context.getString(R.string.preview_playback_stopped).uppercase()
                        drawArtistLine(
                                canvas, artistLabel, columnLeft, lineY, columnWidth,
                                ColorUtils.setAlphaComponent(artistColor, 179), dp(FaceGeometry.CuratedText.CAPTION_SP),
                                designedTracking = FaceGeometry.CuratedText.AURORA_ARTIST_TRACKING_EM,
                                align = Paint.Align.LEFT,
                                sourceGlyph = true, glyphSize = dp(10f))
                        lineY += dp(12f)
                    }
                    if (titleVisible) {
                        drawAdaptiveTitle(
                                canvas, columnLeft, lineY + dp(14f), columnWidth, dp(19f),
                                titleAlpha(Color.WHITE), bold = false,
                                align = Paint.Align.LEFT, lineHeight = dp(20f))
                    }
                    textPaint.textAlign = Paint.Align.CENTER
                }

                if (controlsVisible) {
                    val buttonR = radius * (if (miniConfigured) .19f else .22f)
                    val buttonX = if (hasMetadata) cx + cardW * .29f else cx
                    val buttonY = if (hasMetadata) cy + cardH * .30f else cy
                    fillPaint.color = 0x7A000000
                    canvas.drawCircle(buttonX, buttonY, buttonR, fillPaint)
                    strokePaint.strokeWidth = dp(2f)
                    strokePaint.shader = android.graphics.SweepGradient(buttonX, buttonY,
                            intArrayOf(primary, tertiary, secondary, primary), null)
                    canvas.drawCircle(buttonX, buttonY, buttonR, strokePaint)
                    strokePaint.shader = null
                    fillPaint.color = 0x1AFFFFFF
                    canvas.drawCircle(buttonX, buttonY, buttonR * .76f, fillPaint)
                    playGlyph(buttonX, buttonY, buttonR * .68f)
                }
                if (internalProgressVisible) {
                    val progressX = if (hasMetadata) cx - cardW * .15f else cx
                    val progressY = if (hasMetadata) cy + cardH * .31f else cy + cardH * .26f
                    val progressW = cardW * (if (hasMetadata) .43f else .56f)
                    canvas.save()
                    canvas.translate(progressX - cx, 0f)
                    progressLine(progressY, progressW)
                    canvas.restore()
                }
                if (trackTimeVisible()) {
                    drawFooterTime(canvas, geometry, FaceGeometry.CuratedText.AURORA_TIME_OFFSET, dp,
                            FaceGeometry.CuratedText.AURORA_CARD_BOTTOM)
                }
            }
            "eclipse" -> {
                if (internalProgressVisible) {
                    val outer = radius - dp(14f)
                    val arcRect = RectF(cx - outer, cy - outer, cx + outer, cy + outer)
                    strokePaint.strokeWidth = dp(3f); strokePaint.strokeCap = Paint.Cap.ROUND
                    strokePaint.color = ColorUtils.setAlphaComponent(primary, 48)
                    canvas.drawArc(arcRect, 145f, 250f, false, strokePaint)
                    strokePaint.shader = null
                    strokePaint.color = progressColor
                    canvas.drawArc(arcRect, 145f, progressFraction() * 250f, false, strokePaint)
                    strokePaint.shader = null
                }
                if (showCompactHeader) {
                    hungHeader(FaceGeometry.CuratedText.ECLIPSE_TOP_FRACTION,
                            FaceGeometry.CuratedText.ECLIPSE_CORE_FRACTION,
                            FaceGeometry.CuratedText.ECLIPSE_TITLE_LINE_DP,
                            FaceGeometry.CuratedText.ECLIPSE_ARTIST_ROW_DP,
                            FaceGeometry.CuratedText.ECLIPSE_WIDTH_FRACTION, movedBaseline = 49f,
                            reach = if (internalProgressVisible) FaceGeometry.CuratedText.ECLIPSE_ARC_REACH
                                    else FaceGeometry.CuratedText.HUNG_REACH)
                }
                val coreR = dp(28f)
                val coreY = cy
                fillPaint.color = Color.BLACK; canvas.drawCircle(cx, coreY, coreR, fillPaint)
                strokePaint.strokeWidth = dp(2f); strokePaint.shader = android.graphics.SweepGradient(
                        cx, coreY, intArrayOf(primary, secondary, tertiary, primary), null)
                canvas.drawCircle(cx, coreY, coreR, strokePaint); strokePaint.shader = null
                fillPaint.color = ColorUtils.setAlphaComponent(surfaceColor, 105)
                canvas.drawCircle(cx, coreY, coreR * .72f, fillPaint)
                playGlyph(cx, coreY, dp(17f))
                if (trackTimeVisible()) {
                    drawFooterTime(canvas, geometry, FaceGeometry.CuratedText.ECLIPSE_TIME_OFFSET, dp,
                            .5f + FaceGeometry.CuratedText.ECLIPSE_CORE_FRACTION / 2f)
                }
            }
            "spectrum" -> {
                if (showCompactHeader) {
                    val singleLineAdjustment = if (titleVisible.xor(artistVisible)) dp(5f) else 0f
                    val spectrumTitleY = cy - radius + dp(43f) + singleLineAdjustment
                    var spectrumArtistY = spectrumTitleY
                    if (titleVisible) {
                        // SpectrumFace's title is an AdaptiveTitleText designed at .92 alpha; it
                        // was the one curated face still truncating instead of following the mode.
                        val titleWidth = screenDiameter * FaceGeometry.CuratedText.SPECTRUM_WIDTH_FRACTION
                        val plan = planTitle(
                                titleWidth, dp(12f), titleFloor(dp(12f)), displayTitle().uppercase())
                        val blockHeight = drawTitlePlan(
                                canvas, plan, cx, spectrumTitleY, titleWidth,
                                titleAlpha(0xEAFFFFFF.toInt()))
                        spectrumArtistY = spectrumTitleY + dp(12f) +
                                blockHeight / plan.lines.size * (plan.lines.size - 1)
                    }
                    if (artistVisible) {
                        drawArtistLine(
                                canvas,
                                if (isPlayingShown()) displayArtist()
                                else context.getString(R.string.preview_playback_stopped),
                                cx, spectrumArtistY, radius * 1.35f,
                                ColorUtils.setAlphaComponent(artistTextColor(), 199),
                                dp(FaceGeometry.CuratedText.CAPTION_SP),
                                designedTracking = FaceGeometry.CuratedText.SPECTRUM_ARTIST_TRACKING_EM,
                                sourceGlyph = true, glyphSize = dp(11f))
                    }
                }
                val groupW = dp(SPECTRUM_REFERENCE_DP * .80f)
                val playD = dp(54f)
                val groupGap = dp(8f)
                val fieldW = maxOf(dp(72f), groupW - playD - groupGap)
                val fieldH = dp(65f)
                val fieldY = if (metadataVisible) cy + dp(10f) else cy
                val playX = cx - groupW / 2f + playD / 2f
                val fieldX = cx + groupW / 2f - fieldW / 2f
                fillPaint.color = ColorUtils.setAlphaComponent(surfaceColor, 71)
                canvas.drawCircle(playX, fieldY, playD / 2f, fillPaint)
                strokePaint.shader = null
                strokePaint.strokeWidth = dp(1f)
                strokePaint.color = 0x4DFFFFFF
                canvas.drawCircle(playX, fieldY, playD / 2f, strokePaint)
                playGlyph(playX, fieldY, dp(21f))
                val bars = 15
                val barW = fieldW / (bars * 1.72f)
                val gap = (fieldW - bars * barW) / (bars - 1)
                val fraction = progressFraction()
                val spectrumTitle = songTitle()
                val spectrumArtist = songArtist()
                val spectrumDuration = if (themeProfile != null) {
                    sampleSong.durationMs
                } else {
                    liveDurationMs.takeIf { it > 0L } ?: sampleSong.durationMs
                }
                val spectrumSeed = spectrumPreviewTrackSeed(
                        spectrumTitle, spectrumArtist, spectrumDuration)
                val spectrumPhase = if (themeProfile == null && isPlayingShown()) {
                    transientAnimationActive = true
                    (previewAnimationTimeMillis() % 120_000L) / 1_000f
                } else {
                    0f
                }
                repeat(bars) { index ->
                    val barProgress = index / (bars - 1f)
                    val wave = spectrumPreviewBarHeight(spectrumSeed, index, spectrumPhase)
                    val h = fieldH * wave
                    fillPaint.shader = null
                    fillPaint.color = if (internalProgressVisible && barProgress <= fraction) {
                        progressColor
                    } else {
                        0x29FFFFFF
                    }
                    val left = fieldX - fieldW / 2f + index * (barW + gap)
                    canvas.drawRoundRect(left, fieldY - h / 2f, left + barW, fieldY + h / 2f,
                            barW / 2f, barW / 2f, fillPaint)
                }
                fillPaint.shader = null
                if (trackTimeVisible()) {
                    drawFooterTime(canvas, geometry, FaceGeometry.CuratedText.SPECTRUM_TIME_OFFSET, dp,
                            FaceGeometry.CuratedText.SPECTRUM_FIELD_BOTTOM)
                }
            }
            "material" -> {
                // A sheet of glass comes nearer to the text than the ring does.
                drawTextOverControls(canvas, geometry, dp,
                        MaterialPreviewText(min(deviceWidthDp, deviceHeightDp),
                                TransportRow.sheet(TransportRow.MATERIAL, transportStyle) != null,
                                clockBottom = if (!alwaysShowTime && !clockPreviewForced()) 0f else {
                                    TitleBand.underClock(clockTypographySpec.scale) - 2f
                                }),
                        titleSp = 18f, titleFloorSp = 13f,
                        titleLineDp = FaceGeometry.CuratedText.MATERIAL_TITLE_LINE_DP,
                        artistSp = 13f, artistRowDp = FaceGeometry.CuratedText.MATERIAL_ARTIST_ROW_DP,
                        glyphDp = 13f, artistAlpha = curatedArtistStyle(kind).alpha)

                drawMaterialTransport(canvas, cx, cy, radius, dp)

                if (trackTimeVisible()) drawTransportTime(canvas, geometry, dp)
            }
        }

        if (alwaysShowTime || clockPreviewForced()) drawFaceClock(canvas, cx, cy - radius, dp)
        drawBottomChrome(canvas, cx, cy, radius, dp, kind)
    }

    /** Material's previous, play in its ring and next, around the middle at [cx], [cy]. They are all
     *  the layout has to play with, so neither Hidden nor the controls switch takes them away. */
    private fun drawMaterialTransport(
            canvas: Canvas, cx: Float, cy: Float, radius: Float, dp: (Float) -> Float
    ) {
        val theme = screenThemeSpec()
        val alpha = ((theme.iconAlpha.takeIf { it > 0f } ?: 1f) * 255).toInt().coerceIn(0, 255)
        val scale = theme.iconScale
        val disc = radius * FaceGeometry.Material.DISC
        val stroke = dp(FaceGeometry.Material.RING_DP)
        val screenDp = 2f * radius / dp(1f)
        val sideOffset = dp(FaceGeometry.Material.sideOffsetDp(screenDp))
        val playing = isPlayingShown()
        val sheet = TransportRow.sheet(TransportRow.MATERIAL, transportStyle)
        sheet?.let { drawTransportSheet(canvas, it, GlassSheet.material(screenDp), cx, cy) }
        val look = TransportRow.glass(TransportRow.MATERIAL, transportStyle)
        val colors = transportColors(TransportRow.MATERIAL)
        val side = dp(FaceGeometry.Material.SIDE_DP) / 2f
        val tints = look?.let { GlassRowTints(it.tone, albumAccent()).at(if (playing) 1f else 0f) }

        if (look != null && tints != null) {
            val behind = behindGlass(look.style)
            fun round(name: String, x: Float, size: Float, tint: GlassTint) = drawGlassButton(canvas,
                    name, look.style, behind, tint, RectF(x - size, cy - size, x + size, cy + size))
            round("previous", cx - sideOffset, side, tints[0])
            round("next", cx + sideOffset, side, tints[2])
            round("play", cx, dp(FaceGeometry.Material.discRadiusDp(screenDp)), tints[1])
        } else {
            for (x in listOf(cx - sideOffset, cx + sideOffset)) {
                drawRoundButton(canvas, x, cy, side, side, colors.sideFill, colors.sideLine, dp)
            }
            val middle = dp(FaceGeometry.Material.discRadiusDp(screenDp,
                    own = sheet == null && transportStyle !in TransportColors.styles))
            drawRoundButton(canvas, cx, cy, middle, middle, colors.fill, colors.line, dp)
        }

        // All of the ring's width lies inside the disc.
        val ring = RectF(cx - disc, cy - disc, cx + disc, cy + disc).apply {
            inset(stroke / 2f, stroke / 2f)
        }
        strokePaint.shader = null
        strokePaint.style = Paint.Style.STROKE
        strokePaint.strokeWidth = stroke
        strokePaint.strokeCap = Paint.Cap.ROUND
        val ground = rowGround()
        strokePaint.color = if (sheet == null) ground.ringRest(.18f) else colors.ringRest
        canvas.drawArc(ring, -90f, 360f, false, strokePaint)
        strokePaint.color = if (sheet != null) colors.ring
                else ground.ring(resolveTint(progressMode, progressCustom, progressDesaturated))
        canvas.drawArc(ring, -90f, progressFraction() * 360f, false, strokePaint)

        drawPlayMark(canvas, playing, cx + if (playing) 0f else dp(1f), cy,
                dp(if (playing) 34f else 38f) * scale, tints?.get(1)?.shownInk ?: colors.ink, alpha,
                colors.fill.takeIf { look == null })
        for (next in listOf(false, true)) {
            drawStepAction(canvas, next, cx + if (next) sideOffset else -sideOffset, cy,
                    dp(30f) * scale, tints?.get(0)?.ink ?: colors.sideInk, alpha,
                    colors.sideFill.takeIf { look == null })
        }
    }

    private fun tunedPreviewColor(color: Int, lightness: Float, saturation: Float): Int =
            PaletteTransforms.tunedFaceColor(color, lightness, saturation)

    private fun spectrumPreviewTrackSeed(title: String, artist: String, durationMs: Long): Int {
        var result = 17
        result = 31 * result + title.hashCode()
        result = 31 * result + artist.hashCode()
        result = 31 * result + (durationMs xor (durationMs ushr 32)).toInt()
        return result
    }

    private fun spectrumPreviewBarHeight(
            seed: Int,
            index: Int,
            phaseSeconds: Float
    ): Float {
        val rest = spectrumPreviewUnitHash(seed, index, 0x2C1B3C6D)
        val offset = spectrumPreviewUnitHash(seed, index, 0x6A09E667) *
                (Math.PI * 2.0).toFloat()
        val speed = .75f + spectrumPreviewUnitHash(seed, index, 0x3C6EF372) * 1.35f
        val pulse = .5f + .5f * sin((offset + phaseSeconds * speed).toDouble()).toFloat()
        return (.20f + rest * .20f + pulse * (.42f + (1f - rest) * .16f))
                .coerceIn(.20f, .94f)
    }

    private fun spectrumPreviewUnitHash(seed: Int, index: Int, salt: Int): Float {
        var value = seed xor salt xor (index * 0x45D9F3B)
        value = (value xor (value ushr 16)) * 0x45D9F3B
        value = (value xor (value ushr 16)) * 0x45D9F3B
        value = value xor (value ushr 16)
        return (value ushr 8) / 16_777_215f
    }
}
