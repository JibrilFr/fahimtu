package io.github.jibrilfr.fahimtu.ui.words

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.Reference
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.components.frostedGlass
import io.github.jibrilfr.fahimtu.ui.quran.PlaybackZone
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** Opacity of the word sheet: almost opaque (specification, §16), the text stays readable on any background. */
private const val SHEET_OPACITY = 0.92f

/**
 * The panel that rises from the bottom of the screen with the sheet of a word (specification, §7).
 * It is closed by pulling the handle down, by touching outside or with the back gesture.
 *
 * [covered]: another word sheet (or a screen) is open on top. The sheet stays in place, with its scroll position,
 * and reappears as it was when the one on top is closed; TalkBack does not read it meanwhile.
 */
@Composable
fun WordSheetPanel(
    wordId: Int,
    fromVerse: Reference?,
    blurState: HazeState?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    covered: Boolean = false
) {
    val ctx = LocalAppContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    // Opened from the Quran: first a reduced preview (the verse stays visible), the handle is pulled for the full
    // sheet. Kept even if the screen rotates: the sheet goes back to the right place instead of disappearing.
    var expanded by rememberSaveable { mutableStateOf(fromVerse == null) }
    var alreadyOpened by rememberSaveable { mutableStateOf(false) }
    BoxWithConstraints(modifier.fillMaxSize().then(if (covered) Modifier.clearAndSetSemantics { } else Modifier)) {
        val height = constraints.maxHeight.toFloat()
        val top = with(density) { WindowInsets.statusBars.getTop(this) + 8.dp.toPx() }
        val offset = remember { Animatable(height) }
        val springSpec = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
        // During a recitation, the preview rises by the height of the playback bar: the word stays visible between the
        // top of the preview and the bottom bar of the sheet, laid on it (without going below a third of the screen).
        val playbackBarTop = PlaybackZone.barTop
        val navBarBottom = with(density) { WindowInsets.navigationBars.getBottom(this).toFloat() }
        val preview: Float? = if (fromVerse == null) {
            null
        } else {
            val normal = height * 0.5f
            if (playbackBarTop == null) {
                normal
            } else {
                maxOf(height * 0.36f, normal - (height - navBarBottom - playbackBarTop + with(density) { 8.dp.toPx() }))
            }
        }

        fun target() = if (expanded || preview == null) top else preview
        // The Quran screen keeps the touched word above the preview.
        if (!covered) SideEffect { PlaybackZone.previewTop = if (expanded) null else preview }
        DisposableEffect(Unit) { onDispose { PlaybackZone.previewTop = null } }
        // The first time, the panel rises; afterwards (screen rotation…), it goes back into place without animation.
        LaunchedEffect(height, top) {
            if (!alreadyOpened) {
                alreadyOpened = true
                offset.animateTo(target(), springSpec)
            } else {
                offset.snapTo(target())
            }
        }
        // The playback bar appears or disappears: the preview slides to its new place.
        LaunchedEffect(preview) {
            if (alreadyOpened && !expanded && preview != null && offset.targetValue != height) offset.animateTo(preview, springSpec)
        }

        fun close() {
            scope.launch {
                offset.animateTo(height, spring(stiffness = Spring.StiffnessMedium))
                onClose()
            }
        }

        // Back gesture: the sheet goes down following the gesture (predictive back, Android 14 and later); releasing
        // closes it (it finishes going down), cancelling puts it back. With the back button, it goes down at once.
        PredictiveBackHandler(enabled = !covered) { gesture ->
            val start = offset.value
            try {
                gesture.collect { e -> offset.snapTo(start + (height - start) * 0.5f * e.progress) }
                close()
            } catch (cancelled: CancellationException) {
                scope.launch { offset.animateTo(target(), springSpec) }
                throw cancelled
            }
        }

        fun expand() {
            expanded = true
            scope.launch { offset.animateTo(top, springSpec) }
        }

        val openness = ((height - offset.value) / (height - top)).coerceIn(0f, 1f)
        val scrim = remember { ScrimPosition() }
        Box(
            Modifier.fillMaxSize()
                .onPlaced { scrim.coordinates = it }
                .drawBehind {
                    val verse = if (preview != null && !covered) scrim.local(PlaybackZone.openVerse) else null
                    if (verse == null || preview == null) {
                        drawRect(Color.Black.copy(alpha = 0.35f * openness))
                    } else {
                        // As a preview, the verse stays clear; it darkens like the rest while the sheet goes up.
                        val shown = ((height - offset.value) / (height - preview)).coerceIn(0f, 1f)
                        val expansion = ((preview - offset.value) / (preview - top)).coerceIn(0f, 1f)
                        val dark = AROUND_VERSE * shown
                        clearVerse(verse, dark, dark * expansion)
                    }
                }
                // A verse too long for the room above the preview scrolls under the finger, without closing the sheet.
                .draggable(
                    rememberDraggableState { d -> PlaybackZone.dragOpenVerse?.invoke(d) },
                    Orientation.Vertical,
                    enabled = fromVerse != null && !expanded,
                    onDragStopped = { velocity -> flingVerse(velocity) }
                )
                // Touching outside closes the sheet. From the Quran, as a preview, touching another word of the verse
                // (left clear above) directly opens its sheet, with a single touch; the other verses close it.
                .pointerInput(fromVerse) {
                    detectTapGestures { point ->
                        val word = if (fromVerse != null && !expanded && ctx.nav.stack.size == 1) {
                            scrim.coordinates?.takeIf { it.isAttached }?.localToWindow(point)?.let {
                                PlaybackZone.wordUnderPoint?.invoke(it)
                            }
                        } else {
                            null
                        }
                        when {
                            word == null || fromVerse == null || word.reference.verse != fromVerse.verse -> close()
                            word.reference != fromVerse -> ctx.nav.replaceTop(Screen.WordSheet(word.wordId, word.reference))
                            else -> close()
                        }
                    }
                }
                // The scrim is not an element for TalkBack: the sheet is closed with the handle or the back gesture.
                .clearAndSetSemantics { }
        )
        val dragState = rememberDraggableState { d -> scope.launch { offset.snapTo((offset.value + d).coerceAtLeast(top)) } }

        // Closes only if it was pulled down beyond half the screen (or flung hard and already well down):
        // a small involuntary slide simply makes it rise again.
        fun release(velocity: Float) {
            val pos = offset.value
            if (preview == null) {
                val descent = (pos - top) / (height - top)
                if (descent > 0.5f || (velocity > 3000f && descent > 0.2f)) {
                    close()
                } else {
                    scope.launch { offset.animateTo(top, springSpec) }
                }
                return
            }
            val belowPreview = (pos - preview) / (height - preview)
            val target = when {
                belowPreview > 0.5f || (velocity > 3000f && belowPreview > 0.15f) -> null
                pos >= preview -> preview
                velocity < -800f -> top
                velocity > 800f -> preview
                pos - top < preview - pos -> top
                else -> preview
            }
            if (target == null) {
                close()
            } else {
                expanded = target == top
                scope.launch { offset.animateTo(target, springSpec) }
            }
        }
        // Sliding down anywhere on the sheet: the content scrolls back up first, then the panel goes down.
        val nestedScrollConnection = remember(height, top, preview) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    // The panel is down and the finger moves up: the panel rises first.
                    if (available.y < 0 && offset.value > top) {
                        val before = offset.value
                        val after = (before + available.y).coerceAtLeast(top)
                        if (after <= top) expanded = true
                        scope.launch { offset.snapTo(after) }
                        return Offset(0f, after - before)
                    }
                    return Offset.Zero
                }

                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    // The content is at the very top and the finger still pulls down: the panel follows the finger.
                    if (available.y > 0 && source == NestedScrollSource.UserInput) {
                        scope.launch { offset.snapTo(offset.value + available.y) }
                        return Offset(0f, available.y)
                    }
                    return Offset.Zero
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (offset.value > top + 1f) {
                        release(available.y)
                        return available
                    }
                    return Velocity.Zero
                }
            }
        }
        Column(
            Modifier
                .offset { IntOffset(0, offset.value.roundToInt()) }
                .fillMaxWidth()
                .height(with(density) { (height - top).toDp() })
                .frostedGlass(blurState, RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp), opacity = SHEET_OPACITY)
                // Touches on the sheet do not go through to the scrim (which would close the sheet). Without
                // « clickable »: TalkBack reads the content element by element, not as a single block.
                .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } }
                .nestedScroll(nestedScrollConnection)
        ) {
            // Handle: pulled down to close. For TalkBack, a « Fermer la fiche » button.
            val handleDescription = stringResource(R.string.cd_words_sheet_handle)
            val handleState = stringResource(
                if (expanded || preview == null) R.string.cd_words_sheet_expanded else R.string.cd_words_sheet_preview
            )
            val closeLabel = stringResource(R.string.cd_words_sheet_close)
            val expandLabel = stringResource(R.string.cd_words_sheet_expand)
            Box(
                Modifier.fillMaxWidth().height(36.dp).draggable(
                    dragState,
                    Orientation.Vertical,
                    onDragStopped = { velocity -> release(velocity) }
                ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.size(width = 64.dp, height = 36.dp).semantics {
                        contentDescription = handleDescription
                        role = Role.Button
                        stateDescription = handleState
                        onClick(label = closeLabel) {
                            close()
                            true
                        }
                        if (!expanded && preview != null) {
                            customActions = listOf(
                                CustomAccessibilityAction(expandLabel) {
                                    expand()
                                    true
                                }
                            )
                        }
                    },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier.width(40.dp).height(5.dp).clip(CircleShape).background(
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    )
                }
            }
            // The bottom bar (Garder, Mot suivant…) sits above the playback bar if it is there, otherwise above the
            // navigation bar of the phone.
            val barBottomMargin = with(density) {
                if (playbackBarTop != null) (height - playbackBarTop).toDp() + 8.dp else navBarBottom.toDp() + 12.dp
            }
            // As a preview, the bottom of the panel is below the screen: the bar rises by that much to stay visible, at the bottom.
            val barLift = { (minOf(offset.value, preview ?: top) - top).coerceAtLeast(0f) }
            // Next word of the verse: new content, scroll back at the top.
            key(wordId, fromVerse) {
                WordSheetContent(
                    wordId,
                    fromVerse,
                    Modifier.weight(1f),
                    onExpand = ::expand,
                    barBottomMargin = barBottomMargin,
                    barLift = barLift
                )
            }
        }
    }
}

