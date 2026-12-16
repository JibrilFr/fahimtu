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
     * La file des nouveaux mots : d'abord ceux de Ma liste (dans l'ordre où on les a gardés),
     * puis les pronoms collés de la première leçon, puis tous les autres par fréquence.
     */
    fun fileNouveaux(): List<Mot> {
        val nonVus = mots.filter { !carte(it.id).vu }
        val gardes = nonVus.filter { carte(it.id).garde }.sortedBy { carte(it.id).gardeLe }
        val idsGardes = gardes.mapTo(HashSet()) { it.id }
        val lecon = nonVus.filter { it.leconPetitsMots && it.id !in idsGardes }
        val idsLecon = lecon.mapTo(HashSet()) { it.id }
        return gardes + lecon + nonVus.filter { it.id !in idsGardes && it.id !in idsLecon }
    }

    /** Les mots à réviser aujourd'hui, les plus en retard d'abord. */
    fun aReviser(): List<Mot> = mots
        .filter { carte(it.id).aReviser(aujourdhui) }
        .sortedWith(compareBy({ carte(it.id).echeance }, { it.id }))

    /** Nombre de mots appris aujourd'hui (pour « 4 / 10 »). */
    fun apprisAujourdhui(): Int = cartes.values.count { !it.connu && it.vuLe == aujourdhui }

    /** Part des mots du Coran que l'utilisateur comprend : ceux des mots déjà vus (en cours ou sus). */
    fun couverture(): Double =
        if (totalOccurrences == 0L) 0.0
        else mots.filter { carte(it.id).vu }.sumOf { it.occurrences.toLong() }.toDouble() / totalOccurrences

    /** Mots du palier choisi pas encore vus. */
    fun restantsPourObjectif(objectif: Int): Int = mots.count { (it.palier ?: 999) <= objectif && !carte(it.id).vu }

    fun motsDuPalier(objectif: Int): Int = mots.count { (it.palier ?: 999) <= objectif }

    fun compte(statut: Statut): Int = mots.count { carte(it.id).statut == statut }

    fun compteMaListe(): Int = cartes.values.count { it.garde }

    companion object {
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
