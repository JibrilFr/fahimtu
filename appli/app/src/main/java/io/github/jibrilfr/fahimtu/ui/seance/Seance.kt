package io.github.jibrilfr.fahimtu.ui.seance

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.donnees.Mot
import io.github.jibrilfr.fahimtu.donnees.Reference
import io.github.jibrilfr.fahimtu.rappel.Rappel
import io.github.jibrilfr.fahimtu.revision.Parcours
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import io.github.jibrilfr.fahimtu.ui.TypeSeance
import io.github.jibrilfr.fahimtu.ui.composants.LocalAffichage
import io.github.jibrilfr.fahimtu.ui.composants.TexteArabe
import io.github.jibrilfr.fahimtu.ui.mots.AideMemoire
import io.github.jibrilfr.fahimtu.ui.mots.BlocVerset
import io.github.jibrilfr.fahimtu.ui.theme.LocalCouleurs

@Composable
fun EcranSeance(type: TypeSeance) {
    val ctx = LocalContexte.current
    val etat = remember {
        val aujourdhui = ctx.aujourdhui()
        val parcours = Parcours(ctx.base.mots, ctx.base.totalOccurrences, ctx.progression.cartes.value, aujourdhui)
        val rythme = ctx.reglages.valeur.rythme
        val restant = (rythme - parcours.apprisAujourdhui()).coerceAtLeast(0)
        val revisions = if (type == TypeSeance.APPRENDRE) emptyList() else parcours.aReviser().map { it.id }
        val nouveaux = when (type) {
            TypeSeance.REVISER -> emptyList()
            // « Seulement apprendre » quand l'objectif du jour est atteint : « Encore 5 mots ».
            TypeSeance.APPRENDRE -> parcours.fileNouveaux().take(if (restant > 0) restant else 5).map { it.id }
            TypeSeance.TOUT -> parcours.fileNouveaux().take(restant).map { it.id }
        }
        EtatSeance(ctx, revisions, nouveaux)
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        // ---------------------------------------------------------------- barre du haut : fermer + avancement
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { ctx.nav.fermer() }) { Icon(Icons.Filled.Close, "Arrêter la séance") }
            val total = etat.totalCartes + etat.nouveauxTotal
            val fait = etat.cartesFaites + etat.nouveauxFaits
            Avancement(if (total == 0) 1f else fait / total.toFloat(), Modifier.weight(1f).padding(horizontal = 8.dp))
            Text(
                when (etat.etape) {
                    is Etape.Carte -> "Révision ${(etat.cartesFaites + 1).coerceAtMost(etat.totalCartes)} / ${etat.totalCartes}"
                    is Etape.Presentation, is Etape.Quiz -> "Nouveaux mots ${(etat.nouveauxFaits.toInt() + 1).coerceAtMost(etat.nouveauxTotal)} / ${etat.nouveauxTotal}"
                    Etape.Fin -> ""
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 12.dp),
            )
        }
        AnimatedContent(
            targetState = etat.etape,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) },
            modifier = Modifier.weight(1f),
            label = "etape",
        ) { e ->
            when (e) {
                is Etape.Carte -> key(e) { CarteRevision(e.motId, etat) }
                is Etape.Presentation -> Presentation(e, etat)
                is Etape.Quiz -> Quiz(e, etat)
                Etape.Fin -> Fin(etat)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Avancement(p: Float, modifier: Modifier) {
    val anime by animateFloatAsState(p, label = "avancement")
    LinearWavyProgressIndicator(progress = { anime }, modifier = modifier)
}

// ====================================================================== carte de révision

@Composable
private fun CarteRevision(motId: Int, etat: EtatSeance) {
    val ctx = LocalContexte.current
    val mot = ctx.base.mot(motId) ?: return
    var retournee by remember(motId) { mutableStateOf(false) }
    val rotation by animateFloatAsState(if (retournee) 180f else 0f, tween(420), label = "retournement")
    val carte = ctx.progression.carte(motId)
    val aujourdhui = ctx.aujourdhui()

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Box(
            Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp)
                .graphicsLayer { rotationY = rotation; cameraDistance = 14f * density }
                .clip(RoundedCornerShape(32.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, enabled = !retournee) {
                    retournee = true
                },
            contentAlignment = Alignment.Center,
        ) {
            if (rotation <= 90f) {
                // Recto : l'arabe seul. La phonétique n'apparaît jamais du côté question.
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    TexteArabe(mot.arabe, taille = 60f)
                    Spacer(Modifier.height(24.dp))
                    Text("Touche la carte pour voir la réponse", color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                Column(Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }) {
                    Verso(mot)
                }
            }
        }
        if (!retournee) {
            Button(onClick = { retournee = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp)) {
                Text("Voir la réponse", style = MaterialTheme.typography.titleMedium)
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BoutonReponse("Pas su", "tout à l'heure", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer,
                    Modifier.weight(1f)) { etat.repondreCarte(false) }
                val jours = carte.joursSiSu(aujourdhui)
                BoutonReponse("Su", if (jours <= 1) "demain" else "dans $jours jours",
                    LocalCouleurs.current.succes.copy(alpha = 0.22f), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f)) {
                    etat.repondreCarte(true)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                val garde = ctx.progression.cartes.collectAsStateWithLifecycle().value[motId]?.garde == true
                TextButton(onClick = { ctx.garder(motId) }) {
                    Icon(if (garde) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp)); Text(if (garde) "Gardé" else "Garder")
                }
                TextButton(onClick = { etat.connuPendantCarte() }) { Text("Je le connais déjà") }
            }
        }
    }
}