/** Where the scrim of the sheet is (to go from its own coordinates to those of the window, and back). */
private class ScrimPosition {
    var coordinates: LayoutCoordinates? = null

    /** A place of the window, in the scrim. */
    fun local(place: Rect?): Rect? {
        val c = coordinates?.takeIf { it.isAttached } ?: return null
        return place?.takeIf { it.height > 0f }?.translate(-c.positionInWindow())
    }
}

/** How dark the other verses get around the one whose word is open. */
private const val AROUND_VERSE = 0.5f

/** Darkens everything ([around]) except the place of the verse, which has its own darkness ([inside]). */
private fun DrawScope.clearVerse(verse: Rect, around: Float, inside: Float) {
    val place = RoundRect(verse, CornerRadius(24.dp.toPx()))
    val path = Path().apply {
        fillType = PathFillType.EvenOdd
        addRect(Rect(Offset.Zero, size))
        addRoundRect(place)
    }
    drawPath(path, Color.Black.copy(alpha = around))
    if (inside > 0f) drawPath(Path().apply { addRoundRect(place) }, Color.Black.copy(alpha = inside))
}

/** The movement goes on a little once the finger is lifted, and stops at the end of the verse. */
private suspend fun flingVerse(velocity: Float) {
    var last = 0f
    AnimationState(initialValue = 0f, initialVelocity = velocity).animateDecay(exponentialDecay()) {
        val delta = value - last
        last = value
        val used = PlaybackZone.dragOpenVerse?.invoke(delta) ?: 0f
        if (abs(delta - used) > 0.5f) cancelAnimation()
    }
}
