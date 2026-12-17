package io.github.jibrilfr.fahimtu.ui.quran

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.audio.Reciter
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.ScrollToTopEffect
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.FloatingSearch
import io.github.jibrilfr.fahimtu.ui.components.InlineSearchField
import io.github.jibrilfr.fahimtu.ui.components.LocalBottomPadding
import io.github.jibrilfr.fahimtu.ui.components.ScreenTitle
import io.github.jibrilfr.fahimtu.ui.components.TILE_SPACING
import io.github.jibrilfr.fahimtu.ui.components.rememberFloatingSearchState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The downloaded surahs, kept in memory per reciter and per disk state (`revision` of the downloads):
 * coming back to the list shows them right away, without waiting for a new read of the folder.
 */
private object DownloadedSurahs {
    private var key: Pair<Reciter, Int>? = null
    private var last: Pair<Reciter, Set<Int>>? = null

    /** What we already know (even if a bit old) for this reciter; null if nothing. */
    fun known(r: Reciter): Set<Int>? = last?.takeIf { it.first == r }?.second

    fun isUpToDate(r: Reciter, revision: Int): Boolean = key == (r to revision)

    fun record(r: Reciter, revision: Int, surahs: Set<Int>) {
        key = r to revision
        last = r to surahs
    }
}

/**
 * The Quran tab when no surah is open: the 114 surahs, search, % understood for each one,
 * last read.
 */
