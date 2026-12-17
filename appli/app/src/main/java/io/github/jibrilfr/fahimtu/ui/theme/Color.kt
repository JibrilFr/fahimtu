package io.github.jibrilfr.fahimtu.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import io.github.jibrilfr.fahimtu.data.Category

// The bottom messages (Snackbar) use the "inverse" colors: they are defined for each palette, otherwise Material
// uses purple. In light mode, the tiles (surfaceContainer…) are almost white on a slightly deeper background, so that
// the "Pixel-style" groups show (the audit measured 1.05:1).

// --------------------------------------------------------------------- Gold palette
// A soft gold accent that recalls illuminated mushafs; an almost black bluish background in dark mode, parchment in
// light mode. Third color: copper / terracotta (decided on 16/12/2026, the old blue-green clashed).
internal val GoldDark = darkColorScheme(
    primary = Color(0xFFE2BE78), onPrimary = Color(0xFF3B2A05),
    primaryContainer = Color(0xFF574215), onPrimaryContainer = Color(0xFFFFDFA6),
    inversePrimary = Color(0xFF7D5A12),
    secondary = Color(0xFFD5C4A1), onSecondary = Color(0xFF392E16),
    secondaryContainer = Color(0xFF50452A), onSecondaryContainer = Color(0xFFF2E0BB),
    tertiary = Color(0xFFF0B48F), onTertiary = Color(0xFF4F2209),
    tertiaryContainer = Color(0xFF6C351A), onTertiaryContainer = Color(0xFFFFDBCB),
    background = Color(0xFF0F1117), onBackground = Color(0xFFE6E1D6),
    surface = Color(0xFF0F1117), onSurface = Color(0xFFE6E1D6),
    surfaceVariant = Color(0xFF2A2D36), onSurfaceVariant = Color(0xFFC9C3B5),
    surfaceTint = Color(0xFFE2BE78),
    inverseSurface = Color(0xFFE6E1D6), inverseOnSurface = Color(0xFF26241F),
    surfaceBright = Color(0xFF353841), surfaceDim = Color(0xFF0F1117),
    surfaceContainerLowest = Color(0xFF0A0C11), surfaceContainerLow = Color(0xFF15181F),
    surfaceContainer = Color(0xFF1A1D25), surfaceContainerHigh = Color(0xFF22252E),
    surfaceContainerHighest = Color(0xFF2B2E38),
    outline = Color(0xFF928D80), outlineVariant = Color(0xFF3E4049),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6),
    scrim = Color(0xFF000000)
)

internal val GoldLight = lightColorScheme(
    primary = Color(0xFF7D5A12), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF6DEAA), onPrimaryContainer = Color(0xFF281900),
    inversePrimary = Color(0xFFE2BE78),
    secondary = Color(0xFF6B5D3F), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF2E0BB), onSecondaryContainer = Color(0xFF241A04),
    tertiary = Color(0xFF9A4E2C), onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDBCB), onTertiaryContainer = Color(0xFF370E00),
    background = Color(0xFFEDE4D2), onBackground = Color(0xFF1E1B15),
    surface = Color(0xFFEDE4D2), onSurface = Color(0xFF1E1B15),
    surfaceVariant = Color(0xFFE2D8C4), onSurfaceVariant = Color(0xFF4C4639),
    surfaceTint = Color(0xFF7D5A12),
    inverseSurface = Color(0xFF34302A), inverseOnSurface = Color(0xFFF7F0E2),
    surfaceBright = Color(0xFFFFFCF6), surfaceDim = Color(0xFFDDD3BF),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFFFFCF6),
    surfaceContainer = Color(0xFFFAF6EE), surfaceContainerHigh = Color(0xFFF5F0E6),
    surfaceContainerHighest = Color(0xFFEFE9DD),
    outline = Color(0xFF7E7667), outlineVariant = Color(0xFFD0C6B3),
    error = Color(0xFFBA1A1A), onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF410002),
    scrim = Color(0xFF000000)
)

// --------------------------------------------------------------------- Emerald palette
// An emerald green accent; sand background in light mode, very dark green in dark mode. Third color: gold.
internal val EmeraldDark = darkColorScheme(
    primary = Color(0xFF7FD8B0), onPrimary = Color(0xFF003826),
    primaryContainer = Color(0xFF0E5139), onPrimaryContainer = Color(0xFF9BF5CB),
    inversePrimary = Color(0xFF1B6A4E),
    secondary = Color(0xFFB4CCBD), onSecondary = Color(0xFF1F352A),
    secondaryContainer = Color(0xFF354B3F), onSecondaryContainer = Color(0xFFD0E8D9),
    tertiary = Color(0xFFE6C17D), onTertiary = Color(0xFF412D00),
    tertiaryContainer = Color(0xFF5D4300), onTertiaryContainer = Color(0xFFFFDEA6),
    background = Color(0xFF0B1611), onBackground = Color(0xFFDDE5DE),
    surface = Color(0xFF0B1611), onSurface = Color(0xFFDDE5DE),
    surfaceVariant = Color(0xFF26322C), onSurfaceVariant = Color(0xFFBFC9C1),
    surfaceTint = Color(0xFF7FD8B0),
    inverseSurface = Color(0xFFDDE5DE), inverseOnSurface = Color(0xFF243029),
    surfaceBright = Color(0xFF2F3C35), surfaceDim = Color(0xFF0B1611),
    surfaceContainerLowest = Color(0xFF07100C), surfaceContainerLow = Color(0xFF111D17),
    surfaceContainer = Color(0xFF16231C), surfaceContainerHigh = Color(0xFF1D2B24),
    surfaceContainerHighest = Color(0xFF26352D),
    outline = Color(0xFF89938C), outlineVariant = Color(0xFF34413A),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6),
    scrim = Color(0xFF000000)
)

