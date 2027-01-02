package com.svartifoss.snfell.watch.view.panel

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.LiveData
import com.svartifoss.snfell.common.AlbumAccentSource
import com.svartifoss.snfell.common.AlbumArtSource
import com.svartifoss.snfell.common.AppearanceContext
import com.svartifoss.snfell.common.FaceScopedPreferences
import com.svartifoss.snfell.common.IconInk
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.QueueAppearance
import com.svartifoss.snfell.common.QueueRowAppearance
import com.svartifoss.snfell.common.QueueRowFill
import com.svartifoss.snfell.common.QueueRowLayout
import com.svartifoss.snfell.common.QueueRowSkin
import com.svartifoss.snfell.common.QueueRowSkins
import com.svartifoss.snfell.common.QueueStyles
import com.svartifoss.snfell.common.RowSurface
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.common.WindowColors
import com.svartifoss.snfell.common.color.BackdropBand
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.common.over
import com.svartifoss.snfell.watch.theme.WatchTheme
import com.svartifoss.snfell.watch.view.queue.CoverCornersShape
import com.svartifoss.snfell.watch.view.queue.LIST_ROW_HEIGHT
import com.svartifoss.snfell.watch.view.queue.QueueRowSize
import com.svartifoss.snfell.watch.view.queue.QueueStyle
import com.svartifoss.snfell.watch.view.queue.queueRowSurface

/**
 * What a window that is neither the player nor one of its panels is dressed in: the actions menu
 * and every list it shows (Shortcuts, Switch player, search, the library), the face picker, a
 * shortcut's own screen, "How to use" and the pinch calibration.
 *
 * Each of them used to paint a black field, a wash of the accent and rows of one fixed grey, so a
 * theme stopped at the player's edge: with leather panels and hexagonal rows chosen, the menu over
 * them was still black with grey pills. They all wear the queue's look now, the one list the theme
 * already describes in full: its ground, its colour, its row style and outline, its cover shape.
 *
 * Nothing here is a setting of its own. A window that needs a colour asks this for it, and
 * `WindowThemeContractTest` holds them to that.
 */
