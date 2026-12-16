package io.github.jibrilfr.fahimtu.ui.reglages

import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.outlined.RecordVoiceOver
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
        AlertDialog(
            onDismissRequest = { choixRecitateur = false },
            title = { Text("Récitateur") },
            text = {
                Column {
                    io.github.jibrilfr.fahimtu.audio.Recitateur.entries.forEach { rec ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                                .selectable(rec == r, role = Role.RadioButton) {
                                    ctx.reglages.modifier { it.copy(recitateur = rec) }; choixRecitateur = false
                                }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(rec == r, onClick = null, modifier = Modifier.padding(horizontal = 8.dp))
                            Text(rec.libelle)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { choixRecitateur = false }) { Text("Fermer") } },
        )
    }
    Column(Modifier.fillMaxSize()) {
        BarreTitre("Sons hors ligne") { ctx.nav.fermer() }
        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 48.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Groupe(titre = "Options") {
                    Ligne("Wi-Fi uniquement", "Ne télécharge pas avec les données mobiles", Icons.Outlined.Wifi) {
                        Switch(reglages.wifiSeulement, { v -> ctx.reglages.modifier { it.copy(wifiSeulement = v) } })
                    }
                    Ligne("Espace utilisé", Telechargements.formaterTaille(espace), Icons.Outlined.CheckCircle)
                }
            }
            item {
                Groupe(titre = "Packs de sons") {
                    catalogue.forEach { p ->
                        val e = etats[p.id]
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
                            if (p.id == "alphabet") Icons.Outlined.TextFields else Icons.Outlined.Headphones,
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
                Groupe(titre = "Récitation du Coran") {
                    Ligne("Récitateur", r.libelle, Icons.Outlined.RecordVoiceOver, onClick = { choixRecitateur = true })
                    val cleTout = "rec:${r.name}:tout"
                    Ligne(
                        "Toute la récitation",
                        "${telechargees.size} / 114 sourates sur le téléphone · environ ${when { r.dossier.contains("192") -> "1 Go"; r.dossier.contains("64") -> "350 Mo"; else -> "700 Mo" }} en tout",
                        Icons.Outlined.LibraryMusic,
                    ) {
                        if (etats[cleTout]?.enCours == true || etats.keys.any { it.startsWith("rec:${r.name}:") && etats[it]?.enCours == true }) {
                            IconButton(onClick = { t.supprimerRecitation(r) }) { Icon(Icons.Outlined.Close, "Arrêter et tout supprimer") }
                        } else {
                            if (telechargees.size < 114) IconButton(onClick = {
                                siReseauOk { t.telechargerSourates(r, sourates.filter { it.numero !in telechargees }.map { it.numero to it.nbVersets }) }
                            }) { Icon(Icons.Outlined.CloudDownload, "Tout télécharger") }
                            if (telechargees.isNotEmpty()) IconButton(onClick = { t.supprimerRecitation(r) }) { Icon(Icons.Outlined.Delete, "Tout supprimer") }
                        }
                    }
                    Text(
                        "Sans téléchargement, la récitation passe par Internet.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    )
                }
            }
            items(if (toutes) sourates else sourates.take(3), key = { it.numero }) { s ->
                val e = etats[t.cleRecitation(r, s.numero)]
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow)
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
            IconButton(onClick = annuler) { Icon(Icons.Outlined.Close, "Annuler") }
        }
        installe -> Row {
            if (miseAJour) IconButton(onClick = telecharger) { Icon(Icons.Outlined.SystemUpdate, "Mettre à jour") }
            IconButton(onClick = supprimer) { Icon(Icons.Outlined.Delete, "Supprimer") }
        }
        else -> IconButton(onClick = telecharger) { Icon(Icons.Outlined.CloudDownload, "Télécharger") }
    }
    Spacer(Modifier.height(0.dp))
}
