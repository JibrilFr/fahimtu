package io.github.jibrilfr.fahimtu.ui.words

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.data.Morpheme
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.SectionTitle
import io.github.jibrilfr.fahimtu.ui.components.TitleBar
import io.github.jibrilfr.fahimtu.ui.session.AnswerChoice
import io.github.jibrilfr.fahimtu.ui.session.AnswerState
import io.github.jibrilfr.fahimtu.ui.session.AnswerVerdict
import io.github.jibrilfr.fahimtu.ui.session.SessionProgressBar

/** Key of the lesson in the progress database (stored value: do not change). */
const val ATTACHED_WORDS_LESSON = "petits_mots"

/**
 * The lesson on the small attached words is a « tip to see once » (decision of 17/12/2026): the same name and the
 * same light-bulb icon everywhere (before the session, Words tab, word sheet, My progress), without a lesson number.
 */
const val TIP_NAME = "Les petits mots collés"
val TipIcon: ImageVector get() = Icons.Rounded.Lightbulb

/** Correct answers out of 5 needed to pass the lesson. */
private const val PASS_THRESHOLD = 4

/**
 * The tip « Les petits mots collés » (specification, §6): the prefixes and pronouns that stick to words.
 * A single explanation, to see once (offered before the first session, then in the Words tab, until it is done).
 * It is only passed with at least [PASS_THRESHOLD] correct answers out of 5, or with « Je les connais déjà ».
 */
