package com.svartifoss.snfell.watch.view.face

import com.svartifoss.snfell.common.CoverInk
import com.svartifoss.snfell.common.AodClockNotes
import com.svartifoss.snfell.common.CoverShape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.svartifoss.snfell.common.IconInk
import com.svartifoss.snfell.common.MoonPhase
import com.svartifoss.snfell.common.TrackTimeFormat
import com.svartifoss.snfell.common.GroundPicture
import com.svartifoss.snfell.common.RowGround
import com.svartifoss.snfell.common.TransportColors
import com.svartifoss.snfell.common.TransportRow
import com.svartifoss.snfell.common.glass.GlassBehind
import com.svartifoss.snfell.common.panel.PanelColors
import com.svartifoss.snfell.common.panel.PanelSkin
import com.svartifoss.snfell.common.AccentFloorStyle
import com.svartifoss.snfell.common.TransportGlyph
import com.svartifoss.snfell.common.scene.SceneIcon
import com.svartifoss.snfell.common.ResolvedBackgroundLayer
import com.svartifoss.snfell.common.MiniButtonSurfaces
import com.svartifoss.snfell.common.SplitPanelStyle
import com.svartifoss.snfell.common.LyricLine
import com.svartifoss.snfell.common.CoverTreatment
import com.svartifoss.snfell.common.PlayerBackgroundStyle
import com.svartifoss.snfell.common.TrackMetadataFields
import com.svartifoss.snfell.common.SpecialEliteKeywordPolicy
import com.svartifoss.snfell.common.TextBlockAlign
import com.svartifoss.snfell.common.TextBlockPosition
import com.svartifoss.snfell.common.WatchTypography
import com.svartifoss.snfell.common.PlayerShadingStyle
import com.svartifoss.snfell.watch.theme.GoogleSansFamily
import com.svartifoss.snfell.watch.theme.SpecialEliteFamily
import com.svartifoss.snfell.watch.theme.WatchTheme
import com.svartifoss.snfell.watch.theme.flexFontFamily
import com.svartifoss.snfell.watch.theme.watchFontFamily

internal data class MetadataVisibility(
        val title: Boolean,
        val artist: Boolean
)

/** User choices own real metadata, while operational status must remain visible. */
internal fun resolveMetadataVisibility(
        title: String,
        artist: String,
        showTitle: Boolean,
        showArtist: Boolean,
        titleIsStatus: Boolean,
        artistIsStatus: Boolean
): MetadataVisibility = MetadataVisibility(
        title = title.isNotEmpty() && (showTitle || titleIsStatus),
        artist = artist.isNotEmpty() && (showArtist || artistIsStatus)
)

/**
 * Classic renders the app mark in a sibling View rather than inside [resolveMetadataVisibility]'s
 * text view. It must therefore explicitly follow that resolved line: leaving it visible when the
 * artist is hidden produces an orphaned icon, while a status line such as "Playback stopped"
 * remains a valid sibling.
 */
internal fun shouldShowClassicSourceIcon(
        hasSourceIcon: Boolean,
        artistVisible: Boolean,
        ambient: Boolean
): Boolean = hasSourceIcon && artistVisible && !ambient

/** The full-screen edge View must survive visual hiding whenever its independent gesture is on. */
internal fun shouldKeepEdgeSeekView(
        edgeProgressVisible: Boolean,
        edgeSeekEnabled: Boolean
): Boolean = edgeProgressVisible || edgeSeekEnabled

/** When true, the face's central ring is interactive for seeking. */
internal fun shouldEnableCentralSeek(expressiveSeekMode: String): Boolean =
        expressiveSeekMode == "central"


/**
 * Contract between [MainActivity][com.svartifoss.snfell.watch.view.MainActivity] and a
 * now-playing *face* - the swappable central rendering of the now-playing screen (artwork
 * texts, transport controls, progress). Faces only render and raise high-level events; they
 * own no input plumbing. Everything else on the screen is shared by all faces and stays in
 * MainActivity: the FourWayTouchLayout quadrant/swipe gestures, stem buttons, rotary input,
 * mini buttons, quick actions panel, volume/seek overlays, notification popup and the idle
 * ("nothing playing") state.
 *
 * The player gallery is selected by
 * [MiscPreferences.WEAR_SCREEN_FACE][com.svartifoss.snfell.common.MiscPreferences.WEAR_SCREEN_FACE]
 * on the phone:
 *  - "classic" - the original View-based presentation (bezel seek ring, quadrant hint icons,
 *    centered text block). It predates this contract and keeps rendering through MainActivity's
 *    views directly; MainActivity *is* its implementation.
 *  - "expressive" - [ExpressiveFace], a Compose face styled after the Material 3 Expressive
 *    system media controls.
 *  - "poster" - [PosterFace], full-bleed artwork with editorial typography.
 *  - "studio" - [StudioFace], a restrained, legibility-first player.
 *  - the keys of [com.svartifoss.snfell.common.scene.SceneFaces] - [ScenePlayerFace], the layouts
 *    that both apps draw with the same code.
 * The curated faces keep their composition stable when mini buttons are configured and only
 * protect lower chrome from the shortcut row. They do not add their own fixed rows of
 * queue/menu/volume actions: those actions remain user-configurable through mini buttons and
 * gestures.
 *
 * Ambient (always-on display) rendering is selected separately by
 * [MiscPreferences.WEAR_AOD_STYLE][com.svartifoss.snfell.common.MiscPreferences.WEAR_AOD_STYLE]:
 * the classic AOD stays View-based in MainActivity, while the expressive AOD is [ExpressiveFace]
 * itself with [NowPlayingFaceState.ambient] set - an outlined, animation-free variant that is
 * burn-in-audited and cheap on AMOLED (no fills, no marquee, no clock of its own; the host's
 * jiggled ambient clock covers time).
 */
/**
 * One entry of the playback queue, ready to draw: text plus the cover the phone already resolved
 * and shipped as a queue thumbnail (see `QueueArtworkResolver`). [art] is null whenever that
 * resolution found nothing, which is common for streaming players.
 */
/**
 * One configured mini button, ready for a face that hosts the row inside its own composition
 * instead of letting the host's View row float over it.
 *
 * [slotCode] is the [ScreenButtons][com.svartifoss.snfell.common.ScreenButtons] slot, and it is
 * what goes back to the host on a tap: the face never resolves the action itself, exactly as it
 * never resolves a quadrant's. Only slots the user actually configured appear here, so the list's
 * *size* is the number of buttons to draw.
 */
