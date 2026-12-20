package io.github.jibrilfr.fahimtu.ui.quran

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.ui.components.TextSizeSlider
import kotlin.math.roundToInt

/** The size of the Quran text, Arabic and translation (decision of 19/12/2026): its own, changed with two fingers or a slider. */
object QuranTextSize {
    val RANGE = 0.7f..2f

    /** The size kept for a raw zoom: in steps of 5 %, so that the text is not laid out again on every pixel. */
    fun rounded(size: Float): Float = ((size * 20).roundToInt() / 20f).coerceIn(RANGE)
}

/**
 * Two fingers on the text change its size; one finger keeps scrolling and tapping as usual. [onChange] gives the new
 * size, only when it really changes, and the height of the point between the fingers (pixels).
 */
@Composable
internal fun Modifier.pinchTextSize(size: Float, onStart: (Float) -> Unit, onChange: (Float) -> Unit): Modifier {
    val currentSize by rememberUpdatedState(size)
    val currentOnStart by rememberUpdatedState(onStart)
    val currentOnChange by rememberUpdatedState(onChange)
    return pointerInput(Unit) {
        awaitEachGesture {
            // Seen before the list and the words: as soon as there are two fingers, they get nothing any more.
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var raw = 0f
            var sent = 0f
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.changes.count { it.pressed } >= 2) {
                    if (raw == 0f) {
                        raw = currentSize
                        sent = currentSize
                        event.calculateCentroid(useCurrent = true).takeIf { it.isSpecified }?.let { currentOnStart(it.y) }
                    }
                    raw = (raw * event.calculateZoom()).coerceIn(QuranTextSize.RANGE)
                    val rounded = QuranTextSize.rounded(raw)
                    if (rounded != sent) {
                        sent = rounded
                        currentOnChange(rounded)
                    }
                }
                if (raw != 0f) event.changes.forEach { it.consume() }
            } while (event.changes.any { it.pressed })
        }
    }
}

/** A point of the text that stays in place while the size changes: [fraction] of the item [index], at height [y]. */
internal data class TextSizeAnchor(val index: Int, val fraction: Float, val y: Float)

internal fun LazyListState.textSizeAnchorAt(y: Float): TextSizeAnchor? {
    val item = layoutInfo.visibleItemsInfo.firstOrNull { y < it.offset - layoutInfo.viewportStartOffset + it.size } ?: return null
    val top = item.offset - layoutInfo.viewportStartOffset
    return TextSizeAnchor(item.index, ((y - top) / item.size.coerceAtLeast(1)).coerceIn(0f, 1f), y)
}

/** Once the text has its new size: scrolls by what moved, so that the reader keeps the same line. */
internal suspend fun LazyListState.restore(anchor: TextSizeAnchor) {
    val item = layoutInfo.visibleItemsInfo.firstOrNull { it.index == anchor.index } ?: return
    scrollBy(item.offset - layoutInfo.viewportStartOffset + item.size * anchor.fraction - anchor.y)
}

/** The slider behind the « T » of the header: over the text, which changes size at the same time. */
@Composable
internal fun TextSizePanel(size: Float, onChange: (Float) -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier.fillMaxWidth().padding(horizontal = 12.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 6.dp
    ) {
        Column(Modifier.padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.quran_text_size_title, (size * 100).roundToInt()),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium
                )
                IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, stringResource(R.string.cd_common_close)) }
            }
            TextSizeSlider(size, QuranTextSize.RANGE, onChange, Modifier.padding(end = 12.dp))
            Text(
                stringResource(R.string.quran_text_size_pinch),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
