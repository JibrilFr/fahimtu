package io.github.jibrilfr.fahimtu.ui.quran

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.audio.RecitationState
import io.github.jibrilfr.fahimtu.audio.ShortSound
import io.github.jibrilfr.fahimtu.data.QuranWord
import io.github.jibrilfr.fahimtu.data.Reference
import io.github.jibrilfr.fahimtu.review.Comprehension
import io.github.jibrilfr.fahimtu.review.ReviewCard
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.components.LocalBottomPadding
import io.github.jibrilfr.fahimtu.ui.components.LocalDisplayOptions
import io.github.jibrilfr.fahimtu.ui.components.LongPressMenu
import io.github.jibrilfr.fahimtu.ui.components.rememberAppHaptics
import io.github.jibrilfr.fahimtu.ui.words.WordSheetPanel
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

const val BASMALA = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"

/** Share of the words of a surah that the user understands, same computation as the Home screen (see [Comprehension]). */
fun understoodPercent(lemmas: IntArray?, cards: Map<Int, ReviewCard>): Int =
    (Comprehension.understoodInText(lemmas, cards) * 100).roundToInt()

/** Height of the compact header (under the status bar): the top of the reading zone. */
internal val COMPACT_HEADER_HEIGHT = 56.dp

/** Surahs long enough to offer « Aller au verset ». */
private const val GO_TO_VERSE_MIN_VERSES = 20

/** A verse counts as read (for « Reprendre ») when it stays on screen this long: a fast scroll does not count. */
private const val READ_DURATION_MS = 3_000L

/** The frame of the open word stays this long after its sheet is closed, then fades out. */
private const val FRAME_LINGER_MS = 500L

