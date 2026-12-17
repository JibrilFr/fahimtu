package io.github.jibrilfr.fahimtu.revision

import io.github.jibrilfr.fahimtu.donnees.Mot
import kotlin.math.abs
import kotlin.math.ln
import kotlin.random.Random

/**
 * Les mauvaises réponses du petit quiz de la séance. Elles doivent être plausibles, pour qu'on ne devine pas
 * par élimination : même famille (un pronom collé avec d'autres pronoms collés), même nature, fréquence proche.
 * Les autres mots du groupe qu'on vient de découvrir sont préférés : il faut vraiment les distinguer.
 */
object ChoixQuiz {

    /** Écart de rang maximal pour un mot hors du groupe. */
    private const val ECART_RANG = 400

    /** On tire les mauvaises réponses parmi les [VIVIER] candidats les plus proches. */
    private const val VIVIER = 8

    /** Écart de distance toléré au-delà du 3e meilleur candidat pour entrer dans le vivier. */
    private const val MARGE = 0.8

    /** Les morceaux d'un sens : « ce que, quoi, ne… pas » → {ce que, quoi, ne… pas}. */
    fun morceauxDuSens(sens: String): Set<String> =
        sens.lowercase()
            .replace(Regex("\\([^)]*\\)"), " ")
            .split(',', ';', '/')
            .map { it.replace('’', '\'').trim().removePrefix("(").removeSuffix(")").trim() }
            .filter { it.isNotEmpty() }
            .toSet()

    /** Deux sens qui se recoupent (« il, lui » et « lui, cela ») : les deux réponses seraient justes. */
    fun seRecoupent(a: String, b: String): Boolean {
        val ma = morceauxDuSens(a)
        val mb = morceauxDuSens(b)
        return ma.any { it in mb } || a.trim().equals(b.trim(), ignoreCase = true)
    }

    /** Plus c'est petit, plus [c] est une mauvaise réponse crédible pour [mot]. */
    private fun distance(mot: Mot, c: Mot, dansLeGroupe: Boolean): Double {
        var d = abs(ln(c.occurrences.coerceAtLeast(1).toDouble()) - ln(mot.occurrences.coerceAtLeast(1).toDouble()))
        if (c.categorie != mot.categorie) d += 1.5
        if (c.leconPetitsMots != mot.leconPetitsMots) d += 1.0
        if (dansLeGroupe) d -= 0.4
        return d
    }

    /**
     * Les quatre choix (le bon et trois mauvais), mélangés. [mots] : tous les mots ; [groupe] : les identifiants
     * des mots découverts avec celui-ci.
     */
    fun choix(mot: Mot, mots: List<Mot>, groupe: Collection<Int>, hasard: Random): List<Mot> {
        val idsGroupe = groupe.toHashSet()
        val candidats = mots.filter {
            it.id != mot.id && it.sens.isNotBlank() &&
                (it.id in idsGroupe || abs(it.id - mot.id) <= ECART_RANG || (mot.leconPetitsMots && it.leconPetitsMots)) &&
                !seRecoupent(it.sens, mot.sens)
        }
        val distances = candidats.associate { it.id to distance(mot, it, it.id in idsGroupe) }
        val tries = candidats.sortedBy { distances.getValue(it.id) }
        // Le vivier : les plus proches, sans s'éloigner beaucoup du 3e meilleur (pas de mot d'une autre famille
        // tiré au hasard quand il y a assez de mots de la même famille).
        val seuil = (tries.getOrNull(2)?.let { distances.getValue(it.id) } ?: Double.MAX_VALUE) + MARGE
        val vivier = tries.take(VIVIER).filterIndexed { i, c -> i < 3 || distances.getValue(c.id) <= seuil }
        val retenus = ArrayList<Mot>(3)
        for (c in vivier.shuffled(hasard) + tries.drop(vivier.size)) {
            if (retenus.size == 3) break
            // Deux mauvaises réponses qui se recoupent entre elles se trahissent aussi.
            if (retenus.none { seRecoupent(it.sens, c.sens) }) retenus += c
        }
        return (retenus + mot).shuffled(hasard)
    }
}
