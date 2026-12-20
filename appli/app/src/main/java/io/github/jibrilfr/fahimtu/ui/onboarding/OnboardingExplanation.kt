package io.github.jibrilfr.fahimtu.ui.onboarding

import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.ui.components.isLargeFont
import io.github.jibrilfr.fahimtu.ui.pluralText
import kotlinx.coroutines.delay

/** The time to read before the button exists: no button, nothing to touch without reading. */
private const val BUTTON_DELAY_MS = 3_000L
private const val PART_DELAY_MS = 420L

/** Title, sentence, the four moments of the drawing, last sentence. */
private const val PART_COUNT = 7

/**
 * Once the questions are over: how the sessions work, in two sentences and a drawing (decision of 19/12/2026). It comes
 * little by little, and « C'est parti » only appears after 3 seconds. With TalkBack, everything is there at once.
 */
@Composable
internal fun OnboardingExplanation(pace: Int, onFinish: () -> Unit) {
    val context = LocalContext.current
    val atOnce = remember { context.getSystemService(AccessibilityManager::class.java)?.isTouchExplorationEnabled == true }
    var parts by rememberSaveable { mutableIntStateOf(if (atOnce) PART_COUNT else 0) }
    var button by rememberSaveable { mutableStateOf(atOnce) }
    LaunchedEffect(Unit) {
        while (parts < PART_COUNT) {
            delay(if (parts == 0) PART_DELAY_MS / 2 else PART_DELAY_MS)
            parts++
        }
    }
    LaunchedEffect(Unit) {
        if (!button) {
            delay(BUTTON_DELAY_MS)
            button = true
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterVertically)
        ) {
            Appearing(parts >= 1) {
                Text(
                    stringResource(R.string.onboarding_explanation_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() }
                )
            }
            Appearing(parts >= 2) {
                Text(
                    pluralText(R.plurals.onboarding_explanation_daily, pace, pace),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
            }
            WordTimeline(shown = parts - 2)
            Appearing(parts >= PART_COUNT) {
                Text(
                    stringResource(R.string.onboarding_explanation_memory),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
            }
        }
        // Its place is kept: the text above does not move when it arrives.
        Column(Modifier.fillMaxWidth().height(88.dp), verticalArrangement = Arrangement.Center) {
            AnimatedVisibility(button, enter = fadeIn()) {
                Button(onClick = onFinish, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Text(stringResource(R.string.onboarding_explanation_start), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

/** A word that is known each time: today, tomorrow, in a week, in a month. The gaps grow. */
@Composable
private fun WordTimeline(shown: Int) {
    val c = MaterialTheme.colorScheme
    val description = stringResource(R.string.cd_onboarding_explanation_timeline)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(c.surfaceContainerLow)
            .padding(horizontal = 12.dp, vertical = 20.dp).clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            stringResource(R.string.onboarding_explanation_example),
            style = MaterialTheme.typography.labelLarge,
            color = c.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        val labels = listOf(
            R.string.onboarding_explanation_today,
            R.string.onboarding_explanation_tomorrow,
            R.string.onboarding_explanation_week,
            R.string.onboarding_explanation_month
        )
        if (isLargeFont()) {
            // Four columns would cut the words in the middle: from top to bottom.
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                labels.forEachIndexed { i, label ->
                    Appearing(shown > i) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(18.dp).clip(CircleShape).background(if (i == 0) c.tertiary else c.primary))
                            Text(stringResource(label), Modifier.padding(start = 12.dp), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
            return@Column
        }
        Row(
            Modifier.fillMaxWidth().drawBehind {
                // The line behind the four dots, from the middle of the first one to the middle of the last one.
                val y = 9.dp.toPx()
                drawLine(c.outlineVariant, Offset(size.width / 8, y), Offset(size.width * 7 / 8, y), 2.dp.toPx())
            }
        ) {
            labels.forEachIndexed { i, label ->
                Appearing(shown > i, Modifier.weight(1f)) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(18.dp).clip(CircleShape).background(if (i == 0) c.tertiary else c.primary))
                        Text(
                            stringResource(label),
                            style = MaterialTheme.typography.labelMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        }
    }
}
