package io.github.jibrilfr.fahimtu.ui.jeux

import io.github.jibrilfr.fahimtu.data.Category
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.data.WordDatabase
import io.github.jibrilfr.fahimtu.data.WordSearch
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
        "3MD" to "eux deux", "3FD" to "elles deux"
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

private fun differente(forme: String, mot: Word) = WordSearch.normalizeArabic(forme) != WordSearch.normalizeArabic(mot.arabic)

private fun pluriels(base: WordDatabase, mot: Word) = if (mot.category != Category.NOUN) {
    emptyList()
} else {
    base.forms(mot.id).filter { it.description == "pluriel" && differente(it.form, mot) }
}

private fun formesVerbe(base: WordDatabase, mot: Word) =
    if (mot.category != Category.VERB) emptyList() else base.forms(mot.id).filter { differente(it.form, mot) }

/** Ce mot peut-il servir au jeu Pluriels ? (un nom avec un pluriel différent du singulier) */
fun aUnPluriel(base: WordDatabase, mot: Word): Boolean = pluriels(base, mot).isNotEmpty()

/** Ce mot peut-il servir au jeu Formes ? (un verbe avec au moins une forme différente de la forme de base) */
fun aDesFormes(base: WordDatabase, mot: Word): Boolean = formesVerbe(base, mot).isNotEmpty()

/** Pluriels : on montre un pluriel (قُلُوب), on retrouve le sens du mot (cœur). */
fun questionsPluriels(base: WordDatabase, mots: List<Word>, nombre: Int, hasard: Random): List<Qcm> = mots.asSequence().mapNotNull { mot ->
    val pluriels = pluriels(base, mot)
    if (pluriels.isEmpty()) return@mapNotNull null
    val forme = pluriels[hasard.nextInt(pluriels.size)]
    val leurres = Jeux.leurres(base, mot, hasard)
    if (leurres.size < 3) return@mapNotNull null
    val choix = (leurres + mot).shuffled(hasard)
    Qcm(
        mot.id,
        "Ce pluriel vient de quel mot ?",
        Enonce.Arabe(forme.form),
        choix.map { it.meaning },
        false,
        choix.indexOf(mot),
        apres = "Le mot montré était son pluriel."
    )
}.take(nombre).toList()

/** Formes : on montre une forme du verbe (يَقُولُونَ), on retrouve le verbe (dire) et l'indication « présent, ils ». */
fun questionsFormes(base: WordDatabase, mots: List<Word>, nombre: Int, hasard: Random): List<Qcm> = mots.asSequence().mapNotNull { mot ->
    val formes = formesVerbe(base, mot)
    if (formes.isEmpty()) return@mapNotNull null
    val forme = formes[hasard.nextInt(formes.size)]
    val leurres = Jeux.leurres(base, mot, hasard)
    if (leurres.size < 3) return@mapNotNull null
    val choix = (leurres + mot).shuffled(hasard)
    Qcm(
        mot.id,
        "De quel verbe est-ce une forme ?",
        Enonce.Arabe(forme.form),
        choix.map { it.meaning },
        false,
        choix.indexOf(mot),
        apres = "La forme montrée : ${etiquetteForme(forme.description)}."
    )
}.take(nombre).toList()