@Immutable
data class WindowTheme(
        private val look: WindowLook,
        /** The queue's colours, or null while a real cover's are still being worked out: the window
         *  stays neutral until then rather than opening in the static accent and changing. */
        val triad: PanelTriad?,
        /** The theme's ground, once there are colours to paint it with. */
        val screen: ScreenBackdrop?,
        /** How light that ground came out, which is what the ink below is chosen against. */
        val ground: BackdropBand,
        private val onGround: (BackdropBand) -> Unit
) {
    val appearance: QueueRowAppearance get() = look.rows

    /** Which of a cover's colours is its colour, for a window that reads one of its own. */
    val accentSource: AlbumAccentSource get() = look.accentSource

    /** How a cover fills its row, where a row has one to be filled with. */
    val coverStyle: QueueStyle get() = look.queueStyle

    /** A row at rest. */
    val row: QueueRowSkin = if (triad == null) NEUTRAL_ROW else skin(triad, active = false)

    /** The row in use: the face being worn, the button the screen is about. */
    val markedRow: QueueRowSkin = if (triad == null) {
        NEUTRAL_MARKED_ROW
    } else {
        WindowColors.marked(
                playing = skin(triad, active = true),
                idle = row,
                accent = triad.primary,
                lit = QueueRowSkins.lit(triad.primary, ground),
                ground = ground)
    }

    /** What is chosen in a list that is a single choice: the audio output in use. */
    val chosenRow: QueueRowSkin = if (triad == null) {
        NEUTRAL_MARKED_ROW
    } else {
        WindowColors.chosen(
                playing = skin(triad, active = true),
                idle = row,
                accent = triad.primary,
                lit = QueueRowSkins.lit(triad.primary, ground),
                ground = ground)
    }

    /** A row that offers something beside the list's own, such as another device to pair. */
    val outlinedRow: QueueRowSkin =
            WindowColors.outlined(triad?.primary ?: WatchTheme.COLOR_WHITE, ground)

    /** Text straight on the ground. */
    val ink: Color = Color(Legibility.inkOver(ground))

    /** The theme's colour, for a heading or a glyph straight on the ground. */
    val accent: Color = label(triad?.primary)

    /** The same colour for a drawing that brings its own black glass (`GestureFigure`). */
    val accentOnBlack: Color = Color(
            Legibility.on(triad?.primary ?: WatchTheme.COLOR_WHITE, Legibility.BLACK, Legibility.TEXT))

    /** Its second colour, for the same places. */
    val secondary: Color = label(triad?.secondary)

    private val surfaceArgb: Int = flatFill(row)
            ?: (RowSurface.resting(triad?.primary ?: look.themeAccent, ground) or OPAQUE)

    /** A flat surface for a control that is not a row, where [row] may paint no fill at all. */
    val surface: Color = Color(surfaceArgb)

    val onSurface: Color = Color(Legibility.ink(surfaceArgb))

    /** The disc behind a heading's glyph is a small pill, and the glyph on it wears the theme's
     *  colour. */
    val badge: Color = surface
    val onBadge: Color = triad?.let { Color(Legibility.on(it.primary, surfaceArgb, Legibility.GLYPH)) }
            ?: onSurface

    /** The flat colour of the button the screen is about, and the ink on it. */
    private val primaryArgb: Int = flatFill(markedRow)
            ?: Legibility.on(triad?.primary ?: look.themeAccent, surfaceArgb, Legibility.GLYPH)
    val primary: Color = Color(primaryArgb)
    val onPrimary: Color = Color(Legibility.ink(primaryArgb))

    /** [color] as text straight on the ground, for one with a meaning of its own (an error). */
    fun onGround(color: Color): Color =
            Color(Legibility.over(color.toArgb(), ground, Legibility.TEXT))

    fun inkOn(skin: QueueRowSkin): Color = Color(WindowColors.rowInk(skin, ground))

    /** The same for a glyph that may have a colour of its own. */
    fun iconInkOn(skin: QueueRowSkin, ink: IconInk?): Color =
            Color(ink.over(WindowColors.rowInk(skin, ground), flatFill(skin)))

    /** [ink] and [inkOn] for a quieter line, no fainter than it can be read there. */
    fun quietInk(alpha: Float): Color = ink.quiet(alpha, ground)

    fun quietInkOn(skin: QueueRowSkin, alpha: Float): Color =
            inkOn(skin).quiet(alpha, WindowColors.groundUnder(skin.fill, ground))

    /** Text over a cover that fills its row, which is darkened for it whatever the ground is. */
    val inkOnCover: Color get() = Color(Legibility.WHITE)

    /** Where a row's cover starts and how its text is inset, at the height these windows use. */
    val coverStart: Dp get() = look.layout.coverStartDp.dp
    val textInset: Dp get() = look.layout.textInsetDp.dp
    val spacing: Dp get() = look.rows.spacingDp.dp
    val trackHeight: Dp get() = look.trackHeight
    val coverShape: Shape get() = look.coverShape

    internal fun groundMeasured(band: BackdropBand) = onGround(band)

    private fun skin(triad: PanelTriad, active: Boolean) = QueueRowSkins.resolve(
            look.rowToken, active, triad.primary, triad.secondary, triad.tertiary, ground)

    /** [skin]'s fill when it is one opaque colour that nothing is drawn over. */
    private fun flatFill(skin: QueueRowSkin): Int? = (skin.fill as? QueueRowFill.Solid)?.color
            ?.takeIf { skin.panel == null && (it ushr 24) >= NEARLY_OPAQUE }
            ?.let { it or OPAQUE }

    private fun label(color: Int?): Color = if (color == null) ink else Color(
            Legibility.over(color, ground, Legibility.TEXT))

    private companion object {
        const val OPAQUE = 0xFF000000.toInt()

        /** From here on a fill counts as a colour of its own and not as a tint of the ground. */
        const val NEARLY_OPAQUE = 0xC0

        /** Rows before the theme's colours are known: a grey, which promises none. */
        val NEUTRAL_ROW = QueueRowSkin(
                fill = QueueRowFill.Solid(WatchTheme.SURFACE_DARK), onColor = WatchTheme.COLOR_WHITE)

        /** The one in use has to stand out from the first frame all the same. */
        val NEUTRAL_MARKED_ROW = QueueRowSkin(
                fill = QueueRowFill.Solid(
                        Legibility.composite(0x2EFFFFFF, WatchTheme.SURFACE_DARK)),
                onColor = WatchTheme.COLOR_WHITE)
    }
}

