package io.github.jibrilfr.fahimtu.ui

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.rememberNavigationEventDispatcherOwner
import dev.chrisbanes.haze.HazeState
import io.github.jibrilfr.fahimtu.ui.alphabet.AlphabetLessonScreen
import io.github.jibrilfr.fahimtu.ui.components.LocalBottomPadding
import io.github.jibrilfr.fahimtu.ui.games.GameScreen
import io.github.jibrilfr.fahimtu.ui.home.HistoryDayScreen
import io.github.jibrilfr.fahimtu.ui.home.MyProgressScreen
import io.github.jibrilfr.fahimtu.ui.home.SessionHistoryScreen
import io.github.jibrilfr.fahimtu.ui.session.SessionScreen
import io.github.jibrilfr.fahimtu.ui.settings.AboutScreen
import io.github.jibrilfr.fahimtu.ui.settings.DownloadsScreen
import io.github.jibrilfr.fahimtu.ui.settings.SettingsScreen
import io.github.jibrilfr.fahimtu.ui.words.AttachedWordsLessonScreen
import io.github.jibrilfr.fahimtu.ui.words.AttachedWordsMiniLessonScreen
import io.github.jibrilfr.fahimtu.ui.words.VersesScreen
import io.github.jibrilfr.fahimtu.ui.words.WordSheetPanel
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch

/** A line of the stack to draw: an open screen, or a closed screen finishing its exit animation ([exiting]). */
private class DrawnScreen(val entry: StackEntry, val index: Int, val exiting: ExitingScreen?)

/**
 * The screens opened on top of the tabs. A word sheet opened from another one (family of the root) lands on top of it:
 * the one below stays in place, with its position, and shows again when the top one closes.
 *
 * A full screen being closed stays drawn during its exit animation (same composition: nothing restarts); meanwhile, its
 * back handlers are off and it no longer receives touches.
 */
@Composable
internal fun OpenScreens(nav: Navigator, hazeState: HazeState) {
    val entries = nav.entries
    val drawn = buildList {
        entries.forEachIndexed { i, e -> add(DrawnScreen(e, i, null)) }
        nav.exiting.forEach { add(DrawnScreen(it.entry, it.index, it)) }
    }.sortedWith(compareBy<DrawnScreen>({ it.index }, { if (it.exiting != null) 0 else 1 }))
    drawn.forEach { d ->
        // The number of the screen: the word sheet keeps its panel when moving to the next word of the verse, and a
        // screen that moves from the stack to the exit keeps all its state.
        key(d.entry.id) {
            val exiting = d.exiting != null
            // Each screen has its own back handlers (gesture or button), all cut at once while it fades out.
            val backDispatcher = rememberNavigationEventDispatcherOwner(enabled = !exiting)
            // Each screen also has its own ViewModels (session, game…): they live as long as the screen, exit animation
            // included, survive a recreation of the activity, and are cleared when the screen is gone for good.
            // Reopening the same screen therefore starts from scratch, as before.
            val viewModels = rememberViewModelStoreOwner()
            CompositionLocalProvider(
                LocalNavigationEventDispatcherOwner provides backDispatcher,
                LocalViewModelStoreOwner provides viewModels
            ) {
                when (val screen = d.entry.screen) {
                    is Screen.WordSheet -> {
                        // Only the first word sheet, laid on the tabs, blurs what is behind.
                        WordSheetPanel(
                            screen.wordId,
                            screen.fromVerse,
                            blurState = if (d.index == 0) hazeState else null,
                            covered = entries.getOrNull(d.index + 1) != null,
                            onClose = { nav.close() }
                        )
                    }

                    else -> FullScreen(
                        inForeground = !exiting && d.index == entries.lastIndex,
                        exiting = exiting,
                        onClose = { nav.close() },
                        onExitEnd = { d.exiting?.let { nav.onExitFinished(it) } }
                    ) {
                        when (screen) {
                            is Screen.Session -> SessionScreen(screen.type)
                            is Screen.Verses -> VersesScreen(screen.wordId)
                            is Screen.Game -> GameScreen(screen.game, screen.source, screen.count)
                            Screen.Settings -> SettingsScreen()
                            Screen.Downloads -> DownloadsScreen()
                            is Screen.AlphabetLesson -> AlphabetLessonScreen(screen.key)
                            Screen.MyProgress -> MyProgressScreen()
                            Screen.SessionHistory -> SessionHistoryScreen()
                            is Screen.HistoryDay -> HistoryDayScreen(screen.day)
                            Screen.AttachedWordsLesson -> AttachedWordsLessonScreen()
                            is Screen.AttachedWordsMiniLesson -> AttachedWordsMiniLessonScreen(screen.number)
                            Screen.About -> AboutScreen()
                            is Screen.WordSheet -> Unit
                        }
                    }
                }
            }
        }
    }
}

