package io.github.jibrilfr.fahimtu.ui.onboarding

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.rememberAppHaptics
import io.github.jibrilfr.fahimtu.ui.pluralText
import io.github.jibrilfr.fahimtu.ui.theme.ArabicFont
import kotlinx.coroutines.delay

/**
 * The finger goes back to the previous question by sliding down, and comes down again by sliding up. The page scrolls
 * first if it is longer than the screen: only what is left of the slide counts.
 */
@Composable
internal fun Modifier.slideBetweenQuestions(onBack: () -> Unit, onForward: () -> Unit): Modifier {
    val back by rememberUpdatedState(onBack)
    val forward by rememberUpdatedState(onForward)
    val threshold = with(LocalDensity.current) { 64.dp.toPx() }
    val connection = remember(threshold) {
        object : NestedScrollConnection {
            private var slide = 0f
            private var done = false

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && !done) {
                    slide += available.y
                    if (slide > threshold || slide < -threshold) {
                        done = true
                        if (slide > 0) back() else forward()
                    }
                }
                return Offset.Zero
            }

            // The finger is lifted: the next slide starts from zero.
            override suspend fun onPreFling(available: Velocity): Velocity {
                slide = 0f
                done = false
                return Velocity.Zero
            }
        }
    }
    return nestedScroll(connection)
}

@Composable
internal fun WelcomeStep(wordsFor80: Int, onContinue: () -> Unit) {
    // The button stays fixed at the bottom (like « Continuer »): in landscape, the rest scrolls above it.
    Column(Modifier.fillMaxSize().padding(horizontal = 28.dp)) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ArabicText("فَهِمْتُ", size = 64f, color = MaterialTheme.colorScheme.primary)
            Text("Fahimtu", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.onboarding_app_meaning), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(40.dp))
            Text(
                pluralText(R.plurals.onboarding_welcome_words, wordsFor80, wordsFor80),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )
        }
        Button(onClick = onContinue, modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp).heightIn(min = 56.dp)) {
            Text(stringResource(R.string.common_start), style = MaterialTheme.typography.titleMedium)
        }
    }
}

internal class ChoiceOption(
    val title: String,
    val detail: String?,
    val selected: Boolean,
    val checkbox: Boolean = false,
    val recommended: Boolean = false,
    /** An example in Arabic, shown large above the detail. */
    val example: String? = null,
    /** What the choice changes, under the detail. */
    val note: String? = null,
    val action: () -> Unit
)

/**
 * A question: its title written word by word, so that it is read before the answers, then its explanation and its
 * answers one by one. Nothing has to be waited for: an answer can be touched as soon as it shows. [animate] false: a
 * question already seen, shown at once. [nextTitle]: the next question, barely visible below.
 */
@Composable
internal fun QuestionStep(
    number: Int,
    total: Int,
    title: String,
    subtitle: String,
    options: List<ChoiceOption>,
    animate: Boolean,
    onReveal: () -> Unit,
    nextTitle: String?,
    buttonLabel: String? = null,
    onContinue: () -> Unit = {}
) {
    val words = remember(title) { title.split(' ') }
    var shownWords by remember(number) { mutableIntStateOf(if (animate) 0 else words.size) }
    // 0: the explanation has not arrived yet; 1: it has; then one more for each answer, and for the button.
    var shownParts by remember(number) { mutableIntStateOf(if (animate) 0 else Int.MAX_VALUE) }
    val currentOnReveal by rememberUpdatedState(onReveal)
    LaunchedEffect(number) {
        if (!animate) return@LaunchedEffect
        val wordDelay = QuestionReveal.wordDelay(words.size)
        while (shownWords < words.size) {
            delay(wordDelay)
            shownWords++
        }
        while (shownParts < options.size + 2) {
            delay(QuestionReveal.ANSWER_DELAY_MS)
            shownParts++
        }
        currentOnReveal()
    }
    // TalkBack announces the step at each screen change: « Étape 3 sur 6 : Ton objectif ».
    val stepTitle = stringResource(R.string.cd_onboarding_step_title, number, total, title)
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp).semantics { paneTitle = stepTitle }) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(24.dp))
            WordByWordTitle(words, shownWords)
            Appearing(shownParts >= 1) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp, bottom = 28.dp)
                )
            }
            // Single choices form a group (radio buttons); the checkboxes stay independent.
            Column(if (options.none { it.checkbox }) Modifier.selectableGroup() else Modifier) {
                options.forEachIndexed { i, o ->
                    val shown = shownParts >= i + 2
                    Appearing(shown) { OptionCard(o, enabled = shown) }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
        // Only the checkbox question (modules) has a button to confirm.
        if (buttonLabel != null) {
            val shown = shownParts >= options.size + 2
            Appearing(shown) {
                Button(
                    onClick = onContinue,
                    enabled = shown,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp).heightIn(min = 56.dp)
                ) { Text(buttonLabel, style = MaterialTheme.typography.titleMedium) }
            }
        }
        // A hint that the questions go on below. Not for TalkBack, which reads the question on screen.
        Text(
            nextTitle.orEmpty(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(vertical = 10.dp).alpha(0.14f).clearAndSetSemantics { }
        )
    }
}

