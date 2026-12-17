package io.github.jibrilfr.fahimtu.ui.games

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.review.ReviewCard
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.LocalDisplayOptions
import io.github.jibrilfr.fahimtu.ui.components.SoundCircle
import io.github.jibrilfr.fahimtu.ui.components.SoundState
import io.github.jibrilfr.fahimtu.ui.components.soundState
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * A game, from the first move to the end screen (score, missed words, Rejouer).
 * Each answer is saved right away ([onAnswer]): quitting midway loses nothing.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GameScreen(game: GameType, source: String, count: Int, modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    val context = LocalContext.current
    var gameNumber by remember { mutableIntStateOf(0) }
    var result by remember { mutableStateOf<GameResult?>(null) }
    var newRecord by remember { mutableStateOf<NewRecord?>(null) }
    var confirmQuit by remember { mutableStateOf(false) }
    // The cards before the game: to know which missed words will really come back sooner in the review.
    val cardsBefore = remember(gameNumber) { ctx.progress.cards.value }
    val answers = remember(gameNumber) { mutableStateListOf<WordResult>() }

    // Quit: if answers have already been given, we ask first.
    val onQuit: () -> Unit = {
        if (answers.isNotEmpty()) {
            confirmQuit = true
        } else {
            ctx.nav.close()
        }
    }
    BackHandler(enabled = result == null && ctx.nav.stack.lastOrNull() is Screen.Game) { onQuit() }
    if (confirmQuit) {
        AlertDialog(
            onDismissRequest = { confirmQuit = false },
            title = { Text(stringResource(R.string.games_quit_title)) },
            text = { Text(stringResource(R.string.games_quit_text)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmQuit = false
                    ctx.nav.close()
                }) { Text(stringResource(R.string.common_stop)) }
            },
            dismissButton = { TextButton(onClick = { confirmQuit = false }) { Text(stringResource(R.string.games_quit_dismiss)) } }
        )
    }

    val r = result
    if (r != null) {
        GameEnd(game, r, newRecord, cardsBefore, modifier = modifier, onReplay = {
            result = null
            newRecord = null
            gameNumber++
        }, onQuit = { ctx.nav.close() })
        return
    }
    // Each game draws its words at random (different seed on each « Rejouer »). The words and the questions
    // are prepared off the main thread, during a short loading: no stutter at the start of the game.
    val random = remember(gameNumber) { Random(System.nanoTime()) }
    val preparation by produceState<GamePreparation?>(null, gameNumber) {
        value = null
        value = withContext(Dispatchers.Default) {
            val words = WordSource.draw(source, WordSource.words(source, ctx.database, cardsBefore), random)
            val questions = when (game) {
                GameType.QUIZ -> quizQuestions(ctx.database, words.take(count), random)

                GameType.CONTEXT -> contextQuestions(ctx.database, words.take(count), random)

                GameType.ROOTS -> rootQuestions(ctx.database, words, count, random)

                GameType.LISTENING ->
                    listeningQuestions(ctx.database, words.filter { ctx.player.wordFile(it.id).exists() }.take(count), random)

                GameType.PLURALS -> pluralQuestions(ctx.database, words, count, random)

                GameType.VERB_FORMS -> verbFormQuestions(ctx.database, words, count, random)

                GameType.CARDS, GameType.PAIRS, GameType.SPRINT -> emptyList()
            }
            GamePreparation(gameNumber, words, questions)
        }
    }
    val p = preparation?.takeIf { it.gameNumber == gameNumber }
    if (p == null) {
        // The time to draw the words and the questions (an instant): the game frame, and an indicator only if
        // it lasts (no flicker when it is immediate).
        GameFrame(game.title, null, onQuit, modifier) {
            var showIndicator by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                delay(200)
                showIndicator = true
            }
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { if (showIndicator) LoadingIndicator() }
        }
        return
    }
    val words = p.words
    val onAnswer: (WordResult) -> Unit = { answer ->
        answers.add(answer)
        Games.applyResults(ctx, listOf(answer))
    }
    val onFinish: (GameResult) -> Unit = { end ->
        newRecord = end.recordValue?.let { Games.submitRecord(context, game, it, end.recordSize) }
        result = end
    }
    when (game) {
        GameType.CARDS -> CardsGame(words.take(count), onAnswer, onFinish, onQuit, modifier)

        // The questions are drawn once per game (not on each recomposition).
        GameType.QUIZ, GameType.CONTEXT, GameType.ROOTS, GameType.LISTENING, GameType.PLURALS, GameType.VERB_FORMS ->
            key(gameNumber) { MultipleChoiceGame(game, p.questions, onAnswer, onFinish, onQuit, modifier) }

        GameType.PAIRS -> PairsGame(words, count, confirmQuit, onAnswer, onFinish, onQuit, modifier)

        GameType.SPRINT -> SprintGame(words, random, confirmQuit, onAnswer, onFinish, onQuit, modifier)
    }
}

