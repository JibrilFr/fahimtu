package io.github.jibrilfr.fahimtu.ui.jeux

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.review.ReviewCard
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.LocalDisplayOptions
import io.github.jibrilfr.fahimtu.ui.components.SoundCircle
import io.github.jibrilfr.fahimtu.ui.components.SoundState
import io.github.jibrilfr.fahimtu.ui.components.soundState
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Une partie, du premier coup à l'écran de fin (score, mots ratés, Rejouer).
 * Chaque réponse est enregistrée tout de suite ([noter]) : quitter en cours de route ne fait rien perdre.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EcranPartie(jeu: TypeJeu, source: String, nombre: Int) {
    val ctx = LocalAppContext.current
    val context = LocalContext.current
    var numeroPartie by remember { mutableIntStateOf(0) }
    var fin by remember { mutableStateOf<FinPartie?>(null) }
    var record by remember { mutableStateOf<Record?>(null) }
    var confirmer by remember { mutableStateOf(false) }
    // Les cartes avant la partie : pour savoir quels mots ratés reviendront vraiment plus tôt en révision.
    val avant = remember(numeroPartie) { ctx.progress.cards.value }
    val reponses = remember(numeroPartie) { mutableStateListOf<Resultat>() }

    // Quitter : si des réponses ont déjà été données, on demande d'abord.
    val quitter: () -> Unit = {
        if (reponses.isNotEmpty()) {
            confirmer = true
        } else {
            ctx.nav.close()
        }
    }
    BackHandler(enabled = fin == null && ctx.nav.stack.lastOrNull() is Screen.Game) { quitter() }
    if (confirmer) {
        AlertDialog(
            onDismissRequest = { confirmer = false },
            title = { Text("Arrêter la partie ?") },
            text = { Text("Tes réponses déjà données sont gardées, mais le score de cette partie ne sera pas compté.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmer = false
                    ctx.nav.close()
                }) { Text("Arrêter") }
            },
            dismissButton = { TextButton(onClick = { confirmer = false }) { Text("Continuer à jouer") } }
        )
    }

    val f = fin
    if (f != null) {
        FinDePartie(jeu, f, record, avant, rejouer = {
            fin = null
            record = null
            numeroPartie++
        }, quitter = { ctx.nav.close() })
        return
    }
    // Chaque partie tire ses mots au hasard (graine différente à chaque « Rejouer »). Les mots et les questions
    // sont préparés hors du fil principal, pendant un court chargement : pas d'à-coup au début de la partie.
    val hasard = remember(numeroPartie) { Random(System.nanoTime()) }
    val preparation by produceState<Preparation?>(null, numeroPartie) {
        value = null
        value = withContext(Dispatchers.Default) {
            val mots = SourceMots.tirage(source, SourceMots.mots(source, ctx.database, avant), hasard)
            val questions = when (jeu) {
                TypeJeu.QUIZ -> questionsQuiz(ctx.database, mots.take(nombre), hasard)
                TypeJeu.CONTEXTE -> questionsContexte(ctx.database, mots.take(nombre), hasard)
                TypeJeu.RACINES -> questionsRacines(ctx.database, mots, nombre, hasard)
                TypeJeu.ECOUTE -> questionsEcoute(ctx.database, mots.filter { ctx.player.wordFile(it.id).exists() }.take(nombre), hasard)
                TypeJeu.PLURIELS -> questionsPluriels(ctx.database, mots, nombre, hasard)
                TypeJeu.FORMES -> questionsFormes(ctx.database, mots, nombre, hasard)
                TypeJeu.CARTES, TypeJeu.PAIRES, TypeJeu.SPRINT -> emptyList()
            }
            Preparation(numeroPartie, mots, questions)
        }
    }
    val p = preparation?.takeIf { it.numeroPartie == numeroPartie }
    if (p == null) {
        // Le temps de tirer les mots et les questions (un instant) : le cadre du jeu, et un indicateur seulement si
        // ça dure (pas de clignotement quand c'est immédiat).
        CadreJeu(jeu.titre, null, quitter) {
            var indicateur by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                delay(200)
                indicateur = true
            }
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { if (indicateur) LoadingIndicator() }
        }
        return
    }
    val mots = p.mots
    val noter: (Resultat) -> Unit = { r ->
        reponses.add(r)
        Jeux.appliquer(ctx, listOf(r))
    }
    val terminer: (FinPartie) -> Unit = { resultat ->
        record = resultat.valeurRecord?.let { Jeux.proposerRecord(context, jeu, it, resultat.tailleRecord) }
        fin = resultat
    }
    when (jeu) {
        TypeJeu.CARTES -> JeuCartes(mots.take(nombre), noter, terminer, quitter)

        // Les questions sont tirées une fois par partie (pas à chaque recomposition).
        TypeJeu.QUIZ, TypeJeu.CONTEXTE, TypeJeu.RACINES, TypeJeu.ECOUTE, TypeJeu.PLURIELS, TypeJeu.FORMES ->
            key(numeroPartie) { JeuQcm(jeu, p.questions, noter, terminer, quitter) }

        TypeJeu.PAIRES -> JeuPaires(mots, nombre, confirmer, noter, terminer, quitter)

        TypeJeu.SPRINT -> JeuSprint(mots, hasard, confirmer, noter, terminer, quitter)
    }
}

