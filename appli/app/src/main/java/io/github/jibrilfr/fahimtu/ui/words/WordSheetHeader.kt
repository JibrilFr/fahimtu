package io.github.jibrilfr.fahimtu.ui.words

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.Root
import io.github.jibrilfr.fahimtu.data.Status
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.review.ReviewCard
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.LocalDisplayOptions
import io.github.jibrilfr.fahimtu.ui.components.MasteryGauge
import io.github.jibrilfr.fahimtu.ui.components.SoundButton
import io.github.jibrilfr.fahimtu.ui.components.StatusChip
import io.github.jibrilfr.fahimtu.ui.isolateArabic
import io.github.jibrilfr.fahimtu.ui.pluralText
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors
import kotlin.math.roundToInt

/**
 * The small line at the very top: on the left, small and grey, where the word comes from; on the right, two round
 * buttons: « Signaler une erreur » (outline only) and the sound button [sound].
 */
@Composable
internal fun TopLine(text: String, description: String, onReport: () -> Unit, sound: @Composable () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text,
            Modifier.weight(1f).semantics { contentDescription = description },
            style = MaterialTheme.typography.labelLarge,
            color = c.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            Modifier.minimumInteractiveComponentSize().size(40.dp).clip(CircleShape)
                .border(1.dp, c.outlineVariant, CircleShape)
                .clickable(role = Role.Button, onClick = onReport),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Outlined.Flag,
                stringResource(R.string.cd_words_sheet_report),
                tint = c.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        sound()
    }
}

/** The grey card at the top, the only framed thing: the studied word. */
@Composable
internal fun GreyCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content
    )
}

/** « Nom · racine ك ت ب » (and « · 260 fois » with [withCount]). */
@Composable
private fun categoryLine(word: Word, root: Root?, withCount: Boolean): String {
    val category = word.category.label.replaceFirstChar(Char::uppercase)
    val n = word.occurrences
    val line = when {
        root != null && withCount -> pluralText(R.plurals.words_sheet_category_root_count, n, n, category, root.letters)
        root != null -> stringResource(R.string.words_sheet_category_root, category, root.letters)
        withCount -> pluralText(R.plurals.words_sheet_category_count, n, n, category)
        else -> category
    }
    return line.isolateArabic()
}

/** The pronunciation of the base form, if it is shown. */
@Composable
private fun BasePhonetic(word: Word) {
    val display = LocalDisplayOptions.current
    if (display.phonetics) {
        Text(
            if (display.academicPhonetics) word.academicPhonetic else word.frenchPhonetic,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

/** The Nouveau / En cours / Su chip, and once the word is started: its mastery gauge and when it comes back. */
@Composable
private fun StatusAndMastery(card: ReviewCard) {
    val today = LocalAppContext.current.today()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusChip(card.status)
            if (card.status != Status.NEW) {
                val description = stringResource(R.string.cd_words_sheet_mastery, (card.mastery * 100).roundToInt())
                MasteryGauge(card.mastery, Modifier.width(48.dp).semantics { contentDescription = description })
            }
        }
        card.daysBeforeReview(today)?.let { days ->
            Text(
                when (days) {
                    0 -> stringResource(R.string.words_sheet_review_today)
                    1 -> stringResource(R.string.words_sheet_review_tomorrow)
                    else -> pluralText(R.plurals.words_sheet_review_in_days, days, days)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Grey card of a sheet opened outside the Quran: the base form directly. */
@Composable
internal fun ColumnScope.StandaloneWordContent(word: Word, card: ReviewCard, root: Root?) {
    ArabicText(word.arabic, size = 52f, color = LocalAppColors.current.categoryColor(word.category))
    BasePhonetic(word)
    Spacer(Modifier.height(6.dp))
    Text(word.meaning.isolateArabic(), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
    Text(
        categoryLine(word, root, withCount = false),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 4.dp)
    )
    Spacer(Modifier.height(10.dp))
    StatusAndMastery(card)
}

/**
 * The « Forme de base » card (from the Quran), a thin border without background: on the left the meaning and the
 * category, on the right the Arabic, its pronunciation and its sound button; below, where we are with this word and « Je le connais déjà ».
 */
@Composable
internal fun BaseFormCard(word: Word, card: ReviewCard, root: Root?) {
    val ctx = LocalAppContext.current
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier.fillMaxWidth().padding(top = 12.dp).border(1.dp, c.outlineVariant, shape)
            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) { }) {
                SmallCapsLabel(stringResource(R.string.words_sheet_base_form))
                Text(word.meaning.isolateArabic(), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 4.dp))
                Text(categoryLine(word, root, withCount = true), style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ArabicText(word.arabic, size = 30f, color = LocalAppColors.current.categoryColor(word.category), lineHeightFactor = 1.6f)
                val display = LocalDisplayOptions.current
                if (display.phonetics) {
                    Text(
                        if (display.academicPhonetics) word.academicPhonetic else word.frenchPhonetic,
                        style = MaterialTheme.typography.labelMedium,
                        color = c.onSurfaceVariant
                    )
                }
            }
            SoundButton(word.id, size = 40.dp)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            StatusAndMastery(card)
            Spacer(Modifier.weight(1f))
            SmallKnownButton(card.alreadyKnown) { ctx.toggleKnown(word.id) }
        }
    }
}

/** « Tu connais sûrement déjà ce mot », and the note of the base form: plain text, under the cards. */
@Composable
internal fun ColumnScope.MemoryAids(word: Word) {
    word.knownInFrench?.let {
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Lightbulb, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.common_known_in_french, it).isolateArabic(), style = MaterialTheme.typography.bodyMedium)
        }
    }
    word.note?.let { note ->
        Text(
            note.isolateArabic(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp)
        )
    }
}

/** A highlighted memory aid (card of a word during a session): a light bulb and a sentence on a colored background. */
@Composable
fun ColumnScope.MemoryAid(text: String, modifier: Modifier = Modifier) {
    Spacer(Modifier.height(12.dp))
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.tertiaryContainer).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Lightbulb, null, tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(text.isolateArabic(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
    }
}
