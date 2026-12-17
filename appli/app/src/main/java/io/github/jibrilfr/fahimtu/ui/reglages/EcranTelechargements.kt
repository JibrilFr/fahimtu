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
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Close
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
import io.github.jibrilfr.fahimtu.audio.EtatTelechargement
import io.github.jibrilfr.fahimtu.audio.Pack
import io.github.jibrilfr.fahimtu.audio.Recitateur
import io.github.jibrilfr.fahimtu.audio.Telechargements
import io.github.jibrilfr.fahimtu.audio.Telechargements.Companion.formaterTaille
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import io.github.jibrilfr.fahimtu.ui.composants.ESPACE_TUILES
import io.github.jibrilfr.fahimtu.ui.composants.FormeTuile
import io.github.jibrilfr.fahimtu.ui.composants.Groupe
import io.github.jibrilfr.fahimtu.ui.composants.LocalMargeBas
import io.github.jibrilfr.fahimtu.ui.composants.PanneauChoix
import io.github.jibrilfr.fahimtu.ui.mots.BarreTitre
import io.github.jibrilfr.fahimtu.ui.nombre
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** Le nom affiché d'un pack : plus parlant que son identifiant. */
private fun nomPack(p: Pack) = when (p.id) {
    "alphabet" -> "Sons de l’alphabet"
    "noms" -> "Noms des lettres"
    "mots" -> "Prononciation des mots"
    else -> p.titre
}

/** Ce que l'écran sait du disque, lu hors du fil principal. */
private class Disque(
    val packs: Map<String, Long>,
    /** Sourates complètes du récitateur choisi → place qu'elles prennent. */
    val sourates: Map<Int, Long>,
    /** Sourates commencées puis arrêtées (versets déjà reçus, gardés pour reprendre) → place qu'elles prennent. */
    val commencees: Map<Int, Long>,
    val espace: Long,
    val libre: Long,
)

/**
 * Réglages → Sons hors ligne (cahier des charges, §11) : les packs de sons et la récitation hors ligne.
 * Chaque pack et chaque sourate dit son état (« Sur ton téléphone · 26 Mo » ou « À télécharger · 26 Mo »).
 */
