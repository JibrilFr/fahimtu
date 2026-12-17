package io.github.jibrilfr.fahimtu.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.data.UpdateCheckResult
import io.github.jibrilfr.fahimtu.data.Versions
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.components.TileGroup
import io.github.jibrilfr.fahimtu.ui.components.UpdateActions
import kotlinx.coroutines.launch

/**
 * The installed version and the update check (decision of 17/12/2026): the switch of the daily
 * check and "Vérifier maintenant", with a clear answer. The test version never looks for updates
 * of the official app (no button, no download): it is updated by hand.
 */
@Composable
internal fun VersionGroup() {
    val ctx = LocalAppContext.current
    val settings by ctx.settings.settings.collectAsStateWithLifecycle()
    val updater = ctx.app.updater
    val scope = rememberCoroutineScope()
    var result by remember { mutableStateOf<UpdateCheckResult?>(null) }
    var checking by remember { mutableStateOf(false) }
    if (updater.isDevBuild) {
        TileGroup {
            TileRow(
                "Version ${Versions.clean(updater.installedVersion)}",
                subtitle = "Version de test : elle se met à jour à la main.",
                icon = Icons.Rounded.NewReleases
            )
        }
        return
    }
    TileGroup {
        TileRow(
            "Version ${Versions.clean(updater.installedVersion)}",
            subtitle = null,
            icon = Icons.Rounded.NewReleases,
            below = {
                TextButton(
                    enabled = !checking,
                    onClick = {
                        checking = true
                        scope.launch {
                            result = updater.check()
                            checking = false
                        }
                    },
                    modifier = Modifier.padding(start = 56.dp)
                ) { Text(if (checking) "Vérification…" else "Vérifier maintenant") }
                val answer = result
                if (!checking && answer != null) {
                    Column(Modifier.fillMaxWidth().padding(start = 68.dp, end = 16.dp, bottom = 10.dp)) {
                        Text(
                            when (answer) {
                                UpdateCheckResult.UpToDate -> "Tu as la dernière version."
                                is UpdateCheckResult.Available -> "Nouvelle version ${answer.newVersion.version} disponible."
                                UpdateCheckResult.Offline -> "Impossible de vérifier : pas de connexion."
                                UpdateCheckResult.Unavailable -> "Impossible de vérifier : GitHub ne répond pas. Réessaie plus tard."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (answer is UpdateCheckResult.Available) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        // Download, then install: the same button as the Home card.
                        if (answer is UpdateCheckResult.Available) {
                            UpdateActions(answer.newVersion, Modifier.offset(x = (-12).dp))
                        }
                    }
                } else {
                    Spacer(Modifier.size(4.dp))
                }
            }
        )
        TileRow(
            "Vérifier les mises à jour",
            subtitle = "Une fois par jour, l’appli demande à GitHub s’il existe une nouvelle version. Rien d’autre n’est envoyé.",
            icon = Icons.Rounded.Update,
            checked = settings.checkForUpdates,
            onCheckedChange = { v -> ctx.settings.update { it.copy(checkForUpdates = v) } }
        )
    }
}
