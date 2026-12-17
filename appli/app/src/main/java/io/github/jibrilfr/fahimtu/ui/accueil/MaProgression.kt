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
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.Tab
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.TileGroup
import io.github.jibrilfr.fahimtu.ui.countLabel
import io.github.jibrilfr.fahimtu.ui.mots.BarreTitre
import io.github.jibrilfr.fahimtu.ui.mots.DemandeMots
import io.github.jibrilfr.fahimtu.ui.mots.IconeAstuce
import io.github.jibrilfr.fahimtu.ui.mots.LECON_PETITS_MOTS
import io.github.jibrilfr.fahimtu.ui.mots.NOM_ASTUCE
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors

/** Écran « Ma progression » : ce que tu comprends, tes objectifs (80, 90, 95 %) et le détail des mots. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EcranMaProgression() {
    val ctx = LocalAppContext.current
    val cartes by ctx.progress.cards.collectAsStateWithLifecycle()
    val reglages by ctx.settings.settings.collectAsStateWithLifecycle()
    val parcours = remember(cartes) { LearningPath(ctx.database.words, ctx.database.totalOccurrences, cartes, ctx.today()) }

    Column(Modifier.fillMaxSize()) {
        BarreTitre("Ma progression") { ctx.nav.close() }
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
            TileGroup(title = "Tes objectifs") {
                listOf(80, 90, 95).forEach { p ->
                    val total = parcours.wordsInGoal(p)
                    val vusPalier = total - parcours.remainingForGoal(p)
                    val tonObjectif = p == reglages.goal
                    TileRow(
                        "Comprendre $p % du Coran" + if (tonObjectif) " · ton objectif" else "",
                        "${countLabel(vusPalier, "mot vu", "mots vus")} sur $total",
                        highlighted = tonObjectif,
                        below = {
                            LinearProgressIndicator(
                                progress = { if (total == 0) 0f else vusPalier / total.toFloat() },
                                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 14.dp)
                            )
                        }
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            TileGroup(title = "Tes mots") {
                // « Sus » et « En cours » ouvrent l'onglet Mots filtré sur ce statut.
                TileRow(
                    "Sus",
                    "Retenus au moins trois semaines, ou déjà connus : ils comptent en entier",
                    Icons.Rounded.CheckCircle,
                    LocalAppColors.current.success,
                    onClick = {
                        DemandeMots.mesMots(Status.LEARNED)
                        ctx.nav.closeAll()
                        ctx.nav.tab = Tab.WORDS
                    }
                ) {
                    Text("${parcours.count(Status.LEARNED)}", style = MaterialTheme.typography.titleMedium)
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TileRow(
                    "En cours",
                    "Ils comptent un peu plus à chaque révision réussie",
                    Icons.Rounded.Schedule,
                    onClick = {
                        DemandeMots.mesMots(Status.LEARNING)
                        ctx.nav.closeAll()
                        ctx.nav.tab = Tab.WORDS
                    }
                ) {
                    Text("${parcours.count(Status.LEARNING)}", style = MaterialTheme.typography.titleMedium)
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TileRow("À venir", "Pas encore vus", Icons.Rounded.Upcoming, MaterialTheme.colorScheme.tertiary) {
                    Text("${parcours.count(Status.NEW)}", style = MaterialTheme.typography.titleMedium)
                }
                TileRow("Mots gardés", "Les mots que tu as gardés avec le marque-page", Icons.Rounded.Bookmark, onClick = {
                    // L'onglet Mots s'ouvre directement sur « Mots gardés ».
                    DemandeMots.motsGardes()
                    ctx.nav.closeAll()
                    ctx.nav.tab = Tab.WORDS
                }) {
                    Text("${cartes.values.count(ReviewCard::kept)}", style = MaterialTheme.typography.titleMedium)
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            // ---------------------------------------------------------------- l'astuce de départ, une fois faite
            // Une ligne discrète pour la revoir (tant qu'elle n'est pas faite, elle est sur l'Accueil).
            val lecons by ctx.progress.lessons.collectAsStateWithLifecycle()
            if (LECON_PETITS_MOTS in lecons) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(20.dp))
                        .clickable(onClickLabel = "Revoir l’astuce") { ctx.nav.open(Screen.AttachedWordsLesson) }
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
                    Icon(Icons.Rounded.Check, "faite", tint = LocalAppColors.current.success, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(12.dp))
                    Text("Revoir", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
            // ---------------------------------------------------------------- semaine par semaine
            val joursActifs by ctx.progress.activeDays.collectAsStateWithLifecycle()
            val aujourdhui = ctx.today()
            val serie = LearningPath.streak(joursActifs, aujourdhui)
            Spacer(Modifier.height(16.dp))
            TileGroup(title = "Ces 8 dernières semaines") {
                val semaines = (7 downTo 0).map { k ->
                    val debut = aujourdhui - 7 * k - 6
                    cartes.values.count { c -> !c.alreadyKnown && c.seenOn != null && c.seenOn in debut..(debut + 6) }
                }
                val max = (semaines.maxOrNull() ?: 0).coerceAtLeast(1)
                Tile {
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
            val pasSus = remember(cartes) { ctx.progress.reviewMisses() }
            val difficiles = pasSus.entries.filter { cartes[it.key]?.alreadyKnown != true }.sortedByDescending { it.value }.take(8)
            if (difficiles.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                TileGroup(title = "Tes mots les plus difficiles") {
                    difficiles.forEach { (id, n) ->
                        val m = ctx.database.word(id) ?: return@forEach
                        TileRow(
                            m.meaning,
                            "Pas su ${countLabel(n, "fois", "fois")} en révision",
                            onClick = { ctx.nav.open(Screen.WordSheet(m.id)) }
                        ) {
                            ArabicText(m.arabic, size = 22f)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
