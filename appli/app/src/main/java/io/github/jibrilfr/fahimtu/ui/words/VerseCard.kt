package io.github.jibrilfr.fahimtu.ui.words

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
            VerseArabicText(v, reference.position, size = arabicSize)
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
                val p = playback
                when {
                    // This verse is playing: its state, and what to pause or stop it. The button stays the same while
                    // loading (an indicator inside): it does not vanish under the finger when the sound loads in
                    // bursts, and pause works from the very first moment.
                    playingHere && p != null && p.error == null -> {
                        // In a circle, like all the sound buttons of the app.
                        val c = MaterialTheme.colorScheme
                        Box(
                            Modifier.minimumInteractiveComponentSize().size(40.dp).clip(CircleShape)
                                .background(c.primaryContainer.copy(alpha = 0.7f))
                                .clickable(role = Role.Button) { if (p.playing) ctx.player.pause() else ctx.player.resume() },
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                p.loading -> {
                                    CircularProgressIndicator(Modifier.size(30.dp), strokeWidth = 2.5.dp, color = c.onPrimaryContainer)
                                    Icon(
                                        Icons.Rounded.Pause,
                                        stringResource(R.string.cd_words_verse_pause),
                                        Modifier.size(16.dp),
                                        tint = c.onPrimaryContainer
                                    )
                                }

                                p.playing -> Icon(
                                    Icons.Rounded.Pause,
                                    stringResource(R.string.cd_words_verse_pause),
                                    Modifier.size(22.dp),
                                    tint = c.onPrimaryContainer
                                )

                                else -> Icon(
                                    Icons.Rounded.PlayArrow,
                                    stringResource(R.string.cd_common_resume),
                                    Modifier.size(22.dp),
                                    tint = c.onPrimaryContainer
                                )
                            }
                        }
                        Spacer(Modifier.width(4.dp))
                        Text(
                            when {
                                p.loading -> stringResource(R.string.words_verse_loading)
                                p.playing -> stringResource(R.string.words_verse_playing)
                                else -> stringResource(R.string.words_verse_paused)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    // The same circle as during playback: the button does not change shape when the recitation starts.
                    else -> Row(
                        Modifier.clip(CircleShape).clickable(role = Role.Button) {
                            ctx.recite(reference.surah, reference.verse, reference.verse)
                        }
                            .padding(end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val c = MaterialTheme.colorScheme
                        Box(
                            Modifier.minimumInteractiveComponentSize().size(40.dp).clip(CircleShape)
                                .background(c.primaryContainer.copy(alpha = 0.7f)),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Rounded.PlayArrow, null, Modifier.size(22.dp), tint = c.onPrimaryContainer) }
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.words_verse_listen), style = MaterialTheme.typography.labelLarge, color = c.primary)
                    }
                }
                if (playingHere) {
                    IconButton(onClick = { ctx.player.stop() }) {
                        Icon(
                            Icons.Rounded.Stop,
                            stringResource(R.string.cd_common_stop_recitation),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                // Not during a session or a game: the current exercise is not left.
                // During playback the row is full: the button moves to its own line, on the right.
                if (!ctx.nav.isInSessionOrGame && !playingHere) OpenInQuranButton(ctx, reference, wordId)
            }
            if (playingHere && !ctx.nav.isInSessionOrGame) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { OpenInQuranButton(ctx, reference, wordId) }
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

/** The Arabic text of a verse, the word at [position] (counted from 1) highlighted. */
@Composable
fun VerseArabicText(verse: Verse, position: Int?, modifier: Modifier = Modifier, size: Float = 22f) {
    val scale = LocalDisplayOptions.current.arabicScale
    val accent = MaterialTheme.colorScheme.primary
    val highlight = MaterialTheme.colorScheme.primaryContainer
    val text = buildAnnotatedString {
        verse.words.forEachIndexed { i, word ->
            if (i > 0) append(' ')
            if (position == i + 1) {
                withStyle(SpanStyle(color = accent, background = highlight, fontWeight = FontWeight.Bold)) { append(word) }
            } else {
                append(word)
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
