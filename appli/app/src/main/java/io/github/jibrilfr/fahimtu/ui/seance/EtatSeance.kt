package io.github.jibrilfr.fahimtu.ui.seance

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.jibrilfr.fahimtu.donnees.Mot
import io.github.jibrilfr.fahimtu.revision.Fsrs
import io.github.jibrilfr.fahimtu.ui.Contexte
import kotlin.random.Random

/** Ce que la séance montre en ce moment. */
sealed interface Etape {
    /** [passage] : un mot « Pas su » qui revient est une nouvelle carte (elle se présente face cachée). */
    data class Carte(val motId: Int, val passage: Int = 0) : Etape
    data class Presentation(val motId: Int, val rangDansGroupe: Int, val tailleGroupe: Int) : Etape
    data class Quiz(val question: Question, val numero: Int, val total: Int) : Etape
    data object Fin : Etape
}

data class Question(val motId: Int, val choix: List<Mot>)

/**
 * Déroulé d'une séance (cahier des charges, §6) : d'abord les révisions en cartes,
 * puis les nouveaux mots par groupes de 5 (présentation, puis quiz de 5 questions).
 * Chaque réponse est enregistrée tout de suite : on peut s'arrêter à tout moment.
 */
@Stable
class EtatSeance(
    private val ctx: Contexte,
    revisions: List<Int>,
    private var nouveaux: List<Int>,
) {
    private val aujourdhui = ctx.aujourdhui()
    private val hasard = Random(aujourdhui)

    /** Cartes à revoir : un mot « pas su » revient en fin de file. */
    private val fileCartes = ArrayDeque(revisions)
    private val groupe = mutableStateListOf<Int>()
    private var indexPresentation = 0
    private var questions: List<Question> = emptyList()
    private var indexQuestion = 0
    private val reussites = HashMap<Int, Boolean>()
    private var passages = 0
    /** Mots ratés aujourd'hui dans cette séance : s'ils sont sus ensuite, ils reviennent quand même demain. */
    private val ratesAujourdhui = HashSet<Int>()

    /** Les mots ratés pendant la séance (cartes « Pas su » et erreurs au quiz), pour l'écran de fin. */
    val rates = mutableStateListOf<Int>()
    private fun noterRate(id: Int) { if (id !in rates) rates.add(id) }

    var etape by mutableStateOf<Etape>(Etape.Fin)
        private set

    /** Pour la barre de progression. */
    val totalCartes = revisions.size
    var cartesFaites by mutableIntStateOf(0)
        private set
    var nouveauxTotal by mutableIntStateOf(nouveaux.size)
        private set
    /** Un demi-point pour la présentation d'un mot, un demi-point pour sa question du quiz. */
    var nouveauxFaits by mutableFloatStateOf(0f)
        private set

    // Bilan affiché à la fin.
    var bilanSus by mutableIntStateOf(0)
        private set
    var bilanPasSus by mutableIntStateOf(0)
        private set
    var bilanAppris by mutableIntStateOf(0)
        private set

    init {
        ctx.progression.noterSeance(aujourdhui)
        avancer()
    }

    // ------------------------------------------------------------------ cartes de révision

    fun repondreCarte(su: Boolean) {
        val e = etape as? Etape.Carte ?: return
        var apres = ctx.progression.carte(e.motId).revisee(su, aujourdhui)
        if (!su) { ratesAujourdhui += e.motId; noterRate(e.motId) }
        // Un mot raté puis su dans la même séance revient le lendemain (cahier des charges, §6).
        if (su && e.motId in ratesAujourdhui) apres = apres.copy(echeance = aujourdhui + 1)
        ctx.progression.enregistrer(apres)
        ctx.progression.noterReponse(e.motId, if (su) Fsrs.SU else Fsrs.PAS_SU, "carte", aujourdhui)
        fileCartes.removeFirst()
        if (su) {
            cartesFaites++
            bilanSus++
        } else {
            bilanPasSus++
            fileCartes.addLast(e.motId)
        }
        if (fileCartes.isEmpty()) ctx.progression.marquerJourActif(aujourdhui)
        avancer()
    }

    /** « Je le connais déjà » sur une carte : le mot sort de la révision. */
    fun connuPendantCarte() {
        val e = etape as? Etape.Carte ?: return
        ctx.connaitreDeja(e.motId)
        fileCartes.removeAll { it == e.motId }
        cartesFaites++
        if (fileCartes.isEmpty()) ctx.progression.marquerJourActif(aujourdhui)
        avancer()
    }

    // ------------------------------------------------------------------ nouveaux mots

    fun suivantPresentation() {
        indexPresentation++
        nouveauxFaits += 0.5f
        avancer()
    }

    /** « Je le connais déjà » à la présentation : le mot ne sera pas demandé au quiz. */
    fun connuPendantPresentation() {
        val e = etape as? Etape.Presentation ?: return
        ctx.connaitreDeja(e.motId)
        groupe.remove(e.motId)
        nouveauxFaits += 1f
        avancer()
    }

    fun repondreQuiz(motChoisi: Int) {
        val e = etape as? Etape.Quiz ?: return
        val juste = motChoisi == e.question.motId
        // La première réponse compte : un mot raté une fois reste « raté » pour sa première mémoire.
        reussites[e.question.motId] = (reussites[e.question.motId] ?: true) && juste
        if (!juste) noterRate(e.question.motId)
        ctx.progression.noterReponse(e.question.motId, if (juste) Fsrs.SU else Fsrs.PAS_SU, "quiz", aujourdhui)
    }

    fun suivantQuiz() {
        indexQuestion++
        nouveauxFaits += 0.5f
        avancer()
    }

    /** « Encore 5 mots ? » en fin de séance. */
    fun encore(n: Int = 5) {
        nouveaux = io.github.jibrilfr.fahimtu.revision.Parcours(ctx.base.mots, ctx.base.totalOccurrences, ctx.progression.cartes.value, aujourdhui)
            .fileNouveaux().take(n).map { it.id }
        nouveauxTotal += nouveaux.size
        avancer()
    }

    // ------------------------------------------------------------------ déroulé

    private fun avancer() {
        // 1. Les cartes de révision.
        fileCartes.firstOrNull()?.let { etape = Etape.Carte(it, passages++); return }

        // 2. Présentation des mots du groupe en cours.
        if (indexPresentation < groupe.size) {
            etape = Etape.Presentation(groupe[indexPresentation], indexPresentation, groupe.size)
            return
        }
        // 3. Quiz sur le groupe, une fois tous les mots présentés.
        if (groupe.isNotEmpty() && questions.isEmpty()) {
            questions = groupe.shuffled(hasard).map { Question(it, choix(it)) }
            indexQuestion = 0
        }
        if (indexQuestion < questions.size) {
            etape = Etape.Quiz(questions[indexQuestion], indexQuestion + 1, questions.size)
            return
        }
        // Groupe terminé : chaque mot entre dans la révision.
        if (groupe.isNotEmpty()) {
            groupe.forEach { id ->
                ctx.progression.enregistrer(ctx.progression.carte(id).apprise(reussites[id] ?: true, aujourdhui))
                bilanAppris++
            }
            ctx.progression.marquerJourActif(aujourdhui)
            groupe.clear()
            questions = emptyList()
            indexPresentation = 0
            reussites.clear()
        }
        // 4. Groupe suivant.
        if (nouveaux.isNotEmpty()) {
            groupe.addAll(nouveaux.take(TAILLE_GROUPE))
            nouveaux = nouveaux.drop(TAILLE_GROUPE)
            indexPresentation = 0
            etape = Etape.Presentation(groupe[0], 0, groupe.size)
            return
        }
        etape = Etape.Fin
    }

    /** Quatre sens à choisir : le bon, et trois mots proches en fréquence et de même nature si possible. */
    private fun choix(motId: Int): List<Mot> {
        val mot = ctx.base.mot(motId)!!
        val sensDuMot = mot.sens.lowercase()
        val candidats = ctx.base.mots.filter {
            it.id != motId && it.sens.isNotBlank() && it.sens.lowercase() != sensDuMot && kotlin.math.abs(it.id - motId) <= 300
        }
        val memeNature = candidats.filter { it.categorie == mot.categorie }
        val pioche = (if (memeNature.size >= 3) memeNature else candidats).shuffled(hasard)
        val autres = pioche.distinctBy { it.sens.lowercase() }.take(3)
        return (autres + mot).shuffled(hasard)
    }

    companion object {
        const val TAILLE_GROUPE = 5
    }
}
