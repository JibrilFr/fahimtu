package io.github.jibrilfr.fahimtu.ui.words

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.Status
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.review.ReviewCard
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.LocalDisplayOptions
import io.github.jibrilfr.fahimtu.ui.components.MasteryGauge
import io.github.jibrilfr.fahimtu.ui.components.StatusChip
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors

/** A word in a list (Words tab, attached words lesson): Arabic, pronunciation, meaning, status and mastery. */
@Composable
fun WordRow(word: Word, card: ReviewCard, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val display = LocalDisplayOptions.current
    val phonetic = when {
        !display.phonetics -> ""
        display.academicPhonetics -> word.academicPhonetic
        else -> word.frenchPhonetic
    }
    // With TalkBack, the row reads as a single sentence: « qalb, cœur, 132 fois dans le Coran, en cours ».
    val occurrences = pluralStringResource(R.plurals.words_occurrences, word.occurrences, word.occurrences)
    val sentence = listOfNotNull(
        word.frenchPhonetic.takeIf { it.isNotBlank() },
        word.meaning,
        occurrences,
        card.status.label.lowercase(),
        stringResource(R.string.cd_words_row_kept_part).takeIf { card.kept }
    ).joinToString(", ")
    val openLabel = stringResource(R.string.cd_common_open_sheet)
    Row(
        modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(20.dp))
            .clearAndSetSemantics {
                contentDescription = sentence
                role = Role.Button
                onClick(label = openLabel) {
                    onClick()
                    true
                }
            }
            .background(MaterialTheme.colorScheme.surfaceContainerLow).clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Fixed-width column: the Arabic and the meaning line up from one row to the next.
        Column(Modifier.width(112.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            ArabicText(word.arabic, size = 26f, color = LocalAppColors.current.categoryColor(word.category), lineHeightFactor = 1.6f)
            if (phonetic.isNotBlank()) {
                Text(
                    phonetic,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(word.meaning, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                occurrences,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(8.dp))
        // The bookmark goes under the chip, next to the gauge: it does not widen the column, and the meaning keeps
        // all its room (without wrapping because of it).
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            StatusChip(card.status)
            if (card.kept || card.status != Status.NEW) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (card.kept) {
                        Icon(
                            Icons.Rounded.Bookmark,
                            stringResource(R.string.cd_common_kept),
                            Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (card.status != Status.NEW) MasteryGauge(card.mastery)
                }
            }
        }
    }
}
