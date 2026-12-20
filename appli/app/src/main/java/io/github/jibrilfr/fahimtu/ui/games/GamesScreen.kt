package io.github.jibrilfr.fahimtu.ui.games

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.Category
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.ScrollToTopEffect
import io.github.jibrilfr.fahimtu.ui.SessionType
import io.github.jibrilfr.fahimtu.ui.components.ChoiceList
import io.github.jibrilfr.fahimtu.ui.components.LocalBottomPadding
import io.github.jibrilfr.fahimtu.ui.components.LongPressAction
import io.github.jibrilfr.fahimtu.ui.components.LongPressMenu
import io.github.jibrilfr.fahimtu.ui.components.ScreenTitle
import io.github.jibrilfr.fahimtu.ui.components.rememberAppHaptics
import io.github.jibrilfr.fahimtu.ui.pluralText
import io.github.jibrilfr.fahimtu.ui.quantityText
import io.github.jibrilfr.fahimtu.ui.settings.SettingItem
import io.github.jibrilfr.fahimtu.ui.settings.openSetting
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun GameType.icon(): ImageVector = when (this) {
    GameType.CARDS -> Icons.Rounded.Style
    GameType.QUIZ -> Icons.Rounded.Quiz
    GameType.PAIRS -> Icons.Rounded.SwapHoriz
    GameType.SPRINT -> Icons.Rounded.Bolt
    GameType.CONTEXT -> Icons.Rounded.AutoStories
    GameType.ROOTS -> Icons.Rounded.AccountTree
    GameType.LISTENING -> Icons.Rounded.Headphones
    GameType.PLURALS -> Icons.Rounded.Layers
    GameType.VERB_FORMS -> Icons.Rounded.Extension
}

/** Why a game does not start, and what its tile does when touched. */
private sealed interface Blocker {
    val reason: String

    /** Something must be downloaded or turned on: the tile leads there. */
    data class ActionNeeded(override val reason: String, val action: () -> Unit) : Blocker

    /** Words are missing: the tile says so again and offers « Tous les mots ». */
    data class MissingWords(override val reason: String) : Blocker
}

/**
 * Games tab (specification, §8 and §16): the title « Choisis un jeu », the chip « Avec : Mes mots ▾ » which opens
 * the sheet of choices (words, filter, number of questions), then one tile per game.
 */
