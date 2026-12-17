package io.github.jibrilfr.fahimtu.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.runtime.Composable
import io.github.jibrilfr.fahimtu.data.AppSettings
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.components.TileGroup

/** The "Coran et sons" page: everything about the Quran and the sounds. */
@Composable
internal fun QuranSettingsPage(settings: AppSettings, blinking: SettingItem?, onOpenDialog: (SettingsDialog) -> Unit) {
    val ctx = LocalAppContext.current
    TileGroup {
        HighlightableSetting(SettingItem.TRANSLATION, blinking) { highlighted ->
            TileRow(
                "Traduction",
                subtitle = settings.translation.label,
                icon = Icons.Rounded.AutoStories,
                highlighted = highlighted,
                onClick = { onOpenDialog(SettingsDialog.TRANSLATION) }
            )
        }
        HighlightableSetting(SettingItem.RECITER, blinking) { highlighted ->
            TileRow(
                "Récitateur",
                subtitle = settings.reciter.label,
                icon = Icons.Rounded.RecordVoiceOver,
                highlighted = highlighted,
                onClick = { onOpenDialog(SettingsDialog.RECITER) }
            )
        }
        TileRow(
            "Sons hors ligne",
            subtitle = "Alphabet, mots récités, récitation du Coran",
            icon = Icons.Rounded.CloudDownload,
            onClick = { ctx.nav.open(Screen.Downloads) }
        )
    }
}
