package io.github.jibrilfr.fahimtu.ui.words

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.SmallPhonetic
import io.github.jibrilfr.fahimtu.ui.components.rememberFormPhonetic
import io.github.jibrilfr.fahimtu.ui.pluralText
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors

/**
 * A mini-lesson offered before the session: what it is about, how long it takes and that it asks questions, a visual
 * example (a word cut into its pieces) and three choices. [onClose]: the cross, which leaves the session.
 */
@Composable
fun AttachedWordsTipIntro(
    lesson: AttachedWordsMiniLesson,
    onNow: () -> Unit,
    onLater: () -> Unit,
    onNever: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.colorScheme
    Column(modifier.fillMaxSize().safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
            IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, stringResource(R.string.cd_common_stop_session)) }
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
        ) {
            Box(Modifier.size(56.dp).clip(CircleShape).background(c.surfaceContainerHigh), contentAlignment = Alignment.Center) {
                Icon(TipIcon, null, tint = c.onSurfaceVariant, modifier = Modifier.size(28.dp))
            }
            Text(
                stringResource(lesson.title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Text(
                stringResource(R.string.words_mini_offer_duration, lesson.number, AttachedWordsPath.lessons.size),
                style = MaterialTheme.typography.labelLarge,
                color = c.onSurfaceVariant,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(c.surfaceContainerHigh)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            )
            Text(
                pluralText(R.plurals.words_mini_offer_text, lesson.pieces.size, lesson.pieces.size),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center
            )
            AttachedWordsExample()
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(onClick = onNow, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Text(stringResource(R.string.words_attached_now), style = MaterialTheme.typography.titleMedium)
            }
            FilledTonalButton(onClick = onLater, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.common_later))
            }
            TextButton(onClick = onNever, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.words_attached_never)) }
        }
    }
}

/** وَٱلْكِتَٰبُ = وَ « et » + ٱلْ « le » + كِتَٰبُ « livre », each piece in its color, in reading order (right to left). */
@Composable
private fun AttachedWordsExample() {
    val colors = LocalAppColors.current
    val pieces = listOf(
        Triple("وَ", stringResource(R.string.words_attached_example_and), colors.particle),
        Triple("ٱلْ", stringResource(R.string.words_attached_example_the), colors.verb),
        Triple("كِتَٰبُ", stringResource(R.string.words_attached_example_book), colors.noun)
    )
    val description = stringResource(R.string.cd_words_attached_example)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ArabicText("وَٱلْكِتَٰبُ", size = 40f, lineHeightFactor = 1.6f)
        SmallPhonetic(rememberFormPhonetic("وَٱلْكِتَٰبُ"), style = MaterialTheme.typography.titleSmall)
        Text(
            stringResource(R.string.words_attached_example_meaning),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        // Right to left, like the word: « et » is on the right.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                pieces.forEachIndexed { i, (arabic, french, color) ->
                    if (i > 0) Text("+", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Piece(arabic, french, color)
                }
            }
        }
    }
}

@Composable
private fun Piece(arabic: String, french: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.widthIn(min = 64.dp).clip(RoundedCornerShape(16.dp)).background(color.copy(alpha = 0.14f))
                .padding(horizontal = 12.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) { ArabicText(arabic, size = 30f, color = color, lineHeightFactor = 1.6f) }
        Text(
            stringResource(R.string.words_attached_example_piece, french),
            style = MaterialTheme.typography.labelLarge,
            color = color,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
