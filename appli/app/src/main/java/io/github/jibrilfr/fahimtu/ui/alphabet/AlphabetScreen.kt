package io.github.jibrilfr.fahimtu.ui.alphabet

import android.content.res.Resources
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.ScrollToTopEffect
import io.github.jibrilfr.fahimtu.ui.Tab
import io.github.jibrilfr.fahimtu.ui.components.LocalBottomPadding
import io.github.jibrilfr.fahimtu.ui.components.LocalDisplayOptions
import io.github.jibrilfr.fahimtu.ui.components.ScreenTitle
import io.github.jibrilfr.fahimtu.ui.components.rememberAppHaptics
import io.github.jibrilfr.fahimtu.ui.pluralText
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors

/** Key of the vowels and signs lesson, saved in the progress: it must never change. */
const val VOWELS_LESSON = "alphabet:voyelles"

/** Key of the word reading lesson, saved in the progress: it must never change. */
const val WORDS_LESSON = "alphabet:mots"

/** Key of the lesson of a letter family, saved in the progress (« alphabet:f2 »): it must never change. */
fun familyLessonKey(family: LetterFamily) = "alphabet:${family.key}"

/** One of the 15 lessons of the tab, numbered from 1 to 15 in the order they are done. */
internal data class Lesson(
    val key: String,
    val number: Int,
    val screen: Screen,
    val title: String,
    /** The title is in Arabic (the letter families). */
    val arabicTitle: Boolean,
    /** A line under the title: the names of the letters. */
    val subtitle: String?,
    /** An Arabic preview, large enough to be read. */
    val preview: String?,
    /** The short name, for the progress card: « dâl, dhâl », « Voyelles et signes ». */
    val shortName: String,
    /** What TalkBack reads after « Leçon 4, ». */
    val description: String
)

/** The stages group the lessons: the 28 letters, then the vowels and signs, then reading words. */
internal class Stage(val number: Int, val title: String, val lessons: List<Lesson>)

internal enum class LessonState(@StringRes val labelRes: Int) {
    DONE(R.string.alphabet_state_done),
    NOW(R.string.alphabet_state_now),
    UPCOMING(R.string.alphabet_state_upcoming)
}

private fun stages(resources: Resources, academic: Boolean): List<Stage> {
    val familyCount = FAMILIES.size
    val vowelsAndSigns = resources.getString(R.string.alphabet_vowels_and_signs)
    val wordsTitle = resources.getString(R.string.alphabet_words_lesson_title)
    val readWords = resources.getString(R.string.alphabet_stage_words)
    return listOf(
        Stage(
            1,
            resources.getString(R.string.alphabet_stage_letters),
            FAMILIES.map { family ->
                val names = family.names(academic)
                Lesson(
                    familyLessonKey(family),
                    family.lessonNumber,
                    Screen.AlphabetLesson(family.key),
                    family.title,
                    arabicTitle = true,
                    subtitle = names,
                    preview = null,
                    shortName = names,
                    description = resources.getString(R.string.alphabet_lesson_letters_description, names)
                )
            }
        ),
        Stage(
            2,
            vowelsAndSigns,
            listOf(
                Lesson(
                    VOWELS_LESSON,
                    familyCount + 1,
                    Screen.AlphabetLesson("voyelles"),
                    resources.getString(R.string.alphabet_vowels_lesson_title),
                    arabicTitle = false,
                    subtitle = null,
                    preview = "بَ بِ بُ · بَا · بْ · بّ · بٌ",
                    shortName = vowelsAndSigns,
                    description = resources.getString(R.string.alphabet_vowels_lesson_description)
                )
            )
        ),
        Stage(
            3,
            readWords,
            listOf(
                Lesson(
                    WORDS_LESSON,
                    familyCount + 2,
                    Screen.AlphabetLesson("mots"),
                    wordsTitle,
                    arabicTitle = false,
                    subtitle = null,
                    preview = "رَبّ · يَوْم · كِتَاب",
                    shortName = readWords,
                    description = wordsTitle.lowercase()
                )
            )
        )
    )
}

