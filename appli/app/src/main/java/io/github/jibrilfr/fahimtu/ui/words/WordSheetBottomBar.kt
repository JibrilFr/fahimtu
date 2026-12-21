package io.github.jibrilfr.fahimtu.ui.words

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.Reference
import io.github.jibrilfr.fahimtu.review.ReviewCard
import io.github.jibrilfr.fahimtu.ui.AppContext
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.components.KeepIcon
import io.github.jibrilfr.fahimtu.ui.components.rememberPositionMarker
import io.github.jibrilfr.fahimtu.ui.quran.LoadedVerseWord
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors

/**
 * The fixed bar at the bottom of the sheet: « Garder » (filled button), then, from the Quran, the previous word (small
 * button) and « Mot suivant » of the verse; elsewhere, « Je le connais déjà ».
 */
@Composable
internal fun WordSheetBottomBar(
    wordId: Int,
    card: ReviewCard,
    fromVerse: Reference?,
    inVerse: LoadedVerseWord?,
    bottomMargin: Dp,
    modifier: Modifier = Modifier
) {
    val ctx = LocalAppContext.current
    val background = MaterialTheme.colorScheme.surfaceContainer
    val padding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    Column(modifier.fillMaxWidth()) {
        // The scrolling content fades out under the bar instead of being cut off sharply.
        Spacer(Modifier.fillMaxWidth().height(20.dp).background(Brush.verticalGradient(listOf(background.copy(alpha = 0f), background))))
        Row(
            Modifier.fillMaxWidth().background(background)
                .padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = bottomMargin)
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val marker = rememberPositionMarker()
            Button(
                onClick = { ctx.keepWord(wordId, marker.center) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
                contentPadding = padding
            ) {
                KeepIcon(card.kept, null, Modifier.size(18.dp), marker = marker)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(if (card.kept) R.string.words_sheet_kept else R.string.words_sheet_keep), textAlign = TextAlign.Center)
            }
            if (fromVerse != null) {
                val previous = inVerse?.previous
                val next = inVerse?.next
                // A pill as tall as the two buttons around it.
                OutlinedButton(
                    onClick = { previous?.let { ctx.nav.replaceTop(Screen.WordSheet(it.wordId, it.reference)) } },
                    enabled = previous != null,
                    modifier = Modifier.fillMaxHeight(),
                    contentPadding = PaddingValues(horizontal = 14.dp)
                ) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, stringResource(R.string.cd_words_sheet_previous)) }
                FilledTonalButton(
                    onClick = { next?.let { ctx.nav.replaceTop(Screen.WordSheet(it.wordId, it.reference)) } },
                    enabled = next != null,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentPadding = padding
                ) {
                    Text(stringResource(R.string.words_sheet_next), textAlign = TextAlign.Center)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, Modifier.size(20.dp))
                }
            } else {
                KnownButton(
                    card.alreadyKnown,
                    padding,
                    onToggle = { ctx.toggleKnown(wordId) },
                    modifier = Modifier.weight(1.4f).fillMaxHeight()
                )
            }
        }
    }
}

/**
 * « Je le connais déjà » (or « Remettre à apprendre »), with a message and « Annuler ». « Annuler » only reverts
 * this choice: a note written in the meantime, or a « Garder », stay as they are.
 */
internal fun AppContext.toggleKnown(wordId: Int) {
    val before = progress.card(wordId).alreadyKnown
    progress.save(progress.card(wordId).copy(alreadyKnown = !before))
    showMessage(app.getString(if (before) R.string.common_back_in_path else R.string.common_marked_known)) {
        progress.save(progress.card(wordId).copy(alreadyKnown = before))
    }
}

/**
 * « Je le connais déjà »: a toggle button. The label always says what the button does; when the word is marked as
 * known, the button fills up (filled check) and a line recalls it under the cards at the top.
 */
@Composable
private fun KnownButton(known: Boolean, contentPadding: PaddingValues, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val stateText = stringResource(if (known) R.string.cd_words_sheet_known_state else R.string.cd_words_sheet_not_known_state)
    val state = Modifier.semantics { stateDescription = stateText }
    if (known) {
        val success = LocalAppColors.current.success
        FilledTonalButton(
            onClick = onToggle,
            modifier = modifier.then(state),
            contentPadding = contentPadding,
            colors = ButtonDefaults.filledTonalButtonColors(containerColor = success.copy(alpha = 0.18f), contentColor = success)
        ) {
            Icon(Icons.Rounded.CheckCircle, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.words_sheet_unmark_known), textAlign = TextAlign.Center)
        }
    } else {
        OutlinedButton(onClick = onToggle, modifier = modifier.then(state), contentPadding = contentPadding) {
            Icon(Icons.Rounded.CheckCircleOutline, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.common_know_already), textAlign = TextAlign.Center)
        }
    }
}

/** The small version of « Je le connais déjà », in the « Forme de base » card. */
@Composable
internal fun SmallKnownButton(known: Boolean, onToggle: () -> Unit) {
    val color = if (known) LocalAppColors.current.success else MaterialTheme.colorScheme.primary
    val stateText = stringResource(if (known) R.string.cd_words_sheet_known_state else R.string.cd_words_sheet_not_known_state)
    TextButton(
        onClick = onToggle,
        modifier = Modifier.semantics { stateDescription = stateText },
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = color)
    ) {
        Icon(if (known) Icons.Rounded.CheckCircle else Icons.Rounded.CheckCircleOutline, null, Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(if (known) R.string.words_sheet_unmark_known else R.string.common_know_already))
    }
}
