package io.github.jibrilfr.fahimtu.ui.words

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.components.SectionTitle
import io.github.jibrilfr.fahimtu.ui.components.TileGroup
import io.github.jibrilfr.fahimtu.ui.components.TitleBar
import io.github.jibrilfr.fahimtu.ui.isolateArabic
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors

/** Pieces that are not in the mini-lessons, only listed to look up. */
private val OTHER_PIECES = listOf("ي|VOC", "PRON|3FS", "PRON|1S")

/**
 * « Les petits mots collés », opened from the Words tab or a word sheet: the three mini-lessons, to do or to do again in
 * any order, then all the pieces on one page, to look up.
 */
@Composable
fun AttachedWordsLessonScreen(modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    val done by ctx.progress.lessons.collectAsStateWithLifecycle()
    val morphemes = rememberMorphemes()
    Column(modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.words_attached_tip_name), onBack = { ctx.nav.close() })
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                bottom = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding() + 24.dp
            )
        ) {
            item {
                Text(
                    stringResource(R.string.words_attached_intro).isolateArabic(),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 4.dp).padding(bottom = 16.dp)
                )
            }
            item {
                TileGroup {
                    AttachedWordsPath.lessons.forEach { lesson ->
                        val lessonDone = AttachedWordsPath.isDone(lesson, done)
                        TileRow(
                            stringResource(lesson.title),
                            subtitle = stringResource(if (lessonDone) R.string.words_mini_review else R.string.words_mini_duration),
                            onClick = { ctx.nav.open(Screen.AttachedWordsMiniLesson(lesson.number)) }
                        ) {
                            if (lessonDone) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    stringResource(R.string.cd_words_mini_done),
                                    tint = LocalAppColors.current.success
                                )
                            } else {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            if (AttachedWordsPath.next(done) != null) {
                item {
                    // For those who already know them: no lesson is offered any more.
                    TextButton(
                        onClick = {
                            ctx.progress.markLessonDone(ATTACHED_WORDS_LESSON)
                            ctx.nav.close()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.words_attached_already_known)) }
                }
            }
            item { SectionTitle(stringResource(R.string.words_mini_all_pieces)) }
            items((AttachedWordsPath.lessons.flatMap { l -> l.pieces.map { it.key } } + OTHER_PIECES).mapNotNull { morphemes[it] }) { m ->
                PieceCard(m, MaterialTheme.colorScheme.primary, withExplanation = true)
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
