package io.github.jibrilfr.fahimtu.ui.jeux

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import io.github.jibrilfr.fahimtu.data.Category
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.data.WordDatabase
import io.github.jibrilfr.fahimtu.review.ReviewCard
import io.github.jibrilfr.fahimtu.ui.Contexte
import io.github.jibrilfr.fahimtu.ui.nombre
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.sqrt
import kotlin.random.Random

/** Les jeux de l'onglet Jeux (cahier des charges, §8). */
enum class TypeJeu(val titre: String, val description: String) {
    CARTES("Cartes", "Recto, verso, dans les deux sens"),
    QUIZ("Quiz", "4 choix : arabe, français, phonétique"),
    PAIRES("Paires", "Relie 5 mots à leur sens"),
    SPRINT("Sprint", "60 secondes de vrai ou faux"),
    CONTEXTE("Mot en contexte", "Un vrai verset : que veut dire ce mot ?"),
    RACINES("Racines", "Retrouve la famille d’un mot"),
    ECOUTE("Écoute", "Entends un mot, trouve son sens"),
    PLURIELS("Pluriels", "Reconnais le singulier d’un pluriel"),
    FORMES("Formes", "Reconnais le verbe sous sa forme")
}

/** Nombre minimum de mots pour lancer une partie (il faut au moins 5 mots pour Paires). */
const val MOTS_MINIMUM = 5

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
        Triple("tous", "Tous les mots", "Y compris ceux que tu n’as pas encore appris (les plus fréquents d’abord)")
    )

    fun base(cle: String) = cle.substringBefore('|').let { if (it == "liste") "garde" else it }

    fun filtre(cle: String): String? = cle.substringAfter('|', "").ifEmpty { null }

    /** Le filtre en clair : pas de jargon (« Palier 80 % » devient « Les mots qui font 80 % du Coran »). */
    fun libelleFiltre(f: String): String = when {
        f.startsWith("p") -> "Les mots qui font ${f.drop(1)} % du Coran"
        f.startsWith("t:") -> f.drop(2)
        f.startsWith("c:") -> Category.fromStoredName(f.drop(2)).plural
        else -> f
    }

    /** Version courte, pour les puces du panneau. */
    fun libelleCourt(f: String): String = if (f.startsWith("p")) "${f.drop(1)} % du Coran" else libelleFiltre(f)

    fun libelle(cle: String): String =
        (BASES.firstOrNull { it.first == base(cle) }?.second ?: "Mes mots") + (filtre(cle)?.let { " · " + libelleFiltre(it) } ?: "")

    fun mots(cle: String, base: WordDatabase, cartes: Map<Int, ReviewCard>): List<Word> {
        fun c(id: Int) = cartes[id] ?: ReviewCard(id)
        val ensemble = when (base(cle)) {
            "garde" -> base.words.filter { c(it.id).kept }
            "tous" -> base.words
            else -> base.words.filter { c(it.id).seen }
        }
        val f = filtre(cle)
        return ensemble.filter { m ->
            m.meaning.isNotBlank() && when {
                f == null -> true
                f.startsWith("p") -> (m.tier ?: 999) <= (f.drop(1).toIntOrNull() ?: 95)
                f.startsWith("t:") -> m.theme == f.drop(2)
                f.startsWith("c:") -> m.category.storedName == f.drop(2)
                else -> true
            }
        }
    }

    /**
     * L'ordre de jeu des mots. Avec « Tous les mots », un tirage pondéré par la fréquence (racine carrée du nombre
     * d'occurrences) : les mots courants sortent bien plus souvent que les mots qui n'apparaissent qu'une fois.
     * Sinon, un simple mélange.
     */
    fun tirage(cle: String, mots: List<Word>, hasard: Random): List<Word> {
        if (base(cle) != "tous") return mots.shuffled(hasard)
        // Tirage pondéré sans remise (Efraimidis et Spirakis) : clé = ln(u) / poids, on garde les plus grandes.
        return mots.map { m ->
            val u = hasard.nextDouble().coerceAtLeast(1e-12)
            m to ln(u) / sqrt(m.occurrences.coerceAtLeast(1).toDouble())
        }.sortedByDescending { it.second }.map { it.first }
    }
}

/** Un mot joué : réussi ou raté. */
data class Resultat(val motId: Int, val reussi: Boolean)

/**
 * Ce qu'un jeu renvoie à la fin : les mots joués, le score affiché (et une précision dessous) et, pour Sprint et
 * Paires, la valeur du record. [tailleRecord] : pour Paires, le nombre de paires (un record par taille de partie).
 */
data class FinPartie(
    val resultats: List<Resultat>,
    val score: String,
    val valeurRecord: Int? = null,
    val detail: String? = null,
    val tailleRecord: Int = 0
)

/** Un record battu : le premier de ce jeu, ou mieux que l'ancien. */
enum class Record { PREMIER, NOUVEAU }

object Jeux {
    /** Effet d'une réponse sur la révision : seuls les ratés comptent (cahier des charges, §8). */
    fun appliquer(ctx: Contexte, resultats: List<Resultat>) {
        val aujourdhui = ctx.aujourdhui()
        resultats.groupBy { it.motId }.forEach { (id, r) ->
            val reussi = r.all { it.reussi }
            val carte = ctx.progression.card(id)
            when {
                // Un mot gardé joué avant d'avoir été appris : le jeu compte comme sa première rencontre.
                !carte.seen && carte.kept -> ctx.progression.save(carte.introduced(reussi, aujourdhui))

                // Un mot jamais vu joué depuis un palier : rien ne change, il reste dans la file des nouveaux mots.
                !carte.seen -> Unit

                // Un mot raté revient plus tôt : demain au plus tard.
                !reussi && !carte.alreadyKnown -> {
                    val demain = aujourdhui + 1
                    if ((carte.due ?: Long.MAX_VALUE) > demain) ctx.progression.save(carte.copy(due = demain))
                }
            }
            r.forEach { ctx.progression.recordAnswer(id, if (it.reussi) 3 else 1, "jeu", aujourdhui) }
        }
    }

