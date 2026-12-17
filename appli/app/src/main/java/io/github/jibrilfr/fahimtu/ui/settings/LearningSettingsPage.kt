package io.github.jibrilfr.fahimtu.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.jibrilfr.fahimtu.data.AppSettings
import io.github.jibrilfr.fahimtu.reminder.Reminder
import io.github.jibrilfr.fahimtu.ui.components.TileGroup
import io.github.jibrilfr.fahimtu.ui.countLabel

/**
 * The "Mon apprentissage" page: what changes the learning (goal, pace, optional modules, Alphabet tab, reminder).
 * [reminderShown]: the reminder is on and notifications are allowed; [notificationsOff]: the user wants the reminder
 * but notifications are turned off.
 */
@Composable
internal fun LearningSettingsPage(
    settings: AppSettings,
    blinking: SettingItem?,
    reminderShown: Boolean,
    reminderTimeText: String,
    notificationsOff: Boolean,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onToggleReminder: (Boolean) -> Unit,
    onOpenDialog: (SettingsDialog) -> Unit
) {
    val context = LocalContext.current
    TileGroup {
        HighlightableSetting(SettingItem.GOAL, blinking) { highlighted ->
            TileRow(
                "Objectif",
                subtitle = "Comprendre ${settings.goal} % des mots du Coran",
                icon = Icons.Rounded.Flag,
                highlighted = highlighted,
                below = {
                    ChoiceRow(listOf("80 %", "90 %", "95 %"), listOf(80, 90, 95).indexOf(settings.goal)) { i ->
                        onUpdate { it.copy(goal = listOf(80, 90, 95)[i]) }
                    }
                }
            )
        }
        val paces = listOf(5, 10, 15)
        HighlightableSetting(SettingItem.PACE, blinking) { highlighted ->
            TileRow(
                "Rythme",
                subtitle = countLabel(settings.pace, "nouveau mot", "nouveaux mots") + " par jour",
                icon = Icons.Rounded.Speed,
                highlighted = highlighted,
                below = {
                    ChoiceRow(listOf("5", "10", "15", "Autre…"), paces.indexOf(settings.pace).let { if (it < 0) 3 else it }) { i ->
                        if (i < 3) onUpdate { it.copy(pace = paces[i]) } else onOpenDialog(SettingsDialog.PACE)
                    }
                }
            )
        }
    }
    // The two optional modules, set apart: this is not a lesson, they enrich the sessions,
    // the games and the word sheet.
    Column {
        Text(
            "Aller plus loin",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 20.dp, top = 8.dp).semantics { heading() }
        )
        Text(
            "Ces formes s’ajoutent à tes séances, aux jeux et à la fiche des mots.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 8.dp)
        )
        TileGroup {
            HighlightableSetting(SettingItem.PLURALS, blinking) { highlighted ->
                TileRow(
                    "Les pluriels",
                    subtitle = "cœur → cœurs",
                    icon = Icons.Rounded.Layers,
                    highlighted = highlighted,
                    checked = settings.pluralsModule,
                    onCheckedChange = { v -> onUpdate { it.copy(pluralsModule = v) } }
                )
            }
            HighlightableSetting(SettingItem.VERB_FORMS, blinking) { highlighted ->
                TileRow(
                    "Les formes des verbes",
                    subtitle = "il a dit → il dit",
                    icon = Icons.Rounded.Transform,
                    highlighted = highlighted,
                    checked = settings.formsModule,
                    onCheckedChange = { v -> onUpdate { it.copy(formsModule = v) } }
                )
            }
        }
    }
    TileGroup {
        // Decision of 16/12/2026: here rather than in "Avancé", so that a beginner finds it.
        HighlightableSetting(SettingItem.ALPHABET_TAB, blinking) { highlighted ->
            TileRow(
                "Onglet Alphabet",
                subtitle = "Pour apprendre à lire l’arabe, lettre par lettre",
                icon = Icons.Rounded.TextFields,
                highlighted = highlighted,
                checked = settings.alphabetTab,
                onCheckedChange = { v -> onUpdate { it.copy(alphabetTab = v) } }
            )
        }
        HighlightableSetting(SettingItem.REMINDER, blinking) { highlighted ->
            TileRow(
                "Rappel quotidien",
                subtitle = "Un par jour, jamais si ta séance est faite",
                icon = Icons.Rounded.Notifications,
                highlighted = highlighted,
                checked = reminderShown,
                onCheckedChange = { v -> onToggleReminder(v) },
                below = if (!reminderShown) {
                    null
                } else {
                    {
                        // Automatic by default; "Heure fixe" opens the time picker right away.
                        ChoiceRow(listOf("Auto", "Heure fixe"), if (settings.reminderFixedTime == null) 0 else 1) { i ->
                            if (i == 0) {
                                onUpdate { it.copy(reminderFixedTime = null) }
                                Reminder.schedule(context)
                            } else {
                                onOpenDialog(SettingsDialog.REMINDER_TIME)
                            }
                        }
                    }
                }
            )
        }
        if (notificationsOff) {
            // The button under the text, not beside it: the title fits on one line.
            TileRow(
                "Les notifications sont coupées",
                subtitle = "Sans elles, le rappel ne peut pas sonner. Autorise-les dans les réglages du téléphone.",
                icon = Icons.Rounded.NotificationsOff,
                iconColor = MaterialTheme.colorScheme.error,
                below = {
                    TextButton(
                        onClick = { Reminder.openNotificationSettings(context) },
                        modifier = Modifier.padding(start = 56.dp, bottom = 6.dp)
                    ) { Text("Ouvrir les réglages du téléphone") }
                }
            )
        }
        if (reminderShown) {
            if (settings.reminderFixedTime == null) {
                TileRow(
                    "Vers $reminderTimeText",
                    subtitle = "Calculée d’après l’heure de tes séances (18 h au début)",
                    icon = Icons.Rounded.Schedule
                )
            } else {
                TileRow(
                    "À $reminderTimeText",
                    subtitle = "Touche pour changer l’heure",
                    icon = Icons.Rounded.Schedule,
                    onClick = { onOpenDialog(SettingsDialog.REMINDER_TIME) }
                )
            }
        }
    }
}
