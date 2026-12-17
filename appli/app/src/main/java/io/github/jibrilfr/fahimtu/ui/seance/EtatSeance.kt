package io.github.jibrilfr.fahimtu.ui.seance

import android.os.SystemClock
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.jibrilfr.fahimtu.data.Reference
import io.github.jibrilfr.fahimtu.review.Fsrs
import io.github.jibrilfr.fahimtu.review.LearningPath
import io.github.jibrilfr.fahimtu.review.QuizChoices
import io.github.jibrilfr.fahimtu.ui.Contexte
import io.github.jibrilfr.fahimtu.ui.nombre
import kotlin.random.Random

/** Ce que la séance montre en ce moment. */
sealed interface Etape {
    /** [passage] : un mot « Pas su » qui revient est une nouvelle carte (elle se présente face cachée). */
    data class Carte(val motId: Int, val passage: Int = 0) : Etape

    /**
     * Présentation d'un nouveau mot. [numero] / [total] : sa place parmi les nouveaux mots de la séance.
     * [annonce] : une phrase pour annoncer le passage des révisions aux nouveaux mots.
     */
    data class Presentation(val motId: Int, val numero: Int, val total: Int, val dernierDuGroupe: Boolean, val annonce: String? = null) :
        Etape

    data class Quiz(val question: Question, val numero: Int, val total: Int) : Etape

    data object Fin : Etape
}

data class Question(val motId: Int, val choix: List<io.github.jibrilfr.fahimtu.data.Word>)

/**
 * Déroulé d'une séance (cahier des charges, §6) : d'abord les révisions en cartes,
 * puis les nouveaux mots par groupes de 5 (présentation, puis quiz de 5 questions).
 *
 * Chaque réponse est enregistrée tout de suite : une carte dès « Su » ou « Pas su », un nouveau mot dès sa
 * réponse au quiz. Si on quitte, on ne perd que les mots présentés pas encore passés au quiz ([aPerdre]).
 *
 * Chaque action dit sur quelle étape elle porte : un appui sur une carte qui s'en va, ou trop rapide
 * juste après le changement de carte (double appui), est ignoré.
 */
@Stable
class EtatSeance(private val ctx: Contexte, revisions: List<Int>, private var nouveaux: List<Int>) {
    private val aujourdhui = ctx.aujourdhui()
    private val hasard = Random(aujourdhui)

    /** Cartes à revoir : un mot « pas su » revient en fin de file. */
    private val fileCartes = ArrayDeque(revisions)
    private val groupe = ArrayList<Int>()
    private var indexPresentation = 0
    private var questions: List<Question> = emptyList()
    private var indexQuestion = 0
    private val repondus = HashSet<Int>()
    private var passages = 0

    /** Mots ratés aujourd'hui dans cette séance : s'ils sont sus ensuite, ils reviennent quand même demain. */
    private val ratesAujourdhui = HashSet<Int>()

    /** Les nouveaux mots déjà présentés dans ce tour (pour « Nouveau mot 3 / 10 »). */
    private val presentes = ArrayList<Int>()
    private val revus = HashSet<Int>()

    /** Versets d'exemple déjà montrés dans la séance (sourate, verset), et celui retenu pour chaque mot. */
    private val versetsMontres = HashSet<Pair<Int, Int>>()
    private val exemples = HashMap<Int, String?>()

    /**
     * Le verset d'exemple de ce mot pour cette séance : le sien, sauf s'il a déjà servi pour un autre mot de la séance
     * (on en prend alors un autre, s'il y en a). Choisi une fois, quand le mot est montré pour la première fois.
     */
    fun exemple(motId: Int): String? = exemples[motId] ?: ctx.base.word(motId)?.example

    private fun retenirExemple(motId: Int) {
        if (motId in exemples) return
        val sien = ctx.base.word(motId)?.example
        val ref = Reference.parse(sien)
        val choisi = if (ref != null && (ref.surah to ref.verse) in versetsMontres) {
            ctx.base.exampleExcluding(motId, versetsMontres) ?: sien
        } else {
            sien
        }
        Reference.parse(choisi)?.let { versetsMontres += it.surah to it.verse }
        exemples[motId] = choisi
    }

    /** Les mots ratés pendant la séance (cartes « Pas su » et erreurs au quiz), pour l'écran de fin. */
    val rates = mutableStateListOf<Int>()

    private fun noterRate(id: Int) {
        if (id !in rates) rates.add(id)
    }

    var etape by mutableStateOf<Etape>(Etape.Fin)
        private set

    /** Moment du dernier changement d'étape, pour ignorer les doubles appuis. */
    private var dernierChangement = 0L

    private fun montrer(e: Etape) {
        when (e) {
            is Etape.Carte -> retenirExemple(e.motId)
            is Etape.Presentation -> retenirExemple(e.motId)
            else -> Unit
        }
        etape = e
        dernierChangement = SystemClock.uptimeMillis()
    }

    /** Vrai si un appui peut compter : pas pendant le passage d'une carte à l'autre. */
    fun pret(): Boolean = SystemClock.uptimeMillis() - dernierChangement >= DELAI_APPUI_MS

