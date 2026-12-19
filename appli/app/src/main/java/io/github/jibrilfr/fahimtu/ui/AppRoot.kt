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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.FahimtuApp
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.PhoneticStyle
import io.github.jibrilfr.fahimtu.data.PhoneticsMode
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
            phoneticsOnQuestions = settings.phoneticsMode == PhoneticsMode.ALWAYS,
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
        Text(
            stringResource(R.string.app_preparing_words),
            Modifier.padding(top = 16.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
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
        Text(
            stringResource(R.string.app_preparation_failed_title),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center
        )
        Text(
            stringResource(R.string.app_preparation_failed_text),
            Modifier.padding(top = 12.dp, bottom = 24.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Button(onClick = onRetry) { Text(stringResource(R.string.common_retry)) }
    }
}
