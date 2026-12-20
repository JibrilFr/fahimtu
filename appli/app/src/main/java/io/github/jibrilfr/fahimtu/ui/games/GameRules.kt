package io.github.jibrilfr.fahimtu.ui.games

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors
import kotlinx.coroutines.delay

/** Opens the rules of the game in progress (the « ? » of the top bar), null outside a game. */
val LocalGameRules = compositionLocalOf<(() -> Unit)?> { null }

/** How to play, in a sentence or two. */
@get:StringRes
val GameType.ruleRes: Int
    get() = when (this) {
        GameType.CARDS -> R.string.games_rule_cards
        GameType.QUIZ -> R.string.games_rule_quiz
        GameType.PAIRS -> R.string.games_rule_pairs
        GameType.SPRINT -> R.string.games_rule_sprint
        GameType.CONTEXT -> R.string.games_rule_context
        GameType.ROOTS -> R.string.games_rule_roots
        GameType.LISTENING -> R.string.games_rule_listening
        GameType.PLURALS -> R.string.games_rule_plurals
        GameType.VERB_FORMS -> R.string.games_rule_verb_forms
    }

/** The time to look at the example before « C'est parti » appears. */
private const val BUTTON_DELAY_MS = 1_500L

/** The first time a game is opened (decision of 19/12/2026): a sentence and an animated example below, then the game. */
@Composable
internal fun GameRulesScreen(game: GameType, onStart: () -> Unit, onQuit: () -> Unit, modifier: Modifier = Modifier) {
    var button by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(BUTTON_DELAY_MS)
        button = true
    }
    GameFrame(game.title, null, onQuit, modifier) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically)
        ) {
            Text(
                stringResource(R.string.games_rules_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Text(stringResource(game.ruleRes), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            GameExample(game)
        }
        // Its place is kept: nothing moves when it arrives.
        Column(Modifier.fillMaxWidth().height(80.dp), verticalArrangement = Arrangement.Center) {
            AnimatedVisibility(button, enter = fadeIn()) {
                Button(onClick = onStart, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Text(stringResource(R.string.games_rules_start), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

/** The same rules, to see again from the game or from its tile. */
@Composable
internal fun GameRulesDialog(game: GameType, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(game.title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(stringResource(game.ruleRes), style = MaterialTheme.typography.bodyLarge)
                GameExample(game)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_ok)) } }
    )
}

/**
 * A small scene that plays in a loop: the question, then its answer. Decorative for TalkBack, which reads the sentence
 * above.
 */
@Composable
private fun GameExample(game: GameType, modifier: Modifier = Modifier) {
    var answered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(if (answered) 1_900 else 1_300)
            answered = !answered
        }
    }
    val book = stringResource(R.string.games_example_book)
    val heart = stringResource(R.string.games_example_heart)
    val day = stringResource(R.string.games_example_day)
    val say = stringResource(R.string.games_example_say)
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(16.dp).clearAndSetSemantics { },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when (game) {
            GameType.CARDS -> FlippingCard("كِتَاب", book, answered)

            GameType.PAIRS -> PairsExample(answered)

            GameType.SPRINT -> SprintExample(book, answered)

            GameType.QUIZ -> ChoicesExample(listOf(day, book, heart), answered) {
                ArabicText("كِتَاب", size = 34f, lineHeightFactor = 1.5f)
            }

            GameType.CONTEXT -> ChoicesExample(listOf(day, book, heart), answered) { VerseExample("كِتَاب") }

            GameType.ROOTS -> ChoicesExample(listOf("ق ل ب", "ك ت ب", "ق و ل"), answered) {
                ArabicText("كِتَاب", size = 34f, lineHeightFactor = 1.5f)
            }

            GameType.LISTENING -> ChoicesExample(listOf(day, book, heart), answered) { SoundExample(playing = !answered) }

            GameType.PLURALS -> ChoicesExample(listOf(day, heart, book), answered) {
                ArabicText("قُلُوب", size = 34f, lineHeightFactor = 1.5f)
            }

            GameType.VERB_FORMS -> ChoicesExample(listOf(book, say, day), answered) {
                ArabicText("يَقُولُ", size = 34f, lineHeightFactor = 1.5f)
            }
        }
    }
}

