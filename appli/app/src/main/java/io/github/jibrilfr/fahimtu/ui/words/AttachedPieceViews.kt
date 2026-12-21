package io.github.jibrilfr.fahimtu.ui.words

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.Morpheme
import io.github.jibrilfr.fahimtu.data.QuranWord
import io.github.jibrilfr.fahimtu.data.Reference
import io.github.jibrilfr.fahimtu.data.WordDatabase
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.SmallPhonetic
import io.github.jibrilfr.fahimtu.ui.components.basePhonetic
import io.github.jibrilfr.fahimtu.ui.components.rememberAppHaptics
import io.github.jibrilfr.fahimtu.ui.components.rememberFormPhonetic
import io.github.jibrilfr.fahimtu.ui.isolateArabic
import io.github.jibrilfr.fahimtu.ui.quran.ColoredWord
import io.github.jibrilfr.fahimtu.ui.quran.partColor
import io.github.jibrilfr.fahimtu.ui.session.AnswerChoice
import io.github.jibrilfr.fahimtu.ui.session.AnswerState
import io.github.jibrilfr.fahimtu.ui.session.AnswerVerdict
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The word of the Quran at this place, cut into pieces. */
internal fun WordDatabase.wordAt(reference: Reference): QuranWord? =
    surahWords(reference.surah).getOrNull(reference.verse - 1)?.firstOrNull { it.reference.position == reference.position }

/** The example word of a piece, read off the main thread (null while it is read). */
@Composable
internal fun rememberExample(piece: AttachedPiece): QuranWord? {
    val database = LocalAppContext.current.database
    val word by produceState<QuranWord?>(null, piece) { value = withContext(Dispatchers.IO) { database.wordAt(piece.example) } }
    return word
}

/** The morphemes of the word database by key: the name and the explanation of each piece. */
@Composable
internal fun rememberMorphemes(): Map<String, Morpheme> {
    val database = LocalAppContext.current.database
    return remember(database) { database.morphemes.associateBy { it.key } }
}

/** The color of a piece, the same as inside the word. */
@Composable
internal fun pieceColor(piece: AttachedPiece, word: QuranWord): Color =
    word.parts.firstOrNull { it.key == piece.key }?.let { partColor(it, word.wordId) } ?: MaterialTheme.colorScheme.primary

/**
 * The discovery of a piece: the plain word, then the same word with the piece stuck to it, in color, and what it adds.
 * The second half arrives a moment later, so that the eye sees what changed.
 */
@Composable
internal fun PieceDiscovery(piece: AttachedPiece, word: QuranWord, morpheme: Morpheme, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val base = LocalAppContext.current.database.word(word.wordId)
    val shown = remember(piece) { MutableTransitionState(false).apply { targetState = true } }
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        base?.let {
            ArabicText(it.arabic, size = 34f, color = c.onSurfaceVariant, lineHeightFactor = 1.6f)
            SmallPhonetic(basePhonetic(it))
        }
        Text(stringResource(piece.before), style = MaterialTheme.typography.titleMedium, color = c.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Icon(Icons.Rounded.ArrowDownward, null, tint = c.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        AnimatedVisibility(shown, enter = fadeIn(tween(400, REVEAL_DELAY_MS)) + slideInVertically(tween(400, REVEAL_DELAY_MS)) { it / 6 }) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ColoredWord(word, size = 56f)
                SmallPhonetic(rememberFormPhonetic(word.form), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(piece.after),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
                PieceCard(morpheme, pieceColor(piece, word), withExplanation = true)
            }
        }
    }
}

private const val REVEAL_DELAY_MS = 500

/** A piece in its color, its meaning, and its explanation if [withExplanation]. */
@Composable
internal fun PieceCard(morpheme: Morpheme, color: Color, withExplanation: Boolean, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PieceTile(morpheme, color)
        Column(Modifier.weight(1f)) {
            Text(morpheme.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (withExplanation) {
                Text(
                    morpheme.explanation.isolateArabic(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PieceTile(morpheme: Morpheme, color: Color, size: Float = 26f) {
    Box(
        Modifier.widthIn(min = 72.dp).clip(RoundedCornerShape(14.dp)).background(color.copy(alpha = 0.14f))
            .padding(horizontal = 12.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ArabicText(morpheme.arabic.orEmpty(), size = size, color = color, lineHeightFactor = 1.6f)
            morpheme.arabic?.let { SmallPhonetic(rememberFormPhonetic(it), color = color) }
        }
    }
}

/**
 * « Que veut dire ce petit mot ? »: the word with its piece in color, then three answers. A mistake does not block: the
 * right answer is shown. [onAnswer] is called once, when an answer is chosen.
 */
@Composable
internal fun PieceQuestion(piece: AttachedPiece, word: QuranWord, seed: Long, onAnswer: () -> Unit, modifier: Modifier = Modifier) {
    val haptics = rememberAppHaptics()
    val morphemes = rememberMorphemes()
    val choices = remember(piece, seed) { AttachedWordsPath.choices(piece, seed).mapNotNull { morphemes[it.key] } }
    val right = morphemes[piece.key] ?: return
    var chosen by remember(piece, seed) { mutableStateOf<Morpheme?>(null) }
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        ColoredWord(word, size = 48f)
        SmallPhonetic(rememberFormPhonetic(word.form), style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(8.dp))
        PieceTile(right, pieceColor(piece, word), size = 34f)
        Text(
            stringResource(R.string.words_attached_question),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 14.dp)
        )
        choices.forEach { m ->
            AnswerChoice(
                m.name,
                when {
                    chosen == null -> AnswerState.NEUTRAL
                    m == right -> AnswerState.CORRECT
                    m == chosen -> AnswerState.WRONG
                    else -> AnswerState.DIMMED
                },
                onClick = {
                    if (chosen == null) {
                        chosen = m
                        haptics.answer(m == right)
                        onAnswer()
                    }
                }
            )
        }
        chosen?.let { AnswerVerdict(it == right, right.name) }
    }
}
