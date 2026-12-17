package io.github.jibrilfr.fahimtu.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Info
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.components.TileGroup
import io.github.jibrilfr.fahimtu.ui.words.reportError

/** The "À propos" page: the version and updates, credits and licenses, reporting an error. */
@Composable
internal fun AboutSettingsPage() {
    val ctx = LocalAppContext.current
    val context = LocalContext.current
    VersionGroup()
    TileGroup {
        TileRow(
            stringResource(R.string.settings_about_title),
            subtitle = stringResource(R.string.settings_about_summary),
            icon = Icons.Rounded.Info,
            onClick = { ctx.nav.open(Screen.About) }
        )
        TileRow(
            stringResource(R.string.settings_report_error),
            subtitle = ctx.database.contact,
            icon = Icons.Rounded.Feedback,
            onClick = { reportError(context, ctx.database.contact, null) }
        )
    }
}
