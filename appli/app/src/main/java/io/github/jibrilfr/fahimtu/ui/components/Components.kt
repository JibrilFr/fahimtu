package io.github.jibrilfr.fahimtu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.jibrilfr.fahimtu.data.Status
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors

// --------------------------------------------------------------------- status and mastery

@Composable
fun StatusChip(status: Status, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val (background, text) = when (status) {
        Status.NEW -> c.surfaceContainerHighest to c.onSurfaceVariant
        Status.LEARNING -> c.primaryContainer to c.onPrimaryContainer
        Status.LEARNED -> LocalAppColors.current.success.copy(alpha = 0.18f) to LocalAppColors.current.success
    }
    Text(
        status.label,
        modifier = modifier.clip(CircleShape).background(background).padding(horizontal = 10.dp, vertical = 3.dp),
        color = text,
        style = MaterialTheme.typography.labelMedium
    )
}

/** The mastery of a word, as a thin gauge: 40 dp wide unless [modifier] gives another width. */
@Composable
fun MasteryGauge(mastery: Float, modifier: Modifier = Modifier) {
    LinearProgressIndicator(
        progress = { mastery },
        modifier = modifier.width(40.dp).height(5.dp),
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
        drawStopIndicator = {}
    )
}

// --------------------------------------------------------------------- titles

@Composable
fun ScreenTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier.padding(top = 20.dp, bottom = 8.dp),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary
    )
}

/** A font at least 30 % larger (Android accessibility setting): what stands side by side goes one below the other. */
@Composable
fun isLargeFont(): Boolean = LocalDensity.current.fontScale >= 1.3f