@Composable
fun GamesScreen(modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    val context = LocalContext.current
    val resources = LocalResources.current
    val cards by ctx.progress.cards.collectAsStateWithLifecycle()
    val settings by ctx.settings.settings.collectAsStateWithLifecycle()
    // Follows the downloads: the Listening tile unlocks as soon as the sound pack is installed.
    val soundsVersion by ctx.downloads.diskVersion.collectAsStateWithLifecycle()
    var source by rememberSaveable { mutableStateOf("mes") }
    var count by rememberSaveable { mutableIntStateOf(10) }
    var sheetOpen by rememberSaveable { mutableStateOf(false) }
    var rulesOf by rememberSaveable { mutableStateOf<GameType?>(null) }
    // The long press on a tile: the rest gets blurred and a menu opens under the tile.
    var pressed by remember { mutableStateOf<Pair<GameType, Rect>?>(null) }
    val tileBounds = remember { HashMap<GameType, Rect>() }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val hazeState = rememberHazeState()
    BackHandler(enabled = pressed != null) { pressed = null }
    val haptics = rememberAppHaptics()
    val words = remember(source, cards) { WordSource.words(source, ctx.database, cards) }
    val themes = remember(ctx.database) { ctx.database.words.mapNotNull { it.theme }.distinct().sorted() }
    val audio = remember(soundsVersion) { ctx.isWordAudioAvailable() }
    // The games lacking playable words (root, plural, sound…), computed off the main thread (plural resources).
    val missing by produceState<Map<GameType, Int>>(emptyMap(), words, audio) {
        value = withContext(Dispatchers.IO) {
            GameType.entries.mapNotNull { game ->
                Games.missingReason(game, words, ctx.database) { id -> audio && ctx.sounds.wordFile(id).exists() }?.let { game to it }
            }.toMap()
        }
    }
    val allWithoutFilter = WordSource.wordSet(source) == "tous" && WordSource.filter(source) == null

    fun missingWords(reason: Int) = Blocker.MissingWords(resources.quantityText(reason, MIN_WORDS, MIN_WORDS))

    fun blocker(game: GameType): Blocker? = when {
        game == GameType.LISTENING && !audio ->
            Blocker.ActionNeeded(resources.getString(R.string.games_blocker_sound)) { ctx.openSoundDownloads("mots") }

        game == GameType.PLURALS && !settings.pluralsModule ->
            Blocker.ActionNeeded(resources.getString(R.string.games_blocker_plurals)) {
                ctx.openSetting(SettingItem.PLURALS)
            }

        game == GameType.VERB_FORMS && !settings.formsModule ->
            Blocker.ActionNeeded(resources.getString(R.string.games_blocker_verb_forms)) {
                ctx.openSetting(SettingItem.VERB_FORMS)
            }

        words.size < MIN_WORDS -> missingWords(R.plurals.games_missing_words)

        else -> missing[game]?.let { missingWords(it) }
    }

    // The available games first, then those that are not.
    val games = GameType.entries.map { it to blocker(it) }.sortedBy { it.second != null }
    val listState = rememberLazyListState()
    ScrollToTopEffect { listState.animateScrollToItem(0) }

    fun recordOf(game: GameType): Int? = when (game) {
        GameType.PAIRS -> Games.record(context, game, count)
        GameType.SPRINT -> Games.record(context, game, 0)
        else -> null
    }

    Box(modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInWindow() }) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().hazeSource(hazeState),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 16.dp,
                bottom = LocalBottomPadding.current
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { ScreenTitle(stringResource(R.string.games_screen_title), Modifier.padding(start = 4.dp)) }
            item { SourceChip(source, count, words.size) { sheetOpen = true } }
            if (words.size < MIN_WORDS) item { NotEnoughWordsCard(source, words.size) { source = it } }
            // Two tiles per row, of the same height.
            items(games.chunked(2)) { row ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { (game, b) ->
                        val place = Modifier.weight(1f).onGloballyPositioned { tileBounds[game] = it.boundsInWindow() }
                            // Lifted by the menu: its place stays empty.
                            .graphicsLayer { alpha = if (pressed?.first == game) 0f else 1f }
                        GameTile(game, count, b, recordOf(game), modifier = place, onLongClick = {
                            haptics.longPress()
                            tileBounds[game]?.let { pressed = game to it }
                        }, onClick = {
                            when (b) {
                                null -> ctx.nav.open(Screen.Game(game, source, count))

                                is Blocker.ActionNeeded -> b.action()

                                is Blocker.MissingWords ->
                                    if (allWithoutFilter) {
                                        ctx.showMessage(b.reason)
                                    } else {
                                        ctx.showMessage(
                                            resources.getString(R.string.games_missing_among_these, b.reason),
                                            resources.getString(R.string.games_set_all)
                                        ) { source = "tous" }
                                    }
                            }
                        })
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        pressed?.let { (game, bounds) ->
            val rules = LongPressAction(stringResource(R.string.cd_games_rules), Icons.AutoMirrored.Rounded.HelpOutline) { rulesOf = game }
            LongPressMenu(bounds, origin, hazeState, RoundedCornerShape(28.dp), listOf(rules), onDismiss = { pressed = null }) {
                GameTile(game, count, blocker(game), recordOf(game), onClick = {}, onLongClick = {}, Modifier.fillMaxSize())
            }
        }
    }

    rulesOf?.let { GameRulesDialog(it, onDismiss = { rulesOf = null }) }
    if (sheetOpen) {
        SourceSheet(
            source,
            count,
            themes,
            onSourceChange = { source = it },
            onCountChange = { count = it },
            onDismiss = { sheetOpen = false }
        )
    }
}