/** Quran tab (specification, §9): reading verse by verse, words to tap, recitation. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun QuranScreen(
    modifier: Modifier = Modifier,
    viewModel: QuranViewModel = viewModel(factory = QuranViewModel.factory(LocalAppContext.current.app))
) {
    val ctx = LocalAppContext.current
    val context = LocalContext.current
    val readingPosition = remember { ReadingPosition.get(context) }
    val settings by ctx.settings.settings.collectAsStateWithLifecycle()
    val cards by ctx.progress.cards.collectAsStateWithLifecycle()
    val playback by ctx.player.state.collectAsStateWithLifecycle()
    val position = ctx.quranPosition
    val surah = position.surah
    val surahInfo = ctx.database.surahs.getOrNull(surah - 1) ?: return

    // The verses and their translation are read in the background by the ViewModel.
    val reading by viewModel.state.collectAsStateWithLifecycle()
    val translationSource = settings.translation.source
    LaunchedEffect(surah, translationSource) { viewModel.show(surah, translationSource) }
    val verses = reading.versesOf(surah)
    val translations = reading.translationsOf(surah, translationSource)
    val understood = remember(surah, cards) { understoodPercent(ctx.database.lemmasBySurah[surah], cards) }

    val v = verses
    val l = playback
    if (v == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator() }
        return
    }
    val density = LocalDensity.current
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val topMargin = statusBar + 8.dp
    // The top of the reading zone, under the compact header (pixels, from the top of the screen).
    val zoneTop = with(density) { (statusBar + COMPACT_HEADER_HEIGHT).toPx() }
    val margin = with(density) { 12.dp.toPx() }
    val bounds = remember(surah) { ReadingBounds() }
    // The word open in the sheet (it is framed and stays visible above the preview).
    val openWord = (ctx.nav.stack.lastOrNull() as? Screen.WordSheet)?.fromVerse?.takeIf { it.surah == surah && it.position != null }
    // The frame follows the open word; once the sheet is closed, it stays for a moment then fades out:
    // in a long verse, we see which word we were on.
    var frame by remember(surah) { mutableStateOf<Reference?>(null) }
    val frameAlpha = remember { Animatable(1f) }
    LaunchedEffect(openWord) {
        if (openWord != null) {
            frameAlpha.snapTo(1f)
            frame = openWord
        } else if (frame != null) {
            delay(FRAME_LINGER_MS)
            frameAlpha.animateTo(0f, tween(250))
            frame = null
            frameAlpha.snapTo(1f)
        }
    }
    val bottomPaddingPx by rememberUpdatedState(with(density) { LocalBottomPadding.current.toPx() })
    var showGoToVerse by remember { mutableStateOf(false) }
    var showTextSize by remember { mutableStateOf(false) }
    val display = LocalDisplayOptions.current
    BackHandler(enabled = showTextSize) { showTextSize = false }
    // The long press on a verse: its number, and where it is on screen.
    var pressed by remember(surah) { mutableStateOf<Pair<Int, Rect>?>(null) }
    val haptics = rememberAppHaptics()
    val hazeState = rememberHazeState()
    // A verse said word by word: its words light up like those of the recitation. It stops when leaving the surah.
    val wordByWord = rememberWordByWord()?.takeIf { it.surah == surah }
    val spokenPosition by ctx.sounds.spokenPosition.collectAsStateWithLifecycle()
    val spoken = wordByWord?.let { RecitationState(surah, it.verse, spokenPosition, playing = true) }
    DisposableEffect(surah) {
        onDispose { if (ctx.sounds.current.value is ShortSound.WordByWord) ctx.sounds.stop() }
    }
    BackHandler(enabled = pressed != null) { pressed = null }

    // The app reopens where we had stopped. Index 0 = header; verse v is at index v.
    // The list is only created once the verses are loaded (otherwise the position would be brought back to the start),
    // and it starts over at each requested surah or verse (from the surah list, for example).
    key(surah, ctx.quranRequests) {
        val start = position.verse.coerceIn(0, v.size)
        val listState = rememberLazyListState(initialFirstVisibleItemIndex = start)
        val scope = rememberCoroutineScope()

        fun zoneTopInWindow() = (bounds.screen?.top ?: 0f) + zoneTop

        // Just under the compact header.
        val glideOffset = -(zoneTop - with(density) { topMargin.toPx() }).roundToInt()

        // A touch on the player: back to the recited verse, scrolling.
        LaunchedEffect(ctx.verseRequest) {
            val n = ctx.verseRequest ?: return@LaunchedEffect
            try {
                listState.glideTo(n.coerceIn(0, v.size), glideOffset)
            } finally {
                ctx.verseRequest = null
            }
        }

        /** Brings verse [n] to the top of the reading zone. */
        suspend fun goTo(n: Int) {
            listState.scrollToItem(n)
            awaitLayout()
            // The verse settles right under the header: it is the one that will be kept as the reading position.
            if (n > 0) bounds.verses[n]?.let { listState.keepVisible(it, zoneTopInWindow(), Float.MAX_VALUE, toTop = true) }
        }

        // The size of the text: the line between the fingers (or, with the slider, the top one) stays in place.
        val textSize = settings.quranTextSize
        var anchor by remember { mutableStateOf<TextSizeAnchor?>(null) }
        LaunchedEffect(textSize) {
            val kept = anchor ?: return@LaunchedEffect
            awaitLayout()
            listState.restore(kept)
        }

        // As soon as the row of buttons of the large header (back, go to verse, translation) has scrolled away, the
        // compact header takes over. Otherwise, reopened at verse 1 (the top of the header scrolls off the screen but it
        // stays the first item), there was no back button nor title anymore.
        // The threshold: the margin above this row. Beyond it, the row would go under the status bar (half hidden,
        // for example when the preview of a word scrolls the page by a few points): the compact header replaces it.
        val headerThreshold = with(density) { (topMargin - statusBar).toPx() }
        val headerHidden by remember {
            derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > headerThreshold }
        }

        LaunchedEffect(listState) {
            // The resumed verse is shown under the compact header, not hidden beneath it.
            snapshotFlow { listState.layoutInfo.totalItemsCount }.first { it > 0 }
            if (start > 0) listState.scrollBy(-(zoneTop - with(density) { topMargin.toPx() }))
            // The display position follows the scrolling: the tab reopens the surah at the same place.
            snapshotFlow { listState.topVerse(zoneTop) }.distinctUntilChanged().collect { i ->
                ctx.saveQuranPosition(surah, i)
            }
        }
        // The real reading position (« Reprendre »): a verse counts as read when it stays on screen for a few
        // seconds, whether we scrolled or not (a short surah is read without scrolling). Opening a surah by mistake,
        // or going through it quickly, therefore does not erase it. While this surah is being recited, listening
        // holds it (see [playQuran]); the most recent of the two wins.
        LaunchedEffect(listState) {
            snapshotFlow { listState.layoutInfo.totalItemsCount }.first { it > 0 }
            snapshotFlow {
                val top = if (headerHidden) zoneTop else 0f
                listState.readVerse(top, listState.layoutInfo.viewportSize.height - bottomPaddingPx, zoneTop, v.size)
            }.distinctUntilChanged().collectLatest { i ->
                delay(READ_DURATION_MS)
                val e = ctx.player.state.value
                if (e != null && e.surah == surah && e.playing) return@collectLatest
                readingPosition.save(surah, i)
            }
        }
        // During the recitation, the screen follows the recited verse and keeps it between the header and the playback bar.
        // An open sheet pauses this tracking (the studied word stays visible); it resumes when the sheet closes.
        val sheetOpen = openWord != null
        LaunchedEffect(l?.verse, l?.surah, l?.playing, sheetOpen) {
            if (l == null || l.surah != surah || !l.playing) return@LaunchedEffect
            // A recitation started elsewhere (from the sheet of a word) and followed here also counts for « Reprendre ».
            readingPosition.save(surah, l.verse)
            if (sheetOpen) return@LaunchedEffect
            if (listState.layoutInfo.visibleItemsInfo.none { it.index == l.verse }) listState.glideTo(l.verse, glideOffset)
            awaitLayout()
            val verseBounds = bounds.verses[l.verse] ?: return@LaunchedEffect
            val bottom = PlaybackZone.barTop
                ?: ((bounds.screen?.bottom ?: return@LaunchedEffect) - with(density) { 200.dp.toPx() })
            listState.keepVisible(verseBounds, zoneTopInWindow(), bottom - margin, toTop = true)
        }
        // In a long verse, we also follow the recited word when it goes under the playback bar.
        LaunchedEffect(l?.word) {
            if (l == null || l.surah != surah || !l.playing || sheetOpen || listState.isScrollInProgress) return@LaunchedEffect
            val w = l.word ?: return@LaunchedEffect
            if (listState.layoutInfo.visibleItemsInfo.none { it.index == l.verse }) return@LaunchedEffect
            val r = bounds.words[l.verse to w] ?: return@LaunchedEffect
            val bottom = PlaybackZone.previewTop ?: PlaybackZone.barTop ?: return@LaunchedEffect
            if (r.bottom > bottom - margin) listState.animateScrollBy(r.top - (zoneTopInWindow() + margin))
        }
        // The same for a verse said word by word.
        LaunchedEffect(spokenPosition) {
            val place = spoken?.word?.let { bounds.words[spoken.verse to it] } ?: return@LaunchedEffect
            val screen = bounds.screen ?: return@LaunchedEffect
            val bottom = screen.bottom - with(density) { 200.dp.toPx() }
            if (place.bottom > bottom) listState.animateScrollBy(place.top - (zoneTopInWindow() + margin))
        }
        // The whole verse of the open word fits between the header and the preview of the sheet (which covers the bottom
        // half of the screen); if it is too long, at least the line of the word. The preview goes up a bit during a
        // recitation (room for the player): we follow its real top.
        val previewTop = PlaybackZone.previewTop
        LaunchedEffect(openWord, previewTop) {
            val r = openWord ?: return@LaunchedEffect
            // Expanded sheet (no preview anymore): nothing to keep visible, the reading does not move behind.
            val visibleBottom = (previewTop ?: return@LaunchedEffect) - margin
            readingPosition.markTipSeen()
            if (listState.layoutInfo.visibleItemsInfo.none { it.index == r.verse }) listState.glideTo(r.verse, glideOffset)
            awaitLayout()
            val visibleTop = zoneTopInWindow() + margin
            val verse = bounds.verses[r.verse] ?: return@LaunchedEffect
            val word = bounds.words[r.verse to (r.position ?: 0)]
            val target = if (verse.height <= visibleBottom - visibleTop) verse else word ?: verse
            listState.keepVisible(target, visibleTop, visibleBottom, toTop = false)
        }

        // The sheet in preview asks which word is under the finger: a word hidden under the compact header does not count.
        val headerHiddenNow by rememberUpdatedState(headerHidden)
        DisposableEffect(bounds) {
            val wordUnderPoint: (Offset) -> QuranWord? = { p -> if (headerHiddenNow && p.y < zoneTopInWindow()) null else bounds.wordAt(p) }
            PlaybackZone.wordUnderPoint = wordUnderPoint
            onDispose { if (PlaybackZone.wordUnderPoint === wordUnderPoint) PlaybackZone.wordUnderPoint = null }
        }
        // The sheet leaves the verse of the open word clear: it needs to know where it is, also while it scrolls.
        val currentOpenVerse by rememberUpdatedState(openWord?.verse)

        fun clearPart(verse: Rect): Rect =
            if (headerHiddenNow) verse.copy(top = verse.top.coerceIn(zoneTopInWindow(), maxOf(zoneTopInWindow(), verse.bottom))) else verse
        LaunchedEffect(openWord?.verse, headerHidden) {
            awaitLayout()
            PlaybackZone.openVerse = openWord?.verse?.let { bounds.verses[it] }?.let(::clearPart)
        }
        DisposableEffect(bounds, listState) {
            val drag: (Float) -> Float = { delta ->
                val verse = currentOpenVerse?.let { bounds.verses[it] }
                val bottom = PlaybackZone.previewTop
                if (verse == null || bottom == null) {
                    0f
                } else {
                    val allowed = allowedDrag(delta, verse.top, verse.bottom, zoneTopInWindow() + margin, bottom - margin)
                    -listState.dispatchRawDelta(-allowed)
                }
            }
            PlaybackZone.dragOpenVerse = drag
            onDispose {
                if (PlaybackZone.dragOpenVerse === drag) PlaybackZone.dragOpenVerse = null
                PlaybackZone.openVerse = null
            }
        }
        val longSurah = surahInfo.verseCount > GO_TO_VERSE_MIN_VERSES
        // The preview covers half of the screen, a bit more during a recitation (see [WordSheetPanel]).
        val windowHeight = with(density) { LocalWindowInfo.current.containerSize.height.toDp() }
        val endRoom = windowHeight * (if (l != null) 0.64f else 0.5f) + 24.dp
        Box(modifier.fillMaxSize().onGloballyPositioned { bounds.screen = Rect(it.positionInWindow(), it.size.toSize()) }) {
            CompositionLocalProvider(LocalDisplayOptions provides display.copy(arabicScale = textSize)) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().pinchTextSize(
                        textSize,
                        onStart = { y -> anchor = listState.textSizeAnchorAt(y) },
                        onChange = { size -> ctx.settings.update { it.copy(quranTextSize = size) } }
                    )
                        // Only with the menu open: recording the page for the blur would slow down the scrolling.
                        .then(if (pressed != null) Modifier.hazeSource(hazeState) else Modifier),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = topMargin,
                        // Empty room at the end: even the last verse can rise above the preview of a word sheet.
                        bottom = maxOf(200.dp, LocalBottomPadding.current + 72.dp, endRoom)
                    )
                ) {
                    item(key = "entete") {
                        SurahHeader(
                            number = surah,
                            name = surahInfo.name,
                            meaning = surahInfo.meaning,
                            verseCount = surahInfo.verseCount,
                            understood = understood,
                            playback = l?.takeIf { it.surah == surah },
                            highlight = settings.highlightKnown,
                            translationsVisible = settings.translationsVisible,
                            phoneticsVisible = settings.quranPhonetics,
                            translationName = settings.translation.label,
                            showTip = !readingPosition.tipSeen,
                            onTipDismiss = { readingPosition.markTipSeen() },
                            onTextSize = { showTextSize = !showTextSize },
                            onGoToVerse = if (longSurah) ({ showGoToVerse = true }) else null
                        )
                    }
                    itemsIndexed(v, key = { i, _ -> "$surah:${i + 1}" }) { i, words ->
                        VerseBlock(
                            number = i + 1,
                            words = words,
                            translation = translations[i + 1].takeIf { settings.translationsVisible },
                            translationScale = textSize,
                            cards = cards,
                            highlight = settings.highlightKnown,
                            phonetics = settings.quranPhonetics,
                            recited = (spoken ?: l)?.takeIf { it.surah == surah && it.verse == i + 1 },
                            openPosition = frame?.takeIf { it.verse == i + 1 }?.position,
                            frameAlpha = { frameAlpha.value },
                            bounds = bounds,
                            onLongPress = {
                                bounds.verses[i + 1]?.let {
                                    haptics.longPress()
                                    pressed = i + 1 to it
                                }
                            },
                            // Lifted by the menu: its place stays empty.
                            modifier = Modifier.graphicsLayer { alpha = if (pressed?.first == i + 1) 0f else 1f }
                                .onGloballyPositioned {
                                    if (currentOpenVerse == i + 1) {
                                        PlaybackZone.openVerse = clearPart(Rect(it.positionInWindow(), it.size.toSize()))
                                    }
                                }
                        )
                    }
                    // End of the surah: we move to the next one in one gesture.
                    ctx.database.surahs.getOrNull(surah)?.let { next ->
                        item(key = "suivante") {
                            FilledTonalButton(
                                onClick = { ctx.openSurah(next.number, 0) },
                                modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
                            ) { Text(stringResource(R.string.quran_next_surah, next.number, next.name)) }
                        }
                    }
                }
            }
            // The header has scrolled away: a compact (opaque) header stays at the top: surah name, jump to a verse, playback.
            AnimatedVisibility(
                headerHidden,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                CompactSurahHeader(
                    surah,
                    surahInfo.name,
                    onTextSize = { showTextSize = !showTextSize },
                    onGoToVerse = if (longSurah) ({ showGoToVerse = true }) else null
                )
            }
            AnimatedVisibility(
                showTextSize,
                Modifier.padding(top = statusBar + COMPACT_HEADER_HEIGHT + 4.dp),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                TextSizePanel(
                    textSize,
                    onChange = { size ->
                        if (anchor == null || size != textSize) anchor = listState.textSizeAnchorAt(zoneTop)
                        ctx.settings.update { it.copy(quranTextSize = size) }
                    },
                    onClose = { showTextSize = false }
                )
            }
            pressed?.let { (number, place) ->
                val verseWords = v[number - 1]
                val translation = translations[number].takeIf { settings.translationsVisible }
                LongPressMenu(
                    place,
                    bounds.screen?.topLeft ?: Offset.Zero,
                    hazeState,
                    RoundedCornerShape(24.dp),
                    verseActions(number, verseWords, translation),
                    onDismiss = { pressed = null }
                ) {
                    // A picture of the verse: its own bounds, so as not to replace those of the real one.
                    val pictureBounds = remember { ReadingBounds() }
                    CompositionLocalProvider(LocalDisplayOptions provides display.copy(arabicScale = textSize)) {
                        VerseBlock(
                            number = number,
                            words = verseWords,
                            translation = translation,
                            translationScale = textSize,
                            cards = cards,
                            highlight = settings.highlightKnown,
                            phonetics = settings.quranPhonetics,
                            recited = l?.takeIf { it.surah == surah && it.verse == number },
                            openPosition = null,
                            frameAlpha = { 0f },
                            bounds = pictureBounds,
                            onLongPress = {}
                        )
                    }
                }
            }
        }
        if (showGoToVerse) {
            GoToVerseDialog(surahInfo.verseCount, onDismiss = { showGoToVerse = false }) { n ->
                showGoToVerse = false
                scope.launch { goTo(n) }
            }
        }
    }
}
