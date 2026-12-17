package io.github.jibrilfr.fahimtu.ui.seance

import android.Manifest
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
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.reminder.Reminder
import io.github.jibrilfr.fahimtu.review.LearningPath
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.SessionType
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.LocalDisplayOptions
import io.github.jibrilfr.fahimtu.ui.countLabel
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun EcranSeance(type: SessionType) {
    val ctx = LocalAppContext.current

    // Ce que la séance va contenir, calculé une fois en l'ouvrant.
    val plan = remember {
        val aujourdhui = ctx.today()
        val parcours = LearningPath(ctx.database.words, ctx.database.totalOccurrences, ctx.progress.cards.value, aujourdhui)
        val rythme = ctx.settings.current.pace
        val restant = (rythme - parcours.learnedToday()).coerceAtLeast(0)
        val revisions = if (type == SessionType.LEARN) emptyList() else parcours.dueWords().map { it.id }
        val nouveaux = when (type) {
            SessionType.REVIEW -> emptyList()

            // « Seulement apprendre » quand l'objectif du jour est atteint : « Encore 5 mots ».
            SessionType.LEARN -> parcours.newWordQueue().take(if (restant > 0) restant else 5).map { it.id }

            SessionType.ALL -> parcours.newWordQueue().take(restant).map { it.id }
        }
        revisions to nouveaux
    }

    // La leçon « Les petits mots collés » n'interrompt plus la séance : c'est une astuce à voir une fois,
    // proposée sur l'Accueil (décision du 17/12/2026).
    val etat = remember { EtatSeance(ctx, plan.first, plan.second) }

    // Quitter en plein groupe ferait perdre les mots présentés pas encore passés au quiz : on demande d'abord.
    var confirmerArret by remember { mutableStateOf(false) }
    val quitter: () -> Unit = {
        if (etat.aPerdre > 0) {
            confirmerArret = true
        } else {
            ctx.nav.close()
        }
    }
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
            confirmButton = {
                TextButton(onClick = {
                    confirmerArret = false
                    ctx.nav.close()
                }) { Text("Arrêter") }
            },
            dismissButton = { TextButton(onClick = { confirmerArret = false }) { Text("Continuer la séance") } }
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
                modifier = Modifier.padding(end = 12.dp)
            )
        }
        AnimatedContent(
            targetState = etat.etape,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) },
            modifier = Modifier.weight(1f),
            label = "etape"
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
internal fun Avancement(p: Float, modifier: Modifier = Modifier) {
    val anime by animateFloatAsState(p, label = "avancement")
    LinearWavyProgressIndicator(progress = { anime }, modifier = modifier)
}

// ====================================================================== carte de révision

@Composable
private fun CarteRevision(e: Etape.Carte, etat: EtatSeance) {
    val ctx = LocalAppContext.current
    val motId = e.motId
    // Le verset d'exemple de la séance (pas deux fois le même verset pour deux mots).
    val mot = ctx.database.word(motId)?.let { it.copy(example = etat.exemple(motId)) } ?: return
    var retournee by remember(motId) { mutableStateOf(false) }
    // Un appui trop rapide après le changement de carte (double appui sur « Su ») ne retourne pas la carte.
    val retourner: () -> Unit = {
        if (etat.peutRetourner(e)) {
            retournee = true
        }
    }
    val rotation by animateFloatAsState(if (retournee) 180f else 0f, tween(420), label = "retournement")
    val carte = ctx.progress.card(motId)
    val aujourdhui = ctx.today()
    val pastille = carte.status.label
    val neutre = MaterialTheme.colorScheme.onSurface

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Box(
            Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp)
                .graphicsLayer {
                    rotationY = rotation
                    cameraDistance = 14f * density
                }
                .clip(io.github.jibrilfr.fahimtu.ui.components.CardShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = !retournee,
                    onClickLabel = "Voir la réponse"
                ) { retourner() },
            contentAlignment = Alignment.Center
        ) {
            if (rotation <= 90f) {
                io.github.jibrilfr.fahimtu.ui.components.CardFront(
                    { ArabicText(mot.arabic, size = 72f, color = neutre, lineHeightFactor = 1.4f) },
                    "Touche la carte pour voir la réponse",
                    motId,
                    pastille
                )
            } else {
                Box(Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }) {
                    io.github.jibrilfr.fahimtu.ui.components.WordCardContent(
                        mot,
                        pastille,
                        onKnowAlready = { etat.connuPendantCarte(e) },
                        arabicColor = neutre
                    )
                }
            }
        }
        if (!retournee) {
            Button(onClick = retourner, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp)) {
                Text("Voir la réponse", style = MaterialTheme.typography.titleMedium)
            }
        } else {
            val jours = carte.daysIfKnown(aujourdhui)
            io.github.jibrilfr.fahimtu.ui.components.RecallButtons(
                "Revient tout à l’heure",
                if (jours <= 1) "Revient demain" else "Revient dans $jours jours",
                onDontKnow = { etat.repondreCarte(e, false) },
                onKnow = { etat.repondreCarte(e, true) },
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
    }
}