/** Approximate duration of a game. */
@Composable
private fun GameType.duration(count: Int): String {
    val factor = if (count >= 20) 2 else 1
    return when (this) {
        GameType.SPRINT -> stringResource(R.string.games_duration_sprint)
        GameType.PAIRS -> stringResource(R.string.games_duration_about, factor)
        GameType.CARDS, GameType.CONTEXT -> stringResource(R.string.games_duration_about, 3 * factor)
        else -> stringResource(R.string.games_duration_about, 2 * factor)
    }
}

/** The chip « Avec : Mes mots ▾ »: what was chosen, in plain words, on lines that can wrap. */
@Composable
private fun SourceChip(source: String, questionCount: Int, wordCount: Int, onOpen: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.clip(RoundedCornerShape(20.dp)).background(c.secondaryContainer)
            .clickable(onClickLabel = stringResource(R.string.cd_games_change_words), onClick = onOpen)
            .padding(start = 16.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f, fill = false)) {
            Text(
                stringResource(R.string.games_source_chip, WordSource.label(source)),
                style = MaterialTheme.typography.titleSmall,
                color = c.onSecondaryContainer
            )
            Text(
                stringResource(
                    R.string.games_two_parts,
                    pluralText(R.plurals.games_word_count, wordCount, wordCount),
                    pluralText(R.plurals.games_question_count, questionCount, questionCount)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = c.onSecondaryContainer
            )
        }
        Spacer(Modifier.width(4.dp))
        Icon(Icons.Rounded.ArrowDropDown, null, tint = c.onSecondaryContainer)
    }
}

/** The chip's sheet: which words (explained), the number of questions, then an optional filter. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SourceSheet(
    source: String,
    count: Int,
    themes: List<String>,
    onSourceChange: (String) -> Unit,
    onCountChange: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val filter = WordSource.filter(source)

    fun withFilter(f: String?) = WordSource.wordSet(source) + (f?.let { "|$it" } ?: "")
    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp)) {
            item {
                Text(
                    stringResource(R.string.games_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 4.dp, bottom = 16.dp)
                )
                val sets = WordSource.SETS
                val selected = sets.indexOfFirst { it.first == WordSource.wordSet(source) }.coerceAtLeast(0)
                ChoiceList(sets.map { stringResource(it.second) to stringResource(it.third) }, selected, onSelect = { i ->
                    onSourceChange(sets[i].first + (filter?.let { "|$it" } ?: ""))
                })
            }
            item {
                SheetTitle(stringResource(R.string.games_sheet_question_count))
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf(10, 20).forEachIndexed { i, n ->
                        SegmentedButton(count == n, { onCountChange(n) }, SegmentedButtonDefaults.itemShape(i, 2), Modifier.weight(1f)) {
                            Text(pluralText(R.plurals.games_question_count, n, n))
                        }
                    }
                }
                Text(
                    stringResource(R.string.games_sheet_sprint_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp)
                )
            }
            item {
                SheetTitle(stringResource(R.string.games_sheet_filter))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = filter == null,
                        onClick = { onSourceChange(withFilter(null)) },
                        label = { Text(stringResource(R.string.games_sheet_no_filter)) }
                    )
                }
            }

            fun section(@StringRes title: Int, @StringRes explanation: Int?, keys: List<String>) {
                item {
                    SheetTitle(stringResource(title), small = true)
                    if (explanation != null) {
                        Text(
                            stringResource(explanation),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        keys.forEach { k ->
                            FilterChip(
                                selected = k == filter,
                                onClick = { onSourceChange(withFilter(k)) },
                                label = { Text(WordSource.shortFilterLabel(k)) }
                            )
                        }
                    }
                }
            }
            section(R.string.games_sheet_frequent, R.string.games_sheet_frequent_explanation, listOf("p80", "p90", "p95"))
            section(R.string.games_sheet_by_category, null, Category.entries.map { "c:${it.storedName}" })
            section(R.string.games_sheet_by_theme, null, themes.map { "t:$it" })
            item {
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().padding(top = 20.dp).heightIn(min = 52.dp)) {
                    Text(stringResource(R.string.games_sheet_done))
                }
            }
        }
    }
}

@Composable
private fun SheetTitle(text: String, small: Boolean = false) {
    Text(
        text,
        style = if (small) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = if (small) 12.dp else 20.dp, bottom = 6.dp, start = 4.dp)
    )
}

/** Not enough words: we say why, and suggest what to do (buttons one below the other, full width). */
@Composable
private fun NotEnoughWordsCard(source: String, n: Int, onSourceChange: (String) -> Unit) {
    val ctx = LocalAppContext.current
    val set = WordSource.wordSet(source)
    val filter = WordSource.filter(source)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.secondaryContainer).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            when {
                set == "mes" && filter == null -> stringResource(R.string.games_not_enough_mine, MIN_WORDS)
                set == "garde" && filter == null -> pluralText(R.plurals.games_not_enough_kept, n, n, MIN_WORDS)
                else -> pluralText(R.plurals.games_not_enough_choice, n, n, MIN_WORDS)
            },
            color = MaterialTheme.colorScheme.onSecondaryContainer
        )
        if (set == "mes" && filter == null) {
            Button(onClick = { ctx.nav.open(Screen.Session(SessionType.ALL)) }, Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.games_do_session))
            }
        }
        if (set != "tous") {
            OutlinedButton(onClick = { onSourceChange("tous" + (filter?.let { "|$it" } ?: "")) }, Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.games_play_all_words))
            }
        } else if (filter != null) {
            OutlinedButton(onClick = { onSourceChange("tous") }, Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.games_play_all_words_no_filter))
            }
        }
    }
}