data class FaceMiniButton(
        val slotCode: Int,
        val icon: androidx.compose.ui.graphics.ImageBitmap?,
        /** False for a full-colour icon (an app icon, fetched cover art) that must not be
         *  flattened to the surface's single tint. */
        val iconTintable: Boolean = true,
        val iconInk: IconInk? = null,
        val description: String? = null
)

data class QueueCard(
        val entryId: String,
        val title: String,
        val artist: String,
        val art: androidx.compose.ui.graphics.ImageBitmap?
)

/**
 * A resolved outline: the colour to stroke in, and how wide relative to the text size.
 *
 * The width stays a fraction here on purpose. An outline is drawn as a second pass at whatever
 * size the text actually settled on, and for a title that is only known after `AdaptiveTitleText`
 * has finished shrinking - a pixel width resolved by the host would be right for the designed size
 * and wrong for every size the cascade lands on instead.
 */
data class TextOutlinePaint(val color: Color, val widthFraction: Float, val minWidthPx: Float)

data class NowPlayingFaceState(
        val title: String = "",
        val artist: String = "",
        /** Independent metadata visibility preferences. Status/error text may force the
         * corresponding line visible in the host before it reaches this state. */
        val showTitle: Boolean = true,
        val showArtist: Boolean = true,
        /**
         * Whether [title] / [artist] currently hold operational status text ("ERROR", "Playback
         * Stopped", "No phone connected") rather than real track metadata.
         *
         * Every face renders both the same way, so most never need this. It exists for faces that
         * *accumulate* metadata instead of only displaying the current value - the Chat face's
         * thread being the first - where a status string would otherwise be recorded as though it
         * were a track that played, and then keep scrolling past forever. Matching on the strings
         * themselves is not an option: they are localized into thirteen languages.
         */
        val titleIsStatus: Boolean = false,
        val artistIsStatus: Boolean = false,
        /** What plays, whatever the two lines above say about it. Null when nothing does, and for
         *  an error. */
        val song: FaceSong? = null,
        /** What to write when nothing plays. Empty until the phone has said that nothing does. */
        val idleMessage: String = "",
        /** Interactive player theme shared by Classic and every Compose face. Ambient rendering
         *  deliberately ignores it and continues to use the independent AOD preferences. */
        val screenTheme: ScreenTheme = ScreenTheme.DEFAULT,
        val centerTouchScale: Float = .30f,
        val transportStyle: String = TransportColors.OWN,
        /** What the controls of glass show through them, softened for their style. Null when no
         *  control is glass, and for the moment before the first picture is there. */
        val glassBehind: GlassBehind? = null,
        /** The drawings of the play and the pause mark, already resolved against the face by
         *  [TransportGlyphs] (so "follow" has become the glyph this face was designed with).
         *  Only the awake transport reads them; AOD draws its own outline glyphs. */
        val playGlyph: TransportGlyph = TransportGlyph.D,
        val pauseGlyph: TransportGlyph = TransportGlyph.D,
        /** Whether built-in player controls are painted. Their hit targets and accessibility
         *  actions stay active when false; this is a visual preference, not an input remap. */
        val showControls: Boolean = true,
        val playing: Boolean = false,
        /** True when there is no track at all. A *paused* track is not idle.
         *
         *  A Compose face **owns its own "nothing playing" screen** and must keep drawing: the
         *  host puts the shared idle group away for every face in `composeFaces`, so returning
         *  early here leaves a black screen with nothing on it but the chrome layered above. This
         *  said the opposite for two releases, and Expressive believed it - which is what was
         *  reported as "when the phone is connected and nothing is playing it just shows black".
         *  Carousel and the curated set carry the same note at their own early-return sites. */
        val idle: Boolean = true,
        /** Playback progress fraction (0f..1f) of [positionMs] / [durationMs]. */
        val progress: Float = 0f,
        val seekable: Boolean = false,
        /** Whether curated layouts should draw their optional, composition-owned progress
         *  indicator. Expressive's cookie ring and Material's center ring belong to their
         *  play/pause controls and are intentionally always drawn. The host's edge arc and
         *  ambient progress remain independent choices. */
        val showInternalProgress: Boolean = true,
        /** When true (expressive "central" seek mode) the face's own progress ring is draggable to
         *  scrub; otherwise the ring is display-only and seeking is left to the host (edge ring or
         *  rotary crown). */
        val centralSeekEnabled: Boolean = false,
        val positionMs: Long = 0L,
        val durationMs: Long = 0L,
        /**
         * The session's playback rate, as the phone reports it.
         *
         * Only the Metadata face reads it, and only to show a row when it is *not* 1x. It is kept
         * on the state rather than fetched, because the position readout beside it is already
         * extrapolated at this rate by `PlaybackClock` - a face showing one and not the other would
         * be showing a counter running visibly faster than the number that explains it.
         */
        val playbackSpeed: Float = 1f,
        /** Whether the "1:23 / 3:45" line should show - already combines the phone-synced
         *  track-time mode with whether a usable position exists, or the session is live. */
        val showTrackTime: Boolean = false,
        /** How every face writes its track time - see `TrackTimeFormat.readout` and [faceTrackTime]. */
        val timeCount: TrackTimeFormat.Count = TrackTimeFormat.Count.DESIGN,
        val acousticStrings: Boolean = true,
        /** Whether a layout of `SceneFaces.DRESSED` draws its own ground, and its extras. */
        val sceneGround: Boolean = true,
        val sceneDetails: Boolean = true,
        val countdownTitlePosition: String = "left",
        val countdownArtistPosition: String = "right",
        val countdownDrain: Boolean = true,
        /**
         * A stream with no length. The track-time line then reads [liveLabel] instead of
         * "1:23 / 3:45" - `TrackTimeText` makes that swap, so no face has to know - and the
         * progress ring stays away, since there is nothing to measure it against.
         */
        val live: Boolean = false,
        /** The word for [live], in the watch's language - resolved by the host, which has the
         *  resources the faces' plain state does not. */
        val liveLabel: String = "LIVE",
        /** Raw album accent (or static theme accent) - the same color the shared UI tracks. */
        val accentColor: Int = WatchTheme.ACCENT_DEFAULT,
        /** Album-derived surface tint resolved by the host for the Material backdrop. Unlike
         *  [accentColor], this may already be softened when an album desaturation option is active,
         *  allowing the face to follow that choice without duplicating preference-mode logic. */
        val materialSurfaceColor: Int = WatchTheme.ACCENT_DEFAULT,
        /** Whether [materialSurfaceColor] is the softened album variant. The Material renderer
         *  uses this to lift only the desaturated treatment while preserving its normal palette. */
        val materialSurfaceSoftened: Boolean = false,
        /** Additional real swatches extracted from the current artwork. Curated faces use all
         *  three colors for their gradients; when artwork has no useful extra swatches the host
         *  supplies harmonized fallbacks instead. */
        val secondaryAccentColor: Int = WatchTheme.ACCENT_DEFAULT,
        val tertiaryAccentColor: Int = WatchTheme.ACCENT_DEFAULT,
        /** Current album art. The classic/expressive faces render art through the host's shared
         *  background ImageView instead and ignore this; it exists for faces that draw the art
         *  as a shape of their own (the vinyl face's disc). Wraps the host bitmap - no copy. */
        val albumArt: androidx.compose.ui.graphics.ImageBitmap? = null,
        /** Icon of the app currently playing, shown next to the artist on faces that support it
         *  (Immersive). Null when unavailable or the user turned the element off. */
        val sourceIcon: androidx.compose.ui.graphics.ImageBitmap? = null,
        /** True when [sourceIcon] is the notification's monochrome template glyph, which faces
         *  tint to their own artist colour; false for full-colour launcher artwork. */
        val sourceIconTemplate: Boolean = false,
        /** Resolved artist text color (already accounts for color mode, desaturation and the
         *  plain-white status-message override - it mirrors the classic artist line exactly). */
        val artistColor: Int = WatchTheme.ACCENT_DEFAULT,
        /**
         * Whether [artistColor] is a colour the user chose rather than the album-following default.
         *
         * Most faces draw the artist line in [artistColor] whatever it is. A few set the artist in
         * a colour of their own design - Split's on its album-coloured panel, Frame's inside a
         * filled chip, Verse's title card in its accent - because the following default would be
         * illegible or off-key there. Those faces used to ignore the colour altogether, so a theme
         * that picked an artist colour changed it everywhere but on them. With this they keep their
         * own colour only while the user has not picked one.
         */
        val artistColorChosen: Boolean = false,
        /**
         * Colour for the track title, or null to keep whatever colour the face designed.
         *
         * Null is the default and the normal case: every face draws its title in its own white,
         * several at deliberately different alphas, so there is no single "title colour" to fall
         * back to. Faces read it through [titleTextColor], which preserves their own alpha.
         */
        val titleColor: Int? = null,
        /** The cover that this layout writes on, null on one with a ground of its own. On a scene it is
         *  the pale background that was picked for it, and null without one. */
        val coverGround: GroundPicture? = null,
        /** The black over the cover behind a scene, 0 where that is dark enough. */
        val sceneVeil: Int = 0,
        /** What lies behind the row of buttons of the layouts with one. */
        val rowGround: RowGround = RowGround(),
        /** Whether the title, the artist and the clock are kept readable over [coverGround]. */
        val titleHeld: Boolean = true,
        val artistHeld: Boolean = true,
        val clockHeld: Boolean = true,
        /** Queue entry immediately after the current item. The host refreshes it when a visual AOD
         *  that exposes Up Next becomes active. Empty values mean that the playing app did not
         *  publish a usable queue; ambient faces render a quiet unavailable state instead of stale
         *  metadata. */
        val upNextTitle: String = "",
        val upNextArtist: String = "",
        /** Its cover, where the queue brought one. It is as small as a row of the queue needs. */
        val upNextCover: android.graphics.Bitmap? = null,
        /** The entry before the current one, for a layout that draws the queue as a line. */
        val previousTitle: String = "",
        /** Whether the order of the queue says nothing about what comes next. */
        val shuffled: Boolean = false,

        /**
         * The playback queue as renderable cards, current track first, for faces that show the
         * queue itself rather than a single "up next" line.
         *
         * Empty for every other face and whenever the player publishes no queue - a face that
         * consumes this must degrade to the current track alone rather than showing nothing, since
         * "no queue at all" is a common and legitimate state (see the queue notes in CLAUDE.md).
         */
        val queueCards: List<QueueCard> = emptyList(),

        /**
         * Timed lyric lines for the current track, for a face that follows the words.
         *
         * Empty for every face but Verse, and empty there too whenever the track has no synced
         * lyric - which is common, so a face consuming this must have a composition for "no words"
         * that looks deliberate rather than broken.
         *
         * The host only fills this while such a face is selected: the lookup is a network call on
         * the phone, and nobody who has not asked for lyrics should be paying for one.
         */
        /**
         * Every treatment between the artwork and this face's own content, bottom first.
         *
         * The host resolves it (explicit stack, else the equivalent of the legacy keys - see
         * [com.svartifoss.snfell.common.BackgroundLayerStack]) so a face never has to ask which
         * mode is in effect. [PlayerBackgroundTreatment] walks it; a face composes what goes *on*
         * the background and never how the background is stacked.
         */
        /**
         * Anchor the title's own centre to the middle of the screen, rather than the centre of the
         * block it sits in. Only the faces that centre such a block read it - see
         * `PlayerEditorModel.TITLE_CENTERED_FACES`; everywhere else it is inert by construction.
         */
        val titleCentered: Boolean = false,
        /**
         * Which edge this face's block of track text lines up on, and where it sits vertically.
         *
         * Both default to `follow`, meaning *keep the composition this face authored* - which is
         * what lets the controls be offered on every face at once without changing how any of them
         * currently look. A face never switches on these directly: it passes what it designed to
         * `blockAlignment`/`blockTextAlign`/`blockPlacement` in `FaceChrome` and draws what comes
         * back, so the fallback lives in one place rather than at every call site.
         */
        val textBlockAlign: TextBlockAlign = TextBlockAlign.FOLLOW,
        val textBlockPosition: TextBlockPosition = TextBlockPosition.FOLLOW,
        val backgroundLayers: List<ResolvedBackgroundLayer> = emptyList(),
        /**
         * True while an explicit stack is in charge, which suppresses the three legacy slots.
         *
         * All three at once, never some of them: [backgroundLayers] already contains whichever of
         * them the user kept, so drawing one again would put back a treatment they removed.
         */
        val backgroundLayersExplicit: Boolean = false,
        /** How the Split face fills its lower panel. Ignored by every other face - Split is the
         *  only one that paints its own backdrop, which is why it needs its own control. */
        val splitPanelStyle: SplitPanelStyle = SplitPanelStyle.DEFAULT,
        val lyricLines: List<LyricLine> = emptyList(),
        /**
         * True while the lookup for the current track is still outstanding.
         *
         * Distinguishes "not yet" from "this track has none", which look identical in
         * [lyricLines] and want opposite treatments - one is worth waiting through, the other is
         * final.
         */
        val lyricsPending: Boolean = false,
        /** Resolved progress accent (already accounts for the progress color mode). */
        val progressColor: Int = WatchTheme.ACCENT_DEFAULT,
        /** Whether somebody chose [progressColor], and it is not only the accent: a drawn layout
         *  shows the song in a colour of its own until then. */
        val progressColorChosen: Boolean = false,
        /** Whether the user picked the colour of the progress, and that of everything that follows
         *  the watch's own. It is then kept over any cover, see [CoverInk.picked]. */
        val progressPicked: Boolean = false,
        val accentPicked: Boolean = false,
        /** Raw universal progress-ring style (solid/dashed/dots/hairline/comet). Interactive
         *  bezel and low-power visual rings consume the same choice; AOD has no duplicate picker. */
        val progressRingStyle: String = "solid",
        /** The chosen cover shape where it cuts the picture behind the text, on a layout without a
         *  window of its own. See [com.svartifoss.snfell.common.CoverCut]. */
        val frameShape: CoverShape? = null,
        /** The chosen cover shape where it cuts the window the layout shows the cover in. */
        val windowShape: CoverShape? = null,
        /** True while the user has no mini buttons configured - faces with a default bottom
         *  button trio (queue/volume/overflow) may show it; configured mini buttons own that
         *  part of the screen otherwise. */
        val showDefaultBottomPills: Boolean = false,
        val transportRail: TransportRow.Rail? = null,
        val glanceTimeRows: List<TransportRow.MiniRow> = emptyList(),
        /** Actual top edge of the configured mini-button row as a fraction of screen height.
         *  Curated layouts use this instead of assuming the default offset, so a user can move
         *  the shortcuts without making the player overlap them. */
        val miniButtonsTopFraction: Float = .58f,
        /**
         * The configured mini buttons, for a face that draws them itself.
         *
         * Non-empty only while the host has handed the row over (see
         * [MiniButtonPlacement.isHostedByFace][com.svartifoss.snfell.common.MiniButtonPlacement.Companion.isHostedByFace]):
         * every other face leaves them to the shared View row above the artwork, and reading this
         * would draw them a second time.
         */
        val miniButtons: List<FaceMiniButton> = emptyList(),
        /**
         * How those buttons are painted, resolved from the user's own `screen_buttons_bg_style`
         * by the host so a face-drawn button and the View row cannot look different.
         * [MiniButtonSurfaces.Surface.followsFaceNeutral] is the default and means "this face's
         * own button", which is how a face keeps its designed control until the user picks a
         * style.
         */
        val miniButtonSurface: MiniButtonSurfaces.Surface = MiniButtonSurfaces.Surface(
                followsFaceNeutral = true),
        /** The mini-button group's opacity preference, applied by the face as the View row
         *  applies it to itself. */
        val miniButtonsAlpha: Float = 1f,
        /** Whether the interactive curved clock is visible. This is the Compose equivalent of
         *  the Classic face's ALWAYS_SHOW_TIME clock and is independent from the AOD clock. */
        val showClock: Boolean = false,
        /** Whether to show the awake Up Next pill at the bottom of the player - the same pill the
         *  AOD shows, brought to the main screen (MiscPreferences.WEAR_SHOW_UP_NEXT_PILL). The host
         *  only sets this true while the mini-buttons row is not occupying that space, so the two
         *  never fight for the bottom band. */
        val showUpNextPill: Boolean = false,
        /** Resolved ARGB background/text colours for the awake Up Next pill, from the shared
         *  WEAR_UP_NEXT_PILL_STYLE (a transparent fill is a valid choice). */
        val upNextPillFill: Int = 0x38FFFFFF,
        val upNextPillTextColor: Int = WatchTheme.COLOR_WHITE,
        /** A layout's own panel look for the pill, which then paints it instead of [upNextPillFill]. */
        val upNextPillSkin: PanelSkin? = null,
        val upNextPillColors: PanelColors? = null,
        /** Fully-resolved ARGB colour (opacity already baked in) for the awake clock, so both the
         *  Compose [FaceClock] and the Classic View clock consume the identical value. The host
         *  resolves it from the clock colour-mode/opacity prefs, sampling the artwork region under
         *  the clock for the "dynamic" mode - see MainActivity.resolveClock. */
        val clockColor: Int = WatchTheme.COLOR_WHITE_60,
        /** Whether the clock needs a soft shadow over this cover, see [CoverInk.letters]. */
        val clockShadowed: Boolean = false,
        /** Current wall-clock time text (e.g. "7:21"), kept fresh by the host's updateClock(). Used
         *  by the always-on styles that render a large clock of their own in Compose. Every other
         *  one gets the host's ambient-clock View, which is drawn above the face. */
        val clockText: String = "",
        /** True while the watch is in ambient (always-on display) mode. Faces must render an
         *  outlined, animation-free, mostly-black variant: no fills, no marquee, no track time
         *  and no touch handling of their own. The touch that wakes the watch is the host's, which
         *  asks [AmbientControls] what was drawn under it. The optional static Up Next pill is
         *  independently controlled by [ambientShowPills]. */
        val ambient: Boolean = false,
        /** Whether the title/artist lines should show in ambient mode
         *  (MiscPreferences.WEAR_AOD_SHOW_TRACK_INFO). Ignored while [ambient] is false. */
        val ambientShowTrackInfo: Boolean = true,
        /** Whether the time shows in ambient mode (MiscPreferences.WEAR_AOD_SHOW_CLOCK). Only the
         *  styles with a large clock of their own read it: the host draws, or hides, the small one
         *  of every other face. Ignored while [ambient] is false. */
        val ambientShowClock: Boolean = true,
        /** Resolved color for ambient outlines, glyphs, metadata and the host clock
         *  (MiscPreferences.WEAR_AOD_COLOR_MODE, already lifted for legibility on black by the
         *  host) - white, the album accent or a custom color.
         *  Ignored while [ambient] is false. */
        val ambientTint: Int = WatchTheme.COLOR_WHITE,
        /** Overall ambient brightness 0.2f..1f (MiscPreferences.WEAR_AOD_INTENSITY) - scales the
         *  alpha of everything the ambient face draws. Ignored while [ambient] is false. */
        val ambientIntensity: Float = 1f,
        /** Whether the outlined prev/play/next row shows in ambient mode. */
        val ambientShowTransport: Boolean = true,
        /** Whether the progress ring shows in ambient mode (needs [ambientShowTransport]). */
        val ambientShowProgress: Boolean = true,
        /** Whether the static outlined Up Next pill shows in supported ambient faces. Off while the
         *  mini buttons have that band, as on the player. */
        val ambientShowPills: Boolean = true,
        /** Whether a row of mini buttons is at the bottom in ambient mode
         *  (MiscPreferences.WEAR_AOD_SHOW_MINI_BUTTONS). */
        val ambientRow: Boolean = false,
        /** Where the row of previous, play and next at the foot of the screen begins in ambient mode,
         *  as a part of the height, or null without it. For a layout that has no buttons of its own,
         *  and never with the mini buttons. See [AmbientExtras]. */
        val ambientTransportTop: Float? = null,
        /** Whether the cover is seen behind what the face draws in ambient mode. */
        val ambientCoverBehind: Boolean = false,
        /** The date, the battery and the paused mark that stand by the time in ambient mode. A face
         *  with a large clock writes them over it. */
        val ambientClockNotes: AodClockNotes = AodClockNotes.NONE,
        /** The host's small clock in ambient mode, where something stands beside it. */
        val ambientSmallClock: AmbientSmallClock? = null,
        /**
         * The cover as the always-on artwork controls resolved it, for a face that draws it
         * inside its own composition instead of relying on the host's full-screen ambient
         * backdrop - Carousel's single card is the one place that happens today.
         *
         * Deliberately *not* [albumArt]. That one carries the awake treatment (the frosted rim,
         * the interactive photo filter) and is published whether the always-on artwork controls
         * asked for a cover or not, so a face reading it in ambient shows a picture the user
         * turned off and shows it under the wrong filter. This is null exactly when the resolved
         * always-on policy says no artwork, so a face can simply not draw it, and it carries the
         * ambient photo treatment already applied. Ignored while [ambient] is false.
         */
        val ambientAlbumArt: androidx.compose.ui.graphics.ImageBitmap? = null,
        /** Ambient covers have their own treatment, independent of the awake player. */
        val ambientAlbumArtBlurred: Boolean = false,
        /** How visible [ambientAlbumArt] should be
         *  (MiscPreferences.AMBIENT_ALBUM_ART_OPACITY), the same 0..1 the host applies to its own
         *  ambient backdrop. The third of the always-on artwork controls, and it reaches a face
         *  that draws the cover itself for the same reason the other two do. */
        val ambientAlbumArtAlpha: Float = .55f,
        /** The global fallback font for title/artist text (MiscPreferences.WEAR_FONT key).
         *  Per-line "follow" choices resolve through it. */
        val fontKey: String = "google_sans",
        /** The title's own font choice, or "follow"/null to retain [fontKey]. */
        val titleFontKey: String? = null,
        /** The artist's own font choice, or "follow"/null to retain [fontKey]. */
        val artistFontKey: String? = null,
        /** The clock's own font choice (MiscPreferences.WEAR_CLOCK_FONT), or "follow"/null to keep
         *  tracking [fontKey] as the clock always did. Resolved by [WatchTypography.clockFontKey]. */
        val clockFontKey: String? = null,
        /** The lyrics' own font choice (MiscPreferences.WEAR_LYRICS_FONT), or "follow"/null to keep
         *  the serif the Verse face was designed around. Resolved by [lyricFont]. */
        val lyricsFontKey: String? = null,
        /** The elapsed/total readout's own font choice, or "follow"/null to preserve the
         *  individual face's authored numeric typeface. Resolved by [trackTimeFont]. */
        val trackTimeFontKey: String? = null,
        /**
         * Everything the phone knows about the playing track, for the Metadata face.
         *
         * Null until the phone answers, which is the face's own empty state rather than a loading
         * one worth blocking on - see MetadataFeed. Only requested while that face is selected, so
         * every other face carries a null here and pays nothing for it.
         */
        val metadata: com.svartifoss.snfell.proto.TrackMetadata? = null,
        /** Which blocks of the Metadata face the user left switched on - see
         *  [TrackMetadataFields.Group]. */
        val metadataGroups: Set<TrackMetadataFields.Group> = emptySet(),
        /** The clock's weight/italic/size/tracking. Its opacity is *not* here - that is baked into
         *  [clockColor] from WEAR_CLOCK_OPACITY, so [WatchTypography.clockSpec] pins alpha at 1. */
        val clockTypography: WatchTypography.TextSpec = WatchTypography.IDENTITY_TEXT,
        /** MiscPreferences.WEAR_TITLE_TEXT_MODE's raw value ("smart"/"marquee"/"wrap"/"shrink"),
         *  read by every face's title/artist text through AdaptiveTitleText - previously only the
         *  classic face's OutlineTextView consulted this. */
        val titleTextMode: String = "smart",
        /**
         * The same vocabulary for the artist line - see
         * [MiscPreferences.WEAR_ARTIST_TEXT_MODE][com.svartifoss.snfell.common.MiscPreferences.WEAR_ARTIST_TEXT_MODE].
         *
         * `static` rather than `smart`, because that is what every face already drew: one
         * ellipsized line. A face never reads this directly - [ArtistLineText] defaults off it.
         */
        val artistTextMode: String = "static",
        /** Background/artwork treatment selected independently from this face's structural
         * layout. This lets, for example, Material controls use the Expressive blur or Poster
         * artwork treatment without swapping the controls themselves. */
        val backgroundStyle: PlayerBackgroundStyle = PlayerBackgroundStyle.COVER,
        /** Whether the selected [backgroundStyle] suppresses artwork (Hidden/Eclipse). Curated
         *  layouts with their own small cover shape fall back to the palette gradient. */
        val albumArtHidden: Boolean = false,
        /** Already applied to [albumArt]. Queue neighbours arrive as raw pictures. */
        val coverTreatment: CoverTreatment = CoverTreatment(),
        /** Ambient covers and Split's lower panel also use this radius independently. */
        val albumArtBlurRadiusPx: Float = 35f,
        /** Mirrors MiscPreferences.WEAR_ALBUM_ART_FADE, and gates the whole cover transition -
         *  the host's full-screen artwork and every composition-owned cover alike, all of which
         *  go through FaceCoverImage. */
        val albumArtFade: Boolean = true,
        /** Where an incoming cover starts, as a fraction of its own width; positive enters from
         *  the right. Resolved once by the host from the direction the user last moved in
         *  (com.svartifoss.snfell.common.AlbumArtMotion) so every surface drifts the same way,
         *  and published with the artwork itself so a face never animates a new cover along the
         *  previous change's direction. */
        val coverShiftFraction: Float = 0f,
        /** Master switch for the user-selected layer between artwork and player chrome. */
        val backdropDimEnabled: Boolean = true,
        /** Named soft/balanced/strong level resolved to a shared 0f..1f multiplier. */
        val backdropDimStrength: Float = .8f,
        /** Explicit treatment, or FOLLOW to keep the selected background's authored treatment. */
        val backdropShadingStyle: PlayerShadingStyle = PlayerShadingStyle.FOLLOW,
        /** Colour of the shading gradient (black by default; album/desaturated/custom resolved to
         *  a dark tone by the host). */
        val backdropShadingColor: Int = android.graphics.Color.BLACK,
        /** Icons of the actions configured on the LEFT / RIGHT screen quadrants (single tap). The
         *  faces with side action buttons render these instead of fixed skip glyphs when set, so
         *  the buttons follow the user's Controls config; null keeps the default previous/next
         *  skip icon and behaviour. Descriptions travel with the bitmaps so accessibility never
         *  announces “Previous” for a button configured as Volume, Search, etc. */
        val skipIconChoice: String = "follow",
        val centerIconOverride: androidx.compose.ui.graphics.ImageBitmap? = null,
        /** Player-supplied play and pause, in that order. User-provided pictures stay independent. */
        val playerTransport: Pair<android.graphics.Bitmap, android.graphics.Bitmap>? = null,
        val centerIconTintable: Boolean = true,
        val leftOverridesGlyph: Boolean = false,
        val rightOverridesGlyph: Boolean = false,
        val leftActionKey: String? = null,
        val rightActionKey: String? = null,
        val leftActionIcon: androidx.compose.ui.graphics.ImageBitmap? = null,
        val rightActionIcon: androidx.compose.ui.graphics.ImageBitmap? = null,
        val leftActionIconTintable: Boolean = true,
        val rightActionIconTintable: Boolean = true,
        /** The colours picked for the icons in the middle and at the sides, for the awake faces. */
        val centerIconInk: IconInk? = null,
        val leftIconInk: IconInk? = null,
        val rightIconInk: IconInk? = null,
        val leftActionDescription: String? = null,
        val rightActionDescription: String? = null,
        /** What a tap on each of the four touch zones does, by [ScreenQuadrant], for the layouts that
         *  show it as a part of their drawing. A zone with nothing on it has no icon. */
        val zoneIcons: List<SceneIcon?> = emptyList(),
        /** The last change of track asked for on this watch, which its arrow answers at once. */
        val skipNudge: SkipNudge? = null,
        /** Per-element typography resolved from the user's title preferences. Layers weight, slant,
         *  size, opacity and tracking over the [fontKey] family; the defaults are the exact
         *  identity, so a face that never consults these renders unchanged. */
        val titleTypography: WatchTypography.TextSpec = WatchTypography.IDENTITY_TEXT,
        /** As [titleTypography], for the artist line. Independent on purpose - a heavier title
         *  against a lighter artist line is the common ask. */
        val artistTypography: WatchTypography.TextSpec = WatchTypography.IDENTITY_TEXT,
        /**
         * The title's shadow, already resolved to a colour against the current album accent.
         *
         * Resolved by the host rather than carried as a [com.svartifoss.snfell.common.TextShadowSpec]
         * so a face never has to know where the accent comes from - and, more importantly, so the
         * "album" colour mode is recomputed in `applyAccentColor` along with every other
         * accent-derived value, which is the one place that can be right about it. Null means no
         * shadow, which is what every face renders when nobody has asked for one.
         */
        val titleShadow: Shadow? = null,
        /** As [titleShadow], for the artist line. */
        val artistShadow: Shadow? = null,
        /**
         * The title's outline, already resolved to a stroke colour, or null for none.
         *
         * Carried as the pair the renderer needs rather than as a
         * [com.svartifoss.snfell.common.TextOutlineSpec] for [titleShadow]'s reason: the width
         * depends on the *rendered* text size, which only the composable knows after its own
         * shrink cascade, so the fraction travels and the pixels are computed at the draw.
         */
        val titleOutline: TextOutlinePaint? = null,
        /** As [titleOutline], for the artist line. */
        val artistOutline: TextOutlinePaint? = null,
        /**
         * A filled box behind the title, already resolved to a colour, or null for none.
         *
         * A [Color] rather than a spec because Compose paints this through `TextStyle.background`,
         * which takes exactly one colour and decides the box itself - the reason
         * `TextBackdropStyle` offers no padding or radius, and the reason this can travel already
         * resolved where an outline's width cannot.
         */
        val titleBackdrop: Color? = null,
        /** As [titleBackdrop], for the artist line. */
        val artistBackdrop: Color? = null,
        /** Typography deltas for the elapsed/total readout. The family stays face-authored until
         *  [trackTimeFontKey] is explicitly selected. */
        val trackTimeTypography: WatchTypography.TextSpec = WatchTypography.IDENTITY_TEXT,
        /** Size/opacity for [sourceIcon]. */
        val sourceIconTypography: WatchTypography.IconSpec = WatchTypography.IDENTITY_ICON,
        /** Google Sans Flex axes belonging to the global [fontKey] family. */
        val flexAxes: WatchTypography.FlexAxes = WatchTypography.IDENTITY_FLEX_AXES,
        /** Axes for an explicit Title-only Google Sans Flex choice. */
        val titleFlexAxes: WatchTypography.FlexAxes = WatchTypography.IDENTITY_FLEX_AXES,
        /** Axes for an explicit Artist-only Google Sans Flex choice. */
        val artistFlexAxes: WatchTypography.FlexAxes = WatchTypography.IDENTITY_FLEX_AXES,
        /** Axes for an explicit Clock-only Google Sans Flex choice. */
        val clockFlexAxes: WatchTypography.FlexAxes = WatchTypography.IDENTITY_FLEX_AXES,
        /** Axes for an explicit Lyrics-only Google Sans Flex choice. */
        val lyricsFlexAxes: WatchTypography.FlexAxes = WatchTypography.IDENTITY_FLEX_AXES,
        /** Axes for an explicit Track-time-only Google Sans Flex choice. */
        val trackTimeFlexAxes: WatchTypography.FlexAxes = WatchTypography.IDENTITY_FLEX_AXES,
) {
    /** True while the artist line reads "Paused" for a track that is still there. An error writes
     *  on both lines, and an empty player has nothing to say. */
    val showsPausedStatus: Boolean
        get() = artistIsStatus && !titleIsStatus && !playing && !idle

    /** Where the row at the foot of the always-on screen begins, the mini buttons or the playback
     *  buttons, as a part of the height, or 1 without one. */
    val ambientRowTop: Float get() = if (ambientRow) miniButtonsTopFraction else ambientTransportTop ?: 1f

    /**
     * The [FontFamily] to use for the track title. The explicit [titleFontKey] choice applies,
     * falling back to [fontKey]. Google Sans Flex additionally bakes in [titleTypography]'s own
     * weight/slant plus the axes belonging to the family that selected it, since its variable axes
     * need a per-element instance no plain family lookup can express - see [flexFontFamily].
     */
    val titleFont: FontFamily get() = titleFontAs(titleTypography)

    private fun titleFontAs(spec: WatchTypography.TextSpec): FontFamily {
        if (SpecialEliteKeywordPolicy.matches(title, artist)) {
            return SpecialEliteFamily
        }
        val resolved = WatchTypography.titleFontKey(titleFontKey, fontKey)
        return if (WatchTypography.isFlexFont(resolved)) {
            flexFontFamily(
                    spec,
                    if (titleFontKey == WatchTypography.FLEX_FONT_KEY) {
                        titleFlexAxes
                    } else {
                        flexAxes
                    })
        } else {
            watchFontFamily(resolved, spec)
        }
    }

    /**
     * The [FontFamily] to use for the artist line. The explicit [artistFontKey] choice falls back
     * to [fontKey]. For Google Sans Flex it bakes in [artistTypography]'s own weight/slant and
     * either its own axes or the global axes, depending on which family selection supplied Flex.
     */
    val artistFont: FontFamily get() = artistFontAs(artistTypography)

    private fun artistFontAs(spec: WatchTypography.TextSpec): FontFamily {
        if (SpecialEliteKeywordPolicy.matches(title, artist)) {
            return SpecialEliteFamily
        }
        val resolved = WatchTypography.artistFontKey(artistFontKey, fontKey)
        return if (WatchTypography.isFlexFont(resolved)) {
            flexFontFamily(
                    spec,
                    if (artistFontKey == WatchTypography.FLEX_FONT_KEY) {
                        artistFlexAxes
                    } else {
                        flexAxes
                    })
        } else {
            watchFontFamily(resolved, spec)
        }
    }

    /** [titleTypography]'s weight as a Compose [FontWeight]. */
    val titleFontWeight: FontWeight get() = FontWeight(titleTypography.weight)

    /** [artistTypography]'s weight as a Compose [FontWeight]. */
    val artistFontWeight: FontWeight get() = FontWeight(artistTypography.weight)

    /** [titleTypography]'s slant, or null to leave the face's own choice alone. */
    val titleFontStyle: FontStyle? get() = FontStyle.Italic.takeIf { titleTypography.italic }

    /** [artistTypography]'s slant, or null to leave the face's own choice alone. */
    val artistFontStyle: FontStyle? get() = FontStyle.Italic.takeIf { artistTypography.italic }

    /** [titleTypography]'s extra tracking as a Compose [TextUnit]. */
    val titleLetterSpacing: TextUnit get() = titleTypography.trackingEm.em

    /** Whether a font was picked for the title, and not left to the layout or the whole watch. */
    val hasOwnTitleFont: Boolean get() = WatchTypography.isOwnFont(titleFontKey)

    /** [hasOwnTitleFont] of the artist. */
    val hasOwnArtistFont: Boolean get() = WatchTypography.isOwnFont(artistFontKey)

    /** [artistTypography]'s extra tracking as a Compose [TextUnit]. */
    val artistLetterSpacing: TextUnit get() = artistTypography.trackingEm.em

    /**
     * Optional family override for the elapsed/total readout.
     *
     * Null deliberately means “retain the face's own family”; this is unlike [clockFont], whose
     * historical default is to follow the track family. A Flex override is instantiated with the
     * readout's own weight/slant and its own width/optical-size/grade/roundness axes.
     */
    val trackTimeFont: FontFamily?
        get() {
            val resolved = WatchTypography.trackTimeFontKey(trackTimeFontKey) ?: return null
            return if (WatchTypography.isFlexFont(resolved)) {
                flexFontFamily(trackTimeTypography, trackTimeFlexAxes)
            } else {
                watchFontFamily(resolved, trackTimeTypography)
            }
        }

    /**
     * The title's or the artist's family for a layout that writes the time in it. Many families come
     * finished, from the system or the phone, and take no slant from the text that is set in them.
     */
    val titleFontOfTime: FontFamily
        get() = if (!trackTimeTypography.italic) titleFont else titleFontAs(titleTypography.copy(italic = true))
    val artistFontOfTime: FontFamily
        get() = if (!trackTimeTypography.italic) artistFont else artistFontAs(artistTypography.copy(italic = true))

    /** A default 400 preserves each face's own designed weight. */
    val trackTimeFontWeight: FontWeight?
        get() = FontWeight(trackTimeTypography.weight).takeUnless {
            trackTimeTypography.weight == 400
        }

    /** A default upright style preserves each face's own designed style. */
    val trackTimeFontStyle: FontStyle?
        get() = FontStyle.Italic.takeIf { trackTimeTypography.italic }

    /** The size controls are relative to the face's authored readout size. */
    fun trackTimeTextSize(designedSize: TextUnit): TextUnit =
            (designedSize.value * trackTimeTypography.scale).sp

    /** Tracking at zero preserves any deliberate letter spacing on the composition. */
    fun trackTimeLetterSpacing(designedSpacing: TextUnit): TextUnit =
            if (trackTimeTypography.trackingEm == 0f) {
                designedSpacing
            } else {
                trackTimeTypography.trackingEm.em
            }

    /** Applies opacity over a face's own colour rather than replacing its intentional alpha. */
    fun trackTimeColor(designedColor: Color): Color =
            designedColor.copy(alpha = designedColor.alpha * trackTimeTypography.alpha)

    /**
     * The [FontFamily] for the awake clock: [clockFontKey] when the user picked one, otherwise
     * [fontKey] as the clock always followed.
     *
     * The clock is chrome, not track text, so it does not change typeface based on what is playing.
     * A Clock-only Flex choice receives its own width/optical-size/grade/roundness set; a "follow"
     * choice keeps the title/artist axes.
     */
    val clockFont: FontFamily
        get() {
            val resolved = WatchTypography.clockFontKey(clockFontKey, fontKey)
            return if (WatchTypography.isFlexFont(resolved)) {
                flexFontFamily(
                        clockTypography,
                        if (clockFontKey == WatchTypography.FLEX_FONT_KEY) {
                            clockFlexAxes
                        } else {
                            flexAxes
                        })
            } else {
                watchFontFamily(resolved, clockTypography)
            }
        }

    /**
     * The [FontFamily] for song lyrics on a face that renders them.
     *
     * The Verse face had `MarcellusFamily` written into every one of its text calls, which made the
     * one thing that face is *about* the one thing about it a user could not change. A face owns
     * its composition - what goes where, at what size - and never its settings; a typeface is a
     * setting.
     *
     * "follow" therefore resolves to [fontKey], the theme's own typeface, exactly as [clockFont]
     * does. It deliberately does **not** resolve back to the serif: keeping that as the default
     * preserved every existing theme byte-for-byte and, in doing so, preserved the complaint - the
     * words of the song stayed put while everything around them followed the font you picked.
     * Marcellus is still in the catalog for anyone who wants the original look.
     *
     * A Lyrics-only Flex choice has its own four visual axes while retaining the title's
     * weight/slant (lyrics have no separate weight or slant control). A "follow" choice keeps the
     * title/artist axes instead.
     */
    val lyricFont: FontFamily
        get() {
            val resolved = WatchTypography.lyricsFontKey(lyricsFontKey, fontKey)
            return if (WatchTypography.isFlexFont(resolved)) {
                flexFontFamily(
                        titleTypography,
                        if (lyricsFontKey == WatchTypography.FLEX_FONT_KEY) {
                            lyricsFlexAxes
                        } else {
                            flexAxes
                        })
            } else {
                watchFontFamily(resolved)
            }
        }
}