/** Les mots et les questions d'une partie, préparés hors du fil principal. */
private class Preparation(val numeroPartie: Int, val mots: List<Word>, val questions: List<Qcm>)

/**
 * Un chrono en millisecondes qui ne tourne que quand l'appli est au premier plan et que la partie n'est pas
 * [enPause] (par exemple pendant « Arrêter la partie ? »).
 */
@Composable
fun rememberChrono(enPause: Boolean): State<Long> {
    val ecoule = remember { mutableLongStateOf(0L) }
    val pause by rememberUpdatedState(enPause)
    val cycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(cycle) {
        cycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var dernier = SystemClock.elapsedRealtime()
            while (true) {
                delay(100)
                val t = SystemClock.elapsedRealtime()
                if (!pause) ecoule.longValue += t - dernier
                dernier = t
            }
        }
    }
    return ecoule
}

/** Le cadre commun : bouton fermer, nom du jeu, avancement, et une info à droite (compteur, chrono). */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CadreJeu(titre: String, avancement: Float?, quitter: () -> Unit, droite: String? = null, contenu: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = quitter) { Icon(Icons.Rounded.Close, "Arrêter la partie") }
            Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                Text(titre, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                if (avancement != null) {
                    val a by animateFloatAsState(avancement, label = "avancement")
                    LinearWavyProgressIndicator(progress = { a }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                }
            }
            if (droite != null) {
                Text(
                    droite,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 12.dp)
                )
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp), content = contenu)
    }
}

/** Une partie impossible (pas assez de mots) : on le dit, plutôt qu'un écran vide. */
@Composable
fun PartieVide(titre: String, quitter: () -> Unit) {
    CadreJeu(titre, null, quitter) {
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                "Pas assez de mots pour ce jeu avec ce choix. Choisis d’autres mots dans l’onglet Jeux.",
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(24.dp)
            )
            Button(onClick = quitter) { Text("Retour aux jeux") }
        }
    }
}

/**
 * Un choix de réponse : texte français ou mot arabe, coloré une fois la réponse donnée, avec une icône ✓ ou ✗
 * (la couleur ne suffit pas). [sousTexte] : la phonétique sous un mot arabe ; [fin] : un bouton à droite (le son).
 */
