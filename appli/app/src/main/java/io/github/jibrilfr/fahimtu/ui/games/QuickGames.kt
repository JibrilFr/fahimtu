package io.github.jibrilfr.fahimtu.ui.games

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jibrilfr.fahimtu.data.Status
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.ui.AppContext
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.CardFront
import io.github.jibrilfr.fahimtu.ui.components.CardShape
import io.github.jibrilfr.fahimtu.ui.components.RecallButtons
import io.github.jibrilfr.fahimtu.ui.components.WordCardContent
import io.github.jibrilfr.fahimtu.ui.countLabel
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors
import kotlin.random.Random
import kotlinx.coroutines.delay

// ====================================================================== Cards (in both directions)

@Composable
fun CardsGame(
    words: List<Word>,
    onAnswer: (WordResult) -> Unit,
    onFinish: (GameResult) -> Unit,
    onQuit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ctx = LocalAppContext.current
    var index by remember { mutableIntStateOf(0) }
    val results = remember { mutableStateListOf<WordResult>() }
    if (words.isEmpty()) {
        EmptyGame(GameType.CARDS.title, onQuit, modifier)
        return
    }
    val word = words[index]
    // One card out of two in the other direction: French → Arabic.
    val toArabic = index % 2 == 1

    fun answer(known: Boolean) {
        val r = WordResult(word.id, known)
        results.add(r)
        onAnswer(r)
        if (index + 1 < words.size) {
            index++
        } else {
            onFinish(GameResult(results.toList(), "${results.count { it.correct }} / ${words.size}", detail = "mots sus"))
        }
    }

    GameFrame(GameType.CARDS.title, index / words.size.toFloat(), onQuit, modifier, trailing = "${index + 1} / ${words.size}") {
        // A new card for each word: it arrives face down, never showing its answer during the animation.
        key(index, word.id) {
            var flipped by remember { mutableStateOf(false) }
            val rotation by animateFloatAsState(if (flipped) 180f else 0f, tween(420), label = "flip")
            Box(
                Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp)
                    .graphicsLayer {
                        rotationY = rotation
                        cameraDistance = 14f * density
                    }
                    .clip(CardShape).background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable(remember { MutableInteractionSource() }, null, enabled = !flipped) { flipped = true },
                contentAlignment = Alignment.Center
            ) {
                val card = ctx.progress.card(word.id)
                val badge = card.status.label
                if (rotation <= 90f) {
                    CardFront(
                        {
                            if (toArabic) {
                                Text(
                                    word.meaning,
                                    fontSize = 30.sp,
                                    lineHeight = 36.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                            } else {
                                ArabicText(word.arabic, size = 72f, lineHeightFactor = 1.4f)
                            }
                        },
                        if (toArabic) "Quel est le mot arabe ? Touche pour voir" else "Que veut dire ce mot ? Touche pour voir",
                        word.id,
                        badge
                    )
                } else {
                    Box(Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }) {
                        // « Je le connais déjà » only for a word that is not already known (otherwise the link would remove it).
                        val alreadyKnown = card.alreadyKnown || card.status == Status.LEARNED
                        WordCardContent(
                            word,
                            badge,
                            onKnowAlready = if (alreadyKnown) {
                                null
                            } else {
                                {
                                    markKnownDuringGame(ctx, word.id)
                                    answer(true)
                                }
                            }
                        )
                    }
                }
            }
            if (!flipped) {
                Button({ flipped = true }, Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp)) {
                    Text("Voir la réponse", style = MaterialTheme.typography.titleMedium)
                }
            } else {
                // In the games, only the misses count: no « revient dans… ».
                RecallButtons(
                    null,
                    null,
                    onDontKnow = { answer(false) },
                    onKnow = { answer(true) },
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
        }
    }
}

/**
 * « Je le connais déjà » during a game: the word counts as known. « Annuler » only reverts this choice, not the whole
 * previous card: the game's answer, saved right after, is kept.
 */
private fun markKnownDuringGame(ctx: AppContext, wordId: Int) {
    val before = ctx.progress.card(wordId).alreadyKnown
    ctx.progress.save(ctx.progress.card(wordId).copy(alreadyKnown = true))
    ctx.showMessage("Marqué comme su") { ctx.progress.save(ctx.progress.card(wordId).copy(alreadyKnown = before)) }
}

/** A big answer button (Sprint), with an icon so as not to rely on color alone. */
@Composable
private fun BigButton(
    text: String,
    icon: ImageVector,
    containerColor: Color,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier.heightIn(min = 64.dp).clip(RoundedCornerShape(24.dp)).background(containerColor).clickable(onClick = onClick).padding(
            horizontal = 8.dp
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, null, tint = tint)
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
}

// ====================================================================== Pairs

/** A side of Pairs: the Arabic words on the left, the meanings on the right. */
private enum class Side { ARABIC, MEANING }

