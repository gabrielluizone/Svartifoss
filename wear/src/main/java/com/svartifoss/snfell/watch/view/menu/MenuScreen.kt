package com.svartifoss.snfell.watch.view.menu

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.activity.compose.BackHandler
import androidx.appcompat.content.res.AppCompatResources
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.hierarchicalFocusGroup
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.ScalingLazyListState
import androidx.wear.compose.foundation.lazy.itemsIndexed
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.foundation.rotary.RotaryScrollableDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.SwipeToDismissBox
import androidx.wear.compose.material3.Text
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.CustomLists
import com.svartifoss.snfell.common.LibraryEntry
import com.svartifoss.snfell.common.UnfinishedEntry
import com.svartifoss.snfell.proto.ShortcutPlayMode
import com.svartifoss.snfell.watch.communication.CustomListItemWithIcon
import com.svartifoss.snfell.watch.communication.CustomListWithBitmaps
import com.svartifoss.snfell.watch.config.ButtonAction
import com.svartifoss.snfell.watch.theme.LocalWatchUiFontFamily
import com.svartifoss.snfell.watch.view.compose.CurvedClock
import com.svartifoss.snfell.watch.util.WindowPieces
import com.svartifoss.snfell.watch.view.compose.BACK_TO_TOP_KEY
import com.svartifoss.snfell.watch.view.compose.BackToTopRow
import com.svartifoss.snfell.watch.view.compose.CurvedScrollIndicator
import com.svartifoss.snfell.watch.view.compose.CurvedListScaling
import com.svartifoss.snfell.watch.view.compose.LoadingBars
import com.svartifoss.snfell.watch.view.compose.rememberBackToTop
import com.svartifoss.snfell.watch.view.panel.WindowSurface
import com.svartifoss.snfell.watch.view.panel.WindowTheme
import com.svartifoss.snfell.watch.view.panel.windowRow
import com.svartifoss.snfell.watch.view.queue.LIST_ROW_HEIGHT
import com.svartifoss.snfell.watch.view.queue.QUEUE_ARTWORK_INSET
import com.svartifoss.snfell.watch.view.queue.QueueOutlineShape
import com.svartifoss.snfell.watch.view.queue.listRowArtworkSize
import com.svartifoss.snfell.watch.view.queue.coverFill
import com.svartifoss.snfell.watch.view.queue.rememberCoverImage
import com.svartifoss.snfell.watch.view.queue.coverScrimFor
import com.svartifoss.snfell.watch.view.shortcut.ShortcutDetailContent
import com.svartifoss.snfell.watch.view.shortcut.ShortcutDetailUi
import com.svartifoss.snfell.watch.view.shortcut.ShortcutTrackRow
import com.svartifoss.snfell.watch.view.shortcut.ShortcutTracksUi

/** What [MenuScreen] is currently showing. */
sealed interface MenuContent {
    /** The configurable actions menu (icon + title rows). */
    data class Actions(val items: List<ButtonAction>) : MenuContent

    /** A phone-pushed custom list (playlists, search results, ...) - title + subtitle rows. */
    data class Custom(
            val list: CustomListWithBitmaps,
            /** Whether the audio outputs end in "Pair new device", for a phone that can open it. */
            val offersPairing: Boolean = false
    ) : MenuContent
}

private const val SUBTITLE_ALPHA = 0.65f

/**
 * Full-screen actions/custom-list menu, replacing the old WearableDrawerLayout drawer. A pure
 * picker: rows only report clicks upward, they don't execute anything themselves.
 *
 * [alwaysPickCenter] mirrors the ALWAYS_SELECT_CENTER_ACTION preference: instead of a tap on a
 * row selecting that row, every row's tap confirms whatever row is currently centered
 * ([onCenterConfirm]). This is done by swapping each row's onClick - NOT by laying a full-screen
 * clickable over the list, which would swallow finger drags and leave only the rotary crown able
 * to scroll. [onCenterItemChanged] keeps the host activity's stem-button confirm target up to date,
 * as an *entry* index (see [MenuListLayout] - the heading is not an entry).
 *
 * [detail] is a streaming shortcut picked from this menu, shown on its own screen *inside* the
 * menu rather than as another window: a swipe from it goes back to the list it was picked from,
 * the way a playlist's page does in the music apps. A separate window could not do that here - the
 * menu is a no-history activity, finished the moment another one covers it.
 */
