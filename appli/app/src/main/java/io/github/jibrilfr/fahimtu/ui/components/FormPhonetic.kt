package io.github.jibrilfr.fahimtu.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.ui.quran.VersePhonetics

/**
 * The pronunciation of an Arabic form as it is written (part of a word, plural, word of a verse…), computed by
 * rules (decision of 21/12/2026: the phonetics everywhere there is Arabic). [pause]: read as at the end of a sentence.
 */
@Composable
fun rememberFormPhonetic(form: String, pause: Boolean = false): String {
    val academic = LocalDisplayOptions.current.academicPhonetics
    return remember(form, academic, pause) { VersePhonetics.transcribe(form, academic, pause = pause) }
}

/** The stored pronunciation of a base word, in the chosen style. */
@Composable
fun basePhonetic(word: Word): String = if (LocalDisplayOptions.current.academicPhonetics) word.academicPhonetic else word.frenchPhonetic

/**
 * A small line of pronunciation under Arabic text, when the phonetics is shown. [onQuestion]: the text is still to be
 * guessed, so only with « Toujours ».
 */
@Composable
fun SmallPhonetic(
    text: String,
    modifier: Modifier = Modifier,
    onQuestion: Boolean = false,
    style: TextStyle = MaterialTheme.typography.labelMedium,
    color: Color = Color.Unspecified
) {
    val display = LocalDisplayOptions.current
    if (!display.phonetics || (onQuestion && !display.phoneticsOnQuestions)) return
    Text(
        text,
        modifier,
        style = style,
        color = if (color == Color.Unspecified) MaterialTheme.colorScheme.onSurfaceVariant else color,
        textAlign = TextAlign.Center,
        maxLines = 2
    )
}
