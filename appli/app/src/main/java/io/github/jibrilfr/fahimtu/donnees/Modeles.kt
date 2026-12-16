package io.github.jibrilfr.fahimtu.donnees

/** Nature d'un mot, telle que la base la range. */
enum class Categorie(val libelle: String, val pluriel: String) {
    NOM("nom", "Noms"),
    VERBE("verbe", "Verbes"),
    OUTIL("mot outil", "Mots outils"),
    PROPRE("nom propre", "Noms propres");

    companion object {
        fun depuis(texte: String?): Categorie = entries.firstOrNull { it.libelle == texte } ?: NOM
    }
}

/** Un mot de base (lemme) du Coran. L'identifiant est aussi son rang de fréquence. */
data class Mot(
    val id: Int,
    val arabe: String,
    val arabeNu: String,
    val racineId: Int?,
    val categorie: Categorie,
    val occurrences: Int,
    val palier: Int?,
    val phonetiqueFr: String,
    val phonetiqueAcad: String,
    val sens: String,
    val theme: String?,
    val dejaConnuFr: String?,
    val note: String?,
    val leconPetitsMots: Boolean,
    /** Verset d'exemple, « sourate:verset:position ». */
    val exemple: String?,
) {
    val rang: Int get() = id
}

data class Racine(val id: Int, val racine: String, val lettres: String, val sens: String?)

data class SensContexte(val sens: String, val part: Double, val exemple: Reference?)

data class Forme(val forme: String, val description: String, val occurrences: Int)

data class Morceau(val cle: String, val type: String, val arabe: String?, val nom: String, val explication: String)

data class Sourate(val numero: Int, val nom: String, val sens: String?, val nbVersets: Int, val nomArabe: String? = null)

/** Une place dans le Coran : sourate, verset et, si on la connaît, position du mot. */
data class Reference(val sourate: Int, val verset: Int, val position: Int? = null) {
    override fun toString() = "$sourate:$verset"

    companion object {
        fun lire(texte: String?): Reference? {
            val p = texte?.split(':')?.mapNotNull { it.toIntOrNull() } ?: return null
            return when (p.size) {
                2 -> Reference(p[0], p[1])
                3 -> Reference(p[0], p[1], p[2])
                else -> null
            }
        }
    }
}

/** Un verset prêt à afficher : ses mots (pour en surligner un) et sa traduction. */
data class Verset(
    val reference: Reference,
    val mots: List<String>,
    val traduction: String?,
)

/** Statut d'un mot pour l'utilisateur (cahier des charges, §6). */
enum class Statut(val libelle: String) {
    NOUVEAU("Nouveau"),
    EN_COURS("En cours"),
    SU("Su"),
}

/** Un morceau d'un mot du Coran : préfixe, mot de base ou suffixe (cahier des charges, §7). */
data class Piece(val forme: String, val role: String, val cle: String?, val motId: Int?)

/** Un mot tel qu'il est écrit dans un verset. */
data class MotCoran(
    val reference: Reference,
    val forme: String,
    val motId: Int,
    val pieces: List<Piece>,
    /** Sens de ce mot dans ce verset (mot à mot français de QUL). */
    val sensIci: String?,
)

/** Minutage d'un verset récité : début et fin du verset, et de chaque mot (ms, relatifs au fichier du verset). */
data class MinutageVerset(val debut: Int, val fin: Int, val mots: List<Triple<Int, Int, Int>>)
