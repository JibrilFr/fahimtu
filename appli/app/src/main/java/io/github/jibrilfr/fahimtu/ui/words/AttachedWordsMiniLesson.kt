package io.github.jibrilfr.fahimtu.ui.words

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.components.rememberAppHaptics
import io.github.jibrilfr.fahimtu.ui.isolateArabic
import io.github.jibrilfr.fahimtu.ui.session.SessionProgressBar

/**
 * A mini-lesson of « Les petits mots collés »: each piece is discovered on a word, then asked at once. Mistakes do not
 * block, and the lesson is done once its last question is answered.
 */
@Composable
fun AttachedWordsMiniLessonScreen(number: Int, modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    val lesson = AttachedWordsPath.lessons.firstOrNull { it.number == number } ?: return
    val haptics = rememberAppHaptics()
    // Two screens per piece: the discovery (even), then its question (odd); the last one is the end.
    var page by rememberSaveable { mutableIntStateOf(0) }
    val pageCount = lesson.pieces.size * 2
    val finished = page >= pageCount
    LaunchedEffect(finished) {
        if (finished) {
            AttachedWordsPath.keysWhenDone(lesson, ctx.progress.lessons.value).forEach(ctx.progress::markLessonDone)
            // The next lesson starts with a clean slate.
            ctx.settings.update { it.copy(attachedWordsTipPostponements = 0, attachedWordsTipPostponedOn = null) }
            haptics.success()
        }
    }
    Column(modifier.fillMaxSize().safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { ctx.nav.close() }) { Icon(Icons.Rounded.Close, stringResource(R.string.cd_words_mini_close)) }
            SessionProgressBar(page / pageCount.toFloat(), Modifier.weight(1f).padding(horizontal = 8.dp))
            Text(
                stringResource(R.string.words_mini_number, lesson.number, AttachedWordsPath.lessons.size),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 12.dp)
            )
        }
        AnimatedContent(page, Modifier.weight(1f), label = "page") { p ->
            if (p >= pageCount) {
                MiniLessonEnd(lesson, onClose = { ctx.nav.close() })
            } else {
                PiecePage(lesson.pieces[p / 2], question = p % 2 == 1, onNext = { if (page == p) page++ })
            }
        }
    }
}

@Composable
private fun PiecePage(piece: AttachedPiece, question: Boolean, onNext: () -> Unit) {
    val word = rememberExample(piece)
    val morpheme = rememberMorphemes()[piece.key]
    var answered by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (word != null && morpheme != null) {
                if (question) {
                    PieceQuestion(piece, word, seed = piece.key.hashCode().toLong(), onAnswer = { answered = true })
                } else {
                    PieceDiscovery(piece, word, morpheme)
                }
            }
        }
        Button(
            onClick = onNext,
            enabled = !question || answered,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp)
        ) { Text(stringResource(R.string.common_next), style = MaterialTheme.typography.titleMedium) }
    }
}

/** The end: all the pieces of the lesson at a glance. */
@Composable
private fun MiniLessonEnd(lesson: AttachedWordsMiniLesson, onClose: () -> Unit) {
    val morphemes = rememberMorphemes()
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                stringResource(R.string.words_mini_done_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Text(
                stringResource(R.string.words_mini_done_text).isolateArabic(),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp, bottom = 20.dp)
            )
            lesson.pieces.mapNotNull { morphemes[it.key] }.forEach { m ->
                PieceCard(m, MaterialTheme.colorScheme.primary, withExplanation = false)
                Spacer(Modifier.height(8.dp))
            }
        }
        Button(onClick = onClose, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp)) {
            Text(stringResource(R.string.common_continue), style = MaterialTheme.typography.titleMedium)
        }
    }
}
