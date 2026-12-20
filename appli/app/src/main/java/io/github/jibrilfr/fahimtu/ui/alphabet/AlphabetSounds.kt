package io.github.jibrilfr.fahimtu.ui.alphabet

import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.ui.AppContext
import java.io.File

/** The sound of a syllable (Alphabet pack), or null if it is not downloaded. */
fun AppContext.syllableSound(letter: Letter, vowel: Vowel): File? =
    File(app.filesDir, "packs/alphabet/%02d_%s.mp3".format(letter.number, vowel.code)).takeIf { it.exists() }

/** Plays the syllable; without the pack, offers to download it. */
fun AppContext.playSyllable(letter: Letter, vowel: Vowel) {
    val file = syllableSound(letter, vowel)
    if (file != null) sounds.playFile(file) else showMissingPack("alphabet", app.getString(R.string.alphabet_pack_alphabet))
}

/** The name of the letter (« alif », « bâ' »…), from the sounds of the alphabet, or null if it is not downloaded. */
fun AppContext.letterNameSound(letter: Letter): File? =
    File(app.filesDir, "packs/noms/%02d_nom.mp3".format(letter.number)).takeIf { it.exists() }

/** Plays the name of the letter; without the pack, offers to download it. */
fun AppContext.playLetterName(letter: Letter) {
    val file = letterNameSound(letter)
    if (file != null) sounds.playFile(file) else showMissingPack("noms", app.getString(R.string.alphabet_pack_alphabet))
}