@Composable
private fun BoutonReponse(titre: String, detail: String, fond: Color, texte: Color, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(24.dp)).background(fond).clickable(onClick = onClick).padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(titre, style = MaterialTheme.typography.titleMedium, color = texte, fontWeight = FontWeight.SemiBold)
        Text(detail, style = MaterialTheme.typography.bodySmall, color = texte)
    }
}

/** Le dos d'une carte, et le cœur de la présentation d'un nouveau mot. */
@Composable
private fun ColumnScope.Verso(mot: Mot, enTete: String? = null) {
    val ctx = LocalContexte.current
    Column(
        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (enTete != null) Text(enTete, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        TexteArabe(mot.arabe, taille = 52f, couleur = LocalCouleurs.current.nature(mot.categorie))
        // La prononciation et le son, qui se joue tout seul quand la réponse apparaît.
        io.github.jibrilfr.fahimtu.ui.composants.Prononciation(mot, auto = true)
        Spacer(Modifier.height(8.dp))
        Text(mot.sens, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Text("${mot.occurrences} fois dans le Coran", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        mot.dejaConnuFr?.let { AideMemoire("Tu connais sûrement déjà ce mot : $it") }
        FormesDesModules(mot)
        Reference.lire(mot.exemple)?.let { ref ->
            Spacer(Modifier.height(16.dp))
            BlocVerset(ref, tailleArabe = 20f)
            // Ouvre le mot dans son verset (fiche en aperçu), sans quitter la séance.
            TextButton(onClick = { ctx.nav.ouvrir(io.github.jibrilfr.fahimtu.ui.Ecran.Fiche(mot.id, ref)) }) { Text("Voir le mot dans son verset") }
        }
    }
}

// ====================================================================== nouveaux mots : présentation

@Composable
private fun Presentation(e: Etape.Presentation, etat: EtatSeance) {
    val ctx = LocalContexte.current
    val mot = ctx.base.mot(e.motId) ?: return
    val garde = ctx.progression.cartes.collectAsStateWithLifecycle().value[e.motId]?.garde == true
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Column(Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(32.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)) {
            Verso(mot, enTete = "Nouveau mot · ${e.rangDansGroupe + 1} / ${e.tailleGroupe}")
        }
        // « Suivant » est l'action principale ; « Je le connais » et « Garder » restent discrets
        // (sauf pour les mots déjà connus en français, où « Je le connais » est mis en avant).
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            if (mot.dejaConnuFr != null) {
                FilledTonalButton(onClick = { etat.connuPendantPresentation() }) {
                    Icon(Icons.Outlined.CheckCircle, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Je le connais déjà", maxLines = 1)
                }
            } else {
                TextButton(onClick = { etat.connuPendantPresentation() }) { Text("Je le connais déjà", maxLines = 1) }
            }
            TextButton(onClick = { ctx.garder(e.motId) }) {
                Icon(if (garde) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp)); Text(if (garde) "Gardé" else "Garder")
            }
        }
        Button(onClick = { etat.suivantPresentation() }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp)) {
            Text(if (e.rangDansGroupe + 1 < e.tailleGroupe) "Suivant" else "Petit quiz", style = MaterialTheme.typography.titleMedium)
        }
    }
}

// ====================================================================== nouveaux mots : quiz