/** The words and the questions of a game, prepared off the main thread. */
private class GamePreparation(val gameNumber: Int, val words: List<Word>, val questions: List<GameQuestion>)

/**
 * A stopwatch in milliseconds that only runs while the app is in the foreground and the game is not
 * [paused] (for example during « Arrêter la partie ? »).
 */
@Composable
fun rememberStopwatch(paused: Boolean): State<Long> {
    val elapsed = remember { mutableLongStateOf(0L) }
    val isPaused by rememberUpdatedState(paused)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var last = SystemClock.elapsedRealtime()
            while (true) {
                delay(100)
                val t = SystemClock.elapsedRealtime()
                if (!isPaused) elapsed.longValue += t - last
                last = t
            }
        }
    }
    return elapsed
}

/** The common frame: close button, name of the game, progress, and a piece of info on the right (counter, stopwatch). */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GameFrame(
    title: String,
    progress: Float?,
    onQuit: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier.fillMaxSize().safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onQuit) { Icon(Icons.Rounded.Close, stringResource(R.string.cd_games_quit)) }
            Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                if (progress != null) {
                    val animatedProgress by animateFloatAsState(progress, label = "progress")
                    LinearWavyProgressIndicator(progress = { animatedProgress }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                }
            }
            if (trailing != null) {
                Text(
                    trailing,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 12.dp)
                )
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp), content = content)
    }
}

/** An impossible game (not enough words): we say so, rather than an empty screen. */
@Composable
fun EmptyGame(title: String, onQuit: () -> Unit, modifier: Modifier = Modifier) {
    GameFrame(title, null, onQuit, modifier) {
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                stringResource(R.string.games_empty),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(24.dp)
            )
            Button(onClick = onQuit) { Text(stringResource(R.string.games_back_to_games)) }
        }
    }
}

/**
 * An answer choice: French text or Arabic word, colored once the answer is given, with a ✓ or ✗ icon
 * (color alone is not enough). [subtitle]: the phonetics under an Arabic word; [trailingContent]: a button on the
 * right (the sound).
 */
@Composable
fun ChoiceButton(
    text: String,
    arabic: Boolean,
    state: ChoiceState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val success = LocalAppColors.current.success
    val c = MaterialTheme.colorScheme
    val (containerColor, borderColor) = when (state) {
        ChoiceState.NEUTRAL -> c.surfaceContainerHigh to Color.Transparent
        ChoiceState.CORRECT -> success.copy(alpha = 0.18f) to success
        ChoiceState.WRONG -> c.error.copy(alpha = 0.14f) to c.error
        ChoiceState.DIMMED -> c.surfaceContainerHigh.copy(alpha = 0.5f) to Color.Transparent
    }
    Row(
        modifier.fillMaxWidth().padding(vertical = 5.dp).heightIn(min = 56.dp).clip(RoundedCornerShape(20.dp)).background(containerColor)
            .border(2.dp, borderColor, RoundedCornerShape(20.dp))
            .clickable(enabled = state == ChoiceState.NEUTRAL, onClick = onClick)
            .padding(
                start = 20.dp,
                end = if (trailingContent != null) 8.dp else 16.dp,
                top = if (arabic) 4.dp else 14.dp,
                bottom = if (arabic) 4.dp else 14.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), horizontalAlignment = if (arabic) Alignment.CenterHorizontally else Alignment.Start) {
            if (arabic) ArabicText(text, size = 30f, lineHeightFactor = 1.6f) else Text(text, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        }
        when (state) {
            ChoiceState.CORRECT -> Icon(
                Icons.Rounded.CheckCircle,
                stringResource(R.string.cd_common_correct),
                tint = success,
                modifier = Modifier.padding(start = 8.dp)
            )

            ChoiceState.WRONG -> Icon(
                Icons.Rounded.Cancel,
                stringResource(R.string.cd_common_wrong),
                tint = c.error,
                modifier = Modifier.padding(start = 8.dp)
            )

            else -> Unit
        }
        trailingContent?.invoke()
    }
}