/** The long press on a lesson: the lesson, its state, and where its row is (window coordinates). */
internal class LessonMenuRequest(val lesson: Lesson, val state: LessonState, val bounds: Rect)

/** Alphabet tab (specifications, §10): « Leçons » · « Toutes les lettres ». */
@Composable
fun AlphabetScreen(modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    val academic = LocalDisplayOptions.current.academicPhonetics
    val resources = LocalResources.current
    var selectedView by rememberSaveable { mutableIntStateOf(0) }
    val doneLessons by ctx.progress.lessons.collectAsStateWithLifecycle()
    val diskVersion by ctx.downloads.diskVersion.collectAsStateWithLifecycle()
    val hasSyllableSounds = remember(diskVersion) { ctx.downloads.isInstalled("alphabet") }
    val hasLetterNames = remember(diskVersion) { ctx.downloads.isInstalled("noms") }
    val haptics = rememberAppHaptics()
    val hazeState = rememberHazeState()
    var menu by remember { mutableStateOf<LessonMenuRequest?>(null) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    // Stage opening, chosen by hand: 0 = according to the progress (the current stage is open), 1 = open, 2 = collapsed.
    var stageChoices by rememberSaveable { mutableStateOf(IntArray(3)) }
    BackHandler(enabled = menu != null) { menu = null }

    val toggleDone: (Lesson) -> Unit = { lesson ->
        if (lesson.key in doneLessons) ctx.progress.unmarkLesson(lesson.key) else ctx.progress.markLessonDone(lesson.key)
    }
    val openMenu: (Lesson, LessonState, Rect) -> Unit = { lesson, state, bounds ->
        haptics.longPress()
        menu = LessonMenuRequest(lesson, state, bounds)
    }

    val gridState = rememberLazyGridState()
    ScrollToTopEffect { gridState.animateScrollToItem(0) }
    Box(modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInWindow() }) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(4),
            modifier = Modifier.fillMaxSize().hazeSource(hazeState),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 16.dp,
                bottom = LocalBottomPadding.current
            ),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(span = { GridItemSpan(4) }) {
                Column {
                    ScreenTitle(stringResource(R.string.alphabet_title), Modifier.padding(start = 4.dp, bottom = 12.dp))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                        listOf(
                            stringResource(R.string.alphabet_tab_lessons),
                            stringResource(R.string.alphabet_tab_all_letters)
                        ).forEachIndexed { i, label ->
                            SegmentedButton(selectedView == i, {
                                selectedView = i
                                menu = null
                            }, SegmentedButtonDefaults.itemShape(i, 2), Modifier.fillMaxHeight()) {
                                // In a large font, the text wraps instead of touching the edge.
                                Text(label, textAlign = TextAlign.Center, maxLines = 2)
                            }
                        }
                    }
                    // Both come together; an alphabet installed before the letter names existed only lacks the names.
                    if (!hasSyllableSounds) {
                        SoundsBanner(stringResource(R.string.alphabet_banner_pack)) {
                            ctx.openSoundDownloads("alphabet")
                        }
                    } else if (!hasLetterNames) {
                        SoundsBanner(
                            stringResource(R.string.alphabet_banner_letter_names, letter(1).name(academic), letter(2).name(academic))
                        ) { ctx.openSoundDownloads("noms") }
                    }
                }
            }
            if (selectedView == 0) {
                val stages = stages(resources, academic)
                val allLessons = stages.flatMap { it.lessons }
                // The next lesson to do: the first one not done yet, in order.
                val nextLesson = allLessons.firstOrNull { it.key !in doneLessons }
                item(span = { GridItemSpan(4) }) {
                    Column {
                        ProgressCard(nextLesson, doneCount = allLessons.count { it.key in doneLessons }, total = allLessons.size)
                        if (nextLesson == null) AlphabetDoneCard()
                    }
                }
                stages.forEachIndexed { i, stage ->
                    item(span = { GridItemSpan(4) }) {
                        val isCurrent = nextLesson != null && stage.lessons.any { it.key == nextLesson.key }
                        val expanded = when (stageChoices[i]) {
                            1 -> true
                            2 -> false
                            else -> isCurrent
                        }
                        StageBlock(
                            stage,
                            doneLessons,
                            nextLesson,
                            expanded,
                            onToggleExpand = { stageChoices = stageChoices.copyOf().also { it[i] = if (expanded) 2 else 1 } },
                            hiddenLessonKey = menu?.lesson?.key,
                            openMenu = openMenu,
                            toggleDone = toggleDone
                        )
                    }
                }
            } else {
                item(span = { GridItemSpan(4) }) {
                    // The three vowels, in the transcription of the Phonetics setting.
                    val vowels = if (academic) "a · i · u" else "a · i · ou"
                    Text(
                        stringResource(R.string.alphabet_grid_intro, vowels),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }
                item(span = { GridItemSpan(4) }) { VowelChoice(academic) }
                // Reference table: traditional alphabetical order, from right to left.
                items(LETTERS.chunked(4).flatMap { it.reversed() }, key = { it.number }) { letter -> LetterCell(letter, academic) }
            }
        }

        menu?.let { request ->
            LessonLongPressMenu(
                request,
                origin,
                hazeState,
                onClose = { menu = null },
                onToggleCompletion = {
                    toggleDone(request.lesson)
                    menu = null
                }
            )
        }
    }
}