/** Events a face raises back to the host. Implemented by MainActivity, which routes them into
 *  the same pipelines the classic face uses (haptics, optimistic state, Data Layer sends). */
interface NowPlayingFaceListener {
    /** The finger landed on the central control. The host draws the answer, above the face - see
     *  [com.svartifoss.snfell.common.CenterTapFeedback] - so a face draws none of its own. */
    fun onCenterTouchDown()

    /** Single tap on the central play/pause control. */
    fun onPlayPauseTap()

    /** Tap on a play button that is not in the middle. It plays and pauses, whatever a tap in the
     *  middle is assigned to. */
    fun onPlayButtonTap()

    /** Runs the configured double tap, defaulting to Quick actions. */
    fun onCenterDoubleTap()

    /** Runs the shared center hold setting, defaulting to the theme picker. */
    fun onCenterLongPress()

    fun onSkipPreviousTap()

    fun onSkipNextTap()

    /** Long press on a drawn previous or next button. The host moves through the track until the
     *  finger is lifted, which it sees by itself. */
    fun onSkipPreviousHold()

    fun onSkipNextHold()

    /** Tap / long press on a mini button the face is hosting, by its
     *  [ScreenButtons][com.svartifoss.snfell.common.ScreenButtons] slot code. The face resolves no
     *  action of its own: this goes back through the same ButtonInfo pipeline the host's own row
     *  uses, so a face-drawn button and a row-drawn one run the identical configured action. */
    fun onMiniButtonTap(slotCode: Int)
    fun onMiniButtonLongPress(slotCode: Int)

