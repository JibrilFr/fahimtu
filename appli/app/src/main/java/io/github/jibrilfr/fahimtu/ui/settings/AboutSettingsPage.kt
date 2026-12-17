package io.github.jibrilfr.fahimtu.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Info
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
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
            "Crédits et licences",
            subtitle = "Sources des textes et des sons, polices, code",
            icon = Icons.Rounded.Info,
            onClick = { ctx.nav.open(Screen.About) }
        )
        TileRow(
            "Signaler une erreur",
            subtitle = ctx.database.contact,
            icon = Icons.Rounded.Feedback,
            onClick = { reportError(context, ctx.database.contact, null) }
        )
    }
}
