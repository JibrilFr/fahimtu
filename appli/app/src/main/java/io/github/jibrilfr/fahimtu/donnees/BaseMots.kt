package io.github.jibrilfr.fahimtu.donnees

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File

/**
 * La base de mots, en lecture seule : construite par le pipeline (`pipeline/construire.py`),
 * embarquée dans l'APK, puis copiée au premier lancement.
 *
 * Les 4 805 mots tiennent en mémoire ; le reste (versets, traductions…) est lu à la demande.
 */
class BaseMots(context: Context) {

    private val db: SQLiteDatabase = ouvrir(context)

    val mots: List<Mot> = chargerMots()
    private val parId: Map<Int, Mot> = mots.associateBy { it.id }

    /** Nombre total de mots du Coran comptés (somme des occurrences des mots de base). */
    val totalOccurrences: Long = mots.sumOf { it.occurrences.toLong() }

    val sourates: List<Sourate> by lazy {
        db.rawQuery("SELECT numero, nom, sens, nb_versets FROM sourate ORDER BY numero", null).use { c ->
            buildList { while (c.moveToNext()) add(Sourate(c.getInt(0), c.getString(1), c.getStringOrNull(2), c.getInt(3))) }
        }
    }

    val morceaux: List<Morceau> by lazy {
        db.rawQuery("SELECT cle, type, arabe, nom, explication FROM morceau", null).use { c ->
            buildList { while (c.moveToNext()) add(Morceau(c.getString(0), c.getString(1), c.getStringOrNull(2), c.getString(3), c.getString(4))) }
        }
    }

    val licences: List<Pair<String, String>> by lazy {
        db.rawQuery("SELECT source, texte FROM licence ORDER BY source", null).use { c ->
            buildList { while (c.moveToNext()) add(c.getString(0) to c.getString(1)) }
        }
    }

    val versionDonnees: String by lazy { meta("version_donnees") ?: "?" }
    val contact: String by lazy { meta("contact") ?: "fahimtu.rule960@passmail.com" }

    fun mot(id: Int): Mot? = parId[id]

    fun racine(id: Int): Racine? =
        db.rawQuery("SELECT id, racine, lettres, sens FROM racine WHERE id = ?", arrayOf(id.toString())).use { c ->
            if (c.moveToFirst()) Racine(c.getInt(0), c.getString(1), c.getString(2), c.getStringOrNull(3)) else null
        }

    fun famille(racineId: Int): List<Mot> = mots.filter { it.racineId == racineId }

    fun sensContexte(motId: Int): List<SensContexte> =
        db.rawQuery("SELECT sens, part, exemple FROM sens_contexte WHERE lemme_id = ? ORDER BY ordre", arrayOf(motId.toString())).use { c ->
            buildList { while (c.moveToNext()) add(SensContexte(c.getString(0), c.getDouble(1), Reference.lire(c.getStringOrNull(2)))) }
        }

    fun formes(motId: Int): List<Forme> =
        db.rawQuery("SELECT forme, description, occurrences FROM forme WHERE lemme_id = ? ORDER BY occurrences DESC", arrayOf(motId.toString())).use { c ->
            buildList { while (c.moveToNext()) add(Forme(c.getString(0), c.getString(1), c.getInt(2))) }
        }

    /** Toutes les places du mot dans le Coran, dans l'ordre du texte. */
    fun occurrences(motId: Int): List<Reference> =
        db.rawQuery(
            "SELECT sourate, verset, position FROM occurrence WHERE lemme_id = ? ORDER BY sourate, verset, position",
            arrayOf(motId.toString()),
        ).use { c -> buildList { while (c.moveToNext()) add(Reference(c.getInt(0), c.getInt(1), c.getInt(2))) } }

    /** Un verset : ses mots (dans l'ordre, pour surligner celui qu'on étudie) et sa traduction. */
    fun verset(ref: Reference, traduction: String): Verset {
        val mots = db.rawQuery(
            "SELECT forme FROM mot WHERE sourate = ? AND verset = ? ORDER BY position",
            arrayOf(ref.sourate.toString(), ref.verset.toString()),
        ).use { c -> buildList { while (c.moveToNext()) add(c.getString(0)) } }
        val texte = db.rawQuery(
            "SELECT texte FROM traduction WHERE source = ? AND sourate = ? AND verset = ?",
            arrayOf(traduction, ref.sourate.toString(), ref.verset.toString()),
        ).use { c -> if (c.moveToFirst()) c.getString(0) else null }
        return Verset(ref, mots, texte?.let(::sansAppelsDeNote))
    }

    private fun meta(cle: String): String? =
        db.rawQuery("SELECT valeur FROM meta WHERE cle = ?", arrayOf(cle)).use { c -> if (c.moveToFirst()) c.getString(0) else null }

    private fun chargerMots(): List<Mot> =
        db.rawQuery(
            """SELECT id, arabe, arabe_nu, racine_id, categorie, occurrences, palier, phonetique_fr, phonetique_acad,
                      sens, theme, deja_connu_fr, note, lecon_petits_mots, exemple
               FROM lemme ORDER BY id""",
            null,
        ).use { c ->
            buildList(c.count) {
                while (c.moveToNext()) add(
                    Mot(
                        id = c.getInt(0),
                        arabe = c.getString(1),
                        arabeNu = c.getString(2),
                        racineId = c.getIntOrNull(3),
                        categorie = Categorie.depuis(c.getStringOrNull(4)),
                        occurrences = c.getInt(5),
                        palier = c.getIntOrNull(6),
                        phonetiqueFr = c.getStringOrNull(7) ?: "",
                        phonetiqueAcad = c.getStringOrNull(8) ?: "",
                        sens = c.getStringOrNull(9) ?: "",
                        theme = c.getStringOrNull(10),
                        dejaConnuFr = c.getStringOrNull(11),
                        note = c.getStringOrNull(12),
                        leconPetitsMots = c.getInt(13) == 1,
                        exemple = c.getStringOrNull(14),
                    )
                )
            }
        }

    companion object {
        private const val NOM = "fahimtu.sqlite"
        private const val VERSION_COPIEE = "base_mots_version_appli"

        /**
         * Copie la base des assets vers le dossier des bases de l'appli, une fois par version de l'appli
         * (une mise à jour peut apporter des sens corrigés).
         */
        private fun ouvrir(context: Context): SQLiteDatabase {
            val fichier: File = context.getDatabasePath(NOM)
            val prefs = context.getSharedPreferences("interne", Context.MODE_PRIVATE)
            val versionAppli = context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
            if (!fichier.exists() || prefs.getLong(VERSION_COPIEE, -1) != versionAppli) {
                fichier.parentFile?.mkdirs()
                val temporaire = File(fichier.path + ".tmp")
                context.assets.open(NOM).use { entree -> temporaire.outputStream().use { entree.copyTo(it) } }
                temporaire.renameTo(fichier)
                prefs.edit().putLong(VERSION_COPIEE, versionAppli).apply()
            }
            return SQLiteDatabase.openDatabase(fichier.path, null, SQLiteDatabase.OPEN_READONLY)
        }

        /** Retire les appels de note « [1] » des traductions : les notes ne sont pas affichées ici. */
        fun sansAppelsDeNote(texte: String): String =
            texte.replace(Regex("""\s*\[\d+]"""), "").trim().trim('"').trim()
    }
}

private fun android.database.Cursor.getStringOrNull(i: Int): String? = if (isNull(i)) null else getString(i)
private fun android.database.Cursor.getIntOrNull(i: Int): Int? = if (isNull(i)) null else getInt(i)
