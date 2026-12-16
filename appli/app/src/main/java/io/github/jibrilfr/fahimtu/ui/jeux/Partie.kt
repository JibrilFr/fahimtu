package io.github.jibrilfr.fahimtu.ui.jeux

import android.content.Context
import io.github.jibrilfr.fahimtu.donnees.BaseMots
import io.github.jibrilfr.fahimtu.donnees.Categorie
import io.github.jibrilfr.fahimtu.donnees.Mot
import io.github.jibrilfr.fahimtu.revision.Carte
import io.github.jibrilfr.fahimtu.ui.Contexte
import kotlin.math.abs
import kotlin.random.Random

/** Les jeux de l'onglet Jeux (cahier des charges, §8). */
enum class TypeJeu(val titre: String, val description: String) {
    CARTES("Cartes", "Recto, verso, dans les deux sens"),
    QUIZ("Quiz", "4 choix : arabe, français, phonétique"),
    PAIRES("Paires", "Relie 5 mots à leur sens"),
    SPRINT("Sprint", "60 secondes de vrai ou faux"),
    CONTEXTE("Mot en contexte", "Un vrai verset : que veut dire ce mot ?"),
    RACINES("Racines", "Retrouve la famille d'un mot"),
    ECOUTE("Écoute", "Entends le mot, trouve son sens"),
    PLURIELS("Pluriels", "Reconnais le singulier d'un pluriel"),
    FORMES("Formes", "Reconnais le verbe sous sa forme"),
}

/**
 * Avec quels mots jouer : d'abord un ensemble (mes mots, mots gardés, tous les mots), puis un filtre en option
 * (palier, nature, thème). Codé en texte « base|filtre » pour survivre aux rotations d'écran :
 * « mes », « garde|p80 », « tous|t:Animaux », « mes|c:NOM ».
 */
object SourceMots {
    /** Les trois ensembles, avec leur explication. */
    val BASES = listOf(
        Triple("mes", "Mes mots", "Les mots déjà vus : appris en séance, ou que tu as marqués « je le connais déjà »"),
        Triple("garde", "Mots gardés", "Les mots que tu as gardés avec le marque-page, même pas encore appris"),
        Triple("tous", "Tous les mots", "Y compris ceux que tu n'as pas encore appris"),
    )

    fun base(cle: String) = cle.substringBefore('|').let { if (it == "liste") "garde" else it }
    fun filtre(cle: String): String? = cle.substringAfter('|', "").ifEmpty { null }

    fun libelleFiltre(f: String): String = when {
        f.startsWith("p") -> "Palier ${f.drop(1)} %"
        f.startsWith("t:") -> f.drop(2)
        f.startsWith("c:") -> Categorie.valueOf(f.drop(2)).pluriel
        else -> f
    }

    fun libelle(cle: String): String =
        (BASES.firstOrNull { it.first == base(cle) }?.second ?: "Mes mots") + (filtre(cle)?.let { " · " + libelleFiltre(it) } ?: "")

    fun mots(cle: String, base: BaseMots, cartes: Map<Int, Carte>): List<Mot> {
        fun c(id: Int) = cartes[id] ?: Carte(id)
        val ensemble = when (base(cle)) {
            "garde" -> base.mots.filter { c(it.id).garde }
            "tous" -> base.mots
            else -> base.mots.filter { c(it.id).vu }
        }
        val f = filtre(cle)
        return ensemble.filter { m ->
            m.sens.isNotBlank() && when {
                f == null -> true
                f.startsWith("p") -> (m.palier ?: 999) <= (f.drop(1).toIntOrNull() ?: 95)
                f.startsWith("t:") -> m.theme == f.drop(2)
                f.startsWith("c:") -> m.categorie.name == f.drop(2)
                else -> true
            }
        }
    }
}

/** Un mot joué : réussi ou raté. */
data class Resultat(val motId: Int, val reussi: Boolean)

/** Ce qu'un jeu renvoie à la fin : les mots joués, le score affiché et, pour Sprint et Paires, la valeur du record. */
data class FinPartie(val resultats: List<Resultat>, val score: String, val valeurRecord: Int? = null)

object Jeux {
    /** Effet d'une partie sur la révision : seuls les ratés comptent (cahier des charges, §8). */
    fun appliquer(ctx: Contexte, resultats: List<Resultat>) {
        val aujourdhui = ctx.aujourdhui()
        resultats.groupBy { it.motId }.forEach { (id, r) ->
            val reussi = r.all { it.reussi }
            val carte = ctx.progression.carte(id)
            when {
                // Un mot gardé joué avant d'avoir été appris : le jeu compte comme sa première rencontre.
                !carte.vu && carte.garde -> ctx.progression.enregistrer(carte.apprise(reussi, aujourdhui))
                // Un mot jamais vu joué depuis un palier : rien ne change, il reste dans la file des nouveaux mots.
                !carte.vu -> Unit
                // Un mot raté revient plus tôt : demain au plus tard.
                !reussi && !carte.connu -> {
                    val demain = aujourdhui + 1
                    if ((carte.echeance ?: Long.MAX_VALUE) > demain) ctx.progression.enregistrer(carte.copy(echeance = demain))
                }
            }
            r.forEach { ctx.progression.noterReponse(id, if (it.reussi) 3 else 1, "jeu", aujourdhui) }
        }
    }

    /** Trois mauvais sens plausibles : même nature, fréquence proche, sens différent. */
    fun leurres(base: BaseMots, mot: Mot, hasard: Random, n: Int = 3, exclure: Set<Int> = emptySet()): List<Mot> {
        val sens = mot.sens.lowercase()
        val proches = base.mots.filter {
            it.id != mot.id && it.id !in exclure && it.sens.isNotBlank() && it.sens.lowercase() != sens && abs(it.id - mot.id) <= 400
        }
        val memeNature = proches.filter { it.categorie == mot.categorie }
        return (if (memeNature.size >= n) memeNature else proches).shuffled(hasard).distinctBy { it.sens.lowercase() }.take(n)
    }

    // ------------------------------------------------------------------ records (Sprint et Paires)

    private fun prefs(context: Context) = context.getSharedPreferences("records", Context.MODE_PRIVATE)

    fun record(context: Context, jeu: TypeJeu): Int? = prefs(context).getInt(jeu.name, -1).takeIf { it >= 0 }

    /** Enregistre la valeur si c'est un record. Sprint : plus c'est haut, mieux c'est ; Paires : un temps, plus c'est bas, mieux c'est. */
    fun proposerRecord(context: Context, jeu: TypeJeu, valeur: Int): Boolean {
        val ancien = record(context, jeu)
        val mieux = ancien == null || if (jeu == TypeJeu.PAIRES) valeur < ancien else valeur > ancien
        if (mieux) prefs(context).edit().putInt(jeu.name, valeur).apply()
        return mieux
    }

    fun formaterRecord(jeu: TypeJeu, valeur: Int): String =
        if (jeu == TypeJeu.PAIRES) "%d,%d s".format(valeur / 10, valeur % 10) else "$valeur"
}