/** The part of the theme that does not change while a window is open, read once when it opens. */
@Immutable
data class WindowLook(
        val appearance: AppearanceContext,
        val accentSource: AlbumAccentSource,
        val themeAccent: Int,
        val needsSeed: Boolean,
        /** The stored queue style: what a ground on "follow" follows. */
        val contentStyle: String,
        val queueStyle: QueueStyle,
        val rows: QueueRowAppearance,
        val trackHeight: Dp
) {
    /** A style that fills the row with its cover has nothing to fill these rows with, so where
     *  there is no cover they are the plain pills it falls back to in the queue. */
    val rowToken: String = if (queueStyle.isCover) QueueStyles.DEFAULT_TOKEN else rows.style.token

    val layout: QueueRowLayout = QueueRowLayout.of(
            rows, LIST_ROW_HEIGHT.value - rows.verticalPaddingDp * 2f)

    val coverShape: Shape = CoverCornersShape(rows.coverCorners)

    companion object {
        fun read(context: Context, prefs: SharedPreferences): WindowLook {
            val appearance = ThemeAppearance.resolve(prefs)
            val style = FaceScopedPreferences.getString(
                    prefs, MiscPreferences.WEAR_QUEUE_STYLE, appearance)
            val queueStyle = QueueStyle.fromPref(style)
            val rows = QueueAppearance.resolve(
                    queueStyle.token,
                    FaceScopedPreferences.getString(
                            prefs, MiscPreferences.WEAR_QUEUE_ROW_SHAPE, appearance),
                    FaceScopedPreferences.getString(
                            prefs, MiscPreferences.WEAR_QUEUE_COVER_SHAPE, appearance))
            val rowSize = queueStyle.legacyRowSize ?: QueueRowSize.fromPref(FaceScopedPreferences.getString(
                    prefs, MiscPreferences.WEAR_LIST_ROW_SIZE, appearance))
            return WindowLook(
                    appearance = appearance,
                    accentSource = PanelAppearanceResolver.accentSource(prefs, appearance),
                    themeAccent = PanelAppearanceResolver.staticAccent(context, prefs),
                    needsSeed = PanelAppearanceResolver.materialSeedNeeded(prefs, appearance),
                    contentStyle = style,
                    queueStyle = queueStyle,
                    rows = rows,
                    trackHeight = QueueRowLayout.of(rows, rowSize.contentHeight.value).heightDp.dp)
        }
    }
}

/** The theme for a window, following the picture the player shows - see [playerArtwork]. */
@Composable
internal fun rememberWindowTheme(
        prefs: SharedPreferences,
        albumArt: LiveData<Bitmap?>,
        backdropArt: LiveData<Bitmap?>
): WindowTheme {
    val album by albumArt.observeAsState()
    val backdrop by backdropArt.observeAsState()
    return rememberWindowTheme(prefs, playerArtwork(prefs, album, backdrop))
}

/** The picture the player shows: the sleeve, or the image the theme puts in its place. */
internal fun playerArtwork(prefs: SharedPreferences, album: Bitmap?, backdrop: Bitmap?): Bitmap? =
        AlbumArtSource.fromPref(FaceScopedPreferences.getString(
                prefs, MiscPreferences.WEAR_ALBUM_ART_SOURCE, ThemeAppearance.resolve(prefs)))
                .effectiveArtwork(album, backdrop)

/**
 * The theme for a window opened over a player that is showing [albumArt].
 *
 * Seeded from [AlbumPaletteCache], so a window opened over a cover the player has already read is
 * dressed from its first frame. With no cover the static accent takes its place, through the same
 * colour treatment as everything else.
 */