/**
 * Pairs: match 5 Arabic words with their meaning, in rounds of 5. The user can start from either side.
 * Never two tiles with the same meaning. The record is the total time (in tenths of a second), one per number of pairs.
 */
@Composable
fun PairsGame(
    allWords: List<Word>,
    count: Int,
    paused: Boolean,
    onAnswer: (WordResult) -> Unit,
    onFinish: (GameResult) -> Unit,
    onQuit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rounds = remember {
        val unique = Games.distinctPairWords(allWords)
        unique.take(count.coerceAtLeast(5)).chunked(5).filter { it.size == 5 }.ifEmpty { listOf(unique.take(5)) }
    }
    if (rounds.first().size < 2) {
        EmptyGame(GameType.PAIRS.title, onQuit, modifier)
        return
    }
    var round by remember { mutableIntStateOf(0) }
    val results = remember { mutableStateListOf<WordResult>() }
    val stopwatch by rememberStopwatch(paused)

    val words = rounds[round]
    val left = remember(round) { words.shuffled() }
    val right = remember(round) { words.shuffled() }
    val found = remember(round) { mutableStateListOf<Int>() }
    var selection by remember(round) { mutableStateOf<Pair<Side, Int>?>(null) }
    var mistake by remember(round) { mutableStateOf<Pair<Int, Int>?>(null) }
    val missed = remember(round) { mutableStateListOf<Int>() }
    val total = rounds.sumOf { it.size }

    LaunchedEffect(mistake) {
        if (mistake != null) {
            delay(500)
            mistake = null
        }
    }
    val currentOnFinish by rememberUpdatedState(onFinish)
    LaunchedEffect(found.size) {
        if (found.size == words.size) {
            delay(350)
            if (round + 1 < rounds.size) {
                round++
            } else {
                val tenths = (stopwatch / 100).toInt()
                currentOnFinish(
                    GameResult(
                        results.toList(),
                        Games.formatRecord(GameType.PAIRS, tenths),
                        tenths,
                        detail = "pour relier ${countLabel(total, "paire")}",
                        recordSize = total
                    )
                )
            }
        }
    }

    fun onTileClick(side: Side, id: Int) {
        val s = selection
        when {
            // Nothing selected, or a change of mind on the same side: (re)select.
            s == null || s.first == side -> selection = side to id

            // One tile on each side: right pair or mistake. The missed word is the one touched first.
            s.second == id -> {
                found.add(id)
                selection = null
                val r = WordResult(id, id !in missed)
                results.add(r)
                onAnswer(r)
            }

            else -> {
                if (s.second !in missed) missed.add(s.second)
                mistake = if (side == Side.MEANING) s.second to id else id to s.second
                selection = null
            }
        }
    }

    val tenths = stopwatch / 100
    GameFrame(
        GameType.PAIRS.title,
        (round * 5 + found.size) / total.toFloat(),
        onQuit,
        modifier,
        trailing = "%d,%d s".format(tenths / 10, tenths % 10)
    ) {
        Text(
            "Relie chaque mot à son sens, en commençant par le côté que tu veux",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(vertical = 12.dp)
        )
        // One row per pair of tiles: the two columns stay aligned.
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            left.indices.forEach { i ->
                val l = left[i]
                val r = right[i]
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PairTile(
                        found = l.id in found,
                        selected = selection == (Side.ARABIC to l.id),
                        wrong = mistake?.first == l.id,
                        modifier = Modifier.weight(1f),
                        onClick = { onTileClick(Side.ARABIC, l.id) }
                    ) { ArabicText(l.arabic, size = 28f, lineHeightFactor = 1.6f) }
                    PairTile(
                        found = r.id in found,
                        selected = selection == (Side.MEANING to r.id),
                        wrong = mistake?.second == r.id,
                        modifier = Modifier.weight(1f),
                        onClick = { onTileClick(Side.MEANING, r.id) }
                    ) {
                        Text(
                            r.meaning,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PairTile(
    found: Boolean,
    selected: Boolean,
    wrong: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val c = MaterialTheme.colorScheme
    val success = LocalAppColors.current.success
    // A found pair fades (green outline, no background): the tiles still to play stay the most visible.
    val containerColor by animateColorAsState(
        when {
            found -> Color.Transparent
            wrong -> c.error.copy(alpha = 0.14f)
            selected -> c.primaryContainer
            else -> c.surfaceContainerHigh
        },
        label = "tile"
    )
    val borderColor = when {
        found -> success.copy(alpha = 0.6f)
        wrong -> c.error
        selected -> c.primary
        else -> Color.Transparent
    }
    Box(
        modifier.fillMaxHeight().heightIn(min = 72.dp).clip(RoundedCornerShape(20.dp))
            .background(containerColor).border(if (found) 1.dp else 2.dp, borderColor, RoundedCornerShape(20.dp))
            .clickable(enabled = !found, onClick = onClick).padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.alpha(if (found) 0.5f else 1f)) { content() }
        if (wrong) Icon(Icons.Rounded.Close, "Pas la bonne paire", tint = c.error, modifier = Modifier.align(Alignment.TopEnd).size(18.dp))
        if (found) Icon(Icons.Rounded.Check, "Paire trouvée", tint = success, modifier = Modifier.align(Alignment.TopEnd).size(18.dp))
    }
}

// ====================================================================== Sprint

/** Sprint: 60 seconds of true or false. The score (correct answers) is the record. */
@Composable
fun SprintGame(
    words: List<Word>,
    random: Random,
    paused: Boolean,
    onAnswer: (WordResult) -> Unit,
    onFinish: (GameResult) -> Unit,
    onQuit: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (words.isEmpty()) {
        EmptyGame(GameType.SPRINT.title, onQuit, modifier)
        return
    }
    // « 3, 2, 1 » before starting the stopwatch.
    var countdown by remember { mutableIntStateOf(3) }
    LaunchedEffect(Unit) {
        while (countdown > 0) {
            delay(700)
            countdown--
        }
    }
    if (countdown > 0) {
        GameFrame(GameType.SPRINT.title, null, onQuit, modifier) {
            Column(
                Modifier.weight(1f).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("Vrai ou faux, le plus vite possible", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                Text("$countdown", style = MaterialTheme.typography.displayLarge, color = MaterialTheme.colorScheme.primary)
            }
        }
        return
    }
    RunningSprintGame(words, random, paused, onAnswer, onFinish, onQuit, modifier)
}

@Composable
private fun RunningSprintGame(
    words: List<Word>,
    random: Random,
    paused: Boolean,
    onAnswer: (WordResult) -> Unit,
    onFinish: (GameResult) -> Unit,
    onQuit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ctx = LocalAppContext.current
    val haptics = LocalHapticFeedback.current
    val duration = 60_000L
    // The stopwatch stops when the app goes to the background (and during « Arrêter la partie ? »).
    val elapsed by rememberStopwatch(paused)
    val results = remember { mutableStateListOf<WordResult>() }
    var index by remember { mutableIntStateOf(0) }
    // The previous answer: right, or missed with the real meaning. Shown above, without coloring the next question.
    var previous by remember { mutableStateOf<Pair<Boolean, Word>?>(null) }

    // The question: a word and a meaning, right one time out of two.
    val question = remember(index) {
        val word = words[index % words.size]
        val right = random.nextBoolean()
        val meaning = if (right) word.meaning else Games.distractors(ctx.database, word, random, 1).firstOrNull()?.meaning ?: word.meaning
        Triple(word, meaning, right || meaning == word.meaning)
    }
    val finished = elapsed >= duration
    val currentOnFinish by rememberUpdatedState(onFinish)
    LaunchedEffect(finished) {
        if (finished) {
            val score = results.count { it.correct }
            currentOnFinish(GameResult(results.toList(), countLabel(score, "point"), score, detail = "bonnes réponses en 60 secondes"))
        }
    }

    fun answer(isTrue: Boolean) {
        if (finished) return
        val correct = isTrue == question.third
        haptics.performHapticFeedback(if (correct) HapticFeedbackType.Confirm else HapticFeedbackType.Reject)
        val r = WordResult(question.first.id, correct)
        results.add(r)
        onAnswer(r)
        previous = correct to question.first
        index++
    }

    val remaining = (duration - elapsed).coerceAtLeast(0) / 1000
    val appColors = LocalAppColors.current
    val c = MaterialTheme.colorScheme
    GameFrame(
        GameType.SPRINT.title,
        elapsed / duration.toFloat(),
        onQuit,
        modifier,
        trailing = "$remaining s · ${countLabel(results.count { it.correct }, "point")}"
    ) {
        // Reserved place: the line moves nothing when it appears.
        Box(Modifier.fillMaxWidth().heightIn(min = 36.dp).padding(vertical = 4.dp), contentAlignment = Alignment.CenterStart) {
            previous?.let { (correct, w) ->
                key(index) {
                    AnswerMessage(correct, if (correct) "Juste !" else "Raté : ce mot voulait dire « ${w.meaning} »")
                }
            }
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(c.surfaceContainerHigh).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            ArabicText(question.first.arabic, size = 56f)
            Spacer(Modifier.height(20.dp))
            Text("veut dire", color = c.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Text(
                question.second,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BigButton("Faux", Icons.Rounded.Close, c.error.copy(alpha = 0.14f), c.error, { answer(false) }, Modifier.weight(1f))
            BigButton(
                "Vrai",
                Icons.Rounded.Check,
                appColors.success.copy(alpha = 0.18f),
                appColors.success,
                { answer(true) },
                Modifier.weight(1f)
            )
        }
    }
}
