package io.github.jibrilfr.fahimtu.ui.quran

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.audio.Reciter
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.ScrollToTopEffect
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.LocalBottomPadding
import io.github.jibrilfr.fahimtu.ui.components.ScreenTitle
import io.github.jibrilfr.fahimtu.ui.components.TILE_SPACING
import io.github.jibrilfr.fahimtu.ui.countLabel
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
    val focus = LocalFocusManager.current
    val cards by ctx.progress.cards.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var searchActive by remember { mutableStateOf(false) }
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
        listState.scrollToItem(0)
    }
    // Tapping the Quran tab while already on it: back to the top of the list.
    ScrollToTopEffect { listState.animateScrollToItem(0) }
    // The keyboard closes as soon as the list is scrolled.
    LaunchedEffect(listState.isScrollInProgress) { if (listState.isScrollInProgress) focus.clearFocus() }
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
    // The search field gets thinner when going down the list, and gets back its size as soon as we scroll up a bit.
    val density = LocalDensity.current
    val compactWanted = remember { mutableStateOf(false) }
    val scrollDirection = remember(density) {
        val threshold = with(density) { 12.dp.toPx() }
        object : NestedScrollConnection {
            private var total = 0f

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val dy = available.y
                if (dy == 0f) return Offset.Zero
                // We count the distance travelled in the same direction: a small tremor of the finger changes nothing.
                if ((dy < 0f) != (total < 0f)) total = 0f
                total += dy
                if (total < -threshold) {
                    compactWanted.value = true
                } else if (total > threshold) {
                    compactWanted.value = false
                }
                return Offset.Zero
            }
        }
    }

    // Where, in the list, the place reserved for the search field is (0 = stuck at the top).
    fun searchFieldOffset(): Int {
        val info = listState.layoutInfo
        val slot = info.visibleItemsInfo.firstOrNull { it.key == SEARCH_KEY } ?: return 0
        return (slot.offset - info.viewportStartOffset).coerceAtLeast(0)
    }
    val stuck by remember { derivedStateOf { listState.canScrollBackward && searchFieldOffset() == 0 } }
    val compactness by animateFloatAsState(
        if (stuck && compactWanted.value && !searchActive) 1f else 0f,
        tween(220),
        label = "compacite"
    )
    val shadow by animateFloatAsState(if (stuck) 1f else 0f, tween(150), label = "ombre")
    val background = MaterialTheme.colorScheme.background
    Box(modifier.fillMaxSize().statusBarsPadding().nestedScroll(scrollDirection)) {
        // The search field, placed above the list: it follows its reserved place in the list, then stays stuck
        // at the top when the list goes above it. Its background hides the tiles scrolling underneath.
        Column(Modifier.zIndex(1f).fillMaxWidth().offset { IntOffset(0, searchFieldOffset()) }) {
            Box(Modifier.fillMaxWidth().background(background).padding(horizontal = 16.dp, vertical = SEARCH_FIELD_MARGIN)) {
                SearchField(
                    query,
                    { query = it },
                    compactness,
                    Modifier.onFocusChanged { searchActive = it.isFocused }
                )
            }
            // A light gradient under the stuck field, so that the tiles are not cut sharply.
            Box(
                Modifier.fillMaxWidth().height(12.dp).graphicsLayer { alpha = shadow }
                    .background(Brush.verticalGradient(listOf(background, background.copy(alpha = 0f))))
            )
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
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
                ScreenTitle("Coran", Modifier.padding(start = 4.dp, top = 12.dp))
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
            // The place of the search field (drawn on top, see above).
            item(key = SEARCH_KEY) { Spacer(Modifier.fillMaxWidth().height(SEARCH_FIELD_HEIGHT + SEARCH_FIELD_MARGIN * 2)) }
            // What the % and the small icon of the downloaded surahs mean. The line is always there, empty
            // if needed, so that the list does not jump when the % (or the list of downloads) arrive.
            val downloadedLegend = downloaded.isNotEmpty()
            item(key = "explication") {
                if ((showPercentages || downloadedLegend) && query.isBlank()) {
                    Column(Modifier.padding(start = 4.dp, bottom = 8.dp)) {
                        if (showPercentages) {
                            Text(
                                "Le % montre la part des mots de chaque sourate que tu comprends déjà.",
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
                                    "Récitation téléchargée : elle s’écoute sans connexion.",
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
                        "Aucune sourate ne correspond à « ${query.trim()} ». Essaie son numéro (de 1 à 114) ou son sens en français.",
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
                val description = listOfNotNull(
                    "Sourate ${s.number}",
                    s.name,
                    s.meaning,
                    countLabel(s.verseCount, "verset"),
                    "tu comprends $pct %".takeIf { showPercentages },
                    "récitation téléchargée".takeIf { s.number in downloaded },
                    "dernière lue".takeIf { isCurrent }
                ).joinToString(", ")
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
                            onClick("Ouvrir la sourate") {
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
                                        "Récitation téléchargée",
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
                            listOfNotNull(s.meaning, countLabel(s.verseCount, "verset"), "dernière lue".takeIf { isCurrent })
                                .joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (showPercentages) {
                        Column(Modifier.padding(start = 12.dp), horizontalAlignment = Alignment.End) {
                            Text("$pct %", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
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
    }
}

/** The key, in the list, of the place reserved for the search field. */
private const val SEARCH_KEY = "recherche"

/** The normal height of the search field, and its height when it gets thinner (list scrolled down). */
private val SEARCH_FIELD_HEIGHT = 56.dp
private val COMPACT_SEARCH_FIELD_HEIGHT = 44.dp

/** The space above and below the search field. */
private val SEARCH_FIELD_MARGIN = 8.dp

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
            if (alreadyRead) "Reprendre" else "Commencer par",
            style = MaterialTheme.typography.labelLarge,
            color = c.onPrimary
        )
        Text(
            name + if (verse > 0) " · verset $verse" else "",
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
                Text("Lire")
            }
            OutlinedButton(
                onClick = { onListen(verse) },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = c.onPrimary),
                border = BorderStroke(1.dp, c.onPrimary.copy(alpha = 0.6f)),
                contentPadding = ButtonDefaults.ButtonWithIconContentPadding
            ) {
                Icon(Icons.Rounded.PlayArrow, null, Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text("Écouter")
            }
        }
    }
}

/**
 * The surah search field, as a pill. [compactness] goes from 0 (normal size) to 1 (thinner: less high,
 * text and icons a bit smaller), to leave more room to the list when it is scrolled.
 */
@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit, compactness: Float, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val focus = LocalFocusManager.current
    val normal = MaterialTheme.typography.bodyLarge
    val small = MaterialTheme.typography.bodyMedium
    val style = normal.copy(
        fontSize = lerp(normal.fontSize, small.fontSize, compactness),
        lineHeight = lerp(normal.lineHeight, small.lineHeight, compactness),
        color = c.onSurface
    )
    val iconSize = lerp(24.dp, 20.dp, compactness)
    BasicTextField(
        query,
        onQueryChange,
        modifier.fillMaxWidth().height(lerp(SEARCH_FIELD_HEIGHT, COMPACT_SEARCH_FIELD_HEIGHT, compactness)),
        textStyle = style,
        singleLine = true,
        cursorBrush = SolidColor(c.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
        decorationBox = { field ->
            Row(
                Modifier.fillMaxSize().clip(CircleShape).background(c.surfaceContainerHigh)
                    .padding(start = lerp(16.dp, 14.dp, compactness), end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Search, null, Modifier.size(iconSize), tint = c.onSurfaceVariant)
                Spacer(Modifier.width(lerp(12.dp, 10.dp, compactness)))
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            "Nom, sens ou numéro",
                            style = style,
                            color = c.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    field()
                }
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Rounded.Close, "Effacer la recherche", Modifier.size(iconSize), tint = c.onSurfaceVariant)
                    }
                }
            }
        }
    )
}
