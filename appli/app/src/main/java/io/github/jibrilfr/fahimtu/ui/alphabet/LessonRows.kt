package io.github.jibrilfr.fahimtu.ui.alphabet

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.LocalBottomPadding
import io.github.jibrilfr.fahimtu.ui.components.TILE_SPACING
import io.github.jibrilfr.fahimtu.ui.components.TileShape
import io.github.jibrilfr.fahimtu.ui.components.isBlurEnabled
import io.github.jibrilfr.fahimtu.ui.components.isLargeFont
import io.github.jibrilfr.fahimtu.ui.pluralText
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors
import kotlin.math.roundToInt

/** Remembers where a row is, without recomposing. */
private class RowBounds {
    var rect: Rect? = null
}

/**
 * A stage: a header that is touched to expand or collapse it (« Étape 1 · Les 28 lettres · 3/13 »), then its
 * lessons, in grouped rows like the settings.
 */
@Composable
internal fun StageBlock(
    stage: Stage,
    doneLessons: Set<String>,
    nextLesson: Lesson?,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    hiddenLessonKey: String?,
    openMenu: (Lesson, LessonState, Rect) -> Unit,
    toggleDone: (Lesson) -> Unit
) {
    val c = MaterialTheme.colorScheme
    val success = LocalAppColors.current.success
    val doneCount = stage.lessons.count { it.key in doneLessons }
    val total = stage.lessons.size
    val finished = doneCount == total
    val rotation by animateFloatAsState(if (expanded) 180f else 0f, label = "fleche")
    val description = pluralText(R.plurals.cd_alphabet_stage, doneCount, stage.number, stage.title, doneCount, total)
    val expansionState = stringResource(if (expanded) R.string.cd_alphabet_stage_expanded else R.string.cd_alphabet_stage_collapsed)
    val expansionAction = stringResource(if (expanded) R.string.cd_alphabet_stage_collapse else R.string.cd_alphabet_stage_expand)
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onToggleExpand)
                .clearAndSetSemantics {
                    heading()
                    contentDescription = description
                    stateDescription = expansionState
                    role = Role.Button
                    onClick(label = expansionAction) {
                        onToggleExpand()
                        true
                    }
                }
                .padding(start = 4.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.alphabet_stage_header, stage.number, stage.title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            if (finished) {
                Icon(Icons.Rounded.CheckCircle, null, tint = success, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text("$doneCount/$total", style = MaterialTheme.typography.bodyMedium, color = if (finished) success else c.onSurfaceVariant)
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Rounded.ExpandMore, null, tint = c.onSurfaceVariant, modifier = Modifier.rotate(rotation))
        }
        AnimatedVisibility(expanded, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column(
                Modifier.fillMaxWidth().padding(top = 4.dp).clip(RoundedCornerShape(24.dp)),
                verticalArrangement = Arrangement.spacedBy(TILE_SPACING)
            ) {
                stage.lessons.forEach { lesson ->
                    val state = when {
                        lesson.key in doneLessons -> LessonState.DONE
                        lesson.key == nextLesson?.key -> LessonState.NOW
                        else -> LessonState.UPCOMING
                    }
                    LessonRow(lesson, state, hidden = hiddenLessonKey == lesson.key, openMenu = openMenu, toggleDone = toggleDone)
                }
            }
        }
    }
}

/**
 * The row of a lesson. Touching opens it; a long press opens the small menu « Marquer comme faite » or
 * « Marquer à refaire » (the same action is offered to TalkBack). [hidden]: the row is lifted by the menu.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LessonRow(
    lesson: Lesson,
    state: LessonState,
    hidden: Boolean,
    openMenu: (Lesson, LessonState, Rect) -> Unit,
    toggleDone: (Lesson) -> Unit
) {
    val ctx = LocalAppContext.current
    val bounds = remember { RowBounds() }
    val open = { ctx.nav.open(lesson.screen) }
    val longPress = {
        bounds.rect?.let { openMenu(lesson, state, it) }
        Unit
    }
    val action = stringResource(menuLabel(state == LessonState.DONE))
    val description = stringResource(R.string.cd_alphabet_lesson_row, lesson.number, lesson.description, stringResource(state.labelRes))
    val openLabel = stringResource(R.string.cd_alphabet_open_lesson)
    Box(
        Modifier.fillMaxWidth()
            .onGloballyPositioned { bounds.rect = it.boundsInWindow() }
            .graphicsLayer { alpha = if (hidden) 0f else 1f }
            .clip(TileShape)
            .combinedClickable(onClick = open, onLongClick = longPress, onLongClickLabel = action)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick(label = openLabel) {
                    open()
                    true
                }
                onLongClick(label = action) {
                    longPress()
                    true
                }
                customActions = listOf(
                    CustomAccessibilityAction(action) {
                        toggleDone(lesson)
                        true
                    }
                )
            }
    ) {
        LessonRowContent(lesson, state, TileShape)
    }
}

@StringRes
private fun menuLabel(done: Boolean) = if (done) R.string.alphabet_mark_to_redo else R.string.alphabet_mark_done

/** The drawing of a row: number in a circle, letters and names, state on the right. The next lesson is highlighted. */
@Composable
private fun LessonRowContent(lesson: Lesson, state: LessonState, shape: Shape) {
    val c = MaterialTheme.colorScheme
    val success = LocalAppColors.current.success
    val highlighted = state == LessonState.NOW
    val textColor = if (highlighted) c.onPrimaryContainer else c.onSurface
    val secondaryTextColor = if (highlighted) c.onPrimaryContainer else c.onSurfaceVariant
    Row(
        Modifier.fillMaxWidth().clip(shape).background(if (highlighted) c.primaryContainer else c.surfaceContainerLow)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val (circleColor, circleTextColor) = when (state) {
            LessonState.DONE -> success.copy(alpha = 0.18f) to success
            LessonState.NOW -> c.primary to c.onPrimary
            LessonState.UPCOMING -> c.surfaceContainerHighest to c.onSurfaceVariant
        }
        // In a large font, the circle widens instead of cutting the number.
        Box(
            Modifier.widthIn(min = 32.dp).heightIn(min = 32.dp).clip(CircleShape).background(circleColor).padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("${lesson.number}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = circleTextColor)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            if (lesson.arabicTitle) {
                ArabicText(lesson.title, size = 26f, color = textColor, textAlign = TextAlign.Left, lineHeightFactor = 1.6f)
            } else {
                Text(lesson.title, style = MaterialTheme.typography.titleSmall, color = textColor)
            }
            lesson.subtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = secondaryTextColor) }
            lesson.preview?.let { ArabicText(it, size = 22f, color = textColor, textAlign = TextAlign.Left, lineHeightFactor = 1.7f) }
        }
        Spacer(Modifier.width(12.dp))
        when (state) {
            LessonState.DONE -> Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CheckCircle, null, tint = success, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(state.labelRes), style = MaterialTheme.typography.labelLarge, color = success)
            }

            LessonState.NOW -> Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.PlayArrow, null, tint = c.onPrimaryContainer, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(2.dp))
                // « À faire maintenant » wraps onto two lines rather than squeezing the letter names.
                Text(
                    stringResource(state.labelRes),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = c.onPrimaryContainer,
                    textAlign = TextAlign.End,
                    modifier = Modifier.widthIn(max = if (isLargeFont()) 136.dp else 84.dp)
                )
            }

            LessonState.UPCOMING -> Text(
                stringResource(state.labelRes),
                style = MaterialTheme.typography.labelLarge,
                color = c.onSurfaceVariant
            )
        }
    }
}

