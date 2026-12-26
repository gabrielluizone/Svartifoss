package com.svartifoss.snfell.watch.view.guide

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.Text
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.GestureFigure
import com.svartifoss.snfell.watch.theme.LocalWatchUiFontFamily
import com.svartifoss.snfell.watch.view.compose.FitText

private val SCRIM = Color(0xF5000000)

/** Up to this many gestures, each says in words how it is made. With more, the drawing says it. */
private const val NAMED_LINES = 3

/** The heights of a line's text while the font size is the system's default. */
private val NAMED_TEXT = 27.dp
private val PLAIN_TEXT = 15.dp

private val FIGURE = 20.dp
private val LINE_GAP = 2.dp

/**
 * The first-run lesson: one short page for each place of the player.
 *
 * Laid out for a 192dp round watch first, where Google's reviewers look at it and where it was once
 * cut off. The dots, the title and the buttons keep to the width of the glass at their own height,
 * and the page gets everything between them. Its text follows the system's font size for as long as
 * the page has room and then stops growing, so nothing is ever cut.
 */
@Composable
internal fun GestureLesson(
        pages: List<GuidePage>,
        index: Int,
        accent: Color,
        /** The system's question about notifications comes after the last page. */
        asksNext: Boolean,
        onSkip: () -> Unit,
        onBack: () -> Unit,
        onNext: () -> Unit
) {
    val page = pages.getOrNull(index) ?: return
    BoxWithConstraints(
            // The player below must not hear a touch, and a curious tap must not end the lesson.
            Modifier.fillMaxSize().background(SCRIM).pointerInput(Unit) { detectTapGestures { } },
            contentAlignment = Alignment.TopCenter
    ) {
        val screen = maxWidth
        Column(
                Modifier.fillMaxSize().padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PageDots(index, pages.size, accent)
            Spacer(Modifier.height(4.dp))
            val position = "${index + 1} / ${pages.size}"
            FitText(
                    text = page.title,
                    maxSize = 14.sp,
                    minSize = 11.sp,
                    maxLines = 1,
                    color = accent,
                    fontFamily = LocalWatchUiFontFamily.current,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(screen * .6f).semantics {
                        heading()
                        liveRegion = LiveRegionMode.Polite
                        contentDescription = "${page.title}, $position"
                    })
            Box(
                    Modifier.weight(1f).width(screen * .78f).padding(vertical = 2.dp),
                    contentAlignment = Alignment.Center
            ) {
                if (page.lines.isNotEmpty()) {
                    LessonLines(page.lines, accent)
                } else {
                    FitText(
                            text = page.note.orEmpty(),
                            maxSize = 13.sp,
                            minSize = 10.sp,
                            maxLines = Int.MAX_VALUE,
                            color = Color.White.copy(alpha = .85f),
                            fontFamily = LocalWatchUiFontFamily.current,
                            lineHeightRatio = 1.25f)
                }
            }
            Row(Modifier.width(screen * .65f)) {
                if (index == 0) {
                    LessonButton(R.string.hint_skip, filled = false, onSkip, Modifier.weight(1f))
                } else {
                    LessonButton(R.string.back_button, filled = false, onBack, Modifier.weight(1f))
                }
                val ends = index == pages.lastIndex && !asksNext
                LessonButton(
                        if (ends) R.string.hint_dismiss else R.string.hint_next,
                        filled = true, onNext, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PageDots(index: Int, count: Int, accent: Color) {
    Row(
            Modifier.height(5.dp).clearAndSetSemantics { },
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(count) { dot ->
            Box(Modifier
                    .size(width = if (dot == index) 12.dp else 5.dp, height = 5.dp)
                    .clip(CircleShape)
                    .background(if (dot == index) accent else Color.White.copy(alpha = .3f)))
        }
    }
}

@Composable
private fun LessonLines(lines: List<GuideLine>, accent: Color) = BoxWithConstraints(
        Modifier.fillMaxSize(), contentAlignment = Alignment.Center
) {
    val named = lines.size <= NAMED_LINES
    val density = LocalDensity.current
    val height = (maxHeight - LINE_GAP * (lines.size - 1)) / lines.size
    // The largest text that keeps every line on the page, up to the size the person asked for.
    val scale = minOf(density.fontScale, height / (if (named) NAMED_TEXT else PLAIN_TEXT))
            .coerceAtLeast(10f / 12f)
    CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
        Column(verticalArrangement = Arrangement.spacedBy(LINE_GAP)) {
            lines.forEach { line ->
                Row(
                        Modifier.clearAndSetSemantics { contentDescription = line.spoken },
                        verticalAlignment = Alignment.CenterVertically
                ) {
                    GestureDrawing(line, accent, min(FIGURE, height))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        LineText(line.action, 12f, Color.White, FontWeight.Medium)
                        if (named) LineText(line.gesture, 10f, Color.White.copy(alpha = .65f))
                    }
                }
            }
        }
    }
}

@Composable
private fun LineText(text: String, size: Float, color: Color, weight: FontWeight? = null) = FitText(
        text = text,
        maxSize = size.sp,
        minSize = 10.sp,
        maxLines = 1,
        color = color,
        fontFamily = LocalWatchUiFontFamily.current,
        fontWeight = weight,
        textAlign = TextAlign.Start)

/** What a screen reader says, since the drawing says nothing: "Left edge, Previous track". */
internal val GuideLine.spoken: String get() = "$gesture, $action"

@Composable
internal fun GestureDrawing(line: GuideLine, accent: Color, side: Dp) {
    val figure = remember { GestureFigure() }
    Canvas(Modifier.size(side)) {
        drawIntoCanvas {
            figure.draw(it.nativeCanvas, 0f, 0f, size.minDimension, line.place, line.press,
                    accent.toArgb(), showsPlayer = false)
        }
    }
}

/** 48dp to touch, drawn smaller so that the page above it can breathe. */
@Composable
private fun LessonButton(label: Int, filled: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Box(
            modifier.height(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center
    ) {
        Box(
                Modifier.fillMaxWidth().height(36.dp).clip(CircleShape)
                        .background(if (filled) Color.White.copy(alpha = .16f) else Color.Transparent),
                contentAlignment = Alignment.Center
        ) {
            FitText(
                    text = stringResource(label),
                    maxSize = 13.sp,
                    minSize = 10.sp,
                    maxLines = 1,
                    color = Color.White.copy(alpha = if (filled) 1f else .7f),
                    fontFamily = LocalWatchUiFontFamily.current,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp))
        }
    }
}
