package io.github.jibrilfr.fahimtu.ui.seance

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.donnees.Mot
import io.github.jibrilfr.fahimtu.rappel.Rappel
import io.github.jibrilfr.fahimtu.revision.Parcours
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import io.github.jibrilfr.fahimtu.ui.TypeSeance
import io.github.jibrilfr.fahimtu.ui.composants.LocalAffichage
import io.github.jibrilfr.fahimtu.ui.composants.TexteArabe
import io.github.jibrilfr.fahimtu.ui.mots.LECON_PETITS_MOTS
import io.github.jibrilfr.fahimtu.ui.nombre
import io.github.jibrilfr.fahimtu.ui.theme.LocalCouleurs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Où en est la leçon « Les petits mots collés » au début d'une séance. */
private enum class PhaseLecon { AUCUNE, INTRO, LECON }

/** « Plus tard » sur la leçon des petits mots : elle n'est plus proposée de la journée. */
private const val CLE_LECON_REPORTEE = "lecon_petits_mots_reportee_le"

@Composable
fun EcranSeance(type: TypeSeance) {
    val ctx = LocalContexte.current
    val prefs = remember { ctx.app.getSharedPreferences("seance", Context.MODE_PRIVATE) }

    // Ce que la séance va contenir, calculé une fois en l'ouvrant.
    val plan = remember {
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
        revisions to nouveaux
    }

    // La première séance propose d'abord la leçon « Les petits mots collés » (cahier des charges, §6) :
    // une petite transition, et on peut la remettre à plus tard.
    var phaseLecon by remember {
        val aujourdhui = ctx.aujourdhui()
        val proposer = plan.second.isNotEmpty() && LECON_PETITS_MOTS !in ctx.progression.lecons.value &&
            prefs.getLong(CLE_LECON_REPORTEE, Long.MIN_VALUE) != aujourdhui
        mutableStateOf(if (proposer) PhaseLecon.INTRO else PhaseLecon.AUCUNE)
    }
    val plusTard: () -> Unit = {
        prefs.edit().putLong(CLE_LECON_REPORTEE, ctx.aujourdhui()).apply()
        phaseLecon = PhaseLecon.AUCUNE
    }
    when (phaseLecon) {
        PhaseLecon.INTRO -> {
            IntroLecon(
                commencer = { phaseLecon = PhaseLecon.LECON },
                plusTard = plusTard,
                dejaConnue = {
                    ctx.progression.marquerLecon(LECON_PETITS_MOTS)
                    phaseLecon = PhaseLecon.AUCUNE
                },
            )
            return
        }
        PhaseLecon.LECON -> {
            io.github.jibrilfr.fahimtu.ui.mots.EcranLeconPetitsMots(
                surFin = { phaseLecon = PhaseLecon.AUCUNE },
                surPlusTard = plusTard,
            )
            return
        }
        PhaseLecon.AUCUNE -> Unit
    }

    val etat = remember { EtatSeance(ctx, plan.first, plan.second) }

    // Quitter en plein groupe ferait perdre les mots présentés pas encore passés au quiz : on demande d'abord.
    var confirmerArret by remember { mutableStateOf(false) }
    val quitter: () -> Unit = { if (etat.aPerdre > 0) { confirmerArret = true } else { ctx.nav.fermer() } }
    BackHandler(enabled = etat.aPerdre > 0) { confirmerArret = true }
    if (confirmerArret) {
        AlertDialog(
            onDismissRequest = { confirmerArret = false },
            title = { Text("Arrêter la séance ?") },
            text = {
                val n = etat.aPerdre
                val deja = etat.dejaEnregistres
                Text(
                    "Tu n’as pas encore fait le petit quiz sur ${if (n > 1) "les $n derniers mots" else "le dernier mot"} : " +
                        "${if (n > 1) "ils resteront" else "il restera"} à découvrir." +
                        when {
                            deja == 0 -> ""
                            deja == 1 -> " Le mot que tu as déjà fait est enregistré."
                            else -> " Les $deja mots que tu as déjà faits sont enregistrés."
                        }
                )
            },
            // Ordre Material : l'action qui confirme (« Arrêter ») à droite, « Continuer » à gauche.
            confirmButton = { TextButton(onClick = { confirmerArret = false; ctx.nav.fermer() }) { Text("Arrêter") } },
            dismissButton = { TextButton(onClick = { confirmerArret = false }) { Text("Continuer la séance") } },
        )
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        // ---------------------------------------------------------------- barre du haut : fermer + avancement
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = quitter) { Icon(Icons.Rounded.Close, "Arrêter la séance") }
            Avancement(etat.avancement, Modifier.weight(1f).padding(horizontal = 8.dp))
            // Un seul compteur, celui de ce qu'on fait en ce moment.
            Text(
                when (val e = etat.etape) {
                    is Etape.Carte -> "Révision ${(etat.cartesFaites + 1).coerceAtMost(etat.totalCartes)} / ${etat.totalCartes}"
                    is Etape.Presentation -> "Nouveau mot ${e.numero} / ${e.total}"
                    is Etape.Quiz -> "Question ${e.numero} / ${e.total}"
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
                is Etape.Carte -> key(e) { CarteRevision(e, etat) }
                is Etape.Presentation -> Presentation(e, etat)
                is Etape.Quiz -> Quiz(e, etat)
                Etape.Fin -> Fin(etat)
            }
        }
    }
}

