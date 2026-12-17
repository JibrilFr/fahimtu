package io.github.jibrilfr.fahimtu.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.ui.components.TileGroup

/** The "Mes données" page: export or import the progress (the file pickers are launched by [SettingsScreen]). */
@Composable
internal fun DataSettingsPage(onExport: () -> Unit, onImport: () -> Unit) {
    TileGroup {
        TileRow(
            stringResource(R.string.settings_export),
            subtitle = stringResource(R.string.settings_export_summary),
            icon = Icons.Rounded.Upload,
            onClick = onExport
        )
        TileRow(
            stringResource(R.string.settings_import),
            subtitle = stringResource(R.string.settings_import_summary),
            icon = Icons.Rounded.Download,
            onClick = onImport
        )
    }
}
