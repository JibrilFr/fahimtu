package io.github.jibrilfr.fahimtu.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import io.github.jibrilfr.fahimtu.FahimtuApp
import io.github.jibrilfr.fahimtu.data.WordDatabase
import io.github.jibrilfr.fahimtu.ui.alphabet.AlphabetScreen
import io.github.jibrilfr.fahimtu.ui.components.LocalBottomPadding
import io.github.jibrilfr.fahimtu.ui.games.GamesScreen
import io.github.jibrilfr.fahimtu.ui.home.HomeScreen
import io.github.jibrilfr.fahimtu.ui.quran.ListeningPill
import io.github.jibrilfr.fahimtu.ui.quran.PlaybackBar
import io.github.jibrilfr.fahimtu.ui.quran.QuranScreen
import io.github.jibrilfr.fahimtu.ui.quran.SurahListScreen
import io.github.jibrilfr.fahimtu.ui.words.WordsScreen
import kotlin.math.roundToInt

/**
 * The shell of the app once the words are ready: the tabs and their pages, the floating tab bar (which becomes compact
 * when scrolling down), the screens opened on top, the playback bar, the bottom messages and the "Keep" animations.
 */
@Composable
internal fun MainShell(app: FahimtuApp, database: WordDatabase) {
    // The tab and the open screens are saved: if Android closes the app in the background, it comes back to the same place.
    val nav = rememberSaveable(saver = Navigator.Saver) { Navigator() }
    var savedSurahOpen by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val ctx = remember(database) { AppContext(app, database, nav, snackbar, scope, savedSurahOpen) }
    LaunchedEffect(ctx) { snapshotFlow { ctx.surahOpen }.collect { savedSurahOpen = it } }
    val haze = rememberHazeState()
    val settings by app.settings.settings.collectAsStateWithLifecycle()
    val tabs = Tab.entries.filter { it != Tab.ALPHABET || settings.alphabetTab }
    // Each tab keeps its choices (filters, sorting, position in the list…) when moving to another one.
    val tabStates = rememberSaveableStateHolder()

    val haptics = LocalHapticFeedback.current
    SideEffect {
        ctx.vibrate = { kept -> haptics.performHapticFeedback(if (kept) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff) }
    }

    // Badge of the Words tab: the kept words not looked at yet. Opening the Words tab resets it.
    val cards by app.progress.cards.collectAsStateWithLifecycle()
    val unseenKept = remember(cards, ctx.keptSeenUntil) { ctx.unseenKeptCount(cards) }
    // The lowest-priority back: from a tab to Home (in the Quran, first from the surah to the list).
    // The open screens each have their own back, with a higher priority (see FullScreen and the word sheet); and a
    // screen that intercepts back (« Arrêter la séance ? », Alphabet menu…) goes even before.
    BackHandler(enabled = nav.stack.isNotEmpty() || nav.tab != Tab.HOME) {
        if (nav.stack.isEmpty() && nav.tab == Tab.QURAN && ctx.surahOpen) ctx.closeSurah() else nav.back()
    }

    // ------------------------------------------------------------------ compact tab bar
    // Scrolling the page down makes the tab bar compact; up (even a little), it expands again. It is expanded when
    // arriving on a tab, and when the page does not scroll.
    val density = LocalDensity.current
    // The real height of the tab bar (it changes when it becomes compact), and that of the expanded bar.
    var barHeight by remember { mutableStateOf(64.dp) }
    var expandedBarHeight by remember { mutableStateOf(64.dp) }
    var compact by remember { mutableStateOf(false) }
    val compaction = remember { Animatable(0f) }
    LaunchedEffect(compact) {
        compaction.animateTo(if (compact) 1f else 0f, spring(dampingRatio = 0.82f, stiffness = 380f))
        if (!compact) expandedBarHeight = barHeight
    }
    LaunchedEffect(nav.tab, ctx.surahOpen) { compact = false }
    val scrollConnection = remember(density) {
        val downThreshold = with(density) { COMPACT_AFTER.toPx() }
        val upThreshold = with(density) { EXPAND_AFTER.toPx() }
        object : NestedScrollConnection {
            var scrolledDown = 0f
            var scrolledUp = 0f

            // The finger goes down (the page scrolls back up): expand, even if the page is already at the top.
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y > 0f) {
                    scrolledDown = 0f
                    scrolledUp += available.y
                    if (scrolledUp > upThreshold) compact = false
                }
                return Offset.Zero
            }

            // The page really scrolled down (a page that does not scroll makes nothing compact).
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (consumed.y < 0f) {
                    scrolledUp = 0f
                    scrolledDown -= consumed.y
                    if (scrolledDown > downThreshold) compact = true
                }
                return Offset.Zero
            }
        }
    }
    val c = compaction.value

    // ------------------------------------------------------------------ room for the bottom bars
    var playbackBarHeight by remember { mutableStateOf(56.dp) }
    val playback by ctx.player.state.collectAsStateWithLifecycle()
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val top = nav.stack.lastOrNull()
    // The playback bar stays visible and usable above a word sheet; the full screens hide it (and it waits for a screen
    // being closed to finish fading out, instead of appearing sharply on top of it).
    val playbackBarVisible = playback != null && (top == null || top is Screen.WordSheet) && nav.exiting.isEmpty()
    // A surah open in the Quran tab: its place at the bottom is kept for the « Écouter » pill (or the playback bar).
    // The pill only shows without recitation and with nothing on top (a word sheet hides it).
    val surahOnScreen = nav.tab == Tab.QURAN && ctx.surahOpen
    val pillVisible = surahOnScreen && playback == null && top == null && nav.exiting.isEmpty()
    var pillHeight by remember { mutableStateOf(48.dp) }
    // When compact, the bar goes down a little.
    val barBottom = navBarPadding + lerpDp(12.dp, 6.dp, c)
    // The playback bar (or the pill) always keeps the same place, just above the tab bar (it follows its real height
    // when it becomes compact).
    val playbackBottom = barBottom + barHeight + 8.dp

    fun topOfBarsAt(slotBottom: Dp) = when {
        playback != null -> slotBottom + playbackBarHeight + 8.dp
        surahOnScreen -> slotBottom + pillHeight + 8.dp
        else -> slotBottom
    }
    val topOfBars = topOfBarsAt(playbackBottom)
    // Protected area around the tab bar: under the bar down to the bottom of the screen, and a margin of half a bar
    // above it, over the whole width. A touch there never reaches the content behind.
    val tabAreaTop = barBottom + barHeight * 1.5f
    // With the « Écouter » pill, the area goes up to a little above it: aiming at the pill does not open a word.
    val protectedAreaTop = if (pillVisible) maxOf(tabAreaTop, playbackBottom + pillHeight + 8.dp) else tabAreaTop
    // The lists leave this room at the bottom so as not to end under the bars (nor in the protected area).
    // (Computed without the pill: its room is already in topOfBars, and the margin does not move when it hides.)
    // Always with the expanded bar: nothing jumps in the lists when it becomes compact.
    val expandedBarBottom = navBarPadding + 12.dp
    val bottomPadding = maxOf(
        topOfBarsAt(expandedBarBottom + expandedBarHeight + 8.dp) + 16.dp,
        expandedBarBottom + expandedBarHeight * 1.5f + 8.dp
    )
    // The messages land just above the visible bars, never on them.
    val messageBottom = when {
        top == null -> topOfBars
        top is Screen.WordSheet -> if (playbackBarVisible) topOfBars else navBarPadding + 16.dp
        else -> navBarPadding + 88.dp
    }
    val animatedMessageBottom by animateDpAsState(messageBottom, label = "message")
    // « Mot gardé » from a word sheet: the mini pill appears in place of the Words tab. The message then lands right
    // away above it (without sliding), and stays there until it disappears.
    val pillShown = ctx.flyingWords.any { it.toPill }
    var messageOnPill by remember { mutableStateOf(false) }
    if (pillShown) messageOnPill = true
    val messageShown = snackbar.currentSnackbarData != null
    LaunchedEffect(pillShown, messageShown) {
        if (!pillShown && !messageShown) messageOnPill = false
    }
    val finalMessageBottom = if (messageOnPill) maxOf(messageBottom, playbackBottom) else animatedMessageBottom
    var origin by remember { mutableStateOf(Offset.Zero) }

    CompositionLocalProvider(LocalAppContext provides ctx, LocalBottomPadding provides bottomPadding) {
        Box(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInWindow() }) {
            Box(Modifier.fillMaxSize().hazeSource(haze).nestedScroll(scrollConnection)) {
                AnimatedContent(
                    targetState = nav.tab,
                    transitionSpec = { tabTransition(initialState, targetState) },
                    label = "tab"
                ) { tab ->
                    // The key of the tab's saved state keeps its old French value (see Tab.storedName).
                    tabStates.SaveableStateProvider(tab.storedName) {
                        when (tab) {
                            Tab.HOME -> HomeScreen()
                            Tab.WORDS -> WordsScreen()
                            Tab.GAMES -> GamesScreen()
                            Tab.QURAN -> if (ctx.surahOpen) QuranScreen() else SurahListScreen()
                            Tab.ALPHABET -> AlphabetScreen()
                        }
                    }
                }
            }
            StatusBarScrim()

            if (nav.isTabBarVisible) {
                // Touches stop here (the bar, drawn on top, always receives its own): aiming at a tab does not touch by
                // mistake a word of the list passing behind.
                Box(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(protectedAreaTop).pointerInput(Unit) {
                        awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } }
                    }
                )
            }

            FloatingTabBar(
                tabs = tabs,
                selected = nav.tab,
                onSelect = {
                    // The current tab: scroll back to the top of the page (in the Quran, back to the list of surahs).
                    if (it == nav.tab && nav.stack.isEmpty()) {
                        if (it == Tab.QURAN && ctx.surahOpen) ctx.closeSurah() else ctx.scrollToTopRequests++
                        compact = false
                    } else {
                        nav.closeAll()
                        nav.tab = it
                    }
                },
                hazeState = haze,
                wordsBadge = unseenKept,
                showLabels = settings.tabLabels,
                wordsBounce = ctx.wordsTabBounce,
                onWordsTabLayout = { ctx.wordsTabBounds = it },
                compaction = c,
                modifier = Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = barBottom, start = 16.dp, end = 16.dp)
                    .onSizeChanged {
                        val h = with(density) { it.height.toDp() }
                        barHeight = h
                        if (compaction.value == 0f && !compaction.isRunning) expandedBarHeight = h
                    }
            )

            OpenScreens(nav, haze)

            // Recitation in progress: the small playback bar, above the tabs… and above an open word sheet.
            // Surah open without recitation: the « Écouter » pill at the same place; the bar replaces it smoothly.
            val bottomSlot = when {
                playbackBarVisible -> BottomSlot.PLAYBACK_BAR
                pillVisible -> BottomSlot.LISTEN_PILL
                else -> BottomSlot.NOTHING
            }
            AnimatedContent(
                targetState = bottomSlot,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = playbackBottom, start = 16.dp, end = 16.dp),
                contentAlignment = Alignment.BottomCenter,
                transitionSpec = {
                    (fadeIn(tween(220, delayMillis = 60)) + scaleIn(tween(220, delayMillis = 60), initialScale = 0.92f))
                        .togetherWith(fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.92f))
                },
                label = "bottomSlot"
            ) { slot ->
                when (slot) {
                    BottomSlot.PLAYBACK_BAR -> PlaybackBar(
                        if (top == null) haze else null,
                        Modifier.onSizeChanged { playbackBarHeight = with(density) { it.height.toDp() } }
                    )

                    BottomSlot.LISTEN_PILL -> ListeningPill(
                        haze,
                        Modifier.onSizeChanged { pillHeight = with(density) { it.height.toDp() } }
                    )

                    BottomSlot.NOTHING -> Unit
                }
            }

            // The messages go in front of everything, word sheet included.
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = finalMessageBottom)) { data ->
                Snackbar(data, Modifier.padding(horizontal = 16.dp), shape = RoundedCornerShape(20.dp))
            }

            // "Keep": the word flies to the Words tab (above everything, without blocking touches).
            // The mini pill has the shape of the Words tab at that moment: without a name when the bar is compact.
            ctx.flyingWords.forEach { w -> key(w.id) { FlyingWordAnimation(ctx, w, origin, settings.tabLabels && !compact) } }
        }
    }
}

