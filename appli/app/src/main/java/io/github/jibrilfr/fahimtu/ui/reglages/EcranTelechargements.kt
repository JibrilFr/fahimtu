package io.github.jibrilfr.fahimtu.ui.reglages

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.audio.DownloadState
import io.github.jibrilfr.fahimtu.audio.Downloads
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
import kotlinx.coroutines.withContext

/** Le nom affiché d'un pack : plus parlant que son identifiant. */
private fun nomPack(p: Pack) = when (p.id) {
    "alphabet" -> "Sons de l’alphabet"
    "noms" -> "Noms des lettres"
    "mots" -> "Prononciation des mots"
    else -> p.title
}

/** Ce que l'écran sait du disque, lu hors du fil principal. */
private class Disque(
    val packs: Map<String, Long>,
    /** Sourates complètes du récitateur choisi → place qu'elles prennent. */
    val sourates: Map<Int, Long>,
    /** Sourates commencées puis arrêtées (versets déjà reçus, gardés pour reprendre) → place qu'elles prennent. */
    val commencees: Map<Int, Long>,
    val espace: Long,
    val libre: Long
)

/**
 * Réglages → Sons hors ligne (cahier des charges, §11) : les packs de sons et la récitation hors ligne.
 * Chaque pack et chaque sourate dit son état (« Sur ton téléphone · 26 Mo » ou « À télécharger · 26 Mo »).
 */
