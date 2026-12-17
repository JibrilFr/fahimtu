package io.github.jibrilfr.fahimtu.ui.settings

import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import io.github.jibrilfr.fahimtu.audio.Reciter
import io.github.jibrilfr.fahimtu.data.AppSettings
import io.github.jibrilfr.fahimtu.data.Palette
import io.github.jibrilfr.fahimtu.data.Translation
import io.github.jibrilfr.fahimtu.reminder.Reminder
import io.github.jibrilfr.fahimtu.ui.components.ChoiceSheet
import io.github.jibrilfr.fahimtu.ui.countLabel
import kotlin.math.roundToInt

/** The dialogs and choice sheets the Settings pages can open. */
internal enum class SettingsDialog {
    TRANSLATION,
    PACE,
    RECITER,
    PALETTE,
    REMINDER_TIME
}

/** Shows [dialog], if any: each choice is saved with [onUpdate]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsDialogs(
    dialog: SettingsDialog?,
    settings: AppSettings,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    when (dialog) {
        null -> {}

        SettingsDialog.TRANSLATION -> ChoiceSheet(
            "Traduction du Coran",
            Translation.entries.map { it.label to translationDescription(it) },
            settings.translation.ordinal,
            onDismiss
        ) { i -> onUpdate { it.copy(translation = Translation.entries[i]) } }

        SettingsDialog.PACE -> {
            var value by remember { mutableFloatStateOf(settings.pace.toFloat()) }
            val n = value.roundToInt()
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Nouveaux mots par jour") },
                text = {
                    Column {
                        Text(countLabel(n, "mot"), style = MaterialTheme.typography.headlineSmall)
                        Slider(
                            value,
                            { value = it },
                            valueRange = 1f..40f,
                            steps = 38,
                            modifier = Modifier.semantics { stateDescription = countLabel(n, "mot") }
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        onUpdate { it.copy(pace = n) }
                        onDismiss()
                    }) { Text("OK") }
                },
                dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
            )
        }

        SettingsDialog.RECITER -> ChoiceSheet(
            "Récitateur",
            Reciter.entries.map { it.label to reciterDescription(it) },
            settings.reciter.ordinal,
            onDismiss
        ) { i -> onUpdate { it.copy(reciter = Reciter.entries[i]) } }

        SettingsDialog.PALETTE -> {
            val palettes = Palette.entries.filter { it != Palette.SYSTEM || Build.VERSION.SDK_INT >= 31 }
            ChoiceSheet(
                "Palette",
                palettes.map { it.label to null },
                palettes.indexOf(settings.palette),
                onDismiss,
                dots = palettes.map { p ->
                    when (p) {
                        Palette.GOLD -> Color(0xFFD9B26A)
                        Palette.EMERALD -> Color(0xFF1F8A62)
                        Palette.SYSTEM -> null
                    }
                }
            ) { i -> onUpdate { it.copy(palette = palettes[i]) } }
        }

        SettingsDialog.REMINDER_TIME -> {
            val time = remember { Reminder.timeOfDay(context) }
            val state = rememberTimePickerState(time / 60, time % 60, is24Hour = true)
            var keyboard by remember { mutableStateOf(false) }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Heure du rappel") },
                text = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (keyboard) TimeInput(state) else TimePicker(state)
                        TextButton(onClick = { keyboard = !keyboard }) {
                            Text(if (keyboard) "Choisir sur le cadran" else "Taper l’heure au clavier")
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        onUpdate { it.copy(reminderFixedTime = state.hour * 60 + state.minute) }
                        Reminder.schedule(context)
                        onDismiss()
                    }) { Text("OK") }
                },
                dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } }
            )
        }
    }
}

/** One line per translation, to choose without knowing the names. */
private fun translationDescription(t: Translation): String? = when (t) {
    Translation.HAMIDULLAH -> "La plus connue, en français classique"
    Translation.MAACH -> "Récente, en français simple"
    Translation.MONTADA -> "Récente, en français courant"
    Translation.MUKHTASAR -> "Explique le sens de chaque verset, plus long à lire"
}

/** One line per reciter, to choose without knowing the names. */
internal fun reciterDescription(r: Reciter): String? = when (r.name) {
    "ALAFASY" -> "Voix claire, rythme moyen"
    "HUSARY" -> "Lent et très articulé : idéal pour apprendre"
    "MINSHAWI" -> "Lent et posé"
    "ABDUL_BASIT" -> "Mélodieux, plus lent"
    else -> null
}
