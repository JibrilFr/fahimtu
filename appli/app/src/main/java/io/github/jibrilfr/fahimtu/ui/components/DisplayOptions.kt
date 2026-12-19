package io.github.jibrilfr.fahimtu.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jibrilfr.fahimtu.ui.theme.ArabicFont

/** What every screen needs to show a word: size of the Arabic text, phonetics, blur effects. */
data class DisplayOptions(
    val arabicScale: Float = 1f,
    val phonetics: Boolean = true,
    /** Also on the side of the question, when the word is to be guessed (« Toujours »). */
    val phoneticsOnQuestions: Boolean = false,
    val academicPhonetics: Boolean = false,
    val blur: Boolean = true
)

val LocalDisplayOptions = compositionLocalOf { DisplayOptions() }

/**
 * The space to leave at the bottom of a list so that it does not end under the bottom bars (tab bar, playback bar,
 * the phone's navigation bar). Computed by the shell from the real height of the bars: use it instead of a fixed
 * margin (`contentPadding = PaddingValues(bottom = LocalBottomPadding.current)`).
 */
val LocalBottomPadding = compositionLocalOf { 128.dp }

/** Vocalized Arabic text, in the Kitab font, at the size chosen by the user. */
@Composable
fun ArabicText(
    text: String,
    modifier: Modifier = Modifier,
    size: Float = 32f,
    color: Color = Color.Unspecified,
    textAlign: TextAlign = TextAlign.Center,
    /** Line height, as a multiple of the size: 1.9 leaves room for the vowels; less for a single word in a box. */
    lineHeightFactor: Float = 1.9f
) {
    val scale = LocalDisplayOptions.current.arabicScale
    Text(
        text,
        modifier = modifier,
        color = color,
        textAlign = textAlign,
        style = TextStyle(
            fontFamily = ArabicFont,
            fontSize = (size * scale).sp,
            lineHeight = (size * scale * lineHeightFactor).sp,
            textDirection = TextDirection.Rtl
        )
    )
}