    /** Un mot raté dans un jeu revient-il plus tôt en révision ? Oui s'il est déjà en révision, ou gardé. */
    fun revientPlusTot(carte: ReviewCard?): Boolean = carte != null && (carte.kept || (carte.seen && !carte.alreadyKnown))

    /** Trois mauvais sens plausibles : même nature, fréquence proche, sens différent. */
    fun leurres(base: WordDatabase, mot: Word, hasard: Random, n: Int = 3, exclure: Set<Int> = emptySet()): List<Word> {
        val sens = mot.meaning.lowercase()
        val proches = base.words.filter {
            it.id != mot.id && it.id !in exclure && it.meaning.isNotBlank() && it.meaning.lowercase() != sens && abs(it.id - mot.id) <= 400
        }
        val memeNature = proches.filter { it.category == mot.category }
        return (if (memeNature.size >= n) memeNature else proches).shuffled(hasard).distinctBy { it.meaning.lowercase() }.take(n)
    }

    /**
     * Pourquoi ce jeu ne peut pas se lancer avec ces mots (null : il peut). On s'arrête dès qu'on a trouvé assez de
     * mots jouables, pour rester rapide même avec « Tous les mots ».
     */
    fun manque(jeu: TypeJeu, mots: List<Word>, base: WordDatabase, aUnSon: (Int) -> Boolean): String? {
        if (mots.size < MOTS_MINIMUM) return "Il te faut au moins $MOTS_MINIMUM mots"

        fun assez(jouable: (Word) -> Boolean) = mots.asSequence().filter(jouable).take(MOTS_MINIMUM).count() >= MOTS_MINIMUM
        return when (jeu) {
            TypeJeu.PAIRES -> if (mots.asSequence().map { it.meaning.trim().lowercase() }.distinct().take(MOTS_MINIMUM).count() >=
                MOTS_MINIMUM
            ) {
                null
            } else {
                "Il te faut $MOTS_MINIMUM mots de sens différents"
            }

            TypeJeu.CONTEXTE -> if (assez { it.occurrences > 0 }) null else "Il te faut $MOTS_MINIMUM mots présents dans un verset"

            TypeJeu.RACINES -> if (assez { it.rootId != null }) null else "Il te faut $MOTS_MINIMUM mots avec une racine"

            TypeJeu.ECOUTE -> if (assez { aUnSon(it.id) }) null else "Il te faut $MOTS_MINIMUM mots qui ont un son"

            TypeJeu.PLURIELS -> if (assez { aUnPluriel(base, it) }) null else "Il te faut $MOTS_MINIMUM noms qui ont un pluriel"

            TypeJeu.FORMES -> if (assez { aDesFormes(base, it) }) null else "Il te faut $MOTS_MINIMUM verbes avec leurs formes"

            else -> null
        }
    }

    /** Paires : jamais deux cases avec le même sens (ni le même mot arabe) dans une partie. */
    fun motsPaires(mots: List<Word>): List<Word> = mots.distinctBy { it.meaning.trim().lowercase() }.distinctBy { it.arabic }

    // ------------------------------------------------------------------ records (Sprint et Paires)

    /** Change à chaque record enregistré : les tuiles de l'onglet Jeux se mettent à jour. */
    var versionRecords by mutableIntStateOf(0)
        private set

    private fun prefs(context: Context) = context.getSharedPreferences("records", Context.MODE_PRIVATE)

    /** Paires : un record par nombre de paires (10 paires prennent plus de temps que 5) ; Sprint : un seul. */
    private fun cle(jeu: TypeJeu, taille: Int) = if (jeu == TypeJeu.PAIRES) "PAIRES_$taille" else jeu.name

    fun record(context: Context, jeu: TypeJeu, taille: Int = 0): Int? {
        versionRecords // lu pour que l'affichage suive les nouveaux records
        return prefs(context).getInt(cle(jeu, taille), -1).takeIf { it >= 0 }
    }

    /** Enregistre la valeur si c'est un record. Sprint : plus c'est haut, mieux c'est ; Paires : un temps, plus c'est bas, mieux c'est. */
    fun proposerRecord(context: Context, jeu: TypeJeu, valeur: Int, taille: Int = 0): Record? {
        if (jeu == TypeJeu.SPRINT && valeur <= 0) return null // 0 bonne réponse n'est pas un record
        val ancien = record(context, jeu, taille)
        val mieux = ancien == null || if (jeu == TypeJeu.PAIRES) valeur < ancien else valeur > ancien
        if (!mieux) return null
        prefs(context).edit().putInt(cle(jeu, taille), valeur).apply()
        versionRecords++
        return if (ancien == null) Record.PREMIER else Record.NOUVEAU
    }

    fun formaterRecord(jeu: TypeJeu, valeur: Int): String =
        if (jeu == TypeJeu.PAIRES) "%d,%d s".format(valeur / 10, valeur % 10) else nombre(valeur, "point")
}
