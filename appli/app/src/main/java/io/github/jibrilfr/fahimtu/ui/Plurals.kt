package io.github.jibrilfr.fahimtu.ui

/**
 * Number and noun agreement: « 1 mot », « 2 mots », « 0 mot ».
 * In French, 0 and 1 are singular. [plural] is for irregular words (« 1 travail », « 2 travaux »).
 */
fun countLabel(n: Int, singular: String, plural: String = singular + "s"): String = "$n ${pluralForm(n, singular, plural)}"

/** Only the agreed noun, without the number: « mot » or « mots ». */
fun pluralForm(n: Int, singular: String, plural: String = singular + "s"): String = if (n <= 1) singular else plural
