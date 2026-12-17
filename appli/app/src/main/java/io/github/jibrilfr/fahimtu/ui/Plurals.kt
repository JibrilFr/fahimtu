package io.github.jibrilfr.fahimtu.ui

/**
 * Accord au pluriel : « 1 mot », « 2 mots », « 0 mot ».
 * En français, 0 et 1 sont au singulier. [pluriel] sert pour les mots irréguliers (« 1 travail », « 2 travaux »).
 */
fun nombre(n: Int, singulier: String, pluriel: String = singulier + "s"): String =
    "$n ${if (n <= 1) singulier else pluriel}"

/** Seulement le mot accordé, sans le nombre : « mot » ou « mots ». */
fun accord(n: Int, singulier: String, pluriel: String = singulier + "s"): String =
    if (n <= 1) singulier else pluriel
