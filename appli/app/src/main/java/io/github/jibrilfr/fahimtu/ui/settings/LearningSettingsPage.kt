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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.AppSettings
import io.github.jibrilfr.fahimtu.reminder.Reminder
import io.github.jibrilfr.fahimtu.ui.components.TileGroup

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
        val goals = listOf(80, 90, 95)
        val goalLabels = goals.map { stringResource(R.string.common_percent, it) }
        HighlightableSetting(SettingItem.GOAL, blinking) { highlighted ->
            TileRow(
                stringResource(R.string.settings_goal),
                subtitle = stringResource(R.string.settings_goal_summary, settings.goal),
                icon = Icons.Rounded.Flag,
                highlighted = highlighted,
                below = {
                    ChoiceRow(goalLabels, goals.indexOf(settings.goal)) { i ->
                        onUpdate { it.copy(goal = goals[i]) }
                    }
                }
            )
        }
        val paces = listOf(5, 10, 15)
        val paceLabels = paces.map { it.toString() } + stringResource(R.string.settings_pace_other)
        HighlightableSetting(SettingItem.PACE, blinking) { highlighted ->
            TileRow(
                stringResource(R.string.settings_pace),
                subtitle = pluralStringResource(R.plurals.settings_pace_summary, settings.pace, settings.pace),
                icon = Icons.Rounded.Speed,
                highlighted = highlighted,
                below = {
                    ChoiceRow(paceLabels, paces.indexOf(settings.pace).let { if (it < 0) 3 else it }) { i ->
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
            stringResource(R.string.settings_more_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 20.dp, top = 8.dp).semantics { heading() }
        )
        Text(
            stringResource(R.string.settings_more_text),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 8.dp)
        )
        TileGroup {
            HighlightableSetting(SettingItem.PLURALS, blinking) { highlighted ->
                TileRow(
                    stringResource(R.string.settings_plurals),
                    subtitle = stringResource(R.string.settings_plurals_example),
                    icon = Icons.Rounded.Layers,
                    highlighted = highlighted,
                    checked = settings.pluralsModule,
                    onCheckedChange = { v -> onUpdate { it.copy(pluralsModule = v) } }
                )
            }
            HighlightableSetting(SettingItem.VERB_FORMS, blinking) { highlighted ->
                TileRow(
                    stringResource(R.string.settings_verb_forms),
                    subtitle = stringResource(R.string.settings_verb_forms_example),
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
                stringResource(R.string.settings_alphabet_tab),
                subtitle = stringResource(R.string.settings_alphabet_tab_summary),
                icon = Icons.Rounded.TextFields,
                highlighted = highlighted,
                checked = settings.alphabetTab,
                onCheckedChange = { v -> onUpdate { it.copy(alphabetTab = v) } }
            )
        }
        val reminderModes = listOf(stringResource(R.string.settings_reminder_auto), stringResource(R.string.settings_reminder_fixed))
        HighlightableSetting(SettingItem.REMINDER, blinking) { highlighted ->
            TileRow(
                stringResource(R.string.settings_reminder),
                subtitle = stringResource(R.string.settings_reminder_summary),
                icon = Icons.Rounded.Notifications,
                highlighted = highlighted,
                checked = reminderShown,
                onCheckedChange = { v -> onToggleReminder(v) },
                below = if (!reminderShown) {
                    null
                } else {
                    {
                        // Automatic by default; "Heure fixe" opens the time picker right away.
                        ChoiceRow(reminderModes, if (settings.reminderFixedTime == null) 0 else 1) { i ->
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
                stringResource(R.string.settings_notifications_off),
                subtitle = stringResource(R.string.settings_notifications_off_summary),
                icon = Icons.Rounded.NotificationsOff,
                iconColor = MaterialTheme.colorScheme.error,
                below = {
                    TextButton(
                        onClick = { Reminder.openNotificationSettings(context) },
                        modifier = Modifier.padding(start = 56.dp, bottom = 6.dp)
                    ) { Text(stringResource(R.string.settings_open_phone_settings)) }
                }
            )
        }
        if (reminderShown) {
            if (settings.reminderFixedTime == null) {
                TileRow(
                    stringResource(R.string.settings_reminder_around, reminderTimeText),
                    subtitle = stringResource(R.string.settings_reminder_around_summary),
                    icon = Icons.Rounded.Schedule
                )
            } else {
                TileRow(
                    stringResource(R.string.settings_reminder_at, reminderTimeText),
                    subtitle = stringResource(R.string.settings_reminder_at_summary),
                    icon = Icons.Rounded.Schedule,
                    onClick = { onOpenDialog(SettingsDialog.REMINDER_TIME) }
                )
            }
        }
    }
}