/**
 * The tile of a game. Available: filled, in color. Unavailable: clearly greyed out (no background, outline, padlock),
 * with its reason easy to read (« onSurfaceVariant » color, no transparency: contrast ≥ 4.5:1).
 */
@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun GameTile(
    game: GameType,
    count: Int,
    blocker: Blocker?,
    record: Int?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.colorScheme
    val available = blocker == null
    val shape = RoundedCornerShape(28.dp)
    val playLabel = stringResource(R.string.cd_games_play)
    val unavailable = stringResource(R.string.cd_games_unavailable)
    Column(
        modifier.fillMaxHeight().heightIn(min = 150.dp).clip(shape)
            .then(if (available) Modifier.background(c.surfaceContainerHigh) else Modifier.border(1.dp, c.outline, shape))
            .combinedClickable(
                role = Role.Button,
                onClickLabel = if (available) playLabel else null,
                onLongClickLabel = stringResource(R.string.cd_games_rules),
                onLongClick = onLongClick,
                onClick = onClick
            )
            .semantics { if (!available) stateDescription = unavailable }
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(
                    if (available) c.primaryContainer else c.surfaceContainerHighest
                ),
                contentAlignment = Alignment.Center
            ) { Icon(game.icon(), null, tint = if (available) c.onPrimaryContainer else c.onSurfaceVariant) }
            if (!available) {
                Spacer(Modifier.weight(1f))
                Icon(Icons.Rounded.Lock, null, tint = c.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(game.title, style = MaterialTheme.typography.titleMedium, color = if (available) c.onSurface else c.onSurfaceVariant)
        if (blocker == null) {
            Text(game.description, style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
            Text(
                game.duration(count),
                style = MaterialTheme.typography.labelSmall,
                color = c.primary,
                modifier = Modifier.padding(top = 4.dp)
            )
        } else {
            Text(blocker.reason, style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
        }
        if (record != null) {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.EmojiEvents, null, Modifier.size(16.dp), tint = c.primary)
                Spacer(Modifier.width(4.dp))
                Text(
                    stringResource(R.string.games_record, Games.formatRecord(LocalResources.current, game, record)),
                    style = MaterialTheme.typography.labelMedium,
                    color = c.primary,
                    textAlign = TextAlign.Start
                )
            }
        }
    }
}
