package io.github.jibrilfr.fahimtu.ui.jeux

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.donnees.BaseMots
import io.github.jibrilfr.fahimtu.donnees.Mot
import io.github.jibrilfr.fahimtu.donnees.Reference
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import io.github.jibrilfr.fahimtu.ui.composants.BoutonSon
import io.github.jibrilfr.fahimtu.ui.composants.EtatSon
import io.github.jibrilfr.fahimtu.ui.composants.LocalAffichage
import io.github.jibrilfr.fahimtu.ui.composants.Prononciation
import io.github.jibrilfr.fahimtu.ui.composants.TexteArabe
import io.github.jibrilfr.fahimtu.ui.composants.etatSon
import io.github.jibrilfr.fahimtu.ui.mots.BlocVerset
import io.github.jibrilfr.fahimtu.ui.mots.chargerVerset
import kotlin.random.Random

/** Ce que montre une question. */
sealed interface Enonce {
    data class Arabe(val texte: String) : Enonce
    data class Francais(val texte: String) : Enonce
    data class Phonetique(val mot: Mot) : Enonce
    data class Verset(val reference: Reference) : Enonce
    data class Son(val motId: Int) : Enonce
}

/**
 * Une question à 4 choix. [apres] : une précision affichée avec la correction.
 * [choixMots] : pour des choix en arabe, le mot de chaque choix (sa phonétique et son son).
 */
data class Qcm(
    val motId: Int,
    val consigne: String,
    val enonce: Enonce,
    val choix: List<String>,
    val choixArabes: Boolean,
    val bon: Int,
    val apres: String? = null,
    val choixMots: List<Int>? = null,
)

/**
 * Moteur commun des jeux à 4 choix : Quiz, Mot en contexte, Racines, Écoute, Pluriels, Formes.
 * Rien ne bouge au-dessus des choix après la réponse : la correction vient dessous, et le bouton Suivant
 * a sa place réservée dès le départ (grisé tant qu'on n'a pas répondu).
 */
