package io.github.jibrilfr.fahimtu.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.ui.components.isLargeFont
import io.github.jibrilfr.fahimtu.ui.pluralText
import java.util.Locale
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt

/** « Objectif 80 % : encore 364 mots », or « atteint », or « tous ses mots sont vus ». */
@Composable
internal fun goalSentence(goal: Int, understood: Double, remaining: Int): String = when {
    understood * 100 >= goal -> stringResource(R.string.home_goal_reached, goal)
    remaining > 0 -> pluralText(R.plurals.home_goal_remaining, remaining, remaining, goal)
    else -> stringResource(R.string.home_goal_all_seen, goal)
}

/** A readable percentage: « 57 », or « 2,3 » under 10 % so that the number moves from the very first session. */
internal fun formatPercent(share: Double): String {
    val p = share * 100
    if (p <= 0.0) return "0"
    if (p >= 10.0) return p.roundToInt().toString()
    val tenths = max(0.1, floor(p * 10) / 10)
    return String.format(Locale.FRANCE, "%.1f", tenths).removeSuffix(",0")
}

/**
 * The double bar (decision of 16/12/2026): behind, in transparent accent color, the share of the words seen;
 * in front, filled, the share understood. A small stroke marks the goal.
 */
@Composable
internal fun UnderstandingBar(understood: Double, seen: Double, goal: Int, modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    val goalMark = MaterialTheme.colorScheme.onSurfaceVariant
    val u by animateFloatAsState(understood.toFloat().coerceIn(0f, 1f), label = "understood")
    val s by animateFloatAsState(seen.toFloat().coerceIn(0f, 1f), label = "seen")
    val description = stringResource(R.string.cd_home_understanding_bar, formatPercent(understood), formatPercent(seen), goal)
    Canvas(Modifier.fillMaxWidth().height(22.dp).then(modifier).semantics { contentDescription = description }) {
        val barHeight = 12.dp.toPx()
        val top = (size.height - barHeight) / 2
        val radius = CornerRadius(barHeight / 2)
        drawRoundRect(track, topLeft = Offset(0f, top), size = Size(size.width, barHeight), cornerRadius = radius)
        if (s > 0f) {
            drawRoundRect(
                accent.copy(alpha = 0.35f),
                topLeft = Offset(0f, top),
                size = Size(max(barHeight, size.width * s), barHeight),
                cornerRadius = radius
            )
        }
        if (u > 0f) {
            drawRoundRect(
                accent,
                topLeft = Offset(0f, top),
                size = Size(max(barHeight, size.width * u), barHeight),
                cornerRadius = radius
            )
        }
        // Mark of the goal.
        val x = size.width * goal / 100f
        drawLine(goalMark, Offset(x, 0f), Offset(x, size.height), strokeWidth = 2.dp.toPx())
    }
}

/** « ● Compris 12 % · ● Vus 30 % ». */
@Composable
internal fun UnderstandingLegend(understood: Double, seen: Double, modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    FlowRow(modifier, itemVerticalAlignment = Alignment.CenterVertically) {
        LegendItem(accent, stringResource(R.string.home_legend_understood, formatPercent(understood)))
        if (!isLargeFont()) {
            Text("  ·  ", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Spacer(Modifier.width(16.dp))
        }
        LegendItem(accent.copy(alpha = 0.35f), stringResource(R.string.home_legend_seen, formatPercent(seen)))
    }
}

/** A dot and its text, never separated. */
@Composable
private fun LegendItem(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Dot(color)
        Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Dot(color: Color) {
    Box(Modifier.size(10.dp).clip(CircleShape).background(color))
}
