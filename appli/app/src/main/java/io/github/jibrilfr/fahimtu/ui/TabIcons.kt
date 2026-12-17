package io.github.jibrilfr.fahimtu.ui

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The bottom bar icons, drawn as in the mockup (rounded strokes of 1.9):
 * a house, a game controller, a speech bubble with « ع » (a word), an open book with its binding (the Quran),
 * the letter « ب ».
 *
 * The Arabic letters are real paths, not text: they keep their place and size whatever the phone's font
 * (as text, the « ب » did not show and the « ع » slid out of the bubble).
 */
private fun icon(
    name: String,
    strokes: List<String>,
    fills: List<String> = emptyList(),
    strokeWidths: Map<Int, Float> = emptyMap()
): ImageVector {
    val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
    strokes.forEachIndexed { i, d ->
        b.addPath(
            PathParser().parsePathString(d).toNodes(),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = strokeWidths[i] ?: 1.9f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        )
    }
    fills.forEach { d -> b.addPath(PathParser().parsePathString(d).toNodes(), fill = SolidColor(Color.Black)) }
    return b.build()
}

private val House = icon("maison", listOf("M4 10.5 12 4l8 6.5V19a1.5 1.5 0 0 1-1.5 1.5H15v-6H9v6H5.5A1.5 1.5 0 0 1 4 19z"))

private val GameController = icon(
    "manette",
    listOf("M8 7h8a5.5 5.5 0 0 1 5.5 5.5a5.5 5.5 0 0 1-5.5 5.5H8a5.5 5.5 0 0 1-5.5-5.5A5.5 5.5 0 0 1 8 7z", "M7.5 10.5v4M5.5 12.5h4"),
    listOf("M14.5 11.3a1 1 0 1 0 2 0a1 1 0 1 0-2 0z", "M16.6 13.9a1 1 0 1 0 2 0a1 1 0 1 0-2 0z")
)

/**
 * A speech bubble with the letter « ع » inside: the head of the letter (a small arc open to the right), then its
 * long tail that goes back to the left and returns to the right. A slightly thinner stroke for the letter, so that
 * it breathes inside the bubble.
 */
private val AinBubble = icon(
    "bulle_ain",
    listOf(
        "M6 4h12a3 3 0 0 1 3 3v8a3 3 0 0 1-3 3h-6l-4.5 3.5V18H6a3 3 0 0 1-3-3V7a3 3 0 0 1 3-3z",
        "M14.5 8.0C13.8 6.9 11.7 6.9 11.2 8.1C10.8 9.2 11.8 10.0 13.9 10.0C11.4 10.1 9.5 11.4 9.5 13.2C9.5 15.1 11.6 15.9 15.0 15.4"
    ),
    strokeWidths = mapOf(1 to 1.7f)
)

private val Book = icon(
    "livre",
    listOf("M12 6.5C10 5 7 4.6 3.5 5v13c3.5-.4 6.5 0 8.5 1.5 2-1.5 5-1.9 8.5-1.5V5C17 4.6 14 5 12 6.5z", "M12 6.5v13")
)

/**
 * The letter « ب » alone: the small tooth on the right, the flat body running to the left and rising at its end,
 * and the dot below.
 */
private val LetterBa = icon(
    "lettre_ba",
    listOf("M19.8 6.2C20.4 9.3 19.3 12 16.5 12H6.8C4.7 12 3.6 10.5 3.9 8.1"),
    listOf("M10.6 16.4a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0-3.2 0z")
)

/** The vector image of each tab. */
fun Tab.icon(): ImageVector = when (this) {
    Tab.HOME -> House
    Tab.GAMES -> GameController
    Tab.WORDS -> AinBubble
    Tab.QURAN -> Book
    Tab.ALPHABET -> LetterBa
}

@Composable
fun TabIcon(tab: Tab, tint: Color, modifier: Modifier = Modifier, size: Dp = 24.dp) {
    Icon(tab.icon(), null, modifier.size(size), tint = tint)
}