/** La barre d'avancement du tour en cours. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun Avancement(p: Float, modifier: Modifier) {
    val anime by animateFloatAsState(p, label = "avancement")
    LinearWavyProgressIndicator(progress = { anime }, modifier = modifier)
}

// ====================================================================== transition avant la leçon des petits mots

@Composable
private fun IntroLecon(commencer: () -> Unit, plusTard: () -> Unit, dejaConnue: () -> Unit) {
    val ctx = LocalContexte.current
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
            IconButton(onClick = { ctx.nav.fermer() }) { Icon(Icons.Rounded.Close, "Fermer") }
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            TexteArabe(io.github.jibrilfr.fahimtu.donnees.BaseMots.formeCollee("وَ · بِ · ـهُ"), taille = 44f, couleur = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(16.dp))
            Text("Avant tes premiers mots", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Text(
                "En arabe, de petits mots se collent aux autres : « et », « par », « lui »… Tu les croiseras dans presque " +
                    "chaque verset. Une courte leçon (3 minutes environ) t’apprend à les reconnaître.",
                style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 8.dp)) {
            Button(onClick = commencer, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Text("Commencer la leçon", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = plusTard, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("Plus tard : aller à la séance")
            }
            TextButton(onClick = dejaConnue, modifier = Modifier.fillMaxWidth()) { Text("Je les connais déjà") }
        }
    }
}

// ====================================================================== carte de révision

@Composable
private fun CarteRevision(e: Etape.Carte, etat: EtatSeance) {
    val ctx = LocalContexte.current
    val motId = e.motId
    // Le verset d'exemple de la séance (pas deux fois le même verset pour deux mots).
    val mot = ctx.base.mot(motId)?.let { it.copy(exemple = etat.exemple(motId)) } ?: return
    var retournee by remember(motId) { mutableStateOf(false) }
    // Un appui trop rapide après le changement de carte (double appui sur « Su ») ne retourne pas la carte.
    val retourner: () -> Unit = { if (etat.peutRetourner(e)) { retournee = true } }
    val rotation by animateFloatAsState(if (retournee) 180f else 0f, tween(420), label = "retournement")
    val carte = ctx.progression.carte(motId)
    val aujourdhui = ctx.aujourdhui()
    val pastille = carte.statut.libelle
    val neutre = MaterialTheme.colorScheme.onSurface

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Box(
            Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp)
                .graphicsLayer { rotationY = rotation; cameraDistance = 14f * density }
                .clip(io.github.jibrilfr.fahimtu.ui.composants.FormeCarte)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() }, indication = null, enabled = !retournee,
                    onClickLabel = "Voir la réponse",
                ) { retourner() },
            contentAlignment = Alignment.Center,
        ) {
            if (rotation <= 90f) {
                io.github.jibrilfr.fahimtu.ui.composants.RectoCarte(
                    { TexteArabe(mot.arabe, taille = 72f, couleur = neutre, interligne = 1.4f) }, "Touche la carte pour voir la réponse", motId, pastille,
                )
            } else {
                Box(Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }) {
                    io.github.jibrilfr.fahimtu.ui.composants.ContenuCarteMot(
                        mot, pastille, connuDeja = { etat.connuPendantCarte(e) }, couleurArabe = neutre,
                    )
                }
            }
        }
        if (!retournee) {
            Button(onClick = retourner, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp)) {
                Text("Voir la réponse", style = MaterialTheme.typography.titleMedium)
            }
        } else {
            val jours = carte.joursSiSu(aujourdhui)
            io.github.jibrilfr.fahimtu.ui.composants.BoutonsSuPasSu(
                "Revient tout à l’heure", if (jours <= 1) "Revient demain" else "Revient dans $jours jours",
                pasSu = { etat.repondreCarte(e, false) }, su = { etat.repondreCarte(e, true) },
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
    }
}

// ====================================================================== nouveaux mots : présentation

@Composable
private fun Presentation(e: Etape.Presentation, etat: EtatSeance) {
    val ctx = LocalContexte.current
    val mot = ctx.base.mot(e.motId)?.let { it.copy(exemple = etat.exemple(e.motId)) } ?: return
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        if (e.annonce != null) {
            Text(e.annonce, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
        }
        Box(
            Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp).clip(io.github.jibrilfr.fahimtu.ui.composants.FormeCarte)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            io.github.jibrilfr.fahimtu.ui.composants.ContenuCarteMot(
                mot, "Nouveau mot", connuDeja = { etat.connuPendantPresentation(e) },
                couleurArabe = MaterialTheme.colorScheme.onSurface,
            )
        }
        Button(onClick = { etat.suivantPresentation(e) }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp)) {
            Text(if (e.dernierDuGroupe) "Passer au quiz" else "Suivant", style = MaterialTheme.typography.titleMedium)
        }
    }
}

// ====================================================================== nouveaux mots : quiz

/** État d'un choix de réponse, une fois la réponse donnée. */
enum class EtatReponse { NEUTRE, BON, FAUX, ETEINT }

