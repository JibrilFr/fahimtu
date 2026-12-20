package io.github.jibrilfr.fahimtu.ui.session

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.ui.pluralText
import kotlinx.coroutines.delay

/** Stored with the rules of the games already shown: must not change. */
const val NEW_WORDS_EXPLANATION = "SEANCE"

/** The pause between two steps, then before the button. */
private const val STEP_DELAY_MS = 700L

/**
 * The first time, just before the first new word (decision of 20/12/2026): discover 5 words, answer 5 questions on them,
 * and again until the number of the day.
 */
@Composable
internal fun NewWordsExplanation(newWords: Int, onStart: () -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val group = minOf(SessionViewModel.GROUP_SIZE, newWords)
    val steps = listOfNotNull(
        Icons.Rounded.Lightbulb to pluralText(R.plurals.session_explanation_discover, group, group),
        Icons.Rounded.Quiz to pluralText(R.plurals.session_explanation_quiz, group, group),
        (Icons.Rounded.Autorenew to stringResource(R.string.session_explanation_again, newWords)).takeIf { newWords > group }
    )
    var shown by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (shown <= steps.size) {
            delay(STEP_DELAY_MS)
            shown++
        }
    }
    Column(modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp)) {
        IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, stringResource(R.string.cd_common_stop_session)) }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
        ) {
            Text(
                stringResource(R.string.session_explanation_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            steps.forEachIndexed { i, (icon, text) ->
                AnimatedVisibility(shown > i, enter = fadeIn(tween(350)) + slideInVertically(tween(350)) { it / 4 }) { StepRow(icon, text) }
            }
        }
        // Its place is kept: nothing moves when it arrives.
        Column(Modifier.fillMaxWidth().height(80.dp), verticalArrangement = Arrangement.Center) {
            AnimatedVisibility(shown > steps.size, enter = fadeIn()) {
                Button(onClick = onStart, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Text(stringResource(R.string.games_rules_start), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
private fun StepRow(icon: ImageVector, text: String) {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(c.surfaceContainerLow).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(c.primaryContainer), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = c.onPrimaryContainer)
        }
        Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
    }
}
