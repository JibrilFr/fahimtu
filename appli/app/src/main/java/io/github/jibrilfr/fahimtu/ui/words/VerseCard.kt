package io.github.jibrilfr.fahimtu.ui.words

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.Reference
import io.github.jibrilfr.fahimtu.data.Verse
import io.github.jibrilfr.fahimtu.ui.AppContext
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.components.LocalDisplayOptions
import io.github.jibrilfr.fahimtu.ui.components.SoundCircle
import io.github.jibrilfr.fahimtu.ui.quran.VersePhonetics
import io.github.jibrilfr.fahimtu.ui.theme.ArabicFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Loads a verse (Arabic text and the chosen translation) off the main thread. */
@Composable
fun rememberVerse(reference: Reference?): Verse? {
    val ctx = LocalAppContext.current
    val translation = ctx.settings.current.translation.source
    val verse by produceState<Verse?>(null, reference, translation) {
        value = reference?.let { withContext(Dispatchers.IO) { ctx.database.verse(it, translation) } }
    }
    return verse
}

/** « Al-Baqara (2), verset 8 »: the reference of a verse, with the name of the surah. */
@Composable
fun verseLabel(ctx: AppContext, reference: Reference): String {
    val name = ctx.database.surahs.getOrNull(reference.surah - 1)?.name
    return if (name != null) {
        stringResource(R.string.words_verse_label, name, reference.surah, reference.verse)
    } else {
        stringResource(R.string.words_verse_label_no_name, reference.surah, reference.verse)
    }
}

/**
 * Opens the verse in the Quran tab without losing the word: the word sheet reopens as a preview on the verse, and a
 * message offers to go back exactly where we were (word sheet, list of verses…).
 */
fun openInQuran(ctx: AppContext, reference: Reference, wordId: Int?) {
    val stack = ctx.nav.stack.toList()
    val tab = ctx.nav.tab
    // Where we were in each screen (word sheet, list of verses): « Revenir » reopens them at the same place.
    val positions = stack.mapNotNull { s -> ctx.scrollPositions[s]?.let { s to it } }.toMap()
    ctx.openSurah(reference.surah, reference.verse)
    if (wordId != null && reference.position != null) ctx.nav.open(Screen.WordSheet(wordId, reference))
    ctx.showMessage(ctx.app.getString(R.string.words_verse_opened), ctx.app.getString(R.string.words_verse_opened_back), long = true) {
        ctx.nav.closeAll()
        ctx.nav.tab = tab
        ctx.pendingScrollPositions.clear()
        ctx.pendingScrollPositions.putAll(positions)
        stack.forEach { ctx.nav.open(it) }
    }
}

