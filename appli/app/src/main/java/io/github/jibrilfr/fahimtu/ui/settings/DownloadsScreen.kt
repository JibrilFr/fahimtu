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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.audio.Downloads.Companion.formatSize
import io.github.jibrilfr.fahimtu.audio.Pack
import io.github.jibrilfr.fahimtu.audio.RecitationFiles
import io.github.jibrilfr.fahimtu.audio.Reciter
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.components.ChoiceSheet
import io.github.jibrilfr.fahimtu.ui.components.LocalBottomPadding
import io.github.jibrilfr.fahimtu.ui.components.TILE_SPACING
import io.github.jibrilfr.fahimtu.ui.components.TileGroup
import io.github.jibrilfr.fahimtu.ui.components.TileShape
import io.github.jibrilfr.fahimtu.ui.components.TitleBar
import io.github.jibrilfr.fahimtu.ui.countLabel
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** The displayed name of a pack: clearer than its identifier (the identifiers are stored: never change them). */
private fun packName(pack: Pack) = when (pack.id) {
    "alphabet" -> "Sons de l’alphabet"
    "noms" -> "Noms des lettres"
    "mots" -> "Prononciation des mots"
    else -> pack.title
}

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
    fun startDownload(bytes: Long, key: String, action: () -> Unit) {
        val missing = downloads.missingSpace(bytes)
        if (missing > 0) {
            ctx.showMessage("Pas assez de place sur ton téléphone : libère encore ${formatSize(missing)}, puis réessaie.")
            return
        }
        action()
        if (!downloads.isConnected()) {
            ctx.showMessage("Pas de connexion : le téléchargement commencera dès que le réseau reviendra.")
        } else if (settings.wifiOnly && !downloads.isOnWifi()) {
            ctx.showMessage("Pas de Wi-Fi : le téléchargement commencera dès que tu seras en Wi-Fi.", "Télécharger quand même") {
                downloads.allowMobileData(key)
            }
        }
    }

    if (choosingReciter) {
        val reciters = Reciter.entries
        ChoiceSheet(
            "Récitateur",
            reciters.map { it.label to reciterDescription(it) },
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
                    if (n == 0) {
                        "Supprimer la récitation commencée de ${reciter.label} ?"
                    } else {
                        "Supprimer ${if (n >= 114) "les 114 sourates" else countLabel(n, "sourate")} de ${reciter.label} ?"
                    }
                )
            },
            text = {
                // The started surahs go too: their space is counted.
                val freed = onDevice.values.sum() + started.values.sum()
                Text("Cela libère ${formatSize(freed)}. Sans téléchargement, la récitation passera par Internet.")
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmingDeletion = false
                    downloads.deleteRecitation(reciter)
                }) {
                    Text("Supprimer", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmingDeletion = false }) { Text("Annuler") } }
        )
    }

    Column(modifier.fillMaxSize()) {
        TitleBar("Sons hors ligne", onBack = { ctx.nav.close() })
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = LocalBottomPadding.current + 16.dp),
            verticalArrangement = Arrangement.spacedBy(TILE_SPACING)
        ) {
            // 1. The packs first: small, useful everywhere.
            item {
                TileGroup(Modifier.padding(top = 12.dp), title = "Sons de l’appli") {
                    catalog.forEach { pack ->
                        val state = states[pack.id]
                        // Arrived here from « pack manquant »: the row of the right pack blinks a few times.
                        var blinking by remember { mutableStateOf(false) }
                        LaunchedEffect(Unit) {
                            if (packToHighlight == pack.id) {
                                repeat(3) {
                                    blinking = true
                                    delay(450)
                                    blinking = false
                                    delay(300)
                                }
                            }
                        }
                        val installedVersion = if (disk?.packs?.containsKey(pack.id) == true) downloads.installedVersion(pack.id) else null
                        val updateAvailable = installedVersion != null && installedVersion < pack.version
                        val size = disk?.packs?.get(pack.id) ?: pack.size
                        TileRow(
                            packName(pack),
                            subtitle = pack.description,
                            icon = if (pack.id == "alphabet" || pack.id == "noms") Icons.Rounded.TextFields else Icons.Rounded.Headphones,
                            highlighted = blinking,
                            below = {
                                DownloadStatus(
                                    state = state,
                                    installed = installedVersion != null,
                                    size = size,
                                    suffix = if (updateAvailable) " · mise à jour disponible" else "",
                                    modifier = Modifier.padding(start = 68.dp, end = 16.dp, bottom = 12.dp)
                                )
                            }
                        ) {
                            DownloadActions(
                                name = packName(pack),
                                state = state,
                                installed = installedVersion != null,
                                updateAvailable = updateAvailable,
                                onDownload = { startDownload(downloads.packSpaceNeeded(pack), pack.id) { downloads.downloadPack(pack) } },
                                onDelete = { downloads.deletePack(pack.id) },
                                onCancel = { downloads.cancel(pack.id) },
                                onAllowMobileData = { downloads.allowMobileData(pack.id) }
                            )
                        }
                    }
                }
            }

            // 2. The recitation: all at once, or surah by surah.
            item {
                TileGroup(Modifier.padding(top = 12.dp), title = "Récitation du Coran") {
                    TileRow(
                        "Récitateur",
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
                        "Toute la récitation",
                        subtitle = when {
                            disk == null -> "…"

                            n >= 114 -> "Sur ton téléphone · ${formatSize(onDevice.values.sum())}"

                            n == 0 && startedSize > 0 ->
                                "Commencé · ${formatSize(startedSize)} sur ton téléphone · encore environ ${formatSize(remainingSize)}"

                            n == 0 -> "À télécharger · environ ${formatSize(remainingSize)}"

                            else -> "$n / 114 sourates sur ton téléphone · encore environ ${formatSize(remainingSize)}"
                        },
                        icon = Icons.Rounded.LibraryMusic,
                        below = {
                            Column(Modifier.padding(start = 68.dp, end = 16.dp, bottom = 12.dp)) {
                                when {
                                    fullState?.active == true -> {
                                        // The overall progress: surahs and percentage of the verses.
                                        val percent = (fullState.progress * 100).roundToInt()
                                        LinearProgressIndicator(
                                            progress = { fullState.progress },
                                            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                                                .semantics { stateDescription = "$percent %" },
                                            strokeCap = StrokeCap.Round
                                        )
                                        Text(
                                            when {
                                                fullState.waitingForWifi && fullState.offline ->
                                                    "En pause : pas de connexion · ${fullState.done} / ${fullState.total}"

                                                fullState.waitingForWifi ->
                                                    "En pause : en attente du Wi-Fi · ${fullState.done} / ${fullState.total}"

                                                else -> "${fullState.done} / ${fullState.total} sourates · $percent %"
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
                                    "Sans téléchargement, la récitation passe par Internet.",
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
                                            Icon(Icons.Rounded.SignalCellularAlt, "Télécharger avec les données mobiles")
                                        }
                                    }
                                    // The cross only stops: the surahs and verses already received stay, to resume.
                                    IconButton(onClick = { downloads.stopRecitation(reciter) }) {
                                        Icon(Icons.Rounded.Close, "Arrêter le téléchargement")
                                    }
                                } else if (disk != null) {
                                    if (n < 114) {
                                        IconButton(onClick = {
                                            startDownload(remainingSize, fullKey) {
                                                downloads.downloadRecitation(reciter, surahVerseCounts)
                                            }
                                        }) {
                                            Icon(
                                                if (fullState?.error != null) Icons.Rounded.Refresh else Icons.Rounded.CloudDownload,
                                                when {
                                                    fullState?.error != null -> "Réessayer"
                                                    n > 0 || startedSize > 0 -> "Reprendre le téléchargement"
                                                    else -> "Tout télécharger"
                                                }
                                            )
                                        }
                                    }
                                    if (n > 0 || startedSize > 0) {
                                        IconButton(onClick = { confirmingDeletion = true }) {
                                            Icon(
                                                Icons.Rounded.Delete,
                                                if (n == 0) "Supprimer la récitation commencée" else "Tout supprimer"
                                            )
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
                        TileRow("Téléchargement en cours", subtitle = other.label, icon = Icons.Rounded.CloudDownload) {
                            IconButton(onClick = { downloads.stopRecitation(other) }) {
                                Icon(Icons.Rounded.Close, "Arrêter le téléchargement de ${other.label}")
                            }
                        }
                    }
                }
            }

            // 3. Surah by surah: the list folds, and keeps the style of the rounded groups.
            item {
                Text(
                    "Sourate par sourate",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 20.dp, bottom = 8.dp, top = 20.dp)
                )
                val corner = 24.dp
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
                        .clickable(onClickLabel = if (expanded) "Replier la liste" else "Afficher la liste", role = Role.Button) {
                            expanded = !expanded
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(if (expanded) "Replier la liste" else "Afficher les 114 sourates", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            when {
                                disk == null -> "…"

                                started.isEmpty() -> countLabel(onDevice.size, "sourate téléchargée", "sourates téléchargées")

                                else -> countLabel(onDevice.size, "sourate téléchargée", "sourates téléchargées") + " · " +
                                    countLabel(started.size, "commencée", "commencées")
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
                                "${surah.number}. ${surah.name}",
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            DownloadStatus(
                                state = state,
                                installed = installed,
                                size = onDevice[surah.number] ?: estimatedSize(surah.number, surah.verseCount),
                                suffix = "",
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
                                startDownload(estimatedSize(surah.number, surah.verseCount), key) {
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
                TileGroup(Modifier.padding(top = 20.dp), title = "Options") {
                    TileRow(
                        "Wi-Fi uniquement",
                        subtitle = "Ne télécharge pas avec les données mobiles",
                        icon = Icons.Rounded.Wifi,
                        checked = settings.wifiOnly,
                        onCheckedChange = { v ->
                            ctx.settings.update { it.copy(wifiOnly = v) }
                            downloads.wakeUp()
                        }
                    )
                    TileRow(
                        "Espace utilisé",
                        subtitle = disk?.let {
                            "${formatSize(it.usedSpace)} · ${formatSize(it.freeSpace)} libres sur ton téléphone"
                        } ?: "…",
                        icon = Icons.Rounded.SdStorage
                    )
                }
            }
        }
    }
}
