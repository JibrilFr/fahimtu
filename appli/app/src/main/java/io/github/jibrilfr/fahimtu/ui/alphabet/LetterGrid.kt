package io.github.jibrilfr.fahimtu.ui.alphabet

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.dp
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import kotlinx.coroutines.delay

/** What the grid plays, chosen above it: null = the name of the letter (by default), otherwise the syllable with a, i or ou. */
private var gridVowel by mutableStateOf<Vowel?>(null)

/** The choice above the letter grid: « Nom », or one of the three vowels. */
@Composable
internal fun VowelChoice(academic: Boolean) {
    val choices = listOf<Vowel?>(null) + Vowel.entries
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
        choices.forEachIndexed { i, vowel ->
            SegmentedButton(gridVowel == vowel, { gridVowel = vowel }, SegmentedButtonDefaults.itemShape(i, choices.size)) {
                Text(vowel?.sound(academic) ?: stringResource(R.string.alphabet_grid_name))
            }
        }
    }
}

/** A cell of the letter grid: touching it plays the name of the letter, or its syllable with the chosen vowel. */
@Composable
internal fun LetterCell(letter: Letter, academic: Boolean) {
    val ctx = LocalAppContext.current
    var lit by remember { mutableStateOf(false) }
    LaunchedEffect(lit) {
        if (lit) {
            delay(900)
            lit = false
        }
    }
    val background by animateColorAsState(
        if (lit) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        label = "case"
    )
    val vowel = gridVowel
    val description = if (vowel == null) {
        stringResource(R.string.cd_alphabet_cell_name, letter.nameWithHint(academic))
    } else {
        stringResource(R.string.cd_alphabet_cell_syllable, letter.nameWithHint(academic), letter.transcription(vowel, academic))
    }
    val play = {
        lit = true
        if (vowel == null) ctx.playLetterName(letter) else ctx.playSyllable(letter, vowel)
    }
    Column(
        // Natural height (no more fixed ratio): in large print, the cell grows instead of cutting the names at the
        // bottom or making the letter and its name overlap. All the cells have the same content in height, so the
        // same size.
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(background)
            .clickable(onClick = play)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick {
                    play()
                    true
                }
            }
            .padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // The line of the letter already leaves a lot of room above; below, a small gap so that the vowel « i »
        // (under ج, ح, خ) does not touch the name.
        // In Name mode (and with a, at rest), the letter alone; otherwise the syllable with its vowel.
        ArabicText(
            if (vowel == null || (vowel == Vowel.A && !lit)) letter.arabic else letter.syllable(vowel),
            size = 30f,
            lineHeightFactor = 1.45f
        )
        Spacer(Modifier.height(8.dp))
        Text(
            letter.name(academic),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        // The strong letters written like another one (ح and ه: « hâ' »): a clarifying word. Its line is kept empty
        // for the other letters: all the letters of a row stay at the same height.
        Text(
            letter.shortHint(academic) ?: " ",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1
        )
    }
}
