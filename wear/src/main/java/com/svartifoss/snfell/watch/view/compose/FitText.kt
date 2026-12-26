package com.svartifoss.snfell.watch.view.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.Text

/**
 * Text that gives up size before it gives up words.
 *
 * These lines were laid out for the English strings, and a translation routinely runs a third
 * longer - which on a round screen would otherwise mean an ellipsis in the one instruction that
 * matters. It steps down a point at a time until the text fits [maxLines] and the height it was
 * given, never below [minSize], and only then falls back to the ellipsis. Hidden until it settles,
 * so the too-large frames the layout pass measures to trigger each step are never drawn (the idiom
 * `FaceChrome`'s title shrink uses).
 */
@Composable
internal fun FitText(
        text: String,
        maxSize: TextUnit,
        minSize: TextUnit,
        maxLines: Int,
        color: Color,
        fontFamily: FontFamily,
        modifier: Modifier = Modifier,
        fontWeight: FontWeight? = null,
        letterSpacing: TextUnit = TextUnit.Unspecified,
        lineHeightRatio: Float = 1.2f,
        textAlign: TextAlign = TextAlign.Center
) {
    var size by remember(text, maxSize) { mutableFloatStateOf(maxSize.value) }
    var ready by remember(text, maxSize) { mutableStateOf(false) }
    Text(
            text = text,
            color = color,
            fontFamily = fontFamily,
            fontWeight = fontWeight,
            fontSize = size.sp,
            lineHeight = (size * lineHeightRatio).sp,
            letterSpacing = letterSpacing,
            textAlign = textAlign,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier.graphicsLayer { alpha = if (ready) 1f else 0f },
            onTextLayout = { result ->
                if (result.hasVisualOverflow && size > minSize.value) {
                    size = (size - 1f).coerceAtLeast(minSize.value)
                } else {
                    ready = true
                }
            })
}