/**
 * The long press, like on an icon of the Android home screen: the whole rest of the screen gets blurred,
 * the lesson row stays sharp and lifts a little, and a small menu opens just below it (above if there is not
 * enough room). Touching elsewhere or going back closes it.
 */
@Composable
internal fun LessonLongPressMenu(
    request: LessonMenuRequest,
    origin: Offset,
    hazeState: HazeState,
    onClose: () -> Unit,
    onToggleCompletion: () -> Unit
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
    val closeMenu = stringResource(R.string.cd_common_close_menu)
    // A single full-screen box holds the veil and the lifted row with its menu, drawn on top of each other.
    Box(Modifier.fillMaxSize()) {
        // The veil: blurred (or simply darkened if the blur is off). Touching it closes the menu.
        Box(
            Modifier.fillMaxSize()
                .graphicsLayer { alpha = appearance.value.coerceIn(0f, 1f) }
                .then(
                    if (withBlur) {
                        Modifier.hazeBlur(input = HazeInput.Sources(hazeState), style = style)
                    } else {
                        Modifier.background(
                            c.scrim.copy(alpha = 0.32f)
                        )
                    }
                )
                .pointerInput(Unit) { detectTapGestures { onClose() } }
                .clearAndSetSemantics {
                    contentDescription = closeMenu
                    onClick {
                        onClose()
                        true
                    }
                }
        )
        val bounds = request.bounds.translate(-origin)
        val bottomMargin = LocalBottomPadding.current
        val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val done = request.state == LessonState.DONE
        var below by remember { mutableStateOf(true) }
        Layout(
            content = {
                // The row, sharp, lifted: a little larger (the row is wide: barely), with a shadow.
                Box(
                    Modifier
                        .graphicsLayer {
                            val a = appearance.value
                            val scale = 1f + 0.03f * a
                            scaleX = scale
                            scaleY = scale
                            shadowElevation = 14.dp.toPx() * a.coerceIn(0f, 1f)
                            shape = RoundedCornerShape(20.dp)
                            clip = true
                        }
                        // Opaque background under the row: otherwise the shadow shows through, as a darker frame around a
                        // light rectangle.
                        .background(c.background)
                        .pointerInput(Unit) { detectTapGestures { onClose() } }
                ) { LessonRowContent(request.lesson, request.state, RoundedCornerShape(20.dp)) }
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
                    Row(
                        Modifier.clickable(onClick = onToggleCompletion).padding(start = 16.dp, end = 20.dp, top = 14.dp, bottom = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(if (done) Icons.Rounded.Replay else Icons.Rounded.CheckCircle, null, tint = c.primary)
                        Spacer(Modifier.width(12.dp))
                        Text(stringResource(menuLabel(done)), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        ) { measurables, constraints ->
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            val tile = measurables[0].measure(
                Constraints.fixed(bounds.width.roundToInt().coerceAtLeast(0), bounds.height.roundToInt().coerceAtLeast(0))
            )
            val margin = 16.dp.roundToPx()
            val gap = 10.dp.roundToPx()
            val menuPlaceable = measurables[1].measure(Constraints(maxWidth = (width - 2 * margin).coerceAtLeast(0)))
            layout(width, height) {
                tile.place(bounds.left.roundToInt(), bounds.top.roundToInt())
                // Just below the tile; above it if the menu would go under the bottom bars.
                val yBelow = bounds.bottom.roundToInt() + gap
                val fitsBelow = yBelow + menuPlaceable.height <= height - bottomMargin.roundToPx()
                val y = if (fitsBelow) yBelow else (bounds.top.roundToInt() - gap - menuPlaceable.height).coerceAtLeast(top.roundToPx())
                val x = bounds.left.roundToInt().coerceIn(margin, (width - margin - menuPlaceable.width).coerceAtLeast(margin))
                below = fitsBelow
                menuPlaceable.place(x, y)
            }
        }
    }
}