/** A verse with one word highlighted, its reference and its translation. */
@Composable
fun VerseCard(
    reference: Reference,
    modifier: Modifier = Modifier,
    arabicSize: Float = 22f,
    withTranslation: Boolean = true,
    /** The verse can be listened to here and opened in the Quran tab (buttons at the bottom of the card). */
    openable: Boolean = false,
    /** The verse already loaded (list of verses): the card appears all at once, without jumping. */
    verse: Verse? = null,
    /** The studied word: its sheet reopens on the verse when the verse is opened in the Quran. */
    wordId: Int? = null,
    background: Color = Color.Unspecified
) {
    val loaded = rememberVerse(if (verse == null) reference else null)
    val v = verse ?: loaded
    val ctx = LocalAppContext.current
    val playback by ctx.player.state.collectAsStateWithLifecycle()
    // Is this verse being recited (started here or elsewhere)?
    val playingHere = openable && playback?.let { it.surah == reference.surah && it.verse == reference.verse } == true
    val shape = RoundedCornerShape(20.dp)
    val cardColor = if (background != Color.Unspecified) background else MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.7f)
    Column(
        modifier.fillMaxWidth().clip(shape)
            .background(cardColor)
            .then(if (playingHere) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape) else Modifier)
            .padding(16.dp)
    ) {
        if (v != null) {
            // The word being recited lights up, like in the Quran tab.
            VerseArabicText(v, reference.position, size = arabicSize, recited = playback?.word?.takeIf { playingHere })
            if (openable) VersePronunciation(v, reference.position)
            if (withTranslation && v.translation != null) {
                Text(v.translation, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
            }
        } else {
            // Space kept while loading: the card does not suddenly grow.
            Spacer(Modifier.fillMaxWidth().heightIn(min = (arabicSize * 2.4f).dp + if (withTranslation) 40.dp else 0.dp))
        }
        Text(
            verseLabel(ctx, reference),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
        if (openable) {
            Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                // The sound circle of the whole app; during the recitation, a square that stops it.
                SoundCircle(
                    onClick = { if (playingHere) ctx.player.stop() else ctx.recite(reference.surah, reference.verse, reference.verse) },
                    description = stringResource(R.string.cd_words_verse_listen),
                    playing = playingHere && playback?.error == null
                )
                Spacer(Modifier.weight(1f))
                // Not during a session or a game: the current exercise is not left.
                if (!ctx.nav.isInSessionOrGame) OpenInQuranButton(ctx, reference, wordId)
            }
            if (playingHere) {
                playback?.error?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun OpenInQuranButton(ctx: AppContext, reference: Reference, wordId: Int?) {
    TextButton(onClick = { openInQuran(ctx, reference, wordId) }) {
        Icon(Icons.AutoMirrored.Rounded.MenuBook, null, Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text(stringResource(R.string.words_verse_open_in_quran), maxLines = 1)
    }
}

/**
 * The Arabic text of a verse, the word at [position] (counted from 1) highlighted, and the word at [recited] lit
 * while the verse is heard.
 */
@Composable
fun VerseArabicText(verse: Verse, position: Int?, modifier: Modifier = Modifier, size: Float = 22f, recited: Int? = null) {
    val scale = LocalDisplayOptions.current.arabicScale
    val accent = MaterialTheme.colorScheme.primary
    val highlight = MaterialTheme.colorScheme.primaryContainer
    val heard = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)
    val text = buildAnnotatedString {
        verse.words.forEachIndexed { i, word ->
            if (i > 0) append(' ')
            val studied = position == i + 1
            when {
                studied -> withStyle(
                    SpanStyle(color = accent, background = if (recited == i + 1) heard else highlight, fontWeight = FontWeight.Bold)
                ) { append(word) }

                recited == i + 1 -> withStyle(SpanStyle(background = heard)) { append(word) }

                else -> append(word)
            }
        }
    }
    Text(
        text,
        modifier = modifier.fillMaxWidth(),
        textAlign = TextAlign.Start,
        style = TextStyle(
            fontFamily = ArabicFont,
            fontSize = (size * scale).sp,
            lineHeight = (size * scale * 2f).sp,
            textDirection = TextDirection.Rtl,
            color = MaterialTheme.colorScheme.onSurface
        )
    )
}

/** The pronunciation of a whole verse (setting « Phonétique »), the word at [position] in bold. */
@Composable
private fun VersePronunciation(verse: Verse, position: Int?) {
    val display = LocalDisplayOptions.current
    if (!display.phonetics) return
    val r = verse.reference
    val words = remember(verse, display.academicPhonetics) {
        verse.words.mapIndexed { i, w ->
            VersePhonetics.transcribe(
                w,
                display.academicPhonetics,
                pause = i == verse.words.lastIndex,
                isolatedLetters = i == 0 && (r.verse == 1 || (r.surah == 42 && r.verse == 2))
            )
        }
    }
    val text = buildAnnotatedString {
        words.forEachIndexed { i, w ->
            if (i > 0) append(' ')
            if (position == i + 1) withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(w) } else append(w)
        }
    }
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp)
    )
}