@Composable
private fun Quiz(e: Etape.Quiz, etat: EtatSeance) {
    val ctx = LocalContexte.current
    val mot = ctx.base.mot(e.question.motId) ?: return
    val affichage = LocalAffichage.current
    var choisi by remember(e) { mutableStateOf<Int?>(null) }
    val succes = LocalCouleurs.current.succes

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Petit quiz · ${e.numero} / ${e.total}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 16.dp))
            Spacer(Modifier.height(16.dp))
            TexteArabe(mot.arabe, taille = 56f)
            // La phonétique n'apparaît qu'avec la correction.
            if (choisi != null && affichage.phonetique) {
                Text(if (affichage.phonetiqueAcademique) mot.phonetiqueAcad else mot.phonetiqueFr,
                    style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(8.dp))
            Text("Que veut dire ce mot ?", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(20.dp))
            e.question.choix.forEach { c ->
                val estBon = c.id == mot.id
                val (fond, bord) = when {
                    choisi == null -> MaterialTheme.colorScheme.surfaceContainerLow to Color.Transparent
                    estBon -> succes.copy(alpha = 0.2f) to succes
                    c.id == choisi -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.5f) to Color.Transparent
                }
                Text(
                    c.sens,
                    Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(20.dp)).background(fond)
                        .border(2.dp, bord, RoundedCornerShape(20.dp))
                        .clickable(enabled = choisi == null) { choisi = c.id; etat.repondreQuiz(c.id) }
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
        if (choisi != null) {
            Button(onClick = { etat.suivantQuiz() }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp)) {
                Text(if (choisi == mot.id) "Bien joué !" else "Continuer", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

// ====================================================================== fin

@Composable
private fun Fin(etat: EtatSeance) {
    val ctx = LocalContexte.current
    val reglages by ctx.reglages.reglages.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        ctx.reglages.modifier { it.copy(rappelActif = ok, rappelPropose = true) }
        Rappel.programmer(context)
        ctx.message(if (ok) "Rappel activé" else "Sans autorisation, le rappel ne peut pas s'afficher")
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        TexteArabe("أَحْسَنْتَ", taille = 48f, couleur = MaterialTheme.colorScheme.primary)
        Text("Bravo !", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Text("Séance terminée", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(12.dp))
        val lignes = buildList {
            if (etat.bilanAppris > 0) add("${etat.bilanAppris} nouveaux mots")
            if (etat.bilanSus > 0) add("${etat.bilanSus} mots revus")
            if (etat.bilanPasSus > 0) add("${etat.bilanPasSus} à retravailler")
        }
        Text(if (lignes.isEmpty()) "Rien à réviser pour l'instant." else lignes.joinToString(" · "),
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Spacer(Modifier.height(32.dp))

        // Le rappel est proposé une seule fois, à la fin de la première séance.
        if (!reglages.rappelPropose) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.secondaryContainer).padding(20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.NotificationsActive, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    Spacer(Modifier.width(12.dp))
                    Text("Un rappel chaque jour ?", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
                Text(
                    "Il sonne à l'heure où tu fais tes séances (18 h au début), et jamais si ta séance du jour est faite.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        if (Build.VERSION.SDK_INT >= 33 && !Rappel.notificationsPermises(context)) {
                            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            ctx.reglages.modifier { it.copy(rappelActif = true, rappelPropose = true) }
                            Rappel.programmer(context)
                            ctx.message("Rappel activé")
                        }
                    }) { Text("Oui") }
                    TextButton(onClick = { ctx.reglages.modifier { it.copy(rappelPropose = true) } }) { Text("Non merci") }
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        // Les mots ratés, à revoir : chacun ouvre sa fiche.
        if (etat.rates.isNotEmpty()) {
            Text("À revoir", style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth())
            etat.rates.mapNotNull { ctx.base.mot(it) }.forEach { m ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { ctx.nav.ouvrir(io.github.jibrilfr.fahimtu.ui.Ecran.Fiche(m.id)) }
                        .padding(vertical = 6.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TexteArabe(m.arabe, taille = 24f, couleur = LocalCouleurs.current.nature(m.categorie), modifier = Modifier.width(96.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(m.sens, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(24.dp))
        }
        // Objectif du jour pas encore atteint : on propose de le terminer ; sinon « Encore 5 mots ? ».
        val restants = remember(etat.bilanAppris) {
            val aujourdhui = ctx.aujourdhui()
            (reglages.rythme - ctx.progression.cartes.value.values.count { !it.connu && it.vuLe == aujourdhui }).coerceAtLeast(0)
        }
        Button(onClick = { etat.encore(if (restants > 0) restants else 5) }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Text(if (restants > 0) "Continuer : $restants nouveaux mots" else "Encore 5 mots ?", style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = { ctx.nav.fermer() }, modifier = Modifier.fillMaxWidth()) { Text("Retour à l'accueil") }
    }
}

/**
 * Modules Pluriels et Formes des verbes (cahier des charges, §8) : avec le mot, ses formes les plus fréquentes
 * réellement présentes dans le Coran, pour les reconnaître en lisant.
 */
@Composable
fun FormesDesModules(mot: Mot) {
    val ctx = LocalContexte.current
    val reglages = ctx.reglages.valeur
    val formes = remember(mot.id, reglages.modulePluriels, reglages.moduleFormes) {
        val toutes = ctx.base.formes(mot.id).filter {
            io.github.jibrilfr.fahimtu.donnees.Recherche.normaliserArabe(it.forme) != io.github.jibrilfr.fahimtu.donnees.Recherche.normaliserArabe(mot.arabe)
        }
        when {
            reglages.modulePluriels && mot.categorie == io.github.jibrilfr.fahimtu.donnees.Categorie.NOM ->
                toutes.filter { it.description == "pluriel" }.take(2)
            reglages.moduleFormes && mot.categorie == io.github.jibrilfr.fahimtu.donnees.Categorie.VERBE ->
                toutes.distinctBy { it.description }.take(3)
            else -> emptyList()
        }
    }
    if (formes.isEmpty()) return
    Spacer(Modifier.height(12.dp))
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f))
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        formes.forEach { f ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                TexteArabe(f.forme, taille = 24f)
                Spacer(Modifier.width(12.dp))
                Text(io.github.jibrilfr.fahimtu.ui.jeux.etiquetteForme(f.description) + " · ${f.occurrences} fois",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
    }
}
