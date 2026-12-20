package io.github.jibrilfr.fahimtu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.Reference
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.session.ModuleForms
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors
import io.github.jibrilfr.fahimtu.ui.words.MemoryAid
import io.github.jibrilfr.fahimtu.ui.words.VerseCard

/** The shape of the word cards (review, presentation, Cards game). */
val CardShape = RoundedCornerShape(36.dp)

/** The top of a card: a badge (status, « Nouveau mot 1 / 5 ») and the "Keep" bookmark. */
@Composable
private fun CardHeader(wordId: Int, badge: String?) {
    val ctx = LocalAppContext.current
    val kept = ctx.progress.cards.collectAsStateWithLifecycle().value[wordId]?.kept == true
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (badge != null) {
            Text(
                badge,
                Modifier.clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Spacer(Modifier.weight(1f))
        val marker = rememberPositionMarker()
        IconButton(onClick = { ctx.keepWord(wordId, marker.center) }) {
            KeepIcon(
                kept,
                stringResource(if (kept) R.string.cd_common_unkeep_word else R.string.cd_common_keep_word),
                tint = if (kept) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                marker = marker
            )
        }
    }
}

/**
 * The content of a word card, as in the mockup: the word in large type, its meaning, the pronunciation with the sound,
 * the example verse, and « Je le connais déjà ». Neither root nor number of occurrences: they are on the word sheet.
 */
@Composable
fun WordCardContent(
    word: Word,
    badge: String?,
    modifier: Modifier = Modifier,
    autoPlay: Boolean = true,
    onKnowAlready: (() -> Unit)? = null,
    /** Color of the Arabic word. Null: the color of its category. The session keeps it neutral (decision of 16/12/2026). */
    arabicColor: Color? = null
) {
    val ctx = LocalAppContext.current
    Column(
        modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CardHeader(word.id, badge)
        ArabicText(
            word.arabic,
            size = 64f,
            color = arabicColor ?: LocalAppColors.current.categoryColor(word.category),
            lineHeightFactor = 1.4f
        )
        Text(word.meaning, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Pronunciation(word, autoPlay = autoPlay)
        word.knownInFrench?.let { MemoryAid(stringResource(R.string.common_known_in_french, it)) }
        ModuleForms(word)
        Reference.parse(word.example)?.let { ref ->
            VerseCard(ref, arabicSize = 20f)
            TextButton(onClick = { ctx.nav.open(Screen.WordSheet(word.id, ref)) }) {
                Text(stringResource(R.string.common_see_word_in_verse))
            }
        }
        if (onKnowAlready != null) {
            TextButton(onClick = onKnowAlready) {
                Text(
                    stringResource(R.string.common_know_already),
                    style = MaterialTheme.typography.titleSmall,
                    textDecoration = TextDecoration.Underline,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        // Some room under « Je le connais déjà »: with a large font, it stays visible when scrolling, even when a
        // bottom message (« Marqué comme su · Annuler », 4 seconds) lands on the bottom of the card.
        Spacer(Modifier.height(64.dp))
    }
}

/** The front of a card: the word alone, in large type. The phonetics only show there with « Toujours ». */
@Composable
fun CardFront(text: @Composable () -> Unit, prompt: String, wordId: Int, badge: String?, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        CardHeader(wordId, badge)
        Spacer(Modifier.weight(1f))
        text()
        Spacer(Modifier.weight(1f))
        Text(
            prompt,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
    }
}

/**
 * The two big « Pas su » / « Su » buttons of the mockup, side by side. [notKnownDetail] and [knownDetail]: when the
 * word will come back (only in review: in games, only the misses count).
 */
@Composable
fun RecallButtons(
    notKnownDetail: String?,
    knownDetail: String?,
    onDontKnow: () -> Unit,
    onKnow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberAppHaptics()
    // Flexible height: with a large font, the buttons grow together instead of cutting the text.
    Row(
        modifier.fillMaxWidth().heightIn(min = 80.dp).height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AnswerButton(
            stringResource(R.string.common_not_known),
            notKnownDetail,
            Icons.Rounded.Close,
            RoundedCornerShape(28.dp, 10.dp, 10.dp, 28.dp),
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.onSurface,
            {
                haptics.click()
                onDontKnow()
            }
        )
        AnswerButton(
            stringResource(R.string.common_known),
            knownDetail,
            Icons.Rounded.Done,
            RoundedCornerShape(10.dp, 28.dp, 28.dp, 10.dp),
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.onPrimary,
            {
                haptics.click()
                onKnow()
            }
        )
    }
}

@Composable
private fun RowScope.AnswerButton(
    title: String,
    detail: String?,
    icon: ImageVector,
    shape: RoundedCornerShape,
    background: Color,
    content: Color,
    onClick: () -> Unit
) {
    Column(
        Modifier.weight(1f).fillMaxHeight().clip(shape).background(background).clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = content, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = content)
        }
        if (detail != null) {
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = content.copy(alpha = 0.8f),
                textAlign = TextAlign.Center
            )
        }
    }
}
