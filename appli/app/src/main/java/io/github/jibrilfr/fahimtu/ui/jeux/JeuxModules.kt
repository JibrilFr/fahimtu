package io.github.jibrilfr.fahimtu.ui.jeux

import io.github.jibrilfr.fahimtu.donnees.BaseMots
import io.github.jibrilfr.fahimtu.donnees.Categorie
import io.github.jibrilfr.fahimtu.donnees.Mot
import io.github.jibrilfr.fahimtu.donnees.Recherche
import kotlin.random.Random

/**
 * Jeux des modules Pluriels et Formes des verbes (cahier des charges, §8) : de la reconnaissance seulement.
 * On montre une forme réellement présente dans le Coran, et on retrouve le mot de base.
 */

/** « présent 3MP (passif) » → « présent, ils (passif) ». */
fun etiquetteForme(description: String): String {
    val personnes = mapOf(
        "1S" to "je", "1P" to "nous", "2MS" to "tu", "2FS" to "tu (fém.)", "2MP" to "vous", "2FP" to "vous (fém.)",
        "2D" to "vous deux", "2MD" to "vous deux", "3MS" to "il", "3FS" to "elle", "3MP" to "ils", "3FP" to "elles",
        "3MD" to "eux deux", "3FD" to "elles deux",
    )
    val passif = description.contains("passif")
    val morceaux = description.replace("(passif)", "").trim().split(" ")
    val temps = morceaux.firstOrNull() ?: return description
    val personne = morceaux.getOrNull(1)?.let { personnes[it] ?: it }
    return buildString {
        append(temps)
        if (personne != null) append(", ").append(personne)
        if (passif) append(" (passif)")
    }
}

private fun differente(forme: String, mot: Mot) = Recherche.normaliserArabe(forme) != Recherche.normaliserArabe(mot.arabe)

/** Pluriels : on montre un pluriel (قُلُوب), on retrouve le sens du mot (cœur). */
fun questionsPluriels(base: BaseMots, mots: List<Mot>, nombre: Int, hasard: Random): List<Qcm> =
    mots.filter { it.categorie == Categorie.NOM }.asSequence().mapNotNull { mot ->
        val pluriels = base.formes(mot.id).filter { it.description == "pluriel" && differente(it.forme, mot) }
        if (pluriels.isEmpty()) return@mapNotNull null
        val forme = pluriels[hasard.nextInt(pluriels.size)]
        val leurres = Jeux.leurres(base, mot, hasard)
        if (leurres.size < 3) return@mapNotNull null
        val choix = (leurres + mot).shuffled(hasard)
        Qcm(
            mot.id, "Ce pluriel vient de quel mot ?", Enonce.Arabe(forme.forme), choix.map { it.sens }, false, choix.indexOf(mot),
            apres = "${forme.forme} est le pluriel de ${mot.arabe} (${mot.sens}).",
        )
    }.take(nombre).toList()

/** Formes : on montre une forme du verbe (يَقُولُونَ), on retrouve le verbe (dire) et l'indication « présent, ils ». */
fun questionsFormes(base: BaseMots, mots: List<Mot>, nombre: Int, hasard: Random): List<Qcm> =
    mots.filter { it.categorie == Categorie.VERBE }.asSequence().mapNotNull { mot ->
        val formes = base.formes(mot.id).filter { differente(it.forme, mot) }
        if (formes.isEmpty()) return@mapNotNull null
        val forme = formes[hasard.nextInt(formes.size)]
        val leurres = Jeux.leurres(base, mot, hasard)
        if (leurres.size < 3) return@mapNotNull null
        val choix = (leurres + mot).shuffled(hasard)
        Qcm(
            mot.id, "De quel verbe est-ce une forme ?", Enonce.Arabe(forme.forme), choix.map { it.sens }, false, choix.indexOf(mot),
            apres = "${forme.forme} : ${mot.arabe} (${mot.sens}), ${etiquetteForme(forme.description)}.",
        )
    }.take(nombre).toList()