/** A tile that turns green once it is the right answer. */
@Composable
private fun ExampleTile(text: String, right: Boolean, modifier: Modifier = Modifier, arabic: Boolean = false) {
    val success = LocalAppColors.current.success
    val container by animateColorAsState(
        if (right) success.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        tween(300),
        label = "container"
    )
    val border by animateColorAsState(if (right) success else Color.Transparent, tween(300), label = "border")
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier.heightIn(min = 44.dp).clip(shape).background(container).border(2.dp, border, shape)
            .padding(horizontal = 14.dp, vertical = if (arabic) 0.dp else 10.dp),
        contentAlignment = Alignment.Center
    ) {
        if (arabic) {
            ArabicText(text, size = 22f, lineHeightFactor = 1.6f)
        } else {
            Text(text, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        }
    }
}

/** A question on top, three answers below: the one in the middle is right. */
@Composable
private fun ChoicesExample(choices: List<String>, answered: Boolean, prompt: @Composable () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        prompt()
        choices.forEachIndexed { i, choice -> ExampleTile(choice, right = answered && i == 1, Modifier.fillMaxWidth()) }
    }
}

@Composable
private fun FlippingCard(arabic: String, meaning: String, flipped: Boolean) {
    val rotation by animateFloatAsState(if (flipped) 180f else 0f, tween(450), label = "flip")
    Box(
        Modifier.size(width = 170.dp, height = 120.dp).graphicsLayer {
            rotationY = rotation
            cameraDistance = 14f * density
        }.clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        if (rotation <= 90f) {
            ArabicText(arabic, size = 40f, lineHeightFactor = 1.5f)
        } else {
            Text(meaning, Modifier.graphicsLayer { rotationY = 180f }, style = MaterialTheme.typography.headlineSmall)
        }
    }
}

@Composable
private fun PairsExample(answered: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val book = stringResource(R.string.games_example_book)
        val heart = stringResource(R.string.games_example_heart)
        listOf(Triple("كِتَاب", heart, 0), Triple("قَلْب", book, 1)).forEach { (arabic, meaning, row) ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // The book is on the first row on the left, and on the second row on the right.
                ExampleTile(arabic, right = answered && row == 0, Modifier.weight(1f), arabic = true)
                ExampleTile(meaning, right = answered && row == 1, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SprintExample(meaning: String, answered: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ArabicText("كِتَاب", size = 34f, lineHeightFactor = 1.5f)
        Text(meaning, style = MaterialTheme.typography.titleLarge)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Close, null, tint = MaterialTheme.colorScheme.error)
                Text(stringResource(R.string.games_sprint_false), Modifier.padding(start = 6.dp))
            }
            val success = LocalAppColors.current.success
            val container by animateColorAsState(
                if (answered) success.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                tween(300),
                label = "container"
            )
            Row(
                Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(14.dp)).background(container),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Check, null, tint = success)
                Text(
                    stringResource(if (answered) R.string.games_example_plus_one else R.string.games_sprint_true),
                    Modifier.padding(start = 6.dp),
                    fontWeight = if (answered) FontWeight.Bold else null
                )
            }
        }
    }
}

/** A verse drawn as a line, with one word highlighted. */
@Composable
private fun VerseExample(arabic: String) {
    val c = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.width(54.dp).height(8.dp).clip(RoundedCornerShape(4.dp)).background(c.outlineVariant))
        Box(Modifier.clip(RoundedCornerShape(10.dp)).background(c.primaryContainer).padding(horizontal = 8.dp)) {
            ArabicText(arabic, size = 26f, color = c.onPrimaryContainer, lineHeightFactor = 1.6f)
        }
        Box(Modifier.width(80.dp).height(8.dp).clip(RoundedCornerShape(4.dp)).background(c.outlineVariant))
    }
}

@Composable
private fun SoundExample(playing: Boolean) {
    val c = MaterialTheme.colorScheme
    val scale by animateFloatAsState(if (playing) 1.12f else 1f, tween(500), label = "sound")
    Box(
        Modifier.padding(6.dp).size(56.dp).graphicsLayer {
            scaleX = scale
            scaleY = scale
        }.clip(RoundedCornerShape(28.dp)).background(c.primaryContainer),
        contentAlignment = Alignment.Center
    ) { Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = c.onPrimaryContainer) }
}