    private fun accepte(e: Etape): Boolean = etape == e && pret()

    // ------------------------------------------------------------------ avancement (un tour = la séance, ou « Encore 5 mots »)

    var totalCartes by mutableIntStateOf(revisions.size)
        private set
    var cartesFaites by mutableIntStateOf(0)
        private set
    var nouveauxTotal by mutableIntStateOf(nouveaux.size)
        private set

    /** Un demi-point pour la présentation d'un mot, un demi-point pour sa question du quiz. */
    var nouveauxFaits by mutableFloatStateOf(0f)
        private set

    /** Avancement du tour, de 0 à 1. */
    val avancement: Float
        get() {
            val total = totalCartes + nouveauxTotal
            return if (total == 0) 1f else ((cartesFaites + nouveauxFaits) / total).coerceIn(0f, 1f)
        }

    /** Mots présentés (« Suivant ») mais pas encore passés au quiz : c'est ce qu'on perdrait en quittant. */
    var aPerdre by mutableIntStateOf(0)
        private set

    /** Mots déjà enregistrés pendant cette séance (revus, appris au quiz ou marqués « su »). */
    val dejaEnregistres: Int get() = bilanRevus + bilanAppris + nbConnus
    private var nbConnus by mutableIntStateOf(0)

    // ------------------------------------------------------------------ bilan affiché à la fin

    /** Mots différents revus en cartes. */
    var bilanRevus by mutableIntStateOf(0)
        private set
    var bilanAppris by mutableIntStateOf(0)
        private set

    init {
        ctx.progression.recordSession(aujourdhui)
        avancer()
    }

    // ------------------------------------------------------------------ cartes de révision

    fun repondreCarte(e: Etape.Carte, su: Boolean) {
        if (!accepte(e)) return
        var apres = ctx.progression.card(e.motId).reviewed(su, aujourdhui)
        if (!su) {
            ratesAujourdhui += e.motId
            noterRate(e.motId)
        }
        // Un mot raté puis su dans la même séance revient le lendemain (cahier des charges, §6).
        if (su && e.motId in ratesAujourdhui) apres = apres.copy(due = aujourdhui + 1)
        ctx.progression.save(apres)
        ctx.progression.recordAnswer(e.motId, if (su) Fsrs.GOOD else Fsrs.AGAIN, "carte", aujourdhui)
        if (revus.add(e.motId)) bilanRevus = revus.size
        fileCartes.removeFirst()
        if (su) cartesFaites++ else fileCartes.addLast(e.motId)
        if (fileCartes.isEmpty()) ctx.progression.markActiveDay(aujourdhui)
        avancer()
    }

    /** Retourner la carte : ignoré juste après un changement de carte (double appui sur « Su »). */
    fun peutRetourner(e: Etape.Carte): Boolean = accepte(e)

    /** « Je le connais déjà » sur une carte : le mot sort de la révision. « Annuler » le remet dans la séance. */
    fun connuPendantCarte(e: Etape.Carte) {
        if (!accepte(e)) return
        val avant = ctx.progression.card(e.motId)
        ctx.progression.save(avant.copy(alreadyKnown = true))
        nbConnus++
        fileCartes.removeAll { it == e.motId }
        cartesFaites++
        if (fileCartes.isEmpty()) ctx.progression.markActiveDay(aujourdhui)
        ctx.message("Marqué comme su") { annulerConnuCarte(e.motId, avant) }
        avancer()
    }

    private fun annulerConnuCarte(motId: Int, avant: io.github.jibrilfr.fahimtu.review.ReviewCard) {
        ctx.progression.save(ctx.progression.card(motId).copy(alreadyKnown = avant.alreadyKnown))
        nbConnus = (nbConnus - 1).coerceAtLeast(0)
        cartesFaites = (cartesFaites - 1).coerceAtLeast(0)
        if (etape is Etape.Carte || etape == Etape.Fin) {
            // On revient tout de suite sur ce mot.
            fileCartes.addFirst(motId)
            avancer()
        } else {
            // Un groupe de nouveaux mots est en cours : la carte reviendra juste après.
            fileCartes.addLast(motId)
        }
    }

    // ------------------------------------------------------------------ nouveaux mots

    fun suivantPresentation(e: Etape.Presentation) {
        if (!accepte(e)) return
        indexPresentation++
        nouveauxFaits += 0.5f
        aPerdre++
        avancer()
    }

    /** « Je le connais déjà » à la présentation : le mot ne sera pas demandé au quiz. « Annuler » le remet. */
    fun connuPendantPresentation(e: Etape.Presentation) {
        if (!accepte(e)) return
        val avant = ctx.progression.card(e.motId)
        ctx.progression.save(avant.copy(alreadyKnown = true))
        nbConnus++
        groupe.remove(e.motId)
        nouveauxFaits += 1f
        ctx.message("Marqué comme su") { annulerConnuPresentation(e.motId, avant) }
        avancer()
    }

