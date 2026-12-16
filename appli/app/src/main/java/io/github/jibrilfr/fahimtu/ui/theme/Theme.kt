package io.github.jibrilfr.fahimtu.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.donnees.Categorie
import io.github.jibrilfr.fahimtu.donnees.Mode
import io.github.jibrilfr.fahimtu.donnees.Palette

/** Police du texte arabe : Amiri Quran (licence OFL), faite pour le texte coranique vocalisé. */
val PoliceArabe = FontFamily(Font(R.font.amiri_quran))

// --------------------------------------------------------------------- palette Or
// Accent or doux qui évoque les mushafs enluminés ; fond presque noir bleuté en sombre, parchemin en clair.
private val OrSombre = darkColorScheme(
    primary = Color(0xFFE2BE78), onPrimary = Color(0xFF3B2A05),
    primaryContainer = Color(0xFF574215), onPrimaryContainer = Color(0xFFFFDFA6),
    secondary = Color(0xFFD5C4A1), onSecondary = Color(0xFF392E16),
    secondaryContainer = Color(0xFF50452A), onSecondaryContainer = Color(0xFFF2E0BB),
    tertiary = Color(0xFF9CCBE8), onTertiary = Color(0xFF00344A),
    tertiaryContainer = Color(0xFF1C4B62), onTertiaryContainer = Color(0xFFC6E7FF),
    background = Color(0xFF0F1117), onBackground = Color(0xFFE6E1D6),
    surface = Color(0xFF0F1117), onSurface = Color(0xFFE6E1D6),
    surfaceVariant = Color(0xFF2A2D36), onSurfaceVariant = Color(0xFFC9C3B5),
    surfaceContainerLowest = Color(0xFF0A0C11), surfaceContainerLow = Color(0xFF15181F),
    surfaceContainer = Color(0xFF1A1D25), surfaceContainerHigh = Color(0xFF22252E),
    surfaceContainerHighest = Color(0xFF2B2E38),
    outline = Color(0xFF928D80), outlineVariant = Color(0xFF3E4049),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
)

private val OrClair = lightColorScheme(
    primary = Color(0xFF7D5A12), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF6DEAA), onPrimaryContainer = Color(0xFF281900),
    secondary = Color(0xFF6B5D3F), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF2E0BB), onSecondaryContainer = Color(0xFF241A04),
    tertiary = Color(0xFF2E6681), onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC6E7FF), onTertiaryContainer = Color(0xFF001E2C),
    background = Color(0xFFF6F1E6), onBackground = Color(0xFF1E1B15),
    surface = Color(0xFFF6F1E6), onSurface = Color(0xFF1E1B15),
    surfaceVariant = Color(0xFFE9E1D0), onSurfaceVariant = Color(0xFF4C4639),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFFBF7EE),
    surfaceContainer = Color(0xFFF1EBDD), surfaceContainerHigh = Color(0xFFEBE4D5),
    surfaceContainerHighest = Color(0xFFE5DECE),
    outline = Color(0xFF7E7667), outlineVariant = Color(0xFFD0C6B3),
)

// --------------------------------------------------------------------- palette Émeraude
// Accent vert émeraude ; fond sable en clair, vert très sombre en sombre.
private val EmeraudeSombre = darkColorScheme(
    primary = Color(0xFF7FD8B0), onPrimary = Color(0xFF003826),
    primaryContainer = Color(0xFF0E5139), onPrimaryContainer = Color(0xFF9BF5CB),
    secondary = Color(0xFFB4CCBD), onSecondary = Color(0xFF1F352A),
    secondaryContainer = Color(0xFF354B3F), onSecondaryContainer = Color(0xFFD0E8D9),
    tertiary = Color(0xFFE6C17D), onTertiary = Color(0xFF412D00),
    tertiaryContainer = Color(0xFF5D4300), onTertiaryContainer = Color(0xFFFFDEA6),
    background = Color(0xFF0B1611), onBackground = Color(0xFFDDE5DE),
    surface = Color(0xFF0B1611), onSurface = Color(0xFFDDE5DE),
    surfaceVariant = Color(0xFF26322C), onSurfaceVariant = Color(0xFFBFC9C1),
    surfaceContainerLowest = Color(0xFF07100C), surfaceContainerLow = Color(0xFF111D17),
    surfaceContainer = Color(0xFF16231C), surfaceContainerHigh = Color(0xFF1D2B24),
    surfaceContainerHighest = Color(0xFF26352D),
    outline = Color(0xFF89938C), outlineVariant = Color(0xFF34413A),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
)

private val EmeraudeClair = lightColorScheme(
    primary = Color(0xFF1B6A4E), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFA6F2CD), onPrimaryContainer = Color(0xFF002115),
    secondary = Color(0xFF4D6357), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD0E8D9), onSecondaryContainer = Color(0xFF0A1F15),
    tertiary = Color(0xFF7A5900), onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDEA6), onTertiaryContainer = Color(0xFF261900),
    background = Color(0xFFF4EFE4), onBackground = Color(0xFF1A1C19),
    surface = Color(0xFFF4EFE4), onSurface = Color(0xFF1A1C19),
    surfaceVariant = Color(0xFFE3E2D6), onSurfaceVariant = Color(0xFF424940),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFF9F5EC),
    surfaceContainer = Color(0xFFEFEADE), surfaceContainerHigh = Color(0xFFE9E4D8),
    surfaceContainerHighest = Color(0xFFE3DED2),
    outline = Color(0xFF727970), outlineVariant = Color(0xFFC6C9BE),
)

/** Couleurs propres à l'appli, en plus du schéma Material : une couleur par nature de mot. */
@Immutable
data class CouleursFahimtu(
    val nom: Color,
    val verbe: Color,
    val outil: Color,
    val propre: Color,
    val succes: Color,
    val sombre: Boolean,
) {
    fun nature(c: Categorie): Color = when (c) {
        Categorie.NOM -> nom
        Categorie.VERBE -> verbe
        Categorie.OUTIL -> outil
        Categorie.PROPRE -> propre
    }
}

private val CouleursSombres = CouleursFahimtu(
    nom = Color(0xFF8FC1F0), verbe = Color(0xFFF2A28C), outil = Color(0xFFC4AEF0), propre = Color(0xFFE6C17D),
    succes = Color(0xFF8BD9A5), sombre = true,
)
private val CouleursClaires = CouleursFahimtu(
    nom = Color(0xFF2763A6), verbe = Color(0xFFB2462B), outil = Color(0xFF6A4FB0), propre = Color(0xFF8A6100),
    succes = Color(0xFF2E7D4A), sombre = false,
)

val LocalCouleurs = staticCompositionLocalOf { CouleursClaires }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FahimtuTheme(palette: Palette, mode: Mode, contenu: @Composable () -> Unit) {
    val sombre = when (mode) {
        Mode.AUTO -> isSystemInDarkTheme()
        Mode.CLAIR -> false
        Mode.SOMBRE -> true
    }
    val schema: ColorScheme = when {
        palette == Palette.TELEPHONE && Build.VERSION.SDK_INT >= 31 -> {
            val ctx = LocalContext.current
            if (sombre) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        }
        palette == Palette.EMERAUDE -> if (sombre) EmeraudeSombre else EmeraudeClair
        else -> if (sombre) OrSombre else OrClair
    }
    CompositionLocalProvider(LocalCouleurs provides if (sombre) CouleursSombres else CouleursClaires) {
        MaterialExpressiveTheme(colorScheme = schema, motionScheme = MotionScheme.expressive(), content = contenu)
    }
}
