package io.github.jibrilfr.fahimtu.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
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
internal fun QuranSettingsPage(
    settings: AppSettings,
    blinking: SettingItem?,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onOpenDialog: (SettingsDialog) -> Unit
) {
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
        // Off by default (decision of 17/12/2026 in the evening): a sound plays when its button is touched. The
        // questions whose sound is the question itself (Écoute game, « Quelle syllabe entends-tu ? ») still play it.
        HighlightableSetting(SettingItem.AUTO_PLAY_SOUNDS, blinking) { highlighted ->
            TileRow(
                "Lire les sons automatiquement",
                subtitle = "Le mot se fait entendre dès qu’il s’affiche",
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                highlighted = highlighted,
                checked = settings.autoPlaySounds,
                onCheckedChange = { v -> onUpdate { it.copy(autoPlaySounds = v) } }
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
