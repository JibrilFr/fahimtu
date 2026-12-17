package io.github.jibrilfr.fahimtu.ui.components

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.data.AppUpdater
import io.github.jibrilfr.fahimtu.data.NewVersion
import io.github.jibrilfr.fahimtu.data.UpdateDownloadState
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Opens an address in the browser (nothing happens if no browser is installed). */
fun openLink(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    } catch (_: Exception) {}
}

/**
 * A new version is published on GitHub (decision of 17/12/2026): a small discreet card on the Home screen.
 * The button downloads then installs it (see [UpdateActions]); the cross hides it until the next version.
 */
@Composable
fun UpdateCard(checkEnabled: Boolean, modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    val available by ctx.app.updater.available.collectAsStateWithLifecycle()
    val version = available ?: return
    if (!checkEnabled) return
    val c = MaterialTheme.colorScheme
    Row(
        modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(20.dp))
            .background(c.surfaceContainerLow)
            .padding(start = 16.dp, top = 10.dp, bottom = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(Icons.Rounded.SystemUpdate, null, tint = c.primary, modifier = Modifier.padding(top = 2.dp).size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Nouvelle version ${version.version} disponible", style = MaterialTheme.typography.bodyMedium)
            // The button text lines up with the title.
            UpdateActions(version, Modifier.offset(x = (-12).dp))
        }
        IconButton(onClick = { ctx.app.updater.dismiss(version.version) }) {
            Icon(Icons.Rounded.Close, "Plus tard", tint = c.onSurfaceVariant)
        }
    }
}

/**
 * The update button, on the Home screen as in the Settings: « Télécharger », then « Téléchargement… 45 % », then
 * Android's installer opens. If the installation is cancelled, the button stays on « Installer » and opens the
 * installer again with the file already downloaded. On failure: « Réessayer », or the version's page on GitHub, to
 * open in the browser.
 */
@Composable
fun UpdateActions(version: NewVersion, modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    val context = LocalContext.current
    val updater = ctx.app.updater
    val scope = rememberCoroutineScope()
    val state by updater.downloadState.collectAsStateWithLifecycle()
    // The version to install once Android has given its permission (screen « Installer des applis inconnues »).
    var permissionNeeded by remember { mutableStateOf<String?>(null) }
    var pending by remember { mutableStateOf<String?>(null) }
    var installerMissing by remember { mutableStateOf(false) }

    fun install(v: String) {
        if (!updater.canInstall()) {
            permissionNeeded = v
            return
        }
        installerMissing = !updater.install(context, v)
    }

    // Back from Android's permission screen: if it was granted, the installation resumes right away.
    LifecycleResumeEffect(Unit) {
        val v = pending
        if (v != null) {
            pending = null
            if (updater.canInstall()) installerMissing = !updater.install(context, v)
        }
        onPauseOrDispose {}
    }

    val forThisVersion = state.takeIf { it.version == version.version }
    Column(modifier) {
        if (version.apk == null) {
            // No APK in the published version: only the GitHub page is left.
            TextButton(onClick = { openLink(context, version.page) }) { Text("Voir sur GitHub") }
            return@Column
        }
        when (forThisVersion) {
            is UpdateDownloadState.InProgress -> TextButton(onClick = {}, enabled = false) {
                Text("Téléchargement… ${(forThisVersion.progress * 100).toInt()} %")
            }

            is UpdateDownloadState.Ready -> TextButton(onClick = { install(version.version) }) { Text("Installer") }

            is UpdateDownloadState.Failed -> {
                Text(
                    "Le téléchargement n’a pas abouti. Vérifie ta connexion, ou télécharge-la depuis GitHub.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = 12.dp, top = 4.dp)
                )
                Row {
                    TextButton(onClick = { downloadThenInstall(version, updater, scope, ::install) }) { Text("Réessayer") }
                    TextButton(onClick = { openLink(context, version.page) }) { Text("Ouvrir sur GitHub") }
                }
            }

            else -> TextButton(onClick = { downloadThenInstall(version, updater, scope, ::install) }) { Text("Télécharger") }
        }
        if (installerMissing) {
            Text(
                "L’installeur n’a pas pu s’ouvrir. Télécharge la version depuis GitHub.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = 12.dp)
            )
            TextButton(onClick = { openLink(context, version.page) }) { Text("Ouvrir sur GitHub") }
        }
    }

    permissionNeeded?.let { v ->
        AlertDialog(
            onDismissRequest = { permissionNeeded = null },
            title = { Text("Autoriser l’installation") },
            text = {
                Text(
                    "Pour installer la mise à jour, Android doit autoriser Fahimtu à installer des applis : " +
                        "active « Autoriser cette source », puis reviens ici."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    permissionNeeded = null
                    pending = v
                    updater.openInstallPermission(context)
                }) { Text("Ouvrir les réglages") }
            },
            dismissButton = { TextButton(onClick = { permissionNeeded = null }) { Text("Annuler") } }
        )
    }
}

/** Starts the download; once the file is verified, opens the installer (if the screen is still there). */
private fun downloadThenInstall(version: NewVersion, updater: AppUpdater, scope: CoroutineScope, install: (String) -> Unit) {
    scope.launch {
        updater.download(version).join()
        val state = updater.downloadState.value
        if (state is UpdateDownloadState.Ready && state.version == version.version) install(version.version)
    }
}
