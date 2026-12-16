package io.github.jibrilfr.fahimtu.ui.accueil

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Upcoming
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.donnees.Statut
import io.github.jibrilfr.fahimtu.revision.Carte
import io.github.jibrilfr.fahimtu.revision.Parcours
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import io.github.jibrilfr.fahimtu.ui.Onglet
import io.github.jibrilfr.fahimtu.ui.composants.Groupe
import io.github.jibrilfr.fahimtu.ui.mots.BarreTitre
import io.github.jibrilfr.fahimtu.ui.theme.LocalCouleurs

/** Écran « Ma progression » : les trois paliers et le détail des mots. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EcranMaProgression() {
    val ctx = LocalContexte.current
    val cartes by ctx.progression.cartes.collectAsStateWithLifecycle()
    val reglages by ctx.reglages.reglages.collectAsStateWithLifecycle()
    val parcours = remember(cartes) { Parcours(ctx.base.mots, ctx.base.totalOccurrences, cartes, ctx.aujourdhui()) }

    Column(Modifier.fillMaxSize()) {
        BarreTitre("Ma progression") { ctx.nav.fermer() }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp)) {
            listOf(80, 90, 95).forEach { p ->
                val total = parcours.motsDuPalier(p)
                val vus = total - parcours.restantsPourObjectif(p)
                Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                    Row {
                        Text(
                            "Palier $p %" + if (p == reglages.objectif) " · ton objectif" else "",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (p == reglages.objectif) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.weight(1f),
                        )
                        Text("$vus / $total mots", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearWavyProgressIndicator(progress = { if (total == 0) 0f else vus / total.toFloat() }, modifier = Modifier.fillMaxWidth())
                }
            }
            Spacer(Modifier.height(16.dp))
            Groupe(titre = "Tes mots") {
                Ligne("Sus", "Retenus pour au moins trois semaines", Icons.Outlined.CheckCircle, LocalCouleurs.current.succes) {
                    Text("${parcours.compte(Statut.SU)}", style = MaterialTheme.typography.titleMedium)
                }
                Ligne("En cours", "Ils reviennent en révision", Icons.Outlined.Schedule) {
                    Text("${parcours.compte(Statut.EN_COURS)}", style = MaterialTheme.typography.titleMedium)
                }
                Ligne("À venir", "Pas encore vus", Icons.Outlined.Upcoming, MaterialTheme.colorScheme.tertiary) {
                    Text("${parcours.compte(Statut.NOUVEAU)}", style = MaterialTheme.typography.titleMedium)
                }
                Ligne("Ma liste", "Les mots que tu as gardés", Icons.Filled.Bookmark, onClick = {
                    ctx.nav.fermerTout(); ctx.nav.onglet = Onglet.MOTS
                }) {
                    Text("${cartes.values.count(Carte::garde)}", style = MaterialTheme.typography.titleMedium)
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "Un mot vu compte comme compris. Il devient « Su » quand tu t'en souviens encore après trois semaines.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.Center) {}
        }
    }
}
