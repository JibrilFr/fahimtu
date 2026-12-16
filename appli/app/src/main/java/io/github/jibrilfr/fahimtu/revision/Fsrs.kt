package io.github.jibrilfr.fahimtu.revision

import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * FSRS-6 (Free Spaced Repetition Scheduler), l'algorithme d'Anki, réduit à nos deux boutons :
 * « Pas su » vaut la note 1 (Again), « Su » la note 3 (Good).
 *
 * Formules et paramètres par défaut : https://github.com/open-spaced-repetition/fsrs4anki/wiki/The-Algorithm
 * Les intervalles sont comptés en jours entiers (la journée finit à 4 h, voir [Jour]).
 */
object Fsrs {
    /** Paramètres par défaut de FSRS-6. */
    val W = doubleArrayOf(
        0.212, 1.2931, 2.3065, 8.2956, 6.4133, 0.8334, 3.0194, 0.001, 1.8722, 0.1666, 0.796,
        1.4835, 0.0614, 0.2629, 1.6483, 0.6014, 1.8729, 0.5425, 0.0912, 0.0658, 0.1542,
    )

    /** Probabilité visée de se souvenir du mot le jour où il revient. */
    const val RETENTION = 0.9

    const val PAS_SU = 1
    const val SU = 3

    private const val INTERVALLE_MAX = 36_500

    private val decay = -W[20]
    private val facteur = 0.9.pow(1 / decay) - 1

    /** Probabilité de se souvenir du mot après [jours] jours, pour une stabilité [stabilite]. */
    fun retrievabilite(jours: Double, stabilite: Double): Double = (1 + facteur * jours / stabilite).pow(decay)

    /** Nombre de jours avant la prochaine révision. */
    fun intervalle(stabilite: Double): Int =
        (stabilite / facteur * (RETENTION.pow(1 / decay) - 1)).roundToInt().coerceIn(1, INTERVALLE_MAX)

    fun stabiliteInitiale(note: Int): Double = W[note - 1]

    fun difficulteInitiale(note: Int): Double = (W[4] - exp(W[5] * (note - 1)) + 1).coerceIn(1.0, 10.0)

    fun difficulteSuivante(difficulte: Double, note: Int): Double {
        val delta = -W[6] * (note - 3)
        val amortie = difficulte + delta * (10 - difficulte) / 9
        // Retour vers la difficulté initiale de « Easy », non bornée (comme les implémentations de référence).
        val cible = W[4] - exp(W[5] * 3) + 1
        return (W[7] * cible + (1 - W[7]) * amortie).coerceIn(1.0, 10.0)
    }

    fun stabiliteApresSucces(difficulte: Double, stabilite: Double, r: Double): Double =
        stabilite * (exp(W[8]) * (11 - difficulte) * stabilite.pow(-W[9]) * (exp(W[10] * (1 - r)) - 1) + 1)

    fun stabiliteApresOubli(difficulte: Double, stabilite: Double, r: Double): Double {
        val apres = W[11] * difficulte.pow(-W[12]) * ((stabilite + 1).pow(W[13]) - 1) * exp(W[14] * (1 - r))
        return min(apres, stabilite / exp(W[17] * W[18]))
    }

    /** Révision le jour même (après un « Pas su » dans la séance, par exemple). */
    fun stabiliteCourtTerme(stabilite: Double, note: Int): Double {
        var gain = exp(W[17] * (note - 3 + W[18])) * stabilite.pow(-W[19])
        if (note >= 3) gain = max(gain, 1.0)
        return stabilite * gain
    }

    data class Memoire(val stabilite: Double, val difficulte: Double)

    /** Première rencontre avec le mot. */
    fun premiere(note: Int) = Memoire(stabiliteInitiale(note), difficulteInitiale(note))

    /** Nouvelle mémoire après une réponse, [jours] jours après la révision précédente. */
    fun apres(memoire: Memoire, note: Int, jours: Long): Memoire {
        val d = difficulteSuivante(memoire.difficulte, note)
        val s = when {
            jours <= 0 -> stabiliteCourtTerme(memoire.stabilite, note)
            note == PAS_SU -> stabiliteApresOubli(memoire.difficulte, memoire.stabilite, retrievabilite(jours.toDouble(), memoire.stabilite))
            else -> stabiliteApresSucces(memoire.difficulte, memoire.stabilite, retrievabilite(jours.toDouble(), memoire.stabilite))
        }
        return Memoire(s.coerceAtLeast(0.01), d)
    }
}
