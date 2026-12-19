package io.github.jibrilfr.fahimtu.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.audio.Downloads.Companion.formatSize
import io.github.jibrilfr.fahimtu.audio.PackGroup
import io.github.jibrilfr.fahimtu.audio.RecitationFiles
import io.github.jibrilfr.fahimtu.audio.Reciter
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.components.ChoiceSheet
import io.github.jibrilfr.fahimtu.ui.components.LocalBottomPadding
import io.github.jibrilfr.fahimtu.ui.components.TILE_SPACING
import io.github.jibrilfr.fahimtu.ui.components.TileGroup
import io.github.jibrilfr.fahimtu.ui.components.TileShape
import io.github.jibrilfr.fahimtu.ui.components.TitleBar
import io.github.jibrilfr.fahimtu.ui.pluralText
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** The displayed name of a row: clearer than its identifier (the identifiers are stored: never change them). */
@Composable
private fun groupName(group: PackGroup) = when (group.id) {
    "alphabet" -> stringResource(R.string.downloads_pack_alphabet)
    "mots" -> stringResource(R.string.downloads_pack_words)
    else -> group.packs.first().title
}

@Composable
private fun groupDescription(group: PackGroup) =
    if (group.id == "alphabet") stringResource(R.string.downloads_pack_alphabet_description) else group.packs.first().description

/** What the screen knows about the disk, read off the main thread. */
private class DiskUsage(
    val packs: Map<String, Long>,
    /** Complete surahs of the chosen reciter → the space they take. */
    val surahs: Map<Int, Long>,
    /** Surahs started then stopped (verses already received, kept to resume) → the space they take. */
    val startedSurahs: Map<Int, Long>,
    val usedSpace: Long,
    val freeSpace: Long
)

/**
 * Settings → Sons hors ligne (specification, §11): the sound packs and the offline recitation.
 * Each pack and each surah tells its state (« Sur ton téléphone · 26 Mo » or « À télécharger · 26 Mo »).
 */
