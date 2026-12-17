package io.github.jibrilfr.fahimtu.ui.alphabet

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.SoundCircle

/** The card of a letter, on the first screen of a family lesson: name, sounds, tip and forms. */
@Composable
internal fun LetterCard(letter: Letter, academic: Boolean) {
    val ctx = LocalAppContext.current
    // Updates when the names pack is downloaded or deleted.
    val diskVersion by ctx.downloads.diskVersion.collectAsStateWithLifecycle()
    val nameAvailable = remember(letter.number, diskVersion) { ctx.letterNameSound(letter) != null }
    // Without the pack, the circle shows a cloud and leads to Sons hors ligne (like the sound button of the words).
    val listenToName = { if (nameAvailable) ctx.playLetterName(letter) else ctx.openSoundDownloads("noms") }
    Column(
        Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ArabicText(letter.arabic, size = 72f, color = MaterialTheme.colorScheme.primary, lineHeightFactor = 1.3f)
        // The name of the letter, with its sound circle: touching the name or the circle plays it.
        Row(verticalAlignment = Alignment.CenterVertically) {
            // As much room on the left as the circle on the right: the name stays in the middle of the card, under the letter.
            Spacer(Modifier.width(48.dp))
            Text(
                letter.name(academic),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clip(RoundedCornerShape(12.dp))
                    .clickable(onClickLabel = stringResource(R.string.cd_alphabet_listen_name), onClick = listenToName)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
            SoundCircle(
                listenToName,
                if (nameAvailable) {
                    stringResource(R.string.cd_alphabet_listen_name_of, letter.name(academic))
                } else {
                    stringResource(R.string.cd_alphabet_download_letter_names)
                },
                icon = if (nameAvailable) Icons.AutoMirrored.Rounded.VolumeUp else Icons.Rounded.CloudDownload
            )
        }
        val hint = letter.hint(academic)
        Text(
            when {
                letter.number == 1 -> stringResource(R.string.alphabet_alif_silent)
                hint != null -> stringResource(R.string.alphabet_pronounced_hint, letter.sound(academic), hint)
                else -> stringResource(R.string.alphabet_pronounced, letter.sound(academic))
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            letter.tip(academic),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 8.dp)
        )
        // The sounds: the letter with a, i, ou. Each button says what it plays.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Vowel.entries.forEach { vowel ->
                FilledTonalButton(
                    onClick = { ctx.playSyllable(letter, vowel) },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    ArabicText(letter.syllable(vowel), size = 20f)
                    Spacer(Modifier.size(4.dp))
                    Text(letter.transcription(vowel, academic), maxLines = 1, softWrap = false)
                }
            }
        }
        // The forms: the letter changes according to its place in the word.
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf(
                R.string.alphabet_form_isolated to letter.isolatedForm,
                R.string.alphabet_form_initial to letter.initialForm,
                R.string.alphabet_form_medial to letter.medialForm,
                R.string.alphabet_form_final to letter.finalForm
            ).forEach { (label, form) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ArabicText(form, size = 32f)
                    Text(
                        stringResource(label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (!letter.joinsNext) {
            Text(
                stringResource(R.string.alphabet_no_join),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 10.dp)
            )
        }
    }
}

/** An example of the vowels page; [sound]: the syllable ba, bi or bou of the Alphabet pack. */
private data class Example(val arabic: String, val french: String, val academic: String, val sound: Vowel? = null)

@Composable
private fun LessonSection(title: String, text: String, examples: List<Example>, academic: Boolean) {
    val ctx = LocalAppContext.current
    val ba = letter(2)
    Column(
        Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow).padding(18.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            examples.forEach { example ->
                val reading = if (academic) example.academic else example.french
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ArabicText(example.arabic, size = 34f)
                    val vowel = example.sound
                    if (vowel != null) {
                        // The speaker carries the sound it plays: you know which one plays what.
                        FilledTonalButton(
                            onClick = { ctx.playSyllable(ba, vowel) },
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier.widthIn(min = 72.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(reading)
                        }
                    } else {
                        Text(reading, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

/** First screen of the vowels and signs lesson. */
@Composable
internal fun VowelsPage(academic: Boolean) {
    Column {
        Text(
            stringResource(R.string.alphabet_vowels_intro),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(vertical = 8.dp)
        )
        // {ou}, {â}…: the long vowels of the texts, written according to the Phonetics setting.
        LessonSection(
            stringResource(R.string.alphabet_short_vowels_title),
            styleText(stringResource(R.string.alphabet_short_vowels_text), academic),
            listOf(Example("بَ", "ba", "ba", Vowel.A), Example("بِ", "bi", "bi", Vowel.I), Example("بُ", "bou", "bu", Vowel.U)),
            academic
        )
        LessonSection(
            stringResource(R.string.alphabet_long_vowels_title),
            styleText(stringResource(R.string.alphabet_long_vowels_text), academic),
            listOf(Example("بَا", "bâ", "bā"), Example("بِي", "bî", "bī"), Example("بُو", "boû", "bū")),
            academic
        )
        LessonSection(
            stringResource(R.string.alphabet_sukun_title),
            stringResource(R.string.alphabet_sukun_text),
            listOf(Example("مِنْ", "min", "min"), Example("قُلْ", "qoul", "qul"), Example("لَمْ", "lam", "lam")),
            academic
        )
        LessonSection(
            stringResource(R.string.alphabet_shadda_title),
            stringResource(R.string.alphabet_shadda_text),
            listOf(Example("رَبّ", "rabb", "rabb"), Example("ثُمَّ", "thoumma", "ṯumma"), Example("كُلّ", "koull", "kull")),
            academic
        )
        LessonSection(
            stringResource(R.string.alphabet_tanwin_title),
            stringResource(R.string.alphabet_tanwin_text),
            listOf(
                Example("كِتَابًا", "kitâban", "kitāban"),
                Example("كِتَابٍ", "kitâbin", "kitābin"),
                Example("كِتَابٌ", "kitâboun", "kitābun")
            ),
            academic
        )
        ExtraSignsCard(academic)
    }
}

/** A sign of the « Signes en plus » card: the sign, its name and a simple sentence (French and academic writing). */
private data class ExtraSign(
    val arabic: String,
    @StringRes val frenchName: Int,
    @StringRes val academicName: Int,
    @StringRes val french: Int,
    @StringRes val academic: Int
)

/**
 * The signs met in the words of the Quran without having been seen in the lessons (ة, hamza, silent alif…).
 * Placed at the end of the vowels, just before reading words, and recalled at the start of it.
 */
@Composable
private fun ExtraSignsCard(academic: Boolean) {
    val signs = listOf(
        ExtraSign(
            "ة",
            R.string.alphabet_sign_ta_marbuta_name,
            R.string.alphabet_sign_ta_marbuta_name_academic,
            R.string.alphabet_sign_ta_marbuta,
            R.string.alphabet_sign_ta_marbuta_academic
        ),
        ExtraSign(
            "ء",
            R.string.alphabet_sign_hamza_name,
            R.string.alphabet_sign_hamza_name,
            R.string.alphabet_sign_hamza,
            R.string.alphabet_sign_hamza
        ),
        ExtraSign(
            "آ",
            R.string.alphabet_sign_madda_name,
            R.string.alphabet_sign_madda_name,
            R.string.alphabet_sign_madda,
            R.string.alphabet_sign_madda_academic
        ),
        ExtraSign(
            "ى",
            R.string.alphabet_sign_alif_maqsura_name,
            R.string.alphabet_sign_alif_maqsura_name_academic,
            R.string.alphabet_sign_alif_maqsura,
            R.string.alphabet_sign_alif_maqsura_academic
        ),
        ExtraSign(
            "ـٰ",
            R.string.alphabet_sign_small_alif_name,
            R.string.alphabet_sign_small_alif_name,
            R.string.alphabet_sign_small_alif,
            R.string.alphabet_sign_small_alif_academic
        ),
        ExtraSign(
            "ا",
            R.string.alphabet_sign_silent_alif_name,
            R.string.alphabet_sign_silent_alif_name,
            R.string.alphabet_sign_silent_alif,
            R.string.alphabet_sign_silent_alif_academic
        ),
        ExtraSign(
            "ٱ",
            R.string.alphabet_sign_alif_wasla_name,
            R.string.alphabet_sign_alif_wasla_name_academic,
            R.string.alphabet_sign_alif_wasla,
            R.string.alphabet_sign_alif_wasla
        )
    )
    Column(
        Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow).padding(18.dp)
    ) {
        Text(
            stringResource(R.string.alphabet_extra_signs_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            stringResource(R.string.alphabet_extra_signs_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
        )
        signs.forEach { sign ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                ArabicText(sign.arabic, Modifier.width(56.dp), size = 30f, lineHeightFactor = 1.6f)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(if (academic) sign.academicName else sign.frenchName), style = MaterialTheme.typography.titleSmall)
                    Text(
                        stringResource(if (academic) sign.academic else sign.french),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** First screen of the word reading lesson: an introductory sentence and the reminder of the extra signs. */
@Composable
internal fun WordsPage(academic: Boolean) {
    Column {
        Text(
            stringResource(R.string.alphabet_words_intro),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(vertical = 8.dp)
        )
        ExtraSignsCard(academic)
    }
}
