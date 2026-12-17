package io.github.jibrilfr.fahimtu.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties

/** Height of the small arrow that links the bubble to the touched choice. */
private val ARROW_HEIGHT = 7.dp

/**
 * A small explanation bubble, just below the element of the [BoxScope] where it is placed, over its whole width.
 * It is drawn above the screen (separate window): nothing moves below.
 *
 * [text] at `null` hides it. [pointer] places the arrow, from 0 (start edge) to 1 (end edge): for example the middle
 * of the touched choice in a selector. It stays until the next touch, anywhere (on the bubble as next to it), or
 * until back: that touch only closes it, it triggers nothing else. [onDismiss] then sets [text] back to `null`.
 * TalkBack reads the sentence when the bubble appears.
 */
@Composable
fun BoxScope.InfoBubble(text: String?, pointer: Float, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val visible = remember { MutableTransitionState(false) }
    visible.targetState = text != null
    // The last text stays shown while the bubble fades out.
    var lastText by remember { mutableStateOf("") }
    var lastPointer by remember { mutableFloatStateOf(0.5f) }
    if (text != null) {
        lastText = text
        lastPointer = pointer
    }
    var width by remember { mutableIntStateOf(0) }
    val gap = with(LocalDensity.current) { 2.dp.roundToPx() }

    Box(modifier.matchParentSize().onSizeChanged { width = it.width }) {
        if (width > 0 && (visible.currentState || visible.targetState)) {
            Popup(
                popupPositionProvider = remember(gap) { BelowAnchor(gap) },
                onDismissRequest = onDismiss,
                // "Focusable" window: a touch next to it or back close the bubble without triggering anything else.
                properties = PopupProperties(focusable = true)
            ) {
                AnimatedVisibility(
                    visibleState = visible,
                    enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { -it / 5 },
                    exit = fadeOut(tween(150)) + slideOutVertically(tween(150)) { -it / 8 }
                ) {
                    Bubble(lastText, lastPointer, with(LocalDensity.current) { width.toDp() }, onDismiss)
                }
            }
        }
    }
}

@Composable
private fun Bubble(text: String, pointer: Float, width: Dp, onDismiss: () -> Unit) {
    val background = MaterialTheme.colorScheme.inverseSurface
    val shape = RoundedCornerShape(14.dp)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Column(
        Modifier.width(width)
            // Touching the bubble closes it too.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
    ) {
        Canvas(Modifier.fillMaxWidth().height(ARROW_HEIGHT)) {
            val half = ARROW_HEIGHT.toPx()
            val f = if (rtl) 1f - pointer else pointer
            // The arrow does not go past the rounded corners.
            val x = (size.width * f).coerceIn(14.dp.toPx() + half, size.width - 14.dp.toPx() - half)
            val p = Path().apply {
                moveTo(x - half, size.height + 0.5f)
                lineTo(x, 0f)
                lineTo(x + half, size.height + 0.5f)
                close()
            }
            drawPath(p, background)
        }
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.inverseOnSurface,
            modifier = Modifier.fillMaxWidth().background(background, shape).padding(horizontal = 14.dp, vertical = 10.dp)
                .semantics { liveRegion = LiveRegionMode.Polite }
        )
    }
}

/** Places the bubble just below the anchor, aligned on its left edge, without leaving the screen. */
private class BelowAnchor(private val gap: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val x = anchorBounds.left.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
        val y = (anchorBounds.bottom + gap).coerceAtMost((windowSize.height - popupContentSize.height).coerceAtLeast(0))
        return IntOffset(x, y)
    }
}