/**
 * Un choix de réponse du quiz (séance, leçon des petits mots). Juste ou faux se lit aussi sans la couleur :
 * une coche ou une croix, et un libellé pour les lecteurs d'écran. Le rouge reste doux, même en sombre.
 */
@Composable
fun ChoixReponse(texte: String, etat: EtatReponse, onClick: () -> Unit) {
    val succes = LocalCouleurs.current.succes
    val erreur = MaterialTheme.colorScheme.error
    val (fond, bord) = when (etat) {
        EtatReponse.NEUTRE -> MaterialTheme.colorScheme.surfaceContainerLow to Color.Transparent
        EtatReponse.BON -> succes.copy(alpha = 0.16f) to succes
        EtatReponse.FAUX -> erreur.copy(alpha = 0.10f) to erreur.copy(alpha = 0.6f)
        EtatReponse.ETEINT -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.5f) to Color.Transparent
    }
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(20.dp)).background(fond)
            .border(2.dp, bord, RoundedCornerShape(20.dp))
            .clickable(enabled = etat == EtatReponse.NEUTRE, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(texte, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f).padding(vertical = 2.dp),
            color = if (etat == EtatReponse.ETEINT) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
        when (etat) {
            EtatReponse.BON -> Icon(Icons.Rounded.CheckCircle, "Bonne réponse", tint = succes, modifier = Modifier.size(22.dp))
            EtatReponse.FAUX -> Icon(Icons.Rounded.Cancel, "Ta réponse, fausse", tint = erreur, modifier = Modifier.size(22.dp))
            else -> Unit
        }
    }
}