internal val EmeraldLight = lightColorScheme(
    primary = Color(0xFF1B6A4E), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFA6F2CD), onPrimaryContainer = Color(0xFF002115),
    inversePrimary = Color(0xFF7FD8B0),
    secondary = Color(0xFF4D6357), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD0E8D9), onSecondaryContainer = Color(0xFF0A1F15),
    tertiary = Color(0xFF7A5900), onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDEA6), onTertiaryContainer = Color(0xFF261900),
    background = Color(0xFFEAE5D4), onBackground = Color(0xFF1A1C19),
    surface = Color(0xFFEAE5D4), onSurface = Color(0xFF1A1C19),
    surfaceVariant = Color(0xFFDEDDCE), onSurfaceVariant = Color(0xFF424940),
    surfaceTint = Color(0xFF1B6A4E),
    inverseSurface = Color(0xFF2E322E), inverseOnSurface = Color(0xFFEFF1EB),
    surfaceBright = Color(0xFFFDFCF7), surfaceDim = Color(0xFFDAD6C6),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFFDFCF7),
    surfaceContainer = Color(0xFFF8F6EE), surfaceContainerHigh = Color(0xFFF3F1E7),
    surfaceContainerHighest = Color(0xFFEDEADF),
    outline = Color(0xFF727970), outlineVariant = Color(0xFFC6C9BE),
    error = Color(0xFFBA1A1A), onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF410002),
    scrim = Color(0xFF000000)
)

/**
 * The app's own colors, on top of the Material scheme: one color per word category.
 * Matched to each palette, and without red (red suggests a mistake): blue, teal or purple, plum, gold.
 *
 * [alertContainer] / [onAlertContainer] / [alert] / [onAlert]: the soft pastel red of what must not be missed (the new
 * version card, decision of 17/12/2026 in the evening): visible without looking like an error. The texts keep a
 * contrast of at least 4.5:1 (10:1 to 12:1 on the card, 6.5:1 to 8:1 on the button).
 */
@Immutable
data class AppColors(
    val noun: Color,
    val verb: Color,
    val particle: Color,
    val properNoun: Color,
    val success: Color,
    val isDark: Boolean,
    val alertContainer: Color,
    val onAlertContainer: Color,
    val alert: Color,
    val onAlert: Color
) {
    fun categoryColor(c: Category): Color = when (c) {
        Category.NOUN -> noun
        Category.VERB -> verb
        Category.PARTICLE -> particle
        Category.PROPER_NOUN -> properNoun
    }
}

// Gold: the accent is warm (gold, copper), the categories take the cold hues to stay distinct.
internal val GoldDarkCategories = AppColors(
    noun = Color(0xFF9CC3F0),
    verb = Color(0xFF7FD3C6),
    particle = Color(0xFFD2B0EE),
    properNoun = Color(0xFFE6C17D),
    success = Color(0xFF8BD9A5),
    isDark = true,
    alertContainer = Color(0xFF4A2621),
    onAlertContainer = Color(0xFFFFDAD3),
    alert = Color(0xFFFFB4A8),
    onAlert = Color(0xFF561E16)
)
internal val GoldLightCategories = AppColors(
    noun = Color(0xFF2B5F9E),
    verb = Color(0xFF1B6F66),
    particle = Color(0xFF6F4A9C),
    properNoun = Color(0xFF85600A),
    success = Color(0xFF24693D),
    isDark = false,
    alertContainer = Color(0xFFFADAD3),
    onAlertContainer = Color(0xFF45140D),
    alert = Color(0xFFA23B2E),
    onAlert = Color(0xFFFFFFFF)
)

// Emerald: the accent is green, so no teal for the verbs: blue, purple, plum, gold.
internal val EmeraldDarkCategories = AppColors(
    noun = Color(0xFF9CC3F0),
    verb = Color(0xFFC8B2F2),
    particle = Color(0xFFEAAEDC),
    properNoun = Color(0xFFE6C17D),
    success = Color(0xFF8BD9A5),
    isDark = true,
    alertContainer = Color(0xFF4A2428),
    onAlertContainer = Color(0xFFFFD9DB),
    alert = Color(0xFFFFB3B7),
    onAlert = Color(0xFF5A1A21)
)
internal val EmeraldLightCategories = AppColors(
    noun = Color(0xFF2B5E9E),
    verb = Color(0xFF6A4AA6),
    particle = Color(0xFF8A3D7C),
    properNoun = Color(0xFF7A5900),
    success = Color(0xFF24693D),
    isDark = false,
    alertContainer = Color(0xFFF8D9D7),
    onAlertContainer = Color(0xFF451418),
    alert = Color(0xFF9E3840),
    onAlert = Color(0xFFFFFFFF)
)