@Composable
fun EcranTelechargements() {
    val ctx = LocalContexte.current
    val t = ctx.telechargements
    val reglages by ctx.reglages.reglages.collectAsStateWithLifecycle()
    val catalogue by t.catalogue.collectAsStateWithLifecycle()
    val etats by t.etats.collectAsStateWithLifecycle()
    val revision by t.revision.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { t.actualiserCatalogue() }
    var deplie by rememberSaveable { mutableStateOf(false) }
    var choixRecitateur by remember { mutableStateOf(false) }
    var confirmerSuppression by remember { mutableStateOf(false) }
    val r = reglages.recitateur
    val sourates = ctx.base.sourates
    val listeSourates = remember(sourates) { sourates.map { it.numero to it.nbVersets } }

    // Lire ~6 000 fichiers prend du temps : hors du fil principal. Null tant que ce n'est pas lu (pas de faux « 0 / 114 »).
    val disque by produceState<Disque?>(null, revision, r, catalogue) {
        value = withContext(Dispatchers.IO) {
            val recitation = t.recitationSurLeTelephone(r, listeSourates)
            Disque(
                packs = catalogue.filter { t.installe(it.id) }.associate { it.id to t.taille(t.dossierPack(it.id)) },
                sourates = recitation.completes,
                commencees = recitation.commencees,
                espace = t.espaceTotal(),
                libre = t.placeLibre(),
            )
        }
    }
    val surTelephone = disque?.sourates.orEmpty()
    val commencees = disque?.commencees.orEmpty()

    // Arrivé ici depuis « pack manquant » : le pack à faire clignoter est lu une fois, puis oublié tout de suite.
    // Même si on repart avant la fin du clignotement, il ne clignotera plus à la visite suivante.
    val packAClignoter = remember { ctx.packEnAvant }
    DisposableEffect(Unit) {
        ctx.packEnAvant = null
        onDispose { }
    }
    val tailleEstimee = { s: Int, n: Int -> Telechargements.tailleSourate(r, s, n) }
    val resteATelecharger = listeSourates.filter { it.first !in surTelephone }.sumOf { (s, n) -> tailleEstimee(s, n) }

    /**
     * Lance un téléchargement de [octets] : vérifie d'abord la place libre, puis le réseau.
     * Sans réseau permis, il démarre quand même, en pause : il commencera dès le retour de la connexion (ou du Wi-Fi,
     * ou après « Télécharger quand même »). En mode avion, on ne propose pas les données mobiles : il n'y en a pas.
     */
    fun lancer(octets: Long, cle: String, action: () -> Unit) {
        val manque = t.placeManquante(octets)
        if (manque > 0) {
            ctx.message("Pas assez de place sur ton téléphone : libère encore ${formaterTaille(manque)}, puis réessaie.")
            return
        }
        action()
        if (!t.connecte()) {
            ctx.message("Pas de connexion : le téléchargement commencera dès que le réseau reviendra.")
        } else if (reglages.wifiSeulement && !t.wifi()) {
            ctx.message("Pas de Wi-Fi : le téléchargement commencera dès que tu seras en Wi-Fi.", "Télécharger quand même") {
                t.autoriserMobile(cle)
            }
        }
    }

    if (choixRecitateur) {
        val recs = Recitateur.entries
        PanneauChoix("Récitateur", recs.map { it.libelle to descriptionRecitateur(it) }, recs.indexOf(r), { choixRecitateur = false }) { i ->
            ctx.reglages.modifier { it.copy(recitateur = recs[i]) }
        }
    }
    if (confirmerSuppression) {
        val n = surTelephone.size
        AlertDialog(
            onDismissRequest = { confirmerSuppression = false },
            title = {
                Text(
                    if (n == 0) "Supprimer la récitation commencée de ${r.libelle} ?"
                    else "Supprimer ${if (n >= 114) "les 114 sourates" else nombre(n, "sourate")} de ${r.libelle} ?",
                )
            },
            text = {
                // Les sourates commencées partent aussi : on compte leur place.
                val libere = surTelephone.values.sum() + commencees.values.sum()
                Text("Cela libère ${formaterTaille(libere)}. Sans téléchargement, la récitation passera par Internet.")
            },
            confirmButton = {
                TextButton(onClick = { confirmerSuppression = false; t.supprimerRecitation(r) }) {
                    Text("Supprimer", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmerSuppression = false }) { Text("Annuler") } },
        )
    }

    Column(Modifier.fillMaxSize()) {
        BarreTitre("Sons hors ligne") { ctx.nav.fermer() }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = LocalMargeBas.current + 16.dp),
            verticalArrangement = Arrangement.spacedBy(ESPACE_TUILES),
        ) {
            // 1. Les packs d'abord : petits, utiles partout.
            item {
                Groupe(Modifier.padding(top = 12.dp), titre = "Sons de l’appli") {
                    catalogue.forEach { p ->
                        val e = etats[p.id]
                        // Arrivé ici depuis « pack manquant » : la ligne du bon pack clignote quelques fois.
                        var clignote by remember { mutableStateOf(false) }
                        LaunchedEffect(Unit) {
                            if (packAClignoter == p.id) {
                                repeat(3) { clignote = true; kotlinx.coroutines.delay(450); clignote = false; kotlinx.coroutines.delay(300) }
                            }
                        }
                        val installee = if (disque?.packs?.containsKey(p.id) == true) t.versionInstallee(p.id) else null
                        val miseAJour = installee != null && installee < p.version
                        val taille = disque?.packs?.get(p.id) ?: p.taille
                        Ligne(
                            nomPack(p),
                            p.description,
                            if (p.id == "alphabet" || p.id == "noms") Icons.Rounded.TextFields else Icons.Rounded.Headphones,
                            enAvant = clignote,
                            dessous = {
                                LigneEtat(
                                    e, installee != null, taille,
                                    suite = if (miseAJour) " · mise à jour disponible" else "",
                                    Modifier.padding(start = 68.dp, end = 16.dp, bottom = 12.dp),
                                )
                            },
                        ) {
                            Actions(
                                nom = nomPack(p), etat = e, installe = installee != null, miseAJour = miseAJour,
                                telecharger = { lancer(t.placePack(p), p.id) { t.telechargerPack(p) } },
                                supprimer = { t.supprimerPack(p.id) },
                                annuler = { t.annuler(p.id) },
                                donneesMobiles = { t.autoriserMobile(p.id) },
                            )
                        }
                    }
                }
            }

            // 2. La récitation : toute d'un coup, ou sourate par sourate.
            item {
                Groupe(Modifier.padding(top = 12.dp), titre = "Récitation du Coran") {
                    Ligne("Récitateur", r.libelle, Icons.Rounded.RecordVoiceOver, onClick = { choixRecitateur = true })
                    val cleTout = t.cleTout(r)
                    val eTout = etats[cleTout]
                    val enRoute = etats.any { (k, v) -> k.startsWith("rec:${r.name}:") && v.enCours }
                    val n = surTelephone.size
                    // Les versets reçus avant un arrêt (la croix) restent sur le téléphone : on montre cette place.
                    val commence = commencees.values.sum()
                    Ligne(
                        "Toute la récitation",
                        when {
                            disque == null -> "…"
                            n >= 114 -> "Sur ton téléphone · ${formaterTaille(surTelephone.values.sum())}"
                            n == 0 && commence > 0 ->
                                "Commencé · ${formaterTaille(commence)} sur ton téléphone · encore environ ${formaterTaille(resteATelecharger)}"
                            n == 0 -> "À télécharger · environ ${formaterTaille(resteATelecharger)}"
                            else -> "$n / 114 sourates sur ton téléphone · encore environ ${formaterTaille(resteATelecharger)}"
                        },
                        Icons.Rounded.LibraryMusic,
                        dessous = {
                            Column(Modifier.padding(start = 68.dp, end = 16.dp, bottom = 12.dp)) {
                                when {
                                    eTout?.enCours == true -> {
                                        // L'avancement global : sourates et pourcentage des versets.
                                        val pct = (eTout.avancement * 100).roundToInt()
                                        LinearProgressIndicator(
                                            progress = { eTout.avancement },
                                            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                                                .semantics { stateDescription = "$pct %" },
                                            strokeCap = StrokeCap.Round,
                                        )
                                        Text(
                                            when {
                                                eTout.attenteWifi && eTout.sansConnexion -> "En pause : pas de connexion · ${eTout.fait} / ${eTout.total}"
                                                eTout.attenteWifi -> "En pause : en attente du Wi-Fi · ${eTout.fait} / ${eTout.total}"
                                                else -> "${eTout.fait} / ${eTout.total} sourates · $pct %"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    eTout?.erreur != null -> Text(eTout.erreur, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                }
                                Text(
                                    "Sans téléchargement, la récitation passe par Internet.",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        },
                    ) {
                        Box(Modifier.width(96.dp), contentAlignment = Alignment.CenterEnd) {
                            Row {
                                if (enRoute) {
                                    // Les données mobiles seulement si elles existent : pas en mode avion.
                                    if (eTout?.attenteWifi == true && !eTout.sansConnexion) IconButton(onClick = { t.autoriserMobile(cleTout) }) {
                                        Icon(Icons.Rounded.SignalCellularAlt, "Télécharger avec les données mobiles")
                                    }
                                    // La croix arrête seulement : les sourates et les versets déjà reçus restent, pour reprendre.
                                    IconButton(onClick = { t.arreterRecitation(r) }) { Icon(Icons.Rounded.Close, "Arrêter le téléchargement") }
                                } else if (disque != null) {
                                    if (n < 114) IconButton(onClick = {
                                        lancer(resteATelecharger, cleTout) { t.telechargerRecitation(r, listeSourates) }
                                    }) {
                                        Icon(
                                            if (eTout?.erreur != null) Icons.Rounded.Refresh else Icons.Rounded.CloudDownload,
                                            when {
                                                eTout?.erreur != null -> "Réessayer"
                                                n > 0 || commence > 0 -> "Reprendre le téléchargement"
                                                else -> "Tout télécharger"
                                            },
                                        )
                                    }
                                    if (n > 0 || commence > 0) IconButton(onClick = { confirmerSuppression = true }) {
                                        Icon(Icons.Rounded.Delete, if (n == 0) "Supprimer la récitation commencée" else "Tout supprimer")
                                    }
                                }
                            }
                        }
                    }
                    // Un téléchargement continue pour un autre récitateur : on le dit, sinon il serait invisible.
                    val autres = etats.filter { (k, v) -> k.startsWith("rec:") && !k.startsWith("rec:${r.name}:") && v.enCours }.keys
                        .mapNotNull { k -> Recitateur.entries.firstOrNull { k.startsWith("rec:${it.name}:") } }.distinct()
                    autres.forEach { autre ->
                        Ligne("Téléchargement en cours", autre.libelle, Icons.Rounded.CloudDownload) {
                            IconButton(onClick = { t.arreterRecitation(autre) }) { Icon(Icons.Rounded.Close, "Arrêter le téléchargement de ${autre.libelle}") }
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
                    modifier = Modifier.padding(start = 20.dp, bottom = 8.dp, top = 20.dp),
                )
                val coin = 24.dp
                Row(
                    Modifier.fillMaxWidth()
                        .clip(if (deplie) RoundedCornerShape(topStart = coin, topEnd = coin, bottomStart = 6.dp, bottomEnd = 6.dp) else RoundedCornerShape(coin))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .clickable(onClickLabel = if (deplie) "Replier la liste" else "Afficher la liste", role = Role.Button) { deplie = !deplie }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(if (deplie) "Replier la liste" else "Afficher les 114 sourates", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            when {
                                disque == null -> "…"
                                commencees.isEmpty() -> nombre(surTelephone.size, "sourate téléchargée", "sourates téléchargées")
                                else -> nombre(surTelephone.size, "sourate téléchargée", "sourates téléchargées") + " · " +
                                    nombre(commencees.size, "commencée", "commencées")
                            },
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(if (deplie) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null)
                }
            }
            if (deplie) itemsIndexed(sourates, key = { _, s -> s.numero }) { i, s ->
                val cle = t.cleRecitation(r, s.numero)
                val e = etats[cle]
                val installee = s.numero in surTelephone
                val commencee = if (installee) null else commencees[s.numero]
                val forme = if (i == sourates.lastIndex) RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 24.dp, bottomEnd = 24.dp) else FormeTuile
                Row(
                    Modifier.fillMaxWidth().clip(forme).background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(start = 20.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("${s.numero}. ${s.nom}", style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        LigneEtat(
                            e, installee, surTelephone[s.numero] ?: tailleEstimee(s.numero, s.nbVersets), suite = "", Modifier,
                            estimee = !installee, commence = commencee,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Actions(
                        nom = s.nom, etat = e, installe = installee, miseAJour = false, commence = commencee,
                        telecharger = { lancer(tailleEstimee(s.numero, s.nbVersets), cle) { t.telechargerSourate(r, s.numero, s.nbVersets) } },
                        supprimer = { t.supprimerSourate(r, s.numero, s.nbVersets) },
                        annuler = { t.annuler(cle) },
                        donneesMobiles = { t.autoriserMobile(cle); t.autoriserMobile(t.cleTout(r)) },
                    )
                }
            }

            // 4. Les options, en dernier.
            item {
                Groupe(Modifier.padding(top = 20.dp), titre = "Options") {
                    Ligne("Wi-Fi uniquement", "Ne télécharge pas avec les données mobiles", Icons.Rounded.Wifi,
                        interrupteur = reglages.wifiSeulement, surInterrupteur = { v ->
                            ctx.reglages.modifier { it.copy(wifiSeulement = v) }
                            t.reveiller()
                        })
                    Ligne(
                        "Espace utilisé",
                        disque?.let { "${formaterTaille(it.espace)} · ${formaterTaille(it.libre)} libres sur ton téléphone" } ?: "…",
                        Icons.Rounded.SdStorage,
                    )
                }
            }
        }
    }
}

/** Une ligne par récitateur, pour choisir sans connaître les noms. */
internal fun descriptionRecitateur(r: Recitateur): String? = when (r.name) {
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
    e: EtatTelechargement?,
    installe: Boolean,
    taille: Long,
    suite: String,
    modifier: Modifier,
    estimee: Boolean = false,
    commence: Long? = null,
) {
    val c = MaterialTheme.colorScheme
    val (texte, couleur) = when {
        e?.erreur != null -> e.erreur to c.error
        e?.attenteWifi == true && e.sansConnexion -> "En pause : pas de connexion" to c.primary
        e?.attenteWifi == true -> "En pause : en attente du Wi-Fi" to c.primary
        e?.enCours == true -> "Téléchargement… ${(e.avancement * 100).roundToInt()} %" to c.primary
        installe -> "Sur ton téléphone · ${formaterTaille(taille)}$suite" to c.onSurfaceVariant
        commence != null -> "Commencé · ${formaterTaille(commence)} sur ton téléphone" to c.onSurfaceVariant
        else -> "À télécharger · ${if (estimee) "environ " else ""}${formaterTaille(taille)}" to c.onSurfaceVariant
    }
    val anime by animateColorAsState(couleur, label = "etat")
    Text(texte, modifier, style = MaterialTheme.typography.bodyMedium, color = anime)
}

/** Les boutons d'une ligne, toujours à la même place (largeur fixe) : la ligne ne saute plus. */
@Composable
private fun Actions(
    nom: String,
    etat: EtatTelechargement?,
    installe: Boolean,
    miseAJour: Boolean,
    telecharger: () -> Unit,
    supprimer: () -> Unit,
    annuler: () -> Unit,
    donneesMobiles: () -> Unit,
    /** Place des versets déjà reçus, si le téléchargement a été arrêté en route (null sinon). */
    commence: Long? = null,
) {
    // La corbeille demande confirmation : un pack ou une sourate se retélécharge, mais pas sans Internet.
    var confirmer by remember { mutableStateOf(false) }
    if (confirmer) {
        AlertDialog(
            onDismissRequest = { confirmer = false },
            title = { Text(if (installe) "Supprimer « $nom » ?" else "Supprimer le début de « $nom » ?") },
            text = {
                Text(
                    if (installe || commence == null) "Tu pourras le retélécharger plus tard, avec une connexion Internet."
                    else "Les ${formaterTaille(commence)} déjà reçus seront supprimés. Tu pourras tout retélécharger plus tard.",
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmer = false; supprimer() }) {
                    Text("Supprimer", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmer = false }) { Text("Annuler") } },
        )
    }
    Box(Modifier.width(96.dp), contentAlignment = Alignment.CenterEnd) {
        when {
            etat?.enCours == true -> Row(verticalAlignment = Alignment.CenterVertically) {
                if (etat.attenteWifi && etat.sansConnexion) {
                    // Mode avion : rien à proposer, le téléchargement reprendra tout seul avec le réseau.
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.CloudOff, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else if (etat.attenteWifi) {
                    IconButton(onClick = donneesMobiles) { Icon(Icons.Rounded.SignalCellularAlt, "Télécharger $nom avec les données mobiles") }
                } else {
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        val pct = (etat.avancement * 100).roundToInt()
                        val description = Modifier.semantics { contentDescription = "$nom : $pct %" }
                        if (etat.avancement > 0f) CircularProgressIndicator(progress = { etat.avancement }, modifier = description.size(24.dp), strokeWidth = 3.dp)
                        else CircularProgressIndicator(description.size(24.dp), strokeWidth = 3.dp)
                    }
                }
                IconButton(onClick = annuler) { Icon(Icons.Rounded.Close, "Arrêter le téléchargement de $nom") }
            }
            // Après une erreur ou un arrêt : « Réessayer » reste toujours visible.
            etat?.erreur != null -> IconButton(onClick = telecharger) { Icon(Icons.Rounded.Refresh, "Réessayer $nom") }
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
