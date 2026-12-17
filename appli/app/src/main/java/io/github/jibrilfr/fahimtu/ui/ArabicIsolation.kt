package io.github.jibrilfr.fahimtu.ui

/** Arabic letters: Arabic, Arabic Supplement, Arabic Extended-A and the presentation forms A and B. */
private const val ARABIC_LETTERS = "\u0600-\u06FF\u0750-\u077F\u08A0-\u08FF\uFB50-\uFDFF\uFE70-\uFEFF"

/** A run of Arabic words, separated by spaces (normal or non-breaking). */
private val ARABIC_RUN = Regex("[$ARABIC_LETTERS]+(?:[ \u00A0]+[$ARABIC_LETTERS]+)*")

/**
 * Isolates each Arabic passage of a French text (Unicode FSI / PDI marks): « قَلْب → قُلُوب » is displayed in the
 * order it was written, instead of being flipped as a single right-to-left block. Arabic words that follow each
 * other (separated by spaces) stay together, in Arabic reading order.
 */
fun String.isolateArabic(): String = if (none { it in '\u0600'..'\u06FF' || it in '\u0750'..'\u08FF' || it in '\uFB50'..'\uFEFF' }) {
    this
} else {
    ARABIC_RUN.replace(this) { "\u2068${it.value}\u2069" }
}
