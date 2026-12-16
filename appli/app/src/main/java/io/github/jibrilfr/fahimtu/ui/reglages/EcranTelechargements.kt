package io.github.jibrilfr.fahimtu.ui.reglages

import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.audio.EtatTelechargement
import io.github.jibrilfr.fahimtu.audio.Telechargements
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import io.github.jibrilfr.fahimtu.ui.composants.Groupe
import io.github.jibrilfr.fahimtu.ui.mots.BarreTitre

/** Réglages → Sons hors ligne (cahier des charges, §11) : les packs de sons et la récitation hors ligne. */
@Composable
fun EcranTelechargements() {
    val ctx = LocalContexte.current
    val t = ctx.telechargements
    val reglages by ctx.reglages.reglages.collectAsStateWithLifecycle()
    val catalogue by t.catalogue.collectAsStateWithLifecycle()
    val etats by t.etats.collectAsStateWithLifecycle()
    val revision by t.revision.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { t.actualiserCatalogue() }
    var toutes by remember { mutableStateOf(false) }
    var choixRecitateur by remember { mutableStateOf(false) }
    val r = reglages.recitateur
    val sourates = ctx.base.sourates
    // Vérifier ~6 000 fichiers prend du temps : hors du fil principal.
    val telechargees by produceState(emptySet<Int>(), revision, r) {
        value = withContext(Dispatchers.IO) { sourates.filter { t.sourateTelechargee(r, it.numero, it.nbVersets) }.map { it.numero }.toSet() }
    }
    val espace by produceState(0L, revision) { value = withContext(Dispatchers.IO) { t.espaceTotal() } }

    /** Lance un téléchargement en respectant « Wi-Fi uniquement ». */
    fun siReseauOk(action: () -> Unit) {
        if (reglages.wifiSeulement && !t.wifi()) ctx.message("Pas de Wi-Fi. Désactive « Wi-Fi uniquement » pour télécharger quand même.")
        else action()
    }

    if (choixRecitateur) {
        val recs = io.github.jibrilfr.fahimtu.audio.Recitateur.entries
        io.github.jibrilfr.fahimtu.ui.composants.PanneauChoix("Récitateur", recs.map { it.libelle to null }, recs.indexOf(r), { choixRecitateur = false }) { i ->
            ctx.reglages.modifier { it.copy(recitateur = recs[i]) }
        }
    }
    Column(Modifier.fillMaxSize()) {
        BarreTitre("Sons hors ligne") { ctx.nav.fermer() }
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 48.dp), verticalArrangement = Arrangement.spacedBy(io.github.jibrilfr.fahimtu.ui.composants.ESPACE_TUILES)) {
            item {
                Groupe(Modifier.padding(top = 12.dp), titre = "Options") {
                    Ligne("Wi-Fi uniquement", "Ne télécharge pas avec les données mobiles", Icons.Rounded.Wifi,
                        interrupteur = reglages.wifiSeulement, surInterrupteur = { v -> ctx.reglages.modifier { it.copy(wifiSeulement = v) } })
                    Ligne("Espace utilisé", Telechargements.formaterTaille(espace), Icons.Rounded.CheckCircle)
                }
            }
            item {
                Groupe(Modifier.padding(top = 12.dp), titre = "Packs de sons") {
                    catalogue.forEach { p ->
                        val e = etats[p.id]
                        // Arrivé ici depuis « pack manquant » : la ligne du bon pack clignote quelques fois.
                        var clignote by remember { mutableStateOf(false) }
                        LaunchedEffect(ctx.packEnAvant) {
                            if (ctx.packEnAvant == p.id) {
                                repeat(3) { clignote = true; kotlinx.coroutines.delay(450); clignote = false; kotlinx.coroutines.delay(300) }
                                ctx.packEnAvant = null
                            }
                        }
                        val installee = t.versionInstallee(p.id)
                        val miseAJour = installee != null && installee < p.version
                        Ligne(
                            p.titre,
                            when {
                                e?.erreur != null -> e.erreur
                                installee != null -> "${p.description} · ${Telechargements.formaterTaille(t.taille(t.dossierPack(p.id)))}" +
                                    if (miseAJour) " · mise à jour disponible" else ""
                                else -> "${p.description} · ${Telechargements.formaterTaille(p.taille)}"
                            },
                            if (p.id == "alphabet") Icons.Rounded.TextFields else Icons.Rounded.Headphones,
                            enAvant = clignote,
                        ) {
                            Actions(
                                etat = e, installe = installee != null, miseAJour = miseAJour,
                                telecharger = { siReseauOk { t.telechargerPack(p) } },
                                supprimer = { t.supprimerPack(p.id) },
                                annuler = { t.annuler(p.id) },
                            )
                        }
                    }
                }
            }
            item {
                Groupe(Modifier.padding(top = 12.dp), titre = "Récitation du Coran") {
                    Ligne("Récitateur", r.libelle, Icons.Rounded.RecordVoiceOver, onClick = { choixRecitateur = true })
                    val cleTout = "rec:${r.name}:tout"
                    Ligne(
                        "Toute la récitation",
                        "${telechargees.size} / 114 sourates sur le téléphone · environ ${when { r.dossier.contains("192") -> "1 Go"; r.dossier.contains("64") -> "350 Mo"; else -> "700 Mo" }} en tout",
                        Icons.Rounded.LibraryMusic,
                        dessous = {
                            Text(
                                "Sans téléchargement, la récitation passe par Internet.",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
                            )
                        },
                    ) {
                        if (etats[cleTout]?.enCours == true || etats.keys.any { it.startsWith("rec:${r.name}:") && etats[it]?.enCours == true }) {
                            IconButton(onClick = { t.supprimerRecitation(r) }) { Icon(Icons.Rounded.Close, "Arrêter et tout supprimer") }
                        } else {
                            if (telechargees.size < 114) IconButton(onClick = {
                                siReseauOk { t.telechargerSourates(r, sourates.filter { it.numero !in telechargees }.map { it.numero to it.nbVersets }) }
                            }) { Icon(Icons.Rounded.CloudDownload, "Tout télécharger") }
                            if (telechargees.isNotEmpty()) IconButton(onClick = { t.supprimerRecitation(r) }) { Icon(Icons.Rounded.Delete, "Tout supprimer") }
                        }
                    }
                }
            }
            items(if (toutes) sourates else sourates.take(3), key = { it.numero }) { s ->
                val e = etats[t.cleRecitation(r, s.numero)]
                Row(
                    Modifier.fillMaxWidth().clip(io.github.jibrilfr.fahimtu.ui.composants.FormeTuile).background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(start = 16.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${s.numero}. ${s.nom}", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Text(e?.erreur ?: "${s.nbVersets} versets", style = MaterialTheme.typography.bodySmall,
                        color = if (e?.erreur != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                    Actions(
                        etat = e, installe = s.numero in telechargees, miseAJour = false,
                        telecharger = { siReseauOk { t.telechargerSourate(r, s.numero, s.nbVersets) } },
                        supprimer = { t.supprimerSourate(r, s.numero, s.nbVersets) },
                        annuler = { t.supprimerSourate(r, s.numero, s.nbVersets) },
                    )
                }
            }
            if (!toutes) item {
                TextButton(onClick = { toutes = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Afficher les 114 sourates (${telechargees.size} téléchargées)")
                }
            }
        }
    }
}

@Composable
private fun Actions(
    etat: EtatTelechargement?,
    installe: Boolean,
    miseAJour: Boolean,
    telecharger: () -> Unit,
    supprimer: () -> Unit,
    annuler: () -> Unit,
) {
    when {
        etat?.enCours == true -> Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                if (etat.avancement > 0f) CircularProgressIndicator(progress = { etat.avancement }, modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
                else CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
            }
            Spacer(Modifier.width(4.dp))
            IconButton(onClick = annuler) { Icon(Icons.Rounded.Close, "Annuler") }
        }
        installe -> Row {
            if (miseAJour) IconButton(onClick = telecharger) { Icon(Icons.Rounded.SystemUpdate, "Mettre à jour") }
            IconButton(onClick = supprimer) { Icon(Icons.Rounded.Delete, "Supprimer") }
        }
        else -> IconButton(onClick = telecharger) { Icon(Icons.Rounded.CloudDownload, "Télécharger") }
    }
    Spacer(Modifier.height(0.dp))
}