/** Sous les choix : « Bonne réponse ! » ou « Pas tout à fait. C'était : … », avec une icône. */
@Composable
fun Verdict(juste: Boolean, bonneReponse: String) {
    val couleur = if (juste) LocalCouleurs.current.succes else MaterialTheme.colorScheme.error
    Row(Modifier.fillMaxWidth().padding(top = 10.dp, start = 4.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(if (juste) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel, null, tint = couleur, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            if (juste) "Bonne réponse !" else "Pas tout à fait. C’était : « $bonneReponse »",
            style = MaterialTheme.typography.titleSmall,
        )
    }
}

@Composable
private fun Quiz(e: Etape.Quiz, etat: EtatSeance) {
    val ctx = LocalContexte.current
    val mot = ctx.base.mot(e.question.motId) ?: return
    val affichage = LocalAffichage.current
    var choisi by remember(e) { mutableStateOf<Int?>(null) }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Petit quiz", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 16.dp))
            Spacer(Modifier.height(16.dp))
            TexteArabe(mot.arabe, taille = 56f, couleur = MaterialTheme.colorScheme.onSurface)
            // La phonétique n'apparaît qu'avec la correction ; sa place est gardée pour que rien ne saute.
            if (affichage.phonetique) {
                Text(if (affichage.phonetiqueAcademique) mot.phonetiqueAcad else mot.phonetiqueFr,
                    style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.alpha(if (choisi != null) 1f else 0f))
            }
            Spacer(Modifier.height(8.dp))
            Text("Que veut dire ce mot ?", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(20.dp))
            e.question.choix.forEach { c ->
                val etatChoix = when {
                    choisi == null -> EtatReponse.NEUTRE
                    c.id == mot.id -> EtatReponse.BON
                    c.id == choisi -> EtatReponse.FAUX
                    else -> EtatReponse.ETEINT
                }
                ChoixReponse(c.sens, etatChoix) { if (etat.repondreQuiz(e, c.id)) choisi = c.id }
            }
            choisi?.let { Verdict(it == mot.id, mot.sens) }
            Spacer(Modifier.height(12.dp))
        }
        if (choisi != null) {
            Button(onClick = { etat.suivantQuiz(e) }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp)) {
                Text("Suivant", style = MaterialTheme.typography.titleMedium)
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
        ctx.message(if (ok) "Rappel activé" else "Sans autorisation, le rappel ne peut pas s’afficher")
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        TexteArabe("أَحْسَنْتَ", taille = 48f, couleur = MaterialTheme.colorScheme.primary)
        Text("Bravo, séance terminée !", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        val lignes = buildList {
            if (etat.bilanAppris > 0) add(nombre(etat.bilanAppris, "nouveau mot", "nouveaux mots"))
            if (etat.bilanRevus > 0) add(nombre(etat.bilanRevus, "mot revu", "mots revus"))
            if (etat.rates.isNotEmpty()) add("${etat.rates.size} à retravailler")
        }
        Text(if (lignes.isEmpty()) "Rien à réviser pour l’instant." else lignes.joinToString(" · "),
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Spacer(Modifier.height(32.dp))

        // Le rappel est proposé une seule fois, à la fin de la première séance.
        if (!reglages.rappelPropose) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.secondaryContainer).padding(20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.NotificationsActive, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    Spacer(Modifier.width(12.dp))
                    Text("Un rappel chaque jour ?", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
                Text(
                    "Il sonne à l’heure où tu fais tes séances (18 h au début), et jamais si ta séance du jour est faite.",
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
            Text(
                "Les mots ratés aujourd’hui. Ils reviendront vite en révision ; touche-en un pour revoir sa fiche.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
            )
            etat.rates.mapNotNull { ctx.base.mot(it) }.forEach { m ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .clickable(onClickLabel = "Ouvrir la fiche") { ctx.nav.ouvrir(io.github.jibrilfr.fahimtu.ui.Ecran.Fiche(m.id)) }
                        .padding(vertical = 6.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TexteArabe(m.arabe, taille = 24f, modifier = Modifier.width(96.dp))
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
        val resteDesMots = remember(etat.bilanAppris) { etat.resteDesMots() }
        if (resteDesMots) {
            Button(onClick = { etat.encore(if (restants > 0) restants else 5) }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Text(
                    if (restants > 0) "Continuer : ${nombre(restants, "nouveau mot", "nouveaux mots")}" else "Encore 5 mots ?",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        } else {
            Text("Tu as découvert tous les mots du parcours !", style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = { ctx.nav.fermer() }, modifier = Modifier.fillMaxWidth()) { Text("Retour à l’accueil") }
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
    // Lecture de la base hors du fil principal.
    val formes by produceState(emptyList<io.github.jibrilfr.fahimtu.donnees.Forme>(), mot.id, reglages.modulePluriels, reglages.moduleFormes) {
        if (!reglages.modulePluriels && !reglages.moduleFormes) return@produceState
        value = withContext(Dispatchers.IO) {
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
