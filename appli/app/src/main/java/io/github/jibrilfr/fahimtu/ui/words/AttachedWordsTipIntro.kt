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
import io.github.jibrilfr.fahimtu.data.AppSettings
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.isolateArabic
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors

/**
 * « Jamais » on the tip « Les petits mots collés »: stored like a lesson in the progress (stored value: do not
 * change), next to [ATTACHED_WORDS_LESSON] (« faite »). The Words tab reads both.
 */
const val ATTACHED_WORDS_TIP_DECLINED = "petits_mots_refusee"

/**
 * When the tip « Les petits mots collés » is offered before a session (decision of 17/12/2026 in the evening): at the
 * first session, as long as it is neither done nor declined. « Plus tard » brings it back at most once, at the first
 * session of a later day; after that, it no longer comes back by itself (it stays in the Words tab and the word sheet).
 */
object AttachedWordsTipOffer {
    /** After this many « Plus tard », the screen no longer comes back by itself. */
    const val MAX_POSTPONEMENTS = 2

    /** [lessons]: the lessons of the progress (`ProgressStore.lessons`). */
    fun shouldOffer(lessons: Set<String>, settings: AppSettings, today: Long): Boolean = !closed(lessons) &&
        settings.attachedWordsTipPostponements < MAX_POSTPONEMENTS &&
        settings.attachedWordsTipPostponedOn.let { it == null || today > it }

    /** « Plus tard »: counted, with the day (it does not come back the same day). */
    fun postponed(settings: AppSettings, today: Long): AppSettings = settings.copy(
        attachedWordsTipPostponements = settings.attachedWordsTipPostponements + 1,
        attachedWordsTipPostponedOn = today
    )

    /**
     * The tip no longer needs to be offered anywhere: it is done ([ATTACHED_WORDS_LESSON]) or declined with « Jamais »
     * ([ATTACHED_WORDS_TIP_DECLINED]). It can still be opened from a word sheet.
     */
    fun closed(lessons: Set<String>): Boolean = ATTACHED_WORDS_LESSON in lessons || ATTACHED_WORDS_TIP_DECLINED in lessons
}

/**
 * « Avant de commencer : les petits mots collés »: a short screen before the session, with one sentence, a visual
 * example (a word cut into its pieces) and three choices. [onClose]: the cross, which leaves the session.
 */
@Composable
fun AttachedWordsTipIntro(onNow: () -> Unit, onLater: () -> Unit, onNever: () -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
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
                stringResource(R.string.words_attached_intro_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Text(
                stringResource(R.string.words_attached_duration),
                style = MaterialTheme.typography.labelLarge,
                color = c.onSurfaceVariant,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(c.surfaceContainerHigh)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            )
            Text(
                stringResource(R.string.words_attached_intro_text).isolateArabic(),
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
