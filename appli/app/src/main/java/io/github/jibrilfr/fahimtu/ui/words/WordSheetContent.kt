package io.github.jibrilfr.fahimtu.ui.words

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.ContextMeaning
import io.github.jibrilfr.fahimtu.data.Reference
import io.github.jibrilfr.fahimtu.data.Root
import io.github.jibrilfr.fahimtu.data.Verse
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.data.WordForm
import io.github.jibrilfr.fahimtu.review.ReviewCard
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.SmallPhonetic
import io.github.jibrilfr.fahimtu.ui.components.SoundButton
import io.github.jibrilfr.fahimtu.ui.components.rememberFormPhonetic
import io.github.jibrilfr.fahimtu.ui.games.formLabel
import io.github.jibrilfr.fahimtu.ui.isolateArabic
import io.github.jibrilfr.fahimtu.ui.pluralText
import io.github.jibrilfr.fahimtu.ui.quran.PartTiles
import io.github.jibrilfr.fahimtu.ui.quran.UnderstandWord
import io.github.jibrilfr.fahimtu.ui.quran.VerseSoundButton
import io.github.jibrilfr.fahimtu.ui.quran.VerseWordContent
import io.github.jibrilfr.fahimtu.ui.quran.loadVerseWord
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Everything the sheet shows below the top part, loaded off the main thread. */
private class WordSheetData(
    val contextMeanings: List<ContextMeaning>,
    val forms: List<WordForm>,
    val family: List<Word>,
    val occurrences: List<Reference>,
    /** The verses shown in the sheet, loaded with the rest: the cards arrive whole, nothing jumps. */
    val verses: Map<Pair<Int, Int>, Verse>
)

/**
 * The content of the sheet of a word (specification, §7). At the top, what is essential to understand the word:
 * a small line (where the word comes from, « Signaler », « Écouter »), the word in a grey card, its pieces, its base
 * form. Then, after « Détails », what is needed to go further. At the bottom, a fixed bar: « Garder », and « Mot
 * suivant » (from the Quran) or « Je le connais déjà » (elsewhere).
 *
 * [barBottomMargin]: the room to leave under the bottom bar (playback bar, navigation bar);
 * [barLift]: by how much (px) to lift it so that it stays at the bottom of the screen when the sheet is a preview.
 */
