package io.github.jibrilfr.fahimtu.revision

import io.github.jibrilfr.fahimtu.donnees.Mot

/**
 * « Tu comprends X % » (cahier des charges, §16) : chaque mot compte selon sa jauge de maîtrise
 * (stabilité / 21 jours, plafonnée à 1, voir [Carte.maitrise]), multipliée par son nombre d'occurrences.
 *
 * Un mot tout juste appris compte un peu, un mot « Su » ou marqué « Je le connais déjà » compte en entier,
 * un mot raté retombe presque à zéro. Un mot jamais vu ne compte pas.
 *
 * C'est le seul calcul du pourcentage « compris » de l'appli : Accueil, Ma progression, Coran (sourate par sourate).
 */
object Comprehension {

    /** Ce que compte un mot, de 0 à 1. */
    fun poids(carte: Carte?): Double = carte?.maitrise?.toDouble() ?: 0.0

    /** Part du Coran comprise, de 0 à 1 : la somme des (jauge × occurrences), divisée par [totalOccurrences]. */
    fun compris(mots: List<Mot>, cartes: Map<Int, Carte>, totalOccurrences: Long = mots.sumOf { it.occurrences.toLong() }): Double {
        if (totalOccurrences <= 0L) return 0.0
        var somme = 0.0
        for (m in mots) {
            val c = cartes[m.id] ?: continue
            somme += poids(c) * m.occurrences
        }
        return (somme / totalOccurrences).coerceIn(0.0, 1.0)
    }

    /** Part du Coran déjà vue, de 0 à 1 : les occurrences des mots vus (en cours, sus ou déjà connus). */
    fun vus(mots: List<Mot>, cartes: Map<Int, Carte>, totalOccurrences: Long = mots.sumOf { it.occurrences.toLong() }): Double {
        if (totalOccurrences <= 0L) return 0.0
        var somme = 0L
        for (m in mots) if (cartes[m.id]?.vu == true) somme += m.occurrences
        return (somme.toDouble() / totalOccurrences).coerceIn(0.0, 1.0)
    }

    /**
     * Même calcul pour un texte (une sourate) : [lemmes] donne le mot de base de chaque mot du texte,
     * donc un mot présent 3 fois compte 3 fois.
     */
    fun comprisDansTexte(lemmes: IntArray?, cartes: Map<Int, Carte>): Double {
        if (lemmes == null || lemmes.isEmpty()) return 0.0
        var somme = 0.0
        for (id in lemmes) somme += poids(cartes[id])
        return somme / lemmes.size
    }
}
