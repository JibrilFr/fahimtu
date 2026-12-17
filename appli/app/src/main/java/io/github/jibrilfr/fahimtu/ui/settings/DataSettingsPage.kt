package io.github.jibrilfr.fahimtu.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.runtime.Composable
import io.github.jibrilfr.fahimtu.ui.components.TileGroup

/** The "Mes données" page: export or import the progress (the file pickers are launched by [SettingsScreen]). */
@Composable
internal fun DataSettingsPage(onExport: () -> Unit, onImport: () -> Unit) {
    TileGroup {
        TileRow(
            "Exporter ma progression",
            subtitle = "Dans un fichier, pour la garder ou changer de téléphone",
            icon = Icons.Rounded.Upload,
            onClick = onExport
        )
        TileRow(
            "Importer une progression",
            subtitle = "Remplace la progression actuelle",
            icon = Icons.Rounded.Download,
            onClick = onImport
        )
    }
}
