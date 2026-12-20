package io.github.jibrilfr.fahimtu.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import io.github.jibrilfr.fahimtu.R
import kotlin.math.roundToInt

/** Remembers where an element is in the window, without recomposing (to lift a card on long press). */
class WindowBounds {
    var rect: Rect? = null
}

/** A line of the menu of a long press. */
class LongPressAction(val label: String, val icon: ImageVector, val onClick: () -> Unit)

/**
 * The long press on a card, as on the Alphabet lessons (and the icons of Android's home screen): the rest of the
 * screen gets blurred ([blurSource]: the Haze source of the screen), the card stays sharp and lifts a little, and a
 * small menu ([actions]) opens just below it (above it if there is no room). Touching elsewhere closes it; so does
 * back (to be wired by the screen with a `BackHandler`).
 *
 * [bounds]: the place of the card in the window; [origin]: the place of the box that contains this menu.
 * [content] draws the card, identical to the real one.
 */
@Composable
fun LongPressMenu(
    bounds: Rect,
    origin: Offset,
    blurSource: HazeState,
    shape: Shape,
    actions: List<LongPressAction>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val c = MaterialTheme.colorScheme
    val appearance = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appearance.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)) }
    val withBlur = isBlurEnabled()
    val background = c.background
    val style = remember(background) {
        HazeBlurStyle {
            blurRadius(18.dp)
            backgroundColor(background)
            colorEffects(listOf(HazeColorEffect.tint(background.copy(alpha = 0.25f))))
        }
    }
    val place = bounds.translate(-origin)
    val bottomPadding = LocalBottomPadding.current
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    var below by remember { mutableStateOf(true) }
    val closeLabel = stringResource(R.string.cd_common_close_menu)
    Box(modifier.fillMaxSize()) {
        // The veil: blurred (or simply darkened if the blur is off). Touching it closes the menu.
        Box(
            Modifier.fillMaxSize()
                .graphicsLayer { alpha = appearance.value.coerceIn(0f, 1f) }
                .then(
                    if (withBlur) {
                        Modifier.hazeBlur(input = HazeInput.Sources(blurSource), style = style)
                    } else {
                        Modifier.background(c.scrim.copy(alpha = 0.32f))
                    }
                )
                .pointerInput(Unit) { detectTapGestures { onDismiss() } }
                .clearAndSetSemantics {
                    contentDescription = closeLabel
                    onClick {
                        onDismiss()
                        true
                    }
                }
        )
        Layout(
            content = {
                // The card, sharp and lifted: a little bigger, with a shadow.
                Box(
                    Modifier
                        .graphicsLayer {
                            val a = appearance.value
                            val scale = 1f + 0.04f * a
                            scaleX = scale
                            scaleY = scale
                            shadowElevation = 14.dp.toPx() * a.coerceIn(0f, 1f)
                            this.shape = shape
                            clip = true
                        }
                        // Opaque background under the card: otherwise the shadow shows through a translucent background.
                        .background(c.background)
                ) {
                    content()
                    // Over the card: it is only a picture of the real one, a touch closes the menu.
                    Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures { onDismiss() } })
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = c.surfaceContainerHigh,
                    shadowElevation = 6.dp,
                    modifier = Modifier.graphicsLayer {
                        val a = appearance.value.coerceIn(0f, 1f)
                        alpha = a
                        scaleX = 0.85f + 0.15f * a
                        scaleY = 0.85f + 0.15f * a
                        transformOrigin = TransformOrigin(0.1f, if (below) 0f else 1f)
                    }
                ) {
                    Column(Modifier.width(IntrinsicSize.Max)) {
                        actions.forEach { action ->
                            Row(
                                Modifier.fillMaxWidth().clickable(role = Role.Button) {
                                    onDismiss()
                                    action.onClick()
                                }.padding(start = 16.dp, end = 20.dp, top = 14.dp, bottom = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(action.icon, null, tint = c.primary)
                                Spacer(Modifier.width(12.dp))
                                Text(action.label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        ) { measurables, constraints ->
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            val card = measurables[0].measure(
                Constraints.fixed(place.width.roundToInt().coerceAtLeast(0), place.height.roundToInt().coerceAtLeast(0))
            )
            val margin = 16.dp.roundToPx()
            val gap = 10.dp.roundToPx()
            val menu = measurables[1].measure(Constraints(maxWidth = (width - 2 * margin).coerceAtLeast(0)))
            layout(width, height) {
                card.place(place.left.roundToInt(), place.top.roundToInt())
                // Just below the card; above it if the menu would go under the bottom bars; over it if it fills the screen.
                val yBelow = place.bottom.roundToInt() + gap
                val fitsBelow = yBelow + menu.height <= height - bottomPadding.roundToPx()
                val yAbove = place.top.roundToInt() - gap - menu.height
                val y = when {
                    fitsBelow -> yBelow
                    yAbove >= top.roundToPx() -> yAbove
                    else -> height - bottomPadding.roundToPx() - menu.height
                }
                val x = place.left.roundToInt().coerceIn(margin, (width - margin - menu.width).coerceAtLeast(margin))
                below = fitsBelow
                menu.place(x, y)
            }
        }
    }
}
