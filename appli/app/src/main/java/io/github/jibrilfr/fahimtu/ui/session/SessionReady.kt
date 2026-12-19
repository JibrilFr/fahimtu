package io.github.jibrilfr.fahimtu.ui.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.ui.pluralText
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors

/**
 * Between the mini-lesson and the cards (decision of 19/12/2026): the lesson is over, the session of the day starts. The
 * user knows where they are, and can stop here.
 */
@Composable
internal fun SessionReady(
    lessonDone: Boolean,
    reviews: Int,
    newWords: Int,
    onStart: () -> Unit,
    onLater: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp)) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
        ) {
            if (lessonDone) {
                Icon(Icons.Rounded.CheckCircle, null, tint = LocalAppColors.current.success, modifier = Modifier.size(56.dp))
                Text(
                    stringResource(R.string.session_ready_lesson_done),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
            Text(
                stringResource(R.string.session_ready_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Text(
                listOfNotNull(
                    reviews.takeIf { it > 0 }?.let { pluralText(R.plurals.home_session_to_review, it, it) },
                    newWords.takeIf { it > 0 }?.let { pluralText(R.plurals.home_new_words, it, it) }
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center
            )
        }
        Button(onClick = onStart, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Text(stringResource(R.string.common_start), style = MaterialTheme.typography.titleMedium)
        }
        TextButton(onClick = onLater, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Text(stringResource(R.string.common_later))
        }
    }
}
