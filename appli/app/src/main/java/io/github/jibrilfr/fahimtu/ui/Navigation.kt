package io.github.jibrilfr.fahimtu.ui

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import io.github.jibrilfr.fahimtu.donnees.Reference
import io.github.jibrilfr.fahimtu.ui.jeux.TypeJeu

enum class Onglet(val libelle: String) {
    ACCUEIL("Accueil"),
    JEUX("Jeux"),
    MOTS("Mots"),
    CORAN("Coran"),
    ALPHABET("Alphabet"),
}

enum class TypeSeance { TOUT, REVISER, APPRENDRE }

/** Les écrans qui s'ouvrent par-dessus les onglets. */
sealed interface Ecran {
    data class Seance(val type: TypeSeance) : Ecran
    /** [depuis] : le mot tel qu'il est écrit dans un verset (fiche ouverte depuis le Coran, en aperçu). */
    data class Fiche(val motId: Int, val depuis: Reference? = null) : Ecran
    data class Versets(val motId: Int) : Ecran
    data class Jeu(val jeu: TypeJeu, val source: String, val nombre: Int) : Ecran
    data object Reglages : Ecran
    data object Sourates : Ecran
    data object Telechargements : Ecran
    data class LeconAlphabet(val cle: String) : Ecran
    data object MaProgression : Ecran
    data object LeconPetitsMots : Ecran
    data object APropos : Ecran
}

/** Un écran de la pile, avec un numéro unique : rouvrir le même écran donne un nouvel écran, tout neuf. */
class Entree(val id: Long, val ecran: Ecran)

/**
 * Un écran plein écran qu'on vient de fermer : il n'est plus dans la pile mais reste affiché le temps de son
 * animation de sortie ([index] : la place qu'il avait dans la pile).
 */
class Sortant(val entree: Entree, val index: Int)

/** État de la navigation : onglet choisi et pile des écrans ouverts par-dessus. */
@Stable
class Navigateur(ongletDepart: Onglet = Onglet.ACCUEIL, pileDepart: List<Ecran> = emptyList()) {
    var onglet by mutableStateOf(ongletDepart)
    private var prochainId = 0L
    private val _entrees = mutableStateListOf<Entree>().apply { pileDepart.forEach { add(Entree(prochainId++, it)) } }

    /** Les écrans ouverts, du bas vers le haut. */
    val entrees: List<Entree> get() = _entrees
    val pile: List<Ecran> get() = _entrees.map { it.ecran }

    /** Les écrans plein écran fermés qui finissent de disparaître (voir [Sortant]). */
    val sortants = mutableStateListOf<Sortant>()

    fun ouvrir(e: Ecran) {
        _entrees.add(Entree(prochainId++, e))
    }

    /** La barre du bas est-elle visible ? Seulement quand aucun écran n'est ouvert par-dessus les onglets. */
    val barreVisible: Boolean get() = _entrees.isEmpty()

    /** Une séance ou une partie est-elle en cours (même sous une fiche) ? Les effets y restent discrets. */
    val enSeanceOuJeu: Boolean get() = _entrees.any { it.ecran is Ecran.Seance || it.ecran is Ecran.Jeu }

    /**
     * Ferme l'écran du dessus. Un écran plein écran glisse et s'efface (il passe dans [sortants]) ; une fiche
     * descend d'elle-même avant d'appeler cette fonction.
     */
    fun fermer() {
        if (_entrees.isEmpty()) return
        val index = _entrees.lastIndex
        val e = _entrees.removeAt(index)
        if (e.ecran !is Ecran.Fiche) sortants.add(Sortant(e, index))
    }

    /** L'animation de sortie de [s] est finie : il disparaît pour de bon. */
    fun sortieTerminee(s: Sortant) {
        sortants.remove(s)
    }