@Composable
fun DownloadsScreen(modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    val resources = LocalResources.current
    val downloads = ctx.downloads
    val settings by ctx.settings.settings.collectAsStateWithLifecycle()
    val catalog by downloads.catalog.collectAsStateWithLifecycle()
    val states by downloads.states.collectAsStateWithLifecycle()
    val diskVersion by downloads.diskVersion.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { downloads.refreshCatalog() }
    var expanded by rememberSaveable { mutableStateOf(false) }
    var choosingReciter by remember { mutableStateOf(false) }
    var confirmingDeletion by remember { mutableStateOf(false) }
    val reciter = settings.reciter
    val surahs = ctx.database.surahs
    val surahVerseCounts = remember(surahs) { surahs.map { it.number to it.verseCount } }

    // Reading ~6,000 files takes time: off the main thread. Null as long as it is not read (no false « 0 / 114 »).
    val disk by produceState<DiskUsage?>(null, diskVersion, reciter, catalog) {
        value = withContext(Dispatchers.IO) {
            val recitation = downloads.recitationOnDevice(reciter, surahVerseCounts)
            DiskUsage(
                packs = catalog.filter { downloads.isInstalled(it.id) }
                    .associate { it.id to downloads.sizeOf(downloads.packDirectory(it.id)) },
                surahs = recitation.complete,
                startedSurahs = recitation.started,
                usedSpace = downloads.totalUsedSpace(),
                freeSpace = downloads.freeSpace()
            )
        }
    }
    val onDevice = disk?.surahs.orEmpty()
    val started = disk?.startedSurahs.orEmpty()

    // Arrived here from « pack manquant »: the pack to blink is read once, then forgotten right away.
    // Even if the user leaves before the end of the blinking, it will not blink again on the next visit.
    val packToHighlight = remember { ctx.highlightedPack }
    DisposableEffect(Unit) {
        ctx.highlightedPack = null
        onDispose { }
    }
    val estimatedSize = { surah: Int, verses: Int -> RecitationFiles.estimatedSize(reciter, surah, verses) }
    val remainingSize = surahVerseCounts.filter { it.first !in onDevice }.sumOf { (surah, verses) -> estimatedSize(surah, verses) }

    /**
     * Starts a download of [bytes]: first checks the free space, then the network.
     * Without an allowed network, it starts anyway, paused: it will begin as soon as the connection comes back (or the
     * Wi-Fi, or after « Télécharger quand même »). In airplane mode, mobile data is not offered: there is none.
     */
    fun startDownload(bytes: Long, keys: List<String>, action: () -> Unit) {
        val missing = downloads.missingSpace(bytes)
        if (missing > 0) {
            ctx.showMessage(resources.getString(R.string.downloads_no_space, formatSize(missing)))
            return
        }
        action()
        if (!downloads.isConnected()) {
            ctx.showMessage(resources.getString(R.string.downloads_offline_later))
        } else if (settings.wifiOnly && !downloads.isOnWifi()) {
            ctx.showMessage(
                resources.getString(R.string.downloads_no_wifi_later),
                resources.getString(R.string.downloads_download_anyway)
            ) {
                keys.forEach { downloads.allowMobileData(it) }
            }
        }
    }

    if (choosingReciter) {
        val reciters = Reciter.entries
        ChoiceSheet(
            stringResource(R.string.downloads_reciter),
            reciters.map { it.label to reciterDescription(it)?.let { id -> stringResource(id) } },
            reciters.indexOf(reciter),
            { choosingReciter = false }
        ) { i ->
            ctx.settings.update { it.copy(reciter = reciters[i]) }
        }
    }
    if (confirmingDeletion) {
        val n = onDevice.size
        AlertDialog(
            onDismissRequest = { confirmingDeletion = false },
            title = {
                Text(
                    when {
                        n == 0 -> stringResource(R.string.downloads_delete_started_recitation_title, reciter.label)
                        n >= 114 -> stringResource(R.string.downloads_delete_all_surahs_title, reciter.label)
                        else -> pluralText(R.plurals.downloads_delete_surahs_title, n, n, reciter.label)
                    }
                )
            },
            text = {
                // The started surahs go too: their space is counted.
                val freed = onDevice.values.sum() + started.values.sum()
                Text(stringResource(R.string.downloads_delete_recitation_text, formatSize(freed)))
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmingDeletion = false
                    downloads.deleteRecitation(reciter)
                }) {
                    Text(stringResource(R.string.downloads_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmingDeletion = false }) { Text(stringResource(R.string.common_cancel)) } }
        )
    }

    Column(modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.downloads_title), onBack = { ctx.nav.close() })
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = LocalBottomPadding.current + 16.dp),
            verticalArrangement = Arrangement.spacedBy(TILE_SPACING)
        ) {
            // 1. The packs first: small, useful everywhere.
            item {
                TileGroup(Modifier.padding(top = 12.dp), title = stringResource(R.string.downloads_app_sounds)) {
                    PackGroup.of(catalog).forEach { group ->
                        val state = group.state(states, downloads::isInstalled)
                        // Arrived here from « pack manquant »: the row of the right pack blinks a few times.
                        var blinking by remember { mutableStateOf(false) }
                        LaunchedEffect(Unit) {
                            if (group.packs.any { it.id == packToHighlight }) {
                                repeat(3) {
                                    blinking = true
                                    delay(450)
                                    blinking = false
                                    delay(300)
                                }
                            }
                        }
                        val onPhone = group.packs.mapNotNull { disk?.packs?.get(it.id) }
                        // Part of the group is enough: an alphabet without the letter names shows « mise à jour disponible ».
                        val installed = onPhone.isNotEmpty()
                        val toDownload = group.toDownload(downloads::installedVersion)
                        val updateAvailable = installed && toDownload.isNotEmpty()
                        TileRow(
                            groupName(group),
                            subtitle = groupDescription(group),
                            icon = if (group.id == "alphabet") Icons.Rounded.TextFields else Icons.Rounded.Headphones,
                            highlighted = blinking,
                            below = {
                                DownloadStatus(
                                    state = state,
                                    installed = installed,
                                    size = if (installed) onPhone.sum() else group.size,
                                    updateAvailable = updateAvailable,
                                    modifier = Modifier.padding(start = 68.dp, end = 16.dp, bottom = 12.dp)
                                )
                            }
                        ) {
                            DownloadActions(
                                name = groupName(group),
                                state = state,
                                installed = installed,
                                updateAvailable = updateAvailable,
                                onDownload = {
                                    startDownload(downloads.spaceNeeded(toDownload), toDownload.map { it.id }) {
                                        toDownload.forEach { downloads.downloadPack(it) }
                                    }
                                },
                                onDelete = { group.packs.forEach { downloads.deletePack(it.id) } },
                                onCancel = { group.packs.forEach { downloads.cancel(it.id) } },
                                onAllowMobileData = {
                                    group.packs.filter { states[it.id]?.active == true }.forEach { downloads.allowMobileData(it.id) }
                                }
                            )
                        }
                    }
                }
            }

            // 2. The recitation: all at once, or surah by surah.
            item {
                TileGroup(Modifier.padding(top = 12.dp), title = stringResource(R.string.downloads_recitation)) {
                    TileRow(
                        stringResource(R.string.downloads_reciter),
                        subtitle = reciter.label,
                        icon = Icons.Rounded.RecordVoiceOver,
                        onClick = { choosingReciter = true }
                    )
                    // The download keys are stored ("rec:…"): never change them.
                    val fullKey = downloads.fullRecitationKey(reciter)
                    val fullState = states[fullKey]
                    val inProgress = states.any { (k, v) -> k.startsWith("rec:${reciter.name}:") && v.active }
                    val n = onDevice.size
                    // The verses received before a stop (the cross) stay on the phone: this space is shown.
                    val startedSize = started.values.sum()
                    TileRow(
                        stringResource(R.string.downloads_full_recitation),
                        subtitle = when {
                            disk == null -> "…"

                            n >= 114 -> stringResource(R.string.downloads_on_device, formatSize(onDevice.values.sum()))

                            n == 0 && startedSize > 0 ->
                                stringResource(R.string.downloads_full_started, formatSize(startedSize), formatSize(remainingSize))

                            n == 0 -> stringResource(R.string.downloads_to_download_about, formatSize(remainingSize))

                            else -> stringResource(R.string.downloads_full_partial, n, formatSize(remainingSize))
                        },
                        icon = Icons.Rounded.LibraryMusic,
                        below = {
                            Column(Modifier.padding(start = 68.dp, end = 16.dp, bottom = 12.dp)) {
                                when {
                                    fullState?.active == true -> {
                                        // The overall progress: surahs and percentage of the verses.
                                        val percent = (fullState.progress * 100).roundToInt()
                                        val percentText = stringResource(R.string.common_percent, percent)
                                        LinearProgressIndicator(
                                            progress = { fullState.progress },
                                            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                                                .semantics { stateDescription = percentText },
                                            strokeCap = StrokeCap.Round
                                        )
                                        Text(
                                            when {
                                                fullState.waitingForWifi && fullState.offline ->
                                                    stringResource(R.string.downloads_full_paused_offline, fullState.done, fullState.total)

                                                fullState.waitingForWifi ->
                                                    stringResource(R.string.downloads_full_paused_wifi, fullState.done, fullState.total)

                                                else -> stringResource(
                                                    R.string.downloads_full_progress,
                                                    fullState.done,
                                                    fullState.total,
                                                    percent
                                                )
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    fullState?.error != null -> Text(
                                        fullState.error,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                Text(
                                    stringResource(R.string.downloads_recitation_online),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    ) {
                        Box(Modifier.width(96.dp), contentAlignment = Alignment.CenterEnd) {
                            Row {
                                if (inProgress) {
                                    // Mobile data only if it exists: not in airplane mode.
                                    if (fullState?.waitingForWifi == true && !fullState.offline) {
                                        IconButton(onClick = { downloads.allowMobileData(fullKey) }) {
                                            Icon(Icons.Rounded.SignalCellularAlt, stringResource(R.string.cd_downloads_mobile_data))
                                        }
                                    }
                                    // The cross only stops: the surahs and verses already received stay, to resume.
                                    IconButton(onClick = { downloads.stopRecitation(reciter) }) {
                                        Icon(Icons.Rounded.Close, stringResource(R.string.cd_downloads_stop))
                                    }
                                } else if (disk != null) {
                                    if (n < 114) {
                                        IconButton(onClick = {
                                            startDownload(remainingSize, listOf(fullKey)) {
                                                downloads.downloadRecitation(reciter, surahVerseCounts)
                                            }
                                        }) {
                                            Icon(
                                                if (fullState?.error != null) Icons.Rounded.Refresh else Icons.Rounded.CloudDownload,
                                                stringResource(
                                                    when {
                                                        fullState?.error != null -> R.string.cd_common_retry
                                                        n > 0 || startedSize > 0 -> R.string.cd_downloads_resume
                                                        else -> R.string.cd_downloads_download_all
                                                    }
                                                )
                                            )
                                        }
                                    }
                                    if (n > 0 || startedSize > 0) {
                                        IconButton(onClick = { confirmingDeletion = true }) {
                                            val label = if (n == 0) {
                                                R.string.cd_downloads_delete_started
                                            } else {
                                                R.string.cd_downloads_delete_all
                                            }
                                            Icon(Icons.Rounded.Delete, stringResource(label))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    // A download is still going on for another reciter: it is said, otherwise it would be invisible.
                    val otherReciters = states
                        .filter { (k, v) -> k.startsWith("rec:") && !k.startsWith("rec:${reciter.name}:") && v.active }.keys
                        .mapNotNull { k -> Reciter.entries.firstOrNull { k.startsWith("rec:${it.name}:") } }.distinct()
                    otherReciters.forEach { other ->
                        TileRow(
                            stringResource(R.string.downloads_other_in_progress),
                            subtitle = other.label,
                            icon = Icons.Rounded.CloudDownload
                        ) {
                            IconButton(onClick = { downloads.stopRecitation(other) }) {
                                Icon(Icons.Rounded.Close, stringResource(R.string.cd_downloads_stop_named, other.label))
                            }
                        }
                    }
                }
            }

            // 3. Surah by surah: the list folds, and keeps the style of the rounded groups.
            item {
                Text(
                    stringResource(R.string.downloads_surah_by_surah),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 20.dp, bottom = 8.dp, top = 20.dp)
                )
                val corner = 24.dp
                val toggleLabel = stringResource(if (expanded) R.string.cd_downloads_fold_list else R.string.cd_downloads_unfold_list)
                Row(
                    Modifier.fillMaxWidth()
                        .clip(
                            if (expanded) {
                                RoundedCornerShape(topStart = corner, topEnd = corner, bottomStart = 6.dp, bottomEnd = 6.dp)
                            } else {
                                RoundedCornerShape(corner)
                            }
                        )
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .clickable(onClickLabel = toggleLabel, role = Role.Button) {
                            expanded = !expanded
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(if (expanded) R.string.downloads_fold_list else R.string.downloads_show_all_surahs),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            when {
                                disk == null -> "…"

                                started.isEmpty() ->
                                    pluralText(R.plurals.downloads_surahs_downloaded, onDevice.size, onDevice.size)

                                else -> stringResource(
                                    R.string.downloads_surahs_downloaded_and_started,
                                    pluralText(R.plurals.downloads_surahs_downloaded, onDevice.size, onDevice.size),
                                    pluralText(R.plurals.downloads_surahs_started, started.size, started.size)
                                )
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null)
                }
            }
            if (expanded) {
                itemsIndexed(surahs, key = { _, s -> s.number }) { i, surah ->
                    val key = downloads.recitationKey(reciter, surah.number)
                    val state = states[key]
                    val installed = surah.number in onDevice
                    val startedSize = if (installed) null else started[surah.number]
                    val shape = if (i == surahs.lastIndex) {
                        RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
                    } else {
                        TileShape
                    }
                    Row(
                        Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(start = 20.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.downloads_surah_row, surah.number, surah.name),
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            DownloadStatus(
                                state = state,
                                installed = installed,
                                size = onDevice[surah.number] ?: estimatedSize(surah.number, surah.verseCount),
                                updateAvailable = false,
                                modifier = Modifier,
                                estimated = !installed,
                                startedSize = startedSize
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        DownloadActions(
                            name = surah.name,
                            state = state,
                            installed = installed,
                            updateAvailable = false,
                            startedSize = startedSize,
                            onDownload = {
                                startDownload(estimatedSize(surah.number, surah.verseCount), listOf(key)) {
                                    downloads.downloadSurah(reciter, surah.number, surah.verseCount)
                                }
                            },
                            onDelete = { downloads.deleteSurah(reciter, surah.number, surah.verseCount) },
                            onCancel = { downloads.cancel(key) },
                            onAllowMobileData = {
                                downloads.allowMobileData(key)
                                downloads.allowMobileData(downloads.fullRecitationKey(reciter))
                            }
                        )
                    }
                }
            }

            // 4. The options, last.
            item {
                TileGroup(Modifier.padding(top = 20.dp), title = stringResource(R.string.downloads_options)) {
                    TileRow(
                        stringResource(R.string.downloads_wifi_only),
                        subtitle = stringResource(R.string.downloads_wifi_only_summary),
                        icon = Icons.Rounded.Wifi,
                        checked = settings.wifiOnly,
                        onCheckedChange = { v ->
                            ctx.settings.update { it.copy(wifiOnly = v) }
                            downloads.wakeUp()
                        }
                    )
                    TileRow(
                        stringResource(R.string.downloads_used_space),
                        subtitle = disk?.let {
                            stringResource(R.string.downloads_used_space_summary, formatSize(it.usedSpace), formatSize(it.freeSpace))
                        } ?: "…",
                        icon = Icons.Rounded.SdStorage
                    )
                }
            }
        }
    }
}
