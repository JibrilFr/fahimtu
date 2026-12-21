package io.github.jibrilfr.fahimtu.ui.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.audio.AudioPlayer
import io.github.jibrilfr.fahimtu.audio.ShortSound
import io.github.jibrilfr.fahimtu.audio.WordPlayback
import io.github.jibrilfr.fahimtu.data.Morpheme
import io.github.jibrilfr.fahimtu.data.QuranWord
import io.github.jibrilfr.fahimtu.data.Reference
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.data.WordPart
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.LocalDisplayOptions
import io.github.jibrilfr.fahimtu.ui.components.SmallPhonetic
import io.github.jibrilfr.fahimtu.ui.components.TwoWaySoundCircle
import io.github.jibrilfr.fahimtu.ui.components.rememberFormPhonetic
import io.github.jibrilfr.fahimtu.ui.components.rememberSoundPlaying
import io.github.jibrilfr.fahimtu.ui.isolateArabic
import io.github.jibrilfr.fahimtu.ui.theme.ArabicFont
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors
import io.github.jibrilfr.fahimtu.ui.words.AttachedWordsPath
import io.github.jibrilfr.fahimtu.ui.words.TipIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The word of the verse, with all the words of its surah (to move word by word) and its place in the verse. */
class LoadedVerseWord(val word: QuranWord, private val all: List<QuranWord>, val lastInVerse: Boolean) {
    private val index = all.indexOf(word)
    val next: QuranWord? get() = all.getOrNull(index + 1)
    val previous: QuranWord? get() = all.getOrNull(index - 1)
}

/** Loads the word [ref] of the verse, off the main thread (the surah being read is already in memory: it is immediate). */
@Composable
fun loadVerseWord(ref: Reference?): LoadedVerseWord? {
    val ctx = LocalAppContext.current
    val data by produceState<LoadedVerseWord?>(null, ref) {
        value = ref?.let {
            withContext(Dispatchers.IO) {
                val verses = ctx.database.surahWords(ref.surah)
                val all = verses.flatten()
                all.firstOrNull { it.reference.verse == ref.verse && it.reference.position == ref.position }?.let { w ->
                    LoadedVerseWord(w, all, verses.getOrNull(ref.verse - 1)?.lastOrNull() == w)
                }
            }
        }
    }
    return data
}

/** The color of a part: the prefixes, the suffixes, and the base word in the color of its category. */
@Composable
fun partColor(p: WordPart, wordId: Int): Color {
    val ctx = LocalAppContext.current
    val c = MaterialTheme.colorScheme
    val colors = LocalAppColors.current
    // The roles are values of the database ("prefixe", "suffixe", "mot"): never translate them.
    return when (p.role) {
        "prefixe" -> c.tertiary

        "suffixe" -> c.secondary

        else -> (p.wordId?.let { ctx.database.word(it) } ?: ctx.database.word(wordId))?.let { colors.categoryColor(it.category) }
            ?: c.primary
    }
}

/**
 * The word as it is written in the verse, its parts colored inside the word itself.
 *
 * The word is laid out in a single block, in a single color, like an ordinary word: the letters stay joined
 * and the vowels in their place. (Colors set on pieces of the text would make it laid out piece by piece,
 * and the vowels would come loose: the mark above the بِسْمِ of the basmala.) The color comes afterwards,
 * when drawing: the same text is repainted once per part, limited to the vertical band that this part occupies.
 * If the split does not match the word exactly, it stays in a single color.
 */
@Composable
fun ColoredWord(word: QuranWord, size: Float, modifier: Modifier = Modifier) {
    val scale = LocalDisplayOptions.current.arabicScale
    val colors = word.parts.map { partColor(it, word.wordId) }
    val baseIndex = word.parts.indexOfFirst { it.role == "mot" }.coerceAtLeast(0)
    val plainColor = colors.getOrNull(baseIndex) ?: MaterialTheme.colorScheme.primary
    val splittable = word.parts.size > 1 && colors.distinct().size > 1 &&
        word.parts.joinToString("") { it.form } == word.form
    var layout by remember(word) { mutableStateOf<TextLayoutResult?>(null) }
    Text(
        word.form,
        modifier = modifier.then(
            if (!splittable) {
                Modifier
            } else {
                Modifier.drawWithContent {
                    val m = layout
                    if (m == null || m.layoutInput.text.text != word.form || m.lineCount != 1) {
                        drawContent()
                        return@drawWithContent
                    }
                    val far = 100_000f
                    val rtl = m.getParagraphDirection(0) == ResolvedTextDirection.Rtl
                    val end = word.form.length

                    // Horizontal position of a boundary between two parts; the edges of the word go all the way,
                    // so that a vowel sticking out of the word is never cut.
                    fun x(offset: Int): Float = when (offset) {
                        0 -> if (rtl) far else -far
                        end -> if (rtl) -far else far
                        else -> m.getHorizontalPosition(offset, usePrimaryDirection = true)
                    }
                    var start = 0
                    word.parts.forEachIndexed { i, p ->
                        val a = x(start)
                        val b = x(start + p.form.length)
                        start += p.form.length
                        clipRect(left = minOf(a, b), top = -far, right = maxOf(a, b), bottom = far) {
                            drawIntoCanvas { canvas -> m.multiParagraph.paint(canvas, color = colors[i]) }
                        }
                    }
                }
            }
        ),
        color = plainColor,
        onTextLayout = { layout = it },
        style = TextStyle(
            fontFamily = ArabicFont,
            fontSize = (size * scale).sp,
            lineHeight = (size * scale * 1.9f).sp,
            textDirection = TextDirection.Rtl
        )
    )
}

