package io.github.jibrilfr.fahimtu.revision

import io.github.jibrilfr.fahimtu.donnees.Mot
import io.github.jibrilfr.fahimtu.donnees.Statut

/**
 * Le parcours d'apprentissage (cahier des charges, §6) : quels mots apprendre, lesquels réviser,
 * et où en est l'utilisateur. Que des calculs, sans stockage.
 */
class Parcours(
    private val mots: List<Mot>,
    private val totalOccurrences: Long,
    private val cartes: Map<Int, Carte>,
    private val aujourdhui: Long,
) {
    private fun carte(id: Int) = cartes[id] ?: Carte(id)

    /**
     * La file des nouveaux mots : d'abord les Mots gardés (dans l'ordre où on les a gardés),
     * puis tous les autres par fréquence. Les pronoms collés de la leçon « Les petits mots collés »
     * sont glissés parmi eux, 2 au plus sur 5 mots (décision du 16/12/2026) : la première séance mélange
     * des mots courants qui ont un son (min « de », Allah…) et quelques petits mots collés, jamais prononcés seuls.
     */
    fun fileNouveaux(): List<Mot> {
        val nonVus = mots.filter { !carte(it.id).vu }
        val gardes = nonVus.filter { carte(it.id).garde }.sortedBy { carte(it.id).gardeLe }
        val idsGardes = gardes.mapTo(HashSet()) { it.id }
        val reste = nonVus.filter { it.id !in idsGardes }
        return gardes + melanger(reste.filter { !it.leconPetitsMots }, reste.filter { it.leconPetitsMots })
    }

    /** Les mots à réviser aujourd'hui, les plus en retard d'abord. */
    fun aReviser(): List<Mot> = mots
        .filter { carte(it.id).aReviser(aujourdhui) }
        .sortedWith(compareBy({ carte(it.id).echeance }, { it.id }))

    /** Nombre de mots appris aujourd'hui (pour « 4 / 10 »). */
    fun apprisAujourdhui(): Int = cartes.values.count { !it.connu && it.vuLe == aujourdhui }

    /** Part du Coran comprise, de 0 à 1 (voir [Comprehension]). */
    fun compris(): Double = Comprehension.compris(mots, cartes, totalOccurrences)

    /** Part du Coran déjà vue, de 0 à 1 : les mots vus au moins une fois, pondérés par leurs occurrences. */
    fun vus(): Double = Comprehension.vus(mots, cartes, totalOccurrences)

    /** Mots du palier choisi pas encore vus. */
    fun restantsPourObjectif(objectif: Int): Int = mots.count { (it.palier ?: 999) <= objectif && !carte(it.id).vu }

    fun motsDuPalier(objectif: Int): Int = mots.count { (it.palier ?: 999) <= objectif }

    fun compte(statut: Statut): Int = mots.count { carte(it.id).statut == statut }

    fun compteMaListe(): Int = cartes.values.count { it.garde }

    companion object {
        /** Sur 5 mots de la file, les places des petits mots collés : 2 sur 5, quel que soit le début du groupe. */
        private val PLACES_PETITS_MOTS = setOf(2, 4)

        /**
         * Glisse les [petits] mots parmi les [autres] : places 3 et 5 de chaque suite de 5 mots
         * (ainsi, 5 mots qui se suivent n'en contiennent jamais plus de 2). Chaque liste garde son ordre.
         */
        fun melanger(autres: List<Mot>, petits: List<Mot>): List<Mot> {
            val resultat = ArrayList<Mot>(autres.size + petits.size)
            var a = 0
            var p = 0
            while (a < autres.size || p < petits.size) {
                val placePetit = resultat.size % 5 in PLACES_PETITS_MOTS
                if ((placePetit && p < petits.size) || a >= autres.size) resultat += petits[p++] else resultat += autres[a++]
            }
            return resultat
        }

        /** Jours de suite où l'utilisateur a travaillé, jusqu'à aujourd'hui (ou hier, si la journée n'est pas finie). */
        fun serie(joursActifs: Set<Long>, aujourdhui: Long): Int {
            var jour = if (aujourdhui in joursActifs) aujourdhui else aujourdhui - 1
            var n = 0
            while (jour in joursActifs) { n++; jour-- }
            return n
        }

        /** Durée estimée d'une séance, en minutes : ~8 s par révision, ~40 s par nouveau mot (présentation + quiz). */
        fun dureeMinutes(revisions: Int, nouveaux: Int): Int = ((revisions * 8 + nouveaux * 40) / 60.0).let { kotlin.math.ceil(it).toInt() }.coerceAtLeast(1)
    }
}