/** What takes the place above the tab bar: the playback bar, the « Écouter » pill, or nothing. */
private enum class BottomSlot { NOTHING, LISTEN_PILL, PLAYBACK_BAR }

/**
 * Tab change: towards a tab on the right, the current screen slides a little to the left while fading out, then the
 * new one comes a little from the right while appearing (the reverse towards the left). The two fades follow each
 * other: the new screen only starts to appear once the old one is gone, never two readable texts on top of each other.
 */
private fun tabTransition(from: Tab, to: Tab): ContentTransform {
    val direction = if (to.ordinal > from.ordinal) 1 else -1
    val slide = tween<IntOffset>(TAB_DURATION, easing = FastOutSlowInEasing)
    val enter = slideInHorizontally(slide) { direction * (it * TAB_SHIFT).roundToInt() } +
        fadeIn(tween(TAB_DURATION - TAB_FADE_OUT, delayMillis = TAB_FADE_OUT, easing = LinearOutSlowInEasing))
    val exit = slideOutHorizontally(slide) { -direction * (it * TAB_SHIFT).roundToInt() } +
        fadeOut(tween(TAB_FADE_OUT, easing = FastOutLinearInEasing))
    return enter togetherWith exit
}

/**
 * A light background under the status bar (time, battery): when the content scrolls below it, it fades out smoothly
 * instead of passing under the time. Background color: invisible as long as nothing scrolls.
 */
@Composable
internal fun StatusBarScrim() {
    val background = MaterialTheme.colorScheme.background
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    if (statusBar <= 0.dp) return
    val total = statusBar + 14.dp
    val limit = statusBar / total
    Box(
        Modifier.fillMaxWidth().height(total).background(
            Brush.verticalGradient(
                0f to background.copy(alpha = 0.94f),
                limit to background.copy(alpha = 0.78f),
                1f to background.copy(alpha = 0f)
            )
        )
    )
}

private const val TAB_DURATION = 300
private const val TAB_FADE_OUT = 100

/** The small shift of the tab change, as a share of the screen width. */
private const val TAB_SHIFT = 0.12f

/** How far to scroll down to make the bar compact, and up to expand it again. */
private val COMPACT_AFTER = 24.dp
private val EXPAND_AFTER = 6.dp