@Composable
fun WordSheetContent(
    wordId: Int,
    fromVerse: Reference?,
    modifier: Modifier = Modifier,
    onExpand: () -> Unit = {},
    barBottomMargin: Dp = 16.dp,
    barLift: () -> Float = { 0f }
) {
    val ctx = LocalAppContext.current
    val word = ctx.database.word(wordId) ?: return
    val cards by ctx.progress.cards.collectAsStateWithLifecycle()
    val settings by ctx.settings.settings.collectAsStateWithLifecycle()
    val card = cards[wordId] ?: ReviewCard(wordId)
    val translation = settings.translation.source
    val inVerse = loadVerseWord(fromVerse)
    // The root (a single row of the database) arrives at once: it is used right away in the « Nom · racine … » line at the top.
    val root by produceState<Root?>(null, word.rootId) {
        value = word.rootId?.let { withContext(Dispatchers.IO) { ctx.database.root(it) } }
    }
    val data by produceState<WordSheetData?>(null, wordId, translation) {
        value = withContext(Dispatchers.IO) {
            val meanings = ctx.database.contextMeanings(wordId)
            val occurrences = ctx.database.occurrences(wordId)
            val toShow = (meanings.mapNotNull { it.example } + occurrences.distinctBy { it.surah to it.verse }.take(3))
                .distinctBy { it.surah to it.verse }
            WordSheetData(
                contextMeanings = meanings,
                forms = ctx.database.forms(wordId),
                // A single tile per word of the family (the same word can be counted twice in the corpus).
                family = word.rootId?.let { r ->
                    ctx.database.family(r).filter { it.id != wordId }
                        .sortedByDescending { it.occurrences }
                        .distinctBy { it.arabic to it.meaning }
                        .filter { !(it.arabic == word.arabic && it.meaning == word.meaning) }
                } ?: emptyList(),
                occurrences = occurrences,
                verses = toShow.associate { (it.surah to it.verse) to ctx.database.verse(it, translation) }
            )
        }
    }
    val context = LocalContext.current
    val density = LocalDensity.current
    val tileBackground = MaterialTheme.colorScheme.surfaceContainerHigh
    // The scroll position is recorded: « Revenir » (after « Ouvrir dans le Coran ») reopens the sheet at the same place.
    val screen = remember(wordId, fromVerse) { Screen.WordSheet(wordId, fromVerse) }
    val scroll = rememberScrollState()
    val toRestore = remember(screen) { ctx.pendingScrollPositions.remove(screen) }
    LaunchedEffect(screen) { snapshotFlow { scroll.value }.collect { ctx.scrollPositions[screen] = it } }
    DisposableEffect(screen) { onDispose { ctx.scrollPositions.remove(screen) } }
    LaunchedEffect(data != null) {
        // Once all the content is loaded (otherwise the sheet is still too short to go that far down).
        if (data != null && toRestore != null) {
            withFrameNanos { }
            scroll.scrollTo(toRestore)
        }
    }
    var barHeight by remember { mutableStateOf(0.dp) }

    Box(modifier) {
        Column(
            Modifier
                .fillMaxSize()
                // The keyboard does not hide « Ma note »: the scrolling area stops above it.
                .imePadding()
                .verticalScroll(scroll)
                .padding(horizontal = 20.dp)
                // Nothing ends under the bottom bar (nor under the playback bar, which it leaves free).
                .padding(bottom = barHeight + 16.dp)
        ) {
            // ============================================================ the essentials
            if (fromVerse != null) {
                val surahName = ctx.database.surahs.getOrNull(fromVerse.surah - 1)?.name
                    ?: stringResource(R.string.words_sheet_surah_fallback, fromVerse.surah)
                TopLine(
                    stringResource(
                        R.string.words_sheet_from_verse,
                        surahName,
                        fromVerse.surah,
                        fromVerse.verse,
                        fromVerse.position.toString()
                    ),
                    description = stringResource(
                        R.string.cd_words_sheet_from_verse,
                        surahName,
                        fromVerse.verse,
                        fromVerse.position.toString()
                    ),
                    onReport = { reportError(context, ctx.database.contact, word, fromVerse) }
                ) { VerseSoundButton(fromVerse, wordId) }
                GreyCard {
                    if (inVerse != null) {
                        VerseWordContent(inVerse, word)
                    } else {
                        // Room kept while the surah is read (already in memory: an instant), nothing jumps.
                        Spacer(Modifier.fillMaxWidth().height(170.dp))
                    }
                }
                inVerse?.let { PartTiles(it.word, Modifier.padding(top = 12.dp)) }
                BaseFormCard(word, card, root)
            } else {
                TopLine(
                    pluralText(R.plurals.words_sheet_standalone_line, word.occurrences, word.occurrences, word.rank),
                    description = pluralText(
                        R.plurals.cd_words_sheet_standalone_line,
                        word.occurrences,
                        word.occurrences,
                        word.rank
                    ),
                    onReport = { reportError(context, ctx.database.contact, word) }
                ) { SoundButton(wordId, size = 40.dp) }
                GreyCard { StandaloneWordContent(word, card, root) }
            }
            if (card.alreadyKnown) {
                HelpText(
                    stringResource(R.string.words_sheet_known_help),
                    Modifier.padding(top = 8.dp)
                )
            }
            MemoryAids(word)

            val d = data ?: return@Column

            // ============================================================ details
            DetailsDivider()

            // ------------------------------------------------------------ understanding the word (its attached small words)
            inVerse?.let { v ->
                UnderstandWord(v.word) {
                    DetailsSectionTitle(
                        stringResource(R.string.words_sheet_understand_title),
                        stringResource(R.string.words_sheet_understand_help)
                    )
                }
            }

            // ------------------------------------------------------------ meanings depending on the context
            if (d.contextMeanings.size > 1) {
                DetailsSectionTitle(
                    stringResource(R.string.words_sheet_meanings_title),
                    stringResource(R.string.words_sheet_meanings_help)
                )
                d.contextMeanings.forEach { m ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(m.meaning.isolateArabic(), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(R.string.words_sheet_meaning_share, (m.share * 100).roundToInt()),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    m.example?.let { ex ->
                        val pos = d.occurrences.firstOrNull { it.surah == ex.surah && it.verse == ex.verse }?.position
                        VerseCard(
                            ex.copy(position = pos),
                            Modifier.padding(top = 6.dp, bottom = 12.dp),
                            arabicSize = 20f,
                            verse = d.verses[ex.surah to ex.verse]?.copy(reference = ex.copy(position = pos)),
                            background = tileBackground
                        )
                    }
                }
            }

            // ------------------------------------------------------------ its forms
            if ((settings.pluralsModule || settings.formsModule) && d.forms.size > 1) {
                DetailsSectionTitle(stringResource(R.string.words_sheet_forms_title), stringResource(R.string.words_sheet_forms_help))
                val here = remember(d.forms, inVerse) { inVerse?.let { formInVerse(d.forms, it.word) } }
                FormTiles(d.forms, here, tileBackground)
            }

            // ------------------------------------------------------------ root and family
            root?.let { r ->
                DetailsSectionTitle(stringResource(R.string.words_sheet_root_title), stringResource(R.string.words_sheet_root_help))
                RootLetters(r)
            }
            if (d.family.isNotEmpty()) {
                DetailsSectionTitle(stringResource(R.string.words_sheet_family_title), stringResource(R.string.words_sheet_family_help))
                FamilyGrid(word, d.family, tileBackground)
            }

            // ------------------------------------------------------------ in the Quran
            DetailsSectionTitle(stringResource(R.string.words_sheet_in_quran_title))
            val verses = d.occurrences.distinctBy { it.surah to it.verse }
            verses.take(3).forEach { ref ->
                VerseCard(
                    ref,
                    Modifier.padding(bottom = 10.dp),
                    arabicSize = 20f,
                    openable = true,
                    wordId = wordId,
                    verse = d.verses[ref.surah to ref.verse]?.copy(reference = ref),
                    background = tileBackground
                )
            }
            if (verses.size > 3) {
                TextButton(onClick = { ctx.nav.open(Screen.Verses(wordId)) }) {
                    Text(stringResource(R.string.words_sheet_see_verses, verses.size))
                }
            }

            // ------------------------------------------------------------ personal note
            // At the very bottom; folded into a single « Ajouter une note » line while it is empty.
            NoteSection(card, onExpand) { text ->
                val current = ctx.progress.card(wordId)
                val updated = text.ifBlank { null }
                if (current.personalNote != updated) ctx.progress.save(current.copy(personalNote = updated))
            }
        }

        WordSheetBottomBar(
            wordId,
            card,
            fromVerse,
            inVerse,
            barBottomMargin,
            Modifier.align(Alignment.BottomCenter)
                .offset { IntOffset(0, -barLift().roundToInt()) }
                .onSizeChanged { barHeight = with(density) { it.height.toDp() } }
        )
    }
}

/** « Ses formes »: the ways the word is written in the Quran; [here], the form it has in this verse, is outlined. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FormTiles(forms: List<WordForm>, here: WordForm?, tileBackground: Color) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        forms.forEach { f ->
            val isHere = f == here
            val shape = RoundedCornerShape(16.dp)
            Column(
                Modifier.clip(shape).background(tileBackground)
                    .then(if (isHere) Modifier.border(1.5.dp, MaterialTheme.colorScheme.onSurfaceVariant, shape) else Modifier)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .semantics(mergeDescendants = true) { },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ArabicText(f.form, size = 22f)
                SmallPhonetic(rememberFormPhonetic(f.form, pause = true))
                Text(
                    stringResource(R.string.words_sheet_form_count, formLabel(f.description), f.occurrences),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (isHere) Text(stringResource(R.string.words_sheet_this_word), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