/**
 * A screen that covers everything. It enters by rising a little while appearing, and leaves the same way in reverse
 * (it goes down a little while fading out), however it is closed.
 *
 * Predictive back (Android 14 and above): during the back gesture, the screen recedes (it shrinks a little, gets
 * rounded and slides to the side of the gesture), which shows what will be found behind; releasing closes it,
 * cancelling puts it back. This back handler is registered before the content: a screen that intercepts back itself
 * (« Arrêter la séance ? », « Arrêter la partie ? »…) goes first, without a misleading preview.
 */
@Composable
private fun FullScreen(
    inForeground: Boolean,
    exiting: Boolean,
    onClose: () -> Unit,
    onExitEnd: () -> Unit,
    content: @Composable () -> Unit
) {
    val appearance = remember { Animatable(0f) }
    // The back gesture in progress, from 0 to 1, and the edge of the screen it starts from.
    val backProgress = remember { Animatable(0f) }
    var fromRight by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val currentOnExitEnd by rememberUpdatedState(onExitEnd)
    LaunchedEffect(exiting) {
        if (exiting) {
            appearance.animateTo(0f, tween(EXIT_DURATION, easing = FastOutLinearInEasing))
            currentOnExitEnd()
        } else {
            appearance.animateTo(1f, tween(260))
        }
    }
    PredictiveBackHandler(enabled = inForeground) { gesture ->
        try {
            gesture.collect { e ->
                fromRight = e.swipeEdge == BackEventCompat.EDGE_RIGHT
                backProgress.snapTo(e.progress)
            }
            onClose()
        } catch (cancelled: CancellationException) {
            scope.launch { backProgress.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow)) }
            throw cancelled
        }
    }
    // The background and the content do not fade together: when opening, the background first covers the screen
    // behind, then the content appears; when closing, the content fades out first, then the background. Never two
    // readable texts on top of each other.
    val background = MaterialTheme.colorScheme.background
    Surface(
        // While fading out: touches go to the screen below (the one found again), right away.
        Modifier.then(ShareTouchesElement(exiting)).fillMaxSize().graphicsLayer {
            val a = appearance.value
            translationY = (1f - a) * 48.dp.toPx()
            val p = backProgress.value
            if (p > 0f) {
                val scale = 1f - 0.1f * p
                scaleX = scale
                scaleY = scale
                translationX = (if (fromRight) -1f else 1f) * p * (size.width / 20f - 8.dp.toPx()).coerceAtLeast(0f)
                shape = RoundedCornerShape((32f * p).dp)
                clip = true
            }
        },
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        // Full screens leave their own room at the bottom (no tab bar here).
        CompositionLocalProvider(
            LocalBottomPadding provides WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp
        ) {
            Box(
                Modifier.fillMaxSize()
                    .drawBehind { drawRect(background, alpha = (appearance.value / OPAQUE_BACKGROUND_AT).coerceIn(0f, 1f)) }
                    .graphicsLayer { alpha = ((appearance.value - CONTENT_VISIBLE_FROM) / (1f - CONTENT_VISIBLE_FROM)).coerceIn(0f, 1f) }
            ) {
                content()
                StatusBarScrim()
                // While fading out: no touch reaches its content any more (it must not trigger anything).
                // This veil consumes nothing: with ShareTouchesElement, the touch goes on to the screen below.
                if (exiting) {
                    Box(Modifier.fillMaxSize().pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } })
                }
            }
        }
    }
}

/**
 * When [share] is true, a touch that reaches this screen is also offered to the screens drawn below
 * (`sharePointerInputWithSiblings`): the screen fading out no longer blocks what is found behind it.
 */
private data class ShareTouchesElement(val share: Boolean) : ModifierNodeElement<ShareTouchesNode>() {
    override fun create() = ShareTouchesNode(share)

    override fun update(node: ShareTouchesNode) {
        node.share = share
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "shareTouches"
        properties["share"] = share
    }
}

private class ShareTouchesNode(var share: Boolean) :
    Modifier.Node(),
    PointerInputModifierNode {
    override fun onPointerEvent(pointerEvent: PointerEvent, pass: PointerEventPass, bounds: IntSize) = Unit

    override fun onCancelPointerInput() = Unit

    override fun sharePointerInputWithSiblings() = share
}

private const val EXIT_DURATION = 220

/** The background of a full screen is opaque from this point of the appearance (from 0 to 1)… */
private const val OPAQUE_BACKGROUND_AT = 0.45f

/** … and its content only starts to show from this one (the background then hides almost everything behind). */
private const val CONTENT_VISIBLE_FROM = 0.35f
