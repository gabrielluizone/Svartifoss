package com.svartifoss.snfell.watch.view.guide

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.Brush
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
import com.svartifoss.snfell.watch.view.compose.CurvedScrollIndicator

/**
 * Every gesture this watch has and what each of them does now, with the drawings of the lesson.
 *
 * It only tells: the controls are chosen on the phone. So the rows are plain text and have no
 * surface of their own, which on every other list here means "tap me".
 */
@Composable
internal fun GestureHelpScreen(sections: List<GuidePage>, accent: Color, onDismiss: () -> Unit) {
    // Same guard as the queue screen: the system dismiss and the Compose gesture can both fire.
    var dismissed by remember { mutableStateOf(false) }
    SwipeToDismissBox(onDismissed = {
        if (!dismissed) { dismissed = true; onDismiss() }
    }) { isBackground ->
        if (isBackground) return@SwipeToDismissBox
        val listState = rememberScalingLazyListState(initialCenterItemIndex = 0)
        Box(Modifier.fillMaxSize().background(Color.Black).background(Brush.verticalGradient(
                0f to accent.copy(alpha = .20f), .45f to Color.Transparent))) {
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
                    HelpText(stringResource(R.string.hint_title), 15f, Color.White, FontWeight.Bold,
                            Modifier.semantics { heading() })
                }
                sections.forEach { section ->
                    item {
                        HelpText(section.title, 12f, accent, FontWeight.Bold,
                                Modifier.padding(top = 8.dp).semantics { heading() })
                    }
                    items(section.lines) { HelpRow(it, accent) }
                    section.note?.let { note ->
                        item { HelpText(note, 12f, Color.White.copy(alpha = .75f)) }
                    }
                }
                item {
                    HelpText(stringResource(R.string.guide_change_on_phone), 11f,
                            Color.White.copy(alpha = .6f), modifier = Modifier.padding(top = 8.dp))
                }
            }
            // The clock sits where the rows pass at the top, so it shows with the list at rest.
            val clockVisible by remember { derivedStateOf { listState.centerItemIndex <= 1 } }
            CurvedClock(visible = clockVisible)
            CurvedScrollIndicator(listState)
        }
    }
}

@Composable
private fun HelpRow(line: GuideLine, accent: Color) = Row(
        Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp)
                .clearAndSetSemantics { contentDescription = line.spoken },
        verticalAlignment = Alignment.CenterVertically
) {
    GestureDrawing(line, accent, 30.dp)
    Spacer(Modifier.width(10.dp))
    Column(Modifier.weight(1f)) {
        Text(
                text = line.action,
                color = Color.White,
                fontFamily = LocalWatchUiFontFamily.current,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp)
        Text(
                text = line.gesture,
                color = Color.White.copy(alpha = .65f),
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