@Composable
fun BoutonChoix(
    texte: String,
    arabe: Boolean,
    etat: EtatChoix,
    modifier: Modifier = Modifier,
    sousTexte: String? = null,
    fin: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val succes = LocalAppColors.current.success
    val c = MaterialTheme.colorScheme
    val (fond, bord) = when (etat) {
        EtatChoix.NEUTRE -> c.surfaceContainerHigh to Color.Transparent
        EtatChoix.BON -> succes.copy(alpha = 0.18f) to succes
        EtatChoix.FAUX -> c.error.copy(alpha = 0.14f) to c.error
        EtatChoix.ETEINT -> c.surfaceContainerHigh.copy(alpha = 0.5f) to Color.Transparent
    }
    Row(
        modifier.fillMaxWidth().padding(vertical = 5.dp).heightIn(min = 56.dp).clip(RoundedCornerShape(20.dp)).background(fond)
            .border(2.dp, bord, RoundedCornerShape(20.dp))
            .clickable(enabled = etat == EtatChoix.NEUTRE, onClick = onClick)
            .padding(
                start = 20.dp,
                end = if (fin != null) 8.dp else 16.dp,
                top = if (arabe) 4.dp else 14.dp,
                bottom = if (arabe) 4.dp else 14.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), horizontalAlignment = if (arabe) Alignment.CenterHorizontally else Alignment.Start) {
            if (arabe) ArabicText(texte, size = 30f, lineHeightFactor = 1.6f) else Text(texte, style = MaterialTheme.typography.bodyLarge)
            if (sousTexte != null) {
                Text(sousTexte, style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        }
        when (etat) {
            EtatChoix.BON -> Icon(Icons.Rounded.CheckCircle, "Bonne réponse", tint = succes, modifier = Modifier.padding(start = 8.dp))
            EtatChoix.FAUX -> Icon(Icons.Rounded.Cancel, "Ta réponse, fausse", tint = c.error, modifier = Modifier.padding(start = 8.dp))
            else -> Unit
        }
        fin?.invoke()
    }
}

enum class EtatChoix { NEUTRE, BON, FAUX, ETEINT }

/** Le message sous les choix une fois la réponse donnée : ✓ ou ✗ et une phrase (la couleur ne suffit pas). */
@Composable
fun MessageReponse(bon: Boolean, texte: String, modifier: Modifier = Modifier) {
    val couleur = if (bon) LocalAppColors.current.success else MaterialTheme.colorScheme.error
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(if (bon) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel, null, tint = couleur, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        Text(texte, style = MaterialTheme.typography.titleSmall, maxLines = 2)
    }
}

@Composable
private fun FinDePartie(
    jeu: TypeJeu,
    fin: FinPartie,
    record: Record?,
    avant: Map<Int, ReviewCard>,
    rejouer: () -> Unit,
    quitter: () -> Unit
) {
    val ctx = LocalAppContext.current
    val rates = fin.resultats.filter { !it.reussi }.map { it.motId }.distinct().mapNotNull { ctx.database.word(it) }
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))
        Text(jeu.titre, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            fin.score,
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )
        if (fin.detail != null) {
            Text(
                fin.detail,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        when (record) {
            Record.NOUVEAU -> Text(
                "Nouveau record !",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.padding(top = 8.dp)
            )

            Record.PREMIER -> Text(
                "Ton premier record : à battre la prochaine fois !",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.tertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp)
            )

            null -> Unit
        }
        if (rates.isEmpty() && fin.resultats.isNotEmpty()) {
            Text(
                "Aucune erreur, bravo !",
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp)
            )
        }
        // Les boutons tout de suite sous le score : pas besoin de faire défiler la liste des mots ratés.
        Spacer(Modifier.height(24.dp))
        Button(onClick = rejouer, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Text("Rejouer", style = MaterialTheme.typography.titleMedium)
        }
        OutlinedButton(onClick = quitter, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(top = 8.dp)) {
            Text("Retour aux jeux")
        }
        if (rates.isNotEmpty()) {
            Spacer(Modifier.height(24.dp))
            Text("À revoir", style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth())
            // Seuls les mots déjà en révision (ou gardés) reviennent plus tôt ; les autres n'ont pas encore été appris.
            val enRevision = rates.count { Jeux.revientPlusTot(avant[it.id]) }
            Text(
                when {
                    enRevision == rates.size && rates.size == 1 -> "Ce mot reviendra plus tôt dans ta révision. Touche-le pour revoir sa fiche."
                    enRevision == rates.size -> "Ces mots reviendront plus tôt dans ta révision. Touche un mot pour revoir sa fiche."
                    enRevision == 0 -> "Touche un mot pour revoir sa fiche."
                    else -> "Ceux que tu as déjà appris reviendront plus tôt dans ta révision. Touche un mot pour revoir sa fiche."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            )
            rates.forEach { m -> LigneRate(m) { ctx.nav.open(Screen.WordSheet(m.id)) } }
        }
    }
}

/** Un mot raté : l'arabe, son sens, sa prononciation et, si le pack est là, son son. */
@Composable
private fun LigneRate(m: Word, onClick: () -> Unit) {
    val ctx = LocalAppContext.current
    val affichage = LocalDisplayOptions.current
    val revision by ctx.downloads.diskVersion.collectAsStateWithLifecycle()
    val son = remember(m.id, revision) { ctx.soundState(m.id) == SoundState.AVAILABLE }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 8.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ArabicText(m.arabic, size = 26f, color = LocalAppColors.current.categoryColor(m.category), modifier = Modifier.width(96.dp))
        Column(Modifier.weight(1f)) {
            Text(m.meaning, style = MaterialTheme.typography.bodyLarge)
            if (affichage.phonetics) {
                Text(
                    if (affichage.academicPhonetics) m.academicPhonetic else m.frenchPhonetic,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (son) SoundCircle({ ctx.playWord(m.id) }, "Écouter ${m.meaning}")
    }
}