@Composable
fun AttachedWordsLessonScreen(modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    // A selection of the most useful pieces, in the order they are met.
    val prefixes = listOf("و|CONJ", "ف|REM", "ب|P", "ل|P", "ك|P", "س|FUT", "ال|DET", "أ|INTG", "ي|VOC")
    val suffixes = listOf("PRON|3MS", "PRON|3FS", "PRON|3MP", "PRON|2MS", "PRON|2MP", "PRON|1S", "PRON|1P")
    val byKey = ctx.database.morphemes.associateBy { it.key }
    val pronouns = ctx.database.words.filter { it.inSmallWordsLesson }
    val lessons by ctx.progress.lessons.collectAsStateWithLifecycle()
    var exercises by remember { mutableStateOf(false) }
    val done = ATTACHED_WORDS_LESSON in lessons
    if (exercises) {
        // Back returns to the lesson, without closing everything.
        BackHandler { exercises = false }
        AttachedWordsExercises(
            prefixes.mapNotNull { byKey[it] } + suffixes.mapNotNull { byKey[it] },
            backToLesson = { exercises = false },
            finish = { ctx.nav.close() },
            modifier = modifier
        )
        return
    }

    Column(modifier.fillMaxSize()) {
        TitleBar(TIP_NAME, onBack = { ctx.nav.close() })
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp)
        ) {
            item { TipBadge(Modifier.padding(bottom = 12.dp), done = done) }
            item {
                Text(
                    "En arabe, beaucoup de petits mots s’écrivent collés au mot suivant ou au mot précédent. " +
                        "Par exemple وَٱلْكِتَٰبِ, c’est وَ (et) + ٱلْ (le) + كِتَٰب (livre) : « et le Livre ». " +
                        "Les reconnaître, c’est comprendre beaucoup de mots d’un coup. Cette petite leçon te les " +
                        "montre une fois pour toutes.",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            item { SectionTitle("Collés au début du mot") }
            items(prefixes.mapNotNull { byKey[it] }) { MorphemeRow(it) }
            item { SectionTitle("Collés à la fin du mot") }
            items(suffixes.mapNotNull { byKey[it] }) { MorphemeRow(it) }
            if (pronouns.isNotEmpty()) {
                item { SectionTitle("Les pronoms à apprendre") }
                item {
                    Text(
                        "Après une préposition (لَهُ « pour lui », بِهِمْ « par eux »), ces pronoms comptent comme des mots. " +
                            "Tu les apprendras au fil de tes premières séances.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                items(pronouns, key = { it.id }) { w ->
                    WordRow(w, ctx.progress.card(w.id), onClick = { ctx.nav.open(Screen.WordSheet(w.id)) })
                }
            }
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                .padding(bottom = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding() + 12.dp)
        ) {
            Button(onClick = { exercises = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Text(if (done) "Refaire les exercices" else "J’ai compris : 5 questions", style = MaterialTheme.typography.titleMedium)
            }
            if (!done) {
                // For those who already know them: the tip is marked done and is no longer offered.
                TextButton(
                    onClick = {
                        ctx.progress.markLessonDone(ATTACHED_WORDS_LESSON)
                        ctx.nav.close()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Je les connais déjà") }
            }
        }
    }
}

/** « Astuce à voir une fois · 3 min » (or « Astuce vue » once done), with the light bulb. */
@Composable
fun TipBadge(modifier: Modifier = Modifier, done: Boolean = false) {
    val c = MaterialTheme.colorScheme
    Row(
        modifier.clip(RoundedCornerShape(50)).background(c.tertiaryContainer).padding(start = 8.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(TipIcon, null, tint = c.onTertiaryContainer, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            if (done) "Astuce vue · à revoir quand tu veux" else "Astuce à voir une fois · 3 min",
            style = MaterialTheme.typography.labelMedium,
            color = c.onTertiaryContainer
        )
    }
}

@Composable
private fun MorphemeRow(m: Morpheme) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        // The piece keeps its attached form without a long stroke (see WordDatabase.attachedForm): its vowels stay on
        // the letter, and a real margin separates it from its explanation.
        Box(
            Modifier.widthIn(min = 84.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.secondaryContainer)
                .padding(horizontal = 14.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) { ArabicText(m.arabic ?: "", size = 26f, color = MaterialTheme.colorScheme.onSecondaryContainer, lineHeightFactor = 1.6f) }
        Spacer(Modifier.width(20.dp))
        Column(Modifier.weight(1f)) {
            Text(m.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(m.explanation, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** 5 questions: a small attached word, what does it mean? The lesson is passed as soon as the score screen shows, if the score is enough. */
@Composable
private fun AttachedWordsExercises(pieces: List<Morpheme>, backToLesson: () -> Unit, finish: () -> Unit, modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    // Each attempt draws new questions.
    var attempt by remember { mutableIntStateOf(0) }
    val questions = remember(attempt) {
        val random = kotlin.random.Random(System.nanoTime())
        pieces.shuffled(random).take(5).map { m ->
            val choices = (pieces.filter { it.name != m.name }.shuffled(random).take(3) + m).shuffled(random)
            m to choices
        }
    }
    var index by remember(attempt) { mutableIntStateOf(0) }
    var chosen by remember(attempt) { mutableStateOf<Int?>(null) }
    var correct by remember(attempt) { mutableIntStateOf(0) }
    val finished = index >= questions.size
    val passed = finished && correct >= PASS_THRESHOLD

    // Saved as soon as the score screen shows: leaving with « back » does not lose it.
    LaunchedEffect(passed) { if (passed) ctx.progress.markLessonDone(ATTACHED_WORDS_LESSON) }

    Column(modifier.fillMaxSize().safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = backToLesson) { Icon(Icons.Rounded.Close, "Revenir à la leçon") }
            SessionProgressBar(
                if (finished) 1f else index / questions.size.toFloat(),
                Modifier.weight(1f).padding(horizontal = 8.dp)
            )
            Text(
                if (finished) "" else "${index + 1} / ${questions.size}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 12.dp)
            )
        }
        Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp)) {
            if (finished) {
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        "$correct / ${questions.size}",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        if (passed) "Bravo, leçon réussie !" else "Pas encore tout à fait",
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (passed) {
                            "Tu reconnais les petits mots collés : ils vont t’aider dans presque chaque verset."
                        } else {
                            "Il faut $PASS_THRESHOLD bonnes réponses sur ${questions.size} pour valider la leçon. Relis-la ou réessaie."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
                if (passed) {
                    Button(onClick = finish, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                        Text("Terminer", style = MaterialTheme.typography.titleMedium)
                    }
                } else {
                    Button(onClick = { attempt++ }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                        Text("Recommencer", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedButton(onClick = backToLesson, modifier = Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 48.dp)) {
                        Text("Revoir la leçon")
                    }
                }
                Spacer(Modifier.height(8.dp))
            } else {
                val (answer, choices) = questions[index]
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height(16.dp))
                    ArabicText(answer.arabic ?: "", size = 56f)
                    Text(
                        "Que veut dire ce petit mot collé ?",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                    choices.forEachIndexed { i, m ->
                        val state = when {
                            chosen == null -> AnswerState.NEUTRAL
                            m == answer -> AnswerState.CORRECT
                            i == chosen -> AnswerState.WRONG
                            else -> AnswerState.DIMMED
                        }
                        AnswerChoice(m.name, state, onClick = {
                            if (chosen == null) {
                                chosen = i
                                if (m == answer) correct++
                            }
                        })
                    }
                    chosen?.let { c ->
                        AnswerVerdict(choices[c] == answer, answer.name)
                        Text(
                            answer.explanation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }
                if (chosen != null) {
                    Button(
                        onClick = {
                            index++
                            chosen = null
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp)
                    ) {
                        Text("Suivant", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}