@Composable
fun JeuQcm(jeu: TypeJeu, questions: List<Qcm>, noter: (Resultat) -> Unit, terminer: (FinPartie) -> Unit, quitter: () -> Unit) {
    val ctx = LocalContexte.current
    val affichage = LocalAffichage.current
    val retour = LocalHapticFeedback.current
    var index by remember(questions) { mutableIntStateOf(0) }
    var choisi by remember(questions) { mutableStateOf<Int?>(null) }
    val resultats = remember(questions) { mutableStateListOf<Resultat>() }
    val revision by ctx.telechargements.revision.collectAsStateWithLifecycle()

    if (questions.isEmpty()) {
        PartieVide(jeu.titre, quitter)
        return
    }
    val q = questions[index]
    val mot = ctx.base.mot(q.motId)
    // Chaque question repart du haut.
    val defilement = remember(questions, index) { ScrollState(0) }
    // Les choix en arabe : leur phonétique (selon le réglage) et, si le pack est là, leur son.
    val motsChoix = remember(q) { q.choixMots?.map { ctx.base.mot(it) } }
    val sonsChoix = remember(q, revision) { q.choixMots?.map { ctx.etatSon(it) == EtatSon.DISPONIBLE } }
    val avancement = (index + if (choisi != null) 1 else 0) / questions.size.toFloat()

    CadreJeu(jeu.titre, avancement, quitter, droite = "${index + 1} / ${questions.size}") {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(defilement), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(12.dp))
            when (val e = q.enonce) {
                is Enonce.Arabe -> TexteArabe(e.texte, taille = 56f)
                is Enonce.Francais -> Text(e.texte, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 16.dp))
                is Enonce.Phonetique -> Text(
                    if (affichage.phonetiqueAcademique) e.mot.phonetiqueAcad else e.mot.phonetiqueFr,
                    style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(vertical = 16.dp),
                )
                // La traduction du verset ne vient qu'avec la correction, sous les choix (sinon tout descendrait).
                is Enonce.Verset -> BlocVerset(e.reference, tailleArabe = 24f, avecTraduction = false)
                is Enonce.Son -> {
                    LaunchedEffect(index) { ctx.jouerMot(e.motId) }
                    FilledTonalIconButton(onClick = { ctx.jouerMot(e.motId) }, modifier = Modifier.size(96.dp).padding(8.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, "Réécouter", Modifier.size(40.dp))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(q.consigne, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            q.choix.forEachIndexed { i, texte ->
                val etat = when {
                    choisi == null -> EtatChoix.NEUTRE
                    i == q.bon -> EtatChoix.BON
                    i == choisi -> EtatChoix.FAUX
                    else -> EtatChoix.ETEINT
                }
                val motChoix = motsChoix?.getOrNull(i)
                val phonetique = motChoix?.takeIf { affichage.phonetique }
                    ?.let { if (affichage.phonetiqueAcademique) it.phonetiqueAcad else it.phonetiqueFr }
                val son = sonsChoix?.getOrNull(i) == true && motChoix != null
                BoutonChoix(
                    texte, q.choixArabes, etat, sousTexte = phonetique,
                    fin = if (son) {
                        { IconButton(onClick = { ctx.jouerMot(motChoix.id) }) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, "Écouter ce choix", tint = MaterialTheme.colorScheme.primary)
                        } }
                    } else null,
                ) {
                    choisi = i
                    retour.performHapticFeedback(if (i == q.bon) HapticFeedbackType.Confirm else HapticFeedbackType.Reject)
                    val r = Resultat(q.motId, i == q.bon)
                    resultats.add(r)
                    noter(r)
                }
            }
            // La correction, sous les choix : le mot, sa prononciation (avec le son) et son sens. Elle défile
            // jusque sous les yeux dès qu'elle apparaît (sinon elle reste sous le bord de l'écran).
            if (choisi != null && mot != null) {
                val voir = remember(q) { BringIntoViewRequester() }
                Correction(q, mot, Modifier.bringIntoViewRequester(voir))
                LaunchedEffect(q) {
                    // Une image le temps que la correction (et la traduction du verset) prenne sa place.
                    withFrameNanos { }
                    delay(150)
                    voir.bringIntoView()
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        // En bas : le message (✓ ou ✗) et le bouton Suivant, à une place fixe.
        val c = choisi
        Column(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp)) {
            Column(Modifier.fillMaxWidth().heightIn(min = 30.dp)) {
                if (c != null) {
                    val bon = c == q.bon
                    MessageReponse(
                        bon,
                        when {
                            bon -> "Bien joué !"
                            q.choixArabes -> "Raté : la bonne réponse est marquée en vert"
                            else -> "Raté : c'était « ${q.choix[q.bon]} »"
                        },
                    )
                }
            }
            Button(
                onClick = {
                    if (index + 1 < questions.size) { index++; choisi = null }
                    else terminer(
                        FinPartie(resultats.toList(), "${resultats.count { it.reussi }} / ${questions.size}", detail = "bonnes réponses")
                    )
                },
                enabled = c != null,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(top = 4.dp),
            ) { Text(if (index + 1 < questions.size) "Suivant" else "Voir le résultat", style = MaterialTheme.typography.titleMedium) }
        }
    }
}

/** La correction d'une question : le mot de base (dit comme tel s'il était montré sous une autre forme). */
@Composable
private fun Correction(q: Qcm, mot: Mot, modifier: Modifier = Modifier) {
    val e = q.enonce
    // Dans un verset, un pluriel ou une forme de verbe, le mot montré n'est pas le mot de base : on le dit.
    val autreForme = e is Enonce.Verset || (e is Enonce.Arabe && e.texte != mot.arabe)
    Column(
        modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (autreForme) {
            Text(if (e is Enonce.Verset) "Le mot surligné, sous sa forme de base :" else "Le mot de base :",
                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        TexteArabe(mot.arabe, taille = 34f, interligne = 1.6f)
        if (e is Enonce.Phonetique) BoutonSon(mot.id, Modifier.padding(top = 4.dp))
        else Prononciation(mot, Modifier.padding(top = 4.dp))
        Text(mot.sens, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
        if (e is Enonce.Verset) {
            chargerVerset(e.reference)?.traduction?.let { t ->
                Text(t, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 12.dp))
            }
        }
        if (q.apres != null) {
            Text(q.apres, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp), textAlign = TextAlign.Center)
        }
    }
}

// ====================================================================== fabrication des questions

private fun qcmSens(base: BaseMots, mot: Mot, hasard: Random, consigne: String, enonce: Enonce): Qcm? {
    val leurres = Jeux.leurres(base, mot, hasard)
    if (leurres.size < 3) return null
    val choix = (leurres + mot).shuffled(hasard)
    return Qcm(mot.id, consigne, enonce, choix.map { it.sens }, false, choix.indexOf(mot))
}

/** Quiz : arabe → français, français → arabe ou phonétique → sens, en alternance. */
fun questionsQuiz(base: BaseMots, mots: List<Mot>, hasard: Random): List<Qcm> = mots.mapIndexedNotNull { i, mot ->
    when (i % 3) {
        0 -> qcmSens(base, mot, hasard, "Que veut dire ce mot ?", Enonce.Arabe(mot.arabe))
        1 -> {
            val leurres = Jeux.leurres(base, mot, hasard)
            if (leurres.size < 3) null else {
                val choix = (leurres + mot).shuffled(hasard)
                Qcm(
                    mot.id, "Quel mot arabe veut dire cela ?", Enonce.Francais(mot.sens), choix.map { it.arabe }, true, choix.indexOf(mot),
                    choixMots = choix.map { it.id },
                )
            }
        }
        else -> qcmSens(base, mot, hasard, "Que veut dire ce mot ?", Enonce.Phonetique(mot))
    }
}

/** Mot en contexte : un vrai verset où le mot est surligné. */
fun questionsContexte(base: BaseMots, mots: List<Mot>, hasard: Random): List<Qcm> = mots.mapNotNull { mot ->
    val places = base.occurrences(mot.id)
    if (places.isEmpty()) return@mapNotNull null
    val ref = places[hasard.nextInt(places.size)]
    qcmSens(base, mot, hasard, "Que veut dire le mot surligné ?", Enonce.Verset(ref))
}

/** Racines : retrouver la racine (3 lettres) d'un mot parmi 4. */
fun questionsRacines(base: BaseMots, mots: List<Mot>, nombre: Int, hasard: Random): List<Qcm> {
    val avecRacine = mots.filter { it.racineId != null }
    val toutesRacines = base.mots.mapNotNull { it.racineId }.distinct()
    return avecRacine.take(nombre).mapNotNull { mot ->
        val bonne = base.racine(mot.racineId!!) ?: return@mapNotNull null
        val autres = toutesRacines.filter { it != bonne.id }.shuffled(hasard).take(3).mapNotNull { base.racine(it) }
        if (autres.size < 3) return@mapNotNull null
        val choix = (autres + bonne).shuffled(hasard)
        Qcm(
            mot.id, "De quelle racine vient ce mot ?", Enonce.Arabe(mot.arabe),
            choix.map { "${it.lettres}   ·   ${it.sens ?: ""}" }, false, choix.indexOf(bonne),
            apres = "Racine ${bonne.lettres}" + (bonne.sens?.let { " : $it" } ?: "") + ".",
        )
    }
}

/** Écoute : on entend le mot récité, on retrouve son sens. */
fun questionsEcoute(base: BaseMots, mots: List<Mot>, hasard: Random): List<Qcm> =
    mots.mapNotNull { mot -> qcmSens(base, mot, hasard, "Que veut dire le mot que tu entends ?", Enonce.Son(mot.id)) }