@Composable
fun MenuScreen(
        content: MenuContent?,
        alwaysPickCenter: Boolean,
        /** The ground, the colours and the rows, which are the queue's. Its cover variations make
         *  custom-list rows whose entry has a thumbnail render it full-bleed behind the label. */
        theme: WindowTheme,
        detail: ShortcutDetailUi? = null,
        onActionClick: (index: Int) -> Unit,
        /** The last row of the actions, which lists every gesture and what it does. */
        onHelpClick: () -> Unit,
        onEntryClick: (listId: String, entryId: String) -> Unit,
        onEntryLongClick: (listId: String, entryId: String) -> Unit,
        /** The last row of the audio outputs, which looks for a new device on the phone. */
        onPairClick: () -> Unit = {},
        onCenterItemChanged: (Int) -> Unit,
        onCenterConfirm: () -> Unit,
        onDetailPlay: (ShortcutPlayMode) -> Unit = {},
        onDetailOpenOnPhone: () -> Unit = {},
        onDetailDismiss: () -> Unit = {},
        /** The open shortcut's songs, for a YouTube playlist or album. */
        detailTracks: ShortcutTracksUi = ShortcutTracksUi.Hidden,
        onDetailShowTracks: () -> Unit = {},
        onDetailPlayTrack: (ShortcutTrackRow) -> Unit = {},
        onDismiss: () -> Unit
) {
    // Guard: SwipeToDismissBox can fire onDismissed more than once in edge cases.
    var dismissed by remember { mutableStateOf(false) }
    // Hoisted out of the list composable so the list keeps its place while a shortcut's screen
    // covers it, and is exactly where the user left it when that screen is swiped away.
    val listState = rememberScalingLazyListState()

    // The watch's own back button (Galaxy Watch has one) steps back from a shortcut to its list
    // instead of closing the whole menu out from under it.
    BackHandler(enabled = detail != null) { onDetailDismiss() }

    SwipeToDismissBox(
            onDismissed = {
                if (!dismissed) {
                    dismissed = true
                    onDismiss()
                }
            },
            // A shortcut's screen owns the swipe while it is open: from there a swipe goes back to
            // the list, and only from the list does it close the menu.
            userSwipeEnabled = detail == null
    ) { isBackground ->
        if (!isBackground) {
            Box(Modifier.fillMaxSize()) {
                // The list stays composed under a shortcut's screen rather than being swapped out
                // for it. Swapped, it had to be composed again on the first frame of the swipe that
                // revealed it, and on a watch that stall could cost the swipe itself: a quick swipe
                // back routinely did nothing. Inactive while covered, so the crown scrolls the
                // screen on top and comes back to the list when that screen goes.
                Box(Modifier.fillMaxSize().hierarchicalFocusGroup(active = detail == null)) {
                    MenuListLayer(
                            content = content,
                            listState = listState,
                            theme = theme,
                            alwaysPickCenter = alwaysPickCenter,
                            onActionClick = onActionClick,
                            onHelpClick = onHelpClick,
                            onEntryClick = onEntryClick,
                            onEntryLongClick = onEntryLongClick,
                            onPairClick = onPairClick,
                            onCenterItemChanged = onCenterItemChanged,
                            onCenterConfirm = onCenterConfirm)
                }
                if (detail != null) {
                    // Its own dismiss box over the list: the swipe slides only the shortcut's screen
                    // away and uncovers the list already there underneath. The box snaps itself
                    // back before reporting the dismiss, so nothing is left half-swiped.
                    SwipeToDismissBox(
                            onDismissed = onDetailDismiss,
                            modifier = Modifier.hierarchicalFocusGroup(active = true)
                    ) { isDetailBackground ->
                        if (!isDetailBackground) {
                            ShortcutDetailContent(
                                    detail = detail,
                                    theme = theme,
                                    onPlay = onDetailPlay,
                                    onOpenOnPhone = onDetailOpenOnPhone,
                                    tracks = detailTracks,
                                    onShowTracks = onDetailShowTracks,
                                    onPlayTrack = onDetailPlayTrack)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuListLayer(
        content: MenuContent?,
        listState: ScalingLazyListState,
        theme: WindowTheme,
        alwaysPickCenter: Boolean,
        onActionClick: (index: Int) -> Unit,
        onHelpClick: () -> Unit,
        onEntryClick: (listId: String, entryId: String) -> Unit,
        onEntryLongClick: (listId: String, entryId: String) -> Unit,
        onPairClick: () -> Unit,
        onCenterItemChanged: (Int) -> Unit,
        onCenterConfirm: () -> Unit
) {
    WindowSurface(theme) {
        // The old (no-rotary-param) ScalingLazyColumn overload is a deprecated compatibility
        // shim; besides leaving the crown unsupported, its legacy touch input path was also the
        // cause of swipes over the list not registering as a scroll (only the crown worked). The
        // current overload restores both.
        val rotaryBehavior = RotaryScrollableDefaults.behavior(scrollableState = listState)

        LaunchedEffect(listState) {
            snapshotFlow { listState.centerItemIndex }.collect {
                onCenterItemChanged(MenuListLayout.entryIndexAt(it) ?: -1)
            }
        }

        val rows = when (content) {
            null -> 0
            is MenuContent.Actions -> content.items.size
            is MenuContent.Custom -> content.list.items.size
        }
        val backToTop = rememberBackToTop(listState)
        val header = when (content) {
            null -> null
            is MenuContent.Actions -> MenuHeader.ACTIONS
            is MenuContent.Custom -> MenuHeader.forList(content.list.listId)
        }

        when {
            content == null -> LoadingBars(theme.accent, Modifier.align(Alignment.Center))
            content is MenuContent.Custom && MenuListLayout.isOnlyMessage(
                    content.list.items.map { it.listItem.entryId }) -> MenuEmptyState(
                    header = header,
                    // The phone's own wording, which already says what to do about it ("add them
                    // in the phone app settings") - a hint of the watch's own repeated it.
                    message = content.list.items.first().listItem.entryTitle,
                    theme = theme)
            else -> ScalingLazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    state = listState,
                    contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 30.dp, bottom = 26.dp),
                    verticalArrangement = Arrangement.spacedBy(theme.spacing),
                    scalingParams = CurvedListScaling,
                    rotaryScrollableBehavior = rotaryBehavior
            ) {
                // Always present, even for a list this build cannot name, so the rows stay where
                // MenuListLayout says they are: an untitled list gets an empty heading slot.
                item(key = "header") { MenuHeading(header, theme) }
                when (content) {
                    is MenuContent.Actions -> {
                        itemsIndexed(content.items) { index, action ->
                            ActionRow(
                                    action = action,
                                    theme = theme,
                                    onClick = if (alwaysPickCenter) onCenterConfirm
                                              else { { onActionClick(index) } }
                            )
                        }
                        item(key = "help") {
                            HelpRow(theme, if (alwaysPickCenter) onCenterConfirm else onHelpClick)
                        }
                    }
                    is MenuContent.Custom -> {
                        // A past search and something left unfinished are taken off their list by
                        // a long press. A playable search result uses the same gesture to append
                        // it to the phone player's queue; browsable rows are navigation targets
                        // and therefore do not offer either action.
                        val deletable = content.list.listId == CustomLists.SEARCH_HISTORY
                        val outputs = content.list.listId == CustomLists.AUDIO_OUTPUTS
                        val inUse = if (!outputs) null else MenuListLayout.outputInUse(
                                content.list.activeEntryId, content.list.items.map { it.listItem })

                        itemsIndexed(content.list.items) { _, item ->
                            if (item.listItem.entryId == CustomLists.SPECIAL_ITEM_ERROR) {
                                // An explanation among real rows (an empty folder under its "Up"
                                // row): drawn as text, so it is not mistaken for something to tap.
                                MenuMessageRow(item.listItem.entryTitle, theme)
                            } else {
                                val queueable = content.list.listId == CustomLists.SEARCH_RESULTS &&
                                        !LibraryEntry.isBrowsable(item.listItem.entryId)
                                CustomEntryRow(
                                        item = item,
                                        theme = theme,
                                        appIcon = outputs ||
                                                content.list.listId == CustomLists.OPEN_PLAYERS,
                                        chosen = if (outputs) item.listItem.entryId == inUse else null,
                                        onClick = if (alwaysPickCenter) onCenterConfirm
                                                  else { { onEntryClick(content.list.listId, item.listItem.entryId) } },
                                        onLongClick = if (deletable || queueable ||
                                                UnfinishedEntry.id(item.listItem.entryId) != null) {
                                            { onEntryLongClick(content.list.listId, item.listItem.entryId) }
                                        } else {
                                            null
                                        }
                                )
                            }
                        }
                        if (content.offersPairing) {
                            item(key = "pair") {
                                PairRow(theme, if (alwaysPickCenter) onCenterConfirm else onPairClick)
                            }
                        }
                    }
                }
                // After every entry: the crown's button confirms by place, and finds none here.
                if (WindowPieces.current.offersBackToTop(rows)) {
                    item(key = BACK_TO_TOP_KEY) { BackToTopRow(theme.accent, backToTop) }
                }
            }
        }

        // derivedStateOf: only recompose when the boolean flips, not on every
        // center-item change while scrolling. The heading or the first row centred is the list at
        // rest at its top, which is where the clock belongs.
        val clockVisible by remember {
            derivedStateOf { listState.centerItemIndex <= MenuListLayout.LEADING_ROWS }
        }
        CurvedClock(visible = clockVisible || content == null, list = listState)
        CurvedScrollIndicator(listState)
    }
}

/**
 * The list's heading: a small glyph in a disc of the theme's colour over the list's name - the
 * header the music apps on the watch put on a library page.
 */
@Composable
private fun MenuHeading(header: MenuHeader?, theme: WindowTheme) {
    if (header == null) {
        Spacer(Modifier.height(1.dp))
        return
    }
    if (header == MenuHeader.AUDIO_OUTPUTS) {
        QuestionHeading(stringResource(header.titleRes), theme)
        return
    }
    Row(
            modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 4.dp)
                    .semantics { heading() },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
                modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(theme.badge),
                contentAlignment = Alignment.Center
        ) {
            Icon(
                    painter = painterResource(header.iconRes),
                    contentDescription = null,
                    tint = theme.onBadge,
                    modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(8.dp))
        Text(
                modifier = Modifier.weight(1f, fill = false),
                text = stringResource(header.titleRes),
                color = theme.ink,
                fontFamily = LocalWatchUiFontFamily.current,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis)
    }
}

/** The heading of a list that asks for one answer: what it asks, in two lines and with no glyph,
 *  since the rows under it each have their own. */
@Composable
private fun QuestionHeading(title: String, theme: WindowTheme) {
    Box(
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp).semantics { heading() },
            contentAlignment = Alignment.Center
    ) {
        Text(
                modifier = Modifier.widthIn(max = QUESTION_WIDTH),
                text = title,
                color = theme.ink,
                fontFamily = LocalWatchUiFontFamily.current,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis)
    }
}

/** Narrow enough for the question to break in the middle instead of running across the glass. */
private val QUESTION_WIDTH = 124.dp

private val MenuHeader.iconRes: Int
    get() = when (this) {
        MenuHeader.ACTIONS -> com.svartifoss.snfell.common.R.drawable.action_open_menu
        MenuHeader.SHORTCUTS -> R.drawable.ic_playlist_play
        MenuHeader.SEARCH_RESULTS -> com.svartifoss.snfell.common.R.drawable.action_search
        MenuHeader.SEARCH_HISTORY, MenuHeader.RECENTLY_PLAYED -> R.drawable.ic_history
        MenuHeader.LIBRARY -> R.drawable.ic_album
        MenuHeader.OPEN_PLAYERS -> com.svartifoss.snfell.common.R.drawable.action_switch_player
        MenuHeader.AUDIO_OUTPUTS -> com.svartifoss.snfell.common.R.drawable.action_audio_output
        MenuHeader.UP_NEXT -> R.drawable.ic_queue_music
    }

private val MenuHeader.titleRes: Int
    get() = when (this) {
        MenuHeader.ACTIONS -> R.string.menu_header_actions
        MenuHeader.SHORTCUTS -> R.string.shortcuts_tile_title
        MenuHeader.SEARCH_RESULTS -> R.string.menu_header_search_results
        MenuHeader.SEARCH_HISTORY -> R.string.menu_header_search_history
        MenuHeader.LIBRARY -> R.string.menu_header_library
        MenuHeader.OPEN_PLAYERS -> R.string.menu_header_open_players
        MenuHeader.AUDIO_OUTPUTS -> R.string.menu_header_audio_outputs
        MenuHeader.UP_NEXT -> R.string.quick_action_up_next
        MenuHeader.RECENTLY_PLAYED -> R.string.queue_history_fallback
    }

/**
 * A list that holds only its explanation - no shortcuts yet, no results, no library - shown as a
 * message under the list's heading instead of as a row that looked tappable and did nothing.
 */
@Composable
private fun MenuEmptyState(header: MenuHeader?, message: String, theme: WindowTheme) {
    Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
    ) {
        MenuHeading(header, theme)
        Spacer(Modifier.height(6.dp))
        Text(
                text = message,
                color = theme.quietInk(.78f),
                fontFamily = LocalWatchUiFontFamily.current,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                maxLines = 6,
                overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun MenuMessageRow(text: String, theme: WindowTheme) {
    Text(
            text = text,
            color = theme.quietInk(.6f),
            fontFamily = LocalWatchUiFontFamily.current,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp))
}

/**
 * Whether this row leads with genuine cover art, which is the only thing grown to fill the pill.
 *
 * Reads [ButtonAction.isCoverArt] rather than `!iconTintable`, which is what it used to do and got
 * wrong in one specific, very visible way: an app-launcher icon is full-colour and therefore
 * untintable too, so "Play YT Music" was blown up to the same size as an album cover and became
 * the largest thing on the row - a solid brand mark filling a 40dp circle, next to rows where that
 * circle holds actual artwork. `isCoverArt` is the flag the phone already sets for exactly this
 * distinction ("never a generic app-launcher icon"), and the quick panel has always used it.
 *
 * So there are three sizes here, not two: real cover art fills the pill, an app icon sits at
 * [APP_ICON_SIZE] keeping its own colours, and a monochrome template glyph keeps the glyph size -
 * a tintable glyph blown up to cover size reads as a rendering mistake, not as a bigger icon.
 */
private val ButtonAction.leadsWithArtwork: Boolean
    get() = icon != null && isCoverArt

/**
 * Whether this row leads with an app-launcher icon: full-colour, so not a template glyph, but not
 * cover art either. Drawn smaller than a cover the way a launcher list does - the row is read by
 * its label, and the icon is there to confirm the choice rather than to be the choice.
 */
private val ButtonAction.leadsWithAppIcon: Boolean
    get() = icon != null && !isCoverArt && !iconTintable

/** Kept in step with `MainActivity.APP_ICON_DP`: the quick panel lists the same actions as this
 *  menu, so an app icon that differed between them would read as a bug in one of them. */
private val APP_ICON_SIZE = 26.dp

/** Monochrome template glyphs, unchanged - they were never the thing that looked wrong. */
private val GLYPH_SIZE = 30.dp

@Composable
private fun ActionRow(action: ButtonAction, theme: WindowTheme, onClick: () -> Unit) {
    val ink = theme.inkOn(theme.row)
    Row(
            modifier = Modifier
                    .fillMaxWidth()
                    .windowRow(theme)
                    .clickable(onClick = onClick)
                    // Artwork rows trade padding for cover: the pill keeps the same height either
                    // way, the cover just uses more of it. Glyph rows keep the wider inset, since a
                    // monochrome template icon blown up to fill the pill reads as a mistake.
                    .heightIn(min = LIST_ROW_HEIGHT)
                    .padding(
                            start = if (action.leadsWithArtwork) theme.coverStart else theme.textInset,
                            end = theme.textInset,
                            top = QUEUE_ARTWORK_INSET,
                            bottom = QUEUE_ARTWORK_INSET),
            verticalAlignment = Alignment.CenterVertically
    ) {
        val icon = remember(action.icon) { action.icon?.toImageBitmapOrNull() }
        val titleColor = if (action.possible) ink else ink.copy(alpha = SUBTITLE_ALPHA)
        if (icon != null) {
            // Genuine cover art (e.g. a streaming shortcut's fetched artwork) gets the theme's
            // cover cut + center-crop the custom-list rows use, so a rectangular or square
            // thumbnail sits fully inside it instead of showing as a raw square. App icons and
            // monochrome glyphs stay small and unclipped - see leadsWithArtwork.
            val isArtwork = action.leadsWithArtwork
            Image(
                    bitmap = icon,
                    contentDescription = null,
                    contentScale = if (isArtwork) ContentScale.Crop else ContentScale.Fit,
                    // A template glyph is a stencil: it takes the row's ink, or it would stay
                    // white on a light theme's pale rows.
                    colorFilter = if (!isArtwork && action.iconTintable) {
                        ColorFilter.tint(theme.iconInkOn(theme.row, action.iconInk))
                    } else null,
                    modifier = if (isArtwork) {
                        Modifier.size(listRowArtworkSize(LIST_ROW_HEIGHT)).clip(theme.coverShape)
                    } else {
                        // No circular clip for either: an app icon already carries its own shape
                        // (and its own background), so cropping it to a circle would cut the
                        // corners off a squircle rather than tidy it up.
                        Modifier.size(if (action.leadsWithAppIcon) APP_ICON_SIZE else GLYPH_SIZE)
                    }
            )
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            // Ellipsis, not marquee: several rows animating at once re-runs layout every frame and
            // makes list scrolling stutter on watch hardware (see the queue's QueueRow).
            Text(
                    text = action.title.orEmpty(),
                    color = titleColor,
                    fontFamily = LocalWatchUiFontFamily.current,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
            )
            // A playlist entry says which service it is from, as the same playlist does in the
            // shortcut list - the phone sends it for exactly those entries.
            val subtitle = action.shortcutSubtitle?.takeIf { it.isNotBlank() }
                    ?: if (action.possible) null else stringResource(R.string.like_not_offered)
            subtitle?.let {
                Text(
                        text = subtitle,
                        color = theme.quietInkOn(theme.row, SUBTITLE_ALPHA),
                        fontFamily = LocalWatchUiFontFamily.current,
                        fontSize = 12.sp,
                        // The name of an app. Only the reason a like is missing is a sentence.
                        maxLines = if (action.possible) 1 else 2,
                        overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HelpRow(theme: WindowTheme, onClick: () -> Unit) {
    val context = LocalContext.current
    val title = stringResource(R.string.hint_title)
    ActionRow(
            remember(context, title) {
                ButtonAction("help", AppCompatResources.getDrawable(context, R.drawable.ic_help), title)
            }, theme, onClick)
}

/** Under the outputs the phone knows, the way to one it does not: outlined, because it is an offer
 *  and not one more place the sound can go. */
@Composable
private fun PairRow(theme: WindowTheme, onClick: () -> Unit) {
    val skin = theme.outlinedRow
    val ink = theme.inkOn(skin)
    Row(
            modifier = Modifier
                    .fillMaxWidth()
                    .windowRow(theme, skin)
                    .clickable(onClick = onClick)
                    .heightIn(min = LIST_ROW_HEIGHT)
                    .padding(
                            horizontal = theme.textInset,
                            vertical = QUEUE_ARTWORK_INSET),
            verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(GLYPH_SIZE), contentAlignment = Alignment.Center) {
            Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = null,
                    tint = ink,
                    modifier = Modifier.size(APP_ICON_SIZE))
        }
        Spacer(Modifier.width(10.dp))
        Text(
                modifier = Modifier.weight(1f),
                text = stringResource(R.string.audio_output_pair),
                color = ink,
                fontFamily = LocalWatchUiFontFamily.current,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CustomEntryRow(
        item: CustomListItemWithIcon,
        theme: WindowTheme,
        /** The picture is an app's own mark, not a cover: it is drawn as an [ActionRow] draws one,
         *  and never fills the row. */
        appIcon: Boolean,
        /** In a list that is a single choice, whether this row is it. Null in every other one. */
        chosen: Boolean? = null,
        onClick: () -> Unit,
        onLongClick: (() -> Unit)? = null
) {
    val skin = if (chosen == true) theme.chosenRow else theme.row
    val title = item.listItem.entryTitle
    val subtitle = item.listItem.entrySubtitle.takeIf { item.listItem.hasEntrySubtitle() }
    val icon: Bitmap? = item.icon
    val coverStyle = theme.coverStyle
    // Only a row that actually has a thumbnail can be cover-filled; the rest keep the plain pill,
    // which matters because shortcut artwork is opt-in and most entries have none.
    val cover = if (coverStyle.isCover && !appIcon) icon else null
    val coverImage = rememberCoverImage(cover, coverStyle)
    val showsThumbnail = icon != null && (coverImage == null || coverStyle.coverKeepsThumbnail)
    val outline = theme.appearance.outline
    // A row filled with its cover is written over the cover's own shade.
    val ink = if (coverImage != null) theme.inkOnCover else theme.inkOn(skin)
    Row(
            modifier = Modifier
                    .fillMaxWidth()
                    .then(if (chosen == null) Modifier else Modifier.semantics { selected = chosen })
                    .windowRow(theme, skin, cover = if (coverImage != null) {
                        Modifier.coverFill(
                                coverImage,
                                remember(outline) { QueueOutlineShape(outline) },
                                coverScrimFor(coverStyle, theme.accent))
                    } else {
                        Modifier
                    })
                    .combinedClickable(
                            onClick = onClick,
                            onLongClick = onLongClick
                    )
                    // Custom-list rows always lead with real cover art, so they always trade the
                    // wider inset for a larger thumbnail - see ActionRow for the glyph case.
                    .heightIn(min = LIST_ROW_HEIGHT)
                    .padding(
                            start = if (showsThumbnail && !appIcon) theme.coverStart else theme.textInset,
                            end = theme.textInset,
                            top = QUEUE_ARTWORK_INSET,
                            bottom = QUEUE_ARTWORK_INSET),
            verticalAlignment = Alignment.CenterVertically
    ) {
        icon?.takeIf { showsThumbnail }?.let { thumbnail ->
            Image(
                    bitmap = thumbnail.asImageBitmap(),
                    contentDescription = null,
                    // The theme's cover cut + center-crop, so album/cover thumbnails sit fully
                    // inside it and a rectangular source fills it without letterbox bars.
                    contentScale = if (appIcon) ContentScale.Fit else ContentScale.Crop,
                    colorFilter = if (appIcon && item.listItem.entryIconTintable) {
                        ColorFilter.tint(ink)
                    } else {
                        null
                    },
                    modifier = if (appIcon) {
                        Modifier.size(
                                if (item.listItem.entryIconTintable) GLYPH_SIZE else APP_ICON_SIZE)
                    } else {
                        Modifier.size(listRowArtworkSize(LIST_ROW_HEIGHT)).clip(theme.coverShape)
                    }
            )
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                    text = title,
                    color = ink,
                    fontFamily = LocalWatchUiFontFamily.current,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                        text = subtitle,
                        color = if (coverImage != null) ink.copy(alpha = SUBTITLE_ALPHA)
                                else theme.quietInkOn(skin, SUBTITLE_ALPHA),
                        fontFamily = LocalWatchUiFontFamily.current,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Converts the phone-sent icon Drawable for Compose. Null if the drawable can't be rasterized. */
private fun Drawable.toImageBitmapOrNull(): ImageBitmap? {
    (this as? BitmapDrawable)?.bitmap?.let { return it.asImageBitmap() }

    val width = intrinsicWidth
    val height = intrinsicHeight
    if (width <= 0 || height <= 0) {
        return null
    }

    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    setBounds(0, 0, width, height)
    draw(canvas)
    return bitmap.asImageBitmap()
}
