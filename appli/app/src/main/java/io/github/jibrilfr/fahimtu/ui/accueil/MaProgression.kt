package io.github.jibrilfr.fahimtu.ui.accueil

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Upcoming
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.data.Status
import io.github.jibrilfr.fahimtu.review.LearningPath
import io.github.jibrilfr.fahimtu.review.ReviewCard
import io.github.jibrilfr.fahimtu.ui.Ecran
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import io.github.jibrilfr.fahimtu.ui.Onglet
import io.github.jibrilfr.fahimtu.ui.composants.Groupe
import io.github.jibrilfr.fahimtu.ui.composants.TexteArabe
import io.github.jibrilfr.fahimtu.ui.mots.BarreTitre
import io.github.jibrilfr.fahimtu.ui.mots.DemandeMots
import io.github.jibrilfr.fahimtu.ui.mots.IconeAstuce
import io.github.jibrilfr.fahimtu.ui.mots.LECON_PETITS_MOTS
import io.github.jibrilfr.fahimtu.ui.mots.NOM_ASTUCE
import io.github.jibrilfr.fahimtu.ui.nombre
import io.github.jibrilfr.fahimtu.ui.theme.LocalCouleurs

/** Écran « Ma progression » : ce que tu comprends, tes objectifs (80, 90, 95 %) et le détail des mots. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EcranMaProgression() {
    val ctx = LocalContexte.current
    val cartes by ctx.progression.cards.collectAsStateWithLifecycle()
    val reglages by ctx.reglages.settings.collectAsStateWithLifecycle()
    val parcours = remember(cartes) { LearningPath(ctx.base.words, ctx.base.totalOccurrences, cartes, ctx.aujourdhui()) }

    Column(Modifier.fillMaxSize()) {
        BarreTitre("Ma progression") { ctx.nav.fermer() }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp)) {
            // ---------------------------------------------------------------- ce que tu comprends
            val compris = remember(parcours) { parcours.understood() }
            val vus = remember(parcours) { parcours.seen() }
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Tu comprends ${pourcent(compris)} % des mots du Coran",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                BarreComprehension(compris, vus, reglages.goal)
                LegendeComprehension(compris, vus)
                Text(
                    "Chaque mot compte selon sa jauge de maîtrise et le nombre de fois où il revient dans le Coran : " +
                        "un mot tout juste appris compte un peu, un mot su ou que tu connaissais déjà compte en entier, " +
                        "un mot oublié retombe presque à zéro. « Vus » : les mots que tu as déjà rencontrés au moins une fois.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // ---------------------------------------------------------------- les objectifs : 80, 90, 95 %
            Spacer(Modifier.height(16.dp))
            Groupe(titre = "Tes objectifs") {
                listOf(80, 90, 95).forEach { p ->
                    val total = parcours.wordsInGoal(p)
                    val vusPalier = total - parcours.remainingForGoal(p)
                    val tonObjectif = p == reglages.goal
                    Ligne(
                        "Comprendre $p % du Coran" + if (tonObjectif) " · ton objectif" else "",
                        "${nombre(vusPalier, "mot vu", "mots vus")} sur $total",
                        enAvant = tonObjectif,
                        dessous = {
                            LinearProgressIndicator(
                                progress = { if (total == 0) 0f else vusPalier / total.toFloat() },
                                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 14.dp)
                            )
                        }
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Groupe(titre = "Tes mots") {
                // « Sus » et « En cours » ouvrent l'onglet Mots filtré sur ce statut.
                Ligne(
                    "Sus",
                    "Retenus au moins trois semaines, ou déjà connus : ils comptent en entier",
                    Icons.Rounded.CheckCircle,
                    LocalCouleurs.current.succes,
                    onClick = {
                        DemandeMots.mesMots(Status.LEARNED)
                        ctx.nav.fermerTout()
                        ctx.nav.onglet = Onglet.MOTS
                    }
                ) {
                    Text("${parcours.count(Status.LEARNED)}", style = MaterialTheme.typography.titleMedium)
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Ligne(
                    "En cours",
                    "Ils comptent un peu plus à chaque révision réussie",
                    Icons.Rounded.Schedule,
                    onClick = {
                        DemandeMots.mesMots(Status.LEARNING)
                        ctx.nav.fermerTout()
                        ctx.nav.onglet = Onglet.MOTS
                    }
                ) {
                    Text("${parcours.count(Status.LEARNING)}", style = MaterialTheme.typography.titleMedium)
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Ligne("À venir", "Pas encore vus", Icons.Rounded.Upcoming, MaterialTheme.colorScheme.tertiary) {
                    Text("${parcours.count(Status.NEW)}", style = MaterialTheme.typography.titleMedium)
                }
                Ligne("Mots gardés", "Les mots que tu as gardés avec le marque-page", Icons.Rounded.Bookmark, onClick = {
                    // L'onglet Mots s'ouvre directement sur « Mots gardés ».
                    DemandeMots.motsGardes()
                    ctx.nav.fermerTout()
                    ctx.nav.onglet = Onglet.MOTS
                }) {
                    Text("${cartes.values.count(ReviewCard::kept)}", style = MaterialTheme.typography.titleMedium)
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            // ---------------------------------------------------------------- l'astuce de départ, une fois faite
            // Une ligne discrète pour la revoir (tant qu'elle n'est pas faite, elle est sur l'Accueil).
            val lecons by ctx.progression.lessons.collectAsStateWithLifecycle()
            if (LECON_PETITS_MOTS in lecons) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(20.dp))
                        .clickable(onClickLabel = "Revoir l’astuce") { ctx.nav.ouvrir(Ecran.LeconPetitsMots) }
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(IconeAstuce, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Astuce de départ : ${NOM_ASTUCE.lowercase()}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Rounded.Check, "faite", tint = LocalCouleurs.current.succes, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(12.dp))
                    Text("Revoir", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
            // ---------------------------------------------------------------- semaine par semaine
            val joursActifs by ctx.progression.activeDays.collectAsStateWithLifecycle()
            val aujourdhui = ctx.aujourdhui()
            val serie = LearningPath.streak(joursActifs, aujourdhui)
            Spacer(Modifier.height(16.dp))
            Groupe(titre = "Ces 8 dernières semaines") {
                val semaines = (7 downTo 0).map { k ->
                    val debut = aujourdhui - 7 * k - 6
                    cartes.values.count { c -> !c.alreadyKnown && c.seenOn != null && c.seenOn in debut..(debut + 6) }
                }
                val max = (semaines.maxOrNull() ?: 0).coerceAtLeast(1)
                Tuile {
                    Row(
                        Modifier.fillMaxWidth().height(120.dp).padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        semaines.forEachIndexed { i, n ->
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                if (n >
                                    0
                                ) {
                                    Text(
                                        "$n",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Box(
                                    Modifier.fillMaxWidth().height((70f * n / max).dp.coerceAtLeast(3.dp)).clip(RoundedCornerShape(6.dp))
                                        .background(
                                            if (i ==
                                                semaines.lastIndex
                                            ) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.primaryContainer
                                            }
                                        )
                                )
                            }
                        }
                    }
                    Text(
                        "Nouveaux mots appris chaque semaine (la dernière barre : cette semaine)." +
                            if (serie >= 1) " Série : $serie jour${if (serie > 1) "s" else ""} de suite." else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
                    )
                }
            }

            // ---------------------------------------------------------------- les mots les plus ratés
            // Seuls les « Pas su » en révision comptent : une erreur au quiz, le jour de la découverte, n'est pas un oubli.
            val pasSus = remember(cartes) { ctx.progression.reviewMisses() }
            val difficiles = pasSus.entries.filter { cartes[it.key]?.alreadyKnown != true }.sortedByDescending { it.value }.take(8)
            if (difficiles.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Groupe(titre = "Tes mots les plus difficiles") {
                    difficiles.forEach { (id, n) ->
                        val m = ctx.base.word(id) ?: return@forEach
                        Ligne(m.meaning, "Pas su ${nombre(n, "fois", "fois")} en révision", onClick = { ctx.nav.ouvrir(Ecran.Fiche(m.id)) }) {
                            TexteArabe(m.arabic, taille = 22f)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
