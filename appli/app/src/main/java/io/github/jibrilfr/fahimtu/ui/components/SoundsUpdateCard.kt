package io.github.jibrilfr.fahimtu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.audio.Downloads
import io.github.jibrilfr.fahimtu.audio.PackGroup
import io.github.jibrilfr.fahimtu.ui.LocalAppContext

/**
 * Sounds of the phone have a corrected version (decision of 20/12/2026): a card on the Home screen, to download them now or
 * later. Only for packs already installed. The progress shows in the card, which goes away once they are up to date.
 */
@Composable
fun SoundsUpdateCard(modifier: Modifier = Modifier) {
    val downloads = LocalAppContext.current.downloads
    val catalog by downloads.catalog.collectAsStateWithLifecycle()
    val diskVersion by downloads.diskVersion.collectAsStateWithLifecycle()
    val postponed by downloads.correctionsPostponed.collectAsStateWithLifecycle()
    val states by downloads.states.collectAsStateWithLifecycle()
    val packs = remember(catalog, diskVersion) { Downloads.corrected(catalog, downloads::installedVersion) }
    if (packs.isEmpty()) return
    val state = PackGroup(packs).state(states) { false }
    if (postponed && state == null) return
    val c = MaterialTheme.colorScheme
    Row(
        modifier.fillMaxWidth().padding(bottom = 16.dp).clip(RoundedCornerShape(28.dp)).background(c.secondaryContainer)
            .padding(start = 18.dp, top = 16.dp, bottom = 12.dp, end = 16.dp)
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(c.primary), contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = c.onPrimary, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f).padding(top = 2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(R.string.sounds_update_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = c.onSecondaryContainer
            )
            Text(
                when {
                    state?.error != null -> state.error
                    state?.waitingForWifi == true && state.offline -> stringResource(R.string.downloads_paused_offline)
                    state?.waitingForWifi == true -> stringResource(R.string.downloads_paused_wifi)
                    state?.active == true -> stringResource(R.string.update_downloading, (state.progress * 100).toInt())
                    else -> stringResource(R.string.sounds_update_text, Downloads.formatSize(packs.sumOf { it.size }))
                },
                style = MaterialTheme.typography.bodyMedium,
                color = c.onSecondaryContainer
            )
            if (state?.active == true) {
                LinearProgressIndicator({ state.progress }, Modifier.fillMaxWidth().padding(vertical = 12.dp))
                if (state.waitingForWifi && !state.offline) {
                    TextButton(onClick = { packs.forEach { downloads.allowMobileData(it.id) } }) {
                        Text(stringResource(R.string.downloads_download_anyway))
                    }
                }
            } else {
                FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { packs.forEach { downloads.downloadPack(it) } }) {
                        Text(stringResource(if (state?.error != null) R.string.common_retry else R.string.sounds_update_now))
                    }
                    TextButton(onClick = { downloads.postponeCorrections() }) { Text(stringResource(R.string.common_later)) }
                }
            }
        }
    }
}