    private fun annulerConnuPresentation(motId: Int, avant: io.github.jibrilfr.fahimtu.review.ReviewCard) {
        ctx.progression.save(ctx.progression.card(motId).copy(alreadyKnown = avant.alreadyKnown))
        nbConnus = (nbConnus - 1).coerceAtLeast(0)
        nouveauxFaits = (nouveauxFaits - 1f).coerceAtLeast(0f)
        if (etape is Etape.Presentation && indexPresentation <= groupe.size) {
            // Toujours dans les présentations du même groupe : le mot revient tout de suite.
            groupe.add(indexPresentation, motId)
            montrerPresentation()
        } else {
            // Le groupe est au quiz (ou fini) : le mot ouvre le groupe suivant.
            nouveaux = listOf(motId) + nouveaux
            if (etape == Etape.Fin) avancer()
        }
    }

    /** Réponse au quiz. Le mot est enregistré tout de suite. Renvoie faux si l'appui est ignoré. */
    fun repondreQuiz(e: Etape.Quiz, motChoisi: Int): Boolean {
        if (!accepte(e) || e.question.motId in repondus) return false
        val id = e.question.motId
        val juste = motChoisi == id
        repondus += id
        if (!juste) noterRate(id)
        ctx.progression.recordAnswer(id, if (juste) Fsrs.GOOD else Fsrs.AGAIN, "quiz", aujourdhui)
        // Le mot entre dans la révision dès sa réponse : il est retenu même si on quitte la séance ensuite.
        ctx.progression.save(ctx.progression.card(id).introduced(juste, aujourdhui))
        ctx.progression.markActiveDay(aujourdhui)
        bilanAppris++
        aPerdre = (aPerdre - 1).coerceAtLeast(0)
        return true
    }

    fun suivantQuiz(e: Etape.Quiz) {
        if (!accepte(e) || e.question.motId !in repondus) return
        indexQuestion++
        nouveauxFaits += 0.5f
        avancer()
    }

    /** Reste-t-il des mots à apprendre (pour « Encore 5 mots ? ») ? */
    fun resteDesMots(): Boolean = parcours().newWordQueue().isNotEmpty()

    /** « Encore N mots ? » en fin de séance : un nouveau tour, avec sa propre barre d'avancement. */
    fun encore(n: Int = 5): Boolean {
        val suite = parcours().newWordQueue().take(n).map { it.id }
        if (suite.isEmpty()) return false
        nouveaux = suite
        totalCartes = fileCartes.size
        cartesFaites = 0
        nouveauxTotal = suite.size
        nouveauxFaits = 0f
        presentes.clear()
        avancer()
        return true
    }

    private fun parcours() = LearningPath(ctx.base.words, ctx.base.totalOccurrences, ctx.progression.cards.value, aujourdhui)

    // ------------------------------------------------------------------ déroulé

    private fun montrerPresentation() {
        val id = groupe[indexPresentation]
        val annonce = if (presentes.isEmpty() && totalCartes > 0) {
            "Révisions finies ! Maintenant, ${nombre(nouveauxTotal, "nouveau mot", "nouveaux mots")}."
        } else {
            null
        }
        if (id !in presentes) presentes += id
        montrer(
            Etape.Presentation(
                id,
                presentes.indexOf(id) + 1,
                nouveauxTotal.coerceAtLeast(presentes.size),
                dernierDuGroupe = indexPresentation == groupe.lastIndex,
                annonce = annonce
            )
        )
    }

    private fun avancer() {
        // 1. Un groupe de nouveaux mots en cours : on le finit avant toute autre chose.
        if (groupe.isNotEmpty()) {
            // Présentation des mots du groupe.
            if (indexPresentation < groupe.size) {
                montrerPresentation()
                return
            }
            // Quiz sur le groupe, une fois tous les mots présentés.
            if (questions.isEmpty()) {
                questions = groupe.shuffled(hasard).map { id ->
                    Question(id, QuizChoices.choices(ctx.base.word(id)!!, ctx.base.words, groupe, hasard))
                }
                indexQuestion = 0
            }
            if (indexQuestion < questions.size) {
                montrer(Etape.Quiz(questions[indexQuestion], indexQuestion + 1, questions.size))
                return
            }
            // Groupe terminé (chaque mot a déjà été enregistré à sa réponse).
            groupe.clear()
            questions = emptyList()
            indexPresentation = 0
            aPerdre = 0
        }

        // 2. Les cartes de révision.
        fileCartes.firstOrNull()?.let {
            montrer(Etape.Carte(it, passages++))
            return
        }

        // 3. Groupe suivant.
        if (nouveaux.isNotEmpty()) {
            groupe.addAll(nouveaux.take(TAILLE_GROUPE))
            nouveaux = nouveaux.drop(TAILLE_GROUPE)
            indexPresentation = 0
            montrerPresentation()
            return
        }
        montrer(Etape.Fin)
    }

    companion object {
        const val TAILLE_GROUPE = 5

        /** Pendant ce délai après un changement de carte, les appuis sont ignorés. */
        const val DELAI_APPUI_MS = 350L
    }
}