enum class ChoiceState { NEUTRAL, CORRECT, WRONG, DIMMED }

/** The message under the choices once the answer is given: ✓ or ✗ and a sentence (color alone is not enough). */
@Composable
fun AnswerMessage(correct: Boolean, text: String, modifier: Modifier = Modifier) {
    val color = if (correct) LocalAppColors.current.success else MaterialTheme.colorScheme.error
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(if (correct) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel, null, tint = color, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.titleSmall, maxLines = 2)
    }
}

@Composable
private fun GameEnd(
    game: GameType,
    result: GameResult,
    newRecord: NewRecord?,
    cardsBefore: Map<Int, ReviewCard>,
    onReplay: () -> Unit,
    onQuit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ctx = LocalAppContext.current
    val missed = result.results.filter { !it.correct }.map { it.wordId }.distinct().mapNotNull { ctx.database.word(it) }
    Column(
        modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))
        Text(game.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            result.score,
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )
        if (result.detail != null) {
            Text(
                result.detail,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        when (newRecord) {
            NewRecord.BETTER -> Text(
                stringResource(R.string.games_end_new_record),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.padding(top = 8.dp)
            )

            NewRecord.FIRST -> Text(
                stringResource(R.string.games_end_first_record),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.tertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp)
            )

            null -> Unit
        }
        if (missed.isEmpty() && result.results.isNotEmpty()) {
            Text(
                stringResource(R.string.games_end_no_mistake),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp)
            )
        }
        // The buttons right under the score: no need to scroll through the list of missed words.
        Spacer(Modifier.height(24.dp))
        Button(onClick = onReplay, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Text(stringResource(R.string.games_end_replay), style = MaterialTheme.typography.titleMedium)
        }
        OutlinedButton(onClick = onQuit, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(top = 8.dp)) {
            Text(stringResource(R.string.games_back_to_games))
        }
        if (missed.isNotEmpty()) {
            Spacer(Modifier.height(24.dp))
            Text(
                stringResource(R.string.common_to_review),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.fillMaxWidth()
            )
            // Only the words already in review (or kept) come back sooner; the others have not been learned yet.
            val inReview = missed.count { Games.comesBackSooner(cardsBefore[it.id]) }
            Text(
                stringResource(
                    when {
                        inReview == missed.size && missed.size == 1 -> R.string.games_end_missed_one_in_review
                        inReview == missed.size -> R.string.games_end_missed_all_in_review
                        inReview == 0 -> R.string.games_end_missed_none_in_review
                        else -> R.string.games_end_missed_some_in_review
                    }
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            )
            missed.forEach { w -> MissedWordRow(w) { ctx.nav.open(Screen.WordSheet(w.id)) } }
        }
    }
}

/** A missed word: the Arabic, its meaning, its pronunciation and, if the pack is there, its sound. */
@Composable
private fun MissedWordRow(word: Word, onClick: () -> Unit) {
    val ctx = LocalAppContext.current
    val display = LocalDisplayOptions.current
    val diskVersion by ctx.downloads.diskVersion.collectAsStateWithLifecycle()
    val hasSound = remember(word.id, diskVersion) { ctx.soundState(word.id) == SoundState.AVAILABLE }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 8.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ArabicText(word.arabic, size = 26f, color = LocalAppColors.current.categoryColor(word.category), modifier = Modifier.width(96.dp))
        Column(Modifier.weight(1f)) {
            Text(word.meaning, style = MaterialTheme.typography.bodyLarge)
            if (display.phonetics) {
                Text(
                    if (display.academicPhonetics) word.academicPhonetic else word.frenchPhonetic,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (hasSound) SoundCircle({ ctx.playWord(word.id) }, stringResource(R.string.cd_games_listen_word, word.meaning))
    }
}