    /** Default bottom-trio pill: open the playback queue. */
    fun onQueueTap()

    /** Default bottom-trio pill: show the volume overlay. */
    fun onVolumeTap()

    /** Default bottom-trio pill: open the actions menu. */
    fun onOverflowTap()

    /** Preserve the host's configurable swipe actions when a gesture starts on a face-owned
     * control instead of the shared FourWayTouchLayout below the Compose surface. */
    fun onSwipeUp()
    fun onSwipeDown()
    fun onSwipeLeft()

    /** Commit a seek to [fraction] (0f..1f) of the track. Used by central ring scrubbing and
     *  directly interactive timelines such as Spectrum; rotary seek stays host-side. */
    fun onSeek(fraction: Float)
}

/** One press of previous or next. [count] tells two presses the same way apart. */
data class SkipNudge(val next: Boolean, val count: Int)

/** How far the song is for a cover cut as a moon, which stands still where nothing says. */
internal val NowPlayingFaceState.moonHeard: Float
    get() = if (live || durationMs <= 0L) MoonPhase.RESTING else progress

/** [designed], or the colour picked for an icon, in the variant that reads where [designed] does.
 *  [ground] is the button it lies on, if that has one colour. */
internal fun IconInk?.over(designed: Color, ground: Int? = null): Color =
        if (this == null) designed
        else Color(over(designed.toArgb(), ground?.takeIf { it ushr 24 == 0xFF }))

internal fun NowPlayingFaceState.stepInk(next: Boolean): IconInk? = if (next) rightIconInk else leftIconInk

internal fun NowPlayingFaceState.skipGlyph(next: Boolean): Int? =
        if (if (next) rightOverridesGlyph else leftOverridesGlyph) null
        else com.svartifoss.snfell.common.SkipGlyphs.overrideFor(
                skipIconChoice, if (next) rightActionKey else leftActionKey, next)
