package io.github.jibrilfr.fahimtu.ui

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Abc
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Translate

enum class Onglet(val libelle: String, val icone: ImageVector) {
    ACCUEIL("Accueil", Icons.Outlined.Home),
    JEUX("Jeux", Icons.Outlined.SportsEsports),
    MOTS("Mots", Icons.Outlined.MenuBook),
    CORAN("Coran", Icons.Outlined.AutoStories),
    ALPHABET("Alphabet", Icons.Outlined.Abc),
}

enum class TypeSeance { TOUT, REVISER, APPRENDRE }

/** Les écrans qui s'ouvrent par-dessus les onglets. */
sealed interface Ecran {
    data class Seance(val type: TypeSeance) : Ecran
    /** [depuis] : le mot tel qu'il est écrit dans un verset (fiche ouverte depuis le Coran, en aperçu). */
    data class Fiche(val motId: Int, val depuis: io.github.jibrilfr.fahimtu.donnees.Reference? = null) : Ecran
    data class Versets(val motId: Int) : Ecran
    data class Jeu(val jeu: io.github.jibrilfr.fahimtu.ui.jeux.TypeJeu, val source: String, val nombre: Int) : Ecran
    data object Reglages : Ecran
    data object Sourates : Ecran
    data object Telechargements : Ecran
    data class LeconAlphabet(val cle: String) : Ecran
    data object MaProgression : Ecran
    data object LeconPetitsMots : Ecran
    data object APropos : Ecran
}

/** État de la navigation : onglet choisi et pile des écrans ouverts par-dessus. */
@Stable
class Navigateur {
    var onglet by mutableStateOf(Onglet.ACCUEIL)
    val pile = mutableStateListOf<Ecran>()

    /** Incrémenté à chaque « Garder » : l'icône Mots affiche « +1 ». */
    var gardesRecents by mutableIntStateOf(0)

    fun ouvrir(e: Ecran) {
        // Une fiche ouverte depuis une fiche (famille de la racine) remplace l'aperçu au lieu de s'empiler à l'infini.
        pile.add(e)
    }

    fun fermer() {
        if (pile.isNotEmpty()) pile.removeAt(pile.lastIndex)
    }

    fun fermerTout() = pile.clear()

    /** Remplace l'écran du dessus (mot suivant du verset dans la fiche). */
    fun remplacer(e: Ecran) {
        if (pile.isNotEmpty()) pile[pile.lastIndex] = e else pile.add(e)
    }

    /** Retour arrière : écran ouvert, sinon retour à l'Accueil. Faux s'il n'y a plus rien à faire. */
    fun retour(): Boolean = when {
        pile.isNotEmpty() -> { fermer(); true }
        onglet != Onglet.ACCUEIL -> { onglet = Onglet.ACCUEIL; true }
        else -> false
    }
}