@Composable
fun EcranTelechargements() {
    val ctx = LocalAppContext.current
    val t = ctx.downloads
    val reglages by ctx.settings.settings.collectAsStateWithLifecycle()
    val catalogue by t.catalog.collectAsStateWithLifecycle()
    val etats by t.states.collectAsStateWithLifecycle()
    val revision by t.diskVersion.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { t.refreshCatalog() }
    var deplie by rememberSaveable { mutableStateOf(false) }
    var choixRecitateur by remember { mutableStateOf(false) }
    var confirmerSuppression by remember { mutableStateOf(false) }
    val r = reglages.reciter
    val sourates = ctx.database.surahs
    val listeSourates = remember(sourates) { sourates.map { it.number to it.verseCount } }

    // Lire ~6 000 fichiers prend du temps : hors du fil principal. Null tant que ce n'est pas lu (pas de faux « 0 / 114 »).
    val disque by produceState<Disque?>(null, revision, r, catalogue) {
        value = withContext(Dispatchers.IO) {
            val recitation = t.recitationOnDevice(r, listeSourates)
            Disque(
                packs = catalogue.filter { t.isInstalled(it.id) }.associate { it.id to t.sizeOf(t.packDirectory(it.id)) },
                sourates = recitation.complete,
                commencees = recitation.started,
                espace = t.totalUsedSpace(),
                libre = t.freeSpace()
            )
        }
    }
    val surTelephone = disque?.sourates.orEmpty()
    val commencees = disque?.commencees.orEmpty()

    // Arrivé ici depuis « pack manquant » : le pack à faire clignoter est lu une fois, puis oublié tout de suite.
    // Même si on repart avant la fin du clignotement, il ne clignotera plus à la visite suivante.
    val packAClignoter = remember { ctx.highlightedPack }
    DisposableEffect(Unit) {
        ctx.highlightedPack = null
        onDispose { }
    }
    val tailleEstimee = { s: Int, n: Int -> RecitationFiles.estimatedSize(r, s, n) }
    val resteATelecharger = listeSourates.filter { it.first !in surTelephone }.sumOf { (s, n) -> tailleEstimee(s, n) }

    /**
     * Lance un téléchargement de [octets] : vérifie d'abord la place libre, puis le réseau.
     * Sans réseau permis, il démarre quand même, en pause : il commencera dès le retour de la connexion (ou du Wi-Fi,
     * ou après « Télécharger quand même »). En mode avion, on ne propose pas les données mobiles : il n'y en a pas.
     */
    fun lancer(octets: Long, cle: String, action: () -> Unit) {
        val manque = t.missingSpace(octets)
        if (manque > 0) {
            ctx.showMessage("Pas assez de place sur ton téléphone : libère encore ${formatSize(manque)}, puis réessaie.")
            return
        }
        action()
        if (!t.isConnected()) {
            ctx.showMessage("Pas de connexion : le téléchargement commencera dès que le réseau reviendra.")
        } else if (reglages.wifiOnly && !t.isOnWifi()) {
            ctx.showMessage("Pas de Wi-Fi : le téléchargement commencera dès que tu seras en Wi-Fi.", "Télécharger quand même") {
                t.allowMobileData(cle)
            }
        }
    }

    if (choixRecitateur) {
        val recs = Reciter.entries
        ChoiceSheet("Récitateur", recs.map { it.label to descriptionRecitateur(it) }, recs.indexOf(r), { choixRecitateur = false }) { i ->
            ctx.settings.update { it.copy(reciter = recs[i]) }
        }
    }
    if (confirmerSuppression) {
        val n = surTelephone.size
        AlertDialog(
            onDismissRequest = { confirmerSuppression = false },
            title = {
                Text(
                    if (n == 0) {
                        "Supprimer la récitation commencée de ${r.label} ?"
                    } else {
                        "Supprimer ${if (n >= 114) "les 114 sourates" else countLabel(n, "sourate")} de ${r.label} ?"
                    }
                )
            },
            text = {
                // Les sourates commencées partent aussi : on compte leur place.
                val libere = surTelephone.values.sum() + commencees.values.sum()
                Text("Cela libère ${formatSize(libere)}. Sans téléchargement, la récitation passera par Internet.")
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmerSuppression = false
                    t.deleteRecitation(r)
                }) {
                    Text("Supprimer", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmerSuppression = false }) { Text("Annuler") } }
        )
    }

    Column(Modifier.fillMaxSize()) {
        TitleBar("Sons hors ligne", onBack = { ctx.nav.close() })
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = LocalBottomPadding.current + 16.dp),
            verticalArrangement = Arrangement.spacedBy(TILE_SPACING)
        ) {
            // 1. Les packs d'abord : petits, utiles partout.
            item {
                TileGroup(Modifier.padding(top = 12.dp), title = "Sons de l’appli") {
                    catalogue.forEach { p ->
                        val e = etats[p.id]
                        // Arrivé ici depuis « pack manquant » : la ligne du bon pack clignote quelques fois.
                        var clignote by remember { mutableStateOf(false) }
                        LaunchedEffect(Unit) {
                            if (packAClignoter == p.id) {
                                repeat(3) {
                                    clignote = true
                                    kotlinx.coroutines.delay(450)
                                    clignote = false
                                    kotlinx.coroutines.delay(300)
                                }
                            }
                        }
                        val installee = if (disque?.packs?.containsKey(p.id) == true) t.installedVersion(p.id) else null
                        val miseAJour = installee != null && installee < p.version
                        val taille = disque?.packs?.get(p.id) ?: p.size
                        TileRow(
                            nomPack(p),
                            p.description,
                            if (p.id == "alphabet" || p.id == "noms") Icons.Rounded.TextFields else Icons.Rounded.Headphones,
                            highlighted = clignote,
                            below = {
                                LigneEtat(
                                    e,
                                    installee != null,
                                    taille,
                                    suite = if (miseAJour) " · mise à jour disponible" else "",
                                    Modifier.padding(start = 68.dp, end = 16.dp, bottom = 12.dp)
                                )
                            }
                        ) {
                            Actions(
                                nom = nomPack(p),
                                etat = e,
                                installe = installee != null,
                                miseAJour = miseAJour,
                                telecharger = { lancer(t.packSpaceNeeded(p), p.id) { t.downloadPack(p) } },
                                supprimer = { t.deletePack(p.id) },
                                annuler = { t.cancel(p.id) },
                                donneesMobiles = { t.allowMobileData(p.id) }
                            )
                        }
                    }
                }
            }

            // 2. La récitation : toute d'un coup, ou sourate par sourate.
            item {
                TileGroup(Modifier.padding(top = 12.dp), title = "Récitation du Coran") {
                    TileRow("Récitateur", r.label, Icons.Rounded.RecordVoiceOver, onClick = { choixRecitateur = true })
                    val cleTout = t.fullRecitationKey(r)
                    val eTout = etats[cleTout]
                    val enRoute = etats.any { (k, v) -> k.startsWith("rec:${r.name}:") && v.active }
                    val n = surTelephone.size
                    // Les versets reçus avant un arrêt (la croix) restent sur le téléphone : on montre cette place.
                    val commence = commencees.values.sum()
                    TileRow(
                        "Toute la récitation",
                        when {
                            disque == null -> "…"

                            n >= 114 -> "Sur ton téléphone · ${formatSize(surTelephone.values.sum())}"

                            n == 0 && commence > 0 ->
                                "Commencé · ${formatSize(commence)} sur ton téléphone · encore environ ${formatSize(resteATelecharger)}"

                            n == 0 -> "À télécharger · environ ${formatSize(resteATelecharger)}"

                            else -> "$n / 114 sourates sur ton téléphone · encore environ ${formatSize(resteATelecharger)}"
                        },
                        Icons.Rounded.LibraryMusic,
                        below = {
                            Column(Modifier.padding(start = 68.dp, end = 16.dp, bottom = 12.dp)) {
                                when {
                                    eTout?.active == true -> {
                                        // L'avancement global : sourates et pourcentage des versets.
                                        val pct = (eTout.progress * 100).roundToInt()
                                        LinearProgressIndicator(
                                            progress = { eTout.progress },
                                            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                                                .semantics { stateDescription = "$pct %" },
                                            strokeCap = StrokeCap.Round
                                        )
                                        Text(
                                            when {
                                                eTout.waitingForWifi && eTout.offline -> "En pause : pas de connexion · ${eTout.done} / ${eTout.total}"
                                                eTout.waitingForWifi -> "En pause : en attente du Wi-Fi · ${eTout.done} / ${eTout.total}"
                                                else -> "${eTout.done} / ${eTout.total} sourates · $pct %"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    eTout?.error != null -> Text(
                                        eTout.error,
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
                                if (enRoute) {
                                    // Les données mobiles seulement si elles existent : pas en mode avion.
                                    if (eTout?.waitingForWifi == true &&
                                        !eTout.offline
                                    ) {
                                        IconButton(onClick = { t.allowMobileData(cleTout) }) {
                                            Icon(Icons.Rounded.SignalCellularAlt, "Télécharger avec les données mobiles")
                                        }
                                    }
                                    // La croix arrête seulement : les sourates et les versets déjà reçus restent, pour reprendre.
                                    IconButton(onClick = { t.stopRecitation(r) }) { Icon(Icons.Rounded.Close, "Arrêter le téléchargement") }
                                } else if (disque != null) {
                                    if (n < 114) {
                                        IconButton(onClick = {
                                            lancer(resteATelecharger, cleTout) { t.downloadRecitation(r, listeSourates) }
                                        }) {
                                            Icon(
                                                if (eTout?.error != null) Icons.Rounded.Refresh else Icons.Rounded.CloudDownload,
                                                when {
                                                    eTout?.error != null -> "Réessayer"
                                                    n > 0 || commence > 0 -> "Reprendre le téléchargement"
                                                    else -> "Tout télécharger"
                                                }
                                            )
                                        }
                                    }
                                    if (n > 0 || commence > 0) {
                                        IconButton(onClick = { confirmerSuppression = true }) {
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
                    // Un téléchargement continue pour un autre récitateur : on le dit, sinon il serait invisible.
                    val autres = etats.filter { (k, v) -> k.startsWith("rec:") && !k.startsWith("rec:${r.name}:") && v.active }.keys
                        .mapNotNull { k -> Reciter.entries.firstOrNull { k.startsWith("rec:${it.name}:") } }.distinct()
                    autres.forEach { autre ->
                        TileRow("Téléchargement en cours", autre.label, Icons.Rounded.CloudDownload) {
                            IconButton(onClick = { t.stopRecitation(autre) }) {
                                Icon(Icons.Rounded.Close, "Arrêter le téléchargement de ${autre.label}")
                            }
                        }
                    }
                }
            }

            // 3. Sourate par sourate : la liste se replie, et garde le style des groupes arrondis.
            item {
                Text(
                    "Sourate par sourate",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 20.dp, bottom = 8.dp, top = 20.dp)
                )
                val coin = 24.dp
                Row(
                    Modifier.fillMaxWidth()
                        .clip(
                            if (deplie) {
                                RoundedCornerShape(topStart = coin, topEnd = coin, bottomStart = 6.dp, bottomEnd = 6.dp)
                            } else {
                                RoundedCornerShape(
                                    coin
                                )
                            }
                        )
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .clickable(onClickLabel = if (deplie) "Replier la liste" else "Afficher la liste", role = Role.Button) {
                            deplie = !deplie
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(if (deplie) "Replier la liste" else "Afficher les 114 sourates", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            when {
                                disque == null -> "…"

                                commencees.isEmpty() -> countLabel(surTelephone.size, "sourate téléchargée", "sourates téléchargées")

                                else -> countLabel(surTelephone.size, "sourate téléchargée", "sourates téléchargées") + " · " +
                                    countLabel(commencees.size, "commencée", "commencées")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(if (deplie) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null)
                }
            }
            if (deplie) {
                itemsIndexed(sourates, key = { _, s -> s.number }) { i, s ->
                    val cle = t.recitationKey(r, s.number)
                    val e = etats[cle]
                    val installee = s.number in surTelephone
                    val commencee = if (installee) null else commencees[s.number]
                    val forme = if (i ==
                        sourates.lastIndex
                    ) {
                        RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
                    } else {
                        TileShape
                    }
                    Row(
                        Modifier.fillMaxWidth().clip(forme).background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(start = 20.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "${s.number}. ${s.name}",
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            LigneEtat(
                                e,
                                installee,
                                surTelephone[s.number] ?: tailleEstimee(s.number, s.verseCount),
                                suite = "",
                                Modifier,
                                estimee = !installee,
                                commence = commencee
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Actions(
                            nom = s.name, etat = e, installe = installee, miseAJour = false, commence = commencee,
                            telecharger = {
                                lancer(tailleEstimee(s.number, s.verseCount), cle) { t.downloadSurah(r, s.number, s.verseCount) }
                            },
                            supprimer = { t.deleteSurah(r, s.number, s.verseCount) },
                            annuler = { t.cancel(cle) },
                            donneesMobiles = {
                                t.allowMobileData(cle)
                                t.allowMobileData(t.fullRecitationKey(r))
                            }
                        )
                    }
                }
            }

            // 4. Les options, en dernier.
            item {
                TileGroup(Modifier.padding(top = 20.dp), title = "Options") {
                    TileRow(
                        "Wi-Fi uniquement",
                        "Ne télécharge pas avec les données mobiles",
                        Icons.Rounded.Wifi,
                        checked = reglages.wifiOnly,
                        onCheckedChange = { v ->
                            ctx.settings.update { it.copy(wifiOnly = v) }
                            t.wakeUp()
                        }
                    )
                    TileRow(
                        "Espace utilisé",
                        disque?.let { "${formatSize(it.espace)} · ${formatSize(it.libre)} libres sur ton téléphone" } ?: "…",
                        Icons.Rounded.SdStorage
                    )
                }
            }
        }
    }
}

/** Une ligne par récitateur, pour choisir sans connaître les noms. */
internal fun descriptionRecitateur(r: Reciter): String? = when (r.name) {
    "ALAFASY" -> "Voix claire, rythme moyen"
    "HUSARY" -> "Lent et très articulé : idéal pour apprendre"
    "MINSHAWI" -> "Lent et posé"
    "ABDUL_BASIT" -> "Mélodieux, plus lent"
    else -> null
}

/**
 * L'état d'un pack ou d'une sourate, en une ligne : « Sur ton téléphone · 26 Mo », « À télécharger · 26 Mo »…
 * [commence] : la place des versets déjà reçus d'une sourate arrêtée en route (« Commencé · 11 Mo sur ton téléphone »).
 */
@Composable
private fun LigneEtat(
    e: DownloadState?,
    installe: Boolean,
    taille: Long,
    suite: String,
    modifier: Modifier = Modifier,
    estimee: Boolean = false,
    commence: Long? = null
) {
    val c = MaterialTheme.colorScheme
    val (texte, couleur) = when {
        e?.error != null -> e.error to c.error
        e?.waitingForWifi == true && e.offline -> "En pause : pas de connexion" to c.primary
        e?.waitingForWifi == true -> "En pause : en attente du Wi-Fi" to c.primary
        e?.active == true -> "Téléchargement… ${(e.progress * 100).roundToInt()} %" to c.primary
        installe -> "Sur ton téléphone · ${formatSize(taille)}$suite" to c.onSurfaceVariant
        commence != null -> "Commencé · ${formatSize(commence)} sur ton téléphone" to c.onSurfaceVariant
        else -> "À télécharger · ${if (estimee) "environ " else ""}${formatSize(taille)}" to c.onSurfaceVariant
    }
    val anime by animateColorAsState(couleur, label = "etat")
    Text(texte, modifier, style = MaterialTheme.typography.bodyMedium, color = anime)
}

/** Les boutons d'une ligne, toujours à la même place (largeur fixe) : la ligne ne saute plus. */
@Composable
private fun Actions(
    nom: String,
    etat: DownloadState?,
    installe: Boolean,
    miseAJour: Boolean,
    telecharger: () -> Unit,
    supprimer: () -> Unit,
    annuler: () -> Unit,
    donneesMobiles: () -> Unit,
    /** Place des versets déjà reçus, si le téléchargement a été arrêté en route (null sinon). */
    commence: Long? = null
) {
    // La corbeille demande confirmation : un pack ou une sourate se retélécharge, mais pas sans Internet.
    var confirmer by remember { mutableStateOf(false) }
    if (confirmer) {
        AlertDialog(
            onDismissRequest = { confirmer = false },
            title = { Text(if (installe) "Supprimer « $nom » ?" else "Supprimer le début de « $nom » ?") },
            text = {
                Text(
                    if (installe || commence == null) {
                        "Tu pourras le retélécharger plus tard, avec une connexion Internet."
                    } else {
                        "Les ${formatSize(commence)} déjà reçus seront supprimés. Tu pourras tout retélécharger plus tard."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmer = false
                    supprimer()
                }) {
                    Text("Supprimer", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmer = false }) { Text("Annuler") } }
        )
    }
    Box(Modifier.width(96.dp), contentAlignment = Alignment.CenterEnd) {
        when {
            etat?.active == true -> Row(verticalAlignment = Alignment.CenterVertically) {
                if (etat.waitingForWifi && etat.offline) {
                    // Mode avion : rien à proposer, le téléchargement reprendra tout seul avec le réseau.
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.CloudOff, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else if (etat.waitingForWifi) {
                    IconButton(onClick = donneesMobiles) {
                        Icon(Icons.Rounded.SignalCellularAlt, "Télécharger $nom avec les données mobiles")
                    }
                } else {
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        val pct = (etat.progress * 100).roundToInt()
                        val description = Modifier.semantics { contentDescription = "$nom : $pct %" }
                        if (etat.progress >
                            0f
                        ) {
                            CircularProgressIndicator(
                                progress = { etat.progress },
                                modifier = description.size(24.dp),
                                strokeWidth = 3.dp
                            )
                        } else {
                            CircularProgressIndicator(description.size(24.dp), strokeWidth = 3.dp)
                        }
                    }
                }
                IconButton(onClick = annuler) { Icon(Icons.Rounded.Close, "Arrêter le téléchargement de $nom") }
            }

            // Après une erreur ou un arrêt : « Réessayer » reste toujours visible.
            etat?.error != null -> IconButton(onClick = telecharger) { Icon(Icons.Rounded.Refresh, "Réessayer $nom") }

            installe -> Row {
                if (miseAJour) IconButton(onClick = telecharger) { Icon(Icons.Rounded.SystemUpdate, "Mettre à jour $nom") }
                IconButton(onClick = { confirmer = true }) { Icon(Icons.Rounded.Delete, "Supprimer $nom") }
            }

            // Arrêté en route : on reprend là où on en était, ou on supprime ce qui est déjà là.
            commence != null -> Row {
                IconButton(onClick = telecharger) { Icon(Icons.Rounded.CloudDownload, "Reprendre le téléchargement de $nom") }
                IconButton(onClick = { confirmer = true }) { Icon(Icons.Rounded.Delete, "Supprimer le début de $nom") }
            }

            else -> IconButton(onClick = telecharger) { Icon(Icons.Rounded.CloudDownload, "Télécharger $nom") }
        }
    }
}
