package io.github.jibrilfr.fahimtu.ui.theme

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.Category
import io.github.jibrilfr.fahimtu.data.Palette
import io.github.jibrilfr.fahimtu.data.ThemeMode

/**
 * Police du texte arabe : Kitab (licence OFL), un naskh fait pour le texte coranique vocalisé de Tanzil. Ses voyelles
 * restent collées aux lettres, même sur un petit mot seul. Le fichier est agrandi de 10 % (unitsPerEm 2048 → 1862)
 * pour garder la taille de lettre de l'ancienne police, Amiri Quran.
 */
val PoliceArabe = FontFamily(Font(R.font.kitab))

// Les messages du bas (Snackbar) utilisent les couleurs « inverses » : on les définit pour chaque palette,
// sinon Material met du violet. En clair, les tuiles (surfaceContainer…) sont presque blanches sur un fond
// un peu plus soutenu, pour que les groupes « façon Pixel » se voient (l'audit mesurait 1,05:1).

// --------------------------------------------------------------------- palette Or
// Accent or doux qui évoque les mushafs enluminés ; fond presque noir bleuté en sombre, parchemin en clair.
// Troisième couleur : cuivre / terre cuite (décidé le 16/12/2026, l'ancien bleu-vert jurait).
private val OrSombre = darkColorScheme(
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

private val OrClair = lightColorScheme(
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

// --------------------------------------------------------------------- palette Émeraude
// Accent vert émeraude ; fond sable en clair, vert très sombre en sombre. Troisième couleur : or.
private val EmeraudeSombre = darkColorScheme(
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

private val EmeraudeClair = lightColorScheme(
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
 * Couleurs propres à l'appli, en plus du schéma Material : une couleur par nature de mot.
 * Accordées à chaque palette, et sans rouge (le rouge fait penser à une erreur) : bleu, sarcelle ou violet, prune, or.
 */
@Immutable
data class CouleursFahimtu(val nom: Color, val verbe: Color, val outil: Color, val propre: Color, val succes: Color, val sombre: Boolean) {
    fun nature(c: Category): Color = when (c) {
        Category.NOUN -> nom
        Category.VERB -> verbe
        Category.PARTICLE -> outil
        Category.PROPER_NOUN -> propre
    }
}

// Or : l'accent est chaud (or, cuivre), les natures prennent les teintes froides pour rester distinctes.
private val NaturesOrSombre = CouleursFahimtu(
    nom = Color(0xFF9CC3F0),
    verbe = Color(0xFF7FD3C6),
    outil = Color(0xFFD2B0EE),
    propre = Color(0xFFE6C17D),
    succes = Color(0xFF8BD9A5),
    sombre = true
)
private val NaturesOrClair = CouleursFahimtu(
    nom = Color(0xFF2B5F9E),
    verbe = Color(0xFF1B6F66),
    outil = Color(0xFF6F4A9C),
    propre = Color(0xFF85600A),
    succes = Color(0xFF24693D),
    sombre = false
)

// Émeraude : l'accent est vert, donc pas de sarcelle pour les verbes : bleu, violet, prune, or.
private val NaturesEmeraudeSombre = CouleursFahimtu(
    nom = Color(0xFF9CC3F0),
    verbe = Color(0xFFC8B2F2),
    outil = Color(0xFFEAAEDC),
    propre = Color(0xFFE6C17D),
    succes = Color(0xFF8BD9A5),
    sombre = true
)
private val NaturesEmeraudeClair = CouleursFahimtu(
    nom = Color(0xFF2B5E9E),
    verbe = Color(0xFF6A4AA6),
    outil = Color(0xFF8A3D7C),
    propre = Color(0xFF7A5900),
    succes = Color(0xFF24693D),
    sombre = false
)

val LocalCouleurs = staticCompositionLocalOf { NaturesOrClair }

/** L'appli est-elle en sombre ? Selon le réglage, ou le téléphone en mode automatique. */
@Composable
fun estSombre(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.AUTO -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/**
 * Applique le mode de l'appli à la fenêtre elle-même (Android 12 et plus) : l'écran de démarrage et le fond de
 * la fenêtre sont alors sombres dès le lancement suivant, sans éclair blanc, même si le téléphone est en clair.
 */
fun appliquerModeFenetre(context: Context, mode: ThemeMode) {
    if (Build.VERSION.SDK_INT < 31) return
    val ui = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager ?: return
    val voulu = when (mode) {
        ThemeMode.AUTO -> UiModeManager.MODE_NIGHT_AUTO
        ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
        ThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
    }
    try {
        ui.setApplicationNightMode(voulu)
    } catch (_: Exception) {
        // Certains téléphones refusent : la fenêtre suit alors le mode du téléphone, comme avant.
    }
}

/** Les icônes de la barre d'état (heure, batterie) : claires sur fond sombre, foncées sur fond clair, selon l'appli. */
fun ComponentActivity.barresSysteme(sombre: Boolean) {
    val transparent = android.graphics.Color.TRANSPARENT
    enableEdgeToEdge(
        statusBarStyle = if (sombre) SystemBarStyle.dark(transparent) else SystemBarStyle.light(transparent, transparent),
        navigationBarStyle = if (sombre) {
            SystemBarStyle.dark(VOILE_NAVIGATION_SOMBRE)
        } else {
            SystemBarStyle.light(VOILE_NAVIGATION_CLAIR, VOILE_NAVIGATION_SOMBRE)
        }
    )
}

// Les voiles par défaut d'Android derrière les boutons de navigation (seulement en navigation à trois boutons).
private const val VOILE_NAVIGATION_CLAIR = 0xE6FFFFFF.toInt()
private const val VOILE_NAVIGATION_SOMBRE = 0x801B1B1B.toInt()

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FahimtuTheme(palette: Palette, mode: ThemeMode, contenu: @Composable () -> Unit) {
    val sombre = estSombre(mode)
    val ctx = LocalContext.current
    val schema: ColorScheme = when {
        palette == Palette.SYSTEM && Build.VERSION.SDK_INT >= 31 ->
            if (sombre) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)

        palette == Palette.EMERALD -> if (sombre) EmeraudeSombre else EmeraudeClair

        else -> if (sombre) OrSombre else OrClair
    }
    val natures = when (palette) {
        Palette.EMERALD -> if (sombre) NaturesEmeraudeSombre else NaturesEmeraudeClair
        else -> if (sombre) NaturesOrSombre else NaturesOrClair
    }
    // La barre d'état suit le thème de l'appli, pas celui du téléphone. On la réapplique aussi après le changement
    // de configuration que provoque appliquerModeFenetre : sinon, en passant de sombre à clair dans les réglages,
    // l'heure et la batterie restaient blanches sur fond clair.
    val activite = LocalActivity.current as? ComponentActivity
    val uiMode = LocalConfiguration.current.uiMode
    DisposableEffect(activite, sombre, uiMode) {
        activite?.barresSysteme(sombre)
        onDispose { }
    }
    LaunchedEffect(mode) { appliquerModeFenetre(ctx, mode) }
    CompositionLocalProvider(LocalCouleurs provides natures) {
        MaterialExpressiveTheme(colorScheme = schema, motionScheme = MotionScheme.expressive(), content = contenu)
    }
}
