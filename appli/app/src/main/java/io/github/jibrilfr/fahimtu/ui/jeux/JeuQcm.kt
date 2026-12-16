package io.github.jibrilfr.fahimtu.ui.jeux

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import io.github.jibrilfr.fahimtu.donnees.BaseMots
import io.github.jibrilfr.fahimtu.donnees.Mot
import io.github.jibrilfr.fahimtu.donnees.Reference
import io.github.jibrilfr.fahimtu.ui.LocalContexte
import io.github.jibrilfr.fahimtu.ui.composants.LocalAffichage
import io.github.jibrilfr.fahimtu.ui.composants.TexteArabe
import io.github.jibrilfr.fahimtu.ui.mots.BlocVerset
import kotlin.random.Random

/** Ce que montre une question. */
sealed interface Enonce {
    data class Arabe(val texte: String) : Enonce
    data class Francais(val texte: String) : Enonce
    data class Phonetique(val mot: Mot) : Enonce
    data class Verset(val reference: Reference) : Enonce
    data class Son(val motId: Int) : Enonce
}

/** Une question à 4 choix. [apres] : une précision affichée avec la correction. */
data class Qcm(
    val motId: Int,
    val consigne: String,
    val enonce: Enonce,
    val choix: List<String>,
    val choixArabes: Boolean,
    val bon: Int,
    val apres: String? = null,
)

/** Moteur commun des jeux à 4 choix : Quiz, Mot en contexte, Racines, Écoute, Pluriels, Formes. */
@Composable
fun JeuQcm(jeu: TypeJeu, questions: List<Qcm>, terminer: (FinPartie) -> Unit, quitter: () -> Unit) {
    val ctx = LocalContexte.current
    val affichage = LocalAffichage.current
    val retour = LocalHapticFeedback.current
    var index by remember(questions) { mutableIntStateOf(0) }
    var choisi by remember(questions) { mutableStateOf<Int?>(null) }
    val resultats = remember(questions) { mutableStateListOf<Resultat>() }

    if (questions.isEmpty()) {
        CadreJeu(jeu.titre, null, quitter) {
            Text("Pas assez de mots pour ce jeu avec cette liste. Choisis-en une autre.", Modifier.padding(24.dp), textAlign = TextAlign.Center)
        }
        return
    }
    val q = questions[index]
    val mot = ctx.base.mot(q.motId)
    CadreJeu(jeu.titre, index / questions.size.toFloat(), quitter, droite = "${index + 1} / ${questions.size}") {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(12.dp))
            when (val e = q.enonce) {
                is Enonce.Arabe -> TexteArabe(e.texte, taille = 56f)
                is Enonce.Francais -> Text(e.texte, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 16.dp))
                is Enonce.Phonetique -> Text(
                    if (affichage.phonetiqueAcademique) e.mot.phonetiqueAcad else e.mot.phonetiqueFr,
                    style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(vertical = 16.dp),
                )
                is Enonce.Verset -> BlocVerset(e.reference, tailleArabe = 24f, avecTraduction = choisi != null)
                is Enonce.Son -> {
                    LaunchedEffect(index) { ctx.jouerMot(e.motId) }
                    FilledTonalIconButton(onClick = { ctx.jouerMot(e.motId) }, modifier = Modifier.size(96.dp).padding(8.dp)) {
                        Icon(Icons.Rounded.VolumeUp, "Réécouter", Modifier.size(40.dp))
                    }
                }
            }
            // Après la réponse : le mot, sa phonétique et son sens (la phonétique ne vient qu'avec la correction).
            if (choisi != null && mot != null && q.enonce !is Enonce.Arabe) {
                TexteArabe(mot.arabe, taille = 34f, modifier = Modifier.padding(top = 8.dp))
            }
            if (choisi != null && mot != null) {
                // Avec la correction : la prononciation et le son (pas pour Écoute, où on vient de l'entendre).
                if (q.enonce is Enonce.Phonetique || q.enonce is Enonce.Son) {
                    if (q.enonce is Enonce.Phonetique) io.github.jibrilfr.fahimtu.ui.composants.BoutonSon(mot.id, Modifier.padding(top = 4.dp))
                } else io.github.jibrilfr.fahimtu.ui.composants.Prononciation(mot, Modifier.padding(top = 4.dp))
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
                BoutonChoix(texte, q.choixArabes, etat) {
                    choisi = i
                    retour.performHapticFeedback(if (i == q.bon) HapticFeedbackType.Confirm else HapticFeedbackType.Reject)
                    resultats.add(Resultat(q.motId, i == q.bon))
                }
            }
            if (choisi != null && q.apres != null) {
                Text(q.apres, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp), textAlign = TextAlign.Center)
            }
        }
        if (choisi != null) {
            Button(
                onClick = {
                    if (index + 1 < questions.size) { index++; choisi = null }
                    else terminer(FinPartie(resultats.toList(), "${resultats.count { it.reussi }} / ${questions.size}"))
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp),
            ) { Text(if (choisi == q.bon) "Bien joué !" else "Continuer", style = MaterialTheme.typography.titleMedium) }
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
                Qcm(mot.id, "Quel mot arabe veut dire cela ?", Enonce.Francais(mot.sens), choix.map { it.arabe }, true, choix.indexOf(mot))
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
            apres = "${mot.arabe} : ${mot.sens}. Racine ${bonne.lettres} : ${bonne.sens ?: ""}.",
        )
    }
}

/** Écoute : on entend le mot récité, on retrouve son sens. */
fun questionsEcoute(base: BaseMots, mots: List<Mot>, hasard: Random): List<Qcm> =
    mots.mapNotNull { mot -> qcmSens(base, mot, hasard, "Qu'as-tu entendu ?", Enonce.Son(mot.id)) }
