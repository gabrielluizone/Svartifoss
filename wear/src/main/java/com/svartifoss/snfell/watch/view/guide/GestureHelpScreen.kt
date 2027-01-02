package com.svartifoss.snfell.watch.view.guide

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.foundation.rotary.RotaryScrollableDefaults
import androidx.wear.compose.material3.SwipeToDismissBox
import androidx.wear.compose.material3.Text
import com.svartifoss.snfell.R
import com.svartifoss.snfell.watch.theme.LocalWatchUiFontFamily
import com.svartifoss.snfell.watch.view.compose.CurvedClock
import com.svartifoss.snfell.watch.view.compose.CurvedListScaling
import com.svartifoss.snfell.watch.util.WindowPieces
import com.svartifoss.snfell.watch.view.compose.BACK_TO_TOP_KEY
import com.svartifoss.snfell.watch.view.compose.BackToTopRow
import com.svartifoss.snfell.watch.view.compose.CurvedScrollIndicator
import com.svartifoss.snfell.watch.view.compose.rememberBackToTop
import com.svartifoss.snfell.watch.view.panel.WindowSurface
import com.svartifoss.snfell.watch.view.panel.WindowTheme

/**
 * Every gesture this watch has and what each of them does now, with the drawings of the lesson.
 *
 * It only tells: the controls are chosen on the phone. So the rows are plain text and have no
 * surface of their own, which on every other list here means "tap me".
 */
@Composable
internal fun GestureHelpScreen(
        sections: List<GuidePage>, theme: WindowTheme, onDismiss: () -> Unit) {
    // Same guard as the queue screen: the system dismiss and the Compose gesture can both fire.
    var dismissed by remember { mutableStateOf(false) }
    SwipeToDismissBox(onDismissed = {
        if (!dismissed) { dismissed = true; onDismiss() }
    }) { isBackground ->
        if (isBackground) return@SwipeToDismissBox
        val listState = rememberScalingLazyListState(initialCenterItemIndex = 0)
        val backToTop = rememberBackToTop(listState)
        WindowSurface(theme) {
            ScalingLazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    state = listState,
                    contentPadding = PaddingValues(
                            start = 14.dp, end = 14.dp, top = 32.dp, bottom = 34.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    scalingParams = CurvedListScaling,
                    rotaryScrollableBehavior = RotaryScrollableDefaults.behavior(
                            scrollableState = listState)
            ) {
                item {
                    HelpText(stringResource(R.string.hint_title), 15f, theme.ink, FontWeight.Bold,
                            Modifier.semantics { heading() })
                }
                sections.forEach { section ->
                    item {
                        HelpText(section.title, 12f, theme.accent, FontWeight.Bold,
                                Modifier.padding(top = 8.dp).semantics { heading() })
                    }
                    items(section.lines) { HelpRow(it, theme) }
                    section.note?.let { note ->
                        item { HelpText(note, 12f, theme.ink.copy(alpha = .75f)) }
                    }
                }
                item {
                    HelpText(stringResource(R.string.guide_change_on_phone), 11f,
                            theme.ink.copy(alpha = .6f), modifier = Modifier.padding(top = 8.dp))
                }
                if (WindowPieces.current.offersBackToTop(sections.sumOf { it.lines.size })) {
                    item(key = BACK_TO_TOP_KEY) { BackToTopRow(theme.accent, backToTop) }
                }
            }
            // The clock sits where the rows pass at the top, so it shows with the list at rest.
            val clockVisible by remember { derivedStateOf { listState.centerItemIndex <= 1 } }
            CurvedClock(visible = clockVisible, list = listState)
            CurvedScrollIndicator(listState)
        }
    }
}

@Composable
private fun HelpRow(line: GuideLine, theme: WindowTheme) = Row(
        Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp)
                .clearAndSetSemantics { contentDescription = line.spoken },
        verticalAlignment = Alignment.CenterVertically
) {
    GestureDrawing(line, theme.accentOnBlack, 30.dp)
    Spacer(Modifier.width(10.dp))
    Column(Modifier.weight(1f)) {
        Text(
                text = line.action,
                color = theme.ink,
                fontFamily = LocalWatchUiFontFamily.current,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp)
        Text(
                text = line.gesture,
                color = theme.ink.copy(alpha = .65f),
                fontFamily = LocalWatchUiFontFamily.current,
                fontSize = 11.sp)
    }
}

@Composable
private fun HelpText(
        text: String, size: Float, color: Color, weight: FontWeight? = null,
        modifier: Modifier = Modifier
) = Text(
        text = text,
        color = color,
        fontFamily = LocalWatchUiFontFamily.current,
        fontWeight = weight,
        fontSize = size.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).then(modifier))
