package io.github.jibrilfr.fahimtu.ui

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Abc
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Translate

enum class Onglet(val libelle: String, val icone: ImageVector) {
    ACCUEIL("Accueil", Icons.Rounded.Home),
    JEUX("Jeux", Icons.Rounded.SportsEsports),
    MOTS("Mots", Icons.Rounded.MenuBook),
    CORAN("Coran", Icons.Rounded.AutoStories),
    ALPHABET("Alphabet", Icons.Rounded.Abc),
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

    fun ouvrir(e: Ecran) {
        pile.add(e)
    }

    /** La barre du bas est-elle visible ? Seulement quand aucun écran n'est ouvert par-dessus les onglets. */
    val barreVisible: Boolean get() = pile.isEmpty()

    /** Une séance ou une partie est-elle en cours (même sous une fiche) ? Les effets y restent discrets. */
    val enSeanceOuJeu: Boolean get() = pile.any { it is Ecran.Seance || it is Ecran.Jeu }

    fun fermer() {
        if (pile.isNotEmpty()) pile.removeAt(pile.lastIndex)
    }

    /**
     * Change à chaque « tout fermer » : un écran rouvert aussitôt à la même place (« Ouvrir dans le Coran »,
     * « Revenir ») repart de zéro au lieu de reprendre l'état de l'ancien (fiche agrandie au lieu de l'aperçu…).
     */
    var generation by mutableIntStateOf(0)
        private set

    fun fermerTout() {
        if (pile.isNotEmpty()) generation++
        pile.clear()
    }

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
