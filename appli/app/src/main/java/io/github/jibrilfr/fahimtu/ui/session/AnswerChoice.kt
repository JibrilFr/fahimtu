package io.github.jibrilfr.fahimtu.ui.session

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors

/** The progress bar of the current round (session, attached words lesson). */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SessionProgressBar(progress: Float, modifier: Modifier = Modifier) {
    val animated by animateFloatAsState(progress, label = "progress")
    LinearWavyProgressIndicator(progress = { animated }, modifier = modifier)
}

/** State of an answer choice, once the answer is given. */
enum class AnswerState { NEUTRAL, CORRECT, WRONG, DIMMED }

/**
 * An answer choice of the quiz (session, attached words lesson). Right or wrong can also be read without the color:
 * a check mark or a cross, and a label for screen readers. The red stays soft, even in dark mode.
 */
@Composable
fun AnswerChoice(text: String, state: AnswerState, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val success = LocalAppColors.current.success
    val error = MaterialTheme.colorScheme.error
    val (background, border) = when (state) {
        AnswerState.NEUTRAL -> MaterialTheme.colorScheme.surfaceContainerLow to Color.Transparent
        AnswerState.CORRECT -> success.copy(alpha = 0.16f) to success
        AnswerState.WRONG -> error.copy(alpha = 0.10f) to error.copy(alpha = 0.6f)
        AnswerState.DIMMED -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.5f) to Color.Transparent
    }
    Row(
        modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(20.dp)).background(background)
            .border(2.dp, border, RoundedCornerShape(20.dp))
            .clickable(enabled = state == AnswerState.NEUTRAL, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f).padding(vertical = 2.dp),
            color = if (state == AnswerState.DIMMED) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
        )
        when (state) {
            AnswerState.CORRECT -> Icon(
                Icons.Rounded.CheckCircle,
                stringResource(R.string.cd_common_correct),
                tint = success,
                modifier = Modifier.size(22.dp)
            )

            AnswerState.WRONG ->
                Icon(Icons.Rounded.Cancel, stringResource(R.string.cd_common_wrong), tint = error, modifier = Modifier.size(22.dp))

            else -> Unit
        }
    }
}

/** Under the choices: « Bonne réponse ! » or « Pas tout à fait. C'était : … », with an icon. */
@Composable
fun AnswerVerdict(correct: Boolean, rightAnswer: String, modifier: Modifier = Modifier) {
    val color = if (correct) LocalAppColors.current.success else MaterialTheme.colorScheme.error
    Row(modifier.fillMaxWidth().padding(top = 10.dp, start = 4.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(if (correct) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel, null, tint = color, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            if (correct) stringResource(R.string.session_answer_right) else stringResource(R.string.session_answer_wrong, rightAnswer),
            style = MaterialTheme.typography.titleSmall
        )
    }
}
