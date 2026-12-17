package io.github.jibrilfr.fahimtu.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.audio.DownloadState
import io.github.jibrilfr.fahimtu.audio.Downloads.Companion.formatSize
import kotlin.math.roundToInt

/**
 * The state of a pack or a surah, in one line: « Sur ton téléphone · 26 Mo », « À télécharger · 26 Mo »…
 * [startedSize]: the space of the verses already received for a surah stopped midway (« Commencé · 11 Mo sur ton téléphone »).
 * [updateAvailable]: « · mise à jour disponible » is added after the size of an installed pack.
 */
@Composable
internal fun DownloadStatus(
    state: DownloadState?,
    installed: Boolean,
    size: Long,
    updateAvailable: Boolean,
    modifier: Modifier = Modifier,
    estimated: Boolean = false,
    startedSize: Long? = null
) {
    val c = MaterialTheme.colorScheme
    val (text, color) = when {
        state?.error != null -> state.error to c.error

        state?.waitingForWifi == true && state.offline -> stringResource(R.string.downloads_paused_offline) to c.primary

        state?.waitingForWifi == true -> stringResource(R.string.downloads_paused_wifi) to c.primary

        state?.active == true -> stringResource(R.string.downloads_progress, (state.progress * 100).roundToInt()) to c.primary

        installed -> stringResource(
            if (updateAvailable) R.string.downloads_on_device_update else R.string.downloads_on_device,
            formatSize(size)
        ) to c.onSurfaceVariant

        startedSize != null -> stringResource(R.string.downloads_started, formatSize(startedSize)) to c.onSurfaceVariant

        else -> stringResource(
            if (estimated) R.string.downloads_to_download_about else R.string.downloads_to_download,
            formatSize(size)
        ) to c.onSurfaceVariant
    }
    val animatedColor by animateColorAsState(color, label = "status")
    Text(text, modifier, style = MaterialTheme.typography.bodyMedium, color = animatedColor)
}

/** The buttons of a row, always at the same place (fixed width): the row no longer jumps. */
@Composable
internal fun DownloadActions(
    name: String,
    state: DownloadState?,
    installed: Boolean,
    updateAvailable: Boolean,
    onDownload: () -> Unit,
    onDelete: () -> Unit,
    onCancel: () -> Unit,
    onAllowMobileData: () -> Unit,
    /** Space of the verses already received, if the download was stopped midway (null otherwise). */
    startedSize: Long? = null
) {
    // The trash can asks for confirmation: a pack or a surah can be downloaded again, but not without Internet.
    var confirming by remember { mutableStateOf(false) }
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = {
                Text(stringResource(if (installed) R.string.downloads_delete_title else R.string.downloads_delete_start_title, name))
            },
            text = {
                Text(
                    if (installed || startedSize == null) {
                        stringResource(R.string.downloads_delete_text)
                    } else {
                        stringResource(R.string.downloads_delete_start_text, formatSize(startedSize))
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirming = false
                    onDelete()
                }) {
                    Text(stringResource(R.string.downloads_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirming = false }) { Text(stringResource(R.string.common_cancel)) } }
        )
    }
    Box(Modifier.width(96.dp), contentAlignment = Alignment.CenterEnd) {
        when {
            state?.active == true -> Row(verticalAlignment = Alignment.CenterVertically) {
                if (state.waitingForWifi && state.offline) {
                    // Airplane mode: nothing to offer, the download will resume by itself with the network.
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.CloudOff, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else if (state.waitingForWifi) {
                    IconButton(onClick = onAllowMobileData) {
                        Icon(Icons.Rounded.SignalCellularAlt, stringResource(R.string.cd_downloads_mobile_data_named, name))
                    }
                } else {
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        val percent = (state.progress * 100).roundToInt()
                        val label = stringResource(R.string.cd_downloads_progress_named, name, percent)
                        val description = Modifier.semantics { contentDescription = label }
                        if (state.progress > 0f) {
                            CircularProgressIndicator(
                                progress = { state.progress },
                                modifier = description.size(24.dp),
                                strokeWidth = 3.dp
                            )
                        } else {
                            CircularProgressIndicator(description.size(24.dp), strokeWidth = 3.dp)
                        }
                    }
                }
                IconButton(onClick = onCancel) { Icon(Icons.Rounded.Close, stringResource(R.string.cd_downloads_stop_named, name)) }
            }

            // After an error or a stop: « Réessayer » always stays visible.
            state?.error != null -> IconButton(onClick = onDownload) {
                Icon(Icons.Rounded.Refresh, stringResource(R.string.cd_downloads_retry_named, name))
            }

            installed -> Row {
                if (updateAvailable) {
                    IconButton(onClick = onDownload) {
                        Icon(Icons.Rounded.SystemUpdate, stringResource(R.string.cd_downloads_update_named, name))
                    }
                }
                IconButton(onClick = { confirming = true }) {
                    Icon(Icons.Rounded.Delete, stringResource(R.string.cd_downloads_delete_named, name))
                }
            }

            // Stopped midway: resume where it was, or delete what is already there.
            startedSize != null -> Row {
                IconButton(onClick = onDownload) {
                    Icon(Icons.Rounded.CloudDownload, stringResource(R.string.cd_downloads_resume_named, name))
                }
                IconButton(onClick = { confirming = true }) {
                    Icon(Icons.Rounded.Delete, stringResource(R.string.cd_downloads_delete_start_named, name))
                }
            }

            else -> IconButton(onClick = onDownload) {
                Icon(Icons.Rounded.CloudDownload, stringResource(R.string.cd_downloads_download_named, name))
            }
        }
    }
}
