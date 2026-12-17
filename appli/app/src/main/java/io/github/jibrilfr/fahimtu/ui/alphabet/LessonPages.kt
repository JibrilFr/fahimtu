package io.github.jibrilfr.fahimtu.ui.alphabet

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClickLabel = "Écouter le nom", onClick = listenToName)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
            SoundCircle(
                listenToName,
                if (nameAvailable) "Écouter le nom « ${letter.name(academic)} »" else "Télécharger les noms des lettres",
                icon = if (nameAvailable) Icons.AutoMirrored.Rounded.VolumeUp else Icons.Rounded.CloudDownload
            )
        }
        Text(
            if (letter.number == 1) {
                "Ne se prononce pas seul"
            } else {
                "Se prononce « ${letter.sound(academic)} »" + (letter.hint(academic)?.let { " : $it" } ?: "")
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
                "seule" to letter.isolatedForm,
                "début" to letter.initialForm,
                "milieu" to letter.medialForm,
                "fin" to letter.finalForm
            ).forEach { (label, form) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ArabicText(form, size = 32f)
                    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (!letter.joinsNext) {
            Text(
                "Ne s’attache jamais à la lettre qui suit : la lettre d’après reprend sa forme de début de mot.",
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
            "En arabe, on écrit surtout les consonnes. Les voyelles sont de petits signes au-dessus ou au-dessous des lettres : " +
                "le Coran les écrit toutes.",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(vertical = 8.dp)
        )
        LessonSection(
            "Les voyelles courtes",
            styleText(
                "Fatha (un trait dessus) : a. Kasra (un trait dessous) : i. Damma (un petit ${inlineArabic("و")} dessus) : {ou}. " +
                    "Touche un son pour l’entendre.",
                academic
            ),
            listOf(Example("بَ", "ba", "ba", Vowel.A), Example("بِ", "bi", "bi", Vowel.I), Example("بُ", "bou", "bu", Vowel.U)),
            academic
        )
        LessonSection(
            "Les voyelles longues",
            styleText(
                "Fatha suivie de ${inlineArabic("ا")} : {â}. Kasra suivie de ${inlineArabic("ي")} : {î}. " +
                    "Damma suivie de ${inlineArabic("و")} : {oû}.",
                academic
            ),
            listOf(Example("بَا", "bâ", "bā"), Example("بِي", "bî", "bī"), Example("بُو", "boû", "bū")),
            academic
        )
        LessonSection(
            "Le soukoun",
            "Un petit rond sur la lettre : pas de voyelle après elle.",
            listOf(Example("مِنْ", "min", "min"), Example("قُلْ", "qoul", "qul"), Example("لَمْ", "lam", "lam")),
            academic
        )
        LessonSection(
            "La shadda",
            "Un petit w sur la lettre : elle est doublée.",
            listOf(Example("رَبّ", "rabb", "rabb"), Example("ثُمَّ", "thoumma", "ṯumma"), Example("كُلّ", "koull", "kull")),
            academic
        )
        LessonSection(
            "Le tanwin",
            "La voyelle doublée en fin de mot : on ajoute un « n ». Avec « an », un alif suit souvent : il ne se prononce pas.",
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

/** A sign of the « Signes en plus » card: the sign, its name and a simple sentence. */
private data class ExtraSign(val arabic: String, val frenchName: String, val academicName: String, val french: String, val academic: String)

/**
 * The signs met in the words of the Quran without having been seen in the lessons (ة, hamza, silent alif…).
 * Placed at the end of the vowels, just before reading words, and recalled at the start of it.
 */
@Composable
private fun ExtraSignsCard(academic: Boolean) {
    val signs = listOf(
        ExtraSign(
            "ة",
            "tâ' marbouta",
            "tāʾ marbūṭa",
            "Un ${inlineArabic("ه")} avec deux points, en fin de mot : il se lit « a ». ${inlineArabic("رَحْمَة")} = rahma.",
            "Un ${inlineArabic("ه")} avec deux points, en fin de mot : il se lit « a ». ${inlineArabic("رَحْمَة")} = raḥma."
        ),
        ExtraSign(
            "ء",
            "hamza",
            "hamza",
            "Un petit arrêt de la voix, comme au milieu de « oh-oh ! ». " +
                "Souvent posée sur ${inlineArabic("ا")}, ${inlineArabic("و")} ou ${inlineArabic("ي")} : " +
                "${inlineArabic("أ")} ${inlineArabic("إ")} ${inlineArabic("ؤ")} ${inlineArabic("ئ")}. ${inlineArabic("أَمْر")} = amr.",
            "Un petit arrêt de la voix, comme au milieu de « oh-oh ! ». " +
                "Souvent posée sur ${inlineArabic("ا")}, ${inlineArabic("و")} ou ${inlineArabic("ي")} : " +
                "${inlineArabic("أ")} ${inlineArabic("إ")} ${inlineArabic("ؤ")} ${inlineArabic("ئ")}. ${inlineArabic("أَمْر")} = amr."
        ),
        ExtraSign(
            "آ",
            "madda",
            "madda",
            "Un alif coiffé d’une vague : « â » au début d’un mot. ${inlineArabic("آيَة")} = âya.",
            "Un alif coiffé d’une vague : « ā » au début d’un mot. ${inlineArabic("آيَة")} = āya."
        ),
        ExtraSign(
            "ى",
            "alif maqsoura",
            "alif maqṣūra",
            "Un ${inlineArabic("ي")} sans points, en fin de mot : il se lit « â ». ${inlineArabic("عَلَى")} = ‘alâ.",
            "Un ${inlineArabic("ي")} sans points, en fin de mot : il se lit « ā ». ${inlineArabic("عَلَى")} = ʿalā."
        ),
        ExtraSign(
            "ـٰ",
            "petit alif",
            "petit alif",
            "Un petit alif posé sur la lettre : il se lit « â ». ${inlineArabic("إِلٰه")} = ilâh.",
            "Un petit alif posé sur la lettre : il se lit « ā ». ${inlineArabic("إِلٰه")} = ilāh."
        ),
        ExtraSign(
            "ا",
            "alif muet",
            "alif muet",
            "Un alif qui ne se lit pas : après le « an » du tanwin (${inlineArabic("كِتَابًا")} = kitâban) " +
                "et à la fin de certains verbes (${inlineArabic("قَالُوا")} = qâloû).",
            "Un alif qui ne se lit pas : après le « an » du tanwin (${inlineArabic("كِتَابًا")} = kitāban) " +
                "et à la fin de certains verbes (${inlineArabic("قَالُوا")} = qālū)."
        ),
        ExtraSign(
            "ٱ",
            "alif wasla",
            "alif waṣla",
            "Un alif avec un petit signe dessus, au début d’un mot : il ne se prononce pas quand on enchaîne avec le mot d’avant. " +
                "Fréquent dans le Coran.",
            "Un alif avec un petit signe dessus, au début d’un mot : il ne se prononce pas quand on enchaîne avec le mot d’avant. " +
                "Fréquent dans le Coran."
        )
    )
    Column(
        Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow).padding(18.dp)
    ) {
        Text("Signes en plus", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(
            "Tu les croiseras dans les mots du Coran.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
        )
        signs.forEach { sign ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                ArabicText(sign.arabic, Modifier.width(56.dp), size = 30f, lineHeightFactor = 1.6f)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (academic) sign.academicName else sign.frenchName, style = MaterialTheme.typography.titleSmall)
                    Text(
                        if (academic) sign.academic else sign.french,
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
            "Voici de vrais mots du Coran, parmi les plus fréquents. Lis chaque mot, choisis comment il se prononce, puis écoute-le.",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(vertical = 8.dp)
        )
        ExtraSignsCard(academic)
    }
}
