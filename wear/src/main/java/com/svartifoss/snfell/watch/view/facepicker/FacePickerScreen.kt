package com.svartifoss.snfell.watch.view.facepicker

import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.layout.heightIn
import com.svartifoss.snfell.watch.view.compose.CurvedListScaling
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.foundation.rotary.RotaryScrollableDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.SwipeToDismissBox
import androidx.wear.compose.material3.Text
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.ThemeSections
import com.svartifoss.snfell.watch.theme.LocalWatchUiFontFamily
import com.svartifoss.snfell.watch.view.compose.CurvedClock
import com.svartifoss.snfell.watch.util.WindowPieces
import com.svartifoss.snfell.watch.view.compose.BACK_TO_TOP_KEY
import com.svartifoss.snfell.watch.view.compose.BackToTopRow
import com.svartifoss.snfell.watch.view.compose.CurvedScrollIndicator
import com.svartifoss.snfell.watch.view.compose.rememberBackToTop
import com.svartifoss.snfell.watch.view.panel.WindowSurface
import com.svartifoss.snfell.watch.view.panel.WindowTheme
import com.svartifoss.snfell.watch.view.panel.windowRow

/**
 * On-watch face picker: change the now-playing face from the wrist instead of from the phone app.
 *
 * **Deliberately a vertical list, not a horizontal gallery.** The system's own watch-face picker
 * pages sideways, but a left-to-right drag is also Wear OS's global dismiss gesture, and a
 * horizontal pager here would have to fight it for every swipe - the failure mode being that the
 * user leaves the app when they meant to see the next face. Scrolling vertically leaves the dismiss
 * gesture completely untouched and gets rotary/bezel scrolling for free.
 *
 * The dismiss gesture is then handled rather than merely avoided: [SwipeToDismissBox] catches the
 * right-swipe and closes *this screen* back to the player, the same contract the queue and menu
 * screens use. Because the picker is its own Activity layered over MainActivity, that swipe can
 * never exit the app - which is precisely the risk of building it as an overlay inside the player.
 *
 * Three titled parts, in the order a hand reaches for them: the favorites, the user's own and
 * downloaded themes, and the built-in ones. What each shows, and when it needs the button that
 * brings more, is [FacePickerRows]. Holding a row makes that theme a favorite, or no longer one.
 */
@Composable
fun FacePickerScreen(
        sections: ThemeSections<WatchFaceOption>,
        /** The favorites as they are now; [sections] keeps the order the picker opened with. */
        favorites: List<String>,
        selectedFace: String,
        theme: WindowTheme,
        phoneConnected: Boolean,
        onSelect: (WatchFaceOption) -> Unit,
        onFavorite: (WatchFaceOption) -> Unit,
        onDismiss: () -> Unit
) {
    // Same guard as the queue screen: the system dismiss and the Compose gesture can both fire.
    var dismissed by remember { mutableStateOf(false) }
    SwipeToDismissBox(onDismissed = {
        if (!dismissed) { dismissed = true; onDismiss() }
    }) { isBackground ->
        if (!isBackground) {
            WindowSurface(theme) {
                FaceList(sections, favorites, selectedFace, theme, phoneConnected, onSelect, onFavorite)
            }
        }
    }
}

@Composable
private fun FaceList(
        sections: ThemeSections<WatchFaceOption>,
        favorites: List<String>,
        selectedFace: String,
        theme: WindowTheme,
        phoneConnected: Boolean,
        onSelect: (WatchFaceOption) -> Unit,
        onFavorite: (WatchFaceOption) -> Unit
) {
    val listState = rememberScalingLazyListState()

    var favoritesLimit by remember {
        mutableIntStateOf(FacePickerRows.openingLimit(
                sections.favorites, FacePickerRows.FAVORITES_FIRST, selectedFace))
    }
    var customLimit by remember {
        mutableIntStateOf(FacePickerRows.openingLimit(
                sections.custom, FacePickerRows.CUSTOM_FIRST, selectedFace))
    }
    val rows = remember(sections, favoritesLimit, customLimit) {
        FacePickerRows.build(sections, favoritesLimit, customLimit)
    }

    // Once, on opening. The rows that a button brings later must not move the list.
    LaunchedEffect(Unit) {
        FacePickerRows.openingRow(rows, selectedFace)?.let { listState.scrollToItem(it) }
    }

    val backToTop = rememberBackToTop(listState)
    Box(Modifier.fillMaxSize()) {
        ScalingLazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(
                        start = 8.dp, end = 8.dp, top = 32.dp, bottom = 30.dp),
                verticalArrangement = Arrangement.spacedBy(theme.spacing),
                // Same reason as the queue and menu screens: the no-rotary overload is a deprecated
                // shim whose legacy touch path breaks scrolling.
                scalingParams = CurvedListScaling,
                rotaryScrollableBehavior = RotaryScrollableDefaults.behavior(scrollableState = listState)
        ) {
            rows.forEach { row ->
                // Keyed, so the list stays on the rows it is showing when a button adds more.
                item(key = row.id) {
                    when (row) {
                        FacePickerRow.Title -> PickerHeader(
                                phoneConnected, showFavoriteHint = favorites.isEmpty(), theme)
                        is FacePickerRow.Heading -> SectionLabel(
                                stringResource(headingOf(row.section)), theme)
                        is FacePickerRow.Theme -> FaceRow(
                                option = row.option,
                                selected = row.option.key == selectedFace,
                                favorite = row.option.key in favorites,
                                theme = theme,
                                onSelect = onSelect,
                                // The phone keeps the favorites, so without it a star would only
                                // last until the next sync.
                                onFavorite = onFavorite.takeIf { phoneConnected })
                        is FacePickerRow.LoadMore -> LoadMoreRow(theme) {
                            when (row.section) {
                                FaceSection.FAVORITES -> favoritesLimit += FacePickerRows.STEP
                                else -> customLimit += FacePickerRows.STEP
                            }
                        }
                    }
                }
            }
            if (WindowPieces.current.offersBackToTop(rows.size)) {
                item(key = BACK_TO_TOP_KEY) { BackToTopRow(theme.accent, backToTop) }
            }
        }

        // The clock sits where the rows pass at the top, so it shows with the list at rest there.
        val clockVisible by remember { derivedStateOf { listState.centerItemIndex <= 1 } }
        CurvedClock(visible = clockVisible, list = listState)
        CurvedScrollIndicator(listState)
    }
}