/** The question, with the words not written yet invisible: the lines never move. TalkBack reads it whole. */
@Composable
private fun WordByWordTitle(words: List<String>, shown: Int) {
    Text(
        buildAnnotatedString {
            words.forEachIndexed { i, word ->
                if (i > 0) append(' ')
                if (i < shown) append(word) else withStyle(SpanStyle(color = Color.Transparent)) { append(word) }
            }
        },
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.semantics { heading() }
    )
}

/** Fades in while rising a little. Its place is kept from the start: nothing jumps. */
@Composable
internal fun Appearing(shown: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val progress by animateFloatAsState(if (shown) 1f else 0f, tween(320), label = "appearing")
    Box(
        modifier.graphicsLayer {
            alpha = progress
            translationY = (1f - progress) * 18.dp.toPx()
        }
    ) { content() }
}

@Composable
private fun OptionCard(o: ChoiceOption, enabled: Boolean) {
    val c = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(24.dp)
    // Role and state for TalkBack: checkbox (checked or not) or radio button (selected or not).
    val haptics = rememberAppHaptics()
    val action = if (o.checkbox) {
        Modifier.toggleable(value = o.selected, enabled = enabled, role = Role.Checkbox, onValueChange = {
            haptics.toggle(it)
            o.action()
        })
    } else {
        Modifier.selectable(selected = o.selected, enabled = enabled, role = Role.RadioButton, onClick = {
            haptics.click()
            o.action()
        })
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (o.selected) c.primaryContainer else c.surfaceContainerLow)
            // A border on the cards not chosen: they stand out from the background, even in light mode.
            .border(if (o.selected) 2.dp else 1.dp, if (o.selected) c.primary else c.outlineVariant, shape)
            .then(action)
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OptionTexts(o, Modifier.weight(1f))
        if (o.checkbox) {
            Box(
                Modifier.size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (o.selected) c.primary else c.surfaceContainerLow)
                    // Empty box clearly visible: a border, not only a pale background.
                    .border(2.dp, if (o.selected) c.primary else c.outline, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) { if (o.selected) Icon(Icons.Rounded.Check, null, tint = c.onPrimary, modifier = Modifier.size(18.dp)) }
        }
    }
}

@Composable
private fun OptionTexts(o: ChoiceOption, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    Column(modifier) {
        if (o.recommended) {
            Text(
                stringResource(R.string.onboarding_recommended),
                Modifier.padding(bottom = 4.dp).clip(CircleShape).background(c.primary).padding(horizontal = 8.dp, vertical = 2.dp),
                color = c.onPrimary,
                style = MaterialTheme.typography.labelSmall
            )
        }
        Text(o.title, style = MaterialTheme.typography.titleMedium, color = if (o.selected) c.onPrimaryContainer else c.onSurface)
        if (o.example != null) {
            Text(
                o.example,
                // The Arabic is read by TalkBack through the French detail, more useful to a beginner.
                Modifier.padding(vertical = 2.dp).clearAndSetSemantics {},
                color = if (o.selected) c.onPrimaryContainer else c.onSurface,
                style = TextStyle(fontFamily = ArabicFont, fontSize = 24.sp, lineHeight = 40.sp, textDirection = TextDirection.Ltr)
            )
        }
        if (o.detail != null) {
            Text(
                o.detail,
                style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr),
                color = if (o.selected) c.onPrimaryContainer else c.onSurfaceVariant
            )
        }
        if (o.note != null) {
            Text(
                o.note,
                Modifier.padding(top = 6.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = if (o.selected) c.onPrimaryContainer else c.onSurface
            )
        }
    }
}

@Composable
internal fun StepDots(active: Int, total: Int) {
    val description = stringResource(R.string.cd_onboarding_step, active + 1, total)
    Row(
        Modifier.clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        repeat(total) { i ->
            Box(
                Modifier.height(6.dp).width(if (i == active) 22.dp else 6.dp).clip(CircleShape)
                    .background(if (i <= active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest)
            )
        }
    }
}