/** The banner that leads to Sons hors ligne when sounds of the tab are missing. */
@Composable
private fun SoundsBanner(text: String, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .clickable(onClickLabel = stringResource(R.string.cd_common_open_offline_sounds), onClick = onOpen).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.CloudDownload, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
        Spacer(Modifier.width(12.dp))
        Text(
            text,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

/**
 * At the top of the lessons, a thin card: where you are (« Leçon 4 sur 15 ») with a progress bar, and the
 * « Continuer » button that opens the next lesson to do. When everything is done, a single line with a check mark.
 */
@Composable
private fun ProgressCard(nextLesson: Lesson?, doneCount: Int, total: Int) {
    val ctx = LocalAppContext.current
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(20.dp)).background(c.surfaceContainerLow)
            .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (nextLesson == null) {
            Icon(Icons.Rounded.CheckCircle, null, tint = LocalAppColors.current.success)
            Spacer(Modifier.width(12.dp))
            Text(stringResource(R.string.alphabet_all_done), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text("$total / $total", style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
        } else {
            val description =
                pluralText(R.plurals.cd_alphabet_progress, doneCount, nextLesson.number, total, nextLesson.shortName, doneCount)
            val position = stringResource(R.string.alphabet_progress_lesson, nextLesson.number, total)
            Column(Modifier.weight(1f).clearAndSetSemantics { contentDescription = description }) {
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(position) }
                        withStyle(SpanStyle(color = c.onSurfaceVariant)) { append(" · ${nextLesson.shortName}") }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { doneCount / total.toFloat() },
                    modifier = Modifier.fillMaxWidth().height(4.dp),
                    strokeCap = StrokeCap.Round,
                    gapSize = 0.dp,
                    drawStopIndicator = {}
                )
            }
            Spacer(Modifier.width(12.dp))
            Button(onClick = { ctx.nav.open(nextLesson.screen) }, contentPadding = PaddingValues(start = 16.dp, end = 10.dp)) {
                Text(stringResource(R.string.common_continue))
                Icon(Icons.Rounded.ChevronRight, null, Modifier.size(18.dp))
            }
        }
    }
}

/** « Bravo, tu sais lire ! » with the « Masquer l'onglet » button: the tab does not disappear by itself. */
@Composable
private fun AlphabetDoneCard() {
    val ctx = LocalAppContext.current
    Column(
        Modifier.fillMaxWidth().padding(top = 16.dp).clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.tertiaryContainer).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            stringResource(R.string.alphabet_done_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            textAlign = TextAlign.Center
        )
        Text(
            stringResource(R.string.alphabet_done_text),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp)
        )
        Spacer(Modifier.height(12.dp))
        Button(onClick = {
            ctx.settings.update { it.copy(alphabetTab = false) }
            ctx.nav.tab = Tab.HOME
        }) { Text(stringResource(R.string.alphabet_hide_tab)) }
    }
}