// ====================================================================== nouveaux mots : présentation

@Composable
private fun Presentation(e: Etape.Presentation, etat: EtatSeance) {
    val ctx = LocalAppContext.current
    val mot = ctx.database.word(e.motId)?.let { it.copy(example = etat.exemple(e.motId)) } ?: return
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        if (e.annonce != null) {
            Text(
                e.annonce,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            )
        }
        Box(
            Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp).clip(io.github.jibrilfr.fahimtu.ui.components.CardShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            io.github.jibrilfr.fahimtu.ui.components.WordCardContent(
                mot,
                "Nouveau mot",
                onKnowAlready = { etat.connuPendantPresentation(e) },
                arabicColor = MaterialTheme.colorScheme.onSurface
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
    val succes = LocalAppColors.current.success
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
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            texte,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f).padding(vertical = 2.dp),
            color = if (etat == EtatReponse.ETEINT) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
        )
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
    val couleur = if (juste) LocalAppColors.current.success else MaterialTheme.colorScheme.error
    Row(Modifier.fillMaxWidth().padding(top = 10.dp, start = 4.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(if (juste) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel, null, tint = couleur, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            if (juste) "Bonne réponse !" else "Pas tout à fait. C’était : « $bonneReponse »",
            style = MaterialTheme.typography.titleSmall
        )
    }
}

@Composable
private fun Quiz(e: Etape.Quiz, etat: EtatSeance) {
    val ctx = LocalAppContext.current
    val mot = ctx.database.word(e.question.motId) ?: return
    val affichage = LocalDisplayOptions.current
    var choisi by remember(e) { mutableStateOf<Int?>(null) }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "Petit quiz",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 16.dp)
            )
            Spacer(Modifier.height(16.dp))
            ArabicText(mot.arabic, size = 56f, color = MaterialTheme.colorScheme.onSurface)
            // La phonétique n'apparaît qu'avec la correction ; sa place est gardée pour que rien ne saute.
            if (affichage.phonetics) {
                Text(
                    if (affichage.academicPhonetics) mot.academicPhonetic else mot.frenchPhonetic,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.alpha(if (choisi != null) 1f else 0f)
                )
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
                ChoixReponse(c.meaning, etatChoix) { if (etat.repondreQuiz(e, c.id)) choisi = c.id }
            }
            choisi?.let { Verdict(it == mot.id, mot.meaning) }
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
    val ctx = LocalAppContext.current
    val reglages by ctx.settings.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        ctx.settings.update { it.copy(reminderEnabled = ok, reminderOffered = true) }
        Reminder.schedule(context)
        ctx.showMessage(if (ok) "Rappel activé" else "Sans autorisation, le rappel ne peut pas s’afficher")
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        ArabicText("أَحْسَنْتَ", size = 48f, color = MaterialTheme.colorScheme.primary)
        Text(
            "Bravo, séance terminée !",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
        val lignes = buildList {
            if (etat.bilanAppris > 0) add(countLabel(etat.bilanAppris, "nouveau mot", "nouveaux mots"))
            if (etat.bilanRevus > 0) add(countLabel(etat.bilanRevus, "mot revu", "mots revus"))
            if (etat.rates.isNotEmpty()) add("${etat.rates.size} à retravailler")
        }
        Text(
            if (lignes.isEmpty()) "Rien à réviser pour l’instant." else lignes.joinToString(" · "),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(32.dp))

        // Le rappel est proposé une seule fois, à la fin de la première séance.
        if (!reglages.reminderOffered) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.secondaryContainer).padding(
                    20.dp
                )
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.NotificationsActive, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "Un rappel chaque jour ?",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Text(
                    "Il sonne à l’heure où tu fais tes séances (18 h au début), et jamais si ta séance du jour est faite.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        if (Build.VERSION.SDK_INT >= 33 && !Reminder.notificationsAllowed(context)) {
                            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            ctx.settings.update { it.copy(reminderEnabled = true, reminderOffered = true) }
                            Reminder.schedule(context)
                            ctx.showMessage("Rappel activé")
                        }
                    }) { Text("Oui") }
                    TextButton(onClick = { ctx.settings.update { it.copy(reminderOffered = true) } }) { Text("Non merci") }
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        // Les mots ratés, à revoir : chacun ouvre sa fiche.
        if (etat.rates.isNotEmpty()) {
            Text("À revoir", style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth())
            Text(
                "Les mots ratés aujourd’hui. Ils reviendront vite en révision ; touche-en un pour revoir sa fiche.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
            )
            etat.rates.mapNotNull { ctx.database.word(it) }.forEach { m ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .clickable(onClickLabel = "Ouvrir la fiche") { ctx.nav.open(io.github.jibrilfr.fahimtu.ui.Screen.WordSheet(m.id)) }
                        .padding(vertical = 6.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ArabicText(m.arabic, size = 24f, modifier = Modifier.width(96.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(m.meaning, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(24.dp))
        }
        // Objectif du jour pas encore atteint : on propose de le terminer ; sinon « Encore 5 mots ? ».
        val restants = remember(etat.bilanAppris) {
            val aujourdhui = ctx.today()
            (reglages.pace - ctx.progress.cards.value.values.count { !it.alreadyKnown && it.seenOn == aujourdhui }).coerceAtLeast(0)
        }
        val resteDesMots = remember(etat.bilanAppris) { etat.resteDesMots() }
        if (resteDesMots) {
            Button(onClick = { etat.encore(if (restants > 0) restants else 5) }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Text(
                    if (restants > 0) "Continuer : ${countLabel(restants, "nouveau mot", "nouveaux mots")}" else "Encore 5 mots ?",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        } else {
            Text(
                "Tu as découvert tous les mots du parcours !",
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = { ctx.nav.close() }, modifier = Modifier.fillMaxWidth()) { Text("Retour à l’accueil") }
    }
}

/**
 * Modules Pluriels et Formes des verbes (cahier des charges, §8) : avec le mot, ses formes les plus fréquentes
 * réellement présentes dans le Coran, pour les reconnaître en lisant.
 */
@Composable
fun FormesDesModules(mot: Word) {
    val ctx = LocalAppContext.current
    val reglages = ctx.settings.current
    // Lecture de la base hors du fil principal.
    val formes by produceState(emptyList<io.github.jibrilfr.fahimtu.data.WordForm>(), mot.id, reglages.pluralsModule, reglages.formsModule) {
        if (!reglages.pluralsModule && !reglages.formsModule) return@produceState
        value = withContext(Dispatchers.IO) {
            val toutes = ctx.database.forms(mot.id).filter {
                io.github.jibrilfr.fahimtu.data.WordSearch.normalizeArabic(it.form) !=
                    io.github.jibrilfr.fahimtu.data.WordSearch.normalizeArabic(mot.arabic)
            }
            when {
                reglages.pluralsModule && mot.category == io.github.jibrilfr.fahimtu.data.Category.NOUN ->
                    toutes.filter { it.description == "pluriel" }.take(2)

                reglages.formsModule && mot.category == io.github.jibrilfr.fahimtu.data.Category.VERB ->
                    toutes.distinctBy { it.description }.take(3)

                else -> emptyList()
            }
        }
    }
    if (formes.isEmpty()) return
    Spacer(Modifier.height(12.dp))
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f))
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        formes.forEach { f ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                ArabicText(f.form, size = 24f)
                Spacer(Modifier.width(12.dp))
                Text(
                    io.github.jibrilfr.fahimtu.ui.jeux.etiquetteForme(f.description) + " · ${f.occurrences} fois",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}
