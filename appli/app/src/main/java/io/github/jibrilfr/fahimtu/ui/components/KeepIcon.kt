package io.github.jibrilfr.fahimtu.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned

/** Remembers where an element is on screen (its center, in window coordinates), without recomposing. */
class PositionMarker {
    var center: Offset? = null
}

@Composable
fun rememberPositionMarker(): PositionMarker = remember { PositionMarker() }

/** Writes the center of the element into [marker], in window coordinates. */
fun Modifier.trackPosition(marker: PositionMarker): Modifier = onGloballyPositioned { marker.center = it.boundsInWindow().center }

/**
 * The bookmark of "Keep": filled when the word is kept. It fills with a small bounce.
 * Pass a [marker] and give `marker.center` to `keepWord`: the word flies from there to the Words tab.
 */
@Composable
fun KeepIcon(
    kept: Boolean,
    description: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    marker: PositionMarker? = null
) {
    val scale = remember { Animatable(1f) }
    var before by remember { mutableStateOf(kept) }
    LaunchedEffect(kept) {
        if (kept && !before) {
            scale.snapTo(0.6f)
            scale.animateTo(1f, spring(dampingRatio = 0.3f, stiffness = 520f))
        }
        before = kept
    }
    Icon(
        if (kept) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
        description,
        modifier
            .then(if (marker != null) Modifier.trackPosition(marker) else Modifier)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            },
        tint = tint
    )
}
