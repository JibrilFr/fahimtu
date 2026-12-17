package io.github.jibrilfr.fahimtu.ui.settings

import android.os.Build
import androidx.annotation.StringRes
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.audio.Reciter
import io.github.jibrilfr.fahimtu.data.AppSettings
import io.github.jibrilfr.fahimtu.data.Palette
import io.github.jibrilfr.fahimtu.data.Translation
import io.github.jibrilfr.fahimtu.reminder.Reminder
import io.github.jibrilfr.fahimtu.ui.components.ChoiceSheet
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
            stringResource(R.string.settings_translation_sheet_title),
            Translation.entries.map { it.label to stringResource(translationDescription(it)) },
            settings.translation.ordinal,
            onDismiss
        ) { i -> onUpdate { it.copy(translation = Translation.entries[i]) } }

        SettingsDialog.PACE -> {
            var value by remember { mutableFloatStateOf(settings.pace.toFloat()) }
            val n = value.roundToInt()
            val words = pluralStringResource(R.plurals.settings_pace_dialog_words, n, n)
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(stringResource(R.string.settings_pace_dialog_title)) },
                text = {
                    Column {
                        Text(words, style = MaterialTheme.typography.headlineSmall)
                        Slider(
                            value,
                            { value = it },
                            valueRange = 1f..40f,
                            steps = 38,
                            modifier = Modifier.semantics { stateDescription = words }
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        onUpdate { it.copy(pace = n) }
                        onDismiss()
                    }) { Text(stringResource(R.string.common_ok)) }
                },
                dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } }
            )
        }

        SettingsDialog.RECITER -> ChoiceSheet(
            stringResource(R.string.settings_reciter),
            Reciter.entries.map { it.label to reciterDescription(it)?.let { id -> stringResource(id) } },
            settings.reciter.ordinal,
            onDismiss
        ) { i -> onUpdate { it.copy(reciter = Reciter.entries[i]) } }

        SettingsDialog.PALETTE -> {
            val palettes = Palette.entries.filter { it != Palette.SYSTEM || Build.VERSION.SDK_INT >= 31 }
            ChoiceSheet(
                stringResource(R.string.settings_palette),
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
                title = { Text(stringResource(R.string.settings_reminder_time_title)) },
                text = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (keyboard) TimeInput(state) else TimePicker(state)
                        TextButton(onClick = { keyboard = !keyboard }) {
                            Text(
                                stringResource(
                                    if (keyboard) R.string.settings_reminder_time_dial else R.string.settings_reminder_time_keyboard
                                )
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        onUpdate { it.copy(reminderFixedTime = state.hour * 60 + state.minute) }
                        Reminder.schedule(context)
                        onDismiss()
                    }) { Text(stringResource(R.string.common_ok)) }
                },
                dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } }
            )
        }
    }
}

/** One line per translation, to choose without knowing the names. */
@StringRes
private fun translationDescription(t: Translation): Int = when (t) {
    Translation.HAMIDULLAH -> R.string.settings_translation_hamidullah_detail
    Translation.MAACH -> R.string.settings_translation_maach_detail
    Translation.MONTADA -> R.string.settings_translation_montada_detail
    Translation.MUKHTASAR -> R.string.settings_translation_mukhtasar_detail
}

/** One line per reciter, to choose without knowing the names. */
@StringRes
internal fun reciterDescription(r: Reciter): Int? = when (r.name) {
    "ALAFASY" -> R.string.settings_reciter_alafasy_detail
    "HUSARY" -> R.string.settings_reciter_husary_detail
    "MINSHAWI" -> R.string.settings_reciter_minshawi_detail
    "ABDUL_BASIT" -> R.string.settings_reciter_abdul_basit_detail
    else -> null
}