@Composable
fun rememberWindowTheme(prefs: SharedPreferences, albumArt: Bitmap?): WindowTheme {
    val context = LocalContext.current
    val look = remember(prefs) { WindowLook.read(context, prefs) }

    val known = if (albumArt == null) {
        AlbumPaletteExtraction.fallbackTriad(look.themeAccent)
    } else {
        AlbumPaletteCache.get(albumArt, look.accentSource, look.needsSeed)
    }
    var album by remember { mutableStateOf(known) }
    val current by rememberUpdatedState(albumArt)
    LaunchedEffect(albumArt, look) {
        if (known != null) {
            album = known
        } else {
            PanelAppearanceResolver.albumTriad(
                    albumArt, look.accentSource, look.themeAccent, look.needsSeed) { raw ->
                // The cover may have changed while this one was being read.
                if (current === albumArt) album = raw
            }
        }
    }

    val triad = remember(album, look) {
        album?.let { raw ->
            PanelAppearanceResolver.componentTriad(
                    prefs,
                    look.appearance,
                    MiscPreferences.WEAR_QUEUE_COLOR_MODE,
                    MiscPreferences.WEAR_QUEUE_CUSTOM_COLOR,
                    raw,
                    look.themeAccent)
        }
    }
    val screen = triad?.let {
        rememberScreenBackdrop(
                prefs = prefs,
                appearanceContext = look.appearance,
                albumArt = albumArt,
                accentSource = look.accentSource,
                themeAccent = look.themeAccent,
                triad = it,
                contentStyle = look.contentStyle,
                backdropStyle = MiscPreferences.WEAR_QUEUE_BACKDROP_STYLE)
    }
    var ground by remember { mutableStateOf(WindowColors.BLACK_GROUND) }
    val onGround = remember { { band: BackdropBand -> ground = band } }
    return remember(look, triad, screen, ground) {
        WindowTheme(look, triad, screen, ground, onGround)
    }
}

/**
 * The theme for a window with no player behind it and no Compose in it: the notice that the phone
 * app is missing. What [rememberWindowTheme] gives while there is no cover, worked out once.
 */
internal fun windowThemeWithoutCover(context: Context, prefs: SharedPreferences): WindowTheme {
    val look = WindowLook.read(context, prefs)
    val raw = AlbumPaletteExtraction.fallbackTriad(look.themeAccent)
    val triad = PanelAppearanceResolver.componentTriad(
            prefs,
            look.appearance,
            MiscPreferences.WEAR_QUEUE_COLOR_MODE,
            MiscPreferences.WEAR_QUEUE_CUSTOM_COLOR,
            raw,
            look.themeAccent)
    val screen = ScreenBackdrop(
            overlay = screenOverlay(prefs, look.appearance, look.contentStyle,
                    MiscPreferences.WEAR_QUEUE_BACKDROP_STYLE),
            triad = triad,
            backdrop = PanelAppearanceResolver.resolveBackdrop(
                    prefs, look.appearance, raw, look.themeAccent),
            albumArt = null)
    return WindowTheme(look, triad, screen, WindowColors.BLACK_GROUND) {}
}

/**
 * A window: the theme's ground, and [content] over it.
 *
 * Clipped to the glass like the queue, because a list still draws inside a square viewport.
 */
@Composable
fun WindowSurface(
        theme: WindowTheme,
        modifier: Modifier = Modifier,
        content: @Composable BoxScope.() -> Unit
) {
    val glass = if (LocalConfiguration.current.isScreenRound) {
        Modifier.clip(CircleShape)
    } else {
        Modifier
    }
    Box(modifier.fillMaxSize().then(glass)) {
        WindowGround(theme)
        CompositionLocalProvider(LocalGround provides theme.ground) { content() }
    }
}

/** The theme's ground alone, for a window that lays its own content over it. */
@Composable
fun WindowGround(theme: WindowTheme) {
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        theme.screen?.let { PanelBackdropLayer(it, onGround = { theme.groundMeasured(it.reading) }) }
    }
}

/** The surface under a window's row, in the theme's row style and outline - see [queueRowSurface]. */
@Composable
fun Modifier.windowRow(
        theme: WindowTheme,
        skin: QueueRowSkin = theme.row,
        cover: Modifier = Modifier
): Modifier = queueRowSurface(skin, theme.appearance.outline, cover)