@Composable
fun SurahListScreen(modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    val context = LocalContext.current
    val searchPlaceholder = stringResource(R.string.quran_search_placeholder)
    val cards by ctx.progress.cards.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var searchActive by remember { mutableStateOf(false) }
    val search = rememberFloatingSearchState()
    val hazeState = rememberHazeState()
    // The real reading position: it only changes after reading a bit (not when opening a surah by mistake).
    val lastRead = ReadingPosition.get(context).position
    val current = lastRead?.surah
    val index = remember(ctx.database) { ctx.database.surahs.map { SurahSearch.index(it) } }
    val surahs = remember(query, index) { SurahSearch.search(index, query) }
    // The % of each surah is computed off the main thread (the first opening froze the screen).
    val percentages by produceState<Map<Int, Int>?>(null, cards) {
        value = withContext(Dispatchers.Default) {
            ctx.database.surahs.associate { s ->
                s.number to understoodPercent(ctx.database.lemmasBySurah[s.number], cards)
            }
        }
    }
    // As long as no word is learned, everything would be at 0 %: we do not show the number.
    val showPercentages = percentages?.values?.any { it > 0 } == true
    // The list opens at the very top: the title, then « Reprendre » (which reopens the current surah).
    val listState = rememberLazyListState()
    // Each search (or cleared search) brings the list back to the top.
    var firstSearch by remember { mutableStateOf(true) }
    LaunchedEffect(query) {
        if (firstSearch) {
            firstSearch = false
            return@LaunchedEffect
        }
        listState.scrollToItem(search.scrollTarget(SEARCH_INDEX))
    }
    // Tapping the Quran tab while already on it: back to the top of the list.
    ScrollToTopEffect { listState.animateScrollToItem(0) }
    // The surahs already downloaded for the chosen reciter (offline recitation).
    val revision by ctx.downloads.diskVersion.collectAsStateWithLifecycle()
    val settings by ctx.settings.settings.collectAsStateWithLifecycle()
    val reciter = settings.reciter
    // Read once then kept in memory: the « downloaded » icon is there as soon as the list is shown, without delay.
    val downloaded by produceState(DownloadedSurahs.known(reciter) ?: emptySet(), revision, reciter) {
        DownloadedSurahs.known(reciter)?.let { value = it }
        if (DownloadedSurahs.isUpToDate(reciter, revision)) return@produceState
        val read = withContext(Dispatchers.IO) {
            // A single read of the folder, much faster than testing each verse.
            ctx.downloads.surahsOnDevice(reciter, ctx.database.surahs.map { it.number to it.verseCount }).keys
        }
        DownloadedSurahs.record(reciter, revision, read)
        value = read
    }
    Box(modifier.fillMaxSize().statusBarsPadding()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().hazeSource(hazeState),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                // The bottom of the list stays visible above the playback bar and the tabs.
                bottom = LocalBottomPadding.current
            )
        ) {
            // The Quran tab opens here: the title, then « Reprendre » where we had stopped (hidden during the
            // search). Both scroll with the list: they are only seen in large at the very top of the page.
            item(key = "titre") {
                ScreenTitle(stringResource(R.string.quran_list_title), Modifier.padding(start = 4.dp, top = 12.dp))
            }
            item(key = "reprendre") {
                AnimatedVisibility(!searchActive && query.isBlank()) {
                    ctx.database.surahs.getOrNull((lastRead?.surah ?: 1) - 1)?.let { s ->
                        ResumeCard(
                            s.name,
                            lastRead?.verse ?: 0,
                            alreadyRead = lastRead != null,
                            onRead = { v -> ctx.openSurah(s.number, v) },
                            onListen = { v -> ctx.resumeListening(s.number, v, s.verseCount) }
                        )
                    }
                }
            }
            // The search field scrolls with the list, at its normal size (decision of 17/12/2026): once it is out of the
            // screen, the round glass button takes over (see FloatingSearch below).
            item(key = SEARCH_KEY) {
                InlineSearchField(
                    search,
                    query,
                    { query = it },
                    searchPlaceholder,
                    Modifier.padding(vertical = 8.dp).onFocusChanged { searchActive = it.isFocused }
                )
            }
            // What the % and the small icon of the downloaded surahs mean. The line is always there, empty
            // if needed, so that the list does not jump when the % (or the list of downloads) arrive.
            val downloadedLegend = downloaded.isNotEmpty()
            item(key = "explication") {
                if ((showPercentages || downloadedLegend) && query.isBlank()) {
                    Column(Modifier.padding(start = 4.dp, bottom = 8.dp)) {
                        if (showPercentages) {
                            Text(
                                stringResource(R.string.quran_list_percent_legend),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (downloadedLegend) {
                            Row(
                                Modifier.padding(top = if (showPercentages) 4.dp else 0.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.DownloadDone, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    stringResource(R.string.quran_list_downloaded_legend),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            if (surahs.isEmpty()) {
                item(key = "vide") {
                    Text(
                        stringResource(R.string.quran_list_no_result, query.trim()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 24.dp)
                    )
                }
            }
            itemsIndexed(surahs, key = { _, s -> s.number }) { i, s ->
                val pct = percentages?.get(s.number) ?: 0
                // Spaced tiles, like the Pixel settings: large corners at both ends of the list.
                val top = if (i == 0) 24.dp else 6.dp
                val bottom = if (i == surahs.lastIndex) 24.dp else 6.dp
                val isCurrent = s.number == current
                // TalkBack reads the tile in a single sentence: « Sourate 2, Al-Baqara, La Vache, 286 versets, tu comprends 12 % ».
                val verseCount = pluralStringResource(R.plurals.quran_verse_count, s.verseCount, s.verseCount)
                val lastReadLabel = stringResource(R.string.quran_list_last_read)
                val description = listOfNotNull(
                    stringResource(R.string.cd_quran_tile_surah, s.number),
                    s.name,
                    s.meaning,
                    verseCount,
                    stringResource(R.string.cd_quran_tile_understood, pct).takeIf { showPercentages },
                    stringResource(R.string.cd_quran_tile_downloaded).takeIf { s.number in downloaded },
                    stringResource(R.string.cd_quran_tile_last_read).takeIf { isCurrent }
                ).joinToString(", ")
                val openLabel = stringResource(R.string.cd_quran_open_surah)
                val openTile = { ctx.openSurah(s.number, if (isCurrent) lastRead?.verse ?: 0 else 0) }
                Row(
                    Modifier.fillMaxWidth().padding(bottom = TILE_SPACING)
                        .clip(RoundedCornerShape(top, top, bottom, bottom))
                        .background(
                            if (isCurrent) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            }
                        )
                        .clearAndSetSemantics {
                            contentDescription = description
                            role = Role.Button
                            onClick(openLabel) {
                                openTile()
                                true
                            }
                        }
                        // The current surah reopens where we were.
                        .clickable { openTile() }
                        // Same inner margins as the other tiles of the app (settings, groups).
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "${s.number}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        // The Arabic name is on the line of the French name, on the same baseline (before, it was
                        // centered on the whole tile, so lower than the French name).
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Row(Modifier.weight(1f).alignByBaseline(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    s.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f, fill = false),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (s.number in downloaded) {
                                    Icon(
                                        Icons.Rounded.DownloadDone,
                                        stringResource(R.string.cd_quran_downloaded),
                                        Modifier.padding(start = 6.dp).size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            s.arabicName?.let {
                                ArabicText(
                                    it,
                                    size = 20f,
                                    lineHeightFactor = 1.25f,
                                    modifier = Modifier.padding(start = 10.dp).alignByBaseline()
                                )
                            }
                        }
                        Text(
                            listOfNotNull(s.meaning, verseCount, lastReadLabel.takeIf { isCurrent })
                                .joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (showPercentages) {
                        Column(Modifier.padding(start = 12.dp), horizontalAlignment = Alignment.End) {
                            Text(
                                stringResource(R.string.common_percent, pct),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            LinearProgressIndicator(
                                progress = { pct / 100f },
                                modifier = Modifier.width(48.dp).padding(top = 4.dp),
                                strokeCap = StrokeCap.Round,
                                gapSize = 0.dp,
                                drawStopIndicator = {}
                            )
                        }
                    }
                }
            }
        }
        FloatingSearch(
            search,
            listState,
            SEARCH_KEY,
            SEARCH_INDEX,
            query,
            { query = it },
            searchPlaceholder,
            hazeState,
            Modifier.align(Alignment.TopEnd)
        )
    }
}

/** The key and the place, in the list, of the search field (after the title and « Reprendre »). */
private const val SEARCH_KEY = "recherche"
private const val SEARCH_INDEX = 2

/** The card at the top of the list: resume reading where we had stopped, by reading or by listening. */
@Composable
private fun ResumeCard(name: String, verse: Int, alreadyRead: Boolean, onRead: (Int) -> Unit, onListen: (Int) -> Unit) {
    val c = MaterialTheme.colorScheme
    // Two ways to resume at the same place: read, or listen to the recitation from this verse.
    Column(
        Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(24.dp))
            .background(c.primary)
            .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 10.dp)
    ) {
        Text(
            stringResource(if (alreadyRead) R.string.quran_resume else R.string.quran_start_with),
            style = MaterialTheme.typography.labelLarge,
            color = c.onPrimary
        )
        Text(
            if (verse > 0) stringResource(R.string.quran_resume_verse, name, verse) else name,
            style = MaterialTheme.typography.titleMedium,
            color = c.onPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onRead(verse) },
                colors = ButtonDefaults.buttonColors(containerColor = c.onPrimary, contentColor = c.primary),
                contentPadding = ButtonDefaults.ButtonWithIconContentPadding
            ) {
                Icon(Icons.AutoMirrored.Rounded.MenuBook, null, Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.quran_read))
            }
            OutlinedButton(
                onClick = { onListen(verse) },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = c.onPrimary),
                border = BorderStroke(1.dp, c.onPrimary.copy(alpha = 0.6f)),
                contentPadding = ButtonDefaults.ButtonWithIconContentPadding
            ) {
                Icon(Icons.Rounded.PlayArrow, null, Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.quran_listen))
            }
        }
    }
}