    /**
     * Ferme tout d'un coup (on part ailleurs : un autre onglet, « Ouvrir dans le Coran »). Un écran rouvert aussitôt
     * à la même place (« Revenir ») repart de zéro au lieu de reprendre l'état de l'ancien : chaque ouverture a son
     * propre numéro.
     */
    fun fermerTout() {
        _entrees.clear()
        sortants.clear()
    }

    /** Remplace l'écran du dessus (mot suivant du verset dans la fiche) : il garde sa place et son panneau. */
    fun remplacer(e: Ecran) {
        if (_entrees.isNotEmpty()) _entrees[_entrees.lastIndex] = Entree(_entrees.last().id, e) else ouvrir(e)
    }

    /** Retour arrière : écran ouvert, sinon retour à l'Accueil. Faux s'il n'y a plus rien à faire. */
    fun retour(): Boolean = when {
        _entrees.isNotEmpty() -> { fermer(); true }
        onglet != Onglet.ACCUEIL -> { onglet = Onglet.ACCUEIL; true }
        else -> false
    }

    companion object {
        /**
         * Retenu quand Android ferme l'appli en arrière-plan : on revient sur le même onglet, avec les mêmes écrans
         * ouverts par-dessus (chacun repart de son début).
         */
        val Saver: Saver<Navigateur, Any> = Saver(
            save = { nav -> arrayListOf(nav.onglet.name).apply { nav.pile.forEach { add(encoder(it)) } } },
            restore = { sauve ->
                val l = (sauve as List<*>).map { it as String }
                val onglet = Onglet.entries.firstOrNull { it.name == l.firstOrNull() } ?: Onglet.ACCUEIL
                Navigateur(onglet, l.drop(1).mapNotNull { decoder(it) })
            },
        )

        private const val SEP = '\u001F'

        /** Un écran en une ligne de texte (pour le retrouver après une fermeture de l'appli par Android). */
        fun encoder(e: Ecran): String = when (e) {
            is Ecran.Seance -> listOf("seance", e.type.name)
            is Ecran.Fiche -> listOf("fiche", e.motId, e.depuis?.sourate ?: "", e.depuis?.verset ?: "", e.depuis?.position ?: "")
            is Ecran.Versets -> listOf("versets", e.motId)
            is Ecran.Jeu -> listOf("jeu", e.jeu.name, e.source, e.nombre)
            Ecran.Reglages -> listOf("reglages")
            Ecran.Sourates -> listOf("sourates")
            Ecran.Telechargements -> listOf("telechargements")
            is Ecran.LeconAlphabet -> listOf("lecon_alphabet", e.cle)
            Ecran.MaProgression -> listOf("ma_progression")
            Ecran.LeconPetitsMots -> listOf("lecon_petits_mots")
            Ecran.APropos -> listOf("a_propos")
        }.joinToString(SEP.toString())

        /** L'inverse de [encoder] ; null si la ligne n'est pas comprise. */
        fun decoder(texte: String): Ecran? = try {
            val p = texte.split(SEP)
            when (p[0]) {
                "seance" -> Ecran.Seance(TypeSeance.valueOf(p[1]))
                "fiche" -> Ecran.Fiche(
                    p[1].toInt(),
                    if (p[2].isEmpty()) null else Reference(p[2].toInt(), p[3].toInt(), p[4].toIntOrNull()),
                )
                "versets" -> Ecran.Versets(p[1].toInt())
                "jeu" -> Ecran.Jeu(TypeJeu.valueOf(p[1]), p[2], p[3].toInt())
                "reglages" -> Ecran.Reglages
                "sourates" -> Ecran.Sourates
                "telechargements" -> Ecran.Telechargements
                "lecon_alphabet" -> Ecran.LeconAlphabet(p[1])
                "ma_progression" -> Ecran.MaProgression
                "lecon_petits_mots" -> Ecran.LeconPetitsMots
                "a_propos" -> Ecran.APropos
                else -> null
            }
        } catch (_: RuntimeException) {
            null
        }
    }
}
