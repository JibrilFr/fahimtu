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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.revision.Parcours
import io.github.jibrilfr.fahimtu.ui.Ecran
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import io.github.jibrilfr.fahimtu.ui.TypeSeance
import io.github.jibrilfr.fahimtu.ui.composants.TexteArabe
import io.github.jibrilfr.fahimtu.ui.composants.TitreEcran
import io.github.jibrilfr.fahimtu.ui.mots.LECON_PETITS_MOTS
import io.github.jibrilfr.fahimtu.ui.theme.LocalCouleurs
import kotlin.math.roundToInt

/** Accueil (cahier des charges, §6) : progression, séance du jour, prochains nouveaux mots. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EcranAccueil() {
    val ctx = LocalContexte.current
    val cartes by ctx.progression.cartes.collectAsStateWithLifecycle()
    val joursActifs by ctx.progression.joursActifs.collectAsStateWithLifecycle()
    val lecons by ctx.progression.lecons.collectAsStateWithLifecycle()
    val reglages by ctx.reglages.reglages.collectAsStateWithLifecycle()
    val aujourdhui = ctx.aujourdhui()
    val parcours = remember(cartes, aujourdhui) { Parcours(ctx.base.mots, ctx.base.totalOccurrences, cartes, aujourdhui) }

    val couverture = parcours.couverture()
    val restants = parcours.restantsPourObjectif(reglages.objectif)
    val aReviser = remember(parcours) { parcours.aReviser().size }
    val apprisAujourdhui = parcours.apprisAujourdhui()
    val nouveauxDuJour = (reglages.rythme - apprisAujourdhui).coerceAtLeast(0)
    val file = remember(parcours) { parcours.fileNouveaux() }
    val serie = Parcours.serie(joursActifs, aujourdhui)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding()
            .padding(horizontal = 16.dp).padding(top = 16.dp, bottom = 128.dp)
    ) {
        // ---------------------------------------------------------------- en-tête
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(start = 4.dp)) {
                TitreEcran("Accueil")
                if (serie >= 2) {
                    Text("$serie jours de suite", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(onClick = { ctx.nav.ouvrir(Ecran.Reglages) }) { Icon(Icons.Outlined.Settings, "Réglages") }
        }
        Spacer(Modifier.height(16.dp))

        // ---------------------------------------------------------------- sons en cours de téléchargement
        val telechargements by ctx.telechargements.etats.collectAsStateWithLifecycle()
        val enCours = telechargements.filterKeys { it == "mots" || it == "alphabet" }.values.filter { it.enCours }
        if (enCours.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow).clickable { ctx.nav.ouvrir(Ecran.Telechargements) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                androidx.compose.material3.CircularProgressIndicator(
                    progress = { enCours.minOf { it.avancement } }, modifier = Modifier.size(20.dp), strokeWidth = 3.dp,
                )
                Spacer(Modifier.width(12.dp))
                Text("Téléchargement des sons… ${(enCours.minOf { it.avancement } * 100).roundToInt()} %",
                    style = MaterialTheme.typography.bodyMedium)
            }
        }

        // ---------------------------------------------------------------- séance du jour
        val rienAFaire = aReviser == 0 && nouveauxDuJour == 0
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(MaterialTheme.colorScheme.primary)
                .clickable { ctx.nav.ouvrir(Ecran.Seance(if (rienAFaire) TypeSeance.APPRENDRE else TypeSeance.TOUT)) }
                .padding(horizontal = 24.dp, vertical = 22.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (rienAFaire) "Séance terminée" else "Séance du jour",
                        style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        if (rienAFaire) "Encore 5 mots ?"
                        else buildString {
                            if (aReviser > 0) append("$aReviser à revoir")
                            if (aReviser > 0 && nouveauxDuJour > 0) append(" · ")
                            if (nouveauxDuJour > 0) append("$nouveauxDuJour nouveaux")
                            append(" · environ ${Parcours.dureeMinutes(aReviser, nouveauxDuJour)} min")
                        },
                        style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
                Box(
                    Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.onPrimary),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.AutoMirrored.Filled.ArrowForward, "Lancer", tint = MaterialTheme.colorScheme.primary) }
            }
        }
        if (!rienAFaire) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                if (aReviser > 0) TextButton(onClick = { ctx.nav.ouvrir(Ecran.Seance(TypeSeance.REVISER)) }) { Text("Seulement réviser") }
                if (aReviser > 0 && nouveauxDuJour > 0) Text("·", Modifier.align(Alignment.CenterVertically))
                if (nouveauxDuJour > 0) TextButton(onClick = { ctx.nav.ouvrir(Ecran.Seance(TypeSeance.APPRENDRE)) }) { Text("Seulement apprendre") }
            }
        } else {
            Spacer(Modifier.height(16.dp))
        }

        // ---------------------------------------------------------------- bilan du jour
        val revusAujourdhui = cartes.values.count { it.dernierJour == aujourdhui && it.vuLe != aujourdhui }
        if (revusAujourdhui + apprisAujourdhui > 0) {
            Text(
                "Aujourd'hui : " + listOfNotNull(
                    revusAujourdhui.takeIf { it > 0 }?.let { "$it revus" },
                    apprisAujourdhui.takeIf { it > 0 }?.let { "$it appris" },
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }

        // ---------------------------------------------------------------- première leçon
        if (LECON_PETITS_MOTS !in lecons) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.tertiaryContainer)
                    .clickable { ctx.nav.ouvrir(Ecran.LeconPetitsMots) }.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.School, null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Première leçon", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onTertiaryContainer)
                    Text("Les petits mots collés", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
                    Text("وَ et, بِ par, ال le… 3 minutes", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer)
                }
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
            }
            Spacer(Modifier.height(16.dp))
        }

        // ---------------------------------------------------------------- progression
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow)
                .clickable { ctx.nav.ouvrir(Ecran.MaProgression) }.padding(20.dp)
        ) {
            Text("Tu comprends", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.Bottom) {
                Text("${(couverture * 100).roundToInt()} %", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("des mots du Coran", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 6.dp))
            }
            Spacer(Modifier.height(12.dp))
            LinearWavyProgressIndicator(
                progress = { (couverture / (reglages.objectif / 100.0)).toFloat().coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(14.dp),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                if (restants > 0) "Objectif ${reglages.objectif} % : encore $restants mots" else "Objectif ${reglages.objectif} % atteint !",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(16.dp))

        // ---------------------------------------------------------------- prochains nouveaux mots
        Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp, start = 4.dp), verticalAlignment = Alignment.Bottom) {
            Text("Prochains nouveaux mots", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text("$apprisAujourdhui / ${reglages.rythme} aujourd'hui", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow)) {
            file.take(maxOf(nouveauxDuJour, 5)).forEach { m ->
                val garde = cartes[m.id]?.garde == true
                Row(
                    Modifier.fillMaxWidth().clickable { ctx.nav.ouvrir(Ecran.Fiche(m.id)) }.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.widthIn(min = 88.dp), contentAlignment = Alignment.Center) {
                        TexteArabe(m.arabe, taille = 24f, couleur = LocalCouleurs.current.nature(m.categorie))
                    }
                    Spacer(Modifier.width(12.dp))
                    // Le sens n'est pas dévoilé avant la séance : on le découvrira en l'apprenant.
                    Text("n° ${m.rang} · ${m.occurrences} fois dans le Coran", Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (garde) Icon(Icons.Filled.Bookmark, "Dans ma liste", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
