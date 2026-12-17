package io.github.jibrilfr.fahimtu.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.AppLog
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.AppUpdater
import io.github.jibrilfr.fahimtu.data.NewVersion
import io.github.jibrilfr.fahimtu.data.UpdateDownloadState
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Opens an address in the browser (nothing happens if no browser is installed). */
fun openLink(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    } catch (e: ActivityNotFoundException) {
        // No browser on the phone: very rare, nothing else can open the address.
        AppLog.warn("No browser to open $url", e)
    }
}

/**
 * A new version is published on GitHub: a card at the very top of the Home screen, in a soft pastel red matched to
 * the palette, so that it cannot be missed (decision of 17/12/2026 in the evening). Its button downloads then installs
 * the version (see [UpdateActions]); the cross hides it until the next version.
 */
@Composable
fun UpdateCard(checkEnabled: Boolean, modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    val available by ctx.app.updater.available.collectAsStateWithLifecycle()
    val version = available ?: return
    if (!checkEnabled) return
    val colors = LocalAppColors.current
    Row(
        modifier.fillMaxWidth().padding(bottom = 16.dp).clip(RoundedCornerShape(28.dp))
            .background(colors.alertContainer)
            .padding(start = 18.dp, top = 16.dp, bottom = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(colors.alert), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.SystemUpdate, null, tint = colors.onAlert, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f).padding(top = 2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(R.string.update_card_title, version.version),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.onAlertContainer
            )
            Text(
                stringResource(R.string.update_card_text),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onAlertContainer
            )
            UpdateActions(
                version,
                Modifier.padding(top = 10.dp),
                prominent = ProminentColors(colors.alert, colors.onAlert, colors.onAlertContainer)
            )
        }
        IconButton(onClick = { ctx.app.updater.dismiss(version.version) }) {
            Icon(Icons.Rounded.Close, stringResource(R.string.cd_update_later), tint = colors.onAlertContainer)
        }
    }
}

/** The colors of the filled update button ([container], [content]) and of the texts around it ([text]). */
@Immutable
class ProminentColors(val container: Color, val content: Color, val text: Color)

/**
 * The update button, on the Home screen as in the Settings: « Télécharger », then « Téléchargement… 45 % », then
 * Android's installer opens. If the installation is cancelled, the button stays on « Installer » and opens the
 * installer again with the file already downloaded. On failure: « Réessayer », or the version's page on GitHub, to
 * open in the browser. [prominent]: the main action is a filled button in these colors (Home card), otherwise a text
 * button (Settings).
 */
@Composable
fun UpdateActions(version: NewVersion, modifier: Modifier = Modifier, prominent: ProminentColors? = null) {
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
            TextButton(onClick = { openLink(context, version.page) }) { Text(stringResource(R.string.update_see_on_github)) }
            return@Column
        }
        val errorColor = prominent?.text ?: MaterialTheme.colorScheme.error
        when (forThisVersion) {
            is UpdateDownloadState.InProgress -> MainAction(
                stringResource(R.string.update_downloading, (forThisVersion.progress * 100).toInt()),
                prominent,
                enabled = false
            ) {}

            is UpdateDownloadState.Ready -> MainAction(stringResource(R.string.update_install), prominent) { install(version.version) }

            is UpdateDownloadState.Failed -> {
                Text(
                    stringResource(R.string.update_download_failed),
                    style = MaterialTheme.typography.bodySmall,
                    color = errorColor,
                    modifier = Modifier.padding(start = if (prominent == null) 12.dp else 0.dp, top = 4.dp, bottom = 4.dp)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MainAction(stringResource(R.string.common_retry), prominent) { downloadThenInstall(version, updater, scope, ::install) }
                    TextButton(onClick = { openLink(context, version.page) }) {
                        Text(stringResource(R.string.update_open_on_github), color = prominent?.text ?: Color.Unspecified)
                    }
                }
            }

            else -> MainAction(stringResource(R.string.common_download), prominent) {
                downloadThenInstall(version, updater, scope, ::install)
            }
        }
        if (installerMissing) {
            Text(
                stringResource(R.string.update_installer_missing),
                style = MaterialTheme.typography.bodySmall,
                color = errorColor,
                modifier = Modifier.padding(start = if (prominent == null) 12.dp else 0.dp, top = 4.dp)
            )
            TextButton(onClick = { openLink(context, version.page) }) {
                Text(stringResource(R.string.update_open_on_github), color = prominent?.text ?: Color.Unspecified)
            }
        }
    }

    permissionNeeded?.let { v ->
        AlertDialog(
            onDismissRequest = { permissionNeeded = null },
            title = { Text(stringResource(R.string.update_permission_title)) },
            text = {
                Text(stringResource(R.string.update_permission_text))
            },
            confirmButton = {
                TextButton(onClick = {
                    permissionNeeded = null
                    pending = v
                    // Android screen missing (some phones): same message as a missing installer, with the GitHub page.
                    if (!updater.openInstallPermission(context)) {
                        pending = null
                        installerMissing = true
                    }
                }) { Text(stringResource(R.string.update_open_settings)) }
            },
            dismissButton = { TextButton(onClick = { permissionNeeded = null }) { Text(stringResource(R.string.common_cancel)) } }
        )
    }
}

/** The main update action: a filled button with [prominent] colors, otherwise a text button. */
@Composable
private fun MainAction(text: String, prominent: ProminentColors?, enabled: Boolean = true, onClick: () -> Unit) {
    if (prominent == null) {
        TextButton(onClick = onClick, enabled = enabled) { Text(text) }
        return
    }
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = prominent.container,
            contentColor = prominent.content,
            // While downloading, the button stays readable (it shows the percentage).
            disabledContainerColor = prominent.container.copy(alpha = 0.75f),
            disabledContentColor = prominent.content
        )
    ) { Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold) }
}

/** Starts the download; once the file is verified, opens the installer (if the screen is still there). */
private fun downloadThenInstall(version: NewVersion, updater: AppUpdater, scope: CoroutineScope, install: (String) -> Unit) {
    scope.launch {
        updater.download(version).join()
        val state = updater.downloadState.value
        if (state is UpdateDownloadState.Ready && state.version == version.version) install(version.version)
    }
}