private fun headingOf(section: FaceSection): Int = when (section) {
    FaceSection.FAVORITES -> R.string.quick_block_favorites
    FaceSection.CUSTOM -> R.string.face_picker_section_custom
    FaceSection.BUILT_IN -> R.string.face_picker_section_builtin
}

@Composable
private fun PickerHeader(phoneConnected: Boolean, showFavoriteHint: Boolean, theme: WindowTheme) {
    Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
                text = stringResource(R.string.face_picker_title),
                color = theme.ink,
                fontFamily = LocalWatchUiFontFamily.current,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
                maxLines = 1
        )
        // Stated up front rather than discovered later: with no phone the choice still applies
        // here, but the phone owns the setting and will re-assert its own on the next sync, so the
        // change is not durable until they reconnect.
        // With one, the same place says how to make a favorite until there is a first one, since
        // holding a row is not something a screen shows by itself.
        val note = when {
            !phoneConnected -> R.string.face_picker_offline
            showFavoriteHint -> R.string.face_picker_favorite_hint
            else -> null
        }
        if (note != null) {
            Spacer(Modifier.height(3.dp))
            Text(
                    text = stringResource(note),
                    color = theme.ink.copy(alpha = .55f),
                    fontFamily = LocalWatchUiFontFamily.current,
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String, theme: WindowTheme) {
    Text(
            text = text,
            color = theme.accent,
            fontFamily = LocalWatchUiFontFamily.current,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 2.dp)
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FaceRow(
        option: WatchFaceOption,
        selected: Boolean,
        favorite: Boolean,
        theme: WindowTheme,
        onSelect: (WatchFaceOption) -> Unit,
        /** Null where a favorite could not be kept. */
        onFavorite: ((WatchFaceOption) -> Unit)?
) {
    val label = option.customName ?: stringResource(option.labelRes)
    // The queue's rows, with the face in use marked in the theme's own colour. It used to be a
    // colour of this screen's, forced light and saturated: a mint that was nowhere else.
    val skin = if (selected) theme.markedRow else theme.row
    val onSurface = theme.inkOn(skin)
    Row(
            modifier = Modifier
                    .fillMaxWidth()
                    .windowRow(theme, skin)
                    .combinedClickable(
                            onClick = { onSelect(option) },
                            onLongClickLabel = stringResource(
                                    if (favorite) R.string.face_picker_favorite_remove
                                    else R.string.face_picker_favorite_add),
                            onLongClick = onFavorite?.let { change -> { change(option) } })
                    .semantics { this.selected = selected }
                    .heightIn(min = 46.dp)
                    .padding(horizontal = theme.textInset, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
                painter = painterResource(
                        if (favorite) com.svartifoss.snfell.common.R.drawable.ic_star
                        else R.drawable.ic_face_palette),
                contentDescription = if (favorite) {
                    stringResource(R.string.quick_block_favorites)
                } else {
                    null
                },
                tint = onSurface.copy(alpha = if (selected || favorite) .8f else .65f),
                modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                    text = label,
                    color = onSurface,
                    fontFamily = LocalWatchUiFontFamily.current,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
            )
            // A saved theme is a *look* layered on a built-in face, and the miniature can only show
            // the face underneath. Naming it stops the preview from reading as wrong.
            if (option.isCustomTheme) {
                Text(
                        text = stringResource(
                                R.string.face_picker_custom_base,
                                stringResource(faceLabelRes(option.baseFace))),
                        color = onSurface.copy(alpha = .6f),
                        fontFamily = LocalWatchUiFontFamily.current,
                        fontSize = 10.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (selected) {
            Spacer(Modifier.width(6.dp))
            Box(
                    modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(onSurface.copy(alpha = .7f))
            )
        }
    }
}

/** The rest of a long part, a few rows at a time. */
@Composable
private fun LoadMoreRow(theme: WindowTheme, onClick: () -> Unit) {
    Box(
            modifier = Modifier
                    .fillMaxWidth()
                    .windowRow(theme)
                    .clickable(onClick = onClick)
                    .heightIn(min = 46.dp)
                    .padding(horizontal = theme.textInset, vertical = 4.dp),
            contentAlignment = Alignment.Center
    ) {
        Text(
                text = stringResource(R.string.queue_load_more),
                color = theme.inkOn(theme.row),
                fontFamily = LocalWatchUiFontFamily.current,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun faceLabelRes(faceKey: String): Int =
        WatchFaceCatalog.labelFor(faceKey) ?: R.string.face_name_classic
