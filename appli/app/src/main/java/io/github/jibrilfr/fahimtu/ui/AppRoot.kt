package io.github.jibrilfr.fahimtu.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.FahimtuApp
import io.github.jibrilfr.fahimtu.data.PhoneticStyle
import io.github.jibrilfr.fahimtu.ui.components.DisplayOptions
import io.github.jibrilfr.fahimtu.ui.components.LocalDisplayOptions
import io.github.jibrilfr.fahimtu.ui.onboarding.OnboardingScreen
import io.github.jibrilfr.fahimtu.ui.theme.FahimtuTheme

/** The root of the interface: the theme, then the loading screen, the onboarding or the main shell. */
@Composable
fun AppRoot(app: FahimtuApp, modifier: Modifier = Modifier) {
    val settings by app.settings.settings.collectAsStateWithLifecycle()
    val database by app.database.collectAsStateWithLifecycle()
    val databaseError by app.databaseError.collectAsStateWithLifecycle()
    FahimtuTheme(settings.palette, settings.themeMode) {
        val display = DisplayOptions(
            arabicScale = settings.arabicSize,
            phonetics = settings.phonetics,
            academicPhonetics = settings.phoneticStyle == PhoneticStyle.ACADEMIC,
            blur = settings.blur
        )
        CompositionLocalProvider(LocalDisplayOptions provides display) {
            Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                val db = database
                when {
                    db == null && databaseError -> PreparationFailed { app.prepareDatabase() }
                    db == null -> Loading()
                    !settings.onboardingDone -> OnboardingScreen(app, db)
                    else -> MainShell(app, db)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Loading() {
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LoadingIndicator()
        Text("Préparation des mots…", Modifier.padding(top = 16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Preparing the words failed (most often: not enough space left on the phone). */
@Composable
private fun PreparationFailed(onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Les mots n’ont pas pu être préparés", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(
            "Il manque sans doute un peu de place sur ton téléphone. Libère quelques dizaines de Mo, puis réessaie.",
            Modifier.padding(top = 12.dp, bottom = 24.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Button(onClick = onRetry) { Text("Réessayer") }
    }
}