/**
 * The top of the grey card of the sheet opened from the Quran: the word as it is in the verse (its parts
 * colored), its pronunciation here, the checked meaning of the base form in large, and its word-by-word here in small.
 */
@Composable
fun VerseWordContent(loaded: LoadedVerseWord, base: Word?, modifier: Modifier = Modifier) {
    val display = LocalDisplayOptions.current
    val c = MaterialTheme.colorScheme
    val word = loaded.word
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        ColoredWord(word, size = 46f)
        // The pronunciation of the word as it is in the verse (not the one of the base form).
        if (display.phonetics) {
            val r = word.reference
            val pronunciation = remember(word, display.academicPhonetics) {
                VersePhonetics.transcribe(
                    word.form,
                    display.academicPhonetics,
                    pause = loaded.lastInVerse,
                    isolatedLetters = r.position == 1 && (r.verse == 1 || (r.surah == 42 && r.verse == 2))
                )
            }
            Text(pronunciation, style = MaterialTheme.typography.titleMedium, color = c.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        val here = word.meaningHere?.trimEnd(',', ';', '.', ' ')?.takeIf { it.isNotBlank() }
        if (base != null) {
            Spacer(Modifier.height(6.dp))
            Text(base.meaning.isolateArabic(), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        }
        // The word-by-word comes from QUL and was not checked word by word: smaller, and it says so.
        if (here != null) {
            Text(
                stringResource(R.string.quran_word_meaning_here, here).isolateArabic(),
                style = MaterialTheme.typography.bodyMedium,
                color = c.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )
            Text(
                stringResource(R.string.quran_word_meaning_here_note),
                style = MaterialTheme.typography.labelSmall,
                color = c.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * The sound button of a word of the Quran: the word on its own, exactly as it is written here; a long press also offers it
 * in the recitation, with the words around it (decision of 20/12/2026).
 */
@Composable
fun VerseSoundButton(ref: Reference, wordId: Int, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    val ctx = LocalAppContext.current
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    val single = rememberSoundPlaying(ShortSound.SingleWord(ref))
    val inVerse = rememberSoundPlaying(ShortSound.VerseWord(ref))

    fun recited() = scope.launch {
        when (ctx.sounds.playWordInVerse(ref, ctx.settings.current.reciter)) {
            WordPlayback.STARTED -> Unit

            WordPlayback.OFFLINE -> ctx.showMessage(
                resources.getString(AudioPlayer.NO_CONNECTION),
                resources.getString(R.string.quran_open)
            ) { ctx.openSoundDownloads() }

            WordPlayback.NO_TIMING -> {
                ctx.playWord(wordId)
                ctx.showMessage(resources.getString(R.string.quran_word_no_timing))
            }
        }
    }

    // Without a connection or without a sound of its own: the recitation, which may be on the phone.
    fun alone() = scope.launch { if (ctx.sounds.playSingleWord(ref) != WordPlayback.STARTED) recited() }
    TwoWaySoundCircle(
        playing = single || inVerse,
        stringResource(R.string.cd_quran_listen_word_in_verse),
        onClick = { alone() },
        onSingle = { alone() },
        onInVerse = { recited() },
        modifier,
        size
    )
}

/** The role of a part, in one word: Article, Préposition, Pronom… (the base word: its category). */
@Composable
private fun partRole(p: WordPart, morpheme: Morpheme?, partWord: Word?): String = when (p.role) {
    "prefixe" -> stringResource(
        when (p.key?.substringAfter('|')) {
            "DET" -> R.string.quran_part_article

            // « serment »: in the name of the morpheme (database content), not a displayed text.
            "P" -> if (morpheme?.name?.contains("serment") == true) R.string.quran_part_oath else R.string.quran_part_preposition

            "COM" -> R.string.quran_part_preposition

            "CONJ", "REM", "CIRC" -> R.string.quran_part_link

            "SUP" -> R.string.quran_part_reinforcement

            "PRP" -> R.string.quran_part_purpose

            "EMPH" -> R.string.quran_part_emphasis

            "IMPV" -> R.string.quran_part_order

            "RSLT", "CAUS" -> R.string.quran_part_consequence

            "FUT" -> R.string.quran_part_future

            "INTG" -> R.string.quran_part_question

            "EQ" -> R.string.quran_part_alternative

            "VOC" -> R.string.quran_part_call

            "ATT" -> R.string.quran_part_attention

            else -> R.string.quran_part_prefix
        }
    )

    "suffixe" -> stringResource(
        when {
            p.key?.startsWith("PRON") == true -> R.string.quran_part_pronoun
            p.key == "ADDR" -> R.string.quran_part_address
            p.key == "DIST" -> R.string.quran_part_distance
            p.key == "EMPH" -> R.string.quran_part_emphasis
            p.key == "ATT" -> R.string.quran_part_attention
            p.key == "VOC" -> R.string.quran_part_call
            else -> R.string.quran_part_suffix
        }
    )

    else -> (partWord?.category?.label ?: stringResource(R.string.quran_part_word)).replaceFirstChar(Char::uppercase)
}

/**
 * The parts of the word side by side, in the reading direction of Arabic (the first part on the right): each one
 * in Arabic in its color, its role and its short meaning. Nothing when the word has only one part.
 */
@Composable
fun PartTiles(word: QuranWord, modifier: Modifier = Modifier) {
    if (word.parts.size < 2) return
    val ctx = LocalAppContext.current
    val byKey = remember(ctx.database) { ctx.database.morphemes.associateBy { it.key } }
    Row(
        modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        word.parts.asReversed().forEach { p ->
            val color = partColor(p, word.wordId)
            val partWord = if (p.role == "mot") (p.wordId?.let { ctx.database.word(it) } ?: ctx.database.word(word.wordId)) else null
            val morpheme = p.key?.let { byKey[it] }?.takeIf { p.role != "mot" }
            val meaning = if (p.role == "mot") partWord?.meaning else morpheme?.name
            Column(
                Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(16.dp)).background(color.copy(alpha = 0.10f))
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .semantics(mergeDescendants = true) { },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ArabicText(p.form, size = 26f, color = color, lineHeightFactor = 1.6f)
                SmallPhonetic(rememberFormPhonetic(p.form), color = color)
                Text(
                    partRole(p, morpheme, partWord),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                meaning?.let {
                    Text(
                        it.isolateArabic(),
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * « Comprendre le mot »: one sentence per small attached word (and per mark of the base word: plural, past…), with a
 * link to the lesson. Nothing when the word has nothing attached. [title]: the title of the section, placed above.
 */
@Composable
fun UnderstandWord(word: QuranWord, modifier: Modifier = Modifier, title: @Composable () -> Unit) {
    val ctx = LocalAppContext.current
    val byKey = remember(ctx.database) { ctx.database.morphemes.associateBy { it.key } }
    val lines: List<Pair<WordPart, String>> = word.parts.flatMap { p ->
        if (p.role == "mot") {
            // The marks of the base word (« PERF+PASS »: past, passive).
            p.key.orEmpty().split('+').mapNotNull { k -> byKey[k] }.map { m ->
                p to stringResource(R.string.quran_mark_explanation, m.name.replaceFirstChar(Char::uppercase), m.explanation)
            }
        } else {
            listOfNotNull(
                p.key?.let { byKey[it] }?.let { m -> p to stringResource(R.string.quran_attached_explanation, m.name, m.explanation) }
            )
        }
    }
    if (lines.isEmpty()) return
    Column(modifier) {
        title()
        lines.forEach { (p, explanation) ->
            val color = partColor(p, word.wordId)
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.widthIn(min = 56.dp).clip(RoundedCornerShape(12.dp)).background(color.copy(alpha = 0.10f))
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        ArabicText(p.form, size = 22f, color = color, lineHeightFactor = 1.6f)
                        SmallPhonetic(rememberFormPhonetic(p.form), color = color)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Text(explanation.isolateArabic(), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            }
        }
        if (word.parts.any { it.role != "mot" }) {
            // Same name and same light bulb as in the Words tab.
            val lessons by ctx.progress.lessons.collectAsStateWithLifecycle()
            val seen = AttachedWordsPath.next(lessons) == null
            TextButton(onClick = { ctx.nav.open(Screen.AttachedWordsLesson) }) {
                Icon(TipIcon, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(
                        if (seen) R.string.quran_tip_review else R.string.quran_tip_see,
                        stringResource(R.string.words_attached_tip_name)
                    )
                )
            }
        }
    }
}
