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
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import io.github.jibrilfr.fahimtu.AppLog
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.Palette
import io.github.jibrilfr.fahimtu.data.ThemeMode

/**
 * Font of the Arabic text: Kitab (OFL license), a naskh made for the vocalized Quranic text of Tanzil. Its vowels stay
 * attached to the letters, even on a short word alone. The file is enlarged by 10% (unitsPerEm 2048 → 1862) to keep
 * the letter size of the previous font, Amiri Quran.
 */
val ArabicFont = FontFamily(Font(R.font.kitab))

val LocalAppColors = staticCompositionLocalOf { GoldLightCategories }

/** Is the app dark? Following the setting, or the phone in automatic mode. */
@Composable
fun isDarkTheme(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.AUTO -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/**
 * Applies the app's mode to the window itself (Android 12 and above): the splash screen and the window background are
 * then dark from the next launch, without a white flash, even if the phone is in light mode.
 */
fun applyWindowNightMode(context: Context, mode: ThemeMode) {
    if (Build.VERSION.SDK_INT < 31) return
    val ui = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager ?: return
    val wanted = when (mode) {
        ThemeMode.AUTO -> UiModeManager.MODE_NIGHT_AUTO
        ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
        ThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
    }
    try {
        ui.setApplicationNightMode(wanted)
    } catch (e: RuntimeException) {
        // Some phones refuse: the window then follows the phone's mode, as before (only the splash screen differs).
        AppLog.warn("Window night mode not applied", e)
    }
}

/** The status bar icons (time, battery): light on a dark background, dark on a light background, following the app. */
fun ComponentActivity.applySystemBarStyle(dark: Boolean) {
    val transparent = android.graphics.Color.TRANSPARENT
    enableEdgeToEdge(
        statusBarStyle = if (dark) SystemBarStyle.dark(transparent) else SystemBarStyle.light(transparent, transparent),
        navigationBarStyle = if (dark) {
            SystemBarStyle.dark(NAVIGATION_SCRIM_DARK)
        } else {
            SystemBarStyle.light(NAVIGATION_SCRIM_LIGHT, NAVIGATION_SCRIM_DARK)
        }
    )
}

// Android's default scrims behind the navigation buttons (only with three-button navigation).
private const val NAVIGATION_SCRIM_LIGHT = 0xE6FFFFFF.toInt()
private const val NAVIGATION_SCRIM_DARK = 0x801B1B1B.toInt()

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FahimtuTheme(palette: Palette, mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = isDarkTheme(mode)
    val ctx = LocalContext.current
    val scheme: ColorScheme = when {
        palette == Palette.SYSTEM && Build.VERSION.SDK_INT >= 31 ->
            if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)

        palette == Palette.EMERALD -> if (dark) EmeraldDark else EmeraldLight

        else -> if (dark) GoldDark else GoldLight
    }
    val categories = when (palette) {
        Palette.EMERALD -> if (dark) EmeraldDarkCategories else EmeraldLightCategories
        else -> if (dark) GoldDarkCategories else GoldLightCategories
    }
    // The status bar follows the app's theme, not the phone's. It is also applied again after the configuration change
    // caused by applyWindowNightMode: otherwise, switching from dark to light in the settings left the time and the
    // battery white on a light background.
    val activity = LocalActivity.current as? ComponentActivity
    val uiMode = LocalConfiguration.current.uiMode
    DisposableEffect(activity, dark, uiMode) {
        activity?.applySystemBarStyle(dark)
        onDispose { }
    }
    LaunchedEffect(mode) { applyWindowNightMode(ctx, mode) }
    CompositionLocalProvider(LocalAppColors provides categories) {
        MaterialExpressiveTheme(colorScheme = scheme, motionScheme = MotionScheme.expressive(), content = content)
    }
}
