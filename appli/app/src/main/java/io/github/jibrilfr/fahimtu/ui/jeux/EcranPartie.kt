package io.github.jibrilfr.fahimtu.ui.jeux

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.jibrilfr.fahimtu.donnees.Mot
import io.github.jibrilfr.fahimtu.ui.Ecran
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import io.github.jibrilfr.fahimtu.ui.composants.TexteArabe
import io.github.jibrilfr.fahimtu.ui.theme.LocalCouleurs
import kotlin.random.Random

/** Une partie, du premier coup à l'écran de fin (score, mots ratés, Rejouer). */
@Composable
fun EcranPartie(jeu: TypeJeu, source: String, nombre: Int) {
    val ctx = LocalContexte.current
    val context = LocalContext.current
    var numeroPartie by remember { mutableIntStateOf(0) }
    var fin by remember { mutableStateOf<FinPartie?>(null) }
    var record by remember { mutableStateOf(false) }

    val f = fin
    if (f != null) {
        FinDePartie(jeu, f, record, rejouer = { fin = null; record = false; numeroPartie++ }, quitter = { ctx.nav.fermer() })
        return
    }
    // Chaque partie tire ses mots au hasard (graine différente à chaque « Rejouer »).
    val mots = remember(numeroPartie) {
        SourceMots.mots(source, ctx.base, ctx.progression.cartes.value).shuffled(Random(System.nanoTime()))
    }
    val hasard = remember(numeroPartie) { Random(System.nanoTime()) }
    val terminer: (FinPartie) -> Unit = { resultat ->
        Jeux.appliquer(ctx, resultat.resultats)
        record = resultat.valeurRecord?.let { Jeux.proposerRecord(context, jeu, it) } ?: false
        fin = resultat
    }
    val quitter = { ctx.nav.fermer() }
    when (jeu) {
        TypeJeu.CARTES -> JeuCartes(mots.take(nombre), terminer, quitter)
        TypeJeu.QUIZ, TypeJeu.CONTEXTE, TypeJeu.RACINES, TypeJeu.ECOUTE, TypeJeu.PLURIELS, TypeJeu.FORMES -> {
            // Les questions sont tirées une fois par partie (pas à chaque recomposition).
            val questions = remember(numeroPartie) {
                when (jeu) {
                    TypeJeu.QUIZ -> questionsQuiz(ctx.base, mots.take(nombre), hasard)
                    TypeJeu.CONTEXTE -> questionsContexte(ctx.base, mots.take(nombre), hasard)
                    TypeJeu.RACINES -> questionsRacines(ctx.base, mots, nombre, hasard)
                    TypeJeu.ECOUTE -> questionsEcoute(ctx.base, mots.filter { ctx.lecteur.fichierMot(it.id).exists() }.take(nombre), hasard)
                    TypeJeu.PLURIELS -> questionsPluriels(ctx.base, mots, nombre, hasard)
                    else -> questionsFormes(ctx.base, mots, nombre, hasard)
                }
            }
            JeuQcm(jeu, questions, terminer, quitter)
        }
        TypeJeu.PAIRES -> JeuPaires(mots, nombre, terminer, quitter)
        TypeJeu.SPRINT -> JeuSprint(mots, hasard, terminer, quitter)
    }
}

/** Le cadre commun : bouton fermer, avancement, titre du jeu. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CadreJeu(titre: String, avancement: Float?, quitter: () -> Unit, droite: String? = null, contenu: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = quitter) { Icon(Icons.Rounded.Close, "Arrêter la partie") }
            if (avancement != null) {
                val a by animateFloatAsState(avancement, label = "avancement")
                LinearWavyProgressIndicator(progress = { a }, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
            } else {
                Spacer(Modifier.weight(1f))
            }
            Text(droite ?: titre, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 12.dp))
        }
        Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp), content = contenu)
    }
}

/** Un choix de réponse : texte français ou mot arabe, coloré une fois la réponse donnée. */
@Composable
fun BoutonChoix(
    texte: String,
    arabe: Boolean,
    etat: EtatChoix,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val succes = LocalCouleurs.current.succes
    val (fond, bord) = when (etat) {
        EtatChoix.NEUTRE -> MaterialTheme.colorScheme.surfaceContainerLow to Color.Transparent
        EtatChoix.BON -> succes.copy(alpha = 0.2f) to succes
        EtatChoix.FAUX -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
        EtatChoix.ETEINT -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.5f) to Color.Transparent
    }
    Box(
        modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(20.dp)).background(fond)
            .border(2.dp, bord, RoundedCornerShape(20.dp))
            .clickable(enabled = etat == EtatChoix.NEUTRE, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = if (arabe) 6.dp else 16.dp),
        contentAlignment = if (arabe) Alignment.Center else Alignment.CenterStart,
    ) {
        if (arabe) TexteArabe(texte, taille = 30f) else Text(texte, style = MaterialTheme.typography.bodyLarge)
    }
}

enum class EtatChoix { NEUTRE, BON, FAUX, ETEINT }

@Composable
private fun FinDePartie(jeu: TypeJeu, fin: FinPartie, nouveauRecord: Boolean, rejouer: () -> Unit, quitter: () -> Unit) {
    val ctx = LocalContexte.current
    val rates = fin.resultats.filter { !it.reussi }.map { it.motId }.distinct().mapNotNull { ctx.base.mot(it) }
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(32.dp))
        Text(jeu.titre, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(fin.score, style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
        if (nouveauRecord) {
            Text("Nouveau record !", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.tertiary)
        }
        Spacer(Modifier.height(24.dp))
        if (rates.isNotEmpty()) {
            Text("À revoir", style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth())
            Text(
                "Ces mots reviendront plus tôt dans ta révision.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            )
            rates.forEach { m -> LigneRate(m) { ctx.nav.ouvrir(Ecran.Fiche(m.id)) } }
        } else if (fin.resultats.isNotEmpty()) {
            Text("Aucune erreur, bravo !", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(32.dp))
        Button(onClick = rejouer, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("Rejouer", style = MaterialTheme.typography.titleMedium) }
        TextButton(onClick = quitter, modifier = Modifier.fillMaxWidth()) { Text("Retour aux jeux") }
    }
}

@Composable
private fun LigneRate(m: Mot, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 8.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TexteArabe(m.arabe, taille = 26f, couleur = LocalCouleurs.current.nature(m.categorie), modifier = Modifier.width(96.dp))
        Text(m.sens, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    }
}
