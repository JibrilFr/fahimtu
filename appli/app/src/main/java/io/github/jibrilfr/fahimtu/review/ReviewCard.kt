package io.github.jibrilfr.fahimtu.revision

import io.github.jibrilfr.fahimtu.donnees.Statut
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.min

/**
 * Ce que l'utilisateur sait d'un mot. Pas de carte = mot jamais vu et pas gardé.
 * Les jours sont des « jours d'étude » (voir [Jour]) en nombre de jours depuis 1970.
 */
data class Carte(
    val motId: Int,
    val stabilite: Double? = null,
    val difficulte: Double? = null,
    /** Jour où le mot doit revenir en révision. */
    val echeance: Long? = null,
    val dernierJour: Long? = null,
    /** Jour de la première rencontre (présentation). Null : le mot est encore « Nouveau ». */
    val vuLe: Long? = null,
    val repetitions: Int = 0,
    val oublis: Int = 0,
    /** « Je le connais déjà » : sorti du parcours, compté comme su. */
    val connu: Boolean = false,
    /** Moment où le mot a été gardé dans les Mots gardés (millisecondes), null s'il n'y est pas. */
    val gardeLe: Long? = null,
    val notePerso: String? = null,
    /**
     * Moment où le mot a été marqué « Je le connais déjà » (millisecondes), null s'il ne l'est pas. Sert au tri
     * « vus récemment » : un mot marqué connu sans jamais avoir été répondu n'a pas d'autre date. Null aussi pour
     * les mots marqués connus avant que cette date existe (ils restent derrière les mots datés).
     */
    val connuLe: Long? = null,
) {
    val vu: Boolean get() = vuLe != null || connu
    val garde: Boolean get() = gardeLe != null

    /**
     * La carte prête à être enregistrée : un mot qui vient d'être marqué connu reçoit la date [maintenant] (il
     * garde la sienne s'il l'avait déjà), un mot qui ne l'est plus la perd. Tous les écrans qui marquent un mot
     * connu passent par l'enregistrement : la date se pose sans qu'ils aient à s'en occuper.
     */
    fun avecDateConnu(maintenant: Long): Carte = when {
        connu && connuLe == null -> copy(connuLe = maintenant)
        !connu && connuLe != null -> copy(connuLe = null)
        else -> this
    }

    val statut: Statut
        get() = when {
            connu -> Statut.SU
            vuLe == null -> Statut.NOUVEAU
            (stabilite ?: 0.0) >= SEUIL_SU -> Statut.SU
            else -> Statut.EN_COURS
        }

    /** Jauge de maîtrise, de 0 à 1 : la stabilité rapportée au seuil « Su ». */
    val maitrise: Float
        get() = when {
            connu -> 1f
            vuLe == null -> 0f
            else -> min(1.0, (stabilite ?: 0.0) / SEUIL_SU).toFloat()
        }

    /**
     * Les clés du tri « vus récemment » (la plus grande d'abord) : le jour d'étude où le mot a été vu, puis le
     * moment précis pour départager les mots du même jour. « Vu » : la dernière réponse ([dernierMoment], lu dans
     * l'historique) ou le « Je le connais déjà ». Un mot seulement gardé prend la date où il l'a été ; -1 : aucune date.
     */
    fun clesVuRecemment(dernierMoment: Long?): Pair<Long, Long> {
        val jour = listOfNotNull(dernierJour, connuLe?.let(Jour::du)).maxOrNull() ?: gardeLe?.let(Jour::du) ?: -1L
        val moment = listOfNotNull(dernierMoment, connuLe).maxOrNull() ?: gardeLe ?: -1L
        return jour to moment
    }

    fun aReviser(aujourdhui: Long): Boolean = !connu && vuLe != null && (echeance ?: Long.MAX_VALUE) <= aujourdhui

    /** Première rencontre : présentation puis quiz. Le mot revient le lendemain. */
    fun apprise(reussieAuQuiz: Boolean, aujourdhui: Long): Carte {
        val m = Fsrs.premiere(if (reussieAuQuiz) Fsrs.SU else Fsrs.PAS_SU)
        return copy(
            stabilite = m.stabilite, difficulte = m.difficulte, echeance = aujourdhui + 1, dernierJour = aujourdhui,
            vuLe = aujourdhui, repetitions = 1, oublis = if (reussieAuQuiz) 0 else 1,
        )
    }

    /** Réponse à une carte de révision. */
    fun revisee(su: Boolean, aujourdhui: Long): Carte {
        val avant = Fsrs.Memoire(stabilite ?: Fsrs.stabiliteInitiale(Fsrs.SU), difficulte ?: Fsrs.difficulteInitiale(Fsrs.SU))
        val jours = aujourdhui - (dernierJour ?: aujourdhui)
        val m = Fsrs.apres(avant, if (su) Fsrs.SU else Fsrs.PAS_SU, jours)
        return copy(
            stabilite = m.stabilite, difficulte = m.difficulte,
            echeance = aujourdhui + if (su) Fsrs.intervalle(m.stabilite) else 1,
            dernierJour = aujourdhui, vuLe = vuLe ?: aujourdhui,
            repetitions = repetitions + 1, oublis = oublis + if (su) 0 else 1,
        )
    }

    /** Nombre de jours avant le retour du mot si l'on répond « Su » maintenant (affiché sur le bouton). */
    fun joursSiSu(aujourdhui: Long): Int = ((revisee(true, aujourdhui).echeance ?: aujourdhui) - aujourdhui).toInt()

    companion object {
        /** Un mot est « Su » quand il tient trois semaines sans révision. */
        const val SEUIL_SU = 21.0
    }
}

/** La journée d'étude finit à 4 h du matin, comme dans Anki : une séance tardive compte pour la veille. */
object Jour {
    const val HEURE_DE_BASCULE = 4L

    fun aujourdhui(maintenant: LocalDateTime = LocalDateTime.now()): Long =
        maintenant.minusHours(HEURE_DE_BASCULE).toLocalDate().toEpochDay()

    /** Le jour d'étude d'un moment donné en millisecondes (heure du téléphone). */
    fun du(millis: Long): Long = aujourdhui(LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault()))
}
